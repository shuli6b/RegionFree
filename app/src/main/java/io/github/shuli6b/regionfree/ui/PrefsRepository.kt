package io.github.shuli6b.regionfree.ui

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import io.github.libxposed.service.XposedService
import io.github.shuli6b.regionfree.XposedServiceHolder
import io.github.shuli6b.regionfree.data.ModuleConfig
import io.github.shuli6b.regionfree.data.RegionConfig

@Immutable
data class DetectedApp(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?
)

/**
 * 响应式配置仓库：
 * - Modern Xposed API 101+ 优先使用 XposedService.getRemotePreferences 与原生作用域管理
 * - 旧版 LSPosed 1.9/1.10 自动回退至 MODE_WORLD_READABLE XSharedPreferences
 */
class PrefsState(context: Context) {

    private val appCtx = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private var activePrefs: SharedPreferences
    private var legacyPrefs: SharedPreferences
    private var xposedService: XposedService? = null

    val currentUserId: Int = android.os.Process.myUid() / 100000
    val isCloneUser: Boolean = currentUserId != 0

    var isActivated by mutableStateOf(false)
        private set
    var supportsDirectScope by mutableStateOf(false)
        private set
    var scopedPackages by mutableStateOf<Set<String>>(emptySet())
        private set

    var regionIndex by mutableIntStateOf(0)
        private set
    var simSpoofMode by mutableIntStateOf(ModuleConfig.SIM_MODE_SPOOF_CARRIER)
        private set
    var themeMode by mutableIntStateOf(ModuleConfig.THEME_SYSTEM)
        private set

    var spoofEnabled by mutableStateOf(true)
        private set
    var spoofSubscription by mutableStateOf(true)
        private set
    var spoofSystemProps by mutableStateOf(true)
        private set
    var spoofCell by mutableStateOf(true)
        private set
    var hideVpn by mutableStateOf(true)
        private set
    var antiDetection by mutableStateOf(true)
        private set

    var autoClearCache by mutableStateOf(true)
        private set
    var spoofTimezone by mutableStateOf(false)
        private set
    var spoofLocale by mutableStateOf(false)
        private set
    var bytedanceAppInfo by mutableStateOf(false)
        private set
    var verboseLog by mutableStateOf(false)
        private set

    private val serviceListener: (XposedService?) -> Unit = { svc ->
        mainHandler.post { attachService(svc) }
    }

    init {
        XposedServiceHolder.init()
        legacyPrefs = openLegacyPrefs(appCtx)
        activePrefs = legacyPrefs
        ensureDefaultsPersisted(activePrefs)
        reload()
        XposedServiceHolder.addListener(serviceListener)
    }

    fun dispose() {
        XposedServiceHolder.removeListener(serviceListener)
    }

    @Suppress("DEPRECATION")
    private fun openLegacyPrefs(ctx: Context): SharedPreferences {
        return try {
            val sp = ctx.getSharedPreferences(ModuleConfig.PREFS_NAME, Context.MODE_WORLD_READABLE)
            isActivated = true
            sp
        } catch (_: SecurityException) {
            isActivated = false
            ctx.getSharedPreferences(ModuleConfig.PREFS_NAME, Context.MODE_PRIVATE)
        } catch (_: Throwable) {
            isActivated = false
            ctx.getSharedPreferences(ModuleConfig.PREFS_NAME, Context.MODE_PRIVATE)
        }
    }

    private fun attachService(svc: XposedService?) {
        xposedService = svc
        if (svc == null) {
            supportsDirectScope = false
            scopedPackages = emptySet()
            return
        }

        isActivated = true
        supportsDirectScope = true

        try {
            if ((svc.frameworkProperties and XposedService.PROP_CAP_REMOTE) != 0L) {
                val remote = svc.getRemotePreferences(ModuleConfig.PREFS_NAME)
                activePrefs = remote
                ensureDefaultsPersisted(remote)
                reload()
            }
        } catch (_: Throwable) {
        }

        refreshScope()
    }

    fun refreshScope() {
        val svc = xposedService ?: return
        try {
            scopedPackages = svc.scope.toSet()
        } catch (_: Throwable) {
        }
    }

    fun requestScopeBatch(packages: List<String>, onResult: (String) -> Unit) {
        val svc = xposedService ?: return
        val missing = packages.filter { it !in scopedPackages }
        if (missing.isEmpty()) {
            onResult("已安装的海外应用均已启用")
            return
        }
        try {
            svc.requestScope(missing, object : XposedService.OnScopeEventListener {
                override fun onScopeRequestApproved(approved: MutableList<String>) {
                    mainHandler.post {
                        refreshScope()
                        onResult("已启用 ${approved.size} 款应用")
                    }
                }

                override fun onScopeRequestFailed(message: String) {
                    mainHandler.post {
                        refreshScope()
                        onResult("请求未完成：$message")
                    }
                }
            })
        } catch (t: Throwable) {
            onResult("无法发起勾选请求")
        }
    }

    fun toggleAppScope(pkg: String, enable: Boolean, onResult: (String) -> Unit) {
        val svc = xposedService ?: return
        try {
            if (enable) {
                svc.requestScope(listOf(pkg), object : XposedService.OnScopeEventListener {
                    override fun onScopeRequestApproved(approved: MutableList<String>) {
                        mainHandler.post {
                            refreshScope()
                            onResult("已加入作用域，重启应用生效")
                        }
                    }

                    override fun onScopeRequestFailed(message: String) {
                        mainHandler.post {
                            refreshScope()
                            onResult("未授权：$message")
                        }
                    }
                })
            } else {
                svc.removeScope(listOf(pkg))
                refreshScope()
                onResult("已移出作用域")
            }
        } catch (_: Throwable) {
            onResult("操作失败")
        }
    }

    private fun ensureDefaultsPersisted(sp: SharedPreferences) {
        if (!sp.contains(ModuleConfig.KEY_REGION_INDEX)) {
            sp.edit().apply {
                putInt(ModuleConfig.KEY_REGION_INDEX, 0)
                putInt(ModuleConfig.KEY_SIM_SPOOF_MODE, ModuleConfig.SIM_MODE_SPOOF_CARRIER)
                putBoolean(ModuleConfig.KEY_SPOOF_ENABLED, true)
                putBoolean(ModuleConfig.KEY_SPOOF_SUBSCRIPTION, true)
                putBoolean(ModuleConfig.KEY_SPOOF_SYSTEM_PROPS, true)
                putBoolean(ModuleConfig.KEY_SPOOF_CELL, true)
                putBoolean(ModuleConfig.KEY_HIDE_VPN, true)
                putBoolean(ModuleConfig.KEY_ANTI_DETECTION, true)
                putBoolean(ModuleConfig.KEY_AUTO_CLEAR_CACHE, true)
                putBoolean(ModuleConfig.KEY_SPOOF_TIMEZONE, false)
                putBoolean(ModuleConfig.KEY_SPOOF_LOCALE, false)
                putBoolean(ModuleConfig.KEY_BYTEDANCE_APPINFO, false)
                putBoolean(ModuleConfig.KEY_VERBOSE_LOG, false)
                commit()
            }
        }
    }

    private fun writeAll(block: SharedPreferences.Editor.() -> Unit) {
        activePrefs.edit().apply(block).commit()
        if (activePrefs !== legacyPrefs) {
            try {
                legacyPrefs.edit().apply(block).commit()
            } catch (_: Throwable) {}
        }
    }

    fun reload() {
        val rawIdx = activePrefs.getInt(ModuleConfig.KEY_REGION_INDEX, 0)
        regionIndex = if (rawIdx in RegionConfig.REGIONS.indices) rawIdx else 0
        simSpoofMode = activePrefs.getInt(ModuleConfig.KEY_SIM_SPOOF_MODE, ModuleConfig.SIM_MODE_SPOOF_CARRIER)
        themeMode = legacyPrefs.getInt(ModuleConfig.KEY_THEME_MODE,
            activePrefs.getInt(ModuleConfig.KEY_THEME_MODE, ModuleConfig.THEME_SYSTEM))

        spoofEnabled = activePrefs.getBoolean(ModuleConfig.KEY_SPOOF_ENABLED, true)
        spoofSubscription = activePrefs.getBoolean(ModuleConfig.KEY_SPOOF_SUBSCRIPTION, true)
        spoofSystemProps = activePrefs.getBoolean(ModuleConfig.KEY_SPOOF_SYSTEM_PROPS, true)
        spoofCell = activePrefs.getBoolean(ModuleConfig.KEY_SPOOF_CELL, true)
        hideVpn = activePrefs.getBoolean(ModuleConfig.KEY_HIDE_VPN, true)
        antiDetection = activePrefs.getBoolean(ModuleConfig.KEY_ANTI_DETECTION, true)

        autoClearCache = activePrefs.getBoolean(ModuleConfig.KEY_AUTO_CLEAR_CACHE, true)
        spoofTimezone = activePrefs.getBoolean(ModuleConfig.KEY_SPOOF_TIMEZONE, false)
        spoofLocale = activePrefs.getBoolean(ModuleConfig.KEY_SPOOF_LOCALE, false)
        bytedanceAppInfo = activePrefs.getBoolean(ModuleConfig.KEY_BYTEDANCE_APPINFO, false)
        verboseLog = activePrefs.getBoolean(ModuleConfig.KEY_VERBOSE_LOG, false)
    }

    fun currentRegion(): RegionConfig = RegionConfig.getSafe(regionIndex)

    fun setRegion(index: Int) {
        if (index !in RegionConfig.REGIONS.indices) return
        val changed = regionIndex != index
        regionIndex = index
        writeAll {
            putInt(ModuleConfig.KEY_REGION_INDEX, index)
            if (changed && autoClearCache) {
                putLong(ModuleConfig.KEY_CACHE_CLEAR_NONCE, System.currentTimeMillis())
            }
        }
    }

    fun setMode(mode: Int) {
        if (simSpoofMode == mode) return
        simSpoofMode = mode
        writeAll {
            putInt(ModuleConfig.KEY_SIM_SPOOF_MODE, mode)
            if (autoClearCache) {
                putLong(ModuleConfig.KEY_CACHE_CLEAR_NONCE, System.currentTimeMillis())
            }
        }
    }

    fun updateTheme(mode: Int) {
        themeMode = mode
        writeAll { putInt(ModuleConfig.KEY_THEME_MODE, mode) }
    }

    fun setBool(key: String, value: Boolean) {
        when (key) {
            ModuleConfig.KEY_SPOOF_ENABLED -> spoofEnabled = value
            ModuleConfig.KEY_SPOOF_SUBSCRIPTION -> spoofSubscription = value
            ModuleConfig.KEY_SPOOF_SYSTEM_PROPS -> spoofSystemProps = value
            ModuleConfig.KEY_SPOOF_CELL -> spoofCell = value
            ModuleConfig.KEY_HIDE_VPN -> hideVpn = value
            ModuleConfig.KEY_ANTI_DETECTION -> antiDetection = value
            ModuleConfig.KEY_AUTO_CLEAR_CACHE -> autoClearCache = value
            ModuleConfig.KEY_SPOOF_TIMEZONE -> spoofTimezone = value
            ModuleConfig.KEY_SPOOF_LOCALE -> spoofLocale = value
            ModuleConfig.KEY_BYTEDANCE_APPINFO -> bytedanceAppInfo = value
            ModuleConfig.KEY_VERBOSE_LOG -> verboseLog = value
        }
        writeAll { putBoolean(key, value) }
    }

    fun triggerCacheClean() {
        writeAll { putLong(ModuleConfig.KEY_CACHE_CLEAR_NONCE, System.currentTimeMillis()) }
    }

    fun resetDefaults() {
        val keepTheme = themeMode
        writeAll {
            clear()
            putInt(ModuleConfig.KEY_REGION_INDEX, 0)
            putInt(ModuleConfig.KEY_SIM_SPOOF_MODE, ModuleConfig.SIM_MODE_SPOOF_CARRIER)
            putInt(ModuleConfig.KEY_THEME_MODE, keepTheme)
            putBoolean(ModuleConfig.KEY_SPOOF_ENABLED, true)
            putBoolean(ModuleConfig.KEY_SPOOF_SUBSCRIPTION, true)
            putBoolean(ModuleConfig.KEY_SPOOF_SYSTEM_PROPS, true)
            putBoolean(ModuleConfig.KEY_SPOOF_CELL, true)
            putBoolean(ModuleConfig.KEY_HIDE_VPN, true)
            putBoolean(ModuleConfig.KEY_ANTI_DETECTION, true)
            putBoolean(ModuleConfig.KEY_AUTO_CLEAR_CACHE, true)
            putBoolean(ModuleConfig.KEY_SPOOF_TIMEZONE, false)
            putBoolean(ModuleConfig.KEY_SPOOF_LOCALE, false)
            putBoolean(ModuleConfig.KEY_BYTEDANCE_APPINFO, false)
            putBoolean(ModuleConfig.KEY_VERBOSE_LOG, false)
            putLong(ModuleConfig.KEY_CACHE_CLEAR_NONCE, System.currentTimeMillis())
        }
        reload()
    }

    companion object {
        private val KNOWN_OVERSEAS_APPS = listOf(
            "com.ss.android.ugc.trill" to "TikTok",
            "com.zhiliaoapp.musically" to "TikTok",
            "com.zhiliaoapp.musically.go" to "TikTok Lite",
            "com.ss.android.ttmd.video" to "PineDrama",
            "com.freereels.app" to "FreeReels",
            "com.lemon.lvoverseas" to "CapCut",
            "com.bd.nproject" to "Lemon8",
            "com.openai.chatgpt" to "ChatGPT",
            "com.anthropic.claude" to "Claude",
            "com.google.android.apps.bard" to "Gemini",
            "ai.x.grok" to "Grok",
            "com.netflix.mediaclient" to "Netflix",
            "com.google.android.youtube" to "YouTube",
            "com.google.android.apps.youtube.music" to "YouTube Music",
            "com.disney.disneyplus" to "Disney+",
            "com.spotify.music" to "Spotify",
            "com.twitter.android" to "X",
            "com.facebook.katana" to "Facebook",
            "com.instagram.android" to "Instagram",
            "com.instagram.barcelona" to "Threads",
            "com.reddit.frontpage" to "Reddit",
            "org.telegram.messenger" to "Telegram",
            "org.telegram.messenger.web" to "Telegram Direct",
            "com.discord" to "Discord",
            "tv.twitch.android.app" to "Twitch",
            "com.binance.dev" to "Binance",
            "com.google.android.apps.subscriptions.red" to "Google One"
        )

        fun scanDetectedApps(context: Context): List<DetectedApp> {
            val pm = context.packageManager
            val currentUserId = android.os.Process.myUid() / 100000
            val allMatches = mutableListOf<DetectedApp>()
            val sameUserMatches = mutableListOf<DetectedApp>()

            for ((pkg, fallback) in KNOWN_OVERSEAS_APPS) {
                try {
                    val info = pm.getApplicationInfo(pkg, 0)
                    val label = pm.getApplicationLabel(info).toString().takeIf { it.isNotBlank() } ?: fallback
                    val icon = drawableToImageBitmap(pm.getApplicationIcon(info))
                    val item = DetectedApp(pkg, label, icon)
                    allMatches += item
                    val appUserId = info.uid / 100000
                    val dirMatches = info.dataDir?.startsWith("/data/user/$currentUserId/") == true
                    if (currentUserId == 0 || appUserId == currentUserId || dirMatches) {
                        sameUserMatches += item
                    }
                } catch (_: Throwable) {
                }
            }
            return if (currentUserId != 0 && sameUserMatches.isNotEmpty()) sameUserMatches else allMatches
        }

        private fun drawableToImageBitmap(drawable: Drawable): ImageBitmap? {
            return try {
                if (drawable is BitmapDrawable && drawable.bitmap != null) {
                    drawable.bitmap.asImageBitmap()
                } else {
                    val size = 96
                    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bmp)
                    drawable.setBounds(0, 0, size, size)
                    drawable.draw(canvas)
                    bmp.asImageBitmap()
                }
            } catch (_: Throwable) {
                null
            }
        }
    }
}
