package app.albayt.app.shared.film

import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Takes the frames of each phone of the main page's moving pictures ([Film]), one phone and one look at a time: the
 * real app over the real Quran ([FilmedPhone]). It runs only for `tooling/face/film.sh`, which names the folder they
 * go to in FILMS, the pictures it is for in FILM, and the fonts that are never in the repository: the printed page's
 * in QPC_WOFF_DIR and the surahs' names' in SURAH_NAMES_WOFF. FILM_AT names some moments, to look at them alone.
 * Every other run of the tests leaves it out.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = FilmedPhone.WINDOW)
class FilmsOfTheApp(private val film: String, private val phone: String, private val look: String) {

    @get:Rule
    val compose = createEmptyComposeRule()

    @Test
    fun frames() {
        val folder = filmsFolder()
        val taken = Film.valueOf(film)
        assumeTrue("FILMS names no folder, or FILM another picture", folder != null && taken.isAskedFor())
        val of = listOf(taken.first, taken.second).single { it.folder == phone }
        val filmed = FilmedPhone(
            compose,
            File(folder, "${taken.folder}/$look/$phone"),
            look == DARK,
            of.moment,
            of.zone,
        )
        filmed.open(of.pages)
        try {
            of.before(filmed)
            filmed.film(taken.length, of.script)
        } finally {
            filmed.close()
        }
    }

    internal companion object {
        const val LIGHT = "light"
        const val DARK = "dark"

        fun filmsFolder() = System.getenv("FILMS")?.takeIf { it.isNotBlank() }?.let(::File)

        fun Film.isAskedFor() = System.getenv("FILM").let { it.isNullOrBlank() || folder in it.split(' ') }

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0} {1} {2}")
        fun phones(): List<Array<Any>> = Film.entries.flatMap { film ->
            listOf(film.first, film.second).flatMap { phone ->
                listOf(LIGHT, DARK).map { arrayOf<Any>(film.name, phone.folder, it) }
            }
        }
    }
}
