#!/bin/bash
# Reads the public pages (site/) and fails if they could not be published as they are (docs/specs/public-pages.md):
#   1. every link inside the site leads to a file of the site, and a link to a part of a page to a part that is there;
#   2. no page loads anything from another host, and none carries a script;
#   3. no gap is left: a [[...]] marks a word that is the owner's to give, and a page with one is not published;
#   4. each Arabic page has its English twin, each links to the other, and the two hold the same parts in one order;
#   5. the words keep the project's rules: no exclamation mark, no «·», and Arabic-Indic digits on an Arabic page;
#   6. the page the app opens in a phone's browser (`PRIVACY_PAGE`) is a page of the site.
# The publishing workflow (.github/workflows/pages.yml) runs it first.
#   tooling/check/site.sh
set -uo pipefail
cd "$(dirname "$0")/../.."
python3 -I - <<'READ'
import os, re, sys
from html.parser import HTMLParser
from urllib.parse import unquote, urlsplit

ROOT = "site"
NOT_PUBLISHED = {"README.md"}  # the workflow leaves it out
problems = []


def problem(path, what):
    problems.append(f"{path}: {what}")


def files(ending):
    found = []
    for folder, _, names in os.walk(ROOT):
        found += [os.path.join(folder, name) for name in names if name.endswith(ending)]
    return sorted(found)


class Page(HTMLParser):
    """One page: what it links to, what it loads, its parts in order, and its words."""

    def __init__(self):
        super().__init__(convert_charrefs=True)
        self.lang, self.dir = None, None
        self.links, self.loads, self.ids, self.parts, self.scripts = [], [], set(), [], 0
        self.words, self.silent = [], 0

    def handle_starttag(self, tag, attrs):
        given = dict(attrs)
        if tag == "html":
            self.lang, self.dir = given.get("lang"), given.get("dir")
        if "id" in given:
            self.ids.add(given["id"])
        if tag == "section":
            self.parts.append(given.get("id"))
        if tag in ("script", "style"):
            self.silent += 1
        if tag == "script":
            self.scripts += 1
        if tag == "style":
            self.loads.append(("a <style> of its own", ""))
        for name, value in attrs:
            if value is None:
                continue
            if name.startswith("on"):
                self.scripts += 1
            if name == "style":
                self.loads += [("style", target) for target in re.findall(r"url\(([^)]*)\)", value)]
            if name in ("alt", "title", "aria-label") or (name == "content" and given.get("name") == "description"):
                self.words.append(value)
            if name == "srcset":
                self.loads += [(tag, part.split()[0]) for part in value.split(",") if part.split()]
            if name not in ("href", "src", "action", "poster", "data", "formaction", "background", "manifest"):
                continue
            if tag == "a" and name == "href":
                self.links.append(value)
            elif tag == "link" and given.get("rel") in ("alternate", "canonical"):
                self.links.append(value)
            else:
                self.loads.append((tag, value))
        if tag == "meta" and given.get("http-equiv", "").lower() == "refresh":
            self.loads.append(("meta refresh", given.get("content", "")))

    def handle_endtag(self, tag):
        if tag in ("script", "style"):
            self.silent -= 1

    def handle_data(self, data):
        if not self.silent:
            self.words.append(data)


def elsewhere(target):
    """Whether [target] names another host, or anything that is not a file of the site."""
    return bool(urlsplit(target).scheme) or target.startswith("//")


def file_of(page, target):
    """The file of the site that [target], written on [page], leads to; None if it leaves the site or is not there."""
    path = unquote(urlsplit(target).path)
    if path.startswith("/"):
        return None  # the site is served under a folder of its host, so a link from the root leads out of it
    found = os.path.normpath(os.path.join(os.path.dirname(page), path)) if path else page
    if os.path.isdir(found):
        found = os.path.join(found, "index.html")
    inside = found == ROOT or found.startswith(ROOT + os.sep)
    return found if inside and os.path.isfile(found) else None


pages = {}
for path in files(".html"):
    page = Page()
    page.feed(open(path, encoding="utf-8").read())
    pages[path] = page

# 1 and 2: where a page leads, and what it loads.
for path, page in pages.items():
    if page.scripts:
        problem(path, f"{page.scripts} script(s) or handler(s); the site has none")
    for tag, target in page.loads:
        if not target:
            problem(path, f"{tag}; the styles are in style.css")
        elif elsewhere(target):
            problem(path, f"loads from elsewhere: <{tag}> {target}")
        elif file_of(path, target) is None:
            problem(path, f"loads a file that is not in the site: {target}")
    for target in page.links:
        if elsewhere(target):
            if urlsplit(target).scheme not in ("https", "mailto"):
                problem(path, f"a link that is neither https nor mailto: {target}")
            continue
        found = file_of(path, target)
        if found is None:
            problem(path, f"a link to nothing: {target}")
            continue
        part = urlsplit(target).fragment
        if part and found in pages and part not in pages[found].ids:
            problem(path, f"a link to a part that is not there: {target}")

for path in files(".css"):
    sheet = open(path, encoding="utf-8").read()
    sheet = re.sub(r"/\*.*?\*/", "", sheet, flags=re.S)
    if "@import" in sheet:
        problem(path, "@import; one sheet is enough")
    for target in re.findall(r"url\(\s*['\"]?([^'\")]+)", sheet):
        if elsewhere(target):
            problem(path, f"loads from elsewhere: {target}")
        elif file_of(path, target) is None:
            problem(path, f"loads a file that is not in the site: {target}")

# 6: a page moved or renamed would leave every phone's «صفحة الخصوصية» leading to nothing.
APP = "feature/account/src/commonMain/kotlin/app/albayt/feature/account/WhatWeKeepContract.kt"
PUBLISHED = "https://besoabulubbad.github.io/albayt/"
opened = re.search(r'PRIVACY_PAGE = "([^"]*)"', open(APP, encoding="utf-8").read())
if not opened:
    problem(APP, "PRIVACY_PAGE is not there to be read")
elif not opened[1].startswith(PUBLISHED):
    problem(APP, f"the app opens a page outside the site: {opened[1]}")
elif file_of(os.path.join(ROOT, "index.html"), opened[1][len(PUBLISHED):]) not in pages:
    problem(APP, f"the app opens a page that is not in the site: {opened[1]}")

# 3: the gaps.
gaps = {}
for folder, _, names in os.walk(ROOT):
    for name in names:
        path = os.path.join(folder, name)
        if os.path.relpath(path, ROOT) in NOT_PUBLISHED:
            continue
        try:
            text = open(path, encoding="utf-8").read()
        except UnicodeDecodeError:
            continue
        for gap in re.findall(r"\[\[[^\]]*\]\]", text):
            gaps.setdefault(gap, []).append(path)
            problem(path, f"a gap is left: {gap}")

# 4: the twins.
ENGLISH = os.path.join(ROOT, "en")


def twin(path):
    inside = os.path.relpath(path, ROOT)
    if path.startswith(ENGLISH + os.sep):
        return os.path.join(ROOT, os.path.relpath(path, ENGLISH))
    return os.path.join(ENGLISH, inside)


for path, page in pages.items():
    english = path.startswith(ENGLISH + os.sep)
    wanted = ("en", "ltr") if english else ("ar", "rtl")
    if (page.lang, page.dir) != wanted:
        problem(path, f"is {page.lang}, {page.dir}; its place asks for {wanted[0]}, {wanted[1]}")
    other = twin(path)
    if other not in pages:
        problem(path, f"has no twin at {other}")
        continue
    if other not in [file_of(path, target) for target in page.links if not elsewhere(target)]:
        problem(path, f"does not link to its twin {other}")
    if not english and page.parts != pages[other].parts:
        problem(path, f"its parts {page.parts} are not its twin's {pages[other].parts}")
    if not page.parts or None in page.parts:
        problem(path, "a <section> without an id, or no section at all")

# 5: the words.
for path, page in pages.items():
    words = re.sub(r"\[\[[^\]]*\]\]", "", " ".join(page.words))
    if "!" in words:
        problem(path, "an exclamation mark")
    if "·" in words:
        problem(path, "«·»; parts are separated by «،»")
    if page.lang == "ar":
        # A digit inside a Latin name (mp3quran.net) is part of the name.
        digits = sorted(set(re.findall(r"(?<![A-Za-z0-9])[0-9]+(?![A-Za-z0-9])", words)))
        if digits:
            problem(path, f"digits that are not Arabic-Indic: {' '.join(digits)}")

for line in problems:
    print(line)
if gaps:
    print("the gaps, each the owner's to fill: " + " ".join(f"{gap} ({len(where)})" for gap, where in sorted(gaps.items())))
print(f"site read: {len(pages)} pages, {len(problems)} problems")
sys.exit(1 if problems or not pages else 0)
READ
