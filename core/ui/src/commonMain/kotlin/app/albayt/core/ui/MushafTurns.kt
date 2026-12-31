package app.albayt.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

/**
 * Whether a pager over the Mushaf's pages is laid out against the page it stands in. The next page of a Mushaf is to
 * the left of this one in every language of the app; a pager puts it where a line of the app's own words goes on.
 */
@Composable
fun mushafTurnsAgainstTheWords(): Boolean = LocalLayoutDirection.current == LayoutDirection.Ltr
