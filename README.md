# Android 实时智能人像摄影指导 App

以他人协助拍摄为主，同时支持独自拍摄。固定机位后，系统根据现场画面推断摄影风格，从姿态库中推荐一组站姿。单人入镜后，手机逐步播报动作，姿势稳定到位时提示拍照。用户触发快门并保存照片，随后进入下一姿势。

开发以[最新版开题报告](docs/20261110开题报告/202611136陈己润毕业设计开题报告v1.docx)为准。先在真机验证一个指定姿势的指导流程，再接入异步推荐。已通过华为真机取景、镜头切换和前后台恢复测试，真人指导效果待验证。

## 进度与试用

在 Android Studio 用 Open 打开 [android](android)，选择 app 和 Pixel 7 后点击 Run，允许相机权限。也可在 `android` 运行 `.\gradlew.bat assembleDebug`，APK 生成在 `android/app/build/outputs/apk/debug/app-debug.apk`。

| 想试什么 | 当前进度 | 试用入口 |
| --- | --- | --- |
| 打开取景、拍照并保存 | 可试用 | 点击底部白色快门。保存期间快门变暗并显示进度，保存成功后点「查看新照」打开最近拍的一张。照片保存在系统相册 |
| 参考照解析 | 已在模拟器读取原有参考照 | 点左上角查看参考骨架或换图。新安装先点加号选择正面右手扶腰、右肘外展、左手下垂的 JPEG 或 PNG。参考动作超出当前支持范围时会提示具体部位，接受后照片仅保存在应用私有目录 |
| 实时骨架与调试信息 | 可试用 | 点「骨架」切换标记，黄为本人右腕、蓝为左腕。点「开发 → 显示实时数据」，查看分析帧率、模型耗时、关键点可靠性、二维与三维肘角、躯干倾斜、当前偏差和指导状态。缺失量显示为「—」 |
| 分步调整手臂 | 已通过合成动作验证，真人连续动作待验证 | 正面入镜，露出双肩、腰和双臂。默认 A 按固定顺序提示，可在「开发」选择 B 最大有效归一化偏差或 C 依赖与运动趋势。C 在动作接近目标或来回抖动时继续观察，恢复提示条件后再确认指令。三个动作到位后显示稳定进度条，保持到 100% 后提示可拍，快门由用户操作 |
| 姿态记录与回放 | 可试用 | 点「开发 → 开始记录」，取景页显示记录状态。用「开发 → 停止记录」保存，再打开「开发 → 查看记录与回放」并选择记录。切换策略会从头用同一组观测重新计算，可暂停或重新开始 |
| 同一记录对照三种策略 | 可试用 | 打开记录后点「三策略对照」。可查看 A、B、C 的发布、重复、反向与可拍次数，以及首次指令差异的时间、动作和趋势。可观测占比、分析帧率及推理耗时中位数和 P95 来自同一条输入记录 |
| 普通话指导 | 已验证模拟器离线引擎初始化 | 点「语音」开启或关闭。缺少本地语音时可进入系统语音数据管理页安装中文（中国大陆） |
| 根据现场画面查看推荐风格和姿势 | 待开发 | 手机暂无选姿演示。电脑可运行[离线姿态库与推荐校验](recommendation/README.md)，只使用合成输入 |

调试版 0.2 在华为 CDY-AN00（API 29）通过安装、相机生命周期和设备冒烟测试。手机缺少离线普通话语音，尚未导入参考照。Pixel 7 模拟器（API 35）通过 100 轮相机切换与恢复检查。最终版三次无人画面记录均自动结束，共 102941 帧。查看[实验过程与数据](docs/论文方法与实验/20261216-预实验数据/README.md)。真人摆姿、实际语音、真机拍照和镜像精度待验证。

记录默认关闭，只保存应用私有目录中的骨架与分析数据。切换镜头、离开取景或达到 20 分钟／36,000 帧上限时结束本次记录。实验参数和统计定义见 [ADR-005](docs/decisions/ADR-005-pose-replay.md)。

### 电脑端离线回放与逻辑检查

在仓库根目录执行 `android\gradlew.bat -p lab verifyGuidance`，可运行与 App 共用指导算法的合成序列检查。连接测试设备后，在 `android` 运行 `.\gradlew.bat installDebug installDebugAndroidTest`，再执行 `adb shell am instrument -w cn.portrait.guide.test/cn.portrait.guide.PoseRecordSmoke`，可检查私有目录的记录往返和坏文件处理。

运行 `android\gradlew.bat -p lab stressGuidance` 可检查三种策略在短帧间隔、容差边界、抖动、低可靠观测及断帧下的表现。批量评测可直接使用 `verifyGuidance` 输出的合成记录目录，替换下例中的目录名。路径相对 `lab`，报告须使用新文件名。

```powershell
android\gradlew.bat -p lab batchGuidance --args="build/batch-目录编号 build/report.json"
```

每份记录输出三行策略结果。推理耗时只统计有测量值的帧，P50 和 P95 按升序取向上取整的分位排名。可拍切换次数包括进入和退出。已有记录按当前版本复算，未设置参考动作的记录不能用于比较动作达标效果。

下方命令运行独立的论文预实验回放工具。首次构建需要联网下载 Gradle 依赖。窗口中点击播放或用左右键观察双腕偏差交替变化时的指导差异。该合成示例曾在 Windows、JDK 17 和 Python 3.12（Tk 8.6）验证。

```powershell
python lab/prepare.py
$run = "demo-" + (Get-Date -Format yyyyMMddHHmmss)
android\gradlew.bat -p lab run --args="synthetic build/raised.csv $run"
python lab/view.py lab/build/raised.csv lab/build/replays/synthetic/$run
```

[公开真人动作复现、CSV 格式和预实验结果](docs/论文方法与实验/04-离线回放与预实验.md) · [论文方法与实验](docs/论文方法与实验/README.md)

## 项目资料

- [开发进度](docs/progress.md) · [实施计划](docs/decisions/PLAN.md)
- [系统架构](docs/architecture.md)
- [技术选型及验证状态](docs/tech-stack.md)
- [架构决策及方案比较](docs/decisions/ADR-002-pose-guidance.md)
