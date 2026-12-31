package app.albayt.core.tracking

import app.albayt.core.live.Ayah
import app.albayt.core.live.Portion
import kotlin.jvm.JvmInline

/** How the place follows the reciter (the brief, 7.7; M3). */
enum class Mode {
    /** مقفل: the engine is followed only inside the range. What a live starts in once the engine is switched on. */
    Locked,

    /** مفتوح: the engine is followed anywhere in the Quran. */
    Open,

    /** يدوي: a person moves the place, and the engine changes nothing. */
    ByHand,
    ;

    val follows: Boolean get() = this != ByHand
}

/** «النطاق» (M4): what مقفل holds the engine to. */
sealed interface TrackingRange {
    /** «مفتوح ، أي موضع في القرآن». */
    data object Anywhere : TrackingRange

    /** A hizb, a juz, a surah, or from ayah to ayah: a live's own portion, or one a moderator chose. */
    data class Of(val portion: Portion) : TrackingRange
}

/**
 * A place in the Quran as it is shown: an ayah, and the word in it when a lock gave one. A person sets an ayah and
 * no word; a word is only ever the engine's, from a lock the rules took.
 */
data class Place(val ayah: Ayah, val word: Int? = null)

/** What the wheel's head says of the place (L3h), and with it 7.11's `trackState`. */
enum class Head {
    /** «يستمع ليجد الموضع»: the engine listens and has said nothing sure yet. */
    Finding,

    /** «يتبع القارئ». */
    Following,

    /** «نتأكد من الموضع»: the place is held where it was last sure. */
    Unsure,

    /** «التتبّع متوقف ، آخر آية»: the engine lost the place, or went quiet. */
    Stopped,

    /** The mode is يدوي. What the head says then is the screen's (the map of stage 5, point 47). */
    ByHand,
}

/** The four states the listening engine reports (docs/testing/verse-tracking.md, "What we know before testing"). */
enum class EngineState { Acquiring, Locked, Ambiguous, Lost }

/** A place the engine names, as numbers, with how sure it is. It returns no text. */
data class Candidate(val ayah: Ayah, val word: Int, val confidence: Double)

/** One report of the engine: its state, and the places it names. */
data class Hearing(val state: EngineState, val candidates: List<Candidate> = emptyList())

/**
 * A mark its sender made, so that what arrives twice is taken once: a phone makes one for each press, the engine one
 * for each time it begins to listen.
 */
@JvmInline
value class Mark(val value: String)

/** What a person does to the tracking. Who may is the live's rule (docs/specs/tracking-rules.md, "Who may"). */
sealed interface Act {
    /** An act that puts the place somewhere. It is for the recitation: in a break the place is held. */
    sealed interface Puts : Act

    /** «التالية»: the ayah after [from], the ayah the person saw when they pressed. */
    data class Next(val from: Ayah) : Puts

    /** «السابقة»: the ayah before [from]. */
    data class Previous(val from: Ayah) : Puts

    /** «اذهب إلى: اكتب سورة وآية», or the wheel dragged in يدوي (M3). */
    data class GoTo(val ayah: Ayah) : Puts

    /** The reciter's «أنا هنا» on an ayah of his page (S3b). */
    data class Here(val ayah: Ayah) : Puts

    /** «اختر»: one of the two places the engine could not tell apart (M3b). */
    data class Choose(val ayah: Ayah) : Puts

    /** «اذهب إليها»: the ayah that was heard from outside the range (M3b), or while a person's word holds the place. */
    data class GoToHeard(val ayah: Ayah) : Puts

    /** «ضعها يدويًا», when the place is lost (M3b). */
    data class PutByHand(val ayah: Ayah) : Puts

    /** One of M3's three segments. */
    data class SetMode(val mode: Mode) : Act

    /** M4's «احفظ»: the range, and «نبّهني إذا سُمعت آية من خارجه». "It applies at once." */
    data class SetRange(val range: TrackingRange, val tellOutside: Boolean) : Act
}
