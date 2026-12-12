#!/usr/bin/env python3
"""Read the actual outputs immediately before this platform uploads them."""
import argparse
from fnmatch import fnmatchcase
from pathlib import Path

MANIFEST = Path(__file__).with_name("ikna-downloads.txt")
# Match the Publish globs in release.yml, including exact filename case.
UPLOADS = {
    "android": {"*.apk": 2},
    "windows": {"*.zip": 1, "*-setup.exe": 1},
    "linux": {"*.AppImage": 1},
}


def read_contract(path=MANIFEST):
    data = path.read_bytes()
    names = data.decode("ascii").splitlines()
    if names != sorted(set(names)) or data != ("\n".join(names) + "\n").encode("ascii"):
        raise ValueError(f"{path}: use unique sorted basenames, one per line with LF endings")
    if len(names) != 5 or any("/" in n or "\\" in n or not n.isprintable() for n in names):
        raise ValueError(f"{path}: expected five plain download basenames")
    by_platform = {}
    for platform, patterns in UPLOADS.items():
        expected = {n for n in names if n.startswith(f"ikna-{platform}-")}
        for pattern, count in patterns.items():
            if sum(fnmatchcase(n, pattern) for n in expected) != count:
                raise ValueError(f"{path}: expected {count} {platform} download(s) matching {pattern}")
        by_platform[platform] = expected
    return by_platform


def check(platform, output):
    expected = read_contract()[platform]
    uploads = {p.name: p for p in output.iterdir()
               if any(fnmatchcase(p.name, pattern) for pattern in UPLOADS[platform])}
    invalid = {name for name, p in uploads.items()
               if p.is_symlink() or not p.is_file() or p.stat().st_size == 0}
    problems = []
    for label, names in [
        ("missing", expected - uploads.keys()),
        ("unexpected", uploads.keys() - expected),
        ("empty or not a regular file", invalid),
    ]:
        if names:
            problems.append(f"{label}: {', '.join(sorted(map(repr, names)))}")
    if problems:
        raise ValueError("; ".join(problems) + f". Compare {output} with {MANIFEST.name} and the site links.")
    return sorted(expected)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("platform", choices=UPLOADS)
    parser.add_argument("output", type=Path, help="directory prepared for Publish")
    args = parser.parse_args()
    try:
        files = check(args.platform, args.output)
    except (OSError, ValueError) as error:
        parser.exit(1, f"Cannot publish {args.platform} downloads: {error}\n")
    print(f"{args.platform}: website download names match: {', '.join(files)}")


if __name__ == "__main__":
    main()
