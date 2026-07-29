# Sim-U-Kraft-Extra 联动 New-Simukraft 玩法分析报告

## 概述
- **目标项目**: `simukraftextra-template-1.21.1`（拓展模组）
- **参考项目**: `New-Simukraft-1.21.1`（核心城市模组）
- **目的**: 分析两个项目之间的玩法联动可能性，找出可复用的接口和可扩展的功能

## 一、现有功能对比

### simukraftextra-template-1.21.1 当前功能
| 模块 | 功能描述 | 核心文件 |
|------|----------|----------|
| **喂食系统** | 批量喂食城市NPC、查看NPC状态、喂食单个NPC、传送NPC | FeedingScreen.java, FeedingService.java |
| **市场系统** | 全球市场、物品上架/购买/下架/补货、搜索、收购订单 | MarketScreen.java, MarketService.java |
| **交易系统** | 玩家间物品交易、验证码验证 | TradeScreen.java, TradeItemsRequestPacket.java |
| **转账系统** | 城市间资金转账、验证码验证 | TransferScreen.java, TransferMoneyRequestPacket.java |

### New-Simukraft-1.21.1 核心玩法
| 模块 | 核心服务 | 关键能力 |
|------|----------|----------|
| **城市系统** | CityManager, CityService | 城市创建、成员管理、资金系统、区块管理、POI系统 |
| **市民系统** | CitizenManager, CitizenService | NPC数据、饱食度、健康、幸福、技能、雇佣解雇 |
| **家庭系统** | FamilyManager | 婚姻、生育、成长、族谱、居住指数 |
| **建筑系统** | BuildingCatalog, PlacedBuildingService | 建筑预览、建造任务、材料消耗、拆除 |
| **商业系统** | CommercialControlBoxService, CommercialFoodMarketService | 商店交易、库存管理、自动补货、NPC买饭 |
| **工业系统** | IndustrialControlBoxService, IndustrialWorkService | 工业建筑、机器操作、资源生产 |
| **农业系统** | FarmlandFarmingService | 农田种植、作物管理 |
| **物流系统** | LogisticsManager, LogisticsWorkService | 物品运输、仓库管理、通道配置 |
| **经济系统** | EconomyService, FinanceLedgerService | 城市资金存取、财政流水记录 |
| **寻路系统** | CitizenNavigationService | NPC寻路、传送兜底、拥堵协调 |

## 二、联动机会分析

### 1. 喂食系统联动（高优先级）

**当前问题**: simukraftextra 的喂食系统使用 `SimuKraftCompat` 模拟调用主模组接口，但主模组已有完整的饱食度系统。

**联动方案**:
- **替换接口**: 使用主模组的 `CitizenFoodConsumptionService.applyFood()` 替代当前的自定义喂食逻辑
- **复用自喂食**: 利用 `CitizenSelfFeedingService` 的 NPC 自动买饭机制
- **扩展喂食站**: 将喂食站与商业系统的食物商店联动，NPC可从商店自动购买食物

**关键API**:
```
CitizenFoodConsumptionService.applyFood(level, entity, data, stack, properties)
CitizenSelfFeedingService.tick(level)
CommercialFoodMarketService.findFoodMarket(cityId)
```

**联动收益**:
- 统一饱食度管理，避免重复逻辑
- NPC 可以自动去商业店购买食物
- 喂食站可以补充商业系统覆盖不到的场景

---

### 2. 市场系统联动（高优先级）

**当前问题**: simukraftextra 的市场是独立的全球市场，主模组已有商业商店系统。

**联动方案**:
- **对接经济系统**: 使用 `EconomyService` 的资金存取接口替代当前的自定义资金逻辑
- **整合商业库存**: 将市场物品与商业建筑的库存联动
- **扩展收购订单**: 支持从工业/农业产出中自动填充收购订单

**关键API**:
```
EconomyService.getCityBalance(level, cityId)
EconomyService.depositCityFunds(level, cityId, player, amount, reason)
EconomyService.withdrawCityFunds(level, cityId, player, amount, reason)
CommercialStockService.getStock(boxId, item)
```

**联动收益**:
- 统一城市资金管理
- 市场交易自动记录财政流水
- 商业商店与全球市场互通

---

### 3. 交易系统联动（中优先级）

**当前问题**: simukraftextra 的玩家间交易是独立实现的。

**联动方案**:
- **整合商业交易**: 将玩家间交易与商业系统的 `CommercialTradeService` 统一
- **家庭转账**: 支持家庭成员间的便捷转账
- **城市共享资金**: 城市成员可共享使用城市资金进行交易

**关键API**:
```
CommercialTradeService.trade(player, offer)
FamilyManager.getFamily(citizenId)
CityService.hasPermission(player, cityId, permission)
```

**联动收益**:
- 统一交易界面和流程
- 支持家庭经济系统
- 增强城市成员协作

---

### 4. 新增玩法联动（中优先级）

#### 4.1 物流市场联动
- 将市场购买的物品自动通过物流系统分发到城市仓库
- 物流通道可以设置自动补货规则

#### 4.2 工业产出联动
- 工业建筑的产出可以自动上架到市场
- 市场收购订单可以驱动工业生产

#### 4.3 农业产出联动
- 农田产出自动上架到市场
- 支持农产品收购订单

#### 4.4 家庭经济联动
- 家庭成员共享资金池
- 支持家庭预算管理

---

### 5. 基础设施联动（低优先级）

#### 5.1 网络系统整合
- 使用主模组的 `ModNetwork` 统一注册网络包
- 复用现有的客户端-服务端通信框架

#### 5.2 数据存储整合
- 使用主模组的 SQLite 存储系统
- 统一数据持久化策略

#### 5.3 UI 框架统一
- 使用主模组的 `SimuKraftWindowFrame` 和 `SimuKraftFlexLayout`
- 统一 UI 风格和交互体验

## 三、技术对接方案

### 依赖关系
需要在 simukraftextra 的 `build.gradle` 中添加对 New-Simukraft 的依赖：

```groovy
dependencies {
    implementation project(':simukraft')
    // 或使用 CurseMaven 依赖
}
```

### 包路径调整
将拓展模组的包名从 `com.sim.u.kraft.extra` 调整为与主模组一致的风格：
```
common.cn.kafei.simukraft.extra.feeding
common.cn.kafei.simukraft.extra.market
common.cn.kafei.simukraft.extra.network
```

### 接口适配层
创建统一的适配层，兼容旧版接口和新版接口：

```java
// ExtraCompat.java - 统一适配层
public final class ExtraCompat {
    // 城市相关
    public static Optional<CityData> findPlayerCity(ServerLevel level, UUID playerId) {
        return CityManager.get(level).findPlayerCity(playerId);
    }
    
    // 经济相关
    public static double getCityBalance(ServerLevel level, UUID cityId) {
        return EconomyService.getCityBalance(level, cityId);
    }
    
    // 市民相关
    public static Collection<CitizenData> getCityCitizens(ServerLevel level, UUID cityId) {
        return CitizenManager.get(level).getCitizensByCity(cityId);
    }
}
```

## 四、推荐实施路径

### Phase 1: 基础设施对接（1-2天）
1. 调整包路径
2. 添加主模组依赖
3. 创建适配层 `ExtraCompat`
4. 整合网络注册

### Phase 2: 喂食系统重构（2-3天）
1. 替换喂食逻辑为 `CitizenFoodConsumptionService`
2. 整合 `CitizenSelfFeedingService`
3. 优化喂食站 UI

### Phase 3: 市场系统重构（3-4天）
1. 替换资金逻辑为 `EconomyService`
2. 整合商业库存系统
3. 扩展收购订单功能

### Phase 4: 新增玩法开发（3-5天）
1. 物流市场联动
2. 工业产出联动
3. 家庭经济联动

## 五、风险评估

| 风险 | 影响 | 缓解措施 |
|------|------|----------|
| 主模组 API 变更 | 拓展模组可能需要同步更新 | 使用适配层隔离依赖 |
| 数据迁移 | 旧版存档数据可能丢失 | 保留旧版接口兼容 |
| 性能影响 | 市场和物流联动可能增加服务器负担 | 使用异步处理和缓存 |
| 多人兼容性 | 市场交易可能产生并发问题 | 使用事务和锁机制 |

## 六、结论

New-Simukraft-1.21.1 提供了完整的城市模拟基础设施，simukraftextra 可以通过以下方式联动：

1. **复用已有系统**: 喂食、经济、商业系统已有成熟实现，应优先对接而非重复造轮子
2. **扩展玩法边界**: 在主模组基础上增加全球市场、玩家交易等跨城市功能
3. **统一技术栈**: 对齐包结构、网络框架、数据存储，降低维护成本

最优先的联动是 **喂食系统** 和 **市场系统**，这两个模块与主模组的市民系统和经济系统直接相关，联动后可以显著增强游戏体验。