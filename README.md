# Sim-U-Kraft-Extra 模组

基于 NeoForge 1.21.1 开发的 Sim-U-Kraft 拓展模组，为 Minecraft 服务器提供经济系统、市民管理、全球市场、股票系统等功能。

## 项目结构

```
src/main/java/com/sim/u/kraft/extra/
├── SimUKraftExtra.java              # 模组主类（服务端初始化）
├── SimUKraftExtraClient.java        # 客户端主类（GUI、按键绑定）
├── Config.java                      # 配置文件（功能开关）
├── network/
│   └── ModNetwork.java              # 网络数据包注册中心
├── feeding/                         # 市民管理与经济系统
│   ├── commands/
│   │   └── FeedCommand.java         # 喂食相关服务端命令
│   ├── network/
│   │   ├── TradeAcceptPacket.java           # 交易接受
│   │   ├── TradeRequestNotificationPacket.java  # 交易请求通知
│   │   ├── TradeItemsConfirmPacket.java    # 交易确认
│   │   ├── TradeItemsRequestPacket.java    # 交易请求
│   │   ├── TradeItemsResponsePacket.java   # 交易响应
│   │   ├── TradeItemsResultPacket.java     # 交易结果
│   │   ├── TransferMoneyConfirmPacket.java # 转账确认
│   │   ├── TransferMoneyRequestPacket.java # 转账请求
│   │   ├── TransferMoneyResponsePacket.java# 转账响应
│   │   ├── TransferMoneyResultPacket.java  # 转账结果
│   │   ├── OnlinePlayersResponsePacket.java# 在线玩家列表
│   │   └── GetOnlinePlayersPacket.java     # 获取在线玩家
│   ├── CitizenDetailScreen.java     # 市民详细信息界面
│   ├── EconomyScreen.java           # 经济系统主界面
│   ├── FeedingScreen.java           # 喂食站界面
│   ├── FeedingService.java          # 喂食与市民管理服务（核心逻辑）
│   ├── SimuKraftCompat.java         # 主模组兼容层（反射调用）
│   ├── FeedAllNpcsPacket.java       # 一键喂食所有NPC
│   ├── FeedSingleNpcPacket.java     # 喂食单个NPC
│   ├── GetNpcListPacket.java        # 获取NPC列表
│   ├── NpcListPacket.java           # NPC列表数据
│   ├── RenameNpcPacket.java         # 重命名NPC
│   ├── TeleportNpcToPlayerPacket.java # 召唤NPC到玩家
│   ├── TeleportToNpcPacket.java     # 传送玩家到NPC
│   ├── LoanScreen.java              # 贷款界面
│   ├── LoanService.java             # 贷款服务
│   ├── RequestLoanPacket.java       # 请求贷款
│   ├── RepayLoanPacket.java         # 还款
│   ├── GetLoanStatusPacket.java     # 获取贷款状态
│   ├── LoanStatusPacket.java        # 贷款状态数据
│   ├── LoanResultPacket.java        # 贷款结果
│   ├── TradeScreen.java             # 物品交易界面
│   └── TransferScreen.java          # 转账界面
├── market/                          # 全球市场系统
│   ├── network/
│   │   ├── BuyItemPacket.java       # 购买物品
│   │   ├── SellItemPacket.java      # 出售物品
│   │   ├── RestockItemPacket.java   # 补货
│   │   ├── DelistItemPacket.java    # 下架
│   │   ├── CreateBuyOrderPacket.java# 创建收购订单
│   │   ├── GetMarketItemsPacket.java# 获取市场物品
│   │   ├── MarketItemsResponsePacket.java # 市场物品列表
│   │   └── MarketResultPacket.java  # 市场操作结果
│   ├── BuyItemScreen.java           # 购买/详情界面
│   ├── ItemSelectScreen.java        # 物品选择界面（含滚动条）
│   ├── MarketScreen.java            # 市场主界面
│   ├── MarketService.java           # 市场服务（核心逻辑）
│   ├── MarketSavedData.java         # 市场数据持久化
│   ├── MarketItem.java              # 市场物品数据结构
│   ├── PendingDeliveryHandler.java  # 离线玩家配送处理
│   ├── BuyOrderCommand.java         # 创建收购订单命令
│   └── CancelBuyOrderCommand.java   # 取消收购订单命令
└── stock/                           # 股票系统
    ├── StockScreen.java             # 股票交易界面
    ├── StockService.java            # 股票服务（核心逻辑）
    ├── StockSavedData.java          # 股票数据持久化
    ├── StockPriceUpdateHandler.java # 每日价格更新处理器
    ├── GetStockListPacket.java      # 获取股票列表
    ├── StockListResponsePacket.java # 股票列表数据
    ├── GetStockPositionPacket.java  # 获取持仓信息
    ├── StockPositionResponsePacket.java # 持仓数据
    ├── BuyStockPacket.java          # 买入股票
    ├── SellStockPacket.java         # 卖出股票
    └── StockTradeResultPacket.java  # 交易结果
```

## 核心功能

### 1. 市民管理系统（feeding 模块）

#### 市民详细信息界面
- **基础信息**：姓名、性别、年龄、等级、饥饿值进度条
- **扩展信息**：住宅（位置、床位数、户数）、家庭名称、家族名称、婚姻状态、配偶姓名、怀孕状态
- **操作按钮**：召唤NPC、传送至NPC、喂食单个NPC、重命名NPC、一键喂食所有NPC
### 移除的内容
- 职业信息
- 寿命和剩余天数
- 经验值明细（ xpInLevel/xpNeeded ）
- 住宅信息
- 床位/户数
- 家庭名称
- 家族名称
- 工作单位
#### 喂食系统
- 自动按饥饿值排序喂食
- 从玩家背包智能寻找食物
- 支持范围喂食（64格内）

#### 经济系统
- **转账功能**：玩家间资金转账，支持验证码安全验证
- **贷款系统**：支持申请贷款，30游戏日还款期，逾期每天递增2%利息
- **物品交易**：玩家间面对面物品交易

### 2. 全球市场系统（market 模块）

#### 物品上架与购买
- 玩家可上架背包物品进行出售，设置数量和单价
- 支持附魔物品的完整保存与显示
- 物品悬停查看详细信息（含附魔）
- 禁止玩家购买自己上架的物品

#### 收购系统
- 玩家可发布收购订单，设置收购数量和单价
- 其他玩家可向收购订单出售物品
- 收购物品以红色标签标识

#### 补货与下架
- 商品所有者可补货和下架
- 支持从背包直接选择物品补货

#### 数据持久化
- 使用 MarketSavedData 持久化市场数据
- 支持离线玩家待领取物品配送

### 3. 股票系统（stock 模块）

#### 股票交易
- 显示股票列表：代码、名称、当前价格
- 支持买入、卖出操作
- 显示玩家持仓信息

#### 市场动态
- 综合指数与走势图
- 每日自动更新股票价格
- 交易手续费机制

#### 数据持久化
- 使用 StockSavedData 持久化股票和持仓数据

## 配置选项

所有功能均可在配置文件中独立开关：

| 配置项 | 默认值 | 说明 |
|--------|--------|------|
| `features.transfer.enable` | `true` | 转账功能 |
| `features.itemTrade.enable` | `false` | 物品交易功能 |
| `features.globalMarket.enable` | `false` | 全球市场功能 |
| `features.loan.enable` | `true` | 贷款功能 |
| `features.stock.enable` | `true` | 股票系统 |
| `features.citizenDetail.enable` | `true` | 市民详细信息界面 |

## 按键绑定

| 按键 | 功能 |
|------|------|
| `K` | 打开喂食站界面 |

## 客户端命令

| 命令 | 功能 |
|------|------|
| `/tradeview` | 打开物品交易界面 |

## 服务端命令

| 命令 | 功能 |
|------|------|
| `/feed` | 喂食相关命令 |
| `/buyorder` | 发布收购订单（需启用全球市场） |
| `/cancelbuyorder` | 取消收购订单（需启用全球市场） |

## 技术特性

### 兼容层设计
- 通过 `SimuKraftCompat.java` 使用反射调用主模组 API
- 支持获取市民数据、城市信息、POI 数据、技能等级等
- 反射方法不可用时优雅降级，不影响其他功能

### 网络通信
- 基于 NeoForge 的 `CustomPacketPayload` 系统
- 使用 `StreamCodec` 进行序列化
- 所有数据包在 `ModNetwork.java` 中统一注册

### 数据持久化
- 市场数据：`MarketSavedData`
- 股票数据：`StockSavedData`
- 使用 NBT 格式保存到世界数据

### GUI 系统
- 自定义 Screen 组件，支持圆角矩形、进度条、按钮等
- 支持鼠标拖动滚动条
- 支持物品悬停提示（含附魔信息）
- 支持动态显示/隐藏功能按钮

## 依赖要求

- **Minecraft**: 1.21.1
- **NeoForge**: 对应版本
- **Sim-U-Kraft 主模组**: 提供市民、城市等基础数据

## 开发说明

### 编译构建

```bash
# Windows
.\gradlew build

# 刷新依赖
.\gradlew --refresh-dependencies

# 清理构建
.\gradlew clean
```

### 注意事项

1. 修改网络数据包格式后，需确保服务器和客户端使用相同版本的 jar 包
2. 反射调用主模组 API 时，注意处理方法不存在的情况
3. 添加新功能时，记得在 `Config.java` 中添加对应的配置开关
4. 新增网络数据包需在 `ModNetwork.java` 中注册

## 附加资源

- [NeoForge 社区文档](https://docs.neoforged.net/)
- [NeoForged Discord](https://discord.neoforged.net/)
