package vn.tung.player.windows

import java.io.InputStream

enum class WindowsArchitecture { X86, X64, ARM64, UNSUPPORTED }

internal object PeHeader {
    private const val MAX_HEADER_OFFSET = 64 * 1024

    fun read(input: InputStream): WindowsArchitecture? {
        val dos = input.readNBytesCompat(64) ?: return null
        if (dos[0] != 0x4D.toByte() || dos[1] != 0x5A.toByte()) return null
        val offset = (0 until 4).sumOf { index ->
            (dos[60 + index].toInt() and 0xFF) shl (index * 8)
        }
        if (offset !in dos.size..MAX_HEADER_OFFSET) return null
        if (input.readNBytesCompat(offset - dos.size) == null) return null
        val header = input.readNBytesCompat(24) ?: return null
        if (!header.copyOfRange(0, 4).contentEquals(byteArrayOf(0x50, 0x45, 0, 0))) return null
        val machine = header.u16(4)
        val optionalSize = header.u16(20)
        val flags = header.u16(22)
        // COFF executable-image flag must be set and the DLL flag must be clear.
        if (flags and 0x2002 != 0x0002 || optionalSize < 2) return null
        val optionalMagic = input.readNBytesCompat(2)?.u16(0) ?: return null
        return when {
            machine == 0x014C && optionalMagic == 0x10B -> WindowsArchitecture.X86
            machine == 0x8664 && optionalMagic == 0x20B -> WindowsArchitecture.X64
            machine == 0xAA64 && optionalMagic == 0x20B -> WindowsArchitecture.ARM64
            optionalMagic == 0x10B || optionalMagic == 0x20B -> WindowsArchitecture.UNSUPPORTED
            else -> null
        }
    }

    private fun ByteArray.u16(index: Int): Int =
        (this[index].toInt() and 0xFF) or ((this[index + 1].toInt() and 0xFF) shl 8)

    private fun InputStream.readNBytesCompat(length: Int): ByteArray? {
        val bytes = ByteArray(length)
        var cursor = 0
        while (cursor < length) {
            val count = read(bytes, cursor, length - cursor)
            if (count <= 0) return null
            cursor += count
        }
        return bytes
    }
}
