package com.dataguard.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ByteFormatterTest {

    @Test
    fun formatsBytesAcrossUnits() {
        assertEquals("0 B", ByteFormatter.formatBytes(0L))
        assertEquals("512 B", ByteFormatter.formatBytes(512L))
        assertEquals("1 KB", ByteFormatter.formatBytes(1024L))
        assertEquals("1.5 MB", ByteFormatter.formatBytes((1.5 * 1024 * 1024).toLong()))
        assertEquals("2.00 GB", ByteFormatter.formatBytes(2L * 1024L * 1024L * 1024L))
    }

    @Test
    fun formatsMegabytesCleanly() {
        assertEquals("512 MB", ByteFormatter.formatMegabytes(512L))
        assertEquals("1 GB", ByteFormatter.formatMegabytes(1024L))
        assertEquals("1.50 GB", ByteFormatter.formatMegabytes(1536L))
    }

    @Test
    fun formatsShortChartLabels() {
        assertEquals("0", ByteFormatter.formatShortBytes(0L))
        assertEquals("500M", ByteFormatter.formatShortBytes(500L * 1024L * 1024L))
        assertEquals("1.5G", ByteFormatter.formatShortBytes((1.5 * 1024 * 1024 * 1024).toLong()))
    }
}
