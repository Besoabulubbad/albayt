// Pushes a recording through the listening engine as a live would, a tenth of a second at a time, and saves what it
// reports (docs/testing/verse-tracking.md, layer 3).
//
//   ENGINE=folder node replay.mjs OUT_FOLDER RECORDING.wav...
//
// ENGINE is a folder outside the repository: node_modules with @tilawa/core and onnxruntime-node, and model/ with
// model.onnx, verifier.onnx and their manifests. The engine is given its files, so it fetches none, and its usage
// counts are off. Each line written is one report, its parts a tab apart: the sound's milliseconds pushed when it
// came, the engine's own clock, its state, and the places it names, each as surah:ayah:word:confidence.
import { mkdirSync, writeFileSync } from "node:fs";
import { basename, join } from "node:path";
import { pathToFileURL } from "node:url";

const engine = process.env.ENGINE;
const { createTilawa, readWav } = await import(pathToFileURL(join(engine, "node_modules/@tilawa/core/dist/node.js")).href);
const [out, ...recordings] = process.argv.slice(2);
mkdirSync(out, { recursive: true });
const tilawa = await createTilawa({ modelDir: join(engine, "model"), telemetry: false, threads: Number(process.env.THREADS ?? 1) });
for (const wav of recordings) {
  const { samples, sampleRate } = await readWav(wav);
  const session = tilawa.startFreeRecitation();
  const lines = [];
  let pushed = 0;
  session.subscribe((e) => {
    if (e.type !== "position") return;
    const places = e.observed.map((o) => `${o.word.surah}:${o.word.ayah}:${o.word.word}:${o.confidence.toFixed(4)}`);
    lines.push([Math.round(pushed), Math.round(e.timeMs), e.state, places.join(" ")].join("\t"));
  });
  const step = Math.round(sampleRate / 10);
  const began = performance.now();
  let slowest = 0;
  for (let i = 0; i < samples.length; i += step) {
    const at = performance.now();
    pushed = (Math.min(i + step, samples.length) / sampleRate) * 1000;
    await session.pushAudio(samples.subarray(i, i + step), sampleRate);
    slowest = Math.max(slowest, performance.now() - at);
  }
  await session.end();
  const seconds = samples.length / sampleRate;
  const took = (performance.now() - began) / 1000;
  writeFileSync(join(out, basename(wav, ".wav") + ".tsv"), lines.join("\n") + "\n");
  console.log(`${basename(wav)} ${seconds.toFixed(0)} s in ${took.toFixed(1)} s, ${(seconds / took).toFixed(0)} times as fast, ` +
    `slowest tenth ${slowest.toFixed(0)} ms, ${lines.length} reports, ${Math.round(process.memoryUsage().rss / 1048576)} MB`);
}
await tilawa.dispose();
