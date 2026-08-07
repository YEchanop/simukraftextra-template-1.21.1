# 市民自动喂食模块（citizen_autofeed）

> 本文档涵盖模块概述、文件列表、核心流程、配置项、关键类与方法、调度机制及注意事项。

---

## 1. 模块概述

`citizen_autofeed` 模块负责**自动检测 SimuKraft 市民的饥饿值，当饥饿值低于阈值时，从商店系统中自动购买食物并喂食市民，费用从城市金库扣除**。

模块特性：
- **独立配置文件**：使用 `citizen_autofeed.json` 配置文件，支持运行时修改（无需重启）。
- **优先使用配置食物列表**：优先从配置的食物列表中寻找最便宜的食物；若配置列表中无可用食物，则从商店所有物品中自动筛选食物。
- **城市资金扣费**：购买食物通过 `withdrawCityFunds` 从城市金库扣款。
- **花费上限控制**：通过 `maxFoodCostPerCitizen` 限制每个市民每次喂食的最大花费。
- **双调度模式**：既可由独立的 `CitizenAutoFeedTickHandler` 监听 tick 事件，也可由统一的 `ScheduleManager` 调度。

---

## 2. 文件列表

模块目录 `src/main/java/com/sim/u/kraft/citizen_autofeed/` 下共 3 个 Java 文件：

| 文件路径 | 作用 |
|---|---|
| `CitizenAutoFeedService.java` | 市民自动喂食核心服务。遍历所有城市的所有市民，检查饥饿值，从商店购买食物并喂食。 |
| `CitizenAutoFeedConfig.java` | 喂食配置管理。独立 JSON 配置文件，支持运行时修改。 |
| `CitizenAutoFeedTickHandler.java` | Tick 事件处理器。每 200 tick（约 10 秒）触发一次喂食检测。**当前已被 ScheduleManager 替代，但保留作为备用**。 |

---

## 3. 核心流程 —— 市民自动喂食完整流程

### 3.1 调度触发
- **ScheduleManager 模式**（推荐）：每 1.5 游戏日（36000 tick ≈ 30 分钟）执行一次 `CitizenAutoFeedService.feedCitizens(overworld)`。
- **TickHandler 模式**（备用）：每 200 tick（约 10 秒）触发一次检测。

### 3.2 配置检查
- 检查 `CitizenAutoFeedConfig.isEnabled()` 是否启用。
- 检查 `SimuKraftCompat.isSimuKraftLoaded()` 是否加载了主模组。

### 3.3 商店物品加载
- 优先从配置的商店名（`config.getShopName()`，默认 `"default"`）加载物品。
- 若该商店为空，回退到 `"default"` 商店。
- 若所有商店都为空，直接返回。

### 3.4 获取所有市民
采用三级 fallback 策略获取城市列表及市民：
1. **方法1**：通过 `CityManager.getCities(ServerLevel)` 获取所有城市，再逐个调 `SimuKraftCompat.listCitizensByCity(level, cityId)` 获取市民。
2. **方法2**：通过 `CityService.getAllCities(ServerLevel)` 获取所有城市。
3. **方法3**：遍历在线玩家，调 `SimuKraftCompat.findPlayerCity(level, playerUUID)` 找到玩家所在城市。

### 3.5 单个市民喂食 `feedCitizen`
对每个市民执行以下步骤：

1. **查找市民实体**：调 `SimuKraftCompat.findCitizenEntity(level, citizen.uuid())`，找不到则跳过。
2. **检查饥饿值**：调 `SimuKraftCompat.getHungerValue(citizenEntity)`，若 >= 阈值（默认 15.0）则跳过。
3. **检查城市余额**：调 `SimuKraftCompat.getCityBalance(level, citizen.cityId())`，余额 <= 0 则跳过。
4. **选择食物**：
   - 优先从配置的食物列表（`config.getFoodItems()`）中找最便宜的食物。
   - 若配置列表中无可用食物，从商店所有物品中自动筛选（`findCheapestFoodFromAll`：检查 `ItemStack.getFoodProperties() != null`）。
5. **计算购买数量**：
   - 计算饥饿缺口：`hungerNeeded = 20.0 - currentHunger`
   - 计算所需数量：`quantity = ceil(hungerNeeded / nutrition)`，其中 `nutrition` 是食物的营养值。
   - 限制数量：`min(quantity, maxBuyQuantity, 10)`，最多买 10 个。
6. **检查花费上限**：若总花费 > `maxFoodCostPerCitizen`（默认 5.0），按上限重新计算数量。
7. **检查城市资金**：若总花费 > 城市余额，按余额重新计算数量。
8. **扣款**：调 `SimuKraftCompat.withdrawCityFunds(level, cityId, mayorPlayer, totalCost, "市民自动进食")`。
9. **喂食**：调 `eatFood(level, citizenEntity, foodStack)`：
   - 计算恢复的饥饿值：`hungerRecovered = nutrition * count`
   - 设置新饥饿值：`min(currentHunger + hungerRecovered, 20.0)`
   - 调 `SimuKraftCompat.setHungerAndSync(level, citizenEntity, newHunger)` 同步到客户端。
10. **广播消息**：在聊天栏广播 `[市民自动进食] 市民名 在商店购买了 N 个食物名，城市支出 X 金币`。

---

## 4. 配置项

配置文件位于 `./config/simukraftextra/citizen_autofeed.json`，使用 Gson 序列化。

| 配置键 | 类型 | 默认值 | 说明 |
|---|---|---|---|
| `enabled` | Boolean | `true` | 是否启用自动喂食 |
| `shopName` | String | `"default"` | 购买食物的商店名称 |
| `foodItems` | List\<String\> | 见下方 | 优先购买的食物列表（itemKey） |
| `hungerThreshold` | Double | `15.0` | 饥饿值阈值（低于此值才喂食，满值为 20.0） |
| `maxFoodCostPerCitizen` | Double | `5.0` | 每个市民每次最大食物花费（已生效） |

默认食物列表（15种，均为 1.21.1 有效物品ID）：
```json
[
  "minecraft:bread",
  "minecraft:cooked_beef",
  "minecraft:cooked_porkchop",
  "minecraft:cooked_chicken",
  "minecraft:cooked_mutton",
  "minecraft:cooked_rabbit",
  "minecraft:cooked_cod",
  "minecraft:cooked_salmon",
  "minecraft:golden_carrot",
  "minecraft:apple",
  "minecraft:carrot",
  "minecraft:potato",
  "minecraft:baked_potato",
  "minecraft:beetroot",
  "minecraft:cookie"
]
```

配置修改后自动保存（每个 setter 方法都调用了 `save()`）。

---

## 5. 关键类和方法

### 5.1 `CitizenAutoFeedService`
| 方法 | 作用 |
|---|---|
| `feedCitizens(ServerLevel level)` | 入口。加载配置 → 加载商店 → 获取所有市民 → 逐个喂食。 |
| `getAllCitizens(ServerLevel level)` | 三级 fallback 获取所有城市和市民列表。 |
| `feedCitizen(level, citizen, shopItems, config)` | 单个市民喂食逻辑：检查饥饿 → 选择食物 → 限制花费 → 扣款 → 喂食 → 广播。 |
| `findCheapestFood(shopItems, foodItemKeys)` | 从配置的食物列表中找最便宜的食物。 |
| `findCheapestFoodFromAll(shopItems)` | 从商店所有物品中自动筛选食物（`getFoodProperties() != null`），找最便宜的。 |
| `calculateNeededQuantity(hungerNeeded, foodItem)` | 根据饥饿缺口和食物营养值计算需要购买的数量。 |
| `eatFood(level, citizenEntity, foodStack)` | 执行喂食：计算恢复饥饿值 → 调 `setHungerAndSync` 同步。 |
| `getItemDisplayName(shopItem)` | 获取食物的显示名称。 |
| `broadcastToAllPlayers(level, message)` | 广播消息到所有在线玩家。 |

### 5.2 `CitizenAutoFeedConfig`
| 方法 | 作用 |
|---|---|
| `getInstance()` | 单例获取配置（懒加载，首次调用时从文件读取）。 |
| `load()` | 从 JSON 文件加载配置，不存在则创建默认。 |
| `save()` | 保存配置到 JSON 文件。 |
| `isEnabled()` / `setEnabled()` | 启用/禁用开关。 |
| `getShopName()` / `setShopName()` | 商店名称。 |
| `getFoodItems()` / `setFoodItems()` | 食物列表。 |
| `getHungerThreshold()` / `setHungerThreshold()` | 饥饿阈值。 |
| `getMaxFoodCostPerCitizen()` / `setMaxFoodCostPerCitizen()` | 每人最大花费。 |

### 5.3 `CitizenAutoFeedTickHandler`
| 方法 | 作用 |
|---|---|
| `onServerTick(ServerTickEvent.Post event)` | 每 200 tick 触发一次 `feedCitizens`。 |

---

## 6. 与主模组 SimuKraft 的交互

通过 `com.sim.u.kraft.feeding.SimuKraftCompat` 调用主模组 API：

| 方法 | 用途 |
|---|---|
| `isSimuKraftLoaded()` | 检查主模组是否加载 |
| `listCitizensByCity(level, cityId)` | 获取城市中所有市民信息 |
| `findCitizenEntity(level, citizenUuid)` | 查找市民的 Mob 实体 |
| `getHungerValue(citizenEntity)` | 获取市民饥饿值 |
| `setHungerAndSync(level, citizenEntity, newValue)` | 设置饥饿值并同步到客户端 |
| `getCityBalance(level, cityId)` | 获取城市余额 |
| `withdrawCityFunds(level, cityId, actor, amount, reason)` | 从城市金库扣款 |
| `findPlayerCity(level, playerUuid)` | 查找玩家所在城市 |
| `getCityOwnerId(level, cityId)` | 获取城市市长（所有者）UUID |

---

## 7. 调度机制

### 7.1 ScheduleManager 模式（推荐）
- 调度间隔：1.5 游戏日（36000 tick ≈ 30 分钟）
- 由 `ScheduleManager.onServerTick` 调用 `CitizenAutoFeedService.feedCitizens(overworld)`
- 启用条件：`Config.ENABLE_CITIZEN_AUTOFEED` 为 `true`

### 7.2 TickHandler 模式（备用）
- 调度间隔：200 tick（约 10 秒）
- 直接订阅 `ServerTickEvent.Post`
- 当前已不再注册到事件总线，仅作为备用代码保留

---

## 8. 注意事项

1. **只处理主世界**：`feedCitizens` 只接收 `overworld` 参数，下界/末地的市民不会被喂食。

2. **食物选择策略**：优先从配置的食物列表中找最便宜的；若配置列表中无可用食物，则从商店所有物品中自动筛选（通过 `getFoodProperties()` 判断是否为食物）。建议在配置中明确指定食物列表，避免购买昂贵的食物。

3. **城市资金扣费**：购买食物从城市金库扣款，需要找到市长（`cityOwnerId`）作为 `actor`。若市长不在线，使用任意在线玩家作为 `actor`。若所有玩家都不在线，`actor` 为 `null`，扣款可能失败。

4. **购买数量限制**：每次最多购买 10 个食物，且受 `maxBuyQuantity`、`maxFoodCostPerCitizen` 和城市余额三重限制。

5. **饥饿值同步**：喂食后通过 `SimuKraftCompat.setHungerAndSync` 同步饥饿值到客户端，确保市民状态栏立即更新。

6. **配置文件独立**：本模块使用独立的 JSON 配置文件（`citizen_autofeed.json`），不与 NeoForge 的 `ModConfigSpec` 共用。修改后自动保存，无需重启游戏。

7. **`maxFoodCostPerCitizen` 已生效**：配置中定义了 `maxFoodCostPerCitizen`（默认 5.0），在购买数量计算后、城市余额检查前生效。若总花费超过此上限，会按上限重新计算购买数量。

8. **日志量较大**：`CitizenAutoFeedService` 在 INFO 级别打印了大量调试信息（每个市民的饥饿值、城市余额、购买结果等）。生产环境若日志过大，可考虑调整日志级别。

9. **`CitizenAutoFeedTickHandler` 已弃用**：当前调度由 `ScheduleManager` 统一管理，TickHandler 仅作为备用代码保留。若需启用，需在 `SimUKraftExtra` 中注册到事件总线。

10. **`CitizenAutoFeedConfig` 的 `save()` 调用频率**：每个 setter 方法都调用了 `save()`，频繁修改配置会导致频繁磁盘写入。建议批量修改时手动调用 `save()`。

11. **无距离限制，依赖区块加载**：`findCitizenEntity` 通过 `level.getEntity(citizenId)` 按UUID直接查找（O(1)索引查询），不涉及距离计算。只要市民实体在主世界已加载的区块中，就能找到并喂食。若市民所在区块未加载（玩家远离），`findCitizenEntity` 返回 `null`，该市民会被跳过。下界/末地的市民不会被处理（代码只传入 `overworld`）。

---

## 附：模块依赖关系

```
SimUKraftExtra (主类)
 ├── Config                                    # 全局配置开关 (ENABLE_CITIZEN_AUTOFEED)
 ├── scheduler.ScheduleManager                 # 统一调度
 │     └── CitizenAutoFeedService.feedCitizens()
 ├── citizen_autofeed.CitizenAutoFeedService   # 喂食核心服务
 │
 │     ├── CitizenAutoFeedConfig                # 独立配置文件
 │     ├── shop.ShopService / ShopItem          # 商店购买
 │     └── feeding.SimuKraftCompat              # 主模组兼容层
 └── citizen_autofeed.CitizenAutoFeedTickHandler  # (备用) Tick 事件处理器
```
