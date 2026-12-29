---
name: ui-design-review
description: Review Picky Android Jetpack Compose UI, interaction and safety against real device evidence. Use for Picky UI audits, before accepting changes to layouts, typography, photo presentation, gestures, motion, permissions or review queues, and when updating the design system.
---

# Picky 界面审查

Let the layout do the explaining. Make it visual.

1. 在仓库根核对 git status、git log -3、AGENTS.md、PRODUCT.md 和 docs/DEVELOPMENT_STATUS.md。确认实际安装包对应的代码提交，区分中间版本和最终版本。读取 docs/DESIGN_SYSTEM.md、docs/MOTION_GUIDELINES.md 及同目录下的 [checklist.md](checklist.md)。
2. 按 docs/UI_REVIEW_CHECKLIST.md 确定本次涉及的页面和动作。重要 UI 修改必须从用户入口打开应用，先保留同设备、同内容的旧版参考。只使用隔离测试素材。若无法运行，给出可复现步骤并将视觉及交互列为待验证。
3. 将新证据放入独立的 delivery 子目录。记录提交、APK、设备/API、尺寸、字体倍率、方向、动效设置及素材。按原尺寸检查文字、边界和图标，再缩小看焦点。播放或抽帧检查手势的静止、拖动、反向、阈值、接管、撤销。计时与录屏分开。
4. 对照清单逐项标记通过、失败、未测或不适用。先处理误删、重复提交、失去返回和遮挡操作等风险，再处理可读性、层级、间距。每个问题写页面、触发步骤、证据文件或时间、用户影响、最小改动和复测标准。两轮无实质改善，回到证据重新定位。
5. 修改后重跑对应路径及撤销、取消、旋转等相邻路径。代码变更离线执行 gradlew.bat --offline testDebugUnitTest assembleDebug lintDebug。报告新旧差异和剩余风险，更新项目审查清单与开发记录。没有运行证据不得判定视觉、流畅性或触感通过。

## 证据定位

本地 delivery/v02-b07/headers.png、sides.png 检查粒子边界，v02-b08/verify0.png、verify1.png、verifyUndo.png 检查图与计数。v02-b08/photo1.png 是失败样本。v02-b09/narrow.png、scroll.png、range.png 用于双倍字体。若证据未随仓库提供，重新采集，不能用文件名代替查看。

0.2 候选版的操作盘参考图见 delivery/v02-b10/disks.png（上旧下新），测量数据见 contrast.csv。禁止用旧版截图代表新安装包。
