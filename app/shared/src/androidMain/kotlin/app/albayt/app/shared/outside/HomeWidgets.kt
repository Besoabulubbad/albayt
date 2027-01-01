package app.albayt.app.shared.outside

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import app.albayt.app.shared.WidgetDoor
import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.AnalyticsEvent
import app.albayt.core.analytics.RadioFrom
import app.albayt.core.analytics.WidgetCode
import app.albayt.core.analytics.WidgetLink
import app.albayt.core.common.underNet
import app.albayt.core.designsystem.wallpaper.WallpaperGround
import app.albayt.core.designsystem.widget.WidgetLook
import app.albayt.core.designsystem.widget.WidgetRoom
import app.albayt.core.designsystem.widget.drawnFor
import app.albayt.core.designsystem.widget.widgetRooms
import app.albayt.core.domain.Radio
import app.albayt.core.model.RadioState
import app.albayt.feature.account.WidgetsOutside
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** The widgets' part of the graph, which only Android has. */
val homeWidgetsModule: Module = module {
    factoryOf(::MoonOnTheHomeScreen)
    factoryOf(::HomeWidgetSays)
    factoryOf(::WidgetChoices)
    factory<WidgetsOutside> { WidgetsOnTheHomeScreen(get()) }
}

/** The three widgets of the home screen (design v10 G1, G2), and the room each has on the board. */
enum class HomeWidget(internal val usual: WidgetRoom) {
    Quran(WidgetRoom(width = 324f, height = 154f)),
    Radio(WidgetRoom(width = 154f, height = 154f)),
    Moon(WidgetRoom(width = 154f, height = 154f)),
}

/** What the app's Android shell declares for them: the provider of each, the app's window, and a widget's settings. */
class HomeWidgetParts(
    val providers: Map<HomeWidget, Class<out AppWidgetProvider>>,
    val window: Class<*>,
    val settings: Class<*>,
)

/**
 * Keeps the widgets on the home screen true (docs/specs/screens/outside.md, ADR 0065, ADR 0066).
 *
 * - **On events, never by a timer.** While the app's process lives, a widget is drawn again when what it says changes:
 *   the radio, the city, the last searches, the wallpaper. For what changes with the clock (the surah on air,
 *   moonrise, moonset, sunset, the moon's turning while it is up, a recitation's time, the end of «اليوم») one alarm
 *   is set for the next such moment, which wakes no phone: a sleeping phone shows nobody its home screen.
 * - **A widget that is not on the home screen costs nothing:** nothing is read, followed or set for it.
 */
object HomeWidgets : KoinComponent {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val followed = mutableMapOf<HomeWidget, Job>()

    /** One drawing at a time, so that an earlier state is never put over a later one. */
    private val drawing = HomeWidget.entries.associateWith { Mutex() }

    @Volatile
    private var parts: HomeWidgetParts? = null

    /** The app's process has started: the widgets on the home screen are followed from here on. */
    fun started(context: Context, parts: HomeWidgetParts) {
        this.parts = parts
        HomeWidget.entries.forEach { if (placed(context, it).isNotEmpty()) follow(context, it) }
    }

    /** Draws [widget] now, and follows what it says. Called when it is placed, resized, or its moment has come. */
    suspend fun refresh(context: Context, widget: HomeWidget) {
        follow(context, widget)
        underNet(twiceIsSafe = true) { draw(context.applicationContext, widget) }
    }

    /** The last [widget] left the home screen: it is no longer followed, and its next moment is not waited for. */
    fun removed(context: Context, widget: HomeWidget) {
        leave(widget)
        alarms(context).cancel(moment(context, widget))
    }

    /**
     * The dial was pressed while it showed [playing]. What it showed is what was meant: a widget left showing the
     * sound of a process that has ended is put right by a press, and does not begin the sound.
     */
    suspend fun dial(context: Context, playing: Boolean) {
        val radio = get<Radio>()
        if (playing) {
            radio.stop()
        } else {
            get<Analytics>().log(AnalyticsEvent.WidgetOpen(WidgetCode.Radio, WidgetLink.Play))
            radio.play(RadioFrom.Widget)
            // The press's own time lasts until the sound has come or has failed, so that the phone lets it begin.
            withTimeoutOrNull(PRESS_LASTS) { radio.state.first { it !is RadioState.Loading && it != RadioState.Off } }
        }
        refresh(context, HomeWidget.Radio)
    }

    /** The widget Android knows by [id]; null where it is none of ours. */
    fun of(context: Context, id: Int): HomeWidget? {
        val provider = AppWidgetManager.getInstance(context)?.getAppWidgetInfo(id)?.provider?.className
        return declared().providers.entries.firstOrNull { it.value.name == provider }?.key
    }

    /** Keeps how the person wants the widget [id], and draws it so. It is done whether or not its page waits for it. */
    internal fun choose(context: Context, widget: HomeWidget, id: Int, choice: WidgetChoice) {
        val app = context.applicationContext
        scope.launch {
            underNet(twiceIsSafe = true) {
                get<WidgetChoices>().keep(id, choice)
                refresh(app, widget)
            }
        }
    }

    internal suspend fun chosen(id: Int): WidgetChoice = get<WidgetChoices>().of(id)

    /**
     * [widget] as it is now, for a page to show it under each choice: over the phone's wallpaper, or over one that is
     * [bright] or is not.
     */
    internal suspend fun shown(context: Context, widget: HomeWidget, bright: Boolean? = null): DrawnWidget {
        val app = context.applicationContext
        val over = { bright ?: app.brightWallpaper() }
        return get<HomeWidgetSays>().draw(app, widget, HomeWidgetPresses(context, declared()), over)
    }

    /** The numbers of the [widget]s on the home screen; none before the app has declared them. */
    internal fun standing(context: Context, widget: HomeWidget): List<Int> =
        if (parts == null) emptyList() else placed(context, widget).toList()

    /** Keeps [look]'s colour and clearness for each of the [widget]s on the home screen, and draws them so. */
    internal suspend fun colour(context: Context, widget: HomeWidget, look: WidgetLook) {
        val choices = get<WidgetChoices>()
        standing(context, widget).forEach { id ->
            val choice = choices.of(id)
            choices.keep(id, choice.copy(look = look.copy(text = choice.look.text)))
        }
        refresh(context, widget)
    }

    /** The room the widget [id] has on the home screen, held as the phone is most. */
    internal fun roomOf(context: Context, widget: HomeWidget, id: Int): WidgetRoom =
        widgetRooms(AppWidgetManager.getInstance(context).getAppWidgetOptions(id), widget.usual).first()

    /** The widgets of these numbers left the home screen: what was chosen for them is not kept. */
    suspend fun forget(ids: IntArray) {
        underNet(twiceIsSafe = true) { ids.forEach { get<WidgetChoices>().forget(it) } }
    }

    /** The home screen was brought to another phone, where its widgets have other numbers. */
    suspend fun moved(from: IntArray, to: IntArray) {
        underNet(twiceIsSafe = false) { get<WidgetChoices>().moved(from.toList(), to.toList()) }
    }

    private fun follow(context: Context, widget: HomeWidget) {
        val app = context.applicationContext
        synchronized(followed) {
            if (followed[widget]?.isActive == true) return
            followed[widget] = scope.launch {
                underNet(twiceIsSafe = true) {
                    combine(get<HomeWidgetSays>().changes(widget), app.brightWallpapers(), ::Pair)
                        .collect { draw(app, widget) }
                }
            }
        }
    }

    /** Stops following [widget]. */
    private fun leave(widget: HomeWidget) = synchronized(followed) { followed.remove(widget)?.cancel() }

    private suspend fun draw(context: Context, widget: HomeWidget) {
        val placed = placed(context, widget)
        if (placed.isEmpty()) return
        drawing.getValue(widget).withLock {
            // Where it fails, the home screen keeps the drawing it has, and the next event draws it again. Drawing
            // twice is drawing the same.
            underNet(twiceIsSafe = true) {
                val drawn = get<HomeWidgetSays>().draw(context, widget, HomeWidgetPresses(context, declared()))
                val home = AppWidgetManager.getInstance(context)
                placed.forEach { id ->
                    val choice = chosen(id)
                    val rooms = widgetRooms(home.getAppWidgetOptions(id), widget.usual)
                    home.updateAppWidget(id, drawnFor(rooms) { room -> drawn.views(id, choice, room) })
                }
                drawn.until?.let { await(context, widget, it) }
            }
        }
    }

    /**
     * Has [widget] drawn again at [until]: on the minute where the person gave the leave for exact alarms (ADR 0062),
     * else within the ten minutes that are the least Android grants. Left to its own choice Android took an hour, and
     * the radio's widget would name a surah that had long ended (found on the emulator, 31 December 2026).
     */
    @SuppressLint("MissingPermission") // asked for just above
    private fun await(context: Context, widget: HomeWidget, until: Instant) {
        val alarms = alarms(context)
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()
        val (at, press) = until.toEpochMilliseconds() to moment(context, widget)
        if (exact) {
            alarms.setExact(AlarmManager.RTC, at, press)
        } else {
            alarms.setWindow(AlarmManager.RTC, at, LEAST_WINDOW.inWholeMilliseconds, press)
        }
    }

    private fun placed(context: Context, widget: HomeWidget): IntArray =
        AppWidgetManager.getInstance(context)?.getAppWidgetIds(provider(context, widget)) ?: IntArray(0)

    private fun provider(context: Context, widget: HomeWidget) =
        ComponentName(context, declared().providers.getValue(widget))

    /** Opens [door] in the app, from a page of the widgets' own. */
    internal fun open(context: Context, door: WidgetDoor) =
        context.startActivity(HomeWidgetPresses(context, declared()).going(door))

    private fun declared() = checkNotNull(parts) { "The widgets are declared as the app's process starts" }

    private fun alarms(context: Context) = context.getSystemService(AlarmManager::class.java)

    private fun moment(context: Context, widget: HomeWidget): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(ACTION_MOMENT).setComponent(provider(context, widget)),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /** The moment a widget waited for has come. */
    const val ACTION_MOMENT = "app.albayt.widget.MOMENT"

    /** The dial was pressed; [EXTRA_PLAYING] is what it showed. */
    const val ACTION_DIAL = "app.albayt.widget.DIAL"
    const val EXTRA_PLAYING = "playing"

    private val LEAST_WINDOW = 10.minutes

    /** Within the ten seconds a press's broadcast is given. */
    private val PRESS_LASTS = 8.seconds
}

/** What the presses on the widgets do, as the home screen carries them. */
internal class HomeWidgetPresses(private val context: Context, private val parts: HomeWidgetParts) {

    /** Opens [door] in the app. */
    fun open(door: WidgetDoor): PendingIntent = PendingIntent.getActivity(
        context,
        // Two presses are told apart by this number, so a row's is its own and is not another's words.
        door.hashCode(),
        going(door),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    fun going(door: WidgetDoor): Intent =
        WidgetDoorIntent.write(Intent(context, parts.window), door).addFlags(OPENS)

    private companion object {
        /** The window that is there is told; it is not opened a second time. */
        const val OPENS =
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
    }

    /** Opens the settings of the widget [id]. */
    fun settings(id: Int): PendingIntent = PendingIntent.getActivity(
        context,
        id,
        Intent(context, parts.settings)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /** Plays or stops the radio in place, by what the dial shows. */
    fun dial(playing: Boolean): PendingIntent = PendingIntent.getBroadcast(
        context,
        if (playing) 1 else 0,
        Intent(HomeWidgets.ACTION_DIAL)
            .setComponent(ComponentName(context, parts.providers.getValue(HomeWidget.Radio)))
            .putExtra(HomeWidgets.EXTRA_PLAYING, playing)
            .addFlags(Intent.FLAG_RECEIVER_FOREGROUND),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}

/** A widget's door as the app's window is told of it. */
object WidgetDoorIntent {
    private const val DOOR = "app.albayt.widget.door."
    private const val AGAIN = "again"
    private const val SURAH = "surah"
    private const val SURAHS = 114
    private const val PAGE = "page"
    private const val PAGES = 604
    private const val GROUND = "ground"

    internal fun write(intent: Intent, door: WidgetDoor): Intent = when (door) {
        is WidgetDoor.Search -> intent.setAction(DOOR + "SEARCH").putExtra(AGAIN, door.again)
        WidgetDoor.Index -> intent.setAction(DOOR + "INDEX")
        WidgetDoor.Juz -> intent.setAction(DOOR + "JUZ")
        WidgetDoor.Shelf -> intent.setAction(DOOR + "SHELF")
        is WidgetDoor.Surah -> intent.setAction(DOOR + "SURAH").putExtra(SURAH, door.number)
        is WidgetDoor.Wallpapers -> intent.setAction(DOOR + "WALLPAPERS").putExtra(GROUND, door.ground?.name)
        is WidgetDoor.Daily -> intent.setAction(DOOR + "DAILY").putExtra(PAGE, door.page ?: 0)
        WidgetDoor.Radio -> intent.setAction(DOOR + "RADIO")
        WidgetDoor.Moon -> intent.setAction(DOOR + "MOON")
    }

    /** The door [intent] names, or null if it is no widget's. */
    fun read(intent: Intent): WidgetDoor? = when (intent.action?.takeIf { it.startsWith(DOOR) }?.removePrefix(DOOR)) {
        "SEARCH" -> WidgetDoor.Search(intent.getStringExtra(AGAIN))
        "INDEX" -> WidgetDoor.Index
        "JUZ" -> WidgetDoor.Juz
        "SHELF" -> WidgetDoor.Shelf
        "SURAH" -> intent.getIntExtra(SURAH, 0).takeIf { it in 1..SURAHS }?.let(WidgetDoor::Surah)
        "DAILY" -> WidgetDoor.Daily(intent.getIntExtra(PAGE, 0).takeIf { it in 1..PAGES })
        "RADIO" -> WidgetDoor.Radio
        "WALLPAPERS" -> WidgetDoor.Wallpapers(
            intent.getStringExtra(GROUND)?.let { name -> WallpaperGround.entries.firstOrNull { it.name == name } },
        )
        "MOON" -> WidgetDoor.Moon
        else -> null
    }
}
