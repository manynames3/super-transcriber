package com.supremeaiventures.supertranscriber

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioRulesTest {
    @Test
    fun acceptsSupportedExtensionsCaseInsensitively() {
        assertTrue(AudioRules.extensionFor("recording.MP3") == "mp3")
        assertTrue(AudioRules.extensionFor("voice.M4A") == "m4a")
        assertFalse(AudioRules.extensionFor("notes.wav") != null)
    }

    @Test
    fun validatesMp3Headers() {
        assertTrue(AudioRules.headerLooksValid("mp3", byteArrayOf(0x49, 0x44, 0x33, 0x04)))
        assertTrue(AudioRules.headerLooksValid("mp3", byteArrayOf(0xFF.toByte(), 0xFB.toByte(), 0x90.toByte())))
        assertFalse(AudioRules.headerLooksValid("mp3", byteArrayOf(0x00, 0x00, 0x00, 0x00)))
    }

    @Test
    fun validatesM4aFtypBox() {
        val header = byteArrayOf(0x00, 0x00, 0x00, 0x18, 0x66, 0x74, 0x79, 0x70, 0x4D, 0x34, 0x41, 0x20)
        assertTrue(AudioRules.headerLooksValid("m4a", header))
        assertFalse(AudioRules.headerLooksValid("m4a", byteArrayOf(0x00, 0x00, 0x00, 0x18, 0x00, 0x00, 0x00, 0x00)))
    }
}
