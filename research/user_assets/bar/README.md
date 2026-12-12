# HyperCeiler 底栏图标

来源：HyperCeiler 仓库 `app/src/main/res/drawable/`
- `xml/` 原始 Android 矢量（Drawable XML），可直接放进 `res/drawable/`
  - `ic_navigation_home.xml` 主页
  - `ic_navigation_settings.xml` 设置
  - `ic_navigation_about.xml` 关于
  - `ic_navigation_rearrange.xml` 排序（26×27dp）
  - `ic_hyperceiler_logo.xml` 应用图标字形（单色，白色字形）
  - `ic_hyperceiler_settings_v140.xml` 完整应用图标（28×28，粉色底 #fc5b8d）
- `png/` 由同一份 pathData 光栅化，透明背景
  - 命名：`<name>_<white|black>_<48|96|144|192|512>.png`
  - `white` 深色底用，`black` 浅色底用，512 为原始预览/切图母版
  - `*.svg` 为对应的矢量中间文件，可自行改色再导出
  - `preview_dark.png` 深底预览板（四个图标并排）
  - `ic_hyperceiler_appicon_pink_96/192/512.png` 应用图标原色版
  - `ic_hyperceiler_appicon_blue_96/192/512.png` 应用图标蓝紫版（对应关于页截图中被系统调色后的观感，非上游原生配色）

原 XML 是 `<selector>` 包 3 个 `<vector>`（checked / selected / 默认态），图形相同、颜色引用 `@color/navigation_icon_dark`，
所以 PNG 只按单色导出两套（白 / 黑）。

渲染方式：`android:pathData` 直接转 SVG path，cairosvg 输出，未做任何描边或重绘。
