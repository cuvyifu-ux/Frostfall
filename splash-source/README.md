# 开屏光幕来源

“西米露”（Cemiuiler）旧仓库里没有启动光幕实现；同一开发者的后继项目 HyperCeiler 在 provision 模块中保留了这套启动光幕：

- https://github.com/ReChronoRain/HyperCeiler
- `library/provision/src/main/java/com/sevtinge/hyperceiler/provision/renderengine/GlowController.java`
- `library/provision/src/main/java/com/sevtinge/hyperceiler/provision/renderengine/GlowPainter.java`
- `library/provision/src/main/java/com/sevtinge/hyperceiler/provision/renderengine/RenderViewLayout.java`
- `library/provision/src/main/res/raw/glow.glsl`
- 调用位置：`library/provision/src/main/java/com/sevtinge/hyperceiler/provision/fragment/StartupFragment.java`

原实现用 `RenderViewLayout` 放置一个黑色子 View，再通过 `GlowController` 每 16ms 更新 `RuntimeShader` 的 `uTime`，用 `glow.glsl` 绘制从中心弹出的圆形光幕。

Frostfall 尝试过直接移植 `RuntimeShader` 版本（见 `adapted/GlowSplashView.kt` 与 `adapted/glow.glsl`），但在目标设备上表现为纯黑，没有光幕。最终采用的是 `adapted/GlowCurtain.kt`：在 Compose Canvas 上按同一套“中心圆环半径随时间扩大、内部带彩色辉光、白色光幕边缘”的逻辑复刻，避免 RuntimeShader 设备兼容问题。

## 2.1.9 水滴折射版
- 新增 `adapted/WaterDropSplashView.kt`：标准 Android Canvas 实现，避开 RunTimeShader 在目标设备纯黑的问题。
- 背景使用 `splash_bg_blur.webp`（原人物图居中裁切、模糊压暗）。
- 扩散圆环内裁切绘制 `splash_bg_sharp.webp`，放大 1.18 倍并提高饱和度，形成水滴透镜折射周围背景颜色的观感。

## 2.1.10 西米露原版背景
- 本次重新拉取 HyperCeiler 仓库并定位到 `library/provision/src/main/res/drawable/provision_logo_image_bg.webp`（1078×2396）。
- `StartupFragment.java` 在 `background_image` ImageView 上直接 `setImageResource(R.drawable.provision_logo_image_bg)`；该图就是启动页的蓝粉渐变背景。
- 已原样放入 `original/provision_logo_image_bg.webp`，App 内复制为 `splash_bg_blur.webp` 与提高饱和度的 `splash_bg_sharp.webp`，圆环内继续用后者做折射采样。

## 2.1.12 用户提供的 HyperCeiler Provision 源码
- 按用户提供的 `HyperCeiler用户引导开屏动画.zip`，把 `GlowController`、`GlowPainter`、`RenderViewLayout`、`glow.glsl` 原样移植进 `com.frostfall.snow.ui.glow`。
- 新增 `HyperGlowSplashView`：在引导首屏 `onSizeChanged` 后挂 0.2 比例黑色子 View，`GlowController.start(true)` 每 16ms 推进 `uTime`，`setCircleYOffset(0.14f)` 对准标题。
- RuntimeShader 不可用（API < 33 或构造异常）时移除子 View，退回 `host_glow_fallback.xml` 的粉紫渐变。
- 引导新增「协议与声明」页，用户协议与隐私政策为霜落自写版本，勾选后才可继续。
