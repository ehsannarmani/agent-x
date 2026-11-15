package io.github.ehsannarmani.agentx.presentation.agent.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import io.github.ehsannarmani.agentx.core.designsystem.components.navigation.AppDropdownMenu
import io.github.ehsannarmani.agentx.core.designsystem.components.navigation.AppDropdownMenuItem
import io.github.ehsannarmani.agentx.core.utils.PathUtils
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.ehsannarmani.agentx.R
import io.github.ehsannarmani.agentx.core.agent.context.ContextUsageSnapshot
import io.github.ehsannarmani.agentx.core.agent.engine.AgentState
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.IconButton
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.CodeBlock
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.IndicatorState
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.InlineCode
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.StatusIndicator
import io.github.ehsannarmani.agentx.core.designsystem.components.markdown.MarkdownContent
import io.github.ehsannarmani.agentx.core.designsystem.components.navigation.AppToolbar
import io.github.ehsannarmani.agentx.core.designsystem.components.status.StatusBadge
import io.github.ehsannarmani.agentx.core.designsystem.components.status.StatusType
import io.github.ehsannarmani.agentx.core.designsystem.components.surfaces.AppCard
import io.github.ehsannarmani.agentx.core.designsystem.icons.AppIcons
import io.github.ehsannarmani.agentx.core.designsystem.preview.ThemePreviews
import io.github.ehsannarmani.agentx.core.designsystem.theme.AppTheme
import io.github.ehsannarmani.agentx.presentation.agent.components.AgentInputBar
import io.github.ehsannarmani.agentx.presentation.agent.components.AgentStatusCard
import io.github.ehsannarmani.agentx.presentation.agent.components.ApprovalCard
import io.github.ehsannarmani.agentx.presentation.agent.components.CommandExecutionCard
import io.github.ehsannarmani.agentx.presentation.agent.components.ContextUsageIndicator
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

    // Determine if user has scrolled away from the bottom
    val isScrolledToBottom by remember {
        derivedStateOf {
            val totalItems = listState.layoutInfo.totalItemsCount
            if (totalItems == 0) return@derivedStateOf true
            val lastVisibleItem = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastVisibleItem >= totalItems - 2
        }
    }

    LaunchedEffect(effectFlow) {
        effectFlow.collect { effect ->
            when (effect) {
                is AgentEffect.ScrollToBottom -> {
                    if (state.timelineItems.isNotEmpty() && state.isAutoScrollEnabled) {
                        listState.animateScrollToItem(state.timelineItems.size - 1)
                    }
                }
                is AgentEffect.ShowToast -> {}
            }
        }
    }

    val imeInsets = WindowInsets.ime
    val isImeVisible = imeInsets.getBottom(LocalDensity.current) > 0
    LaunchedEffect(isImeVisible) {
        if (isImeVisible && state.timelineItems.isNotEmpty()) {
            listState.animateScrollToItem(state.timelineItems.size - 1)
        }
    }

    // Auto-scroll when new timeline items arrive
    LaunchedEffect(state.timelineItems.size) {
        if (state.timelineItems.isNotEmpty() && state.isAutoScrollEnabled) {
            listState.animateScrollToItem(state.timelineItems.size - 1)
        }
    }

    // Auto-scroll while assistant response is streaming
    val lastItem = state.timelineItems.lastOrNull()
    val streamingContentLength = (lastItem as? TimelineItem.AssistantMessage)?.content?.length ?: 0
    LaunchedEffect(streamingContentLength) {
        if (streamingContentLength > 0 && state.isAutoScrollEnabled && isScrolledToBottom) {
            listState.scrollToItem(state.timelineItems.size - 1)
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
                .padding(vertical = 10.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Security Approval Card (Pinned if active)
                if (state.activeApproval != null) {
                    Box(modifier = Modifier.padding(horizontal = AppTheme.spacing.screenHorizontal, vertical = AppTheme.spacing.sm)) {
                        ApprovalCard(
                            approval = state.activeApproval,
                            onApprove = { onIntent(AgentIntent.ApproveTool(state.activeApproval.toolCallId)) },
                            onReject = { reason -> onIntent(AgentIntent.RejectTool(state.activeApproval.toolCallId, reason)) }
                        )
                    }
                }

                // Interactive Timeline
                if (state.timelineItems.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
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
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            Text(
                                text = stringResource(R.string.agent_autonomous_desc),
                                style = AppTheme.typography.bodyMedium,
                                color = AppTheme.colors.textSecondary,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                modifier = Modifier.padding(horizontal = AppTheme.spacing.md)
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(horizontal = AppTheme.spacing.screenHorizontal, vertical = AppTheme.spacing.md),
                        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)
                    ) {
                        items(
                            items = state.timelineItems,
                            key = { it.id }
                        ) { item ->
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
                                        onToggleExpand = { onIntent(AgentIntent.ToggleItemExpanded(item.id)) }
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

            // Scroll to Bottom Floating Action Button
            AnimatedVisibility(
                visible = !isScrolledToBottom,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = AppTheme.spacing.lg, end = AppTheme.spacing.screenHorizontal)
            ) {
                FloatingActionButton(
                    onClick = {
                        coroutineScope.launch {
                            if (state.timelineItems.isNotEmpty()) {
                                listState.animateScrollToItem(state.timelineItems.size - 1)
                            }
                        }
                    },
                    containerColor = AppTheme.colors.surfaceElevated,
                    contentColor = AppTheme.colors.primary,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.ChevronDown,
                        contentDescription = "Scroll to bottom",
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

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.88f),
            shape = AppTheme.shapes.medium,
            color = AppTheme.colors.surfaceElevated,
            border = androidx.compose.foundation.BorderStroke(1.dp, AppTheme.colors.primary.copy(alpha = 0.35f))
        ) {
            Column(modifier = Modifier.padding(
                horizontal = AppTheme.spacing.md,
            ).padding(
                top = AppTheme.spacing.xs,
                bottom = AppTheme.spacing.sm+2.dp
            )) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.role_user),
                        style = AppTheme.typography.captionBold,
                        color = AppTheme.colors.primary
                    )
                    IconButton(
                        icon = if (isCopied) AppIcons.Check else AppIcons.Copy,
                        contentDescription = stringResource(R.string.copy_text),
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.clip_user_prompt), message.content))
                            isCopied = true
                        },
                        size = 28.dp,
                        iconSize = 14.dp,
                        tint = if (isCopied) AppTheme.colors.success else AppTheme.colors.textSecondary
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                MarkdownContent(
                    markdown = message.content,
                    isSelectable = true
                )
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

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = AppTheme.shapes.medium,
            color = AppTheme.colors.surfaceVariant.copy(alpha = 0.5f),
            border = androidx.compose.foundation.BorderStroke(AppTheme.dimensions.borderThin, AppTheme.colors.codeBorder)
        ) {
            Column(modifier = Modifier
                .padding(
                    top = AppTheme.spacing.xs,
                    bottom = AppTheme.spacing.sm+2.dp
                )
                .padding(horizontal = AppTheme.spacing.md)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
                    ) {
                        Text(
                            text = stringResource(R.string.role_assistant),
                            style = AppTheme.typography.captionBold,
                            color = AppTheme.colors.primary
                        )
                        if (message.isStreaming) {
                            StatusBadge(
                                text = stringResource(R.string.agent_status_streaming_badge),
                                type = StatusType.Info,
                                leadingDot = true
                            )
                        }
                    }

                    IconButton(
                        icon = if (isCopied) AppIcons.Check else AppIcons.Copy,
                        contentDescription = stringResource(R.string.copy_text),
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.clip_assistant_response), message.content))
                            isCopied = true
                        },
                        size = 28.dp,
                        iconSize = 14.dp,
                        tint = if (isCopied) AppTheme.colors.success else AppTheme.colors.textSecondary
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                MarkdownContent(
                    markdown = message.content,
                    isSelectable = true
                )
            }
        }
    }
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
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = AppTheme.shapes.small,
        color = if (notice.isError) AppTheme.colors.error.copy(alpha = 0.15f) else AppTheme.colors.surfaceVariant,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (notice.isError) AppTheme.colors.error.copy(alpha = 0.5f) else AppTheme.colors.codeBorder
        )
    ) {
        Row(
            modifier = Modifier.padding(AppTheme.spacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (notice.isError) AppIcons.Error else AppIcons.Info,
                contentDescription = null,
                tint = if (notice.isError) AppTheme.colors.error else AppTheme.colors.textSecondary,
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
                agentState = AgentState.IDLE,
                contextUsage = ContextUsageSnapshot(
                    estimatedTokens = 4200,
                    contextWindow = 128000
                ),
                timelineItems = listOf(
                    TimelineItem.UserMessage(id = "1", content = "Create a python script that tests primes."),
                    TimelineItem.AssistantMessage(id = "2", content = "I will write prime.py and run it inside the Debian environment."),
                    TimelineItem.CommandActivity(
                        id = "3",
                        callId = "call_1",
                        command = "python3 prime.py",
                        state = ToolCardState.SUCCESS,
                        exitCode = 0,
                        stdout = "Is 97 prime? True",
                        durationMs = 120
                    )
                )
            ),
            onIntent = {},
            onNavigateBack = {},
            onOpenTerminal = { _, _ -> }
        )
    }
}
