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
import app.albayt.core.designsystem.resources.brand_mark
import app.albayt.core.designsystem.resources.ic_alarm_clock
import app.albayt.core.designsystem.resources.ic_arrow_left_right
import app.albayt.core.designsystem.resources.ic_arrow_right
import app.albayt.core.designsystem.resources.ic_audio_lines
import app.albayt.core.designsystem.resources.ic_ban
import app.albayt.core.designsystem.resources.ic_bell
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
import app.albayt.core.designsystem.resources.ic_chevrons_up_down
import app.albayt.core.designsystem.resources.ic_circle_alert
import app.albayt.core.designsystem.resources.ic_clock
import app.albayt.core.designsystem.resources.ic_copy
import app.albayt.core.designsystem.resources.ic_download
import app.albayt.core.designsystem.resources.ic_ear
import app.albayt.core.designsystem.resources.ic_ellipsis
import app.albayt.core.designsystem.resources.ic_ellipsis_vertical
import app.albayt.core.designsystem.resources.ic_equal_approximately
import app.albayt.core.designsystem.resources.ic_external_link
import app.albayt.core.designsystem.resources.ic_eye
import app.albayt.core.designsystem.resources.ic_film
import app.albayt.core.designsystem.resources.ic_flag
import app.albayt.core.designsystem.resources.ic_frame
import app.albayt.core.designsystem.resources.ic_hand
import app.albayt.core.designsystem.resources.ic_headphones
import app.albayt.core.designsystem.resources.ic_history
import app.albayt.core.designsystem.resources.ic_info
import app.albayt.core.designsystem.resources.ic_layers
import app.albayt.core.designsystem.resources.ic_lightbulb
import app.albayt.core.designsystem.resources.ic_link_2
import app.albayt.core.designsystem.resources.ic_list
import app.albayt.core.designsystem.resources.ic_list_ordered
import app.albayt.core.designsystem.resources.ic_lock
import app.albayt.core.designsystem.resources.ic_log_out
import app.albayt.core.designsystem.resources.ic_map_pin
import app.albayt.core.designsystem.resources.ic_message_circle
import app.albayt.core.designsystem.resources.ic_message_circle_question
import app.albayt.core.designsystem.resources.ic_message_square_off
import app.albayt.core.designsystem.resources.ic_mic
import app.albayt.core.designsystem.resources.ic_mic_off
import app.albayt.core.designsystem.resources.ic_minus
import app.albayt.core.designsystem.resources.ic_pause
import app.albayt.core.designsystem.resources.ic_pen_line
import app.albayt.core.designsystem.resources.ic_pencil
import app.albayt.core.designsystem.resources.ic_play
import app.albayt.core.designsystem.resources.ic_plus
import app.albayt.core.designsystem.resources.ic_pointer
import app.albayt.core.designsystem.resources.ic_radio
import app.albayt.core.designsystem.resources.ic_repeat
import app.albayt.core.designsystem.resources.ic_repeat_1
import app.albayt.core.designsystem.resources.ic_reply
import app.albayt.core.designsystem.resources.ic_scale
import app.albayt.core.designsystem.resources.ic_search
import app.albayt.core.designsystem.resources.ic_send
import app.albayt.core.designsystem.resources.ic_settings
import app.albayt.core.designsystem.resources.ic_share_2
import app.albayt.core.designsystem.resources.ic_shield
import app.albayt.core.designsystem.resources.ic_skip_back
import app.albayt.core.designsystem.resources.ic_skip_forward
import app.albayt.core.designsystem.resources.ic_sliders_horizontal
import app.albayt.core.designsystem.resources.ic_sprout
import app.albayt.core.designsystem.resources.ic_square
import app.albayt.core.designsystem.resources.ic_sun
import app.albayt.core.designsystem.resources.ic_sun_dawn
import app.albayt.core.designsystem.resources.ic_sun_evening
import app.albayt.core.designsystem.resources.ic_sun_morning
import app.albayt.core.designsystem.resources.ic_target
import app.albayt.core.designsystem.resources.ic_text_quote
import app.albayt.core.designsystem.resources.ic_thumbs_down
import app.albayt.core.designsystem.resources.ic_thumbs_up
import app.albayt.core.designsystem.resources.ic_thumbs_up_filled
import app.albayt.core.designsystem.resources.ic_timer
import app.albayt.core.designsystem.resources.ic_trash_2
import app.albayt.core.designsystem.resources.ic_type
import app.albayt.core.designsystem.resources.ic_user
import app.albayt.core.designsystem.resources.ic_users
import app.albayt.core.designsystem.resources.ic_volume_2
import app.albayt.core.designsystem.resources.ic_wallpaper
import app.albayt.core.designsystem.resources.ic_x
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/**
 * Every icon the app uses, by meaning (design/v10/ICONS.md: Lucide only, stroke 1.75). An icon is here while a screen
 * uses it or that file lists it; the others left with the designs that drew them. A directional icon records the
 * direction it is drawn for ([drawnFor]) and is mirrored in the other one, so it stays right when English arrives
 * (ADR 0014):
 * [Back] is `arrow-right`, drawn for Arabic (it points right = back) and mirrored in English. Media icons, search and
 * repeat never mirror; previous and next keep their right-to-left order, unmirrored
 * (docs/guides/copy-and-accessibility.md §2).
 */
enum class AppIcon(internal val resource: DrawableResource, internal val drawnFor: LayoutDirection? = null) {
    // Navigation and direction
    Back(Res.drawable.ic_arrow_right, drawnFor = LayoutDirection.Rtl),
    Forward(Res.drawable.ic_chevron_left, drawnFor = LayoutDirection.Rtl), // a row that opens something
    Expand(Res.drawable.ic_chevron_down),
    Collapse(Res.drawable.ic_chevron_up),
    Close(Res.drawable.ic_x),
    Around(Res.drawable.ic_chevrons_up_down), // «السياق»: the ayahs around a place (Q8, C5)
    More(Res.drawable.ic_ellipsis),
    Menu(Res.drawable.ic_ellipsis_vertical), // the ⋮ of a bar: what belongs to the screen
    OpenExternal(Res.drawable.ic_external_link, drawnFor = LayoutDirection.Ltr),

    // The main page (H1): its places, a locked place, and a person
    Quran(Res.drawable.ic_book_open),
    OnAir(Res.drawable.ic_radio),
    Diyaa(Res.drawable.ic_sun),
    Furqan(Res.drawable.ic_scale),
    Locked(Res.drawable.ic_lock),
    Person(Res.drawable.ic_user),

    // Settings, reminders and the way to offline listening
    Settings(Res.drawable.ic_settings),
    Reminders(Res.drawable.ic_bell),
    MushafAndListening(Res.drawable.ic_book_open_text),

    // Mushaf and ayah
    Index(Res.drawable.ic_list),
    Search(Res.drawable.ic_search),
    SearchOptions(Res.drawable.ic_sliders_horizontal),
    Reflect(Res.drawable.ic_lightbulb), // the line that says what the search did
    Save(Res.drawable.ic_bookmark),
    Saved(Res.drawable.ic_bookmark_check_filled),
    Share(Res.drawable.ic_share_2),
    Copy(Res.drawable.ic_copy),
    Collection(Res.drawable.ic_layers), // one of the person's collections of ayahs (Q3d)
    Word(Res.drawable.ic_type), // a word a study gathers from (Q9)
    WordsTogether(Res.drawable.ic_link_2), // «كلمتان معًا» (Q7a)
    Phrase(Res.drawable.ic_text_quote, drawnFor = LayoutDirection.Ltr), // «عبارة كما هي» (Q7a)
    Compare(Res.drawable.ic_arrow_left_right), // «قارن كلمتين» (Q1c, Q7a). Its arrows point both ways: never mirrored
    Alike(Res.drawable.ic_equal_approximately), // «الآيات المتشابهة» (Q1c)
    Study(Res.drawable.ic_sprout), // «ادرس» (Q3b)
    PlaceByPlace(Res.drawable.ic_list_ordered), // «موضعًا موضعًا» (C1). Never mirrored: it holds digits
    Note(Res.drawable.ic_pen_line), // a person's note on an ayah (Q3b, Q1c)
    Question(Res.drawable.ic_pencil), // a study's question, changed (Q9)
    Finding(Res.drawable.ic_text_quote, drawnFor = LayoutDirection.Ltr), // what a person concluded (Q9c, Q8c)
    Wordings(Res.drawable.ic_history), // the wordings a finding had (Q9d). A clock: never mirrored

    // Listening
    Play(Res.drawable.ic_play), // media play never mirrors; only chevrons and arrows do
    Pause(Res.drawable.ic_pause),
    Previous(Res.drawable.ic_skip_forward), // right-to-left order, never mirrored
    Next(Res.drawable.ic_skip_back),
    Repeat(Res.drawable.ic_repeat),
    RepeatOne(Res.drawable.ic_repeat_1),
    Reciter(Res.drawable.ic_mic),
    SleepTimer(Res.drawable.ic_timer),
    Download(Res.drawable.ic_download),
    DailyReading(Res.drawable.ic_sun), // «تلاوة اليوم»: its card on the ذِكر page (W2c)
    SunDawn(Res.drawable.ic_sun_dawn), // «الفجر»: the sun under the horizon, its light over it. Never mirrored
    SunMorning(Res.drawable.ic_sun_morning), // «الصباح»: the sun just over the horizon
    SunEvening(Res.drawable.ic_sun_evening), // «المساء»: the sun touching the horizon
    Alarm(Res.drawable.ic_alarm_clock), // a recitation that calls as an alarm, and the alarm's own settings (T1, T4)
    AlarmSound(Res.drawable.ic_volume_2), // the alarm's sound (T4): drawn as the board draws it, never mirrored
    Adjust(Res.drawable.ic_sliders_horizontal), // the settings of one thing: «أوقات التلاوة» (T1, T3)

    // Asking, the chat and its reports (the live, stage 5)
    Ask(Res.drawable.ic_message_circle_question),
    Chat(Res.drawable.ic_message_circle), // the chat of a live (S3d, L3i, L4d)
    Block(Res.drawable.ic_ban), // see no more of a person's messages (L4e)
    Nudge(Res.drawable.ic_pointer), // a moderator tells the reciter of a mistake (M1, M2)
    Report(Res.drawable.ic_flag),
    Reply(Res.drawable.ic_reply, drawnFor = LayoutDirection.Ltr), // «ردّ»: it turns back the way the words came from
    Like(Res.drawable.ic_thumbs_up), // «أعجبني», of a message of the chat
    Liked(Res.drawable.ic_thumbs_up_filled), // the same once it is one's own: drawn filled, so not by colour alone
    Dislike(Res.drawable.ic_thumbs_down), // «لم يعجبني», in a message's menu
    ChatOff(Res.drawable.ic_message_square_off), // stop a person's writing until the live ends (M6)
    MicOpen(Res.drawable.ic_mic), // a person's microphone is open: the mark on their circle (L3c, S5)
    MicClosed(Res.drawable.ic_mic_off), // and closed
    Listeners(Res.drawable.ic_users), // how many are listening: the live's card (W2), and the stage
    Hand(Res.drawable.ic_hand), // ask to join the live (L3a)
    Stop(Res.drawable.ic_square), // stop what is heard of a live (W2d, W2e)
    Listening(Res.drawable.ic_ear), // who listens, and listening (M3, S2)
    Headset(Res.drawable.ic_headphones), // what a reciter speaks into (S2)
    Send(Res.drawable.ic_send, drawnFor = LayoutDirection.Ltr),

    // Moon and place
    Location(Res.drawable.ic_map_pin),
    Here(Res.drawable.ic_target), // where something is now: the moon in the sky (H4)
    Calendar(Res.drawable.ic_calendar), // the month, night by night (H5)
    Watch(Res.drawable.ic_eye), // what to look for: the next crescent (H6)
    Moments(Res.drawable.ic_clock), // moments ahead: the moon's notable ones (H10)
    WithSun(Res.drawable.ic_sun), // the moon read against the sun (H8)
    Why(Res.drawable.ic_info), // why something is so: why the moon changes (H9)
    Earlier(Res.drawable.ic_chevron_right, drawnFor = LayoutDirection.Rtl), // the month before
    Later(Res.drawable.ic_chevron_left, drawnFor = LayoutDirection.Rtl), // the month after

    // The account, lists and states
    ThemeLight(Res.drawable.ic_sun),
    Wallpaper(Res.drawable.ic_wallpaper), // «الخلفيات» (A3b), and the way to them from a widget's settings (G8)
    SignOut(Res.drawable.ic_log_out, drawnFor = LayoutDirection.Ltr),

    // Verses as a video (V1, V2)
    Clip(Res.drawable.ic_film),
    ClipShape(Res.drawable.ic_frame), // «المقاس»
    ClipFollow(Res.drawable.ic_audio_lines), // «تتبّع الصوت»
    Mark(Res.drawable.brand_mark), // the house's own mark, beside a switch about its name (V2)

    Delete(Res.drawable.ic_trash_2),
    Add(Res.drawable.ic_plus),
    Remove(Res.drawable.ic_minus),
    Done(Res.drawable.ic_check),
    Pending(Res.drawable.ic_clock),
    Warning(Res.drawable.ic_circle_alert),
    Info(Res.drawable.ic_info),
    Rules(Res.drawable.ic_shield), // «قواعد البيت» (A1, A8)
    House(Res.drawable.ic_shield), // «إدارة البيت», the row on top of الإعدادات (O1)
    People(Res.drawable.ic_users), // «الحسابات والأدوار» (O2)
    Record(Res.drawable.ic_clock), // «سجل التغييرات» (O2): what was changed, and when
    Order(Res.drawable.ic_list), // a row's place in its list (O7)
    Edit(Res.drawable.ic_pen_line), // change what a row says (O7)
}

/**
 * Draws [icon] at [size] in [tint], the colour of the text role beside it. An icon-only control must pass an Arabic
 * [contentDescription] (docs/guides/copy-and-accessibility.md §4); a decorative icon passes `null`.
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
