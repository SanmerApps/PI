import com.android.build.api.variant.BuildConfigField
import java.time.Instant

plugins {
    alias(libs.plugins.self.application)
    alias(libs.plugins.koin)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.parcelize)
    alias(libs.plugins.kotlin.serialization)
}

val gitCommitTag = gitCommitTag()
val gitCommitSha = gitCommitSha()
val gitCommitNum = gitCommitNum()

android {
    namespace = "dev.sanmer.pi"

    defaultConfig {
        applicationId = namespace
        versionName = libs.versions.versionName.get().let { versionName ->
            if (gitCommitTag.isEmpty()) "$versionName.$gitCommitSha" else versionName
        }
        versionCode = gitCommitNum
        ndk.abiFilters += setOf("arm64-v8a", "x86_64")
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }

    androidResources {
        generateLocaleConfig = true
        localeFilters += listOf("en", "zh-rCN")
    }

    val releaseSigning = if (hasReleaseKeyStore()) {
        signingConfigs.create("release") {
            storeFile = releaseKeyStore
            storePassword = releaseKeyStorePassword
            keyAlias = releaseKeyAlias
            keyPassword = releaseKeyPassword
            enableV3Signing = true
            enableV4Signing = true
        }
    } else {
        signingConfigs.getByName("debug")
    }

    buildTypes {
        release {
            optimization {
                enable = true
            }
        }

        all {
            signingConfig = releaseSigning
        }
    }

    packaging {
        jniLibs.excludes += setOf(
            "**/libdatastore_shared_counter.so"
        )
        resources.excludes += setOf(
            "META-INF/**",
            "kotlin/**",
            "org/**",
            "**.bin",
            "**.properties"
        )
    }

    dependenciesInfo.includeInApk = false
}

androidComponents.onVariants { variant ->
    variant.buildConfigFields?.apply {
        put("GIT_SHA", BuildConfigField("String", "\"$gitCommitSha\"", null))
        put("BUILD_TIME", BuildConfigField("long", Instant.now().toEpochMilli().toString(), null))
    }

    variant.outputs.forEach { output ->
        output.outputFileName =
            output.versionName.zip(output.versionCode) { versionName, versionCode ->
                "PI-$versionName-$versionCode-${variant.buildType}.apk"
            }
    }
}

dependencies {
    compileOnly(project(":stub"))
    implementation(project(":core"))
    implementation(project(":su"))

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.appcompat)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.ui.util)
    implementation(libs.androidx.core)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.datastore.core)
    implementation(libs.androidx.documentfile)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.service)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.appiconloader)
    implementation(libs.appiconloader.iconloaderlib)
    implementation(platform(libs.coil.bom))
    implementation(libs.coil.compose)
    implementation(platform(libs.koin.bom))
    implementation(libs.koin.android)
    implementation(libs.koin.annotations)
    implementation(libs.koin.compose)
    implementation(libs.koin.compose.viewmodel)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.protobuf)
    implementation(libs.hiddenApiBypass)
}
