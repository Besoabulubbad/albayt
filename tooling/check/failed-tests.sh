#!/bin/bash
# Reads every test result in the tree and fails if any holds a failure or an error (see change.sh for why Gradle's
# own word is not enough). It prints each failed test, and how many tests the results hold.
#
#   tooling/check/failed-tests.sh [--not-iphone] [folder ...]   the results under these folders; by default the tree
#
# Only a module that still exists is read (a folder left behind by a renamed module is not). `--not-iphone` leaves
# out the iPhone's results, which the check of a change does not run; the weekly check reads everything.
set -uo pipefail
cd "$(dirname "$0")/../.."

python3 -I - "$@" <<'READ'
import glob, html, re, sys

import os

args = sys.argv[1:]
iphone = "--not-iphone" not in args
roots = [arg for arg in args if not arg.startswith("--")] or ["."]
total = failed = files = 0
for root in roots:
    for path in glob.glob(root + "/**/build/test-results/**/*.xml", recursive=True):
        module = path.split("/build/test-results/")[0]
        if not (os.path.exists(module + "/build.gradle.kts") or os.path.exists(module + "/build.gradle")):
            continue
        if not iphone and "/iosSimulatorArm64Test/" in path:
            continue
        try:
            text = open(path, encoding="utf-8", errors="replace").read()
        except OSError:
            continue
        head = re.search(r'<testsuite[^>]*tests="(\d+)"[^>]*failures="(\d+)"[^>]*errors="(\d+)"', text)
        if not head:
            continue
        files += 1
        total += int(head.group(1))
        bad = int(head.group(2)) + int(head.group(3))
        failed += bad
        if bad:
            for case in re.finditer(
                r'<testcase name="([^"]*)" classname="([^"]*)"[^>]*>\s*<(?:failure|error) message="([^"]*)"', text
            ):
                name, where, why = (html.unescape(part) for part in case.groups())
                print("FAILED  %s :: %s" % (where.split(".")[-1], name[:100]))
                print("        %s" % why.replace("\n", " ")[:300])
                print("        %s" % path)
print("test results read: %d tests in %d files, %d failed" % (total, files, failed))
sys.exit(1 if failed else 0)
READ
