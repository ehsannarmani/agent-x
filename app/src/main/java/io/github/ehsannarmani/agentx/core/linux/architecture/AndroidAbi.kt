package io.github.ehsannarmani.agentx.core.linux.architecture

/**
 * Represents supported Android ABIs.
 */
enum class AndroidAbi(val abiName: String) {
    ARM64_V8A("arm64-v8a"),
    ARMEABI_V7A("armeabi-v7a"),
    X86_64("x86_64"),
    X86("x86");

    companion object {
        fun fromAbiName(name: String): AndroidAbi? {
            return entries.firstOrNull { it.abiName.equals(name, ignoreCase = true) }
        }
    }
}
