package io.github.shuli6b.regionfree.xposed;

import android.content.SharedPreferences;
import androidx.annotation.NonNull;
import io.github.libxposed.api.XposedInterface;
import io.github.libxposed.api.XposedModule;
import io.github.libxposed.api.XposedModuleInterface;
import io.github.shuli6b.regionfree.data.ModuleConfig;

/**
 * Modern Xposed API 101 入口（适用于 LSPosed 2.x 及现代框架，无任何废弃 API 警告）
 */
public class ModernMainHook extends XposedModule {

    private volatile String processName = "";

    @Override
    public void onModuleLoaded(@NonNull XposedModuleInterface.ModuleLoadedParam param) {
        processName = param.getProcessName();
    }

    @Override
    public void onPackageReady(@NonNull XposedModuleInterface.PackageReadyParam param) {
        if (!param.isFirstPackage()) return;
        String pkg = param.getPackageName();
        if (RegionFreeCore.isExcludedPackage(pkg)) return;

        SharedPreferences prefs = null;
        try {
            if ((getFrameworkProperties() & XposedInterface.PROP_CAP_REMOTE) != 0L) {
                prefs = getRemotePreferences(ModuleConfig.PREFS_NAME);
            }
        } catch (Throwable ignored) {}

        boolean verbose = ModuleConfig.getBool(prefs, ModuleConfig.KEY_VERBOSE_LOG, false);
        HookBridge bridge = HookBridge.forModern(this, pkg, verbose);
        String dataDir = param.getApplicationInfo().dataDir;
        String proc = (processName != null && !processName.isEmpty()) ? processName : pkg;
        RegionFreeCore.onPackageLoad(bridge, prefs, pkg, proc, dataDir, param.getClassLoader());
    }
}
