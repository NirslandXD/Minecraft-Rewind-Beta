"""Inventory a Modrinth pack without extracting files or fetching dependencies."""
import argparse
from collections import Counter
import hashlib
import json
from pathlib import Path
from zipfile import ZipFile

OVERRIDES = {"overrides", "client-overrides", "server-overrides"}


def inspect(path):
    with path.open("rb") as stream:
        digest = hashlib.file_digest(stream, "sha256").hexdigest()
    with ZipFile(path) as archive:
        manifest = archive.getinfo("modrinth.index.json")
        if manifest.file_size > 4 * 1024 * 1024:
            raise ValueError("Modrinth index exceeds 4 MiB")
        index = json.loads(archive.read(manifest))
        if index["formatVersion"] != 1 or index["game"] != "minecraft":
            raise ValueError("Expected a Minecraft Modrinth format 1 pack")
        members = [entry.filename for entry in archive.infolist()
                   if not entry.is_dir() and entry.filename != manifest.filename]
        override_files = [name for name in members if name.split("/", 1)[0] in OVERRIDES]
        return {
            "sha256": digest,
            "name": index["name"],
            "version": index["versionId"],
            "dependencies": index["dependencies"],
            "indexed_files": sorted(entry["path"] for entry in index["files"]),
            "embedded_file_count": len(members),
            "override_groups": dict(Counter("/".join(name.split("/")[:2])
                                            for name in override_files)),
            "override_extensions": dict(Counter(Path(name).suffix.lower()
                                                for name in override_files)),
            "override_paths": sorted(override_files),
        }


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("pack", type=Path)
    print(json.dumps(inspect(parser.parse_args().pack), indent=2, sort_keys=True))
