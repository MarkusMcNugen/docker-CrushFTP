"""Makes an installed CrushFTP 10 or 11 look older: rewrites the build
number in CrushFTP.jar's ServerStatus class (the String constant "_148")
to an older one of the same length, so the class stays valid and a start
sees a newer build at the vendor. Prints the build it wrote.

Usage: python3 age-build.py <CrushFTP.jar>
"""

import re
import sys
import zipfile
from pathlib import Path

STATUS = "crushftp/server/ServerStatus.class"


def older(number):
    """A smaller build number with as many digits: 148 -> 100, 16 -> 10, 1 -> 0."""
    candidate = "1" + "0" * (len(number) - 1)
    return candidate if int(candidate) < int(number) else "0" * len(number)


def main():
    jar = Path(sys.argv[1])
    with zipfile.ZipFile(jar) as z:
        entries = [(info, z.read(info)) for info in z.infolist()]
    status = next(data for info, data in entries if info.filename == STATUS)
    found = re.findall(rb"\x01\x00(.)_(\d+)", status, re.DOTALL)
    numbers = [digits for length, digits in found if length[0] == len(digits) + 1]
    if len(numbers) != 1:
        raise SystemExit(f"ServerStatus holds {len(numbers)} build numbers, not one")
    number = numbers[0].decode()
    new = older(number)
    length = bytes([len(number) + 1])
    aged = status.replace(b"\x01\x00" + length + b"_" + number.encode(),
                          b"\x01\x00" + length + b"_" + new.encode())
    staged = jar.with_name(jar.name + ".aged")
    with zipfile.ZipFile(staged, "w") as out:
        for info, data in entries:
            out.writestr(info, aged if info.filename == STATUS else data)
    staged.replace(jar)
    print("_" + new)


if __name__ == "__main__":
    main()
