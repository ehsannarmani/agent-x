package io.github.ehsannarmani.agentx.presentation.workspace.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.ehsannarmani.agentx.R
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.DestructiveButton
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.IconButton
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.PrimaryButton
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.SecondaryButton
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.TextButton
import io.github.ehsannarmani.agentx.core.designsystem.components.inputs.AppTextField
import io.github.ehsannarmani.agentx.core.designsystem.components.navigation.AppBottomSheet
import io.github.ehsannarmani.agentx.core.designsystem.components.navigation.AppToolbar
import io.github.ehsannarmani.agentx.core.designsystem.components.status.StatusBadge
import io.github.ehsannarmani.agentx.core.designsystem.components.status.StatusType
import io.github.ehsannarmani.agentx.core.designsystem.components.surfaces.AppCard
import io.github.ehsannarmani.agentx.core.designsystem.components.surfaces.SectionHeader
import io.github.ehsannarmani.agentx.core.designsystem.icons.AppIcons
import io.github.ehsannarmani.agentx.core.designsystem.preview.ThemePreviews
import io.github.ehsannarmani.agentx.core.utils.PathUtils
import io.github.ehsannarmani.agentx.core.designsystem.theme.AppTheme
import io.github.ehsannarmani.agentx.domain.workspace.model.Workspace
import io.github.ehsannarmani.agentx.presentation.workspace.model.WorkspaceIntent
import io.github.ehsannarmani.agentx.presentation.workspace.model.WorkspaceItemUiState
import io.github.ehsannarmani.agentx.presentation.workspace.model.WorkspaceUiState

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
                title = stringResource(R.string.workspaces_title),
                navigationIcon = if (onNavigateBack != null) AppIcons.ArrowLeft else null,
                onNavigationClick = onNavigateBack ?: {},
                navigationIconContentDescription = stringResource(R.string.back),
                actions = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            icon = AppIcons.Plus,
                            contentDescription = stringResource(R.string.workspaces_new_workspace),
                            onClick = {
                                newWorkspaceName = ""
                                directoryPickerLauncher.launch(null)
                            }
                        )
                        IconButton(
                            icon = AppIcons.Settings,
                            contentDescription = stringResource(R.string.settings_title),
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
            contentPadding = PaddingValues(horizontal = AppTheme.spacing.screenHorizontal, vertical = AppTheme.spacing.lg),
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
                                    contentDescription = stringResource(R.string.workspaces_permission_warning_title),
                                    tint = AppTheme.colors.warning
                                )
                                Text(
                                    text = stringResource(R.string.workspaces_permission_warning_title),
                                    style = AppTheme.typography.titleMedium,
                                    color = AppTheme.colors.textPrimary
                                )
                            }
                            Text(
                                text = stringResource(R.string.workspaces_permission_warning_desc),
                                style = AppTheme.typography.bodySmall,
                                color = AppTheme.colors.textSecondary
                            )
                            PrimaryButton(
                                text = stringResource(R.string.workspaces_grant_permission_btn),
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
                                text = stringResource(R.string.workspaces_empty_title),
                                style = AppTheme.typography.titleLarge,
                                color = AppTheme.colors.textPrimary
                            )
                            Text(
                                text = stringResource(R.string.workspaces_empty_desc),
                                style = AppTheme.typography.bodyMedium,
                                color = AppTheme.colors.textSecondary,
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            )
                            Spacer(modifier = Modifier.height(AppTheme.spacing.sm))
                            PrimaryButton(
                                text = stringResource(R.string.workspaces_choose_dir_btn),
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
                        title = stringResource(R.string.workspaces_section_projects_title),
                        subtitle = stringResource(R.string.workspaces_section_projects_subtitle)
                    )
                }

                items(
                    items = state.workspaces,
                    key = { it.id }
                ) { item ->
                    WorkspaceCard(
                        item = item,
                        modifier = Modifier.animateItem(
                            fadeInSpec = tween(durationMillis = 300),
                            fadeOutSpec = tween(durationMillis = 250),
                            placementSpec = spring(stiffness = Spring.StiffnessMediumLow)
                        ),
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

    // Create Workspace Bottom Sheet
    if (state.showCreateDialog) {
        AppBottomSheet(
            onDismissRequest = { onIntent(WorkspaceIntent.DismissCreateDialog) },
            title = stringResource(R.string.new_project_workspace),
            dismissButton = {
                TextButton(
                    text = stringResource(R.string.cancel),
                    onClick = { onIntent(WorkspaceIntent.DismissCreateDialog) }
                )
            },
            confirmButton = {
                PrimaryButton(
                    text = stringResource(R.string.create_and_open),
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
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)) {
                Text(
                    text = stringResource(R.string.new_project_workspace_desc),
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
                                    text = stringResource(R.string.project_directory),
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
                            text = stringResource(R.string.browse),
                            onClick = { directoryPickerLauncher.launch(null) }
                        )
                    }
                }

                AppTextField(
                    value = newWorkspaceName,
                    onValueChange = { newWorkspaceName = it },
                    label = stringResource(R.string.project_name),
                    placeholder = stringResource(R.string.project_name_placeholder)
                )
            }
        }
    }

    // Rename Workspace Bottom Sheet
    if (state.showRenameDialog && state.workspaceToActOn != null) {
        AppBottomSheet(
            onDismissRequest = { onIntent(WorkspaceIntent.DismissRenameDialog) },
            title = stringResource(R.string.rename_workspace),
            dismissButton = {
                TextButton(
                    text = stringResource(R.string.cancel),
                    onClick = { onIntent(WorkspaceIntent.DismissRenameDialog) }
                )
            },
            confirmButton = {
                PrimaryButton(
                    text = stringResource(R.string.save),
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
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)) {
                AppTextField(
                    value = renameWorkspaceName,
                    onValueChange = { renameWorkspaceName = it },
                    label = stringResource(R.string.workspace_name_label),
                    placeholder = state.workspaceToActOn.name
                )
            }
        }
    }

    // Delete Workspace Bottom Sheet
    if (state.showDeleteDialog && state.workspaceToActOn != null) {
        AppBottomSheet(
            onDismissRequest = { onIntent(WorkspaceIntent.DismissDeleteDialog) },
            title = stringResource(R.string.remove_workspace),
            dismissButton = {
                TextButton(
                    text = stringResource(R.string.cancel),
                    onClick = { onIntent(WorkspaceIntent.DismissDeleteDialog) }
                )
            },
            confirmButton = {
                DestructiveButton(
                    text = stringResource(R.string.remove),
                    onClick = {
                        onIntent(WorkspaceIntent.DeleteWorkspace(state.workspaceToActOn.id))
                    }
                )
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)) {
                Text(
                    text = stringResource(R.string.remove_workspace_confirm_desc, state.workspaceToActOn.name),
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colors.textSecondary
                )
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
        borderColor = AppTheme.colors.borderSubtle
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
                        tint = AppTheme.colors.primary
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
                    StatusBadge(
                        text = stringResource(R.string.workspaces_chats_count, item.conversationCount),
                        type = StatusType.Neutral
                    )
                    IconButton(
                        icon = AppIcons.Code,
                        contentDescription = stringResource(R.string.workspaces_rename),
                        onClick = onRename
                    )
                    IconButton(
                        icon = AppIcons.Trash,
                        contentDescription = stringResource(R.string.delete),
                        onClick = onDelete
                    )
                }
            }

            Text(
                text = PathUtils.formatDisplayPath(item.hostPath),
                style = AppTheme.typography.filePath,
                color = AppTheme.colors.textSecondary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs)
                ) {
                    Text(
                        text = stringResource(R.string.workspaces_open_agent),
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
