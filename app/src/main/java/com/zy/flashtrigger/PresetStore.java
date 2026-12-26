package com.zy.flashtrigger;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * 时序预设方案库：最多保存 {@link #COUNT} 组触发时序（名称 + 三段毫秒参数）。
 * 与主设置共用同一 SharedPreferences，JSON 序列化持久化。
 */
public class PresetStore {

    public static final int COUNT = 10;

    private static final String PREF = "flash_trigger_settings";
    private static final String KEY_JSON = "presets_json";
    private static final String KEY_SLOT = "current_slot";

    /** 一组时序预设。 */
    public static class Preset {
        public String name = "";
        public int cap = 0;    // ① 按下触发 → 点快门 的延时
        public int flash = 0;  // ② 按下触发 → 引闪 的延时
        public int pulse = 120; // ③ 引闪脉冲通电时长

        public boolean isEmpty() {
            return name == null || name.trim().isEmpty();
        }
    }

    private final SharedPreferences sp;

    public PresetStore(Context context) {
        sp = context.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    /** 读取第 slot 组；越界或未填写返回空 Preset。 */
    public Preset get(int slot) {
        Preset p = new Preset();
        if (slot < 0 || slot >= COUNT) return p;
        try {
            String json = sp.getString(KEY_JSON, "");
            if (json.isEmpty()) return p;
            JSONArray arr = new JSONArray(json);
            if (slot >= arr.length()) return p;
            JSONObject o = arr.getJSONObject(slot);
            p.name = o.optString("name", "");
            p.cap = o.optInt("cap", 0);
            p.flash = o.optInt("flash", 0);
            p.pulse = o.optInt("pulse", 120);
        } catch (Exception ignored) {
        }
        return p;
    }

    /** 保存第 slot 组（覆盖写回）。 */
    public void save(int slot, Preset p) {
        if (slot < 0 || slot >= COUNT) return;
        try {
            JSONArray arr = readArray();
            while (arr.length() < COUNT) arr.put(new JSONObject());
            JSONObject o = new JSONObject();
            o.put("name", p.name == null ? "" : p.name);
            o.put("cap", p.cap);
            o.put("flash", p.flash);
            o.put("pulse", p.pulse);
            arr.put(slot, o);
            sp.edit().putString(KEY_JSON, arr.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    /** 当前选中槽位；-1 表示未选择（用主页手动值）。 */
    public int getCurrentSlot() {
        return sp.getInt(KEY_SLOT, -1);
    }

    public void setCurrentSlot(int slot) {
        sp.edit().putInt(KEY_SLOT, slot).apply();
    }

    /** 当前选中的预设；未选择或为空返回 null。 */
    public Preset getCurrent() {
        int s = getCurrentSlot();
        if (s < 0) return null;
        Preset p = get(s);
        return p.isEmpty() ? null : p;
    }

    private JSONArray readArray() {
        try {
            String json = sp.getString(KEY_JSON, "");
            if (!json.isEmpty()) return new JSONArray(json);
        } catch (Exception ignored) {
        }
        return new JSONArray();
    }
}
