package com.tideng.schedule.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {

    @Test
    fun detectsNewerVersions() {
        assertTrue(isNewerVersion("1.1.0", "1.0.1"))
        assertTrue(isNewerVersion("v1.2", "1.1.9"))
        assertTrue(isNewerVersion("2.0", "1.9.9"))
    }

    @Test
    fun ignoresSameOrOlderVersions() {
        assertFalse(isNewerVersion("1.0.0", "1.0.0"))
        assertFalse(isNewerVersion("1.0.9", "1.1.0"))
        assertFalse(isNewerVersion("v1.1.0-beta", "1.1.0"))
    }

    @Test
    fun masksStudentId() {
        assertTrue(maskStudentId("2023000001") == "202****001")
        assertTrue(maskStudentId("12345678") == "12****78")
        assertTrue(maskStudentId("1234") == "1234")
    }
}
