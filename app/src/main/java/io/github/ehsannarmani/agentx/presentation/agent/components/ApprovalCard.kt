package io.github.ehsannarmani.agentx.presentation.agent.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.ehsannarmani.agentx.R
import io.github.ehsannarmani.agentx.core.agent.engine.PendingApproval
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.DestructiveButton
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.PrimaryButton
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.SecondaryButton
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.CodeBlock
import io.github.ehsannarmani.agentx.core.designsystem.components.inputs.AppTextField
import io.github.ehsannarmani.agentx.core.designsystem.components.status.StatusBadge
import io.github.ehsannarmani.agentx.core.designsystem.components.status.StatusType
import io.github.ehsannarmani.agentx.core.designsystem.icons.AppIcons
import io.github.ehsannarmani.agentx.core.designsystem.preview.ThemePreviews
import io.github.ehsannarmani.agentx.core.designsystem.theme.AppTheme

@Composable
fun ApprovalCard(
    approval: PendingApproval,
    onApprove: () -> Unit,
    onReject: (reason: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    var showRejectReasonInput by remember { mutableStateOf(false) }
    var rejectionReason by remember { mutableStateOf("") }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = AppTheme.shapes.medium,
        color = AppTheme.colors.surfaceVariant,
        border = BorderStroke(1.5.dp, AppTheme.colors.warning)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = AppIcons.Warning,
                        contentDescription = stringResource(R.string.agent_security_approval_title),
                        tint = AppTheme.colors.warning,
                        modifier = Modifier.size(AppTheme.dimensions.iconMd)
                    )
                    Spacer(modifier = Modifier.width(AppTheme.spacing.sm))
                    Text(
                        text = stringResource(R.string.agent_security_approval_title),
                        style = AppTheme.typography.titleSmall,
                        color = AppTheme.colors.textPrimary
                    )
                }

                StatusBadge(
                    text = stringResource(R.string.agent_security_high_impact),
                    type = StatusType.Warning,
                    leadingDot = true
                )
            }

            // Risk Explanation
            Text(
                text = approval.reason,
                style = AppTheme.typography.bodySmall,
                color = AppTheme.colors.warning
            )

            // Tool and command details
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.agent_requested_operation, approval.toolName),
                    style = AppTheme.typography.captionBold,
                    color = AppTheme.colors.textSecondary
                )
                CodeBlock(
                    code = approval.argumentsJson,
                    language = if (approval.toolName == "run_command") "sh" else "json"
                )
            }

            // Optional Rejection Reason Field
            if (showRejectReasonInput) {
                AppTextField(
                    value = rejectionReason,
                    onValueChange = { rejectionReason = it },
                    placeholder = stringResource(R.string.agent_rejection_feedback_placeholder),
                    label = stringResource(R.string.agent_rejection_feedback_label),
                    singleLine = false,
                    maxLines = 3
                )
            }

            // Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
            ) {
                DestructiveButton(
                    text = if (showRejectReasonInput) stringResource(R.string.agent_confirm_reject) else stringResource(R.string.remove),
                    onClick = {
                        if (!showRejectReasonInput) {
                            showRejectReasonInput = true
                        } else {
                            onReject(rejectionReason.ifBlank { null })
                        }
                    },
                    modifier = Modifier.weight(1f),
                    leadingIcon = AppIcons.Close
                )

                PrimaryButton(
                    text = stringResource(R.string.agent_approve_execute),
                    onClick = onApprove,
                    modifier = Modifier.weight(1f),
                    leadingIcon = AppIcons.Check
                )
            }
        }
    }
}

@ThemePreviews
@Composable
fun ApprovalCardPreview() {
    AppTheme {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppTheme.colors.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ApprovalCard(
                approval = PendingApproval(
                    toolCallId = "call_rm_1",
                    toolName = "run_command",
                    argumentsJson = "{\"command\": \"rm -rf /root/workspace/old_build\"}",
                    reason = "Dangerous shell operation: recursive forced deletion (rm -rf)"
                ),
                onApprove = {},
                onReject = {}
            )
        }
    }
}
