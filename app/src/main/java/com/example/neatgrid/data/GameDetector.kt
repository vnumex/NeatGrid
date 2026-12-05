package com.example.neatgrid.data

import java.util.Locale

enum class AppCategory {
    GAME,
    OTHER,
    UNDEFINED
}

data class AppCandidate(
    val packageName: String,
    val label: String = "",
    val activityNames: Set<String> = emptySet(),
    val category: AppCategory = AppCategory.UNDEFINED,
    val hasLegacyGameFlag: Boolean = false,
    val isSystemApp: Boolean = false,
    val isHomeLauncher: Boolean = false,
    val metaDataKeys: Set<String> = emptySet(),
    val nativeLibraries: Set<String> = emptySet()
)

object GameDetector {

    private val gameEngineActivityPrefixes = listOf(
        "com.unity3d.player.",
        "com.epicgames.ue4.",
        "com.epicgames.unreal.",
        "org.godotengine.godot.",
        "com.godot.game.",
        "com.yoyogames.runner.",
        "org.cocos2dx.",
        "com.cocos.game.",
        "org.renpy.android.",
        "com.ansca.corona.",
        "com.dynamo.android.",
        "com.giderosmobile.android.",
        "org.love2d.android."
    )

    private val gameEngineActivitySuffixes = listOf(
        ".unityplayeractivity",
        ".unityplayergameactivity"
    )

    private val gameMetaDataExactKeys = setOf(
        "com.google.android.gms.games.app_id",
        "unity.splash-mode"
    )

    private val oemVendorPrefixes = listOf(
        "com.samsung.",
        "com.sec.android.",
        "com.android.",
        "com.google.android.",
        "com.miui.",
        "com.xiaomi.",
        "com.oplus.",
        "com.coloros.",
        "com.oneplus.",
        "com.huawei.",
        "com.motorola.",
        "com.sonymobile.",
        "com.lge."
    )

    private val gameMetaDataPrefixes = listOf(
        "com.epicgames.ue4.",
        "com.epicgames.unreal.",
        "com.yoyogames.runner."
    )

    private val gameEngineNativeLibraries = setOf(
        "libunity.so",
        "libue4.so",
        "libunreal.so",
        "libgodot_android.so",
        "libyoyo.so",
        "libgdx.so",
        "libcocos2dcpp.so",
        "libcocos2dlua.so",
        "libcocos2djs.so",
        "libcocos.so",
        "libcocos2d.so",
        "libcorona.so",
        "libdmengine.so",
        "liblove.so",
        "librenpython.so",
        "libgideros.so",
        "libmonogame.so",
        "libfna3d.so",
        "libminecraftpe.so"
    )

    fun isDefinitelyExcluded(candidate: AppCandidate): Boolean {
        return candidate.isHomeLauncher ||
            GameToolFilter.isExcluded(candidate.packageName, candidate.label) ||
            hasEmulatorNativeLibrary(candidate.nativeLibraries)
    }

    fun isExplicitGame(candidate: AppCandidate): Boolean {
        return candidate.category == AppCategory.GAME ||
            (candidate.hasLegacyGameFlag && candidate.category == AppCategory.UNDEFINED)
    }

    fun canUseHeuristicDetection(candidate: AppCandidate): Boolean {
        return !candidate.isSystemApp &&
            candidate.category == AppCategory.UNDEFINED &&
            !isOemVendorPackage(candidate.packageName)
    }

    private fun isOemVendorPackage(packageName: String): Boolean {
        val normalized = packageName.lowercase(Locale.ROOT)
        return oemVendorPrefixes.any { normalized.startsWith(it) }
    }

    fun hasEmulatorNativeLibrary(nativeLibraries: Set<String>): Boolean {
        return GameToolFilter.hasEmulatorNativeLibrary(nativeLibraries)
    }

    fun hasGameEngineActivity(activityNames: Set<String>): Boolean {
        return activityNames.any { activityName ->
            val normalized = activityName.lowercase(Locale.ROOT)
            gameEngineActivityPrefixes.any { normalized.startsWith(it) } ||
                gameEngineActivitySuffixes.any { normalized.endsWith(it) }
        }
    }

    fun hasGameMetaData(metaDataKeys: Set<String>): Boolean {
        return metaDataKeys.any { key ->
            val normalized = key.lowercase(Locale.ROOT)
            normalized in gameMetaDataExactKeys ||
                gameMetaDataPrefixes.any { normalized.startsWith(it) }
        }
    }

    fun hasGameEngineNativeLibrary(nativeLibraries: Set<String>): Boolean {
        return nativeLibraries.any { library ->
            library.lowercase(Locale.ROOT) in gameEngineNativeLibraries
        }
    }

    fun isGame(candidate: AppCandidate): Boolean {
        if (isDefinitelyExcluded(candidate)) return false
        if (isExplicitGame(candidate)) return true
        if (!canUseHeuristicDetection(candidate)) return false
        return hasGameEngineActivity(candidate.activityNames) ||
            hasGameMetaData(candidate.metaDataKeys) ||
            hasGameEngineNativeLibrary(candidate.nativeLibraries)
    }
}
