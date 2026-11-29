package io.github.ehsannarmani.agentx.presentation.agent.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.ehsannarmani.agentx.R
import io.github.ehsannarmani.agentx.core.designsystem.components.markdown.MarkdownContent
import io.github.ehsannarmani.agentx.core.designsystem.icons.AppIcons
import io.github.ehsannarmani.agentx.core.designsystem.preview.ThemePreviews
import io.github.ehsannarmani.agentx.core.designsystem.theme.AppTheme
import io.github.ehsannarmani.agentx.presentation.agent.model.TimelineItem
import kotlinx.coroutines.delay

@Composable
fun UserMessageItem(
    message: TimelineItem.UserMessage,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isCopied by remember { mutableStateOf(false) }

    LaunchedEffect(isCopied) {
        if (isCopied) {
            delay(2000)
            isCopied = false
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.End
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 310.dp),
            shape = RoundedCornerShape(18.dp),
            color = AppTheme.colors.surfaceElevated
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                MarkdownContent(
                    markdown = message.content,
                    isSelectable = true,
                    fillMaxWidth = false
                )
            }
        }

        Row(
            modifier = Modifier
                .padding(top = 4.dp, end = 4.dp)
                .clip(AppTheme.shapes.extraSmall)
                .clickable {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.clip_user_prompt), message.content))
                    isCopied = true
                }
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedContent(
                targetState = isCopied,
                transitionSpec = {
                    (fadeIn(animationSpec = tween(150)) + scaleIn(initialScale = 0.85f, animationSpec = tween(150)))
                        .togetherWith(fadeOut(animationSpec = tween(100)) + scaleOut(targetScale = 0.85f, animationSpec = tween(100)))
                },
                label = "user_copy_anim"
            ) { copied ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (copied) AppIcons.Check else AppIcons.Copy,
                        contentDescription = stringResource(R.string.copy_text),
                        modifier = Modifier.size(12.dp),
                        tint = if (copied) AppTheme.colors.success else AppTheme.colors.textTertiary
                    )
                    if (copied) {
                        Text(
                            text = stringResource(R.string.copied),
                            style = AppTheme.typography.caption,
                            color = AppTheme.colors.success
                        )
                    }
                }
            }
        }
    }
}

@ThemePreviews
@Composable
fun UserMessageItemPreview() {
    AppTheme {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppTheme.colors.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            UserMessageItem(
                message = TimelineItem.UserMessage(
                    id = "msg_1",
                    content = "Can you help me build and test the Android application using Gradle?"
                )
            )
            UserMessageItem(
                message = TimelineItem.UserMessage(
                    id = "msg_2",
                    content = "Please run `git status` and check if there are uncommitted files."
                )
            )
            UserMessageItem(
                message = TimelineItem.UserMessage(
                    id = "msg_2",
                    content = "سلام این یک matn تستی است"
                )
            )
        }
    }
}
