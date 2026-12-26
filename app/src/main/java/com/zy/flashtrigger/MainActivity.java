package com.zy.flashtrigger;

import android.Manifest;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.hardware.usb.UsbDevice;
import android.hardware.usb.UsbManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextWatcher;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import java.io.IOException;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private static final String ACTION_USB_PERMISSION = "com.zy.flashtrigger.v17.USB_PERMISSION";
    private static final int REQ_NOTIFICATION = 1;

    private static final int SIZE_MIN = 24;
    private static final int SIZE_MAX = 180;
    private static final int SP_MIN = 10;
    private static final int SP_MAX = 24;

    private static final int[] PRESET_COLORS = {
            0xFFFF5733, 0xFFE74C3C, 0xFFF39C12, 0xFF2ECC71,
            0xFF16A085, 0xFF3498DB, 0xFF9B59B6, 0xFF34495E
    };

    private Ft232Controller controller;
    private SettingsStore settings;
    private PresetStore presets;
    private TriggerOrchestrator orchestrator;
    private PendingIntent permissionPendingIntent;
    private String pendingBtn;

    private TextView statusView;
    private TextView levelView;
    private TextView overlayStatus;
    private TextView a11yStatus;
    private TextView currentPresetView;
    private AlertDialog saveAsDialog;
    private EditText etCaptureDelay;
    private EditText etFlashDelay;
    private EditText etPulse;
    private Button triggerButton;
    private CheckBox invertCheck;

    private final ActivityResultLauncher<String> pickImage = registerForActivityResult(
            new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null && pendingBtn != null) {
                    String path = ImageUtils.saveImageFromUri(this, uri, pendingBtn);
                    if (!path.isEmpty()) {
                        settings.setImagePath(pendingBtn, path);
                        refreshOverlay();
                    }
                }
            });

    private final BroadcastReceiver permissionReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (!ACTION_USB_PERMISSION.equals(intent.getAction())) return;
            boolean granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false);
            if (granted) {
                connect();
            } else {
                updateStatus(getString(R.string.usb_denied));
            }
        }
    };

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.wrap(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        statusView = findViewById(R.id.status);
        levelView = findViewById(R.id.level);
        overlayStatus = findViewById(R.id.overlayStatus);
        a11yStatus = findViewById(R.id.a11yStatus);
        currentPresetView = findViewById(R.id.currentPreset);
        etCaptureDelay = findViewById(R.id.etCaptureDelay);
        etFlashDelay = findViewById(R.id.etFlashDelay);
        etPulse = findViewById(R.id.etPulse);
        triggerButton = findViewById(R.id.btnTrigger);
        invertCheck = findViewById(R.id.chkInvert);
        Button reconnectButton = findViewById(R.id.btnReconnect);
        Button btnPermOverlay = findViewById(R.id.btnPermOverlay);
        Button btnPermA11y = findViewById(R.id.btnPermA11y);
        Button btnStartOverlay = findViewById(R.id.btnStartOverlay);
        Button btnStopOverlay = findViewById(R.id.btnStopOverlay);
        Button btnPresets = findViewById(R.id.btnPresets);
        btnPresets.setOnClickListener(v ->
                startActivity(new Intent(this, PresetActivity.class)));
        Button btnSavePreset = findViewById(R.id.btnSavePreset);
        Button btnSaveAsPreset = findViewById(R.id.btnSaveAsPreset);
        btnSavePreset.setOnClickListener(v -> onSavePreset());
        btnSaveAsPreset.setOnClickListener(v -> openSaveAsDialog());
        findViewById(R.id.btnLanguage).setOnClickListener(v -> openLanguageDialog());

        controller = Ft232Controller.getInstance(this);
        settings = new SettingsStore(this);
        presets = new PresetStore(this);
        orchestrator = new TriggerOrchestrator(this);

        // 进入时把当前选中方案的时序回填到主设置（防止上次未同步）
        PresetStore.Preset cur = presets.getCurrent();
        if (cur != null) {
            settings.setCaptureDelayMs(cur.cap);
            settings.setFlashDelayMs(cur.flash);
            settings.setFlashPulseMs(cur.pulse);
        }
        refreshPresetLabel();

        permissionPendingIntent = PendingIntent.getBroadcast(
                this, 0, new Intent(ACTION_USB_PERMISSION), PendingIntent.FLAG_IMMUTABLE);

        // 回填时序与反相
        etCaptureDelay.setText(String.valueOf(settings.getCaptureDelayMs()));
        etFlashDelay.setText(String.valueOf(settings.getFlashDelayMs()));
        etPulse.setText(String.valueOf(settings.getFlashPulseMs()));
        invertCheck.setChecked(settings.isInvert());
        controller.setInvert(settings.isInvert());

        // 时序参数改动即存，不依赖重新点“开启悬浮按钮”
        TextWatcher delayWatcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(android.text.Editable s) { saveInputs(); }
        };
        etCaptureDelay.addTextChangedListener(delayWatcher);
        etFlashDelay.addTextChangedListener(delayWatcher);
        etPulse.addTextChangedListener(delayWatcher);

        // 两组悬浮按钮外观
        bindGroup(SettingsStore.BTN_TRIGGER,
                findViewById(R.id.trgSizeBar), findViewById(R.id.trgSizeVal),
                findViewById(R.id.trgColorRow), findViewById(R.id.trgText),
                findViewById(R.id.trgSpBar), findViewById(R.id.trgSpVal),
                findViewById(R.id.trgPickImg), findViewById(R.id.trgClearImg));

        bindGroup(SettingsStore.BTN_CAMERA,
                findViewById(R.id.camSizeBar), findViewById(R.id.camSizeVal),
                findViewById(R.id.camColorRow), findViewById(R.id.camText),
                findViewById(R.id.camSpBar), findViewById(R.id.camSpVal),
                findViewById(R.id.camPickImg), findViewById(R.id.camClearImg));

        // 相机箭头锚定偏移距离（dp）
        SeekBar camOffsetBar = findViewById(R.id.camOffsetBar);
        TextView camOffsetVal = findViewById(R.id.camOffsetVal);
        final int offMax = 120;
        camOffsetBar.setMax(offMax);
        int off = clamp(settings.getCamOffsetDp(), 0, offMax);
        camOffsetBar.setProgress(off);
        camOffsetVal.setText(getString(R.string.offset_prefix, off));
        camOffsetBar.setOnSeekBarChangeListener(new SimpleSeek(v -> {
            settings.setCamOffsetDp(v);
            camOffsetVal.setText(getString(R.string.offset_prefix, v));
            refreshOverlay();
        }));

        triggerButton.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    applyLevel(true);
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    applyLevel(false);
                    return true;
            }
            return false;
        });

        invertCheck.setOnCheckedChangeListener((buttonView, checked) -> {
            settings.setInvert(checked);
            controller.setInvert(checked);
            if (controller.isOpen()) applyLevel(false);
        });

        reconnectButton.setOnClickListener(v -> {
            controller.close();
            connect();
        });

        btnPermOverlay.setOnClickListener(v -> {
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            startActivity(i);
        });

        btnPermA11y.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));

        btnStartOverlay.setOnClickListener(v -> {
            saveInputs();
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, R.string.toast_no_overlay, Toast.LENGTH_SHORT).show();
                return;
            }
            startService(new Intent(this, OverlayService.class).setAction(OverlayService.ACTION_SHOW));
            Toast.makeText(this, R.string.toast_overlay_on, Toast.LENGTH_SHORT).show();
        });

        btnStopOverlay.setOnClickListener(v ->
                startService(new Intent(this, OverlayService.class).setAction(OverlayService.ACTION_HIDE)));

        requestNotificationPermission();
        registerPermissionReceiver();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshPermissionStatus();
        refreshPresetLabel();
        refillTimeInputs();
        connect();
    }

    /** 把当前生效时序回填到主页三个输入框（从方案库选完返回后同步）。 */
    private void refillTimeInputs() {
        etCaptureDelay.setText(String.valueOf(settings.getCaptureDelayMs()));
        etFlashDelay.setText(String.valueOf(settings.getFlashDelayMs()));
        etPulse.setText(String.valueOf(settings.getFlashPulseMs()));
    }

    @Override
    protected void onPause() {
        super.onPause();
        // 退后台保留 USB 连接，仅回待机低电平、停闪灯
        controller.stopTxBlink();
        if (controller.isOpen()) {
            try { controller.setPhysicalHigh(false); } catch (IOException ignored) {}
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try { unregisterReceiver(permissionReceiver); } catch (Exception ignored) {}
        controller.close();
    }

    // ---------- 外观组绑定 ----------

    private void bindGroup(String btn, SeekBar sizeBar, TextView sizeVal, LinearLayout colorRow,
                           EditText textEt, SeekBar spBar, TextView spVal,
                           Button pick, Button clear) {
        sizeBar.setMax(SIZE_MAX - SIZE_MIN);
        int size = settings.getSizeDp(btn);
        sizeBar.setProgress(clamp(size - SIZE_MIN, 0, SIZE_MAX - SIZE_MIN));
        sizeVal.setText(getString(R.string.size_prefix, size));
        sizeBar.setOnSeekBarChangeListener(new SimpleSeek(v -> {
            int val = SIZE_MIN + v;
            settings.setSizeDp(btn, val);
            sizeVal.setText(getString(R.string.size_prefix, val));
            refreshOverlay();
        }));

        buildColorRow(btn, colorRow);

        textEt.setText(settings.getText(btn));
        textEt.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(android.text.Editable s) {
                settings.setText(btn, s.toString());
                refreshOverlay();
            }
        });

        spBar.setMax(SP_MAX - SP_MIN);
        int sp = settings.getTextSp(btn);
        spBar.setProgress(clamp(sp - SP_MIN, 0, SP_MAX - SP_MIN));
        spVal.setText(getString(R.string.sp_prefix, sp));
        spBar.setOnSeekBarChangeListener(new SimpleSeek(v -> {
            int val = SP_MIN + v;
            settings.setTextSp(btn, val);
            spVal.setText(getString(R.string.sp_prefix, val));
            refreshOverlay();
        }));

        pick.setOnClickListener(v -> {
            pendingBtn = btn;
            pickImage.launch("image/*");
        });
        clear.setOnClickListener(v -> {
            settings.setImagePath(btn, "");
            refreshOverlay();
        });
    }

    private void buildColorRow(String btn, LinearLayout row) {
        row.removeAllViews();
        for (int color : PRESET_COLORS) {
            View dot = new View(this);
            int dotSize = dp(40);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dotSize, dotSize);
            lp.rightMargin = dp(12);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(color);
            boolean selected = settings.getColor(btn) == color;
            g.setStroke(dp(selected ? 3 : 2), selected ? Color.WHITE : 0x33FFFFFF);
            dot.setBackground(g);
            dot.setOnClickListener(v -> {
                settings.setColor(btn, color);
                buildColorRow(btn, row);
                refreshOverlay();
            });
            row.addView(dot, lp);
        }
    }

    private void refreshOverlay() {
        startService(new Intent(this, OverlayService.class).setAction(OverlayService.ACTION_REFRESH));
    }

    private void registerPermissionReceiver() {
        IntentFilter filter = new IntentFilter(ACTION_USB_PERMISSION);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(permissionReceiver, filter, Context.RECEIVER_EXPORTED);
        } else {
            registerReceiver(permissionReceiver, filter);
        }
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIFICATION);
        }
    }

    private void refreshPresetLabel() {
        PresetStore.Preset cur = presets.getCurrent();
        currentPresetView.setText(cur == null
                ? getString(R.string.current_preset, getString(R.string.preset_none))
                : getString(R.string.current_preset, cur.name));
    }

    /** 语言选择弹窗：英语 / 简体中文 / 繁體中文，切换后重建界面生效。 */
    private void openLanguageDialog() {
        String[] tags = {LocaleHelper.EN, LocaleHelper.ZH_CN, LocaleHelper.ZH_TW};
        String[] labels = {
                getString(R.string.lang_en),
                getString(R.string.lang_zh_cn),
                getString(R.string.lang_zh_tw)
        };
        String current = LocaleHelper.getSaved(this);
        int checked = 0;
        for (int i = 0; i < tags.length; i++) {
            if (tags[i].equals(current)) checked = i;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.btn_language)
                .setSingleChoiceItems(labels, checked, (d, which) -> {
                    LocaleHelper.setSaved(this, tags[which]);
                    d.dismiss();
                    refreshOverlay();
                    recreate();
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    /** 保存到当前方案槽；当前无方案时转入另存。 */
    private void onSavePreset() {
        saveInputs();
        int slot = presets.getCurrentSlot();
        if (slot < 0) {
            openSaveAsDialog();
            return;
        }
        PresetStore.Preset p = presets.get(slot);
        if (p.isEmpty()) openSaveAsDialog();
        // 有当前方案：saveInputs 已覆盖写回，静默处理
    }

    /** 另存为：填名称并选择目标槽位。 */
    private void openSaveAsDialog() {
        PresetStore.Preset cur = presets.getCurrent();

        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(16), dp(20), dp(8));

        TextView nameLabel = new TextView(this);
        nameLabel.setText(getString(R.string.preset_name_hint));
        nameLabel.setTextSize(13);
        form.addView(nameLabel);

        EditText etName = new EditText(this);
        etName.setText(cur != null ? cur.name : "");
        etName.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        form.addView(etName);

        TextView slotLabel = new TextView(this);
        slotLabel.setText(getString(R.string.saveas_slot_hint));
        slotLabel.setTextSize(13);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.topMargin = dp(12);
        slotLabel.setLayoutParams(slp);
        form.addView(slotLabel);

        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < PresetStore.COUNT; i++) {
            PresetStore.Preset sp = presets.get(i);
            Button b = new Button(this);
            b.setAllCaps(false);
            b.setText(sp.isEmpty() ? getString(R.string.empty_slot, i + 1) : (i + 1) + "：" + sp.name);
            final int slot = i;
            final boolean empty = sp.isEmpty();
            b.setOnClickListener(v -> {
                String name = etName.getText().toString().trim();
                saveToSlot(slot, name, empty);
            });
            list.addView(b);
        }
        form.addView(list);

        saveAsDialog = new AlertDialog.Builder(this)
                .setTitle(R.string.saveas_title)
                .setView(form)
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    /** 把当前主页参数存到指定槽位；空槽直接存，已有方案弹覆盖确认。 */
    private void saveToSlot(int slot, String name, boolean slotEmpty) {
        int cap = parseInt(etCaptureDelay, settings.getCaptureDelayMs());
        int flash = parseInt(etFlashDelay, settings.getFlashDelayMs());
        int pulse = parseInt(etPulse, settings.getFlashPulseMs());
        if (name.isEmpty()) name = getString(R.string.default_preset_name, slot + 1);

        PresetStore.Preset np = new PresetStore.Preset();
        np.name = name;
        np.cap = cap;
        np.flash = flash;
        np.pulse = pulse;

        Runnable doSave = () -> {
            presets.save(slot, np);
            presets.setCurrentSlot(slot);
            refreshPresetLabel();
        };

        if (slotEmpty) {
            doSave.run();
            dismissSaveAsDialog();
        } else {
            String existing = presets.get(slot).name;
            new AlertDialog.Builder(this)
                    .setTitle(R.string.overwrite_title)
                    .setMessage(getString(R.string.overwrite_msg, existing))
                    .setPositiveButton(R.string.btn_yes, (d, w) -> {
                        doSave.run();
                        dismissSaveAsDialog();
                    })
                    .setNegativeButton(R.string.btn_no, null)
                    .show();
        }
    }

    private void dismissSaveAsDialog() {
        if (saveAsDialog != null && saveAsDialog.isShowing()) {
            saveAsDialog.dismiss();
        }
        saveAsDialog = null;
    }

    private void refreshPermissionStatus() {
        boolean overlay = Settings.canDrawOverlays(this);
        overlayStatus.setText(getString(R.string.overlay_prefix,
                getString(overlay ? R.string.overlay_granted : R.string.overlay_not_granted)));
        boolean a11y = FlashAccessibilityService.isReady();
        a11yStatus.setText(getString(R.string.a11y_prefix,
                getString(a11y ? R.string.a11y_on : R.string.a11y_off)));
    }

    private void connect() {
        List<UsbDevice> devices = controller.listFtdiDevices();
        if (devices.isEmpty()) {
            updateStatus(getString(R.string.no_device));
            return;
        }
        UsbDevice device = devices.get(0);
        if (!controller.hasPermission(device)) {
            controller.requestPermission(device, permissionPendingIntent);
            return;
        }
        try {
            controller.open(device);
            triggerButton.setEnabled(true);
            updateStatus(getString(R.string.connected));
            applyLevel(false);
        } catch (IOException e) {
            updateStatus(getString(R.string.open_failed, e.getMessage()));
        }
    }

    private void saveInputs() {
        settings.setCaptureDelayMs(parseInt(etCaptureDelay, settings.getCaptureDelayMs()));
        settings.setFlashDelayMs(parseInt(etFlashDelay, settings.getFlashDelayMs()));
        settings.setFlashPulseMs(parseInt(etPulse, settings.getFlashPulseMs()));
        // 主页手动改动同步回当前选中方案，保留方案名称
        int slot = presets.getCurrentSlot();
        if (slot >= 0) {
            PresetStore.Preset p = presets.get(slot);
            if (!p.isEmpty()) {
                p.cap = settings.getCaptureDelayMs();
                p.flash = settings.getFlashDelayMs();
                p.pulse = settings.getFlashPulseMs();
                presets.save(slot, p);
            }
        }
    }

    private static int parseInt(EditText et, int fallback) {
        try {
            String s = et.getText().toString().trim();
            return s.isEmpty() ? fallback : Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private void applyLevel(boolean high) {
        if (!controller.isOpen()) return;
        try {
            controller.setPhysicalHigh(high);
            if (high) {
                controller.startTxBlink();
                levelView.setText(getString(R.string.level_high));
            } else {
                controller.stopTxBlink();
                levelView.setText(getString(R.string.level_low));
            }
        } catch (IOException e) {
            controller.stopTxBlink();
            updateStatus(getString(R.string.output_failed, e.getMessage()));
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void updateStatus(String text) {
        statusView.setText(getString(R.string.status_prefix, text));
        if (!controller.isOpen()) {
            levelView.setText(getString(R.string.level_idle));
            triggerButton.setEnabled(false);
        }
    }

    private int dp(int v) {
        return (int) android.util.TypedValue.applyDimension(
                android.util.TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    private interface OnSeekCallback {
        void onValue(int progress);
    }

    private static class SimpleSeek implements SeekBar.OnSeekBarChangeListener {
        private final OnSeekCallback cb;
        SimpleSeek(OnSeekCallback cb) { this.cb = cb; }
        @Override public void onProgressChanged(SeekBar sb, int p, boolean fromUser) {
            if (fromUser) cb.onValue(p);
        }
        @Override public void onStartTrackingTouch(SeekBar sb) {}
        @Override public void onStopTrackingTouch(SeekBar sb) {}
    }
}
