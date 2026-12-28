/**
 * Whether the system's lock is in force (`server/ear/lock.sb`). The promise that nothing of a voice is written is the
 * lock's and not this program's, so the ear tries it before it loads anything that could hold one: it tries to write
 * a file in every place a program usually may, and to open a connection that is not the voice server's. Each must be
 * refused **by the system** (EPERM). One that is let through, or that fails for any other reason, is no lock.
 *
 * The connection is tried to this same Mac, where nothing listens, so an ear that is not locked in reaches nobody.
 */
import { closeSync, openSync, unlinkSync } from "node:fs";
import { homedir, tmpdir } from "node:os";
import { join } from "node:path";
import { connect } from "node:net";

const NOBODY_LISTENS = 9;
const PATIENCE_MS = 1000;

const refusedBySystem = (error: unknown): boolean => (error as NodeJS.ErrnoException | null)?.code === "EPERM";

function mayWriteIn(folder: string): boolean {
  const file = join(folder, `.albayt-ear-${process.pid}`);
  try {
    closeSync(openSync(file, "wx"));
    unlinkSync(file);
    return true;
  } catch (error) {
    return !refusedBySystem(error);
  }
}

const mayConnect = (port: number): Promise<boolean> =>
  new Promise((resolve) => {
    const line = connect({ host: "127.0.0.1", port, timeout: PATIENCE_MS });
    const end = (may: boolean): void => {
      line.destroy();
      resolve(may);
    };
    line.on("connect", () => end(true));
    line.on("timeout", () => end(true));
    line.on("error", (error) => end(!refusedBySystem(error)));
  });

/** What the ear could still do of what it must not; empty when it is locked in. [own] is the ear's own folder. */
export async function notLocked(own: string): Promise<string[]> {
  const places = { "its own folder": own, "the home folder": homedir(), "the temporary folder": tmpdir(), "/tmp": "/tmp", "where it was started": process.cwd() };
  const open = Object.entries(places).filter(([, folder]) => mayWriteIn(folder)).map(([name]) => `write in ${name}`);
  if (await mayConnect(NOBODY_LISTENS)) open.push("connect elsewhere");
  return open;
}
