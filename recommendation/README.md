# M4 离线选姿预检

候选格式 v0，关联 [ADR-003](../docs/decisions/ADR-003-scene-style.md)。JDK 17，在仓库根目录执行。工具只读本地文件，不联网调用模型。首次构建可能下载 Gradle 依赖。

```powershell
android\gradlew.bat -p recommendation verifyRecommendation
android\gradlew.bat -p recommendation run --args="build/synthetic/catalog.json"
android\gradlew.bat -p recommendation run --args="build/synthetic/catalog.json build/synthetic/request.json"
android\gradlew.bat -p recommendation run --args="build/synthetic/catalog.json build/synthetic/request.json build/synthetic/context.json build/synthetic/mixed.json"
```

首条命令重建 recommendation/build/synthetic 内的合成示例，含七个编号、空白图、人工坐标与模拟回复。后面三条分别检查目录、生成模型可见的文字输入、按最新本地上下文校验回复。示例混合回复应依次保留 p6、p5，原包不合格。换成 valid.json 时应保留 p6、p1，原包合格。真实数据请放在 Git 外或 experiments/private 下，用绝对路径传入。

## 输入约定

- catalog.json 的 styles 用编号映射到描述。每个姿势声明关联风格、动作、标签、限制条件、来源和授权，image 和 skeleton 相对于目录文件所在路径。使用方向已校正的图片。工具检查来源和授权字段是否填写，素材权利、图像与骨架是否对应仍需人工核对。
- 骨架按 MediaPipe 的 33 点顺序保存，每行依次是图像归一化 x、y，世界坐标 x、y、z（米）和可见布尔值。三维数据只检查数值完整性。二维动作范围调用 Android 的 measure 和 armReferenceProblem。
- request.json 和 context.json 分别是发出请求时保存的完整输入与当前最新关联字段。每次重试更换 requestId。sceneId 只关联本地场景，工具不读取现场图。summary 用于描述上次受阻动作与执行情况。requirements 与 unavailable 共享能力编号，例如 rightHandFree、armsVisible、space。只有确认受限时才填入 unavailable。
- 回复只允许 ADR-003 示例字段。rawValid 要求无剔除项且数量等于请求数，usable 要求至少保留一个有效编号。结构错误、旧响应或全部无效时命令失败。真实测评中要单列过期响应，计入结构错误和全无效的请求数，避免只统计成功样例。

## 人工对照准备

开题初选 Qwen3-VL-Flash。可另选 Qwen4-Max 做对照，型号、地域、价格与可用性在授权调用前复核。参考阿里云[模型说明](https://help.aliyun.com/zh/model-studio/text-generation-model/)和[图像输入限制](https://help.aliyun.com/zh/model-studio/vision)。固定同一份获授权的单张关键画面、候选顺序、词表版本、数量和生成参数，覆盖空间宽窄、持物与无人入镜等情况。每个场景的可选数应超过请求数。

分别准备直接选姿和显式推断风格后选姿两组。直接组选姿时移除风格描述、风格关联及返回风格字段，单独人工评阅，当前校验器只处理显式风格组。评阅人先标注场景允许的风格与动作限制，再隐去模型名逐项评阅。可复制下表头到私有目录，每个排名一行，失败请求也保留一行。以请求编号去重后计算延迟和成本。风格匹配、场景适用、动作可执行分别填是、否或无法判断。

```csv
场景编号,目录版本,词表版本,提示版本,模型快照,组别,请求编号,请求原因,整包合格,筛后可用,错误原因,请求至整包毫秒,请求至首骨架毫秒,输入令牌,输出令牌,费用,币种,风格编号,可接受风格集合,风格匹配,排名,姿势编号,场景适用,动作可执行,评阅人代号,依据
```
