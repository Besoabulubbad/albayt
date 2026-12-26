/**
 * Reads what the emulators and the functions printed during the trial for anything of a person the tests made up
 * (an id, an email, a name, an account number, a phone's address, a provider's id) and for the voice server's
 * made-up secret. "Our own lines: a fixed word for what happened and a fixed code for why it failed."
 */
import { existsSync, readFileSync } from "node:fs";

const folder = process.argv[2];
const output = readFileSync(`${folder}/emulators.log`, "utf8");
const read = (file: string): string[] =>
  existsSync(`${folder}/${file}`) ? [...new Set(readFileSync(`${folder}/${file}`, "utf8").split("\n").filter(Boolean))] : [];
const people = read("people.txt");
const secrets = read("secrets.txt");
const ours = output.split("\n").filter((line) => line.startsWith(">  "));

const found = [...people, ...secrets].filter((each) => output.includes(each));
console.log(
  `The output: ${output.split("\n").length} lines, ${ours.length} of them the functions' own. ` +
    `Read for ${people.length} things of the people the tests made up and ${secrets.length} secret: ${found.length} found.`,
);
if (people.length < 100 || ours.length < 100) {
  console.error("Too little was read for this to mean anything: were the tests run?");
  process.exit(1);
}
if (found.length > 0) {
  // Said by kind only: this output is read by people too.
  console.error(`OUTPUT HOLDS ${found.length} thing(s) of a person or a secret. First at line ${output.split("\n").findIndex((line) => line.includes(found[0])) + 1}.`);
  process.exit(1);
}
