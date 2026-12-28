# 0051 — The player closes from its corner, and the dock keeps to the sound's own place

- **Status:** accepted
- **Date:** 2026-12-25
- **Deciders:** the owner (the wish), engineering (the shape; the owner was asleep and wrote "you decide")
- **Tags:** listening, player, dock, navigation
- **Amends:** [0036](0036-design-v10-final.md) and the brief §5 ("One slot at the bottom of every screen shows whichever is playing"), and the board's Q4 and Q4b, for the three points below

## Context and problem statement

The owner used the published app on his phone and wrote, on 24 December 2026:

> "Also player design is not the best, with the x button. Also I can't stop player outside quran. Also player must not go with you outside quran too much I feel. I'm not sure about this. But I also want you to work on this."

Three things are in it.

1. **The × in the reader's player bar.** The bar draws six controls in one row: repeat, previous, play or pause, next, the speed, and × to stop and close (Q4). The × is the only one that is not a control of the recitation, and it sits in the row as if it were. It also makes the row lopsided: two controls on one side of play, three on the other.
2. **No way to stop outside the reader.** The dock (Q4b) has play or pause, the words, and the next ayah. A recitation can be paused from it but not ended, so the dock stays, paused, on every screen, until the person goes back into the reader to press ×.
3. **The dock follows too far.** It shows under every screen: the Moon pages, حسابي, الإعدادات, «ما نحفظه عنك». The owner feels that is too much, and says he is not sure.

## Decision

- **The reader's player bar has five controls around play:** repeat, previous, play or pause, next, the speed. The row is the recitation's alone, and play is its middle.
- **Close leaves the row and sits at the end of the caption's line,** small, in the bar's corner, with a whole 48 target. It stops the recitation and closes the bar, as × did. Where the caption sits beside the controls (a bar 420 dp wide or more) it is the last thing on that one row. A screen reader hears «أغلق المشغّل».
- **The dock can be closed.** Its end holds close in place of the next ayah: play or pause, the words (a tap opens the reader at the ayah), close. The next ayah is one tap away, in the reader, with every other control.
- **The dock shows in the sound's own place and on the main page, and nowhere else.** For the recitation that is the main page and every page of قُرآن (the index, the search, «التنزيلات», and the study pages and the shelf when they come). It does not show on the Moon pages, حسابي, الإعدادات and the pages under them, or the update's pages. The sound goes on there. The radio and the live will follow the same rule with their stages: ذِكر's pages and the main page.
- **A page that holds the sound's own control shows no dock: the reader for the recitation, ذِكر and the radio's page for the radio.** (Added 25 December 2026, with the radio's dock: the first build drew it on those two pages, where the page's dial and the dock both stopped the radio and a screen reader met «أوقف الإذاعة» twice.) So the radio's dock shows on the main page alone for now; a page of ذِكر that has no dial of its own, when one is built, shows it. (Added 26 December 2026, with the radio on the Mushaf page, which the owner settled that day: the reader holds the radio's control too while the radio plays. It is the radio's dock, in the slot of the reader's player bar, where the design's answers put it, drawn by the reader itself; so the shell draws no dock under the Mushaf page for either sound.) (Added 28 December 2026, with the live's dock: the same rule. A live that is heard beside the app has its dock on the main page, in the reader, on «مواعيد البث» and on the radio's page with its settings, whose dial is another sound's; not on ذِكر, whose card of the live stops it, nor on the live's own page or the reciter's. [live-heard-beside.md](../specs/live-heard-beside.md), "The dock".)
- **One function says where the dock shows,** with a branch for every page of the app, so that a new page cannot be added without deciding. Turning this decision back is a change to that function alone.
- **No gesture closes the player.** A pull on the bar was weighed and left out: it would sit beside the page's own swipes, and a recitation ended by a slip of the thumb is worse than one more button.

## Consequences

- Good: the recitation's controls read as one balanced row, and the control that ends everything is set apart from them.
- Good: a recitation can be ended from wherever its dock shows.
- Good: the pages that have nothing to do with listening are left alone.
- Bad: on a page without the dock a recitation that is playing has no control on the screen. On Android the phone's notification and lock screen hold play, pause and stop. On the iPhone the lock screen's controls are deferred (ADR 0024), so there the nearest control is one Back away, on the main page. This is the cost the owner was unsure about; it is the first thing to look at if he turns the decision back.
- Bad: "next ayah" is no longer in the dock.
- The board's Q4 and Q4b are no longer what is drawn; `docs/design-requests.md` says so.

## Confirmation

- Pictures of the bar and the dock at every text size and at 320 dp, on both papers.
- A journey: a recitation is started, the person walks to every page of the app, and the dock is there or not as this page says; it is closed from the dock on the main page and the sound stops.
- The function that says where the dock shows is exhaustive over the app's pages (the compiler refuses a new page without a branch).

## Links

- ADR [0036](0036-design-v10-final.md), [0038](0038-design-v10-answers.md), [0024](0024-recitation-playback-media3.md); `docs/specs/screens.md`, "The dock" and "The player bar in the reader"
