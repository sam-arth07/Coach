#!/usr/bin/env python3
"""Work out which checks a change needs, from the files it touches.

    changed_areas.py BASE HEAD     compare two commits
    changed_areas.py --all         run everything

Prints kotlin=, android= and ios= lines for GITHUB_OUTPUT. A file that no rule below
knows about runs everything, so a new folder is never skipped by accident.
"""
import fnmatch
import subprocess
import sys

AREAS = ("kotlin", "android", "ios")
EVERYTHING = frozenset(AREAS)

# The first matching rule wins. "*" also matches "/".
# "kotlin" (ktlint and detekt) is added for every .kt and .kts file, whatever the rule says.
RULES = [
    # Read by both apps' builds, even where a later rule would say otherwise.
    ("*.gradle.kts", EVERYTHING),
    # Platform code.
    ("androidApp/src/*", {"android"}),
    ("shared/src/android*", {"android"}),
    ("shared/src/ios*", {"ios"}),
    ("iosApp/*", {"ios"}),
    ("push/src/android*", {"android"}),
    ("push/src/ios*", {"ios"}),
    ("push/ios/*", {"ios"}),
    ("shared/*", EVERYTHING),
    # Settings of a single check.
    (".editorconfig", {"kotlin"}),
    ("config/detekt/*", {"kotlin"}),
    ("scripts/ci/check_file_sizes.py", {"android"}),
    # This pipeline itself.
    (".github/workflows/checks.yml", EVERYTHING),
    # Never part of either app.
    (".github/workflows/*", set()),
    (".github/claude-review/*", set()),
    ("scripts/ci/test_*.py", set()),
    ("scripts/ci/next_version.py", set()),
    ("scripts/release/*", set()),
    ("docs/*", set()),
    (".artifacts/*", set()),
    (".clinerules/*", set()),
    (".gitignore", set()),
    ("*.md", set()),
]


def areas_for(path):
    areas = next((areas for pattern, areas in RULES if fnmatch.fnmatchcase(path, pattern)), EVERYTHING)
    return areas | {"kotlin"} if path.endswith((".kt", ".kts")) else areas


def changed_files(base, head):
    # --no-renames lists a moved file under both its old and new path.
    command = ["git", "diff", "--name-only", "--no-renames", "-z", base, head]
    return [path for path in subprocess.run(command, check=True, capture_output=True, text=True).stdout.split("\0") if path]


def main(arguments):
    if arguments == ["--all"]:
        needed = EVERYTHING
    else:
        needed = set()
        for path in changed_files(*arguments):
            areas = areas_for(path)
            print(f"{path}: {', '.join(sorted(areas)) or 'no app checks'}", file=sys.stderr)
            needed |= areas
    for area in AREAS:
        print(f"{area}={'true' if area in needed else 'false'}")


if __name__ == "__main__":
    main(sys.argv[1:])
