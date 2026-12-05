package com.example.neatgrid

import com.example.neatgrid.data.ApkGameSignals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ApkGameSignalsTest {

    @Test
    fun readsNativeLibrariesFromDirectoryAndApkSplits() {
        val root = Files.createTempDirectory("apk-game-signals-test").toFile()
        try {
            val nativeDir = File(root, "native").apply { mkdirs() }
            File(nativeDir, "libGDX.so").writeText("binary")
            File(nativeDir, "readme.txt").writeText("ignored")

            val baseApk = File(root, "base.apk")
            ZipOutputStream(FileOutputStream(baseApk)).use { zip ->
                zip.putNextEntry(ZipEntry("lib/arm64-v8a/libUnity.so"))
                zip.closeEntry()
                zip.putNextEntry(ZipEntry("assets/lib/notalib.so"))
                zip.closeEntry()
                zip.putNextEntry(ZipEntry("lib/arm64-v8a/notes.txt"))
                zip.closeEntry()
            }

            val splitApk = File(root, "split_config.arm64_v8a.apk")
            ZipOutputStream(FileOutputStream(splitApk)).use { zip ->
                zip.putNextEntry(ZipEntry("lib/arm64-v8a/libyoyo.so"))
                zip.closeEntry()
            }

            val libraries = ApkGameSignals.readNativeLibraryNamesFromPaths(
                nativeLibraryDir = nativeDir.absolutePath,
                apkPaths = listOf(baseApk.absolutePath, splitApk.absolutePath)
            )

            assertEquals(setOf("libgdx.so", "libunity.so", "libyoyo.so"), libraries)
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun handlesMissingNullAndCorruptPathsGracefully() {
        val root = Files.createTempDirectory("apk-game-signals-corrupt").toFile()
        try {
            val corruptApk = File(root, "corrupt.apk").apply { writeText("not a zip") }

            val libraries = ApkGameSignals.readNativeLibraryNamesFromPaths(
                nativeLibraryDir = File(root, "does-not-exist").absolutePath,
                apkPaths = listOf("", File(root, "missing.apk").absolutePath, corruptApk.absolutePath)
            )

            assertTrue(libraries.isEmpty())
            assertTrue(ApkGameSignals.readNativeLibraryNamesFromPaths(null, emptyList()).isEmpty())
        } finally {
            root.deleteRecursively()
        }
    }
}
