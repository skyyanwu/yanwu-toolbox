/*
 * 作者：sky言午
 */

package com.example.networktoggler;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/**
 * Shizuku 内置安装与启动引导。
 * <p>
 * 应用内置了 Shizuku 安装包（assets/Shizuku.apk），用户无需再自行搜索下载：
 * ① 一键安装 → ② 一键打开 Shizuku 启动页（无线调试 / root 启动）→ ③ 回到本应用授权。
 */
public final class ShizukuSetup {

    /** Shizuku 官方包名 */
    public static final String SHIZUKU_PKG = "moe.shizuku.privileged.api";
    /** Shizuku 启动页（无线调试启动入口） */
    public static final String STARTER_ACTIVITY = "moe.shizuku.manager.starter.StarterActivity";

    private ShizukuSetup() {
    }

    /** Shizuku 是否已安装 */
    public static boolean isInstalled(Context ctx) {
        try {
            PackageManager pm = ctx.getPackageManager();
            pm.getPackageInfo(SHIZUKU_PKG, 0);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** 把内置安装包复制到缓存目录 */
    public static File copyBuiltin(Context ctx) throws Exception {
        File out = new File(ctx.getCacheDir(), ShizukuFileProvider.FILE_NAME);
        InputStream in = null;
        FileOutputStream fos = null;
        try {
            in = ctx.getAssets().open("Shizuku.apk");
            fos = new FileOutputStream(out);
            byte[] buf = new byte[16 * 1024];
            int n;
            while ((n = in.read(buf)) > 0) {
                fos.write(buf, 0, n);
            }
            fos.flush();
            return out;
        } finally {
            if (fos != null) {
                try {
                    fos.close();
                } catch (Throwable ignored) {
                }
            }
            if (in != null) {
                try {
                    in.close();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    /**
     * 安装内置 Shizuku。
     *
     * @return null 表示已成功唤起系统安装器，否则返回错误描述
     */
    public static String installBuiltin(Context ctx) {
        try {
            File apk = copyBuiltin(ctx);
            if (apk == null || !apk.exists() || apk.length() <= 0) return "内置安装包读取失败";
            Uri uri = ShizukuFileProvider.uriFor(ctx);
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri, "application/vnd.android.package-archive");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            if (!(ctx instanceof android.app.Activity)) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            }
            ctx.startActivity(intent);
            return null;
        } catch (Throwable t) {
            return "无法调起安装器：" + t.getClass().getSimpleName();
        }
    }

    /**
     * 打开 Shizuku 启动页。
     *
     * @return null 表示成功，否则返回错误描述
     */
    public static String openStarter(Context ctx) {
        // 优先直接进入「启动服务」页面
        try {
            Intent intent = new Intent();
            intent.setClassName(SHIZUKU_PKG, STARTER_ACTIVITY);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(intent);
            return null;
        } catch (Throwable ignored) {
        }
        // 退化为打开 Shizuku 主界面
        try {
            Intent intent = ctx.getPackageManager().getLaunchIntentForPackage(SHIZUKU_PKG);
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                ctx.startActivity(intent);
                return null;
            }
        } catch (Throwable ignored) {
        }
        return "无法打开 Shizuku，请确认已安装";
    }

    /** 打开系统「开发者选项」页，方便开启无线调试 */
    public static void openDeveloperOptions(Context ctx) {
        try {
            Intent intent = new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(intent);
        } catch (Throwable ignored) {
        }
    }

    /** 当前设备是否 arm64（虚拟键盘前置条件） */
    public static boolean isArm64() {
        return ShiftBridge.isArm64();
    }

    /** 系统版本是否满足虚拟键盘要求（Android 12+） */
    public static boolean isAndroid12Plus() {
        return Build.VERSION.SDK_INT >= 31;
    }
}
