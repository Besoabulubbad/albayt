#!/bin/bash
# Makes a tried candidate the newest version (ADR 0041): from then on every handed-out app is offered it.
# usage: tooling/release/promote.sh v0.1.0
set -euo pipefail
tag="${1:?usage: promote.sh v0.1.0}"
gh release edit "$tag" --repo Besoabulubbad/albayt --prerelease=false --latest
gh release view "$tag" --repo Besoabulubbad/albayt --json tagName,isPrerelease,url
# GitHub's own answer to "which is the newest". The fixed links follow it within about a minute.
gh api repos/Besoabulubbad/albayt/releases/latest --jq '"The newest version is now \(.tag_name)."'
