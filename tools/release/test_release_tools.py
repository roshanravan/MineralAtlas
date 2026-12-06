import pathlib
import tempfile
import unittest
import zipfile

from prepare_release_package import APPROVED_PUBLIC_ASSETS, audit_apk, prepare_release_package
from telegram_publish import publish_to_telegram, validate_publishable_apk


def make_synthetic_apk(path: pathlib.Path, asset_entries: list[str]) -> pathlib.Path:
    with zipfile.ZipFile(path, "w", zipfile.ZIP_DEFLATED) as zf:
        zf.writestr("AndroidManifest.xml", b"synthetic")
        for entry in asset_entries:
            zf.writestr(entry, b"synthetic-content")
    return path


class ReleaseToolsTest(unittest.TestCase):
    def test_clean_community_beta_apk_passes_audit_and_dry_run(self):
        with tempfile.TemporaryDirectory() as tmp:
            t = pathlib.Path(tmp)
            clean_apk = make_synthetic_apk(
                t / "mineralatlas-0.7.2-build27-community-beta-debug.apk",
                sorted(APPROVED_PUBLIC_ASSETS),
            )
            out_dir = t / "release"
            manifest = prepare_release_package(
                out_dir=out_dir,
                version_name="0.7.2",
                version_code=27,
                private_apk=None,
                standard_apk=None,
                community_apk=clean_apk,
                android_home=None,
                highlights=["Universal Tool Finder"],
            )
            self.assertTrue(manifest["artifacts"]["community_beta_edition"]["redistribution_cleared"])
            self.assertTrue((out_dir / "SHA256SUMS.txt").is_file())
            self.assertTrue((out_dir / "telegram_announcement.md").is_file())

            dry = publish_to_telegram(
                apk_path=clean_apk,
                announcement_path=out_dir / "telegram_announcement.md",
                android_home=None,
                confirm_publish=False,
            )
            self.assertEqual(dry["mode"], "DRY_RUN")
            self.assertTrue(dry["redistribution_cleared"])
            self.assertFalse(dry["sent"])

    def test_private_apk_or_leaked_database_is_hard_blocked(self):
        with tempfile.TemporaryDirectory() as tmp:
            t = pathlib.Path(tmp)
            leaked = make_synthetic_apk(
                t / "mineralatlas-0.7.2-build27-community-beta-debug.apk",
                sorted(APPROVED_PUBLIC_ASSETS) + ["assets/laboratories/pearls.sqlite"],
            )
            audit = audit_apk(leaked)
            self.assertFalse(audit["redistribution_cleared"])
            self.assertEqual(audit["private_asset_count"], 1)
            with self.assertRaises(RuntimeError):
                validate_publishable_apk(leaked)

            named_private = make_synthetic_apk(
                t / "mineralatlas-0.7.2-build27-private-debug.apk",
                sorted(APPROVED_PUBLIC_ASSETS),
            )
            with self.assertRaises(RuntimeError):
                validate_publishable_apk(named_private)

    def test_eps_leak_is_hard_blocked(self):
        with tempfile.TemporaryDirectory() as tmp:
            t = pathlib.Path(tmp)
            leaked_eps = make_synthetic_apk(
                t / "mineralatlas-0.7.2-build27-debug.apk",
                sorted(APPROVED_PUBLIC_ASSETS) + ["assets/plate1.eps"],
            )
            with self.assertRaises(RuntimeError):
                validate_publishable_apk(leaked_eps)


if __name__ == "__main__":
    unittest.main()
