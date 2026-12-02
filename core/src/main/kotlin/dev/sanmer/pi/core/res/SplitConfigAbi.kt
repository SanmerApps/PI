package dev.sanmer.pi.core.res

import android.os.Build
import kotlinx.parcelize.Parcelize

@Parcelize
class SplitConfigAbi(
    val value: Value,
    override val fileName: String,
    override val sizeBytes: Long,
    override val name: String,
    override val configForSplit: String,
    override val requiredSplitTypes: List<SplitConfig.Type>
) : SplitConfig {
    override val type get() = SplitConfig.Type.Abi

    override fun compareTo(other: SplitConfig) =
        if (other is SplitConfigAbi) value.compareTo(other.value)
        else SplitConfig.Type.Abi.compareTo(other.type)

    override fun toString() = buildString {
        append("$value { ")
        append("fileName = $fileName, ")
        append("sizeBytes = $sizeBytes, ")
        append("configForSplit = $configForSplit, ")
        append("requiredSplitTypes = $requiredSplitTypes")
        append(" }")
    }

    enum class Value(val value: String) {
        ARM64_V8A("arm64-v8a"),
        ARMEABI_V7A("armeabi-v7a"),
        ARMEABI("armeabi"),
        X86_64("x86_64"),
        X86("x86"),
        MIPS64("mips64"),
        MIPS("mips"),
        RISCV64("riscv64");

        override fun toString() = value
    }

    object Builder {
        val SUPPORTED by lazy {
            mapOf(
                "arm64_v8a" to Value.ARM64_V8A,
                "arm64-v8a" to Value.ARM64_V8A,
                "armeabi_v7a" to Value.ARMEABI_V7A,
                "armeabi-v7a" to Value.ARMEABI_V7A,
                "armeabi" to Value.ARMEABI,
                "x86_64" to Value.X86_64,
                "x86" to Value.X86,
                "mips64" to Value.MIPS64,
                "mips" to Value.MIPS,
                "riscv64" to Value.RISCV64
            )
        }

        val SYSTEM_SUPPORTED by lazy {
            Build.SUPPORTED_ABIS.map { SUPPORTED[it] ?: throw IllegalArgumentException(it) }
        }

        fun findRecommended(list: List<SplitConfigAbi>): SplitConfigAbi {
            val abi = SYSTEM_SUPPORTED.firstNotNullOfOrNull { value ->
                list.firstOrNull { it.value == value }
            }
            requireNotNull(abi) { "Expect any ${SYSTEM_SUPPORTED}, but ${list.map { it.value }}" }
            return abi
        }
    }
}