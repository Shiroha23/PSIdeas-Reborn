# Random PSIdeas Reborn

[Random PSIdeas](https://github.com/Kamefrede/psitestaddon)（Kamefrede，1.12.2）移植到 Minecraft 1.21.1 NeoForge 的版本。

## 环境

| 项 | 版本 |
|---|---|
| Minecraft | 1.21.1 |
| NeoForge | 21.1.207+ |
| Java | 21 |
| Gradle / ModDevGradle | 9.3.1 / 2.0.148 |
| Parchment | 2024.11.17 |
| Psi | 1.21.1-110（Modrinth Maven，`maven.modrinth:psi`） |
| Patchouli | 1.21.1-93-NEOFORGE（BlameJared Maven） |

## 常用命令

```
./gradlew build        # 构建
./gradlew runClient    # 启动开发客户端
./gradlew runServer    # 启动开发服务端
./gradlew runData      # 生成数据到 src/generated/resources（法术组件分组）
./gradlew test         # 单元测试（表达式、进制解析、数字重组）
./gradlew runGameTestServer  # 游戏内测试：在真实 Psi 环境里执行法术组件
```

## 结构

- `io.github.shiroha23.rpsideas.RPSIdeas`：主类，mod id `rpsideas`
- `registry/ModRegistries`：所有 `DeferredRegister`，包括 Psi 法术组件（`PsiAPI.SPELL_PIECE_REGISTRY_TYPE_KEY`）
- `spell/ModSpellPieces`：所有法术组件的注册和分组（组件名沿用原模组，翻译和纹理可以直接复用）
- `spell/base`：参数名、错误信息、通用辅助方法、强/弱射线
- `datagen/`：生成 Psi 的法术组件分组（`data/rpsideas/psi/spell_piece_group`）
- `gametest/`：游戏内测试
- 语言文件手工维护在 `src/main/resources/assets/rpsideas/lang`

## 移植进度

- [x] 阶段 0：项目骨架
- [x] 阶段 1：纯逻辑组件（50 个：位运算、数学、字符串与注释、强/弱射线、宏、实体查询、FE 能量）
- [x] 阶段 2：效果、网络、召唤类方块和对应戏法（30 个组件）
  - 6 个药水效果和药水，5 种构筑方块
  - 方块、实体、杂项戏法，冰雹实体，静音和千里眼的网络包
- [x] 阶段 3：CAD 组件物品
  - 14 个 CAD 组件（弹夹、3 种核心、4 种机体、3 种电池、3 种着色器），属性写在 Psi 的组件数据里
  - 16 色 CAD 盒子、术式子弹弹仓、集成辅助演算机、键盘、Psi 手铐和钥匙
- [x] 阶段 4：Flow 工具、外骨骼、高斯步枪等
  - 乌金/象牙白流动工具（镐、锹、斧、剑、锄、剪刀、钓鱼竿）、Psi 金属锄/剪刀/钓鱼竿/盾牌、乌金盾牌
  - 乌金/象牙白流动外骨骼、生物传感器、集成战斗施法器、高斯脉冲手枪和子弹
- [x] 阶段 5：Datagen、Patchouli 手册
  - 配方、组件分组、CAD 组件数据、标签由 Datagen 生成
  - Psi 百科里新增“随机 PSI 点子”分类：17 个组件分组条目（每个组件一页展示）和 4 个物品条目，中英双语
  - JEI：普通合成配方会自动显示；特殊配方（弹仓、着色器、升级等）暂无专门的 JEI 页面
- [ ] 阶段 6：Botania 联动 —— 暂缓。Botania 1.21.1 目前只有 BlameJared 上的快照版（457-SNAPSHOT），Modrinth/CurseForge 上没有正式版；等正式版发布后再做（鼓、号角、魔力爆发、Blaster 机体、酿造）。

### 与原模组的差异

- 已被 Psi 官方收录的组件（τ 常量、列表运算、方块属性、实体血量等）不再重复注册。
- “计算注释”改用 EvalEx 3。EvalEx 3 不支持 `a and b` 这类单词运算符，位运算改成函数：`BITAND`、`BITOR`、`BITXOR`、`SHL`、`SHR`、`BITNOT`。
- 修正了原模组中“字符串拼接”和“字符串连接”两个描述写反的问题。
- 构筑文字改用原版文字展示实体，烟花改用原版烟花火箭，不再需要自定义实体和渲染器。
- “播放音效”已被 Psi 收录。
- “耗尽着色器”已被 Psi 收录（Psi 的空着色器）。
- 四种特殊机体做出来的 CAD 外观沿用 Psi 的象牙白/乌金 CAD 模型（Psi 110 的 CAD 模型格式变了，原模组的模型不能直接用）。
- 弹仓和集成辅助演算机在 Psi 的 CAD 组装台里装填子弹，不再有单独的界面。
- 键盘改为右键直接增减数字（原模组需要配合自定义按键）。
- 手铐暂时没有戴在玩家身上的渲染。
- 流动工具的发光层改为显示本地玩家 CAD 的颜色（原模组按持有者存进物品）。
- Psi 鞘翅、腕带 CAD 在原模组里就是注释掉的，没有移植；触发传感器已被 Psi 收录。
- 高斯步枪的音效改用 Psi 自带的施法/编译错误音效。
- 彩色 Psi 金属板已被 Psi 收录（Psi 自带黑白两种及发光版本），不再移植。
- 液态着色器直接用原版染色配方上色（加入了 `#minecraft:dyeable` 标签）。
- “定向放置方块”和“夜视”已被 Psi 收录（Psi 的放置方块戏法现在带方向参数），不再重复注册。
- 原模组把部分组件放进 Psi 自带的分组；Psi 改成数据包分组后一个组件只能属于一组，这些组件放进了本模组自己的同名分组。

## 鸣谢

原模组作者 Kamefrede、wiresegal。Psi 由 Vazkii 及其团队维护。
