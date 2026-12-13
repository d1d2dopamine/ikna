# Getting three collections into the same catalogue

A collection name in the index is not a deck. A learner needs an installable
pack for their language pair and level, with the original credit intact. This
work-branch test changes neither the public catalogue nor existing study data.

| Collection | Input for the test | What still needs to happen |
| --- | --- | --- |
| Everyday | Reuse the [accepted Tatoeba pool](EVERYDAY-POOL.md). | Preserve its input hashes and check installed decks and review history when testing a combined index. Do not mix other collections into its frequency ranks. |
| Knowledge | WikiMatrix v1, direct pairs only. | Review matched translations, not just scores. The 55 direct-pair rules still say `review`. The English-hub build is a separate path. |
| World | Native Global Voices / OPUS alignments. | Complete the document scan, verify the original and translation credits and links, and preserve them through the pack and client. Never fabricate missing attribution. |

## Knowledge: bounded English/Russian check

Run **catalogue v2 knowledge experiment** with `langs=en,ru`,
`acquisition_rows=2500`, `max_deck=12000` and `preview_limit_per_deck=25`.
This workflow has read-only repository permissions and no publisher. The
[upstream dataset](https://github.com/facebookresearch/LASER/tree/main/tasks/WikiMatrix)
is mined, not a set of human-verified translations. The
[source registry](../../tools/catalog/sources/catalogue-v2-sources.json)
records attribution, licence evidence and distribution. The preview records
the policy hash, uncompressed pool hash and both source references per sample.

A local replay of the workflow's shell steps on 2026-12-13 read the first
2,500 aligned rows twice, producing the same 5,000 directional candidates.
In a bounded stream, a reader reaching its row limit can cause a broken pipe.
The workflow now checks the explicit stop reason and both direction counts.
A missing status, a real upstream error or an incomplete candidate file fails.

| Check on that prefix only | Before | After |
| --- | ---: | ---: |
| Rows kept, counting both directions | 5,000 | 3,588 |
| Selected target memberships in the Part 10 experiment | 6,938 | 4,846 |
| Selected memberships with a context copying the same word sequence | 2,285 | 0 |
| Selected memberships using either of two reviewed mistranslations | 9 | 0 |

The new preview defers 704 matching pairs regardless of case and punctuation,
plus two mismatches at source rows 1 and 15. The latter require both exact
versioned references, in either direction. A high score alone did not catch
them. These are sample counts, not a corpus-wide error rate. The copy filter
is conservative: some proper names are identical in both languages.

To reproduce the membership checks locally, add
`--selected-output reports/selected.jsonl.gz` to the selection step and scan
each row's `contexts` once per condition. Use `selection_policy.normalized_words`
on context and meaning and match the reference pairs in the
[quality policy](../../tools/catalog/sources/catalogue-v2-wikimatrix-quality.json).
Use the same acquired input for both runs; the baseline is `81fbee4`.
SHA-256 of uncompressed JSONL:

- Acquired: `0bbc9ef27e6a541e682a832c008036ee01937a1cd6da4ec9c086dc8cc9674ba8`
- Retained: `865130d687310d297a1456ca2d9d9e1a80ce1afe8052ff2247a869c977dd0f8d`

## Pack check, not a release

The current builder takes **candidate** rows, not the Part 10 selected rows.
This separate smoke test uses the same filtered input in a fresh directory
after the workflow's local policy step. It does not certify the Part 10 handoff.

```bash
python3 tools/catalog/build_catalogue_v2.py \
  --candidates reports/knowledge-preview.jsonl.gz --out packs \
  --learn en,ru --meanings en,ru --max-deck 12000 --contexts-per-target 3
python3 tools/catalog/meta_info.py --dir packs --expect-build packs/BUILD.json \
  --json meta.json --markdown meta.md --samples-dir samples --sample-per-deck 20
python3 tools/catalog/readiness_audit.py --meta-json meta.json --samples-dir samples \
  --json readiness.json --markdown readiness.md
```

The local pack run built five decks: 3,569 targets with 4,116 contexts.
Integrity, source identity and build totals passed. The audit warned that
three decks had fewer than 1,000 targets. Leave missing levels out rather
than padding them. A clean pack check cannot validate translation accuracy.

Before a release, review the admitted material for each pair, verify the
selected rows actually survive packing, and run a combined index through both
clients. Check download, install, reopening and review progress with one shared
target across collections. Keep the existing catalogue in place until the
[publication gates](../contracts/CATALOGUE-V2.md) pass and publication is
separately approved.
