# Picky UI 审查清单

## 鸿蒙连续滑动白闪

旧编译回调将预取和顶部拆成两个列表。新回放验证四张模拟照片逐张晋升、慢解码期间暂停输入、最后一张可操作、清理动画前新顶图可见。未用私人照片自动滑动或录屏。真机待验，用隔离长图和横图交替快速左右滑，逐帧查白底、反向、取消、撤销、进度和身份，单独测帧时间。检查解码失败占位能否离开。

## 鸿蒙队首绑定

用户录屏约 6.2 秒，进度 3→4、待删 7→8，顶图仍是同一张游戏截图，重进页面才换图。SDK 生成的局部刷新回调在模拟队列上旧版失败、新版通过。未留存私人图像。真机待验，连续左滑 A、右滑 B、点按收藏 C，不切换页面，逐次确认顶图、预取图、按钮作用对象、待删与收藏数量，再撤销并检查 PK 换组。

## 鸿蒙 0.4.3 单卡闪回

离线已测慢写入、重复提交和失败恢复。真机视觉待验，用户设备没有隔离测试素材，未截取私人图库。用隔离素材 A、B、C 分别在全部照片和月份模式左滑 A、右滑 B，核对进度仅增加两次、待删除仅有 A、C 稳定显示。录屏逐帧检查旧卡片未回中心，另测前后台切换、未达阈值回弹、反向、长图和撤销。

## 0.4.3 全部照片入口与设置

证据相对 delivery/v043-modes。隔离 Picky AVD，只读启动，API 35，SwiftShader，720×1520、280 dpi，字体 1.0、默认动画、竖屏。16 张内置测试图，另从其中复制长图、咖啡和猫至 DCIM/Camera。旧包 4531f87，baselineHash.txt 核对 2E0AAA27。中间包 stageHash.txt 为 6F735ACB、newHome.txt 为 270D47E3。新增一份猫图用于 PK 后，共 20 张。最终 Android 源码 990e021，installed.txt 核对 F228872A。db-check.txt 按 position 记录各轮照片身份和方向，实际可见项还会过滤共享分类。

| 场景 | 观察与结论 |
|---|---|
| 旧版恢复与月份 | before、oldMonths、oldSettings、oldMore、oldSort 对照 stageHome、stageMonths、newHome 和 newSettings。旧轮 0/3，待删 4 和收藏 2。old.db → stage.db 从 v6 迁移 v7，选月排列保留，默认入口从猫图直接开始。中间包 kept → monthLeft → undo，保留猫图后月份仅剩 2 张，撤回恢复 3 张。 |
| 旧 PK 直接升级 | 重启只读 AVD，使用相同的 20 张素材。oldPkHash.txt、directUpgrade.txt 核对旧版与最终 APK。beforePkMonths → pkV6 → upgradeHome → pkV7，冷启动显示 0/4，从其他模式返回 PK 仍为同一组。pk-migration.txt 对比升级前后 PK 成员、顺序、分类和 6 条旧队列记录一致。 |
| 设置与菜单 | finalSettings、finalPress、finalSingle、finalPkRules 和 finalMenu、finalPlaceholder。逐张行按住显示底色，抬起进入子页。模式四点后菜单不变，模式三在中间包 disabled 复核。finalMonths → finalSelected → finalMonthRound → finalReturn，选 12 月后展示长图，返回两次回到默认猫图。手势与图库子页在中间包 gestures、library 核查。 |
| 窄屏大字 | 560×1170，字体 2.0。large、largeSettings 曾出现计数挤成三行和单选段不等高。独立进度行和纵向单选修复后，finalLarge、finalLargeSettings、finalLargeScroll 可读且能到达图库联动。中间包 wide、normal 为长图横竖屏检查。 |
| 反向、松手、进程恢复 | finalDrag → finalThreshold → finalReverse → finalSettled，右拖过线后反向退回，猫 1000000038#88 保持 0/4。finalKept 右滑一次到咖啡 1000000037#84，1/4。点星到长图 1000000036#82，finalLong 与强停后的 finalRestart 均为 2/4，星标 3。finalUndoStar → finalUndoKeep，回到猫和 0/4、星标 2。 |
| PK、取消与跨模式跳过 | finalPK → finalWinner，右滑保留 1000000039#98，另一张猫入待删。finalAfterPk 跳过两张猫。finalQueue → finalConfirm → finalCancel 应用内返回，仍待删 5、星标 2，未提交系统回收。finalTwo → finalMonthKeep → finalOne → finalComplete，选月保留长图后默认只剩咖啡，完成时仍能进入其他模式。finalPkUndo → finalRestored，整组恢复，保留的长图和咖啡未重现。 |

审查单 1–18 通过上述屏幕核查，涉及原有照片和月份布局的项目沿用原样式。19–23、25–26 限表列情形通过。24 主题变化、深色、部分授权、物理空库、大图库、读屏、减动效、高刷、帧时间和真机触感待验。未改变方向图标或粒子色，未重测对比度。未操作用户设备或真实照片。鸿蒙 HDC 无目标，b3f93dd 只验证 HAP 构建和 16 项本地测试。鸿蒙画面、系统菜单、滑动、反馈、权限及图库真机联动待验。签名后从授权页进入全部照片，依次复测表中的模式、设置和撤回路径。

## 0.4.3 原生鸿蒙首版

新平台无已安装的旧版 HAP。Android 参考使用 delivery/v043 的 newHome、long、newSettings、newQueue、newAsk 和 newFiling。以下文件相对 delivery/harmony。SDK Previewer 使用 720×1520、280 dpi、浅色、竖屏。通过本地帧通道取出 JPEG，命令管道未连接 IDE，未注入手势。无真机截图。测试工程与正式构建分离，使用 Android 模拟器长图截图作为静态样图，出现的内层操作盘属于样图。正式 HAP 中不包含测试资源。

| 范围 | 观察与状态 |
|---|---|
| 入口 | frameActual-0.jpg 是原生未授权入口，入口按钮和标题可见。授权页没有图库内容，权限发放待验 |
| 月份与图标 | frameHome-0.jpg 的图标按像素绘制导致尺寸偏小，改为按密度换算。frameHomeB-0.jpg 可见完整 12 格、计数、PK 入口与底部按钮。单指滑选、横屏和大字未测 |
| 逐张、PK、设置 | frameSortNew-0.jpg、framePK-0.jpg、framePrefsA-0.jpg 静态核对排版与长图。设置截图为图标调整前版本。最终离场及下一张抬升在截图后调整，未录制手势、未验证实际照片解码或滚动性能 |
| 复核与存入 | frameQueueB-0.jpg、frameAskB-0.jpg、frameSheet-0.jpg 对照复核数量、返回入口、取消与目标相册。未按下系统回收确认。未验证设备图库权限、用户相册成员、最近删除、取消、撤回与恢复 |
| 自动化 | alltests.txt 使用本地数据替身测试拒绝授权、取消、身份变化、部分成功、重复提交、状态重建、被动失去可见性、PK 同组规则和相册回读。未测试系统服务或硬件。 |

本次清理后，旧版 0.3.0 及更早版本的引用仅作历史记录，无法用旧文件重新验收。

## 0.4.3 实测记录

证据相对 delivery/v043。隔离 Picky AVD 只读启动，Android 15 API 35，软件渲染、720×1520、280 dpi、字体 1.0、默认动画。16 张测试素材，另复制长图作 DCIM/Camera/doc.png。旧版 0.4.2 代码 2c1b9b3，baselineHash.txt 核对 ED3531E6 前缀。最终包 4531f87，installed.txt 核对 2E0AAA27 前缀。中间包 A4851AD6 仅作单独列明的证据。

|场景|结果与证据|
|---|---|
|入口与布局|original、oldQueue、oldStars、oldAlert、refDialog、oldOptions 对照 newStart、newQueue、newStars、newAsk、newFiling、newPrefs。最终包入口、取消和相册说明可见。|
|回收确认与拒绝|中间包系统弹窗按返回未关闭，后续模拟点击误触允许，仅 4 张隔离测试图进入 Android 回收站。settings.png、visibleFiles.txt、checkTrash、searched 与 result.db 验证回读和按文件名查询。重启只读 AVD 后 reset.txt 与 before.txt 一致。最终包 newAsk → request → 明确点 DENY → denied，reset.db 和 denied.db 均待删 4、临时收藏 2，denied.txt 与 before.txt 一致。最终包未再次允许回收。|
|长图、拖动和撤回|long → small → threshold → reverse，1000000036#82 仍未处理，0/1。top → moveDialog → moved → folder，授权后仅 doc.png 从 DCIM/Camera/ 移到 Pictures/PickyTest/，进度 1/1。lookup 与 lookupDoc 搜索和 moved.txt 一致。undone、returned.db、returned.txt 验证撤回到 0/1，17 条媒体记录恢复基线。|
|只读保护|仅模拟同名目录，额外复制一张咖啡图 demo.png，1000000039#94。sharedHome、shareA → shareQueue → shareAsk，待删 5 张中 1 张标为只读，复核 4 张，取消。shareDetail → shareConverted → shareStars → protected，改收藏后移动禁用，wide、normal 横竖屏恢复。withShare.txt 显示相对基线只多该测试图。|

审查单 1–20 依据上述原尺寸与缩略图核对信息、数字和布局，21–26 按表检查交互和风险。未新增图标或手势。未测华为原生图库及兼容层、其他厂商、部分授权与进程中断、超大图库、极端字号、深色、读屏、PK 只读提示、真机帧时间、高刷和触感。模拟路径仅能验证应用内保护。

## 0.4.2 实测记录

证据相对 delivery/v042。隔离 Picky AVD 只读启动，Android 15 API 35 软件渲染，720×1520、280 dpi、字体 1.0，系统默认动画，长按 400ms，横屏 1520×720。16 张原测试图，Camera 中另放 9 份猫图和一张长截图，均为模拟器测试素材。快照预装 0.1，先覆盖安装 0.4.1（1bceeca）核对 baselineHash.txt 的 95DEE2C6 前缀，最终安装 2c1b9b3 核对 installed.txt。双指由独立测试包向本应用注入双指触控序列，仅用于此次模拟器检查。中间包的单开关方案已由下表的三个模式替代。

|场景|实测结果与证据|
|---|---|
|基线与默认模式|oldPk → oldDuring → oldAfter 可复现单指长按松手误入收纳面板。oldSettings 对照 defaultSettings。最终 modesPk、defaultHold、defaultHoldEnd 不触发选中或放大。defaultPinch、defaultPinchEnd 及 PK-Zoom.mp4 约 1.5 至 3.8 秒、zoomFrames.jpg 展示双指放大和松手恢复，baseline.db、default.db 与 filmed.db 9 张均未决定，待删 4、收藏 2。|
|关闭与长按|disabledMode、disabledHold、disabledPinch、disabledPinchEnd、persisted 验证关闭、重启保留。holdMode、held 和 heldEnd 验证按住后移出照片不分拣。reverse → reversed 左滑过线后反向回退，kept → undone 右滑待删 4 → 12 再整组撤回。wide → restored 旋转后组和计数不变。|
|复核与系统相册|oldStars、oldStar、oldTrash、oldFolder 为基线。favHeld、favHeldEnd、selectHeldEnd 验证临时收藏缩略图与多选保持 0 张。binHeld、binDetail、binDetailEnd 验证待删缩略和单图恢复。afterReview.db 记录未变。folder、folderHeld、folderZoom、folderZoomEnd 验证系统相册。|
|逐张长图|oldLong 对照 newLong。longHeld → longHeldEnd 放大并拖动后恢复整图。longPinch → longPinchEnd 双指缩放。longBefore.db 与 longAfter.db 均 45#118 待处理，进度 0/1。|
|存入系统相册|fileSheet → moveConfirm 点击后系统确认修改单张测试图。moved.txt 仅 cat-6.png 从 DCIM/Camera 移到 Pictures/PickyTest，撤回后 returned.txt 和 final.txt 与 before.txt 相同。未发起系统回收操作。|

审查单 1–20 布局、21–26 交互与安全按表检查。录屏仅核对动作顺序。未测真机触感、帧时间、超大原图、部分授权中断、极端字号、深色主题、读屏及各厂商系统相册的刷新延迟。没有新增图标色。

## 0.4.1 实测记录

证据相对 delivery/v041。隔离只读启动 Picky AVD，Android 15 API 35，软件渲染，720×1520、280 dpi、字体 1.0，默认动画，横屏 1520×720。旧快照预装 0.1，先覆盖安装 0.4.0（8718368）并核对 baselineHash.txt 的 0C16DE41 前缀。最终安装 1bceeca，installed.txt 哈希与交付一致。仅使用模拟器测试图。

|阶段与复现|实测结果和证据|
|---|---|
|0.4.0 → 阶段包|原有 16 张测试图，另在 Camera 放 9 月的 3 组副本和 12 月的长截图。oldReady、oldMonths、oldArena、oldSettings 对比 home、arena、settings。点首页 PK 即见首组，old.db 和 fresh.db 顺序、9 个标识和队列数一致。长图见 oldLong、long。|
|阶段包，开关与方向|hiddenSettings、hidden 关闭按钮，short 短拖无提交，dragLeft 过线、reversed 返回，保持待删 4、收藏 2。left.db 的 38#88、37#84、36#82 全部待删，undo.db 恢复本组。开启按钮后快速连点两次仅处理一组，tapped → restored → restoredUndo 验证进程重启和整组撤回。right.db 的 37#84 保留，up.db 的 40#98 收藏。resume 还剩 1 组。before.txt 与 current.txt 一致。|
|分批查找|再加 144 份火箭测试图。bulkHome 有 148 张候选。streamStart 首组可见且正在查找，随后取样 streamStart.db 已有 14 组。streamEnd.db 共 19 组，首组保持原 9 张，未匹配长图不入组。nineGone 待删 8 → 17，nineBack 回到 8。|
|最终包，直达与手势|finalHome 恢复 19 组。ordinary → direct，未选月份点击 PK，finalPK 出现 1/19。finalLeft、finalReverse 过线回退，无提交。finalActions.mp4 约 1–3 秒左滑整组消散及撤回，约 4 秒点击垃圾桶再次整组消散，见 finalActions.jpg。afterFilm.db 两次撤回后 19 组均未决定，待删 8、收藏 3。wide、portrait 旋转仍为首组。bulk.txt 与 final.txt 完全相同。|
|对比度|阶段包 dragLeft 红字 4.34，低于正文目标。将红色混入 15% 主题前景色，finalLeft 测得 5.31。finalPK 说明 5.11，垃圾桶纯色笔画和圆盘对比度 3.85，见 contrast.txt。|

审查单 1–20 的改动按表实测。21–26 的方向、取消、重复输入、复核计数、撤回与进程恢复已测。未测真机触感、高刷帧时间、万张图库、极端字号、读屏、部分授权变动和深色模式。录屏仅核对状态顺序。未自动批准系统回收请求。

## 0.4.0 实测记录

相对目录 delivery/v040。基线 0.3.1 哈希 57A5B070 开头，最终 8718368 哈希 0C16DE41 开头。Android 15 API 35 隔离 Picky AVD，软件渲染，720×1520、280 dpi、字体 1.0、系统默认动画，横屏 1520×720。使用 Pictures/PickyTest 下 16 张测试图，Camera 下增加 3 组各 3 张副本和一张长截图，后加 9 张 9 月火箭副本。没有用户照片。下表区分阶段包与最终包，截图名省略 .png。

|阶段与场景|操作、结果与证据|
|---|---|
|基线与迁移|baseline、oldReview、oldPreview、oldKeep、oldMonths 对照 progressHome、modes。baseline.db → migrated.db 继承保留 1、收藏 2、待删 4。原自定义目录未进入新轮。|
|阶段包，跨模式与默认收纳|pk1 的 9 张分 3 组，孤张未进入。up、recoverPreview、rescued.db 记录上滑及复核。coffeeSheet、system、moved.txt 仅 coffee-2.png 从 Camera 移到 PickyTest，移回后 moveUndo.txt 与 before.txt 一致。autoKeep、midway、normal4.db 显示前两组完成，逐张只剩 4 张。normalKeep.db 中 39#84 保留，cats2.db 只含 40#85 和 41#86。settingStar、autoStar、cold 验证自动收藏及重启，临时收藏 5、待删 7。|
|最终包，构图与面板|旧 nine、nineWide 的固定三列浪费横图空间，wideSheet 的路径露出不完整。改为按比例选列数，面板完全展开并可滚动。finalNine、finalWide 竖屏两列、横屏两行，完整展示 9 张。finalWideSheet、finalSheet 中路径及重新选择可见。finalPick.mp4 约 1.0–1.6 秒及 finalPick-frames.jpg、finalDissolve 显示选中图居中放大、其他图按照片颜色散开。|
|最终包，取消与撤回|finalAuth 拒绝移动，denied.db 的 9 张未处理，denied.txt 与 ninebefore.txt 相同。finalShort 和 finalLeft 保持待删 7、收藏 5。右上照片右滑 finalGreen → finalRight，47#123 保留，待删 15。finalUndo 恢复 9 张，待删 7。上滑同张 finalUp 收藏 6、待删 15。对应同名数据库核对身份。|
|最终包，复核与跨月|finalQueue、finalPreview → buttonKeep、buttonStar、finalRescued.db 待删依次 15、14、13，收藏变成 7。protected 旧组撤回已禁用。lastMonth 仅 12 月一张，9 月无勾选。finalLong → longCross → finalReverse 回到 0/1，longKept → longUndo 恢复 45#90。再次保留后 zero、zeroCold、zeroFav 显示待整理 0，仍能查看 7 张临时收藏。finalPhotos.txt 与 ninebefore.txt 一致。|

审查单 1–20 的布局、文案、圆角、留白与方向提示在以上场景通过。21–26 中拖动、重选、撤回、拒绝写授权、恢复、旋转与冷启动按表实测。复用既有图标颜色，本轮未独立测色和读屏。未测真机触感、高刷及帧时间、低内存、大图库、真实连拍的召回率、极端字号、减动效、部分权限切换和移动中杀进程。未自动确认系统回收请求。软件渲染录屏仅核对动作顺序。

## 0.3.1 实测记录

证据相对 delivery/v031。API 35 Android 15 隔离 Picky AVD 只读启动，软件渲染，720×1520、280 dpi、字体 1.0、系统默认动画，横屏 1520×720。16 张原测试图，另在 Trips、QQ、bilibili 下放测试副本。基线 0.3 已覆盖安装核对哈希。无用户照片。

|页面或动作|验收及证据|
|---|---|
|快捷入口与撤回|通过。oldDeck → style，过滤 QQ、bilibili 且不显示色点。styleSettings 默认 100% 与关闭撤回。onSettings 开启撤回，dense、reverse、kept、undo 验证长图右滑与撤回。最终 finalOff、below、noDust、finalReverse、finalLandscape 验证 0% 与撤回关闭、短拖回弹、反向、长图完整，progress 0/1，待删 4，收藏 2。|
|临时收藏|通过。oldFav、oldPreview → favorites、starPreview、saveDialog。singleAuth 后点拒绝，denied.txt 与 before.txt 相同，denied.png 仍为两张。entered、batchRequest、filed 显示新建 Coast 并一次申请两张，文件路径已更改。batchUndo 后原图路径与标识恢复。旧阶段恢复顺序反转，最终版已修复。|
|可选授权|通过。mediaAccess、manager、managed、access2 记录 Android 15 系统入口和开启过程。aim、noPromptResult、direct.txt 显示未单独授权的 long.png 移到 Pictures/Coast/，无须再次点允许。directUndo.txt 与 before.txt 一致。重启后 selectExisting 仍可选空 Coast。singleResult.txt 和 singleUndo.txt 验证另一相册单张存入与撤回。|
|最终批次|通过。finalDeck、finalFavorites、finalSelection、finalPicker、finalFiled、finalRestored。特殊权限开启，未额外确认。finalFiled.txt 仅 moon.png 与 chelsea.png 改至 Pictures/Coast/。finalRestored.txt 与 before.txt 哈希相同，finalFavorites.png 与 finalRestored.png 哈希相同。|
|未测|Android 11 及其他厂商系统、真机触感、高刷、性能、减动效、大字体、大图库、混合失败或移动时进程中止、权限缩小复测。未执行回收。|

## 0.3 月份多选

月份 1–4 复测点一月和三月，二月应留白。再从一月长按拖到三月，二月应追加。换年、空月、重复经过和全部照片分别验证。

## 0.3 设置

设置检查主题切换、校准取消与应用、三个操作开关及冷启动持久化。记录在 delivery/v03。

## 0.3 实测记录

证据相对 delivery/v03。Android 15 API 35，Picky 隔离只读 AVD，720×1520、280 dpi、字体 1.0，动画系统默认，软件渲染。0.2 的 16 张 PickyTest 隔离素材另加两张副本用于 Trips 和 Family，未操作用户图库。

|检查|结论及证据|
|---|---|
|月份与网格|通过。旧 monthsOld、rangeOld。最终 finalDiscrete 点一三月得两张，finalSweep 长按来回，emptySkipped 再划过四至六月得五个月六张，无图五月未选。crossYear、rotated、afterRotation 跨年并进入设置返回、旋转后仍为六个月八张。|
|主题和力度|阶段 79a87a8 通过。settings、dark、calibration、applied、restored 记录深色、示例校准 79% 和关闭待删按钮，强停重启保留。最终 finalSettings 恢复跟随系统、100% 与三个开关。其余两个开关及系统自动切换未单独实测。|
|照片与方向|通过。旧 baseline 和最终 finalDeck 均为 long.png，进度 0/1。target 高亮 Trips，显示目标路径。反向 reversed 与 finalDeck 像素一致，未过线 short 与 centerUndo 一致。center 居中上滑 1/1、临时收藏 2→3，撤销回到 0/1、2，待删保持 4。|
|相册颜色与预览|通过。阶段包 manageAlbums、palette、modified、chosenDeck、tripFolder、tripPreview，隐藏 PickyTest、Trips 改紫色、预览测试咖啡图。最终 finalDeck、target 保留选择和色点。|
|原图移动与撤销|通过。阶段包 left、right、permission、denied 验证目标切换与拒绝，before.txt 和 denied.txt 一致。moved、afterMoveRestart、undoRequest、restoredMove 验证冷启动后撤销。最终 finalSystem、finalMoved、finalUndo 对照同名 txt，仅 long.png 从 Pictures/PickyTest/ 移至 Pictures/Trips/，ID 1000000019、generation 6 不变。撤销后 finalUndo.txt 与 before.txt 完全一致。|
|其余风险|真机触感、高刷、帧时间、大库、跨设备兼容、同名冲突、移动写入瞬间杀进程、部分权限变化、减动效和大字体待验。未操作回收站。|

## 0.2 历史基线

批次 08，Android 15 Picky 只读 AVD，证据相对 delivery/v02-b08。默认 720×1520，窄屏 576×1520、字体 2.0，横屏 1520×720。每次改动用同一测试图库复查。

|检查对象|观察与复查方法|
|---|---|
|1 年份|months、afterHome 对照字标与年份。narrow → afterNarrow 全选整组换行，年份箭头不拆开。跨年待测。|
|2 月份网格|afterScroll 可滚至 12 月。大字体下末行需滚动。|
|3 选中态|afterSelect、afterRange 核对砖红起点、勾选、空五月无勾。|
|4 范围|afterStandard 和 afterRange 一月至十二月都是 14 张。|
|5 顶部进度|提交、撤销必须同时核对图片、数字、按钮可用性。中间版 photo1、now 出现进度滞留，不可交付。|
|6 照片|land、afterLand 比较同一长图，低高度收紧按钮区。photo0 横图完整，普通竖图另测。|
|7 操作按钮|普通主按钮 66dp、收藏 54dp，低高度均 48dp。检查禁用后恢复。|
|8 队列入口|back 底部垃圾桶 4、星标 2 与列表一致。|
|9 待删|trash 展示 4 张与明确数量，未执行回收操作。|
|10 收藏|stars 展示 2 张，标签下划线切换。|
|11 预览|preview 等比整图，移出列表动作保留。8–11 为原版路径截图。|
|12 状态|relaunch 为启动画面。空图库、部分授权、拒绝、应用内加载和错误待测。|
|13 系统栏|旧版模拟器修改分辨率后 restart 导航键重叠，旋转后 rotateBack 恢复。需真机复核。|

后续补 TalkBack、极大数量、横屏大字体、权限缩小和删除取消。勿以代码检查代替截图。

## 批次 09 · b08 最终 APK 补测

独立目录 delivery/v02-b09/，verified.txt 中安装包与本地 SHA-256 一致。Android 15 只读 Picky AVD，测试图库。下列文件名省略 .png。

- 1–4：narrow、single、scroll、range。576×1520、字体 2.0，全选整组换行。首屏末行局部可见，上滚后可选 12 月。1–12 月共 14 张，范围分两行，固定按钮可见。
- 5–7、13：initial、reverse、land、portrait。长图从 (360,700) 上拖至 y=350，回到 y=560 停留后松手，保持 0/1。转到横屏再转回，整图可见，无控件遮挡。浅底三键图标偏淡，重启后变深，需真机复核；这组静帧不证明逐帧流畅。
- 8–11：resume、continued、review、preview、backed、stars。重启后继续原 0/1 会话，待删 4 张，预览后系统返回仍为 4，切至收藏 2 张。进入回收确认的自动化操作被审批拒绝，未执行。应用内及系统取消保留均待验证。
- 12：权限、空库、应用内加载与失败页待验证。未测普通竖图、TalkBack、真实触感、高刷和大图库。

### 批次 09 未通过 · 操作盘图标对比度（批次 10 已修复）

continued.png 中启用图标相对盘底的对比度依次为 2.93、1.60、2.21，均低于 3:1 目标。contrast.txt 前四行为主题值的理论估算，后三行为实际像素频数，验收按后者与 DESIGN_SYSTEM.md 的复核表。调整后重新截取左右和顶部动作对应的三个按钮，并检查粒子颜色未受牵连。

## 批次 10 · 0.2 候选版 92c624b

证据在 delivery/v02-b10/。Android 15 只读 Picky AVD，软件渲染，720×1520，16 张隔离测试图。以下静帧省略 .png。测试前后从同一会话覆盖安装，不使用真实图库。

|范围|结论|证据和限制|
|---|---|---|
|覆盖安装|通过|old.txt 与 new.txt 首次安装时间相同，versionCode 1→2。signatures.txt 两版 v2 验签通过，签名证书一致。verified.txt 设备哈希与候选一致。|
|操作盘|通过|before、after、disks、contrast.csv。删除 2.93→3.91，收藏 1.60→4.00，保留 2.21→4.14。三组底色相同。图标外形、禁用色及方向粒子仍用原逻辑。|
|横竖旋转|本轮未复现遮挡|landscape、portrait 三键深色且在内容区外。上批出现过浅色，不据此推断原因。系统栏代码未变。|
|最后一张与撤销|通过|长截图 0/1→1/1→0/1，last 与 lastUndo。原待删 4、收藏 2。|
|三向与反向|通过|tail/results.txt 16 项，up/results.txt 8 项，包含初始进度检查。cases、restartChecks 和 record/swipes.mp4。录屏单独执行，结束回到 0/16。|
|连续操作与恢复|部分通过|三次向右各 160ms，间隔 550ms，进度 3/16。triple、foreground、restart 在退后台和进程重启后照片一致。|
|连续撤销|冷态未通过|强停重启并确认 3/16 后，连续点 (655,90) 三次，间隔 800ms，tripleUndo 仍 1/16，补点后 undoDone 为 0/16。热态 warm3→warmUndo 同节奏 3→0。初次断言失败后中止脚本，progress.txt 仅记录通过的断言。下一轮对齐触摸、按钮可用状态、加载与提交时刻，勿直接放开 busy。|
|照片身份|抽样通过|identity.csv 对指定进度的 30 组照片区 y=140..1175 做像素比对，均匹配。包含冷态实际 1/16 与其他 1/16 的匹配，不代表冷态三连撤销成功。实测方图、横图和长截图，dimensions.txt 中无普通竖拍照片。|
|权限状态|通过已测路径|restricted 部分授权但无可见图片，重新选择后 selected、partial 为 11 月与 12 月各一张，进度 0/2。manageReady 显示两张已选。noAccess 无授权时展示授权与设置入口。物理空图库、恢复全权限后的记录完整性待测。|

未进入回收确认流程，遵守前次审批拒绝。应用内和系统取消需人工验收。加载失败、解码中输入、大图库内存、真机、高刷、实际触感、性能三轮仍待测。

## 批次 11 · 冷态撤销时序

同一 Android 15 软件 AVD，720×1520，16 张隔离素材。delivery/v02-b11/ 的 timing-only.apk 临时加入 probe.patch，仅用于测量。Picky-0.2-debug.apk 为恢复原源码后重新构建的候选。临时日志可能改变绝对时长，两包均复现 3→1。

1. 从 0/16 连续右滑三次至 3/16。冷态强停重启等 5 秒，热态保留进程。连续点 (655,90) 三次，ADB 每次间隔 sleep .8，实际输入 eventTime 间隔见 checks.txt。固定同一相片顺序，三次冷态与三次热态交替，冷态结束后只在按钮恢复后补点重置。
2. trace.txt 的 touch 0/1 由 Activity.dispatchTouchEvent 记录。ui 为 Compose SideEffect 最近提交的状态，dispose 是 motion 关联的 DisposableEffect 清理。settled、dbDone 和 publish 分别标记弹簧完成、数据库返回和模型发布。analyze.py 生成 taps.csv，event_ms 为设备输入时钟，其余时间列为相对该轮 test 标签的日志毫秒，禁止跨时钟相减。top/prev 为测试图标识尾部。load 为前一张结果。
3. 冷态三轮首个 click 到下一次 enabled 分别 1083、1171、1079ms。第二次 DOWN 时已发布 2/16，busy=false，前图 load=null，enabled=false，分别再过 139、182、155ms 恢复。第三次均接受，最终 1/16。热态首个 click 到可用 461、450、475ms，均回 0/16。18 次 DOWN 中 15 次启用，各一次 click 和 publish。三次禁用没有提交或排队。进度 3 时队列为 3/2，回到 2、1、0 时为 4/2。各组末帧应用区像素一致。
4. 另录 undo.mp4，buttons.png 每秒抽 5 帧。录屏轮第二次 DOWN 仍 busy=true，图标有灰态；此轮与前三轮加载等待分开看。可用后补点恢复 0。冷态三击未全部生效仍是体验风险，不能等同于启用态漏操作。无证据支持移除锁或缓存点击。后续比较首帧调度、弹簧时长、数据库和历史图加载，不能将整段等待归因于解码。
