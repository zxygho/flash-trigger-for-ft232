package com.zy.flashtrigger;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;

/**
 * 前台悬浮服务：在相机上层叠加两个可拖拽悬浮按钮。
 * 大"触发"按钮触发引闪时序；小"相机箭头"标记锚点方向，单击循环切换指向，
 * 点按落点 = 箭头中心 + 方向 × 偏移距离，避开图标自身落到真实快门位置。
 */
public class OverlayService extends Service {

    public static final String ACTION_SHOW = "com.zy.flashtrigger.SHOW";
    public static final String ACTION_HIDE = "com.zy.flashtrigger.HIDE";
    public static final String ACTION_REFRESH = "com.zy.flashtrigger.REFRESH";

    private static final String CHANNEL_ID = "overlay_channel";
    private static final int NOTIF_ID = 1001;

    private WindowManager wm;
    private TextView fabTrigger;
    private TextView fabCamera;
    private WindowManager.LayoutParams triggerParams;
    private WindowManager.LayoutParams cameraParams;

    private SettingsStore settings;
    private TriggerOrchestrator orchestrator;

    private int touchSlop;

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(LocaleHelper.wrap(base));
    }

    @Override
    public void onCreate() {
        super.onCreate();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        settings = new SettingsStore(this);
        orchestrator = new TriggerOrchestrator(this);
        touchSlop = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 10, getResources().getDisplayMetrics());
        ensureChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent != null ? intent.getAction() : ACTION_SHOW;
        startForeground(NOTIF_ID, buildNotification());
        switch (action == null ? ACTION_SHOW : action) {
            case ACTION_HIDE:
                removeAllOverlays();
                stopSelf();
                break;
            case ACTION_REFRESH:
                removeAllOverlays();
                showButtons();
                break;
            default:
                showButtons();
                break;
        }
        return START_STICKY;
    }

    // ---------- 悬浮按钮 ----------

    private void showButtons() {
        if (fabTrigger == null) {
            fabTrigger = buildButton(SettingsStore.BTN_TRIGGER);
            int size = dp(settings.getSizeDp(SettingsStore.BTN_TRIGGER));
            triggerParams = baseParams(size, size, true);
            triggerParams.gravity = Gravity.TOP | Gravity.START;
            triggerParams.x = dp(24);
            triggerParams.y = dp(160);
            fabTrigger.setOnTouchListener(new DragListener(fabTrigger, triggerParams,
                    () -> {
                        // 以相机箭头为锚点，沿箭头方向偏移后交给编排器触发
                        if (fabCamera == null) return;
                        float[] c = anchoredPoint();
                        orchestrator.trigger(c[0], c[1]);
                    }));
            wm.addView(fabTrigger, triggerParams);
        }

        if (fabCamera == null) {
            fabCamera = buildButton(SettingsStore.BTN_CAMERA);
            int size = dp(settings.getSizeDp(SettingsStore.BTN_CAMERA));
            cameraParams = baseParams(size, size, true);
            cameraParams.gravity = Gravity.TOP | Gravity.START;
            cameraParams.x = dp(24);
            cameraParams.y = dp(280);
            // 单击箭头：循环切换指向（上→右→下→左），不触发点按
            fabCamera.setOnTouchListener(new DragListener(fabCamera, cameraParams, () -> {
                int d = (settings.getCamDir() + 1) % 4;
                settings.setCamDir(d);
                fabCamera.setText(ARROW[d]);
            }));
            wm.addView(fabCamera, cameraParams);
        }
    }

    /** 方向字符：0上 1右 2下 3左。 */
    private static final String[] ARROW = {"↑", "→", "↓", "←"};

    /** 方向单位向量（屏幕坐标 y 向下为正）。 */
    private float[] dirVector(int dir) {
        switch (dir) {
            case 0: return new float[]{0, -1};
            case 1: return new float[]{1, 0};
            case 2: return new float[]{0, 1};
            default: return new float[]{-1, 0};
        }
    }

    /** 取视图在屏幕上的真实中心坐标 [x, y]（px）。宽高未布局完时用配置直径兜底。 */
    private float[] centerOnScreen(View v) {
        int[] loc = new int[2];
        v.getLocationOnScreen(loc);
        int w = v.getWidth();
        int h = v.getHeight();
        if (w <= 0) w = dp(settings.getSizeDp(SettingsStore.BTN_CAMERA));
        if (h <= 0) h = w;
        return new float[]{ loc[0] + w / 2f, loc[1] + h / 2f };
    }

    /** 锚定点：按钮中心沿箭头方向外移偏移距离后的屏幕坐标。 */
    private float[] anchoredPoint() {
        float[] c = centerOnScreen(fabCamera);
        int offPx = dp(settings.getCamOffsetDp());
        float[] v = dirVector(settings.getCamDir());
        return new float[]{ c[0] + v[0] * offPx, c[1] + v[1] * offPx };
    }

    private TextView buildButton(String btn) {
        TextView tv = new TextView(this);
        if (SettingsStore.BTN_CAMERA.equals(btn)) {
            tv.setText(ARROW[settings.getCamDir()]);
        } else {
            String text = settings.getText(btn);
            if (text == null || text.isEmpty()) {
                text = getString(R.string.default_trigger);
            }
            tv.setText(text);
        }
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, settings.getTextSp(btn));
        tv.setGravity(Gravity.CENTER);
        tv.setBackground(buildBackground(btn));
        return tv;
    }

    private Drawable buildBackground(String btn) {
        Bitmap bmp = ImageUtils.decodeCircular(settings.getImagePath(btn));
        if (bmp != null) return new BitmapDrawable(getResources(), bmp);
        GradientDrawable oval = new GradientDrawable();
        oval.setShape(GradientDrawable.OVAL);
        oval.setColor(settings.getColor(btn));
        oval.setStroke(dp(2), Color.WHITE);
        return oval;
    }

    private void removeAllOverlays() {
        if (fabTrigger != null) {
            try { wm.removeView(fabTrigger); } catch (Exception ignored) {}
            fabTrigger = null;
        }
        if (fabCamera != null) {
            try { wm.removeView(fabCamera); } catch (Exception ignored) {}
            fabCamera = null;
        }
    }

    // ---------- 拖拽 / 点击 ----------

    private class DragListener implements View.OnTouchListener {
        private final View view;
        private final WindowManager.LayoutParams params;
        private final Runnable clickAction;
        private float downX, downY;
        private int startX, startY;
        private boolean dragged;

        DragListener(View view, WindowManager.LayoutParams params, Runnable clickAction) {
            this.view = view;
            this.params = params;
            this.clickAction = clickAction;
        }

        @Override
        public boolean onTouch(View v, MotionEvent ev) {
            switch (ev.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    downX = ev.getRawX();
                    downY = ev.getRawY();
                    startX = params.x;
                    startY = params.y;
                    dragged = false;
                    view.setAlpha(0.7f);
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float dx = ev.getRawX() - downX;
                    float dy = ev.getRawY() - downY;
                    if (Math.abs(dx) > touchSlop || Math.abs(dy) > touchSlop) dragged = true;
                    if (dragged) {
                        params.x = startX + (int) dx;
                        params.y = startY + (int) dy;
                        wm.updateViewLayout(view, params);
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                    view.setAlpha(1f);
                    if (!dragged) clickAction.run();
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    view.setAlpha(1f);
                    return true;
            }
            return false;
        }
    }

    // ---------- 工具 ----------

    private WindowManager.LayoutParams baseParams(int w, int h, boolean notFocusable) {
        WindowManager.LayoutParams p = new WindowManager.LayoutParams();
        p.width = w;
        p.height = h;
        p.type = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
        p.format = PixelFormat.TRANSLUCENT;
        int flags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL;
        if (notFocusable) flags |= WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
        p.flags = flags;
        return p;
    }

    private int dp(int v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                getResources().getDisplayMetrics());
    }

    private void ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            NotificationChannel ch = new NotificationChannel(CHANNEL_ID, getString(R.string.notif_channel),
                    NotificationManager.IMPORTANCE_MIN);
            nm.createNotificationChannel(ch);
        }
    }

    private Notification buildNotification() {
        Notification.Builder b = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);
        b.setContentTitle(getString(R.string.notif_title));
        b.setContentText(getString(R.string.notif_text));
        b.setSmallIcon(android.R.drawable.ic_menu_camera);
        return b.build();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public void onDestroy() {
        removeAllOverlays();
        super.onDestroy();
    }
}
