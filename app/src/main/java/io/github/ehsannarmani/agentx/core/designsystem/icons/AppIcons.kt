package io.github.ehsannarmani.agentx.core.designsystem.icons

import androidx.compose.ui.graphics.vector.ImageVector
import compose.icons.FeatherIcons
import compose.icons.TablerIcons
import compose.icons.feathericons.Play
import compose.icons.tablericons.AlertCircle
import compose.icons.tablericons.AlertTriangle
import compose.icons.tablericons.ArrowLeft
import compose.icons.tablericons.ArrowRight
import compose.icons.tablericons.Check
import compose.icons.tablericons.ChevronDown
import compose.icons.tablericons.ChevronLeft
import compose.icons.tablericons.ChevronRight
import compose.icons.tablericons.CircleCheck
import compose.icons.tablericons.Code
import compose.icons.tablericons.Command
import compose.icons.tablericons.Copy
import compose.icons.tablericons.Dots
import compose.icons.tablericons.Eye
import compose.icons.tablericons.EyeOff
import compose.icons.tablericons.File
import compose.icons.tablericons.FileCode
import compose.icons.tablericons.FileText
import compose.icons.tablericons.Folder
import compose.icons.tablericons.GitBranch
import compose.icons.tablericons.InfoCircle
import compose.icons.tablericons.PlayCard
import compose.icons.tablericons.PlayerPlay
import compose.icons.tablericons.Plus
import compose.icons.tablericons.Prompt
import compose.icons.tablericons.Refresh
import compose.icons.tablericons.Search
import compose.icons.tablericons.Server
import compose.icons.tablericons.Settings
import compose.icons.tablericons.Terminal
import compose.icons.tablericons.Trash
import compose.icons.tablericons.X

/**
 * Centralized Icon system powered by Tabler Icons.
 * All icons adhere to a consistent 2dp stroke weight and clean geometry.
 */
object AppIcons {
    // Navigation & Actions
    val ArrowLeft: ImageVector = TablerIcons.ArrowLeft
    val ArrowRight: ImageVector = TablerIcons.ArrowRight
    val ChevronLeft: ImageVector = TablerIcons.ChevronLeft
    val ChevronRight: ImageVector = TablerIcons.ChevronRight
    val ChevronDown: ImageVector = TablerIcons.ChevronDown
    val Close: ImageVector = TablerIcons.X
    val Check: ImageVector = TablerIcons.Check
    val CheckCircle: ImageVector = TablerIcons.CircleCheck
    val Plus: ImageVector = TablerIcons.Plus
    val More: ImageVector = TablerIcons.Dots
    val Refresh: ImageVector = TablerIcons.Refresh
    val Settings: ImageVector = TablerIcons.Settings
    val Trash: ImageVector = TablerIcons.Trash
    val Copy: ImageVector = TablerIcons.Copy
    val Play: ImageVector = FeatherIcons.Play

    // Inputs & Forms
    val Search: ImageVector = TablerIcons.Search
    val Eye: ImageVector = TablerIcons.Eye
    val EyeOff: ImageVector = TablerIcons.EyeOff

    // Developer & System
    val Terminal: ImageVector = TablerIcons.Terminal
    val Code: ImageVector = TablerIcons.Code
    val Command: ImageVector = TablerIcons.Command
    val Prompt: ImageVector = TablerIcons.Prompt
    val Server: ImageVector = TablerIcons.Server
    val FileCode: ImageVector = TablerIcons.FileCode
    val FileText: ImageVector = TablerIcons.FileText
    val File: ImageVector = TablerIcons.File
    val Folder: ImageVector = TablerIcons.Folder
    val GitBranch: ImageVector = TablerIcons.GitBranch

    // Status & Feedback
    val Info: ImageVector = TablerIcons.InfoCircle
    val Warning: ImageVector = TablerIcons.AlertTriangle
    val Error: ImageVector = TablerIcons.AlertCircle
}
