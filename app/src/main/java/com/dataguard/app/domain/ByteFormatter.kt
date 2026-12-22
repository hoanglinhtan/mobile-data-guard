package com.dataguard.app.domain

import java.util.Locale

object ByteFormatter {
    private const val KB = 1024.0
    private const val MB = KB * 1024.0
    private const val GB = MB * 1024.0

    fun formatBytes(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L).toDouble()
        return when {
            safe >= GB -> String.format(Locale.US, "%.2f GB", safe / GB)
            safe >= MB -> String.format(Locale.US, "%.1f MB", safe / MB)
            safe >= KB -> String.format(Locale.US, "%.0f KB", safe / KB)
            else -> "${bytes.coerceAtLeast(0L)} B"
        }
    }

    fun formatMegabytes(mb: Long): String {
        val safe = mb.coerceAtLeast(0L)
        return if (safe >= 1024L) {
            val gb = safe / 1024.0
            if (safe % 1024L == 0L) {
                "${safe / 1024L} GB"
            } else {
                String.format(Locale.US, "%.2f GB", gb)
            }
        } else {
            "$safe MB"
        }
    }

    fun formatShortBytes(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L).toDouble()
        return when {
            safe >= GB -> String.format(Locale.US, "%.1fG", safe / GB)
            safe >= MB -> String.format(Locale.US, "%.0fM", safe / MB)
            safe >= KB -> String.format(Locale.US, "%.0fK", safe / KB)
            else -> "0"
        }
    }
}
