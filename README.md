# 智牛 HOME (GSLauncher)

包名：`top.loafman.GSLauncher`
智牛英语学习机的专用 HOME 壳。桌面只提供智牛英语入口，并保留管理员维护通道。

| 层级 | 手段 | 状态 |
|---|---|---|
| 1. 拦截 Home 键 | Manifest 注册 `CATEGORY_HOME`，成为系统默认桌面 | ✅ 已实现 |
| 2. 全屏 + 按键拦截 | 沉浸式隐藏状态栏/导航栏、常亮、吞掉返回键与最近任务键 | ✅ 已实现 |
| 3. DeviceOwner + LockTask | DeviceAdminReceiver + `startLockTask()`，系统级固定 | ✅ 代码就绪，需 adb 激活 |
| 4. 看门狗保活 | 无障碍服务监听窗口切换，非授权应用抢占前台立即弹回桌面 | ✅ 已实现，需开无障碍 |

## 管理员通道（默认 PIN：123456）

**入口：2 秒内连点桌面上方时钟 5 次** → 输入 PIN → 进入管理面板。

- 解除固定并停止守护（维护模式）
- 恢复锁定守护
- 打开系统设置 / 更换默认桌面（临时放行，回桌面自动收回）
- 修改 PIN（至少 4 位，存于本地 SharedPreferences）

## 无障碍守护（可选）

`KioskAccessibilityService` 只监听 `typeWindowStateChanged`、不读取屏幕内容：

- 通知栏/快捷设置被下拉 → `GLOBAL_ACTION_BACK` 自动收起
- 非授权"可启动应用"抢占前台 → `GLOBAL_ACTION_HOME` 弹回桌面（本应用即 HOME）
- 放行规则：从桌面网格点开的应用临时放行，按 Home 回桌面即收回；IME/系统对话框不受影响

当前 HOME 不会自动尝试启用 Dhizuku。需要守护时可通过 ADB 开启：

```bash
# 启用无障碍守护
adb shell settings put secure enabled_accessibility_services top.loafman.GSLauncher/top.loafman.GSLauncher.KioskAccessibilityService
adb shell settings put secure accessibility_enabled 1
```

## 功能
- 大号时钟 + 中文日期（每秒刷新）
- 智牛英语单一入口（`com.gszx.smartword.phone`）
- 时钟连点 PIN 管理员入口
- 沉浸式全屏 + 屏幕常亮；返回键/最近任务键被拦截
- DeviceOwner 模式下自动进入完全锁定（白名单外无法逃逸）

## 构建与安装

用 Android Studio 打开工程根目录直接 Run，或命令行（首次会由 Gradle Wrapper 自动下载 Gradle 9.3.1）：

```bash
# macOS / Linux
./gradlew assembleDebug

# Windows PowerShell
.\gradlew.bat assembleDebug

adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## ADB 激活 HOME

桌面不再提供激活提示或设置按钮。安装后用 ADB 将它指定为默认 HOME：

```bash
# 安装已签名 release APK
adb install -r app/build/outputs/apk/release/app-release.apk

# 设为默认 HOME
adb shell cmd package set-home-activity top.loafman.GSLauncher/top.loafman.GSLauncher.MainActivity

# 可选：立即回到 HOME 验证
adb shell am start -a android.intent.action.MAIN -c android.intent.category.HOME
```

验证 HOME 解析结果：

```bash
adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME
```

预期输出：`top.loafman.GSLauncher/.MainActivity`。

## DeviceOwner（可选）

进入完全 LockTask 固定模式时，设备必须尚未配置 DeviceOwner：

```bash
adb shell dpm set-device-owner top.loafman.GSLauncher/.KioskAdminReceiver
```

激活后重新打开桌面即自动 `startLockTask()`。

**调试解除**：

```bash
# 解除固定（DeviceOwner 下运行）
adb shell am force-stop top.loafman.GSLauncher
# 彻底移除 DeviceOwner（恢复出厂前的唯一干净解法）
adb shell dpm clear-device-owner top.loafman.GSLauncher
```

## 备注
- `applicationId` 含大写 `GSLauncher`（按需求保留）。本地安装/adb 均正常，但 Google Play 要求包名全小写，如需上架需改。
- 未 root 的普通应用无法 100% 拦截最近任务键；只有层级 3（DeviceOwner + LockTask）才是系统级强管控。
