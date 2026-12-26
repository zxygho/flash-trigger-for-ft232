package com.zy.flashtrigger;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

/** 时序预设方案库：10 组可存、可编辑、点选即应用到主页。 */
public class PresetActivity extends AppCompatActivity {

    private static final int SELECT_BG = 0xFFFF5733;
    private static final int CARD_BG = 0xFFF2F3F5;
    private static final int CARD_BORDER = 0x33000000;
    private static final int TEXT_DARK = 0xFF1A1A1A;
    private static final int TEXT_SUB = 0xFF666666;

    private PresetStore presets;
    private SettingsStore settings;
    private LinearLayout rowsRoot;

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.wrap(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_preset);

        presets = new PresetStore(this);
        settings = new SettingsStore(this);
        rowsRoot = findViewById(R.id.presetRows);

        render();
    }

    /** 渲染 10 张卡片，分 3 行（4 / 4 / 2）。 */
    private void render() {
        rowsRoot.removeAllViews();
        int[][] rows = {{0, 1, 2, 3}, {4, 5, 6, 7}, {8, 9}};
        for (int[] row : rows) {
            LinearLayout rowBox = new LinearLayout(this);
            rowBox.setOrientation(LinearLayout.HORIZONTAL);
            rowBox.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            rp.bottomMargin = dp(10);
            rowBox.setLayoutParams(rp);
            for (int slot : row) {
                rowBox.addView(buildCard(slot), new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            }
            rowsRoot.addView(rowBox);
        }
    }

    private View buildCard(int slot) {
        PresetStore.Preset p = presets.get(slot);
        boolean selected = presets.getCurrentSlot() == slot && !p.isEmpty();

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(12), dp(12), dp(12), dp(12));

        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.RECTANGLE);
        bg.setCornerRadius(dp(14));
        bg.setColor(CARD_BG);
        bg.setStroke(dp(selected ? 3 : 1), selected ? SELECT_BG : CARD_BORDER);
        card.setBackground(bg);

        TextView title = new TextView(this);
        title.setText(p.isEmpty() ? getString(R.string.preset_empty, slot + 1) : p.name);
        title.setTextSize(15);
        title.setTextColor(selected ? SELECT_BG : TEXT_DARK);
        title.setSingleLine(true);
        card.addView(title);

        TextView status = new TextView(this);
        status.setText(selected ? getString(R.string.preset_in_use) : "");
        status.setTextSize(12);
        status.setTextColor(SELECT_BG);
        LinearLayout.LayoutParams stp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        stp.topMargin = dp(2);
        status.setLayoutParams(stp);
        card.addView(status);

        TextView summary = new TextView(this);
        summary.setText(getString(R.string.preset_summary, p.cap, p.flash, p.pulse));
        summary.setTextSize(12);
        summary.setTextColor(TEXT_SUB);
        summary.setLineSpacing(dp(2), 1f);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        sp.topMargin = dp(6);
        summary.setLayoutParams(sp);
        card.addView(summary);

        Button edit = new Button(this);
        edit.setText(R.string.btn_edit);
        edit.setTextSize(12);
        edit.setAllCaps(false);
        LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ep.topMargin = dp(8);
        edit.setLayoutParams(ep);
        edit.setOnClickListener(v -> openEditor(slot));
        card.addView(edit);

        // 单击卡片：选中并应用，返回主页
        card.setOnClickListener(v -> {
            if (p.isEmpty()) {
                openEditor(slot);
                return;
            }
            applyPreset(slot, p);
            finish();
        });
        return card;
    }

    /** 选中槽位并把三段时序写进主设置。 */
    private void applyPreset(int slot, PresetStore.Preset p) {
        presets.setCurrentSlot(slot);
        settings.setCaptureDelayMs(p.cap);
        settings.setFlashDelayMs(p.flash);
        settings.setFlashPulseMs(p.pulse);
    }

    /** 编辑对话框：名称 + 三段毫秒参数。 */
    private void openEditor(int slot) {
        PresetStore.Preset p = presets.get(slot);

        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(16), dp(20), dp(8));

        EditText etName = field(form, getString(R.string.preset_name_hint), p.name, false);
        EditText etCap = field(form, getString(R.string.cap_delay_ms), String.valueOf(p.cap), true);
        EditText etFlash = field(form, getString(R.string.flash_delay_ms), String.valueOf(p.flash), true);
        EditText etPulse = field(form, getString(R.string.pulse_ms), String.valueOf(p.pulse), true);

        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.preset_title, slot + 1))
                .setView(form)
                .setPositiveButton(R.string.btn_save, (d, w) -> {
                    PresetStore.Preset np = new PresetStore.Preset();
                    np.name = etName.getText().toString().trim();
                    np.cap = parseInt(etCap, p.cap);
                    np.flash = parseInt(etFlash, p.flash);
                    np.pulse = parseInt(etPulse, p.pulse);
                    presets.save(slot, np);
                    // 空槽首次保存即选中并应用
                    if (p.isEmpty() && !np.isEmpty()) {
                        applyPreset(slot, np);
                        finish();
                    } else {
                        render();
                    }
                }})
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    private EditText field(LinearLayout parent, String label, String value, boolean numeric) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(13);
        tv.setTextColor(TEXT_DARK);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tp.topMargin = dp(10);
        tv.setLayoutParams(tp);
        parent.addView(tv);

        EditText et = new EditText(this);
        et.setText(value);
        et.setTextColor(TEXT_DARK);
        // 名称允许文字与符号（/ , f 光圈等）；数值字段仅数字
        et.setInputType(numeric
                ? android.text.InputType.TYPE_CLASS_NUMBER
                : android.text.InputType.TYPE_CLASS_TEXT
                        | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        parent.addView(et);
        return et;
    }

    private static int parseInt(EditText et, int fallback) {
        try {
            String s = et.getText().toString().trim();
            return s.isEmpty() ? fallback : Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private int dp(int v) {
        return (int) android.util.TypedValue.applyDimension(
                android.util.TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }
}
