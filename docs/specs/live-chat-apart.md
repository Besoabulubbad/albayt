# The chat never stands in the live's way

*Built 28 December 2026, engineering's.* What of it is kept, and for how long, stands in [realtime.md](realtime.md), "A live, on Firebase"; this page says how it works and why it is so.

## What was wrong

A live was one record, `liveStates/{id}`, and the chat's newest 400 messages stood in it with everything else. On 28 December 2026 four messages a second, while the reciter's place moved every 1.2 seconds, made the whole live fall in the emulator suite, twice: requests died after sixty seconds, and everybody was let go, the reciter too.

**Why it fell: the waiting.** A message and a move of the place waited for each other on that one record, as soon as they were asked of *different* servers. The chat's size made it quicker and was not the cause: a full chat in which nobody writes delays a press by a tenth of a second, and an empty one in which people write brings the live down ([the figures](#measured)). With a single server nothing fell, since the asks then stand in line in one place.

## The design in one paragraph

Each message is a record of its own, under the live. Writing one never touches the live's record, so nothing the reciter, a hand or a seat does can meet it. The rules still judge every message, handed the live and the chat together. The room's word stays one number, and a phone is sent only the messages it does not have.

## What is kept

| Where | What |
|---|---|
| `liveStates/{id}` | The live as today, without its messages. Whether the chat is open, who was stopped from writing, and reports of a *person* stay here: they are decisions about the live, and few |
| `liveStates/{id}/chat/{message}` | One message, under the name its writer's phone drew: who wrote it with their name and picture then, its words, when, who reported it, who said «أعجبني» of it and who «لم يعجبني», which message it answers and whom it names and where (`replyTo`, `mentions`, and `mentioned`, the same people as a plain list to be found by; all since 30 December 2026), and the database's own moment of its writing and of its last change. A deleted one keeps its place with no words, no writer, no reports, nobody's «أعجبني» or «لم يعجبني», no answer and no names, so that every phone learns that it is gone |
| `liveStates/{id}/writers/{person}` | When each person wrote within the last fifteen seconds: moments and nothing else, for the guard below |

No rule of the database names any of them, so no phone reads them.

**The order** is the database's moment of writing, and then the message's name. It is the same for every phone, and a new message is always the last one.

## How a message is judged

1. The writer's account, the live and the chat's newest are read. Nothing is held.
2. `ChatRules` judges the message on the live and the chat put together, as today. No rule is written twice.
3. The message is made under its own name. "It is there already" is the rules' `AlreadySo`: a message sent twice is one.
4. The live is read once more. If it ended meanwhile, the message is taken away again and its writer is told that the live is over.

Nobody waits for anybody. A message judged in the instant the chat is closed may still be the last one in it. A message that answers another, or names people, is judged like any other, with its own record alone: the answered message is not read and neither is anybody's account, which is why the rules ask nothing of either ([live-rules.md](live-rules.md), "An answer, and a name"). Deleting, reporting, keeping, and saying «أعجبني» or «لم يعجبني» of a message hold **that one message's** record, so three people who report the same message wait for each other and for nobody else.

## How a phone learns of it

- **The word is the live's number times a million, and the chat's count of changes added.** It is still one whole number that only rises, which is all that the Mac's program and today's app know of it. A press of the reciter's is always higher than any message before it, so **his press never asks how the chat stands.** The answer to a press says nothing of the chat, and its number is one below the room's word: so that phone asks once more by itself. Without that, a message that came in the very moment of a press was missed until the next change (found by the test of random order).
- **A phone says how far it has read,** and is sent what came after: new messages, changed ones, and the names of those that are gone. Late to the live, it is sent the newest 400.
- **At the word a phone asks for the chat alone** (`seeChat`), and the service answers with the live where more than the chat moved. The server answers from its memory, which it brings up to date once for each word and not once for each phone. Such an asking is no word that the phone is there: that has its own time.
- **What the rules tell about a message goes to whoever asked, and to nobody else:** that one was written, is gone, was hidden or shown again, and that the reports changed. Everybody else sees it in the chat itself. The stand-in tells everybody, as the rules say; no page takes any of these (28 December 2026), and one that is to must ask for it here.
- **Everybody whose words a phone shows is named to it each time,** and whether they run the live: with only what changed, a moderator's older words would have lost their mark.
- **A part that arrives late brings nothing back.** Each part says how far it was read, and one that was read less far than the phone holds is passed over.
- **In a burst the room is told twice a second at most** by one server, of all that came. Whoever writes waits for that, half a second at most; nobody else does.

**If something else is to stand beside the number later** (the ayah, for a recitation that is followed by itself): today's app takes the word only when all of it is digits, and one with anything more tells it nothing. So either the word stays all digits and the other thing goes another way that old apps pass over, or it stands after a space, `12000007 2:255`, once every app in the house reads the digits before the first space. The number must stay the first thing in it and must only rise; whoever writes the longer word writes the highest number it has seen. *Not built.*

| | Today's service | The new service |
|---|---|---|
| **Today's app** | As it is | Works. It names no place it has read to, and is sent the whole chat each time, as today |
| **The new app** | Works. It is sent the whole chat and takes it; `seeChat` is asked only of a service that has shown it knows it | As above |

## The change of service

`account`, `house` and `tick` each write a live, so the three are deployed together, **in an hour with no live and no chat kept after one.** If one runs after all (held by two tests in `test/chat.test.ts`, on the record as the service of before kept it):

- **It goes on.** Whoever is in it stays, the stage and the place are as they were, and every phone takes the new state, since its number is higher than any before.
- **Its chat comes up empty.** The messages of before are not carried over. What is written from then on is shown to everybody.
- **Nothing of it stays behind.** The words of before lie in the live's own record, sent to nobody, until the live next changes: somebody comes, leaves or raises a hand, or the reciter does anything. Its end takes them in any case, and so does the clock for a kept chat.
- **On a phone of the new app** the old chat is let go with the first answer of the new service, whatever was asked: a press, a message or a look (`HeldChatTest`). Nothing is shown twice. A message whose answer was lost as the service changed is sent again under its own name, and is there once.
- **What somebody has typed and not sent stays in their field.** It is the page's own, kept by the live and the person (`ChatMemory`), and no answer of the service touches it; only the end of the live forgets it.
- **What was told in the last minute** may be said once more on a phone, since it is counted anew.

**Going back is the dangerous direction:** the number falls, and no phone takes a lower one. A phone in a live that runs would stand still, and would not learn that it ended. So a live is ended *before* the service goes back, never after. Messages of the new service would then lie under a record that the old one does not look into, until its clock deletes the live's record with everything under it, ten minutes after the end. *Tried once, on 28 December 2026, with the two services' own code over one database in memory.*

## When it ends

- **The live is over:** its end is kept first, and then every message is deleted. One that was being written in that instant takes itself away (step 4). What a server that died left behind goes with the live's record, ten minutes later.
- **A chat the reciter kept** stays for its two hours, as today.
- **An account is deleted:** its messages lose their words and their writer at once, and its reports, its «أعجبني» and its «لم يعجبني» are taken off others' messages, and so is its being named in them: its name stays there as the other person's words, and names nobody.
- **A server's memory** holds the words while people ask, and forgets them at the first asking after the live is over, or when Google stops the server. Nothing else of the chat is anywhere.

## A guard for one person who floods

**Ten messages in any fifteen seconds,** a rule of `ChatRules`, so the stand-in has it too. The eleventh is refused as `TooSoon`, for which the page says «تمهّل قليلًا».

*Why ten in fifteen:* it is a message every second and a half, kept up for fifteen seconds. Short answers come in bursts of three to five, and nobody who types reaches ten. The trial's flood, four a second, is stopped after two and a half. Deleted messages count, so deleting is no way round, and a person's phones count together. The app says of an eleventh what it says of any message that was not sent, with its way to send it again, until the chat's page says the words.

## What it costs

*What is kept of a message and who wrote it lately are two writings, so these figures are a little higher than the first ones on this page.* An hour, fifty listeners in the room, an ayah every eight seconds, 600 messages, answered by two servers. On paper; not measured on the real project.

| | Free | Today | With this |
|---|---|---|---|
| Readings of the database | 50,000 a day | 165,000 | 57,000 |
| Writings | 20,000 a day | 58,000 | 14,000 to 17,000 |
| Sent to the phones | 5 GB a month | 3.6 GB | 0.1 GB |
| Sent to one phone | | 72 MB | 1.5 MB |

**In money, past the free part:** such an hour is about **50 US cents today,** nearly all of it the chat sent again and again, and about **1 cent with this.** (Google's default prices, read 28 December 2026: 3 cents for 100,000 readings, 9 for 100,000 writings, 12 for a GB sent. Belgium's own were not on the page. The servers' working time is not counted.)

**The second cause: "I am here".** Every asking writes that the phone was heard, so an hour with *no message at all* is 25,500 writings, past the free part by itself. realtime.md says that three hours fit in a day: it counted the renewals alone, and is corrected with this. **The mend:** a listener's asking does not write it again within twenty seconds of the last time this server did. Then the service tells the phone to come back when the *written* moment says it is due, which it already does with every answer. So the dates the rules read stay exact ([#406](https://github.com/Besoabulubbad/albayt/pull/406)). The reciter's own three seconds stay as they are.

The readings stay a little above the free part: one fifth of a cent an hour. They could come down by answering a whole live from memory. *Not proposed now:* it is a larger change, for almost nothing.

## What was weighed

| Another way | Why not |
|---|---|
| Only a guard, and the chat where it is | Four people writing are still in the reciter's way |
| One record for the whole chat, beside the live | The smallest change, and it does free the reciter. But messages then wait for each other on it, and each one rewrites all 400 |
| The words sent through the voice room | The quickest, with no reading at all. But everybody in the room would be handed every word: who blocked the writer, who only listens from the card, and a hidden message. And the words would pass through the Mac, where an order "never holds anything said in a live" ([ADR 0059](../adr/0059-on-the-houses-wifi-first-and-the-services-orders-fetched-by-the-mac.md)) |
| Phones that listen to the database | The database's library in the app, and a place in it that phones may read ([ADR 0057](../adr/0057-the-sign-ins-libraries-on-android.md) has neither) |

## Measured

28 December 2026, in the emulator suite on this Mac (`firebase/functions/emulator/load/chat.ts`), forty seconds each: ten listeners, the place moves every 1.2 seconds, and in an eager chat a message leaves every quarter of a second. **The reciter's longest wait for his own press,** in milliseconds:

| The scene | Servers | Before | With this |
|---|---|---|---|
| Nobody writes | One for each ask | 39 | 52 |
| | One; three | | 19; 17 |
| Nobody writes, 400 messages stand in the chat | One for each ask | 105 | 68 |
| An eager chat | One for each ask | **It falls,** after 23 seconds | 79, and 1,563 the second time |
| | One | 56 | 16; 42 |
| | Three | **3,496** | 21 |
| An eager chat that holds 400 already | One for each ask | **It falls,** after 3 seconds | 84 |
| | One | 124 | 90; 30; 17 |
| | Three | **2,868** | 26 |
| The same, with phones of today's app | Three | | 29 |
| An eager chat, fifty listeners | Three | | 30 |

- **A message is on every phone** within 0.76 seconds, with one server or three, and with fifty listeners within 0.6. Before it was up to 4.3 with three. (The emulator's own way: up to 2.6, below.) Nobody was let go in any scene of the new service, and every message arrived.
- **What was sent** to eleven phones in those forty seconds with 400 messages standing: 80 MB before, 3 MB with this.
- **One press waited 1,563 milliseconds,** in the second of two runs the emulator's own way. By the emulator's log no ask worked longer than 474 in that run (a message that waits to tell the room), so at least 1,089 of them were spent outside our code. *Where, is not measured.* My reading is that the emulator was starting a server, since that way it runs one for each ask in flight (up to twelve at once in that run), and the messages that took more than a second there were all among the first nine. With one server or three there was no such press in eleven runs. Google takes up to eighty asks in one server; what its own take to start is not measured either.
- **The bar, "no more than twice the quiet scene", was missed in two of the nine eager runs** with one server or three: 90 and 42, where the quiet scene had 19. All nine are under a tenth of a second, and the 90 did not come back in two more runs. A single run on a busy Mac tells no finer than that.

## What stays unknown

- **How Google's own database bears two writers of one record.** Everything here is measured against the emulator's. After this change no message is a second writer of the live's record, so the question no longer touches the reciter through the chat. It still does through fifty people who enter, or raise a hand, in one instant.
- **A measure on the real project** would take a live of made-up people: some sixty made-up accounts, one live of about ten minutes with this same measurement, and their deletion after. It is for the owner to allow, on a day with no live of his.

## Held by

- **The measurement** (`firebase/functions/emulator/load/chat.ts`), run before and after with the same scenes ([the figures](#measured)). The bar: with one server and with three, the reciter's longest wait beside the eager chat is no more than twice what it is in the quiet scene; nobody is let go; and a message is on every phone within a second.
- The rules' tests with the guard, the seam's contract on the stand-in and on the service, a test for each thing under "When it ends", and the whole suite.
