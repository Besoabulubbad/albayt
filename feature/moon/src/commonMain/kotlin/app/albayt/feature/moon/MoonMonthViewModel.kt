package app.albayt.feature.moon

import app.albayt.core.common.DispatcherProvider
import app.albayt.core.domain.CityChoice
import app.albayt.core.domain.GetMoonMonth
import app.albayt.core.domain.MonthCountChoice
import app.albayt.core.model.City
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import kotlin.time.Instant

class MoonMonthViewModel(
    private val getMonth: GetMoonMonth,
    private val choice: CityChoice,
    private val count: MonthCountChoice,
    private val dispatchers: DispatcherProvider,
) : ScreenViewModel<MoonMonthUiState, MoonMonthIntent, MoonMonthEffect>(MoonMonthUiState()) {

    private var city: City? = null
    private var reading: Job? = null

    init {
        // Another city, or another way to count the month (chosen on the page the row «بداية الشهر» opens), shows
        // the month now, counted anew.
        launch {
            combine(choice.city, count.count) { chosen, _ -> chosen }.collect { chosen ->
                city = chosen
                show(at = null)
            }
        }
    }

    override fun handle(intent: MoonMonthIntent) {
        when (intent) {
            MoonMonthIntent.Back -> sendEffect(MoonMonthEffect.Back)
            is MoonMonthIntent.Select -> setState {
                val nights = month?.nights ?: return@setState this
                copy(selected = intent.index.coerceIn(nights.indices))
            }
            MoonMonthIntent.Earlier -> currentState.month?.earlier?.let(::show)
            MoonMonthIntent.Later -> currentState.month?.later?.let(::show)
            MoonMonthIntent.OpenSettings -> sendEffect(MoonMonthEffect.OpenSettings)
        }
    }

    /** The month [at] falls in, or the month now: computed off the main thread, the newest asking wins. */
    private fun show(at: Instant?) {
        reading?.cancel()
        reading = launch {
            val month = city?.let { withContext(dispatchers.default) { getMonth(it, at) } }
            setState {
                if (month == null) {
                    copy(month = null, unavailable = true, noNights = city != null)
                } else {
                    // The card opens on tonight; in another month, on its first night.
                    copy(month = month, selected = (month.tonight ?: 1) - 1, unavailable = false, noNights = false)
                }
            }
        }
    }
}
