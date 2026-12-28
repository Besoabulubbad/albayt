// What the reciter's side on the Mac does (tooling/voice-trial/reciter.ts), asked from a flow: DOES names his act, or
// one of three things to be so of the person on the phone, by a second listener's ear: `heard` with a voice, `silent` with
// not one frame, or `opens`, by itself and after his last press. Of the chat, by what another listener is sent:
//   reads:<words>, not:<words>          they are among its newest messages, or in none of them
//   reported:<n>                        so many messages stand reported before him
//   closed                              the chat is off for everyone
//   gone:<words>                        no document of the service holds them
function ask(path) {
  var answer = http.get(RECITER + path)
  if (!answer.ok) throw new Error(path + ': ' + answer.body)
  return json(answer.body)
}

var cut = DOES.indexOf(':')
var kind = cut < 0 ? DOES : DOES.substring(0, cut)
var about = DOES.substring(cut + 1)

if (kind === 'gone') {
  if (ask('/kept?text=' + encodeURIComponent(about)).kept) throw new Error('the service still holds: ' + about)
} else if (['reads', 'not', 'reported', 'closed'].indexOf(kind) >= 0) {
  // What a phone is sent is on its way for a moment after the press.
  var chat
  var so = false
  for (var tries = 0; tries < 20 && !so; tries++) {
    chat = ask('/said')
    if (kind === 'reads') so = chat.last.indexOf(about) >= 0
    if (kind === 'not') so = chat.last.indexOf(about) < 0
    if (kind === 'reported') so = chat.reported === Number(about)
    if (kind === 'closed') so = !chat.chatOpen
  }
  if (!so) throw new Error(DOES + ', and the others see ' + JSON.stringify(chat))
} else if (DOES === 'heard' || DOES === 'silent') {
  // Two seconds of the ear, once what was on its way has arrived.
  var until = Date.now() + 2600
  while (Date.now() < until) {}
  var ear = ask('/sounds?ms=2000')
  if (DOES === 'heard' && ear.stretches.length === 0) throw new Error('nobody heard them')
  if (DOES === 'silent' && ear.frames > 0) throw new Error('not silent: ' + ear.frames + ' frames ; ' + ear.stretches.join(' ; '))
} else {
  var said = ask('/' + DOES)
  if ((DOES === 'opens' || DOES.indexOf('short') === 0) && (said.heardAfter === null || said.theLiveSaysSoAfter === null)) throw new Error('it did not open')
  if (DOES === 'play' && said.lastFrameAfterTheAnswer !== null && said.lastFrameAfterTheAnswer > 250) {
    throw new Error('heard ' + said.lastFrameAfterTheAnswer + ' ms after he was told that he recites')
  }
}
