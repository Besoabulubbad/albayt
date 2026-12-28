# 0038 — Design v10's answers: what the designer and the owner settled on 23 December

- **Status:** accepted, amended by [0041](0041-round-2-and-the-apps-own-update.md) and [0042](0042-design-v10-final-package.md)
- **Date:** 2026-12-23
- **Deciders:** Mohammad Abu Lubad (owner), the designer, Claude
- **Tags:** design, product, live, audio, release
- **Amends:** [0008](0008-analytics-and-crash-reporting.md), [0010](0010-self-updating-apk.md), [0031](0031-v9-main-page-radio-moon.md), [0036](0036-design-v10-final.md)

## Context and problem statement

ADR 0036 adopted design v10 and left 29 points open for the designer, each with a "meanwhile". The designer answered all of them the same day, with the owner choosing where a choice was needed (`design/v10/DESIGN-ANSWERS-v10.md`), and redrew the board to match: 206 previews in place of 130. Most answers only settle how a screen looks. Some change a decision an ADR had recorded. The owner also asked for an installable app much earlier than the plan had it. This record says which decisions changed.

## Decision drivers

- One source of truth: the answers file, the brief and the board now agree, and the repository must agree with them.
- An ADR is not edited after it is accepted; a changed decision needs a record that says so.

## Options considered

1. **Treat the answers as design detail** and change nothing in the ADRs.
2. **Record the answers that change a decision,** and point to the answers file for the rest.

## Decision outcome

**Chosen: option 2.** `design/v10/DESIGN-ANSWERS-v10.md` ends every "meanwhile" of ADR 0036 and of `docs/design-requests.md`. On behaviour the answers file wins; on look the board wins. These answers change earlier decisions:

| Point | Before | Now |
|---|---|---|
| The ayah tools (1, 7) | A bar at the bottom of the page (the first board) | The bar floats beside the selection, as built: استمع، انسخ، شارك، علامة، المزيد. The player keeps the bottom slot |
| One sound (1) | Not said | The radio, the recitation and a live never play together. One dock, one notification and one lock-screen control show whichever plays |
| The page's colour (8) | Cream in both themes (the first board) | «لون الصفحة»: as the app (default), light or dark. Only paper and ink change |
| «بحث ذكي» (5) | Undecided | Removed. Advanced search stays as built, with «طابق التشكيل» as its last row |
| The radio (also decided) | Every phone works out the moment from its own clock (ADR 0031) | **A value in Firebase says what each station plays now.** The app joins that moment, from its downloads when it has them. Its shape, and what keeps it moving, are ours to design. Without a connection the radio says so. *Superseded on 25 December 2026 by ADR [0052](0052-the-radio-place-is-worked-out-from-a-schedule-and-the-clock.md): nothing is stored; the place is worked out on the phone from a table in the app and a corrected clock, and the radio can play with no connection from downloaded surahs.* |
| The chat (17) | Open in every break; one message in 30 seconds; links refused | **Off until the reciter turns it on,** in a break or while reciting; it closes when he presses play. No waiting between messages; links are plain text; at most 300 characters |
| Reporting (12) | Our stopgap: «بلّغ» in a menu | A member reports a message in one tap and can block a person; three reports hide a message until a moderator looks; moderators get «البلاغات» |
| The reciter is away (13) | Not said | After ten seconds the live moves to a break by itself. It stays open while a moderator is in it, and a moderator may end it. With none, it ends after ten minutes. *Amended, 27 December 2026 (the owner): however many listen. The answers also ended it when fewer than three listened, which in a small house took the live from a reciter whose network was gone for eleven seconds.* |
| Listening to a live (also decided) | Joining is the only way | «استمع» on the live's card plays its sound without opening it, with no account. The person counts as a listener |
| A scheduled live (16) | One time | Shown in each phone's own time; it may repeat daily or on chosen days |
| Consent for usage data (23) | A question at first launch (ADR 0008) | **No question pops up.** One switch, «ساعدنا بتحسين البيت», off until turned on, under «ما نحفظه عنك». It covers usage counts and crash reports. The tracking plan and its ADR follow |
| «رأيك» (18) | A form | A form, and a panel «الآراء» in the app for moderators and the owner |
| The trust mark (19) | Beside the name | Removed |
| The desktop console (29) | After mobile | Later, not final, with the board saying so |
| The board's fonts (27) | Not committed | Committed with their licence texts: both are under the SIL Open Font License 1.1 |

### The owner's request of 23 December: an app to hand out early

Right after the main page is ready, the app is built as a signed file that **updates itself**, and published where a tester can install it once and then follow the work step by step. This moves the self-update of ADR 0010 and the signed release from the last stage of the plan to a stage of its own after the main page.

- ADR 0010's flow stands: publish, notice, download, verify the file and its signer, install.
- ADR 0010 kept "the latest version" in Firestore and sent a push. Firestore is not in use now, so where that value lives is decided again in that stage's PR. The candidate is a small file published beside the app file itself.
- The design has no screen for the update notice yet; it is asked of the designer.

### Ours to design, as the answers say

- **The radio's value in Firebase:** its shape and what keeps it moving (plan, stage 4).
- **A guard against flooding the chat,** far above normal use.
- **The numbers that end an unattended live** are settings on the service; the answers give their starting values.

### Consequences

- **Good:** every "meanwhile" is over. A screen is built once, from a drawing.
- **Good:** an installable app early means the owner and a tester see each stage on a real phone.
- **Bad:** Firebase returns for two things, the radio's value and usage data, after ADR 0036 had reduced it to one function. Both stay within its free use.
- **Bad:** the radio no longer works from the clock alone; it needs a connection even to know where it is. The answers accept this.
- **Bad:** the usage switch is four screens deep and off, so few people will ever turn it on. What that does to the tracking plan is said in the plan and its ADR.
- **Neutral:** the testing strategy for the live is updated to the new chat and away rules in the same PR.

### Confirmation

- `docs/design-requests.md` lists no open point that the answers file settles.
- The live's rule tests use the new chat, reporting and away rules ([testing/live.md](../testing/live.md)).
- The token generator reads spacing, motion and elevation from `design/v10/tokens.json`.

## Pros and cons of the options

### 1. Treat the answers as design detail

- Good: no new record.
- Bad: ADR 0031 would still say the radio runs from the clock, and ADR 0008 that consent is asked at first launch.

### 2. Record the answers that change a decision

- Good: the ADRs say what the app does.
- Bad: one more record to read; kept short by pointing to the answers file.

## Links

- `design/v10/DESIGN-ANSWERS-v10.md`, `design/v10/BRIEF-v10.md`, `design/v10/board/index.html`
- [The plan](../plan.md), [the tracking plan](../analytics/tracking-plan.md), [testing the live](../testing/live.md)
