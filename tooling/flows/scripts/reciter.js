// What the reciter's side on the Mac does (tooling/voice-trial/reciter.ts), asked from a flow: DOES names his act, or
// one of three things to be so of the person on the phone, by a second listener's ear: `heard` with a voice, `silent` with
// not one frame, or `opens`, by itself and after his last press. Of the chat, by what another listener is sent:
//   reads:<words>, not:<words>          they are among its newest messages, or in none of them
//   reported:<n>                        so many messages stand reported before him
//   closed                              the chat is off for everyone
//   gone:<words>                        no document of the service holds them
// Of a moderator on the phone, by what he and another listener, «عمر», are told and sent:
//   nudged:<n> <ayah>                   he was told of so many nudges, the last at that ayah and at no word of it, with the
//                                       name of who gave it; and «عمر» of none
//   nudged:<n> <ayah> word              the same, the last at a word of it
//   takenBack:<n>                       so many of them were taken back again
//   sees:<what>=<value>                 «عمر» is sent it: place, phase, ended, seat, open, stopped, removed; or `heard`, of his
//                                       voice
//   refused:<why> <act>                 the rules say no to that act, with that word
function ask(path) {
  var answer = http.get(RECITER + path)
  if (!answer.ok) throw new Error(path + ': ' + answer.body)
  return json(answer.body)
}

// Whether he was told of the nudges that [about] says, and he alone.
function nudged(told) {
  if (told.toOmar > 0) throw new Error('told to a listener: ' + JSON.stringify(told))
  if (kind === 'takenBack') return told.takenBack === Number(about)
  var parts = about.split(' ')
  return told.nudges === Number(parts[0]) && told.last !== null && told.last.by !== null &&
    told.last.ayah === Number(parts[1]) && (told.last.word !== null) === (parts[2] === 'word')
}

var cut = DOES.indexOf(':')
var kind = cut < 0 ? DOES : DOES.substring(0, cut)
var about = DOES.substring(cut + 1)

// «gone:words» asks whether those words are gone from the service; «gone» alone cuts his phone off.
if (kind === 'gone' && cut >= 0) {
  if (ask('/kept?text=' + encodeURIComponent(about)).kept) throw new Error('the service still holds: ' + about)
} else if (kind === 'refused') {
  var no = ask('/' + about.substring(about.indexOf(' ') + 1)).refused
  if (no !== about.substring(0, about.indexOf(' '))) throw new Error(DOES + ', and the rules said ' + no)
} else if (['reads', 'not', 'reported', 'closed', 'nudged', 'takenBack', 'sees'].indexOf(kind) >= 0) {
  // What a phone is sent is on its way for a moment after the press.
  var got
  var so = false
  for (var tries = 0; tries < 20 && !so; tries++) {
    var later = Date.now() + (tries > 0 ? 300 : 0)
    while (Date.now() < later) {}
    got = ask(kind === 'sees' ? '/sees' : kind === 'nudged' || kind === 'takenBack' ? '/told' : '/said')
    if (kind === 'reads') so = got.last.indexOf(about) >= 0
    if (kind === 'not') so = got.last.indexOf(about) < 0
    if (kind === 'reported') so = got.reported === Number(about)
    if (kind === 'closed') so = !got.chatOpen
    if (kind === 'nudged' || kind === 'takenBack') so = nudged(got)
    if (kind === 'sees') so = String(got[about.split('=')[0]]) === about.split('=')[1]
  }
  if (!so) throw new Error(DOES + ', and the others see ' + JSON.stringify(got))
} else if (DOES === 'heard' || DOES === 'silent') {
  // Two seconds of the ear, once what was on its way has arrived.
  var until = Date.now() + 2600
  while (Date.now() < until) {}
  var ear = ask('/sounds?ms=2000')
  if (DOES === 'heard' && ear.stretches.length === 0) throw new Error('nobody heard them')
  if (DOES === 'silent' && ear.frames > 0) throw new Error('not silent: ' + ear.frames + ' frames ; ' + ear.stretches.join(' ; '))
} else {
  var said = ask('/' + DOES)
  if (said.refused) throw new Error(DOES + ': refused, ' + said.refused)
  if ((DOES === 'opens' || DOES.indexOf('short') === 0) && (said.heardAfter === null || said.theLiveSaysSoAfter === null)) throw new Error('it did not open')
  if (DOES === 'play' && said.lastFrameAfterTheAnswer !== null && said.lastFrameAfterTheAnswer > 250) {
    throw new Error('heard ' + said.lastFrameAfterTheAnswer + ' ms after he was told that he recites')
  }
}
