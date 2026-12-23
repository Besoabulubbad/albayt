#!/bin/bash
# Makes a tried candidate the newest version (ADR 0041): from then on every handed-out app is offered it.
# usage: tooling/release/promote.sh v0.1.0
set -euo pipefail
tag="${1:?usage: promote.sh v0.1.0}"
gh release edit "$tag" --repo Besoabulubbad/albayt --prerelease=false --latest
gh release view "$tag" --repo Besoabulubbad/albayt --json tagName,isPrerelease,isLatest,url
