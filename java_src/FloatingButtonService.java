/*
 * 作者：sky言午
 */

package com.example.networktoggler;

import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.drawable.GradientDrawable;
import android.net.VpnService;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.Toast;

import java.io.File;

/**
 * 悬浮窗服务（v1.8.1 简化版）
 * <p>
 * 手势：单击 / 双击 / 长按（每个手势的功能可在「手势自定义设置」中配置）；
 * 缓慢移动 = 拖动悬浮窗。Shift 为手势自定义区的一个功能选项（无障碍模拟点击）。
 */
public class FloatingButtonService extends Service {

    private static final String PREFS = "weaknet_prefs";
    private static final String ACTION_VPN_STATUS = "VPN_STATUS";
    private static final String ACTION_FLOAT_SETTINGS = "FLOAT_SETTINGS_CHANGED";

    private static final float TOUCH_SLOP = 25f;      // 拖动阈值 px
    private static final long LONG_PRESS_MS = 500L;   // 长按判定
    private static final long DOUBLE_TAP_MS = 300L;   // 双击间隔
    private static final long SINGLE_TAP_DELAY_MS = 320L; // 单击延迟（区分双击）

    private View floatingView;
    private Button btn;
    private WindowManager windowManager;
    private WindowManager.LayoutParams params;
    private boolean vpnRunning;
    private boolean autoDock = true;
    private int colorVal = 0xff2196f3;
    private int sizeDp = 48;
    private int opacityPercent = 100;
    /** 自定义悬浮球图标（用户上传的图片，存于 files/floating_icon.png） */
    private boolean customIcon = false;
    /** VPN 开启时是否显示红色「断网」特殊图标 */
    private boolean vpnSpecial = true;
    private android.graphics.Bitmap iconBitmap;

    // 手势状态
    private float downX, downY;
    private long downTime;
    private int startWindowX, startWindowY;
    private boolean dragging;
    private boolean longPressTriggered;
    private long lastTapTime;

    private final Handler gestureHandler = new Handler(Looper.getMainLooper());

    private final Runnable longPressRunnable = new Runnable() {
        @Override
        public void run() {
            if (dragging) return;
            longPressTriggered = true;
            executeGesture(GestureConfig.G_LONG_PRESS);
        }
    };

    private final Runnable tapRunnable = new Runnable() {
        @Override
        public void run() {
            executeGesture(GestureConfig.G_TAP);
        }
    };

    private final BroadcastReceiver statusReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            try {
                String action = intent.getAction();
                if (ACTION_FLOAT_SETTINGS.equals(action)) {
                    applyPrefs();
                } else {
                    vpnRunning = intent.getBooleanExtra("isRunning", false);
                    updateButtonAppearance();
                }
            } catch (Exception ignored) {
            }
        }
    };

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        try {
            SharedPreferences prefs = getSharedPreferences(PREFS, 0);
            sizeDp = Math.max(36, Math.min(100, prefs.getInt("float_size", 48)));
            opacityPercent = Math.max(0, Math.min(100, prefs.getInt("float_opacity", 100)));
            autoDock = prefs.getBoolean("float_autodock", true);
            colorVal = prefs.getInt("float_color", 0xff2196f3);
            reloadIconBitmap();
            windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
            createFloatingView();
            IntentFilter filter = new IntentFilter(ACTION_VPN_STATUS);
            filter.addAction(ACTION_FLOAT_SETTINGS);
            registerReceiverCompat(statusReceiver, filter);
        } catch (Exception e) {
            stopSelf();
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        try {
            // 关掉悬浮窗时把「按住切换」按下的键松掉，避免按键一直卡住
            GestureConfig.releaseLatchedKeys(this);
        } catch (Throwable ignored) {
        }
        try {
            if (floatingView != null) {
                windowManager.removeView(floatingView);
                floatingView = null;
            }
        } catch (Exception ignored) {
        }
        try {
            unregisterReceiver(statusReceiver);
        } catch (Exception ignored) {
        }
    }

    private void createFloatingView() {
        floatingView = LayoutInflater.from(this).inflate(0x7f030002, null);
        btn = (Button) floatingView.findViewById(0x7f020002);

        // 文字大小随尺寸缩放（保持原逻辑）
        float textSize = 12f * sizeDp / 48f;
        btn.setTextSize(textSize);
        updateButtonAppearance();

        int sizePx = (int) (sizeDp * getResources().getDisplayMetrics().density);
        int type = Build.VERSION.SDK_INT >= 26 ? 0x7f6 : 0x7d2;
        params = new WindowManager.LayoutParams(sizePx, sizePx, type, 0x8, -3);
        params.gravity = 0x800033;
        params.x = 100;
        params.y = 300;
        params.alpha = opacityPercent / 100f;

        btn.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                return handleTouch(event);
            }
        });

        windowManager.addView(floatingView, params);
    }

    private boolean handleTouch(MotionEvent event) {
        int action = event.getAction();
        switch (action) {
            case MotionEvent.ACTION_DOWN: {
                downX = event.getRawX();
                downY = event.getRawY();
                downTime = SystemClock.uptimeMillis();
                startWindowX = params.x;
                startWindowY = params.y;
                dragging = false;
                longPressTriggered = false;
                btn.setPressed(true);
                gestureHandler.removeCallbacksAndMessages(null);
                gestureHandler.postDelayed(longPressRunnable, LONG_PRESS_MS);
                return true;
            }
            case MotionEvent.ACTION_MOVE: {
                float dx = event.getRawX() - downX;
                float dy = event.getRawY() - downY;
                if (!dragging && Math.hypot(dx, dy) > TOUCH_SLOP) {
                    dragging = true;
                    gestureHandler.removeCallbacksAndMessages(null);
                }
                if (dragging) {
                    params.x = startWindowX + (int) dx;
                    params.y = startWindowY + (int) dy;
                    try {
                        windowManager.updateViewLayout(floatingView, params);
                    } catch (Exception ignored) {
                    }
                }
                return true;
            }
            case MotionEvent.ACTION_UP: {
                btn.setPressed(false);
                gestureHandler.removeCallbacksAndMessages(null);
                if (dragging) {
                    dragging = false;
                    if (autoDock) snapToEdge();
                    return true;
                }
                if (longPressTriggered) {
                    longPressTriggered = false;
                    return true;
                }
                // 单击 / 双击
                long now = SystemClock.uptimeMillis();
                if (now - lastTapTime < DOUBLE_TAP_MS) {
                    lastTapTime = 0;
                    gestureHandler.removeCallbacks(tapRunnable);
                    executeGesture(GestureConfig.G_DOUBLE_TAP);
                } else {
                    lastTapTime = now;
                    gestureHandler.postDelayed(tapRunnable, SINGLE_TAP_DELAY_MS);
                }
                return true;
            }
            case MotionEvent.ACTION_CANCEL: {
                btn.setPressed(false);
                gestureHandler.removeCallbacksAndMessages(null);
                dragging = false;
                longPressTriggered = false;
                return true;
            }
            default:
                return true;
        }
    }

    private void executeGesture(int gesture) {
        // 倒计时执行模式：任意手势触发倒计时，结束后自动执行目标功能
        if (GestureConfig.isDelayEnabled(this)) {
            handleDelayTrigger();
            return;
        }
        int action = GestureConfig.getAction(this, gesture);
        if (action != GestureConfig.A_NONE) {
            GestureConfig.execute(this, gesture, action);
        }
    }

    // ------------------------------------------------------------ 倒计时执行

    private final Handler delayHandler = new Handler(Looper.getMainLooper());
    private boolean delayActive = false;

    /** 任意手势触发倒计时；倒计时进行中再次触发 = 取消 */
    private void handleDelayTrigger() {
        if (delayActive) {
            delayActive = false;
            delayHandler.removeCallbacksAndMessages(null);
            Toast.makeText(this, "已取消倒计时", Toast.LENGTH_SHORT).show();
            return;
        }
        final int target = GestureConfig.getDelayTarget(this);
        final int seconds = GestureConfig.getDelaySeconds(this);
        if (target == GestureConfig.A_NONE) {
            Toast.makeText(this, "倒计时目标为“无操作”，请先在功能设置页选择目标功能", Toast.LENGTH_LONG).show();
            return;
        }
        // 开启"触发时立即执行"：手势触发先执行一次，倒计时结束再执行一次
        if (GestureConfig.isDelayExecuteNow(this)) {
            GestureConfig.execute(this, target);
        }
        delayActive = true;
        Toast.makeText(this, "倒计时启动：" + seconds + " 秒后自动执行「"
                + GestureConfig.actionName(target) + "」（再次触发可取消）", Toast.LENGTH_LONG).show();
        delayHandler.removeCallbacksAndMessages(null);
        delayHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                delayActive = false;
                GestureConfig.execute(FloatingButtonService.this, target);
            }
        }, seconds * 1000L);
    }

    private void applyPrefs() {
        try {
            SharedPreferences prefs = getSharedPreferences(PREFS, 0);
            autoDock = prefs.getBoolean("float_autodock", true);
            colorVal = prefs.getInt("float_color", 0xff2196f3);
            opacityPercent = Math.max(0, Math.min(100, prefs.getInt("float_opacity", 100)));
            reloadIconBitmap();
            updateButtonAppearance();
            if (params != null && floatingView != null) {
                params.alpha = opacityPercent / 100f;
                windowManager.updateViewLayout(floatingView, params);
            }
        } catch (Exception ignored) {
        }
    }

    /** 读取「自定义图标」与「VPN 特殊图标」开关，并加载用户上传的图片 */
    private void reloadIconBitmap() {
        try {
            SharedPreferences prefs = getSharedPreferences(PREFS, 0);
            customIcon = prefs.getBoolean("float_custom_icon", false);
            vpnSpecial = prefs.getBoolean("float_vpn_special", true);
            iconBitmap = null;
            if (!customIcon) return;
            File f = new File(getFilesDir(), "floating_icon.png");
            if (f.exists()) {
                iconBitmap = android.graphics.BitmapFactory.decodeFile(f.getAbsolutePath());
            }
            if (iconBitmap == null) customIcon = false;
        } catch (Throwable ignored) {
            customIcon = false;
            iconBitmap = null;
        }
    }

    private void registerReceiverCompat(BroadcastReceiver receiver, IntentFilter filter) {
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(receiver, filter, 4);
        } else {
            registerReceiver(receiver, filter);
        }
    }

    private void setButtonColor(int color) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.OVAL);
        gd.setColor(color);
        btn.setBackground(gd);
    }

    private void snapToEdge() {
        try {
            int screenW = getResources().getDisplayMetrics().widthPixels;
            int viewW = params.width;
            int center = params.x + viewW / 2;
            params.x = (center < screenW / 2) ? 0 : (screenW - viewW);
            windowManager.updateViewLayout(floatingView, params);
        } catch (Exception ignored) {
        }
    }

    /** 断网（VPN 运行）状态下的悬浮球颜色：红色 */
    private static final int DISCONNECTED_COLOR = 0xFFE53935;

    private void updateButtonAppearance() {
        try {
            // 1. VPN 运行 + 开启特殊图标 → 红色「断网」
            if (vpnRunning && vpnSpecial) {
                btn.setText("断网");
                btn.setPadding(0, 0, 0, 0);
                setButtonColor(DISCONNECTED_COLOR);
                return;
            }
            // 2. 用户自定义图标 → 直接贴图，不显示文字
            if (customIcon && iconBitmap != null) {
                btn.setText("");
                btn.setPadding(0, 0, 0, 0);
                btn.setBackground(new android.graphics.drawable.BitmapDrawable(getResources(), iconBitmap));
                return;
            }
            // 3. 默认：圆形颜色球 + 文字
            btn.setText("开启");
            setButtonColor(colorVal);
        } catch (Exception ignored) {
        }
    }

    /** 供 GuardQuitHelper 反射调用：单击悬浮球 = 开关 VPN（保持原行为） */
    public void onFloatingButtonClick() {
        if (vpnRunning) {
            Intent i = new Intent(this, MyVpnService.class);
            i.setAction("STOP_VPN");
            startService(i);
        } else {
            Intent prepare = VpnService.prepare(this);
            if (prepare != null) {
                prepare.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                try {
                    startActivity(prepare);
                } catch (Exception e) {
                    Intent main = new Intent(this, MainActivity.class);
                    main.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(main);
                }
            } else {
                Intent i = new Intent(this, MyVpnService.class);
                i.setAction("START_VPN");
                startService(i);
            }
        }
    }
}
