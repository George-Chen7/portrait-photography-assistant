# 开发进度

核对日期为 2026 年 12 月 14 日。代码以 `main` 的 `93c68d6` 为准，阶段目标来自[开题报告 v1](20261110开题报告/202611136陈己润毕业设计开题报告v1.docx)，时间窗口和分工见[实施计划](decisions/PLAN.md)。

目前可试用单参考图的 Android 原型。已经实现本地取景、骨架解析、分步反馈、姿态记录与回放，以及手动拍照保存。当前验收重点是在真机上把单姿势流程完整走一遍。

| 阶段 | 目前完成情况 | 阶段验收还缺什么 |
| --- | --- | --- |
| M0 工程 | Kotlin、XML、Gradle 工程和调试 APK 已就绪，原型可在模拟器运行 | 在首测真机安装，验证启动与前后台恢复 |
| M1 相机 | CameraX 取景、分析、手动快门及相册保存已实现。已有模拟器试拍记录 | 在真机核对权限、前后摄、画面方向、照片可读性及相机释放 |
| M2 姿态观测 | MediaPipe 输出二维和三维关键点，取景页可看骨架和调试数据，也可记录与回放 | 核对真机左右和坐标对齐、遮挡表现，完成 MediaPipe 与 YOLO Pose 的比较 |
| M3 单姿势指导 | 支持导入正面右手搭腰参考照。右腕、右肘、左腕三项二维偏移用于动作判定，提供屏幕提示和本地普通话语音。A、B、C 可用同一记录复算 | 真人连续测试缓慢接近、短暂掠过、遮挡、停稳提示与实际起声，完成一次真机拍照验收 |
| M4a–M4b 推荐与会话 | 场景推断、库内推荐及模型访问边界已有设计 | 建立带风格和适用条件的姿态库，真实调用模型并验证排序、编号校验、Agent 换姿和过期响应 |
| M5 完整拍摄流程 | 已有单姿势拍照保存入口 | 完成多姿势拍摄会话，试验独自拍摄时的原位快门，并检查弱网、权限和过期指令 |
| M6a–M7 实验与交付 | 已有离线回放、合成检查和公开动作序列预实验 | 补齐人工标注、真机时延、真人交替试拍与正式模型对照，再整理论文、演示和答辩材料 |

## 试用与验证

1. 用 Android Studio 打开 [`android`](../android)，运行 `app`。构建后可使用 `android/app/build/outputs/apk/debug/app-debug.apk` 安装，命令见 [README](../README.md#进度与试用)。
2. 在取景页允许相机权限，导入正面站立、本人右手搭腰、右肘外展、左手下垂的参考图。开启「骨架」查看关节标记，按快门后点「查看照片」核对保存结果。
3. 在「开发」开始记录，停止后进入「查看记录与回放」，选择一条记录并点「三策略对照」。页面会显示同一观察序列下的指令、重复、反向和可拍次数。

本次复核通过 `:app:assembleDebug`、`:app:assembleDebugAndroidTest`、`verifyGuidance`，并在 Android 15（API 35）模拟器上复跑 `PoseRecordSmoke`。模拟器内两个 APK 的 SHA-256 与本地构建产物一致。冒烟测试覆盖原有参考照的二维与三维数据、记录往返、三策略对照及坏文件处理。相机界面操作沿用 [README 已有的模拟器记录](../README.md#进度与试用)。正式试拍、端到端时延和策略效果还待验证。

## App 里的数据怎么流动

| 环节 | Kotlin 数据结构 | 数据代表什么 |
| --- | --- | --- |
| 看见当前姿势 | [`PoseFrame`、`LandmarkSample`](../android/app/src/main/java/cn/portrait/guide/PoseFeatures.kt) | 一帧的时间、尺寸、旋转、镜头来源和检测状态。检测到人时有按编号排列的 33 个关节点，含二维坐标、可用时的估计三维坐标、可见性及存在概率 |
| 记住目标 | [`Reference`](../android/app/src/main/java/cn/portrait/guide/Reference.kt)、[`Features`、`Offset2`](../android/app/src/main/java/cn/portrait/guide/Guidance.kt) | 一张参考图、参考骨架，以及右腕、右肘、左腕三个目标偏移。偏移按躯干长度归一化，例如右腕相对右髋向外和向上多少 |
| 找出差距 | [`PoseFeatures`](../android/app/src/main/java/cn/portrait/guide/PoseFeatures.kt)、[`ActionDifference`](../android/app/src/main/java/cn/portrait/guide/MotionGuidance.kt) | 当前帧的部位关系、角度和可靠性。逐项比较后可知道差多少、往哪儿移、是否到位，以及这一项能否判断 |
| 决定提示 | [`MotionGuidance`、`GuideOutput`](../android/app/src/main/java/cn/portrait/guide/MotionGuidance.kt) | `Map<PoseAction, MotionWindow>` 为每个动作保留近期偏差，窗口内部用 `ArrayDeque` 追加新样本并移除旧样本。指导输出包含当前状态、稳定进度和可能发出的一条指令 |
| 留下记录 | [`RecordHeader`、`RecordedFrame`](../android/app/src/main/java/cn/portrait/guide/PoseRecording.kt) | 应用私有目录中的 JSON Lines 按头行、逐帧观测和结束行保存，回放可按原时间重新计算指导。导入的参考图也保存在私有目录，快门照片单独经 `MediaStore` 存入系统相册 |

例如，参考图给出了右腕相对右髋的目标位置。取景帧提取相同的二维量，算出手腕高了多少。如果 C 策略发现手正在向目标移动，就继续观察。三项条件持续满足后提示可拍，用户按快门。三维关节角目前用于调试。现阶段持久化使用文件和系统相册，姿态库、推荐请求和完整拍摄会话的数据契约见[推荐设计](decisions/ADR-003-scene-style.md)和[会话设计](decisions/android-design.md#单个-agent-如何保留上下文)。
