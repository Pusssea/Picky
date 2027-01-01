# Picky 0.4.3 全部照片入口更新

## 鸿蒙 0.4.3 连续滑动

delivery/harmony-deck-01 中的签名包 SHA-256 为 699906AC2C77E08C4EC0CE8C49F48965FFEB1FE33F8A517454A30CE064137A81。Mate 80 Pro API 26 覆盖安装成功，updateTime 1798779407203。17 项离线测试、ArkUI 编译回调回放、验签和 Android 离线单测、构建、lint 通过。白闪与触感真机待验。

## 鸿蒙 0.4.3 队首绑定修复

前次保存时序修改仍会显示旧卡。改为在 ArkUI 的 ForEach 内读取当前组，操作按钮按首张照片的 key 更新。交付目录 delivery/harmony-binding-01，签名包 SHA-256 为 480AE4371537D6888DDC4E501CE49ECAFE7A297805565083DCF262E97F844A3C。验签、Mate 80 Pro 覆盖安装成功，updateTime 1798779172463。17 项离线测试及 Android 离线单测、构建和 lint 通过。用 Node 24 运行 node harmony/tests/card-binding.mjs 并传入 SDK 调试构建生成的 pages/Index.ts，回放结果见 before.log、after.log。

## 鸿蒙 0.4.3 单卡提交修复

Mate 80 Pro（API 26）已覆盖安装调试签名包，保留 versionCode 8。delivery/harmony-swipe-01 中 Picky-HarmonyOS-0.4.3-swipe-fix-signed.hap 的 SHA-256 为 774096E29944D5C41891BE36EF3382EABE99BAD51AD7A0B2F99D4435BA7C57D6。官方工具验签通过，HDC 返回安装成功。17 项离线测试通过，Android 离线单测、构建和 lint 通过。实机连续滑动待验。

## 原始交付

Android 模式与迁移 88bd6fd，按压反馈和设置 990e021，鸿蒙 b3f93dd。保留原 0.4.3 版本号。交付目录 delivery/v043-modes，之前的交付目录保留。详细设备、照片身份和未测项见 UI_REVIEW_CHECKLIST.md。

- Picky-0.4.3-debug.apk，versionCode 8，SHA-256 F228872AE7D27C98D9827B9B2FCCCAD5AD68C62F5A9270759B236DCC5C2AEAE3。离线 testDebugUnitTest、assembleDebug、lintDebug 通过，49 项测试通过，lint 无问题。v2 验签和只读模拟器覆盖安装哈希一致。见 android-final.log、tests.csv、signature.txt、installed.txt 与 directUpgrade.txt。
- Picky-HarmonyOS-0.4.3-unsigned.hap，SHA-256 A887B5BC92E86769A0710C85E0EAB15B69CA621598BEA20E6B53514055A5BD5B。assembleHap 和压缩包完整性检查通过，保留 39 处 SDK 异常处理警告，16 项 Node 测试通过。见 hap-final.txt 和 native-final.txt。无签名，HDC 未连接，真机待验。

Android 数据库升级到 v7，全部、选月和 PK 分表保存排列，三种模式共用长期分类。只读访问收缩时保留不可见记录。鸿蒙长期保存分类，默认排列和撤回只在当前进程内保留。两端冷启动默认从全部可访问的待整理照片开始。未改系统回收和文件授权逻辑。仅对隔离素材执行了本地分类和应用内取消，没有发起系统回收。

# Picky 0.4.3 双端调试工程

Android 源码继续使用 4531f87，APK 与 v043 基线一致。鸿蒙数据层 e387d45，ArkUI 和图库流程 682d3b0，包名 com.picky.gallery。见 [鸿蒙工程与验收步骤](../harmony/README.md)。新工程内不包含调试签名、设备标识或私钥。

交付 delivery/harmony/Picky-HarmonyOS-0.4.3-unsigned.hap，SHA-256 28E0FB975A62D6ED69C59E5211751D1BA2287934F7C2D25F7E805102C3F49931。hvigor assembleHap 和包结构检查通过，仅声明图库读写。hbuild-final.txt 有 39 处可能抛出异常的 SDK 调用警告，集中在图库和数据层，主要由调用方处理。签名未配置。14 项 Node 测试通过，含 7 项真实控制器与图库替身、内存 SQLite 联合测试。Android 48 项测试及离线构建、lint 通过。见 alltests.txt、verified.txt、build-android-final.log。HDC 未连接设备，未在手机上安装、删除或移动照片。

本机首次构建所用 Command Line Tools 6.0.2.650 来自第三方分发镜像，压缩包哈希匹配该镜像的 SHA-256 9075E5954E58D4CE94D89B85280253036C2638CBE8C33453B1D7674014FEF67C。未取得华为官方哈希用于独立比对。工具不随源码包分发。真机签名建议使用华为官方下载的 DevEco Studio 重新构建。

按清理请求，0.1 到 0.3.0 的历史交付包、截图、临时脚本及测量文件共 21 个顶层项已移到 Windows 回收站，未清空。明细见 delivery/harmony/legacy-cleanup.csv。以下历史说明及旧清单中的这些交付路径已失效。0.3.1 起的交付物、工具环境说明、源码与 Git 历史保留。

# Picky V0.4.3 调试候选版

源码 4531f87，数据层 41a3eea。交付 delivery/v043/Picky-0.4.3-debug.apk，versionCode 8。SHA-256 2E0AAA2789592EF5F5991334F876AB55950AA613D7FF7FACB327C5CF8CB38214。APK v2 验签通过，隔离模拟器安装哈希一致。离线 testDebugUnitTest、assembleDebug、lintDebug 成功，48 项单测通过，lint 无问题。见 build-final.log、signature.txt、installed.txt、tests.csv 与 UI_REVIEW_CHECKLIST.md。

0.4.2 在回收请求返回成功后直接确认整批。0.4.3 按卷、URI、创建代次和源目录预检，返回后显式查询含回收站的 MediaStore 记录，只确认同一标识且 IS_TRASHED 为 1 的待删项。查询失败、权限不足或取消时保留本地记录。沿用 SQLite v6。设置新增只读查询，不追溯操作归因，不重放旧请求。相册仍以 Android 目录为准。

华为文档所述 Pictures/oh_pictures 按目录保护，不启用品牌判断。兼容环境的原生图库同步尚未验证，APK 无法单独保证跨环境联动。未在用户设备安装或操作照片。

# Picky V0.4.2 调试候选版

源码 2c1b9b3，前序 b900980。交付 delivery/v042/Picky-0.4.2-debug.apk，versionCode 7。SHA-256 ED3531E6B4D796203826FAA72427CF5FFA6139C92A70E2CE60E54571BA6293D1。APK v2 验签通过，模拟器安装哈希一致。离线 testDebugUnitTest、assembleDebug、lintDebug 成功，44 项单测通过，lint 无问题。见 build-modes.log、signature.txt、installed.txt、tests.csv 及 UI_REVIEW_CHECKLIST.md。

最终版按用户确认将照片放大改为互斥的双指缩放、长按放大、关闭，默认双指。沿用 SQLite v6。DataStore 只存放大方式，照片预览与整理决定分离。系统相册存入沿用原图移动与系统授权流程，临时收藏仍为本机标记。真机多点触感、高刷新率和超高分辨率照片仍待验。

# Picky V0.4.1 调试候选版

源码 1bceeca，分批查找与整组决定 7d9ce8d。交付 delivery/v041/Picky-0.4.1-debug.apk，versionCode 6。SHA-256 95DEE2C6E3A8499526A68F51636BE615181FAD3452F1121FBD4C82B53479551C。APK v2 验签通过，模拟器安装哈希一致。离线 testDebugUnitTest、assembleDebug、lintDebug 成功，40 项单测通过，lint 无问题。见 build-final.log、signature.txt、installed.txt、tests.csv 和 UI_REVIEW_CHECKLIST.md。

沿用 SQLite v6，PK 直接查找全部未整理照片，已入组照片不重新匹配。扫描与手势提交分离，每批只在写入期间占用提交锁。已公布的组保持固定，因此分批边界可能把相似图片分为不同组。换回逐张整理开启新一轮会替换 PK 排列，已处理的结果继续保留。左滑整组待删、右滑保留单张、上滑收藏。设置仅控制红色垃圾桶按钮。没有调用系统回收操作。真机和大图库表现待验。

# Picky V0.4.0 调试候选版

应用源码 8718368，前序 99458e9、13238bb。交付 delivery/v040/Picky-0.4.0-debug.apk，versionName 0.4.0，versionCode 5。SHA-256 0C16DE41B452628F37A9F2FDEE0370C28DDFE21E0DB64985D86A81F2FD7D19CD。v2 验签成功，模拟器安装包哈希一致。离线 testDebugUnitTest、assembleDebug、lintDebug 成功，35 项测试通过，lint 无问题。见 build-final.log、tests.csv、signature.txt、installed.txt、UI_REVIEW_CHECKLIST.md。

SQLite v5 将旧版最后一轮的决定补入长期记录，已有复核结果优先。v6 记录 PK 组与文件移动时共同提交的其他照片。新轮次替换当前排列和撤销历史，保留长期记录。临时收藏、待删除与保留共用一份本地分类，复核改动优先于历史。清除应用数据会丢失本地分类。相似度和目录识别使用本地启发式规则。真机、多厂商图库、大规模相似度表现和授权变化中的异常恢复仍待验。

# Picky V0.3.1 调试候选版

源码 74bb470，前序 6a678a9、edb48e6。交付 delivery/v031/Picky-0.3.1-debug.apk，versionCode 4，SHA-256 57A5B07007FA654EDF4A7C8C98CAE6CE9AFA17DA3F50E2D4CDAF6D9226DA662F。签名 v2 通过，安装后设备哈希一致。离线 testDebugUnitTest、assembleDebug、lintDebug 成功，27 项单测、lint 均通过。见 build-final.log、tests.csv、signature.txt、installed.txt、UI_REVIEW_CHECKLIST.md。基线 0.3 包哈希 5DAA6EB8 开头。

撤回默认关闭。临时收藏的移动与当前整理进度独立，SQLite v4 为移动恢复记录新增 review 字段。开启撤回后，临时收藏本次打开期间可撤回最近一批成功存入的照片。新相册路径保存在 DataStore，首次存图时才创建系统目录。可选媒体管理会影响系统回收提示，必须保留应用内确认。隔离模拟器已关闭。

# Picky V0.3 调试候选版

应用源码 a09bde3，前序 160d56e 月份多选与 79a87a8 设置。交付 delivery/v03/Picky-0.3-debug.apk，SHA-256 5DAA6EB8BB2A02DF006327126D03D3C4C99CCDB4B063FD1F7F01AFF506FF5665。离线 testDebugUnitTest、assembleDebug、lintDebug 成功，23 项单测通过，lint 无问题。最终构建见 build-candidate.log，v2 验签和模拟器安装哈希见 signature.txt、installed.txt。基线重新覆盖安装 v02-b11 并核对 18F23AA4 开头的哈希。各阶段截图和未测项见 UI_REVIEW_CHECKLIST.md。

按用户确认，本版新增仅对明确选中的目标执行原图移动，单张请求系统写入授权。撤销使用原目录再次请求，取消不推进。数据库 v3 迁移保留旧队列与历史。MediaStore 与 SQLite 之间使用待确认记录，恢复只核对路径，不自动发起文件操作。旧版冷启动连续撤销等待时间未专门优化。真机、大图库及异常恢复仍待验。

# Picky V0.2 开发记录

## 批次 11 · 冷启动撤销诊断

起点 45fddce，候选源码仍为 92c624b。仅提交诊断记录及动效验收说明，未改业务、触控或队列。恢复原源码后离线 testDebugUnitTest assembleDebug lintDebug 成功，19 单测及 lint 通过。delivery/v02-b11/Picky-0.2-debug.apk 已验签、覆盖安装、核对设备哈希，SHA-256 18F23AA45641EC8F8217CF772D7466F9719A9BFE0AB01EFDA9E1DF3D89C760A1。重构建与 b10 哈希不同，apk-check.txt 记录 classes5.dex 不同，候选不含 Undo11。timing-only.apk 仅供诊断，禁止交付。

三组冷态与三组暖态已复测，见 UI_REVIEW_CHECKLIST.md、trace.txt、taps.csv、checks.txt、buttons.png、undo.mp4。冷态第二次 DOWN 均在等待上一张加载的禁用期，三击 3→1。热态三击 3→0。启用 15 次全部各提交一次，禁用 3 次均无提交。独立录屏轮第二击仍处于动画忙态。干净候选 cleanCold 同样 3→1，cleanRetry 补点归零。仅在测试脚本把第一段间隔改 1.5 秒、第二段仍 0.8 秒，cleanSpaced 冷态回到 0。保留现有安全锁，未优化等待时长。AVD 已关闭。

恢复先查 git status、git log -3 及本记录。下一批做固定素材三轮性能、大图库与交付核查。首个撤销可用窗口仍长，应区分动画启动、数据库与历史加载再决定是否预取。真机触感、高刷、物理空图库及普通竖拍仍待测。此前回收确认入口拒绝不重试。

## 批次 10 · 0.2 调试候选，冷态撤销待查

起点 c94250f，代码 92c624b，审查记录 deec16f。versionCode 2、versionName 0.2。只新增三个启用图标前景，未改粒子、底色、禁用、手势、业务与系统栏。最近离线 testDebugUnitTest assembleDebug lintDebug 成功，19 项单测无失败，lint 无问题。项目审查 Skill 校验通过。

交付 delivery/v02-b10/Picky-0.2-debug.apk，SHA-256 D807A397E046713E985F995DFA1AE022EEB982B2030EB01DAF86FDAFD7EAAA28。与 b08 相同证书，v2 验签、实际覆盖安装、设备哈希通过。未上传。测试只使用只读 Picky AVD，已关闭。

- 详见 UI_REVIEW_CHECKLIST.md 批次 10。操作盘纯色对比度 3.91 / 4.00 / 4.14。末张、长图、横图、方图、旋转、后台和重启、无授权及部分授权有截图。TailCases 16 项和 UpCases 8 项进度检查通过，录像 record/swipes.mp4。30 组照片区像素一致。
- 阻断最终验收：冷启动恢复 3/16 后三次点击撤销（间隔 800ms）仅回到 1/16，补点后 0/16。热态同节奏成功。保留 tripleUndo、undoDone、warmUndo 与 identity.csv。未定位原因，不推断漏事件或重复提交。
- 恢复先核对 git status、git log -3、上述文档与安装包。下一批优先复现冷态撤销，核对每次输入、busy、前图加载、动画结束与 publish。再独立三轮性能和大图库测试。未测项包括普通竖拍、物理空库、权限恢复、加载中输入、真机触感和高刷。回收确认入口此前审批拒绝，勿重试，交人工验收。保留各批证据。

## 批次 09 · 设计规范、动效契约与审查 Skill

起点 a67dd12，规范提交 a5b9e2f。仅文档与项目 Skill，应用源码仍为 c5ad7bb，versionName 0.1。最近成功构建沿用批次 08 最终修正版，assembleDebug、19 项单测与 lintDebug 通过。本批未重建，实装 delivery/v02-b08/Picky-b08-debug.apk 并核对 SHA-256，见 delivery/v02-b09/verified.txt。

- 更新 DESIGN_SYSTEM、MOTION_GUIDELINES、UI_REVIEW_CHECKLIST、AGENTS、README、ROADMAP。项目 .agents/skills/ui-design-review 已由 skill-creator 初始化并通过 quick_validate.py。核对 9 个语义色、动效常量、顶升五点、相对链接及 26 项检查，见 audit.txt。未在新会话实测自动触发。
- Android 15 只读 AVD 复测长图反向、旋转、576×1520 双倍字体滚动和跨月、重启继续、待删预览返回与收藏列表。详见 UI_REVIEW_CHECKLIST.md。已恢复尺寸、字号与旋转，模拟器已关闭。
- 风险：三个操作图标与盘底对比度 2.93/1.60/2.21，低于 3:1。旋转后系统三键偏淡。审批拒绝触发 4 张回收确认的自动化点击，未执行，确认与取消未验证。权限、空库、普通竖图、大图库、加载失败、真机触感、高刷和 60Hz 仍待验。

下次先读本记录，核对 git status 与 git log -3。优先修复图标对比度、复测系统栏，按下一批授权更新候选版本并离线构建、核对安装包。以独立目录保存最终功能矩阵、截图、录屏和性能数据，勿覆盖 b08 或以旧结果代替新版本。

## 批次 08 · 窄屏和横屏审查

起点 3a96966。4d8762b 增加年份与全选分组换行、月份与数量分隔、短窗口紧凑操作区和主题尺寸。此中间版本出现右滑后画面停滞，勿交付。c5ad7bb 恢复原整理页 Box，改按窗口配置高度判断。离线 assembleDebug、19 项单测及 lintDebug 成功，delivery/v02-b08/Picky-b08-debug.apk 为修正后版本，见 rebuild.log、lint.log。

实测见 UI_REVIEW_CHECKLIST.md。afterNarrow、afterRange、afterLand 为中间版布局对比，最终版 verifyLand、verify0、verify1、verifyUndo 确认横屏适配及 2→3→2，doubleKeep、doubleUndo 确认 2→4→2，按钮恢复。仅用隔离测试图片，AVD 已关闭。未验证权限、空库、普通竖图、真机及性能达标。

恢复查 git status、git log -3 和本记录，优先复核最终版大字体、旋转系统栏、反向与长图切换。补齐缺失状态截图，再更新设计和动效规范及项目审查 Skill。

## 批次 07 · 顶栏避让和减动效

起点 876244f，代码 1b9b68b。离线 testDebugUnitTest assembleDebug lintDebug 成功，19 项单测通过，lint 无问题。交付 delivery/v02-b07/Picky-b07-debug.apk，同目录保存 build.log、截图、录屏和原始测量。

- SortScreen 将 EdgeDust 锚定照片容器，排除顶栏与底部按钮。金色粒子限于容器顶部 26dp 或高度 10% 中较小者，红绿沿侧边。粒子可叠在照片边缘。保留固定池与自然消退，收藏首次越过原始阈值共用触觉事件，最多追加 5 粒。单测覆盖反复越线与数量上限。
- 监听系统 animator_duration_scale，归零时停发粒子、以静态边线反馈，去掉倾角和顶升缩放位移，保留跟手和透明度。只读 Picky AVD（Android 15，720×1520，软件渲染，16 张测试素材）同进程默认→0→默认已验证，测试后恢复原设置并关闭模拟器。
- headers.png 从上至下为 b06、普通、减动效、恢复。checks.txt 对比红色与金色手势顶栏 y=48..139，旧版有差异，新版三组均无差异。sides.png 左红右绿，各四列顺序同上。normal.mp4、reduced.mp4 包含转向、重复越线和取消。减动效视频末尾未完整覆盖撤销，另用 reduced-up/results.txt 与截图核对，8 项进度断言通过，包括临界上下、取消、反向、转向收藏与两次撤销。
- 固定脚本普通首轮与构建重叠，375 帧，卡顿 17.87%，P50/P90 34/48ms。减动效 143 帧，11.89%，22/34ms。恢复普通后 331 帧，6.34%，26/32ms。三组静置 2 秒帧数均未增加。样本与动画时长不同，不能推断性能提升。60Hz、真机触觉、高刷、其他尺寸仍待验证。

恢复先查 git status、git log -3 和本记录。下一批按实际页面审查首页、整理、列表、预览和异常状态，建立设计规范，对照代码和截图。交接耗时仍需独立复测。

## 批次 06 · 边缘粒子

起点 0501cfd，代码提交 f36424c。离线 testDebugUnitTest assembleDebug lintDebug 成功，18 项单测通过，lint 无问题。APK 和证据位于 delivery/v02-b06/。未改手势阈值、相片交接或业务状态。

- EdgeDust.kt 原先按每帧缺口补发，现按经过毫秒累计配额。目标上限仍为 84，复用 168 个槽，满池跳过发射，不覆盖仍存活的粒子。换边只重置配额，已出生粒子按原方向衰减。零进度且无余粒和光晕时停止帧循环，空池不绘制。首帧仍按 16 ms 估计，长帧按 80 ms 封顶，未验证实际高刷设备。
- Trail 集中配置。左侧红点寿命 210–379 ms，细小、短促散开。右侧绿点 410–619 ms，贴边向上流动。顶部金点 370–599 ms，向上浮至边缘。突破沿用原阈值反馈，不额外增加爆发。PickyTheme.Dust 光晕深度 62→34 dp、峰值透明度 .48→.18。验证等时长分帧发射、转向保留、尾帧耗尽和重启。
- 录屏 edges.mp4 与 sequence.txt 覆盖单次手势左→右→上换边、取消、重新发射与三次提交撤销。结束时恢复 0/16、待删 4、收藏 2。安装后 SHA-256 与 Picky-b06-debug.apk 一致。Android 15 只读 Picky AVD，SwiftShader 720×1520。单独 full/ 固定序列 422 帧中 22 帧卡顿（5.21%），P50/P90 为 27/36 ms，静置两秒仍为 422 帧。没有证明稳定 60 Hz 或性能提升。

- 同一整理会话覆盖安装 b05 对照。edge-crops.png 上方为红旧、红新、绿旧、绿新，下方为金旧、金新。截图时粒子随机分布，旧红帧仅见明显光晕，不能按单帧比较总数。新版光晕明显收窄，少量金点仍经过顶部进度文字。before-idle 与 after-idle 在 y=65..1439 区域无像素差异。frames.jpg 为实录抽帧，末尾空格由拼图补齐。只读模拟器已关闭。

### 恢复入口

核对 git status、git log -3 和本记录，按批次 01 启动只读 Picky AVD，安装 delivery/v02-b06/Picky-b06-debug.apk。用测试图库在新目录复跑 hold.txt 中的设备手势和 Measure-Picky.ps1 的 -TailCases、-UpCases。复核金点与进度文字的间距、连续快速换向和高刷新率发射密度。未测真机、减少动态效果和长时间内存表现。后续页面与设计规范仍待处理。

## 批次 05 · 三向手势物理

从 7a4219e 开始，代码提交 57ca27c。最新 HEAD 用 git log -1 核对。离线 testDebugUnitTest assembleDebug lintDebug 成功，17 项单测通过，lint 无问题。交付目录 delivery/v02-b05/。Picky-b05-debug.apk 与已安装包的 SHA-256 一致，旧 APK 未覆盖。仅用 Android 15 Picky 只读模拟器、SwiftShader、720×1520 和 16 张测试图，沿用批次 04 的测试顺序。

- CardMotion.rawOffset 记录扣除触摸容差的累计位移，真实触点用于速度。SwipeRules 仍按原距离、方向及速度判定，顶升和单次阈值触觉使用原始进度。保留批次 03 的 UP 末段和取消处理。visualOffset 只用于画面、飞出起点和回弹。
- DragPhysics.kt 左右跟随系数 .995/.98，按横向占比抑制纵向偏移，旋转上限 ±8°，纵向主导时保持水平。左、右、上飞出速率参数 4.05、3.75、4.5，时长仍限 180–275 ms。上滑按阈值归一化，阈值前距离 p−.15p³，斜率从 1 降至 .55，阈值后平滑回升至接近 1。飞出按映射斜率调节初速，无延迟或帧率控制。
- compare.jpg 第 1/2 行为旧/新静止至 125%，第 3/4 行为旧/新 150%、反向 75%、临界松手前、回弹、收藏和撤销。measure.py 从截图匹配照片中心像素，displacement.csv 原始估计 60/120/179/240/299/359 px 对应实测 59/116/164/204/251/308 px。反向 75% 同为 164 px。回弹与撤销后应用区域像素复原。before.mp4、after.mp4 与 motion.jpg 为实录和抽帧。
- tail/results.txt 原 16 项进度校验通过。up/results.txt 新增 8 项校验通过，含约 238 px 未触发、240 px 触发、跨阈值取消、反向退回、换轴收藏和撤销。up/check.jpg 核实收藏 2→3、撤销恢复。触觉一次性逻辑有单测，真机触感、刷新率和多指未验。
- 同一手势序列三轮（首轮测位移后，第二轮重装冷启动，第三轮热态）。旧版卡顿 16/416、28/367、28/424，P50 27/30/29 ms，P90 36/42/36 ms。新版卡顿 26/419、27/365、20/427，P50 30/31/30 ms，P90 38/42/36 ms。六轮结束画面均回到相同应用区域。未证实性能提升或稳定 60 Hz。

### 恢复入口

先核对 Git 状态和本记录，按批次 01 启动只读 AVD 并安装本批 APK，选全部测试图进入 0/16。分别用新目录执行 tools/Measure-Picky.ps1 的 -TailCases、-UpCases 和完整计时。下批精修粒子，保留原始进度、单次触觉、UP 修复和顶升门控。复查静止绘制、跨阈值发射与衰减、反向与换轴时粒子连续性，避免放大交接峰值。本批只读 AVD 已关闭。

## 批次 04 · 顶升与交接

从 69b0953 开始，代码提交 ada033a，最新 HEAD 用 git log -1 核对。离线 testDebugUnitTest assembleDebug lintDebug 成功，14 项测试通过，lint 无问题。交付在 delivery/v02-b04/，Picky-b04-debug.apk 与模拟器安装包 SHA-256 一致。原版与 b03 保留。只读 Android 15 Picky AVD 已关闭。

PhotoLift.kt 用线性进度和 smoothstep 各半插值。0/25/50/75/100% 时深度透明度约 .35/.50/.70/.88/1，缩放 .90/.92/.95/.98/1，下移 24/19.1/12/4.9/0 dp。前 18% 再乘连续显现因子，静止实际透明度为 0。SortScreen.kt 去掉黑色遮罩，沿用 photo.key、预取、原比例和 graphicsLayer。当前照片的无障碍描述移到已加载前景容器，FittedPhoto 无需随角色更换描述和绘制修饰符。未实测重组次数和读屏体验。未动手势判定、飞出速度、粒子或图库行为。

### 视觉与性能证据

- 只在测试 AVD 临时固定前五张图，随后用 b03 和新 APK 依次覆盖安装，复用同一会话。fixture.patch 不在交付 APK 中。before.jpg、after.jpg 各行依次为横→竖、竖→横、横→长截图、长截图→横。列依次为静止、约 25/50/75/100%、反向 50/10%、取消、接管和撤销。进度按 720 px 宽、约 14 px 触摸容差和 201.6 px 阈值估算。compare.jpg 按 25/50/75% 分三对，每对左旧右新。before.mp4、after.mp4 为实际录屏，handoff.jpg 末尾黑格为拼图填充。
- checks.csv 四组新旧静止、取消和撤销在 y=65..1439 区域完全相同。50% 正反向在 x≥160 的照片区域一致，左缘粒子有变化。100% 已露出区域与接管后对应采样区平均绝对 RGB 差不超过 0.016（0–255）。每组推进一次、撤销回原图，录屏连续四次撤销回到首图。未排除所有瞬时闪帧。
- 同脚本、720×1520、SwiftShader，录屏与计时分开。before-full 为 17/443 卡顿（3.84%），P50/P90 27/34 ms。after-full 为 19/434（4.38%），30/36 ms。分段左滑 UI 峰值旧 125/56.8/58.5 ms，新 113.2/59.8/66.8 ms。撤销旧 68/42.2/20.5 ms，新 58/45.3/52.3 ms。峰值未全部落在交接帧，未证实性能改善，60 Hz 仍待验证。

### 继续工作

先查 Git 状态与本记录，按批次 01 启动只读 AVD，并安装本批 APK。用新目录运行 Measure-Picky.ps1 的 -TailCases、-Stages、整段及 -Record，参数和验收说明见前批。优先保留批次 03 的有效 UP 判定。分向物理需把原始位移与视觉阻力分开，继续复核交接耗时、撤销和轻触反向，不用降低阈值弥补性能问题。真机、高刷和其他项目验收项仍待做。

## 批次 03 · 已修复有效抬手末段丢失

起点 84e2c26，修复与回归工具提交 5df3fc1。最新 HEAD 以 git log -1 为准。离线 testDebugUnitTest assembleDebug lintDebug 成功，11 项单测通过，lint 无问题。Android 15 Picky 只读 AVD，720×1520，SwiftShader。证据均在本地 delivery/v02-b03/。Picky-b03-debug.apk 仍用 0.1 版本名，安装后 SHA-256 和交付副本一致，原版另存未覆盖。

- before/events.txt 记录同一次慢左滑。Android 收到 x=360 的 DOWN、x=148.55 的末次 MOVE 和 x=36 的 UP。原拖动回调只累计到 −197.4 px，未达到 201.6 px，未取消也未提交。CardMotion.kt 改用 Compose 公共手势 API 等待拖动或取消，保留起步触摸容差，正常 UP 只补最后的 positionChange，随后判定一次。取消分支直接回弹。阈值、速度规则、顶升和粒子参数未改。
- 临时日志已移除，raw.patch 留作诊断。cold1–3、warm1–3 每轮均为 −310 px，一次 REMOVE 和一次 undo。trials.jpg 左起为修复前和修复后六轮。warm 事件按进程累计，查看各文件最后一轮。gestures/events.txt 中 Android CANCEL 发生在已过阈值时，cancelled=true、action=null。
- 无探针 APK 的 tail/results.txt 共 16 次进度校验通过（起点、9 种输入、6 次撤销）。tail/check.jpg 依次为取消、抬手反向、低于阈值、稀疏末段、反复跨阈值、斜向、快左、快右、上滑。首图猫原在收藏，左滑时待删 4→5、收藏 2→1，撤销后恢复。分段截图另见 final-trials.jpg。
- 最终 APK 三次进程冷启动，每次短上拖取消后慢左再撤销，随后各跑两轮热态。stages、stages2、stages3 共 9 次均只前进一张并恢复。frame-check.txt 比较 27 张截图的 y=64..1439 区域与各自预期状态，无像素差异。movie/swipes.mp4 为单独录屏。full/frames.txt 实测 435 帧、35 帧卡顿（8.05%），P50/P90 为 28/40 ms，静置两秒仍为 435 帧。左滑 UI 峰值冷态 77.8–91.2 ms、热态 55.4–72.4 ms，撤销最高 114 ms。只确认输入修复，交接耗时和稳定 60 Hz 仍待解决。
- 恢复先查 git status、git log -3 和本记录。按批次 01 启动只读 Picky AVD，安装本批 APK，选 16 张测试图并停在 0/16。运行 .\tools\Measure-Picky.ps1 -OutputDirectory delivery/v02-b04/tail -TailCases，其他模式分目录执行。下批顶升需验证原比例、静止不露底、拖回同步、交接与撤销，继续对照帧时间。多指切换、真机触觉和高刷未测。本批 AVD 已关闭。

## 批次 02 · 交接时序与首次漏滑（历史记录）

从 1e7216a 开始，分析工具提交 37c9d41。最近 HEAD 用 git log -1 查询。应用源码已恢复，无探针、无交互参数修改。离线 testDebugUnitTest assembleDebug lintDebug 成功（final-build.log），XML 10 项全通过，lint 无问题。只读 AVD 已关闭。未验证真机和稳定 60 Hz。

同一 Android 15 Picky AVD，720×1520、SwiftShader，全部 16 张测试图一次洗牌，首两张为火箭和蓝色横图。每轮撤销，覆盖安装原 APK 后恢复同一会话。证据在本地 delivery/v02-b02/，包括 deck.png、original.png、movie/swipes.mp4、movie.jpg、各组原始日志和截图。录屏单独采集。下表为相同 Measure-Picky.ps1 整段手势，按轮列出卡顿帧/总帧、卡顿率和 P50/P90（ms）。

| 版本 | 1 | 2 | 3 |
| --- | --- | --- | --- |
| 交接探针 full1–3 | 46/407，11.30%，29/40 | 51/410，12.44%，30/38 | 47/417，11.27%，30/40 |
| 交付原版 original1–3 | 47/410，11.46%，31/42 | 90/363，24.79%，32/48 | 52/409，12.71%，30/40 |

不同热身、主机负载和探针开销限制比较，不能据此宣称改善。full-events.txt 尾部三轮均按删除、撤销、保留、撤销、收藏、撤销提交，未见重复。repeat/check.jpg 三轮进度 0→1→0，待删 4→5→4，收藏保持 2。

### 交接帧定位

- repeat/timeline.csv 三次有效左滑中，UI 峰值 38.81、38.91、42.00 ms，撤销 28.07、33.08、32.36 ms。六次峰值均包含 SortScreen 新 scope 和照片组合。对应 IssueDrawCommandsStart 到 FrameCompleted 分别 10.04、9.32、10.76 和 19.81、11.73、14.92 ms，含等待，不代表纯 GPU 时间。publish 标记区间约 0.33–1.48 ms，不含此前数据库等待。
- 切换前后 ready 为真。左滑时新加载的是预取队尾，三次均 MEMORY_CACHE。撤销峰值未出现加载事件。onLoading 仅指 Coil 状态回调，无法据此确认请求开始时间。数据只把热点缩小到交接重组和绘制阶段，尚不能独立归因于作用域重建、单个组件或解码。冷启动后的 probe 有效左滑两次峰值 77.4、64.1 ms，clean 原版为 77.0、75.3 ms，首轮均未提交，需分开报告。
- 探针补丁为本地 probe.patch 和 release.patch，分别基于未修改的应用，勿叠加。用 git apply --check 核对后单独应用并离线构建，按批次 01 的 -Stages 操作，保存对应 adb logcat -d -v raw PickyProbe:I '*:S' 或 PickyRelease:I 的输出为分段目录下 UTF-8 events.txt，完成后反向应用补丁。运行 python tools/align_frames.py <分段目录>，不带 events.txt 也可分析帧。以 System.nanoTime 对齐相邻 HandleInputStart，after_ui 含帧间空档，事件行按 sample 和 frame 去重。probe、repeat、clean 共 27 项 UI 峰值与原脚本交叉验证一致。

### 下批入口

1. 从 Git 状态和本记录恢复。先查 probe/check.jpg、clean/check.jpg 与 release/events.txt。每次新安装后先短上拖取消再慢左，三个分段组首次左滑均未改变计数。原版 clean/left1 为 18/34 卡顿，P90 250 ms，绘制命令到帧完成一度达 378 ms。release 组首次左滑脚本从 x360 到 36，松手时累计仅 198.7 px，低于 720×0.28=201.6 px，最后移动已过 391 ms，未取消、未提交。接着两次累计 308.7、312.1 px，均提交。未记录真实 ACTION_UP 坐标，不能确定是注入、分发还是手势处理丢失尾段。
2. 冷启动复现时同时记录 DOWN、最后 MOVE 与 UP 坐标及时间，核对触摸阈值和取消路径，先区分 ADB 输入与 Compose 累积差异，勿降低阈值掩盖问题。交接性能单独试验，可先量化照片层在角色不变时的重复组合，保留图片身份、预取和撤销。固定首图、分冷热各三轮复测，继续使用新交付目录。设计、手势精修和其余验收仍待做。

## 批次 01 · 性能基线（历史记录）

应用起点 d965b56，工作树当时干净。最近脚本提交 44447d7，当前 HEAD 用 git log -1 核实。本批仅新增测试工具与记录，应用仍为 0.1。周额度和五小时额度不可读。

最近离线增量构建 testDebugUnitTest assembleDebug lintDebug 成功，51 项中 50 项已是最新。XML 共 10 项测试，零失败和错误，lint 无问题。构建产物、交付 APK 和已安装包 SHA-256 均为 38E662B87D5CE4D0F31634D88DD14B69D302E6FE15A3943676F53FBA58D6EAAE。Android 15 Picky AVD，WHPX、swiftshader_indirect、720×1520，启动 MainActivity 冷启动一次 2622 ms。

### 证据与结果

本地 delivery/v02-b01/ 未纳入版本控制。build.log 为构建日志。source.jpg 为原 18.51 秒录屏每秒两帧抽样。home.png 为冷启动恢复的单张会话，months.png、start.png、deck.png 记录从月份页选全部 16 张测试图片并开始整理。movie/swipes.mp4 与 movie.jpg 为独立录屏和抽帧，末格空白为拼图补齐。长截图拖动时可见横图从两侧露出，取消后收回。stages/check.jpg 中三轮均由 0/16、待删 4 变成 1/16、待删 5，撤销恢复原图和计数。抽帧不能排除单帧闪烁。

固定序列为小幅上拖取消、慢左、撤销、快右、撤销、上滑、撤销。各目录有原始帧日志、手势与结束截图。录屏与计时分开，静置两秒后复查。

| 采样 | 系统卡顿帧 / 总帧 | P50 / P90 ms | 静置后总帧 |
| --- | --- | --- | --- |
| run1 | 28 / 300 (9.33%) | 32 / 44 | 300 |
| run2 | 32 / 428 (7.48%) | 31 / 42 | 428 |
| run3 | 22 / 434 (5.07%) | 31 / 38 | 434 |

历史样本 16/319、P50/P90 21/32 ms，手势条件不同。当前三轮同版波动明显，未证实稳定 60 Hz 或性能改善。run3、movie2 和 repeat 分别验证最终脚本三种模式。

分段各测两组，每组三轮。只统计 framestats 中 Flags=0 的可用行，以 HandleInputStart 至 SyncQueued 估计 UI 阶段耗时，按首个可用 IntendedVsync 计时。stages 中左滑峰值 31.2–38.5 ms，撤销 20.1–24.6 ms。repeat/peaks.csv 中左滑峰值 24.7–35.1 ms（约 1.00–1.03 秒），撤销 24.0–26.9 ms（约 0.35–0.37 秒），取消 7.6–9.1 ms。可用行与系统总帧数可能不同。峰值靠近交接，尚未判明重组、加载、布局、粒子或渲染各自贡献。

### 恢复与下一批

1. 先读本记录、git status --short、git log -3 和 delivery/本机构建.md。检查 adb devices 与 AVD 名，避免重复启动。只使用测试 AVD，在文档启动参数后加 -read-only -no-window -no-audio -port 5562。只读副本退出后会丢弃本轮状态。打开 com.picky/.MainActivity，退回月份，勾选全部照片并确认新一轮。洗牌顺序不固定，先记录首两张比例，再在同一会话内做前后对比。
2. 在整理页 0/16、按钮可用、adb 在 PATH 时从项目根运行以下命令，目录须为新目录。也可传 -Adb 指定 SDK 的 adb.exe。每轮确认结束图、进度和队列一致，脚本不自动识别页面或纠正漏手势。

```powershell
.\tools\Measure-Picky.ps1 -OutputDirectory delivery/v02-b02/before -Stages
.\tools\Measure-Picky.ps1 -OutputDirectory delivery/v02-b02/full
.\tools\Measure-Picky.ps1 -OutputDirectory delivery/v02-b02/movie -Record
```

3. 优先跟踪 CardMotion.commit 调用点、PickyModel.publish、SortScreen 的 keyed scope 和 FittedPhoto 加载回调与峰值的时序。先定位再单变量改动，同会话重跑并比较峰值与画面。严禁操作真实图库。
4. 待做顶升、分向物理、粒子、全页 UI、设计和动效文档、审查技能及完整回归。真机触觉、高刷、连续操作、部分授权、空库、大库、内存与逐帧连续性待验。
