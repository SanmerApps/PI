package dev.sanmer.pi.core.res

import dev.sanmer.pi.core.compat.ContextCompat
import dev.sanmer.pi.core.compat.LocaleListCompat
import kotlinx.parcelize.Parcelize
import java.util.Locale

@Parcelize
class SplitConfigLanguage(
    val value: Locale,
    override val fileName: String,
    override val sizeBytes: Long,
    override val name: String,
    override val configForSplit: String,
    override val requiredSplitTypes: List<SplitConfig.Type>
) : SplitConfig {
    override val type get() = SplitConfig.Type.Language

    override fun compareTo(other: SplitConfig) =
        if (other is SplitConfigLanguage) value.language.compareTo(other.value.language)
        else SplitConfig.Type.Language.compareTo(other.type)

    override fun toString() = buildString {
        append("$value { ")
        append("fileName = $fileName, ")
        append("sizeBytes = $sizeBytes, ")
        append("configForSplit = $configForSplit, ")
        append("requiredSplitTypes = $requiredSplitTypes")
        append(" }")
    }

    object Builder {
        val SYSTEM_LOCALES by lazy {
            LocaleListCompat.getSystemLocales(ContextCompat.getContext())
        }

        fun isRecommended(language: SplitConfigLanguage) =
            SYSTEM_LOCALES.any { locale -> language.value.language == locale.language }

    }
}