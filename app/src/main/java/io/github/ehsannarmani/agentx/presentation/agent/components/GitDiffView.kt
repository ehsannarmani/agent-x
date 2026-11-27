package io.github.ehsannarmani.agentx.presentation.agent.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.ehsannarmani.agentx.R
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.IconButton
import io.github.ehsannarmani.agentx.core.designsystem.icons.AppIcons
import io.github.ehsannarmani.agentx.core.designsystem.theme.AppTheme
import io.github.ehsannarmani.agentx.core.utils.DiffLineType
import io.github.ehsannarmani.agentx.core.utils.DiffUtils
import io.github.ehsannarmani.agentx.core.utils.ParsedDiffLine

@Composable
fun GitDiffView(
    diffContent: String,
    modifier: Modifier = Modifier,
    filename: String? = null,
    linesAdded: Int = 0,
    linesDeleted: Int = 0
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val parsedLines = remember(diffContent) {
        DiffUtils.parseDiffText(diffContent)
    }

    val verticalScrollState = rememberScrollState()
    val horizontalScrollState = rememberScrollState()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = AppTheme.shapes.small,
        color = AppTheme.colors.codeBackground,
        border = BorderStroke(AppTheme.dimensions.borderThin, AppTheme.colors.codeBorder)
    ) {
        Column {
            // Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppTheme.colors.surfaceVariant.copy(alpha = 0.5f))
                    .padding(horizontal = AppTheme.spacing.md, vertical = AppTheme.spacing.xs),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.FileCode,
                        contentDescription = null,
                        modifier = Modifier.size(AppTheme.dimensions.iconXs),
                        tint = AppTheme.colors.primaryLight
                    )
                    if (filename != null) {
                        Text(
                            text = filename,
                            style = AppTheme.typography.filePath,
                            color = AppTheme.colors.textPrimary
                        )
                    }

                    // Diff Stat Badge (+X -Y)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (linesAdded > 0 || (linesAdded == 0 && linesDeleted == 0)) {
                            Text(
                                text = "+$linesAdded",
                                style = AppTheme.typography.technicalMetadata.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                ),
                                color = AppTheme.colors.success
                            )
                        }
                        if (linesDeleted > 0) {
                            Text(
                                text = "-$linesDeleted",
                                style = AppTheme.typography.technicalMetadata.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                ),
                                color = AppTheme.colors.error
                            )
                        }
                    }
                }

                IconButton(
                    icon = AppIcons.Copy,
                    contentDescription = stringResource(R.string.copy_text),
                    onClick = {
                        clipboardManager.setText(AnnotatedString(diffContent))
                        Toast.makeText(context, context.getString(R.string.copied_to_clipboard), Toast.LENGTH_SHORT).show()
                    },
                    size = 28.dp,
                    iconSize = AppTheme.dimensions.iconXs
                )
            }

            // Diff Lines Container with Max 300dp height & two-way scrolling
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 300.dp)
                    .verticalScroll(verticalScrollState)
                    .horizontalScroll(horizontalScrollState)
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    parsedLines.forEach { line ->
                        DiffLineRow(line = line)
                    }
                }
            }
        }
    }
}

@Composable
private fun DiffLineRow(line: ParsedDiffLine) {
    val (bgColor, textColor, signColor, sign) = when (line.type) {
        DiffLineType.ADDED -> Quadruple(
            AppTheme.colors.success.copy(alpha = 0.16f),
            AppTheme.colors.textPrimary,
            AppTheme.colors.success,
            "+"
        )
        DiffLineType.DELETED -> Quadruple(
            AppTheme.colors.error.copy(alpha = 0.16f),
            AppTheme.colors.error,
            AppTheme.colors.error,
            "-"
        )
        DiffLineType.HEADER -> Quadruple(
            AppTheme.colors.primary.copy(alpha = 0.12f),
            AppTheme.colors.primary,
            AppTheme.colors.primary,
            ""
        )
        DiffLineType.UNCHANGED -> Quadruple(
            Color.Transparent,
            AppTheme.colors.textSecondary,
            AppTheme.colors.textTertiary,
            " "
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(bgColor)
            .padding(vertical = 1.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Line number column
        val lineNoText = when (line.type) {
            DiffLineType.ADDED -> line.newLineNumber?.toString() ?: ""
            DiffLineType.DELETED -> line.oldLineNumber?.toString() ?: ""
            DiffLineType.UNCHANGED -> (line.newLineNumber ?: line.oldLineNumber)?.toString() ?: ""
            DiffLineType.HEADER -> "..."
        }

        Text(
            text = lineNoText,
            style = AppTheme.typography.code.copy(fontSize = 11.sp),
            color = AppTheme.colors.textTertiary.copy(alpha = 0.6f),
            textAlign = TextAlign.End,
            modifier = Modifier
                .width(36.dp)
                .padding(end = 6.dp)
        )

        // Sign column (+, -, or space)
        Text(
            text = sign,
            style = AppTheme.typography.code.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            ),
            color = signColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(14.dp)
        )

        Spacer(modifier = Modifier.width(4.dp))

        // Content
        Text(
            text = line.text,
            style = AppTheme.typography.code,
            color = textColor
        )
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
