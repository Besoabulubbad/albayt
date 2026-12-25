package app.albayt.feature.dhikr

import app.albayt.core.testing.SnapshotCase
import app.albayt.core.testing.SnapshotScreen

/**
 * The ذِكر page's frame (design v10 W2c's top, with the radio's card stopped) in the states it has: as it opens, and
 * with the line «قريبًا» that answers a press on the radio's card. Light and dark at 100, 130 and 200 %, also at
 * 320 dp; the page is also drawn on a phone on its side, where it scrolls under its top bar from large text, and on
 * a tablet, in the column (Z6).
 */
internal val dhikrSnapshots = listOf(
    SnapshotCase("dhikr", fullMatrix = true, screen = SnapshotScreen.Page) { DhikrScreen(DhikrUiState(), {}) },
    SnapshotCase("dhikr_soon") { DhikrScreen(DhikrUiState(soon = true), {}) },
)
