package app.albayt.core.designsystem.icon

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import app.albayt.core.designsystem.resources.Res
import app.albayt.core.designsystem.resources.ic_arrow_right
import app.albayt.core.designsystem.resources.ic_bell
import app.albayt.core.designsystem.resources.ic_bell_ring
import app.albayt.core.designsystem.resources.ic_book_open
import app.albayt.core.designsystem.resources.ic_book_open_text
import app.albayt.core.designsystem.resources.ic_bookmark
import app.albayt.core.designsystem.resources.ic_bookmark_check_filled
import app.albayt.core.designsystem.resources.ic_calendar
import app.albayt.core.designsystem.resources.ic_check
import app.albayt.core.designsystem.resources.ic_chevron_down
import app.albayt.core.designsystem.resources.ic_chevron_left
import app.albayt.core.designsystem.resources.ic_chevron_right
import app.albayt.core.designsystem.resources.ic_chevron_up
import app.albayt.core.designsystem.resources.ic_circle_alert
import app.albayt.core.designsystem.resources.ic_circle_check
import app.albayt.core.designsystem.resources.ic_circle_user
import app.albayt.core.designsystem.resources.ic_circle_x
import app.albayt.core.designsystem.resources.ic_clock
import app.albayt.core.designsystem.resources.ic_compass
import app.albayt.core.designsystem.resources.ic_copy
import app.albayt.core.designsystem.resources.ic_download
import app.albayt.core.designsystem.resources.ic_ellipsis
import app.albayt.core.designsystem.resources.ic_external_link
import app.albayt.core.designsystem.resources.ic_eye
import app.albayt.core.designsystem.resources.ic_flag
import app.albayt.core.designsystem.resources.ic_folder
import app.albayt.core.designsystem.resources.ic_gauge
import app.albayt.core.designsystem.resources.ic_grip_vertical
import app.albayt.core.designsystem.resources.ic_heart
import app.albayt.core.designsystem.resources.ic_image
import app.albayt.core.designsystem.resources.ic_info
import app.albayt.core.designsystem.resources.ic_lightbulb
import app.albayt.core.designsystem.resources.ic_list
import app.albayt.core.designsystem.resources.ic_list_start
import app.albayt.core.designsystem.resources.ic_lock
import app.albayt.core.designsystem.resources.ic_log_out
import app.albayt.core.designsystem.resources.ic_map_pin
import app.albayt.core.designsystem.resources.ic_maximize
import app.albayt.core.designsystem.resources.ic_message_circle
import app.albayt.core.designsystem.resources.ic_message_circle_question
import app.albayt.core.designsystem.resources.ic_mic
import app.albayt.core.designsystem.resources.ic_minimize
import app.albayt.core.designsystem.resources.ic_minus
import app.albayt.core.designsystem.resources.ic_monitor
import app.albayt.core.designsystem.resources.ic_moon
import app.albayt.core.designsystem.resources.ic_pause
import app.albayt.core.designsystem.resources.ic_pencil
import app.albayt.core.designsystem.resources.ic_play
import app.albayt.core.designsystem.resources.ic_plus
import app.albayt.core.designsystem.resources.ic_quote
import app.albayt.core.designsystem.resources.ic_radio
import app.albayt.core.designsystem.resources.ic_refresh_cw
import app.albayt.core.designsystem.resources.ic_repeat
import app.albayt.core.designsystem.resources.ic_repeat_1
import app.albayt.core.designsystem.resources.ic_scale
import app.albayt.core.designsystem.resources.ic_search
import app.albayt.core.designsystem.resources.ic_search_x
import app.albayt.core.designsystem.resources.ic_send
import app.albayt.core.designsystem.resources.ic_settings
import app.albayt.core.designsystem.resources.ic_share_2
import app.albayt.core.designsystem.resources.ic_shield_check
import app.albayt.core.designsystem.resources.ic_skip_back
import app.albayt.core.designsystem.resources.ic_skip_forward
import app.albayt.core.designsystem.resources.ic_sliders_horizontal
import app.albayt.core.designsystem.resources.ic_sparkles
import app.albayt.core.designsystem.resources.ic_sun
import app.albayt.core.designsystem.resources.ic_sun_moon
import app.albayt.core.designsystem.resources.ic_sunrise
import app.albayt.core.designsystem.resources.ic_sunset
import app.albayt.core.designsystem.resources.ic_target
import app.albayt.core.designsystem.resources.ic_timer
import app.albayt.core.designsystem.resources.ic_trash_2
import app.albayt.core.designsystem.resources.ic_user
import app.albayt.core.designsystem.resources.ic_user_round
import app.albayt.core.designsystem.resources.ic_users_round
import app.albayt.core.designsystem.resources.ic_video
import app.albayt.core.designsystem.resources.ic_volume_2
import app.albayt.core.designsystem.resources.ic_wifi_off
import app.albayt.core.designsystem.resources.ic_x
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/**
 * Every icon the app uses, by meaning (design/v10/ICONS.md: Lucide only, stroke 1.75). A directional icon records the
 * direction it is drawn for ([drawnFor]) and is mirrored in the other one, so it stays right when English arrives
 * (ADR 0014):
 * [Back] is `arrow-right`, drawn for Arabic (it points right = back) and mirrored in English. Media icons, search,
 * volume and repeat never mirror; previous and next keep their right-to-left order, unmirrored (ICONS.md).
 */
enum class AppIcon(internal val resource: DrawableResource, internal val drawnFor: LayoutDirection? = null) {
    // Navigation and direction
    Back(Res.drawable.ic_arrow_right, drawnFor = LayoutDirection.Rtl),
    Forward(Res.drawable.ic_chevron_left, drawnFor = LayoutDirection.Rtl), // a row that opens something
    Expand(Res.drawable.ic_chevron_down),
    Collapse(Res.drawable.ic_chevron_up),
    Close(Res.drawable.ic_x),
    More(Res.drawable.ic_ellipsis),
    Reorder(Res.drawable.ic_grip_vertical),
    FullScreen(Res.drawable.ic_maximize),
    ExitFullScreen(Res.drawable.ic_minimize),
    OpenExternal(Res.drawable.ic_external_link, drawnFor = LayoutDirection.Ltr),

    // The main page (H1): its places, a locked place, and a person
    Quran(Res.drawable.ic_book_open),
    OnAir(Res.drawable.ic_radio),
    Diyaa(Res.drawable.ic_sun),
    Furqan(Res.drawable.ic_scale),
    Locked(Res.drawable.ic_lock),
    Person(Res.drawable.ic_user),

    // Home and hubs
    Profile(Res.drawable.ic_user_round),
    Settings(Res.drawable.ic_settings),
    Reminders(Res.drawable.ic_bell),
    ReminderSet(Res.drawable.ic_bell_ring),

    MushafAndListening(Res.drawable.ic_book_open_text),
    Community(Res.drawable.ic_users_round),
    Collections(Res.drawable.ic_folder),

    // Mushaf, ayah and study
    Index(Res.drawable.ic_list),
    Search(Res.drawable.ic_search),
    SearchOptions(Res.drawable.ic_sliders_horizontal),
    NoResults(Res.drawable.ic_search_x),
    Save(Res.drawable.ic_bookmark),
    Saved(Res.drawable.ic_bookmark_check_filled),
    Share(Res.drawable.ic_share_2),
    Copy(Res.drawable.ic_copy),
    Study(Res.drawable.ic_sparkles),

    // Listening
    Play(Res.drawable.ic_play), // media play never mirrors; only chevrons, arrows and skip do (DESIGN §7)
    Pause(Res.drawable.ic_pause),
    PlayFromHere(Res.drawable.ic_list_start, drawnFor = LayoutDirection.Ltr),
    Previous(Res.drawable.ic_skip_forward), // right-to-left order, never mirrored
    Next(Res.drawable.ic_skip_back),
    Repeat(Res.drawable.ic_repeat),
    RepeatOne(Res.drawable.ic_repeat_1),
    Reciter(Res.drawable.ic_mic),
    ListenToWord(Res.drawable.ic_volume_2),
    Speed(Res.drawable.ic_gauge),
    SleepTimer(Res.drawable.ic_timer),
    Download(Res.drawable.ic_download),

    // Community
    ShareVerse(Res.drawable.ic_quote),
    Ask(Res.drawable.ic_message_circle_question),
    Reflect(Res.drawable.ic_lightbulb),
    Like(Res.drawable.ic_heart),
    Reply(Res.drawable.ic_message_circle),
    Report(Res.drawable.ic_flag),
    Send(Res.drawable.ic_send, drawnFor = LayoutDirection.Ltr),
    Video(Res.drawable.ic_video),
    Moderators(Res.drawable.ic_shield_check),
    Photo(Res.drawable.ic_image),

    // Moon and place
    Moonrise(Res.drawable.ic_sunrise),
    Moonset(Res.drawable.ic_sunset),
    Direction(Res.drawable.ic_compass),
    Location(Res.drawable.ic_map_pin),
    Here(Res.drawable.ic_target), // where something is now: the moon in the sky (H4)
    Calendar(Res.drawable.ic_calendar), // the month, night by night (H5)
    Watch(Res.drawable.ic_eye), // what to look for: the next crescent (H6)
    Moments(Res.drawable.ic_clock), // moments ahead: the moon's notable ones (H10)
    WithSun(Res.drawable.ic_sun), // the moon read against the sun (H8)
    Why(Res.drawable.ic_info), // why something is so: why the moon changes (H9)
    Earlier(Res.drawable.ic_chevron_right, drawnFor = LayoutDirection.Rtl), // the month before
    Later(Res.drawable.ic_chevron_left, drawnFor = LayoutDirection.Rtl), // the month after

    // Settings and states
    ThemeLight(Res.drawable.ic_sun),
    ThemeDark(Res.drawable.ic_moon),
    ThemeSystem(Res.drawable.ic_monitor),
    SignOut(Res.drawable.ic_log_out, drawnFor = LayoutDirection.Ltr),
    Account(Res.drawable.ic_circle_user),
    Appearance(Res.drawable.ic_sun_moon),
    Edit(Res.drawable.ic_pencil),
    Delete(Res.drawable.ic_trash_2),
    Add(Res.drawable.ic_plus),
    Remove(Res.drawable.ic_minus),
    Done(Res.drawable.ic_check),
    Success(Res.drawable.ic_circle_check),
    Pending(Res.drawable.ic_clock),
    Warning(Res.drawable.ic_circle_alert),
    Error(Res.drawable.ic_circle_x),
    Info(Res.drawable.ic_info),
    Retry(Res.drawable.ic_refresh_cw),
    Offline(Res.drawable.ic_wifi_off),
}

/**
 * Draws [icon] at [size] in [tint] (DESIGN §7: colour from the text role beside it). An icon-only control must pass an
 * Arabic [contentDescription] (DESIGN §9); a decorative icon passes `null`.
 */
@Composable
fun Icon(icon: AppIcon, contentDescription: String?, tint: Color, size: Dp, modifier: Modifier = Modifier) {
    val mirror = icon.drawnFor != null && icon.drawnFor != LocalLayoutDirection.current
    Image(
        painter = painterResource(icon.resource),
        contentDescription = null,
        colorFilter = ColorFilter.tint(tint),
        modifier = modifier
            .size(size)
            .graphicsLayer { if (mirror) scaleX = -1f }
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                },
            ),
    )
}
