package io.github.ehsannarmani.agentx.presentation.settings.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.DestructiveButton
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.IconButton
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.OutlinedButton
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.PrimaryButton
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.SecondaryButton
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.InlineCode
import io.github.ehsannarmani.agentx.core.designsystem.components.inputs.AppTextField
import io.github.ehsannarmani.agentx.core.designsystem.components.navigation.AppToolbar
import io.github.ehsannarmani.agentx.core.designsystem.components.navigation.DialogContainer
import io.github.ehsannarmani.agentx.core.designsystem.components.status.StatusBadge
import io.github.ehsannarmani.agentx.core.designsystem.components.status.StatusType
import io.github.ehsannarmani.agentx.core.designsystem.components.surfaces.AppCard
import io.github.ehsannarmani.agentx.core.designsystem.components.surfaces.AppDivider
import io.github.ehsannarmani.agentx.core.designsystem.components.surfaces.SectionHeader
import io.github.ehsannarmani.agentx.core.designsystem.icons.AppIcons
import io.github.ehsannarmani.agentx.core.designsystem.preview.ThemePreviews
import io.github.ehsannarmani.agentx.core.designsystem.theme.AppTheme
import io.github.ehsannarmani.agentx.core.linux.manager.RuntimeState
import io.github.ehsannarmani.agentx.domain.provider.model.ConnectionValidationResult
import io.github.ehsannarmani.agentx.domain.provider.model.ModelInfo
import io.github.ehsannarmani.agentx.domain.provider.model.ProviderConfig
import io.github.ehsannarmani.agentx.presentation.terminal.components.BootstrapProgressContent
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    providerConfig: ProviderConfig?,
    currentApiKey: String = "",
    configuredModels: List<ModelInfo>,
    linuxRuntimeState: RuntimeState,
    hasStoragePermission: Boolean,
    onUpdateProviderConnection: (baseUrl: String, apiKey: String, (Boolean, String?) -> Unit) -> Unit = { _, _, _ -> },
    onTestConnection: suspend (baseUrl: String, apiKey: String) -> ConnectionValidationResult = { _, _ -> ConnectionValidationResult.Failure("") },
    onDiscoverModels: suspend (baseUrl: String, apiKey: String) -> List<ModelInfo> = { _, _ -> emptyList() },
    onAddCustomModel: (modelId: String, (Boolean) -> Unit) -> Unit = { _, _ -> },
    onRemoveModel: (modelId: String) -> Unit = {},
    onSaveModels: (List<ModelInfo>, () -> Unit) -> Unit = { _, _ -> },
    onReinstallRuntime: () -> Unit,
    onOpenStorageSettings: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showReinstallConfirmDialog by remember { mutableStateOf(false) }
    var showEditConnectionDialog by remember { mutableStateOf(false) }
    var showManageModelsDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppTheme.colors.background,
        topBar = {
            AppToolbar(
                title = "Settings",
                navigationIcon = AppIcons.ArrowLeft,
                onNavigationClick = onNavigateBack,
                navigationIconContentDescription = "Back"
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
            // 1. AI Provider Configuration Section
            item(key = "section_provider") {
                SectionHeader(
                    title = "AI Provider & Models",
                    subtitle = "Configured inference endpoint and active models"
                )
            }

            item(key = "card_provider") {
                AppCard(modifier = Modifier.fillMaxWidth()) {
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
                                    imageVector = AppIcons.Server,
                                    contentDescription = null,
                                    tint = AppTheme.colors.primary
                                )
                                Text(
                                    text = providerConfig?.name ?: "Custom Provider",
                                    style = AppTheme.typography.titleMedium,
                                    color = AppTheme.colors.textPrimary
                                )
                            }
                            StatusBadge(
                                text = if (providerConfig != null) "Connected" else "Not Configured",
                                type = if (providerConfig != null) StatusType.Success else StatusType.Neutral
                            )
                        }

                        if (providerConfig != null) {
                            Text(
                                text = "Base URL: ${providerConfig.baseUrl}",
                                style = AppTheme.typography.filePath,
                                color = AppTheme.colors.textSecondary
                            )
                        }

                        if (configuredModels.isNotEmpty()) {
                            Text(
                                text = "Configured Models (${configuredModels.size}):",
                                style = AppTheme.typography.caption,
                                color = AppTheme.colors.textTertiary
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                configuredModels.take(4).forEach { model ->
                                    InlineCode(code = model.id)
                                }
                                if (configuredModels.size > 4) {
                                    Text(
                                        text = "+${configuredModels.size - 4} more",
                                        style = AppTheme.typography.caption,
                                        color = AppTheme.colors.textTertiary,
                                        modifier = Modifier.padding(top = 3.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
                        ) {
                            SecondaryButton(
                                text = "Edit Connection",
                                onClick = { showEditConnectionDialog = true },
                                leadingIcon = AppIcons.Settings,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                text = "Manage Models",
                                onClick = { showManageModelsDialog = true },
                                leadingIcon = AppIcons.Code,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 2. Linux Runtime Userspace Section
            item(key = "section_linux") {
                SectionHeader(
                    title = "Linux Userspace Environment",
                    subtitle = "Debian PRoot container execution runtime"
                )
            }

            item(key = "card_linux") {
                AppCard(modifier = Modifier.fillMaxWidth()) {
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
                                    imageVector = AppIcons.Terminal,
                                    contentDescription = null,
                                    tint = AppTheme.colors.primary
                                )
                                Text(
                                    text = "Debian 12 (Bookworm)",
                                    style = AppTheme.typography.titleMedium,
                                    color = AppTheme.colors.textPrimary
                                )
                            }

                            val (statusText, statusType) = when (linuxRuntimeState) {
                                is RuntimeState.Ready -> "Ready" to StatusType.Success
                                is RuntimeState.Bootstrapping -> "Installing" to StatusType.Accent
                                is RuntimeState.Error -> "Error" to StatusType.Error
                                else -> "Not Installed" to StatusType.Neutral
                            }
                            StatusBadge(text = statusText, type = statusType)
                        }

                        Text(
                            text = "Self-contained PRoot Linux userspace running directly on Android without root access. Used by the agent for file tools, package installations, and bash commands.",
                            style = AppTheme.typography.bodySmall,
                            color = AppTheme.colors.textSecondary
                        )

                        if (linuxRuntimeState is RuntimeState.Bootstrapping) {
                            BootstrapProgressContent(state = linuxRuntimeState.state)
                        } else {
                            OutlinedButton(
                                text = "Reinstall / Reset Environment",
                                onClick = { showReinstallConfirmDialog = true },
                                leadingIcon = AppIcons.Refresh,
                                fullWidth = true
                            )
                        }
                    }
                }
            }

            // 3. Storage Permissions Section
            item(key = "section_storage") {
                SectionHeader(
                    title = "Device Storage & Scoped Access",
                    subtitle = "Host filesystem boundary for project workspaces"
                )
            }

            item(key = "card_storage") {
                AppCard(modifier = Modifier.fillMaxWidth()) {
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
                                    text = "All Files Access",
                                    style = AppTheme.typography.titleMedium,
                                    color = AppTheme.colors.textPrimary
                                )
                            }
                            StatusBadge(
                                text = if (hasStoragePermission) "Authorized" else "Denied",
                                type = if (hasStoragePermission) StatusType.Success else StatusType.Warning
                            )
                        }

                        Text(
                            text = "Project directory bind mounts require All Files Access so that file changes are live and shared directly between PRoot and Android.",
                            style = AppTheme.typography.bodySmall,
                            color = AppTheme.colors.textSecondary
                        )

                        if (!hasStoragePermission) {
                            PrimaryButton(
                                text = "Authorize Storage Access",
                                onClick = onOpenStorageSettings,
                                leadingIcon = AppIcons.Check,
                                fullWidth = true
                            )
                        }
                    }
                }
            }
        }
    }

    // Dialog 1: Reinstall Environment Confirmation Warning Dialog
    if (showReinstallConfirmDialog) {
        DialogContainer(
            onDismissRequest = { showReinstallConfirmDialog = false },
            title = "Reinstall Linux Environment",
            dismissButton = {
                OutlinedButton(
                    text = "Cancel",
                    onClick = { showReinstallConfirmDialog = false }
                )
            },
            confirmButton = {
                DestructiveButton(
                    text = "Yes, Reinstall",
                    onClick = {
                        showReinstallConfirmDialog = false
                        onReinstallRuntime()
                    }
                )
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)) {
                Text(
                    text = "Are you sure you want to reinstall the Linux environment?",
                    style = AppTheme.typography.titleSmall,
                    color = AppTheme.colors.textPrimary
                )
                Text(
                    text = "• All packages and tools installed via apt (such as git, python, gh, etc.) will be deleted and reset to factory defaults.\n• Your project workspaces will remain preserved.",
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colors.textSecondary
                )
            }
        }
    }

    // Dialog 2: Edit Provider Connection Dialog
    if (showEditConnectionDialog) {
        var editBaseUrl by remember(providerConfig) {
            mutableStateOf(providerConfig?.baseUrl ?: "https://api.openai.com/v1")
        }
        var editApiKey by remember(currentApiKey) {
            mutableStateOf(currentApiKey)
        }
        var isKeyVisible by remember { mutableStateOf(false) }
        var isTesting by remember { mutableStateOf(false) }
        var isSaving by remember { mutableStateOf(false) }
        var testResult by remember { mutableStateOf<ConnectionValidationResult?>(null) }
        var errorMessage by remember { mutableStateOf<String?>(null) }
        val scope = rememberCoroutineScope()

        DialogContainer(
            onDismissRequest = { showEditConnectionDialog = false },
            title = "Edit Provider Connection",
            dismissButton = {
                OutlinedButton(
                    text = "Cancel",
                    onClick = { showEditConnectionDialog = false }
                )
            },
            confirmButton = {
                PrimaryButton(
                    text = if (isSaving) "Saving..." else "Save Changes",
                    onClick = {
                        isSaving = true
                        errorMessage = null
                        onUpdateProviderConnection(editBaseUrl, editApiKey) { success, err ->
                            isSaving = false
                            if (success) {
                                showEditConnectionDialog = false
                            } else {
                                errorMessage = err
                            }
                        }
                    },
                    enabled = !isSaving && editBaseUrl.isNotBlank()
                )
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)) {
                AppTextField(
                    value = editBaseUrl,
                    onValueChange = {
                        editBaseUrl = it
                        errorMessage = null
                        testResult = null
                    },
                    label = "Base URL",
                    placeholder = "https://api.openai.com/v1"
                )

                AppTextField(
                    value = editApiKey,
                    onValueChange = {
                        editApiKey = it
                        testResult = null
                    },
                    label = "API Key (Optional)",
                    placeholder = "Optional — leave empty for local models",
                    helperText = "Encrypted in Android Keystore. Leave empty for local servers (e.g. Ollama).",
                    visualTransformation = if (isKeyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(
                            icon = if (isKeyVisible) AppIcons.EyeOff else AppIcons.Eye,
                            contentDescription = if (isKeyVisible) "Hide key" else "Show key",
                            onClick = { isKeyVisible = !isKeyVisible },
                            size = 28.dp
                        )
                    }
                )

                if (errorMessage != null) {
                    Text(
                        text = errorMessage ?: "",
                        style = AppTheme.typography.caption,
                        color = AppTheme.colors.error
                    )
                }

                if (testResult != null) {
                    when (val res = testResult!!) {
                        is ConnectionValidationResult.Success -> {
                            StatusBadge(
                                text = res.message,
                                type = StatusType.Success
                            )
                        }
                        is ConnectionValidationResult.Failure -> {
                            StatusBadge(
                                text = res.errorMessage,
                                type = StatusType.Error
                            )
                        }
                    }
                }

                SecondaryButton(
                    text = if (isTesting) "Testing Connection..." else "Test Connection",
                    onClick = {
                        isTesting = true
                        errorMessage = null
                        scope.launch {
                            val result = onTestConnection(editBaseUrl, editApiKey)
                            testResult = result
                            isTesting = false
                        }
                    },
                    enabled = !isTesting && editBaseUrl.isNotBlank(),
                    leadingIcon = AppIcons.Refresh,
                    fullWidth = true
                )
            }
        }
    }

    // Dialog 3: Manage Configured Models Dialog
    if (showManageModelsDialog) {
        var newModelInput by remember { mutableStateOf("") }
        var isDiscovering by remember { mutableStateOf(false) }
        var discoveredModels by remember { mutableStateOf<List<ModelInfo>?>(null) }
        val scope = rememberCoroutineScope()

        DialogContainer(
            onDismissRequest = { showManageModelsDialog = false },
            title = "Manage Configured Models",
            confirmButton = {
                PrimaryButton(
                    text = "Done",
                    onClick = { showManageModelsDialog = false }
                )
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)
            ) {
                Text(
                    text = "Active Models (${configuredModels.size}):",
                    style = AppTheme.typography.titleSmall,
                    color = AppTheme.colors.textPrimary
                )

                if (configuredModels.isEmpty()) {
                    Text(
                        text = "No models configured yet. Add one below or fetch from server.",
                        style = AppTheme.typography.bodySmall,
                        color = AppTheme.colors.textTertiary
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        configuredModels.forEach { model ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(AppTheme.colors.surfaceElevated, AppTheme.shapes.small)
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = model.id,
                                    style = AppTheme.typography.inlineCode,
                                    color = AppTheme.colors.accentCyan,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    icon = AppIcons.Close,
                                    contentDescription = "Remove model",
                                    onClick = { onRemoveModel(model.id) },
                                    size = 24.dp
                                )
                            }
                        }
                    }
                }

                // Add Custom Model Input
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppTextField(
                        value = newModelInput,
                        onValueChange = { newModelInput = it },
                        placeholder = "e.g. gpt-4o, llama3:8b",
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    PrimaryButton(
                        text = "Add",
                        onClick = {
                            if (newModelInput.isNotBlank()) {
                                onAddCustomModel(newModelInput) {
                                    newModelInput = ""
                                }
                            }
                        },
                        enabled = newModelInput.isNotBlank()
                    )
                }

                AppDivider()

                // Fetch from Server
                SecondaryButton(
                    text = if (isDiscovering) "Fetching Models..." else "Fetch from Endpoint",
                    onClick = {
                        isDiscovering = true
                        scope.launch {
                            val models = onDiscoverModels(providerConfig?.baseUrl ?: "", currentApiKey)
                            discoveredModels = models
                            isDiscovering = false
                        }
                    },
                    enabled = !isDiscovering && providerConfig != null,
                    leadingIcon = AppIcons.Search,
                    fullWidth = true
                )

                if (discoveredModels != null) {
                    val models = discoveredModels!!
                    Text(
                        text = "Discovered on Server (${models.size}):",
                        style = AppTheme.typography.labelMedium,
                        color = AppTheme.colors.textSecondary
                    )
                    if (models.isEmpty()) {
                        Text(
                            text = "No models returned by endpoint.",
                            style = AppTheme.typography.caption,
                            color = AppTheme.colors.textTertiary
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            models.take(20).forEach { dModel ->
                                val isConfigured = configuredModels.any { it.id == dModel.id }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (isConfigured) {
                                                onRemoveModel(dModel.id)
                                            } else {
                                                onAddCustomModel(dModel.id) {}
                                            }
                                        }
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = dModel.id,
                                        style = AppTheme.typography.bodySmall,
                                        color = if (isConfigured) AppTheme.colors.accentCyan else AppTheme.colors.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatusBadge(
                                        text = if (isConfigured) "Added" else "+ Add",
                                        type = if (isConfigured) StatusType.Success else StatusType.Neutral
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
