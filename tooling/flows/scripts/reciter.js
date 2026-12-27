// What the reciter's side on the Mac does (tooling/voice-trial/reciter.ts), asked from a flow: DOES names his act, or
// one of three things to be so of the person on the phone, by a second listener's ear: `heard` with a voice, `silent` with
// not one frame, or `opens`, by itself and after his last press.
function ask(path) {
  var answer = http.get(RECITER + path)
  if (!answer.ok) throw new Error(path + ': ' + answer.body)
  return json(answer.body)
}

if (DOES === 'heard' || DOES === 'silent') {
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
