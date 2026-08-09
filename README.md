# Sim-U-Kraft-Extra 模组

基于 NeoForge 1.21.1 开发的 Sim-U-Kraft 拓展模组，提供建造材料供应、市民自动喂食、商店系统、复活系统、道路系统、城市管理和市民管理等功能。

## 项目结构

```
src/main/java/com/sim/u/kraft/
├── extra/                                # 核心模块
│   ├── SimUKraftExtra.java               # 模组主类（方块/物品/实体注册、命令注册、配置加载）
│   ├── SimUKraftExtraClient.java         # 客户端主类（快捷键注册、Tick事件、道路撤销快捷键）
│   ├── Config.java                       # 配置文件（功能开关）
│   ├── commands/
│   │   └── CityCommand.java              # 城市命令（退出/删除城市、市民管理）
│   ├── citizen/
│   │   └── CitizenManageScreen.java      # 市民管理界面（重命名、信息查看）
│   ├── network/
│   │   ├── ModNetwork.java               # 网络数据包注册中心（统一注册所有Payload）
│   │   ├── RenameCitizenPacket.java      # 市民重命名请求
│   │   ├── CitizenListPacket.java        # 市民列表数据
│   │   ├── RequestCitizenListPacket.java # 请求市民列表
│   │   ├── AutoFeedStatusPacket.java     # 自动喂食状态同步
│   │   └── RequestAutoFeedStatusPacket.java # 请求自动喂食状态
│   ├── resurrection/                     # 复活系统
│   │   ├── CitizenRevivalService.java    # 市民复活服务（复活条件、仪式流程）
│   │   ├── ResurrectionEventHandler.java # 死亡事件处理（生成死亡箱子）
│   │   ├── ResurrectionDollBlock.java    # 召唤祭坛方块（复活人偶）
│   │   ├── ResurrectionDollBlockEntity.java # 祭坛方块实体（绑定市民数据）
│   │   ├── ResurrectionWandItem.java     # 复活法杖（触发复活仪式）
│   │   ├── DeathChestBlock.java          # 死亡箱子方块
│   │   ├── DeathChestBlockEntity.java    # 死亡箱子实体（存放遗物）
│   │   ├── GrimReaperEntity.java         # 死神Boss实体
│   │   └── GrimReaperSummonService.java  # 死神召唤服务（祭坛结构检测、时间校验）
│   └── scheduler/
│       └── ScheduleManager.java          # 定时任务调度器（早中晚时间触发）
├── feeding/
│   └── SimuKraftCompat.java              # 主模组兼容层（城市资金、市民操作、道路建造、材料购买）
├── shop/                                 # 商店系统
│   ├── ShopService.java                  # 商店服务（购买/出售核心逻辑）
│   ├── ShopScreen.java                   # 商店主界面
│   ├── ShopItemSelectScreen.java         # 物品选择界面（从背包选择出售物品）
│   ├── ShopItem.java                     # 商品数据结构（价格、权限、数量限制）
│   ├── ShopConfig.java                   # 商店配置（JSON格式，外部目录存储）
│   ├── ItemCategoryType.java             # 物品分类枚举（15大分类）
│   ├── commands/
│   │   └── ShopCommand.java              # /shop 命令
│   └── network/
│       ├── ShopBuyPacket.java            # 购买请求
│       ├── ShopSellPacket.java           # 出售请求
│       ├── ShopResultPacket.java         # 操作结果回调
│       ├── GetCityBalancePacket.java     # 查询城市余额请求
│       └── CityBalancePacket.java        # 城市余额数据返回
├── builder_supply/                       # 建造材料自动供应
│   ├── BuilderMaterialSupplyService.java # 材料供应服务（扫描缺失→箱子提取→商店购买）
│   ├── BuilderSupplyTickHandler.java     # 定时扫描处理器（每N tick执行）
│   ├── BuildingNodeType.java             # 建筑节点类型枚举
│   └── commands/
│       └── BuilderSupplyCommand.java     # /buildersupply 命令
├── citizen_autofeed/                     # 市民自动喂食
│   ├── CitizenAutoFeedService.java       # 喂食服务（查找饥饿市民→购买食物→喂食）
│   ├── CitizenAutoFeedTickHandler.java   # 定时喂食处理器（早中晚三个时段）
│   └── CitizenAutoFeedConfig.java        # 喂食配置（阈值、食物类型）
└── road/                                 # 道路系统
    ├── RoadTemplate.java                 # 道路截面模板（record，支持layers/blocks/NBT三种格式）
    ├── RoadTemplateManager.java          # 模板管理器（外部目录加载、版本更新、预设导出）
    ├── RoadStretchService.java           # 道路拉伸服务（截面→线性拉伸→坡度/曲线适配）
    ├── RoadCurveHelper.java              # 曲线算法（贝塞尔曲线、圆弧弯道）
    ├── RoadBlueprintIO.java              # 蓝图导入导出（JSON元数据+NBT结构）
    ├── RoadCommand.java                  # /simukraft road 命令（list/create）
    ├── RoadToolState.java                # 道路工具运行时状态（服务端框选/客户端预览参数）
    ├── RoadPreviewRenderer.java          # 世界内道路预览渲染（RenderLevelStageEvent）
    ├── RoadBlueprintExportScreen.java    # 蓝图编辑器界面（模板编辑、导入导出、撤销按钮）
    ├── RoadTemplateSelectScreen.java     # 模板选择界面（卡片布局、分类筛选、3D预览）
    ├── RoadFavorites.java                # 模板收藏管理
    ├── RoadUndoStack.java                # 道路撤销系统（完整性校验→自动补方块→退款）
    ├── SlopeMode.java                    # 坡度模式枚举（FLAT/TERRAIN/FIXED_ANGLE）
    ├── CurveMode.java                    # 曲线模式枚举（STRAIGHT/BEZIER/ARC）
    └── network/
        ├── CreateRoadTaskPacket.java     # 道路生成任务（客户端→服务端）
        ├── RoadUndoPacket.java           # 撤销请求（客户端→服务端）
        └── RoadUndoStatePacket.java      # 撤销状态同步（服务端→客户端）
```

## 核心功能

### 1. 建造材料自动供应

当建筑师建造建筑时，自动检测建筑师箱子中缺失的材料，从城市商店购买并补充到箱子中。

- 定时扫描活跃建造任务（默认每5秒/100tick）
- 仅扫描建造区域6面相邻的容器方块（匹配主模组 `WorkMaterialCache` 行为）
- 智能匹配缺失材料与商店商品
- 自动扣费并广播购买信息
- 可配置箱子搜索半径和扫描间隔
- 通过 `enableBuilderSupply` 配置开关控制

### 2. 市民自动喂食

自动检测城市中饥饿值低于阈值的市民，从城市商店购买食物并喂食。

- 由 `ScheduleManager` 在早中晚三个时间点触发
- 按饥饿值排序，优先喂食最饥饿的市民
- 支持配置饥饿阈值和喂食间隔
- 自动从商店购买食物，使用城市资金扣费
- 通过 `enable` 配置开关控制

### 3. 商店系统

城市商店提供物品的买卖服务，支持分类浏览和收藏。

- **分类浏览**：全部、收藏、建筑、装饰、工具、武器、盔甲、食物、材料、红石、交通、自然、功能、刷怪蛋、杂项
- **买卖操作**：支持单个/批量购买和出售
- **权限控制**：商品支持 `CITIZEN_ONLY`/`PLAYER_ONLY`/`BOTH` 三种购买权限
- **收藏功能**：常用物品可添加收藏标记
- **商店管理**：创建/编辑/删除商店（需权限）
- **外部存储**：配置文件存储在外部目录，支持多存档共享
- **快捷键**：按 `K` 键快速打开商店界面

### 4. 复活系统

市民死亡后提供复活机制，包含死亡箱子、召唤祭坛（复活人偶）、复活法杖和死神Boss战。

- **死亡箱子**：市民死亡时在原位生成，存放该市民的背包遗物
- **召唤祭坛（复活人偶）**：放置后绑定对应市民，作为复活仪式的核心方块
- **复活法杖**：手持法杖右键点击召唤祭坛，触发复活仪式
- **死神Boss**：复活仪式有概率召唤死神实体，击败后才能成功完成复活

#### 死神召唤方法

召唤死神需要搭建特定祭坛结构并满足时间条件：

1. **时间条件**：必须在夜晚（游戏时间 12500~23500 tick，即日落后到日出前）
2. **祭坛结构**：
   - 中心放置 1 个 **绿宝石块（Emerald Block）**
   - 以绿宝石块为中心、半径 1~5 格的同一水平面内，放置至少 **4 个黑曜石（Obsidian）**
3. **触发方式**：在夜晚对中心的绿宝石块使用 **复活法杖** 右键点击
```
        A
       ABA
        A
```
召唤成功后会发生：
- 绿宝石块和周围的黑曜石被消耗（变为空气）
- 播放雷声音效，生成爆炸、烟雾、灵魂火焰粒子效果
- 约 0.5 秒后在原位置生成 **死神实体（Grim Reaper）**
- 死神会攻击附近玩家，击败后可继续进行复活仪式

### 5. 道路系统

基于截面模板的道路生成系统，支持直线、斜坡、曲线等多种道路形态，配备可视化编辑器和撤销功能。

#### 道路模板

- **三种方块数据格式**：
  - `layers` 密集网格格式：`layers[y][x]`，y从下到上，x从左到右
  - `blocks` 稀疏列表格式：每个方块带独立的 `(x, y, z)` 相对坐标和可选 `period` 周期参数
  - `structure` NBT结构文件：从 `.nbt` 文件读取方块数据
- **三种加载模式**：
  - 纯JSON（内联layers/blocks）
  - JSON + 同名NBT文件（如 `dirt_path.json` + `dirt_path.nbt`）
  - JSON + structure字段引用外部NBT（如 `"structure": "my_road.nbt"`）
- **外部目录加载**：模板存放在 `config/simukraftextra/road_templates/`
- **版本管理**：内置模板版本高于外部时自动更新
- **预设模板**：包含碎石路、泥路、木板路、双车道/四车道公路、高速公路、人行道、桥梁、交叉口等18种预设

#### 道路生成

- **截面拉伸**：将截面模板沿指定方向拉伸生成道路
- **坡度模式**（`SlopeMode`）：
  - `FLAT`：水平拉伸（默认）
  - `TERRAIN`：贴合地形，自动检测地表高度生成阶梯/斜坡
  - `FIXED_ANGLE`：固定角度上升/下降
- **曲线模式**（`CurveMode`）：
  - `STRAIGHT`：直线（默认）
  - `BEZIER`：贝塞尔曲线弯道
  - `ARC`：圆弧弯道
- **材料计算**：根据模板方块类型和长度自动计算所需材料

#### 建造费用

- **基础价格**：模板配置的 `amount` × 长度
- **材料费用**：自动从商店购买材料时的花费
- **材料需求开关**：`enableMaterial` 控制是否需要材料
- **自动购买开关**：`enableAutoBuy` 控制是否自动从商店购买（使用城市资金），关闭则需玩家背包自备材料

#### 撤销系统

- **快捷键**：Ctrl+Z 撤销（游戏内任意时刻可用）
- **完整性校验**：撤销前检查所有方块是否完好
- **自动补方块**：建筑有缺失时，自动从商店购买材料补充缺失方块后再撤销
- **费用返还**：撤销时返还基础费+材料费（扣除补充材料费后的净额）
- **材料返还**：玩家背包消耗的材料直接返还
- **栈深度**：默认保留10次撤销历史

#### 道路编辑器

- **蓝图编辑界面**（`RoadBlueprintExportScreen`）：模板列表、属性编辑、JSON编辑、导入导出、撤销按钮
- **模板选择界面**（`RoadTemplateSelectScreen`）：卡片布局、分类筛选、3D世界预览
- **世界预览渲染**（`RoadPreviewRenderer`）：在游戏世界中实时渲染道路预览方块

### 6. 城市管理命令

#### 退出城市
- 命令：`/simukraft city leave`
- 任何玩家均可使用，无需OP权限
- 市长不能直接退出，需先转让市长职位或删除城市
- 退出后自动同步HUD

#### OP删除城市
- 命令：`/simukraft city delete <城市名>`
- 仅限OP（权限等级2+）使用
- 强制删除任意城市，无需市长在线
- 删除后自动通知所有在线成员并同步HUD和区块

### 7. 市民管理

- 命令：`/simukraft citizen manage` 打开市民管理界面
- 左侧显示当前城市市民列表（名字、职业、年龄）
- 点击选择市民后，右侧输入新名字
- 名字长度限制1-32个字符，不能为空
- 重命名后立即生效并持久化保存

## 配置选项

| 配置项 | 默认值 | 说明 |
|--------|--------|------|
| `features.road.enableMaterial` | `true` | 道路建造是否需要材料费用 |
| `features.road.enableAutoBuy` | `true` | 道路材料是否自动从商店购买（使用城市资金） |
| `features.shop.enable` | `true` | 启用商店系统 |
| `features.shop.enableEdit` | `true` | 启用商店编辑模式 |
| `features.shop.enableBuilderSupply` | `true` | 启用建造材料自动供应 |
| `features.shop.scanInterval` | `100` | 建造材料扫描间隔（tick，20~1200） |
| `features.shop.chestRadius` | `4` | 建造点附近箱子搜索半径（格，1~10） |
| `features.citizenAutoFeed.enable` | `true` | 启用市民自动进食 |

## 按键绑定

| 按键 | 功能 |
|------|------|
| `K` | 打开商店界面 |
| `R` | 道路模板选择 |
| `Ctrl+Z` | 撤销道路建造 |
| 小键盘 `+`/`-` | 道路长度增加/减少 |
| 小键盘 `Enter` | 确认道路生成 |
| 小键盘 `0` | 取消道路预览 |
| 小键盘 `7` | 旋转道路方向 |
| `I`/`P` | 道路起点前移/后移 |
| `J`/`L` | 道路起点左移/右移 |
| `U`/`O` | 道路起点上移/下移 |

## 命令列表

| 命令 | 权限 | 功能 |
|------|------|------|
| `/shop` | 所有玩家 | 打开商店 |
| `/shop <名称>` | 所有玩家 | 打开指定商店 |
| `/buildersupply` | 所有玩家 | 立即执行材料供应 |
| `/buildersupply now` | 所有玩家 | 立即执行材料供应 |
| `/buildersupply status` | 所有玩家 | 查看建造任务状态 |
| `/simukraft road list` | 所有玩家 | 列出所有道路模板 |
| `/simukraft road create <模板> <方向> <长度>` | 所有玩家 | 生成道路（方向：north/south/east/west，长度：1~256） |
| `/simukraft city leave` | 所有玩家 | 退出当前城市 |
| `/simukraft city delete <城市名>` | OP 2+ | 删除指定城市 |
| `/simukraft citizen manage` | 所有玩家 | 打开市民管理界面 |

## 技术特性

### 兼容层设计
- 通过 `SimuKraftCompat.java` 直接调用主模组 API
- 封装城市操作（查找城市、资金存取、成员管理）、市民操作（查找、传送、重命名、饥饿值）、建筑操作（道路建造、材料购买）等接口
- API调用失败时优雅降级，记录警告日志

### 网络通信
- 基于 NeoForge 的 `CustomPacketPayload` 系统
- 使用 `StreamCodec` 进行序列化
- 所有数据包在 `ModNetwork.java` 中统一注册
- 包含商店、市民、自动喂食、道路（生成/撤销/状态）共13种网络包

### 道路撤销完整性保护
- 撤销前校验所有方块状态是否与建造时一致
- 方块缺失时自动从商店购买材料补充（扣城市资金）
- 补充失败则拒绝撤销，保护建筑完整性
- 退款金额 = 基础费 + 原材料费 - 补充材料费

### 性能优化
- 反射对象缓存与MethodHandle优化
- 基于游戏刻的TTL缓存策略
- 世界重置检测与缓存自动清理
- 预初始化反射解析，避免游戏内MSPT尖峰
- 建造材料供应仅扫描6面相邻容器，减少不必要的方块遍历

## 依赖要求

- **Minecraft**: 1.21.1
- **NeoForge**: 26.1.1
- **Sim-U-Kraft 主模组**: 提供市民、城市、经济等基础数据

## 编译构建

```bash
# Windows
.\gradlew build

# 清理构建
.\gradlew clean
```
