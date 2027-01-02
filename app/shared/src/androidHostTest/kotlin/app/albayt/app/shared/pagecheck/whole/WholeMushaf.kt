package app.albayt.app.shared.pagecheck.whole

import app.albayt.app.shared.pagecheck.Letters
import app.albayt.app.shared.pagecheck.PageCheck
import app.albayt.app.shared.pagecheck.ReciterPageCheck
import app.albayt.app.shared.pagecheck.Screen
import app.albayt.core.model.MushafPage
import org.junit.Before
import org.junit.Test
import org.robolectric.annotation.Config

/**
 * The whole run of the page check: all 604 pages on one screen, at the three text sizes, with no recitation and with
 * one under way, in the printed fonts and in the fallback. It takes minutes, so it runs only when asked for
 * (`-PpageCheck=true`, docs/testing/quran.md): the build leaves this whole package out of an ordinary check, and a
 * class of it that ran anyway would fail at once.
 */
internal abstract class WholeMushaf(private val screen: Screen) : PageCheck() {

    @Before
    fun asked() = askedFor()

    @Test
    fun every_page_in_its_printed_font() = check(screen, Letters.Printed, 1..MushafPage.COUNT)

    @Test
    fun every_page_in_the_fallback_font() = check(screen, Letters.Fallback, 1..MushafPage.COUNT)
}

@Config(qualifiers = Screen.NARROW)
internal class WholeMushafOnANarrowScreen : WholeMushaf(Screen.Narrow)

@Config(qualifiers = Screen.OWNER)
internal class WholeMushafOnTheOwnersPhone : WholeMushaf(Screen.Owner)

@Config(qualifiers = Screen.DESIGN)
internal class WholeMushafOnTheDesignScreen : WholeMushaf(Screen.Design)

@Config(qualifiers = Screen.COLUMN)
internal class WholeMushafOnAColumnWideScreen : WholeMushaf(Screen.Column)

@Config(qualifiers = Screen.ON_ITS_SIDE)
internal class WholeMushafOnAPhoneOnItsSide : WholeMushaf(Screen.OnItsSide)

/** The same for the page a live's reciter reads from, on the owner's own phone and on the narrowest. */
internal abstract class WholeMushafUnderALive(private val screen: Screen) : ReciterPageCheck() {

    @Before
    fun asked() = askedFor()

    @Test
    fun every_page_in_its_printed_font() = checkReciter(screen, Letters.Printed, 1..MushafPage.COUNT)

    @Test
    fun every_page_in_the_fallback_font() = checkReciter(screen, Letters.Fallback, 1..MushafPage.COUNT)
}

@Config(qualifiers = Screen.ZOOMED)
internal class WholeMushafUnderALiveOnTheOwnersPhone : WholeMushafUnderALive(Screen.Zoomed)

@Config(qualifiers = Screen.NARROW)
internal class WholeMushafUnderALiveOnANarrowScreen : WholeMushafUnderALive(Screen.Narrow)

private const val ASKED = "albayt.pageCheck"

internal fun askedFor() = check(System.getProperty(ASKED) == "true") {
    "The whole-Mushaf page check ran without -PpageCheck=true: the filter in app/shared/build.gradle.kts let it by."
}
