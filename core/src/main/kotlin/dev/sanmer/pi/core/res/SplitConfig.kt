package dev.sanmer.pi.core.res

import android.os.Parcelable
import java.util.Locale

sealed interface SplitConfig : Parcelable, Comparable<SplitConfig> {
    val fileName: String
    val sizeBytes: Long
    val type: Type
    val name: String
    val configForSplit: String
    val requiredSplitTypes: List<Type>

    enum class Type {
        Unspecified,
        Feature,
        Abi,
        Density,
        Language
    }

    object Builder {
        private val Locale.localizedDisplayName: String
            inline get() = getDisplayName(this).replaceFirstChar {
                if (it.isLowerCase()) it.titlecase(this) else it.toString()
            }

        fun fromLite(
            fileName: String,
            sizeBytes: Long,
            lite: SplitConfigLite
        ): SplitConfig {
            val requiredSplitTypes = lite.requiredSplitTypes.map {
                when (it) {
                    "${lite.splitName}__abi" -> Type.Abi
                    "${lite.splitName}__density" -> Type.Density
                    else -> Type.Unspecified
                }
            }

            if (lite.isFeatureSplit) {
                return SplitConfigUnspecified(
                    fileName = fileName,
                    sizeBytes = sizeBytes,
                    type = Type.Feature,
                    name = lite.splitName,
                    configForSplit = lite.configForSplit,
                    requiredSplitTypes = requiredSplitTypes
                )
            }

            val type = lite.splitName.substringAfterLast('.', "")

            SplitConfigAbi.Builder.SUPPORTED[type]?.let { value ->
                return SplitConfigAbi(
                    value = value,
                    fileName = fileName,
                    sizeBytes = sizeBytes,
                    name = value.toString(),
                    configForSplit = lite.configForSplit,
                    requiredSplitTypes = requiredSplitTypes
                )
            }

            SplitConfigDensity.Builder.SUPPORTED[type]?.let { value ->
                return SplitConfigDensity(
                    value = value,
                    fileName = fileName,
                    sizeBytes = sizeBytes,
                    name = value.toString(),
                    configForSplit = lite.configForSplit,
                    requiredSplitTypes = requiredSplitTypes
                )
            }

            val locale = Locale.forLanguageTag(type)
            if (locale.language.isNotEmpty()) {
                return SplitConfigLanguage(
                    value = locale,
                    fileName = fileName,
                    sizeBytes = sizeBytes,
                    name = locale.localizedDisplayName,
                    configForSplit = lite.configForSplit,
                    requiredSplitTypes = requiredSplitTypes
                )
            }

            return SplitConfigUnspecified(
                fileName = fileName,
                sizeBytes = sizeBytes,
                type = Type.Unspecified,
                name = lite.splitName,
                configForSplit = lite.configForSplit,
                requiredSplitTypes = requiredSplitTypes
            )
        }

        inline fun pickRecommended(
            list: List<SplitConfig>,
            action: (SplitConfig) -> Unit
        ) {
            val abi = list.filterIsInstance<SplitConfigAbi>()
            val baseAbi = abi.filter { it.configForSplit.isEmpty() }
            if (baseAbi.isNotEmpty()) action(
                SplitConfigAbi.Builder.findRecommended(baseAbi)
            )

            val density = list.filterIsInstance<SplitConfigDensity>()
            val baseDensity = density.filter { it.configForSplit.isEmpty() }
            if (baseDensity.isNotEmpty()) action(
                SplitConfigDensity.Builder.findRecommended(baseDensity.sorted())
            )

            val language = list.filterIsInstance<SplitConfigLanguage>()
            language.forEach {
                if (SplitConfigLanguage.Builder.isRecommended(it)) action(it)
            }

            list.forEach { config ->
                when (config.type) {
                    Type.Unspecified -> action(config)
                    Type.Feature -> {
                        action(config)
                        config.requiredSplitTypes.forEach { type ->
                            try {
                                when (type) {
                                    Type.Abi -> action(
                                        SplitConfigAbi.Builder.findRecommended(
                                            abi.filter { it.configForSplit == config.name }
                                        )
                                    )

                                    Type.Density -> action(
                                        SplitConfigDensity.Builder.findRecommended(
                                            density.filter { it.configForSplit == config.name }
                                                .sorted()
                                        )
                                    )

                                    else -> {}
                                }
                            } catch (e: Throwable) {
                                throw IllegalArgumentException("Expect $type for ${config.name}", e)
                            }
                        }
                    }

                    else -> {}
                }
            }
        }
    }
}