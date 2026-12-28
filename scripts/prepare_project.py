#!/usr/bin/env python3
"""Safely unpack and validate a Xiaomi Vela JS project archive."""
import argparse
import os
import shutil
import stat
import zipfile
from pathlib import Path, PurePosixPath

MAX_ARCHIVE_BYTES = 100 * 1024 * 1024
MAX_UNPACKED_BYTES = 500 * 1024 * 1024
MAX_ENTRIES = 10000

def safe_extract(archive: Path, destination: Path) -> None:
    if archive.stat().st_size > MAX_ARCHIVE_BYTES:
        raise SystemExit("ZIP is larger than the 100 MiB limit.")
    destination.mkdir(parents=True, exist_ok=True)
    total = 0
    with zipfile.ZipFile(archive) as zf:
        entries = zf.infolist()
        if len(entries) > MAX_ENTRIES:
            raise SystemExit("ZIP contains too many entries.")
        for info in entries:
            name = info.filename.replace("\\", "/")
            rel = PurePosixPath(name)
            mode = info.external_attr >> 16
            if rel.is_absolute() or ".." in rel.parts or not rel.parts:
                raise SystemExit(f"Unsafe path in ZIP: {name}")
            if stat.S_ISLNK(mode):
                raise SystemExit(f"Symbolic links are not allowed: {name}")
            total += info.file_size
            if total > MAX_UNPACKED_BYTES:
                raise SystemExit("Unpacked project exceeds the 500 MiB limit.")
            target = destination.joinpath(*rel.parts)
            if info.is_dir():
                target.mkdir(parents=True, exist_ok=True)
                continue
            target.parent.mkdir(parents=True, exist_ok=True)
            with zf.open(info) as source, target.open("wb") as output:
                shutil.copyfileobj(source, output)

def find_project_root(folder: Path) -> Path:
    candidates = [folder]
    candidates.extend(p for p in folder.iterdir() if p.is_dir())
    for candidate in candidates:
        if (candidate / "package.json").is_file() and (candidate / "src" / "manifest.json").is_file():
            return candidate
    raise SystemExit(
        "Not a supported Xiaomi Vela JS project: expected package.json and src/manifest.json at ZIP root (or one top-level folder)."
    )

def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("archive")
    parser.add_argument("destination")
    args = parser.parse_args()
    archive = Path(args.archive)
    destination = Path(args.destination).resolve()
    staging = destination.parent / "rpk-unpack-staging"
    if staging.exists():
        shutil.rmtree(staging)
    safe_extract(archive, staging)
    project = find_project_root(staging)
    if destination.exists():
        shutil.rmtree(destination)
    shutil.copytree(project, destination, ignore=shutil.ignore_patterns(
        ".git", "node_modules", "dist", "build", ".DS_Store"
    ))
    shutil.rmtree(staging, ignore_errors=True)
    print("Validated Xiaomi Vela JS project structure.")

if __name__ == "__main__":
    main()
