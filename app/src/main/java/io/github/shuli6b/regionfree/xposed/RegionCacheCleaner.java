package io.github.shuli6b.regionfree.xposed;

import android.content.SharedPreferences;
import io.github.shuli6b.regionfree.data.ModuleConfig;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;

/**
 * 进程内地区缓存清理器：目标应用主进程启动最早期以自身 UID 自动清除旧地区缓存
 */
public final class RegionCacheCleaner {

    private static final String NONCE_FILE = ".regionfree_clean_nonce";

    private static final String[] KEVA_PREFIXES = {
            "pns_region_cache",
            "account_sim_check",
            "store_region_record",
            "sdk_store_region_record",
            "pns_user_region_map"
    };

    private static final String[] SHARED_PREFS_FILES = {
            "ttnet_store_region.xml",
            "key_language_sp_key.xml",
            "tpc_sp.xml"
    };

    private RegionCacheCleaner() {}

    public static void runIfNeeded(HookBridge bridge, SharedPreferences prefs, String packageName, String dataDir) {
        if (packageName == null || packageName.isEmpty()) return;

        long targetNonce = ModuleConfig.getLong(prefs, ModuleConfig.KEY_CACHE_CLEAR_NONCE, 0L);
        if (targetNonce <= 0L) return;

        File baseDir = resolveDataDir(packageName, dataDir);
        if (baseDir == null || !baseDir.exists()) return;

        File filesDir = new File(baseDir, "files");
        File nonceFile = new File(filesDir, NONCE_FILE);
        if (readLong(nonceFile) >= targetNonce) return;

        int cleaned = 0;

        File kevaRepo = new File(filesDir, "keva/repo");
        if (kevaRepo.isDirectory()) {
            File[] children = kevaRepo.listFiles();
            if (children != null) {
                for (File child : children) {
                    String name = child.getName();
                    for (String prefix : KEVA_PREFIXES) {
                        if (name.startsWith(prefix)) {
                            if (deleteRecursively(child)) cleaned++;
                            break;
                        }
                    }
                }
            }
        }

        File spDir = new File(baseDir, "shared_prefs");
        if (spDir.isDirectory()) {
            for (String spName : SHARED_PREFS_FILES) {
                File f = new File(spDir, spName);
                if (f.exists() && f.delete()) cleaned++;
            }
            File awemeXml = new File(spDir, "aweme-app.xml");
            if (awemeXml.isFile() && stripRegionKeys(awemeXml)) {
                cleaned++;
            }
        }

        if (!filesDir.exists()) filesDir.mkdirs();
        writeLong(nonceFile, targetNonce);
        if (cleaned > 0) {
            bridge.info("cache cleaned: items=" + cleaned + " nonce=" + targetNonce);
        }
    }

    private static File resolveDataDir(String pkg, String appDataDir) {
        if (appDataDir != null && !appDataDir.isEmpty()) {
            File f = new File(appDataDir);
            if (f.exists()) return f;
        }
        int userId = android.os.Process.myUid() / 100000;
        File f1 = new File("/data/user/" + userId + "/" + pkg);
        if (f1.exists()) return f1;
        if (userId == 0) {
            File f2 = new File("/data/data/" + pkg);
            if (f2.exists()) return f2;
        }
        return null;
    }

    private static boolean deleteRecursively(File f) {
        if (f == null || !f.exists()) return false;
        if (f.isDirectory()) {
            File[] children = f.listFiles();
            if (children != null) {
                for (File c : children) deleteRecursively(c);
            }
        }
        return f.delete();
    }

    private static boolean stripRegionKeys(File xmlFile) {
        try {
            StringBuilder sb = new StringBuilder();
            boolean changed = false;
            try (BufferedReader br = new BufferedReader(new FileReader(xmlFile))) {
                String line;
                while ((line = br.readLine()) != null) {
                    if (line.contains("name=\"user_current_region\"")
                            || line.contains("name=\"user_residence\"")) {
                        changed = true;
                        continue;
                    }
                    sb.append(line).append('\n');
                }
            }
            if (changed) {
                try (FileWriter fw = new FileWriter(xmlFile, false)) {
                    fw.write(sb.toString());
                }
            }
            return changed;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static long readLong(File f) {
        if (!f.isFile()) return 0L;
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String line = br.readLine();
            return line != null ? Long.parseLong(line.trim()) : 0L;
        } catch (Throwable ignored) {
            return 0L;
        }
    }

    private static void writeLong(File f, long val) {
        try (FileWriter fw = new FileWriter(f, false)) {
            fw.write(Long.toString(val));
        } catch (Throwable ignored) {}
    }
}
