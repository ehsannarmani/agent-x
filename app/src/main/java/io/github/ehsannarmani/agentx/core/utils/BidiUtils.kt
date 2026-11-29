package io.github.ehsannarmani.agentx.core.utils

import androidx.compose.ui.unit.LayoutDirection

object BidiUtils {

    /**
     * Determines whether the given text should be rendered in Right-to-Left (RTL) direction.
     * Uses the Unicode Bidirectional Algorithm first-strong character heuristic,
     * with fallback counting for text starting with an English technical term or acronym.
     */
    fun isRtl(text: CharSequence?): Boolean {
        if (text.isNullOrBlank()) return false

        var firstStrong: Byte? = null
        var rtlCount = 0
        var ltrCount = 0

        var i = 0
        while (i < text.length) {
            val codePoint = Character.codePointAt(text, i)
            when (Character.getDirectionality(codePoint)) {
                Character.DIRECTIONALITY_RIGHT_TO_LEFT,
                Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC -> {
                    if (firstStrong == null) firstStrong = Character.DIRECTIONALITY_RIGHT_TO_LEFT
                    rtlCount++
                }
                Character.DIRECTIONALITY_LEFT_TO_RIGHT -> {
                    if (firstStrong == null) firstStrong = Character.DIRECTIONALITY_LEFT_TO_RIGHT
                    ltrCount++
                }
            }
            i += Character.charCount(codePoint)
        }

        if (firstStrong == Character.DIRECTIONALITY_RIGHT_TO_LEFT) {
            return true
        }
        if (rtlCount > ltrCount && rtlCount > 0) {
            return true
        }

        return false
    }

    /**
     * Returns [LayoutDirection.Rtl] if [text] is RTL, otherwise [LayoutDirection.Ltr].
     */
    fun getLayoutDirection(text: CharSequence?): LayoutDirection {
        return if (isRtl(text)) LayoutDirection.Rtl else LayoutDirection.Ltr
    }
}
