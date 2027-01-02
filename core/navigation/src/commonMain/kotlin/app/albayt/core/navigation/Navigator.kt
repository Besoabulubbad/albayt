package app.albayt.core.navigation

import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.SavedStateConfiguration
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic

/**
 * What features call to move around. The app has one history and no tabs (design v10, brief §4): the main page is at
 * the bottom, and Back always walks out the way you came in. Features never touch the history directly; `app:shared`
 * provides [StackNavigator].
 */
interface Navigator {
    /** Opens [key] on top of the place on screen. */
    fun goTo(key: AppNavKey)

    /** One step back. Returns false only at the main page (the platform then handles back, and the app closes). */
    fun back(): Boolean

    /** Steps back until [key] is on screen, or to the main page if it is not in the history. */
    fun popTo(key: AppNavKey)

    /**
     * Goes to [key] as the place above this one: back to it where it is in the history, dropping what was opened
     * after it; opened on top when it is not there (the index, from a reader that a notification opened).
     */
    fun returnTo(key: AppNavKey)

    /** Drops every place on top that [replaces] matches (never the main page), then opens [key]. */
    fun goToReplacing(key: AppNavKey, replaces: (AppNavKey) -> Boolean)

    /**
     * For a notification, a widget or a shortcut: the main page, then [path]. Back from the target then walks a
     * sensible history (docs/guides/quality-bar.md).
     */
    fun resetTo(path: List<AppNavKey>)
}

/**
 * Explicit polymorphic registration of every key. Required on iOS, where the reflection-based back-stack serializer
 * is unavailable; a unit test round-trips every key through it, and Konsist checks every key is listed.
 */
val appNavSerializersModule: SerializersModule = SerializersModule {
    polymorphic(NavKey::class) {
        subclass(HomeKey::class, HomeKey.serializer())
        subclass(MoonKey::class, MoonKey.serializer())
        subclass(MoonMonthKey::class, MoonMonthKey.serializer())
        subclass(MoonCrescentKey::class, MoonCrescentKey.serializer())
        subclass(MoonMomentsKey::class, MoonMomentsKey.serializer())
        subclass(MoonSunKey::class, MoonSunKey.serializer())
        subclass(MoonWhyKey::class, MoonWhyKey.serializer())
        subclass(MoonNowKey::class, MoonNowKey.serializer())
        subclass(MoonRemindersKey::class, MoonRemindersKey.serializer())
        subclass(AccountKey::class, AccountKey.serializer())
        subclass(SignInKey::class, SignInKey.serializer())
        subclass(PictureKey::class, PictureKey.serializer())
        subclass(RulesKey::class, RulesKey.serializer())
        subclass(HouseKey::class, HouseKey.serializer())
        subclass(HouseAccountsKey::class, HouseAccountsKey.serializer())
        subclass(HousePersonKey::class, HousePersonKey.serializer())
        subclass(HouseRecordKey::class, HouseRecordKey.serializer())
        subclass(HousePartsKey::class, HousePartsKey.serializer())
        subclass(HouseChosenKey::class, HouseChosenKey.serializer())
        subclass(HouseSubjectsKey::class, HouseSubjectsKey.serializer())
        subclass(HouseAirKey::class, HouseAirKey.serializer())
        subclass(RecitingRequestKey::class, RecitingRequestKey.serializer())
        subclass(HouseRequestsKey::class, HouseRequestsKey.serializer())
        subclass(HouseRequestKey::class, HouseRequestKey.serializer())
        subclass(SettingsKey::class, SettingsKey.serializer())
        subclass(SettingsAppearanceKey::class, SettingsAppearanceKey.serializer())
        subclass(SettingsTextFormKey::class, SettingsTextFormKey.serializer())
        subclass(WallpapersKey::class, WallpapersKey.serializer())
        subclass(WallpaperKey::class, WallpaperKey.serializer())
        subclass(ClipKey::class, ClipKey.serializer())
        subclass(SettingsMoonKey::class, SettingsMoonKey.serializer())
        subclass(SettingsAccountNewsKey::class, SettingsAccountNewsKey.serializer())
        subclass(AboutKey::class, AboutKey.serializer())
        subclass(SourcesKey::class, SourcesKey.serializer())
        subclass(WhatWeKeepKey::class, WhatWeKeepKey.serializer())
        subclass(BlockedKey::class, BlockedKey.serializer())
        subclass(QuranHubKey::class, QuranHubKey.serializer())
        subclass(QuranHubTabKey::class, QuranHubTabKey.serializer())
        subclass(MushafKey::class, MushafKey.serializer())
        subclass(MushafSearchKey::class, MushafSearchKey.serializer())
        subclass(DownloadsKey::class, DownloadsKey.serializer())
        subclass(CollectionKey::class, CollectionKey.serializer())
        subclass(NoteKey::class, NoteKey.serializer())
        subclass(FindingKey::class, FindingKey.serializer())
        subclass(FindingAyahsKey::class, FindingAyahsKey.serializer())
        subclass(RootNoteKey::class, RootNoteKey.serializer())
        subclass(StudyAyahKey::class, StudyAyahKey.serializer())
        subclass(StudyWordKey::class, StudyWordKey.serializer())
        subclass(StudyWalkKey::class, StudyWalkKey.serializer())
        subclass(StudySearchStartKey::class, StudySearchStartKey.serializer())
        subclass(StudySearchKey::class, StudySearchKey.serializer())
        subclass(StudyFoundKey::class, StudyFoundKey.serializer())
        subclass(StudyBesideKey::class, StudyBesideKey.serializer())
        subclass(StudyCompareKey::class, StudyCompareKey.serializer())
        subclass(StudyAlikeKey::class, StudyAlikeKey.serializer())
        subclass(DhikrKey::class, DhikrKey.serializer())
        subclass(DailyReadingKey::class, DailyReadingKey.serializer())
        subclass(DailyTimesKey::class, DailyTimesKey.serializer())
        subclass(DailyHizbsKey::class, DailyHizbsKey.serializer())
        subclass(RadioKey::class, RadioKey.serializer())
        subclass(RadioSettingsKey::class, RadioSettingsKey.serializer())
        subclass(LiveScheduleKey::class, LiveScheduleKey.serializer())
        subclass(LivePlanKey::class, LivePlanKey.serializer())
        subclass(LiveKey::class, LiveKey.serializer())
        subclass(ReciteKey::class, ReciteKey.serializer())
    }
}

/** The configuration `rememberNavBackStack` needs on every platform. */
val appSavedStateConfiguration: SavedStateConfiguration = SavedStateConfiguration {
    serializersModule = appNavSerializersModule
}
