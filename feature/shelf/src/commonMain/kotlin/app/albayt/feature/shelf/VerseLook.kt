package app.albayt.feature.shelf

import app.albayt.core.designsystem.component.PageFontFamilies
import app.albayt.core.model.PageFont
import app.albayt.core.model.TextForm

/** How the shelf's pages draw their verses: the [form] the person chose, and the page fonts of the printed form. */
internal class VerseLook(val form: TextForm, val pageFonts: Map<Int, PageFont>, val families: PageFontFamilies)
