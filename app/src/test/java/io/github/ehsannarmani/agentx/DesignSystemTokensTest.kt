package io.github.ehsannarmani.agentx

import androidx.compose.ui.graphics.toArgb
import io.github.ehsannarmani.agentx.core.common.AppResult
import io.github.ehsannarmani.agentx.core.designsystem.color.BrandPrimary
import io.github.ehsannarmani.agentx.core.designsystem.color.DarkAppColors
import io.github.ehsannarmani.agentx.core.designsystem.color.LightAppColors
import io.github.ehsannarmani.agentx.core.designsystem.dimensions.AppSpacing
import io.github.ehsannarmani.agentx.core.designsystem.dimensions.DefaultAppDimensions
import io.github.ehsannarmani.agentx.core.designsystem.shapes.AppShapes
import io.github.ehsannarmani.agentx.core.designsystem.typography.DefaultAppTypography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DesignSystemTokensTest {

    @Test
    fun brandColors_adhereToDesignSystemPalette() {
        // Electric Blue Brand #3B82F6
        assertEquals(0xFF3B82F6.toInt(), BrandPrimary.toArgb())

        // Dark Theme Tokens (Graphite & Electric Blue)
        assertEquals(0xFF101418.toInt(), DarkAppColors.background.toArgb())
        assertEquals(0xFF1A222B.toInt(), DarkAppColors.surface.toArgb())
        assertEquals(0xFF222D38.toInt(), DarkAppColors.surfaceElevated.toArgb())
        assertEquals(0xFF1E2833.toInt(), DarkAppColors.surfaceVariant.toArgb())
        assertEquals(0xFF2B3540.toInt(), DarkAppColors.border.toArgb())
        assertEquals(0xFF232D37.toInt(), DarkAppColors.borderSubtle.toArgb())
        assertEquals(0xFFE8EDF2.toInt(), DarkAppColors.textPrimary.toArgb())
        assertTrue(DarkAppColors.isDark)

        // Light Theme Tokens
        assertEquals(0xFFF4F6F8.toInt(), LightAppColors.background.toArgb())
        assertEquals(0xFFFFFFFF.toInt(), LightAppColors.surface.toArgb())
        assertEquals(0xFF0F172A.toInt(), LightAppColors.textPrimary.toArgb())
        assertFalse(LightAppColors.isDark)

        // Contrast between background and surfaces
        assertNotEquals(DarkAppColors.background, DarkAppColors.surface)
        assertNotEquals(DarkAppColors.surface, DarkAppColors.surfaceElevated)
    }

    @Test
    fun spacingScale_adheresTo4dpBaseGrid() {
        val spacing = AppSpacing()
        assertEquals(2f, spacing.xxs.value)
        assertEquals(4f, spacing.xs.value)
        assertEquals(8f, spacing.sm.value)
        assertEquals(12f, spacing.md.value)
        assertEquals(16f, spacing.lg.value)
        assertEquals(20f, spacing.xl.value)
        assertEquals(24f, spacing.xxl.value)
        assertEquals(32f, spacing.section.value)
        assertEquals(40f, spacing.sp40.value)
        assertEquals(48f, spacing.sp48.value)
        assertEquals(64f, spacing.sp64.value)
    }

    @Test
    fun dimensions_provideAccessibleTouchTargets() {
        val dimensions = DefaultAppDimensions
        assertTrue(dimensions.minTouchTarget.value >= 48f)
    }

    @Test
    fun typography_definesMonospaceDeveloperStyles() {
        val typo = DefaultAppTypography
        assertEquals(13f, typo.code.fontSize.value)
        assertEquals(12f, typo.inlineCode.fontSize.value)
        assertEquals(12f, typo.terminalOutput.fontSize.value)
        assertEquals(12f, typo.filePath.fontSize.value)
        assertEquals(11f, typo.technicalMetadata.fontSize.value)
    }

    @Test
    fun appResult_handlesAllStateBranches() {
        val success: AppResult<String> = AppResult.Success("Ready")
        val error: AppResult<String> = AppResult.Error(IllegalArgumentException("Failed"))
        val loading: AppResult<String> = AppResult.Loading

        assertTrue(success is AppResult.Success)
        assertEquals("Ready", (success as AppResult.Success).data)

        assertTrue(error is AppResult.Error)
        assertEquals("Failed", (error as AppResult.Error).message)

        assertTrue(loading is AppResult.Loading)
    }
}
