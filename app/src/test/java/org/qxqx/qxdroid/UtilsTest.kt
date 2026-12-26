package org.qxqx.qxdroid

import org.junit.Assert.assertEquals
import org.junit.Test
import org.qxqx.qxdroid.si.SiMillis

class UtilsTest {
    @Test
    fun testSha1() {
        val input = "test"
        val expected = "a94a8fe5ccb19ba61c4c0873d391e987982fbbd3"
        assertEquals(expected, sha1(input))
    }
    @Test
    fun testSha12() {
        val input = "1404741806a94a8fe5ccb19ba61c4c0873d391e987982fbbd3"
        val expected = "519b5e8e489799d6243142ab53ad95e7e90ef160"
        assertEquals(expected, sha1(input))
    }

    @Test
    fun testTimeToString() {
        assertEquals("--:--:--", timeToString(null))
        assertEquals("00:00:00", timeToString(SiMillis(0)))
        assertEquals("11:36:54", timeToString(SiMillis((11 * 3600 + 36 * 60 + 54) * 1000)))
        assertEquals("00:01:55", timeToString(SiMillis(115_000)))
        assertEquals("00:01:55.250", timeToString(SiMillis(115_250)))
    }

    @Test
    fun testSiMillis() {
        assertEquals(null, SiMillis.fromSiSeconds(SiMillis.SI_NO_TIME))
        assertEquals(SiMillis(115_000), SiMillis.fromSiSeconds(115))
        assertEquals(SiMillis(10_000), SiMillis(5_000).since(SiMillis(SiMillis.MSEC_PER_DAY - 5_000)))
        assertEquals(SiMillis(1_500), SiMillis(3_000).since(SiMillis(1_500)))
    }
}
