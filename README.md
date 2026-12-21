# Silent Voicer（静默语者）

给能听但没法或不想开麦的玩家用的 Minecraft Java 版 Fabric 纯客户端模组。它通过原版玩家聊天发送上下文相关的快捷短语，不做语音合成，不依赖 Simple Voice Chat。

> 当前进度：**第 0 步**——可构建、可启动的工程骨架。还没有轮盘、快捷键或短语功能。

## 版本

- Minecraft Java Edition **26.3**
- Fabric Loader **0.20.1**
- Fabric API **0.170.0+26.3**
- Java **25**
- Gradle wrapper **9.9.4**，Fabric Loom `1.20-SNAPSHOT`

运行 Gradle 的 Java 必须是 JDK 25。机器相关的 Java 辅助脚本放在本地 `tools/java/`，不纳入模组提交。

## 构建和运行

在工程根目录的 PowerShell 中：

```powershell
.\gradlew.bat build
.\gradlew.bat runClient
```

第一次运行会下载 Gradle、Minecraft 和依赖。`runClient` 是开发用客户端，不是正式安装包；构建出的模组 jar 在 `build/libs/`。

### 第 0 步怎么样验证

1. 执行 `.\gradlew.bat runClient`，能看到 Minecraft 标题界面。
2. 进入游戏（例如新建一个单人世界）不会崩溃。
3. 控制台或 `run/logs/latest.log` 里会出现 `Silent Voicer client initialized.`。

此时游戏内不会出现新按钮或轮盘，这是正常的：本步只验证工程和开发客户端。

## 路线图

- [x] 第 0 步：官方模板、`runClient`、首次 Git 提交
- [ ] 第 1 步：8 格轮盘、固定可配置短语、快捷键可改、直接发送
- [ ] 第 2 步：准星指向的实体/方块及坐标变量
- [ ] 第 3 步：背包悬停物品、数量与数据组件变量
- [ ] 第 4 步：原版工作台单配方直接原料的缺口计算
- [ ] 第 5 步：图形化自定义界面和游戏内设置

## 来源

工程骨架来自 [Fabric 官方示例模板](https://github.com/FabricMC/fabric-example-mod)（提交 `3801e90f105ab4b2edecf432240e5fc2c2d5a5fd`），已改为面向 Minecraft 26.3 的纯客户端工程。模板骨架使用 CC0-1.0，见 `LICENSE`。
