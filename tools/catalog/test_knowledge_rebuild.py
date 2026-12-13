#!/usr/bin/env python3
from __future__ import annotations
import gzip, hashlib, json, tempfile
from pathlib import Path

from ingest.model import Candidate, Origin, read_jsonl, write_jsonl
from knowledge_rebuild import DEFAULT_POLICY, build_report, load_policy, parser, pair_key, samples_markdown


def candidate(score: float, text: str, lang: str="en", meaning: str="es") -> Candidate:
    return Candidate(
        collection="knowledge", lang=lang, meaning_lang=meaning,
        context=text, meaning="Una traduccion humana suficientemente larga.",
        origins=[Origin("wikimatrix", "v1", f"wm:{lang}:{score}:{text}", f"wm:{meaning}:{score}:{text}", alignment_score=score)],
    )


def main() -> int:
    assert pair_key("es", "en") == "en-es"
    default_policy = load_policy(str(DEFAULT_POLICY))
    assert len(default_policy["pairs"]) == 55
    assert {rule["action"] for rule in default_policy["pairs"].values()} == {"review"}
    assert {rule["minScore"] for rule in default_policy["pairs"].values()} <= {1.10, 1.11, 1.12}
    with tempfile.TemporaryDirectory(prefix="ikna-knowledge-") as td:
        root = Path(td)
        inp = root / "in.jsonl.gz"
        write_jsonl(str(inp), [candidate(1.30, "Water freezes at zero degrees Celsius."), candidate(1.01, "A deliberately weaker aligned sentence remains measurable.")])
        policy = root / "policy.json"
        policy.write_text(json.dumps({
            "policyVersion":1,
            "default":{"action":"review","minScore":1.10},
            "pairs":{}
        }), encoding="utf-8")
        args = parser().parse_args(["--candidates",str(inp),"--policy",str(policy),"--pool",str(root/"pool.jsonl.gz"),"--json",str(root/"r.json"),"--markdown",str(root/"r.md"),"--samples",str(root/"s.md"),"--sample-per-pair","1"])
        report = build_report(args)
        assert report["status"] == "requires-manual-review"
        assert report["summary"]["retainedCandidates"] == 1
        assert len(read_jsonl(str(root/"pool.jsonl.gz"))) == 1
        assert len(report["samples"]) == 1
        assert report["samples"][0]["alignmentScore"] == 1.30
        assert report["pairs"][0]["retainedRate"] == 0.5

        policy.write_text(json.dumps({
            "policyVersion":1,
            "default":{"action":"review","minScore":1.04},
            "pairs":{"en-es":{"action":"reject","minScore":None,"note":"fixture rejection"}}
        }), encoding="utf-8")
        report = build_report(args)
        assert report["summary"]["retainedCandidates"] == 0
        assert report["rejectedPairs"] == ["en-es"]
        assert report["samples"] == []

        # A score above the floor is not enough: titles often repeat with
        # only different punctuation. Keep translated sentences sharing a name.
        args.policy = str(DEFAULT_POLICY)
        origin = Origin("wikimatrix", "v1", "wm:1", "wm:2", alignment_score=1.3)
        translated = Candidate("knowledge", "en", "es", "We went to Barcelona.",
                               "Fuimos a Barcelona.", [origin])
        echo = Candidate("knowledge", "en", "es", "«Welcome to Barcelona».",
                         "WELCOME TO BARCELONA!", [origin])
        refs = default_policy["pairs"]["en-ru"]["deferAlignments"][0]["refs"]
        def aligned(a, b, reverse=False):
            return Candidate("knowledge", "ru" if reverse else "en", "en" if reverse else "ru",
                             "First test sentence.", "Second test sentence.",
                             [Origin("wikimatrix", "v1", a, b, alignment_score=1.3)])

        different = aligned(refs[0], "wm:different")
        write_jsonl(str(inp), [translated, echo, aligned(*refs),
                               aligned(*reversed(refs), reverse=True), different])
        report = build_report(args)
        assert not report["publicationSafe"] and report["status"] == "requires-manual-review"
        assert report["summary"]["deferredCopies"] == 1
        assert report["summary"]["deferredAlignments"] == 2
        assert read_jsonl(args.pool) == [translated, different]
        assert report["source"]["licence"] == "CC-BY-SA-4.0"
        assert report["source"]["version"] == "v1"
        assert report["poolJsonlSha256"] == hashlib.sha256(gzip.decompress(Path(args.pool).read_bytes())).hexdigest()
        assert report["policySha256"] == hashlib.sha256(DEFAULT_POLICY.read_bytes()).hexdigest()
        evidence = samples_markdown(report)
        assert "wm:1" in evidence and "wm:2" in evidence and "wm:different" in evidence
        assert "WELCOME TO BARCELONA" not in evidence

        for invalid in (
            Origin("wikimatrix", "v2", "wm:1", "wm:2", 1.3),
            Origin("wikimatrix", "v1", "wm:1", "", 1.3),
            Origin("wikimatrix", "v1", "wm:1", "wm:2", float("inf")),
            Origin("wikimatrix", "v1", "wm:1", "wm:2", float("nan")),
            Origin("wikimatrix", "v1", "wm:1", "wm:2", True),
            Origin("wikimatrix", "v1", "wm:1", "wm:2", None),
        ):
            translated.origins = [origin, invalid]
            write_jsonl(str(inp), [translated])
            try:
                build_report(args)
            except ValueError:
                pass
            else:
                raise AssertionError(f"unverified origin accepted: {invalid}")
    print("Knowledge Part 8 contracts: OK")
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
