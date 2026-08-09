# Sim-U-Kraft-Extra 模组

基于 NeoForge 1.21.1 开发的独立模组，提供经济系统、商店系统、道路系统等功能，不依赖 Sim-U-Kraft 主模组。

## 项目结构

```
src/main/java/com/sim/u/kraft/
├── extra/                                # 核心模块
│   ├── SimUKraftExtra.java               # 模组主类（CreativeTab注册、命令注册、配置加载）
│   ├── SimUKraftExtraClient.java         # 客户端主类（快捷键注册、Tick事件、道路撤销快捷键）
│   ├── Config.java                       # 配置文件（4项功能开关）
│   └── network/
│       └── ModNetwork.java               # 网络数据包注册中心（8种Payload统一注册）
├── economy/                              # 经济系统
│   └── EconomyService.java               # 独立经济服务（玩家余额管理、SavedData持久化、存取款）
├── shop/                                 # 商店系统（12个文件）
│   ├── ShopService.java                  # 商店服务（购买/出售/自动购买核心逻辑，BuyResult/SellResult）
│   ├── ShopScreen.java                   # 商店主界面（分类浏览、搜索、收藏、买卖操作）
│   ├── ShopItemSelectScreen.java         # 物品选择界面（从玩家背包选择出售物品）
│   ├── ShopItem.java                     # 商品数据结构（价格、权限、数量限制、分类）
│   ├── ShopConfig.java                   # 商店配置（JSON格式，外部目录 config/simukraftextra/shops/）
│   ├── ItemCategoryType.java             # 物品分类枚举（15大分类）
│   ├── vc.md                             # 商店系统开发文档
│   ├── commands/
│   │   └── ShopCommand.java              # /shop 命令注册
│   └── network/
│       ├── ShopBuyPacket.java            # 购买请求（客户端→服务端）
│       ├── ShopSellPacket.java           # 出售请求（客户端→服务端）
│       ├── ShopResultPacket.java         # 操作结果回调（服务端→客户端）
│       ├── GetCityBalancePacket.java     # 查询余额请求（客户端→服务端）
│       └── CityBalancePacket.java        # 余额数据返回（服务端→客户端）
└── road/                                 # 道路系统（18个文件）
    ├── RoadTemplate.java                 # 道路截面模板（record，支持layers/blocks/NBT三种格式）
    ├── RoadTemplateManager.java          # 模板管理器（外部目录加载、版本更新、预设导出）
    ├── RoadStretchService.java           # 道路拉伸服务（截面→线性拉伸→坡度/曲线适配→方块生成）
    ├── RoadCurveHelper.java              # 曲线算法（贝塞尔曲线、圆弧弯道计算）
    ├── RoadBlueprintIO.java              # 蓝图导入导出（JSON元数据+NBT结构文件）
    ├── RoadBuildService.java             # 道路建造服务（方块生成、费用扣除、材料购买、撤销栈推送）
    ├── RoadCommand.java                  # /simukraft road 命令（list/create）
    ├── RoadToolState.java                # 道路工具运行时状态（服务端框选/客户端预览参数）
    ├── RoadPreviewRenderer.java          # 世界内道路预览渲染（RenderLevelStageEvent）
    ├── RoadBlueprintExportScreen.java    # 蓝图编辑器界面（模板列表、属性编辑、JSON编辑、导入导出）
    ├── RoadTemplateSelectScreen.java     # 模板选择界面（卡片布局、分类筛选、3D世界预览）
    ├── RoadFavorites.java                # 模板收藏管理（客户端本地存储）
    ├── RoadUndoStack.java                # 道路撤销系统（完整性校验→自动补方块→退款→材料返还）
    ├── SlopeMode.java                    # 坡度模式枚举（FLAT/TERRAIN/FIXED_ANGLE）
    ├── CurveMode.java                    # 曲线模式枚举（STRAIGHT/BEZIER/ARC）
    ├── xy.md                             # 道路系统开发文档
    └── network/
        ├── CreateRoadTaskPacket.java     # 道路生成任务（客户端→服务端）
        ├── RoadUndoPacket.java           # 撤销请求（客户端→服务端）
        └── RoadUndoStatePacket.java      # 撤销状态同步（服务端→客户端）
```

### 资源文件

```
src/main/resources/assets/simukraftextra/
├── lang/
│   ├── zh_cn.json                        # 中文语言文件
│   └── en_us.json                        # 英文语言文件
├── road_templates/                       # 19个预设道路模板
│   ├── gravel_path.json                 # 碎石路
│   ├── dirt_path.json                   # 泥路
│   ├── plank_path.json                  # 木板路
│   ├── sidewalk.json                    # 人行道
│   ├── sidewalk_lit.json                # 照明人行道
│   ├── two_lane_road.json               # 双车道公路
│   ├── two_lane_road_green.json         # 双车道绿化公路
│   ├── four_lane_road.json              # 四车道公路
│   ├── four_lane_road_green.json        # 四车道绿化公路
│   ├── two_lane_highway.json            # 双车道高速公路
│   ├── three_lane_highway.json          # 三车道高速公路
│   ├── wood_bridge_2lane.json           # 木桥（双车道）
│   ├── stone_bridge_4lane.json          # 石桥（四车道）
│   ├── intersection_cross_3lane.json    # 十字交叉口（3车道）
│   ├── intersection_cross_5lane.json    # 十字交叉口（5车道）
│   ├── intersection_turn_left.json      # 左转交叉口
│   ├── intersection_turn_right.json     # 右转交叉口
│   ├── intersection_roundabout.json     # 环岛交叉口
│   └── test_large_building.json         # 测试用大型建筑
└── config/
    └── market_blacklist_example.json     # 违禁品配置示例
```

## 核心功能

### 1. 经济系统

独立的玩家经济系统，不依赖外部模组。

- 基于玩家UUID管理余额，使用 NeoForge `SavedData` 持久化到世界数据文件
- API：`getBalance` / `withdraw` / `deposit` / `setBalance`
- 商店购买/出售、道路建造/撤销均通过 EconomyService 统一处理
- 余额不足时自动拒绝交易

### 2. 商店系统

玩家商店提供物品的买卖服务，支持分类浏览和收藏。

- **分类浏览**：全部、收藏、建筑、装饰、工具、武器、盔甲、食物、材料、红石、交通、自然、功能、刷怪蛋、杂项（15大分类）
- **买卖操作**：支持单个/批量购买和出售，使用玩家余额
- **权限控制**：商品支持 `CITIZEN_ONLY`/`PLAYER_ONLY`/`BOTH` 三种购买权限
- **收藏功能**：常用物品可添加收藏标记，客户端本地存储
- **商店管理**：创建/编辑/删除商店（需 `enableEdit` 配置开启）
- **外部存储**：配置文件存储在 `config/simukraftextra/shops/`，支持多存档共享
- **快捷键**：按 `K` 键快速打开商店界面

### 3. 道路系统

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
- **预设模板**：19种预设（碎石路、泥路、木板路、人行道、双/四车道公路、高速公路、桥梁、交叉口等）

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
- **自动购买开关**：`enableAutoBuy` 控制是否自动从商店购买（使用玩家余额），关闭则需玩家背包自备材料
- 建造失败时自动退款

#### 撤销系统

- **快捷键**：Ctrl+Z 撤销（游戏内任意时刻可用）
- **完整性校验**：撤销前检查所有方块是否完好
- **自动补方块**：建筑有缺失时，自动从商店购买材料补充缺失方块后再撤销
- **费用返还**：撤销时返还基础费+材料费（扣除补充材料费后的净额）
- **材料返还**：玩家背包消耗的材料直接返还
- **栈深度**：默认保留10次撤销历史

#### 道路编辑器

- **蓝图编辑界面**（`RoadBlueprintExportScreen`）：模板列表、属性编辑、JSON编辑、导入导出
- **模板选择界面**（`RoadTemplateSelectScreen`）：卡片布局、分类筛选、3D世界预览
- **世界预览渲染**（`RoadPreviewRenderer`）：在游戏世界中实时渲染道路预览方块

## 配置选项

| 配置项 | 默认值 | 说明 |
|--------|--------|------|
| `features.road.enableMaterial` | `true` | 道路建造是否需要材料费用 |
| `features.road.enableAutoBuy` | `true` | 道路材料是否自动从商店购买（使用玩家余额） |
| `features.shop.enable` | `true` | 启用商店系统 |
| `features.shop.enableEdit` | `true` | 启用商店编辑模式 |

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
| `/simukraft road list` | 所有玩家 | 列出所有道路模板 |
| `/simukraft road create <模板> <方向> <长度>` | 所有玩家 | 生成道路（方向：north/south/east/west，长度：1~256） |

## 技术特性

### 经济系统
- 独立的 `EconomyService` 基于玩家UUID管理余额
- 使用 NeoForge `SavedData` 持久化到世界数据文件
- 所有经济操作（商店买卖、道路建造/撤销）统一通过 EconomyService 处理
- 线程安全的余额存取（`setDirty()` 标记持久化）

### 网络通信
- 基于 NeoForge 的 `CustomPacketPayload` 系统
- 使用 `StreamCodec` 进行序列化
- 所有数据包在 `ModNetwork.java` 中统一注册
- 共8种网络包：
  - 商店：购买请求、出售请求、操作结果、余额查询、余额返回（5种）
  - 道路：生成任务、撤销请求、撤销状态同步（3种）

### 道路撤销完整性保护
- 撤销前校验所有方块状态是否与建造时一致
- 方块缺失时自动从商店购买材料补充（扣玩家余额）
- 补充失败则拒绝撤销，保护建筑完整性
- 退款金额 = 基础费 + 原材料费 - 补充材料费
- 玩家背包消耗的材料直接返还（背包满则掉落）

## 依赖要求

- **Minecraft**: 1.21.1
- **NeoForge**: 26.1.1

## 开发文档

- [道路系统文档](src/main/java/com/sim/u/kraft/road/xy.md)
- [商店系统文档](src/main/java/com/sim/u/kraft/shop/vc.md)
