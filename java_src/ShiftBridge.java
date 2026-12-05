/*
 * 作者：sky言午
 */

package com.example.networktoggler;

import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.IBinder;
import android.os.ParcelFileDescriptor;
import android.util.Log;

import java.io.InputStream;
import java.io.OutputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import moe.shizuku.server.IRemoteProcess;
import moe.shizuku.server.IShizukuService;
import rikka.shizuku.Shizuku;

/**
 * 虚拟键盘桥（基于开源项目 Skytasker 的 uhid 方案移植）。
 * <p>
 * 通过 Shizuku 以 shell 身份启动 libvkbd.so 守护进程，该进程用 /dev/uhid
 * 创建虚拟物理键盘与虚拟鼠标，游戏会认为处于键盘模式
 * （《光·遇》可借此在不影响蜡烛的情况下调出任务面板）。
 * <p>
 * v1.7.11 起 vkbd 改用逐行文本协议，支持任意修饰键 + 任意 HID usage 组合：
 * <pre>
 *   K,mods,hold_ms,usage[,usage...]   短按组合键后自动释放
 *   D,mods,usage[,usage...]           按下不释放
 *   U                                释放全部
 *   M,btn,hold_ms                    鼠标按键
 * </pre>
 * mods 位：1=左Ctrl 2=左Shift 4=左Alt 8=左GUI。
 */
public final class ShiftBridge {

    private static final String TAG = "ShiftBridge";
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor();

    /** 常驻 vkbd 进程会话 */
    private static volatile VkbdSession session;

    private ShiftBridge() {
    }

    // ------------------------------------------------------------ Shizuku 状态

    public static boolean isShizukuAlive() {
        try {
            return Shizuku.pingBinder();
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean hasShizukuPermission() {
        try {
            return Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean isShizukuPreV11() {
        try {
            return Shizuku.isPreV11();
        } catch (Throwable t) {
            return true;
        }
    }

    public static boolean isShizukuBlockedByUser() {
        try {
            return Shizuku.shouldShowRequestPermissionRationale();
        } catch (Throwable t) {
            return false;
        }
    }

    public static void requestShizukuPermission(int requestCode) {
        try {
            Shizuku.requestPermission(requestCode);
        } catch (Throwable t) {
            Log.w(TAG, "requestPermission 异常", t);
        }
    }

    /** 注册授权结果回调（设置页 UI 刷新用） */
    public static void addPermissionResultListener(Shizuku.OnRequestPermissionResultListener l) {
        try {
            Shizuku.addRequestPermissionResultListener(l);
        } catch (Throwable ignored) {
        }
    }

    public static void removePermissionResultListener(Shizuku.OnRequestPermissionResultListener l) {
        try {
            Shizuku.removeRequestPermissionResultListener(l);
        } catch (Throwable ignored) {
        }
    }

    // ------------------------------------------------------------ 环境检查

    /** 本功能是否可用：Android 12+ 且 arm64 设备且 Shizuku 已连已授权 */
    public static boolean isUsable(Context ctx) {
        if (Build.VERSION.SDK_INT < 30) return false;
        if (!isArm64()) return false;
        return isShizukuAlive() && hasShizukuPermission() && !isShizukuPreV11();
    }

    public static boolean isArm64() {
        for (String abi : Build.SUPPORTED_ABIS) {
            if ("arm64-v8a".equals(abi)) return true;
        }
        return false;
    }

    public static String vkbdPath(Context ctx) {
        return ctx.getApplicationInfo().nativeLibraryDir + "/libvkbd.so";
    }

    // ------------------------------------------------------------ 会话管理

    /** 后台线程确保常驻 vkbd 会话存在（不存在则启动） */
    private static void ensureSessionAsync(final Context ctx) {
        WORKER.execute(new Runnable() {
            @Override
            public void run() {
                VkbdSession s = session;
                if (s != null && s.isAlive()) return;
                try {
                    IBinder binder = Shizuku.getBinder();
                    if (binder == null) return;
                    IShizukuService svc = IShizukuService.Stub.asInterface(binder);
                    IRemoteProcess rp = svc.newProcess(new String[]{vkbdPath(ctx)}, null, null);
                    if (rp == null) return;
                    ParcelFileDescriptor pfd = rp.getOutputStream();
                    if (pfd == null) {
                        try {
                            rp.destroy();
                        } catch (Throwable ignored) {
                        }
                        return;
                    }
                    session = new VkbdSession(rp, new ParcelFileDescriptor.AutoCloseOutputStream(pfd));
                    Log.i(TAG, "vkbd 常驻进程已启动");
                } catch (Throwable t) {
                    Log.e(TAG, "启动 vkbd 异常", t);
                }
            }
        });
    }

    // ------------------------------------------------------------ 注入入口

    /**
     * 发送一条 vkbd 文本协议命令（见类注释）。
     * 会话不存在时会异步重建；重建完成前本次发送返回 false。
     */
    public static boolean sendCombo(final Context ctx, final String command) {
        VkbdSession s = session;
        if (s == null || !s.isAlive()) {
            ensureSessionAsync(ctx);
            return false;
        }
        try {
            s.stdin.write((command + "\n").getBytes("UTF-8"));
            s.stdin.flush();
            return true;
        } catch (Throwable t) {
            Log.w(TAG, "sendCombo 失败", t);
            session = null;
            return false;
        }
    }

    /** 一次写入多行命令（连点用，vkbd 会逐行串行执行） */
    public static boolean sendLines(final Context ctx, final String[] lines) {
        if (lines == null || lines.length == 0) return false;
        VkbdSession s = session;
        if (s == null || !s.isAlive()) {
            ensureSessionAsync(ctx);
            return false;
        }
        try {
            StringBuilder sb = new StringBuilder();
            for (String line : lines) {
                sb.append(line).append('\n');
            }
            s.stdin.write(sb.toString().getBytes("UTF-8"));
            s.stdin.flush();
            return true;
        } catch (Throwable t) {
            Log.w(TAG, "sendLines 失败", t);
            session = null;
            return false;
        }
    }

    /** Shift（只按左 Shift，按住 500ms） */
    public static boolean sendShift(Context ctx) {
        return sendCombo(ctx, "K,2,500,0");
    }

    /** Enter */
    public static boolean sendEnter(Context ctx) {
        return sendCombo(ctx, "K,0,120,40");
    }

    /** Ctrl+C */
    public static boolean sendCtrlC(Context ctx) {
        return sendCombo(ctx, "K,1,120,6");
    }

    /** Ctrl+V */
    public static boolean sendCtrlV(Context ctx) {
        return sendCombo(ctx, "K,1,120,25");
    }

    /** Ctrl+A */
    public static boolean sendCtrlA(Context ctx) {
        return sendCombo(ctx, "K,1,120,4");
    }

    /** Ctrl+Z */
    public static boolean sendCtrlZ(Context ctx) {
        return sendCombo(ctx, "K,1,120,29");
    }

    /** Ctrl+S */
    public static boolean sendCtrlS(Context ctx) {
        return sendCombo(ctx, "K,1,120,22");
    }

    /** Q */
    public static boolean sendQ(Context ctx) {
        return sendCombo(ctx, "K,0,120,20");
    }

    /** X */
    public static boolean sendX(Context ctx) {
        return sendCombo(ctx, "K,0,120,27");
    }

    /** Z 按住（保持）：发送按下报告，不释放 */
    public static boolean sendZPress(Context ctx) {
        return sendCombo(ctx, "D,0,29");
    }

    /** 释放全部按键 */
    public static boolean sendZRelease(Context ctx) {
        return sendCombo(ctx, "U");
    }

    /** 鼠标右键 */
    public static boolean sendRightClick(Context ctx) {
        return sendCombo(ctx, "M,2,120");
    }

    /** 数字键 1~8（保留旧动作兼容；新界面已改用自定义按键注入） */
    public static boolean sendKey(final Context ctx, final char keyType) {
        if (keyType >= '1' && keyType <= '8') {
            int usage = 0x1E + (keyType - '1');
            return sendCombo(ctx, "K,0,120," + usage);
        }
        return false;
    }

    /**
     * 通过 Shizuku 以 shell 身份执行一条命令并等待结束，返回合并后的输出。
     * 需在后台线程调用（内部有阻塞读）。
     */
    public static String execCommand(String cmd) {
        IRemoteProcess rp = null;
        try {
            IBinder binder = Shizuku.getBinder();
            if (binder == null) return "Shizuku 未运行";
            IShizukuService svc = IShizukuService.Stub.asInterface(binder);
            rp = svc.newProcess(new String[]{"/system/bin/sh", "-c", cmd}, null, null);
            if (rp == null) return "启动进程失败";
            StringBuilder sb = new StringBuilder();
            try {
                ParcelFileDescriptor pfdOut = rp.getInputStream();
                if (pfdOut != null) {
                    InputStream is = new ParcelFileDescriptor.AutoCloseInputStream(pfdOut);
                    byte[] buf = new byte[512];
                    int n;
                    while ((n = is.read(buf)) != -1) sb.append(new String(buf, 0, n));
                }
            } catch (Throwable ignored) {
            }
            try {
                ParcelFileDescriptor pfdErr = rp.getErrorStream();
                if (pfdErr != null) {
                    InputStream is = new ParcelFileDescriptor.AutoCloseInputStream(pfdErr);
                    byte[] buf = new byte[512];
                    int n;
                    while ((n = is.read(buf)) != -1) sb.append(new String(buf, 0, n));
                }
            } catch (Throwable ignored) {
            }
            String out = sb.toString().trim();
            return out.length() == 0 ? "OK" : out;
        } catch (Throwable t) {
            Log.e(TAG, "execCommand 异常", t);
            return "异常: " + t.getMessage();
        } finally {
            if (rp != null) {
                try {
                    rp.destroy();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    /** 关闭会话（关 stdin → vkbd EOF → 销毁虚拟键盘） */
    public static void closeSession() {
        VkbdSession s = session;
        session = null;
        if (s != null) s.close();
    }

    // ------------------------------------------------------------ 会话类

    private static final class VkbdSession {
        final IRemoteProcess process;
        final OutputStream stdin;

        VkbdSession(IRemoteProcess p, OutputStream o) {
            process = p;
            stdin = o;
            // 后台排空 stdout/stderr，防止 pipe 缓冲满导致 vkbd 阻塞
            Thread drain = new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        drain(process.getInputStream());
                        drain(process.getErrorStream());
                    } catch (Throwable ignored) {
                    }
                }
            }, "vkbd-drain");
            drain.setDaemon(true);
            drain.start();
        }

        private static void drain(ParcelFileDescriptor pfd) {
            if (pfd == null) return;
            try {
                InputStream is = new ParcelFileDescriptor.AutoCloseInputStream(pfd);
                byte[] buf = new byte[256];
                while (is.read(buf) != -1) {
                    // 丢弃
                }
            } catch (Throwable ignored) {
            }
        }

        boolean isAlive() {
            try {
                return process.alive();
            } catch (Throwable t) {
                return false;
            }
        }

        void close() {
            try {
                stdin.close();
            } catch (Throwable ignored) {
            }
            try {
                process.destroy();
            } catch (Throwable ignored) {
            }
        }
    }
}
