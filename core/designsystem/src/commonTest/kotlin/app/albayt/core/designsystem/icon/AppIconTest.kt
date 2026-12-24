package app.albayt.core.designsystem.icon

import androidx.compose.ui.unit.LayoutDirection
import kotlin.test.Test
import kotlin.test.assertEquals

/** Directional icons mirror in the other direction; media icons, search, volume and repeat never do (ICONS.md). */
class AppIconTest {

    @Test
    fun `exactly_the_directional_icons_mirror_and_each_is_drawn_for_one_direction`() {
        assertEquals(
            // The arrows between the moon's months point the way time runs in Arabic: right is earlier.
            setOf(AppIcon.Back, AppIcon.Forward, AppIcon.Earlier, AppIcon.Later),
            AppIcon.entries.filter { it.drawnFor == LayoutDirection.Rtl }.toSet(),
        )
        assertEquals(
            setOf(AppIcon.OpenExternal, AppIcon.PlayFromHere, AppIcon.Send, AppIcon.SignOut),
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
            AppIcon.ListenToWord,
        )
        assertEquals(emptySet(), never.filter { it.drawnFor != null }.toSet())
    }

    @Test
    fun `only_the_meanings_the_design_draws_alike_share_a_drawable`() {
        val shared = AppIcon.entries.groupBy { it.resource }.filterValues { it.size > 1 }.values
            .map { it.toSet() }.toSet()
        assertEquals(
            setOf(
                setOf(AppIcon.Diyaa, AppIcon.ThemeLight, AppIcon.WithSun), // sun
                setOf(AppIcon.Info, AppIcon.Why), // info: a quiet note, and why the moon changes
                setOf(AppIcon.Forward, AppIcon.Later), // chevron-left: opens the next place, and the month after
                setOf(AppIcon.Moments, AppIcon.Pending), // clock: a time, and the moon's notable moments
            ),
            shared,
        )
    }
}
