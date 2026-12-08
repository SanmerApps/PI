package dev.sanmer.pi.core.res

import android.content.res.Resources
import android.content.res.XmlResourceParser
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import dev.sanmer.pi.core.compat.PackageInfoCompat
import kotlinx.io.bytestring.encodeToByteString
import org.xmlpull.v1.XmlPullParser

object ResourceParser {
    const val ANDROID_MANIFEST_XML = "AndroidManifest.xml"
    const val BASE_APK = "base.apk"
    const val APK_EXTENSION = ".apk"

    val ANDROID_MANIFEST_XML_BYTES by lazy { ANDROID_MANIFEST_XML.encodeToByteString(Charsets.UTF_8) }
    val BASE_APK_BYTES by lazy { BASE_APK.encodeToByteString(Charsets.UTF_8) }
    val APK_EXTENSION_BYTES by lazy { APK_EXTENSION.encodeToByteString(Charsets.UTF_8) }

    const val ANDROID_NAMESPACE_URI = "http://schemas.android.com/apk/res/android"
    const val MANIFEST_ELEMENT_NAME = "manifest"
    const val USES_SDK_ELEMENT_NAME = "uses-sdk"
    const val APPLICATION_ELEMENT_NAME = "application"

    inline fun <reified P : XmlResourceParser> P.nextOrNull() =
        next().takeIf { it != XmlPullParser.END_DOCUMENT }

    inline fun <reified P : XmlResourceParser> P.foldAndroidManifest(
        onManifest: P.() -> Unit = {},
        onUsesSdk: P.() -> Unit = {},
        onApplication: P.() -> Unit = {}
    ) {
        while (true) {
            val eventType = nextOrNull() ?: break
            if (eventType != XmlPullParser.START_TAG) continue
            when (name) {
                MANIFEST_ELEMENT_NAME -> onManifest(this)
                USES_SDK_ELEMENT_NAME -> onUsesSdk(this)
                APPLICATION_ELEMENT_NAME -> onApplication(this)
            }
        }
    }

    inline fun <reified P : XmlResourceParser> P.getSplitConfigLite(): SplitConfigLite {
        var packageName: String? = null
        var splitName: String? = null
        var configForSplit: String? = null
        var versionCode = -1
        var isFeatureSplit = false
        var requiredSplitTypes: List<String>? = null
        var splitTypes: String? = null

        foldAndroidManifest(
            onManifest = {
                packageName = getAttributeValue(null, "package")
                splitName = getAttributeValue(null, "split")
                configForSplit = getAttributeValue(null, "configForSplit")
                versionCode = getAttributeIntValue(ANDROID_NAMESPACE_URI, "versionCode", 0)
                isFeatureSplit = getAttributeBooleanValue(
                    ANDROID_NAMESPACE_URI, "isFeatureSplit", false
                )
                getAttributeValue(ANDROID_NAMESPACE_URI, "requiredSplitTypes")?.let {
                    if (it.isNotEmpty()) requiredSplitTypes = it.split(',')
                }
                splitTypes = getAttributeValue(ANDROID_NAMESPACE_URI, "splitTypes")
            }
        )

        require(packageName != null) { "Expect packageName" }
        require(splitName != null) { "Expect splitName" }
        require(versionCode > 0) { "Expect versionCode" }
        return SplitConfigLite(
            packageName = packageName,
            splitName = splitName,
            configForSplit = configForSplit.orEmpty(),
            versionCode = versionCode,
            isFeatureSplit = isFeatureSplit,
            requiredSplitTypes = requiredSplitTypes.orEmpty(),
            splitTypes = splitTypes.orEmpty()
        )
    }

    fun interface BitmapFactory {
        fun toBitmap(drawable: Drawable): Bitmap
    }

    inline fun <reified P : XmlResourceParser> P.getPackageInfoLite(
        resources: Resources,
        factory: BitmapFactory
    ): PackageInfoLite {
        var packageName: String? = null
        var versionCode = -1
        var versionCodeMajor = -1
        var versionName: String? = null
        var compileSdkVersion = -1
        var minSdkVersion = -1
        var targetSdkVersion = -1
        var label: String? = null
        var icon: Bitmap? = null

        foldAndroidManifest(
            onManifest = {
                packageName = getAttributeValue(null, "package")
                versionName = getAttributeValue(ANDROID_NAMESPACE_URI, "versionName")
                versionCode = getAttributeIntValue(ANDROID_NAMESPACE_URI, "versionCode", 0)
                versionCodeMajor = getAttributeIntValue(
                    ANDROID_NAMESPACE_URI, "versionCodeMajor", 0
                )
                compileSdkVersion = getAttributeIntValue(
                    ANDROID_NAMESPACE_URI, "compileSdkVersion", 0
                )
            },
            onUsesSdk = {
                minSdkVersion = getAttributeIntValue(ANDROID_NAMESPACE_URI, "minSdkVersion", 0)
                targetSdkVersion = getAttributeIntValue(
                    ANDROID_NAMESPACE_URI, "targetSdkVersion", 0
                )
            },
            onApplication = {
                val labelId = getAttributeResourceValue(ANDROID_NAMESPACE_URI, "label", 0)
                if (labelId == 0) {
                    label = getAttributeValue(ANDROID_NAMESPACE_URI, "label")
                } else try {
                    label = resources.getString(labelId)
                } catch (_: Throwable) {
                }

                val iconId = getAttributeResourceValue(ANDROID_NAMESPACE_URI, "icon", 0)
                if (iconId != 0) try {
                    icon = factory.toBitmap(resources.getDrawable(iconId, null))
                } catch (_: Throwable) {
                }
            }
        )

        require(packageName != null) { "Expect packageName" }
        require(versionCode > 0) { "Expect versionCode" }
        return PackageInfoLite(
            packageName = packageName,
            versionCode = PackageInfoCompat.composeLongVersionCode(versionCodeMajor, versionCode),
            versionName = versionName.orEmpty(),
            compileSdkVersion = compileSdkVersion,
            minSdkVersion = minSdkVersion,
            targetSdkVersion = targetSdkVersion,
            label = label,
            icon = icon
        )
    }
}