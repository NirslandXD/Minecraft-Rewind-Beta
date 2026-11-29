"""Stage RetroMCP's pinned inputs without consulting its live version manifest."""
import hashlib
import json
import os
from pathlib import Path
import shutil
import tempfile
from concurrent.futures import ThreadPoolExecutor
from urllib.error import URLError
from urllib.request import Request, urlopen

ROOT = Path(__file__).resolve().parents[1]
CONFIG = ROOT / "config"
SERVER_MIRROR = "https://files.betacraft.uk/server-archive/beta/b1.7.3.jar"


def digest(path, algorithm):
    with path.open("rb") as stream:
        return hashlib.file_digest(stream, algorithm).hexdigest() if hasattr(hashlib, "file_digest") else hashlib.new(algorithm, stream.read()).hexdigest()


def download(entry):
    urls, path, size, expected, algorithm = entry
    if path.is_file() and path.stat().st_size == size and digest(path, algorithm) == expected:
        return
    path.parent.mkdir(parents=True, exist_ok=True)
    for url in urls:
        print(f"Downloading {path.relative_to(ROOT)}", flush=True)
        temporary = None
        try:
            request = Request(url, headers={"User-Agent": "Minecraft-Rewind-Beta-Build/1"})
            with urlopen(request, timeout=30) as response, tempfile.NamedTemporaryFile(
                dir=path.parent, delete=False
            ) as stream:
                temporary = Path(stream.name)
                stream.write(response.read(size + 1))
            if temporary.stat().st_size != size or digest(temporary, algorithm) != expected:
                raise OSError(f"Unexpected size or checksum from {url}")
            os.replace(temporary, path)
            return
        except (OSError, URLError) as error:
            last_error = error
        finally:
            if temporary is not None:
                temporary.unlink(missing_ok=True)
    raise OSError(f"Unable to stage {path.relative_to(ROOT)}") from last_error


def main():
    lock = json.loads((CONFIG / "retromcp-lock.json").read_text(encoding="utf-8"))
    version_dir = CONFIG / lock["minecraftVersion"]
    for name, expected in lock["mappings"]["files"].items():
        target = ROOT / name
        source = version_dir / target.name
        if digest(source, "sha256") != expected:
            raise OSError(f"Pinned input checksum mismatch: {source}")
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(source, target)

    version = json.loads((version_dir / "version.json").read_text(encoding="utf-8"))
    inputs = []
    for side, name in (("client", "jars/minecraft.jar"), ("server", "jars/minecraft_server.jar")):
        entry = lock["vanillaJars"][name]
        urls = [version["downloads"][side]["url"]]
        if side == "server":
            urls.append(SERVER_MIRROR)
        inputs.append((urls, ROOT / name, entry["size"], entry["sha256"], "sha256"))

    for library in version["libraries"]:
        artifact = library["downloads"].get("artifact")
        if artifact is None:
            continue
        path = artifact["path"]
        url = artifact["url"]
        if path.startswith("org/ow2/asm/"):
            url = "https://repo.maven.apache.org/maven2/" + path
        inputs.append(([url], ROOT / "libraries" / path, artifact["size"], artifact["sha1"], "sha1"))

    with ThreadPoolExecutor(max_workers=8) as pool:
        for _ in pool.map(download, inputs):
            pass


if __name__ == "__main__":
    main()
