import assert from "node:assert/strict";
import { test } from "node:test";

import { entity, fields, records } from "../scripts/way-out.ts";

/** A protocol buffer written by hand, as the export writes one. */
const varint = (value: number): number[] => {
  const bytes: number[] = [];
  let left = BigInt(value);
  do {
    const byte = Number(left & 0x7fn);
    left >>= 7n;
    bytes.push(left > 0n ? byte | 0x80 : byte);
  } while (left > 0n);
  return bytes;
};
const tag = (number: number, wire: number): number[] => varint((number << 3) | wire);
const bytes = (number: number, data: number[] | Buffer): number[] => [...tag(number, 2), ...varint(data.length), ...data];
const string = (number: number, text: string): number[] => bytes(number, Buffer.from(text));
const property = (name: string, value: number[], more: number[] = []): number[] =>
  bytes(14, [...string(3, name), ...bytes(5, value), ...more]);
const element = (type: string, name: string): number[] => [...tag(1, 3), ...string(2, type), ...string(4, name), ...tag(1, 4)];

function anEntity(name: string, properties: number[]): Buffer {
  const path = bytes(14, [...element("accounts", name)]);
  return Buffer.from([...bytes(13, [...string(13, "app"), ...path]), ...properties]);
}

/** A LevelDB log of [data], cut into records of at most [most] bytes so that it crosses blocks. */
function log(data: Buffer[], block = 32768): Buffer {
  const out: number[] = [];
  for (const record of data) {
    let at = 0;
    let first = true;
    do {
      const left = block - (out.length % block);
      if (left < 7) {
        out.push(...new Array<number>(left).fill(0));
        continue;
      }
      const take = Math.min(record.length - at, left - 7);
      const last = at + take === record.length;
      const kind = first && last ? 1 : first ? 2 : last ? 4 : 3;
      out.push(0, 0, 0, 0, take & 0xff, take >> 8, kind, ...record.subarray(at, at + take));
      at += take;
      first = false;
    } while (at < record.length);
  }
  return Buffer.from(out);
}

test("an entity is read whole: its path, its text, its numbers, a null, a list and a map", () => {
  const inner = [...property("google.com", string(3, "subject-1"))];
  const made = anEntity("the-id", [
    ...property("name", string(3, "اسم")),
    ...property("number", string(3, "12345678")),
    ...property("since", [...tag(1, 0), ...varint(20813)]),
    ...property("claimOwed", [...tag(2, 0), 0]),
    ...property("picture", []),
    ...property("open", string(3, "furqan"), [...tag(4, 0), 1]),
    ...property("open", string(3, "study"), [...tag(4, 0), 1]),
    ...property("none", [], [...tag(1, 0), 24]),
    ...property("subject", bytes(3, inner), [...tag(1, 0), 19]),
  ]);
  assert.deepEqual(entity(made), {
    path: "accounts/the-id",
    data: {
      name: "اسم",
      number: "12345678",
      since: 20813,
      claimOwed: false,
      picture: null,
      open: ["furqan", "study"],
      none: [],
      subject: { "google.com": "subject-1" },
    },
  });
});

test("records are put together across the log's blocks, however long", () => {
  const long = anEntity("long", [...property("text", string(3, "x".repeat(80_000)))]);
  const short = anEntity("short", [...property("text", string(3, "y"))]);
  const read = records(log([short, long, short, long, short]));
  assert.equal(read.length, 5);
  assert.deepEqual(read.map((record) => entity(record).path), ["accounts/short", "accounts/long", "accounts/short", "accounts/long", "accounts/short"]);
  assert.equal((entity(read[3]).data.text as string).length, 80_000);
  assert.ok(read[1].equals(long));
});

test("a group that ends where it did not begin is not read as something else", () => {
  assert.throws(() => fields(Buffer.from([...tag(1, 3), ...tag(2, 4)])));
});
