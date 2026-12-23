package app.qurancommunity.core.designsystem.icon

import androidx.compose.ui.unit.LayoutDirection
import kotlin.test.Test
import kotlin.test.assertEquals

/** Directional icons mirror in the other direction; media icons, search, volume and repeat never do (ICONS.md). */
class AppIconTest {

    @Test
    fun `exactly_the_directional_icons_mirror_and_each_is_drawn_for_one_direction`() {
        assertEquals(
            setOf(AppIcon.Back, AppIcon.Forward),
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
    fun `only_the_meanings_design_v8_draws_alike_share_a_drawable`() {
        val shared = AppIcon.entries.groupBy { it.resource }.filterValues { it.size > 1 }.values
            .map { it.toSet() }.toSet()
        assertEquals(
            setOf(
                setOf(AppIcon.TabDhikr, AppIcon.ThemeDark), // moon
                setOf(AppIcon.TabCommunity, AppIcon.Reply), // message-circle
                setOf(AppIcon.SectionDiyaa, AppIcon.ThemeLight), // sun
                setOf(AppIcon.TabSettings, AppIcon.Account), // circle-user
            ),
            shared,
        )
    }
}
