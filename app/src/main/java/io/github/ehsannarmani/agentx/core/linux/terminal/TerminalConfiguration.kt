package io.github.ehsannarmani.agentx.core.linux.terminal

/**
 * Terminal key actions supported by the interactive accessory bar.
 */
enum class TerminalKey(val sequence: ByteArray, val label: String) {
    CTRL_C(byteArrayOf(0x03), "Ctrl+C"),
    CTRL_D(byteArrayOf(0x04), "Ctrl+D"),
    TAB(byteArrayOf(0x09), "Tab"),
    ESC(byteArrayOf(0x1b), "Esc"),
    ARROW_UP(byteArrayOf(0x1b, 0x5b, 0x41), "↑"),
    ARROW_DOWN(byteArrayOf(0x1b, 0x5b, 0x42), "↓"),
    ARROW_RIGHT(byteArrayOf(0x1b, 0x5b, 0x43), "→"),
    ARROW_LEFT(byteArrayOf(0x1b, 0x5b, 0x44), "←"),
    PAGE_UP(byteArrayOf(0x1b, 0x5b, 0x35, 0x7e), "PgUp"),
    PAGE_DOWN(byteArrayOf(0x1b, 0x5b, 0x36, 0x7e), "PgDn"),
    SPACE(byteArrayOf(0x20), "Space"),
    ENTER(byteArrayOf(0x0d), "Enter"),
    BACKSPACE(byteArrayOf(0x7f), "⌫"),
    CLEAR(byteArrayOf(), "Clear")
}

data class TerminalConfiguration(
    val initialRows: Int = 40,
    val initialColumns: Int = 200,
    val maxTranscriptLines: Int = 2500,
    val fontSizeSp: Float = 12.5f
)
