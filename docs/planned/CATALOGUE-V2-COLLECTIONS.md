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

## Knowledge pack check, not a release

The original builder takes **candidate** rows, not the Part 10 selected rows.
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

## World: bounded English/Spanish check

The public [index](https://github.com/d1d2dopamine/ikna/releases/download/catalog/index.json)
still reported version 1 and 322 legacy decks on 2026-12-13. Both clients
treat those as Everyday. Switching tabs does not turn them into World decks.

This local check used [OPUS GlobalVoices v2018q4](https://opus.nlpl.eu/datasets/GlobalVoices)
and the existing [source policy](../../tools/catalog/sources/catalogue-v2-sources.json),
not a public release or a full scan. Input SHA-256:

- XCES `xml/en-es.xml.gz`: `a7e928c2751cdfe2ed8ae52848ef7abbd61057b4df5063217f40e74707b8949f`
- `raw/en.zip`: `974c2b104717a99662e6756272e2463989e7e78002e1a78e8e0e83c046fa9b3f`
- `raw/es.zip`: `2af6fb985de8965c5ae722a6ce0fdaf61477d3faa083a32cf2490a86e983be55`

For this diagnostic only, rank the English-to-Spanish XCES link groups by
child count, then source and translation document paths. Take the four
largest groups in ascending order. Resolve native sentence IDs with
`globalvoices_native.py`. The resulting uncompressed alignment map SHA-256
was `8a8c282af1e5a35b7dc27cebb426cb264890d2a8d049bbef108824ab1cba995d`.
The first pass reached seven pages; one network failure excluded 333 lines
until a targeted retry succeeded. All eight pages then had canonical URLs.

All four translated pages identified the writer in metadata but credited
the translator separately in the article header. The old parser missed all
four translator credits. The new parser recovered them from the visible
profile links in that header. Do not mix earlier caches with this pass:
the parser rejects old credit caches before making requests. Keep them
for historical review; choose a fresh cache path or `cache_epoch` only for
an explicitly selected new acquisition.

The non-publishing attribution and ingestion steps yielded 1,121 aligned
rows, 1,101 after exact deduplication. Running the pack check above with
`--candidates reports/world-candidates.jsonl.gz --learn en --meanings es`
produced two decks (262 beginner and 604 middle), 866 targets and 1,187
retained contexts. This counts example occurrences, not distinct sentences.
The audit warned about both small decks. No advanced deck was padded.

Each selected World context now carries `sourceVersion` and `attribution`
(article URL, combined contributor list, and translation URL when supplied).
Preview examples keep the same credits. A ten-context fixture lost all ten
credits before this change. Now all ten survive; uncredited input fails
and an invalid translation host on an alternative blocks readiness.
Run `python3 tools/catalog/test_globalvoices_attribution.py` and
`python3 tools/catalog/test_build_catalogue_v2.py` to check this offline.

### Shared reader, not device acceptance

A JVM harness used the repository's `CatalogIndex.canInstallDecks`, filters,
`decodeCatalogDeckBytes` and `PackLoader.importJsonl` with a recording DAO.
The two World decks imported 866 targets and the five Knowledge decks 3,569,
with no skipped rows. Each corrupted file failed its digest check.

For a separate mixed-index check, combine the two candidate inputs with
the two English/Spanish Tatoeba fixture rows from `tools/catalog/fixtures/ingest`.
Use `--learn en,ru --meanings en,ru,es --min-deck 1 --function-top 0` for this
fixture only. All three collection filters returned their own decks (1, 5, 2).
The reader accepted 4,443 memberships, 4,337 distinct IDs and 5,323 contexts,
and rejected all eight corrupted downloads. The relaxed fixture settings
explain why these counts differ from the separate runs.

This checks the shared code up to database calls, not Room persistence,
phone behaviour or material quality. The existing client ignores extra
credit fields; retaining and presenting attribution after installation is
still required. The four-pair sample does not close the
[full World scan](../completed/PART-9-FULL-PROVENANCE.md). No corpus,
generated deck or user data is committed here.

## Packing the reviewed selection

The original builder and the Part 10 selector choose different words and
examples. Do not send a reviewed selection back through the original
candidate-only command and assume it reached the learner unchanged.

Run this offline in a fresh directory with the same admitted candidate files,
the **complete** selected output and its report. The tiny preview sample is
not an input to the packer. This test is intentionally separate from release
workflows and never replaces an existing output folder.

```bash
inputs=(stage/everyday.gz stage/knowledge.gz stage/world.gz)
python3 tools/catalog/selection_experiment.py --candidates "${inputs[@]}" \
  --learn en,ru --meanings es,ru,en --quality-policy boundary-diversity-v2 \
  --staging stage/selection.db --selected-output reports/selected.jsonl.gz \
  --json reports/selection.json --markdown reports/selection.md \
  --preview reports/preview.jsonl.gz --preview-limit-per-deck 6
python3 tools/catalog/pack_selected_preview.py --candidates "${inputs[@]}" \
  --report reports/selection.json --selected reports/selected.jsonl.gz --out preview-packs
python3 tools/catalog/meta_info.py --dir preview-packs --expect-build preview-packs/BUILD.json \
  --json meta.json --markdown meta.md --samples-dir samples --sample-per-deck 20
python3 tools/catalog/readiness_audit.py --meta-json meta.json --samples-dir samples \
  --json readiness.json --markdown readiness.md
```

The packer checks both compressed and logical hashes, reuses the selector's
frequency ordering and matches each context, translation and source record to
the candidates. It resolves the complete target token in each sentence,
keeping the original case at that position. Missing records, ambiguous spans
and loss of examples at the byte cap stop the preview. The full selection
remains the audit record for all origins. Pack entries carry the selected
source references, including article and translation credits for World.
The index declares `publicationSafe: false`; the publisher refuses that
index before looking up a release.

### Bounded test on 2026-12-13

- Everyday: the first 2,000 reciprocal English/Spanish links among the
  first 2,200 English links from the [Tatoeba per-language exports](https://downloads.tatoeba.org/exports/per_language/)
  dated 2026-12-12. Join both detailed sentence files by ID; keep contributors
  and both link directions. The English-to-Spanish adapter emitted 1,999
  rows. This checks the source path, not a replacement for the pinned full pool.
- Knowledge: the filtered English/Russian sample above, in both directions.
- World: the four article pairs above. All eight pages resolved; only
  credited rows went into the test.

SHA-256 of uncompressed candidate JSONL, then the selected membership JSONL:

| Input | SHA-256 |
| --- | --- |
| Everyday | `6ed0dca54f1faa100dd647d792af121eecc70645074fc0b01db0f4d8f3c4c3ad` |
| Knowledge | `865130d687310d297a1456ca2d9d9e1a80ce1afe8052ff2247a869c977dd0f8d` |
| World | `e740fef5f70e80c2a8b2b4d591ecb0c43b9bef3a5e334b3d99d62c3684eb2f4c` |
| Selected | `eba6b3a1f8cbf3c89d28ddcc38ea2c8cade8a8071c4ecfa48b3019916952b88f` |

| Collection | Decks | Selected and packed memberships | Examples |
| --- | ---: | ---: | ---: |
| Everyday | 2 | 1,083 | 1,705 |
| Knowledge | 5 | 4,846 | 6,811 |
| World | 2 | 989 | 1,455 |

The original command built 5,755 memberships from the same candidates.
Compared by deck and target, it omitted 5,312 selected memberships and
included 4,149 others. The preview matched all 6,918 memberships in order
and all 9,971 examples. They represent 6,080 distinct targets, not 6,918
separate learning histories. The structural audit warned only about seven
decks under 1,000 targets. None were padded.

A local JVM harness used the shared index checks, collection filters,
`decodeCatalogDeckBytes` and `PackLoader.importJsonl`. A recording DAO
captured 6,918 memberships and 9,971 contexts; no rows were skipped. A
single-byte change in each of the nine compressed files was rejected.
For the first-card check the harness passed the imported rows to
`catalogueStart` with a controlled equal-difficulty prior. Across 32 seeds
per deck, each six-card draw stayed within twelve eligible positions,
replayed with the same seed and left shared slots and started packs alone.

This is not Room persistence, a phone test, a check of every translation or
a public catalogue. Broader source review and visible attribution in the
client remain separate work. Offline regression:
`python3 tools/catalog/test_pack_selected_preview.py`.
