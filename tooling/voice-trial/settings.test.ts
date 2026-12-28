/**
 * "Nothing is recorded" (docs/testing/live.md, layer 3: "recording features are off in its settings (a test reads
 * them)"; the trial's question 4). Two readings: the settings file, key by key; and the running server, asked to
 * record by someone who holds its key, which is more than any phone ever holds.
 *
 * LiveKit records and brings sound in from outside through two programs of their own, Egress and Ingress, which a
 * server reaches over Redis. So "off" is: neither program is installed, and the settings name no Redis. A key this
 * test does not know fails it, so that a setting cannot be added without being read here.
 */
import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import { readFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { after, test } from "node:test";
import { fileURLToPath } from "node:url";
import { claims, signed } from "../../firebase/functions/src/accounts/token.ts";
import { KEPT, PORT, Phone, aRoom, asService, joinAnswer, key, makeRoom, passFor, record } from "./world.ts";

const HERE = dirname(fileURLToPath(import.meta.url));
// LiveKit's client keeps its own thread; the test program ends when the tests have.
after(() => void setTimeout(() => process.exit(process.exitCode ?? 0), 200));

/** The settings as paths and values. The file is plain: keys, numbers, words, and one list. */
function settings(text: string): Map<string, string> {
  const out = new Map<string, string>();
  const path: { indent: number; name: string }[] = [];
  for (const raw of text.split("\n")) {
    const line = raw.replace(/\s+#.*$/, "");
    if (line.trim() === "" || line.trim().startsWith("#")) continue;
    const indent = line.length - line.trimStart().length;
    while (path.length > 0 && path[path.length - 1].indent >= indent) path.pop();
    const at = path.map((part) => part.name).join(".");
    const item = /^\s*- (.+)$/.exec(line);
    if (item) {
      out.set(at, [out.get(at), item[1].trim()].filter(Boolean).join(" | "));
      continue;
    }
    const pair = /^\s*([a-z_0-9]+):\s*(.*)$/.exec(line);
    assert.ok(pair, `a line of the settings this test cannot read: ${raw}`);
    if (pair[2] === "") path.push({ indent, name: pair[1] });
    else out.set([at, pair[1]].filter(Boolean).join("."), pair[2]);
  }
  return out;
}

const EXPECTED: Record<string, string> = {
  port: "7880",
  "rtc.tcp_port": "7881",
  "rtc.udp_port": "7882",
  "rtc.use_external_ip": "false",
  "rtc.stun_servers": "THIS_MAC:7882",
  "room.auto_create": "false",
  "room.enabled_codecs": "mime: audio/opus | mime: audio/red",
  "room.enable_remote_unmute": "false",
  "room.empty_timeout": "300",
  "room.departure_timeout": "20",
  "token_revocation.enabled": "true",
  "token_revocation.ttl": "11m10s",
  "turn.enabled": "false",
  "logging.level": "info",
};

test("the settings file holds the keys this test knows, with these values, and nothing else", () => {
  const read = settings(readFileSync(join(HERE, "livekit.yaml"), "utf8"));
  assert.deepEqual(Object.fromEntries(read), EXPECTED);
  // Said outright, though the line above already says it: nothing that records, brings sound in, tells another
  // server what happens in a room, or holds a key.
  for (const never of ["redis", "ingress", "egress", "webhook", "agents", "sip", "prometheus", "keys", "key_file", "debug_handler_port"]) {
    assert.ok(![...read.keys()].some((name) => name === never || name.startsWith(`${never}.`)), never);
  }
});

test("the start script hands the server no setting of the shell's, and no key is in the repository's files", () => {
  const script = readFileSync(join(HERE, "server.sh"), "utf8");
  assert.match(script, /exec env -i PATH="\$PATH" HOME="\$HOME" livekit-server/, "an empty environment: no LIVEKIT_* variable reaches the server");
  assert.ok(!/--redis|--keys |LIVEKIT_KEYS/.test(script));
  const put = /^sed (.*) \\$/m.exec(script);
  assert.equal(
    put?.[1],
    '-e "s/THIS_MAC/$address/" -e "s/7880/$port/" -e "s/7881/$((port + 1))/" -e "s/7882/$((port + 2))/"',
    "the Mac's own address where the settings say THIS_MAC, the port it was asked for with the two after it, and nothing else",
  );
  // The mode for this Mac alone adds where sound is offered, and nothing else.
  const added = /sed 's\/\^rtc:\$\/rtc:\\\n([\s\S]*?)\/' /.exec(script);
  assert.ok(added);
  assert.deepEqual(
    added[1].split("\\\n").map((line) => line.trim()),
    ["interfaces:", "includes: [lo0]", "enable_loopback_candidate: true", "advertise_internal_ip: true"],
  );
  const k = key();
  for (const file of ["livekit.yaml", "server.sh", "load.sh", "world.ts", "package.json"]) {
    const text = readFileSync(join(HERE, file), "utf8");
    assert.ok(!text.includes(k.secret) && !text.includes(k.name), file);
  }
});

test("the running server cannot record or bring sound in, even for someone who holds its key", async () => {
  const room = aRoom("recording");
  await makeRoom(room);
  const phone = await Phone.join(passFor(room, "listener", false));
  const all = { roomRecord: true, roomAdmin: true, roomCreate: true, ingressAdmin: true, room };
  const file = { file: { filepath: "/tmp/never.ogg" } };
  const asks: [string, string, Record<string, unknown>][] = [
    ["Egress", "StartRoomCompositeEgress", { room_name: room, audio_only: true, ...file }],
    ["Egress", "StartParticipantEgress", { room_name: room, identity: "anyone", file_outputs: [{ filepath: "/tmp/never.mp4" }] }],
    ["Egress", "StartTrackCompositeEgress", { room_name: room, audio_track_id: "TR_any", ...file }],
    ["Egress", "StartTrackEgress", { room_name: room, track_id: "TR_any", file: { filepath: "/tmp/never.ogg" } }],
    ["Egress", "StartWebEgress", { url: "https://example.com", ...file }],
    ["Ingress", "CreateIngress", { input_type: "RTMP_INPUT", name: "never", room_name: room, participant_identity: "in" }],
  ];
  const answers: Record<string, unknown> = {};
  for (const [api, method, body] of asks) {
    const answer = await asService(method, body, all, api);
    answers[method] = { status: answer.status, ...answer.body };
    assert.notEqual(answer.status, 200, `${method} must not be done`);
    assert.ok(answer.status >= 400, method);
  }
  record("the server's answers to its own key asking it to record or to bring sound in", answers);
  // Telephones and LiveKit's agents are further ways for something that is not a person's phone to be in a room.
  const k = key();
  const nowS = Math.floor(Date.now() / 1000);
  const sip = signed({ iss: k.name, sub: "service", nbf: nowS - 5, exp: nowS + 60, video: all, sip: { admin: true, call: true } }, k.secret);
  const called = await asService("CreateSIPParticipant", { sip_trunk_id: "ST_none", sip_call_to: "+10000000000", room_name: room, participant_identity: "phone" }, {}, "SIP", sip);
  record("the server's answer to its own key asking it to bring a telephone call in", { status: called.status, ...called.body });
  assert.notEqual(called.status, 200);

  // And the room itself says it is not being recorded.
  assert.equal(phone.room.isRecording, false);
  const said = await asService("ListRooms", { names: [room] }, { roomList: true });
  assert.equal((said.body.rooms as { active_recording?: boolean }[])[0].active_recording ?? false, false);
  await phone.leave();
});

test("a phone that joins is told of no server but this one", async () => {
  const room = aRoom("told");
  await makeRoom(room);
  const told = await joinAnswer(passFor(room, "listener", false));
  record("what the server tells a phone that joins", told);
  const urls = told.iceServers.flatMap((server) => server.urls);
  assert.ok(urls.length > 0, "an empty list would bring the server's default back: Twilio's and Google's");
  const started = settings(readFileSync(join(KEPT, "settings.yaml"), "utf8")).get("rtc.stun_servers")!;
  assert.deepEqual(urls, [`stun:${started}`]);
  assert.match(started, /^(10\.0\.2\.2|192\.168\.\d+\.\d+|10\.\d+\.\d+\.\d+|172\.(1[6-9]|2\d|3[01])\.\d+\.\d+):\d+$/, "an address of a home network");
  assert.equal(Number(started.split(":")[1]), PORT + 2, "and the server's own port for sound");
});

test("no pass carries leave to record, to run a room or to use the server's own API", async () => {
  const k = key();
  for (const what of ["listens", "speaks", "recites"] as const) {
    const grant = (claims(k, "any-room", "any-person", what, 0) as { video: Record<string, unknown> }).video;
    assert.deepEqual(
      Object.keys(grant).sort(),
      what === "listens"
        ? ["canPublish", "canPublishData", "canSubscribe", "canUpdateOwnMetadata", "room", "roomJoin"]
        : ["canPublish", "canPublishData", "canPublishSources", "canSubscribe", "canUpdateOwnMetadata", "room", "roomJoin"],
    );
  }
  const room = aRoom("pass-records");
  await makeRoom(room);
  const pass = passFor(room, "reciter", true);
  for (const [api, method] of [["Egress", "StartRoomCompositeEgress"], ["Egress", "ListEgress"], ["Ingress", "CreateIngress"]]) {
    const answer = await asService(method, { room_name: room }, {}, api, pass);
    assert.ok(answer.status === 401 || answer.status === 403, `${method} with the reciter's pass: ${answer.status}`);
  }
});

test("the server's process holds no file open for writing but its own log", () => {
  // The one that listens on the trial's port: another may be running on this Mac, for a real live.
  const pid = execFileSync("lsof", ["-nP", "-t", `-iTCP:${PORT}`, "-sTCP:LISTEN"]).toString().trim().split("\n")[0];
  // lsof's fields: f is the descriptor, a its mode, t its type, n its name.
  const fields = execFileSync("lsof", ["-p", pid, "-Ffatn"]).toString().split("\n");
  const written: string[] = [];
  let one: Record<string, string> = {};
  for (const field of [...fields, "f"]) {
    if (field.startsWith("f")) {
      if (one.t === "REG" && (one.a === "w" || one.a === "u")) written.push(one.n);
      one = {};
    } else if (field.length > 0) one[field[0]] = field.slice(1);
  }
  record("regular files the server holds open for writing", written.map((name) => name.replace(/^.*\/build\//, "build/")));
  assert.ok(written.every((name) => name.endsWith(".log")), JSON.stringify(written));
  // Nothing of LiveKit's that records or brings sound in is installed on this Mac.
  for (const program of ["egress", "ingress", "livekit-egress", "livekit-ingress"]) {
    assert.throws(() => execFileSync("pgrep", ["-x", program]), `${program} is not running`);
  }
});
