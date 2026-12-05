package com.example.neatgrid.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.drawable.Drawable
import android.os.Build
import java.text.Collator

class AppsRepository(private val context: Context) {
    fun getLaunchableApps(): List<AppInfo> {
        return getLaunchableActivities()
            .map { resolveInfo -> resolveInfo.toAppInfo() }
            .sortedByLabel()
    }

    fun getInstalledGamePackages(): Set<String> {
        return gameActivities().mapTo(mutableSetOf()) { it.activityInfo.packageName }
    }

    fun getInstalledGames(packageNames: Set<String>): List<AppInfo> {
        if (packageNames.isEmpty()) return emptyList()
        return gameActivities(onlyPackages = packageNames)
            .map { resolveInfo -> resolveInfo.toAppInfo() }
            .distinctBy { it.packageName }
            .sortedByLabel()
    }

    private fun gameActivities(onlyPackages: Set<String>? = null): List<ResolveInfo> {
        val homeLaunchers = getHomeLauncherPackages()
        val selfPackage = context.packageName
        val launchable = getLaunchableActivities()
            .filter { resolveInfo ->
                val packageName = resolveInfo.activityInfo.packageName
                packageName != selfPackage && (onlyPackages == null || packageName in onlyPackages)
            }
        return launchable
            .groupBy { it.activityInfo.packageName }
            .values
            .mapNotNull { activities ->
                val primary = activities.first()
                if (isDetectedGame(primary, activities, homeLaunchers)) primary else null
            }
    }

    private fun isDetectedGame(
        primary: ResolveInfo,
        activities: List<ResolveInfo>,
        homeLaunchers: Set<String>
    ): Boolean {
        val packageName = primary.activityInfo.packageName
        val appInfo = primary.activityInfo.applicationInfo
        val label = loadCleanLabel(primary)
        val category = appInfo.toAppCategory()
        @Suppress("DEPRECATION")
        val hasLegacyGameFlag = (appInfo.flags and ApplicationInfo.FLAG_IS_GAME) != 0
        val isSystemApp = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
        val isHomeLauncher = packageName in homeLaunchers
        val activityNames = activities.mapTo(mutableSetOf()) { it.activityInfo.name.orEmpty() }

        val baseCandidate = AppCandidate(
            packageName = packageName,
            label = label,
            activityNames = activityNames,
            category = category,
            hasLegacyGameFlag = hasLegacyGameFlag,
            isSystemApp = isSystemApp,
            isHomeLauncher = isHomeLauncher
        )

        if (GameDetector.isDefinitelyExcluded(baseCandidate)) return false

        if (GameDetector.isExplicitGame(baseCandidate)) {
            val nativeLibs = ApkGameSignals.readNativeLibraryNames(appInfo)
            return !GameDetector.hasEmulatorNativeLibrary(nativeLibs)
        }

        if (!GameDetector.canUseHeuristicDetection(baseCandidate)) return false

        if (GameDetector.hasGameEngineActivity(activityNames)) {
            val nativeLibs = ApkGameSignals.readNativeLibraryNames(appInfo)
            return !GameDetector.hasEmulatorNativeLibrary(nativeLibs)
        }

        val metaDataKeys = readMetaDataKeys(packageName)
        val nativeLibs = ApkGameSignals.readNativeLibraryNames(appInfo)
        return GameDetector.isGame(
            baseCandidate.copy(
                metaDataKeys = metaDataKeys,
                nativeLibraries = nativeLibs
            )
        )
    }

    private fun getHomeLauncherPackages(): Set<String> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = if (Build.VERSION.SDK_INT >= 33) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
        return resolved.mapTo(mutableSetOf()) { it.activityInfo.packageName }
    }

    private fun readMetaDataKeys(packageName: String): Set<String> {
        val pm = context.packageManager
        val appInfo = runCatching {
            if (Build.VERSION.SDK_INT >= 33) {
                pm.getApplicationInfo(
                    packageName,
                    PackageManager.ApplicationInfoFlags.of(PackageManager.GET_META_DATA.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(packageName, PackageManager.GET_META_DATA)
            }
        }.getOrNull() ?: return emptySet()
        return appInfo.metaData?.keySet()?.toSet().orEmpty()
    }

    private fun ApplicationInfo.toAppCategory(): AppCategory {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return AppCategory.UNDEFINED
        return when (category) {
            ApplicationInfo.CATEGORY_GAME -> AppCategory.GAME
            ApplicationInfo.CATEGORY_UNDEFINED -> AppCategory.UNDEFINED
            else -> AppCategory.OTHER
        }
    }

    private fun getLaunchableActivities(): List<ResolveInfo> {
        val pm: PackageManager = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

        return if (Build.VERSION.SDK_INT >= 33) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
    }

    private fun ResolveInfo.toAppInfo(): AppInfo {
        val pm = context.packageManager
        val packageName = activityInfo.packageName
        val icon = loadIcon(pm)
        return AppInfo(label = loadCleanLabel(this), packageName = packageName, icon = icon)
    }

    fun getAppInfo(
        packageName: String,
        knownIcon: Drawable? = null,
        knownLabel: String? = null
    ): AppInfo? {
        val pm = context.packageManager
        val intent = pm.getLaunchIntentForPackage(packageName) ?: return null
        val resolveInfo = if (Build.VERSION.SDK_INT >= 33) {
            pm.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.resolveActivity(intent, 0)
        } ?: return null

        val icon = knownIcon ?: resolveInfo.loadIcon(pm)
        val label = knownLabel ?: loadCleanLabel(resolveInfo)
        return AppInfo(label = label, packageName = packageName, icon = icon)
    }

    private fun loadCleanLabel(resolveInfo: ResolveInfo): String {
        val pm = context.packageManager
        var label = resolveInfo.loadLabel(pm).toString()
        if (label.startsWith("@")) {
            try {
                val packageName = resolveInfo.activityInfo.packageName
                val resources = pm.getResourcesForApplication(packageName)
                val resName = label.substringAfter("@")
                val resId = resources.getIdentifier(resName, null, packageName)
                if (resId != 0) {
                    label = resources.getString(resId)
                } else {
                    val labelRes = resolveInfo.activityInfo.labelRes.takeIf { it != 0 }
                        ?: resolveInfo.activityInfo.applicationInfo.labelRes
                    if (labelRes != 0) {
                        label = resources.getString(labelRes)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        return label
    }

    private fun List<AppInfo>.sortedByLabel(): List<AppInfo> {
        val collator = Collator.getInstance()
        return sortedWith(compareBy(collator) { it.label })
    }
}
