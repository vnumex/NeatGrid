package com.example.neatgrid.data

import android.content.pm.ApplicationInfo
import java.io.File
import java.util.Locale
import java.util.zip.ZipFile

object ApkGameSignals {

    fun readNativeLibraryNames(applicationInfo: ApplicationInfo): Set<String> {
        val apkPaths = (listOfNotNull(applicationInfo.publicSourceDir) +
            applicationInfo.splitPublicSourceDirs.orEmpty()).distinct()
        return readNativeLibraryNamesFromPaths(applicationInfo.nativeLibraryDir, apkPaths)
    }

    fun readNativeLibraryNamesFromPaths(
        nativeLibraryDir: String?,
        apkPaths: List<String>
    ): Set<String> {
        val libraries = mutableSetOf<String>()
        if (!nativeLibraryDir.isNullOrBlank()) {
            runCatching {
                File(nativeLibraryDir).list()?.forEach { fileName ->
                    val normalized = fileName.lowercase(Locale.ROOT)
                    if (normalized.endsWith(".so")) {
                        libraries += normalized
                    }
                }
            }
        }
        apkPaths.forEach { apkPath ->
            if (apkPath.isBlank()) return@forEach
            runCatching {
                ZipFile(apkPath).use { zip ->
                    val entries = zip.entries()
                    while (entries.hasMoreElements()) {
                        val name = entries.nextElement().name
                        if (name.startsWith("lib/") && name.endsWith(".so")) {
                            libraries += name.substringAfterLast('/').lowercase(Locale.ROOT)
                        }
                    }
                }
            }
        }
        return libraries
    }
}
