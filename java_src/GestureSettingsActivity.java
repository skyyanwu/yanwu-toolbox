/*
 * 作者：sky言午
 */

package com.example.networktoggler;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/**
 * 手势自定义设置页（v1.8.1）：单击 / 双击 / 长按 三种手势映射功能，
 * 功能包含 开关VPN / 一键大退 / 屏蔽键盘 / Shift（模拟点击）等。
 */
public class GestureSettingsActivity extends Activity {

    private LinearLayout rowsContainer;
    /** 手势行的「当前功能」文本控件，按手势 1..N 保存，用于改按键后即时刷新 */
    private final java.util.List<TextView> gestureRowLabels = new java.util.ArrayList<TextView>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(16);
        root.setPadding(pad, pad, pad, pad);
        scroll.addView(root);
        setContentView(scroll);

        // 标题
        TextView title = new TextView(this);
        title.setText("功能设置");
        title.setTextSize(20);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Color.rgb(33, 33, 33));
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("为悬浮窗的 单击 / 双击 / 长按 指定功能，设置即时生效。\n键盘类动作已收敛为一个「自定义按键注入」：在下方区块里配好任意单键或组合键（如 Ctrl+A / Shift / Enter），不必再从一堆固定按键里挑。虚拟键盘经 Shizuku；四位置连按经无障碍。");
        subtitle.setTextSize(13);
        subtitle.setTextColor(Color.rgb(153, 153, 153));
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subLp.topMargin = dp(4);
        subLp.bottomMargin = dp(16);
        root.addView(subtitle, subLp);

        // 手势映射区块
        root.addView(makeSectionTitle("手势 → 功能映射"));
        rowsContainer = new LinearLayout(this);
        rowsContainer.setOrientation(LinearLayout.VERTICAL);
        root.addView(rowsContainer);
        buildRows();

        // 恢复默认
        Button reset = new Button(this);
        reset.setText("恢复默认手势设置");
        reset.setTextSize(14);
        reset.setAllCaps(false);
        reset.setBackground(roundedBg(Color.rgb(121, 85, 72), dp(10)));
        reset.setTextColor(Color.WHITE);
        LinearLayout.LayoutParams resetLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        resetLp.topMargin = dp(20);
        root.addView(reset, resetLp);
        reset.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                GestureConfig.resetDefaults(GestureSettingsActivity.this);
                buildRows();
                Toast.makeText(GestureSettingsActivity.this, "已恢复默认手势设置", Toast.LENGTH_SHORT).show();
            }
        });

        // 自定义按键注入配置区块
        buildKeyInjectSection(root);

        // 悬浮窗外观区块（自定义图标 / VPN 断网图标开关）
        buildAppearanceSection(root);

        // Shizuku 状态区块（虚拟键盘 / 中断应用依赖）
        buildShizukuSection(root);

        // 授权结果回调刷新状态
        ShiftBridge.addPermissionResultListener(permissionListener);
    }

    private final rikka.shizuku.Shizuku.OnRequestPermissionResultListener permissionListener =
            new rikka.shizuku.Shizuku.OnRequestPermissionResultListener() {
                @Override
                public void onRequestPermissionResult(int requestCode, int grantResult) {
                    if (shizukuStatus != null) refreshShizukuStatus();
                }
            };

    @Override
    protected void onDestroy() {
        super.onDestroy();
        ShiftBridge.removePermissionResultListener(permissionListener);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 从系统安装器 / Shizuku 返回后刷新状态
        try {
            refreshShizukuStatus();
        } catch (Throwable ignored) {
        }
    }

    private TextView shizukuStatus;
    private Button shizukuInstallBtn;
    private Button shizukuOpenBtn;
    private Button shizukuAuthBtn;

    private void buildShizukuSection(LinearLayout root) {
        LinearLayout.LayoutParams topLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        topLp.topMargin = dp(24);
        root.addView(makeSectionTitle("Shizuku 能力（虚拟键盘 / 中断应用）"), topLp);

        TextView desc = new TextView(this);
        desc.setText("Shizuku 安装包已内置在本应用，无需另行下载。\n"
                + "① 安装内置 Shizuku → ② 打开 Shizuku 并在其中开启「无线调试」后点「启动服务」 → ③ 回到本页点授权。\n"
                + "虚拟键盘需 Android 12+ 且 arm64；中断应用仅需授权。");
        desc.setTextSize(13);
        desc.setTextColor(Color.rgb(153, 153, 153));
        LinearLayout.LayoutParams descLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        descLp.bottomMargin = dp(10);
        root.addView(desc, descLp);

        shizukuStatus = new TextView(this);
        shizukuStatus.setTextSize(14);
        shizukuStatus.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        stLp.bottomMargin = dp(10);
        root.addView(shizukuStatus, stLp);

        shizukuInstallBtn = makeActionButton("① 安装内置 Shizuku", Color.rgb(76, 175, 80), 0);
        root.addView(shizukuInstallBtn);
        shizukuInstallBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (ShizukuSetup.isInstalled(GestureSettingsActivity.this)) {
                    Toast.makeText(GestureSettingsActivity.this,
                            "Shizuku 已安装，可直接点「② 打开 Shizuku」", Toast.LENGTH_SHORT).show();
                    refreshShizukuStatus();
                    return;
                }
                String err = ShizukuSetup.installBuiltin(GestureSettingsActivity.this);
                if (err != null) {
                    Toast.makeText(GestureSettingsActivity.this,
                            "安装失败：" + err, Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(GestureSettingsActivity.this,
                            "已打开系统安装器，请点击「安装」完成", Toast.LENGTH_LONG).show();
                }
            }
        });

        shizukuOpenBtn = makeActionButton("② 打开 Shizuku 并启动服务", Color.rgb(255, 152, 0), 8);
        root.addView(shizukuOpenBtn);
        shizukuOpenBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!ShizukuSetup.isInstalled(GestureSettingsActivity.this)) {
                    Toast.makeText(GestureSettingsActivity.this,
                            "请先点「① 安装内置 Shizuku」完成安装", Toast.LENGTH_LONG).show();
                    return;
                }
                String err = ShizukuSetup.openStarter(GestureSettingsActivity.this);
                if (err != null) {
                    Toast.makeText(GestureSettingsActivity.this, err, Toast.LENGTH_LONG).show();
                    return;
                }
                Toast.makeText(GestureSettingsActivity.this,
                        "在 Shizuku 中开启「无线调试」并点「启动」，然后返回本页授权", Toast.LENGTH_LONG).show();
            }
        });

        shizukuAuthBtn = makeActionButton("③ 授权 Shizuku", Color.rgb(63, 81, 181), 8);
        root.addView(shizukuAuthBtn);
        shizukuAuthBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!ShiftBridge.isShizukuAlive()) {
                    Toast.makeText(GestureSettingsActivity.this,
                            "未检测到 Shizuku 服务，请先点「② 打开 Shizuku」并完成无线调试启动", Toast.LENGTH_LONG).show();
                    return;
                }
                if (ShiftBridge.hasShizukuPermission()) {
                    Toast.makeText(GestureSettingsActivity.this, "Shizuku 已授权，虚拟键盘可用", Toast.LENGTH_SHORT).show();
                    return;
                }
                ShiftBridge.requestShizukuPermission(1001);
                Toast.makeText(GestureSettingsActivity.this,
                        "请在弹出窗口中选择允许", Toast.LENGTH_SHORT).show();
            }
        });

        // 中断目标应用选择
        root.addView(makeSectionTitle("中断应用目标"), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT) {{
            topMargin = dp(20);
        }});

        TextView targetDesc = new TextView(this);
        targetDesc.setText("将任一手势设为“中断应用（Shizuku）”后，触发即强制停止所选应用进程（am force-stop）。\n可多选、可搜索，列表显示应用名与包名。");
        targetDesc.setTextSize(13);
        targetDesc.setTextColor(Color.rgb(153, 153, 153));
        LinearLayout.LayoutParams tdLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tdLp.bottomMargin = dp(10);
        root.addView(targetDesc, tdLp);

        killTargetView = new TextView(this);
        killTargetView.setTextSize(14);
        killTargetView.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams ktLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ktLp.bottomMargin = dp(10);
        root.addView(killTargetView, ktLp);

        Button pick = new Button(this);
        pick.setText("选择要中断的应用");
        pick.setTextSize(14);
        pick.setAllCaps(false);
        pick.setBackground(roundedBg(Color.rgb(211, 47, 47), dp(10)));
        pick.setTextColor(Color.WHITE);
        LinearLayout.LayoutParams pickLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        root.addView(pick, pickLp);
        pick.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAppPicker();
            }
        });

        // 四位置连按配置
        root.addView(makeSectionTitle("四位置连按（无障碍）"), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT) {{
            topMargin = dp(20);
        }});

        TextView tapDesc = new TextView(this);
        tapDesc.setText("将任一手势设为“四位置连按（无障碍）”，触发时同时按压 4 个位置。\n点击“用手指选择 4 个位置”，在屏幕上依次点选 4 个点（自动记录坐标）；按压时长可调。需先开启无障碍服务。");
        tapDesc.setTextSize(13);
        tapDesc.setTextColor(Color.rgb(153, 153, 153));
        LinearLayout.LayoutParams tdLp2 = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tdLp2.bottomMargin = dp(8);
        root.addView(tapDesc, tdLp2);

        a11yStatus = new TextView(this);
        a11yStatus.setTextSize(14);
        a11yStatus.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams asLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        asLp.bottomMargin = dp(10);
        root.addView(a11yStatus, asLp);
        refreshA11yStatus();

        // 按压时长（统一）
        LinearLayout durRow = new LinearLayout(this);
        durRow.setOrientation(LinearLayout.HORIZONTAL);
        durRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView durLab = new TextView(this);
        durLab.setText("按压时长(ms)  ");
        durLab.setTextSize(14);
        durLab.setTextColor(Color.rgb(33, 33, 33));
        durRow.addView(durLab);
        tapDurationInput = new EditText(this);
        tapDurationInput.setHint("100");
        tapDurationInput.setSingleLine(true);
        tapDurationInput.setTextSize(13);
        tapDurationInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        LinearLayout.LayoutParams durEtLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        durRow.addView(tapDurationInput, durEtLp);
        LinearLayout.LayoutParams durRowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        durRowLp.bottomMargin = dp(8);
        root.addView(durRow, durRowLp);
        tapDurationInput.setText(String.valueOf(GestureConfig.getTap4Duration(this)));

        // 触摸选择位置
        Button pickTaps = new Button(this);
        pickTaps.setText("用手指选择 4 个位置");
        pickTaps.setTextSize(14);
        pickTaps.setAllCaps(false);
        pickTaps.setBackground(roundedBg(Color.rgb(255, 87, 34), dp(10)));
        pickTaps.setTextColor(Color.WHITE);
        LinearLayout.LayoutParams ptLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        ptLp.bottomMargin = dp(8);
        root.addView(pickTaps, ptLp);
        pickTaps.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (TapRecorderOverlay.isRecording()) {
                    TapRecorderOverlay.dismiss();
                    return;
                }
                TapRecorderOverlay.start(GestureSettingsActivity.this, new Runnable() {
                    @Override
                    public void run() {
                        refreshTapStatus();
                    }
                });
            }
        });

        tapStatus = new TextView(this);
        tapStatus.setTextSize(13);
        LinearLayout.LayoutParams tsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tsLp.bottomMargin = dp(8);
        root.addView(tapStatus, tsLp);
        refreshTapStatus();

        Button saveTaps = new Button(this);
        saveTaps.setText("保存配置");
        saveTaps.setTextSize(14);
        saveTaps.setAllCaps(false);
        saveTaps.setBackground(roundedBg(Color.rgb(76, 175, 80), dp(10)));
        saveTaps.setTextColor(Color.WHITE);
        LinearLayout.LayoutParams saveTapsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        saveTapsLp.topMargin = dp(4);
        root.addView(saveTaps, saveTapsLp);
        saveTaps.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    long ms = Long.parseLong(tapDurationInput.getText().toString().trim());
                    if (ms < 1) ms = 1;
                    GestureConfig.setTap4Duration(GestureSettingsActivity.this, ms);
                    Toast.makeText(GestureSettingsActivity.this, "按压时长已保存", Toast.LENGTH_SHORT).show();
                } catch (NumberFormatException e) {
                    Toast.makeText(GestureSettingsActivity.this, "请输入有效的时长数字", Toast.LENGTH_SHORT).show();
                }
            }
        });

        refreshKillTarget();
        refreshShizukuStatus();
        buildDelaySection(root);
    }

    private EditText tapDurationInput;
    private TextView tapStatus;
    private TextView a11yStatus;

    private void refreshTapStatus() {
        if (tapStatus == null) return;
        float[][] pts = GestureConfig.getTap4Points(this);
        if (pts == null) {
            tapStatus.setText("尚未选择按压位置（点击上方按钮用手指点选）");
            tapStatus.setTextColor(Color.rgb(244, 67, 54));
        } else {
            android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
            StringBuilder sb = new StringBuilder("已选位置：");
            for (int i = 0; i < 4; i++) {
                if (i > 0) sb.append("  ");
                sb.append("P").append(i + 1).append("(")
                        .append((int) (pts[i][0] / dm.widthPixels * 100)).append("%,")
                        .append((int) (pts[i][1] / dm.heightPixels * 100)).append("%)");
            }
            tapStatus.setText(sb.toString());
            tapStatus.setTextColor(Color.rgb(76, 175, 80));
        }
    }

    private void refreshA11yStatus() {
        if (a11yStatus == null) return;
        if (AccessibilityBridge.isRunning()) {
            a11yStatus.setText("● 无障碍服务已开启，四位置连按可用");
            a11yStatus.setTextColor(Color.rgb(76, 175, 80));
        } else {
            a11yStatus.setText("● 无障碍服务未开启（系统设置→无障碍→言午的工具助手）");
            a11yStatus.setTextColor(Color.rgb(244, 67, 54));
        }
    }

    private TextView killTargetView;

    private void refreshKillTarget() {
        if (killTargetView == null) return;
        java.util.Set<String> pkgs = GestureConfig.getKillTargets(this);
        if (pkgs.isEmpty()) {
            killTargetView.setText("当前目标：未选择（点击下方选择，可多选）");
            killTargetView.setTextColor(Color.rgb(244, 67, 54));
            return;
        }
        StringBuilder sb = new StringBuilder("当前目标（" + pkgs.size() + " 个）：\n");
        android.content.pm.PackageManager pm = getPackageManager();
        for (String pkg : pkgs) {
            String label = pkg;
            try {
                label = String.valueOf(pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)));
            } catch (Throwable ignored) {
            }
            sb.append("• ").append(label).append("  (").append(pkg).append(")\n");
        }
        killTargetView.setText(sb.toString().trim());
        killTargetView.setTextColor(Color.rgb(76, 175, 80));
    }

    /** 已选中的包名集合（多选） */
    private final java.util.Set<String> pickedPkgs = new java.util.HashSet<String>();

    private void showAppPicker() {
        try {
            final java.util.List<android.content.pm.ResolveInfo> all =
                    getPackageManager().queryIntentActivities(
                            new android.content.Intent(android.content.Intent.ACTION_MAIN, null)
                                    .addCategory(android.content.Intent.CATEGORY_LAUNCHER), 0);
            if (all == null || all.isEmpty()) {
                Toast.makeText(this, "未找到可用应用", Toast.LENGTH_SHORT).show();
                return;
            }
            java.util.Collections.sort(all, new java.util.Comparator<android.content.pm.ResolveInfo>() {
                @Override
                public int compare(android.content.pm.ResolveInfo a, android.content.pm.ResolveInfo b) {
                    String la = String.valueOf(a.loadLabel(getPackageManager()));
                    String lb = String.valueOf(b.loadLabel(getPackageManager()));
                    return la.compareToIgnoreCase(lb);
                }
            });

            pickedPkgs.clear();
            pickedPkgs.addAll(GestureConfig.getKillTargets(this));

            // 对话框视图：搜索框 + 多选列表
            LinearLayout dlg = new LinearLayout(this);
            dlg.setOrientation(LinearLayout.VERTICAL);
            int pad = dp(14);
            dlg.setPadding(pad, pad, pad, pad);

            final android.widget.EditText search = new android.widget.EditText(this);
            search.setHint("搜索应用名或包名");
            search.setSingleLine(true);
            search.setTextSize(14);
            LinearLayout.LayoutParams searchLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            searchLp.bottomMargin = dp(10);
            dlg.addView(search, searchLp);

            final java.util.List<AppItem> shown = new java.util.ArrayList<AppItem>();
            for (android.content.pm.ResolveInfo ri : all) {
                shown.add(new AppItem(String.valueOf(ri.loadLabel(getPackageManager())),
                        ri.activityInfo.packageName));
            }

            final ListView list = new ListView(this);
            list.setChoiceMode(ListView.CHOICE_MODE_MULTIPLE);
            final BaseAdapter adapter = new BaseAdapter() {
                @Override
                public int getCount() {
                    return shown.size();
                }

                @Override
                public Object getItem(int position) {
                    return shown.get(position);
                }

                @Override
                public long getItemId(int position) {
                    return position;
                }

                @Override
                public View getView(int position, View convertView, ViewGroup parent) {
                    LinearLayout row = new LinearLayout(GestureSettingsActivity.this);
                    row.setOrientation(LinearLayout.HORIZONTAL);
                    row.setGravity(Gravity.CENTER_VERTICAL);
                    int rp = dp(8);
                    row.setPadding(rp, rp, rp, rp);

                    LinearLayout texts = new LinearLayout(GestureSettingsActivity.this);
                    texts.setOrientation(LinearLayout.VERTICAL);
                    LinearLayout.LayoutParams textsLp = new LinearLayout.LayoutParams(0,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                    row.addView(texts, textsLp);

                    AppItem item = shown.get(position);
                    TextView label = new TextView(GestureSettingsActivity.this);
                    label.setText(item.label);
                    label.setTextSize(15);
                    label.setTextColor(Color.rgb(33, 33, 33));
                    texts.addView(label);

                    TextView pkg = new TextView(GestureSettingsActivity.this);
                    pkg.setText(item.pkg);
                    pkg.setTextSize(12);
                    pkg.setTextColor(Color.rgb(158, 158, 158));
                    texts.addView(pkg);

                    android.widget.CheckBox cb = new android.widget.CheckBox(GestureSettingsActivity.this);
                    cb.setClickable(false);
                    cb.setFocusable(false);
                    cb.setChecked(pickedPkgs.contains(item.pkg));
                    row.addView(cb);
                    return row;
                }
            };
            list.setAdapter(adapter);
            list.setOnItemClickListener(new android.widget.AdapterView.OnItemClickListener() {
                @Override
                public void onItemClick(android.widget.AdapterView<?> parent, android.view.View v,
                                        int position, long id) {
                    AppItem item = shown.get(position);
                    if (pickedPkgs.contains(item.pkg)) {
                        pickedPkgs.remove(item.pkg);
                    } else {
                        pickedPkgs.add(item.pkg);
                    }
                    adapter.notifyDataSetChanged();
                }
            });
            LinearLayout.LayoutParams listLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(360));
            dlg.addView(list, listLp);

            // 搜索过滤
            search.addTextChangedListener(new android.text.TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                }

                @Override
                public void afterTextChanged(android.text.Editable s) {
                    String q = s.toString().trim().toLowerCase();
                    shown.clear();
                    for (android.content.pm.ResolveInfo ri : all) {
                        String label = String.valueOf(ri.loadLabel(getPackageManager()));
                        String pkg = ri.activityInfo.packageName;
                        if (q.length() == 0 || label.toLowerCase().contains(q) || pkg.toLowerCase().contains(q)) {
                            shown.add(new AppItem(label, pkg));
                        }
                    }
                    adapter.notifyDataSetChanged();
                }
            });

            android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
            builder.setTitle("选择要中断的应用（可多选）");
            builder.setView(dlg);
            builder.setPositiveButton("确定", new android.content.DialogInterface.OnClickListener() {
                @Override
                public void onClick(android.content.DialogInterface dialog, int which) {
                    GestureConfig.setKillTargets(GestureSettingsActivity.this, pickedPkgs);
                    refreshKillTarget();
                    Toast.makeText(GestureSettingsActivity.this,
                            "已保存 " + pickedPkgs.size() + " 个中断目标", Toast.LENGTH_SHORT).show();
                }
            });
            builder.setNegativeButton("取消", null);
            builder.show();
        } catch (Throwable t) {
            Toast.makeText(this, "加载应用列表失败：" + t.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    /** 应用列表条目：名称 + 包名 */
    private static final class AppItem {
        final String label;
        final String pkg;

        AppItem(String label, String pkg) {
            this.label = label;
            this.pkg = pkg;
        }
    }

    private void refreshShizukuStatus() {
        if (shizukuStatus == null) return;
        boolean installed = ShizukuSetup.isInstalled(this);
        boolean alive = ShiftBridge.isShizukuAlive();
        boolean granted = ShiftBridge.hasShizukuPermission();

        if (shizukuInstallBtn != null) {
            shizukuInstallBtn.setText(installed ? "✓ 已安装内置 Shizuku" : "① 安装内置 Shizuku");
        }
        if (shizukuOpenBtn != null) {
            shizukuOpenBtn.setText(installed
                    ? (alive ? "✓ Shizuku 服务正在运行" : "② 打开 Shizuku 并启动服务")
                    : "② 打开 Shizuku（需先安装）");
        }
        if (shizukuAuthBtn != null) {
            shizukuAuthBtn.setText(granted ? "✓ 已授权 Shizuku" : "③ 授权 Shizuku");
        }

        if (android.os.Build.VERSION.SDK_INT < 30) {
            shizukuStatus.setText("● 系统版本低于 Android 11，虚拟键盘不可用");
            shizukuStatus.setTextColor(Color.rgb(244, 67, 54));
        } else if (!ShiftBridge.isArm64()) {
            shizukuStatus.setText("● 当前设备非 arm64，虚拟键盘不可用（中断应用仍可用）");
            shizukuStatus.setTextColor(Color.rgb(244, 67, 54));
        } else if (!alive) {
            if (!installed) {
                shizukuStatus.setText("● 未安装 Shizuku —— 请点「① 安装内置 Shizuku」");
            } else {
                shizukuStatus.setText("● Shizuku 已安装但服务未运行 —— 请点「② 打开」并完成无线调试启动");
            }
            shizukuStatus.setTextColor(Color.rgb(244, 67, 54));
        } else if (!granted) {
            shizukuStatus.setText("● Shizuku 已连接，未授权 —— 请点「③ 授权 Shizuku」");
            shizukuStatus.setTextColor(Color.rgb(255, 152, 0));
        } else {
            shizukuStatus.setText("● Shizuku 已授权，虚拟键盘与中断应用可用");
            shizukuStatus.setTextColor(Color.rgb(76, 175, 80));
        }
    }

    private Button makeActionButton(String text, int color, int marginTopDp) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(14);
        b.setAllCaps(false);
        b.setBackground(roundedBg(color, dp(10)));
        b.setTextColor(Color.WHITE);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        lp.topMargin = dp(marginTopDp);
        b.setLayoutParams(lp);
        return b;
    }

    private TextView makeSectionTitle(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(15);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(Color.rgb(51, 51, 51));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        tv.setLayoutParams(lp);
        return tv;
    }

    // ------------------------------------------------------------ 悬浮窗外观区块

    private static final int REQ_PICK_ICON = 2001;
    private static final String PREFS_NAME = "weaknet_prefs";
    private CheckBox vpnSpecialCheck;
    private TextView iconStateText;

    private void buildAppearanceSection(LinearLayout root) {
        LinearLayout.LayoutParams topLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        topLp.topMargin = dp(24);
        root.addView(makeSectionTitle("悬浮窗外观"), topLp);

        TextView desc = new TextView(this);
        desc.setText("选一张图片当悬浮球：会自动居中裁成正方形再裁成圆形（圆外透明），保存到应用内部，"
                + "改完立刻生效，不用重启悬浮窗。圆圈上的文字会隐藏，只显示图片。");
        desc.setTextSize(13);
        desc.setTextColor(Color.rgb(153, 153, 153));
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dLp.bottomMargin = dp(10);
        root.addView(desc, dLp);

        Button pickBtn = makeActionButton("选择图片作为悬浮球图标", Color.rgb(255, 152, 0), 0);
        root.addView(pickBtn);
        pickBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickFloatingIcon();
            }
        });

        Button restoreBtn = makeActionButton("恢复默认圆形图标", Color.rgb(158, 158, 158), 8);
        root.addView(restoreBtn);
        restoreBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    java.io.File f = new java.io.File(getFilesDir(), "floating_icon.png");
                    if (f.exists()) f.delete();
                } catch (Throwable ignored) {
                }
                getSharedPreferences(PREFS_NAME, 0).edit()
                        .putBoolean("float_custom_icon", false).commit();
                refreshAppearanceState();
                notifyFloatingChanged();
                Toast.makeText(GestureSettingsActivity.this, "已恢复默认圆形图标", Toast.LENGTH_SHORT).show();
            }
        });

        iconStateText = new TextView(this);
        iconStateText.setTextSize(13);
        iconStateText.setTextColor(Color.rgb(121, 85, 72));
        LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        stLp.topMargin = dp(8);
        root.addView(iconStateText, stLp);

        vpnSpecialCheck = new CheckBox(this);
        vpnSpecialCheck.setText("VPN 开启时显示红色「断网」图标");
        vpnSpecialCheck.setTextSize(14);
        vpnSpecialCheck.setTextColor(Color.rgb(51, 51, 51));
        LinearLayout.LayoutParams cbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cbLp.topMargin = dp(14);
        root.addView(vpnSpecialCheck, cbLp);
        vpnSpecialCheck.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) {
                getSharedPreferences(PREFS_NAME, 0).edit()
                        .putBoolean("float_vpn_special", isChecked).commit();
                notifyFloatingChanged();
            }
        });
        vpnSpecialCheck.setChecked(
                getSharedPreferences(PREFS_NAME, 0).getBoolean("float_vpn_special", true));

        refreshAppearanceState();
    }

    private void refreshAppearanceState() {
        if (iconStateText == null) return;
        boolean custom = getSharedPreferences(PREFS_NAME, 0)
                .getBoolean("float_custom_icon", false);
        boolean fileOk = new java.io.File(getFilesDir(), "floating_icon.png").exists();
        iconStateText.setText("当前图标：" + ((custom && fileOk) ? "自定义图片" : "默认圆形（文字）"));
    }

    private void notifyFloatingChanged() {
        try {
            android.content.Intent i = new android.content.Intent("FLOAT_SETTINGS_CHANGED");
            i.setPackage(getPackageName());
            sendBroadcast(i);
        } catch (Throwable ignored) {
        }
    }

    private void pickFloatingIcon() {
        try {
            android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_GET_CONTENT);
            i.setType("image/*");
            i.addCategory(android.content.Intent.CATEGORY_OPENABLE);
            startActivityForResult(android.content.Intent.createChooser(i, "选择悬浮球图片"), REQ_PICK_ICON);
        } catch (Throwable t) {
            Toast.makeText(this, "没有找到可用的图片选择器", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, android.content.Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_ICON && resultCode == RESULT_OK && data != null && data.getData() != null) {
            saveFloatingIcon(data.getData());
        }
    }

    /** 居中裁方 → 缩到 512 → 裁圆 → 存 files/floating_icon.png */
    private void saveFloatingIcon(android.net.Uri uri) {
        java.io.InputStream in = null;
        try {
            in = getContentResolver().openInputStream(uri);
            android.graphics.Bitmap src = android.graphics.BitmapFactory.decodeStream(in);
            if (src == null) {
                Toast.makeText(this, "这张图片读不出来，换一张试试", Toast.LENGTH_SHORT).show();
                return;
            }
            int size = 512;
            int w = src.getWidth();
            int h = src.getHeight();
            int side = Math.min(w, h);
            android.graphics.Bitmap sq = android.graphics.Bitmap.createBitmap(
                    src, (w - side) / 2, (h - side) / 2, side, side);
            android.graphics.Bitmap scaled = android.graphics.Bitmap.createScaledBitmap(sq, size, size, true);
            android.graphics.Bitmap out = android.graphics.Bitmap.createBitmap(
                    size, size, android.graphics.Bitmap.Config.ARGB_8888);
            android.graphics.Canvas canvas = new android.graphics.Canvas(out);
            android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
            paint.setShader(new android.graphics.BitmapShader(
                    scaled, android.graphics.Shader.TileMode.CLAMP, android.graphics.Shader.TileMode.CLAMP));
            canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint);

            java.io.File f = new java.io.File(getFilesDir(), "floating_icon.png");
            java.io.FileOutputStream fos = new java.io.FileOutputStream(f);
            out.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, fos);
            fos.close();

            if (sq != scaled && !sq.isRecycled()) sq.recycle();
            if (scaled != out && !scaled.isRecycled()) scaled.recycle();
            if (out != null && !out.isRecycled()) out.recycle();
            if (!src.isRecycled()) src.recycle();

            getSharedPreferences(PREFS_NAME, 0).edit()
                    .putBoolean("float_custom_icon", true).commit();
            refreshAppearanceState();
            notifyFloatingChanged();
            Toast.makeText(this, "悬浮球图标已更换，立即生效", Toast.LENGTH_SHORT).show();
        } catch (Throwable t) {
            Toast.makeText(this, "保存失败：" + t.getMessage(), Toast.LENGTH_LONG).show();
        } finally {
            try {
                if (in != null) in.close();
            } catch (Throwable ignored) {
            }
        }
    }

    // ------------------------------------------------------------ 自定义按键注入区块

    private Button keyModCtrlBtn;
    private Button keyModShiftBtn;
    private Button keyModAltBtn;
    private Button keyModGuiBtn;
    private Button keyPickBtn;
    private TextView keyPreview;
    private EditText keyHoldInput;
    private Button[] keyModeBtns;
    private EditText keyRepeatInput;

    private void buildKeyInjectSection(LinearLayout root) {
        LinearLayout.LayoutParams topLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        topLp.topMargin = dp(24);
        root.addView(makeSectionTitle("自定义按键注入"), topLp);

        TextView desc = new TextView(this);
        desc.setText("这里配好的组合键不会自动套用到已有的手势。\n"
                + "绑定规则：上方「功能映射」里把某手势选成「自定义按键注入」时，会把当时配好的组合绑定给该手势。"
                + "之后在这里改键，已绑定的手势继续用原来的键；想让新手势/旧手势换成新键，回到功能映射里重新选一次「自定义按键注入」即可。\n"
                + "修饰键可多选（Ctrl / Shift / Alt / Win），再选一个主键：Ctrl + A 即注入 Ctrl+A；不选修饰键只选主键就是单击该键（如 Enter / Shift）。"
                + "按键经 Shizuku 以真实 USB 键盘设备注入，游戏识别为外接键盘。\n"
                + "下面「试注入」用的是这里当前的配置，只用于现场验证键位，不影响已绑定的手势。");
        desc.setTextSize(13);
        desc.setTextColor(Color.rgb(153, 153, 153));
        LinearLayout.LayoutParams descLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        descLp.bottomMargin = dp(10);
        root.addView(desc, descLp);

        TextView modLabel = new TextView(this);
        modLabel.setText("修饰键（可多选）");
        modLabel.setTextSize(13);
        modLabel.setTextColor(Color.rgb(97, 97, 97));
        LinearLayout.LayoutParams mlLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mlLp.bottomMargin = dp(6);
        root.addView(modLabel, mlLp);

        LinearLayout modRow = new LinearLayout(this);
        modRow.setOrientation(LinearLayout.HORIZONTAL);
        keyModCtrlBtn = new Button(this);
        keyModShiftBtn = new Button(this);
        keyModAltBtn = new Button(this);
        keyModGuiBtn = new Button(this);
        addModButton(modRow, keyModCtrlBtn, "Ctrl", KeyTable.MOD_CTRL, dp(6));
        addModButton(modRow, keyModShiftBtn, "Shift", KeyTable.MOD_SHIFT, dp(6));
        addModButton(modRow, keyModAltBtn, "Alt", KeyTable.MOD_ALT, dp(6));
        addModButton(modRow, keyModGuiBtn, "Win", KeyTable.MOD_GUI, 0);
        root.addView(modRow);

        keyPickBtn = makeActionButton("选择主键", Color.rgb(63, 81, 181), 12);
        root.addView(keyPickBtn);
        keyPickBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showKeyCategoryPicker();
            }
        });

        LinearLayout holdRow = new LinearLayout(this);
        holdRow.setOrientation(LinearLayout.HORIZONTAL);
        holdRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams holdLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        holdLp.topMargin = dp(10);
        holdRow.setLayoutParams(holdLp);

        TextView holdLabel = new TextView(this);
        holdLabel.setText("按住时长");
        holdLabel.setTextSize(13);
        holdLabel.setTextColor(Color.rgb(97, 97, 97));
        LinearLayout.LayoutParams hlLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlLp.rightMargin = dp(8);
        holdRow.addView(holdLabel, hlLp);

        keyHoldInput = new EditText(this);
        keyHoldInput.setTextSize(13);
        keyHoldInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        LinearLayout.LayoutParams inputLp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        holdRow.addView(keyHoldInput, inputLp);

        TextView unit = new TextView(this);
        unit.setText(" 毫秒 ");
        unit.setTextSize(13);
        unit.setTextColor(Color.rgb(97, 97, 97));
        LinearLayout.LayoutParams unitLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        holdRow.addView(unit, unitLp);

        Button saveHold = new Button(this);
        saveHold.setText("保存");
        saveHold.setTextSize(13);
        saveHold.setAllCaps(false);
        saveHold.setBackground(roundedBg(Color.rgb(158, 158, 158), dp(6)));
        saveHold.setTextColor(Color.WHITE);
        LinearLayout.LayoutParams shLp = new LinearLayout.LayoutParams(dp(64), dp(40));
        holdRow.addView(saveHold, shLp);
        saveHold.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int ms;
                try {
                    ms = Integer.parseInt(keyHoldInput.getText().toString().trim());
                } catch (Throwable t) {
                    ms = 120;
                }
                GestureConfig.setKeyInjectHold(GestureSettingsActivity.this, ms);
                refreshKeyInjectUi();
                Toast.makeText(GestureSettingsActivity.this,
                        "按住时长已保存。已绑定的手势需重新选择才会用它", Toast.LENGTH_SHORT).show();
            }
        });
        root.addView(holdRow);

        // 注入方式（单次 / 连点 / 长按 / 按住切换）
        TextView modeLabel = new TextView(this);
        modeLabel.setText("注入方式");
        modeLabel.setTextSize(13);
        modeLabel.setTextColor(Color.rgb(97, 97, 97));
        LinearLayout.LayoutParams modeLblLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        modeLblLp.topMargin = dp(14);
        modeLblLp.bottomMargin = dp(6);
        root.addView(modeLabel, modeLblLp);

        LinearLayout modeRow = new LinearLayout(this);
        modeRow.setOrientation(LinearLayout.HORIZONTAL);
        keyModeBtns = new Button[4];
        String[] modeTexts = { "单次", "连点", "长按", "按住切换" };
        for (int i = 0; i < modeTexts.length; i++) {
            final int mode = i;
            Button b = new Button(this);
            b.setText(modeTexts[i]);
            b.setTextSize(12);
            b.setAllCaps(false);
            b.setTextColor(Color.WHITE);
            b.setPadding(0, 0, 0, 0);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(40), 1f);
            lp.rightMargin = (i == modeTexts.length - 1) ? 0 : dp(6);
            modeRow.addView(b, lp);
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    GestureConfig.setKeyInjectMode(GestureSettingsActivity.this, mode);
                    refreshKeyInjectUi();
                    Toast.makeText(GestureSettingsActivity.this,
                            "注入方式已保存：" + GestureConfig.KMODE_NAMES[mode]
                                    + "。已绑定的手势需重新选择才会用它", Toast.LENGTH_SHORT).show();
                }
            });
            keyModeBtns[i] = b;
        }
        root.addView(modeRow);

        TextView modeDesc = new TextView(this);
        modeDesc.setText("单次＝按一下立即松开；连点＝连续按 N 次；长按＝按住指定毫秒后松开；"
                + "按住切换＝第一次触发按下不松开，再触发一次才松开（适合一直按住的方向键/加速键）。");
        modeDesc.setTextSize(12);
        modeDesc.setTextColor(Color.rgb(153, 153, 153));
        LinearLayout.LayoutParams mdLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mdLp.topMargin = dp(6);
        root.addView(modeDesc, mdLp);

        // 连点次数
        LinearLayout repeatRow = new LinearLayout(this);
        repeatRow.setOrientation(LinearLayout.HORIZONTAL);
        repeatRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams repeatLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        repeatLp.topMargin = dp(10);
        repeatRow.setLayoutParams(repeatLp);

        TextView repeatLabel = new TextView(this);
        repeatLabel.setText("连点次数");
        repeatLabel.setTextSize(13);
        repeatLabel.setTextColor(Color.rgb(97, 97, 97));
        LinearLayout.LayoutParams rlLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlLp.rightMargin = dp(8);
        repeatRow.addView(repeatLabel, rlLp);

        keyRepeatInput = new EditText(this);
        keyRepeatInput.setTextSize(13);
        keyRepeatInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        LinearLayout.LayoutParams riLp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        repeatRow.addView(keyRepeatInput, riLp);

        TextView repeatUnit = new TextView(this);
        repeatUnit.setText(" 次（2~20） ");
        repeatUnit.setTextSize(13);
        repeatUnit.setTextColor(Color.rgb(97, 97, 97));
        repeatRow.addView(repeatUnit, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        Button saveRepeat = new Button(this);
        saveRepeat.setText("保存");
        saveRepeat.setTextSize(13);
        saveRepeat.setAllCaps(false);
        saveRepeat.setBackground(roundedBg(Color.rgb(158, 158, 158), dp(6)));
        saveRepeat.setTextColor(Color.WHITE);
        LinearLayout.LayoutParams srLp = new LinearLayout.LayoutParams(dp(64), dp(40));
        repeatRow.addView(saveRepeat, srLp);
        saveRepeat.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int n;
                try {
                    n = Integer.parseInt(keyRepeatInput.getText().toString().trim());
                } catch (Throwable t) {
                    n = 3;
                }
                GestureConfig.setKeyInjectRepeat(GestureSettingsActivity.this, n);
                refreshKeyInjectUi();
                Toast.makeText(GestureSettingsActivity.this,
                        "连点次数已保存。已绑定的手势需重新选择才会用它", Toast.LENGTH_SHORT).show();
            }
        });
        root.addView(repeatRow);

        keyPreview = new TextView(this);
        keyPreview.setTextSize(14);
        keyPreview.setTypeface(Typeface.DEFAULT_BOLD);
        keyPreview.setTextColor(Color.rgb(121, 85, 72));
        LinearLayout.LayoutParams previewLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        previewLp.topMargin = dp(12);
        previewLp.bottomMargin = dp(4);
        root.addView(keyPreview, previewLp);

        Button tryBtn = makeActionButton("试注入一次（需 Shizuku 已授权）", Color.rgb(76, 175, 80), 8);
        root.addView(tryBtn);
        tryBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                GestureConfig.execute(GestureSettingsActivity.this, GestureConfig.A_KEY_INJECT);
            }
        });

        refreshKeyInjectUi();
    }

    private void addModButton(LinearLayout row, Button b, final String text, final int bit, int rightMargin) {
        b.setText(text);
        b.setTextSize(13);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(42), 1f);
        lp.rightMargin = rightMargin;
        row.addView(b, lp);
        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int mods = GestureConfig.getKeyInjectMods(GestureSettingsActivity.this);
                mods ^= bit;
                GestureConfig.setKeyInjectMods(GestureSettingsActivity.this, mods);
                refreshKeyInjectUi();
                Toast.makeText(GestureSettingsActivity.this,
                        "已保存：" + GestureConfig.getKeyInjectLabel(GestureSettingsActivity.this)
                                + "。已绑定的手势需重新选择才会用它", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void styleModButton(Button b, boolean on) {
        if (b == null) return;
        b.setBackground(roundedBg(on ? Color.rgb(33, 150, 243) : Color.rgb(189, 189, 189), dp(8)));
    }

    private void refreshKeyInjectUi() {
        int mods = GestureConfig.getKeyInjectMods(this);
        styleModButton(keyModCtrlBtn, (mods & KeyTable.MOD_CTRL) != 0);
        styleModButton(keyModShiftBtn, (mods & KeyTable.MOD_SHIFT) != 0);
        styleModButton(keyModAltBtn, (mods & KeyTable.MOD_ALT) != 0);
        styleModButton(keyModGuiBtn, (mods & KeyTable.MOD_GUI) != 0);
        if (keyPickBtn != null) {
            String cur;
            if (GestureConfig.getKeyInjectUsage(this) <= 0 && !GestureConfig.isKeyInjectMouse(this)) {
                cur = "只用修饰键";
            } else {
                cur = GestureConfig.getKeyInjectName(this);
            }
            keyPickBtn.setText("选择主键（当前：" + cur + "）");
        }
        if (keyPreview != null) {
            keyPreview.setText("当前组合：" + GestureConfig.getKeyInjectLabel(this));
        }
        if (keyHoldInput != null) {
            keyHoldInput.setText(String.valueOf(GestureConfig.getKeyInjectHold(this)));
        }
        if (keyRepeatInput != null) {
            keyRepeatInput.setText(String.valueOf(GestureConfig.getKeyInjectRepeat(this)));
        }
        if (keyModeBtns != null) {
            int mode = GestureConfig.getKeyInjectMode(this);
            for (int i = 0; i < keyModeBtns.length; i++) {
                styleModButton(keyModeBtns[i], i == mode);
            }
        }
    }

    private void showKeyCategoryPicker() {
        final String[] items = new String[KeyTable.CATEGORIES.length + 1];
        items[0] = "只用修饰键（不按主键，如单独 Shift）";
        for (int i = 0; i < KeyTable.CATEGORIES.length; i++) {
            items[i + 1] = KeyTable.CATEGORIES[i];
        }
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle("选择主键");
        b.setItems(items, new android.content.DialogInterface.OnClickListener() {
            @Override
            public void onClick(android.content.DialogInterface dialog, int which) {
                if (which == 0) {
                    GestureConfig.setKeyInjectKey(GestureSettingsActivity.this, KeyTable.onlyMods());
                    afterKeyChanged();
                } else {
                    showKeyList(which - 1);
                }
            }
        });
        b.show();
    }

    private void showKeyList(final int category) {
        final KeyTable.Key[] keys = KeyTable.keysOfCategory(category);
        String[] names = new String[keys.length];
        for (int i = 0; i < keys.length; i++) {
            names[i] = keys[i].name;
        }
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle(KeyTable.CATEGORIES[category]);
        b.setItems(names, new android.content.DialogInterface.OnClickListener() {
            @Override
            public void onClick(android.content.DialogInterface dialog, int which) {
                GestureConfig.setKeyInjectKey(GestureSettingsActivity.this, keys[which]);
                afterKeyChanged();
            }
        });
        b.show();
    }

    private void afterKeyChanged() {
        refreshKeyInjectUi();
        // 只刷新按键区块自身；已绑定的手势保持旧组合，不跟着变
        Toast.makeText(this, "已保存。已绑定的手势仍使用原来的组合键，"
                + "要换键请到上方功能映射里重新选择「自定义按键注入」", Toast.LENGTH_LONG).show();
    }

    /**
     * 手势行里「当前功能」的展示文本。
     * 按键注入显示的是这个手势当初绑定的组合键（快照），
     * 之后在按键区块改键不会改到这里，除非重新选择该功能。
     */
    private String gestureRowText(int gesture, int action) {
        if (action == GestureConfig.A_KEY_INJECT) {
            return "自定义按键注入\n注入：" + GestureConfig.getGestureKeyInjectLabel(this, gesture);
        }
        return GestureConfig.actionName(action);
    }

    /** 只刷新手势行的文字，不重建列表，避免列表跳动和滚动位置丢失 */
    private void refreshGestureRowLabels() {
        int count = GestureConfig.gestureCount();
        for (int g = 1; g <= count && g <= gestureRowLabels.size(); g++) {
            TextView tv = gestureRowLabels.get(g - 1);
            if (tv != null) {
                tv.setText(gestureRowText(g, GestureConfig.getAction(this, g)));
            }
        }
    }

    private void buildRows() {
        rowsContainer.removeAllViews();
        final int[] actionIds = GestureConfig.actionIds();
        final String[] actionNames = GestureConfig.actionNames(GestureSettingsActivity.this);
        int count = GestureConfig.gestureCount();
        for (int g = 1; g <= count; g++) {
            final int gesture = g;
            final int current = GestureConfig.getAction(this, gesture);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(roundedBg(Color.rgb(250, 250, 250), dp(8)));
            int pad = dp(10);
            row.setPadding(pad, pad, pad, pad);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rowLp.bottomMargin = dp(6);
            row.setLayoutParams(rowLp);

            TextView name = new TextView(this);
            name.setText(GestureConfig.gestureName(gesture));
            name.setTextSize(15);
            name.setTextColor(Color.rgb(51, 51, 51));
            LinearLayout.LayoutParams nameLp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            row.addView(name, nameLp);

            TextView cur = new TextView(this);
            cur.setText(gestureRowText(g, current));
            cur.setTextSize(13);
            cur.setTextColor(Color.rgb(121, 85, 72));
            LinearLayout.LayoutParams curLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            curLp.rightMargin = dp(8);
            row.addView(cur, curLp);
            gestureRowLabels.add(cur);

            Button choose = new Button(this);
            choose.setText("设置");
            choose.setTextSize(13);
            choose.setAllCaps(false);
            choose.setBackground(roundedBg(Color.rgb(158, 158, 158), dp(6)));
            choose.setTextColor(Color.WHITE);
            LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(dp(56), dp(36));
            row.addView(choose, btnLp);

            final TextView curRef = cur;
            choose.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    AlertDialog.Builder builder = new AlertDialog.Builder(GestureSettingsActivity.this);
                    builder.setTitle(GestureConfig.gestureName(gesture) + "  →  选择功能");
                    builder.setItems(actionNames, new android.content.DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(android.content.DialogInterface dialog, int which) {
                            int action = actionIds[which];
                            GestureConfig.setAction(GestureSettingsActivity.this, gesture, action);
                            curRef.setText(gestureRowText(gesture, action));
                            if (action == GestureConfig.A_FORCE_QUIT
                                    || action == GestureConfig.A_BACK
                                    || action == GestureConfig.A_HOME
                                    || action == GestureConfig.A_RECENTS
                                    || action == GestureConfig.A_NOTIFICATIONS
                                    || action == GestureConfig.A_QUICK_SETTINGS) {
                                if (!AccessibilityBridge.isRunning()) {
                                    Toast.makeText(GestureSettingsActivity.this,
                                            "该功能需要无障碍服务，请先在系统设置中开启本应用的无障碍权限",
                                            Toast.LENGTH_LONG).show();
                                }
                            } else if (action == GestureConfig.A_KEY_INJECT) {
                                if (android.os.Build.VERSION.SDK_INT < 30 || !ShiftBridge.isArm64()) {
                                    Toast.makeText(GestureSettingsActivity.this,
                                            "按键注入需要 Android 12 及以上且 arm64 设备",
                                            Toast.LENGTH_LONG).show();
                                } else if (!ShiftBridge.isShizukuAlive()) {
                                    Toast.makeText(GestureSettingsActivity.this,
                                            "按键注入需要 Shizuku，请先安装并启动 Shizuku 服务",
                                            Toast.LENGTH_LONG).show();
                                } else if (!ShiftBridge.hasShizukuPermission()) {
                                    Toast.makeText(GestureSettingsActivity.this,
                                            "按键注入需要 Shizuku 授权，请点击页面下方「授权 Shizuku」",
                                            Toast.LENGTH_LONG).show();
                                }
                            } else if (action == GestureConfig.A_TAPS_4) {
                                if (!AccessibilityBridge.isRunning()) {
                                    Toast.makeText(GestureSettingsActivity.this,
                                            "四位置连按需要无障碍服务，请在系统设置→无障碍中开启“言午的工具助手”",
                                            Toast.LENGTH_LONG).show();
                                } else if (GestureConfig.getTap4Points(GestureSettingsActivity.this) == null) {
                                    Toast.makeText(GestureSettingsActivity.this,
                                            "请先在本页下方配置 4 个按压位置与时长", Toast.LENGTH_LONG).show();
                                }
                            } else if (action == GestureConfig.A_KILL_APP) {
                                if (android.os.Build.VERSION.SDK_INT < 30) {
                                    Toast.makeText(GestureSettingsActivity.this,
                                            "中断应用需要 Android 12 及以上", Toast.LENGTH_LONG).show();
                                } else if (!ShiftBridge.isShizukuAlive()) {
                                    Toast.makeText(GestureSettingsActivity.this,
                                            "中断应用需要 Shizuku，请先安装并启动 Shizuku 服务",
                                            Toast.LENGTH_LONG).show();
                                } else if (!ShiftBridge.hasShizukuPermission()) {
                                    Toast.makeText(GestureSettingsActivity.this,
                                            "中断应用需要 Shizuku 授权，请点击页面下方“授权 Shizuku”",
                                            Toast.LENGTH_LONG).show();
                                } else if (GestureConfig.getKillTargets(GestureSettingsActivity.this).isEmpty()) {
                                    Toast.makeText(GestureSettingsActivity.this,
                                            "请先在本页选择要中断的目标应用", Toast.LENGTH_LONG).show();
                                }
                            }
                            dialog.dismiss();
                        }
                    });
                    builder.show();
                }
            });
            rowsContainer.addView(row);
        }
    }

    private GradientDrawable roundedBg(int color, int radiusPx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.RECTANGLE);
        gd.setColor(color);
        gd.setCornerRadius(radiusPx);
        return gd;
    }

    // ------------------------------------------------------------ 倒计时执行区块

    private Button delayEnabledBtn;
    private Button delayNowBtn;
    private TextView delayTargetView;
    private EditText delaySecondsInput;

    private void buildDelaySection(final LinearLayout root) {
        LinearLayout.LayoutParams topLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        topLp.topMargin = dp(24);
        root.addView(makeSectionTitle("倒计时执行"), topLp);

        TextView desc = new TextView(this);
        desc.setText("开启后，悬浮窗任意手势（单击/双击/长按）不再直接执行映射功能，而是启动倒计时；倒计时结束后自动执行所选功能。\n开启“触发时立即执行”后，手势触发会先执行一次目标功能，倒计时结束再执行一次。\n倒计时进行中再触发一次手势可取消。");
        desc.setTextSize(13);
        desc.setTextColor(Color.rgb(153, 153, 153));
        LinearLayout.LayoutParams descLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        descLp.bottomMargin = dp(10);
        root.addView(desc, descLp);

        // 启用开关
        delayEnabledBtn = new Button(this);
        delayEnabledBtn.setTextSize(14);
        delayEnabledBtn.setAllCaps(false);
        delayEnabledBtn.setTextColor(Color.WHITE);
        LinearLayout.LayoutParams enLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        enLp.bottomMargin = dp(8);
        root.addView(delayEnabledBtn, enLp);
        delayEnabledBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean now = !GestureConfig.isDelayEnabled(GestureSettingsActivity.this);
                GestureConfig.setDelayEnabled(GestureSettingsActivity.this, now);
                refreshDelayUi();
                Toast.makeText(GestureSettingsActivity.this,
                        now ? "倒计时执行已开启" : "倒计时执行已关闭", Toast.LENGTH_SHORT).show();
            }
        });

        // 触发时立即执行开关
        delayNowBtn = new Button(this);
        delayNowBtn.setTextSize(14);
        delayNowBtn.setAllCaps(false);
        delayNowBtn.setTextColor(Color.WHITE);
        LinearLayout.LayoutParams dnLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        dnLp.bottomMargin = dp(8);
        root.addView(delayNowBtn, dnLp);
        delayNowBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean now = !GestureConfig.isDelayExecuteNow(GestureSettingsActivity.this);
                GestureConfig.setDelayExecuteNow(GestureSettingsActivity.this, now);
                refreshDelayUi();
                Toast.makeText(GestureSettingsActivity.this,
                        now ? "已开启：触发时立即执行一次，倒计时结束再执行一次"
                                : "已关闭：仅在倒计时结束后执行一次", Toast.LENGTH_SHORT).show();
            }
        });

        // 目标功能
        delayTargetView = new TextView(this);
        delayTargetView.setTextSize(14);
        delayTargetView.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams dtLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dtLp.bottomMargin = dp(8);
        root.addView(delayTargetView, dtLp);

        Button pickTarget = new Button(this);
        pickTarget.setText("选择倒计时结束后执行的功能");
        pickTarget.setTextSize(14);
        pickTarget.setAllCaps(false);
        pickTarget.setBackground(roundedBg(Color.rgb(0, 150, 136), dp(10)));
        pickTarget.setTextColor(Color.WHITE);
        LinearLayout.LayoutParams ptLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        ptLp.bottomMargin = dp(8);
        root.addView(pickTarget, ptLp);
        pickTarget.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                final int[] actionIds = GestureConfig.actionIds();
                final String[] actionNames = GestureConfig.actionNames(GestureSettingsActivity.this);
                AlertDialog.Builder builder = new AlertDialog.Builder(GestureSettingsActivity.this);
                builder.setTitle("选择倒计时结束后执行的功能");
                builder.setItems(actionNames, new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        GestureConfig.setDelayTarget(GestureSettingsActivity.this, actionIds[which]);
                        refreshDelayUi();
                        dialog.dismiss();
                    }
                });
                builder.show();
            }
        });

        // 倒计时秒数
        LinearLayout secRow = new LinearLayout(this);
        secRow.setOrientation(LinearLayout.HORIZONTAL);
        secRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView secLab = new TextView(this);
        secLab.setText("倒计时秒数  ");
        secLab.setTextSize(14);
        secLab.setTextColor(Color.rgb(33, 33, 33));
        secRow.addView(secLab);
        delaySecondsInput = new EditText(this);
        delaySecondsInput.setSingleLine(true);
        delaySecondsInput.setTextSize(13);
        delaySecondsInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        LinearLayout.LayoutParams seLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        secRow.addView(delaySecondsInput, seLp);
        LinearLayout.LayoutParams secRowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        secRowLp.bottomMargin = dp(8);
        root.addView(secRow, secRowLp);
        delaySecondsInput.setText(String.valueOf(GestureConfig.getDelaySeconds(this)));

        Button save = new Button(this);
        save.setText("保存倒计时设置");
        save.setTextSize(14);
        save.setAllCaps(false);
        save.setBackground(roundedBg(Color.rgb(76, 175, 80), dp(10)));
        save.setTextColor(Color.WHITE);
        LinearLayout.LayoutParams svLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        root.addView(save, svLp);
        save.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    int sec = Integer.parseInt(delaySecondsInput.getText().toString().trim());
                    if (sec < 1) sec = 1;
                    GestureConfig.setDelaySeconds(GestureSettingsActivity.this, sec);
                    refreshDelayUi();
                    Toast.makeText(GestureSettingsActivity.this, "倒计时设置已保存", Toast.LENGTH_SHORT).show();
                } catch (NumberFormatException e) {
                    Toast.makeText(GestureSettingsActivity.this, "请输入有效的秒数数字", Toast.LENGTH_SHORT).show();
                }
            }
        });

        refreshDelayUi();
    }

    private void refreshDelayUi() {
        if (delayEnabledBtn == null) return;
        boolean on = GestureConfig.isDelayEnabled(this);
        delayEnabledBtn.setText(on ? "倒计时执行：已开启" : "倒计时执行：已关闭");
        delayEnabledBtn.setBackground(roundedBg(on ? Color.rgb(76, 175, 80) : Color.rgb(158, 158, 158), dp(10)));
        boolean now = GestureConfig.isDelayExecuteNow(this);
        delayNowBtn.setText(now ? "触发时立即执行：已开启（点击执行一次，倒计时结束再执行一次）"
                : "触发时立即执行：已关闭（仅倒计时结束执行一次）");
        delayNowBtn.setBackground(roundedBg(now ? Color.rgb(255, 152, 0) : Color.rgb(158, 158, 158), dp(10)));
        int target = GestureConfig.getDelayTarget(this);
        delayTargetView.setText("倒计时结束后执行：「" + GestureConfig.actionName(target) + "」");
        delayTargetView.setTextColor(Color.rgb(76, 175, 80));
        delaySecondsInput.setText(String.valueOf(GestureConfig.getDelaySeconds(this)));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    // 供 Context.startActivity 使用
    @SuppressWarnings("unused")
    public static void open(Context context) {
        android.content.Intent i = new android.content.Intent(context, GestureSettingsActivity.class);
        i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(i);
    }
}
