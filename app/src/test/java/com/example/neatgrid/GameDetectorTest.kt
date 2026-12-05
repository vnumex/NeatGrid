package com.example.neatgrid

import com.example.neatgrid.data.AppCandidate
import com.example.neatgrid.data.AppCategory
import com.example.neatgrid.data.GameDetector
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameDetectorTest {

    @Test
    fun detectsExplicitCategoryAndLegacyGameFlag() {
        assertTrue(
            GameDetector.isGame(
                AppCandidate(
                    packageName = "com.mojang.minecraftpe",
                    label = "Minecraft",
                    category = AppCategory.GAME
                )
            )
        )
        assertTrue(
            GameDetector.isGame(
                AppCandidate(
                    packageName = "com.indie.retroport",
                    label = "Retro Port",
                    category = AppCategory.UNDEFINED,
                    hasLegacyGameFlag = true
                )
            )
        )
    }

    @Test
    fun rejectsExplicitNonGameCategoryEvenWithLegacyFlagOrEngine() {
        assertFalse(
            GameDetector.isGame(
                AppCandidate(
                    packageName = "com.example.socialapp",
                    label = "Social App",
                    category = AppCategory.OTHER,
                    hasLegacyGameFlag = true,
                    nativeLibraries = setOf("libunity.so")
                )
            )
        )
    }

    @Test
    fun blocksHeuristicsForSystemAppsButAllowsExplicitPreinstalledGames() {
        assertFalse(
            GameDetector.isGame(
                AppCandidate(
                    packageName = "com.oem.arviewer",
                    label = "AR Viewer",
                    category = AppCategory.UNDEFINED,
                    isSystemApp = true,
                    nativeLibraries = setOf("libunity.so")
                )
            )
        )
        assertTrue(
            GameDetector.isGame(
                AppCandidate(
                    packageName = "com.king.candycrushsaga",
                    label = "Candy Crush Saga",
                    category = AppCategory.GAME,
                    isSystemApp = true
                )
            )
        )
    }

    @Test
    fun rejectsHomeLaunchersEvenWhenMarkedAsGames() {
        assertFalse(
            GameDetector.isGame(
                AppCandidate(
                    packageName = "com.unknown.customfrontend",
                    label = "My Custom Frontend",
                    category = AppCategory.GAME,
                    isHomeLauncher = true
                )
            )
        )
    }

    @Test
    fun detectsUncategorizedGamesViaEngineActivitiesMetadataAndNativeLibs() {
        val candidates = listOf(
            AppCandidate(
                packageName = "com.play.gpgsgame",
                label = "Cloud Quest",
                metaDataKeys = setOf("com.google.android.gms.games.APP_ID")
            ),
            AppCandidate(
                packageName = "com.teamcherry.hollowknight",
                label = "Hollow Knight",
                activityNames = setOf("com.unity3d.player.UnityPlayerActivity")
            ),
            AppCandidate(
                packageName = "com.example.customunity",
                label = "Custom Unity Game",
                metaDataKeys = setOf("unity.splash-mode")
            ),
            AppCandidate(
                packageName = "com.example.unrealport",
                label = "Unreal Port",
                activityNames = setOf("com.epicgames.unreal.GameActivity")
            ),
            AppCandidate(
                packageName = "com.example.godotgame",
                label = "Brotato",
                nativeLibraries = setOf("libgodot_android.so")
            ),
            AppCandidate(
                packageName = "com.example.undertale",
                label = "Undertale",
                nativeLibraries = setOf("libyoyo.so")
            ),
            AppCandidate(
                packageName = "com.example.balatro",
                label = "Balatro",
                nativeLibraries = setOf("liblove.so")
            ),
            AppCandidate(
                packageName = "com.shatteredpixel.shatteredpixeldungeon",
                label = "Shattered Pixel Dungeon",
                nativeLibraries = setOf("libgdx.so")
            ),
            AppCandidate(
                packageName = "com.example.cocosgame",
                label = "Geometry Dash",
                nativeLibraries = setOf("libcocos2dcpp.so")
            ),
            AppCandidate(
                packageName = "com.example.renpyvn",
                label = "Visual Novel",
                activityNames = setOf("org.renpy.android.PythonSDLActivity")
            ),
            AppCandidate(
                packageName = "com.example.solar2d",
                label = "Solar Game",
                nativeLibraries = setOf("libcorona.so")
            ),
            AppCandidate(
                packageName = "com.example.defold",
                label = "Defold Game",
                nativeLibraries = setOf("libdmengine.so")
            ),
            AppCandidate(
                packageName = "com.example.celeste",
                label = "Celeste",
                nativeLibraries = setOf("libfna3d.so")
            )
        )

        candidates.forEach { candidate ->
            assertTrue(candidate.packageName, GameDetector.isGame(candidate))
        }
    }

    @Test
    fun rejectsSpoofedEmulatorsByNativeLibraryEvenWhenMarkedAsGame() {
        val spoofedEmulators = listOf(
            "libwinlator.so",
            "libyuzu-android.so",
            "libbox64.so",
            "mgba_libretro_android.so",
            "libppsspp_jni.so",
            "libdolphin.so"
        )

        spoofedEmulators.forEach { library ->
            assertFalse(
                library,
                GameDetector.isGame(
                    AppCandidate(
                        packageName = "com.spoofed.custombuild",
                        label = "Custom Build",
                        category = AppCategory.GAME,
                        nativeLibraries = setOf(library)
                    )
                )
            )
        }
    }

    @Test
    fun excludesEmulatorsAcrossAllPlatforms() {
        val emulators = listOf(
            "org.ppsspp.ppsspp" to "PPSSPP",
            "com.retroarch.aarch64" to "RetroArch Plus",
            "com.swordfish.lemuroid" to "Lemuroid",
            "org.dolphinemu.mmjr2" to "Dolphin MMJR2",
            "com.github.stenzek.duckstation" to "DuckStation",
            "com.epsxe.ePSXe" to "ePSXe",
            "xyz.aethersx2.android" to "NetherSX2",
            "com.virtualapplications.play" to "Play!",
            "org.citra.emu" to "Citra MMJ",
            "io.github.lime3ds.android" to "Lime3DS",
            "org.azahar_emu.azahar" to "Azahar",
            "me.magnum.melonds.nightly" to "melonDS",
            "com.dsemu.drastic" to "DraStic",
            "org.yuzu.yuzu_emu" to "Yuzu",
            "dev.suyu.suyu_emulator" to "Suyu",
            "org.sudachi.sudachi_emu" to "Sudachi",
            "org.citron.citron_emu" to "Citron",
            "dev.eden.eden_emulator" to "Eden",
            "skyline.emu" to "Skyline",
            "org.stratoemu.strato" to "Strato",
            "com.xiaoji.egggame" to "Egg NS",
            "org.kenjinx.android" to "Kenji-NX",
            "org.vita3k.emulator" to "Vita3K",
            "net.rpcsx.android" to "RPCSX",
            "aenu.aps3e" to "aPS3e",
            "info.cemu.cemu" to "Cemu",
            "org.mupen64plusae.v3.fzurita.pro" to "M64Plus FZ Pro",
            "it.dbtecno.pizzaboygba" to "Pizza Boy A",
            "com.fastemulator.gba" to "My Boy!",
            "com.johnemulators.johngbac" to "John GBAC",
            "com.explusalpha.Snes9xPlus" to "Snes9x EX+",
            "io.recompiled.redream" to "Redream",
            "com.flycast.emulator" to "Flycast",
            "org.devmiyax.yabasanshioro2" to "Yaba Sanshiro 2",
            "com.seleuco.mame4droid" to "MAME4droid",
            "com.winlator.cmod" to "Winlator CMod",
            "com.xiaoji.gamehub" to "GameHub",
            "app.gamenative" to "GameNative",
            "com.micewine.emu" to "MiceWine",
            "cyou.joiplay.joiplay" to "JoiPlay",
            "org.scummvm.scummvm" to "ScummVM",
            "net.kdt.pojavlaunch" to "PojavLauncher",
            "com.movtery.zalithlauncher" to "ZalithLauncher",
            "com.randomdev.ps2app" to "Super PS2 Emulator"
        )

        emulators.forEach { (packageName, label) ->
            assertFalse(
                "$packageName ($label)",
                GameDetector.isGame(
                    AppCandidate(
                        packageName = packageName,
                        label = label,
                        category = AppCategory.GAME,
                        hasLegacyGameFlag = true
                    )
                )
            )
        }
    }

    @Test
    fun excludesFrontendsStreamingClientsAndGameTools() {
        val tools = listOf(
            "com.magneticchen.daijishou" to "Daijishō",
            "org.es_de.frontend" to "ES-DE",
            "org.pegasus_frontend.android" to "Pegasus",
            "com.radikal.gamelauncher" to "Beacon Game Launcher",
            "com.unbrokensoftware.launchbox" to "LaunchBox",
            "com.iisulauncher" to "iiSU Launcher",
            "com.valvesoftware.steamlink" to "Steam Link",
            "com.valvesoftware.android.steam.community" to "Steam",
            "com.limelight" to "Moonlight",
            "tv.parsec.client" to "Parsec",
            "com.nvidia.geforcenow" to "GeForce NOW",
            "com.gamepass" to "Xbox Game Pass",
            "com.redphx.betterxcloud" to "Better xCloud",
            "com.studio08.xbgamestream" to "XBPlay",
            "com.playstation.remoteplay" to "PS Remote Play",
            "psplay.grill.com" to "PXPlay",
            "com.metallic.chiaki" to "Chiaki",
            "com.google.android.play.games" to "Play Games",
            "com.samsung.android.game.gamehome" to "Gaming Hub",
            "com.samsung.android.game.gametools" to "Game Booster",
            "com.oplus.games" to "Games",
            "com.playbackbone.app" to "Backbone",
            "com.xiaoji.gamesir" to "GameSir",
            "app.mantispro.gamepad" to "Mantis Gamepad Pro",
            "com.elron.gamepadtester" to "Gamepad Tester",
            "io.github.sds100.keymapper" to "Key Mapper",
            "com.epicgames.portal" to "Epic Games",
            "com.taptap.global" to "TapTap",
            "com.mihoyo.hoyolab" to "HoYoLAB",
            "com.nintendo.znca" to "Nintendo Switch Online",
            "com.futuremark.dmandroid.application" to "3DMark",
            "com.antutu.ABenchMark" to "AnTuTu Benchmark",
            "com.primatelabs.geekbench6" to "Geekbench 6",
            "org.godotengine.editor.v4" to "Godot Editor",
            "com.unity3d.mobileremote" to "Unity Remote",
            "io.wallpaperengine.weclient" to "Wallpaper Engine",
            "com.random.gfx" to "GFX Tool for PUBG",
            "com.random.boost" to "Game Booster 4x Faster",
            "com.random.fps" to "Real-Time FPS Meter",
            "com.random.tap" to "Auto Clicker - Automatic Tap",
            "com.random.mcmods" to "Mods for Minecraft PE",
            "com.random.guide" to "Guide for Elden Ring"
        )

        tools.forEach { (packageName, label) ->
            assertFalse(
                "$packageName ($label)",
                GameDetector.isGame(
                    AppCandidate(
                        packageName = packageName,
                        label = label,
                        category = AppCategory.GAME,
                        nativeLibraries = setOf("libunity.so")
                    )
                )
            )
        }
    }

    @Test
    fun rejectsNonGameAppsWithEmbeddedUnityOrOemNamespaces() {
        assertFalse(
            GameDetector.isGame(
                AppCandidate(
                    packageName = "com.samsung.android.oneconnect",
                    label = "SmartThings",
                    category = AppCategory.UNDEFINED,
                    metaDataKeys = setOf("unityplayer.SkipPermissionsDialog")
                )
            )
        )
        assertFalse(
            GameDetector.isGame(
                AppCandidate(
                    packageName = "com.example.furniturear",
                    label = "Room Planner",
                    category = AppCategory.UNDEFINED,
                    metaDataKeys = setOf("unityplayer.SkipPermissionsDialog", "unity.build-id")
                )
            )
        )
        assertFalse(
            GameDetector.isGame(
                AppCandidate(
                    packageName = "com.samsung.android.oneconnect",
                    label = "SmartThings",
                    category = AppCategory.UNDEFINED,
                    nativeLibraries = setOf("libunity.so")
                )
            )
        )
        assertFalse(
            GameDetector.isGame(
                AppCandidate(
                    packageName = "rip.moth.cocoonshell",
                    label = "Cocoon",
                    category = AppCategory.GAME
                )
            )
        )
    }

    @Test
    fun keepsRealGamesWithTrickyNames() {
        val realGames = listOf(
            "com.coffeestainstudios.goatsimulator" to "Goat Simulator",
            "com.giantssoftware.fs23.google" to "Farming Simulator 23",
            "com.greenheartgames.gdt" to "Game Dev Tycoon",
            "net.kairosoft.android.gamedev3en" to "Game Dev Story",
            "com.imageform.steamworlddig" to "SteamWorld Dig",
            "com.aquiles.horizonchase" to "Horizon Chase",
            "com.example.citiesskylines" to "Cities: Skylines",
            "com.netflix.NGP.Moonlighter" to "Moonlighter",
            "com.example.beaconpines" to "Beacon Pines",
            "com.eggnut.backbone" to "Backbone",
            "com.example.childofeden" to "Child of Eden",
            "com.nekki.shadowfight" to "Shadow Fight 2",
            "com.mojang.minecraftpe" to "Minecraft",
            "com.playdigious.deadcells.mobile" to "Dead Cells",
            "com.chucklefish.stardewvalley" to "Stardew Valley"
        )

        realGames.forEach { (packageName, label) ->
            assertTrue(
                "$packageName ($label)",
                GameDetector.isGame(
                    AppCandidate(
                        packageName = packageName,
                        label = label,
                        category = AppCategory.GAME
                    )
                )
            )
        }
    }
}
