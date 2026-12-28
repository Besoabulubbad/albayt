package app.albayt.core.voice

import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Bundle
import android.os.ParcelFileDescriptor
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.livekit.android.LiveKit
import io.livekit.android.room.Room
import io.livekit.android.util.LKLog
import io.livekit.android.util.LoggingLevel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * A room closed while the library is making its connection. The worst moment there is: a network came back, the library
 * takes the connection up again by itself, and the server has just answered it. Closed there, the library now and then
 * goes on with a connection that is no more, and the app ends, in native code. And the moment in which the voice closes
 * one by its own rule: the library says that it gives the connection up and makes another (docs/specs/realtime.md,
 * "The way back", with what this trial showed of both).
 *
 * It is no proof for every change: it is run by hand, by `tooling/voice-trial/module.ts closing`, on each new version
 * of the library. The script reads how far it came, since a process that ended says nothing.
 */
@RunWith(AndroidJUnit4::class)
class ClosingOnADeviceTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val asked: Bundle = InstrumentationRegistry.getArguments()
    private val address = requireNotNull(VoiceAddress.of(asked.getString("url") ?: error("run it through module.ts")))

    private val pass get() = requireNotNull(asked.getString("pass"))
    private val times get() = requireNotNull(asked.getString("times")).toInt()

    private fun shell(command: String) =
        ParcelFileDescriptor.AutoCloseInputStream(instrumentation.uiAutomation.executeShellCommand(command))
            .use { it.readBytes() }

    private val connectivity = instrumentation.targetContext.getSystemService(ConnectivityManager::class.java)
    private val asksForIt = object : ConnectivityManager.NetworkCallback() {}

    /**
     * Another network of the phone's goes and comes, while the one in use stays. It is all the library waits for: a
     * network that comes after one was lost has it take its connection up again.
     */
    private fun otherNetwork(isThere: Boolean) = shell("svc data ${if (isThere) "enable" else "disable"}")

    /** The mobile network beside Wi-Fi is there, and told of to an app, only while somebody asks for it. */
    @Before
    fun askForTheOtherNetwork() {
        otherNetwork(isThere = true)
        val mobile = NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_CELLULAR)
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build()
        connectivity.requestNetwork(mobile, asksForIt)
    }

    private fun report(what: String, value: Any?) =
        instrumentation.sendStatus(0, Bundle().apply { putString("trial", "$what=$value") })

    @After
    fun back() {
        otherNetwork(isThere = true)
        connectivity.unregisterNetworkCallback(asksForIt)
        LiveKit.loggingLevel = LoggingLevel.OFF
        LKLog.logger = LKLog.defaultLogger
    }

    /** As the voice's rules answer that word (`RoomVoice.cut`): the microphone first, and then the room. */
    @Test
    fun aRoomClosedAsTheLibraryGivesItUpEndsNothing(): Unit = runBlocking {
        var met = 0
        repeat(times) { nth ->
            val engine = entered(pass)
            assertEquals(MicrophoneSending.Sent, engine.openMicrophone())
            engine.letThrough()
            delay(Random.nextInt(ONE_SECOND).milliseconds)
            // The server tells the phone to leave and to come back on a connection made anew.
            engine.room.sendSimulateScenario(Room.SimulateScenario.SERVER_LEAVE_FULL_RECONNECT)
            if (withTimeoutOrNull(BACK_WITHIN) { engine.events.first { it == EngineEvent.Cut } } != null) met++
            engine.closeMicrophone()
            engine.close()
            delay(AFTER)
            report("closed", "${nth + 1}")
            report("just_then", met)
        }
    }

    @Test
    fun aRoomClosedJustAsTheServerAnsweredEndsNothing(): Unit = runBlocking {
        var met = 0
        LiveKit.loggingLevel = LoggingLevel.VERBOSE
        repeat(times) { nth ->
            val engine = entered(pass)
            assertEquals(MicrophoneSending.Sent, engine.openMicrophone())
            // Each time by the other of the two: on the way it speaks by, or on the one it hears by.
            val word = WORDS[nth % WORDS.size]
            val answered = CompletableDeferred<Unit>()
            LKLog.logger = object : LKLog.Logger {
                override fun log(priority: LoggingLevel, t: Throwable?, message: String) {
                    if (message.startsWith(word)) answered.complete(Unit)
                }
            }
            // The library also sends its own counts once a second: no closing is to fall on them by the clock.
            delay(Random.nextInt(ONE_SECOND).milliseconds)
            otherNetwork(isThere = false)
            delay(GONE_FOR)
            otherNetwork(isThere = true)
            if (withTimeoutOrNull(BACK_WITHIN) { answered.await() } != null) met++
            // The library puts it into the connection now, for some milliseconds: any of them may be the one.
            delay((nth / WORDS.size % SPREAD).milliseconds)
            engine.close()
            // What would end the app does so now.
            delay(AFTER)
            report("closed", "${nth + 1}")
            report("just_then", met)
        }
    }

    /** In the room, at the first try or a later one. */
    private suspend fun entered(pass: String): LiveKitEngine {
        repeat(TRIES) {
            val engine = LiveKitEngine(instrumentation.targetContext)
            if (engine.join(address, pass) is JoinResult.In) return engine
            engine.close()
            delay(AFTER)
        }
        error("the room could not be entered")
    }

    private companion object {
        const val TRIES = 10

        /** The library's own words, as it is handed what the server says of a connection (`RTCEngine`, 2.32.0). */
        val WORDS = listOf("received server answer", "received server offer")
        const val SPREAD = 24
        const val ONE_SECOND = 1000
        val GONE_FOR = 500.milliseconds
        val BACK_WITHIN = 8.seconds
        val AFTER = 500.milliseconds
    }
}
