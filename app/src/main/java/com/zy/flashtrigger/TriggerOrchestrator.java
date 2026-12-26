package com.zy.flashtrigger;

import android.content.Context;
import android.graphics.Point;
import android.os.Handler;
import android.os.Looper;
import android.view.Display;
import android.view.WindowManager;

import java.io.IOException;

/**
 * 触发时序编排：点悬浮触发按钮后，按配置延时执行一次引闪脉冲。
 * 基于主线程 Handler 的 postDelayed，进程存活期间生效。
 */
public class TriggerOrchestrator {

    private final Context ctx;
    private final SettingsStore settings;
    private final Handler handler = new Handler(Looper.getMainLooper());

    public TriggerOrchestrator(Context context) {
        ctx = context.getApplicationContext();
        settings = new SettingsStore(ctx);
    }

    /**
     * 按当前配置触发一次，三段时序（两个延时都从“按下触发”起算，并行计时）：
     * 1) 等待 captureDelay 后在 (camX,camY) 点按快门；
     * 2) 等待 flashDelay 后引闪；
     * 3) 引闪脉冲保持 pulse 毫秒后回低、停闪。
     */
    public synchronized void trigger(float camX, float camY) {
        final Ft232Controller ctrl = Ft232Controller.getInstance(ctx);
        final int captureDelay = clampNonNeg(settings.getCaptureDelayMs());
        final int flashDelay = clampNonNeg(settings.getFlashDelayMs());
        final int pulse = clampNonNeg(settings.getFlashPulseMs());

        handler.postDelayed(() -> capture(camX, camY), captureDelay);
        handler.postDelayed(() -> fireFlash(ctrl, pulse), flashDelay);
    }

    /** 引闪脉冲：拉高 + TX 闪，保持 pulse 毫秒后回低、停闪。 */
    private void fireFlash(Ft232Controller ctrl, int pulse) {
        if (!ctrl.isOpen()) return;
        try {
            ctrl.setPhysicalHigh(true);
            ctrl.startTxBlink();
            handler.postDelayed(() -> {
                try { ctrl.setPhysicalHigh(false); } catch (IOException ignored) {}
                ctrl.stopTxBlink();
            }, pulse);
        } catch (IOException e) {
            ctrl.stopTxBlink();
        }
    }

    /** 在指定屏幕坐标点按快门（由相机按钮把自身位置传入），静默执行不弹窗。 */
    public synchronized void capture(float x, float y) {
        FlashAccessibilityService a11y = FlashAccessibilityService.getInstance();
        if (a11y == null) return;
        if (!inScreen(x, y)) return;
        a11y.tap(x, y, null);
    }

    /** 坐标是否落在当前屏幕范围内。 */
    private boolean inScreen(float x, float y) {
        WindowManager wm = (WindowManager) ctx.getSystemService(Context.WINDOW_SERVICE);
        if (wm == null) return true;
        Display disp = wm.getDefaultDisplay();
        Point size = new Point();
        disp.getSize(size);
        return x >= 0 && y >= 0 && x < size.x && y < size.y;
    }

    private static int clampNonNeg(int v) { return Math.max(0, v); }
}
