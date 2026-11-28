import json
import os
from pathlib import Path
import subprocess
from tempfile import TemporaryDirectory
import unittest

from scripts import rewind


class ModesRuntimeTest(unittest.TestCase):
    def test_modes_against_original_beta_client(self):
        dev = rewind.DEV
        compile_deps = rewind.jars(["loader", *rewind.LOCK["classpath"]])
        with TemporaryDirectory(dir=rewind.WORK) as folder:
            instance = Path(folder)
            classes = instance / "classes"
            classes.mkdir()
            mods = instance / "mods"
            mods.mkdir()
            (instance / "assets").mkdir()
            named = rewind.WORK / "build/rewind-named.jar"
            beta = dev / "client-named.jar"
            java = rewind.java8()
            rewind.run(java / "javac", "-proc:none", "-cp",
                       rewind.classpath([beta, named, *compile_deps]), "-d", classes,
                       Path(__file__).with_name("ModesRuntimeTest.java"))
            entries = {str(path.relative_to(classes)): path.read_bytes() for path in classes.rglob("*.class")}
            entries["fabric.mod.json"] = json.dumps({
                "schemaVersion": 1, "id": "rewind_modes_runtime_test", "version": "1.0.0",
                "entrypoints": {"preLaunch": ["io.github.nirslandxd.rewind.tests.ModesRuntimeTest"]},
                "depends": {"minecraft_rewind_beta": "*"},
            }).encode()
            test_jar = instance / "test-named.jar"
            rewind.pack(test_jar, entries)
            rewind.remap(test_jar, mods / "runtime-test.jar", dev / "barn.tiny", "named", "intermediary",
                         beta, named, *compile_deps)
            (mods / rewind.DIST.name).write_bytes(rewind.DIST.read_bytes())
            runtime_deps = rewind.jars(["client", "intermediary", "loader", *rewind.LOCK["classpath"]])
            result = subprocess.run(
                [str(java / "java"), "-Xmx768m", "-Djava.awt.headless=true",
                 "-Duser.home=" + folder, "-Djava.io.tmpdir=" + folder,
                 "-Djava.library.path=" + str(dev / "natives"),
                 "-Dorg.lwjgl.librarypath=" + str(dev / "natives"),
                 "-cp", rewind.classpath(runtime_deps), "net.fabricmc.loader.impl.launch.knot.KnotClient",
                 "--username", "RewindTest", "--session", "-", "--gameDir", folder,
                 "--assetsDir", str(instance / "assets")],
                cwd=instance, env=dict(os.environ, LC_ALL="C"), timeout=50, capture_output=True,
                text=True, check=False,
            )
            self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
            self.assertIn("REWIND_MODES_RUNTIME_OK", result.stdout)
