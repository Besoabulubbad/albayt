package app.albayt.core.domain

import app.albayt.core.data.PreferencesRepository
import app.albayt.core.model.TextForm
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlin.math.abs

/** «المظهر» in الإعدادات: as the phone, or always light or always dark. */
enum class Appearance { System, Light, Dark }

/**
 * What الإعدادات changes in how the whole app looks (design v10 A3): the appearance, the text size, and the form of
 * Quran text outside the Mushaf's page ([TextForm], ADR 0050).
 */
data class Look(
    val appearance: Appearance = Appearance.System,
    val textScale: Float = TextSteps.first(),
    val textForm: TextForm = TextForm.Printed,
)

/**
 * The steps of «حجم الخط» (design v10 A3): 100, 115, 130, 150, 175 and 200%. The size in use is the phone's own scale
 * times the step, and the two together never pass 200%; the theme holds that limit.
 */
val TextSteps: List<Float> = listOf(1f, 1.15f, 1.3f, 1.5f, 1.75f, 2f)

/**
 * The app's own settings, kept on the device (design v10 A3): the appearance, the text size, the form of Quran text
 * outside the page, and whether the person takes early versions (ADR 0043). They are never sent anywhere.
 */
class AppSettings(private val preferences: PreferencesRepository) {

    /**
     * «عرض الآيات وأسماء السور»: [TextForm.Printed] until the person chooses another, and for a kept value that is
     * no choice.
     */
    val textForm: Flow<TextForm> = preferences.observe(TEXT_FORM).map { saved ->
        TextForm.entries.firstOrNull { it.name == saved } ?: TextForm.Printed
    }

    val look: Flow<Look> =
        combine(preferences.observe(APPEARANCE), preferences.observe(TEXT_SCALE), textForm) { mode, scale, form ->
            Look(
                appearance = Appearance.entries.firstOrNull { it.name == mode } ?: Appearance.System,
                textScale = step(scale?.toFloatOrNull()),
                textForm = form,
            )
        }

    suspend fun setTextForm(form: TextForm) = preferences.put(TEXT_FORM, form.name)

    /** «النسخ المبكرة»: off until the person turns it on. */
    val earlyVersions: Flow<Boolean> = preferences.observe(EARLY_VERSIONS).map { it == ON }

    /**
     * Whether the app has, by itself, asked for leave to notify of its updates. It asks once, the first time «حدّث»
     * is pressed; after that the leave is the person's to give in the phone's settings.
     */
    val updateLeaveAsked: Flow<Boolean> = preferences.observe(UPDATE_LEAVE_ASKED).map { it == ON }

    suspend fun setUpdateLeaveAsked() = preferences.put(UPDATE_LEAVE_ASKED, ON)

    /**
     * «تحديثات البيت», the switch in الإعدادات (the answers, round 4, point 6): whether the person wants to be told
     * of a new version and of an update that is done. Null until they choose: the app then tells them wherever the
     * phone lets it, as it did before the switch. Off is theirs, and the app tells of nothing by itself; on is
     * theirs too, and is how the page knows that a phone which refuses was asked to tell.
     */
    val updateNotices: Flow<Boolean?> = preferences.observe(UPDATE_NOTICES).map { kept ->
        when (kept) {
            ON -> true
            OFF -> false
            else -> null
        }
    }

    suspend fun setUpdateNotices(on: Boolean) = preferences.put(UPDATE_NOTICES, if (on) ON else OFF)

    /**
     * Whether the app has, by itself, asked for leave to notify of what happens to the person's account (ADR 0054).
     * It asks once, when the first request to recite is sent, which is the first thing an answer comes to; after
     * that the leave is asked for only where the person presses «اسمح».
     */
    val accountLeaveAsked: Flow<Boolean> = preferences.observe(ACCOUNT_LEAVE_ASKED).map { it == ON }

    suspend fun setAccountLeaveAsked() = preferences.put(ACCOUNT_LEAVE_ASKED, ON)

    /**
     * Whether the app has, by itself, asked for leave to show a download in the phone's notifications: once, at the
     * first download. After that the row in «التنزيلات» is the way.
     */
    val downloadsLeaveAsked: Flow<Boolean> = preferences.observe(DOWNLOADS_LEAVE_ASKED).map { it == ON }

    suspend fun setDownloadsLeaveAsked() = preferences.put(DOWNLOADS_LEAVE_ASKED, ON)

    /**
     * Whether the main page has said, once, that the moon's reminders the person asked for do not reach them, since
     * the phone does not let the app notify (docs/specs/errors.md, I11). Taken back when the phone lets it again,
     * so that a later refusal is said once too.
     */
    val silentRemindersSaid: Flow<Boolean> = preferences.observe(SILENT_REMINDERS_SAID).map { it == ON }

    suspend fun setSilentRemindersSaid(said: Boolean) =
        if (said) preferences.put(SILENT_REMINDERS_SAID, ON) else preferences.remove(SILENT_REMINDERS_SAID)

    /**
     * Whether this phone has said, once, how a message of a live's chat is answered («اضغط مطولًا على رسالة لتردّ
     * عليها.», design v10 L4a): the first time a person sees an open chat on it, and never again.
     */
    val replyHintShown: Flow<Boolean> = preferences.observe(REPLY_HINT_SHOWN).map { it == ON }

    suspend fun setReplyHintShown() = preferences.put(REPLY_HINT_SHOWN, ON)

    suspend fun setAppearance(appearance: Appearance) = preferences.put(APPEARANCE, appearance.name)

    suspend fun setEarlyVersions(on: Boolean) =
        if (on) preferences.put(EARLY_VERSIONS, ON) else preferences.remove(EARLY_VERSIONS)

    /** Keeps the step nearest to [scale], so a value that is not a step is never stored. */
    suspend fun setTextScale(scale: Float) = preferences.put(TEXT_SCALE, step(scale).toString())

    private fun step(scale: Float?): Float =
        if (scale == null) TextSteps.first() else TextSteps.minBy { abs(it - scale) }

    private companion object {
        const val APPEARANCE = "app.appearance"
        const val TEXT_SCALE = "app.textScale"
        const val TEXT_FORM = "app.textForm"
        const val EARLY_VERSIONS = "app.earlyVersions"
        const val UPDATE_LEAVE_ASKED = "app.updateLeaveAsked"
        const val UPDATE_NOTICES = "app.updateNotices"
        const val DOWNLOADS_LEAVE_ASKED = "app.downloadsLeaveAsked"
        const val SILENT_REMINDERS_SAID = "app.silentRemindersSaid"
        const val ACCOUNT_LEAVE_ASKED = "app.accountLeaveAsked"
        const val REPLY_HINT_SHOWN = "app.replyHintShown"
        const val ON = "on"
        const val OFF = "off"
    }
}
