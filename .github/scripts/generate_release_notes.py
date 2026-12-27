"""Generate one version's release notes from the bundled five-version history."""

import argparse
import json
import re
from pathlib import Path
from urllib.parse import quote

SOURCE = Path(__file__).resolve().parents[2] / "patches/src/main/resources/morphe/whats-new.json"
REPOSITORY = "https://github.com/mvaishak/letterboxd-morphe-patches"
RELEASES_URL = f"{REPOSITORY}/releases"
FOOTER_LABEL = "View all releases (Stable & Dev):"
VERSION = re.compile(r"[0-9]+\.[0-9]+\.[0-9]+(?:-[0-9A-Za-z.-]+)?(?:\+[0-9A-Za-z.-]+)?")
LIMIT = 5


def validate_history(history):
    if history.get("format") != 1:
        raise ValueError("Unsupported release history format")
    instructions = history.get("instructions")
    if not isinstance(instructions, str) or not instructions.strip() or FOOTER_LABEL in instructions:
        raise ValueError("Missing or invalid Mods instructions")
    entries = history.get("entries")
    if not isinstance(entries, list) or not 1 <= len(entries) <= LIMIT:
        raise ValueError("Release history must contain 1 to 5 versions")
    versions = set()
    for index, entry in enumerate(entries):
        version = entry.get("version", "")
        if not isinstance(version, str) or not VERSION.fullmatch(version) or version in versions:
            raise ValueError("Invalid or duplicate version")
        versions.add(version)
        pending = entry.get("pending", False)
        if not isinstance(pending, bool) or (pending and index != 0):
            raise ValueError("Only the current version may be pending")
        changes = entry.get("changes")
        if not isinstance(changes, list) or not 1 <= len(changes) <= 6:
            raise ValueError("Each version needs 1 to 6 change bullets")
        for change in changes:
            if (not isinstance(change, str) or not change.strip()
                    or "\n" in change or "\r" in change or FOOTER_LABEL in change):
                raise ValueError("Each change must be one nonempty line")
        if len(set(changes)) != len(changes):
            raise ValueError("Duplicate change in one version")
        previous = entry.get("previousVersion")
        if previous is not None and (not isinstance(previous, str)
                or not VERSION.fullmatch(previous) or previous == version):
            raise ValueError("Invalid previous version")
        if index + 1 < len(entries) and previous != entries[index + 1].get("version"):
            raise ValueError("Each entry must follow the preceding published version")
    return entries


def release_notes(history, version):
    entries = validate_history(history)
    if not VERSION.fullmatch(version):
        raise ValueError("Invalid release version")
    current = entries[0]
    if version in {entry["version"] for entry in entries[1:]}:
        raise ValueError("Release version is already in the history")
    if not current.get("pending", False) and current["version"] != version:
        raise ValueError("Add a pending entry before preparing another version")
    previous = current.get("previousVersion")
    if previous == version:
        raise ValueError("Release and previous version must differ")
    tag = quote(f"v{version}", safe="")
    url = f"{REPOSITORY}/releases/tag/{tag}"
    if previous:
        url = f"{REPOSITORY}/compare/{quote(f'v{previous}', safe='')}...{tag}"
    changes = "\n".join(f"•  {change}" for change in current["changes"])
    return (f"## [{version}]({url})\n\n{changes}\n\n"
            f"{history['instructions'].strip()}\n\n**{FOOTER_LABEL}**\n{RELEASES_URL}")


def history_preview(history):
    entries = validate_history(history)
    sections = []
    for entry in entries:
        preview = " (preview)" if entry.get("pending", False) else ""
        changes = "\n".join(f"•  {change}" for change in entry["changes"])
        sections.append(f"## v{entry['version']}{preview}\n{changes}")
    sections.extend((history["instructions"].strip(), f"**{FOOTER_LABEL}**\n{RELEASES_URL}"))
    return "\n\n".join(sections)


def stamp_history(history, version, path):
    # Validate public notes before changing the asset used by the build.
    release_notes(history, version)
    history["entries"][0]["version"] = version
    history["entries"][0]["pending"] = False
    validate_history(history)
    path.write_text(json.dumps(history, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("version", nargs="?")
    parser.add_argument("--history-preview", action="store_true")
    parser.add_argument("--stamp", action="store_true")
    parser.add_argument("--history-file", type=Path, default=SOURCE)
    args = parser.parse_args()
    history = json.loads(args.history_file.read_text(encoding="utf-8"))
    if args.stamp:
        if not args.version:
            parser.error("--stamp requires a version")
        stamp_history(history, args.version, args.history_file)
    if args.history_preview:
        print(history_preview(history))
    else:
        if not args.version:
            parser.error("a version is required")
        print(release_notes(history, args.version))


if __name__ == "__main__":
    main()
