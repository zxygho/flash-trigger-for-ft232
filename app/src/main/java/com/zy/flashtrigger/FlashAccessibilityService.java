package com.zy.flashtrigger;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.Intent;
import android.graphics.Path;
import android.os.Build;
import android.view.accessibility.AccessibilityEvent;

/**
 * 无障碍服务：在相机前台按指定坐标点按快门。
 * 系统绑定后长驻，静态持实例供悬浮/编排逻辑调用。
 */
public class FlashAccessibilityService extends AccessibilityService {

    /** 手势派发结果回调（主线程）。 */
    public interface TapCallback {
        void onResult(boolean success);
    }

    private static FlashAccessibilityService instance;

    public static FlashAccessibilityService getInstance() { return instance; }

    public static boolean isReady() { return instance != null; }

    @Override
    public void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
    }

    @Override
    public boolean onUnbind(Intent intent) {
        instance = null;
        return super.onUnbind(intent);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
    }

    @Override
    public void onInterrupt() {
    }

    /**
     * 在屏幕坐标 (x, y) 点按一下。
     * 稳妥写法：路径带微小位移、时长约 60ms，避免部分 ROM（如 MIUI）
     * 把零长度、过短的手势直接吞掉。
     * @param cb 系统手势完成/取消回调；返回值表示是否成功提交派发。
     */
    public boolean tap(float x, float y, TapCallback cb) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N || instance == null) {
            if (cb != null) cb.onResult(false);
            return false;
        }
        Path path = new Path();
        path.moveTo(x - 3, y);
        path.lineTo(x + 3, y);
        GestureDescription.StrokeDescription stroke =
                new GestureDescription.StrokeDescription(path, 0, 60);
        GestureDescription gesture = new GestureDescription.Builder()
                .addStroke(stroke).build();
        return dispatchGesture(gesture, new GestureResultCallback() {
            @Override
            public void onCompleted(GestureDescription gestureDescription) {
                if (cb != null) cb.onResult(true);
            }
            @Override
            public void onCancelled(GestureDescription gestureDescription) {
                if (cb != null) cb.onResult(false);
            }
        }, null);
    }
}
