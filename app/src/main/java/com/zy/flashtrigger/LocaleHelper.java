package com.zy.flashtrigger;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.LocaleList;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

import java.util.Locale;

/**
 * 运行时语言切换。
 * 所选语言同时写入系统 per-app locale（AppCompatDelegate，API33+ 落到系统、低版本由 appcompat 持久化）
 * 与本地 SharedPreferences 兜底；读取时优先系统/appcompat 记录，再回退本地。
 */
public final class LocaleHelper {

    public static final String PREF = "flash_trigger_settings";
    public static final String KEY_LOCALE = "app_locale";

    public static final String SYSTEM = "system";
    public static final String EN = "en";
    public static final String ZH_CN = "zh-rCN";
    public static final String ZH_TW = "zh-rTW";

    private LocaleHelper() {}

    /** 内部统一转 BCP47 标签（zh-rCN -> zh-CN）。 */
    private static String toBcp47(String tag) {
        return tag == null ? null : tag.replace("zh-r", "zh-");
    }

    /** 把 BCP47 标签映射回对外标签（system/en/zh-rCN/zh-rTW）。 */
    private static String fromBcp47(String bcp) {
        if (bcp == null) return SYSTEM;
        String l = bcp.toLowerCase(Locale.ROOT);
        if (l.startsWith("zh-cn") || l.startsWith("zh-hans")) return ZH_CN;
        if (l.startsWith("zh-tw") || l.startsWith("zh-hant") || l.startsWith("zh-hk")) return ZH_TW;
        if (l.startsWith("en")) return EN;
        return bcp;
    }

    /** 当前所选语言标签：system / en / zh-rCN / zh-rTW。 */
    public static String getSaved(Context ctx) {
        LocaleListCompat appLocales = AppCompatDelegate.getApplicationLocales();
        if (appLocales != null && !appLocales.isEmpty()) {
            Locale loc = appLocales.get(0);
            if (loc != null) {
                String tag = fromBcp47(loc.toLanguageTag());
                if (!SYSTEM.equals(tag)) return tag;
            }
        }
        return ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
                .getString(KEY_LOCALE, SYSTEM);
    }

    /** 持久化所选语言：写本地兜底，并同步到系统 per-app locale。 */
    public static void setSaved(Context ctx, String tag) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
                .edit().putString(KEY_LOCALE, tag).apply();
        if (SYSTEM.equals(tag)) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList());
        } else {
            AppCompatDelegate.setApplicationLocales(
                    LocaleListCompat.forLanguageTags(toBcp47(tag)));
        }
    }

    /** 根据持久化语言包装出一个新的 Context（供 attachBaseContext 使用）。 */
    public static Context wrap(Context base) {
        String tag = getSaved(base);
        Locale locale;
        if (SYSTEM.equals(tag)) {
            locale = Locale.getDefault();
        } else {
            locale = Locale.forLanguageTag(toBcp47(tag));
        }
        Locale.setDefault(locale);

        Configuration cfg = new Configuration(base.getResources().getConfiguration());
        cfg.setLocale(locale);
        cfg.setLayoutDirection(locale);
        LocaleList list = new LocaleList(locale);
        cfg.setLocales(list);
        return base.createConfigurationContext(cfg);
    }
}
