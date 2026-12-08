package dev.sanmer.pi.core.res

import android.os.Parcelable
import android.util.DisplayMetrics
import kotlinx.parcelize.Parcelize
import java.util.Locale

sealed interface SplitType : Parcelable, Comparable<SplitType> {
    val kind: Kind
    fun displayName(): String

    enum class Kind {
        Unspecified,
        Feature,
        Abi,
        Density,
        Language
    }

    @Parcelize
    @JvmInline
    private value class Unspecified(override val kind: Kind) : SplitType {
        override fun compareTo(other: SplitType) = kind.compareTo(other.kind)

        override fun displayName() = kind.name
    }

    @Parcelize
    @JvmInline
    private value class Abi(val abi: Value) : SplitType {
        override val kind get() = Kind.Abi

        override fun compareTo(other: SplitType) =
            if (other is Abi) abi.compareTo(other.abi)
            else Kind.Abi.compareTo(other.kind)

        override fun displayName() = abi.value

        enum class Value(val value: String) {
            ARM64_V8A("arm64-v8a"),
            ARMEABI_V7A("armeabi-v7a"),
            ARMEABI("armeabi"),
            X86_64("x86_64"),
            X86("x86"),
            MIPS64("mips64"),
            MIPS("mips"),
            RISCV64("riscv64")
        }
    }

    @Parcelize
    @JvmInline
    private value class Density(val density: Value) : SplitType {
        override val kind get() = Kind.Density

        override fun compareTo(other: SplitType) =
            if (other is Density) density.compareTo(other.density)
            else Kind.Density.compareTo(other.kind)

        override fun displayName() = "${density.value} dpi"

        enum class Value(val value: Int) {
            LDPI(DisplayMetrics.DENSITY_LOW),
            MDPI(DisplayMetrics.DENSITY_MEDIUM),
            TVDPI(DisplayMetrics.DENSITY_TV),
            HDPI(DisplayMetrics.DENSITY_HIGH),
            XHDPI(DisplayMetrics.DENSITY_XHIGH),
            XXHDPI(DisplayMetrics.DENSITY_XXHIGH),
            XXXHDPI(DisplayMetrics.DENSITY_XXXHIGH)
        }
    }

    @Parcelize
    @JvmInline
    private value class Language(val language: String) : SplitType {
        override val kind get() = Kind.Language

        override fun compareTo(other: SplitType) =
            if (other is Language) language.compareTo(other.language)
            else Kind.Language.compareTo(other.kind)

        override fun displayName() = language
    }

    companion object Value {
        val Unspecified: SplitType get() = Unspecified(Kind.Unspecified)
        val Feature: SplitType get() = Unspecified(Kind.Feature)

        val ARM64_V8A: SplitType get() = Abi(Abi.Value.ARM64_V8A)
        val ARMEABI_V7A: SplitType get() = Abi(Abi.Value.ARMEABI_V7A)
        val ARMEABI: SplitType get() = Abi(Abi.Value.ARMEABI)
        val X86_64: SplitType get() = Abi(Abi.Value.X86_64)
        val X86: SplitType get() = Abi(Abi.Value.X86)
        val MIPS64: SplitType get() = Abi(Abi.Value.MIPS64)
        val MIPS: SplitType get() = Abi(Abi.Value.MIPS)
        val RISCV64: SplitType get() = Abi(Abi.Value.RISCV64)

        val LDPI: SplitType get() = Density(Density.Value.LDPI)
        val MDPI: SplitType get() = Density(Density.Value.MDPI)
        val TVDPI: SplitType get() = Density(Density.Value.TVDPI)
        val HDPI: SplitType get() = Density(Density.Value.HDPI)
        val XHDPI: SplitType get() = Density(Density.Value.XHDPI)
        val XXHDPI: SplitType get() = Density(Density.Value.XXHDPI)
        val XXXHDPI: SplitType get() = Density(Density.Value.XXXHDPI)

        @Suppress("FunctionName")
        fun Language(value: Locale): SplitType = Language(value.language)
    }
}