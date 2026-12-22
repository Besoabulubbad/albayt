package app.qurancommunity.core.navigation

import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.SavedStateConfiguration
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic

/**
 * What features call to move around. Features never touch the back stacks directly; `app:shared` provides
 * [TabNavigator]. The app has four tabs, each with its own back stack (design v8, ADR 0018); every call acts on the
 * current tab's stack.
 */
interface Navigator {
    /** Pushes [key] on the current tab. */
    fun goTo(key: AppNavKey)

    /**
     * Pops the current tab; at a tab's root it returns to الذكر. Returns false only at الذكر's root (the platform then
     * handles back).
     */
    fun back(): Boolean

    /** Pops until [key] is on top, or to the tab's root if it is not in the stack. */
    fun popTo(key: AppNavKey)

    /** Pops every entry on top that [replaces] matches (never the root), then pushes [key]. */
    fun goToReplacing(key: AppNavKey, replaces: (AppNavKey) -> Boolean)

    /** Shows [tab] where it was left («اسأل عنها في المجتمع» opens المجتمع). */
    fun openTab(tab: Tab)

    /**
     * For a deep link or a notification: the tab that [path] belongs to ([tabOf]), reset to its root, then [path].
     * Back from the target then walks a sensible history (docs/guides/quality-bar.md).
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
        subclass(SettingsKey::class, SettingsKey.serializer())
        subclass(CityPickerKey::class, CityPickerKey.serializer())
        subclass(WhatWeCollectKey::class, WhatWeCollectKey.serializer())
        subclass(FeedbackKey::class, FeedbackKey.serializer())
        subclass(OnboardingKey::class, OnboardingKey.serializer())
        subclass(QuranHubKey::class, QuranHubKey.serializer())
        subclass(MushafKey::class, MushafKey.serializer())
        subclass(MushafIndexKey::class, MushafIndexKey.serializer())
        subclass(MushafSearchKey::class, MushafSearchKey.serializer())
        subclass(DownloadsKey::class, DownloadsKey.serializer())
        subclass(AyahStudyKey::class, AyahStudyKey.serializer())
        subclass(WordStudyKey::class, WordStudyKey.serializer())
        subclass(SurahOverviewKey::class, SurahOverviewKey.serializer())
        subclass(HizbKey::class, HizbKey.serializer())
        subclass(DoorsKey::class, DoorsKey.serializer())
        subclass(DoorKey::class, DoorKey.serializer())
        subclass(DoorAllVersesKey::class, DoorAllVersesKey.serializer())
        subclass(HikmaPassageKey::class, HikmaPassageKey.serializer())
        subclass(DiyaaKey::class, DiyaaKey.serializer())
        subclass(StationKey::class, StationKey.serializer())
        subclass(CollectionsKey::class, CollectionsKey.serializer())
        subclass(CollectionKey::class, CollectionKey.serializer())
        subclass(LiveKey::class, LiveKey.serializer())
        subclass(VideoPlayerKey::class, VideoPlayerKey.serializer())
        subclass(CommunityKey::class, CommunityKey.serializer())
        subclass(PostKey::class, PostKey.serializer())
        subclass(ComposeKey::class, ComposeKey.serializer())
        subclass(VersePickerKey::class, VersePickerKey.serializer())
        subclass(ProfileKey::class, ProfileKey.serializer())
        subclass(MyProfileKey::class, MyProfileKey.serializer())
        subclass(AdminKey::class, AdminKey.serializer())
        subclass(AdminReviewKey::class, AdminReviewKey.serializer())
        subclass(AdminUserKey::class, AdminUserKey.serializer())
        subclass(AdminRolesKey::class, AdminRolesKey.serializer())
        subclass(AdminLiveKey::class, AdminLiveKey.serializer())
        subclass(AdminAnnounceKey::class, AdminAnnounceKey.serializer())
        subclass(AdminFeedbackKey::class, AdminFeedbackKey.serializer())
    }
}

/** The configuration `rememberNavBackStack` needs on every platform. */
val appSavedStateConfiguration: SavedStateConfiguration = SavedStateConfiguration {
    serializersModule = appNavSerializersModule
}
