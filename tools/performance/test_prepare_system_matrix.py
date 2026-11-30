"""Regression probes for logistics fixture admission; no Minecraft server is started."""
import json
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from prepare_system_matrix import SYSTEMS, logistics_commands, read_int, verify_workload
from template_contract import validate_logistics_evidence


class LogisticsFixtureTests(unittest.TestCase):
    def test_workload_dimensions_and_physical_upgrade(self):
        for scenario, count in SYSTEMS.items():
            commands, _ = logistics_commands((64, -60, 64), scenario)
            fill = next(command for command in commands if command.startswith("fill "))
            x, y, z, xx, yy, zz = map(int, fill.split()[1:7])
            self.assertEqual(count, (xx - x + 1) * (yy - y + 1) * (zz - z + 1))
            self.assertTrue(any('Upgradenorth0:{id:"trading_cells:diamond_pipe_upgrade",count:1}' in command
                                for command in commands))
            self.assertTrue(any("FillExperienceStorage:1b" in command for command in commands))
            self.assertTrue(any('Mode:"' + ("extract" if scenario.endswith("-active") else "none") + '"' in command
                                for command in commands))

    def test_integer_response(self):
        with patch("prepare_system_matrix.rcon_command", return_value="Block at 1, 2, 3 has the following block data: 42"):
            self.assertEqual(read_int(1, "1 2 3", "StoredExperience"), 42)
        with patch("prepare_system_matrix.rcon_command", return_value="No elements found"):
            with self.assertRaises(RuntimeError):
                read_int(1, "1 2 3", "StoredExperience")

    def verify(self, scenario, source, sink, *, missing_upgrade=False):
        commands = []
        def rcon(port, command):
            commands.append(command)
            if "Upgradenorth0.id" in command:
                return "No elements found" if missing_upgrade else 'Block has the following block data: "trading_cells:diamond_pipe_upgrade"'
            if command == "tick freeze":
                return "The game is frozen"
            if command == "tick unfreeze":
                return "The game is unfrozen"
            if "data get block 64 -60 63" in command:
                return f"Block has the following block data: {source}"
            return f"Block has the following block data: {sink}"
        with tempfile.TemporaryDirectory() as directory:
            template = Path(directory)
            with patch("prepare_system_matrix.rcon_command", side_effect=rcon), patch("prepare_system_matrix.time.sleep"):
                try:
                    verify_workload(123, (64, -60, 64), scenario, template)
                except RuntimeError:
                    self.assertFalse((template / "workload-verification.json").exists())
                    if "tick freeze" in commands:
                        self.assertEqual(commands[-1], "tick unfreeze")
                    raise
            self.assertEqual(commands[-1], "tick unfreeze")
            return json.loads((template / "workload-verification.json").read_text(encoding="utf-8"))

    def test_active_conservation(self):
        evidence = self.verify("logistics-1024-active", 2147483547, 100)
        self.assertTrue(evidence["verified_activity"])
        self.assertEqual(evidence["total_xp"], 2147483647)

    def test_idle_conservation(self):
        evidence = self.verify("logistics-1024-idle", 2147483647, 0)
        self.assertFalse(evidence["verified_activity"])

    def test_reject_lost_resources(self):
        with self.assertRaisesRegex(RuntimeError, "conservation"):
            self.verify("logistics-1024-active", 2147483546, 100)

    def test_reject_incorrect_idle_activity(self):
        with self.assertRaisesRegex(RuntimeError, "Incorrect"):
            self.verify("logistics-1024-idle", 2147483547, 100)

    def test_admission_requires_verified_workload(self):
        with tempfile.TemporaryDirectory() as directory:
            template = Path(directory)
            definition = {"pipes": 1024, "state": "active"}
            scenario = "logistics-1024-active"
            with self.assertRaisesRegex(ValueError, "no verified workload"):
                validate_logistics_evidence(template, scenario, definition)
            evidence = self.verify(scenario, 2147483547, 100)
            evidence["verified_pipe_count"] = 1024
            path = template / "workload-verification.json"
            path.write_text(json.dumps(evidence), encoding="utf-8")
            validate_logistics_evidence(template, scenario, definition)
            evidence["verified_pipe_count"] = 4096
            path.write_text(json.dumps(evidence), encoding="utf-8")
            with self.assertRaisesRegex(ValueError, "does not match"):
                validate_logistics_evidence(template, scenario, definition)

    def test_reject_missing_upgrade(self):
        with self.assertRaisesRegex(RuntimeError, "upgrade missing"):
            self.verify("logistics-1024-idle", 2147483647, 0, missing_upgrade=True)


if __name__ == "__main__":
    unittest.main()
