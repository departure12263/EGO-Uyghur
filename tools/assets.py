"""Restore verified offline dependencies. Never extract arbitrary archive paths."""
import argparse
import hashlib
import json
import shutil
import tempfile
from pathlib import Path
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
MANIFEST = json.loads(Path(__file__).with_name("assets.json").read_text("utf-8"))


def digest(path):
    with path.open("rb") as f:
        return hashlib.file_digest(f, "sha256").hexdigest()


def valid(path, spec):
    return (path.is_file() and path.stat().st_size == spec["bytes"]
            and digest(path) == spec["sha256"])


def main():
    cli = argparse.ArgumentParser(description=__doc__)
    cli.add_argument("archive", type=Path, nargs="?", help=MANIFEST["archive"])
    cli.add_argument("--platform", choices=["android", "ios", "all"], default="all")
    args = cli.parse_args()
    if args.archive and digest(args.archive) != MANIFEST["sha256"]:
        cli.error("Archive SHA-256 mismatch. No files were installed.")
    todo = []
    count = 0
    for name, spec in MANIFEST["files"].items():
        for target in spec["targets"]:
            platform = target.split("/", 1)[0]
            if args.platform not in ("all", platform):
                continue
            path = ROOT / target
            if platform not in ("android", "ios") or path.resolve() != path or ".." in path.parts:
                cli.error(f"Unsafe target: {target}")
            count += 1
            if not valid(path, spec):
                if path.exists():
                    cli.error(f"Refusing to overwrite a different file: {target}")
                todo.append((name, spec, path))
    if todo and not args.archive:
        cli.error(f"{len(todo)} files missing. Run again with {MANIFEST['archive']}.")
    if todo:
        with ZipFile(args.archive) as archive:
            for name, spec, path in todo:
                if archive.getinfo(name).file_size != spec["bytes"]:
                    cli.error(f"Unexpected size: {name}")
                path.parent.mkdir(parents=True, exist_ok=True)
                with tempfile.TemporaryDirectory(dir=path.parent) as folder:
                    tmp = Path(folder) / "asset"
                    with archive.open(name) as source, tmp.open("wb") as dest:
                        shutil.copyfileobj(source, dest, 1024 * 1024)
                    if not valid(tmp, spec):
                        cli.error(f"File SHA-256 mismatch: {name}")
                    tmp.replace(path)
    print(f"Verified {count} files, installed {len(todo)}.")


if __name__ == "__main__":
    main()
