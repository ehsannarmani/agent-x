package io.github.ehsannarmani.agentx.presentation.agent.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.ehsannarmani.agentx.R
import io.github.ehsannarmani.agentx.core.agent.context.ContextUsageSnapshot
import io.github.ehsannarmani.agentx.core.agent.engine.AgentState
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.IconButton
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.IndicatorState
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.StatusIndicator
import io.github.ehsannarmani.agentx.core.designsystem.components.markdown.MarkdownContent
import io.github.ehsannarmani.agentx.core.designsystem.components.navigation.AppDropdownMenu
import io.github.ehsannarmani.agentx.core.designsystem.components.navigation.AppDropdownMenuItem
import io.github.ehsannarmani.agentx.core.designsystem.components.navigation.AppToolbar
import io.github.ehsannarmani.agentx.core.designsystem.components.status.StatusBadge
import io.github.ehsannarmani.agentx.core.designsystem.components.status.StatusType
import io.github.ehsannarmani.agentx.core.designsystem.icons.AppIcons
import io.github.ehsannarmani.agentx.core.designsystem.preview.ThemePreviews
import io.github.ehsannarmani.agentx.core.designsystem.theme.AppTheme
import io.github.ehsannarmani.agentx.core.utils.PathUtils
import io.github.ehsannarmani.agentx.presentation.agent.components.AgentInputBar
import io.github.ehsannarmani.agentx.presentation.agent.components.AgentWorkingIndicator
import io.github.ehsannarmani.agentx.presentation.agent.components.ApprovalCard
import io.github.ehsannarmani.agentx.presentation.agent.components.CommandExecutionCard
import io.github.ehsannarmani.agentx.presentation.agent.components.FileActivityCard
import io.github.ehsannarmani.agentx.presentation.agent.components.ToolExecutionCard
import io.github.ehsannarmani.agentx.presentation.agent.model.AgentEffect
import io.github.ehsannarmani.agentx.presentation.agent.model.AgentIntent
import io.github.ehsannarmani.agentx.presentation.agent.model.AgentUiState
import io.github.ehsannarmani.agentx.presentation.agent.model.FileOperationType
import io.github.ehsannarmani.agentx.presentation.agent.model.TimelineItem
import io.github.ehsannarmani.agentx.presentation.agent.model.ToolCardState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch

@Composable
fun AgentScreen(
    state: AgentUiState,
    onIntent: (AgentIntent) -> Unit,
    onNavigateBack: () -> Unit,
    onOpenTerminal: (workspaceId: String, workDir: String) -> Unit,
    effectFlow: Flow<AgentEffect> = emptyFlow(),
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    var showConversationsMenu by remember { mutableStateOf(false) }

    val reversedItems = remember(state.timelineItems) {
        state.timelineItems.asReversed()
    }

    val lastTimelineItem = state.timelineItems.lastOrNull()
    val isStreamingNonEmptyText = lastTimelineItem is TimelineItem.AssistantMessage &&
        lastTimelineItem.isStreaming &&
        lastTimelineItem.content.isNotBlank()
    val hasActiveToolRow = (lastTimelineItem as? TimelineItem.CommandActivity)?.state == ToolCardState.RUNNING ||
        (lastTimelineItem as? TimelineItem.FileActivity)?.state == ToolCardState.RUNNING ||
        (lastTimelineItem as? TimelineItem.GenericToolActivity)?.state == ToolCardState.RUNNING
    val showWorkingIndicator = state.isRunning && !isStreamingNonEmptyText && !hasActiveToolRow

    // With reverseLayout = true, index 0 is anchored at the bottom.
    // canScrollBackward is false when already anchored at the bottom.
    val isScrolledToBottom by remember {
        derivedStateOf {
            !listState.canScrollBackward
        }
    }

    LaunchedEffect(effectFlow) {
        effectFlow.collect { effect ->
            when (effect) {
                is AgentEffect.ScrollToBottom -> {
                    if (state.timelineItems.isNotEmpty() || state.isRunning) {
                        listState.animateScrollToItem(0)
                    }
                }
                is AgentEffect.ShowToast -> {}
            }
        }
    }

    // Auto-scroll to bottom (index 0 with reverseLayout = true) whenever new items arrive or agent is working
    LaunchedEffect(state.timelineItems.size, state.agentState, isStreamingNonEmptyText) {
        if (state.timelineItems.isNotEmpty() && (!listState.canScrollBackward || state.isRunning)) {
            listState.animateScrollToItem(0)
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        containerColor = AppTheme.colors.background,
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            val agentIndicatorState = when (state.agentState) {
                AgentState.IDLE -> IndicatorState.Ready
                AgentState.PREPARING_REQUEST,
                AgentState.WAITING_FOR_MODEL,
                AgentState.STREAMING_RESPONSE,
                AgentState.TOOL_CALL_PENDING,
                AgentState.WAITING_FOR_APPROVAL,
                AgentState.EXECUTING_TOOL,
                AgentState.PROCESSING_TOOL_RESULT,
                AgentState.COMPACTING_CONTEXT -> IndicatorState.Running
                AgentState.COMPLETED -> IndicatorState.Ready
                AgentState.INTERRUPTED -> IndicatorState.Idle
                AgentState.FAILED -> IndicatorState.Failed
            }

            AppToolbar(
                title = state.sessionTitle,
                subtitle = state.workspaceName,
                titleLeadingContent = {
                    Spacer(Modifier.width(2.dp))
                    StatusIndicator(state = agentIndicatorState, size = 8.dp)
                },
                navigationIcon = AppIcons.ArrowLeft,
                onNavigationClick = onNavigateBack,
                navigationIconContentDescription = stringResource(R.string.back),
                actions = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            icon = AppIcons.Terminal,
                            contentDescription = stringResource(R.string.terminal_in_workspace),
                            onClick = { onOpenTerminal(state.workspaceId, state.workingDirectory) }
                        )
                        IconButton(
                            icon = AppIcons.Plus,
                            contentDescription = stringResource(R.string.new_conversation),
                            onClick = { onIntent(AgentIntent.CreateNewSession) },
                            enabled = state.timelineItems.isNotEmpty() && !state.isRunning
                        )
                        if (state.workspaceConversations.size > 1) {
                            Box {
                                IconButton(
                                    icon = AppIcons.More,
                                    contentDescription = stringResource(R.string.conversations_section_title),
                                    onClick = { showConversationsMenu = true }
                                )
                                AppDropdownMenu(
                                    expanded = showConversationsMenu,
                                    onDismissRequest = { showConversationsMenu = false }
                                ) {
                                    state.workspaceConversations.forEach { conv ->
                                        val isSelected = conv.id == state.sessionId
                                        val itemIndicatorState = if (isSelected) {
                                            agentIndicatorState
                                        } else {
                                            when (conv.status.uppercase()) {
                                                "RUNNING" -> IndicatorState.Running
                                                "FAILED" -> IndicatorState.Failed
                                                "COMPLETED" -> IndicatorState.Ready
                                                "INTERRUPTED" -> IndicatorState.Idle
                                                else -> IndicatorState.Idle
                                            }
                                        }
                                        AppDropdownMenuItem(
                                            isSelected = isSelected,
                                            text = {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Text(
                                                        text = conv.title,
                                                        style = AppTheme.typography.bodySmall,
                                                        color = if (isSelected) AppTheme.colors.primary else AppTheme.colors.textPrimary,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    StatusIndicator(state = itemIndicatorState, size = 6.dp)
                                                }
                                            },
                                            onClick = {
                                                showConversationsMenu = false
                                                onIntent(AgentIntent.SwitchSession(conv.id))
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            )
        },
        bottomBar = {
            AgentInputBar(
                value = state.inputPrompt,
                onValueChange = { onIntent(AgentIntent.InputChanged(it)) },
                onSend = { onIntent(AgentIntent.SendMessage(state.inputPrompt)) },
                onStop = { onIntent(AgentIntent.StopExecution) },
                isRunning = state.isRunning,
                enabled = state.isInputEnabled,
                currentModel = state.modelId,
                availableModels = state.availableModels,
                workingDirectory = PathUtils.formatUserDisplayDirectory(
                    hostWorkspacePath = state.hostWorkspacePath,
                    workingDirectory = state.workingDirectory
                ),
                contextUsage = state.contextUsage,
                isCompacting = state.agentState == AgentState.COMPACTING_CONTEXT,
                onSelectModel = { onIntent(AgentIntent.SelectModel(it)) }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Interactive Reversed Chat Timeline (anchored to bottom)
                if (state.timelineItems.isEmpty() && !state.isRunning) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(AppTheme.spacing.xl),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)
                        ) {
                            Icon(
                                imageVector = AppIcons.Command,
                                contentDescription = null,
                                modifier = Modifier.size(44.dp),
                                tint = AppTheme.colors.primary
                            )
                            Text(
                                text = stringResource(R.string.agent_autonomous_title),
                                style = AppTheme.typography.titleMedium,
                                color = AppTheme.colors.textPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(R.string.agent_autonomous_desc),
                                style = AppTheme.typography.bodyMedium,
                                color = AppTheme.colors.textSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = AppTheme.spacing.md)
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        reverseLayout = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(
                            horizontal = AppTheme.spacing.screenHorizontal,
                            vertical = AppTheme.spacing.lg
                        ),
                        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)
                    ) {
                        if (showWorkingIndicator) {
                            item(key = "agent_working_indicator") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateItem(
                                            fadeInSpec = tween(durationMillis = 250),
                                            placementSpec = spring(stiffness = Spring.StiffnessMediumLow)
                                        )
                                ) {
                                    AgentWorkingIndicator(
                                        agentState = state.agentState,
                                        activeToolName = state.activeToolName
                                    )
                                }
                            }
                        }

                        items(
                            items = reversedItems,
                            key = { it.id }
                        ) { item ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem(
                                        fadeInSpec = tween(durationMillis = 300),
                                        fadeOutSpec = tween(durationMillis = 200),
                                        placementSpec = spring(stiffness = Spring.StiffnessMediumLow)
                                    )
                            ) {
                                when (item) {
                                    is TimelineItem.UserMessage -> {
                                        UserMessageItem(message = item)
                                    }
                                    is TimelineItem.AssistantMessage -> {
                                        AssistantMessageItem(message = item)
                                    }
                                    is TimelineItem.CommandActivity -> {
                                        CommandExecutionCard(
                                            activity = item,
                                            onToggleExpand = { onIntent(AgentIntent.ToggleItemExpanded(item.id)) },
                                            onStopCommand = { onIntent(AgentIntent.StopCommand(item.callId)) }
                                        )
                                    }
                                    is TimelineItem.FileActivity -> {
                                        FileActivityCard(
                                            activity = item,
                                            onToggleExpand = { onIntent(AgentIntent.ToggleItemExpanded(item.id)) }
                                        )
                                    }
                                    is TimelineItem.GenericToolActivity -> {
                                        ToolExecutionCard(
                                            activity = item,
                                            onToggleExpand = { onIntent(AgentIntent.ToggleItemExpanded(item.id)) }
                                        )
                                    }
                                    is TimelineItem.CompactionNotice -> {
                                        CompactionNoticeItem(notice = item)
                                    }
                                    is TimelineItem.SystemNotice -> {
                                        SystemNoticeItem(notice = item)
                                    }
                                }
                            }
                        }
                    }
                }

                // Security Approval Card (Pinned above input bar if active, slides in/out smoothly)
                AnimatedVisibility(
                    visible = state.activeApproval != null,
                    enter = slideInVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        initialOffsetY = { it }
                    ) + fadeIn(tween(200)),
                    exit = slideOutVertically(
                        animationSpec = tween(180),
                        targetOffsetY = { it }
                    ) + fadeOut(tween(140))
                ) {
                    state.activeApproval?.let { approval ->
                        Box(
                            modifier = Modifier.padding(
                                horizontal = AppTheme.spacing.screenHorizontal,
                                vertical = AppTheme.spacing.sm
                            )
                        ) {
                            ApprovalCard(
                                approval = approval,
                                onApprove = { onIntent(AgentIntent.ApproveTool(approval.toolCallId)) },
                                onReject = { reason -> onIntent(AgentIntent.RejectTool(approval.toolCallId, reason)) }
                            )
                        }
                    }
                }
            }

            // Scroll to Bottom Floating Action Button
            AnimatedVisibility(
                visible = !isScrolledToBottom && (state.timelineItems.isNotEmpty() || state.isRunning),
                enter = fadeIn(tween(200)) + scaleIn(initialScale = 0.8f, animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
                exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.8f, animationSpec = tween(150)),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = AppTheme.spacing.lg, end = AppTheme.spacing.screenHorizontal)
            ) {
                FloatingActionButton(
                    onClick = {
                        coroutineScope.launch {
                            listState.animateScrollToItem(0)
                        }
                    },
                    containerColor = AppTheme.colors.surfaceElevated,
                    contentColor = AppTheme.colors.primary,
                    shape = CircleShape,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.ChevronDown,
                        contentDescription = stringResource(R.string.scroll_to_bottom),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun UserMessageItem(message: TimelineItem.UserMessage) {
    val context = LocalContext.current
    var isCopied by remember { mutableStateOf(false) }

    LaunchedEffect(isCopied) {
        if (isCopied) {
            delay(2000)
            isCopied = false
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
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

@Composable
private fun AssistantMessageItem(message: TimelineItem.AssistantMessage) {
    val context = LocalContext.current
    var isCopied by remember { mutableStateOf(false) }

    LaunchedEffect(isCopied) {
        if (isCopied) {
            delay(2000)
            isCopied = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        MarkdownContent(
            markdown = message.content,
            isSelectable = true
        )

        if (message.isStreaming) {
            Spacer(modifier = Modifier.height(6.dp))
            StreamingPulseDot()
        } else if (message.content.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .clip(AppTheme.shapes.extraSmall)
                    .clickable {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.clip_assistant_response), message.content))
                        isCopied = true
                    }
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedContent(
                    targetState = isCopied,
                    transitionSpec = {
                        (fadeIn(animationSpec = tween(150)) + scaleIn(initialScale = 0.85f, animationSpec = tween(150)))
                            .togetherWith(fadeOut(animationSpec = tween(100)) + scaleOut(targetScale = 0.85f, animationSpec = tween(100)))
                    },
                    label = "assistant_copy_anim"
                ) { copied ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (copied) AppIcons.Check else AppIcons.Copy,
                            contentDescription = stringResource(R.string.copy_text),
                            modifier = Modifier.size(13.dp),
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
}

@Composable
private fun StreamingPulseDot() {
    val infiniteTransition = rememberInfiniteTransition(label = "streaming_dot")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "streaming_dot_alpha"
    )
    Box(
        modifier = Modifier
            .size(8.dp)
            .alpha(alpha)
            .clip(CircleShape)
            .background(AppTheme.colors.primaryLight)
    )
}

@Composable
private fun CompactionNoticeItem(notice: TimelineItem.CompactionNotice) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = AppTheme.spacing.xs),
        horizontalArrangement = Arrangement.Center
    ) {
        StatusBadge(
            text = stringResource(R.string.context_compacted_notice, notice.reason, notice.tokensAfter),
            type = StatusType.Neutral,
            leadingDot = false
        )
    }
}

@Composable
private fun SystemNoticeItem(notice: TimelineItem.SystemNotice) {
    val accentColor = if (notice.isError) AppTheme.colors.error else AppTheme.colors.textTertiary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(2.5.dp)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(accentColor.copy(alpha = if (notice.isError) 0.8f else 0.45f))
        )
        Spacer(modifier = Modifier.width(AppTheme.spacing.sm))
        Icon(
            imageVector = if (notice.isError) AppIcons.Error else AppIcons.Info,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(AppTheme.dimensions.iconSm)
        )
        Spacer(modifier = Modifier.width(AppTheme.spacing.sm))
        Text(
            text = notice.message,
            style = AppTheme.typography.bodySmall,
            color = if (notice.isError) AppTheme.colors.error else AppTheme.colors.textSecondary
        )
    }
}

@ThemePreviews
@Composable
fun AgentScreenPreview() {
    AppTheme {
        AgentScreen(
            state = AgentUiState(
                sessionId = "preview_1",
                sessionTitle = "Python Math Script",
                modelId = "gpt-4o",
                agentState = AgentState.EXECUTING_TOOL,
                activeToolName = "run_command",
                contextUsage = ContextUsageSnapshot(
                    estimatedTokens = 4200,
                    contextWindow = 128000
                ),
                timelineItems = listOf(
                    TimelineItem.UserMessage(id = "1", content = "Create a python script that tests primes."),
                    TimelineItem.AssistantMessage(id = "2", content = "I will write `prime.py` and run it inside the Debian environment."),
                    TimelineItem.FileActivity(
                        id = "3",
                        callId = "call_file_1",
                        operation = FileOperationType.WRITE,
                        path = "/root/workspace/prime.py",
                        state = ToolCardState.SUCCESS,
                        durationMs = 14
                    ),
                    TimelineItem.CommandActivity(
                        id = "4",
                        callId = "call_1",
                        command = "python3 prime.py",
                        state = ToolCardState.RUNNING
                    )
                )
            ),
            onIntent = {},
            onNavigateBack = {},
            onOpenTerminal = { _, _ -> }
        )
    }
}
