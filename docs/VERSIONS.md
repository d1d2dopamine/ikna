# Versions: proof and press

A version of ikna is a number **and a word**: `0.1.0 proof`. The number counts
releases inside an epoch; the word says **which epoch** the build belongs to, and
therefore what kind of change to expect from the next one.

The words come from printing. A *proof* is the copy you read back and correct
before the press runs; the *press* is the run itself.

| Epoch | Meaning | What lands in it |
| --- | --- | --- |
| **proof** | The proof stage. Everything is set. What is left is reading it back and correcting what is wrong. | Testing, bug fixes, small corrections, wording, polish. No new pillars. |
| **press** | The press run. Opens only when `proof` has nothing left to correct. | The next generation of the app — whatever is big enough to deserve a new word. |

Epoch words are lower case, like the app's own name: `0.1.0 proof`, never
`0.1.0 PROOF`. A version is a label on a build, not an announcement.

The current epoch is **press**, opened by `0.1.0 press`. An epoch is a road in one
direction: once the press has run, the word `proof` is not used again, because it
names an era that ended and not the size of a particular release.

## Inside an epoch

The word says which era; the number says what the release is. The patch number
carries corrections — bugs, wording, things taken out of the way — and the minor
number carries something that was not there before. A release inside `press` that
only fixes what is broken is `0.1.1 press`; it is not a return to `proof`, and it
does not promise less than the epoch does.

## Why the numbering restarted at 0.1.0

The pre-epoch `0.x` line (up to `0.6.1`) counted the app being assembled. The
`proof` epoch counts a finished app being hardened, so carrying `0.6.1` forward
would have implied the two scales are comparable. They are not.

One thing does **not** restart: `appVersionCode`. Android refuses to install an
APK whose code is lower than the installed one, and the only irreplaceable thing
in this app is the review log inside that install — so the internal counter keeps
climbing straight across the reset. The version **you read** restarts with each
epoch; the version **Android compares** never does.

Each epoch therefore owns a block of codes above everything shipped before it:
`proof` starts at `100000000`, `press` at `200000000`, and whatever follows will
start higher again. Inside a block, the number is built from the version name:

```
val appVersionName = "0.1.1 press"
val appVersionCode = 200010100    // epoch offset + major * 100000 + minor * 10000 + patch * 100
```

This is also why a build cannot go back to an earlier epoch: `0.6.0 proof` would
number `100060000`, below the `press` build already installed, and Android would
refuse the update — taking the review log with it if anyone forced the issue by
reinstalling.

The canonical human/Android version lives in `app/build.gradle.kts`. Desktop
packaging also carries the numeric `MAJOR.MINOR.PATCH` in `desktop/build.gradle.kts`
because `jpackage` and Windows version fields reject the epoch word; release checks
keep it aligned with the same tag. The tag itself is still not a build input.

## Tags

Git tags carry the same string with the space turned into a dash, because a tag
cannot contain one: `v0.1.0-proof`. The `release` workflow refuses to publish if
the tag and the build file disagree, so the About line in the app and the file on
the release page cannot drift apart.

## Website download names

The five buttons on the [site](https://github.com/d1d2dopamine/d1d2dopamine.github.io/blob/c4e15c21b3112ce0ac0adf9cf4c45980de4066df/scripts/ikna-downloads.txt)
use stable basenames, not a version number. Before each platform publishes,
[the check](../tools/ci/check_ikna_downloads.py) reads that job's actual
`out/` directory and compares the files selected for upload with
[`ikna-downloads.txt`](../tools/ci/ikna-downloads.txt). A missing, extra,
empty or misnamed download stops that job. Android, Windows and Linux
publish independently: another platform may already have uploaded its
files. This is a name check, not a check of the binary's version or signature.

Run the matching command from the repo root after packaging:

```text
python3 -B tools/ci/check_ikna_downloads.py android out
python -B tools/ci/check_ikna_downloads.py windows out
python3 -B tools/ci/check_ikna_downloads.py linux out
```

To rename a download, update the packaging path, upload pattern if needed,
site links and both manifests together. Keep the two lists byte-identical:
sorted ASCII basenames with one LF after each name. The site stores its
copy in `scripts/ikna-downloads.txt`. Neither check fetches the other repo.
Run `python3 -B tools/ci/test_ikna_downloads.py` for offline fixtures.

## 0.10.0 press

- `versionName`: `0.10.0 press`
- `versionCode`: `200100000`
- release tag: `v0.10.0-press`
- desktop package version: `0.10.0`
- database schema: 9 (additive phonetics, grading evidence, immutable FSRS
  snapshots and a separate Browse exposure log; existing review rows are not
  rewritten)
- scheduler: FSRS-6 / scheduler version 6
- clean-install palette: Ink
- release targets: Android arm64 + legacy32, Windows x64, Linux x86_64

## 0.11.0 press

- `versionName`: `0.11.0 press`
- `versionCode`: `200110000`
- release tag: `v0.11.0-press`
- desktop package version: `0.11.0`
- database schema: 10 (Catalogue v2 deck membership and grouped contexts;
  additive, existing review rows are not rewritten)
- scheduler: FSRS-6 / scheduler version 6
- clean-install palette: Ink
- release targets: Android arm64 + legacy32, Windows x64, Linux x86_64
- catalogue: the published catalogue remains v1 under the fixed `catalog` tag;
  Catalogue v2 publication is a separate, later step

## 0.12.0 press

- `versionName`: `0.12.0 press`
- `versionCode`: `200120000`
- release tag: `v0.12.0-press`
- desktop package version: `0.12.0`
- database schema: 10 (unchanged from 0.11.0 press; local profile preferences
  live in DataStore and optional sync uses dedicated private storage)
- scheduler: FSRS-6 / scheduler version 6
- clean-install palette: Frost (with Moss/Olive replacing Cobalt)
- release targets: Android arm64 + legacy32, Windows x64 (setup + portable),
  Linux x86_64 AppImage
- catalogue: the published catalogue remains v1 under the fixed `catalog` tag;
  Catalogue v2 replenishment and freeze remain tracked in `docs/planned/`

## 0.13.0 press

- `versionName`: `0.13.0 press`
- `versionCode`: `200130000`
- release tag: `v0.13.0-press`
- release title: `ikna 0.13.0 press`
- desktop package version: `0.13.0`
- database schema: 10 (unchanged from 0.12.0 press)
- scheduler: FSRS-6 / scheduler version 6
- clean-install palette: Frost (with Moss/Olive replacing Cobalt)
- release targets: Android arm64 + legacy32, Windows x64 (setup + portable),
  Linux x86_64 AppImage
- catalogue: 3-collection tabs (Everyday / Knowledge / World) in app UI;
  published catalogue remains under `catalog` while Knowledge and World finish
  verification

## 0.14.0 press

- `versionName`: `0.14.0 press`
- `versionCode`: `200140000`
- release tag: `v0.14.0-press`
- release title: `ikna 0.14.0 press`
- desktop package version: `0.14.0`
- database schema: 14 (unchanged from 0.13.0 press)
- scheduler: FSRS-6 / scheduler version 6 (with deterministic continuous fuzzing)
- focus: fixing scientific errors and critical bugs in the learning engine/core,
  redesigned local Profile, and updated user-facing README
- release targets: Android arm64 + legacy32, Windows x64 (setup + portable),
  Linux x86_64 AppImage
