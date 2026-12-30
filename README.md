# Picky · 挑挑

Android 11+ 离线照片整理原型。选月份，完整看图，左右滑动分拣，上滑临时收藏。应用不申请网络权限，不接入账户或统计服务。

## 打开与构建

用 Android Studio 打开仓库根目录，使用 JDK 17、SDK Platform 35、Build Tools 35.0.0 和仓库内的 Gradle 8.10.2 Wrapper。首次同步需要下载依赖。设置 ANDROID_HOME，或让 Android Studio 生成 local.properties。

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug lintDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Debug APK 在 `app/build/outputs/apk/debug/app-debug.apk`。本地交付目录 `delivery/` 另存安装包、源码压缩包、截图、录屏和性能采样，不进版本库。测试图片由模拟器提供，不随 APK 分发。

## 使用

- 授权全部照片或在 Android 14+ 只授权部分照片。月份以本地拍摄时间为准，缺失时依次使用修改和入库时间。点按逐月切换，支持跨年多选。长按有照片的月份并划过其他月份可追加选择，空月份跳过。
- 左滑加入待删除，右滑保留，上滑临时收藏，下滑回弹。底部三个按钮顺序相同。顶部显示已处理数和总数，右上角按操作顺序撤销。结束时仍可撤销。
- 点击底部队列，点图预览并移出。移出后可在提示条撤销。重新整理同一张时，新的决定替换它的旧分类。临时收藏仅存本机，保留不改原图。
- 待删除只做标记。复核后点击移入系统回收站，每批最多 200 张，需在应用和系统分别确认。取消保留队列。系统已回收的照片请从系统回收站恢复。
- 退出整理页后可从首页继续。直接关闭应用后重新启动可恢复当前轮次。开始新一轮会提示替换上次进度和撤销历史，之前的队列保留。

## 工程索引

`app/src/main/java/com/picky/` 下的 MainActivity 处理系统入口、权限与页面切换，PickyModel 负责状态与串行提交。

| 目录 | 职责 |
| --- | --- |
| data | MediaStore 查询，SQLite 事务保存洗牌顺序和逐张记录，DataStore 保存恢复偏好 |
| domain | 月份范围、会话、撤销与分类规则 |
| ui/screens | 月份、整理和队列复核 |
| ui/components、ui/theme | 公共控件、PickyTheme、图标和粒子外观 |
| ui/gesture | SwipeRules.kt 决定方向与阈值，DragPhysics.kt 将原始拖动映射到视觉位移和初速 |
| ui/animation | CardMotion.kt 管理飞出与撤销，PhotoLift.kt 控制顶升，EdgeDust.kt 绘制边缘反馈，ReducedMotion.kt 监听系统动画设置 |
| app/src/test | 范围、洗牌、手势与会话 JVM 测试 |

详见 [设计约定](docs/DESIGN_SYSTEM.md)、[路线图](docs/ROADMAP.md) 和 [验收记录](docs/VERIFICATION.md)。

## V0.2 验收入口

当前为 0.2 调试候选版（versionCode 2）。本地交付包 delivery/v02-b10/Picky-0.2-debug.apk 需使用相同签名才能覆盖原安装。以 app/build.gradle.kts 的 versionName 为准。恢复开发先读[当前进度](docs/DEVELOPMENT_STATUS.md)。核对[设计系统](docs/DESIGN_SYSTEM.md)、[动效公式与测量](docs/MOTION_GUIDELINES.md)、[页面证据](docs/UI_REVIEW_CHECKLIST.md)。

重要界面修改调用 [$ui-design-review](.agents/skills/ui-design-review/SKILL.md)，从实际安装包采集对照截图和手势录屏。隔离测试机准备好脚本要求的 0/16 会话后运行 tools/Measure-Picky.ps1，分别进行普通计时、-Record、-TailCases、-UpCases，每次指定不同的 -OutputDirectory 与正确的 -Adb 路径。该脚本会操作测试队列。新证据不覆盖既有交付，未测项单列。
