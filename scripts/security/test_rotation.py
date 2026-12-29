"""RN-SEC106-003 / SC-006: only synthetic metadata, no services."""
import io
import json
import socket
import subprocess
import tempfile
import unittest
from contextlib import redirect_stdout
from pathlib import Path
from unittest.mock import patch

import check_rotation as check


class RotationTest(unittest.TestCase):
    def setUp(self):
        directory = tempfile.TemporaryDirectory()
        self.addCleanup(directory.cleanup)
        self.root = Path(directory.name)
        self.inventory = self.root / check.INVENTORY
        self.inventory.parent.mkdir(parents=True)
        self.items = {}
        for template, bindings in check.TEMPLATES.items():
            path = self.root / template
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text("".join(f"{key}=SYNTHETIC_MARKER\n" for key in bindings.values()))
            self.items.update(dict.fromkeys(bindings, "PENDING"))
        self.save()

    def save(self):
        self.inventory.write_text(json.dumps(self.items))

    def run_check(self, expected, *args):
        output = io.StringIO()
        with redirect_stdout(output):
            self.assertEqual(check.main(args, self.root), expected)
        self.assertNotIn("SYNTHETIC_MARKER", output.getvalue())
        report = json.loads(output.getvalue())
        self.assertIs(report["releases_findings"], False)
        return report

    def test_pending_is_not_evidence(self):
        report = self.run_check(3)
        self.assertEqual(report["pending"], len(self.items))
        self.assertEqual(report["status"], "PENDING")

    def test_all_referenced_does_not_release_findings(self):
        self.items = dict.fromkeys(self.items, "ROTATED:#123")
        self.items["redis.password"] = "REVOKED:#456"
        self.save()
        self.assertEqual(self.run_check(0)["pending"], 0)

    def test_configured_only_for_first_redis_setup(self):
        self.items["redis.password"] = "CONFIGURED:#143"
        self.save()
        self.assertEqual(self.run_check(3)["pending"], len(self.items) - 1)
        for key in self.items.keys() - {"redis.password"}:
            with self.subTest(key=key):
                self.items[key] = "CONFIGURED:#143"
                self.save()
                self.run_check(2)
                self.items[key] = "PENDING"

    def test_first_postgres_runtime_configuration_requires_issue_181(self):
        self.items["postgres.runtime"] = "CONFIGURED:#181"
        self.save()
        self.assertEqual(self.run_check(3)["pending"], len(self.items) - 1)
        self.items["postgres.runtime"] = "CONFIGURED:#143"
        self.save()
        self.run_check(2)
        self.items["postgres.runtime"] = "PENDING"
        self.items["postgres.backend"] = "CONFIGURED:#181"
        self.save()
        self.run_check(2)

    def test_partial_rotation(self):
        self.items["redis.password"] = "ROTATED:#123"
        self.save()
        self.assertEqual(self.run_check(3)["pending"], len(self.items) - 1)

    def test_missing_item(self):
        del self.items["redis.password"]
        self.save()
        self.run_check(2)

    def test_invalid_evidence_and_types(self):
        for value in (None, True, [], {}, "CONFIGURED", "CONFIGURED:#0", "CONFIGURED:#01", "ROTATED", "REVOKED:#0", "ROTATED:#1\n",
                      "ROTATED:#12 SYNTHETIC_MARKER", "REVOKED:#１２"):
            with self.subTest(value=value):
                self.items["redis.password"] = value
                self.save()
                self.run_check(2)

    def test_unknown_input_is_not_echoed(self):
        self.items["SYNTHETIC_MARKER"] = "PENDING"
        self.save()
        self.run_check(2)

    def test_duplicate_json_key(self):
        self.inventory.write_text('{"redis.password":"PENDING",' + json.dumps(self.items)[1:])
        self.run_check(2)

    def test_missing_or_malformed_inventory(self):
        self.inventory.unlink()
        self.run_check(2)
        for content in (b'[]', b'{', b'\xff', b'{}'):
            self.inventory.write_bytes(content)
            self.run_check(2)

    def test_missing_template(self):
        (self.root / check.CMS).unlink()
        self.run_check(2)

    def test_missing_alias(self):
        template = self.root / check.COMPOSE
        template.write_text(template.read_text().replace("REDIS_PASSWORD=", "OTHER="))
        self.run_check(2)

    def test_duplicate_declaration(self):
        template = self.root / check.CMS
        template.write_text(template.read_text() + " JWT_SECRET =SYNTHETIC_MARKER\n")
        self.run_check(2)

    def test_new_secret_declaration_needs_review(self):
        template = self.root / check.CMS
        template.write_text(template.read_text() + "NEW_SECRET=SYNTHETIC_MARKER\n")
        self.run_check(2)

    def test_symlink_in_root_prefix_preserves_valid_templates(self):
        with tempfile.TemporaryDirectory() as directory:
            alias = Path(directory) / "alias"
            alias.symlink_to(self.root.parent, target_is_directory=True)
            self.root = alias / self.root.name
            self.assertEqual(self.run_check(3)["status"], "PENDING")
            self.items = dict.fromkeys(self.items, "ROTATED:#123")
            self.save()
            self.assertEqual(self.run_check(0)["status"], "REFERENCED")

    def test_symlink_below_root_is_rejected(self):
        parent = self.inventory.parent
        target = parent.rename(parent.with_name("relocated"))
        parent.symlink_to(target, target_is_directory=True)
        self.assertEqual(self.run_check(2)["status"], "INVALID")

    def test_symlink_to_private_file_is_rejected(self):
        template = self.root / check.CMS
        private = template.with_name(".env")
        template.rename(private)
        template.symlink_to(private)
        self.run_check(2)

    def test_legacy_arguments_rejected_before_read(self):
        with patch.object(check, "read_public", side_effect=AssertionError):
            self.run_check(2, "--execute", "SYNTHETIC_MARKER")

    def test_offline_deterministic_and_read_only(self):
        paths = set(check.TEMPLATES) | {check.INVENTORY}
        before = {p: (self.root / p).read_bytes() for p in paths}
        with patch.object(socket, "socket", side_effect=AssertionError), \
             patch.object(subprocess, "Popen", side_effect=AssertionError), \
             patch.object(check, "read_public", wraps=check.read_public) as reads:
            self.assertEqual(self.run_check(3), self.run_check(3))
        self.assertEqual({call.args[1] for call in reads.call_args_list}, paths)
        self.assertEqual(before, {p: (self.root / p).read_bytes() for p in paths})
