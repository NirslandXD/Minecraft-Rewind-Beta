"""Build and smoke-test the client-side Rewind mod on Linux x86-64."""
import argparse
from concurrent.futures import ThreadPoolExecutor
import hashlib
import json
import os
from pathlib import Path
import platform
import re
import shutil
import subprocess
import sys
from urllib.request import urlopen
from zipfile import ZIP_STORED, ZipFile, ZipInfo

ROOT = Path(__file__).resolve().parents[1]
WORK = ROOT / ".work"
DOWNLOADS = WORK / "downloads"
DEV = WORK / "dev"
SOURCE = ROOT / "src/main"
DIST = ROOT / "dist/rewind-beta.jar"
NAMESPACE = "io/github/nirslandxd/rewind/"
RESOURCES = {"fabric.mod.json", "rewind.mixins.json"}
LOCK = json.loads((ROOT / "toolchain/dependencies.json").read_text())
JAVA = Path(os.environ["JAVA_HOME"]) / "bin/java" if "JAVA_HOME" in os.environ else "java"


def run(*args, **kwargs):
    subprocess.run([str(arg) for arg in args], check=True, **kwargs)


def fetch(name):
    spec = LOCK["artifacts"][name]
    filename = spec["url"].rsplit("/", 1)[1]
    target = DOWNLOADS / name / filename
    algorithm = "sha256" if "sha256" in spec else "sha1"

    def verified(path):
        if not path.is_file():
            return False
        with path.open("rb") as stream:
            return hashlib.file_digest(stream, algorithm).hexdigest() == spec[algorithm]

    if not verified(target):
        target.parent.mkdir(parents=True, exist_ok=True)
        partial = target.with_name(filename + ".partial")
        print(f"Downloading {name}", flush=True)
        for attempt in range(3):
            try:
                with urlopen(spec["url"], timeout=60) as response, partial.open("wb") as output:
                    shutil.copyfileobj(response, output)
                if not verified(partial):
                    raise ValueError(f"Checksum mismatch for {name}")
                partial.replace(target)
                break
            except (OSError, ValueError):
                partial.unlink(missing_ok=True)
                if attempt == 2:
                    raise
    return target


def jars(names):
    return [fetch(name) for name in names]


def java8():
    home = WORK / "jdk8"
    if not (home / ".ready").is_file():
        archive = fetch("jdk8")
        if home.exists():
            shutil.rmtree(home)
        home.mkdir()
        run("tar", "-xzf", archive, "-C", home, "--strip-components=1")
        (home / ".ready").touch()
    return home / "bin"


def classpath(paths):
    return os.pathsep.join(str(path) for path in paths)


def remap(source, target, mappings, from_ns, to_ns, *options):
    target.unlink(missing_ok=True)
    run(JAVA, "-jar", fetch("remapper"), source, target, mappings, from_ns, to_ns, *options)


def setup():
    if platform.system() != "Linux" or platform.machine() != "x86_64":
        raise RuntimeError("The cloud build requires Linux x86-64")
    DEV.mkdir(parents=True, exist_ok=True)
    inputs = ("client", "mojang_metadata", "intermediary", "barn", "remapper", "loader",
              "jdk8", *LOCK["classpath"], *LOCK["natives"])
    with ThreadPoolExecutor(max_workers=8) as pool:
        deps = dict(zip(inputs, pool.map(fetch, inputs)))
    metadata = json.loads(deps["mojang_metadata"].read_text())
    client = metadata["downloads"]["client"]
    if (metadata["id"] != LOCK["minecraft"] or any(
        client[key] != LOCK["artifacts"]["client"][key] for key in ("url", "sha1")
    )):
        raise ValueError("The original client pin does not match Mojang metadata")
    java8()
    for name in ("intermediary", "barn"):
        with ZipFile(deps[name]) as source:
            (DEV / f"{name}.tiny").write_bytes(source.read("mappings/mappings.tiny"))
    intermediate = DEV / "client-intermediary.jar"
    remap(deps["client"], intermediate, DEV / "intermediary.tiny", "client", "intermediary")
    remap(intermediate, DEV / "client-named.jar", DEV / "barn.tiny", "intermediary", "named")

    natives = DEV / "natives"
    natives.mkdir(exist_ok=True)
    for name in LOCK["natives"]:
        with ZipFile(deps[name]) as archive:
            for member in archive.namelist():
                if "/" not in member and member.endswith(".so"):
                    (natives / member).write_bytes(archive.read(member))
    print(f"Named client available at {DEV / 'client-named.jar'}")


def pack(output, entries):
    output.parent.mkdir(parents=True, exist_ok=True)
    with ZipFile(output, "w", compression=ZIP_STORED) as archive:
        for name, contents in sorted(entries.items()):
            info = ZipInfo(name, (1980, 1, 1, 0, 0, 0))
            info.create_system = 3
            info.external_attr = 0o100644 << 16
            archive.writestr(info, contents)


def validate(entries):
    files = set(entries)
    if not RESOURCES <= files or len(files) == len(RESOURCES):
        raise ValueError("The mod must contain metadata and compiled project classes")
    for name in files - RESOURCES:
        if not re.fullmatch(re.escape(NAMESPACE) + r"(?:[\w$]+/)*[\w$]+\.class", name, re.ASCII):
            raise ValueError(f"Unexpected artifact entry {name}")
        if entries[name][:8] != b"\xca\xfe\xba\xbe\x00\x00\x00\x34":
            raise ValueError(f"{name} is not a Java 8 class")


def build():
    DIST.unlink(missing_ok=True)
    named = DEV / "client-named.jar"
    if not named.is_file():
        raise RuntimeError("Run setup before build")
    output = WORK / "build"
    if output.exists():
        shutil.rmtree(output)
    classes = output / "classes"
    classes.mkdir(parents=True)
    sources = sorted((SOURCE / "java").rglob("*.java"))
    deps = jars(["loader", *LOCK["classpath"]])
    run(java8() / "javac", "-encoding", "UTF-8", "-proc:none", "-cp",
        classpath([named, *deps]), "-d", classes, *sources)
    compiled = {file.relative_to(classes).as_posix(): file.read_bytes()
                for file in classes.rglob("*.class")}
    compiled.update({name: (SOURCE / "resources" / name).read_bytes() for name in RESOURCES})
    validate(compiled)
    development = output / "rewind-named.jar"
    production = output / "rewind-intermediary.jar"
    pack(development, compiled)
    remap(development, production, DEV / "barn.tiny", "named", "intermediary",
          named, *deps, "--mixin")
    with ZipFile(production) as archive:
        entries = {name: archive.read(name) for name in archive.namelist() if not name.endswith("/")}
    validate(entries)
    pack(DIST, entries)
    print(f"Built {DIST} ({hashlib.sha256(DIST.read_bytes()).hexdigest()})")


def sources():
    named = DEV / "client-named.jar"
    if not named.is_file():
        raise RuntimeError("Run setup before sources")
    output = DEV / "sources"
    output.mkdir(exist_ok=True)
    run(JAVA, "-jar", fetch("vineflower"), "--silent", "--folder", named, output)


def smoke():
    if not os.environ.get("DISPLAY"):
        raise RuntimeError("Run smoke within an X11 display, for example with xvfb-run -a")
    env = dict(os.environ, LIBGL_ALWAYS_SOFTWARE="1", ALSOFT_DRIVERS="null", LC_ALL="C")
    run("xrandr", "-q", env=env)
    if not DIST.is_file() or not (DEV / "natives").is_dir():
        raise RuntimeError("Run setup and build before smoke")
    instance = WORK / "smoke"
    if instance.exists():
        shutil.rmtree(instance)
    (instance / "mods").mkdir(parents=True)
    (instance / "assets").mkdir()
    shutil.copy2(DIST, instance / "mods")
    deps = jars(["client", "intermediary", "loader", *LOCK["classpath"]])
    natives = DEV / "natives"
    command = [java8() / "java", "-Xmx768m", f"-Djava.io.tmpdir={instance}",
               f"-Duser.home={instance}", f"-Djava.library.path={natives}",
               f"-Dorg.lwjgl.librarypath={natives}", "-Drewind.smoke=true",
               "-cp", classpath(deps), "net.fabricmc.loader.impl.launch.knot.KnotClient",
               "--username", "RewindSmoke", "--session", "-", "--gameDir", str(instance),
               "--assetsDir", str(instance / "assets")]
    log = instance / "client.log"
    with log.open("wb") as stream:
        process = subprocess.Popen(command, cwd=instance, env=env, stdout=stream,
                                   stderr=subprocess.STDOUT)
        try:
            for _ in range(90):
                output = log.read_text(errors="replace")
                if re.search(r"^REWIND_TITLE_FRAME renderer=.*(?:llvmpipe|softpipe|swrast)",
                             output, re.IGNORECASE | re.MULTILINE):
                    print(output, end="")
                    return
                if re.search(r"\[ERROR\] \[FabricLoader/\]: (?:Uncaught exception|Minecraft has crashed)",
                             output):
                    break
                try:
                    process.wait(timeout=1)
                except subprocess.TimeoutExpired:
                    continue
                break
            print(log.read_text(errors="replace"), file=sys.stderr, end="")
            raise RuntimeError("Client did not complete a title-screen render with software OpenGL")
        finally:
            if process.poll() is None:
                process.terminate()
                try:
                    process.wait(timeout=5)
                except subprocess.TimeoutExpired:
                    process.kill()
                    process.wait()


def main():
    tasks = {task.__name__: task for task in (setup, build, sources, smoke)}
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("task", choices=tasks)
    tasks[parser.parse_args().task]()


if __name__ == "__main__":
    main()
