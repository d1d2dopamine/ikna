#!/usr/bin/env python3
"""A complete three-collection fixture, including rejection before publication."""
import gzip
import json
from pathlib import Path
import tempfile
from unittest.mock import patch

from catalogue_v2 import target_id
from ingest.model import Candidate, Origin, write_jsonl
from pack_selected_preview import run
import publish
import selection_experiment
from segmentation import utf16_slice


def fixture():
    sources = [
        ("everyday", "tatoeba", "fixture", {"contextContributor": "Fixture"}),
        ("knowledge", "wikimatrix", "v1", {}),
        ("world", "globalvoices", "v2018q4", {
            "articleUrl": "https://globalvoices.org/example/",
            "meaningArticleUrl": "https://es.globalvoices.org/ejemplo/",
            "contributors": ["Example Author", "Example Translator"],
        }),
    ]
    for collection, family, version, attribution in sources:
        for i, (text, meaning) in enumerate((
            ("The city lies on the northern coast.", "La ciudad se encuentra en la costa norte."),
            ("Water freezes at zero degrees Celsius.", "El agua se congela a cero grados Celsius."),
            ("Before the storm, the coast was quiet.", "Antes de la tormenta, la costa estaba tranquila."),
            ("🚲 The city is quiet again.", "La ciudad está tranquila de nuevo."),
        )):
            yield Candidate(collection, "en", "es", text, meaning, [
                Origin(family, version, f"{family}:{10+i}", f"{family}:{20+i}",
                       1.3 if collection == "knowledge" else None, dict(attribution))])


def main():
    with tempfile.TemporaryDirectory() as tmp:
        root = Path(tmp)
        candidates, selected = root / "input.gz", root / "selected.jsonl.gz"
        report, sample = root / "selection.json", root / "sample.jsonl.gz"
        rows = list(fixture())
        write_jsonl(str(candidates), rows)
        args = selection_experiment.parser().parse_args([
            "--candidates", str(candidates), "--selected-output", str(selected),
            "--json", str(report), "--markdown", str(root / "selection.md"),
            "--preview", str(sample), "--preview-limit-per-deck", "1",
            "--staging", str(root / "stage.db"), "--learn", "en", "--meanings", "es",
            "--min-deck", "1", "--function-top", "0", "--quality-policy", "boundary-diversity-v2"])
        data, preview = selection_experiment.build_report(args)
        selection_experiment.write_preview(str(sample), preview)
        report.write_text(json.dumps(data), encoding="utf-8")
        out = root / "packs"
        run([candidates], report, selected, out)
        index = json.loads((out / "index.json").read_text(encoding="utf-8"))
        assert index["publicationSafe"] is False
        assert {d["collection"] for d in index["decks"]} == {"everyday", "knowledge", "world"}
        expected = [json.loads(row) for row in gzip.open(selected, "rt", encoding="utf-8")]
        assert len(expected) > len(preview)
        for deck in index["decks"]:
            chosen = [r for r in expected if r["deckId"] == deck["id"]]
            with gzip.open(out / deck["file"], "rt", encoding="utf-8") as handle:
                for card, row in zip(map(json.loads, handle), chosen, strict=True):
                    assert card["targetId"] == row["targetId"] and card["freqRank"] == row["freqRank"]
                    for item, src in zip([card, *card.get("contexts", [])], row["contexts"], strict=True):
                        for key in ("candidateId", "contextId", "meaningId", "context"):
                            assert item[key] == src[key]
                        assert item["translation"].split("\n— ", 1)[0] == src["meaning"]
                        surface = utf16_slice(item["context"], item["targetStart"], item["targetEnd"])
                        assert target_id("en", surface) == card["targetId"]
                        assert item["sourceVersion"] == src["origins"][0]["sourceVersion"]
                        if deck["collection"] == "world":
                            assert item["attribution"] == src["origins"][0]["attribution"]
                        if deck["collection"] == "knowledge":
                            assert item["alignmentScore"] == 1.3

        with patch("sys.argv", ["publish", "--dir", str(out), "--repo", "fixture/offline"]), \
             patch.object(publish, "read_release", side_effect=AssertionError("unexpected network")):
            assert publish.main() == 2

        def rejected(path, reason):
            target = root / "rejected"
            try:
                run([candidates], report, path, target)
            except ValueError as exc:
                assert reason in str(exc), exc
            else:
                raise AssertionError(f"accepted invalid {reason}")
            assert not target.exists()

        rejected(sample, "selected file differs")
        data["selectedMaterial"]["contexts"] += 1
        report.write_text(json.dumps(data), encoding="utf-8")
        rejected(selected, "totals or hash")
        data["selectedMaterial"]["contexts"] -= 1
        report.write_text(json.dumps(data), encoding="utf-8")
        for record in rows:
            if record.collection == "world":
                record.origins[0].attribution["contributors"] = ["Changed credit"]
        write_jsonl(str(candidates), rows)
        rejected(selected, "origin differs")
    print("Selected preview: three collections, exact order, spans, credits and rejection gates OK")


if __name__ == "__main__":
    main()
