package app.albayt.feature.account

import app.albayt.core.common.Problem
import app.albayt.core.live.Announcement
import app.albayt.core.live.AnnouncementRefusal
import app.albayt.core.live.HouseRefusal
import app.albayt.core.live.Role
import app.albayt.core.live.TellingRefusal
import app.albayt.core.live.announcementAsKept
import app.albayt.core.live.announcementRefusal
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/**
 * «الإذاعة والإعلان» (design v10 O8): the radio's one station, which comes with the app (ADR 0052), and the
 * announcement line.
 *
 * - [closed]: the page is not this person's to see, in the rules' own reason. Nothing else of it is drawn.
 * - [kept] is the line as the service last said it, null while it has not; [text] is what the field holds.
 * - [saving], the line is on its way; [failed] is why it could not be asked, and [refused] the rules' reason.
 * - [asking]: the one question before the line is sent to the phones is up. [telling], it is on its way;
 *   [tellFailed] and [tellRefused] are why it was not sent.
 * - [lastSent] is when a line was last sent, and [nextFrom] from when another may be, while that is still to come.
 *   Both are null where the service does not say.
 */
data class AirUiState(
    val closed: HouseRefusal? = null,
    val fetching: Fetching = Fetching.Under,
    val kept: Announcement? = null,
    val text: String = "",
    val saving: Boolean = false,
    val failed: Problem? = null,
    val refused: AnnouncementRefusal? = null,
    val asking: Boolean = false,
    val telling: Boolean = false,
    val tellFailed: Problem? = null,
    val tellRefused: TellingRefusal? = null,
    val lastSent: ChangeTime? = null,
    val nextFrom: ChangeTime? = null,
) : UiState {
    val shown: Boolean get() = kept?.shown == true

    /** The field says something else than what is kept: «احفظ» is there. */
    val changed: Boolean get() = kept != null && announcementAsKept(text) != kept.text

    /** Why the words in the field would not be kept as the switch stands, by the service's own rules. */
    val wouldRefuse: AnnouncementRefusal? get() = announcementRefusal(Role.Owner, text, shown)

    val maySave: Boolean get() = changed && !busy && wouldRefuse == null

    /** Something is on its way: nothing else is asked meanwhile. */
    val busy: Boolean get() = saving || telling

    /** The line everyone sees is what the field says. */
    private val asSeen: Boolean get() = kept?.line != null && !changed

    /** «أرسله إشعارًا» is there: the line is shown as it stands in the field, and was not sent. */
    val tellable: Boolean get() = asSeen && kept?.told == false

    /** And it can be pressed: nothing is on its way, and no line was sent within the day. */
    val mayTell: Boolean get() = tellable && !busy && nextFrom == null

    /** The line that is shown was sent to the phones. */
    val told: Boolean get() = asSeen && kept?.told == true
}

sealed interface AirIntent : UiIntent {
    data object Back : AirIntent

    /** The page came to the front. */
    data object Shown : AirIntent
    data object Retry : AirIntent
    data class Typed(val text: String) : AirIntent

    /** «أظهر السطر»: the switch, which takes the words in the field with it. */
    data class Show(val shown: Boolean) : AirIntent

    /** «احفظ», or the keyboard's own key. */
    data object Save : AirIntent

    /** «أعد المحاولة»: what could not be asked, again. */
    data object RetryChange : AirIntent

    /** «أرسله إشعارًا»: the one question comes first. */
    data object Tell : AirIntent

    /** «أرسله», the question's yes; and «أعد المحاولة» after a sending that failed. */
    data object TellNow : AirIntent
    data object CloseTelling : AirIntent
}

sealed interface AirEffect : UiEffect {
    data object Back : AirEffect
}
