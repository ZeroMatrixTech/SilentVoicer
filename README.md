# Silent Voicer（静默语者）

给能听但没法或不想开麦的玩家用的 Minecraft Java 版 Fabric **纯客户端**模组：用上下文感知的快捷短语，通过原版玩家聊天发送文字。不做语音合成，不依赖 Simple Voice Chat。

> 当前进度：**第 1 步已完成**——固定短语的轮盘、配置、最短设置页和点击拦截。还没有变量替换、配方缺口计算、服务端伴侣或图形化编辑器。

![World 轮盘：8 条默认短语](docs/screenshots/step1-wheel-8.png)

*截图都是中文界面。设置页滑块见 [第 2 张](docs/screenshots/step1-settings-opacity.png)，0% 背景的轮盘见 [第 3 张](docs/screenshots/step1-wheel-opacity-0.png)；9 条短语时的溢出样式见 [第 4 张](docs/screenshots/step1-wheel-9-overflow.png)，背包轮盘覆盖层见 [第 5 张](docs/screenshots/step1-inventory-wheel.png)。*

## 第 1 步能做什么

### 轮盘样式

- 一个圆形轮盘被**四条穿过圆心的直线**切成 8 个等角度扇区。
- 四条分割线分别是**水平线、垂直线和两条 45° 对角线**；第 1 条短语位于**右上扇区**（正上方是垂直分割线），然后顺时针排列。
- 每个扇区里图标在名称上方；标签的位置会按扇区几何计算，只有确实放不下时才显示省略号。指针悬停的扇区高亮。
- 轮盘半径为屏幕短边的 34%；扇区和选项底色是半透明的，并且不再绘制最外圈描边。
- 全屏暗幕的不透明度由设置里的滑块控制（0–100，默认 30；0 为完全透明）。
- 中心保留一个圆形 hub：显示当前上下文和“取消”。四条分割线延伸到 hub 边缘。

### 快捷键（可在 选项 → 控制 → 按键绑定 → Silent Voicer 修改）

- **左 Alt**：打开轮盘（默认）。
- **K**：在游戏里或自己的背包界面（生存 / 创造均可）打开 Silent Voicer 设置页（默认）；从背包打开后按 Done/Esc 会回到原来的背包。文本输入框正在编辑时不会抢 K。设置页中“Cancel wheel on damage / 受伤时取消轮盘”默认 **ON**；顶部还有“轮盘背景不透明度”滑块（0–100，默认 **30**）。改动会写入配置文件（滑块在离开设置页时保存）。

### 打开轮盘

- 在游戏世界中：**按住左 Alt + 对实体或方块右键**。准星没有指向实体或方块时不开轮盘，原版行为照旧。
- 在自己的背包界面（生存背包或创造模式的分类背包均可）：**按住左 Alt + 左键点击非空物品格**。光标上正拿着物品时不开轮盘，以免和原版拿放逻辑混淆。轮盘会**叠在背包界面之上**，不会关闭或替换背包；轮盘打开时，创造背包的分类页、滚动与搜索也不会抢输入。
- 打开时这次点击被消耗；轮盘显示鼠标指针并放到中心。松开左 Alt 不会关闭轮盘。
- 轮盘打开期间世界继续运行；窗口失焦不会关闭轮盘，也不会被原版的“失焦自动暂停”替换。
- 中心显示“当前上下文”（第 1 步只有 `World target` / 自己的背包两种），下面是 **Cancel** 按钮。点 Cancel 或按 Esc 会取消并回到打开前的游戏；从背包打开时，取消只收走轮盘，原来的背包仍然打开。选中短语发送后也只收走轮盘，背包继续保持打开。
- 用指针悬停扇区、左键单击选择。取消、返回不会发送消息。
- 选中普通短语后直接通过原版聊天发送，不经过聊天输入框，不需要按 Enter。
- 最终文字超过游戏的 256 字符上限时：不发送、不截断，在屏幕底部提示长度。

### 8 格与“全部短语”

每个上下文（世界 / 自己的背包）各有一个独立的有序短语列表：

- 列表少于 8 条：只显示这些短语，剩下扇区留空、不可选。
  - 实测（3 条短语）：轮盘只显示“我在这里 / 需要帮助 / 等一下”三个标签，其余五个扇区为空；点击空扇区不会发送、仍停留在轮盘。[截图](docs/screenshots/step1-wheel-3-phrases.png)
- 正好 8 条：8 条全部显示。
- 超过 8 条：前 7 条在轮盘中，第 8 格固定为 **全部短语（N）**；点它进入可滚动列表（第 1 步先不做分页），选中后走同样的发送流程。列表页的 Back 或 Esc 回到轮盘。

## 配置

- 开发客户端：`run/config/silentvoicer.json`；正式安装：`.minecraft/config/silentvoicer.json`。
- 第一次启动若文件不存在，会从内置默认配置写出（世界、背包各 8 条中文固定短语）。
- 改完 JSON 后，第 1 步需要重启客户端才生效；图形化编辑和热重载还没有做。

```json
{
  "schemaVersion": 1,
  "cancelOnDamage": true,
  "wheelBackgroundOpacity": 30,
  "wheels": {
    "world": [
      { "displayName": "我在这里", "icon": "minecraft:compass", "template": "我在这里。" }
    ],
    "inventory": [
      { "displayName": "我有这个", "icon": "minecraft:chest", "template": "我有这个。" }
    ]
  }
}
```

- `wheels.world` / `wheels.inventory` 的顺序就是轮盘顺序；两个列表各自决定是否出现“全部短语”。向 `world` 追加第 9 个短语对象即可验证溢出页面。
- `displayName`：轮盘上显示的名字。`icon`：原版物品 ID（例如 `minecraft:compass`），无效图标会退回纸图标。`template`：发送的文字。
- **第 1 步的 `template` 是纯文本，不解析 `{...}` 占位符**；变量到第 2、3 步再实现。
- `wheelBackgroundOpacity`：0–100 的整数，默认 30。它控制轮盘背后整屏暗幕的不透明度；0 完全透明，100 全黑。可直接改配置（需重启）或用 K 设置页滑块。扇区自身的半透明底色独立于这个值。
- `schemaVersion` 目前必须是 1。读取/校验失败时日志会报错，本次会话改用内置默认短语，不直接覆盖你的文件。
- 如果轮盘里一条短语也没有，仍然能打开并看到中心/Cancel，但扇区为空。

## 构建和运行

在工程根目录的 PowerShell 中（新终端会继承已配置的 JDK 25）：

```powershell
.\gradlew.bat build
.\gradlew.bat runClient
```

构建产物在 `build/libs/`。首次运行可能要下载 Gradle、Minecraft 和依赖。`runClient` 是开发客户端；开发测试账号进 Realms 时日志出现 401 属于正常现象。

## 第 1 步怎么验证

1. 运行 `runClient`，进入一个单人世界。
2. 准星对着方块或实体，**按住左 Alt 再按一下右键**：应出现轮盘；方块不应被放置、实体不应被交互。松开 Alt 轮盘应还在。
3. 左键点一条短语（例如“我在这里”）：聊天里应直接出现 `我在这里。`，没有聊天输入框，也不用按 Enter。
4. 再打开轮盘，点中心的 Cancel：不应发消息，并回到游戏。再开一次，按 Esc：应同样取消。
5. 进入自己的背包（生存背包和创造模式的分类背包都试一下），鼠标悬停一个非空物品格，按住左 Alt 左键点击：应出现背包轮盘，**背包格子仍能在半透明层下看到**，物品不应被拿起。按 Esc 或点 Cancel 只收走轮盘，背包仍打开；点短语发送时也只收走轮盘，聊天出现短语，背包仍保持打开。两种背包里按 K 应能打开设置页，关闭后回到原背包。
6. 按 K：应出现设置页，顶部是“轮盘背景不透明度”滑块（0–100），下面是“Cancel wheel on damage”开关。试着拖滑块或聚焦后用左右键调整；关闭后检查 [run/config/silentvoicer.json](run/config/silentvoicer.json) 的 `wheelBackgroundOpacity` 是否变化。切换开关并检查 `cancelOnDamage`。
7. 在配置里向 `wheels.world` 追加第 9 条，重启客户端并打开世界轮盘：应看到前 7 条 + 第 8 格“全部（9）”；进入列表页标题为“全部短语（9）”，应能滚动看到 9 条，按 Esc 逐层返回。
8. 可选：把某条 `template` 改成一段超过 256 字符的文字，触发后应提示超长且不发送；把 `cancelOnDamage` 设为 true 后，在轮盘开着时受到伤害应自动取消，窗口失焦则不应取消。

### 实测与修复记录（2026-12-22）

- 本机已实机看到：`runClient` 到标题并进入测试世界；按 K 打开设置页并把受伤取消开关 ON→OFF→ON 写入配置；轮盘 8 条布局、9 条的 7+全部布局、“全部短语（9）”页和 Esc 关闭都能显示。
- **你第一次实测发现：背包里按住左 Alt 左键点击物品，轮盘没打开，反而直接拿起了物品。**
- 根因（26.3 源码）：`Gui.setScreen` 会调用 `KeyMapping.releaseAll()`，而 `KeyboardHandler.keyPress` 只在 `screen() == null`（`handlesGameInput`）时用 `KeyMapping.set(...)` 记录按键。因此 Screen 打开后 `openWheelKey.isDown()` 永远是 false，背包 Mixin 提前返回，原版继续拿起了物品。
- 修复：新增 `SilentVoicerClient.isWheelHotkeyHeld()`，对键盘绑定改用 `InputConstants.isKeyDown(绑定键码)` 读取 SDL 键盘状态（Screen 打开时也有效）；背包 Mixin 改用它。默认左 Alt 和其它键盘重绑定都走这条路。
- 修复后自动化复测：打开背包并按住左 Alt，合成左键点击非空槽位后 `mouseClicked` 返回 true，进入 **Own inventory** 轮盘；按 Esc 返回背包，橡木原木仍在原槽位、没有跟着光标。测试日志同时看到 `sdlAlt=true` 和 `isDown=false`，正好印证根因。截图：[step1-inventory-wheel.png](docs/screenshots/step1-inventory-wheel.png)。
- **你第二次实测指出：背包轮盘打开时把背包界面替换掉了。** 原来用的是 `setScreen(new WheelScreen(...))`，这会移除当前 InventoryScreen 并让背包界面消失。
- 修复（本轮）：背包轮盘改为 **InventoryScreen 之上的 overlay**，不再切换 Screen。输入由 `AbstractRecipeBookScreen` / `AbstractContainerScreen` Mixin 转发给 overlay；轮盘在 Screen 整屏渲染（含 tooltip）的最后绘制，所以背包界面保留在下面；取消只清掉 overlay，背包保持打开；选中短语发送后也只清掉 overlay，背包继续保持打开（世界轮盘发送后仍回游戏）。
- 本轮自动化复测：打开背包并按住左 Alt → overlay 截图里可以看到背包格子仍在半透明层后面；按 Esc → 只收走轮盘、背包仍打开；再按 E 才关闭背包。用合成的“我有这个”扇区左键点击 → 聊天出现 `<Player667> 我有这个。`，日志显示 `overlayActive=false, screen=InventoryScreen...`，**发送后背包仍然开着**。 截图：[step1-after-send-stays-inventory.png](docs/screenshots/step1-after-send-stays-inventory.png)。
- **你第三次要求：发送短语后也继续留在背包。** 已把 `usePhrase` 的背包 overlay 分支改为只清 `WheelController` overlay、不执行 `setScreen(null)`；世界轮盘发送后仍回游戏。最新复测见上一条。
- **你第四次要求：轮盘样式改为四条穿过圆心的线切割成八等分。** 已将矩形标签换成饼形扇区并完成初版复测（8 条 / 9 条轮盘、overlay 扇区点击、发送后留背包）。
- **你第五次要求：分割线应为水平、垂直和两条对角线。** 已按此方向重排：第 1 条位于右上扇区，随后顺时针排列；扇区填充、角度命中索引和标签布局全部同步旋转。标签统一为“图标在文字上方”，并用四角几何检测二分求最大宽度（超长才省略）。这是当前版本。
- 标准方向自动化复测：8 条世界轮盘、9 条“全部（9）”轮盘截图通过；在背包 overlay 用合成点击 -67.5° 的第 1 条扇区，日志 `rotated sector click result=true overlayActive=false screen=InventoryScreen...`，聊天出现 `<Player334> 我有这个。`，背包保持打开；`gradlew build` 通过。
- **随后你提出：轮盘太大、背景可以更透明、在设置里加 0–100 不透明度滑块、选项也半透明、删除最外圈圆边。** 已把轮盘半径从 0.42 调到 0.34（约小 19%）、中心 hub 42→38，删掉外圈描边，并把扇区/选项底色改为半透明。新增 `wheelBackgroundOpacity`（默认 30）和设置页上的 0–100 滑块。
- 本轮自动化复测：设置页显示默认 30%；用键盘把滑块调到 0%（中间看到 29%），Esc 关闭后配置写入 `wheelBackgroundOpacity: 0`；0% 轮盘确认全屏暗幕消失（背景角落平均亮度 13.69，对比 30% 时 10.49）。随后把运行配置恢复为默认 30%。
- **你反馈“在创造模式下背包中用快捷键不生效”。** 原因是创造背包为 `CreativeModeInventoryScreen`（不是 `InventoryScreen`），并且它重写了鼠标/键盘/滚轮/拖动等全部输入；之前只放行了普通 `InventoryScreen`，输入拦截也只覆盖了 `AbstractRecipeBookScreen`。现在 `WheelController.isSupportedInventoryScreen` 同时接受两种背包屏；新增 `CreativeModeInventoryScreenMixin` 把 `mouseClicked` / `mouseReleased` / `mouseDragged` / `mouseScrolled` / `keyPressed` / `keyReleased` / `charTyped` 先转给 overlay；K 设置键也通过两种背包的 `keyPressed` 层生效（`SettingsScreen` 以当前背包为 parent，关闭后回到它）。
- 本轮创造模式实测（窗口先用 UIA 最大化到 1666×1002）：用世界允许的命令 `/gamemode creative` 切到创造，按 E 看到带分类标签的创造背包；K → 设置页 → Esc 回到同一创造背包；按住左 Alt 并合成左键点击 `getHoveredSlot` 实际命中的创造物品格 → 日志 `[debug] creative Alt+left result=true overlay=true slot=0 at 346.0,210.0`，截图显示轮盘叠在创造背包上；再向同一屏发合成的扇区左键 → `[debug] creative sector click result=true overlayStillOpen=false screen=...CreativeModeInventoryScreen`，聊天出现 `<Player957> 我有这个。`，创造背包仍打开。普通生存背包的 E → K → Esc → 原背包也通过。测试用的调试代码已删除，`gradlew build` 通过。
- 请再用真实鼠标确认第 5 步：标准方向扇区的悬停/点击应正常，轮盘打开时背景是原背包界面，按 Esc 或发送短语后背包都仍开着（发送后聊天应出现短语）；也请试一下设置页滑块拖动到 0 和 100 的效果，以及在创造背包里按左 Alt + 左键和 K。

## 路线图

- [x] 第 1 步：轮盘、配置短语、按键、设置页、256 保护
- [ ] 第 2 步：准星实体/方块与坐标变量
- [ ] 第 3 步：背包悬停物品、数量与数据组件变量
- [ ] 第 4 步：原版工作台单配方的直接原料缺口
- [ ] 第 5 步：服务端伴侣（握手、自定义通道、系统消息、预设、有限编辑、上限）
- [ ] 第 6 步：图形化自定义界面和完整游戏内设置

## 来源

工程骨架来自 [Fabric 官方示例模板](https://github.com/FabricMC/fabric-example-mod)（提交 `3801e90f105ab4b2edecf432240e5fc2c2d5a5fd`），已改为面向 Minecraft 26.3 的纯客户端工程。模板骨架使用 CC0-1.0，见 `LICENSE`。
