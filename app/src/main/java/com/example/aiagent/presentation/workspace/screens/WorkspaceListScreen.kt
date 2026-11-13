package com.example.aiagent.presentation.workspace.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.aiagent.core.designsystem.components.buttons.DestructiveButton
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
import com.example.aiagent.domain.workspace.model.Workspace
import com.example.aiagent.presentation.workspace.model.WorkspaceIntent
import com.example.aiagent.presentation.workspace.model.WorkspaceItemUiState
import com.example.aiagent.presentation.workspace.model.WorkspaceUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkspaceListScreen(
    state: WorkspaceUiState,
    onIntent: (WorkspaceIntent) -> Unit,
    onNavigateBack: () -> Unit,
    onOpenWorkspaceDetail: (String) -> Unit,
    onOpenTerminal: (workspaceId: String, workDir: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var newWorkspaceName by remember { mutableStateOf("") }
    var newWorkspaceCustomPath by remember { mutableStateOf("") }
    var renameWorkspaceName by remember { mutableStateOf("") }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppTheme.colors.background,
        topBar = {
            AppToolbar(
                title = "Workspaces",
                navigationIcon = AppIcons.ArrowLeft,
                onNavigationClick = onNavigateBack,
                navigationIconContentDescription = "Back",
                actions = {
                    IconButton(
                        icon = AppIcons.Plus,
                        contentDescription = "New Workspace",
                        onClick = {
                            newWorkspaceName = ""
                            newWorkspaceCustomPath = ""
                            onIntent(WorkspaceIntent.OpenCreateDialog)
                        }
                    )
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
            // 1. Storage Permission Banner if not granted
            if (!state.hasStoragePermission) {
                item(key = "permission_banner") {
                    AppCard(
                        borderColor = AppTheme.colors.warning,
                        backgroundColor = AppTheme.colors.surfaceElevated
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
                            ) {
                                Icon(
                                    imageVector = AppIcons.Warning,
                                    contentDescription = "Permission Warning",
                                    tint = AppTheme.colors.warning
                                )
                                Text(
                                    text = "All Files Access Required",
                                    style = AppTheme.typography.titleMedium,
                                    color = AppTheme.colors.textPrimary
                                )
                            }
                            Text(
                                text = "To bind project directories directly to the Linux PRoot environment at /workspace without copying or staging files, the app needs All Files Access permission.",
                                style = AppTheme.typography.bodySmall,
                                color = AppTheme.colors.textSecondary
                            )
                            PrimaryButton(
                                text = "Grant Storage Permission",
                                onClick = { onIntent(WorkspaceIntent.RequestAllFilesPermission) },
                                leadingIcon = AppIcons.Check,
                                fullWidth = true
                            )
                        }
                    }
                }
            }

            // 2. Active Workspace Overview
            item(key = "active_workspace_card") {
                val active = state.activeWorkspace
                AppCard(
                    borderColor = if (active != null) AppTheme.colors.primary else AppTheme.colors.borderSubtle,
                    backgroundColor = AppTheme.colors.surface
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)) {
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
                                    text = "Active Workspace",
                                    style = AppTheme.typography.caption,
                                    color = AppTheme.colors.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            StatusBadge(
                                text = active?.name ?: "No Workspace Active",
                                type = if (active != null) StatusType.Success else StatusType.Neutral
                            )
                        }

                        if (active != null) {
                            Text(
                                text = active.name,
                                style = AppTheme.typography.titleLarge,
                                color = AppTheme.colors.textPrimary
                            )
                            Text(
                                text = "Host Path: ${active.hostPath}",
                                style = AppTheme.typography.filePath,
                                color = AppTheme.colors.textSecondary
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "PRoot Mount:",
                                    style = AppTheme.typography.bodySmall,
                                    color = AppTheme.colors.textTertiary
                                )
                                InlineCode(code = active.guestPath)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
                            ) {
                                PrimaryButton(
                                    text = "Open Conversations",
                                    onClick = { onOpenWorkspaceDetail(active.id) },
                                    modifier = Modifier.weight(1f),
                                    leadingIcon = AppIcons.Command
                                )
                                OutlinedButton(
                                    text = "Terminal",
                                    onClick = { onOpenTerminal(active.id, active.guestPath) },
                                    leadingIcon = AppIcons.Terminal
                                )
                            }
                        } else {
                            Text(
                                text = "Select or create a workspace below to bind with PRoot and AI conversations.",
                                style = AppTheme.typography.bodySmall,
                                color = AppTheme.colors.textSecondary
                            )
                        }
                    }
                }
            }

            // 3. Workspaces Section Header
            item(key = "section_header") {
                SectionHeader(
                    title = "Available Workspaces",
                    subtitle = "${state.workspaces.size} configured project directories"
                )
            }

            // 4. Workspace List
            if (state.workspaces.isEmpty()) {
                item(key = "empty_state") {
                    AppCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(AppTheme.spacing.lg),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
                        ) {
                            Icon(
                                imageVector = AppIcons.Folder,
                                contentDescription = null,
                                tint = AppTheme.colors.textTertiary,
                                modifier = Modifier.height(48.dp)
                            )
                            Text(
                                text = "No Workspaces Found",
                                style = AppTheme.typography.titleMedium,
                                color = AppTheme.colors.textPrimary
                            )
                            Text(
                                text = "Create a workspace to authorize the AI agent to edit files and run commands in your project folder.",
                                style = AppTheme.typography.bodySmall,
                                color = AppTheme.colors.textSecondary
                            )
                            SecondaryButton(
                                text = "Create Workspace",
                                onClick = { onIntent(WorkspaceIntent.OpenCreateDialog) },
                                leadingIcon = AppIcons.Plus
                            )
                        }
                    }
                }
            } else {
                items(
                    items = state.workspaces,
                    key = { it.id }
                ) { item ->
                    WorkspaceListItemCard(
                        item = item,
                        onOpen = { onOpenWorkspaceDetail(item.id) },
                        onSelectActive = { onIntent(WorkspaceIntent.SelectWorkspace(item.id)) },
                        onOpenTerminal = { onOpenTerminal(item.id, item.guestPath) },
                        onRename = {
                            val ws = Workspace(
                                id = item.id,
                                name = item.name,
                                hostPath = item.hostPath,
                                guestPath = item.guestPath,
                                lastOpenedAt = item.lastOpenedAt,
                                existsOnHost = item.existsOnHost
                            )
                            renameWorkspaceName = item.name
                            onIntent(WorkspaceIntent.OpenRenameDialog(ws))
                        },
                        onDelete = {
                            val ws = Workspace(
                                id = item.id,
                                name = item.name,
                                hostPath = item.hostPath,
                                guestPath = item.guestPath,
                                lastOpenedAt = item.lastOpenedAt,
                                existsOnHost = item.existsOnHost
                            )
                            onIntent(WorkspaceIntent.OpenDeleteDialog(ws))
                        }
                    )
                }
            }
        }
    }

    // Create Workspace Dialog
    if (state.showCreateDialog) {
        BasicAlertDialog(
            onDismissRequest = { onIntent(WorkspaceIntent.DismissCreateDialog) }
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
                        text = "New Project Workspace",
                        style = AppTheme.typography.titleLarge,
                        color = AppTheme.colors.textPrimary
                    )
                    Text(
                        text = "Specify a name for your project. A dedicated folder will be created on shared device storage.",
                        style = AppTheme.typography.bodySmall,
                        color = AppTheme.colors.textSecondary
                    )

                    AppTextField(
                        value = newWorkspaceName,
                        onValueChange = { newWorkspaceName = it },
                        label = "Project Name",
                        placeholder = "my-mobile-app"
                    )

                    AppTextField(
                        value = newWorkspaceCustomPath,
                        onValueChange = { newWorkspaceCustomPath = it },
                        label = "Custom Path (Optional)",
                        placeholder = "${state.defaultSharedDir}/<project_name>"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            text = "Cancel",
                            onClick = { onIntent(WorkspaceIntent.DismissCreateDialog) }
                        )
                        Spacer(modifier = Modifier.width(AppTheme.spacing.sm))
                        PrimaryButton(
                            text = "Create",
                            onClick = {
                                onIntent(
                                    WorkspaceIntent.CreateWorkspace(
                                        name = newWorkspaceName,
                                        customPath = newWorkspaceCustomPath.takeIf { it.isNotBlank() }
                                    )
                                )
                            },
                            enabled = newWorkspaceName.isNotBlank()
                        )
                    }
                }
            }
        }
    }

    // Rename Workspace Dialog
    if (state.showRenameDialog && state.workspaceToActOn != null) {
        BasicAlertDialog(
            onDismissRequest = { onIntent(WorkspaceIntent.DismissRenameDialog) }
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
                        text = "Rename Workspace",
                        style = AppTheme.typography.titleLarge,
                        color = AppTheme.colors.textPrimary
                    )

                    AppTextField(
                        value = renameWorkspaceName,
                        onValueChange = { renameWorkspaceName = it },
                        label = "Workspace Name",
                        placeholder = state.workspaceToActOn.name
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            text = "Cancel",
                            onClick = { onIntent(WorkspaceIntent.DismissRenameDialog) }
                        )
                        Spacer(modifier = Modifier.width(AppTheme.spacing.sm))
                        PrimaryButton(
                            text = "Save",
                            onClick = {
                                onIntent(
                                    WorkspaceIntent.RenameWorkspace(
                                        id = state.workspaceToActOn.id,
                                        newName = renameWorkspaceName
                                    )
                                )
                            },
                            enabled = renameWorkspaceName.isNotBlank()
                        )
                    }
                }
            }
        }
    }

    // Delete Workspace Dialog
    if (state.showDeleteDialog && state.workspaceToActOn != null) {
        BasicAlertDialog(
            onDismissRequest = { onIntent(WorkspaceIntent.DismissDeleteDialog) }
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
                        text = "Remove Workspace",
                        style = AppTheme.typography.titleLarge,
                        color = AppTheme.colors.textPrimary
                    )
                    Text(
                        text = "Are you sure you want to remove '${state.workspaceToActOn.name}' from your workspaces? Project files on your device storage will not be deleted.",
                        style = AppTheme.typography.bodySmall,
                        color = AppTheme.colors.textSecondary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            text = "Cancel",
                            onClick = { onIntent(WorkspaceIntent.DismissDeleteDialog) }
                        )
                        Spacer(modifier = Modifier.width(AppTheme.spacing.sm))
                        DestructiveButton(
                            text = "Remove",
                            onClick = {
                                onIntent(WorkspaceIntent.DeleteWorkspace(state.workspaceToActOn.id))
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WorkspaceListItemCard(
    item: WorkspaceItemUiState,
    onOpen: () -> Unit,
    onSelectActive: () -> Unit,
    onOpenTerminal: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    AppCard(
        modifier = modifier.fillMaxWidth(),
        borderColor = if (item.isActive) AppTheme.colors.primary else AppTheme.colors.borderSubtle
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)) {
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
                        tint = if (item.isActive) AppTheme.colors.primary else AppTheme.colors.textSecondary
                    )
                    Text(
                        text = item.name,
                        style = AppTheme.typography.titleMedium,
                        color = AppTheme.colors.textPrimary
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (item.isActive) {
                        StatusBadge(text = "Active", type = StatusType.Accent)
                    }
                    StatusBadge(
                        text = "${item.conversationCount} chats",
                        type = StatusType.Neutral
                    )
                }
            }

            Text(
                text = item.hostPath,
                style = AppTheme.typography.filePath,
                color = AppTheme.colors.textSecondary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs)) {
                    Text(
                        text = "Guest:",
                        style = AppTheme.typography.caption,
                        color = AppTheme.colors.textTertiary
                    )
                    InlineCode(code = item.guestPath)
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        icon = AppIcons.Terminal,
                        contentDescription = "Terminal in Workspace",
                        onClick = onOpenTerminal
                    )
                    IconButton(
                        icon = AppIcons.Code,
                        contentDescription = "Rename",
                        onClick = onRename
                    )
                    IconButton(
                        icon = AppIcons.Trash,
                        contentDescription = "Delete",
                        onClick = onDelete
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
            ) {
                PrimaryButton(
                    text = "Open Conversations",
                    onClick = onOpen,
                    modifier = Modifier.weight(1f),
                    leadingIcon = AppIcons.Command
                )
                if (!item.isActive) {
                    OutlinedButton(
                        text = "Set Active",
                        onClick = onSelectActive
                    )
                }
            }
        }
    }
}

@ThemePreviews
@Composable
fun WorkspaceListScreenPreview() {
    AppTheme {
        WorkspaceListScreen(
            state = WorkspaceUiState(
                hasStoragePermission = true,
                defaultSharedDir = "/storage/emulated/0/Projects",
                activeWorkspace = Workspace(
                    id = "ws_1",
                    name = "ai-development-agent",
                    hostPath = "/storage/emulated/0/Projects/ai-development-agent",
                    guestPath = "/workspace"
                ),
                workspaces = listOf(
                    WorkspaceItemUiState(
                        id = "ws_1",
                        name = "ai-development-agent",
                        hostPath = "/storage/emulated/0/Projects/ai-development-agent",
                        guestPath = "/workspace",
                        isActive = true,
                        conversationCount = 3
                    ),
                    WorkspaceItemUiState(
                        id = "ws_2",
                        name = "web-dashboard",
                        hostPath = "/storage/emulated/0/Projects/web-dashboard",
                        guestPath = "/workspace",
                        isActive = false,
                        conversationCount = 1
                    )
                )
            ),
            onIntent = {},
            onNavigateBack = {},
            onOpenWorkspaceDetail = {},
            onOpenTerminal = { _, _ -> }
        )
    }
}
