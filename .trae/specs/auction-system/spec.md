# Auction System Spec

## Why
现有市场系统仅支持固定价格的出售和收购订单，缺少竞价机制。拍卖系统能增加经济深度、激发玩家互动、让稀有物品获得更合理的市场定价。

## What Changes
- 新增拍卖挂单类型，卖家可设定起拍价、最低加价幅度、截止时间
- 新增出价功能，买家可对拍卖物品竞价
- 新增到期自动结算逻辑，最高价者得标，流拍物品退回
- 新增拍卖界面，显示当前最高价、剩余时间、出价历史
- 扩展 `MarketItem` 数据结构支持拍卖字段
- 新增拍卖相关网络包

## Impact
- Affected specs: market-expansion（从其中拆分出拍卖系统作为独立模块）
- Affected code:
  - [MarketItem.java](file:///c:/Users/n/Desktop/simukraftextra-template-1.21.1/src/main/java/com/sim/u/kraft/extra/market/MarketItem.java)
  - [MarketService.java](file:///c:/Users/n/Desktop/simukraftextra-template-1.21.1/src/main/java/com/sim/u/kraft/extra/market/MarketService.java)
  - [MarketScreen.java](file:///c:/Users/n/Desktop/simukraftextra-template-1.21.1/src/main/java/com/sim/u/kraft/extra/market/MarketScreen.java)
  - [MarketSavedData.java](file:///c:/Users/n/Desktop/simukraftextra-template-1.21.1/src/main/java/com/sim/u/kraft/extra/market/MarketSavedData.java)
  - [PendingDeliveryHandler.java](file:///c:/Users/n/Desktop/simukraftextra-template-1.21.1/src/main/java/com/sim/u/kraft/extra/market/PendingDeliveryHandler.java)
  - [ModNetwork.java](file:///c:/Users/n/Desktop/simukraftextra-template-1.21.1/src/main/java/com/sim/u/kraft/extra/network/ModNetwork.java)

## ADDED Requirements

### Requirement: 拍卖创建
The system SHALL 允许城市成员创建拍卖挂单，设定起拍价、最低加价幅度和截止时间。

#### Scenario: 创建拍卖
- **WHEN** 玩家选择背包物品，设定起拍价100金、加价幅度10金、截止时间24小时后
- **THEN** 系统从背包扣除物品，创建拍卖挂单，其他玩家可出价

#### Scenario: 起拍价校验
- **WHEN** 玩家设定起拍价≤0
- **THEN** 系统拒绝创建并提示"起拍价必须大于0"

#### Scenario: 加价幅度校验
- **WHEN** 玩家设定最低加价幅度<0
- **THEN** 系统拒绝创建并提示"加价幅度必须≥0"

#### Scenario: 截止时间校验
- **WHEN** 玩家设定的截止时间早于当前时间
- **THEN** 系统拒绝创建并提示"截止时间必须晚于当前时间"

### Requirement: 出价竞价
The system SHALL 允许买家对拍卖物品出价，出价必须高于当前最高价+最低加价幅度。

#### Scenario: 出价成功
- **WHEN** 当前最高价为100金，加价幅度10金，买家出价120金
- **THEN** 系统记录新出价，更新当前最高价和最高出价者

#### Scenario: 出价过低
- **WHEN** 当前最高价为100金，加价幅度10金，买家出价105金
- **THEN** 系统拒绝出价并提示"出价必须至少110金"

#### Scenario: 出价者校验
- **WHEN** 卖家尝试对自己的拍卖出价
- **THEN** 系统拒绝并提示"不能竞拍自己的物品"

### Requirement: 到期结算
The system SHALL 在拍卖到期时自动结算，最高价者获得物品，卖家获得款项；流拍则物品退回。

#### Scenario: 拍卖成功结算
- **WHEN** 拍卖到期且有人出价
- **THEN** 最高价者收到物品（或进入待领取列表），卖家收到款项，拍卖下架

#### Scenario: 拍卖流拍
- **WHEN** 拍卖到期且无人出价
- **THEN** 物品退回卖家背包（或进入待领取列表），拍卖下架

#### Scenario: 资金不足
- **WHEN** 拍卖到期，最高出价者资金不足
- **THEN** 该出价作废，转给次高出价者；若都不足则流拍

### Requirement: 拍卖界面
The system SHALL 提供专门的拍卖界面，显示拍卖列表和拍卖详情。

#### Scenario: 拍卖列表
- **WHEN** 玩家打开市场，切换到拍卖标签
- **THEN** 显示所有进行中的拍卖，包含物品图标、当前最高价、剩余时间

#### Scenario: 拍卖详情
- **WHEN** 玩家点击某拍卖物品
- **THEN** 显示物品详情、当前最高价、出价历史、剩余时间、出价输入框

### Requirement: 拍卖通知
The system SHALL 在关键事件时通过聊天通知相关玩家。

#### Scenario: 被超出价
- **WHEN** 其他玩家出价超过自己的出价
- **THEN** 系统通知原最高出价者"您的出价已被超出"

#### Scenario: 拍卖成交
- **WHEN** 拍卖到期成交
- **THEN** 系统通知买家"您以X金赢得拍卖"和卖家"您的拍卖以X金成交"

#### Scenario: 拍卖流拍
- **WHEN** 拍卖到期流拍
- **THEN** 系统通知卖家"您的拍卖已流拍，物品已退回"

## MODIFIED Requirements

### Requirement: MarketItem 数据结构
`MarketItem` 需新增以下字段以支持拍卖：
- `isAuction` (boolean): 是否为拍卖挂单
- `endTime` (long): 拍卖截止时间戳
- `minBidIncrement` (double): 最低加价幅度
- `currentHighestBid` (double): 当前最高出价
- `highestBidderId` (UUID): 最高出价者ID
- `bidHistory` (List<Bid>): 出价历史记录

### Requirement: MarketSavedData 持久化
`MarketSavedData` 需扩展存储拍卖相关数据：
- 拍卖挂单与普通挂单统一存储或分离存储
- 出价历史记录持久化
- 拍卖到期检查的定时任务支持

### Requirement: PendingDeliveryHandler 待领取处理
`PendingDeliveryHandler` 需扩展支持：
- 拍卖成交物品的投递
- 流拍物品的退回投递
- 拍卖款项的发放
