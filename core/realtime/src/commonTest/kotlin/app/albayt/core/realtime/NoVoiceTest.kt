package app.albayt.core.realtime

import app.albayt.core.common.Cause
import app.albayt.core.live.LiveId
import app.albayt.core.live.Moment
import kotlinx.coroutines.test.runTest
import org.koin.dsl.koinApplication
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame

/**
 * The voice of a build that has none (docs/specs/realtime.md, "The voice"): it is in no room, and a request that
 * arrives all the same is the app's own fault, said as one.
 */
class NoVoiceTest {

    private val pass = VoicePass(VoiceRoom.OfLive(LiveId("live")), word = "a-pass-nobody-may-read", Moment(1))

    @Test
    fun `the default binding has no voice, whatever is bound as the service`() {
        val alone = koinApplication { modules(realtimeModule) }.koin
        assertSame<Voice>(NoVoice, alone.get<Voice>())
        // And such a build holds no voice library to name on «مصادر النص والصوت».
        assertFalse(alone.get<VoiceLibrary>().held)
        // A service bound after it, real or the stand-in, says nothing of the voice: it stays as it was.
        val withStandIn = koinApplication { modules(realtimeModule, standInModule()) }.koin
        assertSame<Voice>(NoVoice, withStandIn.get<Voice>())
        val withService = koinApplication { modules(realtimeModule, serviceModule { NoService }) }.koin
        assertSame<Voice>(NoVoice, withService.get<Voice>())
    }

    @Test
    fun `with no voice the phone is in no room and every request is the app's own fault`() = runTest {
        assertEquals(VoiceState.Left, NoVoice.state.value)
        assertEquals(Answer.Failed(Cause.Unexpected), NoVoice.join(pass))
        assertEquals(Answer.Failed(Cause.Unexpected), NoVoice.openMicrophone())
        NoVoice.closeMicrophone()
        NoVoice.leave()
        assertEquals(VoiceState.Left, NoVoice.state.value)
    }

    @Test
    fun `a pass never prints its word`() {
        assertFalse("a-pass-nobody-may-read" in pass.toString())
        assertFalse("a-pass-nobody-may-read" in VoiceState.Joining(pass.room).toString())
        assertFalse("a-pass-nobody-may-read" in PassState.Given(pass).toString())
    }
}
