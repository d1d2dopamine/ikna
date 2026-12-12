#!/usr/bin/env python3
"""Offline checks for the local site contract and the release upload boundaries."""
from pathlib import Path
import re
from tempfile import TemporaryDirectory
import unittest

from check_ikna_downloads import MANIFEST, UPLOADS, check, read_contract


class DownloadPreflightTest(unittest.TestCase):
    def setUp(self):
        tmp = TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.output = Path(tmp.name)
        self.contract = read_contract()

    def files(self, names):
        for name in names:
            (self.output / name).write_bytes(b"fixture")

    def test_isolated_jobs_and_version_independent_names(self):
        for platform, names in self.contract.items():
            out = self.output / platform
            out.mkdir()
            for name in names:
                (out / name).write_bytes(b"future version")
            (out / "build.log").touch()  # not uploaded
            before = {p.name: p.read_bytes() for p in out.iterdir()}
            self.assertEqual(sorted(names), check(platform, out))
            self.assertEqual(before, {p.name: p.read_bytes() for p in out.iterdir()})

    def test_every_download_is_required_case_sensitive_and_nonempty(self):
        for platform, names in self.contract.items():
            self.files(names)
            for name in names:
                with self.subTest(name=name):
                    path = self.output / name
                    alternate = path.with_name("Ikna" + name[4:])
                    path.rename(alternate)
                    with self.assertRaisesRegex(ValueError, "missing"):
                        check(platform, self.output)
                    alternate.unlink()
                    with self.assertRaisesRegex(ValueError, "missing"):
                        check(platform, self.output)
                    path.touch()
                    with self.assertRaisesRegex(ValueError, "empty"):
                        check(platform, self.output)
                    path.unlink()
                    path.mkdir()
                    with self.assertRaisesRegex(ValueError, "regular file"):
                        check(platform, self.output)
                    path.rmdir()
                    self.files([name])

    def test_no_extra_uploads(self):
        for platform, names in self.contract.items():
            self.files(names)
            extra = "unexpected-" + sorted(names)[0]
            self.files([extra])
            with self.assertRaisesRegex(ValueError, "unexpected"):
                check(platform, self.output)

    def test_rejects_malformed_or_incomplete_contract(self):
        reference = MANIFEST.read_bytes()
        rows = reference.splitlines(keepends=True)
        for data in [reference[:-1], reference.replace(b"\n", b"\r\n"), reference + rows[-1],
                     b"".join(reversed(rows)), b"".join(rows[1:]), b"../" + reference,
                     reference.replace(b".zip\n", b".exe\n")]:
            path = self.output / "contract.txt"
            path.write_bytes(data)
            with self.assertRaises(ValueError):
                read_contract(path)

    def test_checks_are_immediately_before_the_matching_uploads(self):
        workflow = (MANIFEST.parents[2] / ".github/workflows/release.yml").read_text(encoding="utf-8")
        self.assertEqual(len(UPLOADS), workflow.count("- name: Publish\n"))
        for platform, patterns in UPLOADS.items():
            step = f"tools/ci/check_ikna_downloads.py {platform} out\n"
            self.assertEqual(1, workflow.count(step))
            following = workflow.split(step, 1)[1].lstrip()
            self.assertTrue(following.startswith("- name: Publish\n"))
            files = following.split("files:", 1)[1].split("name:", 1)[0]
            self.assertEqual({"out/" + p for p in patterns}, set(re.findall(r"out/\S+", files)))


if __name__ == "__main__":
    unittest.main()
