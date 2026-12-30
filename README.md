# Picky · 挑挑

Android 11+ 离线照片整理原型。选月份，完整看图，左右滑动分拣，上滑临时收藏或移入相册。应用不申请网络权限，不接入账户或统计服务。

## 打开与构建

用 Android Studio 打开仓库根目录，使用 JDK 17、SDK Platform 35、Build Tools 35.0.0 和仓库内的 Gradle 8.10.2 Wrapper。首次同步需要下载依赖。设置 ANDROID_HOME，或让 Android Studio 生成 local.properties。

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug lintDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Debug APK 在 `app/build/outputs/apk/debug/app-debug.apk`。本地交付目录 `delivery/` 另存安装包、源码压缩包、截图、录屏和性能采样，不进版本库。测试图片由模拟器提供，不随 APK 分发。

## 使用

- 授权全部照片或在 Android 14+ 只授权部分照片。月份以本地拍摄时间为准，缺失时依次使用修改和入库时间。点按逐月切换，支持跨年多选。长按有照片的月份并划过其他月份可追加选择，空月份跳过。
- 左滑加入待删除，右滑保留，上滑临时收藏，下滑回弹。底部三个按钮顺序相同。顶部显示已处理数和总数，设置中启用「添加撤回功能」后，右上角可按操作顺序撤回，整理结束后仍可使用。
- 点击底部队列，点图预览并移出。开启撤回后可在移出提示条中撤回。重新整理同一张时，新的决定替换它的旧分类。临时收藏仅存本机，保留不改原图。
- 待删除只做标记。复核后点击移入系统回收站，每批最多 200 张，需在应用内确认，是否再次弹出系统确认取决于媒体管理权限。取消保留队列。系统已回收的照片请从系统回收站恢复。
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

## V0.3 设置和相册

- 在月份页或整理页点齿轮。外观可跟随系统，也可固定浅色或深色。底部三个操作按钮可分别关闭。滑动和两个复核入口保留。
- 拖动判定力度默认 100%，可调 60% 至 150%。点「无感调节」，用一张已授权的照片试拖到希望触发的位置，松手后点应用。试拖不写进度，返回可放弃。
- 在设置中管理「收藏夹相册」。底部最多显示四个，点「配色」可换底色。点底部相册看系统目录中获授权的照片。照片按存储卷和相对路径识别，应用无法枚举云端分组或其他应用创建的空目录。
- 上滑达到判定距离后，可左右滑到目标。中间星标或轻甩只加入临时收藏，选中相册时会显示目标路径。松手并同意系统单张授权后，原图将移到目标目录，原目录中不再保留副本。支持同一存储卷的 Pictures 和 DCIM 子目录。当前目录不列为目标。
- 撤销移动也会请求系统授权。取消保留原进度。新一轮替换撤销历史后，以前的移动不会自动还原。若图库被其他应用更改，先核对文件位置。

## V0.3.1

- 临时收藏内可点开单张后「存到相册」，也可从底部多选，每次最多 200 张。点目标相册即申请移动原图，成功后从临时收藏移出。当前目录、常见应用自动保存目录和不同存储卷不会作为目标。源照片仍可整理。
- 「新建相册」可预设 Pictures 下的相册，首次移入照片后系统图库才会显示。新建相册可在收藏夹设置中固定。名称过滤基于已知目录名，部分厂商目录可能遗漏。
- 「添加撤回功能」默认关闭。启用后可在整理页撤回上次决定，在临时收藏页撤回这次打开该页后最近一次存入的照片。离开临时收藏前完成批次撤回。粒子浓度可在 0% 到 150% 间调节。
- Android 12 及以上在「设置 → 移动照片确认」按需开启媒体管理和照片位置权限。Picky 不读取位置。媒体管理权限范围也涉及移除媒体，开启后系统可能不再额外询问回收操作，应用内复核仍保留。随时可以在系统设置中关闭。未开启时批量移动可合并授权，Android 11 使用系统逐次确认。

## V0.3.1 验收入口

当前为 0.3.1 调试候选版（versionCode 4）。本地交付包 delivery/v031/Picky-0.3.1-debug.apk 需使用相同签名才能覆盖原安装。以 app/build.gradle.kts 的 versionName 为准。恢复开发先读[当前进度](docs/DEVELOPMENT_STATUS.md)。核对[设计系统](docs/DESIGN_SYSTEM.md)、[动效公式与测量](docs/MOTION_GUIDELINES.md)、[页面证据](docs/UI_REVIEW_CHECKLIST.md)。

重要界面修改调用 [$ui-design-review](.agents/skills/ui-design-review/SKILL.md)，从实际安装包采集对照截图和手势录屏。隔离测试机准备好脚本要求的 0/16 会话后运行 tools/Measure-Picky.ps1，分别进行普通计时、-Record、-TailCases、-UpCases，每次指定不同的 -OutputDirectory 与正确的 -Adb 路径。该脚本会操作测试队列。新证据不覆盖既有交付，未测项单列。
