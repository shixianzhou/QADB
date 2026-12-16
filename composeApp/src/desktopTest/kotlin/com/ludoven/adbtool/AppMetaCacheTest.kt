package com.ludoven.adbtool

import com.ludoven.adbtool.viewmodel.parsePackageVersionsFromDump
import com.ludoven.adbtool.viewmodel.parseStatSizeOutput
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppMetaCacheTest {

    @Test
    fun parsesVersionNameForEachPackage() {
        val dump = """
            Packages:
              Package [com.example.alpha] (1a2b3c):
                userId=10123
                pkg=Package{9f8e7d com.example.alpha}
                versionName=1.2.3
              Package [com.example.beta] (4d5e6f):
                userId=10124
                versionName=2.0
        """.trimIndent()

        val versions = parsePackageVersionsFromDump(dump)

        assertEquals("1.2.3", versions["com.example.alpha"])
        assertEquals("2.0", versions["com.example.beta"])
        assertEquals(2, versions.size)
    }

    @Test
    fun skipsNullAndMissingVersionName() {
        val dump = """
              Package [com.example.nullver] (aa):
                versionName=null
              Package [com.example.nover] (bb):
                userId=10001
              Package [com.example.good] (cc):
                versionName=3.1.4
        """.trimIndent()

        val versions = parsePackageVersionsFromDump(dump)

        assertEquals(setOf("com.example.good"), versions.keys)
        assertEquals("3.1.4", versions["com.example.good"])
    }

    @Test
    fun returnsEmptyMapForBlankDump() {
        assertTrue(parsePackageVersionsFromDump("").isEmpty())
        assertTrue(parsePackageVersionsFromDump("Command failed: something").isEmpty())
    }

    @Test
    fun parsesStatOutputIntoPathSizePairs() {
        val output = """
            123456 /data/app/~~abc==/com.example.alpha-1/base.apk
            789 /data/app/~~def==/com.example.beta-2/base.apk
            stat: cannot stat '/data/app/missing/base.apk': No such file or directory
        """.trimIndent()

        val sizes = parseStatSizeOutput(output)

        assertEquals(123456L, sizes["/data/app/~~abc==/com.example.alpha-1/base.apk"])
        assertEquals(789L, sizes["/data/app/~~def==/com.example.beta-2/base.apk"])
        assertEquals(2, sizes.size)
    }

    @Test
    fun ignoresInvalidSizeLines() {
        val output = """
            notanumber /data/app/bad/base.apk
            0 /data/app/zero/base.apk
            512 relative/path.apk
        """.trimIndent()

        assertTrue(parseStatSizeOutput(output).isEmpty())
    }
}
