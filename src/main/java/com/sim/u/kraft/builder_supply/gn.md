# 建造材料自动供应模块（builder_supply）

> 本文档由源码分析自动生成，涵盖模块概述、文件列表、核心流程、配置项、关键类与方法、反射机制、调度系统、指令系统及注意事项。

---

## 1. 模块概述

`builder_supply` 模块是 SimUKraftExtra（SimuKraft 附属模组）的核心子模块之一，目的是**在 SimuKraft 主模组的市民（Builder/建造者）执行建造任务时，自动检测其相邻容器（箱子）中的材料缺口，并从附属模组自带的「商店系统」中按城市资金自动补购材料，放入建造点相邻容器**，从而避免建造过程中因材料短缺而卡进度。

模块特性：
- **不修改主模组代码**：完全通过 Java 反射调用 SimuKraft 的 `BuilderConstructionService`、`WorkMaterialPolicy`、`WorkContainerService` 等内部 API。
- **零长驻 tick 开销**：不再自行监听 `ServerTickEvent`，而是由统一的 `ScheduleManager` 按需调度（有活跃任务时才执行）。
- **精确材料计算**：通过反射读取 `TaskRuntime`、`CachedStructure.blocks()`、`WorkMaterialPolicy.requestForBlock()`，按未建造的方块逐块累加材料需求。
- **材料需求缓存**：首次计算后缓存总需求，后续只计算已完成部分，大幅降低反射开销。
- **城市资金扣费**：购买通过 `withdrawCityFunds(...)` 从城市金库扣款，并广播结算消息。
- **批量扣款优化**：按城市汇总所有待购物品，一次性扣款（减少 SQLite 写入次数），再统一发放物品。

---

## 2. 文件列表

模块目录 `src/main/java/com/sim/u/kraft/builder_supply/` 下共 4 个 Java 文件：

| 文件路径 | 作用 |
|---|---|
| `BuilderSupplyTickHandler.java` | 建造材料供应主处理器。被 `ScheduleManager` 调度，每次调用 `runOnce(MinecraftServer)` 执行一轮完整扫描：加载商店 → 反射获取活跃建造任务 → 比对相邻容器库存 → 商店购买 → 放入相邻容器 → 刷新主模组材料缓存。**包含城市级批量扣款优化**。 |
| `BuilderMaterialSupplyService.java` | 建造材料供应的静态工具服务。提供单点 `supplyMaterial(...)` API，先从附近箱子取，不足再从商店购买；并包含 `scanChestMaterials(...)`、`SupplyResult` 内部类。**目前未被主流程调用，留作外部调用入口**。 |
| `BuildingNodeType.java` | 建筑节点类型枚举（`DIRECT_GIVE`/`RESIDENTIAL`/`INDUSTRY`/`COMMERCIAL`/`PUBLIC`/`OTHER`），含 `id`/`displayName` 字段与 `fromId(String)` 解析方法。**当前模块主流程未直接引用，作为分类预留**。 |
| `commands/BuilderSupplyCommand.java` | 玩家指令 `/buildersupply` 的注册与处理类，提供 `now`（立即补购）和 `status`（查看活跃任务）两个子命令。 |

---

## 3. 核心流程 —— 材料自动补购完整流程

整个流程由 `ScheduleManager.onServerTick` 触发 `BuilderSupplyTickHandler.runOnce(server)` 完成，步骤如下：

### 3.1 调度触发
- `ScheduleManager` 每 200 tick（约 10 秒）轻量检测一次是否存在活跃建造任务（调用 `SimuKraftCompat.getActiveBuildTasks(overworld, shopItems)`）。
- 一旦检测到新任务（从无到有），立即触发补购；之后每隔 1200 tick（约 60 秒，即 0.05 游戏日）补购一次，直到任务全部结束。
- 无活跃任务时不执行任何扫描，零 tick 开销。
- 商店物品缓存有效期 12000 tick（约 10 分钟），减少磁盘 IO。

### 3.2 商店物品加载
`runOnce` 首先调用 `ShopConfig.loadShop("default")` 加载默认商店，过滤出 `buyPrice() > 0`（可购买）的物品，构建：
- `shopItemMap: Map<String, ShopItem>` —— itemKey → ShopItem
- `shopItemSet: Set<Item>` —— 用于反射层快速判断商店是否上架某物品

若商店为空，记录警告并返回。

### 3.3 维度筛选
只处理主世界（`minecraft:overworld`），其他维度跳过。

### 3.4 反射获取活跃建造任务
对每个 `ServerLevel` 调用 `SimuKraftCompat.getActiveBuildTasks(level, shopItemSet)`：
1. **走「精确模式」**（`getActiveBuildTasksPrecise`）：通过反射访问 `BuilderConstructionService.LEVEL_RUNTIMES` → `LevelRuntime.tasksByCitizen` → `TaskRuntime.task`，逐任务读取 `buildBoxPos`/`cityId`/`currentBlockIndex`/`status`。
2. **过滤暂停/已完成状态**：`PAUSED_OFFLINE`/`PAUSED_RESTING`/`INTERRUPTED`/`COMPLETED` 跳过。
3. **逐块计算剩余材料**（带缓存）：
   - 首次：遍历 `CachedStructure.blocks()` 所有方块，对每个方块调 `WorkMaterialPolicy.requestForBlock(state)` 获取可接受物品集合，**优先选择商店中已上架的物品**，累加到 `Map<Item, Integer>` 并缓存。
   - 后续：检查建筑总方块数是否变化，若不变则直接用缓存结果；否则从总需求中减去已完成部分。
   - 缓存有效期 10 分钟。
4. **空气方块过滤**：`minecraft:air`/`cave_air`/`void_air` 被过滤，不会购买。

### 3.5 城市级批量扣款 + 发放
采用 `CityPendingBuy` 结构按城市汇总所有待购买物品：
1. **收集阶段**：遍历每个任务，计算材料缺口，汇总到 `cityBuysMap: Map<UUID, List<CityPendingBuy>>`。
2. **扣款阶段**：每个城市只调用一次 `withdrawCityFunds`（减少 SQLite 写入），扣除该城市所有材料的总花费。
3. **发放阶段**：扣款成功后，遍历该城市的所有 `CityPendingBuy`，调用 `placeInNearbyChest` 放入六面相邻容器。
4. **缓存刷新**：所有物品放完后，按建造盒去重，统一调用 `markMaterialCacheDirty`（减少多次反射遍历）。

### 3.6 放入相邻容器 `placeInNearbyChest`
- 使用 `getAdjacentContainers` 取六面容器（与主模组 `WorkContainerService.adjacentContainers` 一致）。
- 遍历容器槽位：
  - 先尝试合并到已有的同类物品（堆叠到 `maxStackSize`）。
  - 再放入空格子（支持超过 64 个物品的拆分放置）。
- 放置成功后日志记录，容器满时警告剩余未放置数量。

### 3.7 广播结算
若 `totalCost > 0`，通过 `server.getPlayerList().broadcastSystemMessage(...)` 广播翻译键 `message.simukraftextra.builder_supply.broadcast`（参数：购买种类数、总花费）。

### 3.8 未满足材料提醒
若有材料未买齐（商店未上架或资金不足），在聊天栏广播提醒玩家，并提示可使用 `/buildersupply` 手动补购。

---

## 4. 配置项

配置定义于 `com.sim.u.kraft.extra.Config`，均在 `features.shop` 段下：

| 配置键 | 类型 | 默认值 | 范围 | 说明 |
|---|---|---|---|---|
| `enable` (商店系统) | Boolean | `true` | — | 商店系统总开关，关闭后建造供应也无法工作。 |
| `enableEdit` | Boolean | `true` | — | 商店编辑模式开关。 |
| `enableBuilderSupply` | Boolean | `true` | — | **建造材料自动供应总开关**。 |
| `scanInterval` | Int | `100` | 20~1200 | 扫描间隔（tick）。> 注意：当前 `ScheduleManager` 实际使用硬编码的 `BUILD_SUPPLY_INTERVAL = 1200`，未读取此配置，属历史遗留。 |
| `chestRadius` | Int | `4` | 1~10 | 建造点附近箱子搜索半径（格）。> 注意：`BuilderSupplyTickHandler` 实际使用 `SimuKraftCompat.getAdjacentContainers`（六面紧贴），未读取此半径；`BuilderMaterialSupplyService` 中默认 `DEFAULT_SEARCH_RADIUS = 3`。该配置主要影响未被主流程调用的服务方法。 |

启用条件：`Config.ENABLE_SHOP_SYSTEM.get() && Config.ENABLE_BUILDER_SUPPLY.get()` 同时为 `true`，`ScheduleManager` 才会注册并调度本模块。

---

## 5. 关键类和方法

### 5.1 `BuilderSupplyTickHandler`
| 方法 | 作用 |
|---|---|
| `runOnce(MinecraftServer server)` | 入口。加载商店、遍历主世界维度、调 `scanLevelWithTasks`、广播结算。 |
| `runWithCachedData(server, shopItemMap, shopItemSet, cachedTasks)` | 缓存模式执行，避免重复加载和反射遍历。 |
| `scanLevelWithTasks(level, shopItemMap, shopItemSet, cachedTasks, ...)` | 使用缓存的任务数据扫描维度，按城市收集待购买物品，批量扣款后发放。 |
| `collectTaskBuys(level, buildPos, required, cityId, shopItemMap, cityBuysMap, missingMaterials)` | 收集单个任务的待购买物品，汇总到城市级别。 |
| `processCityBatchBuys(level, cityId, allBuys, totalCost, itemsBought, missingMaterials)` | 城市级批量扣款 + 发放物品。一次性扣款（减少 SQLite 写入），统一刷新缓存。 |
| `scanChestMaterials(level, center)` | 静态方法。用 `getAdjacentContainers` 取六面容器，统计每种 `Item` 的数量。 |
| `placeInNearbyChest(level, center, stack)` | 静态方法。将物品放入六面相邻容器，支持超过 64 个物品的拆分放置。 |

### 5.2 `CityPendingBuy`（内部类）
城市级待购买记录，用于批量扣款优化：
| 字段 | 类型 | 说明 |
|---|---|---|
| `buildPos` | `BlockPos` | 建造点位置 |
| `item` | `Item` | 物品类型 |
| `itemKey` | `String` | 物品键（如 `minecraft:oak_planks`） |
| `shopItem` | `ShopItem` | 商店物品记录 |
| `quantity` | `int` | 购买数量 |
| `cost` | `double` | 花费 |

### 5.3 `BuilderMaterialSupplyService`
工具类（构造私有），提供外部可调用的单点 API。

| 方法 | 作用 |
|---|---|
| `supplyMaterial(level, pos, item, qty, actor, shopName)` | 重载方法，默认半径 3。先 `takeFromNearbyChests` 取，不足 `buyFromShop` 购买，返回 `SupplyResult`。 |
| `takeFromNearbyChests(level, center, item, quantity, radius)` | 从半径内容器取走指定物品。 |
| `findNearbyContainers(level, center, radius)` | 用 `BlockPos.betweenClosed` 立方体扫描容器。 |
| `buyFromShop(level, item, quantity, actor, shopName)` | 按 `itemKey` 在商店中查找并调 `ShopService.buyItem(actor, shopItem, quantity)`。**注意：要求 `actor` 非 null**。 |
| `scanChestMaterials(level, center, radius)` | 扫描半径内容器并返回 `Map<Item, Integer>`。 |
| 内部类 `SupplyResult` | 封装 `success`/`providedFromChest`/`providedFromShop`/`totalCost`/`errorMessage`。 |

### 5.4 `BuildingNodeType`
枚举类型，6 个常量：`DIRECT_GIVE`/`RESIDENTIAL`/`INDUSTRY`/`COMMERCIAL`/`PUBLIC`/`OTHER`。
- 构造 `(id, displayName)`
- `id()` / `displayName()` / `fromId(String)`（忽略大小写匹配，未匹配返回 `OTHER`）。

### 5.5 `BuilderSupplyCommand`
| 方法 | 作用 |
|---|---|
| `register(dispatcher)` | 注册 `/buildersupply` 指令，要求 `ENABLE_SHOP_SYSTEM && ENABLE_BUILDER_SUPPLY`。 |
| `supplyNow(context)` | 子命令 `now`：新建 `BuilderSupplyTickHandler` 并调 `runOnce(player.getServer())`。 |
| `showStatus(context)` | 子命令 `status`：列出当前活跃任务的 pos/cityId/材料种类与总数。 |

---

## 6. 反射机制 —— 与主模组 SimuKraft 的交互

所有反射集中在 `com.sim.u.kraft.feeding.SimuKraftCompat`（虽在 `feeding` 包，但被 builder_supply 重度使用）。`init()` 在首次调用时一次性加载所有反射句柄，`simuKraftLoaded` 标记是否成功。

### 6.1 反射的主模组类
- `common.cn.kafei.simukraft.building.BuilderConstructionService`
- `common.cn.kafei.simukraft.building.BuilderConstructionService$LevelRuntime`
- `common.cn.kafei.simukraft.building.BuilderConstructionService$TaskRuntime`
- `common.cn.kafei.simukraft.building.BuilderConstructionService$CachedStructure`
- `common.cn.kafei.simukraft.building.BuildingTaskData`
- `common.cn.kafei.simukraft.building.BuildingBlockData`
- `common.cn.kafei.simukraft.material.WorkMaterialPolicy`
- `common.cn.kafei.simukraft.material.WorkMaterialRequest`
- `common.cn.kafei.simukraft.material.WorkContainerService`
- `common.cn.kafei.simukraft.city.CityService` / `CityData`
- `common.cn.kafei.simukraft.citizen.CitizenService` / `CitizenData` / `CitizenManager`
- `common.cn.kafei.simukraft.job.CityJobType` / `CitizenEmploymentService`
- `common.cn.kafei.simukraft.economy.EconomyService`
- `common.cn.kafei.simukraft.building.PlacedBuildingService` / `PlacedBuildingRecord`
- `common.cn.kafei.simukraft.industrial.IndustrialDefinitionLoader` / `IndustrialControlBoxService` / `IndustrialDefinition`
- `common.cn.kafei.simukraft.city.poi.CityPoiManager` / `CityPoiData`

### 6.2 关键反射句柄（builder_supply 相关）
| 句柄 | 用途 |
|---|---|
| `builderConstructionServiceLevelRuntimesField` = `LEVEL_RUNTIMES` | 静态字段，`Map<ResourceKey<Level>, LevelRuntime>` |
| `builderConstructionServiceRuntimeMethod` = `runtime(ServerLevel)` | 直接获取当前维度的 `LevelRuntime` |
| `levelRuntimeTasksByCitizenField` = `tasksByCitizen` | `Map<UUID, TaskRuntime>` |
| `taskRuntimeTaskField` = `task` | 取 `BuildingTaskData` |
| `taskRuntimeMissingMaterialNameField` = `missingMaterialName` | 调试用，记录当前缺少的材料名 |
| `builderConstructionServiceResolveCachedMethod` = `resolveCached(task)` | 解析缓存的建筑结构 |
| `cachedStructureBlocksMethod` = `blocks()` | 取所有方块数据集合 |
| `buildingBlockDataStateMethod` = `state()` | 取方块的 `BlockState` |
| `workMaterialPolicyRequestForBlockMethod` = `requestForBlock(BlockState)` | 查询该方块的材料请求 |
| `workMaterialRequestAcceptedItemsMethod` = `acceptedItems()` | 可接受物品集合 |
| `workMaterialRequestIsEmptyMethod` = `isEmpty()` | 是否无需材料 |
| `workContainerServiceAdjacentContainersMethod` = `adjacentContainers(level, pos)` | 六面相邻容器列表 |
| `buildingTaskDataPosField` / `buildingId` / `cityId` | 兜底模式字段反射 |
| `buildingTaskDataGetMaterialsMethod` | 兜底模式材料方法反射 |

### 6.3 材料需求缓存机制
为避免每次检测都遍历整个 .nbt 建筑的所有方块，实现了三级缓存：
- **缓存字段**：`ConcurrentMap<BlockPos, CachedMaterialData> materialCache`
- **缓存有效期**：12000 tick（约 10 分钟）
- **缓存命中条件**：建筑总方块数不变
- **缓存数据**：`Map<Item, Integer> totalMaterials`（完整总需求）+ `int totalBlocks`（用于验证）
- **增量计算**：缓存命中时，从总需求中减去已完成部分

### 6.4 反射容错
- `init()` 中大量 `try/catch`，每个类/方法独立加载，缺失时仅记录 `debug`/`warn`，不影响其他功能。
- `getActiveBuildTasks` 采用**精确模式**，不再有兜底扫描（已移除，避免遍历所有城市所有市民）。
- `getAdjacentContainers` 在反射方法缺失时，自动 fallback 为手动遍历 `Direction.values()` 六面。
- `calculateRemainingMaterials` 在 `blocks()` 访问失败时，尝试 `MethodHandles.privateLookupIn` 重新打开方法句柄。
- 反射字段全部 `setAccessible(true)`。

### 6.5 缓存刷新
`markMaterialCacheDirty(level, buildBoxPos)`：遍历 `LEVEL_RUNTIMES` → `tasksByCitizen` → `TaskRuntime.task`，匹配 `buildBoxPos` 后调用 `materialCache.markDirty()`，让主模组的 `WorkMaterialCache` 重新扫描容器，从而让建造者立刻「看到」新放入的材料。

---

## 7. 调度系统 —— ScheduleManager 工作方式

`com.sim.u.kraft.extra.scheduler.ScheduleManager` 是统一的轻量级调度器，订阅 `ServerTickEvent.Post`。

### 7.1 常量
- `TICKS_PER_DAY = 24000`（Minecraft 1 游戏日）
- `FEED_INTERVAL = 24000 * 1.5 = 36000` tick（自动喂食间隔）
- `BUILD_SUPPLY_INTERVAL = 24000 / 20 = 1200` tick（≈60 秒，建造补购间隔）
- `TASK_CHECK_INTERVAL = 200` tick（≈10 秒，活跃任务检测间隔）
- `SHOP_CACHE_TTL = 12000` tick（≈10 分钟，商店缓存有效期）

### 7.2 状态字段
- `lastFeedTick` / `lastTaskCheckTick` / `lastBuildSupplyTick` —— 上次执行时间戳
- `feedRunning` / `buildSupplyRunning` —— 重入保护
- `hasActiveBuildTasks` —— 当前是否有活跃任务
- `cachedShopItemSet` —— 缓存的商店物品，供任务检测使用
- `shopCacheTick` —— 商店缓存更新时间戳

### 7.3 调度逻辑（每 tick）
1. **自动喂食**：`ENABLE_CITIZEN_AUTOFEED` 开启且间隔到点 → 调 `CitizenAutoFeedService.feedCitizens(overworld)`。
2. **建造供应任务检测**（仅当 `ENABLE_SHOP_SYSTEM && ENABLE_BUILDER_SUPPLY`）：
   - 每 200 tick 检查 `cachedShopItemSet` 是否过期（超过 10 分钟），过期则重新加载。
   - 调 `getActiveBuildTasks(overworld, cachedShopItemSet)` 检测活跃任务。
   - 若从无任务变为有任务：将 `lastBuildSupplyTick` 强制置为 `currentTick - BUILD_SUPPLY_INTERVAL`，使下一节立即触发补购。
   - 若从有任务变为无任务：记录日志，停止补购。
3. **建造补购执行**：`hasActiveBuildTasks && !buildSupplyRunning && 间隔到点` → 调 `builderSupplyHandler.runOnce(server)`。

### 7.4 注册时机
`SimUKraftExtra.onCommonSetup` 中，若 `ENABLE_CITIZEN_AUTOFEED` 或 `(ENABLE_SHOP_SYSTEM && ENABLE_BUILDER_SUPPLY)` 任一为真，则 `NeoForge.EVENT_BUS.register(new ScheduleManager())`。

---

## 8. 指令系统 —— BuilderSupplyCommand 用法

注册于 `SimUKraftExtra.onRegisterCommands`，仅当 `ENABLE_SHOP_SYSTEM && ENABLE_BUILDER_SUPPLY` 时注册。

### 8.1 指令树
```
/buildersupply                # 等同于 /buildersupply now
    now                       # 立即对所有活跃建造任务执行一次补购
    status                    # 显示当前所有活跃建造任务的状态
```

### 8.2 子命令说明
- `now` (`supplyNow`)：
  - 必须由玩家执行（`context.getSource().getPlayer()` 非 null）。
  - 先调 `SimuKraftCompat.getActiveBuildTasks(player.serverLevel())`，为空则回 `command.simukraftextra.builder_supply.no_tasks`。
  - 否则发 `starting` 消息（含任务数），新建 `BuilderSupplyTickHandler` 调 `runOnce(player.getServer())`，完成后发 `done`，异常发 `error`。
- `status` (`showStatus`)：
  - 同样要求玩家执行。
  - 列出每个任务的 `pos` / `cityId`（截前 8 位）/ 材料种类数 / 材料总个数。

### 8.3 权限
未显式设置权限等级（默认 0，即所有玩家可用）。指令的可用性通过 `requires(...)` 与两个配置开关绑定。

---

## 9. 性能优化

### 9.1 材料需求缓存
- **首次计算**：遍历整个建筑的所有方块（~100ms 级别）
- **后续计算**：缓存命中时 ~3-7ms（从总需求减去已完成部分）
- **缓存验证**：通过建筑总方块数判断缓存是否有效

### 9.2 城市级批量扣款
- **旧方案**：每个物品单独扣款（每次触发 SQLite 写入）
- **新方案**：按城市汇总所有待购物品，一次性扣款（减少 SQLite 写入次数 ~90%）

### 9.3 统一缓存刷新
- **旧方案**：每个物品放置后都刷新主模组缓存
- **新方案**：所有物品放完后统一刷新，按建造盒去重

### 9.4 商店缓存
- 有效期 10 分钟，避免频繁磁盘 IO

### 9.5 日志降级
- 物品级别的日志从 `info` 降级为 `debug`，减少日志 IO

---

## 10. 注意事项

1. **依赖主模组**：本模块完全依赖 SimuKraft 的内部类与字段名。若主模组版本升级导致反射目标重命名或字段移除，精确模式会失败（可能拿不到材料清单）。升级主模组后应检查日志中 `[BuilderSupply]` 的反射探测结果。

2. **配置与实际行为存在遗留不一致**：
   - `BUILDER_SUPPLY_SCAN_INTERVAL`（默认 100）**未被 `ScheduleManager` 使用**，调度器使用硬编码 1200 tick。
   - `BUILDER_SUPPLY_CHEST_RADIUS`（默认 4）**未被主流程使用**，主流程采用 `getAdjacentContainers`（六面紧贴）。
   - 若需要调整扫描频率或搜索半径，目前需修改 `ScheduleManager` 常量或 `BuilderMaterialSupplyService.DEFAULT_SEARCH_RADIUS`。

3. **只处理主世界**：`runOnce` 中 `if (!level.dimension().location().toString().equals("minecraft:overworld")) continue;`，下界/末地的建造任务不会被补购。

4. **资金来源**：购买通过 `withdrawCityFunds(level, cityId, null, cost, "自动购买建造材料")` 从**城市金库**扣款。若城市余额不足，购买会失败，日志会记录。确保城市有足够资金。

5. **商店必须上架对应物品**：材料清单中某 `itemKey` 若未在默认商店上架（`buyPrice > 0`），会跳过并警告「商店未上架」。请提前在商店管理界面添加建造所需物品（如原木、石材、玻璃等）。

6. **容器必须紧贴建造盒**：`scanChestMaterials` 与 `placeInNearbyChest` 都使用 `SimuKraftCompat.getAdjacentContainers`（六面相邻），与主模组 `WorkContainerService.adjacentContainers` 行为一致。**放在斜对角或隔一格的箱子不会被识别**。容器满时剩余物品会丢失（仅日志警告）。

7. **缓存刷新**：放入材料后会调 `markMaterialCacheDirty(level, buildBoxPos)` 刷新主模组的 `WorkMaterialCache`。若该反射失败，建造者可能延迟一轮才感知到新材料。

8. **空气方块过滤**：`minecraft:air`/`cave_air`/`void_air` 会被过滤，不会购买。

9. **暂停状态过滤**：精确模式会跳过 `PAUSED_OFFLINE`/`PAUSED_RESTING`/`INTERRUPTED`/`COMPLETED` 状态的任务，避免为已暂停或已完成的建造补购。

10. **`BuilderMaterialSupplyService` 当前未被主流程调用**：它提供更通用的「先取箱子再买商店」单点 API，可作为外部集成入口。其 `buyFromShop` 要求 `actor`（`ServerPlayer`）非 null，与主流程的「城市资金购买」(无需玩家在线) 不同。

11. **重入保护**：`ScheduleManager` 用 `feedRunning`/`buildSupplyRunning` 布尔位避免上一轮未完成时重复触发。`runOnce` 本身是同步阻塞执行，单次扫描耗时长会导致 tick 卡顿，建议控制商店物品数量与城市数量。

12. **`BuildingNodeType` 枚举预留**：当前模块主流程未引用此枚举，应为未来按建筑类型差异化供应策略预留，使用时需自行在 `collectTaskBuys` 等位置接入。

---

## 附：模块依赖关系

```
SimUKraftExtra (主类)
 ├── Config                       # 配置开关
 ├── scheduler.ScheduleManager    # 统一调度
 │     └── BuilderSupplyTickHandler.runOnce()
 ├── builder_supply.BuilderSupplyTickHandler
 │     ├── shop.ShopConfig / ShopService / ShopItem   # 商店购买
 │     └── feeding.SimuKraftCompat                     # 反射主模组
 └── builder_supply.commands.BuilderSupplyCommand     # /buildersupply 指令
```
