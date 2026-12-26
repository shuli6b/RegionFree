package io.github.shuli6b.regionfree.data;

import android.content.SharedPreferences;

/**
 * 统一配置键与读取工具（同时支持 Modern Xposed RemotePreferences 与 Legacy XSharedPreferences）
 */
public final class ModuleConfig {

    public static final String MODULE_PACKAGE = "io.github.shuli6b.regionfree";
    public static final String PREFS_NAME = "regionfree_prefs";

    public static final int SIM_MODE_SPOOF_CARRIER = 0;
    public static final int SIM_MODE_HIDE_SIM = 1;

    public static final int THEME_SYSTEM = 0;
    public static final int THEME_LIGHT = 1;
    public static final int THEME_DARK = 2;

    public static final String KEY_REGION_INDEX = "region_index";
    public static final String KEY_SIM_SPOOF_MODE = "sim_spoof_mode";
    public static final String KEY_THEME_MODE = "theme_mode";

    public static final String KEY_SPOOF_ENABLED = "spoof_enabled";
    public static final String KEY_SPOOF_SUBSCRIPTION = "spoof_subscription";
    public static final String KEY_SPOOF_SYSTEM_PROPS = "spoof_system_props";
    public static final String KEY_SPOOF_CELL = "spoof_cell";
    public static final String KEY_HIDE_VPN = "hide_vpn";
    public static final String KEY_ANTI_DETECTION = "anti_detection";

    public static final String KEY_AUTO_CLEAR_CACHE = "auto_clear_cache";
    public static final String KEY_CACHE_CLEAR_NONCE = "cache_clear_nonce";
    public static final String KEY_SPOOF_TIMEZONE = "spoof_timezone";
    public static final String KEY_SPOOF_LOCALE = "spoof_locale";
    public static final String KEY_BYTEDANCE_APPINFO = "bytedance_appinfo";
    public static final String KEY_VERBOSE_LOG = "verbose_log";

    private ModuleConfig() {}

    public static boolean getDefaultBool(String key) {
        return KEY_SPOOF_ENABLED.equals(key)
                || KEY_SPOOF_SUBSCRIPTION.equals(key)
                || KEY_SPOOF_SYSTEM_PROPS.equals(key)
                || KEY_SPOOF_CELL.equals(key)
                || KEY_HIDE_VPN.equals(key)
                || KEY_ANTI_DETECTION.equals(key)
                || KEY_AUTO_CLEAR_CACHE.equals(key);
    }

    public static boolean getBool(SharedPreferences prefs, String key, boolean def) {
        if (prefs == null) return def;
        try { return prefs.getBoolean(key, def); } catch (Throwable t) { return def; }
    }

    public static int getInt(SharedPreferences prefs, String key, int def) {
        if (prefs == null) return def;
        try { return prefs.getInt(key, def); } catch (Throwable t) { return def; }
    }

    public static long getLong(SharedPreferences prefs, String key, long def) {
        if (prefs == null) return def;
        try { return prefs.getLong(key, def); } catch (Throwable t) { return def; }
    }

    public static RegionConfig getRegion(SharedPreferences prefs) {
        return RegionConfig.getSafe(getInt(prefs, KEY_REGION_INDEX, 0));
    }
}
