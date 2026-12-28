/**
 * The built functions in one ordinary process that takes many asks at once, as Google's servers do (up to eighty in
 * one, by default). The emulator cannot: it starts a server for each ask in flight, or, with `--inspect-functions`,
 * one server that takes one ask at a time (read in firebase-tools 15.38.1: `RuntimeWorkerPool.getIdleWorker`,
 * `FunctionsExecutionMode.SEQUENTIAL`). For `chat.ts` alone, inside `firebase/emulator.sh`, against the emulator's
 * own database: `node emulator/load/server.mjs <port>`.
 */
process.env.FUNCTIONS_EMULATOR = "true";
process.env.FIREBASE_DEBUG_MODE = "true";
process.env.FIREBASE_DEBUG_FEATURES = JSON.stringify({ skipTokenVerification: true });
if (!process.env.FIRESTORE_EMULATOR_HOST || process.env.GCLOUD_PROJECT !== "demo-albayt") {
  throw new Error("this runs against the emulator's database alone, under the made-up project");
}
const { default: express } = await import("express");
const { house } = await import("../../lib/index.js");
const app = express();
app.use(express.json({ limit: "10mb" }));
app.post("/house", (request, response) => house(request, response));
// Express hands a port that is taken to this same callback: without a look at it, whoever holds the port is measured.
app.listen(Number(process.argv[2]), "127.0.0.1", (error) => {
  if (error) throw error;
  process.stdout.write("ready\n");
});
