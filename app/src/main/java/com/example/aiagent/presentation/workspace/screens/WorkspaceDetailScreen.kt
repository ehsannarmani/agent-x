package com.example.aiagent.presentation.workspace.screens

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
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.aiagent.core.designsystem.components.buttons.IconButton
import com.example.aiagent.core.designsystem.components.buttons.OutlinedButton
import com.example.aiagent.core.designsystem.components.buttons.PrimaryButton
import com.example.aiagent.core.designsystem.components.buttons.SecondaryButton
import com.example.aiagent.core.designsystem.components.buttons.TextButton
import com.example.aiagent.core.designsystem.components.developer.InlineCode
import com.example.aiagent.core.designsystem.components.inputs.AppTextField
import com.example.aiagent.core.designsystem.components.navigation.AppToolbar
import com.example.aiagent.core.designsystem.components.status.StatusBadge
import com.example.aiagent.core.designsystem.components.status.StatusType
import com.example.aiagent.core.designsystem.components.surfaces.AppCard
import com.example.aiagent.core.designsystem.components.surfaces.SectionHeader
import com.example.aiagent.core.designsystem.icons.AppIcons
import com.example.aiagent.core.designsystem.preview.ThemePreviews
import com.example.aiagent.core.designsystem.theme.AppTheme
import com.example.aiagent.data.agent.local.AgentSessionEntity
import com.example.aiagent.domain.workspace.model.Workspace
import com.example.aiagent.presentation.workspace.model.WorkspaceEffect
import com.example.aiagent.presentation.workspace.model.WorkspaceIntent
import com.example.aiagent.presentation.workspace.model.WorkspaceUiState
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
                title = workspace?.name ?: "Workspace Details",
                navigationIcon = AppIcons.ArrowLeft,
                onNavigationClick = onNavigateBack,
                navigationIconContentDescription = "Back",
                actions = {
                    if (workspace != null) {
                        IconButton(
                            icon = AppIcons.Terminal,
                            contentDescription = "Terminal in Workspace",
                            onClick = { onOpenTerminal(workspace.id, workspace.guestPath) }
                        )
                        IconButton(
                            icon = AppIcons.Plus,
                            contentDescription = "New Conversation",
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
            contentPadding = PaddingValues(AppTheme.spacing.lg),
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
                                    text = workspace?.name ?: "Loading...",
                                    style = AppTheme.typography.titleLarge,
                                    color = AppTheme.colors.textPrimary
                                )
                            }
                            StatusBadge(
                                text = "${state.conversations.size} Conversations",
                                type = StatusType.Neutral
                            )
                        }

                        Text(
                            text = "Host Directory: ${workspace?.hostPath ?: "Unknown"}",
                            style = AppTheme.typography.filePath,
                            color = AppTheme.colors.textSecondary
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Guest PRoot Mount:",
                                style = AppTheme.typography.bodySmall,
                                color = AppTheme.colors.textTertiary
                            )
                            InlineCode(code = workspace?.guestPath ?: "/workspace")
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
                        ) {
                            PrimaryButton(
                                text = "New AI Conversation",
                                onClick = {
                                    newConversationTitle = ""
                                    showNewConversationDialog = true
                                },
                                modifier = Modifier.weight(1f),
                                leadingIcon = AppIcons.Plus
                            )
                            OutlinedButton(
                                text = "Terminal",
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
                    title = "Independent Conversations",
                    subtitle = "Each conversation maintains its own message timeline and working directory."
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
                                text = "No Active Conversations",
                                style = AppTheme.typography.titleMedium,
                                color = AppTheme.colors.textPrimary
                            )
                            Text(
                                text = "Start your first coding conversation in this workspace.",
                                style = AppTheme.typography.bodySmall,
                                color = AppTheme.colors.textSecondary
                            )
                            PrimaryButton(
                                text = "Start Conversation",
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

    // New Conversation Dialog
    if (showNewConversationDialog && workspace != null) {
        BasicAlertDialog(
            onDismissRequest = { showNewConversationDialog = false }
        ) {
            Surface(
                shape = AppTheme.shapes.large,
                color = AppTheme.colors.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, AppTheme.colors.border)
            ) {
                Column(
                    modifier = Modifier.padding(AppTheme.spacing.xl),
                    verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)
                ) {
                    Text(
                        text = "New Conversation",
                        style = AppTheme.typography.titleLarge,
                        color = AppTheme.colors.textPrimary
                    )
                    Text(
                        text = "Start a new conversation thread in workspace '${workspace.name}'.",
                        style = AppTheme.typography.bodySmall,
                        color = AppTheme.colors.textSecondary
                    )

                    AppTextField(
                        value = newConversationTitle,
                        onValueChange = { newConversationTitle = it },
                        label = "Conversation Title",
                        placeholder = "e.g. Build REST API feature"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            text = "Cancel",
                            onClick = { showNewConversationDialog = false }
                        )
                        Spacer(modifier = Modifier.width(AppTheme.spacing.sm))
                        PrimaryButton(
                            text = "Start",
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
                }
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
                        contentDescription = "Delete Conversation",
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
                        text = "Working Dir:",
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

@ThemePreviews
@Composable
fun WorkspaceDetailScreenPreview() {
    AppTheme {
        WorkspaceDetailScreen(
            workspaceId = "ws_1",
            state = WorkspaceUiState(
                selectedWorkspaceDetail = Workspace(
                    id = "ws_1",
                    name = "ai-development-agent",
                    hostPath = "/storage/emulated/0/Projects/ai-development-agent",
                    guestPath = "/workspace"
                ),
                conversations = listOf(
                    AgentSessionEntity(
                        id = "sess_1",
                        workspaceId = "ws_1",
                        providerId = "openai",
                        modelId = "gpt-4o",
                        title = "Implement Workspace Management",
                        status = "COMPLETED",
                        currentWorkingDirectory = "/workspace"
                    ),
                    AgentSessionEntity(
                        id = "sess_2",
                        workspaceId = "ws_1",
                        providerId = "openai",
                        modelId = "gpt-4o",
                        title = "Fix PRoot bind mounts",
                        status = "RUNNING",
                        currentWorkingDirectory = "/workspace/src"
                    )
                )
            ),
            onIntent = {},
            onNavigateBack = {},
            onOpenConversation = { _, _ -> },
            onOpenTerminal = { _, _ -> }
        )
    }
}
