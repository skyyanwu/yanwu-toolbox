/*
 * 作者：sky言午
 */

package com.example.networktoggler;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.Toast;

/**
 * 手势自定义配置：手势 -> 功能 映射的读写与执行。
 * <p>v1.8.1：仅保留 单击/双击/长按 三种手势；Shift 作为“模拟点击”功能选项。
 */
public final class GestureConfig {

    public static final String PREFS = "weaknet_prefs";

    // 手势 ID
    public static final int G_TAP = 1;
    public static final int G_DOUBLE_TAP = 2;
    public static final int G_LONG_PRESS = 3;

    // 功能 ID
    public static final int A_NONE = 0;
    public static final int A_TOGGLE_VPN = 1;
    public static final int A_FORCE_QUIT = 2;
    public static final int A_TOGGLE_KEYBOARD = 3;
    public static final int A_OPEN_MAIN = 4;
    public static final int A_BACK = 5;
    public static final int A_HOME = 6;
    public static final int A_RECENTS = 7;
    public static final int A_NOTIFICATIONS = 8;
    public static final int A_QUICK_SETTINGS = 9;
    public static final int A_SHIFT_CLICK = 10; // Shift：虚拟键盘按键（Skytasker 式，需 Shizuku）
    public static final int A_ENTER = 11;       // Enter：虚拟键盘按键（需 Shizuku）
    public static final int A_CTRL_C = 12;      // Ctrl+C：虚拟键盘按键（需 Shizuku）
    public static final int A_CTRL_V = 13;      // Ctrl+V：虚拟键盘按键（需 Shizuku）
    public static final int A_CTRL_A = 15;      // Ctrl+A：虚拟键盘按键（需 Shizuku）
    public static final int A_TAPS_4 = 16;      // 四位置连按：无障碍按压屏幕 4 个点（按压时长可配）
    public static final int A_CTRL_Z = 17;      // Ctrl+Z：虚拟键盘按键（需 Shizuku）
    public static final int A_CTRL_S = 18;      // Ctrl+S：虚拟键盘按键（需 Shizuku）
    public static final int A_Q = 19;           // Q：虚拟键盘按键（需 Shizuku）
    public static final int A_Z_TOGGLE = 20;    // Z 按住开关：首次触发按住，再次触发释放（需 Shizuku）
    public static final int A_DIGIT_1 = 21;     // 数字键1：虚拟键盘（需 Shizuku）
    public static final int A_DIGIT_2 = 22;     // 数字键2
    public static final int A_DIGIT_3 = 23;     // 数字键3
    public static final int A_DIGIT_4 = 24;     // 数字键4
    public static final int A_DIGIT_5 = 25;     // 数字键5
    public static final int A_DIGIT_6 = 26;     // 数字键6
    public static final int A_DIGIT_7 = 27;     // 数字键7
    public static final int A_DIGIT_8 = 28;     // 数字键8
    public static final int A_RIGHT_CLICK = 29; // 鼠标右键：虚拟鼠标设备（需 Shizuku）
    public static final int A_X = 30;           // X：虚拟键盘按键（需 Shizuku）
    public static final int A_KEY_INJECT = 31;  // 自定义按键注入：任意修饰键 + 任意键（需 Shizuku）
    public static final int A_KILL_APP = 14;    // 中断应用：Shizuku 执行 am force-stop

    private static final String[] GESTURE_KEYS = {
            "gesture_tap", "gesture_double_tap", "gesture_long_press"
    };

    private static final String[] GESTURE_NAMES = {
            "单击", "双击", "长按"
    };

    private static final int[] DEFAULT_ACTIONS = {
            A_TOGGLE_VPN, A_FORCE_QUIT, A_TOGGLE_KEYBOARD
    };

    private static final int[] ACTION_IDS = {
            A_NONE, A_TOGGLE_VPN, A_FORCE_QUIT, A_TOGGLE_KEYBOARD,
            A_OPEN_MAIN, A_BACK, A_HOME, A_RECENTS, A_NOTIFICATIONS, A_QUICK_SETTINGS,
            A_KEY_INJECT, A_TAPS_4, A_KILL_APP
    };

    private static final String[] ACTION_NAMES = {
            "无操作", "开关VPN", "一键大退（清后台）", "屏蔽/恢复键盘",
            "打开主界面", "返回键", "回到桌面", "最近任务", "下拉通知栏", "快捷设置",
            "自定义按键注入", "四位置连按（无障碍）", "中断应用（Shizuku）"
    };

    private GestureConfig() {
    }

    public static int gestureCount() {
        return GESTURE_KEYS.length;
    }

    public static String gestureName(int gesture) {
        int idx = gesture - 1;
        if (idx < 0 || idx >= GESTURE_NAMES.length) return "?";
        return GESTURE_NAMES[idx];
    }

    public static int[] actionIds() {
        return ACTION_IDS;
    }

    public static String[] actionNames() {
        return ACTION_NAMES;
    }

    /** 已从选择列表移除的旧键盘动作：仅用于把历史配置显示成可读名字，不参与新选择 */
    private static final int[] LEGACY_IDS = {
            A_SHIFT_CLICK, A_ENTER, A_CTRL_C, A_CTRL_V, A_CTRL_A, A_CTRL_Z, A_CTRL_S,
            A_Q, A_Z_TOGGLE,
            A_DIGIT_1, A_DIGIT_2, A_DIGIT_3, A_DIGIT_4, A_DIGIT_5, A_DIGIT_6, A_DIGIT_7, A_DIGIT_8,
            A_RIGHT_CLICK, A_X
    };

    private static final String[] LEGACY_NAMES = {
            "Shift（旧·虚拟键盘）", "Enter（旧·虚拟键盘）", "Ctrl+C（旧·虚拟键盘）", "Ctrl+V（旧·虚拟键盘）",
            "Ctrl+A（旧·虚拟键盘）", "Ctrl+Z（旧·虚拟键盘）", "Ctrl+S（旧·虚拟键盘）",
            "Q（旧·虚拟键盘）", "Z 按住（旧·开关）",
            "数字键1（旧）", "数字键2（旧）", "数字键3（旧）", "数字键4（旧）",
            "数字键5（旧）", "数字键6（旧）", "数字键7（旧）", "数字键8（旧）",
            "鼠标右键（旧）", "X（旧·虚拟键盘）"
    };

    public static String actionName(int action) {
        for (int i = 0; i < ACTION_IDS.length; i++) {
            if (ACTION_IDS[i] == action) return ACTION_NAMES[i];
        }
        for (int i = 0; i < LEGACY_IDS.length; i++) {
            if (LEGACY_IDS[i] == action) return LEGACY_NAMES[i];
        }
        return "无操作";
    }

    /** 带上下文的功能名：自定义按键注入会附带当前配好的组合键 */
    public static String actionName(Context ctx, int action) {
        if (action == A_KEY_INJECT) {
            return "自定义按键注入（" + getKeyInjectLabel(ctx) + "）";
        }
        return actionName(action);
    }

    /** 供设置页功能列表使用的名称数组（动态显示当前按键组合） */
    public static String[] actionNames(Context ctx) {
        String[] names = new String[ACTION_IDS.length];
        for (int i = 0; i < ACTION_IDS.length; i++) {
            names[i] = actionName(ctx, ACTION_IDS[i]);
        }
        return names;
    }

    public static int getAction(Context ctx, int gesture) {
        int idx = gesture - 1;
        if (idx < 0 || idx >= GESTURE_KEYS.length) return A_NONE;
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, 0);
        return sp.getInt(GESTURE_KEYS[idx], DEFAULT_ACTIONS[idx]);
    }

    public static void setAction(Context ctx, int gesture, int action) {
        int idx = gesture - 1;
        if (idx < 0 || idx >= GESTURE_KEYS.length) return;
        SharedPreferences.Editor ed = ctx.getSharedPreferences(PREFS, 0).edit();
        ed.putInt(GESTURE_KEYS[idx], action);
        ed.commit();
        // 选择「自定义按键注入」的这一刻，把当前组合冻结到该手势
        if (action == A_KEY_INJECT) {
            snapshotKeyInject(ctx, gesture);
        }
    }

    public static void resetDefaults(Context ctx) {
        SharedPreferences.Editor ed = ctx.getSharedPreferences(PREFS, 0).edit();
        for (int i = 0; i < GESTURE_KEYS.length; i++) {
            ed.putInt(GESTURE_KEYS[i], DEFAULT_ACTIONS[i]);
        }
        ed.apply();
    }

    /** 带手势上下文执行：按键注入用该手势自己绑定的组合键 */
    public static void execute(Context ctx, int gesture, int action) {
        if (action == A_KEY_INJECT) {
            executeKeyInject(ctx, gesture);
            return;
        }
        // 执行别的动作前，先把「按住切换」按下的键松掉，避免一直卡住
        releaseLatchedKeys(ctx);
        execute(ctx, action);
    }

    /** 释放所有「按住切换」按下的按键（切换其它功能 / 关闭悬浮窗时调用） */
    public static void releaseLatchedKeys(Context ctx) {
        boolean any = false;
        for (String k : TOGGLE_STATE.keySet()) {
            if (TOGGLE_STATE.get(k)) any = true;
        }
        if (!any) return;
        ShiftBridge.sendCombo(ctx, "U");
        for (String k : TOGGLE_STATE.keySet()) {
            TOGGLE_STATE.put(k, false);
        }
    }

    /** 执行指定功能 */
    public static void execute(Context ctx, int action) {
        if (ctx == null || action == A_NONE) return;
        switch (action) {
            case A_TOGGLE_VPN:
                if (ctx instanceof FloatingButtonService) {
                    ((FloatingButtonService) ctx).onFloatingButtonClick();
                }
                break;
            case A_FORCE_QUIT:
                if (AccessibilityBridge.isRunning()) {
                    AccessibilityBridge.forceQuit();
                    Toast.makeText(ctx, "正在大退…", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(ctx, "请先开启无障碍服务（大退功能）", Toast.LENGTH_LONG).show();
                }
                break;
            case A_TOGGLE_KEYBOARD:
                AccessibilityBridge.toggleKeyboard(ctx);
                break;
            case A_OPEN_MAIN:
                try {
                    Intent i = new Intent(ctx, MainActivity.class);
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    ctx.startActivity(i);
                } catch (Exception ignored) {
                }
                break;
            case A_BACK:
                AccessibilityBridge.globalAction(1);
                break;
            case A_HOME:
                AccessibilityBridge.globalAction(2);
                break;
            case A_RECENTS:
                AccessibilityBridge.globalAction(3);
                break;
            case A_NOTIFICATIONS:
                AccessibilityBridge.globalAction(4);
                break;
            case A_QUICK_SETTINGS:
                AccessibilityBridge.globalAction(5);
                break;
            case A_SHIFT_CLICK:
                executeShift(ctx);
                break;
            case A_ENTER:
                executeEnter(ctx);
                break;
            case A_CTRL_C:
                executeCtrlC(ctx);
                break;
            case A_CTRL_V:
                executeCtrlV(ctx);
                break;
            case A_CTRL_A:
                executeCtrlA(ctx);
                break;
            case A_CTRL_Z:
                executeCtrlZ(ctx);
                break;
            case A_CTRL_S:
                executeCtrlS(ctx);
                break;
            case A_Q:
                executeQ(ctx);
                break;
            case A_Z_TOGGLE:
                executeZToggle(ctx);
                break;
            case A_DIGIT_1:
                executeDigit(ctx, '1', "数字键1");
                break;
            case A_DIGIT_2:
                executeDigit(ctx, '2', "数字键2");
                break;
            case A_DIGIT_3:
                executeDigit(ctx, '3', "数字键3");
                break;
            case A_DIGIT_4:
                executeDigit(ctx, '4', "数字键4");
                break;
            case A_DIGIT_5:
                executeDigit(ctx, '5', "数字键5");
                break;
            case A_DIGIT_6:
                executeDigit(ctx, '6', "数字键6");
                break;
            case A_DIGIT_7:
                executeDigit(ctx, '7', "数字键7");
                break;
            case A_DIGIT_8:
                executeDigit(ctx, '8', "数字键8");
                break;
            case A_RIGHT_CLICK:
                executeRightClick(ctx);
                break;
            case A_X:
                executeX(ctx);
                break;
            case A_TAPS_4:
                executeTaps4(ctx);
                break;
            case A_KEY_INJECT:
                executeKeyInject(ctx);
                break;
            case A_KILL_APP:
                executeKillApp(ctx);
                break;
            default:
                break;
        }
    }

    /** Shift：通过 Shizuku + 虚拟键盘向系统注入 Shift 键（《光·遇》调出任务面板） */
    private static void executeShift(Context ctx) {
        if (android.os.Build.VERSION.SDK_INT < 30) {
            Toast.makeText(ctx, "Shift 虚拟键盘需要 Android 12 及以上", Toast.LENGTH_LONG).show();
            return;
        }
        if (!ShiftBridge.isArm64()) {
            Toast.makeText(ctx, "Shift 虚拟键盘仅支持 arm64 设备", Toast.LENGTH_LONG).show();
            return;
        }
        if (!ShiftBridge.isShizukuAlive()) {
            Toast.makeText(ctx, "请先安装并启动 Shizuku 服务（详见手势自定义页）", Toast.LENGTH_LONG).show();
            return;
        }
        if (!ShiftBridge.hasShizukuPermission()) {
            Toast.makeText(ctx, "请先在“手势自定义”页授权 Shizuku 后使用", Toast.LENGTH_LONG).show();
            return;
        }
        if (ShiftBridge.sendShift(ctx)) {
            Toast.makeText(ctx, "已发送 Shift", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(ctx, "Shift 已触发（虚拟键盘启动中…）", Toast.LENGTH_SHORT).show();
        }
    }

    /** Enter：通过 Shizuku + 虚拟键盘向系统注入 Enter 键 */
    private static void executeEnter(Context ctx) {
        if (android.os.Build.VERSION.SDK_INT < 30) {
            Toast.makeText(ctx, "Enter 虚拟键盘需要 Android 12 及以上", Toast.LENGTH_LONG).show();
            return;
        }
        if (!ShiftBridge.isArm64()) {
            Toast.makeText(ctx, "Enter 虚拟键盘仅支持 arm64 设备", Toast.LENGTH_LONG).show();
            return;
        }
        if (!ShiftBridge.isShizukuAlive()) {
            Toast.makeText(ctx, "请先安装并启动 Shizuku 服务（详见手势自定义页）", Toast.LENGTH_LONG).show();
            return;
        }
        if (!ShiftBridge.hasShizukuPermission()) {
            Toast.makeText(ctx, "请先在“手势自定义”页授权 Shizuku 后使用", Toast.LENGTH_LONG).show();
            return;
        }
        if (ShiftBridge.sendEnter(ctx)) {
            Toast.makeText(ctx, "已发送 Enter", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(ctx, "Enter 已触发（虚拟键盘启动中…）", Toast.LENGTH_SHORT).show();
        }
    }

    /** Ctrl+C：通过 Shizuku + 虚拟键盘注入 Ctrl+C 组合键 */
    private static void executeCtrlC(Context ctx) {
        if (!checkVkbdReady(ctx, "Ctrl+C")) return;
        if (ShiftBridge.sendCtrlC(ctx)) {
            Toast.makeText(ctx, "已发送 Ctrl+C", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(ctx, "Ctrl+C 已触发（虚拟键盘启动中…）", Toast.LENGTH_SHORT).show();
        }
    }

    /** Ctrl+V：通过 Shizuku + 虚拟键盘注入 Ctrl+V 组合键 */
    private static void executeCtrlA(Context ctx) {
        if (!checkVkbdReady(ctx, "Ctrl+A（虚拟键盘）")) return;
        if (ShiftBridge.sendCtrlA(ctx)) {
            Toast.makeText(ctx, "已发送 Ctrl+A", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(ctx, "Ctrl+A 发送失败", Toast.LENGTH_SHORT).show();
        }
    }

    private static void executeCtrlZ(Context ctx) {
        if (!checkVkbdReady(ctx, "Ctrl+Z（虚拟键盘）")) return;
        if (ShiftBridge.sendCtrlZ(ctx)) {
            Toast.makeText(ctx, "已发送 Ctrl+Z", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(ctx, "Ctrl+Z 发送失败", Toast.LENGTH_SHORT).show();
        }
    }

    private static void executeCtrlS(Context ctx) {
        if (!checkVkbdReady(ctx, "Ctrl+S（虚拟键盘）")) return;
        if (ShiftBridge.sendCtrlS(ctx)) {
            Toast.makeText(ctx, "已发送 Ctrl+S", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(ctx, "Ctrl+S 发送失败", Toast.LENGTH_SHORT).show();
        }
    }

    private static void executeQ(Context ctx) {
        if (!checkVkbdReady(ctx, "Q（虚拟键盘）")) return;
        if (ShiftBridge.sendQ(ctx)) {
            Toast.makeText(ctx, "已发送 Q", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(ctx, "Q 发送失败", Toast.LENGTH_SHORT).show();
        }
    }

    private static void executeRightClick(Context ctx) {
        if (!checkVkbdReady(ctx, "鼠标右键（虚拟鼠标）")) return;
        if (ShiftBridge.sendRightClick(ctx)) {
            Toast.makeText(ctx, "已发送鼠标右键", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(ctx, "鼠标右键发送失败", Toast.LENGTH_SHORT).show();
        }
    }

    private static void executeX(Context ctx) {
        if (!checkVkbdReady(ctx, "X（虚拟键盘）")) return;
        if (ShiftBridge.sendX(ctx)) {
            Toast.makeText(ctx, "已发送 X", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(ctx, "X 发送失败", Toast.LENGTH_SHORT).show();
        }
    }

    /** 数字键：发送单个数字按键 */
    private static void executeDigit(Context ctx, char key, String name) {
        if (!checkVkbdReady(ctx, name + "（虚拟键盘）")) return;
        if (ShiftBridge.sendKey(ctx, key)) {
            Toast.makeText(ctx, "已发送 " + name, Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(ctx, name + " 发送失败", Toast.LENGTH_SHORT).show();
        }
    }

    /** Z 按住开关状态（进程内） */
    private static boolean zHeld = false;

    private static void executeZToggle(Context ctx) {
        if (!checkVkbdReady(ctx, "Z 按住（开关）")) return;
        if (zHeld) {
            zHeld = false;
            ShiftBridge.sendZRelease(ctx);
            Toast.makeText(ctx, "已释放 Z", Toast.LENGTH_SHORT).show();
        } else {
            zHeld = true;
            ShiftBridge.sendZPress(ctx);
            Toast.makeText(ctx, "已按住 Z（再次触发释放）", Toast.LENGTH_SHORT).show();
        }
    }

    /** 四位置连按：同时按压配置的 4 个屏幕位置（坐标百分比，统一按压时长） */
    private static void executeTaps4(Context ctx) {
        if (!AccessibilityBridge.isRunning()) {
            Toast.makeText(ctx, "请先开启无障碍服务（系统设置→无障碍→言午的工具助手）", Toast.LENGTH_LONG).show();
            return;
        }
        float[][] pts = getTap4Points(ctx);
        if (pts == null) {
            Toast.makeText(ctx, "请先在手势自定义页用触摸选择按压位置", Toast.LENGTH_LONG).show();
            return;
        }
        long dur = getTap4Duration(ctx);
        boolean ok = AccessibilityBridge.tapAll4(pts, dur);
        Toast.makeText(ctx, ok ? "已同时按压 4 个位置" : "四位置同时按压失败，请检查无障碍服务", Toast.LENGTH_SHORT).show();
    }

    private static final String KEY_TAP4 = "tap4_config";
    private static final String KEY_TAP4_DURATION = "tap4_duration_ms";

    /** 读取四位置配置：4 组 {x像素, y像素}（屏幕物理坐标）；未配置返回 null */
    public static float[][] getTap4Points(Context ctx) {
        String raw = ctx.getSharedPreferences(PREFS, 0).getString(KEY_TAP4, "");
        if (raw.length() == 0) return null;
        try {
            String[] parts = raw.split(",");
            if (parts.length < 8) return null;
            float[][] pts = new float[4][2];
            for (int i = 0; i < 4; i++) {
                pts[i][0] = Float.parseFloat(parts[i * 2]);
                pts[i][1] = Float.parseFloat(parts[i * 2 + 1]);
            }
            return pts;
        } catch (Throwable t) {
            return null;
        }
    }

    /** 保存四位置坐标（屏幕物理像素） */
    public static void setTap4Points(Context ctx, float[][] pts) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 4; i++) {
            if (i > 0) sb.append(',');
            sb.append((int) pts[i][0]).append(',').append((int) pts[i][1]);
        }
        SharedPreferences.Editor ed = ctx.getSharedPreferences(PREFS, 0).edit();
        ed.putString(KEY_TAP4, sb.toString());
        ed.apply();
    }

    /** 读取统一按压时长（ms），默认 100 */
    public static long getTap4Duration(Context ctx) {
        return ctx.getSharedPreferences(PREFS, 0).getLong(KEY_TAP4_DURATION, 100L);
    }

    /** 保存统一按压时长（ms） */
    public static void setTap4Duration(Context ctx, long ms) {
        SharedPreferences.Editor ed = ctx.getSharedPreferences(PREFS, 0).edit();
        ed.putLong(KEY_TAP4_DURATION, ms);
        ed.apply();
    }

    private static void executeCtrlV(Context ctx) {
        if (!checkVkbdReady(ctx, "Ctrl+V")) return;
        if (ShiftBridge.sendCtrlV(ctx)) {
            Toast.makeText(ctx, "已发送 Ctrl+V", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(ctx, "Ctrl+V 已触发（虚拟键盘启动中…）", Toast.LENGTH_SHORT).show();
        }
    }

    /** 虚拟键盘前置检查：Android 12+ / arm64 / Shizuku 运行 / Shizuku 授权 */
    private static boolean checkVkbdReady(Context ctx, String name) {
        if (android.os.Build.VERSION.SDK_INT < 30) {
            Toast.makeText(ctx, name + " 虚拟键盘需要 Android 12 及以上", Toast.LENGTH_LONG).show();
            return false;
        }
        if (!ShiftBridge.isArm64()) {
            Toast.makeText(ctx, name + " 虚拟键盘仅支持 arm64 设备", Toast.LENGTH_LONG).show();
            return false;
        }
        if (!ShiftBridge.isShizukuAlive()) {
            Toast.makeText(ctx, "请先安装并启动 Shizuku 服务（详见手势自定义页）", Toast.LENGTH_LONG).show();
            return false;
        }
        if (!ShiftBridge.hasShizukuPermission()) {
            Toast.makeText(ctx, "请先在“手势自定义”页授权 Shizuku 后使用", Toast.LENGTH_LONG).show();
            return false;
        }
        return true;
    }

    /** 中断应用：通过 Shizuku 执行 am force-stop 终止目标应用进程 */
    private static void executeKillApp(Context ctx) {
        if (android.os.Build.VERSION.SDK_INT < 30) {
            Toast.makeText(ctx, "中断应用需要 Android 12 及以上", Toast.LENGTH_LONG).show();
            return;
        }
        if (!ShiftBridge.isShizukuAlive()) {
            Toast.makeText(ctx, "请先安装并启动 Shizuku 服务（详见手势自定义页）", Toast.LENGTH_LONG).show();
            return;
        }
        if (!ShiftBridge.hasShizukuPermission()) {
            Toast.makeText(ctx, "请先在“手势自定义”页授权 Shizuku 后使用", Toast.LENGTH_LONG).show();
            return;
        }
        java.util.Set<String> targets = getKillTargets(ctx);
        if (targets == null || targets.isEmpty()) {
            Toast.makeText(ctx, "请先在“手势自定义”页选择要中断的应用", Toast.LENGTH_LONG).show();
            return;
        }
        final Context c = ctx;
        final java.util.List<String> pkgs = new java.util.ArrayList<String>(targets);
        new Thread(new Runnable() {
            @Override
            public void run() {
                StringBuilder sb = new StringBuilder();
                for (String pkg : pkgs) {
                    String result = ShiftBridge.execCommand("am force-stop " + pkg);
                    if ("OK".equals(result) || result.startsWith("Warning")) {
                        sb.append("已中断: ").append(pkg).append('\n');
                    } else {
                        sb.append("失败 ").append(pkg).append(": ").append(result).append('\n');
                    }
                }
                final String msg = sb.toString().trim();
                new android.os.Handler(android.os.Looper.getMainLooper()).post(new Runnable() {
                    @Override
                    public void run() {
                        Toast.makeText(c, msg.length() == 0 ? "未中断任何应用" : msg, Toast.LENGTH_LONG).show();
                    }
                });
            }
        }).start();
    }

    private static final String KEY_KILL_TARGETS = "kill_target_pkgs";

    /** 读取已选择的中断目标包名集合（可多选） */
    public static java.util.Set<String> getKillTargets(Context ctx) {
        return ctx.getSharedPreferences(PREFS, 0).getStringSet(KEY_KILL_TARGETS,
                new java.util.HashSet<String>());
    }

    /** 保存中断目标包名集合 */
    public static void setKillTargets(Context ctx, java.util.Set<String> pkgs) {
        SharedPreferences.Editor ed = ctx.getSharedPreferences(PREFS, 0).edit();
        ed.putStringSet(KEY_KILL_TARGETS, pkgs == null ? new java.util.HashSet<String>() : pkgs);
        ed.apply();
    }

    // ------------------------------------------------------------ 倒计时执行

    private static final String KEY_DELAY_ENABLED = "delay_enabled";
    private static final String KEY_DELAY_TARGET = "delay_target";
    private static final String KEY_DELAY_SECONDS = "delay_seconds";
    private static final String KEY_DELAY_EXECUTE_NOW = "delay_execute_now";

    /** 倒计时执行是否开启：开启后任意手势触发倒计时，结束后自动执行目标功能 */
    public static boolean isDelayEnabled(Context ctx) {
        return ctx.getSharedPreferences(PREFS, 0).getBoolean(KEY_DELAY_ENABLED, false);
    }

    public static void setDelayEnabled(Context ctx, boolean v) {
        ctx.getSharedPreferences(PREFS, 0).edit().putBoolean(KEY_DELAY_ENABLED, v).apply();
    }

    /** 倒计时结束后要执行的功能（默认：开关VPN） */
    public static int getDelayTarget(Context ctx) {
        return ctx.getSharedPreferences(PREFS, 0).getInt(KEY_DELAY_TARGET, A_TOGGLE_VPN);
    }

    public static void setDelayTarget(Context ctx, int action) {
        ctx.getSharedPreferences(PREFS, 0).edit().putInt(KEY_DELAY_TARGET, action).apply();
    }

    /** 倒计时秒数（默认 10 秒，下限 1） */
    public static int getDelaySeconds(Context ctx) {
        return Math.max(1, ctx.getSharedPreferences(PREFS, 0).getInt(KEY_DELAY_SECONDS, 10));
    }

    public static void setDelaySeconds(Context ctx, int sec) {
        ctx.getSharedPreferences(PREFS, 0).edit().putInt(KEY_DELAY_SECONDS, Math.max(1, sec)).apply();
    }

    /** 触发时是否立即执行一次：开启 = 手势触发先执行一次，倒计时结束再执行一次 */
    public static boolean isDelayExecuteNow(Context ctx) {
        return ctx.getSharedPreferences(PREFS, 0).getBoolean(KEY_DELAY_EXECUTE_NOW, false);
    }

    public static void setDelayExecuteNow(Context ctx, boolean v) {
        ctx.getSharedPreferences(PREFS, 0).edit().putBoolean(KEY_DELAY_EXECUTE_NOW, v).apply();
    }

    // ------------------------------------------------------------ 自定义按键注入
    //
    // 旧版把 Shift / Enter / Ctrl+A / Ctrl+C / Q / 数字键等写成十多个独立动作项，
    // 列表又长又难扫。现在统一收敛成「自定义按键注入」：
    // 用户自己挑修饰键（Ctrl/Shift/Alt/Win）+ 一个主键（含鼠标键），
    // 触发时由 vkbd 注入该组合，想换键随时在设置页改。

    private static final String KEY_IN_MODS = "keyinject_mods";
    private static final String KEY_IN_NAME = "keyinject_keyname";
    private static final String KEY_IN_USAGE = "keyinject_usage";
    private static final String KEY_IN_MOUSE = "keyinject_ismouse";
    private static final String KEY_IN_BTN = "keyinject_mousebtn";
    private static final String KEY_IN_HOLD = "keyinject_hold";
    private static final String KEY_IN_MODE = "keyinject_mode";
    private static final String KEY_IN_REPEAT = "keyinject_repeat";

    /** 注入方式：单次 / 连点 / 长按 / 按住切换（再触发一次松开） */
    public static final int KMODE_SINGLE = 0;
    public static final int KMODE_REPEAT = 1;
    public static final int KMODE_HOLD = 2;
    public static final int KMODE_TOGGLE = 3;

    public static final String[] KMODE_NAMES = {"单次", "连点", "长按", "按住切换"};

    /** 注入方式文字说明，设置页用 */
    public static String kmodeDesc(int mode, int repeat) {
        if (mode == KMODE_REPEAT) return "连点 " + repeat + " 次";
        if (mode == KMODE_HOLD) return "按住设定时长后松开";
        if (mode == KMODE_TOGGLE) return "按一下按住，再按一下松开";
        return "按一下立即松开";
    }

    public static int getKeyInjectMode(Context ctx) {
        int v = ctx.getSharedPreferences(PREFS, 0).getInt(KEY_IN_MODE, KMODE_SINGLE);
        if (v < 0 || v > 3) v = KMODE_SINGLE;
        return v;
    }

    public static void setKeyInjectMode(Context ctx, int mode) {
        if (mode < 0 || mode > 3) mode = KMODE_SINGLE;
        ctx.getSharedPreferences(PREFS, 0).edit().putInt(KEY_IN_MODE, mode).commit();
    }

    public static int getKeyInjectRepeat(Context ctx) {
        int v = ctx.getSharedPreferences(PREFS, 0).getInt(KEY_IN_REPEAT, 3);
        return v < 2 ? 2 : (v > 20 ? 20 : v);
    }

    public static void setKeyInjectRepeat(Context ctx, int times) {
        if (times < 2) times = 2;
        if (times > 20) times = 20;
        ctx.getSharedPreferences(PREFS, 0).edit().putInt(KEY_IN_REPEAT, times).commit();
    }

    /** 修饰键位掩码（1=Ctrl 2=Shift 4=Alt 8=Win），默认 Ctrl */
    public static int getKeyInjectMods(Context ctx) {
        return ctx.getSharedPreferences(PREFS, 0).getInt(KEY_IN_MODS, KeyTable.MOD_CTRL);
    }

    public static void setKeyInjectMods(Context ctx, int mods) {
        ctx.getSharedPreferences(PREFS, 0).edit().putInt(KEY_IN_MODS, mods).apply();
    }

    /** 主键显示名，默认 A（配合默认 Ctrl 即 Ctrl+A） */
    public static String getKeyInjectName(Context ctx) {
        return ctx.getSharedPreferences(PREFS, 0).getString(KEY_IN_NAME, "A");
    }

    /** 主键 HID usage */
    public static int getKeyInjectUsage(Context ctx) {
        return ctx.getSharedPreferences(PREFS, 0).getInt(KEY_IN_USAGE, 0x04);
    }

    /** 主键是否为鼠标按键 */
    public static boolean isKeyInjectMouse(Context ctx) {
        return ctx.getSharedPreferences(PREFS, 0).getBoolean(KEY_IN_MOUSE, false);
    }

    public static int getKeyInjectMouseBtn(Context ctx) {
        return ctx.getSharedPreferences(PREFS, 0).getInt(KEY_IN_BTN, 2);
    }

    /** 按住时长（ms），默认 120，限制 30~5000 */
    public static int getKeyInjectHold(Context ctx) {
        int v = ctx.getSharedPreferences(PREFS, 0).getInt(KEY_IN_HOLD, 120);
        if (v < 30) v = 30;
        if (v > 5000) v = 5000;
        return v;
    }

    public static void setKeyInjectHold(Context ctx, int ms) {
        if (ms < 30) ms = 30;
        if (ms > 5000) ms = 5000;
        ctx.getSharedPreferences(PREFS, 0).edit().putInt(KEY_IN_HOLD, ms).commit();
    }

    /** 保存选中的主键 */
    public static void setKeyInjectKey(Context ctx, KeyTable.Key key) {
        if (key == null) return;
        SharedPreferences.Editor ed = ctx.getSharedPreferences(PREFS, 0).edit();
        ed.putString(KEY_IN_NAME, key.name);
        if (key.isMouse()) {
            ed.putBoolean(KEY_IN_MOUSE, true);
            ed.putInt(KEY_IN_BTN, key.mouseBtn);
        } else {
            ed.putBoolean(KEY_IN_MOUSE, false);
            ed.putInt(KEY_IN_USAGE, key.usage);
        }
        ed.apply();
    }

    /** 组合键文字，例如 Ctrl+Shift+A、鼠标右键、单独 Shift（带注入方式后缀） */
    public static String getKeyInjectLabel(Context ctx) {
        String base;
        if (isKeyInjectMouse(ctx)) {
            base = getKeyInjectName(ctx);
        } else {
            int usage = getKeyInjectUsage(ctx);
            base = buildKeyLabel(getKeyInjectMods(ctx), usage, usage > 0 ? getKeyInjectName(ctx) : "");
        }
        return base + kmodeSuffix(getKeyInjectMode(ctx), getKeyInjectRepeat(ctx));
    }

    private static String kmodeSuffix(int mode, int repeat) {
        if (mode == KMODE_REPEAT) return " · 连点" + repeat;
        if (mode == KMODE_HOLD) return " · 长按";
        if (mode == KMODE_TOGGLE) return " · 按住切换";
        return "";
    }

    private static String buildKeyLabel(int mods, int usage, String name) {
        StringBuilder sb = new StringBuilder();
        if ((mods & KeyTable.MOD_CTRL) != 0) sb.append("Ctrl");
        if ((mods & KeyTable.MOD_SHIFT) != 0) {
            if (sb.length() > 0) sb.append('+');
            sb.append("Shift");
        }
        if ((mods & KeyTable.MOD_ALT) != 0) {
            if (sb.length() > 0) sb.append('+');
            sb.append("Alt");
        }
        if ((mods & KeyTable.MOD_GUI) != 0) {
            if (sb.length() > 0) sb.append('+');
            sb.append("Win");
        }
        if (usage > 0 && name != null && name.length() > 0) {
            if (sb.length() > 0) sb.append('+');
            sb.append(name);
        }
        return sb.length() == 0 ? "未配置" : sb.toString();
    }

    // ------------------------------------------ 手势级按键快照
    //
    // 语义：在「功能映射」里把某个手势选成「自定义按键注入」的那一刻，
    // 把当时配好的组合键冻结到该手势自己的配置里。
    // 之后在按键区块改键，已绑定的手势继续用旧键；
    // 想让新手势生效，必须回到功能映射里重新选一次该功能。
    // 这样"已经选好的功能"不会被悄悄改掉。

    private static String snapKey(int gesture, String field) {
        return "ki_s" + gesture + "_" + field;
    }

    private static boolean hasGestureSnapshot(Context ctx, int gesture) {
        return ctx.getSharedPreferences(PREFS, 0).contains(snapKey(gesture, "mods"));
    }

    /** 把当前按键配置冻结到指定手势 */
    public static void snapshotKeyInject(Context ctx, int gesture) {
        SharedPreferences.Editor ed = ctx.getSharedPreferences(PREFS, 0).edit();
        ed.putInt(snapKey(gesture, "mods"), getKeyInjectMods(ctx));
        ed.putString(snapKey(gesture, "name"), getKeyInjectName(ctx));
        ed.putInt(snapKey(gesture, "usage"), getKeyInjectUsage(ctx));
        ed.putBoolean(snapKey(gesture, "mouse"), isKeyInjectMouse(ctx));
        ed.putInt(snapKey(gesture, "btn"), getKeyInjectMouseBtn(ctx));
        ed.putInt(snapKey(gesture, "hold"), getKeyInjectHold(ctx));
        ed.putInt(snapKey(gesture, "mode"), getKeyInjectMode(ctx));
        ed.putInt(snapKey(gesture, "repeat"), getKeyInjectRepeat(ctx));
        ed.commit();
    }

    /** 指定手势当前绑定的组合键文字（没绑定过则回落到当前配置） */
    public static String getGestureKeyInjectLabel(Context ctx, int gesture) {
        if (!hasGestureSnapshot(ctx, gesture)) return getKeyInjectLabel(ctx);
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, 0);
        String base;
        if (sp.getBoolean(snapKey(gesture, "mouse"), false)) {
            base = sp.getString(snapKey(gesture, "name"), "鼠标键");
        } else {
            int usage = sp.getInt(snapKey(gesture, "usage"), 0);
            String name = usage > 0 ? sp.getString(snapKey(gesture, "name"), "") : "";
            base = buildKeyLabel(sp.getInt(snapKey(gesture, "mods"), 0), usage, name);
        }
        int mode = sp.getInt(snapKey(gesture, "mode"), KMODE_SINGLE);
        int repeat = sp.getInt(snapKey(gesture, "repeat"), 3);
        return base + kmodeSuffix(mode, repeat);
    }

    /** 试注入：用当前配置，仅用于设置页预览 */
    private static void executeKeyInject(Context ctx) {
        sendKeyInject(ctx, getKeyInjectMods(ctx), getKeyInjectUsage(ctx),
                isKeyInjectMouse(ctx), getKeyInjectMouseBtn(ctx),
                getKeyInjectHold(ctx), getKeyInjectLabel(ctx),
                getKeyInjectMode(ctx), getKeyInjectRepeat(ctx), "preview");
    }

    /** 手势执行：用该手势绑定的快照，不受之后改键影响 */
    private static void executeKeyInject(Context ctx, int gesture) {
        if (!hasGestureSnapshot(ctx, gesture)) {
            // 老版本留下的配置：首次触发时补一份快照，之后就不再跟随全局配置
            snapshotKeyInject(ctx, gesture);
        }
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, 0);
        int hold = sp.getInt(snapKey(gesture, "hold"), 120);
        if (hold > 5000) hold = 5000;
        sendKeyInject(ctx,
                sp.getInt(snapKey(gesture, "mods"), 0),
                sp.getInt(snapKey(gesture, "usage"), 0),
                sp.getBoolean(snapKey(gesture, "mouse"), false),
                sp.getInt(snapKey(gesture, "btn"), 2),
                hold,
                getGestureKeyInjectLabel(ctx, gesture),
                sp.getInt(snapKey(gesture, "mode"), KMODE_SINGLE),
                sp.getInt(snapKey(gesture, "repeat"), 3),
                "g" + gesture);
    }

    /** 「按住切换」处于按下状态的手势（防止重复按下） */
    private static final java.util.HashMap<String, Boolean> TOGGLE_STATE =
            new java.util.HashMap<String, Boolean>();
    private static final android.os.Handler KEY_HANDLER =
            new android.os.Handler(android.os.Looper.getMainLooper());

    /**
     * 按注入方式发送：
     * 单次 = 按一下立即松开；连点 = 连续 N 次；长按 = 按住 hold 毫秒后松开；
     * 按住切换 = 第一次按下不松，再触发一次释放。
     */
    private static void sendKeyInject(final Context ctx, int mods, int usage, boolean mouse,
                                      int btn, int hold, String label,
                                      int mode, int repeat, final String stateKey) {
        if (!checkVkbdReady(ctx, "按键注入")) return;
        if (!mouse && usage <= 0 && mods == 0) {
            Toast.makeText(ctx, "请先在手势自定义页选择要注入的按键", Toast.LENGTH_LONG).show();
            return;
        }

        if (mode == KMODE_TOGGLE) {
            Boolean latched = TOGGLE_STATE.get(stateKey);
            if (latched != null && latched) {
                ShiftBridge.sendCombo(ctx, "U");
                TOGGLE_STATE.put(stateKey, false);
                Toast.makeText(ctx, "已松开 " + label, Toast.LENGTH_SHORT).show();
                return;
            }
            String press = mouse ? ("B," + btn) : ("D," + mods + "," + Math.max(0, usage));
            if (ShiftBridge.sendCombo(ctx, press)) {
                TOGGLE_STATE.put(stateKey, true);
                Toast.makeText(ctx, "已按住 " + label + "，再触发一次松开", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(ctx, label + " 已触发（虚拟键盘启动中…）", Toast.LENGTH_SHORT).show();
            }
            return;
        }

        if (mode == KMODE_HOLD) {
            final Context appCtx = ctx;
            String press = mouse ? ("B," + btn) : ("D," + mods + "," + Math.max(0, usage));
            if (!ShiftBridge.sendCombo(ctx, press)) {
                Toast.makeText(ctx, label + " 已触发（虚拟键盘启动中…）", Toast.LENGTH_SHORT).show();
                return;
            }
            KEY_HANDLER.postDelayed(new Runnable() {
                @Override
                public void run() {
                    ShiftBridge.sendCombo(appCtx, "U");
                }
            }, hold);
            Toast.makeText(ctx, "已长按 " + label + " " + hold + "ms", Toast.LENGTH_SHORT).show();
            return;
        }

        String line = mouse ? ("M," + btn + "," + hold)
                : ("K," + mods + "," + hold + "," + Math.max(0, usage));

        if (mode == KMODE_REPEAT) {
            int n = repeat < 2 ? 2 : (repeat > 20 ? 20 : repeat);
            String[] lines = new String[n];
            for (int i = 0; i < n; i++) lines[i] = line;
            if (ShiftBridge.sendLines(ctx, lines)) {
                Toast.makeText(ctx, "已连点 " + n + " 次 " + label, Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(ctx, label + " 已触发（虚拟键盘启动中…）", Toast.LENGTH_SHORT).show();
            }
            return;
        }

        if (ShiftBridge.sendCombo(ctx, line)) {
            Toast.makeText(ctx, "已注入 " + label, Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(ctx, label + " 已触发（虚拟键盘启动中…）", Toast.LENGTH_SHORT).show();
        }
    }
}
