#!/bin/bash
# Fails if a Markdown file links to a file in the repository that is not there, or shows a picture that is not, or
# describes the picture of an ayah by anything but its place (docs/guides/copy-and-accessibility.md, "For whom the work
# is"). Documents are the source of truth (CLAUDE.md), and they are moved and split as they grow: this is run after any
# such move.
#   tooling/check/links.sh
set -uo pipefail
cd "$(dirname "$0")/../.."
python3 -I - <<'READ'
import os, re, subprocess, sys
files = subprocess.run(["git", "ls-files", "-co", "--exclude-standard", "*.md"], capture_output=True, text=True).stdout.split("\n")
bad = 0
for path in filter(None, files):
    if path.startswith("design/") or not os.path.exists(path):
        continue
    text = open(path, encoding="utf-8").read()
    text = re.sub(r"```.*?```", "", text, flags=re.S)
    for shown, said in re.findall(r'<img src="([^"]*/ayah-[^"]+)"(?: alt="([^"]*)")?', text):
        if not re.fullmatch(r"سورة [\w ]+ ، (الآية|الآيتان|الآيات) [٠-٩ وإلى]+", said):
            print(f"{path}: {shown} is described as '{said}', and not by its place")
            bad += 1
    pictures = re.findall(r'(?:src|srcset)="([^"\s]+)"', text)
    for target in re.findall(r"\]\(([^)\s]+)\)", text) + pictures:
        if re.match(r"[a-z]+:|#|<", target):
            continue
        file = target.split("#")[0]
        if not file:
            continue
        found = os.path.normpath(os.path.join(os.path.dirname(path), file))
        if not os.path.exists(found):
            print(f"{path}: {target}")
            bad += 1
print(f"links read: {bad} broken")
sys.exit(1 if bad else 0)
READ
