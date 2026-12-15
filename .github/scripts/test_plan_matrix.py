import unittest

import plan_matrix as pm


class PlanTest(unittest.TestCase):
    def pick(self, *files):
        return {layer for layer, _ in pm.pick_for_files(list(files))}

    every = {layer for layer, _ in pm.ALL}

    def test_shared_code_builds_everything(self):
        for path in ("common/src/main/java/A.java", "kitted-api/common/src/main/java/B.java"):
            self.assertEqual(self.every, self.pick(path), path)

    def test_26_code_builds_the_nine_26_layers(self):
        for path in ("version-26/src/main/java/C.java", "kitted-api/version-26/src/main/java/C.java"):
            got = self.pick(path)
            self.assertEqual(9, len(got), path)
            self.assertTrue(all("-26." in layer for layer in got), path)

    def test_one_minecraft_version(self):
        self.assertEqual({"neoforge-26.3", "forge-26.3", "fabric-26.3"}, self.pick("version-26.3/src/main/java/C.java"))
        self.assertEqual({"neoforge-1.21.1", "forge-1.21.1", "fabric-1.21.1"}, self.pick("version-1.21.1/src/main/java/C.java"))
        self.assertEqual({"forge-1.20.1", "fabric-1.20.1"}, self.pick("kitted-api/version-1.20.1/src/main/java/C.java"))

    def test_a_loader_family(self):
        self.assertEqual({"forge-26.1.2", "forge-26.2", "forge-26.3"}, self.pick("forge-26/src/main/java/A.java"))
        self.assertEqual({"fabric-26.1.2", "fabric-26.2", "fabric-26.3"}, self.pick("fabric-26/src/main/java/A.java"))

    def test_one_layer(self):
        self.assertEqual({"forge-1.20.1"}, self.pick("forge-1.20.1/build.gradle"))

    def test_docs_and_tools_build_nothing(self):
        for path in ("README.md", "PROJECT_STATUS.md", "docs/api.md", "curseforge/DESCRIPTION.md", "scripts/client_tour.py",
                     ".github/workflows/build.yml", "LICENSE", ".gitignore", "branding/a.png"):
            self.assertEqual(set(), self.pick(path), path)

    def test_unknown_paths_and_failed_diffs_build_everything(self):
        self.assertEqual(self.every, self.pick("something/else.txt"))
        self.assertEqual(self.every, {layer for layer, _ in pm.pick_for_files(None)})

    def test_nothing_changed_builds_nothing(self):
        self.assertEqual(set(), self.pick())


if __name__ == "__main__":
    unittest.main()
