# The public pages

What «البيت» says of itself outside the app: what it is, what it keeps, and how an account is deleted. Plain HTML and one stylesheet. No script, no tracker, and nothing loaded from another host.

| Page | Arabic | English |
|---|---|---|
| What «البيت» is | `index.html` | `en/index.html` |
| Privacy | `privacy/index.html` | `en/privacy/index.html` |
| Deleting an account | `delete-account/index.html` | `en/delete-account/index.html` |

`store/recitation-in-the-background.mp4` is no page and no page names it: a silent film of 26 seconds, for the people at Google who read the form on the media player ([google-play.md](../docs/guides/google-play.md)).

`style.css` is the one stylesheet. Its colours, sizes and spaces are copied by value from `design/v10/tokens.json`; when a token changes there, it is changed here by hand.

## The rule

**Every sentence on these pages is exactly true of the app as it is, and says less rather than more** (ADR 0039). Each statement has a row in [docs/specs/public-pages.md](../docs/specs/public-pages.md) that names the document or the code it comes from.

- **A change to what the app keeps, sends or deletes changes these pages in the same pull request,** with the row of the spec and the date at the top of the page.
- **What is not built is written as not built,** in the box the stylesheet calls `later`. When it is built, the box goes and the sentence is checked against the code.
- **The pages describe the app as it is published,** not as `main` has it. Where the version for everyone and the early version differ, the page says which.
- **The Arabic page and its English twin say the same thing,** part for part. A sentence is changed in both or in neither.
- **Where a page quotes the app's own page «ما نحفظه عنك»,** it quotes the string as the app has it (`feature/account`, `keep_*`). A change to one is a change to the other.
- **Words** follow `design/v10/COPY.md`: plain, no exclamation mark, «،» between parts, Arabic-Indic digits in Arabic, no line that follows a person's gender.

## A gap

A word that only the owner can give (a contact address, a name, a number of days he has agreed to) is written as a marker in double square brackets, such as `[[CONTACT]]`. The spec lists every gap and what it needs. A page with a gap in it cannot be published: the check fails on it.

## Checking

```bash
tooling/check/site.sh     # the pages
tooling/check/links.sh    # the links of the Markdown files, this one among them
```

`site.sh` fails when:

1. a link inside the site leads to no file of the site, or to a part of a page that is not there;
2. a page loads anything from another host, or carries a script;
3. a gap is left;
4. an Arabic page has no English twin, the two do not link to each other, or they do not hold the same parts in the same order;
5. a page has an exclamation mark or «·», or an Arabic page has a digit that is not Arabic-Indic;
6. the address of the privacy page that the app opens is no page of the site.

Its last line is `site read: N pages, N problems`.

To look at the pages as they will be served:

```bash
python3 -m http.server --directory site 8000   # then http://localhost:8000/
```

Look at each page at a phone's width and a wide one, in the light look and the dark one, and with a larger text size.

## Publishing

**Merging publishes nothing.** The pages are published by the workflow [`.github/workflows/pages.yml`](../.github/workflows/pages.yml), which runs only when someone starts it by hand. **The steps, the address the pages will have, how to check each page and how to take the site down are in the spec, ["Publishing"](../docs/specs/public-pages.md#publishing).** In short:

1. **Once:** in the repository's settings, Pages, the source is set to "GitHub Actions". Until then the workflow fails at its fourth step and nothing is published.
2. **Before the first publishing,** "Before the pages are published" in the spec is read, and what it still lists as not done is known.
3. **Each time:** Actions, "Public pages", "Run workflow", from `main`. It runs `tooling/check/site.sh` first and stops there if the check fails. Then it publishes the folder as it is, without this file.

The pages are served under the repository's own address at GitHub Pages unless the owner gives the site a domain. Every link inside the site is relative, so either works.

**To take the pages down:** the repository's settings, Pages, "Unpublish site".
