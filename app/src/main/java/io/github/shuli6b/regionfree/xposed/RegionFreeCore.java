package io.github.shuli6b.regionfree.xposed;

import android.content.SharedPreferences;
import io.github.shuli6b.regionfree.data.ModuleConfig;
import io.github.shuli6b.regionfree.data.RegionConfig;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 统一核心调度器（Modern API 101 与 Legacy API 82 共用）
 */
public final class RegionFreeCore {

    private static final AtomicBoolean sHookedInProcess = new AtomicBoolean(false);

    private RegionFreeCore() {}

    public static boolean isExcludedPackage(String pkg) {
        if (pkg == null || pkg.isEmpty()) return true;
        if (ModuleConfig.MODULE_PACKAGE.equals(pkg)) return true;
        return "android".equals(pkg)
                || "com.android.systemui".equals(pkg)
                || "com.android.phone".equals(pkg)
                || "com.android.providers.telephony".equals(pkg)
                || "com.google.android.webview".equals(pkg)
                || "com.android.webview".equals(pkg)
                || pkg.startsWith("com.oplus.virtualcomm");
    }

    public static void onPackageLoad(HookBridge bridge, SharedPreferences prefs,
                                     String packageName, String processName,
                                     String dataDir, ClassLoader classLoader) {
        if (isExcludedPackage(packageName)) return;
        if (!sHookedInProcess.compareAndSet(false, true)) return;

        if (packageName.equals(processName)) {
            try {
                RegionCacheCleaner.runIfNeeded(bridge, prefs, packageName, dataDir);
            } catch (Throwable t) {
                bridge.warn("cache cleaner skipped: " + t.getMessage());
            }
        }

        RegionConfig config = ModuleConfig.getRegion(prefs);
        boolean spoofOn = ModuleConfig.getBool(prefs, ModuleConfig.KEY_SPOOF_ENABLED, true);
        int mode = ModuleConfig.getInt(prefs, ModuleConfig.KEY_SIM_SPOOF_MODE, ModuleConfig.SIM_MODE_SPOOF_CARRIER);

        int userId = android.os.Process.myUid() / 100000;
        bridge.info("init api=" + (bridge.isModern() ? "101" : "legacy")
                + " user=" + userId
                + " proc=" + processName
                + " prefs=" + (prefs != null)
                + " spoof=" + spoofOn
                + " mode=" + (mode == ModuleConfig.SIM_MODE_HIDE_SIM ? "HIDE_SIM" : "CARRIER")
                + " target=" + config.getIsoUpper() + "/" + config.mccmnc);

        if (spoofOn) {
            try {
                SimSpoofHook.apply(bridge, prefs, classLoader, config);
            } catch (Throwable t) {
                bridge.error("SimSpoofHook error: " + t.getMessage());
            }
        }

        if (ModuleConfig.getBool(prefs, ModuleConfig.KEY_ANTI_DETECTION, true)) {
            try {
                AntiDetectionHook.apply(bridge, classLoader);
            } catch (Throwable t) {
                bridge.error("AntiDetectionHook error: " + t.getMessage());
            }
        }

        if (spoofOn || ModuleConfig.getBool(prefs, ModuleConfig.KEY_BYTEDANCE_APPINFO, false)) {
            try {
                AppInfoHook.apply(bridge, prefs, classLoader, config);
            } catch (Throwable t) {
                bridge.error("AppInfoHook error: " + t.getMessage());
            }
        }
    }
}
