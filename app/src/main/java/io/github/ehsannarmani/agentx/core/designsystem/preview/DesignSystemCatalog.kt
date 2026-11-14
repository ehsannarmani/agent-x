package io.github.ehsannarmani.agentx.core.designsystem.preview

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.ehsannarmani.agentx.core.designsystem.color.LightAppColors
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.ButtonSize
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.DestructiveButton
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.IconButton
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.OutlinedButton
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.PrimaryButton
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.SecondaryButton
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.TextButton
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.TonalIconButton
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.CodeBlock
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.FileTypeIcon
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.IndicatorState
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.InlineCode
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.StatusIndicator
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.TerminalLine
import io.github.ehsannarmani.agentx.core.designsystem.components.inputs.AppTextField
import io.github.ehsannarmani.agentx.core.designsystem.components.inputs.MultilineTextField
import io.github.ehsannarmani.agentx.core.designsystem.components.inputs.PasswordTextField
import io.github.ehsannarmani.agentx.core.designsystem.components.inputs.SearchTextField
import io.github.ehsannarmani.agentx.core.designsystem.components.navigation.AppToolbar
import io.github.ehsannarmani.agentx.core.designsystem.components.status.EmptyState
import io.github.ehsannarmani.agentx.core.designsystem.components.status.ErrorState
import io.github.ehsannarmani.agentx.core.designsystem.components.status.ProgressIndicator
import io.github.ehsannarmani.agentx.core.designsystem.components.status.StatusBadge
import io.github.ehsannarmani.agentx.core.designsystem.components.status.StatusChip
import io.github.ehsannarmani.agentx.core.designsystem.components.status.StatusType
import io.github.ehsannarmani.agentx.core.designsystem.components.status.SuccessState
import io.github.ehsannarmani.agentx.core.designsystem.components.surfaces.AppCard
import io.github.ehsannarmani.agentx.core.designsystem.components.surfaces.AppDivider
import io.github.ehsannarmani.agentx.core.designsystem.components.surfaces.ElevatedSurface
import io.github.ehsannarmani.agentx.core.designsystem.components.surfaces.OutlinedSurface
import io.github.ehsannarmani.agentx.core.designsystem.components.surfaces.SectionHeader
import io.github.ehsannarmani.agentx.core.designsystem.icons.AppIcons
import io.github.ehsannarmani.agentx.core.designsystem.theme.AppTheme

/**
 * Visual design system catalog showcasing all components, tokens, and states.
 * Used for development inspection and design consistency verification.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DesignSystemCatalog(modifier: Modifier = Modifier) {
    var searchQuery by remember { mutableStateOf("") }
    var inputVal by remember { mutableStateOf("ai-agent-v1") }
    var passwordVal by remember { mutableStateOf("anthropic_key_secret") }
    var multilineVal by remember { mutableStateOf("tasks {\n  register(\"verifyArchitecture\") {\n    dependsOn(test)\n  }\n}") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppTheme.colors.background)
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
    ) {
        // App Toolbar Preview
        AppToolbar(
            title = "Design System Catalog",
            navigationIcon = AppIcons.Terminal,
            navigationIconContentDescription = "Developer Shell",
            actions = {
                IconButton(icon = AppIcons.Search, contentDescription = "Search", onClick = {})
                IconButton(icon = AppIcons.Settings, contentDescription = "Settings", onClick = {})
            }
        )

        Column(
            modifier = Modifier.padding(AppTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.xxl)
        ) {
            // -------------------------------------------------------------
            // Section 1: Color Palette Tokens
            // -------------------------------------------------------------
            SectionHeader(
                title = "Color Tokens",
                subtitle = "Semantic palette tokens adhering to brand guidelines"
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
            ) {
                ColorSwatch("Primary", AppTheme.colors.primary)
                ColorSwatch("Primary Dark", AppTheme.colors.primaryDark)
                ColorSwatch("Primary Light", AppTheme.colors.primaryLight)
                ColorSwatch("Secondary", AppTheme.colors.secondary)
                ColorSwatch("Accent Cyan", AppTheme.colors.accentCyan)
                ColorSwatch("Success", AppTheme.colors.success)
                ColorSwatch("Warning", AppTheme.colors.warning)
                ColorSwatch("Error", AppTheme.colors.error)
                ColorSwatch("Info", AppTheme.colors.info)
                ColorSwatch("Surface", AppTheme.colors.surface)
                ColorSwatch("Surface Elev", AppTheme.colors.surfaceElevated)
                ColorSwatch("Border", AppTheme.colors.border)
            }

            AppDivider()

            // -------------------------------------------------------------
            // Section 2: Typography Scale
            // -------------------------------------------------------------
            SectionHeader(
                title = "Typography Scale",
                subtitle = "High-legibility sans-serif and technical monospace"
            )

            AppCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = "Display Large (32sp Bold)", style = AppTheme.typography.displayLarge, color = AppTheme.colors.textPrimary)
                    Text(text = "Headline Large (24sp SemiBold)", style = AppTheme.typography.headlineLarge, color = AppTheme.colors.textPrimary)
                    Text(text = "Title Large (18sp SemiBold)", style = AppTheme.typography.titleLarge, color = AppTheme.colors.textPrimary)
                    Text(text = "Body Large (16sp Regular)", style = AppTheme.typography.bodyLarge, color = AppTheme.colors.textSecondary)
                    Text(text = "Body Medium (14sp Regular)", style = AppTheme.typography.bodyMedium, color = AppTheme.colors.textSecondary)
                    Text(text = "Label Medium (12sp Medium)", style = AppTheme.typography.labelMedium, color = AppTheme.colors.textTertiary)
                    Text(text = "Caption (11sp Regular)", style = AppTheme.typography.caption, color = AppTheme.colors.textTertiary)
                    Text(text = "OVERLINE (10sp SemiBold Uppercase)", style = AppTheme.typography.overline, color = AppTheme.colors.accentCyan)
                }
            }

            AppDivider()

            // -------------------------------------------------------------
            // Section 3: Buttons
            // -------------------------------------------------------------
            SectionHeader(
                title = "Buttons & Actions",
                subtitle = "Primary, Secondary, Outlined, Destructive, and Icon variants"
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
            ) {
                PrimaryButton(text = "Primary Button", onClick = {}, leadingIcon = AppIcons.Play)
                PrimaryButton(text = "Loading", onClick = {}, isLoading = true)
                PrimaryButton(text = "Disabled", onClick = {}, enabled = false)
                SecondaryButton(text = "Secondary Button", onClick = {})
                OutlinedButton(text = "Outlined Button", onClick = {})
                DestructiveButton(text = "Destructive", onClick = {}, leadingIcon = AppIcons.Trash)
                TextButton(text = "Text Button", onClick = {})
                IconButton(icon = AppIcons.Refresh, contentDescription = "Refresh", onClick = {})
                TonalIconButton(icon = AppIcons.Copy, contentDescription = "Copy", onClick = {})
            }

            Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)) {
                PrimaryButton(text = "Small", size = ButtonSize.Small, onClick = {})
                PrimaryButton(text = "Medium", size = ButtonSize.Medium, onClick = {})
                PrimaryButton(text = "Large", size = ButtonSize.Large, onClick = {})
            }

            AppDivider()

            // -------------------------------------------------------------
            // Section 4: Input Components
            // -------------------------------------------------------------
            SectionHeader(
                title = "Inputs & Text Fields",
                subtitle = "Text, Search, Password, and Multiline inputs"
            )

            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)) {
                AppTextField(
                    value = inputVal,
                    onValueChange = { inputVal = it },
                    label = "Project Identifier",
                    placeholder = "e.g. ai-agent-core",
                    helperText = "Alphanumeric characters only"
                )

                SearchTextField(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Search files, actions, symbols..."
                )

                PasswordTextField(
                    value = passwordVal,
                    onValueChange = { passwordVal = it },
                    label = "Secret Key"
                )

                MultilineTextField(
                    value = multilineVal,
                    onValueChange = { multilineVal = it },
                    label = "Build Script Definition",
                    showCounter = true,
                    maxLength = 250
                )

                AppTextField(
                    value = "invalid-format!",
                    onValueChange = {},
                    label = "Validation Example",
                    errorMessage = "Syntax contains invalid characters",
                    isError = true
                )
            }

            AppDivider()

            // -------------------------------------------------------------
            // Section 5: Surfaces & Containers
            // -------------------------------------------------------------
            SectionHeader(
                title = "Surfaces & Elevation",
                subtitle = "Hierarchical surface tokens with refined borders"
            )

            AppCard {
                Column {
                    Text(
                        text = "Standard Card Surface",
                        style = AppTheme.typography.titleMedium,
                        color = AppTheme.colors.textPrimary
                    )
                    Text(
                        text = "Base surface with subtle border stroke and 12dp rounded corners.",
                        style = AppTheme.typography.bodySmall,
                        color = AppTheme.colors.textSecondary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            ElevatedSurface {
                Text(
                    text = "Elevated Surface Container (#1B2130)",
                    style = AppTheme.typography.bodyMedium,
                    color = AppTheme.colors.textPrimary
                )
            }

            OutlinedSurface {
                Text(
                    text = "Outlined Surface Container (Transparent background)",
                    style = AppTheme.typography.bodyMedium,
                    color = AppTheme.colors.textSecondary
                )
            }

            AppDivider()

            // -------------------------------------------------------------
            // Section 6: Status & Feedback
            // -------------------------------------------------------------
            SectionHeader(
                title = "Status & Indicators",
                subtitle = "Badges, Chips, Progress bars and State presentations"
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
            ) {
                StatusBadge("Ready", type = StatusType.Success)
                StatusBadge("Building", type = StatusType.Warning)
                StatusBadge("Error", type = StatusType.Error)
                StatusBadge("Info", type = StatusType.Info)
                StatusBadge("Technical", type = StatusType.Accent)
                StatusBadge("Neutral", type = StatusType.Neutral)
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
            ) {
                StatusChip("Kotlin", selected = true, leadingIcon = AppIcons.Code)
                StatusChip("Compose", selected = false, leadingIcon = AppIcons.Settings)
                StatusChip("Coroutines", selected = false)
            }

            ProgressIndicator(progress = 0.72f)
            ProgressIndicator() // Indeterminate

            AppDivider()

            // -------------------------------------------------------------
            // Section 7: Developer UI Primitives
            // -------------------------------------------------------------
            SectionHeader(
                title = "Developer Primitives",
                subtitle = "Code blocks, terminal output, file icons, and technical status"
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                StatusIndicator(state = IndicatorState.Ready)
                StatusIndicator(state = IndicatorState.Running)
                StatusIndicator(state = IndicatorState.Failed)
                StatusIndicator(state = IndicatorState.Technical)

                FileTypeIcon(extension = "kt")
                FileTypeIcon(extension = "json")
                FileTypeIcon(extension = "gradle")
                FileTypeIcon(extension = "md")

                InlineCode(code = "suspend fun execute()")
            }

            CodeBlock(
                code = """
                package io.github.ehsannarmani.agentx.domain.model

                @Immutable
                data class AgentState(
                    val isReady: Boolean,
                    val activeSessionId: String? = null
                )
                """.trimIndent(),
                filename = "AgentState.kt",
                language = "kotlin",
                onCopy = {}
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppTheme.colors.terminalBackground, AppTheme.shapes.small)
                    .padding(AppTheme.spacing.md)
            ) {
                TerminalLine(text = "git status", isCommand = true, timestamp = "09:40:01")
                TerminalLine(text = "On branch main\nNothing to commit, working tree clean", timestamp = "09:40:02")
                TerminalLine(text = "./gradlew build --scan", isCommand = true, timestamp = "09:40:15")
                TerminalLine(text = "BUILD SUCCESSFUL in 8s", timestamp = "09:40:23")
            }

            AppDivider()

            // -------------------------------------------------------------
            // Section 8: State Presentations
            // -------------------------------------------------------------
            SectionHeader(
                title = "State Presentations",
                subtitle = "Standardized empty, error, and success screens"
            )

            EmptyState(
                title = "No Active Workspace",
                description = "Open or initialize a project directory to start the agent session.",
                actionText = "Initialize Workspace",
                onActionClick = {}
            )

            ErrorState(
                title = "Build Failed",
                message = "Task ':app:compileDebugKotlin' exited with compiler errors.",
                onRetry = {}
            )

            SuccessState(
                title = "Build Successful",
                message = "Application artifact generated and ready for inspection.",
                actionText = "Continue",
                onActionClick = {}
            )
        }
    }
}

@Composable
private fun ColorSwatch(
    name: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .width(100.dp)
            .height(56.dp),
        shape = AppTheme.shapes.small,
        color = color,
        border = BorderStroke(AppTheme.dimensions.borderThin, AppTheme.colors.borderSubtle)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp),
            contentAlignment = Alignment.BottomStart
        ) {
            val isLight = color == Color.White || color == LightAppColors.background
            Text(
                text = name,
                style = AppTheme.typography.labelSmall,
                color = if (isLight) Color.Black else Color.White,
                maxLines = 1
            )
        }
    }
}

@ThemePreviews
@Composable
fun DesignSystemCatalogPreview() {
    AppTheme {
        DesignSystemCatalog()
    }
}
