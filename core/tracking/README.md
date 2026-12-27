# `:core:tracking`

The rules of verse tracking: what a listener is shown of the place in the Quran during a recitation. The mode, the
range, a person's corrections and what a listening engine reports go in; the ayah, the word and what the wheel's head
says come out. Pure Kotlin with no sound, no engine, no screen, no network and no clock of its own; the Quran's
counts are handed in. Built for Android, the iPhone, the JVM and Node; it names only `:core:live`, for an ayah, a
portion and a moment.

The rules as built, in tables: [docs/specs/tracking-rules.md](../../docs/specs/tracking-rules.md). How they are
tested: [docs/testing/verse-tracking.md](../../docs/testing/verse-tracking.md), layer 2. The module's contract:
[docs/architecture/modules.md](../../docs/architecture/modules.md).

No number of the rules has a value here. Each is a named field of `TrackingNumbers` that the first trial fills; until
then a live's tracking is by hand, and the tests hand in numbers of their own.
