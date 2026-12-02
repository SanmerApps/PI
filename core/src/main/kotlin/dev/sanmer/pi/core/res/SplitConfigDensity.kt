package dev.sanmer.pi.core.res

import android.content.res.Resources
import android.util.DisplayMetrics
import kotlinx.parcelize.Parcelize

@Parcelize
class SplitConfigDensity(
    val value: Value,
    override val fileName: String,
    override val sizeBytes: Long,
    override val name: String,
    override val configForSplit: String,
    override val requiredSplitTypes: List<SplitConfig.Type>
) : SplitConfig {
    override val type get() = SplitConfig.Type.Density

    override fun compareTo(other: SplitConfig) =
        if (other is SplitConfigDensity) value.compareTo(other.value)
        else SplitConfig.Type.Density.compareTo(other.type)

    override fun toString() = buildString {
        append("$value { ")
        append("fileName = $fileName, ")
        append("sizeBytes = $sizeBytes, ")
        append("configForSplit = $configForSplit, ")
        append("requiredSplitTypes = $requiredSplitTypes")
        append(" }")
    }

    enum class Value(val value: Int) {
        LDPI(DisplayMetrics.DENSITY_LOW),
        MDPI(DisplayMetrics.DENSITY_MEDIUM),
        TVDPI(DisplayMetrics.DENSITY_TV),
        HDPI(DisplayMetrics.DENSITY_HIGH),
        XHDPI(DisplayMetrics.DENSITY_XHIGH),
        XXHDPI(DisplayMetrics.DENSITY_XXHIGH),
        XXXHDPI(DisplayMetrics.DENSITY_XXXHIGH);

        override fun toString() = "$value dpi"
    }

    object Builder {
        val SUPPORTED by lazy {
            mapOf(
                "ldpi" to Value.LDPI,
                "mdpi" to Value.MDPI,
                "tvdpi" to Value.TVDPI,
                "hdpi" to Value.HDPI,
                "xhdpi" to Value.XHDPI,
                "xxhdpi" to Value.XXHDPI,
                "xxxhdpi" to Value.XXXHDPI
            )
        }

        val SCREEN_DENSITY by lazy {
            val densityDpi = Resources.getSystem().displayMetrics.densityDpi
            when {
                densityDpi <= DisplayMetrics.DENSITY_LOW -> Value.LDPI
                densityDpi <= DisplayMetrics.DENSITY_MEDIUM -> Value.MDPI
                densityDpi <= DisplayMetrics.DENSITY_TV -> Value.TVDPI
                densityDpi <= DisplayMetrics.DENSITY_HIGH -> Value.HDPI
                densityDpi <= DisplayMetrics.DENSITY_XHIGH -> Value.XHDPI
                densityDpi <= DisplayMetrics.DENSITY_XXHIGH -> Value.XXHDPI
                else -> Value.XXXHDPI
            }
        }

        fun findRecommended(sorted: List<SplitConfigDensity>): SplitConfigDensity {
            val idx = sorted.binarySearch { it.value.compareTo(SCREEN_DENSITY) }
            return if (idx >= 0) sorted[idx] else sorted[-(idx + 1)]
        }
    }
}