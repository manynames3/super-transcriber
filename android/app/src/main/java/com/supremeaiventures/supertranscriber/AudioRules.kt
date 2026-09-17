package com.supremeaiventures.supertranscriber

object AudioRules {
    const val maxFileSizeBytes = 200L * 1024L * 1024L

    fun extensionFor(fileName: String): String? {
        val normalized = fileName.trim().lowercase()
        return when {
            normalized.endsWith(".mp3") -> "mp3"
            normalized.endsWith(".m4a") -> "m4a"
            else -> null
        }
    }

    fun contentTypeFor(extension: String): String {
        return if (extension == "m4a") "audio/mp4" else "audio/mpeg"
    }

    fun headerLooksValid(extension: String, header: ByteArray): Boolean {
        if (extension == "mp3") {
            val hasId3 = header.size >= 3 &&
                header[0] == 0x49.toByte() &&
                header[1] == 0x44.toByte() &&
                header[2] == 0x33.toByte()
            val hasFrameSync = header.size >= 2 &&
                header[0] == 0xFF.toByte() &&
                (header[1].toInt() and 0xE0) == 0xE0
            return hasId3 || hasFrameSync
        }

        return header.size >= 8 &&
            header[4] == 0x66.toByte() &&
            header[5] == 0x74.toByte() &&
            header[6] == 0x79.toByte() &&
            header[7] == 0x70.toByte()
    }
}
