"""Blackhole performance changes, applied to the source just before the APK is built."""
import re

BASE = "ZalithLauncher/src/main/java/com/movtery/zalithlauncher/"


def sub(path, old, new):
    with open(BASE + path, encoding="utf-8") as f:
        text = f.read()
    if old not in text:
        raise SystemExit("boost.py: not found in " + path + ": " + old)
    with open(BASE + path, "w", encoding="utf-8") as f:
        f.write(text.replace(old, new, 1))


# Top bar shows only the name. The "Unofficial Modified Version" notice that the
# licence requires is on the startup screen in BlackholeHome.kt.
sub("ui/screens/main/MainScreen.kt", r"  \u2022  Unofficial Modified Version", "")

# G1GC flags on every launch. User-set collector flags are removed first,
# because Java refuses to start with two garbage collectors.
# -Dfml.ignoreInvalidMinecraftCertificates=true is already set by the launcher.
FLAGS = """        listOf(
            "-XX:+UseZGC", "-XX:+UseShenandoahGC", "-XX:+UseParallelGC", "-XX:+UseSerialGC",
            "-XX:+UseG1GC", "-XX:-UseG1GC", "-XX:+UnlockExperimentalVMOptions",
            "-XX:G1NewSizePercent", "-XX:G1ReservePercent",
            "-XX:MaxGCPauseMillis", "-XX:G1HeapRegionSize"
        ).forEach { args.purgeArg(it) }
        args.add("-XX:+UseG1GC")
        args.add("-XX:+UnlockExperimentalVMOptions")
        args.add("-XX:G1NewSizePercent=20")
        args.add("-XX:G1ReservePercent=20")
        args.add("-XX:MaxGCPauseMillis=50")
        // 32M regions only suit large heaps; a small heap needs smaller regions
        args.add("-XX:G1HeapRegionSize=" + if (ramAllocation >= 4096) "32M" else "8M")

"""
LAUNCHER = "game/launch/Launcher.kt"
MARK = "        // Some phones are not using the right number of cores, fix that\n"
sub(LAUNCHER, MARK, FLAGS + MARK)

# Free memory and raise priority on the thread that starts Java
START = "        val exitCode = VMLauncher.launchJVM(args.toTypedArray())\n"
PREPARE = """        runCatching { coil3.SingletonImageLoader.get(context).memoryCache?.clear() }
        System.gc()
        runCatching {
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_URGENT_DISPLAY)
        }

"""
sub(LAUNCHER, START, PREPARE + START)

# Defaults for new installs: sustained performance on, 80% resolution
sub("setting/RendererSettings.kt",
    'boolSetting("sustainedPerformance", false)', 'boolSetting("sustainedPerformance", true)')
sub("setting/RendererSettings.kt",
    'intSetting("resolutionRatio", 100, 25..300)', 'intSetting("resolutionRatio", 80, 25..300)')
# Black and grey theme by default, instead of the phone's wallpaper colours
SETTINGS = "setting/LauncherSettings.kt"
sub(SETTINGS,
    "if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) ColorThemeType.DYNAMIC\n        else ColorThemeType.EMBERMIRE",
    "ColorThemeType.URBAN_ASH")
sub(SETTINGS,
    'enumSetting("launcherDarkMode", DarkMode.FollowSystem)', 'enumSetting("launcherDarkMode", DarkMode.Enable)')
# Home screen top bar: account name instead of the four icons
import shutil
shutil.copy(".github/BlackholeMods.kt", BASE + "ui/screens/content/BlackholeMods.kt")
MAIN = "ui/screens/main/MainScreen.kt"
sub(MAIN, "import com.movtery.zalithlauncher.ui.screens.content.AccountManageScreen\n",
    "import com.movtery.zalithlauncher.ui.screens.content.AccountManageScreen\n"
    "import com.movtery.zalithlauncher.ui.screens.content.BlackholeAccountChip\n"
    "import com.movtery.zalithlauncher.ui.screens.content.FirstLoginMenu\n")
sub(MAIN, "                openFileManager = {\n",
    """                toAccountScreen = {
                    screenBackStackModel.mainScreen.navigateTo(
                        screenKey = NestedNavKey.AccountManager(FirstLoginMenu.NONE),
                        useClassEquality = true
                    )
                },
                openFileManager = {
""")
sub(MAIN, "    openFileManager: () -> Unit,\n",
    "    toAccountScreen: () -> Unit,\n    openFileManager: () -> Unit,\n")
sub(MAIN, """                IconButton(
                    onClick = openFileManager""", """                if (inLauncherScreen) {
                    BlackholeAccountChip(onClick = toAccountScreen)
                } else {
                IconButton(
                    onClick = openFileManager""")
sub(MAIN, """                        if (!inSettingsScreen) toSettingsScreen()
                    },
                )
""", """                        if (!inSettingsScreen) toSettingsScreen()
                    },
                )
                }
""")
# Settings and account screens
shutil.copy(".github/BlackholeScreens.kt", BASE + "ui/screens/content/BlackholeScreens.kt")

# Blackhole logo on the opening and loading screens too
RES = "ZalithLauncher/src/main/res/"
splash = RES + "drawable/splash_launcher.xml"
with open(splash, encoding="utf-8") as f:
    xml = f.read()
if "@drawable/ic_launcher_foreground" not in xml:
    raise SystemExit("boost.py: splash logo not found")
with open(splash, "w", encoding="utf-8") as f:
    f.write(xml.replace("@drawable/ic_launcher_foreground", "@drawable/bh_fg"))
shutil.copy(RES + "drawable-nodpi/bh_fg.png", RES + "drawable/img_launcher.png")
print("boost.py: done")
