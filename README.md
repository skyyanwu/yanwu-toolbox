# 言午的工具助手（yanwu-toolbox）

一个安卓悬浮球工具：点一下开关 VPN，拖一下换位置，配好手势就能返回、回桌面、大退清后台，
还可以借 Shizuku 把按键当**真实 USB 键盘**打进系统里——游戏会把它认成外接键盘。

包名 `com.example.networktoggler`，当前版本 **1.7.14**（versionCode 35），
minSdk 21 / targetSdk 33，只带 `arm64-v8a`，**不需要 root**。

> 版本沿革：从最早的 1.7.5 到现在这个 1.7.14，每个版本都是本人自己写的——1.7.5 同样是本项目的早期版本，
> 不是别人的包。本仓库收录的是**全部新增/重写的 Java 源码**、虚拟键盘的 native 源码，以及成品 APK。

## 功能

**悬浮球**
- 单击 / 双击 / 长按三种手势，各自可映射到不同功能（共 13 个动作）
- 拖动换位置，松手自动吸边；尺寸 36–100dp、透明度 0–100 可调、底色可换
- **自定义图标**：设置页选一张图，自动居中裁方 → 裁圆 → 存进应用内部，悬浮球即刻变成这张图
- **VPN 断网图标开关**：VPN 运行时是否强制显示红色「断网」，可关掉保持自己的图标

**手势可映射的动作**
| 动作 | 说明 |
|---|---|
| 无操作 | — |
| 开关 VPN | 启动/停止内置 VPN 服务 |
| 一键大退（清后台） | 借无障碍点掉最近任务 |
| 屏蔽/恢复键盘 | 切换软键盘显示 |
| 打开主界面 | 回到本应用 |
| 返回键 / 回到桌面 / 最近任务 | 系统导航 |
| 下拉通知栏 / 快捷设置 | 展开面板 |
| 自定义按键注入 | 见下节，走 Shizuku + uhid |
| 四位置连按（无障碍） | 按序点四个固定位置 |
| 中断应用（Shizuku） | 直接 kill 掉指定包 |

**自定义按键注入（核心玩法）**
- 修饰键可多选（Ctrl / Shift / Alt / Win），再选一个主键，也可只用修饰键（比如单独 Shift）
- 四种**注入方式**：
  - `单次`：按一下立即松开
  - `连点`：连续按 N 次（2–20）
  - `长按`：按住指定毫秒后松开（30–5000ms，可超过系统单条命令的 2s 上限）
  - `按住切换`：第一次触发只按下不松，再触发一次才松开——适合方向键、加速键这类要一直按住的操作
- **绑定冻结**：把某手势选成「自定义按键注入」时，会把当时这套配置冻给该手势；
  之后再改键不影响已绑定的手势，要换键就回到功能映射里重选一次
- 注入走 uhid 物理设备（Virtual Keyboard `0x1234:0x5678` / Virtual Mouse `0x1234:0x5679`），
  设备常驻不反复插拔，游戏内的键位识别稳定

**其他**
- 倒计时执行：设定秒数后自动触发，可选「立即执行」
- 内置 Shizuku 安装包与三步引导（装 Shizuku → 启动服务 → 授权），首次使用不必自己找 APK

## 目录

```
java_src/                     全部新增/重写的 Java 源码
  GestureConfig.java          动作注册表、手势映射、按键快照与四种注入方式
  GestureSettingsActivity.java 设置页（功能映射 / 按键注入 / 悬浮窗外观 / Shizuku）
  FloatingButtonService.java  悬浮窗服务：手势判定、拖动吸边、图标与断网外观
  ShiftBridge.java            与 vkbd 进程的管道通信（单条 / 批量命令）
  KeyTable.java               主键表（分类、HID usage、鼠标键）
  TapRecorderOverlay.java     四位置连按的录制浮层
  AccessibilityBridge.java    无障碍点击/返回等
  ShizukuSetup.java / ShizukuFileProvider.java  Shizuku 安装与授权引导
  OpenGestureSettingsListener.java  从主界面跳设置页
native/vkbd2.c                虚拟键盘/鼠标（uhid），逐行文本协议
apk/工具助手1.7.14.apk         成品安装包
```

## 虚拟键盘协议（native/vkbd2.c）

stdin 逐行读，逗号分隔，每行最长 63 字节；启动后先打印 `READY`，每条命令处理完回 `OK`。

```
K,<mods>,<hold_ms>,<usage>[,<usage>...]   短按组合键，hold 毫秒后自动释放
D,<mods>,<usage>[,<usage>...]             按下不释放，等 U
U                                         释放键盘 + 鼠标全部按键
M,<btn>,<hold_ms>                         鼠标按键（1=左 2=右 4=中），hold 后释放
B,<btn>                                   鼠标按键按下不释放，等 U（按住切换用）
H                                         心跳
```

`<mods>` 位掩码：`1`=左Ctrl `2`=左Shift `4`=左Alt `8`=左GUI。
`<usage>` 是 USB HID Keyboard usage id（`0x04`=A … `0x65`=应用键）。

## 构建

本仓库只含源码，不含完整的 apktool 工程与签名密钥。要从 1.7.5 基线包装配出当前版本：

1. 用 apktool 反编译 1.7.5 基线包（也是本项目的早期版本）得到 `decoded/`
2. 编译 Java（classpath 为 android.jar + 存根 + Shizuku 三个 jar）：
   ```bash
   javac -source 8 -target 8 -encoding UTF-8 -classpath \
     "tools/android.jar:stubs_out:shizuku_lib/api_x/classes.jar:shizuku_lib/provider_x/classes.jar:shizuku_lib/aidl_x/classes.jar" \
     -d classes_out java_src/*.java
   ```
3. d8 合并成单个 dex：
   ```bash
   d8 --min-api 21 --lib tools/android.jar --output dex_out $(find classes_out -name '*.class') \
     shizuku_lib/api_x/classes.jar shizuku_lib/provider_x/classes.jar shizuku_lib/aidl_x/classes.jar
   ```
4. `apktool b decoded -o unsigned.apk`，再把 d8 产物作为 `classes4.dex` 塞进 APK
5. `zipalign -f 4` → `apksigner sign`（v1+v2+v3）

native 部分（NDK r27c）：
```bash
aarch64-linux-android21-clang -O2 -fPIE -pie -Wl,-z,max-page-size=16384 \
  -o libvkbd.so native/vkbd2.c
```
产物要放进 `decoded/lib/arm64-v8a/libvkbd.so`（Java 侧按这个名字启动）。

## 说明

- 只支持 `arm64-v8a`，需要 Android 8.0+；Shizuku 相关功能需要已激活的 Shizuku 服务
- 仓库不含签名密钥，自行编译的包请用你自己的 keystore 签名
- 本项目从 1.7.5 到 1.7.14 全部为作者本人开发，版权归作者所有；代码以 MIT 协议开源