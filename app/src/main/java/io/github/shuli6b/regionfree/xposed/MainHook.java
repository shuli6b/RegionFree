package io.github.shuli6b.regionfree.xposed;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XSharedPreferences;
import de.robv.android.xposed.callbacks.XC_LoadPackage.LoadPackageParam;
import io.github.shuli6b.regionfree.data.ModuleConfig;

/**
 * Legacy Xposed API 82 兼容入口（自动兜底 LSPosed 1.9 / 1.10 等旧版框架）
 */
public class MainHook implements IXposedHookLoadPackage {

    @Override
    public void handleLoadPackage(final LoadPackageParam lpparam) {
        if (RegionFreeCore.isExcludedPackage(lpparam.packageName)) return;

        XSharedPreferences prefs = null;
        try {
            prefs = new XSharedPreferences(ModuleConfig.MODULE_PACKAGE, ModuleConfig.PREFS_NAME);
            prefs.makeWorldReadable();
            prefs.reload();
        } catch (Throwable ignored) {}

        boolean verbose = ModuleConfig.getBool(prefs, ModuleConfig.KEY_VERBOSE_LOG, false);
        HookBridge bridge = HookBridge.forLegacy(lpparam.packageName, verbose);
        String dataDir = (lpparam.appInfo != null) ? lpparam.appInfo.dataDir : null;
        RegionFreeCore.onPackageLoad(bridge, prefs, lpparam.packageName, lpparam.processName, dataDir, lpparam.classLoader);
    }
}
