# Architecture overview

One Kotlin Multiplatform codebase, one shared Compose Multiplatform UI, Arabic and right to left throughout, for Android and iPhone. Modules are split by **layer** (`core/*`) and by **screen** (`feature/*`), with thin application shells. Everything about the Quran works offline from data on the device; only the radio and the live need a connection.

This page describes the final version (design v10, [ADR 0036](../adr/0036-design-v10-final.md)). [modules.md](modules.md) says which modules exist today and which stage of [the plan](../plan.md) builds the rest.

## Shape

```mermaid
flowchart TB
  subgraph app["app/"]
    android["app:android<br/>Activity · widgets · flavours direct/play"]
    shared["app:shared<br/>App() · Koin · NavDisplay · iOS framework"]
    ios["iosApp (Xcode)"]
  end
  subgraph feature["feature/"]
    home[home] ; moon[moon] ; quran[quran] ; mushaf[mushaf] ; shelf[shelf]
    dhikr[dhikr] ; livef[live] ; account[account]
  end
  subgraph core["core/"]
    ui["ui<br/>ScreenState · ViewModel base · scaffold"]
    ds["designsystem<br/>tokens · theme · components"]
    l10n["localization<br/>Arabic formatting"]
    nav[navigation]
    domain["domain<br/>use cases"]
    data["data<br/>repositories"]
    qe["quran<br/>text · layout · search · study"]
    astro["astronomy<br/>moon · sun"]
    audio["audio<br/>player · downloads · radio"]
    rules["live<br/>the live's shared rules"]
    track["tracking<br/>what listeners see"]
    rt["realtime<br/>the one interface to the server"]
    db["database<br/>SQLDelight"]
    analytics["analytics<br/>allow-list · the switch"]
    platform["platform<br/>location · haptics · share · notifications"]
    model[model] ; common[common] ; testing[testing]
  end
  server["server<br/>accounts · roles · schedule · questions · the way in"]
  voice[("voice server")]
  android --> shared
  ios -.-> shared
  shared --> feature
  feature --> ui & ds & l10n & nav & domain & platform & model & common & analytics
  ui --> ds & l10n & model
  domain --> data
  data --> db & qe & astro & audio & track & rt
  rt --> rules
  server --> rules
  rt -.-> server
  rt -.-> voice
  server -.-> voice
```

Solid arrows mean "may depend on"; dotted arrows are network calls. Anything not drawn is forbidden and checked by Konsist.

- **Features never see infrastructure.** They call use cases from `core:domain`. A screen cannot query the database or the network directly.
- **The look lives in one place.** `core:designsystem` draws every component, with no Material in it; screens compose its components and never restyle them.
- **The Quran engine is its own module.** `core:quran` owns the text, the page layout, quote placement, search and study data; it has no UI and is tested in isolation.
- **The live's rules are one piece of code.** `core:live` holds the state, the events and who may do what. The service runs it to decide; the app runs it to show or hide controls. The service's answer is the truth.
- **The server can be swapped.** Everything that talks to it sits behind `core:realtime`; its address and keys come from build settings.

## Layers

### Presentation (MVI)

One ViewModel per screen with `State`, `Intent` and `Effect`; a stateful `XxxRoute` and a stateless `XxxScreen(state, onIntent)`. Data-bearing screens model `ScreenState<T>` (Loading, Content, Empty, Error, Offline) exhaustively, plus feature states such as no-location, signed-out or a refused permission.

### Navigation

Navigation 3. Keys are `@Serializable` in `core:navigation`; each feature contributes entries; `app:shared` assembles the `NavDisplay`. There is one history with the main page at its root and no tab bar: Back walks out the way the person came in. Notifications, widgets and shortcuts open their place directly, with a sensible history behind it.

### Data

- **On the device (SQLDelight), the source of truth:** the person's shelf (bookmarks, notes, collections), settings, downloads, search history. Nothing here needs an account.
- **Bundled, read only:** the Quran database (text, layout, search and study data), the city list.
- **Downloaded once:** the Mushaf's page fonts (ADR 0013); surahs to listen to offline (ADR 0034); the tracking model, wherever tracking runs.
- **Through our Cloud Function:** recitation records (ADR 0007); the audio is streamed or downloaded to private storage.
- **From our service:** the account's name and role, the schedule of lives, the person's questions, the people they blocked.
- **From Firebase:** what each radio station plays now. **To Firebase,** unless the person turned the switch off: usage counts from the tracking plan, and crash reports.

### Quran engine (`core:quran`)

- **Text:** Tanzil simple (the matching base) and the King Fahd Hafs text (display), normalised at build time.
- **Pages:** QUL layout rows joined to word glyphs; each page drawn with its own QPC V1 font (1405H, ADR 0033). One composable per word, so selection, the playing word and dimming are per-word state.
- **A verse outside the page** is drawn from the same page fonts, in its printed shape (ADR 0036).
- **Placement:** every quote and highlight is placed by word range and checked at build time.
- **Search and study:** an offline index, roots and forms, related verses; proven over the whole Quran.

### Audio (`core:audio`)

- **Recitation:** Media3 behind a media session on Android, AVPlayer on iPhone; ayah timings from QUL; our own speed change; downloads that go on after the app closes.
- **The radio:** no stream. A value in Firebase says what each station plays now; each phone joins that moment from the reciter's files, from its downloads when it has them (ADR 0038).
- **One sound:** the radio, the recitation and a live never play together; one dock, one notification and one lock-screen control show whichever plays.

### The live

- **Voice** travels through a self-hosted voice server; the app carries voice only, never video.
- **State** is one small object sent to everyone when it changes (brief 7.11).
- **Verse tracking** runs once for each live, never on listeners' devices. Only its result reaches them: surah, ayah, word and state.
- **Nothing is recorded,** and chat text is deleted when a live ends.

### Astronomy (`core:astronomy`)

Pure computation from time and place: the moon's phase, lit fraction, distance, rise and set with their directions, the night of the month.

### Platform adapters (`core:platform`)

`expect` interfaces with Android and iPhone implementations: approximate location, haptics, the share sheet, local notifications, reduced motion, the microphone permission, opening a link.

### Application shells

- `app:shared`: `App()` (theme, Koin, `NavDisplay`), `MainViewController()` for iPhone.
- `app:android`: one Activity, edge-to-edge, predictive back, widgets and shortcuts, the `direct` and `play` flavours.
- `iosApp`: the Xcode project hosting the shared framework, the widget extension, and the Swift side of the voice library.

## Enforcement

| Rule | Tool |
|---|---|
| The module graph above | Konsist |
| No module outside the module list, no empty module, no module folder left out of the build | `ModulesTest` |
| No Material outside `core:designsystem` | Konsist |
| Tokens, motion, direction, text and inset rules | detekt custom rules |
| Quran quotes and highlights placed exactly | build-time tests in `core:quran` |
| Search exact on the whole Quran | the search proofs |
| Token contrast in both themes | unit test |
| Koin graph complete | Koin `verify()` |
| The live's rules under every sequence of events (stage 5) | tests of `core:live`, then a client that breaks the rules |
| Analytics events only from the plan, none once the switch is off, none for a person who holds a role | wrapper tests |
| Visual regressions (light and dark, three text sizes, two widths) | Roborazzi, Android and iPhone |
| Performance budgets | Macrobenchmark (its module is added in stage 0) |

The full strategy is in [testing/README.md](../testing/README.md).
