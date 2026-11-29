package io.github.ehsannarmani.agentx.presentation.workspace.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.ehsannarmani.agentx.R
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.IconButton
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.OutlinedButton
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.PrimaryButton
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.TextButton
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.InlineCode
import io.github.ehsannarmani.agentx.core.designsystem.components.inputs.AppTextField
import io.github.ehsannarmani.agentx.core.designsystem.components.navigation.AppBottomSheet
import io.github.ehsannarmani.agentx.core.designsystem.components.navigation.AppToolbar
import io.github.ehsannarmani.agentx.core.designsystem.components.status.StatusBadge
import io.github.ehsannarmani.agentx.core.designsystem.components.status.StatusType
import io.github.ehsannarmani.agentx.core.designsystem.components.surfaces.AppCard
import io.github.ehsannarmani.agentx.core.designsystem.components.surfaces.SectionHeader
import io.github.ehsannarmani.agentx.core.designsystem.icons.AppIcons
import io.github.ehsannarmani.agentx.core.designsystem.preview.ThemePreviews
import io.github.ehsannarmani.agentx.core.designsystem.theme.AppTheme
import io.github.ehsannarmani.agentx.core.utils.PathUtils
import io.github.ehsannarmani.agentx.data.agent.local.AgentSessionEntity
import io.github.ehsannarmani.agentx.domain.workspace.model.Workspace
import io.github.ehsannarmani.agentx.presentation.workspace.model.WorkspaceEffect
import io.github.ehsannarmani.agentx.presentation.workspace.model.WorkspaceIntent
import io.github.ehsannarmani.agentx.presentation.workspace.model.WorkspaceUiState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkspaceDetailScreen(
    workspaceId: String,
    state: WorkspaceUiState,
    onIntent: (WorkspaceIntent) -> Unit,
    onNavigateBack: () -> Unit,
    onOpenConversation: (workspaceId: String, sessionId: String) -> Unit,
    onOpenTerminal: (workspaceId: String, workDir: String) -> Unit,
    effectFlow: Flow<WorkspaceEffect> = emptyFlow(),
    modifier: Modifier = Modifier
) {
    var showNewConversationDialog by remember { mutableStateOf(false) }
    var newConversationTitle by remember { mutableStateOf("") }

    LaunchedEffect(workspaceId) {
        onIntent(WorkspaceIntent.LoadWorkspaceDetail(workspaceId))
    }

    LaunchedEffect(effectFlow) {
        effectFlow.collect { effect ->
            when (effect) {
                is WorkspaceEffect.NavigateToConversation -> {
                    onOpenConversation(effect.workspaceId, effect.sessionId)
                }
                else -> Unit
            }
        }
    }

    val workspace = state.selectedWorkspaceDetail

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppTheme.colors.background,
        topBar = {
            AppToolbar(
                title = workspace?.name ?: stringResource(R.string.workspace_details_title),
                navigationIcon = AppIcons.ArrowLeft,
                onNavigationClick = onNavigateBack,
                navigationIconContentDescription = stringResource(R.string.back),
                actions = {
                    if (workspace != null) {
                        IconButton(
                            icon = AppIcons.Terminal,
                            contentDescription = stringResource(R.string.terminal_in_workspace),
                            onClick = { onOpenTerminal(workspace.id, workspace.guestPath) }
                        )
                        IconButton(
                            icon = AppIcons.Plus,
                            contentDescription = stringResource(R.string.new_conversation),
                            onClick = {
                                newConversationTitle = ""
                                showNewConversationDialog = true
                            }
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = AppTheme.spacing.screenHorizontal, vertical = AppTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.lg)
        ) {
            // Workspace Metadata Card
            item(key = "workspace_info") {
                AppCard(
                    borderColor = AppTheme.colors.primary,
                    backgroundColor = AppTheme.colors.surface
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs)
                            ) {
                                Icon(
                                    imageVector = AppIcons.Folder,
                                    contentDescription = null,
                                    tint = AppTheme.colors.primary
                                )
                                Text(
                                    text = workspace?.name ?: stringResource(R.string.loading),
                                    style = AppTheme.typography.titleLarge,
                                    color = AppTheme.colors.textPrimary
                                )
                            }
                            StatusBadge(
                                text = stringResource(R.string.conversations_count_badge, state.conversations.size),
                                type = StatusType.Neutral
                            )
                        }

                        Text(
                            text = PathUtils.formatDisplayPath(workspace?.hostPath),
                            style = AppTheme.typography.filePath,
                            color = AppTheme.colors.textSecondary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
                        ) {
                            PrimaryButton(
                                text = stringResource(R.string.new_ai_conversation),
                                onClick = {
                                    newConversationTitle = ""
                                    showNewConversationDialog = true
                                },
                                modifier = Modifier.weight(1f),
                                leadingIcon = AppIcons.Plus
                            )
                            OutlinedButton(
                                text = stringResource(R.string.terminal_button),
                                onClick = {
                                    if (workspace != null) {
                                        onOpenTerminal(workspace.id, workspace.guestPath)
                                    }
                                },
                                leadingIcon = AppIcons.Terminal
                            )
                        }
                    }
                }
            }

            // Conversations Section Header
            item(key = "conversations_header") {
                SectionHeader(
                    title = stringResource(R.string.conversations_section_title),
                    subtitle = stringResource(R.string.conversations_section_subtitle)
                )
            }

            // Conversations List
            if (state.conversations.isEmpty()) {
                item(key = "no_conversations") {
                    AppCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(AppTheme.spacing.lg),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
                        ) {
                            Icon(
                                imageVector = AppIcons.Command,
                                contentDescription = null,
                                tint = AppTheme.colors.textTertiary,
                                modifier = Modifier.height(48.dp)
                            )
                            Text(
                                text = stringResource(R.string.no_active_conversations_title),
                                style = AppTheme.typography.titleMedium,
                                color = AppTheme.colors.textPrimary
                            )
                            Text(
                                text = stringResource(R.string.no_active_conversations_desc),
                                style = AppTheme.typography.bodySmall,
                                color = AppTheme.colors.textSecondary
                            )
                            PrimaryButton(
                                text = stringResource(R.string.start_conversation),
                                onClick = {
                                    if (workspace != null) {
                                        onIntent(WorkspaceIntent.CreateConversation(workspace.id))
                                    }
                                },
                                leadingIcon = AppIcons.Plus
                            )
                        }
                    }
                }
            } else {
                items(
                    items = state.conversations,
                    key = { it.id }
                ) { session ->
                    ConversationItemCard(
                        session = session,
                        modifier = Modifier.animateItem(
                            fadeInSpec = tween(durationMillis = 300),
                            fadeOutSpec = tween(durationMillis = 250),
                            placementSpec = spring(stiffness = Spring.StiffnessMediumLow)
                        ),
                        onOpen = {
                            if (workspace != null) {
                                onOpenConversation(workspace.id, session.id)
                            }
                        },
                        onDelete = {
                            onIntent(WorkspaceIntent.DeleteConversation(session.id))
                        }
                    )
                }
            }
        }
    }

    // New Conversation Bottom Sheet
    if (showNewConversationDialog && workspace != null) {
        AppBottomSheet(
            onDismissRequest = { showNewConversationDialog = false },
            title = stringResource(R.string.new_conversation),
            dismissButton = {
                TextButton(
                    text = stringResource(R.string.cancel),
                    onClick = { showNewConversationDialog = false }
                )
            },
            confirmButton = {
                PrimaryButton(
                    text = stringResource(R.string.start),
                    onClick = {
                        showNewConversationDialog = false
                        onIntent(
                            WorkspaceIntent.CreateConversation(
                                workspaceId = workspace.id,
                                title = newConversationTitle.takeIf { it.isNotBlank() }
                            )
                        )
                    }
                )
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)) {
                Text(
                    text = stringResource(R.string.new_conversation_desc, workspace.name),
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colors.textSecondary
                )

                AppTextField(
                    value = newConversationTitle,
                    onValueChange = { newConversationTitle = it },
                    label = stringResource(R.string.conversation_title_label),
                    placeholder = stringResource(R.string.conversation_title_placeholder)
                )
            }
        }
    }
}

@Composable
fun ConversationItemCard(
    session: AgentSessionEntity,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dateFormat = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }
    val formattedDate = remember(session.updatedAt) { dateFormat.format(Date(session.updatedAt)) }

    AppCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onOpen
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = session.title,
                    style = AppTheme.typography.titleMedium,
                    color = AppTheme.colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val statusType = when (session.status) {
                        "COMPLETED" -> StatusType.Success
                        "RUNNING" -> StatusType.Accent
                        "FAILED" -> StatusType.Error
                        "INTERRUPTED" -> StatusType.Warning
                        else -> StatusType.Neutral
                    }
                    StatusBadge(text = session.status, type = statusType)
                    IconButton(
                        icon = AppIcons.Trash,
                        contentDescription = stringResource(R.string.delete_conversation),
                        onClick = onDelete
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.working_dir_label),
                        style = AppTheme.typography.caption,
                        color = AppTheme.colors.textTertiary
                    )
                    InlineCode(code = session.currentWorkingDirectory)
                }

                Text(
                    text = formattedDate,
                    style = AppTheme.typography.technicalMetadata,
                    color = AppTheme.colors.textTertiary
                )
            }
        }
    }
}
