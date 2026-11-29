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
./gradlew runData      # 生成数据到 src/generated/resources
```

## 结构

- `io.github.shiroha23.rpsideas.RPSIdeas`：主类，mod id `rpsideas`
- `registry/ModRegistries`：所有 `DeferredRegister`，包括 Psi 法术组件（`PsiAPI.SPELL_PIECE_REGISTRY_TYPE_KEY`）
- `datagen/`：Datagen 入口，目前只有语言文件

## 鸣谢

原模组作者 Kamefrede、wiresegal。Psi 由 Vazkii 及其团队维护。
