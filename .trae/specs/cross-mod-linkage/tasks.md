# Sim-U-Kraft-Extra 联动 New-Simukraft 实施计划

## [ ] Task 1: 基础设施对接 - 包路径调整和依赖配置
- **Priority**: high
- **Depends On**: None
- **Description**: 
  - 将拓展模组的包名从 `com.sim.u.kraft.extra` 调整为与主模组一致的风格 `common.cn.kafei.simukraft.extra`
  - 在 `build.gradle` 中添加对 New-Simukraft 的依赖
  - 更新所有 Java 文件的 package 声明和 import 语句
- **Acceptance Criteria Addressed**: AC-1, AC-2
- **Test Requirements**:
  - `programmatic` TR-1.1: 项目能成功编译，无包路径相关错误
  - `programmatic` TR-1.2: 所有类文件的 package 声明正确更新
- **Notes**: 需要批量替换包名，注意保留类名和方法名不变

## [ ] Task 2: 基础设施对接 - 创建接口适配层
- **Priority**: high
- **Depends On**: Task 1
- **Description**: 
  - 创建 `ExtraCompat.java` 统一适配层
  - 封装主模组的城市、经济、市民相关 API
  - 替换现有的 `SimuKraftCompat.java` 实现
- **Acceptance Criteria Addressed**: AC-3
- **Test Requirements**:
  - `programmatic` TR-2.1: 适配层能正确调用主模组 API 获取城市数据
  - `programmatic` TR-2.2: 适配层能正确获取城市资金余额
  - `programmatic` TR-2.3: 适配层能正确获取城市市民列表
- **Notes**: 使用 Optional 处理可能的空值，保持向后兼容

## [ ] Task 3: 基础设施对接 - 整合网络注册
- **Priority**: medium
- **Depends On**: Task 1
- **Description**: 
  - 将拓展模组的网络包注册整合到主模组的 `ModNetwork`
  - 移除拓展模组独立的 `ModNetwork.java`
  - 确保所有网络包正确注册和处理
- **Acceptance Criteria Addressed**: AC-4
- **Test Requirements**:
  - `programmatic` TR-3.1: 所有网络包能正常发送和接收
  - `programmatic` TR-3.2: 客户端-服务端通信正常工作
- **Notes**: 需要协调主模组和拓展模组的网络通道 ID

## [ ] Task 4: 喂食系统重构 - 对接主模组饱食度系统
- **Priority**: high
- **Depends On**: Task 2
- **Description**: 
  - 使用 `CitizenFoodConsumptionService.applyFood()` 替换当前自定义喂食逻辑
  - 利用 `CitizenSelfFeedingService` 的 NPC 自动买饭机制
  - 更新 `FeedingService.java` 中的喂食实现
- **Acceptance Criteria Addressed**: AC-5, AC-6
- **Test Requirements**:
  - `programmatic` TR-4.1: 喂食单个 NPC 能正确增加饱食度
  - `programmatic` TR-4.2: 批量喂食所有 NPC 功能正常
  - `programmatic` TR-4.3: NPC 饱食度变化能正确同步到客户端
- **Notes**: 需要处理主模组饱食度值范围（0-20）

## [ ] Task 5: 喂食系统重构 - 优化喂食站 UI
- **Priority**: medium
- **Depends On**: Task 4
- **Description**: 
  - 更新 `FeedingScreen.java` 使用主模组的 UI 框架
  - 添加 NPC 自动买饭状态显示
  - 优化界面布局和交互体验
- **Acceptance Criteria Addressed**: AC-7
- **Test Requirements**:
  - `human-judgement` TR-5.1: UI 界面风格与主模组一致
  - `human-judgement` TR-5.2: NPC 状态信息清晰可见
- **Notes**: 参考主模组的 `CityCitizenManageScreen` 设计风格

## [ ] Task 6: 市场系统重构 - 对接经济系统
- **Priority**: high
- **Depends On**: Task 2
- **Description**: 
  - 使用 `EconomyService` 的资金存取接口替代当前自定义资金逻辑
  - 市场交易自动记录财政流水
  - 更新 `MarketService.java` 中的资金处理
- **Acceptance Criteria Addressed**: AC-8, AC-9
- **Test Requirements**:
  - `programmatic` TR-6.1: 购买物品能正确扣除城市资金
  - `programmatic` TR-6.2: 出售物品能正确增加城市资金
  - `programmatic` TR-6.3: 交易记录能正确写入财政流水
- **Notes**: 需要处理资金精度问题，使用 BigDecimal

## [ ] Task 7: 市场系统重构 - 整合商业库存
- **Priority**: medium
- **Depends On**: Task 6
- **Description**: 
  - 将市场物品与商业建筑的库存联动
  - 商业商店的物品可以上架到市场
  - 市场购买的物品可以补充商业库存
- **Acceptance Criteria Addressed**: AC-10
- **Test Requirements**:
  - `programmatic` TR-7.1: 商业商店物品能上架到市场
  - `programmatic` TR-7.2: 市场购买能补充商业库存
- **Notes**: 需要处理库存同步和一致性

## [ ] Task 8: 市场系统重构 - 扩展收购订单
- **Priority**: medium
- **Depends On**: Task 6
- **Description**: 
  - 支持从工业/农业产出中自动填充收购订单
  - 优化收购订单管理界面
  - 添加订单完成通知
- **Acceptance Criteria Addressed**: AC-11
- **Test Requirements**:
  - `programmatic` TR-8.1: 工业产出能自动填充收购订单
  - `programmatic` TR-8.2: 订单完成时能正确通知玩家
- **Notes**: 需要与工业和农业系统联动

## [ ] Task 9: 交易系统整合 - 统一交易流程
- **Priority**: low
- **Depends On**: Task 2, Task 6
- **Description**: 
  - 将玩家间交易与商业系统的 `CommercialTradeService` 统一
  - 支持家庭成员间的便捷转账
  - 更新 `TradeScreen.java` 和 `TransferScreen.java`
- **Acceptance Criteria Addressed**: AC-12
- **Test Requirements**:
  - `programmatic` TR-9.1: 玩家间交易流程正常
  - `programmatic` TR-9.2: 家庭成员间转账功能正常
- **Notes**: 可作为后续优化项

## [ ] Task 10: UI 框架统一 - 适配主模组 UI 风格
- **Priority**: low
- **Depends On**: Task 1
- **Description**: 
  - 使用主模组的 `SimuKraftWindowFrame` 和 `SimuKraftFlexLayout`
  - 统一所有界面的视觉风格和交互体验
- **Acceptance Criteria Addressed**: AC-13
- **Test Requirements**:
  - `human-judgement` TR-10.1: 所有界面风格与主模组一致
  - `human-judgement` TR-10.2: 界面布局合理，操作流畅
- **Notes**: 可作为后续优化项