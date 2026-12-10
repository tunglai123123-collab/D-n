"""Inventory a pinned rootfs archive without unpacking files or running its content."""
import argparse
from collections import Counter
import hashlib
import json
from pathlib import Path, PurePosixPath
import posixpath
import re
import subprocess
import tarfile

MAX_UNCOMPRESSED = 1024 * 1024 * 1024
MAX_ENTRIES = 100_000
MAX_METADATA = 256 * 1024
TEXT_PROBES = {
    "etc/os-release",
    "usr/lib/os-release",
    "etc/debian_version",
    "var/lib/dpkg/status",
    "opt/wine/share/wine/wine.inf",
}


class BoundedStream:
    def __init__(self, stream):
        self.stream = stream
        self.read_bytes = 0

    def read(self, size):
        if size < 0 or size > MAX_UNCOMPRESSED - self.read_bytes:
            raise ValueError("rootfs exceeds the uncompressed audit cap")
        chunk = self.stream.read(size)
        self.read_bytes += len(chunk)
        return chunk


def checksums(archive, expected_size, expected_blob):
    if archive.stat().st_size != expected_size:
        raise ValueError("unexpected source archive size")
    blob = hashlib.sha1(f"blob {expected_size}\0".encode("ascii"))
    digest = hashlib.sha256()
    with archive.open("rb") as source:
        for block in iter(lambda: source.read(1024 * 1024), b""):
            blob.update(block)
            digest.update(block)
    if blob.hexdigest() != expected_blob:
        raise ValueError("rootfs does not match the pinned Git object")
    return digest.hexdigest()


def inventory(archive):
    counts = Counter()
    names = set()
    anomalies = {}
    notable = {}
    metadata = {}
    notices = []

    def note(category, path):
        counts[category] += 1
        examples = anomalies.setdefault(category, [])
        if len(examples) < 12:
            examples.append(path)

    with subprocess.Popen(
        ["zstd", "-dc", "-M256MB", "--", str(archive)],
        stdout=subprocess.PIPE,
    ) as decoder:
        stream = BoundedStream(decoder.stdout)
        try:
            with tarfile.open(fileobj=stream, mode="r|") as contents:
                for index, entry in enumerate(contents, 1):
                    if index > MAX_ENTRIES:
                        raise ValueError("too many rootfs archive entries")
                    raw = entry.name
                    name = posixpath.normpath(raw)
                    if raw.startswith("/") or ".." in PurePosixPath(raw).parts:
                        note("absolute_or_parent_member", raw)
                    if any(ord(c) < 32 or ord(c) == 127 for c in raw) or "\\" in raw:
                        note("unusual_member_name", raw)
                    if name in names:
                        note("duplicate_normalized_name", name)
                    names.add(name)
                    if entry.issym() or entry.islnk():
                        counts["symlinks" if entry.issym() else "hardlinks"] += 1
                        base = posixpath.dirname(name) if entry.issym() else ""
                        joined = posixpath.normpath(posixpath.join(base, entry.linkname))
                        if joined.startswith(("/", "../")) or joined == "..":
                            note("link_needing_guest_root_resolution", name + " -> " + entry.linkname)
                    elif entry.isdir():
                        counts["directories"] += 1
                    elif entry.isfile() and not entry.sparse:
                        counts["files"] += 1
                        if name.startswith("opt/wine/"):
                            counts["wine_files"] += 1
                        tail = PurePosixPath(name).name.lower()
                        if tail in {"copyright", "license", "license.txt", "copying", "copying.lib", "notice"}:
                            counts["notice_like_files"] += 1
                            if len(notices) < 30:
                                notices.append(name)
                        if name in TEXT_PROBES:
                            notable[name] = entry.size
                            if entry.size <= MAX_METADATA and name in {"etc/os-release", "usr/lib/os-release", "etc/debian_version"}:
                                with contents.extractfile(entry) as source:
                                    text = source.read().decode("utf-8", "replace")
                                    metadata[name] = [line[:200] for line in text.splitlines()[:12]]
                        if name in {"opt/wine/bin/wine", "opt/wine/bin/wine64", "opt/wine/bin/wineserver", "lib/ld-linux-aarch64.so.1",
                                    "usr/lib/aarch64-linux-gnu/ld-linux-aarch64.so.1"}:
                            notable[name] = entry.size
                    else:
                        note("special_member", name)
                    if entry.mode & 0o7000:
                        note("special_mode_bits", name)
            while stream.read(65536):
                pass
            if decoder.wait() != 0:
                raise ValueError("rootfs decoder did not complete successfully")
        finally:
            if decoder.poll() is None:
                decoder.kill()
    return {
        "uncompressed_bytes": stream.read_bytes,
        "counts": dict(counts),
        "notable_files": notable,
        "distribution_metadata": metadata,
        "notice_examples": notices,
        "archive_flags": anomalies,
    }


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("archive", type=Path)
    parser.add_argument("--compressed-bytes", type=int, required=True)
    parser.add_argument("--git-blob", required=True)
    args = parser.parse_args()
    if args.compressed_bytes <= 0 or not re.fullmatch(r"[0-9a-f]{40}", args.git_blob):
        parser.error("invalid pinned Git blob or archive size")
    sha256 = checksums(args.archive, args.compressed_bytes, args.git_blob)
    result = inventory(args.archive)
    result.update(sha256=sha256, git_blob=args.git_blob, compressed_bytes=args.compressed_bytes)
    print(json.dumps(result, indent=2, ensure_ascii=True))
