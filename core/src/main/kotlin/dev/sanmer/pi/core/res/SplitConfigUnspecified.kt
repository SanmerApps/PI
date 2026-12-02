package dev.sanmer.pi.core.res

import kotlinx.parcelize.Parcelize

@Parcelize
class SplitConfigUnspecified(
    override val fileName: String,
    override val sizeBytes: Long,
    override val type: SplitConfig.Type,
    override val name: String,
    override val configForSplit: String,
    override val requiredSplitTypes: List<SplitConfig.Type>,
) : SplitConfig {
    override fun compareTo(other: SplitConfig) =
        if (other.type == type) name.compareTo(other.name)
        else type.compareTo(other.type)

    override fun toString() = buildString {
        append("$name { ")
        append("fileName = $fileName, ")
        append("sizeBytes = $sizeBytes, ")
        append("configForSplit = $configForSplit, ")
        append("requiredSplitTypes = $requiredSplitTypes")
        append(" }")
    }
}