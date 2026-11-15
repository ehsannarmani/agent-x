package io.github.ehsannarmani.agentx.presentation.agent.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.ehsannarmani.agentx.R
import io.github.ehsannarmani.agentx.core.agent.engine.AgentState
import io.github.ehsannarmani.agentx.core.designsystem.components.buttons.TextButton
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.IndicatorState
import io.github.ehsannarmani.agentx.core.designsystem.components.developer.StatusIndicator
import io.github.ehsannarmani.agentx.core.designsystem.components.status.StatusBadge
import io.github.ehsannarmani.agentx.core.designsystem.components.status.StatusType
import io.github.ehsannarmani.agentx.core.designsystem.icons.AppIcons
import io.github.ehsannarmani.agentx.core.designsystem.preview.ThemePreviews
import io.github.ehsannarmani.agentx.core.designsystem.theme.AppTheme

@Composable
fun AgentStatusCard(
    agentState: AgentState,
    currentIteration: Int,
    maxIterations: Int? = null,
    onStopClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val indicatorState = when (agentState) {
        AgentState.IDLE -> IndicatorState.Idle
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

    val stateLabel = when (agentState) {
        AgentState.IDLE -> stringResource(R.string.agent_state_ready)
        AgentState.PREPARING_REQUEST -> stringResource(R.string.agent_state_preparing)
        AgentState.WAITING_FOR_MODEL -> stringResource(R.string.agent_state_waiting_model)
        AgentState.STREAMING_RESPONSE -> stringResource(R.string.agent_state_streaming)
        AgentState.TOOL_CALL_PENDING -> stringResource(R.string.agent_state_tool_pending)
        AgentState.WAITING_FOR_APPROVAL -> stringResource(R.string.agent_state_waiting_approval)
        AgentState.EXECUTING_TOOL -> stringResource(R.string.agent_state_executing_tool)
        AgentState.PROCESSING_TOOL_RESULT -> stringResource(R.string.agent_state_processing_result)
        AgentState.COMPACTING_CONTEXT -> stringResource(R.string.agent_state_compacting)
        AgentState.COMPLETED -> stringResource(R.string.agent_state_completed)
        AgentState.INTERRUPTED -> stringResource(R.string.agent_state_interrupted)
        AgentState.FAILED -> stringResource(R.string.agent_state_failed)
    }

    val isRunning = agentState != AgentState.IDLE &&
            agentState != AgentState.COMPLETED &&
            agentState != AgentState.INTERRUPTED &&
            agentState != AgentState.FAILED

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = AppTheme.colors.surfaceVariant.copy(alpha = 0.4f),
        shape = AppTheme.shapes.small
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppTheme.spacing.md, vertical = AppTheme.spacing.sm),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                StatusIndicator(state = indicatorState)
                Spacer(modifier = Modifier.width(AppTheme.spacing.sm))
                Column {
                    Text(
                        text = stateLabel,
                        style = AppTheme.typography.bodySmallBold,
                        color = AppTheme.colors.textPrimary
                    )
                    if (isRunning && currentIteration > 0) {
                        val iterationLabel = if (maxIterations != null && maxIterations > 0) {
                            "Iteration $currentIteration of $maxIterations"
                        } else {
                            "Iteration $currentIteration"
                        }
                        Text(
                            text = iterationLabel,
                            style = AppTheme.typography.technicalMetadata,
                            color = AppTheme.colors.textTertiary
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
            ) {
                if (isRunning) {
                    TextButton(
                        text = stringResource(R.string.stop),
                        onClick = onStopClick,
                        leadingIcon = AppIcons.Close,
                        modifier = Modifier.padding(0.dp)
                    )
                }
            }
        }
    }
}

@ThemePreviews
@Composable
fun AgentStatusCardPreview() {
    AppTheme {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppTheme.colors.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AgentStatusCard(
                agentState = AgentState.EXECUTING_TOOL,
                currentIteration = 3,
                maxIterations = null,
                onStopClick = {}
            )

            AgentStatusCard(
                agentState = AgentState.IDLE,
                currentIteration = 0,
                maxIterations = null,
                onStopClick = {}
            )
        }
    }
}
