# Picky V0.2 开发记录

## 批次 02 · 交接时序与首次漏滑，待单变量验证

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
