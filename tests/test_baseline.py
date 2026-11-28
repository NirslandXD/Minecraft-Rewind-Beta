import json
from pathlib import Path
from tempfile import TemporaryDirectory
import unittest
from zipfile import ZipFile

from scripts import inspect_mrpack, rewind


class BaselineTests(unittest.TestCase):
    def test_distribution_is_original_java_8_mod(self):
        with ZipFile(rewind.DIST) as archive:
            names = archive.namelist()
            self.assertEqual(names, sorted(set(names)))
            self.assertIsNone(archive.testzip())
            self.assertTrue(all(member.date_time == (1980, 1, 1, 0, 0, 0)
                                for member in archive.infolist()))
            entries = {name: archive.read(name) for name in names}
        rewind.validate(entries)
        metadata = json.loads(entries["fabric.mod.json"])
        self.assertEqual(metadata["environment"], "client")
        self.assertEqual(metadata["depends"]["fabricloader"], "0.15.6-babric.2")
        self.assertEqual(metadata["depends"]["minecraft"], "1.0.0-beta.7.3")
        config = json.loads(entries["rewind.mixins.json"])
        self.assertTrue(config["required"])
        self.assertIn("TitleScreenMixin", config["client"])
        mixin = entries[rewind.NAMESPACE + "mixin/TitleScreenMixin.class"]
        self.assertIn(b"net/minecraft/class_197", mixin)
        self.assertNotIn(b"net/minecraft/client/gui/screen/TitleScreen", mixin)

    def test_validator_rejects_vanilla_and_unapproved_resources(self):
        with ZipFile(rewind.DIST) as archive:
            entries = {name: archive.read(name) for name in archive.namelist()}
        for name in ("net/minecraft/client/Minecraft.class", "terrain.png", "libs/client.jar"):
            with self.subTest(name=name), self.assertRaises(ValueError):
                rewind.validate({**entries, name: b"unexpected"})

    def test_inventory_layers_and_minecraft_version(self):
        index = {"formatVersion": 1, "game": "minecraft", "name": "Fixture",
                 "versionId": "1", "dependencies": {"minecraft": "1.20.1"},
                 "files": [{"path": "mods/sample.jar", "downloads": ["https://example.invalid"]}]}
        with TemporaryDirectory(dir=rewind.WORK) as directory:
            path = Path(directory) / "test.mrpack"
            with ZipFile(path, "w") as archive:
                archive.writestr("modrinth.index.json", json.dumps(index))
                archive.writestr("overrides/config/file.json", "{}")
                archive.writestr("client-overrides/textures/fake.png", b"unused")
                archive.writestr("server-overrides/config/server.txt", "fixture")
            report = inspect_mrpack.inspect(path)
            self.assertEqual(report["embedded_file_count"], 3)
            self.assertEqual(report["indexed_files"], ["mods/sample.jar"])
            self.assertEqual(report["override_groups"]["client-overrides/textures"], 1)
            self.assertEqual(report["dependencies"]["minecraft"], "1.20.1")
            self.assertEqual(list(Path(directory).iterdir()), [path])


if __name__ == "__main__":
    unittest.main()
