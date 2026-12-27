/**
 * One more try for a call to the database that was answered "unknown" (gRPC's code 2). The database's library tries
 * a transaction again on it, and no other call: a commit is tried again on 8 and 14 (a batch on 10 too), a deletion
 * of everything under a document on 8, 10, 13 and 14, a reading on 4, 13 and 14 (read in `@google-cloud/firestore`
 * 9.4.1). So one such answer could fail a reciter's whole press.
 *
 * **Only for work that may be done twice.** An "unknown" does not say that nothing was done: a write may stand, with
 * its answer lost on the way. Each caller says why a second one does no harm.
 */

/** The database's codes, as it gives them on an error (`code`). */
const UNKNOWN = 2;
const ALREADY_EXISTS = 6;

const codeOf = (error: unknown): unknown => (error as { code?: unknown } | null)?.code;

/** Runs [work], and once more when it was answered "unknown". A second failure, and any other, is thrown as it is. */
export async function onceMore<T>(work: () => Promise<T>): Promise<T> {
  try {
    return await work();
  } catch (error) {
    if (codeOf(error) !== UNKNOWN) throw error;
    return work();
  }
}

/**
 * [onceMore], for a [write] that makes documents under names nobody else draws, all or none. Told on the second try
 * that they are there already, the first one had made them: it is done.
 */
export async function madeOnce(write: () => Promise<unknown>): Promise<void> {
  let tries = 0;
  await onceMore(async () => {
    tries += 1;
    try {
      await write();
    } catch (error) {
      if (tries === 1 || codeOf(error) !== ALREADY_EXISTS) throw error;
    }
  });
}
