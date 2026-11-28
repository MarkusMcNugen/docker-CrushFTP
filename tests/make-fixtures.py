"""Writes copies of the vendor's CrushFTP 11 and CrushMFT 27 zips that each
differ from the original in one way, for the helper's refusal tests.

Usage: python3 make-fixtures.py <CrushFTP11.zip> <CrushMFT27.zip> <out folder>
"""

import sys
import warnings
import zipfile
from pathlib import Path

warnings.simplefilter("ignore", UserWarning)


def copy(source, target, change=None, extra=()):
    """Copies a zip entry by entry. change(name, data) returns the bytes to
    write; extra (name, data, method) entries are appended."""
    with zipfile.ZipFile(source) as zin, zipfile.ZipFile(target, "w") as zout:
        for info in zin.infolist():
            data = zin.read(info)
            if change is not None:
                data = change(info.filename, data)
            zout.writestr(info, data)
        for name, data, method in extra:
            zout.writestr(zipfile.ZipInfo(name), data, compress_type=method)


def first_listed_web_file(release):
    for line in release.decode().splitlines():
        parts = line.split("\t")
        if parts[0] == "file" and parts[4].startswith("WebInterface/") and int(parts[2]) > 0:
            return "CrushMFT27/" + parts[4]
    raise SystemExit("release.txt lists no WebInterface file")


def main():
    ftp11, mft27, out = Path(sys.argv[1]), Path(sys.argv[2]), Path(sys.argv[3])
    out.mkdir(parents=True, exist_ok=True)

    with zipfile.ZipFile(mft27) as z:
        release = z.read("CrushMFT27/release.txt")
    web = first_listed_web_file(release)

    def flip_first_byte(name, data):
        return bytes([data[0] ^ 1]) + data[1:] if name == web else data

    copy(mft27, out / "27-file-changed.zip", flip_first_byte)

    def change_a_digest(name, data):
        if name != "CrushMFT27/release.txt":
            return data
        cut = data.index(b"\nfile\t") + len(b"\nfile\t")
        digit = data[cut:cut + 1]
        return data[:cut] + (b"0" if digit != b"0" else b"1") + data[cut + 1:]

    copy(mft27, out / "27-release-changed.zip", change_a_digest)

    def unknown_root(name, data):
        if name != "CrushMFT27/release.txt":
            return data
        return data.replace(b"\nroot\tcrushftp-root-", b"\nroot\tsomeone-elses-root-")

    copy(mft27, out / "27-root-unknown.zip", unknown_root)

    copy(ftp11, out / "11-escape.zip", extra=[("CrushFTP11/../escape.txt", b"outside\n", zipfile.ZIP_DEFLATED)])
    copy(ftp11, out / "11-absolute.zip", extra=[("/etc/escape.txt", b"outside\n", zipfile.ZIP_DEFLATED)])
    copy(ftp11, out / "11-twice.zip",
         extra=[("CrushFTP11/install_readme_linux.txt", b"a second copy\n", zipfile.ZIP_DEFLATED)])

    whole = ftp11.read_bytes()
    (out / "11-truncated.zip").write_bytes(whole[: len(whole) // 2])

    marker = b"a stored entry whose bytes change after the zip is written. " * 8
    copy(ftp11, out / "11-bad-crc.zip", extra=[("CrushFTP11/zz-crc.txt", marker, zipfile.ZIP_STORED)])
    damaged = bytearray((out / "11-bad-crc.zip").read_bytes())
    at = damaged.find(marker)
    damaged[at] ^= 1
    (out / "11-bad-crc.zip").write_bytes(bytes(damaged))

    for name in sorted(path.name for path in out.iterdir()):
        print(name)


if __name__ == "__main__":
    main()
