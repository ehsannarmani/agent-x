package io.github.ehsannarmani.agentx.core.designsystem.components.markdown

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.LayoutDirection
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.CodeBlock
import io.github.ehsannarmani.agentx.core.designsystem.components.surfaces.AppDivider
import io.github.ehsannarmani.agentx.core.designsystem.theme.AppTheme
import io.github.ehsannarmani.agentx.core.utils.BidiUtils

sealed interface MarkdownBlock {
    data class Paragraph(val text: String) : MarkdownBlock
    data class Heading(val level: Int, val text: String) : MarkdownBlock
    data class CodeBlock(val language: String?, val code: String) : MarkdownBlock
    data class BlockQuote(val text: String) : MarkdownBlock
    data class ListItem(val text: String, val index: Int? = null) : MarkdownBlock
    data object Divider : MarkdownBlock
}

@Composable
fun MarkdownContent(
    markdown: String,
    modifier: Modifier = Modifier,
    isSelectable: Boolean = true,
    fillMaxWidth: Boolean = true
) {
    val blocks = remember(markdown) { parseMarkdownBlocks(markdown) }
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current

    val primaryTextColor = AppTheme.colors.textPrimary
    val secondaryTextColor = AppTheme.colors.textSecondary
    val primaryColor = AppTheme.colors.primary
    val primaryLightColor = AppTheme.colors.primaryLight

    val content = @Composable {
        Column(
            modifier = if (fillMaxWidth) modifier.fillMaxWidth() else modifier,
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
        ) {
            for (block in blocks) {
                when (block) {
                    is MarkdownBlock.Heading -> {
                        val isRtl = remember(block.text) { BidiUtils.isRtl(block.text) }
                        CompositionLocalProvider(
                            LocalLayoutDirection provides (if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr)
                        ) {
                            val style = when (block.level) {
                                1 -> AppTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold, color = primaryColor)
                                2 -> AppTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, color = primaryTextColor)
                                else -> AppTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = primaryTextColor)
                            }
                            val annotated = remember(block.text, style.color, primaryLightColor) {
                                buildInlineMarkdown(block.text, style.color, primaryLightColor, primaryLightColor, uriHandler)
                            }
                            Text(
                                text = annotated,
                                style = style.copy(textDirection = if (isRtl) TextDirection.Rtl else TextDirection.ContentOrLtr),
                                modifier = Modifier
                                    .then(if (fillMaxWidth) Modifier.fillMaxWidth() else Modifier)
                                    .padding(top = 4.dp, bottom = 2.dp)
                            )
                        }
                    }

                    is MarkdownBlock.CodeBlock -> {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            CodeBlock(
                                code = block.code,
                                language = block.language?.ifBlank { null },
                                onCopy = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("Code", block.code))
                                }
                            )
                        }
                    }

                    is MarkdownBlock.BlockQuote -> {
                        val isRtl = remember(block.text) { BidiUtils.isRtl(block.text) }
                        CompositionLocalProvider(
                            LocalLayoutDirection provides (if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr)
                        ) {
                            Row(
                                modifier = Modifier
                                    .then(if (fillMaxWidth) Modifier.fillMaxWidth() else Modifier)
                                    .padding(vertical = 2.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(24.dp)
                                        .background(primaryColor, AppTheme.shapes.small)
                                )
                                Spacer(modifier = Modifier.width(AppTheme.spacing.sm))
                                val annotated = remember(block.text, secondaryTextColor, primaryLightColor) {
                                    buildInlineMarkdown(block.text, secondaryTextColor, primaryLightColor, primaryLightColor, uriHandler)
                                }
                                Text(
                                    text = annotated,
                                    style = AppTheme.typography.bodyMedium.copy(
                                        fontStyle = FontStyle.Italic,
                                        textDirection = if (isRtl) TextDirection.Rtl else TextDirection.ContentOrLtr
                                    ),
                                    color = secondaryTextColor,
                                    modifier = Modifier.weight(1f, fill = fillMaxWidth)
                                )
                            }
                        }
                    }

                    is MarkdownBlock.ListItem -> {
                        val isRtl = remember(block.text) { BidiUtils.isRtl(block.text) }
                        CompositionLocalProvider(
                            LocalLayoutDirection provides (if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr)
                        ) {
                            Row(
                                modifier = Modifier
                                    .then(if (fillMaxWidth) Modifier.fillMaxWidth() else Modifier)
                                    .padding(vertical = 1.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                val bulletText = if (block.index != null) "${block.index}. " else "• "
                                Text(
                                    text = bulletText,
                                    style = AppTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        textDirection = if (isRtl) TextDirection.Rtl else TextDirection.ContentOrLtr
                                    ),
                                    color = primaryLightColor,
                                    modifier = Modifier.padding(start = 4.dp, end = 4.dp)
                                )
                                val annotated = remember(block.text, primaryTextColor, primaryLightColor) {
                                    buildInlineMarkdown(block.text, primaryTextColor, primaryLightColor, primaryLightColor, uriHandler)
                                }
                                Text(
                                    text = annotated,
                                    style = AppTheme.typography.bodyMedium.copy(
                                        textDirection = if (isRtl) TextDirection.Rtl else TextDirection.ContentOrLtr
                                    ),
                                    color = primaryTextColor,
                                    modifier = Modifier.weight(1f, fill = fillMaxWidth)
                                )
                            }
                        }
                    }

                    is MarkdownBlock.Divider -> {
                        AppDivider(modifier = Modifier.padding(vertical = AppTheme.spacing.xs))
                    }

                    is MarkdownBlock.Paragraph -> {
                        val isRtl = remember(block.text) { BidiUtils.isRtl(block.text) }
                        CompositionLocalProvider(
                            LocalLayoutDirection provides (if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr)
                        ) {
                            val annotated = remember(block.text, primaryTextColor, primaryLightColor) {
                                buildInlineMarkdown(block.text, primaryTextColor, primaryLightColor, primaryLightColor, uriHandler)
                            }
                            Text(
                                text = annotated,
                                style = AppTheme.typography.bodyMedium.copy(
                                    textDirection = if (isRtl) TextDirection.Rtl else TextDirection.ContentOrLtr
                                ),
                                color = primaryTextColor,
                                modifier = if (fillMaxWidth) Modifier.fillMaxWidth() else Modifier
                            )
                        }
                    }
                }
            }
        }
    }

    if (isSelectable) {
        SelectionContainer {
            content()
        }
    } else {
        content()
    }
}

/**
 * Parses raw markdown text into structural blocks.
 */
fun parseMarkdownBlocks(text: String): List<MarkdownBlock> {
    if (text.isBlank()) return emptyList()

    val blocks = mutableListOf<MarkdownBlock>()
    val lines = text.lines()
    var i = 0

    while (i < lines.size) {
        val line = lines[i]
        val trimmed = line.trim()

        // 1. Fenced Code Block
        if (trimmed.startsWith("```")) {
            val language = trimmed.removePrefix("```").trim()
            val codeLines = mutableListOf<String>()
            i++
            while (i < lines.size && !lines[i].trim().startsWith("```")) {
                codeLines.add(lines[i])
                i++
            }
            if (i < lines.size && lines[i].trim().startsWith("```")) {
                i++ // Skip closing fence
            }
            blocks.add(MarkdownBlock.CodeBlock(language, codeLines.joinToString("\n")))
            continue
        }

        // 2. Horizontal Divider
        if (trimmed == "---" || trimmed == "***" || trimmed == "___") {
            blocks.add(MarkdownBlock.Divider)
            i++
            continue
        }

        // 3. Headings (#, ##, ###)
        if (trimmed.startsWith("#")) {
            val level = trimmed.takeWhile { it == '#' }.length
            val headingText = trimmed.drop(level).trim()
            blocks.add(MarkdownBlock.Heading(level, headingText))
            i++
            continue
        }

        // 4. Blockquotes (> ...)
        if (trimmed.startsWith(">")) {
            val quoteLines = mutableListOf<String>()
            while (i < lines.size && lines[i].trim().startsWith(">")) {
                quoteLines.add(lines[i].trim().removePrefix(">").trim())
                i++
            }
            blocks.add(MarkdownBlock.BlockQuote(quoteLines.joinToString(" ")))
            continue
        }

        // 5. Unordered List Items (- , * , + )
        if (trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("+ ")) {
            val itemText = trimmed.drop(2).trim()
            blocks.add(MarkdownBlock.ListItem(itemText))
            i++
            continue
        }

        // 6. Ordered List Items (1. , 2. )
        val orderedMatch = Regex("^(\\d+)\\.\\s+(.*)").find(trimmed)
        if (orderedMatch != null) {
            val num = orderedMatch.groupValues[1].toIntOrNull() ?: 1
            val itemText = orderedMatch.groupValues[2]
            blocks.add(MarkdownBlock.ListItem(itemText, num))
            i++
            continue
        }

        // 7. Empty line
        if (trimmed.isEmpty()) {
            i++
            continue
        }

        // 8. Normal paragraph lines (group contiguous non-empty lines)
        val paragraphLines = mutableListOf<String>()
        while (i < lines.size) {
            val curTrimmed = lines[i].trim()
            if (curTrimmed.isEmpty() ||
                curTrimmed.startsWith("```") ||
                curTrimmed.startsWith("#") ||
                curTrimmed.startsWith(">") ||
                curTrimmed.startsWith("- ") ||
                curTrimmed.startsWith("* ") ||
                curTrimmed.startsWith("+ ") ||
                curTrimmed == "---" ||
                Regex("^(\\d+)\\.\\s+").containsMatchIn(curTrimmed)
            ) {
                break
            }
            paragraphLines.add(lines[i])
            i++
        }
        if (paragraphLines.isNotEmpty()) {
            blocks.add(MarkdownBlock.Paragraph(paragraphLines.joinToString("\n")))
        }
    }

    return blocks
}

/**
 * Builds an AnnotatedString parsing inline elements:
 * - Bold: **text**
 * - Italic: *text*
 * - Inline code: `code`
 * - Strikethrough: ~~text~~
 * - Links: [label](url) and raw URLs
 */
fun buildInlineMarkdown(
    text: String,
    baseColor: Color,
    linkColor: Color = Color(0xFF60A5FA),
    codeColor: Color = Color(0xFF60A5FA),
    uriHandler: UriHandler? = null
): AnnotatedString {
    return buildAnnotatedString {
        var cursor = 0
        val length = text.length

        val linkListener = uriHandler?.let { handler ->
            { annotation: LinkAnnotation ->
                try {
                    val url = (annotation as? LinkAnnotation.Url)?.url
                    if (!url.isNullOrBlank()) {
                        handler.openUri(url)
                    }
                } catch (_: Throwable) {
                }
            }
        }

        // Regex pattern to match links, inline code, bold, italic, strikethrough, and bare URLs
        val tokenRegex = Regex(
            "\\[([^\\]]+)\\]\\((https?://[^\\s)]+|file://[^\\s)]+)\\)" + // [label](url)
                "|(https?://[^\\s<>\"'()]+)" +                              // bare url
                "|`([^`]+)`" +                                              // inline code
                "|\\*\\*([^*]+)\\*\\*" +                                    // bold **
                "|__([^_]+)__" +                                            // bold __
                "|\\*([^*]+)\\*" +                                          // italic *
                "|_([^_]+)_" +                                              // italic _
                "|~~([^~]+)~~"                                              // strikethrough
        )

        val matches = tokenRegex.findAll(text).toList()

        for (match in matches) {
            if (match.range.first > cursor) {
                append(text.substring(cursor, match.range.first))
            }

            val linkLabel = match.groups[1]?.value
            val linkUrl = match.groups[2]?.value
            val bareUrl = match.groups[3]?.value
            val inlineCode = match.groups[4]?.value
            val bold1 = match.groups[5]?.value
            val bold2 = match.groups[6]?.value
            val italic1 = match.groups[7]?.value
            val italic2 = match.groups[8]?.value
            val strikethrough = match.groups[9]?.value

            when {
                // Link: [label](url)
                linkLabel != null && linkUrl != null -> {
                    val linkAnnotation = LinkAnnotation.Url(
                        url = linkUrl,
                        styles = TextLinkStyles(
                            style = SpanStyle(
                                color = linkColor,
                                textDecoration = TextDecoration.Underline,
                                fontWeight = FontWeight.Medium
                            )
                        ),
                        linkInteractionListener = linkListener
                    )
                    pushLink(linkAnnotation)
                    append(linkLabel)
                    pop()
                }

                // Bare URL
                bareUrl != null -> {
                    val linkAnnotation = LinkAnnotation.Url(
                        url = bareUrl,
                        styles = TextLinkStyles(
                            style = SpanStyle(
                                color = linkColor,
                                textDecoration = TextDecoration.Underline
                            )
                        ),
                        linkInteractionListener = linkListener
                    )
                    pushLink(linkAnnotation)
                    append(bareUrl)
                    pop()
                }

                // Inline code: `code`
                inlineCode != null -> {
                    pushStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            background = codeColor.copy(alpha = 0.15f),
                            color = codeColor,
                            fontSize = 13.sp
                        )
                    )
                    append(" $inlineCode ")
                    pop()
                }

                // Bold: **text** or __text__
                bold1 != null || bold2 != null -> {
                    val boldText = bold1 ?: bold2 ?: ""
                    pushStyle(SpanStyle(fontWeight = FontWeight.Bold, color = baseColor))
                    append(boldText)
                    pop()
                }

                // Italic: *text* or _text_
                italic1 != null || italic2 != null -> {
                    val italicText = italic1 ?: italic2 ?: ""
                    pushStyle(SpanStyle(fontStyle = FontStyle.Italic, color = baseColor))
                    append(italicText)
                    pop()
                }

                // Strikethrough: ~~text~~
                strikethrough != null -> {
                    pushStyle(SpanStyle(textDecoration = TextDecoration.LineThrough, color = baseColor))
                    append(strikethrough)
                    pop()
                }
            }

            cursor = match.range.last + 1
        }

        if (cursor < length) {
            append(text.substring(cursor, length))
        }
    }
}
