# Tasks

## 阶段一：交易功能增强

- [x] Task 1: 实现拍卖系统
  - [x] SubTask 1.1: 扩展 `MarketItem` 增加 `isAuction`、`endTime`、`minBidIncrement`、`currentHighestBid`、`highestBidderId` 字段
  - [x] SubTask 1.2: 创建 `CreateAuctionPacket`、`PlaceBidPacket`、`AuctionEndPacket` 网络包
  - [x] SubTask 1.3: 在 `MarketService` 增加拍卖创建、出价、到期结算逻辑
  - [x] SubTask 1.4: 创建 `AuctionScreen` 拍卖界面，显示当前最高价、剩余时间、出价历史
  - [x] SubTask 1.5: 实现拍卖到期定时检查（服务端tick事件）
  - [x] SubTask 1.6: 补充汉化文本

- [x] Task 2: 实现批量交易
  - [ ] SubTask 2.1: 在 `MarketScreen` 增加批量上架模式，支持多选背包物品
  - [x] SubTask 2.2: 增加"一键购买全部"按钮
  - [ ] SubTask 2.3: 支持批量发布收购订单

- [ ] Task 3: 订单管理增强
  - [ ] SubTask 3.1: 实现订单过期机制，在 `MarketSavedData` 增加过期检查逻辑
  - [ ] SubTask 3.2: 实现下架手续费扣除逻辑
  - [ ] SubTask 3.3: 实现修改价格功能（含手续费）
  - [ ] SubTask 3.4: 在 `Config.java` 增加过期时间、手续费比例配置项

## 阶段二：经济与金融

- [ ] Task 4: 交易税与手续费
  - [ ] SubTask 4.1: 在 `Config.java` 增加交易税率、上架费配置项
  - [ ] SubTask 4.2: 在 `MarketService` 交易逻辑中扣除税费
  - [ ] SubTask 4.3: 实现税收归属分配（城市/服务器）
  - [ ] SubTask 4.4: 在交易界面显示税费明细

- [ ] Task 5: 价格走势与统计
  - [ ] SubTask 5.1: 创建 `MarketStats` 类，存储历史价格和成交量
  - [ ] SubTask 5.2: 在交易完成时记录统计数据
  - [ ] SubTask 5.3: 创建 `MarketStatsScreen` 显示价格图表和成交量
  - [ ] SubTask 5.4: 实现价格预警功能（聊天通知）

- [ ] Task 6: 市场波动系统
  - [ ] SubTask 6.1: 实现供需价格推荐算法
  - [ ] SubTask 6.2: 实现稀有度溢价和置顶
  - [ ] SubTask 6.3: 上架时显示建议价

## 阶段三：社交与互动

- [ ] Task 7: 信誉系统
  - [ ] SubTask 7.1: 创建 `ReputationData` 类存储玩家信誉
  - [ ] SubTask 7.2: 创建 `SubmitReviewPacket` 网络包
  - [ ] SubTask 7.3: 交易完成后弹出评价界面
  - [ ] SubTask 7.4: 在挂单列表显示卖家信誉等级

- [ ] Task 8: 关注与收藏
  - [ ] SubTask 8.1: 在 `MarketSavedData` 增加关注列表和收藏列表存储
  - [ ] SubTask 8.2: 实现关注卖家功能，新挂单推送通知
  - [ ] SubTask 8.3: 实现物品收藏功能，增加收藏筛选标签
  - [ ] SubTask 8.4: 实现价格提醒通知

- [x] Task 9: 聊天与留言
  - [x] SubTask 9.1: 在 `MarketSavedData` 增加商品留言存储
  - [x] SubTask 9.2: 创建留言相关网络包
  - [x] SubTask 9.3: 在商品详情界面增加留言区
  - [x] SubTask 9.4: 实现留言通知

## 阶段四：UI/UX 优化

- [ ] Task 10: 高级搜索与筛选
  - [ ] SubTask 10.1: 在 `MarketScreen` 增加价格区间、数量、卖家筛选输入框
  - [ ] SubTask 10.2: 增加排序方式下拉选择
  - [ ] SubTask 10.3: 复用 `ItemCategoryType` 增加分类标签栏
  - [ ] SubTask 10.4: 实现组合筛选逻辑

- [ ] Task 11: 购物车功能
  - [ ] SubTask 11.1: 在 `MarketSavedData` 增加购物车存储（客户端临时存储）
  - [ ] SubTask 11.2: 创建 `CartAddPacket`、`CartCheckoutPacket` 网络包
  - [ ] SubTask 11.3: 创建 `CartScreen` 购物车界面
  - [ ] SubTask 11.4: 实现一键结算逻辑

- [ ] Task 12: 交易记录
  - [ ] SubTask 12.1: 在 `MarketSavedData` 增加交易记录存储
  - [ ] SubTask 12.2: 创建 `TransactionHistoryScreen` 交易记录界面
  - [ ] SubTask 12.3: 实现收入/支出统计图表

## 阶段五：管理与监管

- [ ] Task 13: 管理员功能
  - [ ] SubTask 13.1: 创建 `AdminDelistPacket`、`AdminBanPacket` 网络包
  - [ ] SubTask 13.2: 实现强制下架功能
  - [ ] SubTask 13.3: 实现交易封禁功能（临时/永久）
  - [ ] SubTask 13.4: 创建 `TransactionLog` 类记录审计日志

- [x] Task 14: 违禁品管制
  - [x] SubTask 14.1: 创建 `market_blacklist.json` 配置文件
  - [x] SubTask 14.2: 在上架和购买逻辑中检查违禁品
  - [x] SubTask 14.3: 支持白名单模式切换

## 阶段六：游戏玩法融合

- [ ] Task 15: 市场任务
  - [ ] SubTask 15.1: 实现NPC采购任务系统
  - [ ] SubTask 15.2: 实现商队系统（定期刷新稀有物品）

- [ ] Task 16: 城市经济联动
  - [ ] SubTask 16.1: 实现城市特产系统
  - [ ] SubTask 16.2: 实现跨城贸易差价机制
  - [ ] SubTask 16.3: 实现城市税收归属

- [ ] Task 17: 拍卖行建筑
  - [ ] SubTask 17.1: 实现物理建筑检测（需要在城市中建造拍卖行才能使用市场）
  - [ ] SubTask 17.2: 实现建筑等级升级功能
  - [ ] SubTask 17.3: 根据建筑等级解锁功能和槽位

# Task Dependencies
- Task 3 (订单管理) 依赖 Task 4 (交易税配置)
- Task 5 (价格统计) 依赖 Task 12 (交易记录)
- Task 6 (市场波动) 依赖 Task 5 (价格统计)
- Task 11 (购物车) 依赖 Task 10 (高级搜索)
- Task 13 (管理员) 依赖 Task 14 (违禁品管制)
- Task 16 (城市经济) 依赖 Task 4 (交易税)
- Task 17 (拍卖行建筑) 依赖 Task 16 (城市经济)
- 阶段一~四的任务可部分并行执行
- 阶段五~六依赖前面阶段的基础功能

# 已完成功能汇总

## 阶段一
**Task 1: 拍卖系统** ✅
- 完整的拍卖创建、出价、到期结算流程
- AuctionScreen 拍卖界面，支持查看拍卖列表、详情、创建拍卖
- 拍卖时间显示为游戏时间（游戏天/时/分）
- 拍卖下架功能（无人出价时可下架）
- 出价按钮修复（修复自己创建的拍卖无法出价的问题）
- 市场主页过滤拍卖商品（拍卖商品只在拍卖会界面显示）

**Task 2: 批量交易** ✅（部分完成）
- 一键购买全部：在商品详情界面增加"全部购买"按钮，一键购买挂单的全部剩余数量

## 阶段三
**Task 9: 聊天与留言** ✅
- 商品留言功能：买家可在商品详情下留言询问
- 卖家回复留言功能
- 留言通知：被回复时通过聊天通知卖家
- BuyItemScreen 和 AuctionScreen 均支持留言功能
- 留言列表支持鼠标滚动查看
- 卖家留言用蓝色高亮显示

## 阶段五
**Task 14: 违禁品管制** ✅
- 黑名单模式：列表中的物品禁止交易
- 白名单模式：仅列表中的物品允许交易
- 配置文件存储在 `./config/simukraftextra/market_blacklist.json`
- 在上架、收购、拍卖逻辑中自动检查违禁品
