package app.albayt.feature.live

import app.albayt.core.platform.NetworkInfo
import app.albayt.core.platform.PhoneCalls
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/** What the phone itself takes a listener's open microphone for, apart from the live and its sound. */
enum class Taken {
    /** It rings, or a call is under way. */
    ByACall,

    /**
     * It has no connection. The voice library says so only once it has tried to return for a while (ten seconds,
     * `RTCEngine.RESUME_WINDOW_MS`, 2.32.0), and until then the microphone would look open to a person nobody hears.
     */
    ByNoConnection,
}

/** What takes a microphone now, or null. It is asked only while one is open. */
class WhatTakesAMicrophone(private val calls: PhoneCalls, private val network: NetworkInfo) {
    val now: Flow<Taken?>
        get() = combine(calls.calling, network.connected) { calling, connected ->
            when {
                calling -> Taken.ByACall
                !connected -> Taken.ByNoConnection
                else -> null
            }
        }.distinctUntilChanged()
}
