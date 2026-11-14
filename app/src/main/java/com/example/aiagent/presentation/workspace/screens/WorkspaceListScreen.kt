package com.example.aiagent.presentation.workspace.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.aiagent.core.designsystem.components.buttons.DestructiveButton
import com.example.aiagent.core.designsystem.components.buttons.IconButton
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
    onOpenWorkspace: (workspaceId: String) -> Unit,
    onOpenSettings: () -> Unit,
    onNavigateBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var newWorkspaceName by remember { mutableStateOf("") }
    var renameWorkspaceName by remember { mutableStateOf("") }

    val directoryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            onIntent(WorkspaceIntent.SelectDirectoryUri(uri.toString()))
        }
    }

    LaunchedEffect(state.proposedWorkspaceName) {
        if (state.proposedWorkspaceName.isNotBlank()) {
            newWorkspaceName = state.proposedWorkspaceName
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppTheme.colors.background,
        topBar = {
            AppToolbar(
                title = "Workspaces",
                navigationIcon = if (onNavigateBack != null) AppIcons.ArrowLeft else null,
                onNavigationClick = onNavigateBack ?: {},
                navigationIconContentDescription = "Back",
                actions = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            icon = AppIcons.Plus,
                            contentDescription = "New Workspace",
                            onClick = {
                                newWorkspaceName = ""
                                directoryPickerLauncher.launch(null)
                            }
                        )
                        IconButton(
                            icon = AppIcons.Settings,
                            contentDescription = "Settings",
                            onClick = onOpenSettings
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
            // 1. Storage Permission Alert if needed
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
                                text = "To bind project directories directly to the Linux PRoot environment at /workspace without copying or staging files, please grant All Files Access permission.",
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

            // 2. Workspaces List or Empty State
            if (state.workspaces.isEmpty()) {
                item(key = "empty_workspaces") {
                    AppCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = AppTheme.spacing.xl)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(AppTheme.spacing.xl),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)
                        ) {
                            Icon(
                                imageVector = AppIcons.Folder,
                                contentDescription = null,
                                tint = AppTheme.colors.primary,
                                modifier = Modifier.height(56.dp)
                            )
                            Text(
                                text = "No Workspaces Created Yet",
                                style = AppTheme.typography.titleLarge,
                                color = AppTheme.colors.textPrimary
                            )
                            Text(
                                text = "You haven't created any workspaces yet. To begin developing with the AI agent, create a workspace or select a project directory on your device.",
                                style = AppTheme.typography.bodyMedium,
                                color = AppTheme.colors.textSecondary,
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            )
                            Spacer(modifier = Modifier.height(AppTheme.spacing.sm))
                            PrimaryButton(
                                text = "Choose Project Directory",
                                onClick = {
                                    newWorkspaceName = ""
                                    directoryPickerLauncher.launch(null)
                                },
                                leadingIcon = AppIcons.Folder
                            )
                        }
                    }
                }
            } else {
                item(key = "header_projects") {
                    SectionHeader(
                        title = "Your Projects",
                        subtitle = "Select a workspace to open the AI developer agent"
                    )
                }

                items(
                    items = state.workspaces,
                    key = { it.id }
                ) { item ->
                    WorkspaceCard(
                        item = item,
                        onClick = { onOpenWorkspace(item.id) },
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
                        text = "Specify a name for your project and select its working directory from your device.",
                        style = AppTheme.typography.bodySmall,
                        color = AppTheme.colors.textSecondary
                    )

                    AppCard(
                        borderColor = AppTheme.colors.borderSubtle,
                        backgroundColor = AppTheme.colors.surfaceVariant
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(AppTheme.spacing.md),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
                            ) {
                                Icon(
                                    imageVector = AppIcons.Folder,
                                    contentDescription = null,
                                    tint = AppTheme.colors.primary
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Project Directory",
                                        style = AppTheme.typography.captionBold,
                                        color = AppTheme.colors.textSecondary
                                    )
                                    Text(
                                        text = state.selectedDirectoryPath ?: "${state.defaultSharedDir}/${newWorkspaceName.ifBlank { "my-project" }}",
                                        style = AppTheme.typography.filePath,
                                        color = AppTheme.colors.textPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(AppTheme.spacing.xs))
                            SecondaryButton(
                                text = "Browse",
                                onClick = { directoryPickerLauncher.launch(null) }
                            )
                        }
                    }

                    AppTextField(
                        value = newWorkspaceName,
                        onValueChange = { newWorkspaceName = it },
                        label = "Project Name",
                        placeholder = "my-awesome-app"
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
                            text = "Create & Open",
                            onClick = {
                                onIntent(
                                    WorkspaceIntent.CreateWorkspace(
                                        name = newWorkspaceName,
                                        hostPath = state.selectedDirectoryPath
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
                        text = "Are you sure you want to remove '${state.workspaceToActOn.name}' from your workspaces? Project files on your device storage will remain untouched.",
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
fun WorkspaceCard(
    item: WorkspaceItemUiState,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    AppCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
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
                    horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = AppIcons.Folder,
                        contentDescription = null,
                        tint = if (item.isActive) AppTheme.colors.primary else AppTheme.colors.textSecondary
                    )
                    Text(
                        text = item.name,
                        style = AppTheme.typography.titleMedium,
                        color = AppTheme.colors.textPrimary,
                        fontWeight = FontWeight.SemiBold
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
                Row(
                    horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PRoot mount:",
                        style = AppTheme.typography.caption,
                        color = AppTheme.colors.textTertiary
                    )
                    InlineCode(code = item.guestPath)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs)
                ) {
                    Text(
                        text = "Open Agent",
                        style = AppTheme.typography.labelMedium,
                        color = AppTheme.colors.primary,
                        fontWeight = FontWeight.Medium
                    )
                    Icon(
                        imageVector = AppIcons.ArrowRight,
                        contentDescription = null,
                        tint = AppTheme.colors.primary,
                        modifier = Modifier.height(16.dp)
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
                defaultSharedDir = "/storage/emulated/0/AI-Agent-Projects",
                workspaces = listOf(
                    WorkspaceItemUiState(
                        id = "ws_1",
                        name = "ai-development-agent",
                        hostPath = "/storage/emulated/0/AI-Agent-Projects/ai-development-agent",
                        guestPath = "/workspace",
                        isActive = true,
                        conversationCount = 3
                    ),
                    WorkspaceItemUiState(
                        id = "ws_2",
                        name = "web-dashboard",
                        hostPath = "/storage/emulated/0/AI-Agent-Projects/web-dashboard",
                        guestPath = "/workspace",
                        isActive = false,
                        conversationCount = 1
                    )
                )
            ),
            onIntent = {},
            onOpenWorkspace = {},
            onOpenSettings = {}
        )
    }
}
