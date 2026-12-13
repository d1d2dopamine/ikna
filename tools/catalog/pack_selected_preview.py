#!/usr/bin/env python3
"""Build a non-publishing client preview from complete Part 10 memberships.

Candidate dumps rebuild the original frequency space and verify source records.
They never decide which target, context or translation to use in this path.
"""
from __future__ import annotations

import argparse
from collections import Counter
import gzip
import hashlib
import json
from pathlib import Path
import sqlite3
import tempfile

import build_catalogue_v2 as packs
import catalogue_core as core
from catalogue_v2 import target_id
from selection_experiment import build_ranks, stage


def require(condition, message):
    if not condition:
        raise ValueError(message)


class SelectedPreview:
    ranks = staticmethod(build_ranks)

    def __init__(self, report, selected):
        self.report = report
        self.path = selected
        require(report.get("part") == 10 and report.get("publicationSafe") is False,
                "expected a non-publishing Part 10 report")
        material = report.get("selectedMaterial", {})
        require(material.get("format") == "selected-memberships-jsonl-gzip-v1"
                and material.get("completeIncludedDecisions") is True
                and material.get("publicationSafe") is False,
                "use --selected-output, not the sampled preview")
        self.material = material
        self.decks = {d["deckId"]: d["selectedTargets"] for d in report["decks"]
                      if d["decision"] in {"publish", "publish-thin"}}
        require(self.decks and self.decks == material["decks"], "selected deck decisions differ")
        self.pairs = {}

    def stage(self, candidates, staging):
        with self.path.open("rb") as handle:
            require(self.path.stat().st_size == self.material["sizeBytes"]
                    and hashlib.file_digest(handle, "sha256").hexdigest() == self.material["sha256"],
                    "selected file differs from report")
        stats = stage(candidates, str(staging))
        require(stats == self.report["stage"], "candidate stage differs from selection")
        # Keep the corpus and membership index on disk. A pair, not the whole
        # catalogue, is the largest unit materialised by the pack writer.
        db = sqlite3.connect(staging)
        try:
            db.execute("CREATE TABLE selected(deck TEXT, position INTEGER, row_json TEXT, "
                       "PRIMARY KEY(deck,position)) WITHOUT ROWID")
            counts = Counter()
            logical = hashlib.sha256()
            size = contexts = origins = 0
            with gzip.open(self.path, "rb") as handle:
                for raw in handle:
                    logical.update(raw)
                    size += len(raw)
                    row = json.loads(raw)
                    lang, meaning, collection, level = (row[k] for k in ("lang", "meaningLang", "collection", "level"))
                    deck = f"{lang}-{meaning}-{collection}-{level}"
                    require(row["deckId"] == deck and deck in self.decks and level in core.LEVELS,
                            "unexpected selected deck")
                    require(1 <= len(row["contexts"]) <= self.report["policy"]["contextsPerTarget"],
                            "invalid selected context count")
                    pair = (collection, lang, meaning)
                    for item in row["contexts"]:
                        families = {o["sourceFamily"] for o in item["origins"]}
                        require(len(families) == 1, "expected one source family per selected context")
                        family = next(iter(families))
                        require(self.pairs.setdefault(pair, family) == family, "mixed sources in pair")
                        contexts += 1
                        origins += len(item["origins"])
                    counts[deck] += 1
                    db.execute("INSERT INTO selected VALUES(?,?,?)", (deck, counts[deck], raw))
            require(counts == self.decks and sum(counts.values()) == self.material["memberships"]
                    and contexts == self.material["contexts"] and origins == self.material["origins"]
                    and logical.hexdigest() == self.material["logicalSha256"]
                    and size == self.material["logicalSizeBytes"], "selected material totals or hash differ")
            db.commit()
        finally:
            db.close()
        return {**stats, "selectedSha256": self.material["sha256"], "publicationSafe": False}

    def groups(self, db, collection, lang, meaning, policy, ranks):
        result = {level: {} for level in core.LEVELS}
        for level, group in result.items():
            deck = f"{lang}-{meaning}-{collection}-{level}"
            for (raw,) in db.execute("SELECT row_json FROM selected WHERE deck=? ORDER BY position", (deck,)):
                row = json.loads(raw)
                tid = row["targetId"]
                require(tid == target_id(lang, row["text"]) and tid not in group,
                        f"duplicate or changed target in {deck}")
                items = [self.context(db, row, item, policy, ranks) for item in row["contexts"]]
                primary = items[0]
                if len(items) > 1:
                    primary["contexts"] = [{k: v for k, v in alt.items() if k != "text"} for alt in items[1:]]
                group[tid] = {"targetId": tid, **primary}
        return result

    def context(self, db, row, item, policy, ranks):
        source = db.execute(
            "SELECT context, meaning, origins_json, max_alignment FROM candidate "
            "WHERE id=? AND collection=? AND lang=? AND meaning_lang=?",
            (item["candidateId"], row["collection"], row["lang"], row["meaningLang"]),
        ).fetchone()
        require(source and source[:2] == (item["context"], item["meaning"])
                and json.loads(source[2]) == item["origins"] and source[3] == item["alignmentScore"], "selected context or origin differs from candidates")
        for origin in item["origins"]:
            policy.validate_origin_for_publication(origin)
        first = item["origins"][0]
        require((first["contextRef"], first["meaningRef"]) == (item["contextId"], item["meaningId"]),
                "selected context reference mismatch")
        context, translation = source[:2]
        lang = row["lang"]
        function_top = self.report["policy"]["functionTop"]
        # The spelling on an alternative can start with a capital. Locate
        # the selected identity as a whole token here, not by substring.
        matches = [option for option in packs.phrase_choices(context, ranks, lang, function_top)
                   if option[2] == row["targetId"]]
        require(len(matches) == 1, "missing or ambiguous selected target span")
        rank, surface, _, level = matches[0]
        require(rank == row["freqRank"] and level == row["level"], "selected target rank or level changed")
        span = core.offsets(context, surface, lang)
        require(span is not None, "invalid target span")
        credit = packs.tatoeba_credit(item["contextId"])
        if credit:
            translation += core.SOURCE_MARK + credit
        card = {
            "text": surface, "context": context, "translation": translation, "freqRank": rank,
            "targetStart": span[0], "targetEnd": span[1],
            "tokens": core.token_list(context, ranks, {}, lang, function_top),
            "candidateId": item["candidateId"], "contextId": item["contextId"], "meaningId": item["meaningId"],
            "sourceFamily": policy.id, "sourceVersion": first["sourceVersion"],
        }
        if policy.required_record_attribution:
            card["attribution"] = policy.record_credit(first)
        if policy.id == "tatoeba":
            names = first.get("attribution", {})
            card["attribution"] = {k: names[k] for k in ("contextContributor", "meaningContributor") if names.get(k)}
        if item.get("alignmentScore") is not None:
            card["alignmentScore"] = item["alignmentScore"]
        return card

    def verify(self, decks):
        require({deck["id"]: deck["chunkCount"] for deck in decks} == self.decks
                and sum(deck["contextCount"] for deck in decks) == self.material["contexts"],
                "pack lost selected targets or contexts; check scope and byte caps")


def run(candidates, report, selected, out):
    source = SelectedPreview(json.loads(report.read_text(encoding="utf-8")), selected)
    require(not out.exists(), "choose a fresh preview directory")
    out.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=out.parent, prefix=".preview-") as work:
        root = Path(work) / "packs"
        # Memberships already omit the underfilled decks. Keep that exact
        # decision, including explicitly small fixture budgets.
        args = packs.parser().parse_args(["--out", str(root), "--min-deck", str(source.report["policy"]["minDeck"]),
                                          "--candidates", *map(str, candidates)])
        info = packs.build(args, selection=source)
        root.rename(out)
    return info


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--candidates", nargs="+", required=True, type=Path)
    parser.add_argument("--report", required=True, type=Path)
    parser.add_argument("--selected", required=True, type=Path)
    parser.add_argument("--out", required=True, type=Path)
    print(json.dumps(run(**vars(parser.parse_args()))["output"], indent=2))
