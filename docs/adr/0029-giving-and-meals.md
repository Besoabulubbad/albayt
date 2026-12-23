# 0029 — Giving and meals: after the organization exists, private by design

- **Status:** accepted, amended by [0036](0036-design-v10-final.md) (outside the final version)
- **Date:** 2026-12-06
- **Deciders:** Mohammad Abu Lubad (owner), Claude
- **Tags:** giving, meals, privacy, legal

## Context and problem statement

The owner wants two things:
- **Giving:** people give for the house's upkeep, and the rest is spent on meals and good causes.
- **Meals:** people in need can ask for meals, and people nearby who want to do good prepare and deliver them.

**What blocks both:** money and food for strangers need a legal owner, a bank account and, in Jordan, possibly a permit to collect donations. The stores also restrict giving inside apps:
- **Apple:** only nonprofits it has approved may take donations in the app, through Apple Pay.
- **Google:** only tax-exempt organizations with proof are exempt from its billing.

Meals also carry real risks to the people asking: their address could be exposed, requests could be fraudulent, and their dignity is at stake.

## Decision drivers

- Never expose the address, name or face of someone in need.
- Nothing is collected until a legal organization can own it and report on it.
- Givers stay hidden; no public thanks or leaderboards.

## Options considered

**Giving:**
1. **A link out only:** our website, bank details, CliQ.
2. **Inside the app only.**
3. **Both,** with in-app giving once the approvals exist.

**Meals:**
1. **Broadcast requests with their place.**
2. **Area only, checked by coordinators,** with the exact place revealed after a match.

## Decision outcome

**Chosen: giving both ways (option 3) and meals by area (option 2)**, in release 3, once the organization exists (ADR 0026).

**Giving:**
- **Outside the app:** a donation page on our website, our bank details and a CliQ alias for people in Jordan, as soon as the organization exists.
- **Inside the app:** opens only after Apple's nonprofit approval and Google's tax-exempt proof.
- **A public monthly report** of what came in and where it went.
- **No donor names or amounts** are ever shown.

**Meals:**
1. **The request:** a person in need asks for a number of meals, gives an area (never an address) and a time, and sees who will see what.
2. **The check:** a coordinator for the area (a role, ADR 0006) checks the request first.
3. **The notice:** members who chose that area get a notice with the count, area and time only.
4. **The match:** one volunteer accepts. Only then do the two see each other's phone or place, inside the app.
5. **The close:** the volunteer marks it delivered and the requester confirms. The details are deleted after a short time.

**Limits:**
- one pilot area first;
- a weekly limit per household;
- report on both sides;
- no photos;
- ready or sealed meals only at first.

### Consequences

- **Good:** the riskiest feature starts small and private.
- **Bad:** release 3 waits on the organization, a lawyer's advice on permits, and coordinators on the ground.

### Confirmation

- Security-rule tests: a request's place is readable only by its requester, the area coordinator and the matched volunteer.
- A test asserts that closed requests are deleted after the retention period.
