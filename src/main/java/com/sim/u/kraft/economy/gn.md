# 经济模块（economy）

> 本文档由源码分析自动生成，涵盖模块概述、子模块详解、核心流程、配置项、关键类与方法及注意事项。

---

## 1. 模块概述

`economy` 模块是 SimUKraftExtra 的经济系统核心，包含两个子模块：

| 子模块 | 功能 |
|--------|------|
| **market** | 全球市场/拍卖系统——玩家可上架物品、购买物品、创建拍卖、出价竞拍、发布收购订单、留言互动 |
| **stock** | 股票系统——模拟股市交易，玩家可买入/卖出股票，价格随游戏日波动 |

模块特性：
- **城市资金交易**：所有交易通过 SimuKraft 的城市金库扣款/存款
- **拍卖系统**：支持定时拍卖、出价历史、流拍退款
- **收购订单**：玩家可发布收购需求，其他玩家出售后自动收款
- **违禁品管制**：通过黑名单配置禁止特定物品交易
- **价格波动**：股票价格每日随机波动，受市场指数影响

---

## 2. 子模块：市场系统（market）

### 2.1 文件结构

```
economy/market/
├── MarketService.java          # 核心服务：上架、购买、拍卖、收购、留言
├── MarketItem.java              # 市场物品数据模型（含拍卖、收购订单）
├── MarketSavedData.java         # 世界存储：持久化市场数据
├── MarketScreen.java            # 市场界面
├── AuctionScreen.java           # 拍卖界面
├── AuctionTickHandler.java      # 拍卖到期检测（每 200 tick）
├── BuyItemScreen.java           # 购买界面
├── ItemSelectScreen.java        # 物品选择界面
├── MarketBlacklistConfig.java   # 违禁品配置
├── MarketBlacklistReloadHandler.java  # 违禁品配置热重载
├── MarketReloadCommand.java     # /marketreload 指令
├── BuyOrderCommand.java         # /buyorder 指令
├── CancelBuyOrderCommand.java   # /cancelbuyorder 指令
├── PendingDeliveryHandler.java  # 待领取物品处理（玩家离线时的交易物品）
└── network/                     # 网络包（16个）
    ├── BuyItemPacket.java
    ├── SellItemPacket.java
    ├── CreateAuctionPacket.java
    ├── PlaceBidPacket.java
    ├── ...
```

### 2.2 市场物品类型

`MarketItem` 支持三种类型：

| 类型 | 标志 | 说明 |
|------|------|------|
| **普通挂单** | `buyOrder=false, isAuction=false` | 玩家上架物品，其他玩家购买 |
| **收购订单** | `buyOrder=true` | 玩家发布收购需求，预扣款，其他玩家出售后收款 |
| **拍卖** | `isAuction=true` | 定时拍卖，玩家出价竞拍，到期后最高价者成交 |

### 2.3 核心流程

#### 2.3.1 上架物品（普通挂单）
1. 检查玩家是否加入城市
2. 检查数量/单价是否有效
3. 检查是否违禁品
4. 从玩家背包扣除物品
5. 创建 `MarketItem` 并存入 `MarketSavedData`
6. 记录日志

#### 2.3.2 购买物品
1. 检查商品是否存在
2. 检查购买数量是否超过库存
3. 检查是否购买自己的物品（禁止）
4. 计算总价，检查买家城市余额
5. 从买家城市扣款，存入卖家城市
6. 物品添加到买家背包
7. 更新库存（若卖完则移除挂单）

#### 2.3.3 创建拍卖
1. 检查玩家是否加入城市
2. 检查起拍价、加价幅度、结束时间
3. 检查是否违禁品
4. 从玩家背包扣除物品
5. 创建拍卖类型的 `MarketItem`（`isAuction=true`）
6. 设置 `endTime` 和 `minBidIncrement`

#### 2.3.4 出价竞拍
1. 检查拍卖是否存在且未结束
2. 检查是否对自己的拍卖出价（禁止）
3. 检查是否已是最高出价者
4. 检查出价是否 >= 当前最高价 + 最低加价幅度
5. 更新 `highestBidderId` 和 `currentHighestBid`
6. 记录出价历史
7. 通知被超越的上一任最高出价者

#### 2.3.5 拍卖到期结算（`AuctionTickHandler`）
每 200 tick 检查一次：
1. 遍历所有拍卖，找出已到期的
2. 若有出价：
   - 检查最高出价者城市余额是否足够
   - 扣款并存入卖家城市
   - 物品给买家（在线则入背包，离线则加入待领取列表）
   - 通知买卖双方
3. 若无出价：
   - 物品退回卖家
   - 通知卖家流拍

#### 2.3.6 发布收购订单
1. 检查玩家是否加入城市
2. 检查数量/单价是否有效
3. 计算总价，检查城市余额
4. **预扣款**（与普通挂单不同）
5. 创建收购类型的 `MarketItem`（`buyOrder=true`）

#### 2.3.7 出售给收购订单
1. 检查收购订单是否存在
2. 检查玩家背包是否有足够物品
3. 从背包扣除物品
4. 存款到卖家城市
5. 物品给收购订单创建者（在线入背包，离线加待领取）

#### 2.3.8 下架/补货
- **下架普通挂单**：物品退回背包
- **下架收购订单**：预扣款退回城市
- **补货**：只能补货自己的挂单

### 2.4 违禁品管制

`MarketBlacklistConfig` 从 `config/simukraftextra/market_blacklist.json` 加载违禁品列表：

```json
{
  "restrictedItems": [
    "minecraft:bedrock",
    "minecraft:spawn_egg"
  ]
}
```

可通过 `/marketreload` 指令热重载配置。

### 2.5 留言系统

每个 `MarketItem` 可附带留言列表：
- 留言者 ID、名称、内容、时间戳
- 支持回复（`replyTo` 字段）
- 新留言时通知卖家

---

## 3. 子模块：股票系统（stock）

### 3.1 文件结构

```
economy/stock/
├── StockService.java            # 核心服务：买卖、价格更新
├── StockSavedData.java          # 世界存储：持久化股票数据
├── StockScreen.java             # 股票界面
├── StockPriceUpdateHandler.java # 价格更新调度
└── network/                     # 网络包（7个）
    ├── BuyStockPacket.java
    ├── SellStockPacket.java
    ├── GetStockListPacket.java
    ├── ...
```

### 3.2 股票数据结构

`StockSavedData.StockData`：
| 字段 | 类型 | 说明 |
|------|------|------|
| `symbol` | String | 股票代码（如 MCFT） |
| `name` | String | 公司名称 |
| `price` | double | 当前价格 |
| `prevPrice` | double | 昨日价格 |
| `minPrice` | double | 最低价 |
| `maxPrice` | double | 最高价 |
| `volatility` | double | 波动率 |
| `totalVolume` | long | 总股本 |
| `priceHistory` | List\<Double\> | 历史价格（最多30天） |

`StockSavedData.Position`：
| 字段 | 类型 | 说明 |
|------|------|------|
| `quantity` | int | 持仓数量 |
| `avgCost` | double | 平均成本 |

### 3.3 核心流程

#### 3.3.1 初始化股票（首次加载）
若股票列表为空，初始化 15 只股票：
- MCFT（Minecraft科技）、BLOCK（方块矿业）、CRAFT（锻造工业）等
- 初始价格、价格范围、波动率各不相同
- 初始市场指数 1000.0

#### 3.3.2 每日价格更新
每个游戏日更新一次：
1. 市场指数随机波动（±10%）
2. 每只股票受市场指数影响 + 随机波动
3. 价格限制在 [minPrice, maxPrice] 范围内
4. 记录历史价格（最多保留30天）

#### 3.3.3 买入股票
1. 检查玩家是否加入城市
2. 检查玩家是否有交易权限
3. 计算总价 = 股价 × 数量 + 手续费（1%）
4. 检查城市余额是否足够
5. 扣款并记录持仓（计算平均成本）
6. 记录交易历史

#### 3.3.4 卖出股票
1. 检查玩家是否加入城市
2. 检查玩家是否有交易权限
3. 检查持仓是否足够
4. 计算净值 = 股价 × 数量 - 手续费（1%）
5. 存款到城市并更新持仓
6. 记录交易历史

### 3.4 手续费

- **费率**：1%（`FEE_RATE = 0.01`）
- **买入**：总价 = 股价 × 数量 × (1 + 0.01)
- **卖出**：净值 = 股价 × 数量 × (1 - 0.01)

---

## 4. 配置项

### 4.1 市场违禁品配置

文件：`config/simukraftextra/market_blacklist.json`

```json
{
  "restrictedItems": [
    "minecraft:bedrock",
    "minecraft:command_block",
    "minecraft:structure_block"
  ]
}
```

可通过 `/marketreload` 热重载。

### 4.2 全局开关

在 `com.sim.u.kraft.extra.Config` 中：
- `ENABLE_GLOBAL_MARKET`：全球市场开关
- `ENABLE_STOCK`：股票系统开关

---

## 5. 关键类和方法

### 5.1 `MarketService`
| 方法 | 作用 |
|------|------|
| `createListing(player, item, quantity, price)` | 上架普通挂单 |
| `createAuction(player, item, quantity, startPrice, minBidIncrement, endTime)` | 创建拍卖 |
| `createBuyOrder(player, item, quantity, price)` | 发布收购订单 |
| `buyItem(player, listingId, quantity)` | 购买物品 |
| `placeBid(player, listingId, bidAmount)` | 出价竞拍 |
| `delistItem(player, listingId)` | 下架 |
| `restockItem(player, listingId, quantity)` | 补货 |
| `addMessage(player, listingId, content, replyTo)` | 添加留言 |
| `checkExpiredAuctions(level)` | 检查到期拍卖并结算 |
| `searchItems(level, query)` | 搜索商品 |

### 5.2 `MarketItem`
| 方法 | 作用 |
|------|------|
| `withNewBid(bidderId, amount, bidTime)` | 返回新的出价记录副本 |
| `withNewMessage(message)` | 返回新的留言副本 |
| `priceForQuantity(qty)` | 计算指定数量总价 |
| `createStack(count)` | 创建指定数量的物品栈 |

### 5.3 `StockService`
| 方法 | 作用 |
|------|------|
| `initializeStocks(level)` | 初始化15只股票 |
| `updateDailyPrices(level)` | 每日价格更新 |
| `buyStock(player, symbol, quantity)` | 买入股票 |
| `sellStock(player, symbol, quantity)` | 卖出股票 |
| `calculatePositionProfit(stock, position)` | 计算持仓盈亏 |
| `getCurrentGameDay(level)` | 获取当前游戏日 |

---

## 6. 与主模组 SimuKraft 的交互

通过 `com.sim.u.kraft.feeding.SimuKraftCompat` 反射调用：

| 方法 | 用途 |
|------|------|
| `findPlayerCity(level, playerUuid)` | 查找玩家所在城市 |
| `getCityBalance(level, cityId)` | 获取城市余额 |
| `withdrawCityFunds(level, cityId, actor, amount, reason)` | 从城市扣款 |
| `depositCityFunds(level, cityId, actor, amount, reason)` | 存入城市 |
| `hasMemberPermission(level, cityId, playerId)` | 检查交易权限 |

---

## 7. 注意事项

1. **只处理主世界**：市场数据和股票数据只存储在主世界。

2. **城市资金交易**：所有交易通过城市金库，玩家必须加入城市才能使用市场/股票系统。

3. **拍卖结算时机**：拍卖到期后由 `AuctionTickHandler` 每 200 tick 检查一次，不是实时结算。

4. **待领取物品**：买家离线时的交易物品会存入 `PendingDeliveryHandler`，下次上线时发放。

5. **股票价格波动**：价格每日更新一次（游戏日），受市场指数影响，存在随机性。

6. **手续费**：股票交易收取 1% 手续费（买入加、卖出减）。

7. **违禁品**：黑名单中的物品无法上架或发布收购订单。

8. **日志记录**：所有交易都有详细日志，便于排查问题。

9. **线程安全**：市场操作使用 `synchronized(lock)` 保护，避免并发问题。

10. **下架限制**：拍卖已有出价后无法下架；收购订单下架时退回预扣款。

---

## 附：模块依赖关系

```
SimUKraftExtra (主类)
 ├── Config                                    # 全局配置开关
 ├── economy.market.MarketService              # 市场核心服务
 │     ├── MarketItem                           # 市场物品数据模型
 │     ├── MarketSavedData                      # 世界存储
 │     ├── MarketBlacklistConfig                # 违禁品配置
 │     ├── PendingDeliveryHandler               # 待领取物品处理
 │     ├── AuctionTickHandler                   # 拍卖到期检测
 │     └── feeding.SimuKraftCompat              # 反射主模组
 └── economy.stock.StockService                 # 股票核心服务
       ├── StockSavedData                        # 世界存储
       ├── StockPriceUpdateHandler               # 价格更新调度
       └── feeding.SimuKraftCompat               # 反射主模组
```