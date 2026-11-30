# PSIdeas Reborn

[English](README.md) | 简体中文

Kamefrede与wiresegal所作[Random PSIdeas](https://github.com/Kamefrede/psitestaddon)的Minecraft **1.21.1 NeoForge**移植版。Random PSIdeas是Vazkii的[Psi](https://github.com/VazkiiMods/Psi)的附属模组。

需要NeoForge 21.1.207+和Psi 1.21.1-110+（含Patchouli）。模组ID为`rpsideas`。

## 内容

| 内容 | 说明 |
|---|---|
| 约80个法术组件 | 位运算与进制运算、字符串与注释（含数学表达式计算）、强/弱射线与施术者宏、实体查询、Forge能量查询、构筑方块（透明、重力、红石、红石光源、射线）、冻结、旋转、种植、闪光弹、安抚/暴动、冰雹、构筑文字、烟花、静音、千里眼、广播/接收、键盘数字等。组件分为17个法术组件组。 |
| 状态效果 | 灵能冲击、灵能脉冲、失明、闪光、灵能中毒、直觉，以及可酿造的药水。 |
| CAD部件 | 宽带CAD弹夹；三种核心；四种特殊机体（影响冷却，或叠加灵能中毒/直觉）；三种电池（不稳定、混流、屏蔽）；液态墨水、混合悬浮、创造三种着色器。数值与Psi自带部件一样，由Psi的`cad_component`数据定义。 |
| CAD盒子 | 16种颜色。可存放一个CAD和一个可镶嵌物品，潜行使用或红石信号打开，破坏后保留内容物。 |
| 术式弹药弹仓 | 一套备用术式弹药，容量取决于合成时使用的弹夹。在CAD装配器中装填，潜行使用即可与CAD交换。 |
| 集成辅助演算机、键盘、Psi手铐 | 随身携带、借用CAD施法的单发术式弹药；供魔法式读取的0~9数字；铐住玩家使其无法施法，直到使用对应名字的钥匙，手铐会显示在手腕上并带有CAD颜色的发光。 |
| 流动装备 | 乌金与象牙白的工具（镐、锹、斧、剑、锄、剪刀、钓鱼竿）和装甲，由Psi金属装备升级而来并保留术式弹药；Psi金属锄、剪刀、钓鱼竿和盾牌；生物传感器；集成战斗施法器。 |
| 高斯脉冲手枪 | 消耗Psi能量或高斯手枪子弹，发射干扰脉冲。 |

### 与原版的区别

- Psi现已自带的组件和物品不再重复添加（tau、列表运算、方块属性运算符、实体生命值、定向放置方块、夜视、播放声音、触发传感器、耗尽的着色器、Psi金属板）。
- 运算符:计算注释改用EvalEx 3，位运算为函数`BITAND`、`BITOR`、`BITXOR`、`SHL`、`SHR`、`BITNOT`。
- Psi现在用数据包定义组件组，且一个组件只能属于一个组，因此原版放进Psi自带组的组件现在归入本模组自己的组。
- 弹仓和集成辅助演算机在Psi的CAD装配器中装填；键盘用使用/潜行使用来调整数字。
- 未移植：Psi鞘翅和手环CAD（原版中已注释掉）、Psi抑制器（原版从未注册）。
- 植物魔法联动基于非官方NeoForge移植版[Botania Revived](https://www.curseforge.com/minecraft/mc-mods/botania-revived)。Psi已移除"启动式激活部件"机制，因此魔力启动式在施放时自行检查魔力CAD。Psi配色的魔力脉冲实体未移植：透镜没有颜色时，脉冲使用CAD的颜色。

### 联动

- **Patchouli**：在Psi百科全书中新增"PSIdeas Reborn"分类，每个法术组件组一个条目，另有物品条目（英文和简体中文）。
- **JEI**：合成配方会自动显示；特殊配方（弹仓、着色器、流动装备升级、战斗施法器）暂无专门的JEI页面。
- **植物魔法**（可选，需要[Botania Revived](https://www.curseforge.com/minecraft/mc-mods/botania-revived) 2.0.4+；安装官方版植物魔法时联动不启用）：
  - 魔力CAD机体：用它组装的CAD可以装魔力脉冲枪的透镜和透镜夹。
  - 魔力操纵组件：启动式:魔力脉冲，以及狂野之鼓、林冠之鼓、雪原之鼓、收集之鼓，施放时从物品栏消耗魔力。
  - 两种药酿：时空扭曲、认知加速。
  - 手册条目。

## 配置

- `saves/<存档>/serverconfig/rpsideas-server.toml`（同步到客户端，无需重启）：高斯脉冲手枪的Psi能量消耗、启动式:构筑文字的最长持续时间、启动式:静音的最大半径和时长。
- `config/rpsideas-startup.toml`（需要重启，服务端和客户端必须一致）：可关闭CAD盒子、术式弹药弹仓、集成辅助演算机、Psi手铐、流动装备或高斯脉冲手枪。关闭的功能会移除其配方；物品本身仍然存在，含有这些物品的存档不会出问题。

## 构建

需要JDK 21。

```
./gradlew build               # 在build/libs生成jar（rpsideas-<mc>-<版本>.jar）
./gradlew runClient           # 开发客户端，已加载JEI和Jade
./gradlew runData             # 重新生成src/generated/resources
./gradlew test                # 单元测试
./gradlew runGameTestServer   # 无界面的游戏内测试（src/gametest）；加-PnoBotania则不加载植物魔法
./gradlew runVisualTest       # 截取物品、方块和手册页面，保存到runs/visual/screenshots
scripts/mp-test.sh            # 独立服务器+自动加入并实际操作的客户端（bash）
```

GameTest、测试结构、截图测试和多人测试都放在`src/gametest`源码集中：开发环境会加载，正式jar不包含。

多人测试会用新存档启动一个独立服务器，再让一个客户端加入。客户端用真实操作使用CAD、集成辅助演算机、高斯脉冲手枪、术式弹药弹仓、键盘、CAD盒子、Psi手铐和钥匙。服务端和客户端两边都会检查结果，包括服务端配置同步、Psi能量同步、高斯脉冲手枪是否按配置消耗，以及方块和物品栏状态。最后连续施法和射击1分钟，同时监测服务器每tick耗时。结果写入`runs/mp-client/rpsideas_mp_results.txt`。

### CI与发布

GitHub Actions（`.github/workflows`）：

- **CI**：每次推送和PR时运行。它会构建、跑单元测试和GameTest，并检查jar里没有测试代码；还会在虚拟显示器上跑多人测试和截图测试。jar、测试结果和截图都会上传为构建产物。
- **发布**：推送与`mod_version`一致的`v*`标签时运行。它会构建、测试，并把jar附到对应的GitHub Release；如果Release不存在，会用`docs/release-notes/<标签>.md`中的说明创建。版本号含`-`的会标为预发布版。

Psi 1.21.1-110来自Modrinth Maven（`maven.modrinth:psi:1.21.1-110-neoforge`），Patchouli和JEI来自BlameJared Maven，Botania Revived来自CurseMaven。开发环境使用NeoForge 21.1.257（Botania Revived需要21.1.240+）；模组本身仍支持21.1.207+。

## 许可证

MIT，见`LICENSE.md`。原版Random PSIdeas版权归Kamefrede和wiresegal所有（2018），其CurseForge页面声明为MIT许可证（源码仓库中没有许可证文件）。法术组件、物品、方块和效果的贴图，CAD盒子和工具模型，以及英文和中文文本均取自原版模组。内置的EvalEx库使用Apache License 2.0。
