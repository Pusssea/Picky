# Picky
## Platform
Android 11+ 与原生 HarmonyOS 5.0.4+

## Stack
Android 使用 Kotlin、Jetpack Compose、MediaStore、Coil 和 DataStore。鸿蒙使用 ArkTS、ArkUI、MediaLibraryKit 和 ArkData。两个安装包独立授权。

## 使用场景
用户在手机上连续浏览某个时间段的生活照片和截图。完整看清每一张，单手分拣，随时反悔，中断后继续。关键体验是手指与照片同步、轻量的方向反馈和下一张的无缝顶升。只处理已授权的本机照片，用户始终掌握回收站操作。

## 0.4.3 整理入口
获得权限后直接从全部可访问照片中逐张清理。默认模式与选月使用同一筛选条件，跳过有整理记录或已收纳的照片。右上角「其他模式」提供选月、相似照片 PK 和两个未开放的占位项。单张与 PK 的专用规则各自在设置子页调整。
