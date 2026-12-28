// What the listeners' side on the Mac does or is sent (tooling/voice-trial/listeners.ts), asked from a flow: DOES is an
// address of that program, or one of the things below to be so of what each of them is sent.
//   chat:on, chat:off                   for everyone, with the live reciting in the second (play closes both at once)
//   reads:<words>, not:<words>          the newest messages of everyone who is still in it
//   stopped:<who>                       that person is told that they may not write any more
//   refused:<why> <address>             the rules say no, with that word
//   gone:<words>                        no document of the service holds them
//   wheel:<surah>:<ayah>                the wheel of the first of them is on that ayah, or comes to it at once
function ask(path) {
  var answer = http.get(LISTENERS + path)
  if (!answer.ok) throw new Error(path + ': ' + answer.body)
  return json(answer.body)
}

function holds(what, so) {
  if (!so) throw new Error(DOES + ': ' + what)
}

var cut = DOES.indexOf(':')
var kind = cut < 0 ? '' : DOES.substring(0, cut)
var about = DOES.substring(cut + 1)

if (kind === '') {
  var done = ask(DOES)
  holds('refused, ' + done.refused, !done.refused || done.refused.length === 0)
} else if (kind === 'refused') {
  var said = ask(about.substring(about.indexOf(' ') + 1))
  holds('the rules said ' + said.refused, said.refused === about.substring(0, about.indexOf(' ')))
} else if (kind === 'gone') {
  holds('the service still holds them', ask('/kept?text=' + encodeURIComponent(about)).kept === false)
} else if (kind === 'wheel') {
  var wheel
  for (var looks = 0; looks < 20 && !(wheel && wheel.ayah === about); looks++) {
    wheel = ask('/wheel')
    var next = Date.now() + 200
    while (wheel.ayah !== about && Date.now() < next) {}
  }
  holds(JSON.stringify(wheel), wheel.ayah === about)
} else {
  // What a phone is sent is on its way for a moment after the press.
  var each
  var so = false
  for (var tries = 0; tries < 20 && !so; tries++) {
    each = ask('/state').each
    var here = each.filter(function (one) { return !one.sees && !one.removed })
    if (kind === 'chat') {
      so = here.every(function (one) { return about === 'on' ? one.chatOpen : !one.chatOpen && one.phase === 'Reciting' })
    } else if (kind === 'reads') {
      so = here.length > 0 && here.every(function (one) { return one.last.indexOf(about) >= 0 })
    } else if (kind === 'not') {
      so = here.length > 0 && here.every(function (one) { return one.last.indexOf(about) < 0 })
    } else if (kind === 'stopped') {
      so = each[Number(about)].stopped === true
    }
    if (!so) {
      var until = Date.now() + 300
      while (Date.now() < until) {}
    }
  }
  holds(JSON.stringify(each), so)
}
