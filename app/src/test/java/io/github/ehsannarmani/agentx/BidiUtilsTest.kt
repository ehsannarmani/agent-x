package io.github.ehsannarmani.agentx

import androidx.compose.ui.unit.LayoutDirection
import io.github.ehsannarmani.agentx.core.utils.BidiUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BidiUtilsTest {

    @Test
    fun testIsRtl_plainPersian() {
        assertTrue(BidiUtils.isRtl("سلام این یک متن تست است"))
    }

    @Test
    fun testIsRtl_persianWithMarkdownOrNumbers() {
        assertTrue(BidiUtils.isRtl("  1. سلام این یک متن تست است"))
        assertTrue(BidiUtils.isRtl("**سلام** دنیا"))
        assertTrue(BidiUtils.isRtl("> سلام دنیا"))
        assertTrue(BidiUtils.isRtl("# سلام دنیا"))
    }

    @Test
    fun testIsRtl_mixedPersianWithEnglishWords() {
        // User's specific scenario:
        assertTrue(BidiUtils.isRtl("سلام این یک matn تست هست"))
        assertEquals(LayoutDirection.Rtl, BidiUtils.getLayoutDirection("سلام این یک matn تست هست"))
    }

    @Test
    fun testIsRtl_persianStartingWithEnglishTechnicalWord() {
        assertTrue(BidiUtils.isRtl("APK ساخته شد و آماده نصب است"))
        assertTrue(BidiUtils.isRtl("Gradle بیلد را با موفقیت انجام داد"))
        assertEquals(LayoutDirection.Rtl, BidiUtils.getLayoutDirection("APK ساخته شد و آماده نصب است"))
    }

    @Test
    fun testIsRtl_englishWithPersianQuote() {
        assertFalse(BidiUtils.isRtl("The word 'سلام' means hello in Persian language."))
        assertEquals(LayoutDirection.Ltr, BidiUtils.getLayoutDirection("The word 'سلام' means hello in Persian language."))
    }

    @Test
    fun testIsRtl_plainEnglish() {
        assertFalse(BidiUtils.isRtl("Hello world"))
        assertFalse(BidiUtils.isRtl("1. Build the project"))
        assertFalse(BidiUtils.isRtl("```python\nprint('hello')\n```"))
        assertFalse(BidiUtils.isRtl(null))
        assertFalse(BidiUtils.isRtl(""))
        assertFalse(BidiUtils.isRtl("   "))
    }
}
