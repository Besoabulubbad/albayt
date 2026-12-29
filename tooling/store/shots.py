#!/usr/bin/env python3
"""Photographs the app for its page in the store (docs/guides/google-play.md, "The pictures").

    python3 -I tooling/store/shots.py <folder> <phone|unfolded|wide|folded|tablet> [picture]...

It drives the store's own version, already installed on an emulator, as a person does: by the words on its pages. Each
kind of screen is a size the emulator is given, so nothing is stretched or cut out of a larger picture: a phone, one
that unfolds into a square, one that unfolds wide and the same one folded, and a tablet. With no picture named it takes
them all, each from the main page, so that any one of them can be taken again by itself.

It touches an emulator alone, and gives it back its own size at the end. What it needs of it: Arabic as its language and
the keyboard that comes with it, `-no-audio`, and a connection, for the page fonts and the recitation. The first run
(`fonts`) waits for the fonts; `shelf` first makes the shelf it photographs, on the phone's size, for its keyboard.
"""
import html
import os
import re
import struct
import subprocess
import sys
import time

ADB = [os.environ.get("ADB", os.path.expanduser("~/Library/Android/sdk/platform-tools/adb")), "-s"]
SERIAL = os.environ.get("ANDROID_SERIAL", "emulator-5554")
APP = "app.albayt"

# What each kind of screen is: its pixels and its density.
SCREENS = {
    "phone": ("1080x2160", 420),
    "unfolded": ("2160x2160", 420),
    "wide": ("2400x1800", 420),
    "folded": ("1200x1920", 420),
    "tablet": ("1440x2560", 288),
}

# The emulator's own Arabic keyboard on the phone's screen: the letters of each line from the right, by their height.
KEYS = {1490: "جحخهعغفقثصض", 1644: "طكمنتالبيسش", 1796: "\0دظزوةىرؤءذ"}
RIGHT, STEP, SPACE = 1024, 97, (538, 1950)
# The pause of the phone's own player, among its notifications, whose words cannot be read from outside.
PAUSE = 178, 809
# From one button of an ayah's bar to the next, at the phone's density.
STEP_OF_BAR = 152

SEARCH = "ابحث ، أو اكتب سورة وآية"
FOLDER = ""
KIND, DENSITY = "phone", 420


def adb(*what, raw=False):
    done = subprocess.run([*ADB, SERIAL, *what], capture_output=True, check=False)
    return done.stdout if raw else done.stdout.decode("utf-8", "replace")


def nodes():
    """What is on the screen: each word or spoken name, with its place."""
    adb("shell", "uiautomator dump /sdcard/page.xml")
    page = adb("exec-out", "cat /sdcard/page.xml")
    found = []
    for node in re.findall(r"<node [^>]*>", page):
        place = tuple(map(int, re.findall(r"\d+", re.search(r'bounds="([^"]*)"', node)[1])))
        for name in ("text", "content-desc"):
            words = html.unescape(re.search(rf' {name}="([^"]*)"', node)[1])
            if words:
                found.append((words, place))
    return found


def find(words):
    """The place of the shortest thing that says [words], a whole match before a part of one."""
    hits = [(words != said, len(said), place) for said, place in nodes() if words in said]
    return min(hits)[2] if hits else None


def wait(words, seconds=10):
    until = time.time() + seconds
    while time.time() < until:
        place = find(words)
        if place:
            return place
        time.sleep(0.3)
    sys.exit(f"not on the screen after {seconds} s: {words}\nwhat is: {[said for said, _ in nodes()][:40]}")


def press(x, y):
    adb("shell", f"input tap {x} {y}")


def tap(words, seconds=10):
    left, top, right, bottom = wait(words, seconds)
    press((left + right) // 2, (top + bottom) // 2)
    time.sleep(0.7)


def bar(place=0):
    """Presses the button at [place] of an ayah's bar, counted from its yellow «استمع»: «انسخ», «شارك», «علامة»,
    «المزيد». It is found by that yellow, for reading the page's words, as [tap] does, closes the bar."""
    time.sleep(0.8)
    pixels = adb("exec-out", "screencap", raw=True)
    width, height = struct.unpack("<II", pixels[:8])
    pixels = pixels[len(pixels) - width * height * 4:]
    hits = []
    for y in range(0, height, 6):
        for x in range(0, width, 6):
            red, green, blue = pixels[(y * width + x) * 4:(y * width + x) * 4 + 3]
            if red > 225 and 160 < green < 200 and blue < 40:
                hits.append((x, y))
    if len(hits) < 40:
        sys.exit("no yellow button on the screen")
    middle, line = sum(x for x, _ in hits) // len(hits), sum(y for _, y in hits) // len(hits)
    press(middle - place * STEP_OF_BAR * DENSITY // 420, line)
    time.sleep(0.7)


def write(words):
    """Types on the phone's own keyboard. On the wider screens, whose keyboards are others, a search is found again
    under «آخر ما بحثت عنه», where the phone left it."""
    if KIND != "phone":
        tap(words)
        return
    for letter in words:
        if letter == " ":
            press(*SPACE)
        else:
            y, line = next((y, line) for y, line in KEYS.items() if letter in line)
            press(RIGHT - STEP * line.index(letter), y)
        time.sleep(0.1)
    time.sleep(0.6)


def back():
    adb("shell", "input keyevent 4")
    time.sleep(0.7)


def shot(name):
    time.sleep(1)
    with open(os.path.join(FOLDER, name + ".png"), "wb") as out:
        out.write(adb("exec-out", "screencap -p", raw=True))
    print("taken:", name, flush=True)


def screen(kind):
    size, density = SCREENS[kind]
    adb("shell", f"cmd statusbar collapse; wm size {size}; wm density {density}; cmd uimode night no")
    # The phone's own strip, as quiet as it can be: a full battery, no signs of other apps.
    said = ("enter", "clock -e hhmm 0900", "network -e wifi show -e level 4 -e fully true -e mobile hide",
            "battery -e level 100 -e plugged false", "notifications -e visible false")
    demo = "am broadcast -a com.android.systemui.demo -e command"
    adb("shell", "settings put global sysui_demo_allowed 1; " + "; ".join(f"{demo} {one}" for one in said))


def start():
    adb("shell", f"am force-stop {APP}")
    adb("shell", f"am start -W -n {APP}/.MainActivity")
    time.sleep(0.8)


def quran():
    start()
    tap("قُرآن")


def fonts():
    """A new install, opened, until the printed page's fonts are all on it. No picture."""
    adb("shell", f"pm clear {APP}")
    quran()
    tap("خيارات أخرى")
    tap("التنزيلات")
    wait("الصفحات كلها على جهازك", 240)


def ayah(place, called):
    """Opens the Mushaf at the ayah [place], as "2:255", and presses it; it says where the ayah stands."""
    quran()
    tap(SEARCH)
    adb("shell", f"input text {place}")
    tap("افتح ")
    left, top, right, bottom = wait(called)
    middle = (left + right) // 2, (top + bottom) // 2
    press(*middle)
    return middle


def made():
    """What a person keeps, made once on the phone's size: a note, two ayahs marked, a collection. No picture."""
    middle = ayah("2:255", "البقرة ، الآية ٢٥٥")
    bar(3)
    time.sleep(6)
    press(*middle)
    press(*middle)
    bar(4)
    tap("ملاحظة")
    write("للمراجعة بعد الفجر")
    ayah("24:35", "النور ، الآية ٣٥")
    bar(3)
    press(190, 1917)
    tap("مجموعة جديدة")
    write("للحفظ")
    tap("أضف")
    wait("آية واحدة")


def home():
    start()
    wait("قُرآن")
    if find("حسنًا"):
        tap("حسنًا")
    shot("home")


def index():
    quran()
    wait("البقرة")
    shot("index")


def page(name="page"):
    """A page of the Mushaf by itself: the first of سورة يس."""
    quran()
    tap(SEARCH)
    adb("shell", "input text 440")
    tap("افتح الصفحة")
    wait("الصفحة ٤٤٠")
    shot(name)


def night():
    """The same page in the dark look."""
    adb("shell", "cmd uimode night yes")
    page("page-night")
    adb("shell", "cmd uimode night no")


def listen():
    """An ayah pressed, the recitation begun from it, and the ayah being recited lit."""
    ayah("55:5", "الرحمن ، الآية ٥،")
    bar()
    time.sleep(7)
    shot("listen")
    start()


def film():
    """Not a picture: the silent film that Google's form on the media player asks for. An ayah is pressed, its
    recitation begun, the app left, and the recitation goes on in the phone's notifications, where it is stopped."""
    middle = ayah("55:5", "الرحمن ، الآية ٥،")
    press(*middle)
    adb("shell", "rm -f /sdcard/film.mp4")
    with subprocess.Popen([*ADB, SERIAL, "shell", "screenrecord --bit-rate 6000000 /sdcard/film.mp4"]) as recorder:
        time.sleep(3)
        press(*middle)
        bar()
        time.sleep(9)
        adb("shell", "input keyevent 3")
        time.sleep(3)
        adb("shell", "cmd statusbar expand-notifications")
        time.sleep(7)
        press(*PAUSE)
        time.sleep(3)
        adb("shell", "pkill -INT screenrecord")
        recorder.wait(20)
    adb("shell", "cmd statusbar collapse")
    adb("pull", "/sdcard/film.mp4", os.path.join(FOLDER, "film.mp4"))
    print("filmed", flush=True)
    start()


def search():
    quran()
    tap(SEARCH)
    write("نور" if KIND == "phone" else "رحمة")
    back()
    shot("search")


def root():
    """A word by its root, from the advanced search."""
    quran()
    tap(SEARCH)
    write("رحمة")
    tap("بحث متقدم")
    shot("advanced")
    tap("الجذر")
    tap("اعرض ")
    shot("root")


def radio():
    start()
    tap("ذِكر")
    tap("شغّل الإذاعة")
    wait("الآن: سورة", 20)
    shot("radio-card")
    tap("القرآن")
    time.sleep(1.5)
    shot("radio")
    start()


def moon():
    start()
    tap("افتح صفحة القمر")
    if find("اختر مدينتك"):
        tap("اختر مدينتك")
        tap("ابحث عن مدينة")
        write("مكة")
        back()
        tap("مكة المكرمة")
        wait("يشرق")
    shot("moon")


def shelf():
    quran()
    tap("المرجعيات")
    shot("shelf")


PICTURES = (home, index, page, night, listen, search, root, radio, moon, shelf)

if __name__ == "__main__":
    if len(sys.argv) < 3 or sys.argv[2] not in SCREENS or not SERIAL.startswith("emulator-"):
        sys.exit(__doc__)
    FOLDER = os.path.join(sys.argv[1], sys.argv[2])
    KIND, DENSITY = sys.argv[2], SCREENS[sys.argv[2]][1]
    os.makedirs(FOLDER, exist_ok=True)
    known = {one.__name__: one for one in (*PICTURES, fonts, made, film)}
    try:
        screen(sys.argv[2])
        for name in sys.argv[3:] or [one.__name__ for one in PICTURES]:
            known[name]()
    finally:
        adb("shell", "am broadcast -a com.android.systemui.demo -e command exit; wm size reset; wm density reset")
