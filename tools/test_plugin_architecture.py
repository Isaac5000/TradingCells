"""Architecture regressions for the bundled static plugins."""
from pathlib import Path
import re
import unittest

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src/main/java/com/cosmocraft/trading_cells"
FEATURES = JAVA / "feature"
PREFIX = "com.cosmocraft.trading_cells."
REFERENCE = re.compile(r"com\.cosmocraft\.trading_cells\.feature\.([a-z][a-z0-9_]*)\.([\w.*]+)")
DESCRIPTOR = re.compile(r'new PluginDescriptor\("([a-z][a-z0-9_]*)", List\.of\(([^)]*)\), List\.of\(([^)]*)\)\)')
NON_CODE = re.compile( '"""' + r"[\s\S]*?" + '"""' + r"""|"(?:\\.|[^"\\])*"|'(?:\\.|[^'\\])*'|//[^\n]*|/\*[\s\S]*?\*/""")


def code(text):
    return NON_CODE.sub(lambda m: " " * len(m.group()), text)


def references(owner, source):
    return {(target, path) for target, path in REFERENCE.findall(code(source))
            if target != owner}


def public(path):
    return path.startswith(("domain.", "adapters.api.")) and not path.endswith(".*")


class PluginArchitecture(unittest.TestCase):
    def setUp(self):
        self.features = {p.name: p for p in FEATURES.iterdir()
                         if p.is_dir() and any(p.rglob("*.java"))}
        self.descriptors = {}
        self.classes = {}
        for owner, folder in self.features.items():
            matches = list((folder / "adapters/bootstrap").glob("*Plugin.java"))
            self.assertEqual(len(matches), 1, owner)
            descriptor = DESCRIPTOR.search(matches[0].read_text(encoding="utf-8"))
            self.assertIsNotNone(descriptor, owner)
            self.assertEqual(descriptor[1], owner)
            self.descriptors[owner] = (set(re.findall(r'"([^"]+)"', descriptor[2])),
                                       set(re.findall(r'"([^"]+)"', descriptor[3])))
            self.classes[owner] = matches[0].stem

    def test_every_feature_has_one_bundled_plugin_and_client_hooks_are_separate(self):
        common = (JAVA / "platform/neoforge/bootstrap/PluginCatalog.java").read_text(encoding="utf-8")
        actual = re.findall(r"new (\w+Plugin)\(\)", common)
        self.assertCountEqual(actual, self.classes.values())
        self.assertNotIn(".adapters.output.client.", common)
        client = (JAVA / "platform/neoforge/bootstrap/ClientPluginCatalog.java").read_text(encoding="utf-8")
        client_ids = re.findall(r'Map.entry\("([^"]+)"', client)
        self.assertCountEqual(client_ids, self.features)
        for owner, folder in self.features.items():
            plugin = folder / "adapters/bootstrap" / (self.classes[owner] + ".java")
            self.assertNotIn(".adapters.output.client.", code(plugin.read_text(encoding="utf-8")))

    def test_actual_lateral_references_are_public_and_exactly_declared(self):
        for owner, folder in self.features.items():
            edges = set()
            for p in folder.rglob("*.java"):
                for target, path in references(owner, p.read_text(encoding="utf-8")):
                    self.assertTrue(public(path), f"{p}: private dependency {target}.{path}")
                    edges.add(target)
            required, optional = self.descriptors[owner]
            self.assertEqual(edges, required | optional, owner)
            self.assertFalse(required & optional, owner)
            self.assertTrue(required <= self.features.keys(), owner)

    def test_declared_graph_is_acyclic(self):
        done, visiting = set(), set()
        def visit(owner):
            if owner in done:
                return
            self.assertNotIn(owner, visiting, f"Dependency cycle at {owner}")
            visiting.add(owner)
            required, optional = self.descriptors[owner]
            for target in required | (optional & self.features.keys()):
                visit(target)
            visiting.remove(owner)
            done.add(owner)
        for owner in self.features:
            visit(owner)

    def test_kernel_and_shared_infrastructure_are_independent(self):
        for p in (JAVA / "kernel").rglob("*.java"):
            source = code(p.read_text(encoding="utf-8"))
            self.assertNotRegex(source, r"net\.(minecraft|neoforged)\.|trading_cells\.(feature|platform)\.")
        for p in (JAVA / "shared").rglob("*.java"):
            self.assertFalse(REFERENCE.search(code(p.read_text(encoding="utf-8"))), str(p))
        for folder in ("machine", "experience", "fluid"):
            for p in (JAVA / "platform/neoforge" / folder).rglob("*.java"):
                self.assertFalse(REFERENCE.search(code(p.read_text(encoding="utf-8"))), str(p))

    def test_composition_is_local_and_energy_is_independent(self):
        self.assertFalse((JAVA / "platform/neoforge/bootstrap/FeatureComposition.java").exists())
        self.assertEqual(self.descriptors["energy"], (set(), set()))
        self.assertEqual(self.descriptors["combat"], ({"energy"}, set()))
        self.assertEqual(self.descriptors["mobfarm"], ({"captures", "combat"}, set()))
        for owner, folder in self.features.items():
            for p in folder.rglob("*.java"):
                source = code(p.read_text(encoding="utf-8"))
                if ".application.service." in source and "adapters" in p.parts:
                    self.assertEqual(p.name, owner.capitalize() + "Composition.java")
                    self.assertNotIn("FeatureComposition", source)

    def test_reference_scanner_catches_imports_static_imports_and_qualified_code(self):
        target = PREFIX + "feature.energy."
        text = ("import " + target + "domain.model.StormChargeRules;\n"
                "import static " + target + "adapters.api.StormChargeData.charge;\n"
                "var x = " + target + "adapters.minecraft.Voltaic;")
        self.assertIn(("energy", "domain.model.StormChargeRules"), references("combat", text))
        self.assertIn(("energy", "adapters.api.StormChargeData.charge"), references("combat", text))
        self.assertTrue(any(not public(path) for _, path in references("combat", text)))
        self.assertFalse(references("combat", '// ' + target + 'Private\n"' + target + 'Private"'))
        self.assertIn(("energy", "*"), references("combat", "import " + target + "*;"))
        self.assertFalse(public("*"))
        self.assertFalse(public("adapters.api.*"))
        self.assertFalse(public("domain.model.*"))
        self.assertFalse(public("adapters.bootstrap.EnergyPlugin"))



if __name__ == "__main__":
    unittest.main()
