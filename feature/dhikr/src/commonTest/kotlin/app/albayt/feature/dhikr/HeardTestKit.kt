package app.albayt.feature.dhikr

import app.albayt.core.audio.SurahNames
import app.albayt.core.domain.LiveBeside
import app.albayt.core.domain.LiveTurn
import app.albayt.core.domain.liveSound
import app.albayt.core.realtime.Realtime
import app.albayt.core.realtime.Voice
import app.albayt.core.testing.FakeVoiceDoor
import app.albayt.core.testing.TestDispatcherProvider
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope

/**
 * A live heard beside the app as the app wires it, for the ViewModels' tests: the holder over the real sound of a
 * live, with [service]'s lives, a [voice] the test answers for (`NoVoice` for a build that has none), and the app's
 * one sound and its engine as [air]'s radio has them.
 */
internal fun TestScope.beside(voice: Voice, service: Realtime, air: OnAir): LiveBeside {
    val dispatchers = TestDispatcherProvider(StandardTestDispatcher(testScheduler))
    val sound = liveSound(voice, FakeVoiceDoor(), LiveTurn(air.one, air.engine), dispatchers)
    return LiveBeside(service.lives, sound, SurahNames { NAMES.getOrNull(it - 1) }, service.session, dispatchers)
}
