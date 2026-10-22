import struct
import unittest

from check_apk_compatibility import check_elf


def elf64(headers):
    data = bytearray(64)
    data[:6] = b"\x7fELF\x02\x01"
    struct.pack_into("<Q", data, 32, 64)
    struct.pack_into("<HH", data, 54, 56, len(headers))
    for kind, flags, address, memory, alignment in headers:
        data.extend(struct.pack("<IIQQQQQQ", kind, flags, 0, address, address, memory, memory, alignment))
    return data


class ElfCompatibilityTest(unittest.TestCase):
    def test_unaligned_load_is_rejected(self):
        with self.assertRaises(ValueError):
            check_elf(elf64([(1, 5, 0, 4096, 4096)]))

    def test_relro_in_its_own_load_allows_unused_page_padding(self):
        check_elf(elf64([(1, 6, 0x4680, 0x1D8, 16384), (0x6474E552, 4, 0x4680, 0x980, 1)]))

    def test_relro_cannot_protect_subsequent_writable_data(self):
        with self.assertRaises(ValueError):
            check_elf(elf64([(1, 6, 0x4680, 0x3000, 16384), (0x6474E552, 4, 0x4680, 0x980, 1)]))

    def test_next_writable_load_on_separate_page_is_allowed(self):
        check_elf(elf64([
            (1, 6, 0x4680, 0x1D8, 16384), (0x6474E552, 4, 0x4680, 0x980, 1),
            (1, 6, 0x8000, 0x100, 16384),
        ]))


if __name__ == "__main__":
    unittest.main()
