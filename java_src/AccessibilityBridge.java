/*
 * 作者：sky言午
 */

package com.example.networktoggler;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.Context;
import android.graphics.Path;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * 无障碍能力反射桥（v1.8.2）
 * <p>
 * 通过反射调用 GuardQuitAccessibilityService 的静态能力与大退、屏蔽键盘，
 * 以及无障碍服务的全局动作（返回/桌面/最近任务/通知栏/快捷设置）与模拟点击（Shift 功能）。
 * 避免在原始 dex 中注入手写字节码。
 */
public final class AccessibilityBridge {

    private static final String GQAS = "com.example.networktoggler.GuardQuitAccessibilityService";

    private AccessibilityBridge() {
    }

    /** 无障碍服务是否已连接 */
    public static boolean isRunning() {
        return service() != null;
    }

    /** 一键大退（清后台） */
    public static void forceQuit() {
        try {
            Class<?> cls = Class.forName(GQAS);
            Method m = cls.getMethod("forceQuit");
            m.invoke(null);
        } catch (Throwable ignored) {
        }
    }

    /** 屏蔽/恢复键盘 */
    public static void toggleKeyboard(Context ctx) {
        try {
            Class<?> cls = Class.forName(GQAS);
            Method m = cls.getMethod("toggleKeyboard", Context.class);
            m.invoke(null, ctx);
        } catch (Throwable ignored) {
        }
    }

    /** 执行全局动作：1返回 2桌面 3最近任务 4通知栏 5快捷设置 */
    public static void globalAction(int action) {
        try {
            AccessibilityService svc = service();
            if (svc != null) {
                svc.performGlobalAction(action);
            }
        } catch (Throwable ignored) {
        }
    }

    /** Shift（模拟点击）：在屏幕中央执行一次点击 */
    public static void click() {
        try {
            AccessibilityService svc = service();
            if (svc == null) return;
            int w = svc.getResources().getDisplayMetrics().widthPixels;
            int h = svc.getResources().getDisplayMetrics().heightPixels;
            Path path = new Path();
            path.moveTo(w / 2f, h / 2f);
            GestureDescription.StrokeDescription stroke =
                    new GestureDescription.StrokeDescription(path, 0L, 100L);
            GestureDescription gesture =
                    new GestureDescription.Builder().addStroke(stroke).build();
            svc.dispatchGesture(gesture, null, null);
        } catch (Throwable ignored) {
        }
    }

    /** 四位置同时按压：一个手势多 stroke 同帧执行，统一按压时长。pts 为屏幕物理像素坐标。 */
    public static boolean tapAll4(float[][] pts, long durationMs) {
        try {
            AccessibilityService svc = service();
            if (svc == null) return false;
            if (durationMs < 1) durationMs = 1;
            GestureDescription.Builder builder = new GestureDescription.Builder();
            for (float[] pt : pts) {
                Path path = new Path();
                path.moveTo(pt[0], pt[1]);
                builder.addStroke(new GestureDescription.StrokeDescription(path, 0L, durationMs));
            }
            return svc.dispatchGesture(builder.build(), null, null);
        } catch (Throwable t) {
            return false;
        }
    }

    /** 在屏幕指定位置按压指定时长（无障碍 dispatchGesture）。坐标用屏幕百分比（0-100）。 */
    public static boolean tapAt(float xPct, float yPct, long durationMs) {
        try {
            AccessibilityService svc = service();
            if (svc == null) return false;
            if (durationMs < 1) durationMs = 1;
            int w = svc.getResources().getDisplayMetrics().widthPixels;
            int h = svc.getResources().getDisplayMetrics().heightPixels;
            float x = xPct / 100f * w;
            float y = yPct / 100f * h;
            Path path = new Path();
            path.moveTo(x, y);
            GestureDescription.StrokeDescription stroke =
                    new GestureDescription.StrokeDescription(path, 0L, durationMs);
            GestureDescription gesture =
                    new GestureDescription.Builder().addStroke(stroke).build();
            return svc.dispatchGesture(gesture, null, null);
        } catch (Throwable t) {
            return false;
        }
    }

    /** 同时在屏幕 4 个位置按压（同一手势多 stroke 并行，各点按压时长独立）。 */
    public static boolean taps4(float[][] pts) {
        try {
            AccessibilityService svc = service();
            if (svc == null) return false;
            int w = svc.getResources().getDisplayMetrics().widthPixels;
            int h = svc.getResources().getDisplayMetrics().heightPixels;
            GestureDescription.Builder gb = new GestureDescription.Builder();
            for (float[] pt : pts) {
                Path path = new Path();
                path.moveTo(pt[0] / 100f * w, pt[1] / 100f * h);
                long dur = (long) pt[2];
                if (dur < 1) dur = 1;
                gb.addStroke(new GestureDescription.StrokeDescription(path, 0L, dur));
            }
            return svc.dispatchGesture(gb.build(), null, null);
        } catch (Throwable t) {
            return false;
        }
    }

    private static AccessibilityService service() {
        try {
            Class<?> cls = Class.forName(GQAS);
            Field f = cls.getDeclaredField("instance");
            f.setAccessible(true);
            Object o = f.get(null);
            return (o instanceof AccessibilityService) ? (AccessibilityService) o : null;
        } catch (Throwable t) {
            return null;
        }
    }
}
