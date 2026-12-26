package com.zy.flashtrigger;

import android.content.Context;
import android.content.SharedPreferences;

/** 触发时序与两个悬浮按钮的外观配置持久化（SharedPreferences）。 */
public class SettingsStore {

    public static final String BTN_TRIGGER = "trigger";
    public static final String BTN_CAMERA = "camera";

    private static final String PREF = "flash_trigger_settings";
    private final SharedPreferences sp;

    public SettingsStore(Context context) {
        sp = context.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    /** 按下触发 → 点按快门 的延时（毫秒，第一段）。 */
    public int getCaptureDelayMs() { return sp.getInt("capture_delay", 0); }
    public void setCaptureDelayMs(int v) { sp.edit().putInt("capture_delay", v).apply(); }

    /** 点按快门 → 引闪 的延时（毫秒，第二段）。 */
    public int getFlashDelayMs() { return sp.getInt("flash_delay", 0); }
    public void setFlashDelayMs(int v) { sp.edit().putInt("flash_delay", v).apply(); }

    /** 引闪脉冲宽度（DTR 保持高电平、TX 闪烁的时长，毫秒，第三段）。 */
    public int getFlashPulseMs() { return sp.getInt("flash_pulse", 120); }
    public void setFlashPulseMs(int v) { sp.edit().putInt("flash_pulse", v).apply(); }

    public boolean isInvert() { return sp.getBoolean("invert", false); }
    public void setInvert(boolean v) { sp.edit().putBoolean("invert", v).apply(); }

    // ---------- 相机箭头锚定 ----------

    /** 箭头方向：0=上 1=右 2=下 3=左。 */
    public int getCamDir() { return sp.getInt("cam_dir", 1); }
    public void setCamDir(int v) { sp.edit().putInt("cam_dir", v).apply(); }

    /** 锚定偏移距离（dp）：沿箭头方向从按钮中心向外挪的距离。 */
    public int getCamOffsetDp() { return sp.getInt("cam_offset", 40); }
    public void setCamOffsetDp(int v) { sp.edit().putInt("cam_offset", v).apply(); }

    // ---------- 按钮外观 ----------

    private static String key(String btn, String k) { return btn + "_" + k; }

    private int defaultSize(String btn) { return BTN_TRIGGER.equals(btn) ? 96 : 56; }
    private int defaultTextSp(String btn) { return BTN_TRIGGER.equals(btn) ? 18 : 10; }
    private int defaultColor(String btn) {
        return BTN_TRIGGER.equals(btn) ? 0xFFFF5733 : 0xFF34495E;
    }
    /** 默认文字留空，由界面按当前语言兜底（见 OverlayService / 布局 hint）。 */
    private String defaultText(String btn) {
        return "";
    }

    /** 按钮直径（dp）。 */
    public int getSizeDp(String btn) { return sp.getInt(key(btn, "size"), defaultSize(btn)); }
    public void setSizeDp(String btn, int v) { sp.edit().putInt(key(btn, "size"), v).apply(); }

    /** 按钮背景色（ARGB）。 */
    public int getColor(String btn) { return sp.getInt(key(btn, "color"), defaultColor(btn)); }
    public void setColor(String btn, int v) { sp.edit().putInt(key(btn, "color"), v).apply(); }

    /** 按钮文字（可为空）。 */
    public String getText(String btn) { return sp.getString(key(btn, "text"), defaultText(btn)); }
    public void setText(String btn, String v) { sp.edit().putString(key(btn, "text"), v).apply(); }

    /** 文字字号（sp）。 */
    public int getTextSp(String btn) { return sp.getInt(key(btn, "textsp"), defaultTextSp(btn)); }
    public void setTextSp(String btn, int v) { sp.edit().putInt(key(btn, "textsp"), v).apply(); }

    /** 按钮图片私有路径，空串表示无图片、用纯色背景。 */
    public String getImagePath(String btn) { return sp.getString(key(btn, "image"), ""); }
    public void setImagePath(String btn, String path) { sp.edit().putString(key(btn, "image"), path).apply(); }
}
