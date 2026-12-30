package dev.sanmer.pi.core.delegate

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.IPackageManager
import android.content.pm.IPackageManagerV37
import android.content.pm.PackageInfo
import android.content.pm.ResolveInfo
import android.os.IBinder
import android.os.ServiceManager
import android.os.SystemProperties
import dev.rikka.tools.refine.Refine
import dev.sanmer.pi.core.compat.BuildCompat

class PackageManagerDelegate(
    private val proxy: IBinder.() -> IBinder = { this }
) {
    private val packageManager by lazy {
        IPackageManager.Stub.asInterface(
            ServiceManager.getService("package").proxy()
        )
    }

    fun getApplicationInfo(packageName: String, flags: Int, userId: Int): ApplicationInfo? {
        return if (BuildCompat.atLeastT) {
            packageManager.getApplicationInfo(packageName, flags.toLong(), userId)
        } else {
            packageManager.getApplicationInfo(packageName, flags, userId)
        }
    }

    fun getPackageInfo(packageName: String, flags: Int, userId: Int): PackageInfo? {
        return if (BuildCompat.atLeastT) {
            packageManager.getPackageInfo(packageName, flags.toLong(), userId)
        } else {
            packageManager.getPackageInfo(packageName, flags, userId)
        }
    }

    fun getPackageUid(packageName: String, flags: Int, userId: Int): Int {
        return if (BuildCompat.atLeastT) {
            packageManager.getPackageUid(packageName, flags.toLong(), userId)
        } else {
            packageManager.getPackageUid(packageName, flags, userId)
        }
    }

    fun getInstalledPackages(flags: Int, userId: Int): List<PackageInfo> {
        return when {
            BuildCompat.atLeast37 -> Refine.unsafeCast<IPackageManagerV37>(packageManager)
                .getInstalledPackages(flags.toLong(), userId)

            BuildCompat.atLeastT -> packageManager.getInstalledPackages(flags.toLong(), userId)
            else -> packageManager.getInstalledPackages(flags, userId)
        }.list
    }

    fun getInstalledApplications(flags: Int, userId: Int): List<ApplicationInfo> {
        return if (BuildCompat.atLeastT) {
            packageManager.getInstalledApplications(flags.toLong(), userId)
        } else {
            packageManager.getInstalledApplications(flags, userId)
        }.list
    }

    fun queryIntentActivities(
        intent: Intent,
        resolvedType: String?,
        flags: Int,
        userId: Int
    ): List<ResolveInfo> {
        return if (BuildCompat.atLeastT) {
            packageManager.queryIntentActivities(intent, resolvedType, flags.toLong(), userId)
        } else {
            packageManager.queryIntentActivities(intent, resolvedType, flags, userId)
        }.list
    }

    fun getPackagesForUid(uid: Int): List<String> {
        return packageManager.getPackagesForUid(uid).toList()
    }

    fun getLaunchIntentForPackage(packageName: String, userId: Int): Intent? {
        val intentToResolve = Intent(Intent.ACTION_MAIN)
        intentToResolve.addCategory(Intent.CATEGORY_LAUNCHER)
        intentToResolve.setPackage(packageName)

        val ris = queryIntentActivities(intentToResolve, null, 0, userId)
        if (ris.isEmpty()) return null

        val intent = Intent(intentToResolve)
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        intent.setClassName(ris[0].activityInfo.packageName, ris[0].activityInfo.name)
        return intent
    }

    fun clearApplicationProfileData(packageName: String) {
        packageManager.clearApplicationProfileData(packageName)
    }

    fun performDexOpt(packageName: String): Boolean {
        return packageManager.performDexOptMode(
            packageName,
            SystemProperties.getBoolean("dalvik.vm.usejitprofiles", false),
            SystemProperties.get("pm.dexopt.install", "speed-profile"),
            true,
            true,
            null
        )
    }
}