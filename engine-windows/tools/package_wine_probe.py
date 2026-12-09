"""Build an APK asset from the Ubuntu packages already validated in the Wine lab."""
import argparse
import hashlib
import json
from pathlib import Path
import re
import subprocess
from zipfile import ZIP_DEFLATED, ZipFile

MAX_TOTAL_BYTES = 768 * 1024 * 1024
RUNTIME_PATHS = ("usr/lib/wine", "usr/lib/x86_64-linux-gnu", "usr/share/wine")
REQUIRED = ("usr/lib/wine/wine64", "usr/lib/wine/wineserver",
            "usr/lib/wine/wineserver64",
            "usr/lib/x86_64-linux-gnu/wine/x86_64-unix/ntdll.so",
            "usr/lib/x86_64-linux-gnu/wine/x86_64-windows/kernel32.dll",
            "usr/lib/x86_64-linux-gnu/wine/x86_64-windows/zlib1.dll",
            "usr/lib/x86_64-linux-gnu/liblzma.so.5",
            "usr/lib/x86_64-linux-gnu/libunwind.so.8")


def within(root, path):
    resolved = path.resolve(strict=True)
    if not resolved.is_relative_to(root) or not resolved.is_file():
        raise ValueError(f"Outside or non-file runtime entry: {path}")
    return resolved


def packages(root, debs, notices):
    result = []
    fetch = set()
    for deb in sorted(debs.glob("*.deb")):
        header = subprocess.check_output(["dpkg-deb", "-f", str(deb)], text=True)
        fields = dict(re.findall(r"^(Package|Version|Architecture|Source): (.+)$", header, re.MULTILINE))
        package, version = fields["Package"], fields["Version"]
        source = re.fullmatch(r"([A-Za-z0-9+.-]+)(?: \(([^\s)]+)\))?", fields.get("Source", package))
        if source is None:
            raise ValueError(f"Unexpected source field for {package}")
        binary_notice = within(root, root / "usr/share/doc" / package / "copyright")
        (notices / f"{package}.txt").write_bytes(binary_notice.read_bytes())
        source_name, source_version = source[1], source[2] or version
        fetch.add(f"{source_name}={source_version}")
        with deb.open("rb") as stream:
            digest = hashlib.file_digest(stream, "sha256").hexdigest()
        result.append(dict(package=package, version=version, architecture=fields["Architecture"],
                           source=source_name, source_version=source_version, deb_sha256=digest))
    if not result:
        raise ValueError("No package provenance")
    return result, sorted(fetch)


def bundle(root, asset):
    count = 0
    size = 0
    included = set()
    with ZipFile(asset, "x", compression=ZIP_DEFLATED, compresslevel=4) as archive:
        for base in RUNTIME_PATHS:
            for path in sorted((root / base).rglob("*")):
                if path.is_dir() or not path.exists():
                    continue
                name = path.relative_to(root).as_posix()
                if path.name.endswith(".a") or any(ord(c) < 32 or ord(c) == 127 or c == "\\" for c in name):
                    continue
                source = within(root, path)
                count += 1
                size += source.stat().st_size
                if size > MAX_TOTAL_BYTES or count > 25000:
                    raise ValueError("Wine asset exceeds Android sandbox allocation limits")
                archive.write(source, name)
                included.add(name)
    if not set(REQUIRED) <= included:
        raise ValueError(f"Required runtime entries missing: {set(REQUIRED) - included}")
    return count, size


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("root", type=Path)
    parser.add_argument("debs", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    root = args.root.resolve(strict=True)
    args.output.mkdir(parents=True, exist_ok=True)
    notices = args.output / "ubuntu-notices"
    notices.mkdir(exist_ok=True)
    package_list, sources = packages(root, args.debs, notices)
    (args.output / "wine-provenance.json").write_text(json.dumps(package_list, indent=2) + "\n", encoding="utf-8")
    (args.output / "source-packages.txt").write_text("\n".join(sources) + "\n", encoding="utf-8")
    count, size = bundle(root, args.output / "wine-runtime.zip")
    print(f"Wine APK asset: {count} regular entries, {size} unpacked bytes")


if __name__ == "__main__":
    main()
