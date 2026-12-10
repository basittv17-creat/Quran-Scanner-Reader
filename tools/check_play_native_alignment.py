#!/usr/bin/env python3
"""Check 64-bit ELF PT_LOAD alignment inside APK and AAB, without extracting files."""
import struct
import sys
import zipfile

def check(path):
    count = 0
    with zipfile.ZipFile(path) as z:
        for name in z.namelist():
            if not name.endswith(".so") or not any("/" + abi + "/" in "/" + name for abi in ("arm64-v8a", "x86_64")):
                continue
            data = z.read(name)
            assert data[:4] == b"\x7fELF" and data[4] == 2, name
            endian = {1: "<", 2: ">"}[data[5]]
            phoff = struct.unpack_from(endian + "Q", data, 32)[0]
            entsize, phnum = struct.unpack_from(endian + "HH", data, 54)
            loads = 0
            for i in range(phnum):
                kind, flags, off, addr, paddr, filesz, memsz, align = struct.unpack_from(endian + "IIQQQQQQ", data, phoff + i * entsize)
                if kind == 1:
                    loads += 1
                    assert align >= 16384 and (addr - off) % 16384 == 0, f"{name}: PT_LOAD alignment {align}"
            assert loads, name
            print(f"PASS {path}: {name}")
            count += 1
    assert count, f"No 64-bit native libraries found in {path}"

for path in sys.argv[1:]:
    check(path)
