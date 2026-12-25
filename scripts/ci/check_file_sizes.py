#!/usr/bin/env python3
"""Fail when a committed file, or a built APK, is bigger than it should be.

    check_file_sizes.py                      every file git tracks
    check_file_sizes.py --apk app.apk --max-mb 60
"""
import argparse
import os
import subprocess
import sys

KB = 1024

# (label, extensions, limit in bytes, what to do about it)
LIMITS = [
    ("image", (".png", ".jpg", ".jpeg", ".webp", ".gif"), 200 * KB, "convert it to WebP, shrink it, or load it from the backend"),
    ("font", (".ttf", ".otf", ".woff", ".woff2"), 400 * KB, "subset it to the characters the app uses"),
    ("audio or video", (".mp3", ".wav", ".ogg", ".m4a", ".mp4", ".mov", ".webm"), 500 * KB, "stream it instead of bundling it"),
]
DEFAULT_LIMIT = ("file", (), 500 * KB, "keep large files out of git")
VECTOR_LIMIT = ("vector drawable", (), 20 * KB, "simplify the paths or use WebP")

# Files allowed to be bigger, each with its own limit in bytes and a reason.
EXCEPTIONS = {
    # The App Store needs a 1024x1024 PNG.
    "iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/app-icon-1024.png": 1024 * KB,
}


def limit_for(path):
    extension = os.path.splitext(path)[1].lower()
    if extension == ".xml" and "/drawable" in path:
        return VECTOR_LIMIT
    return next((rule for rule in LIMITS if extension in rule[1]), DEFAULT_LIMIT)


def fail(path, message):
    print(f"::error file={path}::{message}" if os.getenv("GITHUB_ACTIONS") else f"{path}: {message}")


def check_tracked_files():
    listed = subprocess.run(["git", "ls-files", "-z"], check=True, capture_output=True, text=True).stdout
    paths = [path for path in listed.split("\0") if path and os.path.isfile(path)]
    failures = 0
    for path in paths:
        label, _, limit, advice = limit_for(path)
        limit = EXCEPTIONS.get(path, limit)
        size = os.path.getsize(path)
        if size > limit:
            failures += 1
            fail(path, f"This {label} is {size / KB:.0f} KB and the limit is {limit / KB:.0f} KB: {advice}.")
    print(f"Checked {len(paths)} files, {failures} over the limit.")
    return failures


def check_apk(path, max_mb):
    size = os.path.getsize(path) / KB / KB
    line = f"Release APK: {size:.1f} MB (limit {max_mb:g} MB)"
    print(line)
    if summary := os.getenv("GITHUB_STEP_SUMMARY"):
        with open(summary, "a", encoding="utf-8") as out:
            out.write(line + "\n")
    if size > max_mb:
        fail(path, f"{line}. Find what grew, or raise the limit in the workflow on purpose.")
        return 1
    return 0


parser = argparse.ArgumentParser()
parser.add_argument("--apk")
parser.add_argument("--max-mb", type=float)
options = parser.parse_args()
if options.apk and options.max_mb is None:
    parser.error("--apk needs --max-mb")
sys.exit(1 if (check_apk(options.apk, options.max_mb) if options.apk else check_tracked_files()) else 0)
