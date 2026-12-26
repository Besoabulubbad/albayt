// The functions of accounts and roles import the live's rules, which Gradle compiles to JavaScript (ADR 0055). A
// build without them fails here, with what to run, and not later with a compiler's error.
import { existsSync } from "node:fs";

const rules = new URL("../rules/albayt-rules.mjs", import.meta.url);
if (!existsSync(rules)) {
  console.error("The live's rules are not built for the functions. From the repository's root, run:");
  console.error("  ./gradlew :firebase:rules:toFunctions");
  process.exit(1);
}
