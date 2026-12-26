package io.github.shuli6b.regionfree.xposed;

import android.content.pm.PackageManager;
import io.github.shuli6b.regionfree.data.ModuleConfig;
import java.util.Locale;

/**
 * 通用基础反检测（支持 Modern API 101 与 Legacy API 82）
 */
public final class AntiDetectionHook {

    private AntiDetectionHook() {}

    public static void apply(HookBridge bridge, ClassLoader cl) {
        hookPackageAndInstaller(bridge, cl);
        hookByteDanceSecurityIfPresent(bridge, cl);
    }

    private static void hookPackageAndInstaller(HookBridge bridge, ClassLoader cl) {
        Class<?> pmClass = bridge.findClass("android.app.ApplicationPackageManager", cl);
        if (pmClass == null) return;

        bridge.hookAllMethodsAfter(pmClass, "getInstallerPackageName", (thisObj, args, res) -> {
            if (!(res instanceof String)) return "com.android.vending";
            String s = ((String) res).toLowerCase(Locale.US);
            if (s.isEmpty() || s.contains("xposed") || s.contains("lsposed")) {
                return "com.android.vending";
            }
            return res;
        });

        HookBridge.BeforeArgHook hidePkg = (thisObj, args) -> {
            if (args != null && args.length > 0 && args[0] instanceof String) {
                String pkg = (String) args[0];
                if (isHiddenPackage(pkg)) {
                    throw new PackageManager.NameNotFoundException(pkg);
                }
            }
        };

        bridge.hookAllMethodsBefore(pmClass, "getPackageInfo", true, hidePkg);
        bridge.hookAllMethodsBefore(pmClass, "getApplicationInfo", true, hidePkg);
    }

    private static boolean isHiddenPackage(String pkg) {
        if (pkg == null) return false;
        if (ModuleConfig.MODULE_PACKAGE.equals(pkg)) return true;
        String lower = pkg.toLowerCase(Locale.US);
        return lower.contains("xposed")
                || lower.contains("lsposed")
                || lower.contains("de.robv")
                || lower.contains("org.lsposed");
    }

    private static void hookByteDanceSecurityIfPresent(HookBridge bridge, ClassLoader cl) {
        Class<?> shadow = bridge.findClass("com.bytedance.shadowhook.ShadowHook", cl);
        if (shadow != null) {
            hookConst(bridge, shadow, new String[]{"getDisable", "isInit", "sShadowHookInited"}, true);
            hookConst(bridge, shadow, new String[]{"getDebuggable"}, false);
        }

        Class<?> byteHook = bridge.findClass("com.bytedance.android.bytehook.ByteHook", cl);
        if (byteHook != null) {
            hookConst(bridge, byteHook, new String[]{"getDisable", "isHooked"}, true);
        }

        Class<?> pnsSpark = bridge.findClass(
                "com.ss.android.ugc.tiktok.security.model.PnsSparkThirdHookModel", cl);
        if (pnsSpark != null) {
            hookConst(bridge, pnsSpark, new String[]{"setHookDetected", "setIsHooked", "setXposedDetected"}, null);
            hookConst(bridge, pnsSpark, new String[]{"isHooked", "isHookDetected", "isXposedDetected", "getIsHooked"}, false);
        }

        Class<?> sword = bridge.findClass("com.bytedance.security.Sword.Sword", cl);
        if (sword != null) {
            hookConst(bridge, sword, new String[]{"isHooked", "isXposed", "detect", "check"}, false);
        }
    }

    private static void hookConst(HookBridge bridge, Class<?> cls, String[] methods, Object val) {
        for (String m : methods) {
            bridge.hookAllMethodsAfter(cls, m, (thisObj, args, res) -> val);
        }
    }
}
