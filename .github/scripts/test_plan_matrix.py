import unittest

import plan_matrix as pm

NEO = ("neoforge-26.2", 25)
FORGE = ("forge-26.2", 25)
NEO3 = ("neoforge-26.3", 25)
FORGE3 = ("forge-26.3", 25)
BOTH = [NEO, FORGE, NEO3, FORGE3]  # every layer


class PlanTest(unittest.TestCase):
    def pick(self, *files):
        return pm.pick_for_files(list(files))

    def test_code_builds(self):
        for path in ("common/src/main/java/A.java", "kitted-api/version-26.2/src/main/java/B.java",
                     "version-26/src/main/java/C.java"):
            self.assertEqual(BOTH, self.pick(path), path)

    def test_a_loader_folder_builds_only_that_loader(self):
        self.assertEqual([NEO], self.pick("neoforge-26.2/build.gradle"))
        self.assertEqual([FORGE], self.pick("forge-26.2/src/main/java/A.java"))
        self.assertEqual([NEO3], self.pick("neoforge-26.3/build.gradle"))

    def test_docs_and_tools_build_nothing(self):
        for path in ("README.md", "PROJECT_STATUS.md", "docs/api.md", "curseforge/DESCRIPTION.md", "scripts/client_tour.py",
                     ".github/workflows/build.yml", "LICENSE", ".gitignore", "branding/a.png"):
            self.assertEqual([], self.pick(path), path)

    def test_a_mix_builds_when_any_is_code(self):
        self.assertEqual(BOTH, self.pick("docs/api.md", "common/src/main/java/A.java"))

    def test_unknown_paths_and_failed_diffs_build_everything(self):
        self.assertEqual(BOTH, self.pick("something/else.txt"))
        self.assertEqual(BOTH, self.pick("gradle.properties"))
        self.assertEqual(BOTH, pm.pick_for_files(None))

    def test_nothing_changed_builds_nothing(self):
        self.assertEqual([], pm.pick_for_files([]))


if __name__ == "__main__":
    unittest.main()
