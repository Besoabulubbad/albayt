# 0040 — Roles and access: who gives a role, and features opened for some people or for everyone

- **Status:** accepted, amended by [0041](0041-round-2-and-the-apps-own-update.md) and [0054](0054-accounts-roles-and-live-reminders-on-firebase.md)
- **Date:** 2026-12-23
- **Deciders:** Mohammad Abu Lubad (owner), Claude
- **Tags:** product, live, privacy, security
- **Amends:** [0036](0036-design-v10-final.md)

## Context and problem statement

Design v10 keeps the owner's admin page for later and says that, until it exists, roles are data on the server. A live cannot run that way: it needs moderators and a reciter, and someone has to name them without asking an engineer. On 23 December the owner said how he wants roles given, and asked for one more power: to open a part of the app, such as «دراسة», ضِياء or فُرقان, for some people or for everyone, when he decides.

## Decision drivers

- A role is granted, never claimed ([testing/live.md](../testing/live.md)).
- The owner must be able to run the house from his phone.
- A list of everyone is personal data.
- What a person reads must not depend on the network: a part that was open stays open offline.

## Options considered

1. **Roles and access stay data on the server,** changed by hand, until the full admin page is designed (the brief).
2. **A small owner's page, built with the live:** roles and opened features, decided by the service.
3. **Firebase's own tools:** custom claims for roles and Remote Config for features.

## Decision outcome

**Chosen: option 2.**

### Roles

| Who | Can give and take away |
|---|---|
| An owner. There is more than one; the owner's own account is the first | Reciter, moderator, and the right to choose people |
| A moderator with that right | Moderator and reciter |
| A moderator, a reciter, a member, a visitor | Nothing |

- **Nobody changes their own role.**
- **The right to choose people** is given by an owner only, never by a moderator who holds it.
- **A change takes effect at once,** also in the middle of a live.
- **Every change is kept** in a list the owners can read: who, to whom, what, when.
- **People are found** on a screen of all accounts, with a search by name, by sign-in email or by account number. The owner wants it on top of الإعدادات.

- **Amended, 27 December 2026: nobody is called an owner.** The owner asked for the role to be named a supervisor ("in roles change owner to supirvisor instead please"). In the app and on the public pages it is «المشرف العام», over «مشرف أول» and «مشرف», and what was «الملكية» is «الإشراف العام». What each level may do does not change, and neither does its name in the code and on the service (`Owner`, `TopOwner`), nor in the documents written before.

### Opened features

Each part that can be opened is in one of three states, set from the same page:

| State | Who has it |
|---|---|
| Closed | Nobody |
| Open for chosen people | The people named. They must be signed in |
| Open for everyone | Everyone, signed in or not |

- **To start with:** «دراسة», ضِياء and فُرقان. A part is added to the list without a new screen.
- **Offline,** the app keeps the last answer it had. A part never closes in a person's hand because the network went.
- **Until the page exists:** «دراسة» is open for everyone, and ضِياء and فُرقان are closed, as on the board.

### Where the truth lives

- **The service decides** who holds a role and what is open. The app asks, and shows or hides.
- **For the live, that is security:** the service refuses what a role may not do.
- **For an opened feature, it is not.** What ships inside the app is on the phone, and the Quran's text is no secret. Closing a part hides it; it does not protect it. Nothing that must stay private may be put behind this list.

### Still the owner's to choose

Asked of the designer and the owner in [design-requests.md](../design-requests.md), round 2:

- **Who may browse the list of everyone.** We suggest owners only; a moderator with the right finds a person by their full email or account number, or by a tap on someone present in a live.
- **Who can make an owner.** We suggest the server only, never the app, and that the last owner can never be removed.
- **The page's design,** and the words in «ما نحفظه عنك» that tell a person the owners can see their name and sign-in email.

### Consequences

- **Good:** the owner names moderators and reciters himself, and opens a part for testers before everyone.
- **Good:** one list and one page for both, so a second kind of permission is not invented later.
- **Bad:** owners see every account's name and sign-in email. It is said plainly to people, kept out of usage data, and shown to as few roles as the owner allows.
- **Bad:** a feature opened for chosen people needs them to sign in, in an app where reading needs no account. It applies only to parts that are closed to everyone else.
- **Neutral:** the full admin page of the brief (stations, question subjects, the announcement line) is still later; this page is its first part.

### Confirmation

- The live's rule tests: no sequence of requests gives a role to someone who was not granted it; nobody changes their own; the right to choose people comes from an owner only.
- Access tests: closed by default; open for all; open for one person and for no other; the last answer is kept offline; closing takes it away at the next answer.
- The test client of [testing/live.md](../testing/live.md) asks for the list of accounts in every role and is refused in all but the allowed ones.
- No usage event carries a role's name or an account (tracking plan, rules 2 and 6).

## Pros and cons of the options

### 1. Data on the server, changed by hand

- Good: nothing to build now.
- Bad: every new moderator needs an engineer, and the owner cannot open a part himself.

### 2. A small owner's page with the live

- Good: answers what the owner asked, with the rules enforced where the live's other rules are.
- Bad: a page is built before the full admin page is designed; it is drawn so that the rest can join it.

### 3. Firebase's own tools

- Good: ready-made.
- Bad: accounts and roles live on our own service (ADR 0036), not in Firebase; and Remote Config may not target people one by one (ADR 0020).

## Links

- [design-requests.md](../design-requests.md), round 2; [testing/live.md](../testing/live.md); [the plan](../plan.md), stages 3 and 5
- `design/v10/BRIEF-v10.md`, section 3 (people)
