# 霜落 · Frostfall

作者：**羽澜** · 协议：**GPL-3.0** · 编译时间：2026-11-22

一个 LSPosed 模块：在锁屏与桌面叠加一层自定义图片的飘雪。

- 锁屏：雪花位于最上层，盖住时钟、通知与图标。
- 桌面：雪花位于壁纸之上、应用图标与小组件之下，翻页时不会遮住图标。
- UI 基于 [Miuix](https://github.com/compose-miuix-ui/miuix)（HyperOS 风格 Compose 组件库，Apache-2.0）。

## 功能

| 分组 | 说明 |
| --- | --- |
| 图片 | 相册多选，最多同时混用 16 张；自定义图片与内置极简雪晶共存，任何时候都保留雪花 |
| 数量 | 20–80 片，默认 44，实时生效 |
| 大小 | 屏幕短边的 2.4%–6.6% 随机，再乘 0.4–2.5 倍率 |
| 速度 | 屏高的 4.5%–8.0%/秒随机，再乘 0.2–3.0 倍率 |
| 不透明度 / 自转 / 翻转 | 每片独立透明度、旋转与横向翻转 |
| 倾斜 | 随机（每片左右方向与斜切量随机，撞边回弹）、固定（统一角度）、陀螺仪（跟随重力方向，可反转、灵敏度可调） |
| 帧率 | 60 / 90 / 120 快捷按钮 + 30–144 滑动条；绘制端按目标帧率节流，桌面同时申请对应刷新率 |
| 底部 | 最后 16% 屏高逐级模糊并渐隐，落到边缘前先化开 |
| 生效 | 可选 root 结束桌面 / SystemUI 进程，让 Hook 立即重载 |

## 更新检测

关于页 →「更新日志 / 检查更新」进入更新页，填一个更新源即可检查、下载并直接拉起安装器。

支持两种源，填哪个都行：

1. 自己仓库里的 `update.json`（示例见 [`docs/update.json`](docs/update.json)）：

```json
{
  "versionCode": 121,
  "versionName": "2.5.0",
  "apkUrl": "https://example.com/Frostfall-2.5.0.apk",
  "notes": "本次更新内容",
  "publishedAt": "2026-11-22"
}
```

2. GitHub Release 接口：`https://api.github.com/repos/<owner>/<repo>/releases/latest`，取 `tag_name` 与第一个 APK 附件。

也可以把默认地址编进包里，省得每台设备手填：

```bash
./gradlew assembleFullRelease -PupdateUrl=https://raw.githubusercontent.com/cuvyifu-ux/Frostfall/main/update.json
```

安装走系统安装器（`REQUEST_INSTALL_PACKAGES` + FileProvider 临时授权），模块不申请任何静默安装能力。

## 安装

1. 安装 APK，在 LSPosed 中启用「霜落」。
2. 作用域勾选：
   - `com.android.systemui`（锁屏）
   - `com.miui.home`（HyperOS / MIUI 桌面）
   - `com.bbk.launcher2`（OrangeOS / OriginOS 桌面）
   - 其他 Launcher3 系桌面：`com.android.launcher3` / `com.android.launcher`
3. 重启 SystemUI 或重启手机。之后打开模块调整参数即可实时下发，通常无需再重启。

## 实现要点

- **跨进程配置**：配置与图片通过模块内的只读 `ContentProvider`（`content://com.frostfall.snow.provider/...`）暴露，避开 `/data/data` 的 SELinux 限制；写入后 `notifyChange`，宿主通过 `ContentObserver` 即时刷新，不需要反复重启。
- **锁屏层**：只挂一张全屏雪层到 `NotificationShadeWindowView` / `ShadeWindowView`；类名不匹配时从 `StatusBarWindowView` 里按类名和屏幕尺寸找全屏子容器。锁屏常显，解锁后只在通知面板展开时显示，通知面板收起 80ms 内收回；heads-up 不算展开，不会把整屏雪带出来。不再单独往状态栏挂层，解锁后状态栏不会残留雪。
- **桌面层**：Hook 默认 HOME Activity 的 `onResume`，把 `SnowView` 插到 `DecorView` 索引 0，因此位于壁纸窗口之上、桌面内容之下。
- **帧率**：`Choreographer` 逐帧回调 + 目标帧率节流；桌面通过 `Window.setFrameRate` 申请固定刷新率；锁屏以节流为准。
- **陀螺仪**：读取 `TYPE_GRAVITY`（缺失时退化为加速度计），把重力向量换算成屏幕坐标下的下方；横屏时按重力在 x 轴的分量取方向，避免出现“横过来往上飘”。
- **只保留一层**：锁屏或桌面进入后台时桌面层会收起（`KeyguardManager` + HOME 的 resumed 状态），SystemUI 进程内也只允许一张雪层，避免壁纸与状态栏两套动画不同步；不再用窗口焦点判断，避免退出应用时先亮后灭。
- **不闪正面**：撞到左右边界时只有横向速度仍朝墙内才反转斜切量，并用 0.1s 缓动过渡；底部模糊在相邻档位之间交叉淡化，不会硬切成正面或另一张糊图。
- **稳定性**：所有 Hook 与绘制均包裹异常，宿主进程不会因为雪花层崩溃；视图不参与点击、无障碍与焦点。

## 构建

固定工具链（与 Miuix 的发布环境一致）：

- JDK 21
- Gradle 9.7.1
- AGP 9.4.1
- Kotlin 2.4.20 + Compose Compiler 2.4.20
- compileSdk 37 / minSdk 26 / targetSdk 36

```bash
./gradlew assembleDebug
# 产物：app/build/outputs/apk/debug/app-debug.apk
```

## 目录

```
app/src/main/java/com/frostfall/snow/
├── data/       配置模型、模块侧存储、Hook 侧读取
├── provider/   只读 ContentProvider（配置 + 图片 FD）
├── overlay/    雪花视图与素材解码（预览与注入共用）
├── hook/       SystemUI / 桌面注入入口
├── ui/         Miuix 设置界面
└── util/       root 辅助（重启桌面 / SystemUI）
```

## 说明与边界

- 已适配 HyperOS / MIUI、ColorOS、OrangeOS / OriginOS，锁屏仍走通用类名；极个别 ROM 若更换锁屏根容器，需要补充类名，`WindowManagerGlobal` 兜底可覆盖大部分情况。
- 自定义图片按文件复制进模块私有目录并由 Provider 以文件描述符提供，卸载模块会一并清除。
- “重启桌面 / SystemUI”依赖 root；没有 root 时按钮禁用，其余参数仍可实时生效。
- 本项目未复制 Miuix、7KIMISU 等项目的代码；仅参考了它们“宿主进程重载后生效”的工程做法与 HyperOS 视觉规范。

## 开源

- 协议：GPL-3.0，见 [LICENSE](LICENSE)。
- 签名材料不进仓库：在 `local.properties` 里配 `frostfall.storeFile` / `frostfall.storePassword` / `frostfall.keyAlias` / `frostfall.keyPassword`；不配也能构建，release 会退回 debug 签名。
- `keystore/`、`dist/`、`local.properties` 已在 `.gitignore` 中排除。
- 第三方：Miuix（Apache-2.0）；主题页预览卡的形态参考了 KernelSU（GPL-3.0）的 `ThemePreviewCardMiuix`，未复制其代码。

## 许可

GPL-3.0。Miuix 版权归 compose-miuix-ui 作者所有。
