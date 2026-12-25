import unittest
from unittest import mock

import next_version
from next_version import bump_for, bumped, latest_version


class NextVersionTest(unittest.TestCase):
    def test_the_latest_tag_is_the_highest_version_not_the_last_in_the_alphabet(self):
        self.assertEqual((1, 10, 0), latest_version(["v1.9.3", "v1.10.0", "v1.2.0", ""]))

    def test_other_tags_are_ignored(self):
        self.assertIsNone(latest_version(["nightly", "v2", "v1.0.0-rc1", ""]))

    def test_the_biggest_label_wins_and_patch_is_the_default(self):
        self.assertEqual("patch", bump_for([]))
        self.assertEqual("patch", bump_for(["bug", "release:unknown"]))
        self.assertEqual("minor", bump_for(["bug", "release:minor"]))
        self.assertEqual("major", bump_for(["release:minor", "release:major", "release:patch"]))

    def test_a_bump_resets_the_smaller_parts(self):
        self.assertEqual((1, 2, 4), bumped((1, 2, 3), "patch"))
        self.assertEqual((1, 3, 0), bumped((1, 2, 3), "minor"))
        self.assertEqual((2, 0, 0), bumped((1, 2, 3), "major"))


class DecisionTest(unittest.TestCase):
    def decide(self, tags, files=(), labels=(), new_commits=True, forced=None):
        def run(*command):
            return list(tags) if command[1] == "tag" else ["abc" if new_commits else ""]

        with (
            mock.patch.object(next_version, "run", run),
            mock.patch.object(next_version, "changed_files", lambda base, head: list(files)),
            mock.patch.object(next_version, "labels_since", lambda tag: list(labels)),
        ):
            return next_version.next_version(forced)

    def test_the_first_release_is_1_0_0(self):
        self.assertEqual((1, 0, 0), self.decide([]))

    def test_a_change_to_the_android_app_is_released(self):
        files = ["shared/src/commonMain/kotlin/com/example/coach/App.kt"]
        self.assertEqual((1, 0, 1), self.decide(["v1.0.0"], files))
        self.assertEqual((1, 1, 0), self.decide(["v1.0.0"], files, ["release:minor"]))

    def test_other_changes_are_released_only_by_hand(self):
        files = ["README.md", "iosApp/iosApp/iOSApp.swift", ".github/workflows/checks.yml", "scripts/ci/changed_areas.py"]
        self.assertIsNone(self.decide(["v1.0.0"], files))
        self.assertEqual((1, 0, 1), self.decide(["v1.0.0"], files, forced="patch"))

    def test_a_commit_that_is_already_released_is_never_released_again(self):
        self.assertIsNone(self.decide(["v1.0.0"], new_commits=False, forced="major"))


if __name__ == "__main__":
    unittest.main()
