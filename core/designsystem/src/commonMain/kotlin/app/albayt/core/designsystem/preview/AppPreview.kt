package app.albayt.core.designsystem.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.LocalFrameDrawing
import app.albayt.core.designsystem.component.PageColumn
import kotlin.coroutines.EmptyCoroutineContext

/**
 * Renders [content] exactly as one [PreviewVariant]: theme and direction from [AppTheme], the font scale through
 * `LocalDensity`, the width as a hard constraint, on `bg`. Used by every preview and by the screenshot
 * runners, so previews and baselines are the same pixels.
 *
 * A variant with a height is a whole screen: [content] is a page, put in its column as the app's shell puts it
 * ([PageColumn]). [night] says the page is one of the always-dark ones, whose sides are dark with it; [wide], that
 * it is one the shell gives the whole width.
 */
@Composable
fun AppPreview(
    variant: PreviewVariant,
    night: Boolean = false,
    wide: Boolean = false,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, variant.fontScale),
        LocalFrameDrawing provides EmptyCoroutineContext,
    ) {
        AppTheme(mode = variant.theme, language = variant.language) {
            val height = variant.heightDp
            val room = if (height == null) Modifier else Modifier.height(height.dp)
            if (height == null || wide) {
                Box(Modifier.width(variant.widthDp.dp).then(room).background(AppTheme.colors.bg)) {
                    content()
                }
            } else {
                PageColumn(
                    modifier = Modifier.size(variant.widthDp.dp, height.dp).background(AppTheme.colors.bg),
                    night = night,
                    content = content,
                )
            }
        }
    }
}
