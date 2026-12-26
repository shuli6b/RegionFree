package io.github.shuli6b.regionfree.xposed;

import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;
import io.github.shuli6b.regionfree.data.ModuleConfig;
import io.github.shuli6b.regionfree.data.RegionConfig;
import java.net.NetworkInterface;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/**
 * 跨机型 / 跨 ROM 通用地区、SIM、双卡/通信共享、基站与 VPN 伪装引擎
 */
public final class SimSpoofHook {

    private static final String TM = "android.telephony.TelephonyManager";
    private static final String SM = "android.telephony.SubscriptionManager";
    private static final String SI = "android.telephony.SubscriptionInfo";
    private static final int TRANSPORT_VPN = 4;
    private static final int NET_CAPABILITY_NOT_VPN = 15;
    private static final int TYPE_VPN = 17;

    private SimSpoofHook() {}

    public static void apply(HookBridge bridge, SharedPreferences prefs, ClassLoader cl, RegionConfig config) {
        boolean hideSim = ModuleConfig.getInt(prefs, ModuleConfig.KEY_SIM_SPOOF_MODE,
                ModuleConfig.SIM_MODE_SPOOF_CARRIER) == ModuleConfig.SIM_MODE_HIDE_SIM;

        hookTelephonyManager(bridge, cl, hideSim, config);

        if (ModuleConfig.getBool(prefs, ModuleConfig.KEY_SPOOF_SUBSCRIPTION, true)) {
            hookSubscription(bridge, cl, hideSim, config);
        }
        if (ModuleConfig.getBool(prefs, ModuleConfig.KEY_SPOOF_CELL, true)) {
            hookCellAndServiceState(bridge, cl, hideSim, config);
        }
        if (ModuleConfig.getBool(prefs, ModuleConfig.KEY_SPOOF_SYSTEM_PROPS, true)) {
            hookSystemProperties(bridge, prefs, cl, hideSim, config);
        }
        if (ModuleConfig.getBool(prefs, ModuleConfig.KEY_HIDE_VPN, true)) {
            hookVpnHide(bridge, cl);
        }

        hookConfigurationMccMnc(bridge, hideSim, config);

        if (ModuleConfig.getBool(prefs, ModuleConfig.KEY_SPOOF_LOCALE, false)) {
            hookLocale(bridge, config);
        }
        if (ModuleConfig.getBool(prefs, ModuleConfig.KEY_SPOOF_TIMEZONE, false)) {
            hookTimeZone(bridge, config);
        }
    }

    // ==================== 1. TelephonyManager ====================

    private static void hookTelephonyManager(HookBridge bridge, ClassLoader cl,
                                             final boolean hideSim, RegionConfig config) {
        Class<?> tmClass = bridge.findClass(TM, cl);
        if (tmClass == null) return;

        final String iso = hideSim ? "" : config.iso.toLowerCase(Locale.US);
        final String mccmnc = hideSim ? "" : config.mccmnc;
        final String carrier = hideSim ? "" : config.carrier;
        final int phoneType = hideSim ? 0 : config.phoneType;
        final int netType = hideSim ? 0 : 13;
        final int modemCount = hideSim ? 0 : 1;

        for (String m : new String[]{
                "getSimCountryIso", "getSimCountryIsoForPhone",
                "getNetworkCountryIso", "getNetworkCountryIsoForPhone"
        }) {
            bridge.hookAllConstByReturnType(tmClass, m, String.class, iso);
        }

        for (String m : new String[]{
                "getSimOperator", "getSimOperatorNumeric",
                "getSimOperatorNumericForPhone", "getSimOperatorNumericForSubscription",
                "getNetworkOperator", "getNetworkOperatorForPhone"
        }) {
            bridge.hookAllConstByReturnType(tmClass, m, String.class, mccmnc);
        }

        for (String m : new String[]{
                "getSimOperatorName", "getSimOperatorNameForPhone",
                "getNetworkOperatorName", "getNetworkOperatorNameForPhone"
        }) {
            bridge.hookAllConstByReturnType(tmClass, m, String.class, carrier);
        }

        bridge.hookAllConstByReturnType(tmClass, "getActiveModemCount", int.class, modemCount);
        bridge.hookAllConstByReturnType(tmClass, "getPhoneCount", int.class, modemCount);
        bridge.hookAllConstByReturnType(tmClass, "getSimCount", int.class, modemCount);
        bridge.hookAllConstByReturnType(tmClass, "isMultiSimEnabled", boolean.class, false);

        bridge.hookAllByReturnType(tmClass, "getSimState", int.class, (thisObj, args, res) -> {
            int slot = (args != null && args.length > 0 && args[0] instanceof Integer) ? (Integer) args[0] : 0;
            return (hideSim || slot > 0) ? 1 : 5;
        });

        bridge.hookAllByReturnType(tmClass, "hasIccCard", boolean.class, (thisObj, args, res) -> {
            int slot = (args != null && args.length > 0 && args[0] instanceof Integer) ? (Integer) args[0] : 0;
            return (!hideSim && slot == 0);
        });

        bridge.hookAllConstByReturnType(tmClass, "getPhoneType", int.class, phoneType);
        bridge.hookAllConstByReturnType(tmClass, "getCurrentPhoneType", int.class, phoneType);
        bridge.hookAllConstByReturnType(tmClass, "getCurrentPhoneTypeForSlot", int.class, phoneType);

        bridge.hookAllConstByReturnType(tmClass, "getNetworkType", int.class, netType);
        bridge.hookAllConstByReturnType(tmClass, "getDataNetworkType", int.class, netType);
        bridge.hookAllConstByReturnType(tmClass, "getVoiceNetworkType", int.class, netType);
        bridge.hookAllConstByReturnType(tmClass, "isNetworkRoaming", boolean.class, false);

        bridge.hookAllConstByReturnType(tmClass, "getSimCarrierId", int.class, -1);
        bridge.hookAllConstByReturnType(tmClass, "getSimSpecificCarrierId", int.class, -1);
        bridge.hookAllConstByReturnType(tmClass, "getCarrierIdFromSimMccMnc", int.class, -1);
        bridge.hookAllConstByReturnType(tmClass, "getSimCarrierIdName", CharSequence.class, hideSim ? null : carrier);
        bridge.hookAllConstByReturnType(tmClass, "getSimSpecificCarrierIdName", CharSequence.class, hideSim ? null : carrier);

        bridge.hookAllConstByReturnType(tmClass, "getMmsUserAgent", String.class,
                hideSim ? "" : "Android/" + config.getIsoUpper());
        bridge.hookAllConstByReturnType(tmClass, "getMmsUAProfUrl", String.class, "");

        if (hideSim) {
            bridge.hookAllConstByReturnType(tmClass, "getLine1Number", String.class, "");
            bridge.hookAllConstByReturnType(tmClass, "getSubscriberId", String.class, "");
            bridge.hookAllConstByReturnType(tmClass, "getSimSerialNumber", String.class, "");
        }
    }

    // ==================== 2. SubscriptionManager & SubscriptionInfo ====================

    private static void hookSubscription(HookBridge bridge, ClassLoader cl,
                                         final boolean hideSim, RegionConfig config) {
        Class<?> smClass = bridge.findClass(SM, cl);
        if (smClass != null) {
            final String iso = hideSim ? "" : config.iso.toLowerCase(Locale.US);

            for (String m : new String[]{
                    "getActiveSubscriptionInfoList",
                    "getAccessibleSubscriptionInfoList",
                    "getCompleteActiveSubscriptionInfoList"
            }) {
                bridge.hookAllByReturnType(smClass, m, List.class, (thisObj, args, res) -> {
                    if (hideSim) return Collections.emptyList();
                    if (res instanceof List<?>) {
                        @SuppressWarnings("unchecked")
                        List<SubscriptionInfo> list = (List<SubscriptionInfo>) res;
                        if (list.size() > 1) {
                            SubscriptionInfo chosen = pickPrimarySub(list);
                            return chosen != null ? Collections.singletonList(chosen) : Collections.emptyList();
                        }
                    }
                    return res;
                });
            }

            bridge.hookAllByReturnType(smClass, "getActiveSubscriptionInfoForSimSlotIndex",
                    SubscriptionInfo.class, (thisObj, args, res) -> {
                        int slot = (args != null && args.length > 0 && args[0] instanceof Integer)
                                ? (Integer) args[0] : 0;
                        return (hideSim || slot > 0) ? null : res;
                    });

            if (hideSim) {
                bridge.hookAllConstByReturnType(smClass, "getActiveSubscriptionInfo", SubscriptionInfo.class, null);
                bridge.hookAllConstByReturnType(smClass, "getActiveSubscriptionInfoCount", int.class, 0);
                bridge.hookAllConstByReturnType(smClass, "getActiveSubscriptionInfoCountMax", int.class, 0);
                for (String m : new String[]{
                        "getActiveDataSubscriptionId", "getDefaultDataSubscriptionId",
                        "getDefaultSmsSubscriptionId", "getDefaultVoiceSubscriptionId",
                        "getDefaultSubscriptionId"
                }) {
                    bridge.hookAllConstByReturnType(smClass, m, int.class, -1);
                }
            } else {
                bridge.hookAllByReturnType(smClass, "getActiveSubscriptionInfoCount", int.class,
                        (thisObj, args, res) -> (res instanceof Integer && (Integer) res > 1) ? 1 : res);
                bridge.hookAllConstByReturnType(smClass, "getActiveSubscriptionInfoCountMax", int.class, 1);
            }

            bridge.hookAllConstByReturnType(smClass, "getCountryIso", String.class, iso);
        }

        Class<?> siClass = bridge.findClass(SI, cl);
        if (siClass != null) {
            final String iso = hideSim ? "" : config.iso.toLowerCase(Locale.US);
            final String mccStr = hideSim ? "" : config.getMcc();
            final String mncStr = hideSim ? "" : config.getMnc();
            final int mccInt = hideSim ? 0 : config.getMccInt();
            final int mncInt = hideSim ? 0 : config.getMncInt();
            final String carrier = hideSim ? "" : config.carrier;

            bridge.hookAllConstByReturnType(siClass, "getCountryIso", String.class, iso);
            bridge.hookAllConstByReturnType(siClass, "getMccString", String.class, mccStr);
            bridge.hookAllConstByReturnType(siClass, "getMncString", String.class, mncStr);
            bridge.hookAllConstByReturnType(siClass, "getMcc", int.class, mccInt);
            bridge.hookAllConstByReturnType(siClass, "getMnc", int.class, mncInt);
            bridge.hookAllConstByReturnType(siClass, "getCarrierName", CharSequence.class, carrier);
            bridge.hookAllConstByReturnType(siClass, "getDisplayName", CharSequence.class, carrier);
            bridge.hookAllConstByReturnType(siClass, "getDataRoaming", int.class, 0);
            bridge.hookAllConstByReturnType(siClass, "getCarrierId", int.class, -1);
            if (!hideSim) {
                bridge.hookAllConstByReturnType(siClass, "getSimSlotIndex", int.class, 0);
            } else {
                bridge.hookAllConstByReturnType(siClass, "getIccId", String.class, "");
                bridge.hookAllConstByReturnType(siClass, "getNumber", String.class, "");
            }
        }
    }

    private static SubscriptionInfo pickPrimarySub(List<SubscriptionInfo> list) {
        int defSubId = -1;
        try { defSubId = SubscriptionManager.getDefaultDataSubscriptionId(); } catch (Throwable ignored) {}
        for (SubscriptionInfo info : list) {
            if (info != null && info.getSubscriptionId() == defSubId) return info;
        }
        return list.get(0);
    }

    // ==================== 3. CellInfo & ServiceState ====================

    private static void hookCellAndServiceState(HookBridge bridge, ClassLoader cl,
                                                boolean hideSim, RegionConfig config) {
        Class<?> tmClass = bridge.findClass(TM, cl);
        if (tmClass != null) {
            bridge.hookAllConstByReturnType(tmClass, "getAllCellInfo", List.class, Collections.emptyList());
            bridge.hookAllConstByReturnType(tmClass, "getCellLocation",
                    bridge.findClass("android.telephony.CellLocation", cl), null);
            bridge.hookAllConstByReturnType(tmClass, "getLastKnownCellIdentity",
                    bridge.findClass("android.telephony.CellIdentity", cl), null);
        }

        String mccStr = hideSim ? null : config.getMcc();
        String mncStr = hideSim ? null : config.getMnc();
        String opName = hideSim ? null : config.carrier;
        String mccmnc = hideSim ? "" : config.mccmnc;

        for (String clsName : new String[]{
                "android.telephony.CellIdentityNr",
                "android.telephony.CellIdentityLte",
                "android.telephony.CellIdentityGsm",
                "android.telephony.CellIdentityWcdma",
                "android.telephony.CellIdentityTdscdma"
        }) {
            Class<?> c = bridge.findClass(clsName, cl);
            if (c == null) continue;
            bridge.hookAllConstByReturnType(c, "getMccString", String.class, mccStr);
            bridge.hookAllConstByReturnType(c, "getMncString", String.class, mncStr);
            bridge.hookAllConstByReturnType(c, "getOperatorAlphaLong", CharSequence.class, opName);
            bridge.hookAllConstByReturnType(c, "getOperatorAlphaShort", CharSequence.class, opName);
        }

        Class<?> ssClass = bridge.findClass("android.telephony.ServiceState", cl);
        if (ssClass != null) {
            bridge.hookAllConstByReturnType(ssClass, "getOperatorNumeric", String.class, mccmnc);
            bridge.hookAllConstByReturnType(ssClass, "getOperatorAlphaLong", String.class, opName != null ? opName : "");
            bridge.hookAllConstByReturnType(ssClass, "getOperatorAlphaShort", String.class, opName != null ? opName : "");
        }
    }

    // ==================== 4. SystemProperties ====================

    private static void hookSystemProperties(HookBridge bridge, SharedPreferences prefs, ClassLoader cl,
                                             final boolean hideSim, final RegionConfig config) {
        Class<?> spClass = bridge.findClass("android.os.SystemProperties", cl);
        if (spClass == null) return;

        final String iso = hideSim ? "" : config.iso.toLowerCase(Locale.US);
        final String isoUpper = config.getIsoUpper();
        final String mccmnc = hideSim ? "" : config.mccmnc;
        final String carrier = hideSim ? "" : config.carrier;
        final String simState = hideSim ? "ABSENT" : "LOADED";
        final String tz = ModuleConfig.getBool(prefs, ModuleConfig.KEY_SPOOF_TIMEZONE, false) ? config.timezone : null;

        bridge.hookAllMethodsAfter(spClass, "get", (thisObj, args, res) -> {
            if (args == null || args.length == 0 || !(args[0] instanceof String)) return res;
            String replacement = mapSystemProperty((String) args[0], iso, isoUpper, mccmnc, carrier, simState, tz);
            return replacement != null ? replacement : res;
        });

        bridge.hookAllMethodsAfter(spClass, "getInt", (thisObj, args, res) -> {
            if (args != null && args.length > 0 && "persist.vendor.radio.virtualcomm".equals(args[0])) {
                return 0;
            }
            return res;
        });
    }

    private static String mapSystemProperty(String key, String iso, String isoUpper,
                                            String mccmnc, String carrier, String simState, String tz) {
        if (key == null) return null;
        if ("gsm.sim.operator.numeric".equals(key) || "gsm.operator.numeric".equals(key)
                || "ro.cdma.home.operator.numeric".equals(key)
                || key.startsWith("gsm.sim.operator.numeric.")
                || key.startsWith("gsm.operator.numeric.")) {
            return mccmnc;
        }
        if ("gsm.sim.operator.iso-country".equals(key) || "gsm.operator.iso-country".equals(key)
                || key.startsWith("gsm.sim.operator.iso-country.")
                || key.startsWith("gsm.operator.iso-country.")) {
            return iso;
        }
        if ("gsm.sim.operator.alpha".equals(key) || "gsm.operator.alpha".equals(key)
                || "gsm.sim.operator.orig.alpha".equals(key) || "gsm.operator.orig.alpha".equals(key)) {
            return carrier;
        }
        if ("gsm.sim.state".equals(key)) return simState;
        if ("gsm.operator.isroaming".equals(key)) return "false";
        if ("persist.radio.multisim.config".equals(key)) return "ssss";
        if ("persist.vendor.radio.virtualcomm".equals(key)) return "0";
        if ("ro.boot.wificountrycode".equals(key)
                || "ro.miui.region".equals(key)
                || "ro.vendor.miui.region".equals(key)
                || "persist.sys.miui.region".equals(key)
                || "ro.oplus.regionmark".equals(key)
                || "ro.vendor.oplus.regionmark".equals(key)
                || "persist.sys.oplus.region".equals(key)) {
            return isoUpper;
        }
        if (tz != null && "persist.sys.timezone".equals(key)) return tz;
        return null;
    }

    // ==================== 5. 通用 VPN 隐藏 ====================

    private static void hookVpnHide(HookBridge bridge, ClassLoader cl) {
        Class<?> ncClass = bridge.findClass("android.net.NetworkCapabilities", cl);
        if (ncClass != null) {
            bridge.hookExactMethodAfter(ncClass, "hasTransport", new Class<?>[]{int.class}, (thisObj, args, res) -> {
                if (args != null && args.length > 0 && ((Integer) args[0]) == TRANSPORT_VPN) return false;
                return res;
            });
            bridge.hookExactMethodAfter(ncClass, "hasCapability", new Class<?>[]{int.class}, (thisObj, args, res) -> {
                if (args != null && args.length > 0 && ((Integer) args[0]) == NET_CAPABILITY_NOT_VPN) return true;
                return res;
            });
        }

        Class<?> cmClass = bridge.findClass("android.net.ConnectivityManager", cl);
        if (cmClass != null) {
            bridge.hookExactMethodAfter(cmClass, "getNetworkInfo", new Class<?>[]{int.class}, (thisObj, args, res) -> {
                if (args != null && args.length > 0 && ((Integer) args[0]) == TYPE_VPN) return null;
                return res;
            });
        }

        bridge.hookExactMethodAfter(NetworkInterface.class, "getNetworkInterfaces", new Class<?>[0], (thisObj, args, res) -> {
            if (!(res instanceof Enumeration)) return res;
            @SuppressWarnings("unchecked")
            Enumeration<NetworkInterface> raw = (Enumeration<NetworkInterface>) res;
            List<NetworkInterface> filtered = new ArrayList<>();
            while (raw.hasMoreElements()) {
                NetworkInterface nif = raw.nextElement();
                if (nif != null && isVpnInterface(nif.getName())) continue;
                filtered.add(nif);
            }
            return Collections.enumeration(filtered);
        });

        Class<?> anlClass = bridge.findClass("com.ttnet.org.chromium.net.AndroidNetworkLibrary", cl);
        if (anlClass != null) {
            bridge.hookAllConstByReturnType(anlClass, "checkIsVpnOn", boolean.class, false);
        }
    }

    private static boolean isVpnInterface(String name) {
        if (name == null) return false;
        String lower = name.toLowerCase(Locale.US);
        return lower.startsWith("tun")
                || lower.startsWith("utun")
                || lower.startsWith("ppp")
                || lower.startsWith("pptp")
                || lower.startsWith("ipsec");
    }

    // ==================== 6. Configuration / Locale / TimeZone ====================

    private static void hookConfigurationMccMnc(HookBridge bridge, final boolean hideSim, RegionConfig config) {
        final int mccInt = hideSim ? 0 : config.getMccInt();
        final int mncInt = hideSim ? 0 : config.getMncInt();
        bridge.hookExactMethodAfter(Resources.class, "getConfiguration", new Class<?>[0], (thisObj, args, res) -> {
            if (res instanceof Configuration) {
                Configuration c = (Configuration) res;
                if (c.mcc != mccInt || c.mnc != mncInt) {
                    c.mcc = mccInt;
                    c.mnc = mncInt;
                }
            }
            return res;
        });
    }

    private static void hookLocale(HookBridge bridge, RegionConfig config) {
        final Locale fakeLocale = new Locale(config.localeLanguage, config.localeCountry);
        bridge.hookAllMethodsAfter(Locale.class, "getDefault", (thisObj, args, res) -> fakeLocale);
    }

    private static void hookTimeZone(HookBridge bridge, RegionConfig config) {
        final TimeZone fakeTz = TimeZone.getTimeZone(config.timezone);
        bridge.hookAllMethodsAfter(TimeZone.class, "getDefault", (thisObj, args, res) -> fakeTz);
    }
}
