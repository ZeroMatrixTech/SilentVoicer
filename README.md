# Silent Voicer（静默语者）

给能听但没法或不想开麦的玩家用的 Minecraft Java 版 Fabric 模组。用上下文感知的快捷短语，通过原版玩家聊天发送文字。**只装客户端即可使用**，专用服务器可选装同一个 jar。不做语音合成，不依赖 Simple Voice Chat。

> **第 1–4 步已完成。第 6 步已支持游戏内编辑、复制、按分类插入变量、图标搜索和样例预览。** 按 K 打开设置，可直接进入原版按键绑定页。
>
> 第 5 步的可选服务端伴侣原型已支持可配置限额和只读共享短语，发送仍走原版玩家聊天。其余范围和验收进度见 [ROADMAP.md](ROADMAP.md)。

![World 轮盘：8 条默认短语](docs/screenshots/step1-wheel-8.png)

*截图都是中文界面。四滑块设置页（旧截图，当时尚无“分类标签提示”开关）见 [第 2 张](docs/screenshots/step1-settings-opacity.png)，轮盘背景不透明度设为 0% 的轮盘见 [第 3 张](docs/screenshots/step1-wheel-surface-0.png)；7 条时全部填充见 [第 4 张](docs/screenshots/step1-wheel-7-phrases.png)，8 条时“全部短语”页见 [第 5 张](docs/screenshots/step1-all-phrases-8.png)，悬停的环形高亮见 [第 6 张](docs/screenshots/step1-wheel-hover-annular.png)。游戏内/背包界面分别设成 0/10 与 60/80 的透明度对比见 [第 7 张](docs/screenshots/step1-context-opacity-world.png) 和 [第 8 张](docs/screenshots/step1-context-opacity-inventory.png)。第 2 步轮盘中心“当前选中 + 黄色下划线名称”见 [第 9 张](docs/screenshots/step2-wheel-name-only.png)，悬停名称的详情窗见 [第 10 张](docs/screenshots/step2-wheel-name-tooltip.png)，无目标轮盘见 [第 11 张](docs/screenshots/step2-no-target-wheel.png)，短语分类标签见 [第 12 张](docs/screenshots/step2-phrase-categories.png)。*

## 现在能做什么（第 1–4 步及第 6 步当前能力）

### 轮盘样式

- 一个圆形轮盘被**八条独立分割线**切成 8 个等角度扇区。
- 八条分割线是各自独立的径向线段，沿**水平、垂直和两条 45° 对角线**方向；线的内端与中心圆环、外端与轮盘外缘都留出 4px 间隙（两端都不贴边）；圆环和分割线使用同一种颜色。短语槽位从**正下靠左的 0 号位**开始顺时针编号：0 是“取消”，1–7 依次是短语槽位（8 条及以上时 7 号位变成“全部短语（N）”，N 为当前条件下可见的短语数）。
- 每个扇区里图标在名称上方；标签的位置会按扇区几何计算，只有确实放不下时才显示省略号。指针悬停的扇区高亮；高亮会按中心圆半径挖空，与可点击的环形扇区范围一致，不会覆盖中心圆。
- 轮盘半径为屏幕短边的 34%；不绘制最外圈描边。
- 四个透明度滑块，按上下文分开（设置页）：**游戏内 · 界面背景不透明度**（默认 30）和**背包界面 · 界面背景不透明度**（默认 30）分别控制两种轮盘背后的全屏暗幕；**游戏内 · 轮盘背景不透明度**（默认 65）和**背包界面 · 轮盘背景不透明度**（默认 65）分别控制两种轮盘扇区与中心圆的底色（0–100；0 时只剩分割线、圆环、文字和图标）。
- 中心圆形 hub 第一行显示“当前选中”，下面显示准星目标的名称（例如“橡木原木”，**黄色带下划线**）；把鼠标移到名称上会弹出原生悬浮窗，显示名称、类型、完整 ID 和坐标。没有准星目标时第二行显示“无准星目标”；背包轮盘则显示 Alt+左键选中物品的名称（同样黄色带下划线），悬停显示与 `item.general` 相同的原版 ItemStack tooltip。圆环比上一版再缩小 1px，并改用像素中心绘制，去掉了上下左右各 1px 的毛刺；圆环与八条分割线之间仍留有小间隙。

### 快捷键（可在 选项 → 控制 → 按键绑定 → Silent Voicer 修改）

- **左 Alt**：打开轮盘（默认）。
- **K**：**仅在游戏世界里、没有打开任何界面时**打开 Silent Voicer 设置页（默认）；在生存背包或创造背包里按 K 不会打开设置菜单。设置页中“Cancel wheel on damage / 受伤时取消轮盘”默认 **ON**；还有四个滑块（游戏内 / 背包界面 × 界面背景 / 轮盘背景，0–100；点“完成”、按 Esc 或进入短语管理时保存，切换开关不会提前保存滑块），以及“分类标签提示”开关（默认开；控制“全部短语”页悬停分类标签时的说明浮窗，切换后立即保存）。设置页还提供 **短语管理…**、**重新读取配置** 和 **按键绑定…**。在原版按键绑定页找到 Silent Voicer 分组即可改键，返回设置时保留滑块草稿。

### 游戏内短语管理

按 K 打开设置页，点底部 **短语管理…**。管理页顶部有 **世界轮盘 / 背包轮盘** 两个标签，显示当前上下文的短语条数。

- 点击列表里的某条短语会选中它（行首出现 `>`），再用 **编辑 / 复制 / 删除 / 上移 / 下移**。用滚轮滚动或按 Page Up / Page Down 翻页。短语或自定义链接滚出可见区域后，选中状态会清除，翻回原页也要重新选择。
- **复制** 会打开一份带新名称的草稿，保留原来的模板、图标、分类和自定义链接。保存后追加到当前轮盘末尾，原短语不变。
- **新增 / 编辑** 时填写显示名称、模板和图标物品 ID。点“分类”切换显示条件。世界轮盘有通用、任意目标、方块、实体四类，背包轮盘有通用、物品、配方三类。背包的通用短语在普通物品和配方两种轮盘中都显示。
- **插入变量** 会列出适合当前轮盘和分类的变量。用名称或说明搜索，点一项或按回车选中本页第一项，变量会插在模板光标处。已有占位符内部不能插入。也可以直接手填。窗口较高时下方会显示样例预览。
  - 世界和背包都能插入 `{player.x}` 等玩家和世界变量。切到任意目标、方块或实体后可以选目标变量。任意目标和实体分类还可选择 `{target.same_kind:1}` 至 `{target.same_kind:16}`。
  - 背包的“物品”分类可插入 `{item.count}` 等物品变量。“配方”分类可插入 `{recipe.missing}` 等配方变量。
- **选择图标** 支持按当前语言的物品名或原版物品 ID 搜索。例如输入 `oak slab` 或 `minecraft:oak_slab`。点击条目只更新草稿，也可手填物品 ID。找不到的 ID 仍回退为纸张图标。
- **插入自定义链接** 时点“自定义链接”。新增或改名后保存，列表会滚到刚保存的链接并选中它。确认行首的 `>` 和 ID，再点“插入玩家”“插入目标”或“插入物品”。例如动作 ID 为 `help` 时，“插入玩家”会插入 `{player.custom.help}`。
- **编辑自定义链接** 时，改过 ID、显示文字、正文或悬停提示，按 Esc 或点“取消”都会询问是否放弃。选“继续编辑”保留当前输入，选“放弃修改”只丢弃这次链接编辑。未改动或已改回原值时直接返回。
- 选择器中按 Esc 返回草稿。短语编辑页有修改时按 Esc 会询问是否放弃，选“继续编辑”保留修改。直接点“取消”会丢弃草稿。Tab / Shift+Tab 用于切换焦点。
- 同一轮盘内重名、图标 ID 无效或模板中出现未知变量时会提示。未知变量保留原文。空字段、分类与变量不匹配、无效的自定义链接仍会阻止保存。
- 保存会先验证整个候选列表，再写回 `silentvoicer.json` 并立即更新内存，**下一次打开轮盘就生效**，不用重启。
- 删除短语或自定义链接都要确认。链接确认页会列出目标 ID。仍被模板引用的链接不能删除。删除链接只修改短语草稿，保存外层短语才会写入配置。删除短语本身则在确认后立即保存。

### 打开轮盘

- 在游戏世界中：**按住左 Alt 再按右键**。准星指到实体或方块时显示相应分类的短语；**没有指向任何物体时也照常开轮盘**，但只显示 `always`（通用）短语。原本要被这一下右键触发的原版交互被轮盘消耗。
- 在自己的背包界面（生存背包或创造模式的分类背包均可）：**按住左 Alt + 左键点击非空物品格**。光标上正拿着物品时不开轮盘，以免和原版拿放逻辑混淆。轮盘会**叠在背包界面之上**，不会关闭或替换背包；轮盘打开时，底层**所有 widget**（搜索框、按钮、物品格等）都不再判定 hover/tooltip，也不会请求 I 形文本光标；`ScreenMixin` 把底层的 renderState/deferredElements 鼠标坐标改为离屏并请求 ARROW 光标，关闭后恢复。创造背包的分类页、滚动与搜索也不会抢输入。 点击轮盘选项/取消关闭 overlay 后，同一次物理点击的 `mouseReleased`（以及按住时的 drag）也会被吞掉，不再落到背包界面。
- 打开时这次点击被消耗；轮盘显示鼠标指针。世界轮盘会把鼠标放到窗口中心；背包轮盘保持呼出前后的真实鼠标位置不变，不把指针拉回中心。松开左 Alt 不会关闭轮盘。
- 轮盘打开期间世界继续运行；窗口失焦不会关闭轮盘，也不会被原版的“失焦自动暂停”替换。
- 中心第一行是“当前选中”，下面是准星目标名称（黄色下划线），鼠标移到名称上会显示详细信息（类型、ID、坐标）；没有准星目标时显示“无准星目标”；背包轮盘中心显示 Alt+左键选中物品的名称，悬停显示与 `item.general` 相同的原版 ItemStack tooltip。取消在轮盘正下靠左的“取消”扇区；点它或按 Esc 会取消并回到打开前的游戏。从背包打开时，取消只收走轮盘，原来的背包仍然打开。选中短语发送后也只收走轮盘，背包继续保持打开。
- 用指针悬停扇区、左键单击选择。取消、返回不会发送消息。
- 选中普通短语后通过原版聊天发送，无需按 Enter。装有伴侣的专用服务器会先核准本次选择。
- 最终文字（包括变量替换后）超过游戏的 256 字符上限时：不发送、不截断，在屏幕底部提示长度；替换后为空也不发送并提示。

### 模板变量（第 2 步）

世界轮盘的 `template` 支持 `{...}` 占位符；`displayName` 不解析变量。变量值在**打开轮盘那一刻**捕获成快照（之后实体移动也不变），名称按发送方客户端语言显示。

| 变量 | 值 |
| --- | --- |
| `{player.x}` / `{player.y}` / `{player.z}` | 玩家脚下方块坐标（整数） |
| `{target.name}` | 准星目标名：方块名；实体优先自定义名，没有则用类型名 |
| `{target.id}` | 注册表 ID，如 `minecraft:grass_block`、`minecraft:armor_stand` |
| `{target.x}` / `{target.y}` / `{target.z}` | 目标所在方块坐标（实体用其所在方块） |
| `{target.kind}` | `方块` / `实体`（英文界面为 `block` / `entity`） |
| `{target.landing}` | 建议的传送落脚坐标串 `x y z`（空格分隔）：有碰撞的方块为 `y+1`，无碰撞方块（草、枯叶堆、樱花丛等）和实体为原坐标；可直接用于 `/tp @s {target.landing}`。无目标时为空 |
| `{target.general}` | 目标的轻量聊天链接：`[目标名]`；悬停显示名称、血量（生物实体）和灰色 ID（见下节） |

例：`我在 {player.x},{player.y},{player.z}，看到 {target.name}（{target.id}）。` → `我在 -6,65,-8，看到 草方块（minecraft:grass_block）。`

- 未知的 `{...}` 原样保留；已知变量没有值时替换为空字符串。不过 `always` 分类的短语不允许引用 `{target.*}`（见下方分类规则），所以无目标时不会出现空参数。
- 变量值不会再次展开占位符；其中的换行、控制字符和 `§` 会变成空格。
- 背包轮盘没有准星目标；inventory 由自己的 `always` / `item` / `recipe` 分类筛选（见分类规则）。普通背包轮盘点非空槽时捕获悬停物品快照（第 3 步）；点空槽则打开配方查询（第 4 步）。

### 目标聊天链接（{target.general}）

`{target.general}` 把世界轮盘打开时准星指向的目标做轻量快照，发到聊天里显示成 AQUA 色的 `[目标名]`。它只记录：

- **方块**：本地化名称、注册表 ID（灰色）
- **生物实体**（`LivingEntity`）：显示名、当前血量 / 最大血量、注册表 ID（灰色）
- **非生物实体**：显示名、注册表 ID（灰色），没有血量行
- 不记录方块状态属性、方块实体数据、容器内容或任何服务端权威数据

悬停时用 `HoverEvent.ShowText` 显示原版风格 tooltip：第一行是名称，有血量的下一行是「生命值：x / y」（英文 Health），最后一行 ID 为灰色。它不会复用原版物品 tooltip 的渲染，因为原版 `ShowEntity` 只有 type/UUID/name，没有血量，也没有通用的方块信息 hover。

- 和 `{target.*}` 一样，短语分类不能是 `always`：必须用 `target` / `block` / `entity` 分类
- 通过聊天标记 `[SVT:1:...]`（压缩 JSON）传递；只有装了本模组的客户端解析，未装模组客户端看到原标记
- 消息总长仍受 256 字符限制；无目标时变量为空，不会显示

### 自定义动作链接

> 已包含在 main 中。

短语可以按 ID 定义多个自定义动作：

```json
"template": "{player.custom.help} / {target.custom.tp}",
"category": "target",
"customs": {
  "help": {"name": "帮助", "text": "/help"},
  "tp": {"name": "传送到{target.name}", "text": "/tp @s {target.landing}", "hover": "左键点击将传送命令填入聊天框"}
}
```

- 三种占位符：`{player.custom.<id>}`（世界/背包都可用）、`{target.custom.<id>}`（仅世界轮盘）、`{item.custom.<id>}`（仅背包轮盘）。不带 ID 的写法无效
- ID 为 1–32 个小写字母、数字或下划线；`name`（显示文字，≤64 字符）和 `text`（点击填入的文本，≤256 字符）必填，`hover`（≤128 字符）可选
- 同一模板可放多个同级的 custom 占位符；相同 ID 多次出现就是相同链接。模板引用了不存在的 ID 会在保存/加载校验时报错
- `name` / `text` / `hover` 里可以引用普通快照变量（只展开一层，如 `{target.x}` / `{target.landing}`）；不能再引用 `{player.custom.*}` / `{target.custom.*}` / `{item.custom.*}`（禁止递归）
- 被引用的 custom 字段也参与现有上下文校验：字段里出现 `{target.*}` 时分类不能是 `always`；`wheels.world` 的字段里不能用 `{item.*}`。这些错误在 custom 单项编辑页保存时就直接提示，不用等到短语保存
- 可插入的类按轮盘限制：世界轮盘只能 `player` / `target`，背包轮盘只能 `player` / `item`（`recipe` 类以后预留）。手动在 world 写 `item.custom.*` 会被 item 变量校验拒绝；手动在 inventory 写 `target.custom.*` 会被校验拒绝
- 背包物品快照来自 **Alt+左键事件坐标命中的槽位**（不是之后移动的鼠标位置）；`item.custom` 和 `item.*` 都用这份快照
- 发送端会为每个动作生成 `[SVC:1:...]` 压缩快照标记；接收端重建 AQUA 色 `[显示文字]`，`HoverEvent.ShowText` + `ClickEvent.SuggestCommand(text)`
- 左键只是把 `text` 填入聊天栏，不自动执行；悬停显示自定义 hover（如有）、系统提示、灰色的填入文字和“不会自动执行；按 Enter 发送。”
- 只有装了 Silent Voicer 的客户端能还原；普通客户端看到 `[SVC:1:...]` 原标记。最终消息仍受 256 字符限制，多个链接都会计入

**编辑器：** 在短语编辑页点「自定义链接（N）…」进入列表；列表可新增、编辑、删除、选择一行后「插入玩家」和上下文对应的「插入目标」（世界轮盘）/「插入物品」（背包轮盘）把占位符插到模板输入框光标处。单项编辑页填写 ID、显示文字、点击填入的文字、可选悬停提示。删除仍被模板引用的动作会被阻止；修改 ID 时模板里对应的占位符也会同步更新。所有修改只属于短语草稿：在短语编辑页点保存才写入配置，取消则全部丢弃。

- 光标在任意 `{...}` 占位符内部时，插入按钮会拒绝并提示，不会把原有占位符切成两半；手改造成的嵌套/未闭合 custom 占位符也会被保存/加载校验拒绝
- 插入成功后回到短语编辑页，焦点留在模板输入框，光标位于插入的占位符之后
- 短语保存时会对“模板 + custom 链接”的静态预览做 256 字符检查（变量占位符尚未展开）；明显超长就不允许保存，发送时仍保留最终长度校验

### 背包物品变量（第 3 步）

在背包轮盘成功打开时（点击的是**非空悬停槽位**），捕获该槽位 `ItemStack` 的一份拷贝作为快照；之后槽位变化不影响已打开的轮盘。空槽位不打开背包轮盘：光标不拿物品时 Alt+左键空槽会打开配方查询。

| 变量 | 值 |
| --- | --- |
| `{item.name}` | 物品显示名；有自定义名时优先自定义名 |
| `{item.id}` | 物品注册表 ID，如 `minecraft:iron_pickaxe` |
| `{item.count}` | 这一个物品堆的数量（单件为 1；不跨格合并） |
| `{item.custom_name}` | 自定义名原文；没有自定义名时为空 |
| `{item.damage}` / `{item.max_damage}` | 可损坏物品的当前损耗 / 最大耐久；不适用时为空 |
| `{item.enchantments}` | 可读附魔列表（含等级），如“锋利 V、耐久 III”；没有时为空 |
| `{item.general}` | 物品总属性：可分享的 `[物品名]` 链接；在聊天中由装了本模组的客户端解析，悬停显示原版物品悬浮窗（见下节） |

例：`我有 {item.name} ×{item.count}。` / `损耗：{item.damage}/{item.max_damage}`

- 只用客户端能读到的数据组件；缺组件、物品不适用时该变量为空。
- `item.damage/max_damage` 只在最大耐久大于 0 时填值；附魔同时读取普通附魔和附魔书的存储附魔，名称与等级用发送方客户端语言，按名称排序后用本地化分隔符连接。
- 这是**白名单摘要**，不开放 SNBT / 任意数据组件转储。
- `{item.*}` 只能用在 `wheels.inventory` 的 `item` 分类；`wheels.world` 的短语、inventory 的 `always` / `recipe` 分类使用 item 变量会被配置校验拒绝。普通背包轮盘点非空槽打开时才有悬停物品快照。
- 变量值先快照再替换：替换时统一做单行清理（见上节），未知变量原样保留。

### 分享物品到聊天（物品链接）

`{item.general}` 发送一个背包悬停物品的可悬停链接。它必须配合游戏内的聊天显示使用，**不能像普通变量那样独立显示**：

标签规则：**可堆叠物品**（`ItemStack.isStackable()`）显示 `[物品名]x数量`，如 `[橡木原木]x64`（数量为 1 时也显示 `x1`）；**不可堆叠物品**（工具、武器、盔甲、潜影箱、收纳袋等）只显示 `[物品名]`。**只有 `[物品名]` 是链接/悬浮窗范围，`x数量` 是随后并列的普通文字，悬停它不会弹出物品 tooltip。**

在 26.3 中，潜影箱与收纳袋的物品定义都是 `stacksTo(1)`，无论是否装有内容物都不可堆叠，因此不会显示 `xN`；它们的内容物组件仍会随快照保存，悬浮窗仍显示原版 tooltip。

- 发送者点击含 `{item.general}` 的短语时，聊天内容仍是普通文本，但里面带 `[SV:1:<压缩数据>]` 标记；原版客户端（或未装本模组的客户端）看到原始标记
- **装了 Silent Voicer 的客户端**收到消息时，用 Fabric 的 `ClientReceiveMessageEvents.ALLOW_CHAT` 解析标记：完整物品快照（种类、数量、所有已存数据组件）解码后生成青色 `[物品名]`（例如 `[钻石剑]`）；鼠标悬停时是原版 `HoverEvent.ShowItem` 悬浮窗，内容、颜色等与原版物品 tooltip 一致
- 快照来自背包轮盘打开时的 `ItemStack`，包含附魔、自定义名、损耗、存储附魔（附魔书）等；不是只发注册表 ID
- 原始聊天的用户名/颜色等样式会保留；无法解码的标记原样显示，不会让游戏报错
- 消息总长仍受原版 256 字符上限限制（含标记）；当前压缩后的典型值：改名钻石剑约 121、三附魔改名下界合金剑约 165、三附魔书约 130 字符。物品组件过多时可能放不下，此时沿用超长提示、不发送
- `{item.general}` 属于 `item.*`，和其余 item 变量一样只在 `wheels.inventory` 中合法；`wheels.world` 使用会被配置校验拒绝
- 这是**装本模组的客户端**才能解析的链接（和 JEI 的聊天物品链接同样思路）；不能把它变成所有原版玩家的 server Component，纯客户端没有那种聊天协议能力
- **隐私提醒：** `{item.general}`（以及 `{item.link}`）会把物品完整的 `ItemStackTemplate` 组件快照压缩编码进聊天文本。压缩不是加密：服务器、聊天日志和未装 mod 的客户端都能看到并解码，快照可能包括自定义数据组件、lore、成书内容等。不要分享带有敏感组件的自定义物品。

配置示例：`{"displayName":"分享物品","icon":"minecraft:book","template":"{item.general}","category":"item"}`

### 短语分类与显示条件（第 2 步；第 4 步重写 inventory 分类）

每条短语有 `category`。**world 和 inventory 是两套分类，不能混用。**

世界轮盘（`wheels.world`）：

| category | 中文标签 | 何时显示 |
| --- | --- | --- |
| `always` | 通用 | 无目标也能显示 |
| `target` | 任意目标 | 准星命中方块或实体 |
| `block` | 方块 | 准星命中方块 |
| `entity` | 实体 | 准星命中实体 |

世界轮盘按当前目标筛选：无目标（MISS）→ `always`；方块 → `always + target + block`；实体 → `always + target + entity`。

背包轮盘（`wheels.inventory`）：

| category | 中文标签 | 何时显示 |
| --- | --- | --- |
| `always` | 通用 | 普通背包轮盘和 recipe 快照轮盘都显示 |
| `item` | 物品 | 仅普通背包轮盘（Alt+左键非空槽，存在 `item.*` 快照） |
| `recipe` | 配方 | 仅配方快照轮盘（配方搜索并确认数量后） |

- 普通背包轮盘 → 通用 + 物品；recipe 快照轮盘 → 通用 + 配方。
- `player.*` 两边都可用，不需要单独的 player 分类。
- 校验按分类限制变量：通用不得用 item/recipe，item 不得用 recipe，recipe 不得用 item；inventory 不接受 `target.*`。world 不接受 item/recipe 变量。
- 模板引用的自定义动作也要遵守分类规则。`name`、`text`、`hover` 中的 `{recipe.*}` 只适用于背包的“配方”分类。若重读提示 `wheels.world[0].customs.help.text`，请移除该字段的配方变量，或将整条短语移到背包的“配方”分类。未引用的动作可以保留。
- 旧配置加载时，inventory 的 `always` 若引用 item 变量会自动迁为 `item`。旧 `target/block/entity` 分类留在 inventory 是死数据，现在会被校验拒绝，请删除或移到 world。
- 旧配置未写 `category` 时仍按模板推断：包含 `{target.` → `target`，否则 `always`。显式写错变量/分类会在配置校验时报错。
- 全部短语页的 N 是**当前条件下可见的短语数**；分类标签悬停说明仍受 `showCategoryTooltips` 控制。

### 配方查询与直接原料缺口（第 4 步）

背包里光标不拿物品时，**左 Alt + 左键点击空槽位**打开「配方查询」（非空槽位的 Alt+左键仍是原背包轮盘）。

- 搜索：中文名、英文（`oak planks`）、内置拼音全拼与首字母（`xiangmumuban` / `xmmb`）、物品 ID（`oak_planks` / `minecraft:oak_planks`）。大小写、空格、下划线不敏感；按精确 > 前缀 > 包含排序。留空显示全部配方。
- 数据来自客户端 `ClientRecipeBook` 的所有 `RecipeDisplayEntry`。每个具体配方一行；同一产物有多个配方全部列出、可滚动，不截断。每行显示产物、单次产出、使用的工作站（工作台/熔炉/切石机/锻造台等）和原料摘要。未知模组 display 会标记“暂无法计算缺口”。**熔炉燃料不计数**。
- 选择配方后填**目标成品数**（1–1,000,000，默认 1）。`合成次数 = ceil(目标数 / 单次产出)`；实际产出 = 次数 × 单次产出。例：橡木台阶出 6，要 4 → 算 1 次，需 3 橡木木板，得到 6。只算这个配方的直接原料，不递归合成，也不自动填格/移动物品。
- 已有材料 = 主背包 + 快捷栏的 36 个槽位，不含盔甲、副手、光标和合成格。缺口 `max(0, 需求 - 已有)`，替代原料按候选集合合计并顺序扣减（非全局最优）。
- 替代原料的显示：若原料是 tag 且展开后只有 1 种物品，直接显示该物品名；有多种物品时显示本地化的 tag 标签（如「任意木板」），不再把全部候选名用 `/` 拼接。语言键为 `tag.silentvoicer.item.minecraft.<tag path>`；原版 44 个相关 tag 的中英文文案已加入 `zh_cn` / `en_us`，未知 tag 回退到候选名拼接。
- 容器：`计入潜影箱和收纳袋中的物品` 默认开（只算直接内容物）；`完全搜索（递归容器）` 默认关，**红字警告**，勾选后递归所有嵌套原版潜影箱/收纳袋。容器本身也作为普通物品计数。递归深度上限 16、总 stack 上限 4096；超限会停止并提示结果可能不完整。
- 确认后生成一次性 `recipe.*` 快照，并打开仅显示 **通用 + 配方** 的短语轮盘。新配置的第一个配方扇区是“材料缺口”。已有配置不会自动追加。需要时按 K → 短语管理 → 背包轮盘 → 新增，填入名称和图标 ID（如 `minecraft:crafting_table`），分类选“配方”，填入下面的模板。

  ```text
  我要做{recipe.result.name}x{recipe.wanted}，{recipe.missing}。
  ```

  有缺口时 `recipe.missing` → `还差 橡木原木x1、木棍x2`；无缺口 → `材料齐全`。

| 变量（仅 inventory 的 `recipe` 分类） | 值 |
| --- | --- |
| `{recipe.result.name}` / `{recipe.result.id}` | 产物显示名 / 注册名 |
| `{recipe.result.count}` | 单次合成产出数 |
| `{recipe.station}` | 工作站显示名 |
| `{recipe.wanted}` / `{recipe.crafts}` / `{recipe.actual}` | 目标数 / 向上取整后的合成次数 / 实际产出数 |
| `{recipe.missing}` | 缺口摘要；无缺口为“材料齐全” |

内部中间量用 `long` 并做乘法溢出检查；输入超过上限或溢出时拒绝计算并提示。

- 已知边界（2026-12-23 实测）：创造/命令取得的带 NBT/组件的普通 `minecraft:chest` 暂时没有被计入「已有箱子」；正常生存箱子计数正常。原版潜影盒配方的 `chest` 原料没有组件约束，这是尚未定位的组件物品边界，不影响正常生存玩法，暂不修。

### 短语增强（2026-12-25）

- **颜色码**：模板和 custom 的 `name` / `text` / `hover` 字段支持 `&a`–`&f`、`&0`–`&9`、`&l` / `&o` / `&r` 等格式码，以及 `&#RRGGBB`；`&&` 输出普通 `&`。只在作者写的字段里解析，不解析变量值里的 `&`。链接组件会继承 marker 前的颜色码，不再总是 AQUA。 原版服务端拒绝玩家聊天里的 `§`，因此带样式的最终文本会编码成显式 `[SVW:1:<payload>]` 样式消息 marker，只有这个 marker 内部才由 `ChatLinkRegistry` 解码颜色；普通聊天里的 `U+E000` 不再被当格式码还原，变量值里的 `§` / `U+E000` 会被清理。带样式消息编码后的长度也受原版 256 字符上限检查。
- **玩家变量**：`player.health`（数值）、`player.health_all`（当前/上限）、`player.hunger`、`player.hunger_all`、`player.armor`、`player.dimension`、`player.biome`（本地化群系名）；打开轮盘时快照。
- **世界变量**：`world.weather`（晴朗/降雨/雷暴）、`world.time`（`第 12 天 08:30`）、`world.day`、`world.clock`（`HH:MM`，tick 0 对应 06:00）。
- **`{item.link}`**：只输出可悬停的 `[物品名]` 链接，不带数量；与现有 `{item.count}` 搭配，如 `{item.link} x{item.count}`。旧 `{item.general}` 行为不变（可堆叠时仍带 `x数量`）。
- **同种生物数量**：`{target.same_kind:16}`，半径只允许 1–16，超范围在配置校验中报错；目标必须是 LivingEntity，统计同 `EntityType` 的已加载/已追踪生物（球面距离，**包括目标自身**）。客户端看不到的实体不计入。
- **编辑页样例预览**使用固定的玩家、世界、目标、物品和配方数据。标题显示样例长度 `N/256`。先检查渲染文本，未超限时再计入样式编码开销。超限或没有可见文字时会提示。固定彩色文本编码后超限会阻止保存，动态样例的警告本身不阻止保存。发送时按实际快照复查，只有样式码或空白的结果不会发送。

- **未引用自定义动作**：`PhraseRenderer` 只渲染/校验模板实际引用的 custom；未引用项可以保留在配置里，但不会影响发送或预览。
- **`same_kind` 前导零**：只接受规范写法 `:1`–`:16`；`:01`/`:016` 在配置校验时报错。
- **本地化**：配方缺口分隔符走语言文件（中文 `、`，英文 `, `）；编辑页样例预览中的群系、时间、天气、方块/物品/配方名和缺口文案均按当前语言生成。

### 选项数量与“全部短语”

每个上下文（世界轮盘 / 背包轮盘）各有一个独立的有序短语列表。轮盘固定：**正下靠左**0号位是“取消”；**正下靠右**7号位在 8 条及以上时变成“全部短语（N）”（N 为当前条件下可见的短语数）。短语从正下靠左的取消位之后顺时针摆放：1号位左下靠左、2号位左上靠左、3号位左上靠上、4号位右上靠上、5号位右上靠右、6号位右下靠右、7号位右下靠下。以下数量均按目标类型筛选后的可见短语计。

- **7 条以内**：全部短语直接显示，最多填满除“取消”外的 7 个扇区；不足 7 条时剩余短语扇区留空、不可选。
- **8 条及以上**：6 个短语扇区显示前 6 条；正下靠右扇区变为 **全部短语（N）**，点击进入可滚动列表页（标题同为“全部短语（N）”，能看到全部 N 条）。从列表选一条会走同样的发送流程；列表页的“返回”或 Esc 回到轮盘，轮盘里按 Esc 取消。

## 可选服务端伴侣（第 5 步原型）

- **只装客户端**。单人世界和未声明伴侣通道的服务器均沿用原版聊天。选择短语时无需等握手，模组不发伴侣请求。
- **双端安装**。在自有 Fabric 专用服务器和测试客户端的 `mods/` 各放一份 `build/libs/silentvoicer-0.1.0.jar`，两端都需要 Fabric API。无需修改 `silentvoicer.json`。伴侣不启动于单人内置服务器，也不会接管手打聊天。
- **发送**。照常在世界用左 Alt + 右键，或在背包用左 Alt + 左键打开轮盘并选择短语。握手后客户端只向伴侣申请一个发送名额，请求只含序号。获准后仍有聊天权限才会调用一次原版 `sendChat`。正文只经原版聊天发送，原版签名、聊天审核和服务器限制继续生效。服务器仍可能拒收，获准不代表其他人已收到消息。
- **原型限制**。渲染后的空白、控制字符和超过 256 字符的文本不发送。默认每位玩家两次获准至少间隔 1 秒，滚动 60 秒内最多获准 10 次，重连不重置，服务器重启清空。原版后来拒收也会占用本次名额。不做系统消息广播。
- **失败处理**。已声明完整通道时，进入可操作界面后才启动后台握手，最多等 5 秒。玩家选好短语后最多再等 1 秒完成握手，不延长原期限。申请许可另有 3 秒超时。仅保留一次待处理选择，再次点击会提示忙。拒绝、超限、申请超时或断线都不重发。握手超时、协议不兼容或通道撤销会停止本连接的轮盘发送，需重连。错误用本地红字提示，服务器不能用回包指定聊天内容。

### 服务器短语怎么用

1. 打开世界或背包轮盘。若服务器给当前场景提供了短语，左上会出现服务器入口。本地短语的槽位、排序和编辑器不变。
2. 点击入口，滚轮或翻页按钮浏览。选择一项会显示全文，核对后点击发送。确认前不会申请名额。按 Esc 或返回可取消。窗口放不下全文时请先放大窗口或调低 GUI 缩放。
3. 管理员更新了列表时，旧确认页失效，请重新打开轮盘。已确认并在等待许可的文字保持原样。断线清除列表和待发内容，服务器短语不会写进客户端配置。

### 专用服务器设置

以下是原型约定，均不要求改动玩家的 `config/silentvoicer.json`。

**收紧限额**。在服务器 `config/silentvoicer-limits.json` 填写例如 `{"cooldownMs":2500,"perMinute":3}`，重启生效。只接受整数，冷却范围 1000–60000 毫秒，滚动一分钟上限 1–10。文件或字段缺省时用默认值，不自动写文件。未知字段、重复字段、非法值或读取失败都会让伴侣拒绝握手。客户端显示协议不兼容，管理员请看服务端日志，修复后重启。手打聊天不受此限额约束。

**维护短语**。控制台或有原版 `LEVEL_ADMINS` 权限的操作者可使用以下命令。游戏内带 `/`，控制台省略。先用 `list` 读取当前版本和全局序号，每次写入带上当前版本，成功后版本加一。下例从空列表开始。

```text
/svpreset list
/svpreset add 0 world regroup "集合" 大家到营地集合
/svpreset add 1 inventory iron "缺铁" 我还需要铁锭
/svpreset rename 2 regroup "营地集合"
/svpreset move 3 iron 1
/svpreset delete 4 iron
```

- 两个场景共用最多 32 条。ID 全局唯一，只用 1–32 位小写英文字母、数字和下划线。名称最多 32 个 UTF-16 代码单元，中文或带空格的名称用英文双引号。正文取余下整行，最多 256 个 UTF-16 代码单元。名称和正文仅接受单行纯文本，禁止命令前缀、模板花括号、控制字符、样式码和 `[SV` 标记。
- 首次成功修改才创建服务端 `config/silentvoicer-presets.json`。原子保存成功后才向已握手且支持预设的在线客户端同步。版本冲突时重新执行 `list` 再决定如何修改。不要同时手改磁盘文件，发现外部变更会拒绝覆盖并转为只读，请核对文件后重启。启动时文件损坏则不加载预设并停用编辑，修复后重启。限额和本地短语仍可用。

### 第 5 步验证记录（2026-12-26）

**集成版 `7aa4133`**。JDK 25 离线执行 `./gradlew --offline clean test build --max-workers=2`，148 项全部通过。早期集成版双客户端同时冷启动时，网络线程已收到握手回应，渲染线程仍在加载，超过 1 秒才处理。仅推迟到地形加载结束仍有一端误超时。分开后台握手与选择等待期限后，本机同时冷启动的两端首次握手及随后一次重连均成功。测试只在回环网络、离线账号和虚拟显示上进行。

- 在同一台 Minecraft 26.3 专用服，两个安装模组的客户端通过实际键鼠入口测试。服务器另载本地测试策略，用于拒绝许可和拒收聊天，限额配置为 2000 毫秒、每分钟 2 次。重启后加载版本 3。控制台改名、新增、移动、删除后到版本 7，两个客户端各收到 4 次更新。用旧版本执行删除被拒，普通玩家输入删除命令也未改动列表。两个旧确认页都失效，点击原发送位置没有许可请求。
- 两端合计 8 次明确选择，服务器处理 8 次许可申请。两条世界预设、一条背包预设各送达一次，服务器与两端记录的三条普通聊天顺序和内容一致。另有一次伴侣拒绝、一次冷却、两次分钟超限（含重连后再试）及一次获准后被普通聊天审核拒收。被审核拒收的正文只尝试一次。等待窗口恢复未触发补发。两份客户端短语配置前后内容一致。
- 同一发送端进程退出伴侣服后连接原版专用服，接收端仅装 Fabric API。服务器预设入口消失。取消一次没有发言，同一秒内两次选择分别送达“需要帮助！”和“小心！”。服务器和双方日志中均各出现一次，客户端调试日志没有新增伴侣包记录。
- 权限实测覆盖专用服控制台和普通玩家。未用授予 OP 的玩家账号测试命令，未覆盖在线签名、跨主机网络、其他聊天审核模组、旧协议客户端混连或完全原版接收客户端。

**早期伴侣原型 `0266109`**

`./gradlew --offline clean test build` 通过，共 109 项。新增的 13 项测试包含从背包轮盘点击到模拟聊天出口的检查，覆盖取消、无伴侣、样式编码后超长、握手、重复/迟到响应、权限、限额及重连。首次开发服加载检查停在 EULA 提示。随后使用同一份 `0266109` 构建产物完成以下本机联机实测。

在仅有回环网络的本机环境，用两个 Minecraft 26.3 客户端实际操作世界轮盘、背包轮盘和“全部短语”列表。发送端安装本模组，接收端仅装 Fabric API。按顺序对照服务器与两端日志，17 次成功选择各出现一条普通玩家聊天，没有重复回显。另有两次取消，均未发言。

| 专用服务器 | 选择次数 | 双方各收到 | 未送达的原因 |
| --- | ---: | ---: | --- |
| Fabric + 伴侣 | 14 | 11 | 冷却 1 次、分钟限额 2 次（含断线重连后再试） |
| Fabric + 伴侣 + 本地测试策略 | 7 | 4 | 伴侣拒绝、普通聊天审核拒收、许可超时各 1 次 |
| 原版服务器，无 Fabric | 2 | 2 | 无 |

重新连接后再次握手，分钟额度没有重置。额度恢复、解除限制和迟到的许可都未触发补发。普通聊天审核拒收时，服务器只看到一次正文尝试，伴侣无法判断原版聊天最终是否送达。

**实测范围**为同一台 Linux 主机、离线测试账号及虚拟显示上的键鼠事件，聊天标记为 `[Not Secure]`。尚未验证在线身份与安全聊天签名、跨主机网络、完全原版接收客户端或其他聊天审核模组。

## 配置

- 开发客户端：`run/config/silentvoicer.json`；正式安装：`.minecraft/config/silentvoicer.json`。
- 第一次启动若文件不存在，会从内置默认配置写出（世界 8 条，背包 8 条通用短语和 1 条配方短语）。
- 手工改 JSON 后，可在设置页点 **重新读取配置** 立即让游戏重新读取；也可以重启客户端。不做文件监听。读取成功才替换内存配置并重建设置界面，失败时保留当前内存配置和滑块草稿，显示原因并暂停写盘。有滑块草稿时会先询问，取消重读保留草稿，确认且重读成功才丢弃草稿。使用游戏内“短语管理…”保存则立即生效，不需要重启。

```json
{
  "schemaVersion": 1,
  "cancelOnDamage": true,
  "showCategoryTooltips": true,
  "worldBackdropOpacity": 30,
  "inventoryBackdropOpacity": 30,
  "worldSurfaceOpacity": 65,
  "inventorySurfaceOpacity": 65,
  "wheels": {
    "world": [
      { "displayName": "我在这里", "icon": "minecraft:compass", "template": "我在 {player.x}, {player.y}, {player.z}，看到 {target.name}。", "category": "target" }
    ],
    "inventory": [
      { "displayName": "我有这个", "icon": "minecraft:chest", "template": "我有这个。", "category": "always" }
    ]
  }
}
```

- `wheels.world` / `wheels.inventory` 的顺序就是轮盘顺序；两个列表各自决定是否出现“全部短语”。7 条以内全部直接显示；8 条起只在轮盘直接显示前 6 条，右下变成“全部短语（N）”（N 是当前条件下可见的短语数）。
- `displayName`：轮盘上显示的名字，不解析变量。`icon`：原版物品 ID（例如 `minecraft:compass`），无效图标会退回纸图标。`template`：发送的文字，支持上面的第 2 步变量。
- `category`：显示条件。world 用 `always` / `target` / `block` / `entity`；inventory 用 `always` / `item` / `recipe`（含义见上）。省略时按模板自动推断；变量与分类不匹配或写了未知 category 会在加载校验时报错。
- `showCategoryTooltips`：布尔值，默认 `true`。为 false 时，关闭全部短语页里分类标签悬停时显示的说明浮窗；中心目标名称的悬停详情不受影响。旧配置缺少该字段时默认开启。
- 未知 `{...}` 原样保留；已知变量没有值时为空字符串；变量值不递归展开。替换后才检查 256 字符；替换后为空也会提示并且不发送。
- `worldBackdropOpacity` / `inventoryBackdropOpacity`：0–100 的整数，默认都是 30。分别控制**游戏内** / **背包界面**轮盘背后整屏暗幕的不透明度；0 完全透明，100 全黑。
- `worldSurfaceOpacity` / `inventorySurfaceOpacity`：0–100 的整数，默认都是 65。分别控制**游戏内** / **背包界面**轮盘扇区与中心圆的底色不透明度；0 时只剩分割线、圆环、文字和图标。
- 对于已加载的版本 1 配置，根对象、`wheels`、单条短语和自定义链接中的额外 JSON 字段会随保存保留。短语移动、复制及链接改名时，额外字段跟随对应条目。删除条目后重用相同的 ID 不会恢复旧字段。保留的是数据值，文件的排版和键顺序可能变化。
- 如果不带引号的 JSON 数字达到 1024 个字符，当前 Gson 可能将它误读为字符串。模组会拒绝加载并暂停写盘。请核对该字段，只有它本来就是文本时才给它加引号。带引号的长字符串不受此限制。
- 旧版配置里的两个全局字段 `wheelBackgroundOpacity` / `wheelSurfaceOpacity` 仍可用于迁移：第一次加载时，如果对应的新字段缺失，旧值会应用到游戏内和背包两套设置。再保存一次（例如关闭 K 设置页）就会写回四个新字段，旧字段不再写出。
- `schemaVersion` 目前必须是 1。**启动加载失败**时临时使用内置默认短语。**运行中重读失败**时保留当前配置。两种情况下日志都会记录错误。**原 `silentvoicer.json` 保持不变，所有保存（设置开关、滑块、短语管理/编辑）都只改内存，不写盘**。进入世界后聊天栏会显示红色警告，设置页顶部和短语管理/编辑页底栏也常驻显示“仅本会话生效，不会保存”。修复文件后点 **重新读取配置** 成功（或重启）即可恢复正常保存。本轮不提供自动备份/恢复按钮。
- **保存失败与原子写入**：正常保存会先写同目录的 `silentvoicer.json.tmp`，fsync 后原子替换 `silentvoicer.json`；若系统不支持 `ATOMIC_MOVE`，日志警告后降级为普通替换。写临时文件或替换失败时会删除 `.tmp`、保留旧文件，并把 `IOException` 交给界面显示红色“保存失败：…”。短语列表和两个即时保存的开关在失败时回滚；滑块保存失败会留在设置页提示，可重试。加载失败状态仍不写盘。
- 如果当前条件下一条可用短语也没有，仍然能打开轮盘并看到中心与“取消”扇区，其余扇区为空，底部会显示“当前条件下没有可用短语”。

## 构建和运行

Windows PowerShell（工程根目录，新终端会继承已配置的 JDK 25）：

```powershell
.\gradlew.bat build
.\gradlew.bat runClient
```

Linux / macOS（需要 JDK 25）：

```bash
./gradlew build
./gradlew runClient
```

构建产物在 `build/libs/`。首次运行可能要下载 Gradle、Minecraft 和依赖。`runClient` 是开发客户端；开发测试账号进 Realms 时日志出现 401 属于正常现象。

## 第 1 步怎么验证

1. 运行 `runClient`，进入一个单人世界。
2. 准星对着方块或实体，**按住左 Alt 再按一下右键**：应出现轮盘；方块不应被放置、实体不应被交互。松开 Alt 轮盘应还在。
3. 左键点一条短语（例如“我在这里”）：聊天里应直接出现 `我在这里。`，没有聊天输入框，也不用按 Enter。
4. 再打开轮盘，点正下靠左的“取消”扇区：不应发消息，并回到游戏。再开一次，按 Esc：应同样取消。
5. 进入自己的背包（生存背包和创造模式的分类背包都试一下），鼠标悬停一个非空物品格，按住左 Alt 左键点击：应出现背包轮盘，**背包格子仍能在半透明层下看到**，物品不应被拿起。按 Esc 或点“取消”扇区只收走轮盘，背包仍打开；点短语发送时也只收走轮盘，聊天出现短语，背包仍保持打开。两种背包里按 K 应无反应（设置菜单只能在游戏里呼出）。
6. 在没有打开界面的游戏里按 K：应出现设置页，顶部四个滑块依次是“游戏内 · 界面背景不透明度”（默认 30）、“游戏内 · 轮盘背景不透明度”（默认 65）、“背包界面 · 界面背景不透明度”（默认 30）、“背包界面 · 轮盘背景不透明度”（默认 65），下面依次是“Cancel wheel on damage”和“分类标签提示”开关。试着拖动滑块，或聚焦后按 Space 进入调值再用左右键调整；关闭后检查 [run/config/silentvoicer.json](run/config/silentvoicer.json) 的 `worldBackdropOpacity` / `worldSurfaceOpacity` / `inventoryBackdropOpacity` / `inventorySurfaceOpacity` 是否只改了你调的那一项。切换开关并检查 `cancelOnDamage`；切换“分类标签提示”并确认 `showCategoryTooltips` 写入。在背包里按 K 不应打开设置页。
7. 把 `wheels.world` 改成 7 条当前可见的短语（通常设为 `always` 分类）并重启：应看到 7 条短语全部显示（除左下“取消”外没有空扇区，也没有“全部短语”）。改成 8 条或更多时：正下靠右扇区变为“全部短语（N）”（N 是当前条件下可见的短语数），其余 6 个短语扇区显示前 6 条；点开列表页标题为“全部短语（N）”，能看到全部 N 条，按 Esc/返回逐层关闭。
8. 可选：把某条 `template` 改成一段超过 256 字符的文字，触发后应提示超长且不发送；把 `cancelOnDamage` 设为 true 后，在轮盘开着时受到伤害应自动取消，窗口失焦则不应取消。

### 变量（第 2 步）怎么验证

1. 用 `category: target` 的样例短语（`目标名称` / `目标坐标`，或在 `wheels.world` 新建一条 `category: target` 的 `{target.*}` 模板），重启后用准星对着草方块再按 Alt+右键并选它：聊天应出现对应的坐标、`草方块`、`minecraft:grass_block`、`方块`。
2. 对着普通实体和改过自定义名的实体各测一次：`{target.name}` 优先自定义名（没有则类型名），`{target.id}` 是实体 ID，`{target.kind}` 是“实体”，坐标是实体所在方块。
3. 抬头看天空（无准星目标）按 Alt+右键：轮盘也能打开，中心是“当前选中 / 无准星目标”，`全部短语（N）` 只计可见的 `always` 短语；`target` / `block` / `entity` 短语不显示，所以不会出现空参数。
4. 分类筛选：对准方块时应看到 `方块专用`，看不到 `实体专用`；对准实体时相反；两类目标都应看到 `目标名称/目标坐标` 和 `always` 短语。打开“全部短语”页，每行右侧应有 `[通用]` / `[任意目标]` / `[方块]` / `[实体]` 标签。
5. 全部短语页把鼠标移到分类标签上：应出现解释浮窗，最后一行是“该提示可在设置中关闭。”；中心目标名称的悬停详情窗不应多出这行。到设置里关闭“分类标签提示”后，分类标签悬停不再弹窗，目标名称 tooltip 仍正常。
6. 临时把所有 `wheels.world` 短语设为 `block` / `entity` / `target` 分类并抬头看天：轮盘仍能打开，底部应显示“当前条件下没有可用短语”。
7. 未知占位符（如 `{foo}`）保持原样；`displayName` 里的花括号不替换；替换后超过 256 字符会提示超长且不发送。

第 2 步变量实测截图：[实体目标轮盘](docs/screenshots/step2-entity-variable-wheel.png)（准星对自定义名盔甲架）、[替换后为空错误](docs/screenshots/step2-empty-variable-error.png)。本轮分类实测：[无目标轮盘](docs/screenshots/step2-no-target-wheel.png)、[全部短语的分类标签](docs/screenshots/step2-phrase-categories.png)、[黄色下划线名称 + 悬停详情](docs/screenshots/step2-wheel-name-tooltip.png)。

### 游戏内短语管理怎么验证

1. 在游戏里按 K → 设置页 → **短语管理…**：应看到“世界轮盘 / 背包轮盘”标签、短语总数、列表和“新增 / 编辑 / 复制 / 删除 / 上移 / 下移 / 返回”。
2. 点一条短语（行首变 `>`）→ 编辑：改显示名称和模板并保存，关闭回游戏后打开轮盘应立即看到新文本；重启客户端后仍在。
3. 新增：填名称、模板、图标 ID，分类选 `方块` 或 `实体`，保存后应出现在当前上下文列表。空名称/模板/图标会就地报错。
4. 把 `{target.name}` 模板的分类循环到“通用”并保存：应显示红字提示，且配置不被写入。
5. 上移/下移：轮盘短语顺序应立即变化。删除：有确认屏；Esc/取消回到管理页，确认后才删除。
6. 在管理页用 Esc 应回设置页；设置页再 Esc 回到游戏。窗口缩放后列表与草稿不应丢。
7. 复制世界通用短语，在模板中插入 `{player.x}`，把图标换成钻石。用 Esc 返回继续编辑，保存后检查原短语与副本，再重启验证。
8. 对照物品与配方分类搜索 `item.count` 和 `recipe.missing`。只应出现当前分类可用的条目。将光标移入已有占位符再插入，模板应保持原样。
9. 用 320×240 的逻辑界面和四条未引用的自定义链接，选第一条后按 Page Down。第一条离开屏幕后，编辑、插入和删除应停用。重新选中一条，点删除，检查提示的 ID，按 Esc 应保留该条。
10. 修改链接正文，按 Esc 后继续编辑。确认正文仍在，保存链接后先检查磁盘，再保存外层短语。只有第二次保存才应写入链接修改。
11. 用独立测试实例，在配置根对象和短语中分别添加 `"metadata": {"items": [null, 1]}` 和 `"note": "示例"`。成功重读后切换开关、交换短语顺序、复制短语并保存，检查扩展字段是否保留在对应条目上。

### 运行中重新读取配置怎么验证

1. 在游戏运行时改 `run/config/silentvoicer.json`（例如改透明度或短语文本），不要关游戏。按 K → 设置页 → **重新读取配置**：设置控件和下一次打开的轮盘应立即使用新值，无需重启。
2. 用独立测试实例，在临时配置里让 `always` 短语引用 `{target.name}`。重读失败后切换两个开关、调整滑块并保存短语，磁盘文件应保持原样。将分类改为 `target` 并成功重读，再切换开关，确认新短语仍在且开关已保存。
3. 把游戏内界面背景从 30 调到 74，关闭“受伤时取消轮盘”。磁盘应仍是 30。确认重读后应显示 30，开关保持关闭。再调到 74，取消重读后点“完成”，磁盘应为 74。

### 加载失败安全回退怎么验证

1. 退出游戏，把 `run/config/silentvoicer.json` 故意写坏（例如让 `category: always` 的短语含 `{target.name}`，或制造 JSON 语法错误），再启动进入世界。
2. 应看到聊天栏红色警告；设置页顶部三行常驻警告；短语管理/编辑页底栏显示“配置加载失败：修改仅在本会话生效，不会保存。”。游戏使用内置默认短语，能继续游玩。
3. 这一局仍可切换设置、编辑短语并在当前会话生效；但日志出现 `Skipped config save: the config failed to load; changes are session-only.`，不应出现 `Saved config`，坏文件的修改时间/内容不变。
4. 修复原文件后，在设置页点“重新读取配置”（或重启）：成功后警告消失，再修改/保存才重新写盘。

### 背包物品变量（第 3 步）怎么验证

当前测试配置在 `wheels.inventory` 中插入了 `分享物品`（`{item.general}`，新聊天链接）、`物品信息`、`物品名称`、`物品损耗`、`物品附魔` 五条 `always` 短语：

1. 普通物品 / 64 个堆叠：`{item.name}`、`{item.id}` 正确；`{item.count}` 只显示这一格的数量。
2. 重命名物品（例如改过名的剑）：`item.name` 与 `item.custom_name` 使用自定义名；无自定义名时 `item.custom_name` 为空。
3. 有损耗的工具：`item.damage` 为当前损耗，`item.max_damage` 为最大耐久；石头等无耐久物品两个都为空。
4. 附魔工具、附魔书：`item.enchantments` 是“名称 等级”的可读列表，多个附魔可读地分隔；没有附魔时为空。
5. 生存背包与创造分类背包各打开一次；空槽位仍不能打开。打开轮盘后再改变槽位，已打开的轮盘仍使用打开时快照。
6. 在 `wheels.world` 的短语里写 `{item.name}`：保存/加载校验应拒绝，并提示 item 变量只在 `wheels.inventory` 可用。
7. 第 2 步的 `{player.*}` 仍可用；未知变量、超长替换、`displayName` 不解析等规则照旧。
8. 点 `分享物品`（或任意含 `{item.general}` 的短语）→ 聊天里显示 `[物品名]`；把鼠标移到上面应出现与原版物品完全一致的工具提示。另开一个未装本模组的客户端应只看到 `[SV:1:...]` 原始标记。检查发送者和其他装本模组玩家的显示都要正常。
### 实测与修复记录（2026-12-22）

- 本机已实机看到：`runClient` 到标题并进入测试世界；按 K 打开设置页并把受伤取消开关 ON→OFF→ON 写入配置；轮盘 8 条布局、9 条的 7 条加“全部（9）”布局、“全部短语（9）”页和 Esc 关闭都能显示（以上为当时的旧阈值规则）。
- **你第一次实测发现：背包里按住左 Alt 左键点击物品，轮盘没打开，反而直接拿起了物品。**
- 根因（26.3 源码）：`Gui.setScreen` 会调用 `KeyMapping.releaseAll()`，而 `KeyboardHandler.keyPress` 只在 `screen() == null`（`handlesGameInput`）时用 `KeyMapping.set(...)` 记录按键。因此 Screen 打开后 `openWheelKey.isDown()` 永远是 false，背包 Mixin 提前返回，原版继续拿起了物品。
- 修复：新增 `SilentVoicerClient.isWheelHotkeyHeld()`，对键盘绑定改用 `InputConstants.isKeyDown(绑定键码)` 读取 SDL 键盘状态（Screen 打开时也有效）；背包 Mixin 改用它。默认左 Alt 和其它键盘重绑定都走这条路。
- 修复后自动化复测：打开背包并按住左 Alt，合成左键点击非空槽位后 `mouseClicked` 返回 true，进入 **Own inventory** 轮盘；按 Esc 返回背包，橡木原木仍在原槽位、没有跟着光标。测试日志同时看到 `sdlAlt=true` 和 `isDown=false`，正好印证根因。截图：[step1-inventory-wheel.png](docs/screenshots/step1-inventory-wheel.png)。
- **你第二次实测指出：背包轮盘打开时把背包界面替换掉了。** 原来用的是 `setScreen(new WheelScreen(...))`，这会移除当前 InventoryScreen 并让背包界面消失。
- 修复（本轮）：背包轮盘改为 **InventoryScreen 之上的 overlay**，不再切换 Screen。输入由 `AbstractRecipeBookScreen` / `AbstractContainerScreen` Mixin 转发给 overlay；轮盘在 Screen 整屏渲染（含 tooltip）的最后绘制，所以背包界面保留在下面；取消只清掉 overlay，背包保持打开；选中短语发送后也只清掉 overlay，背包继续保持打开（世界轮盘发送后仍回游戏）。
- 本轮自动化复测：打开背包并按住左 Alt → overlay 截图里可以看到背包格子仍在半透明层后面；按 Esc → 只收走轮盘、背包仍打开；再按 E 才关闭背包。用合成的“我有这个”扇区左键点击 → 聊天出现 `<Player667> 我有这个。`，日志显示 `overlayActive=false, screen=InventoryScreen...`，**发送后背包仍然开着**。 截图：[step1-after-send-stays-inventory.png](docs/screenshots/step1-after-send-stays-inventory.png)。
- **你第三次要求：发送短语后也继续留在背包。** 已把 `usePhrase` 的背包 overlay 分支改为只清 `WheelController` overlay、不执行 `setScreen(null)`；世界轮盘发送后仍回游戏。最新复测见上一条。
- **你第四次要求：轮盘样式改为四条穿过圆心的线切割成八等分。** 已将矩形标签换成饼形扇区并完成初版复测（8 条 / 9 条轮盘、overlay 扇区点击、发送后留背包）。
- **你第五次要求：分割线应为水平、垂直和两条对角线。** 已按此方向重排：第 1 条位于右上扇区，随后顺时针排列；扇区填充、角度命中索引和标签布局全部同步旋转。标签统一为“图标在文字上方”，并用四角几何检测二分求最大宽度（超长才省略）。（后来已改为八条独立分割线并留出与圆环的间隙。）
- 旧阈值规则下的标准方向自动化复测：8 条世界轮盘、9 条“全部（9）”轮盘截图通过；在背包 overlay 用合成点击 -67.5° 的第 1 条扇区，日志 `rotated sector click result=true overlayActive=false screen=InventoryScreen...`，聊天出现 `<Player334> 我有这个。`，背包保持打开；`gradlew build` 通过。
- **随后你提出：轮盘太大、背景可以更透明、在设置里加 0–100 不透明度滑块、选项也半透明、删除最外圈圆边。** 已把轮盘半径从 0.42 调到 0.34（约小 19%）、中心 hub 42→38，删掉外圈描边，并把扇区/选项底色改为半透明。新增 `wheelBackgroundOpacity`（默认 30）和设置页上的 0–100 滑块。
- 本轮自动化复测：设置页显示默认 30%；用键盘把滑块调到 0%（中间看到 29%），Esc 关闭后配置写入 `wheelBackgroundOpacity: 0`；0% 轮盘确认全屏暗幕消失（背景角落平均亮度 13.69，对比 30% 时 10.49）。随后把运行配置恢复为默认 30%。
- **你反馈“在创造模式下背包中用快捷键不生效”。** 根因：创造背包 `CreativeModeInventoryScreen` 不是普通 `InventoryScreen`，且重写了鼠标/键盘/滚轮/拖动输入；之前只放行普通背包。已让 `WheelController.isSupportedInventoryScreen` 接受两种背包，并新增 `CreativeModeInventoryScreenMixin` 把 `mouseClicked` / `mouseReleased` / `mouseDragged` / `mouseScrolled` / `keyPressed` / `keyReleased` / `charTyped` 先转给 overlay。轮盘热键现在在生存和创造背包都生效。之后误加的“背包内 K 开设置”已按你的澄清撤销。
- 创造模式轮盘实测（窗口最大化到 1666×1002）：`/gamemode creative` 后 E 打开带分类的创造背包，按住左 Alt + 合成左键点击 `getHoveredSlot` 命中的格 → overlay 打开；扇区点击 → 聊天出现 `<Player957> 我有这个。`、`overlayStillOpen=false`、屏幕仍是 `CreativeModeInventoryScreen`、背包保持打开。
- **你随后澄清：设置菜单只能在游戏里用 K 呼出，背包（生存 / 创造）中不能打开。** 已撤销 `tryOpenSettingsFromInventory` 和两个背包 Mixin 的 K 分支。最大化窗口实测：创造背包按 K、生存背包按 K 都停留在背包；没有打开界面的游戏里按 K 正常打开设置页。
- **你最新的布局要求（替代上一版“上下文移到顶端、中心改为取消按钮”的方案）：** 中心显示 **当前选中** + 目标；正下靠左第一扇区固定为 **取消**；正下靠右第一扇区在 ≥8 条时变成 **全部短语**。数量规则改为 **≤7 条全部直接显示**（7 条时 7 个非取消扇区全填满），**≥8 条只直接显示前 6 条** + 全部短语 + 取消。短语仍从右上开始顺时针，跳过被固定占用的扇区。新增 `wheelSurfaceOpacity`（默认 65，0–100）及第二个滑块，并修复中心圆边框实心盘导致透明度 0 时露灰底的问题（改画圆环）。
- 本轮实测（最大化 1666×1002）：8 条布局中心“当前选中 / 世界目标”、左下取消、右下全部短语；点左下取消 → `screenIsNull=true`（无聊天），自动重开后点右下全部短语 → 标题“全部短语（8）”、8 行列表；点第一行 → `<Player259> 我在这里。` 并回游戏；7 条时 7 条全部显示且无“全部短语”；`wheelSurfaceOpacity` 滑块 65→64 写入配置，设 0 重开后扇区与中心内圆都透明（圆环/线/文字仍保留）；创造、生存背包按 K 不打开设置。调试代码已删除，`gradlew build` 通过。
- **你随后要求：把四条贯穿圆心的直线改为八条独立分割线，内端与中间圆环留小间隙，圆环和分割线保持同色。** `drawSectorLines` 现在按 0° / 45° / … / 315° 画 8 条径向线段，内端从 `centerRadius() + 2 + DIVIDER_GAP`（间隙 4）开始；圆环与分割线统一用 `WHEEL_LINE`，默认 65% 和 0% 都实机截图确认。
- **你随后说：分割线外端也缩短，中心圆缩小 1px 并去掉上下左右的 1px 毛刺。** 已让 8 条线段外端停在 `radius - 4`；`centerRadius()` 整体减 1（范围 29–37）；`drawDisc`/`drawRing` 的半宽改用像素中心 `dy + 0.5` 计算，消除了四向单像素尖点。0% 放大实测：外端与轮盘边缘有间隙，圆环平头无尖刺；默认 65% 同样正常，`gradlew build` 通过。
- **你随后反馈：悬停高亮是整块扇形而命中范围是环形扇形；≥8 时“全部短语”没有显示总数。** 已让 `drawSectorFills` 每行扣掉与 `drawDisc` 相同的中心圆区间（悬停色和底色都只画环形扇区，中心透明时也一致），并把右下标签改为带总数的 `全部短语（N）`（英文 `All phrases (N)`，与列表页标题同源）。0% 实测：右上扇区悬停蓝色只覆盖圆环外，中心保持透明；右下显示“全部短语（8）”。`gradlew build` 通过。
- **你随后要求：游戏中和背包界面的不透明度分开调节。** 两个透明度维度都已按上下文拆开：配置增加 `worldBackdropOpacity`、`inventoryBackdropOpacity`、`worldSurfaceOpacity`、`inventorySurfaceOpacity`，`WheelScreen` 按 `WheelContext` 取对应值；`SettingsScreen` 改成四个滑块（游戏内 / 背包界面共两套，默认各为 30 / 65）。旧的两个全局字段会自动迁移，新字段缺失时把旧值应用到两套上下文。实测：载入旧 `30/65` 配置后四个滑块显示 `30/65/30/65`；用 Space 调第四项 65→64 保存后只写入 `inventorySurfaceOpacity: 64`；设成游戏内 `0/10`、背包 `60/80` 后，世界轮盘几乎透明，背包 overlay 明显更暗（截图见上）。恢复默认 `30/30/65/65`，`gradlew build` 通过。
- **第 2 步实现（2026-12-22）**：`Phrase.template` 现在先经 `TemplateRenderer` 渲染再检查/发送。新增 `TemplateVariables` 快照：`WheelController.openFromWorld` / `openFromInventory` 在打开轮盘时捕获 `{player.x/y/z}`、`{target.name/id/x/y/z/kind}`；`displayName` 不解析。未知占位符原样保留，已知变量无值（背包没有准星目标）时为空字符串；变量值清理换行/控制字符/`§`，且不递归展开。替换后为空显示新提示 `screen.silentvoicer.empty_after_variables` 且不发送，超长则仍由既有 256 保护拒绝发送。
- 第 2 步验证：新增 6 个 `TemplateRendererTest` JUnit 用例全通过（替换、已知空值、未知/残缺占位符、不递归、清理控制字符、美元符号和反斜杠的安全替换）；`gradlew test build` 通过。最大窗口实机：准星对草方块得到 `玩家(-6,65,-8) 目标[方块] 草方块 id=minecraft:grass_block 坐标(-6,64,-7)`；在高空玻璃平台上对自定义名盔甲架得到 `玩家(-6,106,-9) 目标[实体] "Step2 Target" id=minecraft:armor_stand 坐标(-6,107,-6)`；创造背包 overlay 中只含 `{target.name}` 的模板显示“这条短语替换变量后为空，未发送。”且没有聊天记录。
- 第 2 步实机中还发现并修复了既有 bug：`WheelController.openFromWorld` 原来只检查 `instanceof BlockHitResult`，会接受 `HitResult.Type.MISS` 的 BlockHitResult（没指到东西也开轮盘，目标名读到 `minecraft:air`）。现在先拒绝 `MISS`，再接受真正的 BLOCK / ENTITY 结果。调试钩子已删除，用户测试前配置（0/100/0/100）原样恢复。
- **你随后要求：轮盘中心只显示指向物名称，悬停名称时再用悬浮窗显示具体信息。** 中心改为只画 `target.name` 一行（略高于轮心，避免打开时鼠标默认居中而自动弹出 tooltip）；鼠标在名称文字矩形内时显示原生悬浮窗：名称、类型、完整 ID、坐标。背包中心无目标显示“无准星目标”。实机草方块：中心“草方块”，悬停显示 `类型：方块`、`ID：minecraft:grass_block`、`坐标：-41, 68, 11`；截图见 [仅名称](docs/screenshots/step2-wheel-name-only.png) 和 [悬停详情](docs/screenshots/step2-wheel-name-tooltip.png)。（这一轮后又恢复了“当前选中”并把目标名改为黄色下划线，见下方最新记录。）

- **你随后要求：中心保留“当前选中”四个字，目标名改黄色带下划线；无准星目标按 Alt+右键也能开轮盘，并给短语分类。** 中心恢复 `current_context` 标题，`target.name` 用 `ChatFormatting.YELLOW + UNDERLINE`，仍只有悬停名称才显示 类型/完整 ID/坐标 的 tooltip；布局上移避免打开时鼠标在轮心自动触发。新增 `PhraseCategory`：`always`（通用）/`target`（任意目标）/`block`（仅方块）/`entity`（仅实体）；`WheelController.openFromWorld` 在无目标时也打开并对 `wheels.world` 做类别过滤，`openFromInventory` 按无目标筛选；`全部短语（N）` 是筛选后的数量，列表行右侧显示分类标签。旧配置缺 `category` 时含 `{target.` 推断为 `target`、否则 `always`；`always` 引用目标变量在配置校验报错。
- 分类与无目标实机验证（最大化，临时 debug 已删）：抬头看到 `hit=MISS` 仍打开世界轮盘，中心“当前选中 / 无准星目标”，`全部短语（10）`，仅 `always`（我的坐标、未知变量、我在这里、需要帮助、等一下、马上来）；看方块（枯叶堆 `minecraft:leaf_litter`）时 `全部短语（13）` = always 10 + target 2 + block 1，`实体专用` 未显示。中心显示“当前选中”+黄色下划线“枯叶堆”，悬停 tooltip 为 `枯叶堆 / 类型：方块 / ID：minecraft:leaf_litter / 坐标：-49, 69, 22`；全部短语页逐行显示 `[通用]`、`[方块]`、`[任意目标]`。JUnit 共 12 个用例通过（原 TemplateRenderer 6 + PhraseCategory 3 + 筛选 3）。本机测试配置新增 `方块专用`(block)、`实体专用`(entity) 并给所有短语补了显式分类，用户原设置保留。
- **你随后要求：语境文案改成“世界轮盘 / 背包轮盘”；筛选后没有可见短语时给提示；分类标签悬停显示说明（可在设置关闭，目标名称 tooltip 不能改）；并补配置校验单测。** 已改 `context.world/inventory` 文案；在轮盘底部显示“当前条件下没有可用短语”；给“全部短语”页每个分类标签的 hover 矩形加说明浮窗，末尾灰斜体为“该提示可在设置中关闭。”，新增 `showCategoryTooltips`（默认 true）和设置页“分类标签提示: 开/关”按钮；`drawCenterTargetInfo` 的目标 tooltip 未动。Gson 对未知枚举默认变 null 的坑也已堵住：给 `PhraseCategory` 注册反序列化器，非法 `category` 直接报错而不是按旧配置推断。新增 `ConfigManagerValidationTest`（4 个：always+target 拒绝、非法 category 拒绝、旧配置缺 category 推断且 showCategoryTooltips 默认 true、显式 false 生效），JUnit 共 16 个，`gradlew test build` 通过。此轮改动只做编译+单测，实机 UI 待用户测试。

- 请再用真实鼠标确认：标准方向扇区的悬停/点击；中心目标名称的显示和悬停后的详情悬浮窗；左下“取消”和右下“全部短语（N）”；四个透明度滑块分别生效；创造背包的 Alt+左键；以及背包内 K 无反应、无界面时 K 才打开设置。


- **你随后问能否加游戏内短语编辑器；确认先做最小可用版。** 新增 `PhraseManagerScreen`（世界轮盘/背包轮盘切换、滚动列表、选中、新增、编辑、删除确认、上移/下移、返回）和 `PhraseEditScreen`（显示名称/模板/图标 ID 三个 `EditBox`、分类循环按钮、就地错误提示）。设置页新增“短语管理…”入口；滑块未保存时会先保存再进入。保存经 `ConfigManager.replacePhrases` 先验证整个候选列表、整体替换内存列表并 `save()`，下一次打开轮盘立即生效。删改不提供撤销。本轮只编译+测试，实机 UI 待用户测试。JUnit 16 个通过，`gradlew test build` 通过。

- **你提出加“重新读取配置”。** `ConfigManager.reloadFromDisk()` 只在读取并验证成功后替换 `config`；失败抛回 `SettingsScreen`（已记日志），保留当前内存配置。设置页新增“重新读取配置”按钮：读取成功重建设置控件并显示“已重新读取配置。”，失败显示原因；若有未保存的滑块改动会先弹确认并提示会丢弃。`settings_hint` 改为提示重读或重启。新增 1 个 reload 成功/失败保护 JUnit，JUnit 共 17 个通过。实机待用户测试。

- **你实测坏配置启动后没有看到提示，要求先做提示并规定：检测到坏配置就用默认配置跑，不写原文件，不备份。** 现在 `ConfigManager` 记录 `loadFailed`：启动读取失败后使用内置默认配置；`save()` 在加载失败状态直接返回并记 `Skipped config save...`，不再写盘。新增红色聊天警告（进入世界时 `LocalPlayer.sendSystemMessage`）、设置页顶部三行常驻警告、短语管理/编辑页底栏警告。会话内仍可修改设置/短语并立即生效，但不持久化；`reloadFromDisk()` 成功后清除 `loadFailed`、恢复写盘。已加 1 个 JUnit（loadFailed 时内存可改但磁盘字节不变），JUnit 共 18 个通过；本轮只编译+测试，实机待用户确认。

- **你实机三次验证通过：** 坏配置启动会提示并跳过写盘；第二场修好文件后重读成功并恢复 `Saved config`；第三场再次坏配置启动显示短语管理/编辑页底栏警告且 `Skipped` 2 次未覆盖。最后指出聊天栏警告应明确是静默语者，已给聊天警告加 `[Silent Voicer / 静默语者]` 前缀（设置页/管理页文案也可带）。

- **你问“临时文件 + 原子替换”是否合理，确认后已实现。** ConfigManager.save() 现在写同目录 `.tmp` → FileChannel.force(true) → Files.move(REPLACE_EXISTING, ATOMIC_MOVE)；不支持原子移动则记录 warning 并降级普通替换。写失败删除临时文件、保留旧文件并重新抛出 IOException：SettingsScreen 显示“保存失败：…”，两个开关由 setter 回滚，滑块保存失败留在设置页可重试；replacePhrases 写盘失败会恢复旧短语列表并让编辑/管理页捕获。新增 ConfigManagerAtomicSaveTest 2 例（成功原子替换/无 .tmp 残留；目标目录冲突使替换失败后旧目标与内存均保留），JUnit 共 20 个通过，build 成功。实机待用户测试。

- **你报告：背包轮盘 overlay 打开时，底层物品仍会悬停高亮并显示物品 tooltip。** 根因是 `AbstractContainerScreen.extractContents` 每帧调用 `getHoveredSlot(mouseX,mouseY)` 更新 `hoveredSlot`，而轮盘整屏渲染排在底层之后。修复：`AbstractContainerScreenMixin` 注入 `getHoveredSlot` HEAD，overlay 活跃时返回 null；关闭后自动恢复。同时补上 `AbstractRecipeBookScreenMixin` 的 `charTyped` / `mouseDragged` 拦截（上一轮已解释的生存配方书输入漏口）。JUnit 20 个通过，实机待用户确认。
- **第 3 步（2026-12-23）：** `TemplateVariables.capture(player, hit, hoveredStack)` 新增 item 变量快照；`openFromInventory` 接收已命中的非空 `Slot`，复制 `ItemStack`。新增 `item.name/id/count/custom_name/damage/max_damage/enchantments`；伤害/耐久仅 maxDamage>0 时填值，附魔合并 `ENCHANTMENTS` + `STORED_ENCHANTMENTS` 并用 `Enchantment.getFullname` 格式化排序，分隔符本地化。配置校验禁止 world 列表引用 `{item.*}`，inventory 的 always 短语可用；测试配置新增 4 条物品短语。新增 `TemplateVariablesItemTest`（空物品变量全空）与 item 变量上下文校验 JUnit；JUnit 22 个通过，build 成功。实机已确认通过（2026-12-23）。

- **你报告：在背包轮盘中左键选择轮盘选项后，背包界面也会收到一次左键。** 原因：选择/取消的 `mouseClicked` 里 overlay 已被清空，同一物理点击的 `mouseReleased` 随后按原版路径执行了 `AbstractContainerScreen.mouseReleased` 的容器处理。修复：`WheelController.afterOverlayClick` 在点击关闭 overlay 后记下该 Screen；在 AbstractContainerScreen / AbstractRecipeBookScreen / CreativeModeInventoryScreen 的 `mouseReleased`（以及 mouseDragged）HEAD 消费它，仅吞一次、仅同屏。新增 WheelControllerReleaseTest 2 例；JUnit 24 个通过，build 成功；实机已确认通过（2026-12-23）。

- **你截图反馈：物品槽高亮修好后，搜索框仍有“搜索物品”悬浮提示、指针也会变成 I-bean 光标。** 说明按 widget 逐个拦不够。统一修复：`ScreenMixin` 在 overlay 活跃时 HEAD 取消原 `extractRenderStateWithTooltipAndSubtitles`，手动按原顺序调用 `extractBackground`（真鼠标）→ `extractRenderState(-10000,-10000)` → `extractDeferredElements(-10000,-10000)`，再 `requestCursor(CursorTypes.ARROW)`，最后用真实鼠标画轮盘。底层所有 widget 拿不到有效 hover 坐标，tooltip 和 cursor 请求全部不触发。JUnit 24 个通过，build 成功，实机已确认通过（2026-12-23）。
- **实机确认（2026-12-23）：** 第 3 步物品变量、点击 release 修复、统一 Screen hover/tooltip/cursor 隔离以及后续清理的回归测试正常。

- **你反馈：背包轮盘呼出时鼠标会被拉到窗口中心。** 原因：`WheelScreen.init()` 和 `startOverlay(...)` 都调用 `warpPointerToCenter()`（SDL_WarpMouseInWindow）。修复：overlay 的 `startOverlay` 不再 warp，`init()` 仅在非 overlay 世界轮盘时置中；背包 overlay 保持呼出前后真实鼠标位置。世界轮盘行为不变。24 个 JUnit 通过，build 成功；实机待用户确认。

- **你要求像 JEI 的“分享物品到聊天”一样：聊天里只显示 `[物品名]`，悬停才显示和原版完全一致的物品 tooltip。** 新增 `{item.general}` 与 `ItemShareLinks`：`ItemStackTemplate.CODEC`（带完整 DataComponents）→ JSON → raw deflate → URL-safe Base64 → `[SV:1:<...>]` 标记；`ALLOW_CHAT` 在接收端解码并保留原消息样式，替换成青色 `[物品名]` + `HoverEvent.ShowItem`。未装本模组客户端看到原标记；只有 item.general 在 inventory 合法。测试：新增 `linkLabel` 可堆叠/不可堆叠规则测试（含潜影箱、收纳袋、数量1），真实动态附魔注册表下的多附魔剑（5级锋利+3级耐久+3级抢夺、改名、损耗6）与附魔书 codec 往返通过；长度分别为 165/130（普通改名剑 121），均低于 256；新增 ItemShareLinksTest 4 例，JUnit 28 个通过，build 成功。悬停渲染实机待用户确认。

- **你要求 `{item.general}` 按可堆叠性显示数量。** 现在 `linkLabel`：`stack.isStackable()` 为真时显示 `[物品名]x数量`（即使 1 也显示 x1）；否则只显示 `[物品名]`。核对 26.3：潜影箱、收纳袋物品均 `stacksTo(1)`，`getMaxStackSize()` 只读 MAX_STACK_SIZE，无内容物动态放宽，因此两者不可堆叠 → 不加 xN；contents 组件照常保留在 ShowItem 快照里。新增规则单测，JUnit 29 个通过。


- **你要求 `x数量` 不在链接范围内。** 把链接拆成两个并列 Component：`[物品名]` 保留 AQUA + `HoverEvent.ShowItem`；`x数量` 用原消息样式且无 hover，悬停其后缀不再弹物品 tooltip。`linkLabel` 只返回 `[物品名]`，新增 `countSuffix`；单测改为分别断言。JUnit 29 个通过。

- **试运行通过（2026-12-23，Fabulously Optimized）：** 用不限 Fabric Loader / Fabric API 版本约束的测试 jar 在 Fabulously Optimized 中试运行通过：Minecraft 26.3、Fabric Loader 0.20.1、Fabric API 0.169.0+26.3。`silentvoicer 0.1.0` 正常加载，配置正常创建/保存，聊天物品标记可发送；日志没有 Silent Voicer 相关异常。本次只记试运行结果，不作为 Fabric API 最低版本结论。


- **你要求增加 `{target.general}` 目标聊天链接（轻量快照）：** 世界轮盘目标打开时捕获；方块只显示名称 + 灰色 ID；生物实体显示名称 + 血量/最大血量 + 灰色 ID；非生物实体无血量行。新增 `TargetShareLinks`（`[SVT:1:...]` 压缩快照 + `HoverEvent.ShowText`）。新增 `TargetShareLinksTest`；之后的图标尝试因显示问题已撤销。


- **你反馈 `target.general` 图标显示为空心占位矩形。** 原因：`TextureAtlasSprite.atlasLocation()` 是旧纹理路径（`minecraft:textures/atlas/blocks.png`），而 `AtlasSprite` object 组件需要 atlas 键（`minecraft:blocks`）。修复：按 atlas 映射 `TextureAtlas.LOCATION_BLOCKS/ITEMS/PARTICLES` → `AtlasIds.BLOCKS/ITEMS/PARTICLES`。新增映射单测。


- **图标实测后决定取消。** 方块图标使用 item model 的 particle sprite：草方块取到泥土粒子（不是侧面草纹理），橡树树叶是灰度贴图、未经过群系染色所以颜色不对；即使修好 atlas key（`AtlasIds` 映射）仍无法得到理想图标。按你的决定删除 `TargetShareIcons` 与 `IconProvider`，`target.general` 只保留纯文字 tooltip（名称 / 血量 / 灰色 ID）。


- **你要求先做模块化第 1、2 步（不改行为）。** 新增 `ChatLinkCodec` / `ChatLinkContext` / `ChatLinkRegistry` 统一 marker 解析，`ItemShareLinks` 与 `TargetShareLinks` 实现同一 codec 接口并删除各自重复的 `replaceMarkers`；`ALLOW_CHAT` 只有一个入口 `ChatLinkEvents`，一个消息里多种 marker 可一起还原。新增 `PlayerVariables` / `TargetVariables` / `ItemVariables` 三个来源类，`TemplateVariables.capture` 只做聚合与冻结。`[SV:1:]` / `[SVT:1:]` 格式、变量值、样式和 256 检查保持不变。新增混合坏物品标记+有效目标标记的 registry 测试；JUnit 35 个通过，build 成功。


- **自定义动作链接（已合并 main）。** 新增 `CustomAction` 与 `Phrase.customs`（兼容旧配置，缺省空 map）；新增 `[SVC:1:...]` `CustomShareLinks`（AQUA `[name]` + `ClickEvent.SuggestCommand(text)` + `HoverEvent.ShowText`，左键只填入聊天栏）；`PhraseRenderer` 把 custom 字段按快照渲染并注入 `{player.custom.<id>}`/`{target.custom.<id>}`。ConfigManager 校验 ID、必填/长度、引用存在、禁止递归、target/item 上下文；新增自定义链接列表/编辑屏幕，并在短语编辑页加入口及草稿 map。新增 CustomShareLinksTest、PhraseRendererTest 与 5 个校验用例，JUnit 47 个通过，build 成功；实机 UI/点击效果待用户确认。


- **实测反馈：填满 512 字符 hover 会让 tooltip 铺满屏幕。** 将有上限的 hover 从 512 降到 128 字符（编辑器输入、配置校验、解码共用 `CustomShareLinks.MAX_HOVER_LENGTH`）；本地测试配置里那 512 个 `1` 已清为正常提示。补 128 通过 / 129 被拒的边界测试，JUnit 48 通过。


- **第二轮实测反馈后的修复。** ① 光标位于 `{...}` 占位符内部时禁止插入并提示（`TemplatePlaceholders` 边界判断），不会再把原占位符切开；② 插入返回后焦点/光标回到模板输入框的插入点后；③ 花括号扫描校验能识别 `{player.custom.h{player.custom.help}ello}` 这类嵌套破坏和未闭合 custom 占位符；④ custom 编辑页保存时立即校验 `{item.*}` 在 world / `{target.*}` 在 always 的上下文错误；⑤ `PhraseEditScreen` 保存前用 `PhraseRenderer.staticPreviewLength` 做静态 256 检查（变量占位符未展开按字面计）。新增 TemplatePlaceholdersTest 2 例、嵌套模板与静态超长测试，JUnit 52 通过，build 成功。


- **用户实机最小回归通过（2026-12-23）。** 日志确认两轮 SVC 正确还原为 `[Say Hello] / [I Need Help]` 与 `[自我介绍] / [传送到草方块]`，悬停提示/点击填入和传送均正常、无 Silent Voicer 异常；前一则报告中的回归记录也确认正常。自定义动作链接完成，后续已合并 main。


- **目标落脚坐标 `{target.landing}`（2026-12-23）。** 把 `target.above` 更名为 `target.landing` 并按碰撞形状取值：有碰撞的方块（完整方块/半砖/楼梯等）`y+1`，无碰撞方块（枯草、草、樱花丛等）与实体用原坐标，不引入小数；无目标为空。`target.x/y/z` 原义不变，`target.position` 留作以后精确坐标用途。本地 `自定义动作` 的 tp.text 已改为 `/tp @s {target.landing}`；JUnit 54 通过。


- **`target.landing` 实机确认通过（2026-12-23）。** 用户测试：橡木台阶、橡木楼梯、白桦木活板门、白色地毯等有碰撞目标 y+1；枯叶堆目标 `-14,69,20` 的 SVC 文本为 `/tp @s -14 69 20`（同坐标，不抬高）；橡木船、盔甲架等实体按原坐标传送；日志无 Silent Voicer 异常。


- **`item.custom` 与按轮盘上下文限制插入类（2026-12-23）。** 新增 `{item.custom.<id>}`，`PhraseRenderer` 同时注入 player/target/item 三种 custom 值；配置校验接受三种前缀，并拒绝 inventory 的 `target.custom`（world 的 `item.custom` 由已有 item 变量校验拒绝）。编辑器按 `WheelContext`：world 显示「插入玩家 / 插入目标」，inventory 显示「插入玩家 / 插入物品」（recipe 留待以后）。确认背包物品快照来自 Alt+左键事件坐标的 `getHoveredSlot`，不是后续鼠标悬停。本地 `wheels.inventory` 新增「物品自定义」测试短语。新增 4 个测试，JUnit 58 通过，build 成功。


- **修复 `item.custom_name` 被误判为 custom 占位符。** `item.custom` 前缀判断之前用宽松 `startsWith/has`，把合法的 `{item.custom_name}` 当成了 malformed custom placeholder，导致启动时配置加载失败回退内置默认。现改为精确匹配 `item.custom.<id>` / 裸 `item.custom`（同样适用于 `hasCustomFamilyReference` / 嵌套检测），并加回归测试；真实 run/config 验证可加载。JUnit 59 通过，build 成功。


- **修复背包轮盘中心仍显示“无准星目标”与 tooltip 不出现（2026-12-23）。** `drawCenterTargetInfo` 按 `WheelContext` 分支：world 仍读 `target.name`，inventory 用 Alt+左键槽位的 `item.name`（黄色下划线）。tooltip 改为 `setTooltipForNextFrame(font, ItemStack, mouseX, mouseY)` 的原版 ItemStack tooltip，与 `item.general` 一致（`TemplateVariables` 保存一份打开时的 ItemStack 副本）。另修正 `ScreenMixin`：在 `overlay.renderOverlay(...)` 后补调 `graphics.extractDeferredElements(mouseX, mouseY, delta)`，否则 overlay 设置的 deferred tooltip 永远没有执行机会。


- **库存中心悬停改为原版物品 tooltip（2026-12-23）。** `TemplateVariables` 保留打开背包轮盘时的 ItemStack 快照；`WheelScreen` 的 inventory 分支用 `setTooltipForNextFrame(font, stack, mouseX, mouseY)`，与 `item.general` 一致。修复库存 overlay 中 tooltip 不出现：`ScreenMixin` 在 overlay 渲染后调用 `extractDeferredElements(mouseX, mouseY, delta)`（原版 `Screen.extractRenderStateWithTooltipAndSubtitles` 会在 extractRenderState 后做这步）。移除上一轮的自绘 ID/数量行。


- **用户实机确认：世界轮盘和背包轮盘的 tooltip 均正常显示（2026-12-23）。** 背包中心显示选中物品名，悬停为与 `item.general` 一致的原版 ItemStack tooltip；世界中心目标 tooltip 未回归。


- **用户实机确认 `item.custom` 端到端与上下文插入按钮（2026-12-23）。** 背包轮盘的「物品自定义」发送/悬停/点击填入正常；世界编辑器显示「插入玩家 / 插入目标」，背包编辑器显示「插入玩家 / 插入物品」。

### 第 6 步编辑器实测（2026-12-26）

使用 Minecraft 26.3、Fabric 客户端和本机原版隔离服，在 854×504 窗口下测试了中文界面（界面尺寸 1）和英文界面（界面尺寸 2）。

- 复制世界短语，插入 `{player.x}` 并选钻石图标。把光标放进已有变量时，插入被拦截。按 Esc 后可继续编辑。保存前测试配置文件未变，保存后原短语仍在。
- 从背包配方分类查找 `{recipe.missing}`，从物品分类插入并保存 `{item.count}`。重启并切换语言后，世界副本与背包短语都保留。
- 仅用键盘从 K 进入短语管理，创建并保存 `here {player.x}`。随后用鼠标从轮盘的“全部短语”选择一次，服务器只收到一条 `here 9`。再次重启后，使用键盘翻页、编辑同一条短语，插入 `{world.day}` 并保存。复制副本并搜索 `oak slab` 选图标后取消，配置文件未变。
- 已打开原版按键绑定页并返回。未修改测试账号的按键绑定，未测试所有 GUI 比例或第三方模组组合。

### 小窗口下的自定义链接与配置保存（2026-12-26）

在本机回环隔离服使用独立的 Minecraft 26.3 中文客户端，窗口 640×480，GUI 缩放 2，逻辑尺寸 320×240。从 K 设置页进入短语管理。旧版 `8d238e5` 和修复版 `1ff6315` 从同一份测试配置开始，首条短语有四条链接，其中一条被模板引用。随后用 `c052027` 重启客户端复查已保存的内容。

- 修复前，选中第一条后按 Page Down，再点删除，屏外的第一条被移除。编辑链接正文后按 Esc 直接返回，重新打开只看到旧值。重读后切换开关，四层扩展字段都丢失。
- 修复后，翻页使原选择离开屏幕，操作按钮停用，点击删除仍有四条。被引用的链接不能删。删除另一条时可核对 ID，按 Esc 取消后仍在，确认才从草稿移除。[查看删除确认](docs/screenshots/step6-link-delete.png)
- 修改链接后按 Esc 或点取消，继续编辑时四个输入框都保留当前值。保存链接和确认删除均未提前写盘。保存短语后，链接改名保留了原有扩展数据，其他条目保持不变。[查看放弃确认](docs/screenshots/step6-link-discard.png)
- 重读配置后切换开关，根、`wheels`、短语和动作中的扩展数据仍在，包括嵌套数组、显式 `null` 和大整数。调整短语顺序后额外字段仍跟随原条目，复制时原件和副本都保留这些数据。
- 客户端重启后再次重读、切换另一开关，扩展字段仍完整。新增第四条链接后列表滚动并选中 `newlink`，插入并保存得到 `{player.custom.newlink}`。选中首行后翻页，Tab 跳过已停用的操作，回车返回时四条链接都在。
- 修改正文后继续编辑，调整窗口尺寸再恢复，草稿仍在。明确放弃后重新打开，正文恢复原值。放弃未完成的新链接也未写盘。
- 给临时配置加入一项 1024 位裸数字，重读失败后切换开关，文件逐字节不变。换回有效配置并成功重读后，开关可以保存。JDK 25 下 `./gradlew --offline clean test build --max-workers=2` 的 167 项测试全部通过。

### 本机隔离服回归（2026-12-26，#16–#22）

在 Minecraft 26.3 原版服务端和 Fabric 客户端上使用独立测试配置。客户端以中英文分别启动，服务端仅监听本机回环地址。

- 在 K 设置页逐一测试四个滑块与两个开关的 8 种组合。重读失败后的开关、滑块和短语保存均保留了原文件，修正分类并成功重读后恢复写盘。模拟写盘失败时开关回滚，滑块草稿可以重试。
- 左 Alt + 左键点空槽，选择橡木台阶，目标填 4。背包有 1 块和 3 块橡木木板时，分别选中“材料缺口”，服务端各收到一条报告，分别为“还差 橡木木板x2”和“材料齐全”。
- 彩色样例预览显示 298/256，选择时被拦截。去色的 82 字原文、恰好 256 字的文本、带颜色的自定义链接各发送一次。只有颜色码和空格、未命名苹果的空名称都没有发出聊天。
- 核对中英文世界和背包通用分类说明，测试“插入玩家”及样例预览。此轮未测试伴侣协议、远程服务器或第二名玩家的接收效果。

## 路线图

完整设计、通用规则、逐步验收标准和待确认决策见 [ROADMAP.md](ROADMAP.md)。

- [x] 第 1 步：轮盘、配置短语、按键、设置页、256 保护
- [x] 第 2 步：准星实体/方块与坐标变量（2026-12-22 完成）
- [x] 第 3 步：背包悬停物品、数量与数据组件变量（2026-12-23 完成）
- [x] 第 4 步：自建配方查询、直接原料缺口、tag 文案与 recipe 变量（2026-12-25 完成并验证）
- [ ] 第 5 步：可选伴侣已实现握手、原版聊天许可、可配置限额、共享预设和管理员命令，D5 待确认
- [ ] 第 6 步：图形化编辑与设置已扩展，仍待完整键盘与窗口尺寸回归
- [ ] 第 7 步：人机交互与文案优化（默认短语、UI 文案/翻译；待功能大致完工后讨论）
- [ ] 第 8 步：可选模组联动（JEI/Jade 等；低优先级，可不做）

## 来源

工程骨架来自 [Fabric 官方示例模板](https://github.com/FabricMC/fabric-example-mod)（提交 `3801e90f105ab4b2edecf432240e5fc2c2d5a5fd`），已改为面向 Minecraft 26.3 的客户端与可选专用服务器伴侣工程。模板骨架使用 CC0-1.0，见 `LICENSE`。
