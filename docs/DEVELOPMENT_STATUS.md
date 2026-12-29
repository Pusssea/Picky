# Picky V0.2 开发记录

## 批次 01 · 性能基线已采集，等待交接分析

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
