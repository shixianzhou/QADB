package com.ludoven.adbtool

import com.ludoven.adbtool.viewmodel.apkPathsFromPmPath
import com.ludoven.adbtool.viewmodel.sanitizeApkFileName
import com.ludoven.adbtool.viewmodel.uniqueApkFileName
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppApkExportTest {

    @Test
    fun pmPathParsesSingleBaseApk() {
        val output = "package:/data/app/~~abc==/com.example.app-1/base.apk\n"

        assertEquals(
            listOf("/data/app/~~abc==/com.example.app-1/base.apk"),
            apkPathsFromPmPath(output)
        )
    }

    @Test
    fun pmPathKeepsEverySplitLine() {
        val output = """
            package:/data/app/~~abc==/com.example.app-1/base.apk
            package:/data/app/~~abc==/com.example.app-1/split_config.arm64_v8a.apk
            package:/data/app/~~abc==/com.example.app-1/split_config.zh.apk
        """.trimIndent()

        val paths = apkPathsFromPmPath(output)

        assertEquals(3, paths.size)
        assertTrue(paths.first().endsWith("/base.apk"))
        assertTrue(paths.last().endsWith("/split_config.zh.apk"))
    }

    @Test
    fun pmPathIgnoresNoiseAndEmptyInput() {
        assertEquals(emptyList(), apkPathsFromPmPath(""))
        assertEquals(
            emptyList(),
            apkPathsFromPmPath("error: closed\npackage:\n   \n")
        )
    }

    @Test
    fun sanitizeKeepsUnicodeButDropsWindowsReservedChars() {
        val cleaned = sanitizeApkFileName("""微信/8.0.47:*?"<>|""")

        assertTrue(cleaned.startsWith("微信"))
        assertFalse(cleaned.any { it in "\\/:*?\"<>|" })
        assertEquals(cleaned.trim(), cleaned)
    }

    @Test
    fun sanitizeFallsBackWhenEverythingIsStripped() {
        assertEquals("app", sanitizeApkFileName(""))
        assertEquals("app", sanitizeApkFileName("..."))
        assertEquals("app", sanitizeApkFileName("   "))
    }

    @Test
    fun sanitizeTruncatesVeryLongNames() {
        val cleaned = sanitizeApkFileName("a".repeat(400))

        assertTrue(cleaned.length <= 96)
    }

    @Test
    fun uniqueNameAvoidsCollisionsIgnoringCase() {
        val used = mutableSetOf("wechat.apk")

        assertEquals("WeChat (1).apk", uniqueApkFileName("WeChat", used))
        assertEquals("WeChat (2).apk", uniqueApkFileName("WeChat", used))
        assertEquals("wechat.apk", used.first())
    }
}
