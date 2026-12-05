/*
 * 作者：sky言午
 */

package com.example.networktoggler;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Build;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

/**
 * 触摸位置录制覆盖层（v1.7.8）
 * <p>
 * 全屏半透明覆盖层：用户用手指在屏幕上依次点击 4 个位置，
 * 每点一次画一个红色圆圈标记并编号，点满 4 个后自动保存坐标（百分比）并关闭。
 * 用于"四位置连按"功能的位置选择，替代手动输入坐标。
 */
public final class TapRecorderOverlay {

    private static View overlay;
    private static WindowManager wm;
    private static final float[] xs = new float[4];
    private static final float[] ys = new float[4];
    private static int count = 0;
    private static Runnable onDone;

    private TapRecorderOverlay() {
    }

    /** 是否正在录制 */
    public static boolean isRecording() {
        return overlay != null;
    }

    /** 启动录制覆盖层；录满 4 点自动保存并回调 done */
    public static void start(final Context ctx, final Runnable done) {
        if (overlay != null) return;
        onDone = done;
        count = 0;
        final Context app = ctx.getApplicationContext();
        // 悬浮窗权限预检查：缺少则无法 addView，会静默失败（表现为点击无反应）
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(app)) {
            Toast.makeText(app, "请先授予悬浮窗权限（系统设置→应用→言午的工具助手→悬浮窗）后重试",
                    Toast.LENGTH_LONG).show();
            if (done != null) done.run();
            return;
        }
        wm = (WindowManager) app.getSystemService(Context.WINDOW_SERVICE);
        if (wm == null) return;

        FrameLayout root = new FrameLayout(app);
        root.setBackgroundColor(0x33000000);

        final View canvas = new View(app) {
            @Override
            public boolean onTouchEvent(MotionEvent ev) {
                if (ev.getActionMasked() == MotionEvent.ACTION_DOWN) {
                    if (count < 4) {
                        xs[count] = ev.getRawX();
                        ys[count] = ev.getRawY();
                        count++;
                        invalidate();
                        if (count >= 4) {
                            finish();
                        }
                    }
                    return true;
                }
                return true;
            }

            @Override
            protected void onDraw(Canvas c) {
                super.onDraw(c);
                Paint p = new Paint();
                p.setAntiAlias(true);
                for (int i = 0; i < count; i++) {
                    p.setColor(Color.rgb(255, 60, 60));
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(8f);
                    c.drawCircle(xs[i], ys[i], 56f, p);
                    p.setStyle(Paint.Style.FILL);
                    p.setTextSize(44f);
                    p.setColor(Color.WHITE);
                    c.drawText(String.valueOf(i + 1), xs[i] - 16f, ys[i] + 16f, p);
                }
            }
        };
        root.addView(canvas, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        TextView info = new TextView(app);
        info.setText("用手指依次点击屏幕选择 4 个位置（" + count + "/4）\\n点满 4 个后自动保存");
        info.setTextSize(16);
        info.setTextColor(Color.WHITE);
        info.setGravity(Gravity.CENTER);
        info.setBackgroundColor(0xCC37474F);
        info.setPadding(dp(app, 12), dp(app, 8), dp(app, 12), dp(app, 8));
        FrameLayout.LayoutParams infoLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        infoLp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        infoLp.topMargin = dp(app, 60);
        root.addView(info, infoLp);

        final WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
                Build.VERSION.SDK_INT >= 26
                        ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                        : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                        | WindowManager.LayoutParams.FLAG_FULLSCREEN,
                android.graphics.PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;

        overlay = root;
        try {
            wm.addView(root, lp);
        } catch (Throwable t) {
            overlay = null;
            Toast.makeText(app, "无法显示位置选择层：" + t.getMessage(), Toast.LENGTH_LONG).show();
            if (done != null) {
                done.run();
            }
        }
    }

    /** 录满 4 点：保存原始屏幕像素坐标并关闭覆盖层 */
    private static void finish() {
        try {
            float[][] pts = new float[4][2];
            for (int i = 0; i < 4; i++) {
                pts[i][0] = xs[i];
                pts[i][1] = ys[i];
            }
            GestureConfig.setTap4Points(overlay.getContext().getApplicationContext(), pts);
        } catch (Throwable ignored) {
        }
        dismiss();
        if (onDone != null) {
            onDone.run();
        }
    }

    /** 关闭覆盖层 */
    public static void dismiss() {
        if (overlay != null) {
            try {
                wm.removeView(overlay);
            } catch (Throwable ignored) {
            }
            overlay = null;
        }
    }

    private static int dp(Context ctx, float v) {
        return (int) (v * ctx.getResources().getDisplayMetrics().density + 0.5f);
    }
}
