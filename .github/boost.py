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
# No folder, multiplayer, download or settings icons on any screen
with open(BASE + MAIN, encoding="utf-8") as f:
    text = f.read()
start = text.index("                IconButton(\n                    onClick = openFileManager")
last = "                        if (!inSettingsScreen) toSettingsScreen()\n                    },\n                )\n"
end = text.index(last) + len(last)
with open(BASE + MAIN, "w", encoding="utf-8") as f:
    f.write(text[:start] + "                BlackholeAccountChip(onClick = toAccountScreen)\n" + text[end:])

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
# The settings screen's one-tap boost reuses the mod downloader
sub("ui/screens/content/BlackholeMods.kt", "private fun install(", "internal fun install(")
# Theme color, mod update button and the other extra features
shutil.copy(".github/BlackholeExtras.kt", BASE + "ui/screens/content/BlackholeExtras.kt")
CONTENT = "ui/screens/content/"
sub(CONTENT + "BlackholeMods.kt", "private val ModWhite = Color(0xFFF4F6FA)",
    "private val ModWhite: Color get() = BlackholeAccent.color")
sub(CONTENT + "BlackholeMods.kt", 'SolidButton("+ ADD MOD") { showAdd = true }',
    'UpdateModsButton(modsDir, info.minecraftVersion, loader.displayName.lowercase()) { reload++ }\n'
    '      SolidButton("+ ADD MOD") { showAdd = true }')
# Version picker and controls page
for name in ("BlackholeVersions.kt", "BlackholeControls.kt"):
    shutil.copy(".github/" + name, BASE + CONTENT + name)

# Logo and name in the top bar
import re, os
with open(BASE + MAIN, encoding="utf-8") as f:
    text = f.read()
text, n = re.subn(r'Text\(\s*text = "BLACKHOLE LAUNCHER",.*?maxLines = maxLines\s*\)', "BlackholeTitle()", text, flags=re.S)
if n != 1:
    raise SystemExit("boost.py: title not found")
text = text.replace("import com.movtery.zalithlauncher.ui.screens.content.BlackholeHome\n",
    "import com.movtery.zalithlauncher.ui.screens.content.BlackholeHome\n"
    "import com.movtery.zalithlauncher.ui.screens.content.BlackholeTitle\n")
with open(BASE + MAIN, "w", encoding="utf-8") as f:
    f.write(text)

# The old side menu of the launcher settings is gone; Blackhole Settings opens each page
with open(BASE + CONTENT + "SettingsScreen.kt", encoding="utf-8") as f:
    text = f.read()
a = text.index("            TabMenu(\n                modifier")
b = text.index("            NavigationUI(\n                key = key")
with open(BASE + CONTENT + "SettingsScreen.kt", "w", encoding="utf-8") as f:
    f.write(text[:a] + text[b:])

# Your own wallpaper, if .github/bh_wall.jpg was uploaded
if os.path.exists(".github/bh_wall.jpg"):
    os.remove(RES + "drawable-nodpi/bh_home.png")
    shutil.copy(".github/bh_wall.jpg", RES + "drawable-nodpi/bh_home.jpg")
print("boost.py: done")
