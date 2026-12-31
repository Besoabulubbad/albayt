package app.albayt.feature.quran

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import app.albayt.core.common.AppResult
import app.albayt.core.common.DefaultDispatcherProvider
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.designsystem.LocalTextForm
import app.albayt.core.designsystem.ThemeMode
import app.albayt.core.designsystem.preview.AppPreview
import app.albayt.core.designsystem.preview.PreviewVariant
import app.albayt.core.domain.GetQuranIndex
import app.albayt.core.localization.AppLanguage
import app.albayt.core.model.SurahNameFont
import app.albayt.core.model.TextForm
import app.albayt.core.quran.font.AndroidPageFontCache
import app.albayt.core.quran.font.PageFontStore
import app.albayt.core.quran.quranModule
import app.albayt.core.ui.ScreenState
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.test.assertTrue

/**
 * The index over the real Quran with the surah-names font on the device, in each form of «عرض الآيات وأسماء السور»
 * (ADR 0050), for people to look at: a surah's name in the Mushaf's hand in «رسم المصحف», and in ordinary letters in
 * the two text forms. The font is never in the repository (ADR 0013): the pictures are made only when
 * SURAH_NAMES_WOFF names its file, and are left in `build/real-results/`, never kept as pictures to compare with.
 *
 * It checks nothing but that each picture was made. That a name follows the form is checked by `IndexTest`.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class RealIndexPictures(private val form: TextForm, private val variant: PreviewVariant) {

    @get:Rule(order = 0)
    val device: ExternalResource = object : ExternalResource() {
        override fun before() = RuntimeEnvironment.setQualifiers("w${variant.widthDp}dp-h${HEIGHT}dp-port-xxhdpi")
    }

    @get:Rule(order = 1)
    val compose = createComposeRule()

    @OptIn(ExperimentalRoborazziApi::class)
    @Test
    fun picture() {
        val font = System.getenv("SURAH_NAMES_WOFF")?.takeIf { it.isNotBlank() }?.let(::File)
        assumeTrue("SURAH_NAMES_WOFF names no surah-names font", font != null)
        val state = index(checkNotNull(font))
        compose.setContent {
            Box(Modifier.testTag(TAG)) {
                AppPreview(variant) {
                    CompositionLocalProvider(LocalTextForm provides form) { QuranIndexScreen(state, {}) }
                }
            }
        }
        // By its whole path: a path that starts at this module is taken for one of the kept pictures.
        val picture = File("build/real-results/Q1_${form.name.lowercase()}_${variant.id}.png").absoluteFile
        compose.onNodeWithTag(TAG).captureRoboImage(
            file = picture,
            roborazziOptions = RoborazziOptions(taskType = RoborazziTaskType.Record),
        )
        assertTrue(picture.isFile, "the picture was made")
    }

    /** The index as the app builds it, with the surah-names font kept and made ready as a downloaded one is. */
    private fun index(font: File): QuranIndexUiState = runBlocking {
        val koin = koinApplication {
            modules(
                quranModule,
                module {
                    single<Context> { RuntimeEnvironment.getApplication() }
                    single<DispatcherProvider> { DefaultDispatcherProvider() }
                },
            )
        }.koin
        val index = (GetQuranIndex(koin.get(), koin.get())() as AppResult.Success).value
        check(koin.get<PageFontStore>().saveSurahNames(font.readBytes()) is AppResult.Success) { "the font is refused" }
        val ttf = checkNotNull(koin.get<AndroidPageFontCache>().surahNamesTtf())
        QuranIndexUiState(ScreenState.Content(index), surahNames = SurahNameFont(file = ttf.path))
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}[{1}]")
        fun pictures(): List<Array<Any>> = listOf(TextForm.Printed, TextForm.Bare).flatMap { form ->
            listOf(NARROW, PreviewVariant.WIDTH_DESIGN).flatMap { width ->
                listOf(1f, 2f).map { scale ->
                    arrayOf<Any>(form, PreviewVariant(AppLanguage.Arabic, ThemeMode.Light, scale, width))
                }
            }
        }

        private const val NARROW = 320
        private const val HEIGHT = 800
        private const val TAG = "real-index"
    }
}
