package app.albayt.core.realtime

import app.albayt.core.common.DispatcherProvider
import app.albayt.core.live.Moment
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.StandInHouse
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.core.module.Module
import org.koin.core.scope.Scope
import org.koin.dsl.module
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * Koin module: the seam, bound to nothing. This is what every build has unless it says otherwise, so a published
 * build has no session, no schedule and no live (docs/specs/realtime.md, "What is bound").
 *
 * A screen asks for the area it needs ([Session], [Schedule], ...), never for [Realtime] and never for what is
 * behind it.
 *
 * The sound of a room is bound here too, to nothing ([NoVoice]). It is not an area of the service: the build that
 * holds the voice library and was given a voice server's address binds it after this, from that library's own
 * module (docs/specs/realtime.md, "The voice").
 */
val realtimeModule: Module = module {
    single<Realtime> { NoService }
    single<Voice> { NoVoice }
    single<VoiceLibrary> { VoiceLibrary.None }
    areas()
}

/**
 * A real service in place of [NoService]: [service] is everything of the seam as a build that has one answers it.
 * It is given after [realtimeModule], whose binding it takes the place of, from the module that owns the service's
 * library (docs/specs/realtime.md, "What is bound").
 */
fun serviceModule(service: Scope.() -> Realtime): Module = module {
    single<Realtime> { service() }
    areas()
}

/**
 * The stand-in in place of the service, for a test and for a developer's build, and for nothing that is handed
 * out: [phone] is this phone in [house]. It is given after [realtimeModule], whose binding it takes the place of.
 */
fun standInModule(house: StandInHouse = StandInHouse(), phone: String = "this-phone"): Module = module {
    single { house }
    single<Realtime> { house.phone(phone) }
    areas()
}

/**
 * The stand-in as a developer's build binds it (docs/specs/realtime.md, "The stand-in in a developer's build"), so
 * that the screens of an account can be walked on a phone before any service exists. It is called from the debug
 * build's own source and from nowhere else: no build that is handed out holds a line that calls it.
 *
 * - Google signs in a person who has no account yet: a first sign-in, which asks for a name (A4b).
 * - Apple signs in one of the house's people, who has a name, a picture and a role: the one [asked] for by their
 *   name in the cast ("fatima" for an owner, "sara" for a member with no role), or the moderator.
 * - Two members have already asked to recite (ADR 0054), one of them with a line in the conversation, so that an
 *   owner and a «مشرف أول» have requests to answer. A build that signs in one of the two has only the other's.
 * - Every request waits a moment, so that what a screen shows while it is asked can be seen.
 * - Its first moment is [startMs], the phone's own in milliseconds since 1970, so that a live's day and hour read as
 *   they would on that phone; with none given it is the stand-in's own first moment.
 * - Time passes by itself, a second at a time. Its schedule starts with three lives to come; after a minute the
 *   first of them, the scripted one, plays by itself, a step every twenty seconds: about to begin, on air with
 *   people in it, a break, the reciter away and back, and its end (the last, about five minutes after the app
 *   starts). So ذِكر and the main page can be seen in each of those states without a second phone.
 * - What is heard of its live comes from a trial's own voice server, which has its own names: the house says none,
 *   and the page takes a voice it hears while the live is recited for the reciter's.
 * - Nothing is kept: the house is in memory, and ends with the app's process.
 */
fun developerStandInModule(asked: String, startMs: Long? = null): Module {
    val house = StandInHouse(startMs?.let(::Moment) ?: StandInHouse.START)
    house.slow = DEVELOPER_SLOW
    house.namesVoices = false
    val one = Cast.everyone.firstOrNull { it.id.value == asked } ?: Cast.moderator
    if (one != Cast.nour) house.withRequest(Cast.nour, DEVELOPER_REQUEST, listOf("السلام عليكم"))
    if (one != Cast.layla) house.withRequest(Cast.layla, DEVELOPER_REQUEST.copy(wouldRecite = "سورة الكهف ، كل جمعة"))
    house.phone(DEVELOPER_PHONE)
        .holds(Cast.newcomer, SignInProvider.Google)
        .holds(one.identity, SignInProvider.Apple)
    return module {
        includes(standInModule(house, DEVELOPER_PHONE))
        // Made when the app starts, and never asked for: it is what lets the house's time pass.
        single(createdAtStart = true) {
            DeveloperTime(house, CoroutineScope(SupervisorJob() + get<DispatcherProvider>().default))
        }
    }
}

/** The stand-in's time in a developer's build: it passes by itself, and the scripted live plays through it. */
internal class DeveloperTime(house: StandInHouse, scope: CoroutineScope) {
    init {
        scope.launch { house.keepTime() }
        scope.launch { house.play(DEVELOPER_HOLD, DEVELOPER_STEP) }
    }
}

private const val DEVELOPER_PHONE = "this-phone"

/** What a member of a developer's build has written to ask to recite. Nobody's words: a made-up request. */
private val DEVELOPER_REQUEST = RequestForm(
    wouldRecite = "جزء عم ، لمن يبدأ الحفظ",
    lookingFor = "أن أتلو لمن يستمع ويتابع في مصحفه",
    recitedBefore = "في حلقة الحي ، كل أسبوع",
    suitableTimes = "مساء الجمعة والسبت ، بعد العشاء",
    timeZone = "Asia/Amman",
)
private val DEVELOPER_SLOW = 600.milliseconds

/** How long the scripted live stays "to come" in a developer's build, and how long each of its steps is shown. */
private val DEVELOPER_HOLD = 60.seconds
private val DEVELOPER_STEP = 20.seconds

private fun Module.areas() {
    single<Session> { get<Realtime>().session }
    single<OwnAccount> { get<Realtime>().account }
    single<House> { get<Realtime>().house }
    single<Schedule> { get<Realtime>().schedule }
    single<RecitingRequests> { get<Realtime>().requests }
    single<Lives> { get<Realtime>().lives }
    single<VoiceDoor> { get<Realtime>().voice }
    single<Notices> { get<Realtime>().notices }
}
