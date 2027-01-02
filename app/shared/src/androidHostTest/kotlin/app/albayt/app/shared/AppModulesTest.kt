package app.albayt.app.shared

import android.content.Context
import app.albayt.core.analytics.AnalyticsConsent
import app.albayt.core.analytics.ScreenName
import app.albayt.core.audio.RecitationDownloaders
import app.albayt.core.designsystem.wallpaper.Wallpaper
import app.albayt.core.domain.ClipsOffered
import app.albayt.core.domain.FirstAyahOfAPlace
import app.albayt.core.domain.PlaceWords
import app.albayt.core.domain.StudyDoor
import app.albayt.core.live.LiveId
import app.albayt.core.live.LiveNumbers
import app.albayt.core.model.ClipRun
import app.albayt.core.model.NotePlace
import app.albayt.core.navigation.MushafKey
import app.albayt.core.navigation.SearchDoor
import app.albayt.core.navigation.StudyAyahKey
import app.albayt.core.navigation.StudyBesideKey
import app.albayt.core.navigation.StudyFoundKey
import app.albayt.core.navigation.StudyWalkKey
import app.albayt.core.realtime.NoService
import app.albayt.core.realtime.Realtime
import app.albayt.core.realtime.Schedule
import app.albayt.core.realtime.ScheduleState
import app.albayt.core.realtime.Session
import app.albayt.core.realtime.SessionState
import app.albayt.feature.account.AccountViewModel
import app.albayt.feature.account.WallpaperViewModel
import app.albayt.feature.account.WallpapersViewModel
import app.albayt.feature.account.WidgetsOutside
import app.albayt.feature.clip.ClipViewModel
import app.albayt.feature.dhikr.LivePlanViewModel
import app.albayt.feature.dhikr.ScheduleViewModel
import app.albayt.feature.live.LiveViewModel
import app.albayt.feature.live.ReciteViewModel
import app.albayt.feature.mushaf.MushafViewModel
import app.albayt.feature.quran.SearchViewModel
import app.albayt.feature.shelf.FindingAyahsViewModel
import app.albayt.feature.shelf.FindingViewModel
import app.albayt.feature.shelf.NoteViewModel
import app.albayt.feature.shelf.RootNoteViewModel
import app.albayt.feature.study.AyahStudyViewModel
import app.albayt.feature.study.BesideViewModel
import app.albayt.feature.study.CompareViewModel
import app.albayt.feature.study.ConditionsViewModel
import app.albayt.feature.study.FoundViewModel
import app.albayt.feature.study.WalkViewModel
import app.albayt.feature.study.WordStudyViewModel
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.koin.test.verify.definition
import org.koin.test.verify.injectedParameters
import org.koin.test.verify.verify
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

/** The Koin graph has no holes: every definition's dependencies are declared in [appModules] (Koin `verify()`). */
class AppModulesTest {

    @Test
    fun `every dependency in the graph is declared`() {
        // The application Context is registered by app:android at start-up, not by a module.
        module { includes(appModules) }.verify(
            // Analytics takes its initial consent as a defaulted enum, not a definition.
            // The recitation player is given its own scope and tick by its module, not by definitions.
            // The recitation's HTTP client picks its platform engine itself.
            // The lives' schedule keeps its own minute's beat, a defaulted flow and not a definition.
            extraTypes = listOf(
                Context::class,
                AnalyticsConsent::class,
                CoroutineScope::class,
                Long::class,
                HttpClientEngine::class,
                HttpClientConfig::class,
                Flow::class,
            ),
            // Search takes its query, the screen that opened it and the place words from its route (parametersOf).
            injections = injectedParameters(
                definition<SearchViewModel>(String::class, SearchDoor::class, PlaceWords::class),
                // The reader takes the key it opens with.
                definition<MushafViewModel>(MushafKey::class),
                // A note's page takes the place its note is at.
                definition<NoteViewModel>(NotePlace::class),
                // حسابي takes whether the sheet of the sign-in is open over it, which its key says.
                definition<AccountViewModel>(Boolean::class),
                // The wallpapers take the ground they open at, and one of them its page. Where the phone has widgets of
                // the app, they take those too; the iPhone has none yet, so the module may be without them.
                definition<WallpapersViewModel>(String::class, WidgetsOutside::class),
                definition<WallpaperViewModel>(Wallpaper::class, WidgetsOutside::class),
                // Whether «دراسة» is open is the build's own word, not a definition.
                definition<StudyDoor>(Boolean::class),
                definition<RecitationDownloaders>(Map::class), // one for each reciter
                definition<ClipsOffered>(Boolean::class),
                // A finding's page takes its study and itself, as the page that gives it ayahs does; a root's note, the
                // root.
                definition<FindingViewModel>(String::class),
                definition<FindingAyahsViewModel>(String::class),
                definition<RootNoteViewModel>(String::class),
                // The pages of «دراسة» take what is studied; the three ways to them may be in a build without them.
                definition<AyahStudyViewModel>(StudyAyahKey::class),
                definition<ClipViewModel>(ClipRun::class),
                definition<WordStudyViewModel>(String::class),
                definition<BesideViewModel>(StudyBesideKey::class),
                definition<WalkViewModel>(StudyWalkKey::class),
                definition<ConditionsViewModel>(String::class, PlaceWords::class),
                definition<FoundViewModel>(StudyFoundKey::class),
                // Two words compared may be opened with a kept search of them, or with none.
                definition<CompareViewModel>(String::class),
                // ذِكر's live part and the page of every live take the screen whose dead ends they count.
                definition<ScheduleViewModel>(ScreenName::class),
                // The page that sets a live takes the live whose page it is, or none, and the rules' own numbers.
                definition<LivePlanViewModel>(LiveId::class, LiveNumbers::class),
                // A live's own page takes the live it enters.
                definition<LiveViewModel>(LiveId::class),
                // And the ayah that somebody names in it is read by the words of a place, which come with the page.
                definition<FirstAyahOfAPlace>(PlaceWords::class),
                // And the reciter's page the live it begins, or returns to.
                definition<ReciteViewModel>(LiveId::class),
            ),
        )
    }

    /**
     * "The app says only what is true of its build" (ADR 0048; the map of stage 5, point 29). The app's own modules
     * bind the seam to the service to nothing: nobody is signed in, no way to sign in is offered, and there is no
     * schedule. A build shows an account or a live only when it brings a service of its own after these modules.
     */
    @Test
    fun `the app as it is published has no session at all`() {
        // Nothing is made but what is asked for: the rest of the app needs a phone under it.
        val app = koinApplication(createEagerInstances = false) { modules(appModules) }.koin
        assertSame<Realtime>(NoService, app.get<Realtime>())
        assertEquals(SessionState.SignedOut(offered = emptySet()), app.get<Session>().state.value)
        assertEquals(ScheduleState.NotHere, app.get<Schedule>().state.value)
    }
}
