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
  var stretches = ask('/sounds?ms=2000').stretches
  if (DOES === 'heard' && stretches.length === 0) throw new Error('nobody heard them')
  if (DOES === 'silent' && stretches.length > 0) throw new Error('heard: ' + stretches.join(' ; '))
} else {
  var said = ask('/' + DOES)
  if (DOES === 'play' && said.lastHeardAfterTheAnswer !== null && said.lastHeardAfterTheAnswer > 250) {
    throw new Error('heard ' + said.lastHeardAfterTheAnswer + ' ms after he was told that he recites')
  }
}
