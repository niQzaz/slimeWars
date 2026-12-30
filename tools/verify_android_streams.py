"""Reject Stream.toList method references in ANY dex file of minSdk 26 builds."""
from struct import unpack_from
import sys
from zipfile import ZipFile


def check(data):
    def u32(offset):
        return unpack_from("<I", data, offset)[0]

    def string(index):
        pos = u32(u32(60) + 4 * index)
        while data[pos] & 128:  # DEX strings start with a ULEB128 length
            pos += 1
        return data[pos + 1:data.index(b"\0", pos + 1)]

    if not data.startswith(b"dex\n"):
        raise ValueError("Expected standard DEX header")
    streams = {i for i in range(u32(64))
               if string(u32(u32(68) + i * 4)) == b"Ljava/util/stream/Stream;"}
    for i in range(u32(88)):
        owner, _, name = unpack_from("<HHI", data, u32(92) + 8 * i)
        if owner in streams and string(name) == b"toList":
            return False
    return True


with ZipFile(sys.argv[1]) as apk:
    dex = [name for name in apk.namelist() if name.endswith(".dex")]
    if not dex:
        sys.exit("No DEX files")
    errors = [name for name in dex if not check(apk.read(name))]
    if errors:
        sys.exit("Stream.toList requires API 34: " + ", ".join(errors))
    print("Stream.toList absent from", len(dex), "DEX files")
