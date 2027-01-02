package app.albayt.app.shared

import android.content.Context
import app.albayt.core.clip.ClipSounds
import app.albayt.core.common.AppResult
import app.albayt.core.model.AyahKey
import app.albayt.core.model.ClipRun
import app.albayt.core.quran.QuranReader
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/**
 * The times of the recitation against the app's own Quran, word by word and over all of it (docs/testing/clips.md): a
 * word that had no time would never be lit, and a time without its word would light another.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ClipTableTest {

    @Before
    fun open() {
        startKoin { modules(appModules + module { single<Context> { RuntimeEnvironment.getApplication() } }) }
    }

    @After
    fun close() = stopKoin()

    @Test
    fun every_word_of_every_ayah_has_its_time() = runBlocking {
        val quran = GlobalContext.get().get<QuranReader>()
        val sounds = GlobalContext.get().get<ClipSounds>()
        var words = 0
        val wrong = mutableListOf<String>()
        for (surah in (quran.surahs() as AppResult.Success).value) {
            for (number in 1..surah.ayahCount) {
                val key = AyahKey(surah.number, number)
                val ayah = (quran.ayah(key) as AppResult.Success).value
                val places = ayah.words.filterNot { it.isAyahEnd }.map { it.position }
                val said = sounds.score(ClipRun(surah.number, number, number)).words
                words += places.size
                // The reciter says some words again: what he says for the first time is the ayah, in its order.
                if (said.map { it.place }.distinct() != places || said.any { it.ayah != number }) wrong += "$key"
            }
        }
        assertEquals(emptyList(), wrong)
        assertEquals(WORDS, words)
    }

    private companion object {
        const val WORDS = 77_432
    }
}
