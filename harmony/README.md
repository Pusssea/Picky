# Picky 原生鸿蒙调试工程

与 Android 0.4.3 并行维护。用 DevEco Studio 打开包含本文件的 harmony 目录，选择 entry 模块。包名 com.picky.gallery，采用 ArkTS、ArkUI 和 Stage 模型。最低 HarmonyOS 5.0.4（API 16），目标 HarmonyOS 6.0.2（API 22）。选择 API 16 是为了仅查询包含本机副本的资源。仅声明 READ_IMAGEVIDEO 和 WRITE_IMAGEVIDEO，不申请联网权限。

## 在鸿蒙手机试用

1. 保留原安卓应用与数据。原生版使用独立沙箱，不能自动继承兼容应用中的待删、临时收藏和已保留记录，也不会重放旧请求。
2. 使用华为官方开发工具和对应 SDK 打开此工程。在手机启用开发者模式、USB 调试，连接电脑并授权调试。使用 HDC 确认设备可见。
3. 在 DevEco Studio 的 File → Project Structure → Project → Signing Configs 中启用 Automatically generate signature，在本机完成华为账号登录并选择目标设备。不要提交包含本地证书、密码或签名路径的配置。用 Run 安装签名后的调试版本。[华为真机运行与自动签名](https://developer.huawei.com/consumer/cn/doc/harmonyos-guides/start-with-ets-stage/)
4. 打开原生 Picky，在应用内允许读取图片。首次请求加入相册或执行回收时授权写入。系统可能另行弹出确认框。拒绝时保留本地状态。如果系统没有提供权限，请先检查签名、系统设置和应用分发资格。[受限开放权限要求](https://developer.huawei.com/consumer/cn/doc/harmonyos-guides/restricted-permissions/)

未签名 HAP 用于检查构建结果，不能直接装在手机上。Windows 版华为 Command Line Tools 配置好后，从此目录执行以下命令复现构建。

```powershell
hvigorw.bat --mode module -p product=default -p module=entry@default -p buildMode=debug assembleHap --no-daemon
```

输出位于 entry/build/default/outputs/default。使用 Node 24 运行离线规则测试与图库替身测试。

```powershell
node --experimental-transform-types --test tests/*.test.mjs
```

## 0.4.3 整理入口

授权后从全部待整理照片开始。通过右上「其他模式」进入按月选择或相似照片 PK，模式三和模式四暂未开放。设置分为手势与预览、逐张整理、相似照片 PK、图库联动。按月和全部照片共用逐张底部按钮。

整理分类长期保存在本机。鸿蒙端在应用存活期间保留默认队列的顺序和撤回，切换回来过滤其他模式已处理的照片。冷启动重新排列全部待整理照片，进程结束后无法撤回上次操作。

## 图库操作边界

- 全部照片、月份与 PK 共用照片身份、整理记录和决定方向。左滑待删，右滑保留，上滑到星标只做临时收藏，上滑到图库相册则请求添加原照片。PK 左滑整组进入复核队列，右滑只保留当前张。预览不会提交决定。
- 仅列出图库返回的用户相册，过滤常见应用自动保存名称。收藏夹可固定 4 个，允许更换底色。新建相册先在手机图库完成，返回应用刷新。当前使用公开的 [MediaAlbumChangeRequest](https://developer.huawei.com/consumer/cn/doc/HarmonyOS-references/arkts-apis-photoaccesshelper-mediaalbumchangerequest/) 添加已有资源，提交后按相册 URI 和照片标识回查。撤回只移除当次新增的成员关系。不会另存低清副本、改动系统爱心标记，或从来源相册移除原件。系统决定原图物理位置。
- 复核页明确确认后，最多提交本次复核的 200 张。调用 [MediaAssetChangeRequest.deleteAssets](https://developer.huawei.com/consumer/cn/doc/harmonyOS-references/arkts-apis-photoaccesshelper-mediaassetchangerequest/) 请求系统回收。未使用文件删除操作。系统返回后重新查询主图库。仍可见的照片留在原队列，读取失效时保留未核实记录，恢复可见后需要重新复核。系统受理且已从主图库移出的记录单独保留，实际回收与恢复情况请在图库 → 最近删除核对。
- 设置 → 图库联动 → 核对图库按文件名搜索。主图库不可见可能由权限、迁移或媒体索引变化导致。应用不会根据文件名猜测原件，也不会把未核实状态显示为已进入最近删除。

## 真机验收清单

使用两张专门制作且可以丢弃的测试照片，勿使用私人原件。若手机开启图库同步，注意测试变更可能同步到其他设备。

| 步骤 | 预期结果 |
|---|---|
| 在图库新建空用户相册，在 Picky 刷新，选择测试图 A 上滑至该相册 | 授权后从手机自带图库独立进入目标相册，核对 A 的名称、尺寸、内容。重启 Picky 验证 A 不再重复出现 |
| 开启撤回并撤回刚才的收纳 | 核对 A 仍在图库，目标相册不再包含当次添加的 A |
| 图 A 居中上滑、从临时收藏选择存入、取消授权、再次授权 | 居中时只产生临时收藏。拒绝写入后仍在临时收藏。授权且回查成功后才移出 |
| 图 B 左滑，进入待删除，取消应用复核及系统确认 | 记录、主图库原图均保留，不出现新回收条目 |
| 手动仅复核 B 并确认，检查自带图库和最近删除 | B 从主图库移出，最近删除中能找到并手动恢复，A 不受影响。任何一步不符合预期就停止批量操作 |
| 中断进程、缩小权限再恢复 | 不自动回收，不清空记录，不将同名替换图误认为已复核照片 |
| 横竖长图、反向拖动、双指缩放、长按松手、PK 组与撤回 | 不误触发选择，方向与 Android 一致，撤回恢复原组 |

当前未完成签名真机验收。图库替身测试和预览器画面不能用作真机联动证据。
