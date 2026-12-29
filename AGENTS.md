# Picky 项目约定

- Android 11+，Kotlin、Compose、Gradle Kotlin DSL。只读本机图片，不申请联网权限，不集成跟踪、广告或账户服务。
- 保持单 Activity 和轻量 MVVM。数据层处理 MediaStore 与本地记录，domain 负责可单测的决定规则，UI 负责输入和呈现。手势、动画、粒子绘制分开维护。
- 主题通过 PickyTheme 注入。主题不能改变手势语义、阈值和进度。左待删、右保留、上临时收藏、下回弹。整图等比显示，预取后两张。
- 不得直接删除原件或修改系统收藏。只对用户明确复核的 URI 发起系统回收站请求，取消时保留队列。自动化只在隔离环境使用测试图片，禁止删除用户照片。
- 权限缩小和媒体暂时不可见时保留记录。关注进程恢复、大图库、解码失败与重复输入。
- 变更后运行 gradlew testDebugUnitTest assembleDebug。交互变更要在可用设备检查拖动、反向、阈值、撤销及长图。区分实测和未测。
- 每个可验证阶段独立本地提交。不要提交密钥、个人照片、机器路径、构建缓存。

## 视觉与交互验收

- 恢复时先对照 docs/DEVELOPMENT_STATUS.md、git status 和 git log -3，核实已安装 APK 对应的提交。版本号不能证明安装的是最终代码。
- 每次重要 UI 修改都使用 .agents/skills/ui-design-review/SKILL.md 和 checklist.md。检查 PRODUCT.md、docs/DESIGN_SYSTEM.md、docs/MOTION_GUIDELINES.md 与 docs/UI_REVIEW_CHECKLIST.md。参数或行为变化同批更新规范。
- 修改前后用同设备同素材从应用入口截图。交互要查录屏或分段帧，记录照片身份、进度、撤销与风险。证据保存在独立 delivery 子目录，禁止覆盖基线。无运行证据标待验。
- 代码修改执行 gradlew.bat --offline testDebugUnitTest assembleDebug lintDebug。性能测量与录屏分开，注明环境、帧时间和样本差异。不得以软件模拟器代替真机、高刷或触感验收。
