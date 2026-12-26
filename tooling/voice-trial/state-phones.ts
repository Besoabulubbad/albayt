/**
 * Ten of the fifty phones of `state.test.ts`, in a process of their own. LiveKit's client for Node slows as one
 * process holds more rooms (the fiftieth join took ten seconds), so the phones are spread over five processes,
 * and each hands what its phones were told to the test, with the moment by the Mac's clock.
 */
import { Phone } from "./world.ts";

type Ask = { id: number; cmd: "join"; name: string; pass: string } | { id: number; cmd: "leave"; name: string };

const phones = new Map<string, { phone: Phone; handed: number }>();

process.on("message", (ask: Ask) => {
  void (async () => {
    if (ask.cmd === "join") phones.set(ask.name, { phone: await Phone.join(ask.pass, { listen: false }), handed: 0 });
    if (ask.cmd === "leave") {
      await phones.get(ask.name)?.phone.leave();
      phones.delete(ask.name);
    }
    process.send!({ done: ask.id });
  })();
});

setInterval(() => {
  for (const [name, held] of phones) {
    const told = held.phone.told;
    if (told.length === held.handed) continue;
    const fresh = told.slice(held.handed).map((said) => ({ at: performance.timeOrigin + said.at, topic: said.topic, payload: said.payload }));
    held.handed = told.length;
    process.send!({ name, told: fresh });
  }
}, 2);
