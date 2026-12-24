# Quality bar: what "done" means for a screen

This is a production app. A screen is merged only when every item below holds. The PR template repeats this list; the automated review checks it.

## Behaviour

- [ ] Matches `design/v10/` at the token level: no invented sizes, colours, text styles or durations (ADR 0001).
- [ ] Every state is implemented and has a screenshot: content, loading, empty, error, offline, no-location (where relevant), signed-out (where relevant), and each permission variant (member, reviewer, moderator, admin, owner) where the screen changes with it.
- [ ] Every action gives visible feedback within 100 ms (press state, then result or progress).
- [ ] Nothing the user typed is ever lost: drafts survive rotation, process death and leaving the screen.
- [ ] Works offline as far as the feature allows, and says clearly what needs the internet.
- [ ] Back (including Android predictive back) always goes where the user expects; deep links and notifications land on the right item with a sensible back stack.

## Motion and feel

- [ ] Transitions, sheets, paging and highlights use the motion tokens only.
- [ ] Reduced motion is honoured ([the rules, §5](copy-and-accessibility.md)).
- [ ] Haptics only where the design lists them.
- [ ] No layout jump when content loads (reserved space or skeletons).

## Performance budgets (mid-range Android, release build)

| Measure | Budget |
|---|---|
| Cold start to the main page drawn | ≤ 1.5 s |
| Any screen transition | no dropped frames (60 fps; 120 fps devices smooth) |
| Mushaf page turn, including its font | ≤ 100 ms to fully drawn after the first visit; no blank page |
| Playing-word highlight vs audio | within 50 ms of the timing data |
| Search results (offline, whole Quran) | Within 150 ms of the last key, 95 times in 100; the first search after the app opens within 300 ms ([testing/search.md](../testing/search.md)) |
| APK size | measured on every release; growth over 1 MB needs a note in the PR |

Measured with Macrobenchmark and baseline profiles on Android; regressions fail CI once the baselines exist.

## Accessibility

- [ ] TalkBack reads everything in order, in Arabic; icon-only buttons have Arabic labels; ﴿n﴾ reads as «آية n»; highlights are announced ([the rules, §4](copy-and-accessibility.md)).
- [ ] Nothing is cut and nothing leaves the screen from 320 dp of width, and at 100%, 130% and 200% text (screenshot tests). From 150% the layout follows the rules for large text: a button beside words goes under them, two buttons side by side stack, a row of chips wraps ([design answers, "Sizes"](../../design/v10/DESIGN-ANSWERS-v10.md)).
- [ ] The screen keeps to a column of at most 560 dp on a wide screen, and has its short form under 480 dp of height (a phone on its side). The reader is the exception: its page fills the width. The shell gives every page its column; a page whose layout answers to the shape of the screen has its pictures on a phone on its side and on a tablet too (`SnapshotCase(screen = …)`).
- [ ] A sheet is never taller than nine tenths of the screen and never wider than 560 dp: what is taller scrolls inside it, and its main button, given to the sheet as its `actions`, stays at its bottom.
- [ ] Touch targets ≥ 48 × 48, and two targets never share their 48.
- [ ] Contrast checked by the token contrast test in both themes.

## Correctness of Quran content

- [ ] Every verse shown comes from the verse data; every quote and highlight is inside its verse (build-time test).
- [ ] No verse is cut or line-clamped.

## Privacy

- [ ] Analytics: only events in the [tracking plan](../analytics/tracking-plan.md), reviewed by the analytics-analyst agent.
- [ ] No personal data in logs.
