# Picky UI 审查清单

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
