# Market System Expansion - Product Requirement Document

## Overview
- **Summary**: 市场系统扩展规划，包含交易增强、经济金融、社交互动、UI/UX优化、管理监管、游戏玩法融合六大模块
- **Purpose**: 增强市场系统的可玩性、社交性和经济深度，提升玩家粘性和模组竞争力
- **Target Users**: Minecraft服务器玩家、服务器管理员

## Goals
- 实现拍卖、批量交易等进阶交易功能，提升操作效率
- 引入交易税、价格统计、市场波动等经济机制，增加经济深度
- 建立信誉、关注、留言等社交互动功能，增强社区粘性
- 优化搜索筛选、购物车、交易记录等用户体验
- 提供管理员监管工具和违禁品管制
- 与游戏世界深度集成，支持城市经济联动和物理建筑

## Non-Goals (Out of Scope)
- 独立的虚拟货币系统（使用现有的城市资金系统）
- 跨服交易系统
- 第三方支付集成
- 移动端适配

## Background & Context
现有市场系统已实现基础的挂单出售、收购订单、补货下架、待领取物品投递等功能。数据通过 `MarketSavedData` 持久化，支持城市作为卖家主体，玩家通过 `MarketScreen` 进行交互。扩展系统需要在此基础上增加进阶交易机制、社交互动和经济监管功能。

---

## Functional Requirements

### 一、交易功能增强

#### FR-1.1: 拍卖系统
> **Note**: 已拆分到独立规格文档 [auction-system](file:///c:/Users/n/Desktop/simukraftextra-template-1.21.1/.trae/specs/auction-system/spec.md)

#### FR-1.2: 批量交易
- 批量上架：一次选择背包中多种物品同时上架
- 批量购买：一键购买某挂单的全部剩余数量
- 批量收购：一次发布对多种物品的收购订单

#### FR-1.3: 订单管理增强
- 订单过期机制：挂单超过可配置时间（默认7天）自动下架
- 下架费用：提前下架收取可配置比例的手续费
- 修改价格：允许卖家调整已挂单的价格（收取少量手续费）

### 二、经济与金融

#### FR-2.1: 交易税与手续费
- 交易税：每笔交易收取可配置比例的税（默认5%）
- 上架费：挂单时收取少量固定费用
- 税率配置：管理员可全局配置，城市管理员可设定城市税率
- 税收归属：税收进入城市资金或服务器资金（可配置）

#### FR-2.2: 价格走势与统计
- 历史价格图表：显示某物品最近7天/30天的成交均价
- 成交量统计：显示某物品的日/周成交量
- 价格预警：玩家设定目标价格，达到时通过聊天通知

#### FR-2.3: 市场波动系统
- 供需影响价格：成交量大的物品系统推荐价格自动波动
- 稀有度溢价：稀有物品在列表中自动置顶或加标记
- 价格建议：上架时根据历史成交价给出建议价

### 三、社交与互动

#### FR-3.1: 信誉系统
- 交易评价：交易完成后买家卖家可互评（好评/中评/差评）
- 信誉积分：根据评价和交易历史累积信誉分
- 信誉显示：挂单列表显示卖家信誉等级（图标/数字）

#### FR-3.2: 关注与收藏
- 关注卖家：关注某城市/玩家，其新挂单推送聊天通知
- 收藏物品：收藏感兴趣的物品，单独查看收藏列表
- 价格提醒：收藏物品降价时通知

#### FR-3.3: 聊天与留言
- 商品留言：买家可在商品详情下留言询问
- 卖家回复：卖家可回复留言
- 留言通知：被回复时通过聊天通知

### 四、UI/UX 优化

#### FR-4.1: 高级搜索与筛选
- 按价格区间筛选：设定最低/最高价
- 按数量筛选：筛选可购买数量范围
- 按卖家筛选：只看某个城市的挂单
- 排序方式：按价格、数量、时间、信誉排序
- 物品分类筛选：与商店系统一致的分类标签（复用 ItemCategoryType）

#### FR-4.2: 购物车功能
- 多商品结算：一次购买多个不同卖家的物品
- 统一支付：一键结算购物车所有商品
- 购物车上限：可配置最大商品数（默认20）

#### FR-4.3: 交易记录
- 购买历史：查看自己购买过的记录
- 出售历史：查看自己出售过的记录
- 收入/支出统计：按日/周/月统计交易数据

### 五、管理与监管

#### FR-5.1: 管理员功能
- 强制下架：管理员可下架违规商品
- 封禁交易：封禁违规玩家的市场权限（临时/永久）
- 交易日志：完整的交易审计日志（谁、何时、买了什么、多少钱）

#### FR-5.2: 违禁品管制
- 黑名单物品：配置禁止交易的物品列表
- 白名单模式：可切换为只允许指定物品交易
- 配置文件：存储在 `./config/simukraftextra/market_blacklist.json`

### 六、游戏玩法融合

#### FR-6.1: 市场任务
- 采购任务：NPC发布采购订单，玩家完成可获得奖励
- 商队系统：定期刷新的NPC商队，带来稀有物品

#### FR-6.2: 城市经济联动
- 城市特产：不同城市有专属特产，只能在该城市市场购买
- 跨城贸易：玩家可在不同城市间倒卖物品赚取差价
- 城市税收：市场交易税成为城市收入的一部分

#### FR-6.3: 拍卖行建筑
- 物理建筑：需要在城市中建造拍卖行建筑才能使用市场
- 等级升级：升级拍卖行解锁更多功能（如更多挂单槽位、更低手续费）

---

## Technical Architecture

### Data Model Extensions
- `MarketItem`: 增加 `isAuction`、`endTime`、`minBidIncrement`、`currentHighestBid`、`highestBidderId` 字段
- `MarketSavedData`: 增加交易记录、评价、关注列表、拍卖定时任务等存储
- 新增 `MarketStats` 类：存储历史价格和成交量数据
- 新增 `ReputationData` 类：存储玩家信誉数据
- 新增 `TransactionLog` 类：存储交易审计日志

### Network Packets
- 新增拍卖相关包：`CreateAuctionPacket`、`PlaceBidPacket`、`AuctionEndPacket`
- 新增评价相关包：`SubmitReviewPacket`
- 新增购物车相关包：`CartAddPacket`、`CartCheckoutPacket`
- 新增管理相关包：`AdminDelistPacket`、`AdminBanPacket`

### Configuration
- `Config.java` 增加市场相关配置项
- 新增 `market_blacklist.json` 违禁品配置文件

### UI Screens
- 扩展 `MarketScreen`：增加筛选、排序、分类标签
- 新增 `AuctionScreen`：拍卖界面
- 新增 `CartScreen`：购物车界面
- 新增 `TransactionHistoryScreen`：交易记录界面
- 新增 `MarketStatsScreen`：价格统计界面

---

## Impact
- Affected specs: shop-expansion（共享物品分类系统 ItemCategoryType）
- Affected code:
  - [MarketItem.java](file:///c:/Users/n/Desktop/simukraftextra-template-1.21.1/src/main/java/com/sim/u/kraft/extra/market/MarketItem.java)
  - [MarketService.java](file:///c:/Users/n/Desktop/simukraftextra-template-1.21.1/src/main/java/com/sim/u/kraft/extra/market/MarketService.java)
  - [MarketScreen.java](file:///c:/Users/n/Desktop/simukraftextra-template-1.21.1/src/main/java/com/sim/u/kraft/extra/market/MarketScreen.java)
  - [MarketSavedData.java](file:///c:/Users/n/Desktop/simukraftextra-template-1.21.1/src/main/java/com/sim/u/kraft/extra/market/MarketSavedData.java)
  - [PendingDeliveryHandler.java](file:///c:/Users/n/Desktop/simukraftextra-template-1.21.1/src/main/java/com/sim/u/kraft/extra/market/PendingDeliveryHandler.java)
  - [Config.java](file:///c:/Users/n/Desktop/simukraftextra-template-1.21.1/src/main/java/com/sim/u/kraft/extra/Config.java)

## ADDED Requirements

### Requirement: 拍卖系统
The system SHALL provide 限时拍卖功能，卖家可设定起拍价、最低加价幅度和截止时间，到期最高价得标，流拍物品退回。

#### Scenario: 拍卖成功
- **WHEN** 卖家创建拍卖并设定起拍价100金、加价幅度10金、截止时间24小时后
- **THEN** 系统创建拍卖挂单，其他玩家可出价，到期最高价者得标

#### Scenario: 拍卖流拍
- **WHEN** 拍卖到期无人出价
- **THEN** 物品退回卖家背包或待领取列表

### Requirement: 交易税
The system SHALL 对每笔交易收取可配置比例的税，税收归城市或服务器。

#### Scenario: 交易税扣除
- **WHEN** 玩家以100金购买物品，税率为5%
- **THEN** 买家支付100金，卖家获得95金，5金归税收方

### Requirement: 信誉系统
The system SHALL 根据交易评价累积玩家信誉分，并在挂单列表显示信誉等级。

#### Scenario: 交易评价
- **WHEN** 交易完成后买家给出好评
- **THEN** 卖家信誉分+1，挂单列表显示对应信誉等级图标

### Requirement: 违禁品管制
The system SHALL 支持配置禁止交易的物品黑名单，阻止违禁品上架和购买。

#### Scenario: 违禁品上架
- **WHEN** 玩家尝试上架黑名单中的物品
- **THEN** 系统拒绝上架并提示"该物品禁止交易"

## MODIFIED Requirements

### Requirement: 市场搜索
现有市场搜索功能简陋，需扩展为支持价格区间、数量、卖家、分类、排序的高级搜索。

### Requirement: 市场数据持久化
`MarketSavedData` 需扩展存储交易记录、评价、关注列表、拍卖状态、统计数据等。
