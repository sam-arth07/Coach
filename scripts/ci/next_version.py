#!/usr/bin/env python3
"""Decide whether this commit gets a release, and with which version.

    next_version.py            release only if the Android app changed
    next_version.py minor      release anyway, raising at least this part

The version comes from the release tags (v1.2.3), so no file has to be edited for a release.
The bump is the biggest one asked for by a pull request merged since the last release:
the label release:major or release:minor, and patch when there is no label.

Prints version= for GITHUB_OUTPUT, left empty when there is nothing to release.
Needs the full git history with tags, gh, and GITHUB_REPOSITORY.
"""
import os
import re
import subprocess
import sys

from changed_areas import areas_for, changed_files

FIRST_VERSION = (1, 0, 0)
BUMPS = ("patch", "minor", "major")
LABEL_PREFIX = "release:"
# Some of these files make the Android checks run, but none of them end up in the app.
PIPELINE_FOLDERS = (".github/", "scripts/")


def run(*command):
    return subprocess.run(command, check=True, stdout=subprocess.PIPE, text=True).stdout.split("\n")


def latest_version(tags):
    matches = (re.fullmatch(r"v(\d+)\.(\d+)\.(\d+)", tag) for tag in tags)
    return max((tuple(map(int, match.groups())) for match in matches if match), default=None)


def bump_for(labels):
    asked = {label.removeprefix(LABEL_PREFIX) for label in labels if label.startswith(LABEL_PREFIX)}
    return max(asked & set(BUMPS), key=BUMPS.index, default="patch")


def bumped(version, bump):
    major, minor, patch = version
    return {"major": (major + 1, 0, 0), "minor": (major, minor + 1, 0), "patch": (major, minor, patch + 1)}[bump]


def text(version):
    return ".".join(map(str, version))


def changes_app(path):
    return not path.startswith(PIPELINE_FOLDERS) and "android" in areas_for(path)


def labels_since(tag):
    """The labels of every pull request merged after the tag."""
    repository = os.environ["GITHUB_REPOSITORY"]
    labels = []
    for commit in filter(None, run("git", "rev-list", "--first-parent", f"{tag}..HEAD")):
        labels += run("gh", "api", f"repos/{repository}/commits/{commit}/pulls", "--jq", ".[].labels[].name")
    return labels


def next_version(forced):
    # All tags, not only those behind HEAD: re-running an old commit must not reuse a version.
    latest = latest_version(run("git", "tag", "--list"))
    if latest is None:
        return FIRST_VERSION
    tag = f"v{text(latest)}"
    if not any(run("git", "rev-list", "--max-count=1", f"{tag}..HEAD")):
        print(f"Everything here is already in {tag}.", file=sys.stderr)
        return None
    if not forced and not any(map(changes_app, changed_files(tag, "HEAD"))):
        print(f"The Android app hasn't changed since {tag}.", file=sys.stderr)
        return None
    labels = labels_since(tag)
    if forced:
        labels.append(LABEL_PREFIX + forced)
    return bumped(latest, bump_for(labels))


def main(arguments):
    forced = arguments[0] if arguments else None
    if forced and forced not in BUMPS:
        sys.exit(f"Unknown bump {forced!r}, use one of: {', '.join(BUMPS)}")
    version = next_version(forced)
    print(f"version={text(version) if version else ''}")


if __name__ == "__main__":
    main(sys.argv[1:])
