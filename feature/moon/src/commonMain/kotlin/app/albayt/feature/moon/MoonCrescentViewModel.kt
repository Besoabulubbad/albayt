package app.albayt.feature.moon

import app.albayt.core.common.DispatcherProvider
import app.albayt.core.domain.ChosenMoment
import app.albayt.core.domain.CityChoice
import app.albayt.core.domain.GetMoonRoad
import app.albayt.core.domain.GetMoonWithSun
import app.albayt.core.domain.GetNextCrescent
import app.albayt.core.domain.GetNotableMoments
import app.albayt.core.domain.MomentReminderTime
import app.albayt.core.domain.MomentsAhead
import app.albayt.core.domain.MoonReminderKind
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.withContext
import kotlin.time.Instant

class MoonCrescentViewModel(
    private val getCrescent: GetNextCrescent,
    private val choice: CityChoice,
    private val reminding: MoonReminding,
    private val dispatchers: DispatcherProvider,
) : ScreenViewModel<MoonCrescentUiState, MoonCrescentIntent, MoonPageEffect>(MoonCrescentUiState()) {

    init {
        launch {
            choice.city.collectLatest { city ->
                val crescent = city?.let { withContext(dispatchers.default) { getCrescent(it) } }
                setState {
                    copy(
                        crescent = crescent,
                        unavailable = crescent == null,
                        noNights = city != null && crescent == null,
                    )
                }
            }
        }
        if (reminding.supported) {
            launch {
                reminding.choices.collect { setState { copy(remind = MoonReminderKind.Crescent in it.kinds) } }
            }
        }
    }

    override fun handle(intent: MoonCrescentIntent) {
        when (intent) {
            MoonCrescentIntent.Back -> sendEffect(MoonPageEffect.Back)
            is MoonCrescentIntent.Remind ->
                write { reminding.set(MoonReminderKind.Crescent, intent.on) }
        }
    }
}

class MoonMomentsViewModel(
    private val getMoments: GetNotableMoments,
    private val choice: CityChoice,
    private val reminding: MoonReminding,
    private val reminderTime: MomentReminderTime,
    private val dispatchers: DispatcherProvider,
) : ScreenViewModel<MoonMomentsUiState, MoonMomentsIntent, MoonPageEffect>(MoonMomentsUiState()) {

    init {
        launch {
            choice.city.collectLatest { city ->
                val moments = city?.let { withContext(dispatchers.default) { getMoments(it) } }
                val bells = if (moments != null && reminding.supported) {
                    withContext(dispatchers.default) { bellsOf(moments) }
                } else {
                    emptyMap()
                }
                setState { copy(moments = moments, unavailable = moments == null, bells = bells) }
            }
        }
        if (reminding.supported) {
            launch {
                reminding.choices.collect { choices ->
                    val rung = choices.moments.map { it.key }.toSet()
                    setState { copy(rung = rung) }
                }
            }
        }
    }

    override fun handle(intent: MoonMomentsIntent) {
        when (intent) {
            MoonMomentsIntent.Back -> sendEffect(MoonPageEffect.Back)
            is MoonMomentsIntent.Bell -> ring(intent)
        }
    }

    /**
     * When each row's reminder would be said, for the rows whose reminder is still ahead: a moment of the night
     * that has begun has no bell, since its reminder is that night's sunset.
     */
    private fun bellsOf(ahead: MomentsAhead): Map<String, Instant> = momentRows(ahead.moments)
        .associate { row -> row.key to reminderTime(ahead.city, row.moments.first()) }
        .filterValues { it > ahead.asOf }

    private fun ring(bell: MoonMomentsIntent.Bell) {
        val at = currentState.bells[bell.key] ?: return
        write {
            if (bell.on) {
                reminding.choose(ChosenMoment(bell.key, at, bell.title, bell.text))
            } else {
                reminding.drop(bell.key)
            }
        }
    }
}

class MoonSunViewModel(
    private val getSun: GetMoonWithSun,
    private val choice: CityChoice,
    private val dispatchers: DispatcherProvider,
) : ScreenViewModel<MoonSunUiState, MoonPageIntent, MoonPageEffect>(MoonSunUiState()) {

    init {
        launch {
            choice.city.collectLatest { city ->
                val sun = city?.let { withContext(dispatchers.default) { getSun(it) } }
                setState { copy(sun = sun, unavailable = sun == null, noNights = city != null && sun == null) }
            }
        }
    }

    override fun handle(intent: MoonPageIntent) = when (intent) {
        MoonPageIntent.Back -> sendEffect(MoonPageEffect.Back)
    }
}

class MoonWhyViewModel(
    private val getRoad: GetMoonRoad,
    private val choice: CityChoice,
    private val dispatchers: DispatcherProvider,
) : ScreenViewModel<MoonWhyUiState, MoonPageIntent, MoonPageEffect>(MoonWhyUiState()) {

    init {
        launch {
            choice.city.collectLatest { city ->
                val road = city?.let { withContext(dispatchers.default) { getRoad(it) } }
                setState { copy(road = road, unavailable = road == null) }
            }
        }
    }

    override fun handle(intent: MoonPageIntent) = when (intent) {
        MoonPageIntent.Back -> sendEffect(MoonPageEffect.Back)
    }
}
