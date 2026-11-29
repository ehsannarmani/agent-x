package io.github.ehsannarmani.agentx

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.LinkAnnotation
import io.github.ehsannarmani.agentx.core.designsystem.components.markdown.MarkdownBlock
import io.github.ehsannarmani.agentx.core.designsystem.components.markdown.buildInlineMarkdown
import io.github.ehsannarmani.agentx.core.designsystem.components.markdown.parseMarkdownBlocks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownParserTest {

    @Test
    fun parseMarkdownBlocks_handlesCodeBlock() {
        val markdown = """
            Here is some code:
            ```python
            def hello():
                print("world")
            ```
            Done.
        """.trimIndent()

        val blocks = parseMarkdownBlocks(markdown)
        assertEquals(3, blocks.size)
        assertTrue(blocks[0] is MarkdownBlock.Paragraph)
        assertTrue(blocks[1] is MarkdownBlock.CodeBlock)
        val codeBlock = blocks[1] as MarkdownBlock.CodeBlock
        assertEquals("python", codeBlock.language)
        assertEquals("def hello():\n    print(\"world\")", codeBlock.code)
        assertTrue(blocks[2] is MarkdownBlock.Paragraph)
    }

    @Test
    fun parseMarkdownBlocks_handlesHeadingsAndDivider() {
        val markdown = """
            # Title 1
            ## Title 2
            ---
            ### Title 3
        """.trimIndent()

        val blocks = parseMarkdownBlocks(markdown)
        assertEquals(4, blocks.size)
        assertEquals(MarkdownBlock.Heading(1, "Title 1"), blocks[0])
        assertEquals(MarkdownBlock.Heading(2, "Title 2"), blocks[1])
        assertEquals(MarkdownBlock.Divider, blocks[2])
        assertEquals(MarkdownBlock.Heading(3, "Title 3"), blocks[3])
    }

    @Test
    fun parseMarkdownBlocks_handlesListsAndBlockquotes() {
        val markdown = """
            > Important note here
            
            - Item A
            - Item B
            
            1. First
            2. Second
        """.trimIndent()

        val blocks = parseMarkdownBlocks(markdown)
        assertEquals(5, blocks.size)
        assertTrue(blocks[0] is MarkdownBlock.BlockQuote)
        assertEquals("Important note here", (blocks[0] as MarkdownBlock.BlockQuote).text)

        assertTrue(blocks[1] is MarkdownBlock.ListItem)
        assertEquals("Item A", (blocks[1] as MarkdownBlock.ListItem).text)

        assertTrue(blocks[2] is MarkdownBlock.ListItem)
        assertEquals("Item B", (blocks[2] as MarkdownBlock.ListItem).text)

        assertTrue(blocks[3] is MarkdownBlock.ListItem)
        assertEquals(1, (blocks[3] as MarkdownBlock.ListItem).index)
        assertEquals("First", (blocks[3] as MarkdownBlock.ListItem).text)

        assertTrue(blocks[4] is MarkdownBlock.ListItem)
        assertEquals(2, (blocks[4] as MarkdownBlock.ListItem).index)
        assertEquals("Second", (blocks[4] as MarkdownBlock.ListItem).text)
    }

    @Test
    fun buildInlineMarkdown_parsesLinksAndFormatting() {
        val text = "Visit [Google](https://google.com) or check https://example.com for **bold** and `code`."
        val annotated = buildInlineMarkdown(text, Color.White)
        
        // Ensure text is preserved and annotated
        assertTrue(annotated.text.contains("Visit Google or check https://example.com for bold and  code ."))
        val linkAnnotations = annotated.getLinkAnnotations(0, annotated.length)
        assertEquals(2, linkAnnotations.size)
        assertEquals("https://google.com", (linkAnnotations[0].item as LinkAnnotation.Url).url)
        assertEquals("https://example.com", (linkAnnotations[1].item as LinkAnnotation.Url).url)
    }
}
