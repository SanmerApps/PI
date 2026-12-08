package dev.sanmer.pi.core.res

import android.content.res.Resources
import android.os.Build
import android.os.Parcelable
import android.util.DisplayMetrics
import dev.sanmer.pi.core.compat.ContextCompat
import dev.sanmer.pi.core.compat.LocaleListCompat
import kotlinx.parcelize.Parcelize
import java.util.Locale

@Parcelize
data class SplitConfig(
    val fileName: String,
    val sizeBytes: Long,
    val name: String,
    val splitType: SplitType,
    val configForSplit: String,
    val requiredSplitTypes: List<SplitType.Kind>
) : Parcelable {
    object Builder {
        val SUPPORTED_ABIS by lazy {
            mapOf(
                "arm64_v8a" to SplitType.ARM64_V8A,
                "arm64-v8a" to SplitType.ARM64_V8A,
                "armeabi_v7a" to SplitType.ARMEABI_V7A,
                "armeabi-v7a" to SplitType.ARMEABI_V7A,
                "armeabi" to SplitType.ARMEABI,
                "x86_64" to SplitType.X86_64,
                "x86" to SplitType.X86,
                "mips64" to SplitType.MIPS64,
                "mips" to SplitType.MIPS,
                "riscv64" to SplitType.RISCV64
            )
        }

        val SYSTEM_SUPPORTED_ABIS by lazy {
            Build.SUPPORTED_ABIS.map { SUPPORTED_ABIS[it] ?: throw IllegalArgumentException(it) }
        }

        val SUPPORTED_DENSITIES by lazy {
            mapOf(
                "ldpi" to SplitType.LDPI,
                "mdpi" to SplitType.MDPI,
                "tvdpi" to SplitType.TVDPI,
                "hdpi" to SplitType.HDPI,
                "xhdpi" to SplitType.XHDPI,
                "xxhdpi" to SplitType.XXHDPI,
                "xxxhdpi" to SplitType.XXXHDPI
            )
        }

        val SYSTEM_DENSITY by lazy {
            val densityDpi = Resources.getSystem().displayMetrics.densityDpi
            when {
                densityDpi <= DisplayMetrics.DENSITY_LOW -> SplitType.LDPI
                densityDpi <= DisplayMetrics.DENSITY_MEDIUM -> SplitType.MDPI
                densityDpi <= DisplayMetrics.DENSITY_TV -> SplitType.TVDPI
                densityDpi <= DisplayMetrics.DENSITY_HIGH -> SplitType.HDPI
                densityDpi <= DisplayMetrics.DENSITY_XHIGH -> SplitType.XHDPI
                densityDpi <= DisplayMetrics.DENSITY_XXHIGH -> SplitType.XXHDPI
                else -> SplitType.XXXHDPI
            }
        }

        val SYSTEM_LANGUAGES by lazy {
            LocaleListCompat.getSystemLocales(ContextCompat.getContext()).map {
                SplitType.Language(it)
            }
        }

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
                    "${lite.splitName}__abi" -> SplitType.Kind.Abi
                    "${lite.splitName}__density" -> SplitType.Kind.Density
                    else -> SplitType.Kind.Unspecified
                }
            }
            if (lite.isFeatureSplit) return SplitConfig(
                fileName = fileName,
                sizeBytes = sizeBytes,
                name = lite.splitName,
                splitType = SplitType.Feature,
                configForSplit = lite.configForSplit,
                requiredSplitTypes = requiredSplitTypes
            )
            val configForSplit = lite.configForSplit.ifEmpty { "base" }
            return when (lite.splitTypes) {
                "${configForSplit}__abi" -> {
                    val splitTypes = lite.splitName.substringAfterLast('.', "").let {
                        SUPPORTED_ABIS[it] ?: throw IllegalArgumentException("$lite")
                    }
                    SplitConfig(
                        fileName = fileName,
                        sizeBytes = sizeBytes,
                        name = splitTypes.displayName(),
                        splitType = splitTypes,
                        configForSplit = lite.configForSplit,
                        requiredSplitTypes = requiredSplitTypes
                    )
                }

                "${configForSplit}__density" -> {
                    val splitTypes = lite.splitName.substringAfterLast('.', "").let {
                        SUPPORTED_DENSITIES[it] ?: throw IllegalArgumentException("$lite")
                    }
                    SplitConfig(
                        fileName = fileName,
                        sizeBytes = sizeBytes,
                        name = splitTypes.displayName(),
                        splitType = splitTypes,
                        configForSplit = lite.configForSplit,
                        requiredSplitTypes = requiredSplitTypes
                    )
                }

                else -> {
                    val locale = lite.splitName.substringAfterLast('.', "").let {
                        Locale.forLanguageTag(it)
                    }
                    if (locale.language.isNotEmpty()) SplitConfig(
                        fileName = fileName,
                        sizeBytes = sizeBytes,
                        name = locale.localizedDisplayName,
                        splitType = SplitType.Language(locale),
                        configForSplit = lite.configForSplit,
                        requiredSplitTypes = requiredSplitTypes
                    ) else SplitConfig(
                        fileName = fileName,
                        sizeBytes = sizeBytes,
                        name = lite.splitName,
                        splitType = SplitType.Unspecified,
                        configForSplit = lite.configForSplit,
                        requiredSplitTypes = requiredSplitTypes
                    )
                }
            }
        }

        inline fun pickRecommended(
            list: List<SplitConfig>,
            action: (SplitConfig) -> Unit
        ) {
            val abi = hashMapOf<String, MutableList<SplitConfig>>()
            val density = hashMapOf<String, MutableList<SplitConfig>>()
            val configForSplit = mutableListOf("")
            list.forEach {
                when (it.splitType.kind) {
                    SplitType.Kind.Unspecified -> action(it)
                    SplitType.Kind.Feature -> {
                        action(it)
                        configForSplit.add(it.name)
                    }

                    SplitType.Kind.Abi -> {
                        abi.getOrPut(it.configForSplit) { mutableListOf() }.add(it)
                    }

                    SplitType.Kind.Density -> {
                        density.getOrPut(it.configForSplit) { mutableListOf() }.add(it)
                    }

                    SplitType.Kind.Language -> {
                        if (SYSTEM_LANGUAGES.any { language -> language == it.splitType }) {
                            action(it)
                        }
                    }
                }
            }
            configForSplit.forEach { configForSplit ->
                abi[configForSplit]?.let { list ->
                    val abi = SYSTEM_SUPPORTED_ABIS.firstNotNullOfOrNull { value ->
                        list.firstOrNull { it.splitType == value }
                    }
                    requireNotNull(abi) { "Expect any ${SYSTEM_SUPPORTED_ABIS}, but ${list.map { it.splitType }}" }
                    action(abi)
                }
                density[configForSplit]?.let { list ->
                    val sorted = list.sortedBy { it.splitType }
                    val idx = sorted.binarySearch { it.splitType.compareTo(SYSTEM_DENSITY) }
                    action(if (idx >= 0) sorted[idx] else sorted[-(idx + 1)])
                }
            }
        }
    }
}