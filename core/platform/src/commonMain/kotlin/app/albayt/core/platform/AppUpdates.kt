package app.albayt.core.platform

import app.albayt.core.common.Cause
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.time.Instant

/** A version of the app: its number, which only grows, and the name people read («٠٫١٫٠»). */
data class AppVersion(val code: Int, val name: String)

/**
 * A published version, as the small file beside the app file describes it (ADR 0041): where the app file is, its
 * [size] in bytes and its [sha256], one line of [notes], and the lowest version that may still run ([lowestAllowed]).
 * The same line in English is [notesInEnglish], empty when the version came without one.
 * [minSdk] is the lowest Android the version runs on (0: any): a phone below it is never offered the version.
 */
data class AppRelease(
    val version: AppVersion,
    val url: String,
    val size: Long,
    val sha256: String,
    val notes: String,
    val lowestAllowed: Int,
    val minSdk: Int = 0,
    val notesInEnglish: String = "",
) {
    /** The version's line for a reader of English or of Arabic; the Arabic where there is no English. */
    fun notes(english: Boolean): String = (if (english) notesInEnglish.trim() else "").ifEmpty { notes.trim() }
}

/** Why an update stopped (design v10 U5). */
enum class UpdateFailure {
    /** «لا اتصال الآن.» */
    NoConnection,

    /** «لا مساحة كافية على هاتفك.» */
    NoSpace,

    /** «الملف لم يجتز الفحص ، سننزّله من جديد.»: the wrong size, the wrong checksum, or not signed by us. */
    BadFile,

    /**
     * «الخدمة لا تستجيب الآن ، حاول بعد قليل.»: the place the file is fetched from answered, and its answer was a
     * refusal or an error. The phone's connection is not at fault, so it is not said to be.
     */
    Service,

    /**
     * «لم يسمح هاتفك بتثبيت التحديث.»: Android said the install was blocked: the phone's own rules, or a service
     * that guards it. The checked file stays, and the way on is «ثبّت» again, never a new download.
     */
    Blocked,

    /**
     * «حدث خلل لم نتوقعه.»: the update's own work threw what nothing caught, and the net under it took it
     * (docs/specs/errors.md, version 1). Never said for a cause one of the others names.
     */
    Unexpected,
}

/** Where the app's own update stands (design v10 U1 to U5). */
sealed interface UpdateState {

    /** No newer version is known. */
    data object UpToDate : UpdateState

    /** A newer version is known. It is [required] when the running version is below the lowest still allowed (U4). */
    sealed interface Found : UpdateState {
        val release: AppRelease
        val required: Boolean
    }

    /** «تحديث متوفر» (U1). */
    data class Available(override val release: AppRelease, override val required: Boolean) : Found

    /** «التحديث يُنزَّل» (U2), [fraction] of it here. */
    data class Downloading(
        override val release: AppRelease,
        override val required: Boolean,
        val fraction: Float,
    ) : Found

    /** «التحديث جاهز» (U2): the file is here and passed its checks. */
    data class Ready(override val release: AppRelease, override val required: Boolean) : Found

    /** «تعذّر التحديث» (U5). */
    data class Failed(
        override val release: AppRelease,
        override val required: Boolean,
        val failure: UpdateFailure,
    ) : Found
}

/** The last time the app asked for a newer version, and the [cause] when it got no answer it could read. */
data class LastCheck(val at: Instant, val cause: Cause? = null)

/** What asking for the latest version learned. */
enum class CheckOutcome {
    /** A newer version that the app did not know of. */
    Found,

    /** The newer version the app already knew of. */
    Known,

    /** The running version is the latest. */
    UpToDate,

    /** The place could not be reached; what was known still holds. */
    Unreachable,

    /** The place was reached, and did not answer with its file; what was known still holds. */
    Unwell,
    ;

    /** Why nothing was learned; null when something was. */
    val cause: Cause?
        get() = when (this) {
            Unreachable -> Cause.Offline
            Unwell -> Cause.Service
            Found, Known, UpToDate -> null
        }
}

/** What «ثبّت» did. */
enum class InstallStart {
    /** Android's installer has the file. */
    Started,

    /** Android must first be allowed to install from this app; the sheet before its question comes first (U3). */
    NeedsPermission,

    /** No checked file is here. */
    NotReady,
}

/**
 * What becomes of the app once Android has put its update in its place, on this phone as it stands now. Android ends
 * the app for it on every phone; what differs is what brings it back.
 */
enum class AfterInstall {
    /** «يُغلق البيت ويفتح من جديد.»: it is open again without the person doing anything. */
    OpensAgain,

    /**
     * «يُغلق البيت ويفتح من جديد ، أو يظهر إشعار يفتحه.»: Android opens it again, and now and then takes that back; its
     * own notice comes up then.
     */
    OpensOrNotice,

    /** «يُغلق البيت ويفتح من جديد ، أو يُفتح من أيقونته.»: the same, where it may not notify. */
    OpensOrStays,

    /** «يُغلق البيت ، ثم يظهر إشعار يفتحه.»: it stays closed, and its own notice comes up over the screen. */
    NoticeOpens,

    /** «يُغلق البيت ويبقى مغلقًا ، ويُفتح من أيقونته.»: it stays closed, and may not notify. */
    StaysClosed,
}

/**
 * The app's own update (ADR 0010, ADR 0041). Only the Android app that is handed out as a file updates itself
 * ([supported]); the store build and the iPhone app are updated by their stores, and get [NoAppUpdates].
 */
interface AppUpdates {
    val supported: Boolean

    /** The version that is running. */
    val running: AppVersion

    val state: StateFlow<UpdateState>

    /** Whether the app is asking right now («نبحث عن تحديث», U8). */
    val checking: StateFlow<Boolean>

    /** The last time it asked, since the app started; null before the first answer. */
    val lastCheck: StateFlow<LastCheck?>

    /** Asks whether a newer version is published: at start, in the background, and by hand. */
    suspend fun check(): CheckOutcome

    /** «حدّث» and «أعد المحاولة»: fetches the found version, resuming what is already here, and checks the file. */
    fun download()

    /** «ثبّت»: hands the checked file to Android's own installer. */
    fun install(): InstallStart

    /**
     * Whether «ثبّت» was pressed and Android's installer has not ended with it: from the press, through Android's own
     * question and its installing, until the app is replaced, the question is closed or the install fails. The app's
     * screens say that it is under way in place of «ثبّت», so a press is answered at once however long Android takes
     * to show its own screens.
     */
    val installing: StateFlow<Boolean>

    /**
     * What becomes of the app once an install has replaced it, on this phone as it stands now: the person's leave to
     * notify is part of it. The app's screens say it while the install goes on; and beside «ثبّت» where Android's own
     * question, which comes up over the page, would hide it then.
     */
    val afterInstall: StateFlow<AfterInstall>

    /** «تابع» on the sheet before Android's question (U3): opens the system's screen for it. */
    fun openInstallPermission()

    /**
     * Whether «ثبّت» was pressed on the update's notification (U6), which opens the app, and the app has not acted on
     * it yet. The app's screens then install as their own «ثبّت» does, the sheet before Android's question included
     * (U3), and say so with [installTaken].
     */
    val installAsked: StateFlow<Boolean>

    /** The app's screens took what [installAsked] said. */
    fun installTaken()
}

/**
 * Whether the person chose «النسخ المبكرة» in الإعدادات (ADR 0043). The app's own update then asks the earlier place
 * too, where every tried version goes before it becomes the newest for everyone.
 */
fun interface EarlyVersions {
    suspend fun chosen(): Boolean
}

/**
 * Whether the person wants the app to tell them of its updates by itself: «تحديثات البيت» in الإعدادات (the answers,
 * round 4, point 6). While [wanted] says no, a version the background check finds is not told of, and neither is an
 * update that is done. A download the person started is theirs: its notification is not this switch's.
 */
fun interface UpdateNotices {
    fun wanted(): Flow<Boolean>
}

/** A build that does not update itself. */
class NoAppUpdates(override val running: AppVersion) : AppUpdates {
    override val supported: Boolean = false
    override val state: StateFlow<UpdateState> = MutableStateFlow(UpdateState.UpToDate)
    override val checking: StateFlow<Boolean> = MutableStateFlow(false)
    override val lastCheck: StateFlow<LastCheck?> = MutableStateFlow(null)
    override suspend fun check(): CheckOutcome = CheckOutcome.UpToDate
    override fun download() = Unit
    override fun install(): InstallStart = InstallStart.NotReady
    override val installing: StateFlow<Boolean> = MutableStateFlow(false)
    override val afterInstall: StateFlow<AfterInstall> = MutableStateFlow(AfterInstall.StaysClosed)
    override fun openInstallPermission() = Unit
    override val installAsked: StateFlow<Boolean> = MutableStateFlow(false)
    override fun installTaken() = Unit
}
