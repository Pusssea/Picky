# Picky · 挑挑

Android 11 起可用的离线照片整理原型。按月份选择范围，左滑待删除，右滑保留，上滑临时收藏，下滑回弹。决定可撤销。只有复核待删队列后才请求系统移入回收站。

使用 Android Studio 打开仓库根目录。需要 JDK 17、Android SDK 35 与 Gradle Wrapper。

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

产物位于 `app/build/outputs/apk/debug/app-debug.apk`。开发步骤见 [路线图](docs/ROADMAP.md)。
