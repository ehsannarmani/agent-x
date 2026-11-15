package io.github.ehsannarmani.agentx

import io.github.ehsannarmani.agentx.core.utils.TitleUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TitleUtilsTest {

    @Test
    fun cleanGeneratedTitle_cleansSimpleTitle() {
        assertEquals("Checking GitHub CLI", TitleUtils.cleanGeneratedTitle("Checking GitHub CLI"))
        assertEquals("بررسی نصب بودن ابزار", TitleUtils.cleanGeneratedTitle("بررسی نصب بودن ابزار"))
    }

    @Test
    fun cleanGeneratedTitle_removesQuotesAndMarkdown() {
        assertEquals("GitHub CLI Check", TitleUtils.cleanGeneratedTitle("\"GitHub CLI Check\""))
        assertEquals("GitHub CLI Check", TitleUtils.cleanGeneratedTitle("**GitHub CLI Check**"))
        assertEquals("GitHub CLI Check", TitleUtils.cleanGeneratedTitle("`GitHub CLI Check`"))
        assertEquals("پروژه جدید ری‌اکت", TitleUtils.cleanGeneratedTitle("«پروژه جدید ری‌اکت»"))
    }

    @Test
    fun cleanGeneratedTitle_removesPrefixes() {
        assertEquals("GitHub CLI Status", TitleUtils.cleanGeneratedTitle("Title: GitHub CLI Status"))
        assertEquals("GitHub CLI Status", TitleUtils.cleanGeneratedTitle("title: GitHub CLI Status"))
        assertEquals("GitHub CLI Status", TitleUtils.cleanGeneratedTitle("Topic: GitHub CLI Status"))
        assertEquals("بررسی پدینگ صفحات", TitleUtils.cleanGeneratedTitle("عنوان: بررسی پدینگ صفحات"))
        assertEquals("تنظیمات دیتابیس", TitleUtils.cleanGeneratedTitle("موضوع: تنظیمات دیتابیس"))
    }

    @Test
    fun cleanGeneratedTitle_stripsReasoningTags() {
        val r1Output = """
            <think>
            The user wants to check if gh cli is installed.
            A concise title would be GitHub CLI Check.
            </think>
            GitHub CLI Check
        """.trimIndent()
        assertEquals("GitHub CLI Check", TitleUtils.cleanGeneratedTitle(r1Output))
    }

    @Test
    fun cleanGeneratedTitle_rejectsUnclosedThinkTag() {
        val brokenR1 = "<think>\nThinking about conversation title..."
        assertNull(TitleUtils.cleanGeneratedTitle(brokenR1))
    }

    @Test
    fun cleanGeneratedTitle_rejectsGenericAndEmpty() {
        assertNull(TitleUtils.cleanGeneratedTitle(null))
        assertNull(TitleUtils.cleanGeneratedTitle(""))
        assertNull(TitleUtils.cleanGeneratedTitle("   "))
        assertNull(TitleUtils.cleanGeneratedTitle("New"))
        assertNull(TitleUtils.cleanGeneratedTitle("New!"))
        assertNull(TitleUtils.cleanGeneratedTitle("New Conversation"))
        assertNull(TitleUtils.cleanGeneratedTitle("Chat"))
        assertNull(TitleUtils.cleanGeneratedTitle("چت جدید"))
    }

    @Test
    fun cleanGeneratedTitle_takesFirstLineOnly() {
        val multiLine = """
            GitHub CLI Verification
            This conversation is about gh cli on the system.
        """.trimIndent()
        assertEquals("GitHub CLI Verification", TitleUtils.cleanGeneratedTitle(multiLine))
    }
}
