package io.github.ehsannarmani.agentx.presentation.settings.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import io.github.ehsannarmani.agentx.R
import io.github.ehsannarmani.agentx.core.agent.context.DefaultModelCapabilityRegistry
import io.github.ehsannarmani.agentx.core.agent.context.formatContextWindow
import io.github.ehsannarmani.agentx.core.agent.context.parseContextWindow
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.DestructiveButton
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.IconButton
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.OutlinedButton
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.PrimaryButton
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.SecondaryButton
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.TextButton
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.InlineCode
import io.github.ehsannarmani.agentx.core.designsystem.components.inputs.AppTextField
import io.github.ehsannarmani.agentx.core.designsystem.components.navigation.AppBottomSheet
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    providerConfig: ProviderConfig?,
    currentApiKey: String = "",
    configuredModels: List<ModelInfo>,
    linuxRuntimeState: RuntimeState,
    hasStoragePermission: Boolean,
    hasNotificationPermission: Boolean = false,
    onUpdateProviderConnection: (baseUrl: String, apiKey: String, (Boolean, String?) -> Unit) -> Unit = { _, _, _ -> },
    onTestConnection: suspend (baseUrl: String, apiKey: String) -> ConnectionValidationResult = { _, _ -> ConnectionValidationResult.Failure("") },
    onDiscoverModels: suspend (baseUrl: String, apiKey: String) -> List<ModelInfo> = { _, _ -> emptyList() },
    onAddCustomModel: (modelId: String, contextWindow: Int?, (Boolean) -> Unit) -> Unit = { _, _, _ -> },
    onUpdateModelContextWindow: (modelId: String, contextWindow: Int) -> Unit = { _, _ -> },
    onRemoveModel: (modelId: String) -> Unit = {},
    onSaveModels: (List<ModelInfo>, () -> Unit) -> Unit = { _, _ -> },
    onReinstallRuntime: () -> Unit,
    onOpenStorageSettings: () -> Unit,
    onOpenNotificationSettings: () -> Unit = {},
    onUpdateNotificationPermission: (Boolean) -> Unit = {},
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showReinstallConfirmSheet by remember { mutableStateOf(false) }
    var showEditConnectionSheet by remember { mutableStateOf(false) }
    var showManageModelsSheet by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        onUpdateNotificationPermission(isGranted)
        if (!isGranted) {
            onOpenNotificationSettings()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppTheme.colors.background,
        topBar = {
            AppToolbar(
                title = stringResource(R.string.settings_title),
                navigationIcon = AppIcons.ArrowLeft,
                onNavigationClick = onNavigateBack,
                navigationIconContentDescription = stringResource(R.string.back)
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
            // 1. AI Provider Configuration Section
            item(key = "section_provider") {
                SectionHeader(
                    title = stringResource(R.string.settings_section_provider_title),
                    subtitle = stringResource(R.string.settings_section_provider_subtitle)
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
                                    text = providerConfig?.name ?: stringResource(R.string.settings_custom_provider),
                                    style = AppTheme.typography.titleMedium,
                                    color = AppTheme.colors.textPrimary
                                )
                            }
                            StatusBadge(
                                text = if (providerConfig != null) stringResource(R.string.settings_status_connected) else stringResource(R.string.settings_status_not_configured),
                                type = if (providerConfig != null) StatusType.Success else StatusType.Neutral
                            )
                        }

                        if (providerConfig != null) {
                            Text(
                                text = stringResource(R.string.settings_base_url_format, providerConfig.baseUrl),
                                style = AppTheme.typography.filePath,
                                color = AppTheme.colors.textSecondary
                            )
                        }

                        if (configuredModels.isNotEmpty()) {
                            Text(
                                text = stringResource(R.string.settings_configured_models_count, configuredModels.size),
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
                                        text = stringResource(R.string.settings_more_models, configuredModels.size - 4),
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
                                text = stringResource(R.string.settings_edit_connection),
                                onClick = { showEditConnectionSheet = true },
                                leadingIcon = AppIcons.Settings,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                text = stringResource(R.string.settings_manage_models),
                                onClick = { showManageModelsSheet = true },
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
                    title = stringResource(R.string.settings_section_linux_title),
                    subtitle = stringResource(R.string.settings_section_linux_subtitle)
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
                                    text = stringResource(R.string.settings_linux_debian_title),
                                    style = AppTheme.typography.titleMedium,
                                    color = AppTheme.colors.textPrimary
                                )
                            }

                            val (statusText, statusType) = when (linuxRuntimeState) {
                                is RuntimeState.Ready -> stringResource(R.string.ready) to StatusType.Success
                                is RuntimeState.Bootstrapping -> stringResource(R.string.settings_status_installing) to StatusType.Accent
                                is RuntimeState.Error -> stringResource(R.string.error) to StatusType.Error
                                else -> stringResource(R.string.settings_status_not_installed) to StatusType.Neutral
                            }
                            StatusBadge(text = statusText, type = statusType)
                        }

                        Text(
                            text = stringResource(R.string.settings_linux_description),
                            style = AppTheme.typography.bodySmall,
                            color = AppTheme.colors.textSecondary
                        )

                        if (linuxRuntimeState is RuntimeState.Bootstrapping) {
                            BootstrapProgressContent(state = linuxRuntimeState.state)
                        } else {
                            OutlinedButton(
                                text = stringResource(R.string.settings_reinstall_button),
                                onClick = { showReinstallConfirmSheet = true },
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
                    title = stringResource(R.string.settings_section_storage_title),
                    subtitle = stringResource(R.string.settings_section_storage_subtitle)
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
                                    text = stringResource(R.string.settings_all_files_access),
                                    style = AppTheme.typography.titleMedium,
                                    color = AppTheme.colors.textPrimary
                                )
                            }
                            StatusBadge(
                                text = if (hasStoragePermission) stringResource(R.string.settings_status_authorized) else stringResource(R.string.settings_status_denied),
                                type = if (hasStoragePermission) StatusType.Success else StatusType.Warning
                            )
                        }

                        Text(
                            text = stringResource(R.string.settings_storage_description),
                            style = AppTheme.typography.bodySmall,
                            color = AppTheme.colors.textSecondary
                        )

                        if (!hasStoragePermission) {
                            PrimaryButton(
                                text = stringResource(R.string.settings_authorize_storage_button),
                                onClick = onOpenStorageSettings,
                                leadingIcon = AppIcons.Check,
                                fullWidth = true
                            )
                        }
                    }
                }
            }

            // 4. Notifications Section
            item(key = "section_notifications") {
                SectionHeader(
                    title = stringResource(R.string.settings_section_notifications_title),
                    subtitle = stringResource(R.string.settings_section_notifications_subtitle)
                )
            }

            item(key = "card_notifications") {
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
                                    imageVector = AppIcons.Info,
                                    contentDescription = null,
                                    tint = AppTheme.colors.primary
                                )
                                Text(
                                    text = stringResource(R.string.settings_notifications_title),
                                    style = AppTheme.typography.titleMedium,
                                    color = AppTheme.colors.textPrimary
                                )
                            }
                            StatusBadge(
                                text = if (hasNotificationPermission) stringResource(R.string.settings_status_authorized) else stringResource(R.string.settings_status_denied),
                                type = if (hasNotificationPermission) StatusType.Success else StatusType.Warning
                            )
                        }

                        Text(
                            text = stringResource(R.string.settings_notifications_description),
                            style = AppTheme.typography.bodySmall,
                            color = AppTheme.colors.textSecondary
                        )

                        if (!hasNotificationPermission) {
                            PrimaryButton(
                                text = stringResource(R.string.settings_authorize_notifications_button),
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onOpenNotificationSettings()
                                    }
                                },
                                leadingIcon = AppIcons.Check,
                                fullWidth = true
                            )
                        }
                    }
                }
            }
        }
    }

    // Bottom Sheet 1: Reinstall Environment Confirmation Warning Sheet
    if (showReinstallConfirmSheet) {
        AppBottomSheet(
            onDismissRequest = { showReinstallConfirmSheet = false },
            title = stringResource(R.string.settings_reinstall_confirm_title),
            dismissButton = {
                OutlinedButton(
                    text = stringResource(R.string.cancel),
                    onClick = { showReinstallConfirmSheet = false }
                )
            },
            confirmButton = {
                DestructiveButton(
                    text = stringResource(R.string.settings_reinstall_confirm_button),
                    onClick = {
                        showReinstallConfirmSheet = false
                        onReinstallRuntime()
                    }
                )
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)) {
                Text(
                    text = stringResource(R.string.settings_reinstall_confirm_message),
                    style = AppTheme.typography.titleSmall,
                    color = AppTheme.colors.textPrimary
                )
                Text(
                    text = stringResource(R.string.settings_reinstall_confirm_details),
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colors.textSecondary
                )
            }
        }
    }

    // Bottom Sheet 2: Edit Provider Connection Sheet
    if (showEditConnectionSheet) {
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

        AppBottomSheet(
            onDismissRequest = { showEditConnectionSheet = false },
            title = stringResource(R.string.settings_edit_connection_title),
            dismissButton = {
                OutlinedButton(
                    text = stringResource(R.string.cancel),
                    onClick = { showEditConnectionSheet = false }
                )
            },
            confirmButton = {
                PrimaryButton(
                    text = if (isSaving) stringResource(R.string.saving) else stringResource(R.string.save_changes),
                    onClick = {
                        isSaving = true
                        errorMessage = null
                        onUpdateProviderConnection(editBaseUrl, editApiKey) { success, err ->
                            isSaving = false
                            if (success) {
                                showEditConnectionSheet = false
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
                    label = stringResource(R.string.settings_field_base_url),
                    placeholder = stringResource(R.string.settings_field_base_url_placeholder)
                )

                AppTextField(
                    value = editApiKey,
                    onValueChange = {
                        editApiKey = it
                        testResult = null
                    },
                    label = stringResource(R.string.settings_field_api_key_optional),
                    placeholder = stringResource(R.string.settings_field_api_key_placeholder),
                    helperText = stringResource(R.string.settings_field_api_key_helper),
                    visualTransformation = if (isKeyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(
                            icon = if (isKeyVisible) AppIcons.EyeOff else AppIcons.Eye,
                            contentDescription = if (isKeyVisible) stringResource(R.string.settings_desc_hide_key) else stringResource(R.string.settings_desc_show_key),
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
                    text = if (isTesting) stringResource(R.string.settings_btn_testing_connection) else stringResource(R.string.settings_btn_test_connection),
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

    // Bottom Sheet 3: Manage Configured Models Sheet
    val modelRegistry = remember { DefaultModelCapabilityRegistry() }
    var editingModel by remember { mutableStateOf<ModelInfo?>(null) }
    var editContextWindowText by remember { mutableStateOf("") }

    if (showManageModelsSheet) {
        var newModelInput by remember { mutableStateOf("") }
        var newModelContextWindowInput by remember { mutableStateOf("") }
        var isDiscovering by remember { mutableStateOf(false) }
        var discoveredModels by remember { mutableStateOf<List<ModelInfo>?>(null) }
        val scope = rememberCoroutineScope()

        AppBottomSheet(
            onDismissRequest = { showManageModelsSheet = false },
            title = stringResource(R.string.settings_manage_models_title),
            confirmButton = {
                PrimaryButton(
                    text = stringResource(R.string.done),
                    onClick = { showManageModelsSheet = false }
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
                    text = stringResource(R.string.settings_active_models_count, configuredModels.size),
                    style = AppTheme.typography.titleSmall,
                    color = AppTheme.colors.textPrimary
                )

                if (configuredModels.isEmpty()) {
                    Text(
                        text = stringResource(R.string.settings_no_models_configured),
                        style = AppTheme.typography.bodySmall,
                        color = AppTheme.colors.textTertiary
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        configuredModels.forEach { model ->
                            val effectiveWindow = model.contextWindow ?: modelRegistry.detectDefaultContextWindow(model.id)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(AppTheme.colors.surfaceElevated, AppTheme.shapes.small)
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = model.id,
                                        style = AppTheme.typography.inlineCode,
                                        color = AppTheme.colors.primaryLight
                                    )
                                    Row(
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .clickable {
                                                editingModel = model
                                                editContextWindowText = formatContextWindow(effectiveWindow)
                                            },
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.settings_context_window_badge, formatContextWindow(effectiveWindow)) +
                                                    if (model.contextWindow != null) " (custom)" else " (default)",
                                            style = AppTheme.typography.caption,
                                            color = if (model.contextWindow != null) AppTheme.colors.primary else AppTheme.colors.textTertiary
                                        )
                                        Icon(
                                            imageVector = AppIcons.Settings,
                                            contentDescription = stringResource(R.string.settings_edit_context_window),
                                            tint = AppTheme.colors.textTertiary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    icon = AppIcons.Close,
                                    contentDescription = stringResource(R.string.settings_desc_remove_model),
                                    onClick = { onRemoveModel(model.id) },
                                    size = 24.dp
                                )
                            }
                        }
                    }
                }

                AppDivider()

                // Add Custom Model Section
                val autoDetectedWindow = remember(newModelInput) {
                    if (newModelInput.isNotBlank()) modelRegistry.detectDefaultContextWindow(newModelInput) else null
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AppTheme.colors.surfaceElevated.copy(alpha = 0.5f), AppTheme.shapes.medium)
                        .padding(AppTheme.spacing.md),
                    verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)
                ) {
                    Text(
                        text = stringResource(R.string.settings_add_custom_model_title),
                        style = AppTheme.typography.titleSmall,
                        color = AppTheme.colors.textPrimary
                    )

                    AppTextField(
                        value = newModelInput,
                        onValueChange = { newModelInput = it },
                        label = stringResource(R.string.settings_field_model_id_label),
                        placeholder = stringResource(R.string.settings_add_model_placeholder),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    AppTextField(
                        value = newModelContextWindowInput,
                        onValueChange = { newModelContextWindowInput = it },
                        label = stringResource(R.string.settings_field_context_window_label),
                        placeholder = if (autoDetectedWindow != null) {
                            stringResource(R.string.settings_auto_detected_badge, formatContextWindow(autoDetectedWindow))
                        } else {
                            "e.g. 1M, 2M, 128k, 64k"
                        },
                        helperText = if (autoDetectedWindow != null) {
                            stringResource(R.string.settings_field_context_window_auto_helper, formatContextWindow(autoDetectedWindow))
                        } else {
                            stringResource(R.string.settings_field_context_window_helper)
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    PrimaryButton(
                        text = stringResource(R.string.settings_btn_add_model),
                        leadingIcon = AppIcons.Plus,
                        onClick = {
                            if (newModelInput.isNotBlank()) {
                                val parsedWindow = parseContextWindow(newModelContextWindowInput) ?: autoDetectedWindow
                                onAddCustomModel(newModelInput, parsedWindow) {
                                    newModelInput = ""
                                    newModelContextWindowInput = ""
                                }
                            }
                        },
                        enabled = newModelInput.isNotBlank(),
                        fullWidth = true
                    )
                }

                AppDivider()

                // Fetch from Server
                SecondaryButton(
                    text = if (isDiscovering) stringResource(R.string.settings_btn_fetching_models) else stringResource(R.string.settings_btn_fetch_from_endpoint),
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
                        text = stringResource(R.string.settings_discovered_on_server_count, models.size),
                        style = AppTheme.typography.labelMedium,
                        color = AppTheme.colors.textSecondary
                    )
                    if (models.isEmpty()) {
                        Text(
                            text = stringResource(R.string.settings_no_models_returned),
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
                                                val detectedWin = dModel.contextWindow ?: modelRegistry.detectDefaultContextWindow(dModel.id)
                                                onAddCustomModel(dModel.id, detectedWin) {}
                                            }
                                        }
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        val win = dModel.contextWindow ?: modelRegistry.detectDefaultContextWindow(dModel.id)
                                        Text(
                                            text = dModel.id,
                                            style = AppTheme.typography.bodySmall,
                                            color = if (isConfigured) AppTheme.colors.primary else AppTheme.colors.textPrimary
                                        )
                                        Text(
                                            text = formatContextWindow(win) + " tokens",
                                            style = AppTheme.typography.caption,
                                            color = AppTheme.colors.textTertiary
                                        )
                                    }
                                    StatusBadge(
                                        text = if (isConfigured) stringResource(R.string.settings_status_added) else stringResource(R.string.settings_btn_add_chip),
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

    if (editingModel != null) {
        val model = editingModel!!
        val currentTokens = model.contextWindow ?: modelRegistry.detectDefaultContextWindow(model.id)
        DialogContainer(
            onDismissRequest = { editingModel = null },
            title = stringResource(R.string.settings_edit_context_window),
            confirmButton = {
                PrimaryButton(
                    text = stringResource(R.string.save),
                    onClick = {
                        val parsed = parseContextWindow(editContextWindowText)
                        if (parsed != null && parsed > 0) {
                            onUpdateModelContextWindow(model.id, parsed)
                        }
                        editingModel = null
                    },
                    enabled = parseContextWindow(editContextWindowText) != null
                )
            },
            dismissButton = {
                TextButton(
                    text = stringResource(R.string.cancel),
                    onClick = { editingModel = null }
                )
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)) {
                Text(
                    text = model.id,
                    style = AppTheme.typography.code,
                    color = AppTheme.colors.primaryLight
                )
                Text(
                    text = stringResource(R.string.settings_context_window_title, model.id),
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colors.textSecondary
                )
                AppTextField(
                    value = editContextWindowText,
                    onValueChange = { editContextWindowText = it },
                    placeholder = formatContextWindow(currentTokens),
                    singleLine = true
                )
                Text(
                    text = "e.g. 1M, 2M, 128k, 32768, 1000000",
                    style = AppTheme.typography.caption,
                    color = AppTheme.colors.textTertiary
                )
            }
        }
    }
}
