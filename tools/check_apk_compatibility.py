#!/usr/bin/env python3
"""Check the native libraries shipped in APKs for 16 KB page compatibility."""

import argparse
import struct
from zipfile import ZIP_STORED, ZipFile


def check_elf(elf):
    if elf[:4] != b"\x7fELF" or elf[4] not in (1, 2) or elf[5] not in (1, 2):
        raise ValueError("unsupported ELF header")
    order = "<" if elf[5] == 1 else ">"
    if elf[4] == 2:
        offset = struct.unpack_from(order + "Q", elf, 32)[0]
        size, count = struct.unpack_from(order + "HH", elf, 54)
        alignment_offset, alignment_type = 48, "Q"
        address_offset, memory_offset, flags_offset = 16, 40, 4
    else:
        offset = struct.unpack_from(order + "I", elf, 28)[0]
        size, count = struct.unpack_from(order + "HH", elf, 42)
        alignment_offset, alignment_type = 28, "I"
        address_offset, memory_offset, flags_offset = 8, 20, 24
    loads, relro = [], []
    for i in range(count):
        header = offset + i * size
        kind = struct.unpack_from(order + "I", elf, header)[0]
        address = struct.unpack_from(order + alignment_type, elf, header + address_offset)[0]
        memory = struct.unpack_from(order + alignment_type, elf, header + memory_offset)[0]
        if kind == 1:
            alignment = struct.unpack_from(order + alignment_type, elf, header + alignment_offset)[0]
            flags = struct.unpack_from(order + "I", elf, header + flags_offset)[0]
            if alignment < 16384:
                raise ValueError(f"ELF LOAD alignment is {alignment}")
            loads.append((address, address + memory, flags))
        elif kind == 0x6474E552:
            relro.append((address, address + memory))
    if not loads:
        raise ValueError("ELF has no LOAD segments")
    for start, end in relro:
        protected_start = start // 16384 * 16384
        protected_end = (end + 16383) // 16384 * 16384
        for load_start, load_end, flags in loads:
            overlap_start = max(load_start, protected_start)
            overlap_end = min(load_end, protected_end)
            if flags & 2 and overlap_start < overlap_end:
                # Padding is safe when the containing LOAD has no writable data outside RELRO.
                if overlap_start < start or overlap_end > end:
                    raise ValueError("16 KB RELRO protection overlaps writable data")


def check_apk(path):
    errors = []
    with open(path, "rb") as raw, ZipFile(path) as apk:
        libraries = [entry for entry in apk.infolist() if entry.filename.endswith(".so")]
        for library in libraries:
            try:
                check_elf(apk.read(library))
            except (ValueError, struct.error) as error:
                errors.append(f"{library.filename}: {error}")
            if library.compress_type == ZIP_STORED:
                raw.seek(library.header_offset + 26)
                name_length, extra_length = struct.unpack("<HH", raw.read(4))
                data_offset = library.header_offset + 30 + name_length + extra_length
                if data_offset % 16384:
                    errors.append(f"{library.filename}: uncompressed ZIP entry is not aligned to 16 KB")
    if errors:
        raise ValueError(f"{path}:\n" + "\n".join(errors))
    print(f"{path}: checked {len(libraries)} native libraries; 16 KB alignment passed")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apks", nargs="+")
    for apk in parser.parse_args().apks:
        check_apk(apk)
