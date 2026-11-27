package io.github.ehsannarmani.agentx

import io.github.ehsannarmani.agentx.core.utils.DiffLineType
import io.github.ehsannarmani.agentx.core.utils.DiffUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DiffUtilsTest {

    @Test
    fun `test new file diff creates all added lines`() {
        val newContent = "line1\nline2\nline3"
        val result = DiffUtils.computeDiff(oldContent = null, newContent = newContent)

        assertEquals(3, result.linesAdded)
        assertEquals(0, result.linesDeleted)
        assertTrue(result.isNewFile)
        assertTrue(result.diffText.startsWith("@@ -0,0 +1,3 @@"))
        assertEquals(4, result.parsedLines.size) // 1 header + 3 added lines
        assertEquals(DiffLineType.HEADER, result.parsedLines[0].type)
        assertEquals(DiffLineType.ADDED, result.parsedLines[1].type)
        assertEquals(DiffLineType.ADDED, result.parsedLines[2].type)
        assertEquals(DiffLineType.ADDED, result.parsedLines[3].type)
    }

    @Test
    fun `test unchanged file diff produces 0 changes`() {
        val content = "hello\nworld"
        val result = DiffUtils.computeDiff(oldContent = content, newContent = content)

        assertEquals(0, result.linesAdded)
        assertEquals(0, result.linesDeleted)
        assertTrue(result.diffText.isEmpty())
        assertTrue(result.parsedLines.isEmpty())
    }

    @Test
    fun `test modified file produces additions and deletions`() {
        val oldContent = "line1\nline2\nline3\nline4\nline5"
        val newContent = "line1\nline2_modified\nline3\nline4\nline5_extra"
        val result = DiffUtils.computeDiff(oldContent = oldContent, newContent = newContent)

        assertTrue(result.linesAdded >= 2)
        assertTrue(result.linesDeleted >= 1)
        assertTrue(result.diffText.contains("-line2"))
        assertTrue(result.diffText.contains("+line2_modified"))
    }

    @Test
    fun `test parseDiffText parses lines and headers correctly`() {
        val diffText = """
            @@ -1,3 +1,4 @@
             context1
            -oldLine
            +newLine
            +extraLine
             context2
        """.trimIndent()

        val parsed = DiffUtils.parseDiffText(diffText)
        assertEquals(6, parsed.size)
        assertEquals(DiffLineType.HEADER, parsed[0].type)
        assertEquals(DiffLineType.UNCHANGED, parsed[1].type)
        assertEquals("context1", parsed[1].text)
        assertEquals(DiffLineType.DELETED, parsed[2].type)
        assertEquals("oldLine", parsed[2].text)
        assertEquals(DiffLineType.ADDED, parsed[3].type)
        assertEquals("newLine", parsed[3].text)
        assertEquals(DiffLineType.ADDED, parsed[4].type)
        assertEquals("extraLine", parsed[4].text)
        assertEquals(DiffLineType.UNCHANGED, parsed[5].type)
        assertEquals("context2", parsed[5].text)
    }

    @Test
    fun `test extractStatsFromOutput and extractDiffFromOutput`() {
        val output = """
            Successfully written to '/root/project/index.js' (+14, -3 lines, 450 bytes).
            @@ -1,5 +1,16 @@
             const x = 1;
            -const y = 2;
            +const y = 3;
        """.trimIndent()

        val stats = DiffUtils.extractStatsFromOutput(output)
        assertEquals(14, stats.first)
        assertEquals(3, stats.second)

        val diff = DiffUtils.extractDiffFromOutput(output)
        assertNotNull(diff)
        assertTrue(diff!!.startsWith("@@ -1,5 +1,16 @@"))
    }
}
