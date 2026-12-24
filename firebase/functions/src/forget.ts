/**
 * Deleting what one install sent to Firebase Analytics (ADR 0039, ADR 0048). When a person turns usage counts off,
 * their phone sends the random number Firebase gave that install, and nothing else. This asks Firebase to delete the
 * install's data, through the Analytics Admin API, and keeps nothing: the number is not stored and not logged.
 */

/** What Firebase gives an install: 32 characters of a number written in base 16. */
const INSTALL = /^[0-9a-f]{32}$/;

/** The one scope the request needs. */
export const SCOPE = "https://www.googleapis.com/auth/analytics.edit";

export class ForgetError extends Error {
  readonly status: number;

  constructor(status: number, message: string) {
    super(message);
    this.status = status;
  }
}

export interface ForgetDeps {
  /** The Analytics property of the app, as a number in text. */
  property: string;
  /** An access token for [SCOPE], as the function's own service account. */
  token: () => Promise<string>;
  fetcher: typeof fetch;
}

export function isInstall(value: unknown): value is string {
  return typeof value === "string" && INSTALL.test(value);
}

/** Asks Firebase to delete what [install] sent. Throws a ForgetError: 400 if it is not an install's number. */
export async function forgetInstall(deps: ForgetDeps, install: unknown): Promise<void> {
  if (!isInstall(install)) throw new ForgetError(400, "not an install");
  if (!/^[0-9]+$/.test(deps.property)) throw new ForgetError(500, "the property is not set");
  const response = await deps.fetcher(
    `https://analyticsadmin.googleapis.com/v1alpha/properties/${deps.property}:submitUserDeletion`,
    {
      method: "POST",
      headers: { authorization: `Bearer ${await deps.token()}`, "content-type": "application/json" },
      body: JSON.stringify({ appInstanceId: install }),
    },
  );
  if (!response.ok) throw new ForgetError(502, `Analytics answered ${response.status}${await why(response)}`);
}

/**
 * Why Google refused, as its own fixed codes (`PERMISSION_DENIED`, `SERVICE_DISABLED`). The answer's free text may
 * repeat the number, so none of it is passed on: only codes made of capital letters and underscores.
 */
async function why(response: Response): Promise<string> {
  try {
    const error = ((await response.json()) as { error?: { status?: unknown; details?: { reason?: unknown }[] } }).error;
    const codes = [error?.status, ...(error?.details ?? []).map((detail) => detail.reason)];
    const fixed = codes.filter((code): code is string => typeof code === "string" && /^[A-Z_]{3,60}$/.test(code));
    return fixed.length > 0 ? ` ${fixed.join(" ")}` : "";
  } catch {
    return "";
  }
}
