# Sim-U-Kraft-Extra 模组

基于 NeoForge 1.21.1 开发的 Sim-U-Kraft 拓展模组，提供建造材料供应、市民自动喂食、商店系统、复活系统、城市管理和市民重命名等功能。

## 项目结构

```
src/main/java/com/sim/u/kraft/
├── extra/                                # 核心模块
│   ├── SimUKraftExtra.java               # 模组主类（服务端初始化、命令注册）
│   ├── SimUKraftExtraClient.java         # 客户端主类（快捷键、Tick事件）
│   ├── Config.java                       # 配置文件（功能开关）
│   ├── commands/
│   │   └── CityCommand.java              # 城市命令（退出/删除城市）
│   ├── citizen/
│   │   └── CitizenManageScreen.java      # 市民管理界面（重命名）
│   ├── network/
│   │   ├── ModNetwork.java               # 网络数据包注册中心
│   │   ├── RenameCitizenPacket.java      # 市民重命名请求
│   │   ├── CitizenListPacket.java        # 市民列表数据
│   │   └── RequestCitizenListPacket.java # 请求市民列表
│   ├── resurrection/                     # 复活系统
│   │   ├── CitizenRevivalService.java    # 市民复活服务
│   │   ├── ResurrectionEventHandler.java # 死亡事件处理
│   │   ├── ResurrectionDollBlock.java    # 召唤祭坛（复活人偶）
│   │   ├── ResurrectionDollBlockEntity.java
│   │   ├── ResurrectionWandItem.java     # 复活法杖
│   │   ├── DeathChestBlock.java          # 死亡箱子方块
│   │   ├── DeathChestBlockEntity.java
│   │   ├── GrimReaperEntity.java         # 死神实体
│   │   └── GrimReaperSummonService.java  # 死神召唤服务
│   └── scheduler/
│       └── ScheduleManager.java          # 调度管理器
├── feeding/
│   └── SimuKraftCompat.java              # 主模组兼容层（直接API调用）
├── shop/                                 # 商店系统
│   ├── ShopService.java                  # 商店服务（核心逻辑）
│   ├── ShopScreen.java                   # 商店界面
│   ├── ShopItemSelectScreen.java         # 物品选择界面
│   ├── ShopItem.java                     # 商品数据结构
│   ├── ShopConfig.java                   # 商店配置
│   ├── ItemCategoryType.java             # 物品分类枚举
│   ├── commands/
│   │   └── ShopCommand.java              # /shop 命令
│   └── network/
│       ├── ShopBuyPacket.java            # 购买请求
│       ├── ShopSellPacket.java           # 出售请求
│       ├── ShopResultPacket.java         # 操作结果
│       ├── GetCityBalancePacket.java     # 查询城市余额
│       └── CityBalancePacket.java        # 城市余额数据
├── builder_supply/                       # 建造材料供应
│   ├── BuilderMaterialSupplyService.java # 材料供应服务（核心逻辑）
│   ├── BuilderSupplyTickHandler.java     # 定时扫描处理器
│   ├── BuildingNodeType.java             # 建筑节点类型
│   └── commands/
│       └── BuilderSupplyCommand.java     # /buildersupply 命令
└── citizen_autofeed/                     # 市民自动喂食
    ├── CitizenAutoFeedService.java       # 喂食服务（核心逻辑）
    ├── CitizenAutoFeedTickHandler.java   # 定时喂食处理器
    └── CitizenAutoFeedConfig.java        # 喂食配置
```

## 核心功能

### 1. 建造材料自动供应

当建筑师建造建筑时，自动检测建筑师箱子中缺失的材料，从城市商店购买并补充到箱子中。

- 定时扫描活跃建造任务（默认每5秒/100tick）
- 智能匹配缺失材料与商店商品
- 自动扣费并广播购买信息
- 可配置箱子搜索半径和扫描间隔

### 2. 市民自动喂食

自动检测城市中饥饿值低于阈值的市民，从城市商店购买食物并喂食。

- 按饥饿值排序，优先喂食最饥饿的市民
- 支持配置饥饿阈值和喂食间隔
- 自动从商店购买食物，无需手动操作

### 3. 商店系统

城市商店提供物品的买卖服务，支持分类浏览和收藏。

- **分类浏览**：全部、收藏、建筑、装饰、工具、武器、盔甲、食物、材料、红石、交通、自然、功能、刷怪蛋、杂项
- **买卖操作**：支持单个/批量购买和出售
- **收藏功能**：常用物品可添加收藏标记
- **商店管理**：创建/编辑/删除商店（需权限）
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
        A
       ABA
        A
召唤成功后会发生：
- 绿宝石块和周围的黑曜石被消耗（变为空气）
- 播放雷声音效，生成爆炸、烟雾、灵魂火焰粒子效果
- 约 0.5 秒后在原位置生成 **死神实体（Grim Reaper）**
- 死神会攻击附近玩家，击败后可继续进行复活仪式

### 5. 城市管理命令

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

### 6. 市民重命名

- 命令：`/simukraft citizen manage` 打开市民管理界面
- 左侧显示当前城市市民列表（名字、职业、年龄）
- 点击选择市民后，右侧输入新名字
- 名字长度限制1-32个字符，不能为空
- 重命名后立即生效并持久化保存

## 配置选项

| 配置项 | 默认值 | 说明 |
|--------|--------|------|
| `features.shop.enable` | `true` | 启用商店系统 |
| `features.shop.enableEdit` | `true` | 启用商店编辑模式 |
| `features.shop.enableBuilderSupply` | `true` | 启用建造材料自动供应 |
| `features.shop.scanInterval` | `100` | 建造材料扫描间隔（tick） |
| `features.shop.chestRadius` | `4` | 箱子搜索半径（格） |

## 按键绑定

| 按键 | 功能 |
|------|------|
| `K` | 打开商店界面 |

## 命令列表

| 命令 | 权限 | 功能 |
|------|------|------|
| `/shop` | 所有玩家 | 打开商店 |
| `/shop <名称>` | 所有玩家 | 打开指定商店 |
| `/buildersupply` | 所有玩家 | 立即执行材料供应 |
| `/buildersupply now` | 所有玩家 | 立即执行材料供应 |
| `/buildersupply status` | 所有玩家 | 查看建造任务状态 |
| `/simukraft city leave` | 所有玩家 | 退出当前城市 |
| `/simukraft city delete <城市名>` | OP 2+ | 删除指定城市 |
| `/simukraft citizen manage` | 所有玩家 | 打开市民管理界面 |

## 技术特性

### 兼容层设计
- 通过 `SimuKraftCompat.java` 直接调用主模组 API（兼容版）
- 封装城市操作、市民操作、经济操作、建筑操作等接口
- API调用失败时优雅降级，记录警告日志

### 网络通信
- 基于 NeoForge 的 `CustomPacketPayload` 系统
- 使用 `StreamCodec` 进行序列化
- 所有数据包在 `ModNetwork.java` 中统一注册

### 性能优化
- 反射对象缓存与MethodHandle优化
- 基于游戏刻的TTL缓存策略
- 世界重置检测与缓存自动清理
- 预初始化反射解析，避免游戏内MSPT尖峰

## 依赖要求

- **Minecraft**: 1.21.1
- **NeoForge**: 对应版本
- **Sim-U-Kraft 主模组**: 提供市民、城市、经济等基础数据

## 编译构建

```bash
# Windows
.\gradlew build

# 清理构建
.\gradlew clean
```
