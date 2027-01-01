package app.albayt.core.designsystem.icon

import androidx.compose.ui.unit.LayoutDirection
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Directional icons mirror in the other direction; media icons, search and repeat never do
 * (docs/guides/copy-and-accessibility.md §2).
 */
class AppIconTest {

    @Test
    fun `exactly_the_directional_icons_mirror_and_each_is_drawn_for_one_direction`() {
        assertEquals(
            // The arrows between the moon's months point the way time runs in Arabic: right is earlier.
            setOf(AppIcon.Back, AppIcon.Forward, AppIcon.Earlier, AppIcon.Later),
            AppIcon.entries.filter { it.drawnFor == LayoutDirection.Rtl }.toSet(),
        )
        assertEquals(
            setOf(
                AppIcon.Finding,
                AppIcon.OpenExternal,
                AppIcon.Phrase,
                AppIcon.Reply,
                AppIcon.Send,
                AppIcon.SignOut,
            ),
            AppIcon.entries.filter { it.drawnFor == LayoutDirection.Ltr }.toSet(),
        )
        val never = setOf(
            AppIcon.Play,
            AppIcon.Pause,
            AppIcon.Previous,
            AppIcon.Next,
            AppIcon.Repeat,
            AppIcon.RepeatOne,
            AppIcon.Search,
            AppIcon.PlaceByPlace,
            AppIcon.Wordings,
        )
        assertEquals(emptySet(), never.filter { it.drawnFor != null }.toSet())
    }

    @Test
    fun `only_the_meanings_the_design_draws_alike_share_a_drawable`() {
        val shared = AppIcon.entries.groupBy { it.resource }.filterValues { it.size > 1 }.values
            .map { it.toSet() }.toSet()
        assertEquals(
            setOf(
                setOf(AppIcon.Diyaa, AppIcon.ThemeLight, AppIcon.WithSun, AppIcon.DailyReading), // sun
                setOf(AppIcon.Info, AppIcon.Why), // info: a quiet note, and why the moon changes
                setOf(AppIcon.Forward, AppIcon.Later), // chevron-left: opens the next place, and the month after
                // clock: a time, the moon's notable moments, and the record of what was changed when
                setOf(AppIcon.Moments, AppIcon.Pending, AppIcon.Record),
                setOf(AppIcon.Reciter, AppIcon.MicOpen), // mic: the recitation, and a microphone that is open
                setOf(AppIcon.Rules, AppIcon.House), // shield: the rules, and the owner's page
                setOf(AppIcon.People, AppIcon.Listeners), // users: the accounts, and how many are listening
                setOf(AppIcon.Index, AppIcon.Order), // list: قُرآن's index, and a row's place in its list
                setOf(AppIcon.Phrase, AppIcon.Finding), // text-quote: words as they are, and a finding's
                setOf(AppIcon.Note, AppIcon.Edit), // pen-line: a note, and a row's words changed
                // sliders-horizontal: the search's options, and the settings of one thing («أوقات التلاوة»)
                setOf(AppIcon.SearchOptions, AppIcon.Adjust),
            ),
            shared,
        )
    }
}
