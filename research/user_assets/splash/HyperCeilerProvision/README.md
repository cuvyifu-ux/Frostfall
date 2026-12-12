# HyperCeiler Provision 预览（1.4）

按 HyperCeiler 上游 `library/provision` 模块直接取源码编译的开屏动画 + 新手引导预览包。
不重画资源：布局、矢量、尺寸、文案、AGSL 着色器全部是仓库里的原文件。

- 上游：<https://github.com/ReChronoRain/HyperCeiler>（AGPL-3.0），本地浅克隆在 `/home/user/hc`
- 包名：`com.sevtinge.hyperceiler.provision`
- minSdk 31 / targetSdk 35，启动页 `ui.StartupActivity`，第二页 `ui.GuideActivity`

## 一、原样取用的上游文件

| 类型 | 路径 |
| --- | --- |
| 渲染 | `provision/renderengine/GlowPainter.java`、`GlowController.java`、`RenderViewLayout.java` |
| 控件 | `provision/widget/PermissionItemView.java` |
| 着色器 | `res/raw/glow.glsl` |
| 布局 | `provision_startup_layout.xml`、`provision_terms_and_statement_layout.xml`、`provision_permission_layout.xml`、`provision_permission_list_item_view.xml`、`provision_congratulation_layout.xml`、`provision_lyt_title_layout.xml` |
| 资源 | `res/drawable/*`、`res/values/{colors,dimens,strings,drawables,arrays,attrs,styles}.xml`、`res/values-zh-rCN/strings.xml` |

动画时序也照 `provision/utils/AnimHelper.java` 的数值走（Folme 那几行换成平台动画器，参数不变）：

- Logo：`scale 0.5 → 0.95`（sinOut 440ms）→ `1.0`（cubicOut 700ms），`alpha 0 → 1` 延迟 60ms
- 按钮：`alpha 0、scale 0.9 → 1`（cubicOut 450ms），延迟 1340ms

开屏的视图逻辑照 `fragment/StartupFragment.java`：`RenderViewLayout.attachView(纯黑 View, 0.2f)` →
`GlowController` 每 16ms 推进 `uTime`（0~120s 往返）→ `RenderEffect.createShaderEffect` 设到子视图上；
获得焦点后 `setCircleYOffsetWithView(字标容器, render_layout)` 把光圈对到字标中心，再跑入场动画。

## 二、为能离线编译而新增的东西（不是二创资源）

上游是 Gradle 工程，依赖 `fan.miuix:*`（MIUI 框架 AAR，托管在 GitHub Packages，需 token）与
compileSdk 37。本机没有这些依赖，因此：

1. `values/compat.xml`：补 `miuix_theme_*` / `miuix_appcompat_*` / `miuix_default_color_*`
   等被上游资源引用的同名 dimen/color，值按 MIUI 量级给（26dp 边距、16dp 圆角、14sp 次级字号）。
2. `values/themes_host.xml`：上游 `themes.xml` 依赖 `Theme.AppCompat` 与 `preferenceItemPaddingEnd`
   等 miuix 属性，这里按 `ProvisionTheme` 关键项另写一份等名主题。
3. `values/strings_host.xml`：只加应用名。
4. `drawable/miuix_appcompat_primary_btn_bg_light.xml`：上游 `values/drawables.xml` 把它映射成
   `provision_congratulation_btn_background`，用一个同色圆角 shape 顶上。
5. `common/log/ModuleLog.java`：上游同包类会拉起一整套日志设施，这里只保留同签名的 `d/i/w/e` 以便
   `GlowPainter` 原样编译。
6. `ui/`：宿主 Activity（上游是 Fragment + `fan.appcompat` 的 Activity，无法直接跑）、`PageAnim`
   与 `util/{CrashLog,ErrorScreen}`。
7. 删掉了 `provision_get_md_failed` 这一条字符串（aapt2 对它里面的 `%URL%` 报
   "multiple substitutions"，本包也不含 markdown 页面，未使用）。

## 三、构建

```bash
./build.sh        # aapt2 -> javac -> d8 -> zipalign -> apksigner
```

依赖：`/home/user/sdk`（platforms/android-35、build-tools/35.0.0）、
`/home/user/sdk/libs/annotation-jvm.jar`（androidx.annotation 1.10.0）、JDK 17。
产物：`HyperCeilerProvision-1.4.apk`，自签名 `build/preview.keystore`（口令 `android`）。

## 四、崩溃兜底

- `GlowPainter`/`RuntimeShader` 在该设备上初始化失败 → 打日志并把渲染层换成同名色渐变
  `host_glow_fallback`，Logo/按钮动画照常播。
- 其余任何异常 → `util/ErrorScreen` 把堆栈画在屏幕上（黑底红字），同时写
  `Android/data/com.sevtinge.hyperceiler.provision/files/crash-*.txt`。

## 五、修复记录

1.0 → 1.1：`guide_page_basic` 里三个 `PermissionItemView` 直接用了 `item_icon` 这个 id，而
`PermissionItemView` 自己的子布局里也有 `item_icon`，`findViewById` 会先返回自身（id 相同），
再被强转成 `ImageView` → `ClassCastException` → `InflateException`。行 id 已改为 `row_*`。

## 六、引导流程

协议与声明（`provision_terms_and_statement_layout`：正文按 `provision_terms_of_use_label_use_network_china` 的
annotation 把《用户协议》《隐私政策》染成 `#0d84ff`，勾选「我已仔细阅读并同意上述条款」后才能点「同意并继续」）
→ 权限设置 → 基础设置 → 设置完毕。

## 七、Miuix 观感

`fan.miuix:*` 的 AAR 只在 GitHub Packages 发布，匿名访问返回 401，本机拿不到，因此没有直接引用
`miuix.checkbox.CheckBox` 这类组件，而是按 Miuix 的度量补了一套等效外观：

- 勾选框：22dp 方块、6dp 圆角、未选白底 1.2dp `#26000000` 描边、选中 `#3482FF` 实底 + 白色 2dp 对勾
  （`drawable/miuix_checkbox{,_on,_off}.xml`），通过 `setButtonDrawable` 套到平台 CheckBox 上并清掉
  Material 主题默认 tint。
- 主按钮：48dp 高、24dp 圆角，可用 `#3482FF`、禁用 `#E6E6E6` 配 `#66000000` 文字（`drawable/miuix_btn_primary.xml`
  + `color/miuix_btn_text.xml`）。
- 卡片、列表项仍用上游 `provision_list_item_background`（16dp 圆角 + `miuix_theme_radius_common`）。

## 八、已知边界

- `MiuiBlurUtils` 的磨砂分支没带（非 MIUI 上也没这个类），走的是上游的 `provision_*_lite` 静态图路径。
- `provision_terms_and_statement_layout.xml` 里的 `androidx.core.widget.NestedScrollView` 换成了平台
  `ScrollView`（不引入 androidx.core）；其余节点、间距、`?attr/preferenceItemPadding*` 未动，属性与主题项在
  `compat.xml` / `themes_host.xml` 里补齐。
- 「基础设置」页在上游是由 Preference 动态构建的，这里复用同一个 `PermissionItemView` 承载
  `provision_basic_settings_*` 同名文案。
- 没有真机验证条件（本机无 KVM），只做了编译、签名、资源与 dex 静态校验。
