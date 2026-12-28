// What stands in the engine's place in `follow.test.ts`: it names the pitch it hears as an ayah of الفاتحة, 400 Hz as
// the first, 700 Hz as the second and so on, word by word, and from its beginning again when it ends. So a voice that
// is not the reciter's shows itself in the window by its ayah. Two pitches at once are two ayahs, in turn. At 1600 Hz,
// the fifth, it is slower than the sound.
const PITCHES = [400, 700, 1000, 1300, 1600, 1900, 2200];
const WORDS = [4, 4, 2, 3, 4, 3, 9];
const LOUD = 0.02;
const SLOW = 1600;
const HEARS_A_TENTH_IN_MS = 300;

function level(samples, hz, rate) {
  const c = 2 * Math.cos((2 * Math.PI * hz) / rate);
  let a = 0;
  let b = 0;
  for (const sample of samples) [a, b] = [sample + c * a - b, a];
  return (Math.sqrt(a * a + b * b - c * a * b) * 2) / samples.length;
}

export async function createTilawa({ telemetry }) {
  // As the engine is to be started: its own counts off, and those of the library under it.
  if (telemetry !== false || process.env.TILAWA_TELEMETRY !== "0" || process.env.ORT_DISABLE_TELEMETRY !== "1") {
    throw new Error("the counts are to be off");
  }
  // And with nothing of the voice server's key.
  if (Object.keys(process.env).some((name) => /LIVEKIT|SECRET|KEY/.test(name))) throw new Error("the ear holds a key");
  return {
    startFreeRecitation() {
      const listeners = new Set();
      const words = new Map();
      let over = false;
      return {
        subscribe: (listener) => (listeners.add(listener), () => listeners.delete(listener)),
        async pushAudio(samples, rate) {
          if (level(samples, SLOW, rate) >= LOUD) await new Promise((heard) => setTimeout(heard, HEARS_A_TENTH_IN_MS));
          PITCHES.forEach((hz, at) => {
            if (over || level(samples, hz, rate) < LOUD) return;
            const word = ((words.get(hz) ?? 0) % WORDS[at]) + 1;
            words.set(hz, word);
            for (const listener of listeners) listener({ type: "position", state: "locked", observed: [{ word: { surah: 1, ayah: at + 1, word }, confidence: 0.9 }] });
          });
        },
        dispose: () => void (over = true),
      };
    },
  };
}
