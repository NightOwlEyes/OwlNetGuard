package com.nightowleyes.owlnetguard

import com.nightowleyes.owlnetguard.ui.dialogs.cleanReleaseNotes
import com.nightowleyes.owlnetguard.ui.dialogs.compareVersions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun compareVersions_handlesSemVerProperly() {
        assertTrue(compareVersions("1.2", "1.1") > 0)
        assertTrue(compareVersions("1.10", "1.2") > 0)
        assertTrue(compareVersions("v2.0.0", "1.9.9") > 0)
        assertEquals(0, compareVersions("v1.3", "1.3"))
        assertEquals(0, compareVersions("1.3.0", "1.3"))
        assertTrue(compareVersions("1.0", "1.1") < 0)
    }

    @Test
    fun cleanReleaseNotes_stripsHtmlAndMarkdownBadges() {
        val raw = """
            <p align="center"><img src="https://example.com/logo.png" width="160" /></p>
            [![Scan](https://img.shields.io/badge/vt-clean)](https://virustotal.com/gui/file/123)
            **Cập nhật mới:** Thêm tính năng làm gián đoạn mạng
            Full Changelog: https://github.com/NightOwlEyes/OwlNetGuard/compare/v1.2...v1.3
        """.trimIndent()

        val cleaned = cleanReleaseNotes(raw)
        assertFalse(cleaned.contains("<p"))
        assertFalse(cleaned.contains("<img"))
        assertFalse(cleaned.contains("virustotal"))
        assertFalse(cleaned.contains("Full Changelog"))
        assertTrue(cleaned.contains("Cập nhật mới: Thêm tính năng làm gián đoạn mạng"))
    }
}
