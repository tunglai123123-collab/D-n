"""Describe the runtime sources and signed debug APK actually used by CI."""
import argparse
import hashlib
import json
from pathlib import Path
from urllib.parse import quote


def sha256(value):
    return [{"alg": "SHA-256", "content": value}]


def file_digest(path):
    with path.open("rb") as stream:
        return hashlib.file_digest(stream, "sha256").hexdigest()


def ubuntu_component(package):
    name = package["package"]
    version = package["version"]
    return {
        "type": "library",
        "name": name,
        "version": version,
        "purl": f"pkg:deb/ubuntu/{name}@{quote(version, safe='')}?arch={package['architecture']}",
        "properties": [
            {"name": "tung-player:ubuntu:source", "value": package["source"]},
            {"name": "tung-player:ubuntu:sourceVersion", "value": package["source_version"]},
            {"name": "tung-player:ubuntu:debSha256", "value": package["deb_sha256"]},
            {"name": "tung-player:apk:notice", "value": f"assets/ubuntu-notices/{name}.txt"},
        ],
    }


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("provenance", type=Path)
    parser.add_argument("box64", type=Path)
    parser.add_argument("box64_revision")
    parser.add_argument("apk", type=Path)
    parser.add_argument("apk_version")
    parser.add_argument("source_url")
    args = parser.parse_args()
    ubuntu = json.loads(args.provenance.read_text(encoding="utf-8"))
    box64 = {
        "type": "application",
        "name": "Box64",
        "version": args.box64_revision,
        "hashes": sha256(file_digest(args.box64)),
        "licenses": [{"license": {"id": "MIT"}}],
        "externalReferences": [{
            "type": "vcs", "url": f"https://github.com/ptitSeb/box64/tree/{args.box64_revision}",
        }],
    }
    bom = {
        "bomFormat": "CycloneDX",
        "specVersion": "1.6",
        "version": 1,
        "metadata": {"component": {
            "type": "application",
            "name": "Tung Player Wine Check",
            "version": args.apk_version,
            "hashes": sha256(file_digest(args.apk)),
            "externalReferences": [{"type": "build-meta", "url": args.source_url}],
            "description": "Android runtime inventory for the debug APK, excluding build/test tools and the OS.",
        }},
        "components": [box64, *(ubuntu_component(package) for package in ubuntu)],
    }
    print(json.dumps(bom, indent=2))


if __name__ == "__main__":
    main()
