package io.github.shuli6b.regionfree.xposed;

import android.content.SharedPreferences;
import io.github.shuli6b.regionfree.data.ModuleConfig;
import io.github.shuli6b.regionfree.data.RegionConfig;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 字节系 TTNet AppInfo 安全可选适配与地区请求审计（非字节系自动跳过）
 */
public final class AppInfoHook {

    private static final String TTAPPINFO_APPINFO = "com.ttnet.org.chromium.net.TTAppInfoProvider$AppInfo";
    private static final String REQUEST_MODEL = "com.bytedance.i18n.region.network.model.RequestModel";
    private static final AtomicInteger sReqCount = new AtomicInteger(0);

    private AppInfoHook() {}

    public static void apply(HookBridge bridge, SharedPreferences prefs, ClassLoader cl, RegionConfig config) {
        if (ModuleConfig.getBool(prefs, ModuleConfig.KEY_BYTEDANCE_APPINFO, false)) {
            boolean hideSim = ModuleConfig.getInt(prefs, ModuleConfig.KEY_SIM_SPOOF_MODE,
                    ModuleConfig.SIM_MODE_SPOOF_CARRIER) == ModuleConfig.SIM_MODE_HIDE_SIM;
            String region = hideSim ? "" : config.iso.toUpperCase(Locale.US);
            hookAppInfoGettersAndSetters(bridge, cl, region, hideSim);
        }

        if (bridge.isVerbose()) {
            hookRegionRequestAudit(bridge, cl);
        }
    }

    private static void hookAppInfoGettersAndSetters(HookBridge bridge, ClassLoader cl,
                                                     final String region, final boolean hideSim) {
        Class<?> appInfoClass = bridge.findClass(TTAPPINFO_APPINFO, cl);
        if (appInfoClass == null) return;

        if (!hideSim && !region.isEmpty()) {
            for (String name : new String[]{
                    "getCarrierRegion", "getCarrierRegion1", "getCarrierRegion2",
                    "getCarrierRegionV2", "getSysRegion", "getInitRegion", "getRegion"
            }) {
                bridge.hookExactMethodAfter(appInfoClass, name, new Class<?>[0], (thisObj, args, res) -> region);
            }
            for (String name : new String[]{"setCarrierRegion", "setCarrierRegion1", "setSysRegion", "setInitRegion"}) {
                bridge.hookExactMethodBefore(appInfoClass, name, new Class<?>[]{String.class}, false, (thisObj, args) -> {
                    if (args != null && args.length > 0) args[0] = region;
                });
            }
        } else if (hideSim) {
            for (String getter : new String[]{
                    "getCarrierRegion", "getCarrierRegion1", "getCarrierRegion2", "getCarrierRegionV2"
            }) {
                bridge.hookExactMethodAfter(appInfoClass, getter, new Class<?>[0], (thisObj, args, res) -> "");
            }
        }

        bridge.hookExactMethodAfter(appInfoClass, "getIsDomestic", new Class<?>[0], (thisObj, args, res) -> "0");
    }

    private static void hookRegionRequestAudit(HookBridge bridge, ClassLoader cl) {
        Class<?> reqClass = bridge.findClass(REQUEST_MODEL, cl);
        if (reqClass == null) return;

        bridge.hookAllConstructorsAfter(reqClass, (thisObj, args, res) -> {
            int n = sReqCount.incrementAndGet();
            if (n > 10 && n % 25 != 0) return res;
            if (thisObj != null) {
                bridge.info("region-req #" + n + " " + summarizeRequestModel(thisObj));
            }
            return res;
        });
    }

    private static String summarizeRequestModel(Object model) {
        StringBuilder sb = new StringBuilder();
        sb.append("scene=").append(readField(model, "scene"));
        sb.append(" carrier=").append(readField(model, "carrierRegion"));
        sb.append(" mccMnc=").append(readField(model, "mccMnc"));
        sb.append(" netSim=").append(readField(model, "networkSimRegion"));
        Object simObj = readField(model, "simInfo");
        if (simObj instanceof List<?>) {
            sb.append(" simCount=").append(((List<?>) simObj).size());
        }
        return sb.toString();
    }

    private static Object readField(Object obj, String fieldName) {
        try {
            Field f = obj.getClass().getDeclaredField(fieldName);
            f.setAccessible(true);
            return f.get(obj);
        } catch (Throwable ignored) {
            return null;
        }
    }
}
