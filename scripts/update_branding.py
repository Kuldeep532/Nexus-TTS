#!/usr/bin/env python3
"""Update Nivara's app name and Android package in one controlled operation."""

import argparse
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
OLD_NAME = "Nivara"
OLD_PACKAGE = "com.nexus.nivara"
OLD_TAGLINE = "Private by nature. Designed around you."


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--app-name", required=True)
    parser.add_argument("--package-name", required=True)
    parser.add_argument("--tagline", required=True)
    args = parser.parse_args()

    if not args.app_name.strip() or not args.tagline.strip():
        raise SystemExit("App name and tagline cannot be empty.")
    if not re.fullmatch(r"[A-Za-z][A-Za-z0-9_]*(\.[A-Za-z][A-Za-z0-9_]*){1,}", args.package_name):
        raise SystemExit("Package name must contain at least two valid dot-separated parts.")

    replacements = {
        OLD_PACKAGE: args.package_name,
        OLD_NAME: args.app_name,
        OLD_NAME.upper(): args.app_name.upper(),
        OLD_TAGLINE: args.tagline,
    }

    paths = [
        ROOT / "app/build.gradle.kts",
        ROOT / "app/src/main/AndroidManifest.xml",
        ROOT / "settings.gradle.kts",
        ROOT / "README.md",
        ROOT / ".github/workflows/build-apk.yml",
    ]
    source_root = ROOT / "app/src/main/java"
    if source_root.exists():
        paths.extend(source_root.rglob("*.kt"))

    for path in paths:
        if not path.exists():
            continue
        content = path.read_text(encoding="utf-8")
        for old, new in replacements.items():
            content = content.replace(old, new)
        path.write_text(content, encoding="utf-8")

    source_dir = source_root / "com/nexus/nivara"
    target_dir = source_root / Path(*args.package_name.split("."))
    if source_dir.exists() and source_dir != target_dir:
        if target_dir.exists():
            raise SystemExit("The destination package folder already exists; inspect it before renaming.")
        temporary_dir = source_dir.with_name("nivara-package-temp")
        if temporary_dir.exists():
            raise SystemExit("A temporary package folder already exists; inspect it before retrying.")
        source_dir.rename(temporary_dir)
        target_dir.parent.mkdir(parents=True, exist_ok=True)
        temporary_dir.rename(target_dir)
        for parent in [source_dir.parent, source_dir.parent.parent]:
            try:
                parent.rmdir()
            except OSError:
                pass


if __name__ == "__main__":
    main()
