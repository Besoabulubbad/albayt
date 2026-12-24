/**
 * Telling phones that a version was published (ADR 0049). The function is given nothing it trusts: it reads the two
 * small files the releases publish, the newest version for everyone and the newest early version, and sends each
 * number to the phones that listen for it. A phone then asks for the small file itself; the message carries only
 * "a version is published" and its number.
 */

export const RELEASES = "https://github.com/Besoabulubbad/albayt/releases";
export const EVERYONE = { topic: "updates", file: `${RELEASES}/latest/download/latest.json` };
export const EARLY = { topic: "updates-early", file: `${RELEASES}/download/early/latest.json` };

/** One message to one subject. */
export interface Word {
  topic: string;
  code: number;
}

export interface AnnounceDeps {
  fetcher: typeof fetch;
  send: (word: Word) => Promise<void>;
  /** Waits between two looks at the published files. */
  wait: (ms: number) => Promise<void>;
}

/** The version's number in a small file, or null when it cannot be read. */
export async function published(fetcher: typeof fetch, file: string): Promise<number | null> {
  try {
    const response = await fetcher(file, { redirect: "follow", cache: "no-store" });
    if (!response.ok) return null;
    const code = ((await response.json()) as { versionCode?: unknown }).versionCode;
    return typeof code === "number" && Number.isInteger(code) && code > 0 ? code : null;
  } catch {
    return null;
  }
}

/**
 * Sends what is published. [expect] is the number the caller says it just published: a hint, never sent as it is.
 * The fixed addresses follow a new version within a minute or two, so while neither file shows that number yet the
 * function looks again, up to [looks] times. Whatever the files then say is what is sent.
 */
export async function announce(deps: AnnounceDeps, expect: unknown, looks = 8, gapMs = 15_000): Promise<Word[]> {
  const wanted = typeof expect === "number" && Number.isInteger(expect) ? expect : 0;
  let everyone: number | null = null;
  let early: number | null = null;
  for (let look = 0; look < Math.max(1, looks); look++) {
    if (look > 0) await deps.wait(gapMs);
    everyone = await published(deps.fetcher, EVERYONE.file);
    early = await published(deps.fetcher, EARLY.file);
    if (Math.max(everyone ?? 0, early ?? 0) >= wanted) break;
  }
  const words: Word[] = [];
  if (everyone !== null) words.push({ topic: EVERYONE.topic, code: everyone });
  // Whoever takes early versions is told of the newer of the two.
  const newest = Math.max(everyone ?? 0, early ?? 0);
  if (newest > 0) words.push({ topic: EARLY.topic, code: newest });
  for (const word of words) await deps.send(word);
  return words;
}
