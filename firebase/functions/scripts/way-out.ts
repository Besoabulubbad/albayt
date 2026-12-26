/**
 * The way out, rehearsed (docs/research/accounts-on-firebase.md, "Leaving Firebase later"): reads an export of the
 * database and of the sign-ins with no Firebase code at all, and finds a person by the provider's lasting id alone.
 *
 *   node --experimental-strip-types scripts/way-out.ts <export folder> <the provider's id> [provider]
 *
 * The database's export is the format Google's managed export writes too: a LevelDB log, each record one entity as
 * a protocol buffer. Both are read here by hand, with Node's own library and nothing else, so that what a server of
 * our own would need to load the data is in this one file.
 */
import { readFileSync, readdirSync, statSync } from "node:fs";
import { join } from "node:path";

// A LevelDB log: 32 KiB blocks of records, each with a 7-byte head (4 of checksum, 2 of length, 1 of kind).
const BLOCK = 32768;
const HEAD = 7;
const [FULL, FIRST, MIDDLE, LAST] = [1, 2, 3, 4];

export function records(log: Buffer): Buffer[] {
  const whole: Buffer[] = [];
  let parts: Buffer[] = [];
  let at = 0;
  while (at + HEAD <= log.length) {
    const left = BLOCK - (at % BLOCK);
    if (left < HEAD) {
      at += left;
      continue;
    }
    const length = log.readUInt16LE(at + 4);
    const kind = log[at + 6];
    const data = log.subarray(at + HEAD, at + HEAD + length);
    at += HEAD + length;
    if (kind === 0 && length === 0) continue;
    if (kind === FULL) whole.push(data);
    else if (kind === FIRST) parts = [data];
    else if (kind === MIDDLE) parts.push(data);
    else if (kind === LAST) whole.push(Buffer.concat([...parts, data]));
    else throw new Error(`a record of a kind this reader does not know: ${kind}`);
  }
  return whole;
}

// A protocol buffer, read without its schema: each field is a number, a kind of wire, and a value.
type Field = { number: number; wire: number; value: bigint | Buffer | Field[] };

export function fields(data: Buffer, from = 0, until = data.length, group = 0): { read: Field[]; at: number } {
  const read: Field[] = [];
  let at = from;
  const varint = (): bigint => {
    let value = 0n;
    for (let shift = 0n; ; shift += 7n) {
      const byte = data[at++];
      value |= BigInt(byte & 0x7f) << shift;
      if ((byte & 0x80) === 0) return value;
    }
  };
  while (at < until) {
    const key = Number(varint());
    const [number, wire] = [key >> 3, key & 7];
    if (wire === 0) read.push({ number, wire, value: varint() });
    else if (wire === 1) {
      read.push({ number, wire, value: data.subarray(at, at + 8) });
      at += 8;
    } else if (wire === 2) {
      const length = Number(varint());
      read.push({ number, wire, value: data.subarray(at, at + length) });
      at += length;
    } else if (wire === 3) {
      const inner = fields(data, at, until, number);
      read.push({ number, wire, value: inner.read });
      at = inner.at;
    } else if (wire === 4) {
      if (number !== group) throw new Error("a group that ends where it did not begin");
      return { read, at };
    } else if (wire === 5) {
      read.push({ number, wire, value: data.subarray(at, at + 4) });
      at += 4;
    } else throw new Error(`a kind of wire this reader does not know: ${wire}`);
  }
  return { read, at };
}

const one = (of: Field[], number: number): Field | undefined => of.find((field) => field.number === number);
const all = (of: Field[], number: number): Field[] => of.filter((field) => field.number === number);
const text = (field: Field | undefined): string | undefined =>
  field === undefined ? undefined : (field.value as Buffer).toString("utf8");

// An entity as the export keeps it (Datastore's EntityProto): a key with its path, and properties.
const [KEY, PATH, PROPERTY, RAW_PROPERTY] = [13, 14, 14, 15];
const [ELEMENT, ELEMENT_TYPE, ELEMENT_ID, ELEMENT_NAME] = [1, 2, 3, 4];
const [MEANING, NAME, MULTIPLE, VALUE] = [1, 3, 4, 5];
const [INT, BOOL, STRING, DOUBLE] = [1, 2, 3, 4];
const [MEANING_ENTITY, MEANING_EMPTY_LIST] = [19, 24];

function value(property: Field[]): unknown {
  const meaning = Number((one(property, MEANING)?.value as bigint | undefined) ?? 0n);
  if (meaning === MEANING_EMPTY_LIST) return [];
  const held = fields(one(property, VALUE)?.value as Buffer).read;
  if (held.length === 0) return null;
  const [int, bool, string, double] = [one(held, INT), one(held, BOOL), one(held, STRING), one(held, DOUBLE)];
  if (string !== undefined) {
    // A map is an entity inside the value.
    return meaning === MEANING_ENTITY ? properties(fields(string.value as Buffer).read) : text(string);
  }
  if (int !== undefined) return Number(BigInt.asIntN(64, int.value as bigint));
  if (bool !== undefined) return (bool.value as bigint) !== 0n;
  if (double !== undefined) return (double.value as Buffer).readDoubleLE(0);
  return { unread: held.map((field) => field.number) };
}

function properties(entity: Field[]): Record<string, unknown> {
  const read: Record<string, unknown> = {};
  for (const field of [...all(entity, PROPERTY), ...all(entity, RAW_PROPERTY)]) {
    const property = fields(field.value as Buffer).read;
    const name = text(one(property, NAME)) as string;
    const held = value(property);
    const many = (one(property, MULTIPLE)?.value as bigint | undefined) === 1n;
    if (many) read[name] = [...((read[name] as unknown[] | undefined) ?? []), held];
    else read[name] = held;
  }
  return read;
}

export interface Kept {
  /** `accounts/{id}`, `requests/{id}/said/{line}`: the document's path. */
  path: string;
  data: Record<string, unknown>;
}

export function entity(record: Buffer): Kept {
  const read = fields(record).read;
  const key = fields(one(read, KEY)?.value as Buffer).read;
  const path = fields(one(key, PATH)?.value as Buffer).read;
  const parts = all(path, ELEMENT).flatMap((element) => {
    const held = element.value as Field[];
    const id = one(held, ELEMENT_ID);
    return [text(one(held, ELEMENT_TYPE)), text(one(held, ELEMENT_NAME)) ?? String(id?.value)];
  });
  return { path: parts.join("/"), data: properties(read) };
}

/** Every file of an export's folder, at any depth. */
function files(folder: string): string[] {
  return readdirSync(folder).flatMap((name) => {
    const path = join(folder, name);
    return statSync(path).isDirectory() ? files(path) : [path];
  });
}

/** Everything an export of the database holds. */
export function database(folder: string): Kept[] {
  const logs = files(folder).filter((path) => /output-\d+$/.test(path));
  return logs.flatMap((log) => records(readFileSync(log)).map(entity));
}

interface SignIn {
  localId: string;
  providerUserInfo?: { providerId: string; rawId: string }[];
}

if (process.argv[1]?.endsWith("way-out.ts")) {
  const [folder, subject, provider = "google.com"] = process.argv.slice(2);
  const kept = database(join(folder, "firestore_export"));
  // The person, by the provider's lasting id alone: no Firebase id is needed to find them.
  const account = kept.find(
    (each) => /^accounts\/[^/]+$/.test(each.path) && (each.data.subject as Record<string, string> | undefined)?.[provider] === subject,
  );
  const id = account?.path.split("/")[1];
  const signIns = (JSON.parse(readFileSync(join(folder, "auth_export", "accounts.json"), "utf8")) as { users: SignIn[] }).users;
  const signIn = signIns.find((user) => user.providerUserInfo?.some((info) => info.providerId === provider && info.rawId === subject));
  console.log(
    JSON.stringify({
      documents: kept.length,
      collections: [...new Set(kept.map((each) => each.path.split("/")[0]))].sort(),
      signIns: signIns.length,
      account: account ?? null,
      under: kept.filter((each) => id !== undefined && each.path.startsWith(`accounts/${id}/`)).map((each) => each.path),
      // The sign-ins' export names the same person by the same provider's id, with no help from the database.
      signInAgrees: signIn !== undefined && signIn.localId === id,
    }),
  );
}
