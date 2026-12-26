package io.github.shuli6b.regionfree.data;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 全球国家/地区与运营商预设配置
 */
public class RegionConfig {
    public final String group;
    public final String iso;
    public final String mccmnc;
    public final String carrier;
    public final String countryName;
    public final String displayName;
    public final String localeLanguage;
    public final String localeCountry;
    public final String timezone;
    public final int phoneType;

    public RegionConfig(String group, String iso, String mccmnc, String carrier,
                        String countryName, String localeLanguage, String localeCountry,
                        String timezone) {
        this(group, iso, mccmnc, carrier, countryName, localeLanguage, localeCountry, timezone, 1);
    }

    public RegionConfig(String group, String iso, String mccmnc, String carrier,
                        String countryName, String localeLanguage, String localeCountry,
                        String timezone, int phoneType) {
        this.group = group;
        this.iso = iso;
        this.mccmnc = mccmnc;
        this.carrier = carrier;
        this.countryName = countryName;
        this.displayName = countryName + " · " + carrier;
        this.localeLanguage = localeLanguage;
        this.localeCountry = localeCountry;
        this.timezone = timezone;
        this.phoneType = phoneType;
    }

    public String getMcc() {
        return (mccmnc != null && mccmnc.length() >= 3) ? mccmnc.substring(0, 3) : "310";
    }

    public String getMnc() {
        return (mccmnc != null && mccmnc.length() > 3) ? mccmnc.substring(3) : "260";
    }

    public int getMccInt() {
        try { return Integer.parseInt(getMcc()); } catch (Throwable t) { return 310; }
    }

    public int getMncInt() {
        try { return Integer.parseInt(getMnc()); } catch (Throwable t) { return 260; }
    }

    public String getIsoUpper() {
        return iso != null ? iso.toUpperCase(Locale.US) : "US";
    }

    public static final RegionConfig[] REGIONS = {
        // === 北美 ===
        new RegionConfig("北美", "us", "310260", "T-Mobile", "美国", "en", "US", "America/New_York"),
        new RegionConfig("北美", "us", "311480", "Verizon", "美国", "en", "US", "America/New_York", 2),
        new RegionConfig("北美", "us", "310410", "AT&T", "美国", "en", "US", "America/New_York"),
        new RegionConfig("北美", "ca", "302720", "Rogers", "加拿大", "en", "CA", "America/Toronto"),
        new RegionConfig("北美", "ca", "302610", "Bell", "加拿大", "en", "CA", "America/Toronto"),
        new RegionConfig("北美", "mx", "334020", "Telcel", "墨西哥", "es", "MX", "America/Mexico_City"),

        // === 亚洲 ===
        new RegionConfig("亚洲", "jp", "44010", "NTT DOCOMO", "日本", "ja", "JP", "Asia/Tokyo"),
        new RegionConfig("亚洲", "jp", "44020", "SoftBank", "日本", "ja", "JP", "Asia/Tokyo"),
        new RegionConfig("亚洲", "kr", "45005", "SK Telecom", "韩国", "ko", "KR", "Asia/Seoul"),
        new RegionConfig("亚洲", "sg", "52501", "Singtel", "新加坡", "en", "SG", "Asia/Singapore"),
        new RegionConfig("亚洲", "tw", "46692", "中华电信", "中国台湾", "zh", "TW", "Asia/Taipei"),
        new RegionConfig("亚洲", "my", "50212", "Maxis", "马来西亚", "ms", "MY", "Asia/Kuala_Lumpur"),
        new RegionConfig("亚洲", "th", "52001", "AIS", "泰国", "th", "TH", "Asia/Bangkok"),
        new RegionConfig("亚洲", "vn", "45204", "Viettel", "越南", "vi", "VN", "Asia/Ho_Chi_Minh"),
        new RegionConfig("亚洲", "id", "51010", "Telkomsel", "印尼", "in", "ID", "Asia/Jakarta"),
        new RegionConfig("亚洲", "ph", "51502", "Globe", "菲律宾", "en", "PH", "Asia/Manila"),
        new RegionConfig("亚洲", "in", "40410", "Airtel", "印度", "hi", "IN", "Asia/Kolkata"),
        new RegionConfig("亚洲", "ae", "42402", "Etisalat", "阿联酋", "ar", "AE", "Asia/Dubai"),
        new RegionConfig("亚洲", "sa", "42001", "STC", "沙特", "ar", "SA", "Asia/Riyadh"),

        // === 欧洲 ===
        new RegionConfig("欧洲", "gb", "23430", "EE", "英国", "en", "GB", "Europe/London"),
        new RegionConfig("欧洲", "gb", "23410", "O2", "英国", "en", "GB", "Europe/London"),
        new RegionConfig("欧洲", "de", "26201", "Telekom", "德国", "de", "DE", "Europe/Berlin"),
        new RegionConfig("欧洲", "de", "26202", "Vodafone", "德国", "de", "DE", "Europe/Berlin"),
        new RegionConfig("欧洲", "fr", "20801", "Orange", "法国", "fr", "FR", "Europe/Paris"),
        new RegionConfig("欧洲", "fr", "20810", "SFR", "法国", "fr", "FR", "Europe/Paris"),
        new RegionConfig("欧洲", "nl", "20408", "KPN", "荷兰", "nl", "NL", "Europe/Amsterdam"),
        new RegionConfig("欧洲", "it", "22201", "TIM", "意大利", "it", "IT", "Europe/Rome"),
        new RegionConfig("欧洲", "es", "21407", "Movistar", "西班牙", "es", "ES", "Europe/Madrid"),
        new RegionConfig("欧洲", "ch", "22801", "Swisscom", "瑞士", "de", "CH", "Europe/Zurich"),
        new RegionConfig("欧洲", "se", "24001", "Telia", "瑞典", "sv", "SE", "Europe/Stockholm"),
        new RegionConfig("欧洲", "no", "24201", "Telenor", "挪威", "no", "NO", "Europe/Oslo"),
        new RegionConfig("欧洲", "fi", "24405", "Elisa", "芬兰", "fi", "FI", "Europe/Helsinki"),
        new RegionConfig("欧洲", "dk", "23801", "TDC", "丹麦", "da", "DK", "Europe/Copenhagen"),
        new RegionConfig("欧洲", "be", "20601", "Proximus", "比利时", "fr", "BE", "Europe/Brussels"),
        new RegionConfig("欧洲", "at", "23201", "A1", "奥地利", "de", "AT", "Europe/Vienna"),
        new RegionConfig("欧洲", "pl", "26006", "Play", "波兰", "pl", "PL", "Europe/Warsaw"),
        new RegionConfig("欧洲", "pt", "26801", "MEO", "葡萄牙", "pt", "PT", "Europe/Lisbon"),
        new RegionConfig("欧洲", "gr", "20201", "Cosmote", "希腊", "el", "GR", "Europe/Athens"),
        new RegionConfig("欧洲", "cz", "23001", "T-Mobile", "捷克", "cs", "CZ", "Europe/Prague"),
        new RegionConfig("欧洲", "hu", "21630", "Telekom", "匈牙利", "hu", "HU", "Europe/Budapest"),
        new RegionConfig("欧洲", "ro", "22610", "Orange", "罗马尼亚", "ro", "RO", "Europe/Bucharest"),
        new RegionConfig("欧洲", "tr", "28601", "Turkcell", "土耳其", "tr", "TR", "Europe/Istanbul"),
        new RegionConfig("欧洲", "ua", "25503", "Kyivstar", "乌克兰", "uk", "UA", "Europe/Kiev"),
        new RegionConfig("欧洲", "ru", "25001", "MTS", "俄罗斯", "ru", "RU", "Europe/Moscow"),

        // === 大洋洲 ===
        new RegionConfig("大洋洲", "au", "50501", "Telstra", "澳大利亚", "en", "AU", "Australia/Sydney"),
        new RegionConfig("大洋洲", "nz", "53005", "Spark", "新西兰", "en", "NZ", "Pacific/Auckland"),

        // === 南美 ===
        new RegionConfig("南美", "br", "72406", "Vivo", "巴西", "pt", "BR", "America/Sao_Paulo"),
        new RegionConfig("南美", "ar", "722310", "Claro", "阿根廷", "es", "AR", "America/Argentina/Buenos_Aires"),
        new RegionConfig("南美", "cl", "73001", "Entel", "智利", "es", "CL", "America/Santiago"),

        // === 非洲 ===
        new RegionConfig("非洲", "za", "65501", "Vodacom", "南非", "en", "ZA", "Africa/Johannesburg"),
        new RegionConfig("非洲", "eg", "60201", "Orange", "埃及", "ar", "EG", "Africa/Cairo"),
        new RegionConfig("非洲", "ng", "62130", "MTN", "尼日利亚", "en", "NG", "Africa/Lagos"),
    };

    /** 首页快捷切换热门地区索引（美 / 日 / 韩 / 新 / 台 / 英 / 德 / 澳） */
    public static final int[] QUICK_PICK_INDICES = { 0, 6, 8, 9, 10, 19, 21, 44 };

    public static RegionConfig getSafe(int index) {
        return (index >= 0 && index < REGIONS.length) ? REGIONS[index] : REGIONS[0];
    }

    public static int indexOf(RegionConfig target) {
        for (int i = 0; i < REGIONS.length; i++) {
            if (REGIONS[i] == target) return i;
        }
        return 0;
    }

    public static List<RegionConfig> search(String query) {
        List<RegionConfig> results = new ArrayList<>();
        String q = (query == null) ? "" : query.trim().toLowerCase(Locale.ROOT);
        for (RegionConfig r : REGIONS) {
            if (q.isEmpty()
                    || r.iso.toLowerCase(Locale.ROOT).contains(q)
                    || r.carrier.toLowerCase(Locale.ROOT).contains(q)
                    || r.countryName.toLowerCase(Locale.ROOT).contains(q)
                    || r.displayName.toLowerCase(Locale.ROOT).contains(q)
                    || r.group.toLowerCase(Locale.ROOT).contains(q)
                    || r.mccmnc.contains(q)
                    || r.timezone.toLowerCase(Locale.ROOT).contains(q)) {
                results.add(r);
            }
        }
        return results;
    }
}
