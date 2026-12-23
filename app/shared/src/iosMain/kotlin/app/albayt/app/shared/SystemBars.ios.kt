package app.albayt.app.shared

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import app.albayt.core.domain.Appearance
import platform.UIKit.UIApplication
import platform.UIKit.UIUserInterfaceStyle
import platform.UIKit.UIWindow

/**
 * On iPhone the window is told which side the person chose; the status bar and the system's own sheets follow it.
 * «حسب الجهاز» gives the choice back to the phone.
 */
@Composable
internal actual fun SystemBars(appearance: Appearance, dark: Boolean) {
    LaunchedEffect(appearance) {
        val style = when (appearance) {
            Appearance.System -> UIUserInterfaceStyle.UIUserInterfaceStyleUnspecified
            Appearance.Light -> UIUserInterfaceStyle.UIUserInterfaceStyleLight
            Appearance.Dark -> UIUserInterfaceStyle.UIUserInterfaceStyleDark
        }
        UIApplication.sharedApplication.windows.forEach { (it as? UIWindow)?.overrideUserInterfaceStyle = style }
    }
}
