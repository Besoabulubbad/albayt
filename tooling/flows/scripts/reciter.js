// What the reciter's side on the Mac does (tooling/voice-trial/reciter.ts), asked from a flow: DOES names his act, or
// one of two things to be so of the person on the phone, by a second listener's ear: `heard`, `silent`.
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
  // A voice would be a stretch; a microphone that is open and says nothing still sends pieces of sound.
  if (DOES === 'silent' && ear.pieces > 0) throw new Error('not silent: ' + ear.pieces + ' ; ' + ear.stretches.join(' ; '))
} else {
  var said = ask('/' + DOES)
  if (DOES === 'play' && said.lastPieceAfterTheAnswer !== null && said.lastPieceAfterTheAnswer > 250) {
    throw new Error('heard ' + said.lastPieceAfterTheAnswer + ' ms after he was told that he recites')
  }
}
