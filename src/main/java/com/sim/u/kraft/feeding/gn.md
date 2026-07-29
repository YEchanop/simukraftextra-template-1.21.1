# 喂食/市民管理模块（feeding）

> 本文档由源码分析自动生成，涵盖模块概述、文件列表、核心功能、配置项、关键类与方法、反射机制及注意事项。

---

## 1. 模块概述

`feeding` 模块是 SimUKraftExtra 的核心功能模块，包含以下子功能：

| 子功能 | 说明 |
|--------|------|
| **市民喂食** | 玩家可从背包喂食单个/全部市民，恢复饥饿值 |
| **市民管理** | 查看市民列表、重命名、解雇、流放、瞬移 |
| **贷款系统** | 城市可申请贷款，30天内还款，逾期产生利息 |
| **转账系统** | 玩家间城市资金转账，需验证码确认 |
| **物品交易** | 玩家间物品交易，需双方确认，城市资金结算 |
| **商店系统** | 城市可设置商店，玩家可购买商店物品 |

模块特性：
- **城市权限控制**：所有操作需 `hasMemberPermission` 权限
- **验证码安全机制**：转账和交易需 6 位验证码确认
- **饥饿值同步**：喂食后通过反射同步饥饿值到客户端
- **安全位置检测**：瞬移时自动寻找安全着陆点

---

## 2. 文件列表

模块目录 `src/main/java/com/sim/u/kraft/feeding/` 下共 30 个文件：

| 文件 | 作用 |
|------|------|
| `FeedingService.java` | 喂食、市民管理、转账、交易核心服务 |
| `LoanService.java` | 贷款申请、还款、利息计算 |
| `SimuKraftCompat.java` | 反射主模组 API（2500+ 行，核心桥梁） |
| `FeedingScreen.java` | 喂食界面 |
| `EconomyScreen.java` | 经济管理主界面（贷款、转账、交易入口） |
| `LoanScreen.java` | 贷款界面 |
| `TransferScreen.java` | 转账界面 |
| `TradeScreen.java` | 物品交易界面 |
| `CitizenManageActionPacket.java` | 市民管理操作网络包 |
| `FeedAllNpcsPacket.java` | 全体喂食网络包 |
| `FeedSingleNpcPacket.java` | 单个喂食网络包 |
| `GetLoanStatusPacket.java` | 获取贷款状态网络包 |
| `GetNpcListPacket.java` | 获取市民列表网络包 |
| `GetOnlinePlayersPacket.java` | 获取在线玩家网络包 |
| `LoanResultPacket.java` | 贷款结果网络包 |
| `LoanStatusPacket.java` | 贷款状态网络包 |
| `NpcListPacket.java` | 市民列表网络包 |
| `OnlinePlayersResponsePacket.java` | 在线玩家响应网络包 |
| `RepayLoanPacket.java` | 还款网络包 |
| `RequestLoanPacket.java` | 申请贷款网络包 |
| `TeleportNpcToPlayerPacket.java` | 市民瞬移到玩家网络包 |
| `TeleportToNpcPacket.java` | 玩家瞬移到市民网络包 |
| `TradeItemsConfirmPacket.java` | 交易确认网络包 |
| `TradeItemsRequestPacket.java` | 交易请求网络包 |
| `TradeItemsResponsePacket.java` | 交易响应网络包 |
| `TradeItemsResultPacket.java` | 交易结果网络包 |
| `TransferMoneyConfirmPacket.java` | 转账确认网络包 |
| `TransferMoneyRequestPacket.java` | 转账请求网络包 |
| `TransferMoneyResponsePacket.java` | 转账响应网络包 |
| `TransferMoneyResultPacket.java` | 转账结果网络包 |
| `commands/FeedCommand.java` | `/feed` 指令 |
| `network/TradeRequestNotificationPacket.java` | 交易请求通知网络包 |
| `network/TradeAcceptPacket.java` | 交易接受网络包 |

---

## 3. 核心功能

### 3.1 市民喂食

#### 3.1.1 全体喂食 `feedAllNearbyNpcs`
1. 查找玩家所在城市
2. 获取城市中所有市民
3. 按饥饿值从低到高排序
4. 遍历市民，从玩家背包找食物喂食
5. 计算恢复饥饿值 = `min(maxHunger, currentHunger + nutrition)`
6. 调 `SimuKraftCompat.setHungerAndSync` 同步到客户端
7. 播放进食音效

#### 3.1.2 单个喂食 `feedSingleNpc`
1. 查找市民实体
2. 检查玩家权限
3. 检查市民是否已饱
4. 从玩家背包找食物
5. 喂食并同步饥饿值

### 3.2 市民管理

#### 3.2.1 获取市民列表 `getNpcListInCity`
返回每个市民的详细信息：
- UUID、姓名、饥饿值、最大饥饿值
- 职业类型、职业ID、职业名称
- 生命值、幸福度、工作状态
- 性别、年龄、寿命
- 等级、经验、最大等级
- 家信息、工作地点信息
- 床位数、单元数
- 怀孕状态、孕期天数
- 婚姻状态、配偶姓名
- 家族名、氏族名

#### 3.2.2 重命名 `renameNpc`
1. 检查权限
2. 设置实体自定义名称（`mob.setCustomName`）
3. 调 `SimuKraftCompat.renameCitizen` 更新数据

#### 3.2.3 解雇 `fireCitizen`
调 `SimuKraftCompat.fireCitizen`，清除市民的工作

#### 3.2.4 流放 `exileCitizen`
调 `SimuKraftCompat.exileCitizen`，将市民从城市移除

#### 3.2.5 瞬移到市民 `teleportToNpc`
1. 检查权限
2. 调 `findSafePositionNear` 找安全位置
3. 玩家瞬移到该位置
4. 播放末影人瞬移音效

#### 3.2.6 市民瞬移到玩家 `teleportNpcToPlayer`
1. 检查权限
2. 找玩家附近安全位置
3. 调 `SimuKraftCompat.teleportCitizen` 瞬移市民

### 3.3 贷款系统

#### 3.3.1 申请贷款 `requestLoan`
1. 检查金额 > 0
2. 检查玩家是否加入城市
3. 检查权限
4. 检查是否已有未还清贷款
5. 调 `depositCityFunds` 发放贷款
6. 记录 `LoanData`（本金、贷款游戏日）

#### 3.3.2 还款 `repayLoan`
1. 检查权限
2. 检查是否有未还清贷款
3. 计算总还款额（本金 + 逾期利息）
4. 检查城市余额是否足够
5. 调 `withdrawCityFunds` 扣款
6. 标记贷款为已还清

#### 3.3.3 利息计算 `calculateTotalRepayment`
```
还款期限：30 游戏日
逾期利率：2%/天（复利）
总还款额 = 本金 × (1 + 0.02)^逾期天数
```

### 3.4 转账系统

#### 3.4.1 发起转账 `generateTransferVerificationCode`
1. 检查金额 > 0
2. 检查双方都加入城市
3. 生成 6 位随机验证码
4. 存储到 `transferVerifications`（有效期 5 分钟）

#### 3.4.2 确认转账 `confirmTransfer`
1. 检查验证码是否正确
2. 检查目标玩家是否在线
3. 检查双方是否加入城市
4. 检查发送方城市余额是否足够
5. 扣款 → 存款（失败则回滚）
6. 记录日志

### 3.5 物品交易

#### 3.5.1 发起交易 `generateTradeVerificationCode`
1. 检查金额 > 0
2. 检查物品是否存在
3. 检查双方都加入城市
4. 检查卖家背包是否有该物品
5. 生成验证码，存储到 `tradeVerifications`

#### 3.5.2 卖家确认 `confirmTrade`
1. 检查验证码
2. 检查买家是否在线
3. 检查买家城市余额是否足够
4. 通知买家确认（`TradeRequestNotificationPacket`）
5. 等待买家确认

#### 3.5.3 买家确认 `processBuyerAccept`
1. 检查卖家是否在线
2. 检查物品是否还存在
3. 检查买家城市余额是否足够
4. 买家扣款 → 卖家存款
5. 物品从卖家背包移除 → 添加到买家背包
6. 记录日志

---

## 4. 关键类和方法

### 4.1 `FeedingService`
| 方法 | 作用 |
|------|------|
| `feedAllNearbyNpcs(player)` | 全体喂食 |
| `feedSingleNpc(player, npcUuid)` | 单个喂食 |
| `getNpcListInCity(player)` | 获取市民列表 |
| `renameNpc(player, npcUuid, newName)` | 重命名市民 |
| `fireCitizen(player, npcUuid)` | 解雇市民 |
| `exileCitizen(player, npcUuid)` | 流放市民 |
| `teleportToNpc(player, npcUuid)` | 玩家瞬移到市民 |
| `teleportNpcToPlayer(player, npcUuid)` | 市民瞬移到玩家 |
| `generateTransferVerificationCode(...)` | 生成转账验证码 |
| `confirmTransfer(...)` | 确认转账 |
| `generateTradeVerificationCode(...)` | 生成交易验证码 |
| `confirmTrade(...)` | 卖家确认交易 |
| `processBuyerAccept(...)` | 买家确认交易 |

### 4.2 `LoanService`
| 方法 | 作用 |
|------|------|
| `requestLoan(player, amount)` | 申请贷款 |
| `repayLoan(player)` | 还款 |
| `calculateTotalRepayment(level, loan)` | 计算总还款额 |
| `calculateInterest(level, loan)` | 计算逾期利息 |
| `getRemainingDays(level, loan)` | 获取剩余天数 |
| `hasActiveLoan(cityId)` | 检查是否有未还清贷款 |

### 4.3 `SimuKraftCompat`
| 方法 | 作用 |
|------|------|
| `findPlayerCity(level, playerUuid)` | 查找玩家所在城市 |
| `findCitizen(level, citizenUuid)` | 查找市民数据 |
| `findCitizenEntity(level, citizenUuid)` | 查找市民实体 |
| `listCitizensByCity(level, cityId)` | 获取城市所有市民 |
| `getHungerValue(mob)` | 获取饥饿值 |
| `setHungerAndSync(level, mob, hunger)` | 设置饥饿值并同步 |
| `getCityBalance(level, cityId)` | 获取城市余额 |
| `withdrawCityFunds(level, cityId, actor, amount, reason)` | 扣款 |
| `depositCityFunds(level, cityId, actor, amount, reason)` | 存款 |
| `hasMemberPermission(level, cityId, playerId)` | 检查权限 |
| `teleportCitizen(level, citizenUuid, pos)` | 瞬移市民 |
| `renameCitizen(level, citizenUuid, newName)` | 重命名市民 |
| `fireCitizen(level, citizenUuid)` | 解雇市民 |
| `exileCitizen(level, citizenUuid)` | 流放市民 |

---

## 5. 反射机制 —— 与主模组 SimuKraft 的交互

### 5.1 反射的主模组类
| 主模组类 | 用途 |
|----------|------|
| `CityService` | 城市服务（查找城市、权限检查） |
| `CitizenService` | 市民服务（列表、查找） |
| `CitizenData` | 市民数据（UUID、姓名、职业、饥饿等） |
| `CityData` | 城市数据（城市ID、名称、所有者） |
| `CitizenEntity` | 市民实体（Mob 类） |
| `EconomyService` | 经济服务（城市余额、扣款、存款） |
| `CitizenTeleportService` | 市民瞬移服务 |
| `CitizenEmploymentService` | 市民雇佣服务（解雇、分配工作） |
| `CitizenManager` | 市民管理器（流放、重命名） |
| `CityJobType` | 职业类型枚举 |
| `CityPermissionLevel` | 权限等级枚举 |
| `BuilderConstructionService` | 建造服务（建造供应模块使用） |
| `WorkMaterialPolicy` | 材料策略（建造供应模块使用） |

### 5.2 反射字段（市民数据）
| 字段 | 类型 | 说明 |
|------|------|------|
| `uuid` | UUID | 市民唯一标识 |
| `name` | String | 市民姓名 |
| `cityId` | UUID | 所属城市 |
| `jobType` | CityJobType | 职业类型 |
| `jobId` | String | 职业ID |
| `health` | double | 生命值 |
| `happiness` | double | 幸福度 |
| `gender` | String | 性别 |
| `age` | int | 年龄 |
| `lifespan` | int | 寿命 |
| `pregnant` | boolean | 是否怀孕 |
| `married` | boolean | 是否已婚 |
| `spouseName` | String | 配偶姓名 |
| `familyName` | String | 家族名 |
| `clanName` | String | 氏族名 |

### 5.3 反射方法（经济服务）
| 方法 | 参数 | 返回 | 说明 |
|------|------|------|------|
| `getCityBalance` | (ServerLevel, UUID cityId) | double | 获取城市余额 |
| `withdrawCityFunds` | (ServerLevel, UUID, ServerPlayer, double, String) | boolean | 扣款 |
| `depositCityFunds` | (ServerLevel, UUID, ServerPlayer, double, String) | boolean | 存款 |

### 5.4 材料需求缓存（建造供应模块使用）
| 字段/方法 | 说明 |
|-----------|------|
| `materialCache` | `ConcurrentMap<BlockPos, CachedMaterialData>`，缓存建筑材料需求 |
| `MATERIAL_CACHE_TTL` | 12000 tick（10 分钟）缓存有效期 |
| `CachedMaterialData` | 包含 `totalMaterials`（总需求）、`totalBlocks`（总方块数）、`cacheTime`（缓存时间） |

---

## 6. 安全机制

### 6.1 验证码系统
- **转账**：生成 6 位随机验证码，5 分钟内有效
- **交易**：生成 6 位随机验证码，需双方确认

### 6.2 权限检查
所有操作都检查 `hasMemberPermission(level, cityId, playerId)`：
- 喂食
- 重命名
- 解雇
- 流放
- 瞬移
- 贷款
- 转账
- 交易

### 6.3 交易回滚
任何步骤失败都会回滚：
- 扣款失败 → 返回错误
- 存款失败 → 退回扣款
- 物品转移失败 → 退回扣款 + 存款

---

## 7. 注意事项

1. **只处理主世界**：所有操作都在主世界（`player.serverLevel()`）进行。

2. **城市资金交易**：所有资金操作通过城市金库，玩家必须加入城市才能使用功能。

3. **验证码过期**：转账和交易的验证码 5 分钟后自动过期，需重新发起。

4. **贷款限制**：每个城市同时只能有一笔未还清的贷款。

5. **逾期利息**：贷款超过 30 游戏日后，每天产生 2% 复利利息。

6. **安全位置检测**：瞬移时会检查目标位置是否安全（脚下有实体方块、头顶和脚下无碰撞）。

7. **交易双方确认**：物品交易需要卖家先发起、买家后确认，双方都在线才能完成。

8. **物品检查**：交易时会检查卖家背包是否还有该物品，防止物品被转移后交易失败。

9. **背包满处理**：买家背包满时交易取消，物品退回卖家。

10. **日志记录**：所有转账和交易都有详细日志，便于排查问题。

---

## 附：模块依赖关系

```
SimUKraftExtra (主类)
 ├── feeding.FeedingService                # 喂食/市民管理/转账/交易服务
 │     ├── LoanService                      # 贷款服务
 │     └── SimuKraftCompat                  # 反射主模组
 ├── feeding.FeedingScreen                  # 喂食界面
 ├── feeding.EconomyScreen                  # 经济管理主界面
 │     ├── LoanScreen                        # 贷款界面
 │     ├── TransferScreen                    # 转账界面
 │     └── TradeScreen                       # 交易界面
 └── feeding.commands.FeedCommand           # /feed 指令
```