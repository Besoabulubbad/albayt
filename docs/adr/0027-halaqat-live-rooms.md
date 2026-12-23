# 0027 — الحلقات: the house hosts communities' live recitation, voice only, on LiveKit

- **Status:** superseded by [0036](0036-design-v10-final.md)
- **Date:** 2026-12-06
- **Deciders:** Mohammad Abu Lubad (owner), Claude
- **Tags:** live, community, permissions, backend, cost
- **Amends:** [0006](0006-community-users-and-permissions.md) (roles scoped to a حلقة), [0022](0022-design-v8.md) (the live room and live comments)

## Context and problem statement

Release 2 brings live recitation into the app (ADR 0026). The owner set its shape on 6 December 2026: the house is a host, not a curator.
- **Who comes:** communities and single reciters (for example a community in Malaysia) apply and get their own place.
- **The only rule:** the house charter, which allows Quran recitation and the community around it.
- **The medium:** listeners hear voice in the app, and TikTok gets a video of the page. Video inside the app would cost far more, and voice is enough for recitation.

## Decision drivers

- The house must not judge reciters by taste, school or origin, only by the charter.
- Many sessions at once, in many languages, without one central team moderating every language.
- Low running cost for a non-profit; a path to self-hosting.
- The Quran on screen must stay the exact printed page, not a compressed video of it.

## Options considered

**Server for live audio:**
1. **Cloudflare Realtime:** free up to 1,000 GB a month, but it cannot be self-hosted.
2. **LiveKit Cloud:** nothing to maintain, and the same protocol as our own server.
3. **Our own LiveKit server,** with LiveKit Cloud kept as a backup.

**How the Quran reaches listeners:**
1. **Film the host's screen as video.**
2. **Send the page and the highlighted ayah as small messages,** drawn by each app.

**How TikTok gets a video:**
1. **The host's phone draws it.**
2. **A computer with OBS** captures the app.
3. **Our server draws it** from the same messages.

## Decision outcome

**Chosen:**
- **Our own LiveKit server, with LiveKit Cloud as a ready backup.** Moving between them is one setting, with no app change, and voice for hundreds of listeners fits on one small server.
- **The page as messages, not video.**
- **Our server draws the TikTok video**, so a host needs only a phone.

**The house hosts حلقات:**
1. **Applying:** a community or a single reciter applies with its name, language, leader, reciters and, optionally, its TikTok account, and accepts the charter.
2. **Checking:** house moderators check the application against the charter only. Once accepted it is a حلقة with its own page under الغرف in الذكر.
3. **Running itself:** its leader adds reciters and moderators, and schedules sessions in its own language.
4. **Roles** are scoped to a حلقة: a leader, reciter or moderator acts only inside it. This amends ADR 0006: roles stay data, with a scope.
5. **Reports** reach the حلقة's moderators first, then the house. A حلقة that breaks the charter is warned, then suspended. Applications and actions go to the audit log.
6. **No ranking:** the house never ranks or recommends one حلقة over another. Lists sort by what is live now, then by language and reciter.

**The charter (ميثاق البيت).** The owner writes the final text before R2. The draft: sessions are Quran recitation, with questions and talk about it in the breaks, and nothing else. No selling, advertising, raising money for themselves, politics or attacks on other Muslims or schools; respect in every word. One house rule on who joins the stage, including men and women, applies to all; a حلقة may be stricter, never looser.

**A session:**
- **Two phases.** In تلاوة (recitation), public chat is closed, and questions to the reciter can be sent but only the reciter sees them. In استراحة (a break), chat opens (slow mode, signed-in members only), the host can show chosen questions, and accepted people join the stage: four speakers with the host.
- **Chat, questions, raised hands and the page sync** travel as data messages inside the LiveKit room, not through Firestore. Chat texts are deleted when the session ends, as ADR 0022 says.
- **No recordings** in the first version.
- **Riwayat other than Hafs** are allowed. Such a session states its riwaya and runs with voice only, because the synced page follows our Hafs Mushaf.
- **Background play:** a session plays in the background through the same player and notification as the recitation (ADR 0024).
- **TikTok:** each حلقة connects its own TikTok account, since one TikTok account runs one live at a time. Our server draws the frame: the page with the highlighted ayah, the حلقة's name, who is speaking, and the البيت mark. Each حلقة gets a weekly share of TikTok hours, because each forwarded session needs its own drawing process. Stream keys are kept in Secret Manager and never shown back.
- **Languages:** sessions can be in any language, and each حلقة brings moderators who speak it. The English interface comes right after R1 (ADR 0014), then Malay and others as حلقات need them.

### Consequences

- **Good:** voice costs little. Estimated monthly cost at four one-hour sessions:
  - **LiveKit Cloud:** about $50 at 200 listeners, mostly the plan fee;
  - **our own server:** about $15;
  - **TikTok forwarding:** inside LiveKit Cloud's $50 plan, or about $30 a month on our side.
- **Good:** moderation scales with communities, because each brings its own moderators.
- **Bad:** someone keeps our LiveKit server updated (about an hour a month). A runbook `docs/ops/live-server.md` comes with R2, and a pre-live check warns the host before a session.
- **Bad:** a new `core:realtime` module and backend data for حلقات, applications and scoped roles.
- **Neutral:** recitation quality is each حلقة's responsibility under the charter. Listeners can privately flag a mistake to the reciter.

### Confirmation

- Security-rule tests: a حلقة's moderator cannot act outside it, and a member cannot write without signing in.
- The R2 gate in `docs/plan.md`: the charter written, the server and its backup running.
- A test asserts that session chat is deleted at the end of a session.
