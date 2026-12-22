package dev.tsdroid.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerNewerVersionTest {

    @Test
    fun `higher patch version is newer`() {
        assertTrue(UpdateChecker.isNewerVersion("2.1.4", "2.1.5"))
    }

    @Test
    fun `same version is not newer`() {
        assertFalse(UpdateChecker.isNewerVersion("2.1.4", "2.1.4"))
    }

    @Test
    fun `older version is not newer`() {
        assertFalse(UpdateChecker.isNewerVersion("2.1.4", "2.1.3"))
    }

    @Test
    fun `numeric comparison is not lexicographic`() {
        assertTrue(UpdateChecker.isNewerVersion("2.1.9", "2.1.10"))
    }

    @Test
    fun `missing segments count as zero`() {
        assertTrue(UpdateChecker.isNewerVersion("2.1", "2.1.1"))
        assertFalse(UpdateChecker.isNewerVersion("2.1.1", "2.1"))
    }

    @Test
    fun `non numeric suffixes are ignored`() {
        assertTrue(UpdateChecker.isNewerVersion("2.1.4-beta", "2.1.5"))
        assertFalse(UpdateChecker.isNewerVersion("2.1.4", "2.1.4-rc1"))
    }

    @Test
    fun `stable release is newer than matching han test build`() {
        assertTrue(UpdateChecker.isNewerVersion("2.2.4-Han-test.14", "2.2.4-Han"))
        assertTrue(UpdateChecker.isNewerVersion("2.2.4-Han-test.14", "2.2.5-Han"))
        assertFalse(UpdateChecker.isNewerVersion("2.2.4-Han", "2.2.4-Han-test.15"))
    }

    @Test
    fun `higher han test number is newer`() {
        assertTrue(UpdateChecker.isNewerVersion("2.2.4-Han-test.9", "2.2.4-Han-test.10"))
        assertFalse(UpdateChecker.isNewerVersion("2.2.4-Han-test.14", "2.2.4-Han-test.14"))
    }
}
