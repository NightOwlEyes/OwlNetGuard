package com.nightowleyes.owlnetguard

import com.nightowleyes.owlnetguard.data.PreferencesManager
import com.nightowleyes.owlnetguard.service.BubbleService
import com.nightowleyes.owlnetguard.ui.dialogs.cleanReleaseNotes
import com.nightowleyes.owlnetguard.ui.dialogs.compareVersions
import com.nightowleyes.owlnetguard.ui.utils.computeScaledIconSize
import com.nightowleyes.owlnetguard.utils.ForegroundAppDetector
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

    @Test
    fun bubbleSize_clampsAndScalesPixels() {
        assertEquals(PreferencesManager.BUBBLE_SIZE_MIN, PreferencesManager.clampBubbleSizePercent(50))
        assertEquals(100, PreferencesManager.clampBubbleSizePercent(100))
        assertEquals(PreferencesManager.BUBBLE_SIZE_MAX, PreferencesManager.clampBubbleSizePercent(200))

        assertEquals(132, BubbleService.computeBubbleSizePx(44, 100, 3f))
        assertEquals(198, BubbleService.computeBubbleSizePx(44, 150, 3f))
        assertEquals(92, BubbleService.computeBubbleSizePx(44, 70, 3f))
        assertEquals(1, BubbleService.computeBubbleSizePx(1, 70, 0.1f))
    }

    @Test
    fun qsTileSuggestionDismissed_resetsOnReinstall() {
        assertFalse(
            PreferencesManager.isQsTileSuggestionDismissedForInstall(
                dismissedInstallTime = -1L,
                currentInstallTime = 1000L,
                legacyDismissed = false
            )
        )
        assertTrue(
            PreferencesManager.isQsTileSuggestionDismissedForInstall(
                dismissedInstallTime = 1000L,
                currentInstallTime = 1000L,
                legacyDismissed = true
            )
        )
        assertFalse(
            PreferencesManager.isQsTileSuggestionDismissedForInstall(
                dismissedInstallTime = 1000L,
                currentInstallTime = 2000L,
                legacyDismissed = true
            )
        )
        assertFalse(
            PreferencesManager.isQsTileSuggestionDismissedForInstall(
                dismissedInstallTime = -1L,
                currentInstallTime = 2000L,
                legacyDismissed = true
            )
        )
        assertTrue(
            PreferencesManager.isQsTileSuggestionDismissedForInstall(
                dismissedInstallTime = -1L,
                currentInstallTime = 0L,
                legacyDismissed = true
            )
        )
    }

    @Test
    fun computeScaledIconSize_clampsLargeAndInvalidBounds() {
        assertEquals(96 to 96, computeScaledIconSize(512, 512, 96))
        assertEquals(96 to 48, computeScaledIconSize(400, 200, 96))
        assertEquals(64 to 64, computeScaledIconSize(64, 64, 96))
        assertEquals(80 to 80, computeScaledIconSize(0, -1, 80))
    }

    @Test
    fun computeIncrementalQueryStart_clampsToWindowAndHandlesClockSkew() {
        val now = 1_000_000L
        assertEquals(now - 180_000L, ForegroundAppDetector.computeIncrementalQueryStart(0L, now))
        assertEquals(now - 180_000L, ForegroundAppDetector.computeIncrementalQueryStart(now + 5_000L, now))
        assertEquals(now - 2_000L, ForegroundAppDetector.computeIncrementalQueryStart(now - 500L, now))
        assertEquals(now - 180_000L, ForegroundAppDetector.computeIncrementalQueryStart(now - 300_000L, now))
    }
}
