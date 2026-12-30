# Picky 默认杂志主题

## 0.3.1

撤回默认关闭，整理页右上角显示设置。开启后增加右上角撤回，设置移到左侧。移出列表提示条只在开启时显示撤回操作。相册名旁不放彩点，保留浅色底和管理页配色。按完整路径段过滤 QQ、微信、bilibili、截图等常见自动目录，仅影响收纳目标和快捷入口，不排除整理照片。

Android 12 起在设置提供可选的媒体管理与照片位置授权入口，展示对回收确认的影响，不在首次启动时请求。Android 11 或不授权时仍走标准系统确认。系统可能不再弹出回收对话框时，应用内按钮明确写出确认移入回收站。

临时收藏顶部提供新建相册，底部进入多选，预览提供单张存入。多选可全选至多 200 张。目录选择器标明原图移动与成功后移出收藏的后果。创建后立即在 Picky 内显示，第一张移入后系统图库才能索引。开启撤回后，当前页面可撤回最近一批成功移入的照片。

## 0.3 月份多选

月份独立多选，每格留 2dp 间隙，选中底色 selection，勾选用 accent，取消红色区间起点和跨月连带。多选摘要按月份个数与实际张数显示。

## 0.3 设置

外观可跟随系统，或固定浅色、深色。深色底 #111213，标题 #F5F3EE，次级 #BCBAB7，强调 #FF9586，选区 #603832。操作盘可逐个隐藏，全部隐藏时照片占用释放的空间。底部队列、手势与系统回收确认始终可用。

## 0.3 系统相册

设置管理最多 4 个常用目录，6 种色点。整理页底部可横滚的相册入口显示名称和可访问张数，复核队列保留独立图标计数。系统相册网格与复核网格共用 104dp 自适应列、6dp 圆角及 FittedPhoto 等比预览。相册展示不会修改收藏。

## 0.2 历史基线

适用 0.2 候选版 92c624b。下文路径相对 app/src/main/java/com/picky/。动效见 [MOTION_GUIDELINES](MOTION_GUIDELINES.md)，截图索引见 [UI_REVIEW_CHECKLIST](UI_REVIEW_CHECKLIST.md)。参数是当前实现，验收另记。

## 产品与品牌

单手整理已授权的本地生活照与截图，用户随时可反悔。首页用年月索引帮助定位，整理页让照片成为唯一焦点，复核页让用户看清对象和后果。以纸色、衬线年份、对齐和留白组织信息，横图上下留白可接受。

ui/components/Controls.kt 的 Wordmark 在首页和未授权页写 Picky 加砖红英文句点，主体继承正文前景。保留大小写、斜体和字距，不单独拉伸句点、不在照片上加水印。启动图标与字标分开，启动资源以 AndroidManifest.xml 为准。

## 颜色与层级

ui/theme/PickyTheme.kt 的 Editorial → LocalStyle → PickyTheme。下表为不透明 sRGB，叠色按所在底色合成。

|令牌|色值|角色|
|---|---|---|
|paper|#F8F7F4|背景、表面、surfaceContainerHigh、主按钮文字和起点文字|
|ink|#202020|onSurface、onBackground、标题、普通主按钮、字标下方分隔|
|muted|#6B6965|onSurfaceVariant、照片数和次要信息|
|rule|#E5E3DF|outlineVariant、进度轨道、分隔、缩略图占位底色（alpha 0.52）|
|accent|#C94430|primary、句点、起点、勾选底、复核操作|
|selection|#F9DAD9|跨月选区连带底色|
|remove|#EF5350|左滑、删除盘底色和左缘反馈|
|star|#F2B942|上滑、收藏盘底色和顶部反馈|
|save|#36B878|右滑、保留盘底色和右缘反馈|
|removeIcon|#D33E39|启用态删除盘图标|
|starIcon|#A36C08|启用态收藏盘图标|
|saveIcon|#188353|启用态保留盘图标|
|onPrimary|#FFFFFF|Material 主色上的前景，PrimaryAction 显式用 paper|

未覆盖的 Material 角色沿用 lightColorScheme 默认值。分类色配图标和名称，不用黄绿小字独立承载决策。危险按钮与普通保留动作分离。当前仅浅色，系统深色下也不自动反相照片。未来为深色或其他风格注入独立 Editorial，补全前景、系统栏、禁用和叠色对比度验证；共用页面、队列、手势与安全流程。

## 字阶

单位 sp。自定义 TextStyle 的未指定行高和字距交由字体或上层样式解析，不以固定像素推算。中文走设备字体回退。以下默认档以 Compose BOM 2025.02.00 的 Material 3 Typography 为基准，升级时复查。

|样式|字号 / 行高 / 字距|字重与用途|
|---|---|---|
|displayMedium|42 / 未指定 / −1.5|700 Serif Italic，Wordmark|
|headlineLarge|34 / 未指定 / 未指定|Serif 常规，年份|
|titleLarge|21 / 未指定 / 未指定|500，主题标题档|
|labelLarge|16 / 未指定 / 未指定|500，主按钮|
|titleMedium|16 / 24 / 0.15|500，整理进度、QueueCount|
|titleSmall|14 / 20 / 0.1|500，月份，沿用 Material 默认字体|
|bodyLarge|16 / 24 / 0.5|400，默认正文|
|bodyMedium|14 / 20 / 0.25|400，全选、范围和汇总张数|
|bodySmall|12 / 16 / 0.4|400，每月张数|

放大字体优先换行和滚动，禁止为放入一行强制缩小字号。字标或月份的视觉要求与实际样式不符时先核查上述代码。

## 结构与组件

以下距离均为 dp。Editorial.margin 22 用于页面和主按钮侧边，gap 12 用于照片侧边、队列网格外缘和操作留白。monthInset 7、monthRadius 12、corners 6 分别控制月图内缩、选区外角和照片/主按钮圆角。elevation 0。分隔采用 Material Divider 默认细线，仅用于分组，不叠边框、投影或套卡。

- MainActivity.kt 使用 SystemBarStyle.light(0,0) 和 safeDrawingPadding 避让系统栏。检查横竖旋转、三键与手势导航，不重复补系统高度。
- ui/screens/MonthsScreen.kt 的字标行最小 80，年月 FlowRow 最小 68，年份和双箭头成组，全选可另起行。3 列 4 行，缩略图高度 clamp((可滚区高度−160)/4−36−7,60,150)。月名尾留 4，计数可换行。起点砖红，范围粉底连接，空月禁点无勾，空月字 alpha 0.45。勾章 21、内部勾 16。底部汇总最小 48，固定主按钮，末行滚动可达。切年保留选区。
- ui/screens/SortScreen.kt 从上到下为返回/进度/撤销、整图、三向盘、队列入口。进度轨道为 rule 底、accent 填充，108×2，上距 5。一般顶栏最小 56，主盘 actionSize 66、收藏 secondarySize 54，上下各 12，队列行最小 54。LocalConfiguration.screenHeightDp 小于 420 时顶栏、操作盘、队列行最小目标 48，盘上下各 2。队列间竖线高 16。结束保留操作区高度及撤销入口。
- ui/components/FittedPhoto.kt 在整理和预览用 ContentScale.Fit，按解码固有宽高比定位，圆角跟随图边。不得放大裁掉长截图、拉伸或用模糊填空。仅月份与队列索引缩略图允许 Crop。
- ui/screens/ReviewScreen.kt 顶栏最小 60，分类选中用 ink、未选用 muted，图标和数量下方间隔 5 后用 28×2 的 accent 指示条。网格 Adaptive(104)，间隔 6，方形缩略图。点开看整图，点图或返回关闭。移出或取消收藏后显示短 Snackbar，可撤销，底部避让 84。待删按前 200 张或实际更小数量显示，应用确认后才进入系统确认。取消保留队列，禁止省略数量、恢复提示或确认。

## 图标、状态与无障碍

PickyIcons 使用 AutoMirrored 返回、Outlined Delete/Star/Check 和 24×24 自绘 Undo（笔画 1.9，圆端圆接）。Controls.Tool 48 触控区、常规 24 图标，禁用前景 alpha 0.27。QueueCount 图标 22，间隔 7，读出分类和张数。ActionDisk 主图标 32、收藏 28，底色 alpha 0.09，启用图标取专用前景，禁用图标仍取 remove、star、save 的 alpha 0.48。PrimaryAction 满宽最小高 56，普通 ink、危险 accent，禁用由 Material Button 处理。保留 clickable/Button 默认按压反馈与圆形裁剪，不加无意义弹跳。

最小交互目标 touchMin 48，20 的全选框由整行 toggleable 承担点击。给图标按钮操作名称，月份公开 selected，预览提供关闭语义。用 TalkBack 验证名称、顺序、选中和返回。常规文字对比目标 4.5:1，大字及关键图形 3:1，操作盘抽测见下表，其余组合待测。

MainActivity 无权限提供允许访问与系统设置，部分授权可管理。读取或启动中显示进度环，失败可重试，空图库按权限提供刷新或重新选择。ReviewScreen 空列表显示“暂无照片”。SortScreen 加载中用 24 环、线宽 2，失败显示“照片不可用”，跳过走 KEEP。等待相邻层状态期间不得重复提交。用真实状态核查，禁止虚构数量、装饰 Emoji、无意义渐变发光、黑遮罩、游戏化及以极简为由隐藏风险。

### 0.1 对比度基线

批次 09 从 continued.png 的启用态圆盘内部取纯色像素，用 sRGB 线性化后的相对亮度计算 (亮+0.05)/(暗+0.05)。下表是观察值，不是新令牌。抗锯齿边缘不参与取样。

|操作|图标|实际圆盘底|对比度|
|---|---|---|---|
|待删|#EF5350|#F8E8E5|2.93:1|
|临时收藏|#F2B942|#F8F2E4|1.60:1|
|保留|#36B878|#E7F2E9|2.21:1|

三项原值均低于 3:1 图形目标，0.2 的复测见下表。

### 0.2 操作盘复测

批次 10 在同一 AVD 会话用 before.png 与 after.png 对照，measure.py 按三个圆盘内部出现频率最高的底色、其次的实心笔画测量。以下底色为实际合成结果。应用从主题独立取图标前景，禁止为图标对比度统一加深粒子、圆盘或禁用图标。

|启用图标|笔画|圆盘底|对比度|
|---|---|---|---|
|removeIcon|#D33E39|#F8E8E5|3.91:1|
|starIcon|#A36C08|#F8F2E4|4.00:1|
|saveIcon|#188353|#E7F2E9|4.14:1|

本组达到 3:1 图形目标。暗环境、色觉差异和读屏体验需分别验证。
