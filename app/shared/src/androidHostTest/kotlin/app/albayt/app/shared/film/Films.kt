package app.albayt.app.shared.film

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import app.albayt.core.audio.radio.LOOP_BEGAN_MS
import app.albayt.core.navigation.MushafKey
import app.albayt.core.testing.film.Caption
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

/** A phone of a picture: whose it is or what it shows, where its frames go, and what it is taken through. */
@Suppress("LongParameterList") // what differs from one phone to the next
internal class Phone(
    val folder: String,
    val name: String,
    val inEnglish: String,
    /** The pages of the Mushaf it shows, whose own fonts it is given. */
    val pages: Iterable<Int>,
    val moment: Instant = EVENING,
    val zone: TimeZone = MAKKAH,
    /** What was done on it before the picture begins. */
    val before: FilmedPhone.() -> Unit,
    val script: FilmedPhone.Script,
)

/** The full moon's night of the winter of 2026, 23 December, at 9:41 in the evening. */
private val EVENING = Instant.parse("2026-12-23T18:41:00Z")
private val MAKKAH = TimeZone.of("Asia/Riyadh")

/**
 * The main page's moving pictures of the whole app (docs/guides/copy-and-accessibility.md, "The main page"), each of
 * two phones on one time: the first is on the right, and begins. The live's own is `TwoPhones` in `feature:live`.
 */
internal enum class Film(
    val length: Int,
    val still: Int,
    val captions: List<Caption>,
    val first: Phone,
    val second: Phone,
) {
    /** A word looked for as it is typed, and by its root. */
    Find(
        length = 20_400,
        still = 14_400,
        captions = listOf(
            Caption(0, "اكتب كلمة ، فتأتي آياتها مع كل حرف", "Type a word, and its ayahs come with every letter"),
            Caption(5400, "واضغط آية ، فتُفتح صفحتها", "Press an ayah, and its page opens"),
            Caption(
                8400,
                "أو ابحث بالجذر ، فيأتي كل ما جاء منه",
                "Or search by the root, for every word that comes from it",
            ),
        ),
        first = Phone(
            "typed",
            "البحث",
            "Searching",
            pages = 1..PAGES,
            before = { opensTheIndex() },
            script = FilmedPhone.Script {
                press(960) { named(FIELD) }
                types(1920, "السكينة") { field() }
                press(5760) { result("الفتح ٤") }
            },
        ),
        second = Phone(
            "root",
            "البحث المتقدم",
            "Searching by the root",
            pages = 1..PAGES,
            before = { opensTheIndex() },
            script = FilmedPhone.Script {
                press(7680) { named(FIELD) }
                types(8640, "سكن") { field() }
                press(10_080) { named("بحث متقدم") }
                press(11_520) { named("الجذر") }
                press(12_960) { named("اعرض", part = true) }
                drag(15_360, 16_320, Offset(0.5f, 0.74f), Offset(0f, -0.36f)) { list() }
                press(17_760) { result("البقرة ١٧٧") }
            },
        ),
    ),

    /** A recitation that lights each ayah, and the radio with the page it is reciting. */
    Listen(
        length = 20_400,
        still = 14_400,
        captions = listOf(
            Caption(
                0,
                "اضغط آية واستمع ، فتُضيء كل آية وهي تُتلى",
                "Press an ayah and listen: each is lit as it is recited",
            ),
            Caption(
                5760,
                "والإذاعة تتلو القرآن من أوله إلى آخره",
                "The radio recites the Quran from its beginning to its end",
            ),
            Caption(9120, "وتفتح لك الصفحة التي تُتلى الآن", "And opens the page it is reciting now"),
        ),
        first = Phone(
            "ayah",
            "الاستماع",
            "Listening",
            pages = 529..534,
            before = { opens(MushafKey(page = 531)) },
            script = FilmedPhone.Script {
                press(960) { named("الرحمن ، الآية ٢", start = true) }
                press(2400) { named("استمع") }
            },
        ),
        second = Phone(
            "radio",
            "الإذاعة",
            "The radio",
            pages = 438..443,
            // سورة يس begins on the air a moment after the dial is pressed.
            moment = Instant.fromEpochMilliseconds(LOOP_BEGAN_MS + LOOPS * LOOP_MS + BEFORE_YASEEN_MS - 6600),
            before = { opensTheRadio() },
            script = FilmedPhone.Script {
                press(6240) { named("شغّل الإذاعة") }
                press(9360) { named("افتح السورة التي تُتلى") }
            },
        ),
    ),

    /** The moon as it is tonight, why it changes, and every night of its month. */
    Moon(
        length = 18_000,
        still = 3984,
        captions = listOf(
            Caption(0, "القمر كما هو الليلة فوق مدينتك", "The moon as it is tonight, over your city"),
            Caption(4320, "ولماذا يتغيّر من ليلة إلى ليلة", "And why it changes from night to night"),
            Caption(8160, "وكل ليلة من الشهر بقمرها", "Every night of the month, with its own moon"),
        ),
        first = Phone(
            "tonight",
            "الليلة",
            "Tonight",
            pages = emptyList(),
            before = { choosesMakkah() },
            script = FilmedPhone.Script {
                press(1440) { named("القمر", part = true) }
                press(4800) { named("لماذا يتغيّر") }
            },
        ),
        second = Phone(
            "month",
            "الشهر",
            "The month",
            pages = emptyList(),
            before = {
                choosesMakkah()
                opensTheMonth()
            },
            script = FilmedPhone.Script {
                press(8640) { night(3) }
                press(10_080) { night(8) }
                press(11_520) { night(12) }
                press(12_960) { night(18) }
                press(14_400) { night(22) }
                press(15_840) { night(27) }
            },
        ),
    ),
    ;

    /** What its files are called. */
    val folder: String get() = name.lowercase()
}

private const val PAGES = 604
private const val FIELD = "ابحث ، أو اكتب سورة وآية"
private const val LOOP_MS = 91_497_314L
private const val LOOPS = 337L

/** The sum of the lengths of the surahs before يس, by the reciter's own times. */
private const val BEFORE_YASEEN_MS = 67_676_305L

private fun FilmedPhone.field() = one(hasSetTextAction())

/** The list of what was found: the one thing on the page that is drawn up and down. */
private fun FilmedPhone.list() = one(SemanticsMatcher.keyIsDefined(SemanticsActions.ScrollToIndex))
private fun FilmedPhone.result(
    place: String,
) = one(hasText(place, substring = true) or hasContentDescription(place, substring = true))
private fun FilmedPhone.night(
    number: Int,
) = named("الليلة ${number.toString().map { it + EASTERN }.joinToString("")}", start = true)
private const val EASTERN = '٠' - '0'

private fun FilmedPhone.opensTheIndex() {
    tap("قُرآن")
    see(FIELD)
}

private fun FilmedPhone.opensTheRadio() {
    tap("ذِكر")
    see("علي جابر")
    tap("علي جابر")
    see("إذاعة القرآن")
}

private fun FilmedPhone.opensTheMoon() {
    tap("القمر", part = true)
    see("يبعد", part = true)
}

private fun FilmedPhone.choosesMakkah() {
    opensTheMoon()
    tap("اختر مدينتك لترى الشروق والغروب")
    tap("مكة المكرمة")
    see("غيّر المدينة")
    back()
    see("قُرآن")
}

private fun FilmedPhone.opensTheMonth() {
    opensTheMoon()
    tap("الشهر")
    see("٣٠ ليلة", part = true)
}
