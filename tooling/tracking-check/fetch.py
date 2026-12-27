"""One recitation from mp3quran.net, with the times of its ayahs and its words, for a replay.

  fetch.py RECITATION SURAH SOUND_FOLDER TRUTH_FOLDER      fetch.py ali-jaber/r1 55 sound truth

Its policy (https://www.mp3quran.net/eng/privacy, read 27 December 2026): "All rights are available to everyone, and we
allow any visitor or developer to copy any material or use any link on the websites." No other source is written here:
Quran Foundation's terms forbid evaluating a model on its recordings (docs/testing/verse-tracking.md).

It writes SOUND_FOLDER/NNN.wav (16 kHz, one channel; the caller deletes it), TRUTH_FOLDER/NNN.tsv (surah, ayah, from,
to) and TRUTH_FOLDER/words/NNN.tsv (ayah, word, from, to), in milliseconds. ffmpeg makes the wav.
"""
import json, os, subprocess, sys, urllib.request

API = "https://api.mp3quran.net/v4/recitations/%s/surahs/%d%s"


def ask(address):
    request = urllib.request.Request(address, headers={"User-Agent": "tracking-check"})
    return json.load(urllib.request.urlopen(request, timeout=60))["data"]


recitation, surah, sound, truth = sys.argv[1], int(sys.argv[2]), sys.argv[3], sys.argv[4]
name = "%03d" % surah
os.makedirs(sound, exist_ok=True); os.makedirs(os.path.join(truth, "words"), exist_ok=True)
ayahs = ask(API % (recitation, surah, "/ayah-timings"))
words = ask(API % (recitation, surah, "/word-timings"))["words"]
if not ayahs["complete"]: sys.exit("%s: its ayahs are not all timed" % name)
address = ask(API % (recitation, surah, ""))["files"]["original"]["url"]
if not address.split("/")[2].endswith(".mp3quran.net"): sys.exit("another host: " + address)
mp3, wav = os.path.join(sound, name + ".mp3"), os.path.join(sound, name + ".wav")
request = urllib.request.Request(address, headers={"User-Agent": "tracking-check"})
with urllib.request.urlopen(request, timeout=120) as answer, open(mp3, "wb") as out:
    while chunk := answer.read(1 << 20): out.write(chunk)
subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", mp3, "-ac", "1", "-ar", "16000", "-c:a", "pcm_s16le", wav], check=True)
os.remove(mp3)
with open(os.path.join(truth, name + ".tsv"), "w") as out:
    for ayah, start, end in ayahs["ayahs"]: print(surah, ayah, start, end, sep="\t", file=out)
with open(os.path.join(truth, "words", name + ".tsv"), "w") as out:
    for ayah, word, start, end, *_ in words: print(ayah, word, start, end, sep="\t", file=out)
print(name, len(ayahs["ayahs"]), "ayahs", len(words), "words", os.path.getsize(wav) // 32000, "s")
