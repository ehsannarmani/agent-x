package io.github.ehsannarmani.agentx.core.designsystem.icons

import androidx.compose.ui.graphics.vector.ImageVector
import com.github.yohannestz.iconsax_compose.iconsax.Iconsax

/**
 * Centralized Icon system powered by Iconsax.
 * All icons adhere to a consistent linear style and clean geometry.
 */
object AppIcons {
    // Navigation & Actions
    val ArrowLeft: ImageVector get() = Iconsax.Linear.ArrowLeft
    val ArrowRight: ImageVector get() = Iconsax.Linear.ArrowRight
    val ChevronLeft: ImageVector get() = Iconsax.Linear.ArrowLeftTwo
    val ChevronRight: ImageVector get() = Iconsax.Linear.ArrowRightTwo
    val ChevronDown: ImageVector get() = Iconsax.Linear.ArrowDownTwo
    val Close: ImageVector get() = Iconsax.Linear.CloseCircle
    val Check: ImageVector get() = Iconsax.Linear.Check
    val CheckCircle: ImageVector get() = Iconsax.Linear.TickCircle
    val Plus: ImageVector get() = Iconsax.Linear.Add
    val More: ImageVector get() = Iconsax.Linear.More
    val Refresh: ImageVector get() = Iconsax.Linear.Refresh
    val Settings: ImageVector get() = Iconsax.Linear.SettingTwo
    val Trash: ImageVector get() = Iconsax.Linear.Trash
    val Edit: ImageVector get() = Iconsax.Linear.Edit
    val EditTwo: ImageVector get() = Iconsax.Linear.EditTwo
    val Share: ImageVector get() = Iconsax.Linear.Share
    val ExternalLink: ImageVector get() = Iconsax.Linear.ExportSquare
    val Global: ImageVector get() = Iconsax.Linear.Global
    val Android: ImageVector get() = Iconsax.Linear.Android
    val Copy: ImageVector get() = Iconsax.Linear.Copy
    val Play: ImageVector get() = Iconsax.Linear.Play

    // Inputs & Forms
    val Search: ImageVector get() = Iconsax.Linear.SearchNormal
    val Eye: ImageVector get() = Iconsax.Linear.Eye
    val EyeOff: ImageVector get() = Iconsax.Linear.EyeSlash

    // Developer & System
    val Terminal: ImageVector get() = Iconsax.Linear.CommandSquare
    val Code: ImageVector get() = Iconsax.Linear.Code
    val Command: ImageVector get() = Iconsax.Linear.Command
    val Prompt: ImageVector get() = Iconsax.Linear.ProgrammingArrow
    val Server: ImageVector get() = Iconsax.Linear.Data
    val FileCode: ImageVector get() = Iconsax.Linear.DocumentCode
    val FileText: ImageVector get() = Iconsax.Linear.DocumentText
    val File: ImageVector get() = Iconsax.Linear.Document
    val Folder: ImageVector get() = Iconsax.Linear.Folder
    val GitBranch: ImageVector get() = Iconsax.Linear.Hierarchy

    // Status & Feedback
    val Info: ImageVector get() = Iconsax.Linear.InfoCircle
    val Warning: ImageVector get() = Iconsax.Linear.WarningTwo
    val Error: ImageVector get() = Iconsax.Linear.Danger
}
