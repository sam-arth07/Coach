import unittest

from changed_areas import EVERYTHING, areas_for


class AreasForTest(unittest.TestCase):
    def check(self, expected, *paths):
        for path in paths:
            with self.subTest(path):
                self.assertEqual(set(expected), set(areas_for(path)))

    def test_supporting_files_need_no_app_checks(self):
        self.check(
            [],
            ".github/claude-review/review.py",
            ".github/workflows/claude-review.yml",
            ".github/workflows/release.yml",
            "scripts/ci/next_version.py",
            "scripts/release/create_signing_key.sh",
            "docs/prd-coach-visibility.md",
            "README.md",
        )

    def test_shared_code_and_the_build_need_everything(self):
        self.check(
            EVERYTHING,
            "shared/src/commonMain/kotlin/com/example/coach/App.kt",
            "shared/src/commonTest/kotlin/com/example/coach/core/model/CoachProfileTest.kt",
            "shared/src/commonMain/composeResources/files/terms.md",
            "shared/build.gradle.kts",
            "push/build.gradle.kts",
            "push/src/commonMain/kotlin/kmp/push/Push.kt",
            "androidApp/build.gradle.kts",
            "gradle/libs.versions.toml",
            "gradle.properties",
            ".github/workflows/checks.yml",
            ".github/actions/setup-gradle/action.yml",
            "scripts/ci/changed_areas.py",
        )

    def test_platform_code_skips_the_other_platform(self):
        self.check(["android", "kotlin"], "androidApp/src/main/kotlin/com/example/coach/MainActivity.kt")
        self.check(["android", "kotlin"], "shared/src/androidMain/kotlin/com/example/coach/Platform.android.kt")
        self.check(["android"], "androidApp/src/main/res/values/strings.xml")
        self.check(["ios", "kotlin"], "shared/src/iosMain/kotlin/com/example/coach/Platform.ios.kt")
        self.check(["android", "kotlin"], "push/src/androidMain/kotlin/kmp/push/PushService.kt")
        self.check(["ios", "kotlin"], "push/src/iosMain/kotlin/kmp/push/PushIos.kt")
        self.check(["ios"], "iosApp/iosApp/ContentView.swift", "push/ios/PushAppDelegate.swift")

    def test_style_settings_only_need_the_style_checks(self):
        self.check(["kotlin"], ".editorconfig", "config/detekt/baseline.xml")

    def test_unknown_files_need_everything(self):
        self.check(EVERYTHING, "wearApp/src/main/AndroidManifest.xml", "Dockerfile")


if __name__ == "__main__":
    unittest.main()
