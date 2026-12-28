/*
 * BlackHole-Client (FPS Optimized Edition)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.movtery.zalithlauncher.game.launch

import android.app.Activity
import android.os.Build
import android.os.Parcelable
import android.widget.Toast
import androidx.annotation.Keep
import androidx.compose.ui.unit.IntSize
import com.movtery.zalithlauncher.BuildConfig
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.ZLApplication
import com.movtery.zalithlauncher.bridge.LoggerBridge.appendInfo
import com.movtery.zalithlauncher.bridge.LoggerBridge.appendTitle
import com.movtery.zalithlauncher.bridge.ZLBridge
import com.movtery.zalithlauncher.components.jre.Jre
import com.movtery.zalithlauncher.components.jre.findJnaLibraryVersion
import com.movtery.zalithlauncher.components.jre.findJnaNativeDir
import com.movtery.zalithlauncher.components.jre.resolveJnaNativeVersion
import com.movtery.zalithlauncher.context.readAssetFile
import com.movtery.zalithlauncher.game.account.Account
import com.movtery.zalithlauncher.game.account.AccountType
import com.movtery.zalithlauncher.game.account.offline.OfflineYggdrasilServer
import com.movtery.zalithlauncher.game.addons.modloader.ModLoader
import com.movtery.zalithlauncher.game.multirt.Runtime
import com.movtery.zalithlauncher.game.multirt.RuntimesManager
import com.movtery.zalithlauncher.game.plugin.Plugin
import com.movtery.zalithlauncher.game.plugin.driver.DriverPluginManager
import com.movtery.zalithlauncher.game.plugin.renderer.RendererPluginManager
import com.movtery.zalithlauncher.game.renderer.ConfigurableRenderer
import com.movtery.zalithlauncher.game.renderer.RendererLaunchConfig
import com.movtery.zalithlauncher.game.renderer.Renderers
import com.movtery.zalithlauncher.game.renderer.getSfpewLibraryPath
import com.movtery.zalithlauncher.game.renderer.isSfpewEnabledFor
import com.movtery.zalithlauncher.game.renderer.prepareRendererLaunchConfig
import com.movtery.zalithlauncher.game.support.touch_controller.ControllerProxy
import com.movtery.zalithlauncher.game.version.installed.GraphicsApi
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.game.version.installed.VersionInfoParser
import com.movtery.zalithlauncher.game.version.installed.utils.isLowerVer
import com.movtery.zalithlauncher.game.versioninfo.models.GameManifest
import com.movtery.zalithlauncher.path.LibPath
import com.movtery.zalithlauncher.path.PathManager
import com.movtery.zalithlauncher.setting.GameSettings
import com.movtery.zalithlauncher.utils.GSON
import com.movtery.zalithlauncher.utils.device.Architecture
import com.movtery.zalithlauncher.utils.file.child
import com.movtery.zalithlauncher.utils.file.ensureDirectorySilently
import com.movtery.zalithlauncher.utils.logging.Logger
import com.movtery.zalithlauncher.utils.string.isEqualTo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.parcelize.Parcelize
import org.lwjgl.glfw.CallbackBridge
import java.io.File
import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.egl.EGLContext

private const val TAG = "GameLauncher"

@Keep
@Parcelize
class LaunchConfig(
    val version: Version,
    val account: Account,
): Parcelable

class GameLauncher(
    private val activity: Activity,
    config: LaunchConfig,
    onExit: (code: Int, isSignal: Boolean) -> Unit,
    openPath: (folder: File) -> Unit
) : Launcher(onExit, openPath) {
    private lateinit var gameManifest: GameManifest
    private var jnaDir: File? = null
    private var configuredRenderer: RendererLaunchConfig? = null
    private val offlineServer = OfflineYggdrasilServer(0)

    private val version = config.version
    private val usingAccount = if (version.offlineAccountLogin) {
        config.account.copy(
            accountType = AccountType.Local
        )
    } else {
        config.account
    }

    suspend fun initRendererConfig() {
        if (!Renderers.isCurrentRendererValid()) {
            val renderer = Renderers.setCurrentRenderer(version.getRenderer())
            version.setRendererInfo(renderer.getRendererName(), renderer is Plugin)
        }

        configuredRenderer = withContext(Dispatchers.IO) {
            (Renderers.getCurrentRenderer() as? ConfigurableRenderer)?.let { renderer ->
                prepareRendererLaunchConfig(renderer, version)
            }
        }
    }

    override fun exit() {
        offlineServer.stop()
    }

    override suspend fun launch(screenSize: IntSize): Int {
        val manifest = GSON.fromJson(File(version.getVersionPath(), "${version.getVersionName()}.json").readText(), GameManifest::class.java)
        val clientJar = manifest.inheritsFrom?.let { inheritsFrom ->
            version.getInheritedClientJar(inheritsFrom)
        } ?: version.getClientJar()

        gameManifest = version.launchManifest?.let { json ->
            runCatching {
                GSON.fromJson(json, GameManifest::class.java)
            }.onFailure {
                Logger.warning(TAG, "Failed to parse the carried launch manifest", it)
            }.getOrNull()
        } ?: VersionInfoParser(version)
            .setManifest(manifest)
            .setInheriting()
            .build()

        jnaDir = findJnaLibraryVersion(gameManifest)?.let { jnaVersion ->
            val abi = Architecture.archAsStringAndroid(Architecture.getDeviceArchitecture())
            val nativeVersion = resolveJnaNativeVersion(jnaVersion)
            val downloadRoot = File(LibPath.JNA_DOWNLOADS, abi)
            val dir = findJnaNativeDir(LibPath.JNA, jnaVersion)
                ?: findJnaNativeDir(downloadRoot, jnaVersion)
            if (dir != null) {
                Logger.info(TAG, "JNA native resolved: $jnaVersion -> ${dir.name} (${dir.absolutePath})")
            } else {
                Logger.warning(TAG, "JNA native unavailable: $jnaVersion -> $nativeVersion ($abi), using launcher default")
            }
            dir
        }

        CallbackBridge.nativeSetUseInputStackQueue(gameManifest.arguments != null)

        val customArgs = version.getJvmArgs().takeIf { it.isNotBlank() } ?: GameSettings.jvmArgs.getValue()
        val javaRuntime = getRuntime()

        printLauncherInfo(
            javaArguments = customArgs.takeIf { it.isNotEmpty() } ?: "NONE",
            javaRuntime = javaRuntime,
        )

        initLwjglComponent(activity, detectLwjglVersion(gameManifest))

        return launchGame(
            screenSize = screenSize,
            clientJar = clientJar,
            javaRuntime = javaRuntime,
            customArgs = customArgs,
        )
    }

    override fun MutableMap<String, String>.putJavaArgs() {
        val versionInfo = version.getVersionInfo()
        val is172 = (versionInfo?.minecraftVersion ?: "0.0").isEqualTo("1.7.2")
        if (is172 && versionInfo?.hasLoader(ModLoader.FORGE) == true) {
            Logger.debug(TAG, "Is Forge 1.7.2, use the patched sorting method.")
            put("sort.patch", "true")
        }

        put("java.awt.headless", "false")
        put("sun.java2d.opengl", "false")
        put("prism.order", "sw")

        jnaDir?.let { dir ->
            val dirPath = dir.absolutePath
            put("jna.boot.library.path", dirPath)
        }
    }

    override fun chdir(): String {
        return version.getGameDir().absolutePath
    }

    override fun getMinecraftPath(): String = version.getGameHome()

    override fun getLogFile(): File = version.getLatestLog()

    override fun initEnv(screenSize: IntSize): MutableMap<String, String> {
        val envMap = super.initEnv(screenSize)

        val driver = DriverPluginManager.getDriver(version.getDriver())
        envMap["DRIVER_PATH"] = driver.path
        envMap["DRIVER_LIB"] = driver.lib
        envMap["DRIVER_GPU"] = driver.gpu.id
        envMap["POJAV_ZINK_PREFER_SYSTEM_DRIVER"] = if (version.isZinkPreferSystemDriverEnabled()) "1" else "0"

        // BlackHole-Client FPS Boost: Big CPU core priority & persistent shader cache
        envMap["POJAV_BIG_CORE_AFFINITY"] = "1"
        envMap["MESA_GLSL_CACHE_DISABLE"] = "false"
        envMap["MESA_GLSL_CACHE_MAX_SIZE"] = "256M"

        checkAndUsedJSPH(envMap, runtime)
        version.getVersionInfo()?.loaderInfos?.forEach { info ->
            info.getLoaderEnvKey()?.let { loaderKey ->
                envMap[loaderKey] = "1"
            }
        }
        if (Renderers.isCurrentRendererValid()) {
            setRendererEnv(envMap, version, configuredRenderer)
        }
        envMap["ZALITH_VERSION_CODE"] = BuildConfig.VERSION_CODE.toString()

        if (File(version.getGameDir(), "config/lwjgl3ify.cfg").isFile()) {
            val xdgDataHome = File(version.getGameDir(), ".local/share")
            if (!xdgDataHome.isDirectory) xdgDataHome.mkdirs()
            envMap["XDG_DATA_HOME"] = xdgDataHome.absolutePath
        }
        return envMap
    }

    override fun dlopenEngine() {
        super.dlopenEngine()
        appendTitle("DLOPEN Renderer")

        RendererPluginManager.selectedRendererPlugin?.let { renderer ->
            val libs by renderer.getDlopenLibrary()
            libs.forEach { libPath ->
                ZLBridge.dlopen(libPath)
            }
        }

        val rendererLib = getRendererLibrary() ?: return
        if (!ZLBridge.dlopen(rendererLib) && !ZLBridge.dlopen(findInLdLibPath(rendererLib))) {
            Logger.error(TAG, "Failed to load renderer $rendererLib")
        }
    }

    override fun progressFinalUserArgs(args: MutableList<String>, ramAllocation: Int) {
        // Cap max allocation safely on 3GB/4GB RAM devices to prevent Android OOM kills
        val safeRam = ramAllocation.coerceAtMost(2200)
        super.progressFinalUserArgs(args, safeRam)

        // BlackHole-Client FPS Boost: Low-latency G1GC & JIT optimizations for Snapdragon 665
        val hasCustomGc = args.any { it.startsWith("-XX:+Use") && it.endsWith("GC") }
        if (!hasCustomGc) {
            args.add("-XX:+UseG1GC")
            args.add("-XX:+ParallelRefProcEnabled")
            args.add("-XX:MaxGCPauseMillis=25")
            args.add("-XX:+UnlockExperimentalVMOptions")
            args.add("-XX:+DisableExplicitGC")
            args.add("-XX:+AlwaysPreTouch")
            args.add("-XX:G1NewSizePercent=20")
            args.add("-XX:G1MaxNewSizePercent=35")
            args.add("-XX:G1HeapRegionSize=8M")
            args.add("-XX:G1ReservePercent=15")
            args.add("-XX:G1HeapWastePercent=5")
            args.add("-XX:G1MixedGCCountTarget=4")
            args.add("-XX:InitiatingHeapOccupancyPercent=20")
            args.add("-XX:SurvivorRatio=32")
            args.add("-XX:+PerfDisableSharedMem")
            args.add("-XX:MaxTenuringThreshold=1")
            args.add("-XX:ReservedCodeCacheSize=128M")
            args.add("-XX:+TieredCompilation")
        }

        if (Renderers.isCurrentRendererValid()) {
            args.add("-Dorg.lwjgl.opengl.libname=${getGameRendererLibrary(version, configuredRenderer)}")
        }
    }

    private suspend fun launchGame(
        screenSize: IntSize,
        clientJar: File,
        javaRuntime: String,
        customArgs: String
    ): Int {
        if (!RuntimesManager.isRuntimeExists(javaRuntime)) {
            throw RuntimeException("Selected runtime is broken!")
        }
        val runtime = RuntimesManager.forceReload(javaRuntime)

        val gameDirPath = version.getGameDir()

        disableSplash(gameDirPath)

        version.getVersionInfo()?.let { versionInfo ->
            if (
                versionInfo.hasLoader(ModLoader.NEOFORGE) &&
                !versionInfo.minecraftVersion.isLowerVer("26.2") &&
                version.getGraphicsApi() != GraphicsApi.OPENGL
            ) {
                disableFmlEarlyWindow(gameDirPath)
            }
        }

        this.runtime = runtime
        val launchArgs = LaunchArgs(
            runtimeLibraryPath = getRuntimeLibraryPath(),
            account = usingAccount,
            offlineServer = offlineServer,
            gameDirPath = gameDirPath,
            version = version,
            clientJar = clientJar,
            gameManifest = gameManifest,
            lwjglVersion = lwjglVersion,
            runtime = runtime,
            readAssetsFile = { path -> activity.readAssetFile(path) },
            getCacioJavaArgs = { isJava8 ->
                getCacioJavaArgs(screenSize, isJava8)
            }
        ).getAllArgs()

        tryStartTouchProxy()

        return launchJvm(
            context = activity,
            jvmArgs = launchArgs,
            userHome = version.getGameHome(),
            userArgs = customArgs,
            screenSize = screenSize
        )
    }

    override fun getRuntimeLibraryPath(): String {
        val parent = super.getRuntimeLibraryPath()
        return jnaDir?.absolutePath?.let { dirPath ->
            "$parent:$dirPath"
        } ?: parent
    }

    private fun tryStartTouchProxy() {
        if (version.enableTouchProxy) {
            ControllerProxy.startProxy(
                context = activity,
                vibrateDuration = version.getTouchVibrateDuration(),
                vibrateKind = version.getTouchVibrateKind(),
            )
        }
    }

    private fun printLauncherInfo(
        javaArguments: String,
        javaRuntime: String,
    ) {
        var mcInfo = version.getVersionName()
        version.getVersionInfo()?.let { info -> mcInfo = info.getInfoString() }
        val renderer = Renderers.getCurrentRenderer()

        appendTitle("Launch Minecraft (BlackHole-Client FPS Mode)")
        appendInfo("Launcher version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        appendInfo("Architecture: ${Architecture.archAsString(ZLApplication.DEVICE_ARCHITECTURE)}")
        appendInfo("Device model: ${Build.MANUFACTURER}, ${Build.MODEL}")
        appendInfo("API version: ${Build.VERSION.SDK_INT}")
        appendInfo("Renderer: ${renderer.getRendererName()}")
        renderer.getRendererSummary()?.let { summary ->
            appendInfo("Renderer Summary: $summary")
        }
        appendInfo("Selected Minecraft version: ${version.getVersionName()}")
        appendInfo("Minecraft Info: $mcInfo")
        appendInfo("Game Path: ${version.getGameDir().absolutePath} (Isolation: ${version.isIsolation()})")
        appendInfo("Custom Java arguments: $javaArguments")
        appendInfo("Java Runtime: $javaRuntime")
        appendInfo("Account: ${usingAccount.username} (${usingAccount.accountType?.tag})")
    }

    private fun getRuntime(): String {
        val versionRuntime = version.getJavaRuntime()
        var runtime = versionRuntime.ifEmpty { GameSettings.javaRuntime.getValue() }

        if (!RuntimesManager.isRuntimeExists(runtime)) {
            runtime = Jre.JRE_8.jreName
        } else if (versionRuntime.isNotEmpty()) {
            return runtime
        }

        val pickedRuntime = RuntimesManager.forceReload(runtime)
        if (GameSettings.autoPickJavaRuntime.getValue()) {
            val loaderInfo = version.getVersionInfo()?.primaryLoader
            val targetJavaVersion = when (loaderInfo?.loader) {
                ModLoader.BABRIC -> 17
                else -> gameManifest.javaVersion?.majorVersion ?: 8
            }
            if (pickedRuntime.javaVersion == 0 || pickedRuntime.javaVersion < targetJavaVersion) {
                val runtime0 = RuntimesManager.getNearestJreName(targetJavaVersion)
                if (runtime0 != null) {
                    return runtime0
                } else {
                    activity.runOnUiThread {
                        Toast.makeText(activity, activity.getString(R.string.game_auto_pick_runtime_failed), Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
        return runtime
    }

    private fun disableSplash(dir: File) {
        File(dir, "config").let { configDir ->
            if (configDir.ensureDirectorySilently()) {
                val forgeSplashFile = configDir.child("splash.properties")
                runCatching {
                    var forgeSplashContent = "enabled=true"
                    if (forgeSplashFile.exists()) {
                        forgeSplashContent = forgeSplashFile.readText()
                    }
                    if (forgeSplashContent.contains("enabled=true")) {
                        forgeSplashFile.writeText(
                            forgeSplashContent.replace("enabled=true", "enabled=false")
                        )
                    }
                }.onFailure {
                    Logger.warning(TAG, "Could not disable Forge 1.12.2 and below splash screen!", it)
                }
            } else {
                Logger.warning(TAG, "Failed to create the configuration directory")
            }
        }
    }

    private fun disableFmlEarlyWindow(dir: File) {
        File(dir, "config").let { configDir ->
            if (configDir.ensureDirectorySilently()) {
                val fmlToml = configDir.child("fml.toml")
                val disabledLine = "earlyWindowControl = false"
                runCatching {
                    if (!fmlToml.isFile) {
                        fmlToml.writeText("$disabledLine\n")
                        return@runCatching
                    }

                    val lines = fmlToml.readLines()
                    val keyLine = lines.find { it.trim().startsWith("earlyWindowControl") }
                    if (keyLine == null) {
                        fmlToml.writeText(
                            lines.joinToString(separator = "\n", prefix = "$disabledLine\n", postfix = "\n")
                        )
                    } else {
                        val value = keyLine.substringAfter('=').substringBefore('#').trim().trim('"', '\'')
                        if (value.equals("true", ignoreCase = true)) {
                            val fixedLine = keyLine.replaceFirst(Regex("true", RegexOption.IGNORE_CASE), "false")
                            fmlToml.writeText(
                                lines.joinToString(separator = "\n", postfix = "\n") { line ->
                                    if (line == keyLine) fixedLine else line
                                }
                            )
                        }
                    }
                }.onFailure {
                    Logger.warning(TAG, "Could not disable FML early loading screen!", it)
                }
            } else {
                Logger.warning(TAG, "Failed to create the configuration directory")
            }
        }
    }
}

private fun checkAndUsedJSPH(envMap: MutableMap<String, String>, runtime: Runtime) {
    if (runtime.javaVersion < 11) return
    val dir = File(PathManager.DIR_NATIVE_LIB).takeIf { it.isDirectory } ?: return
    val jsphHome = if (runtime.javaVersion == 17) "libjsph17" else "libjsph21"
    dir.listFiles { _, name -> name.startsWith(jsphHome) }?.takeIf { it.isNotEmpty() }?.let {
        val libName = "${PathManager.DIR_NATIVE_LIB}/$jsphHome.so"
        envMap["JSP"] = libName
    }
}

private fun setRendererEnv(
    envMap: MutableMap<String, String>,
    version: Version,
    configuredRenderer: RendererLaunchConfig?,
) {
    val renderer = Renderers.getCurrentRenderer()
    val rendererId = renderer.getRendererId()

    envMap["SDL_OPENGL_LIBRARY"] = renderer.getRendererLibrary()

    // BlackHole-Client FPS Boost: Reduce GL4ES draw calls & disable heavy mipmapping on Adreno 610
    if (rendererId.startsWith("opengles2") || rendererId.startsWith("opengles3")) {
        envMap["LIBGL_ES"] = if (rendererId.startsWith("opengles3")) "3" else "2"
        envMap["LIBGL_MIPMAP"] = "0"
        envMap["LIBGL_BATCH"] = "1"
        envMap["LIBGL_NOERROR"] = "1"
        envMap["LIBGL_NOINTOVLHACK"] = "1"
        envMap["LIBGL_NORMALIZE"] = "1"
    }

    envMap += if (renderer is ConfigurableRenderer) {
        checkNotNull(configuredRenderer) {
            "Renderer configuration has not been prepared"
        }.environment
    } else {
        renderer.getRendererEnv().value
    }

    renderer.getRendererEGL()?.let { eglName ->
        envMap["POJAVEXEC_EGL"] = eglName

        val eglPath = if (eglName.startsWith("/")) {
            eglName
        } else {
            val nativeLibPath = if (renderer is Plugin) {
                renderer.getNativeLibPath()
            } else {
                PathManager.DIR_NATIVE_LIB
            }
            "$nativeLibPath/$eglName"
        }
        if (eglPath.isNotEmpty() && File(eglPath).isFile()) {
            envMap["SDL_EGL_LIBRARY"] = eglPath
        }
    }

    envMap["POJAV_RENDERER"] = rendererId

    if (isSfpewEnabledFor(renderer, version, configuredRenderer)) {
        envMap["SFPEW_LAYER"] = "1"
        envMap["SFPEW_EGL"] = envMap["SDL_EGL_LIBRARY"]
            ?: envMap["POJAVEXEC_EGL"]
            ?: "libEGL.so"
        if (version.isSfpewRelaxedContextEnabled()) {
            envMap["SFPEW_RELAXED_CONTEXT"] = "1"
        }
        val sfpewLibraryPath = getSfpewLibraryPath()
        envMap["SDL_OPENGL_LIBRARY"] = sfpewLibraryPath
        envMap["SDL_EGL_LIBRARY"] = sfpewLibraryPath
    }

    if (RendererPluginManager.selectedRendererPlugin != null) return

    if (renderer.mesaBased) {
        envMap["LIB_MESA_NAME"] = getRendererLibrary() ?: "null"
        envMap["MESA_GLSL_CACHE_DIR"] = PathManager.DIR_CACHE.absolutePath
    }

    if (renderer.needsZinkDriverOverride) {
        envMap["MESA_LOADER_DRIVER_OVERRIDE"] = "zink"
        envMap["MESA_GL_VERSION_OVERRIDE"] = "4.6"
        envMap["MESA_GLSL_VERSION_OVERRIDE"] = "460"
        envMap["force_glsl_extensions_warn"] = "true"
        envMap["allow_higher_compat_version"] = "true"
        envMap["allow_glsl_extension_directive_midshader"] = "true"
    }

    if (!envMap.containsKey("LIBGL_ES")) {
        val glesMajor = getDetectedVersion()
        Logger.info(TAG, "GLES version detected: $glesMajor")

        envMap["LIBGL_ES"] = if (glesMajor < 3) {
            "2"
        } else if (rendererId.startsWith("opengles")) {
            rendererId.replace("opengles", "").replace("_5", "")
        } else {
            "3"
        }
    }
}

private fun getRendererLibrary(): String? {
    return if (!Renderers.isCurrentRendererValid()) null
    else Renderers.getCurrentRenderer().getRendererLibrary()
}

private fun getGameRendererLibrary(version: Version, configuredRenderer: RendererLaunchConfig?): String? {
    if (!Renderers.isCurrentRendererValid()) return null
    val renderer = Renderers.getCurrentRenderer()
    return if (isSfpewEnabledFor(renderer, version, configuredRenderer)) {
        getSfpewLibraryPath()
    } else {
        renderer.getRendererLibrary()
    }
}

private fun hasExtension(extensions: String, name: String): Boolean {
    var start = extensions.indexOf(name)
    while (start >= 0) {
        val end = start + name.length
        if (end == extensions.length || extensions[end] == ' ') {
            return true
        }
        start = extensions.indexOf(name, end)
    }
    return false
}

private const val EGL_OPENGL_ES_BIT: Int = 0x0001
private const val EGL_OPENGL_ES2_BIT: Int = 0x0004
private const val EGL_OPENGL_ES3_BIT_KHR: Int = 0x0040

private fun getDetectedVersion(): Int {
    val egl = EGLContext.getEGL() as EGL10
    val display = egl.eglGetDisplay(EGL10.EGL_DEFAULT_DISPLAY)
    val numConfigs = IntArray(1)
    if (egl.eglInitialize(display, null)) {
        try {
            val checkES3: Boolean = hasExtension(egl.eglQueryString(display, EGL10.EGL_EXTENSIONS), "EGL_KHR_create_context")
            if (egl.eglGetConfigs(display, null, 0, numConfigs)) {
                val configs = arrayOfNulls<EGLConfig>(numConfigs[0])
                if (egl.eglGetConfigs(display, configs, numConfigs[0], numConfigs)) {
                    var highestEsVersion = 0
                    val value = IntArray(1)
                    for (i in 0 until numConfigs[0]) {
                        if (egl.eglGetConfigAttrib(
                                display, configs[i],
                                EGL10.EGL_RENDERABLE_TYPE, value
                            )
                        ) {
                            if (checkES3 && ((value[0] and EGL_OPENGL_ES3_BIT_KHR) == EGL_OPENGL_ES3_BIT_KHR)) {
                                if (highestEsVersion < 3) highestEsVersion = 3
                            } else if ((value[0] and EGL_OPENGL_ES2_BIT) == EGL_OPENGL_ES2_BIT) {
                                if (highestEsVersion < 2) highestEsVersion = 2
                            } else if ((value[0] and EGL_OPENGL_ES_BIT) == EGL_OPENGL_ES_BIT) {
                                if (highestEsVersion < 1) highestEsVersion = 1
                            }
                        } else {
                            Logger.warning(
                                TAG,
                                "Getting config attribute with EGL10#eglGetConfigAttrib failed ($i/${numConfigs[0]}): ${egl.eglGetError()}"
                            )
                        }
                    }
                    return highestEsVersion
                } else {
                    Logger.error(TAG, "Getting configs with EGL10#eglGetConfigs failed: ${egl.eglGetError()}")
                    return -1
                }
            } else {
                Logger.error(TAG, "Getting number of configs with EGL10#eglGetConfigs failed: ${egl.eglGetError()}")
                return -2
            }
        } finally {
            egl.eglTerminate(display)
        }
    } else {
        Logger.error(TAG, "Couldn't initialize EGL.")
        return -3
    }
}
