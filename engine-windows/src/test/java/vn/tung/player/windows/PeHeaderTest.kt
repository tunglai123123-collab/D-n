package vn.tung.player.windows

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PeHeaderTest {
    @Test
    fun recognizesX86AndX64WindowsExecutables() {
        assertEquals(WindowsArchitecture.X86, PeHeader.read(header(0x14C, 0x10B).inputStream()))
        assertEquals(WindowsArchitecture.X64, PeHeader.read(header(0x8664, 0x20B).inputStream()))
    }

    @Test
    fun rejectsTruncatedHeadersDllsAndInvalidOffsets() {
        assertNull(PeHeader.read(header(0x8664, 0x20B).copyOf(70).inputStream()))
        assertNull(PeHeader.read(header(0x8664, 0x20B, flags = 0x2002).inputStream()))
        val invalidOffset = header(0x8664, 0x20B).apply { this[63] = 0x7F }
        assertNull(PeHeader.read(invalidOffset.inputStream()))
    }

    private fun header(machine: Int, magic: Int, flags: Int = 2): ByteArray = ByteArray(90).apply {
        this[0] = 0x4D
        this[1] = 0x5A
        this[60] = 64
        this[64] = 0x50
        this[65] = 0x45
        putU16(68, machine)
        putU16(84, 2)
        putU16(86, flags)
        putU16(88, magic)
    }

    private fun ByteArray.putU16(index: Int, value: Int) {
        this[index] = value.toByte()
        this[index + 1] = (value ushr 8).toByte()
    }
}
