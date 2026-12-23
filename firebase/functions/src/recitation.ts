/**
 * The recitation proxy's logic (ADR 0007): the app asks for a surah's recitation by علي جابر, and only that. This code
 * holds the Quran Foundation token, never the app. It has no Firebase imports, so it is tested with Node's own runner.
 */

/** علي جابر on quran.com (chapter reciter 158). The only reciter the proxy serves (ADR 0007). */
export const ALI_JABER = 158;
export const ALLOWED_RECITERS: ReadonlySet<number> = new Set([ALI_JABER]);

/** Quran Foundation's environments. Prelive holds only surahs 1 and 2. */
export interface Environment {
  readonly authBase: string;
  readonly apiBase: string;
}
export const PRODUCTION: Environment = {
  authBase: "https://oauth2.quran.foundation",
  apiBase: "https://apis.quran.foundation",
};
export const PRELIVE: Environment = {
  authBase: "https://prelive-oauth2.quran.foundation",
  apiBase: "https://apis-prelive.quran.foundation",
};

/** Quran Foundation blocks default user agents; this one says who calls. */
const USER_AGENT = "albayt-recitation-proxy";

/** A failure the app can act on: the status to pass on, and nothing secret. */
export class ProxyError extends Error {
  readonly status: number;

  constructor(status: number, message: string) {
    super(message);
    this.status = status;
  }
}

type Fetch = typeof fetch;

/**
 * The access token, fetched with the client credentials (HTTP Basic) and kept until a minute before it expires
 * (tokens last an hour). [invalidate] drops it after a 401.
 */
export class TokenCache {
  readonly clientId: string;
  private readonly clientSecret: string;
  private readonly env: Environment;
  private readonly fetcher: Fetch;
  private readonly scope: string;
  private readonly now: () => number;
  private token: string | undefined;
  private expiresAt = 0;

  constructor(
    clientId: string,
    clientSecret: string,
    env: Environment,
    fetcher: Fetch,
    scope = "content.audio.read",
    now: () => number = Date.now,
  ) {
    this.clientId = clientId;
    this.clientSecret = clientSecret;
    this.env = env;
    this.fetcher = fetcher;
    this.scope = scope;
    this.now = now;
  }

  async get(): Promise<string> {
    if (this.token !== undefined && this.now() < this.expiresAt) return this.token;
    const basic = Buffer.from(`${this.clientId}:${this.clientSecret}`).toString("base64");
    const response = await this.fetcher(`${this.env.authBase}/oauth2/token`, {
      method: "POST",
      headers: {
        Authorization: `Basic ${basic}`,
        "Content-Type": "application/x-www-form-urlencoded",
        "User-Agent": USER_AGENT,
      },
      body: new URLSearchParams({ grant_type: "client_credentials", scope: this.scope }).toString(),
    });
    if (!response.ok) throw new ProxyError(502, `token request failed: ${response.status}`);
    const body = (await response.json()) as { access_token: string; expires_in: number };
    this.token = body.access_token;
    this.expiresAt = this.now() + (body.expires_in - EARLY_S) * 1000;
    return this.token;
  }

  invalidate(): void {
    this.token = undefined;
  }
}

const EARLY_S = 60;

/** At most [limit] requests per caller in any [windowMs]; per instance, which is enough against a runaway client. */
export class RateLimiter {
  private readonly seen = new Map<string, number[]>();
  private readonly limit: number;
  private readonly windowMs: number;
  private readonly now: () => number;

  constructor(limit: number, windowMs: number, now: () => number = Date.now) {
    this.limit = limit;
    this.windowMs = windowMs;
    this.now = now;
  }

  allow(caller: string): boolean {
    const since = this.now() - this.windowMs;
    const recent = (this.seen.get(caller) ?? []).filter((at) => at > since);
    if (recent.length >= this.limit) {
      this.seen.set(caller, recent);
      return false;
    }
    recent.push(this.now());
    this.seen.set(caller, recent);
    return true;
  }
}

/** What the app receives: one file for the surah and each ayah's times, `words` as [position, from, to]. */
export interface Recitation {
  surah: number;
  audioUrl: string;
  ayahs: { key: string; from: number; to: number; words: [number, number, number][] }[];
}

interface AudioFile {
  audio_url: string;
  timestamps?: {
    verse_key: string;
    timestamp_from: number;
    timestamp_to: number;
    segments?: number[][];
  }[];
}

/**
 * Timings that replace Quran Foundation's for a reciter whose own do not match its audio: per surah, the file they
 * were made for and each ayah's [from, to] in ms.
 */
export type CorrectedTimings = Record<string, { audioUrl: string; ayahs: number[][] }>;

export interface Deps {
  tokens: TokenCache;
  env: Environment;
  fetcher: Fetch;
  sleep?: (ms: number) => Promise<void>;
  /** QUL's timings for علي جابر (src/timings): used when they were made for the very file returned. */
  corrected?: CorrectedTimings;
}

/**
 * [surah]'s recitation by [reciter] with its timings (`segments=true`). A 401 gets a new token and one retry; a 429
 * waits (Retry-After, at most two seconds) and retries once. `duration` is ignored: legacy data can be negative.
 */
export async function chapterRecitation(deps: Deps, reciter: number, surah: number): Promise<Recitation> {
  if (!ALLOWED_RECITERS.has(reciter)) throw new ProxyError(403, "reciter not served");
  if (!Number.isInteger(surah) || surah < 1 || surah > SURAHS) throw new ProxyError(400, "surah must be 1..114");
  const url = `${deps.env.apiBase}/content/api/v4/chapter_recitations/${reciter}/${surah}?segments=true`;
  const sleep = deps.sleep ?? ((ms: number) => new Promise<void>((done) => setTimeout(done, ms)));

  let response = await get(deps, url);
  if (response.status === 401) {
    deps.tokens.invalidate();
    response = await get(deps, url);
  } else if (response.status === 429) {
    const wait = Math.min(Number(response.headers.get("Retry-After") ?? "1"), MAX_WAIT_S) * 1000;
    await sleep(wait);
    response = await get(deps, url);
  }
  if (!response.ok) throw new ProxyError(response.status === 404 ? 404 : 502, `content request failed: ${response.status}`);

  const file = ((await response.json()) as { audio_file?: AudioFile }).audio_file;
  if (file?.audio_url === undefined) throw new ProxyError(502, "no audio file");
  const fixed = deps.corrected?.[String(surah)];
  if (fixed !== undefined && fixed.audioUrl === file.audio_url) {
    // Quran Foundation's timings for this reciter belong to another recording (docs/research/recitation-timings.md);
    // QUL's match this file. Their words are not given, so only the ayah is followed.
    return {
      surah,
      audioUrl: file.audio_url,
      ayahs: fixed.ayahs.map(([from, to], i) => ({ key: `${surah}:${i + 1}`, from, to, words: [] })),
    };
  }
  if (file.timestamps === undefined || file.timestamps.length === 0) {
    throw new ProxyError(502, "no audio file or timings");
  }
  return {
    surah,
    audioUrl: file.audio_url,
    ayahs: file.timestamps.map((t) => ({
      key: t.verse_key,
      from: t.timestamp_from,
      to: t.timestamp_to,
      words: (t.segments ?? [])
        .filter((s) => s.length === 3)
        .map((s) => [s[0], s[1], s[2]] as [number, number, number]),
    })),
  };
}

async function get(deps: Deps, url: string): Promise<Response> {
  return deps.fetcher(url, {
    headers: {
      "x-auth-token": await deps.tokens.get(),
      "x-client-id": deps.tokens.clientId,
      "User-Agent": USER_AGENT,
    },
  });
}

const SURAHS = 114;
const MAX_WAIT_S = 2;
