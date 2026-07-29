# Shop System Expansion - Implementation Plan

## [ ] Task 1: 动态价格波动系统
- **Priority**: high
- **Depends On**: None
- **Description**: 
  - 在 ShopItem 中添加交易计数器（buyCount, sellCount）
  - 实现价格计算公式：当前价 = 基准价 × (1 + buyCount × 0.05 - sellCount × 0.03)
  - 实现每日凌晨0点自动重置价格机制
  - 在 ShopConfig 中保存交易统计数据
- **Acceptance Criteria Addressed**: AC-1, AC-2
- **Test Requirements**:
  - `programmatic` TR-1.1: 购买10次后价格上涨到基准价的150%
  - `programmatic` TR-1.2: 出售10次后价格下跌到基准价的70%
  - `programmatic` TR-1.3: 每日凌晨0点价格自动重置
- **Notes**: 需要注意价格波动的上限（涨幅50%，跌幅30%）

## [ ] Task 2: 玩家寄售系统
- **Priority**: high
- **Depends On**: Task 1
- **Description**: 
  - 创建 ConsignmentItem 数据类（物品、寄售玩家、价格、手续费）
  - 创建 ConsignmentConfig 管理寄售数据存储
  - 在 ShopScreen 中添加寄售物品列表和寄售按钮
  - 实现寄售交易结算逻辑（自动分成）
- **Acceptance Criteria Addressed**: AC-3, AC-4
- **Test Requirements**:
  - `programmatic` TR-2.1: 玩家寄售物品后从背包移除
  - `programmatic` TR-2.2: 购买寄售物品后寄售玩家获得扣除手续费的金币
  - `human-judgment` TR-2.3: 寄售物品在商店界面正确显示寄售玩家名字
- **Notes**: 需要处理寄售物品的库存和过期机制

## [ ] Task 3: 限时促销活动
- **Priority**: medium
- **Depends On**: Task 1
- **Description**: 
  - 创建 PromotionConfig 管理促销活动配置
  - 支持配置打折时间段和折扣比例
  - 支持抢购活动（限量商品）
  - 在 ShopScreen 中显示促销标识
- **Acceptance Criteria Addressed**: FR-1.2
- **Test Requirements**:
  - `programmatic` TR-3.1: 在促销时间段内物品自动打折
  - `programmatic` TR-3.2: 抢购商品售完后不再显示
  - `human-judgment` TR-3.3: 促销商品显示醒目标识
- **Notes**: 需要处理促销活动的时间判断

## [ ] Task 4: 批量交易功能
- **Priority**: medium
- **Depends On**: None
- **Description**: 
  - 在 ShopScreen 中添加批量选择功能（Shift+点击多选）
  - 实现批量折扣计算（购买10+件9折，购买50+件85折）
  - 添加批量结算按钮
- **Acceptance Criteria Addressed**: AC-6
- **Test Requirements**:
  - `programmatic` TR-4.1: 购买10件以上享受9折优惠
  - `human-judgment` TR-4.2: 支持Shift+点击多选物品
- **Notes**: 需要处理背包空间检查

## [ ] Task 5: 会员积分系统
- **Priority**: medium
- **Depends On**: Task 1
- **Description**: 
  - 创建 MemberConfig 管理会员数据（积分、等级）
  - 实现积分获取逻辑（1金币=1积分）
  - 添加积分兑换界面
  - 实现会员等级解锁专属商品
- **Acceptance Criteria Addressed**: AC-10
- **Test Requirements**:
  - `programmatic` TR-5.1: 购买成功后积分正确增加
  - `programmatic` TR-5.2: 积分可兑换折扣券
  - `human-judgment` TR-5.3: 会员等级正确显示
- **Notes**: 需要处理积分过期机制

## [ ] Task 6: NPC交易终端
- **Priority**: medium
- **Depends On**: None
- **Description**: 
  - 创建 ShopTerminalBlock 商店终端方块
  - 创建 ShopTerminalBlockEntity 存储商店配置
  - 实现右键打开商店界面
  - 在游戏世界中可放置和破坏
- **Acceptance Criteria Addressed**: AC-7
- **Test Requirements**:
  - `human-judgment` TR-6.1: 右键点击终端打开对应商店
  - `human-judgment` TR-6.2: 终端方块可正常放置和破坏
- **Notes**: 需要处理方块注册和材质

## [ ] Task 7: 商店等级系统
- **Priority**: low
- **Depends On**: Task 1
- **Description**: 
  - 在 ShopConfig 中添加商店等级和经验字段
  - 实现经验累积逻辑（每100金币交易=1经验）
  - 实现等级提升逻辑（等级影响物品数量上限）
- **Acceptance Criteria Addressed**: AC-5
- **Test Requirements**:
  - `programmatic` TR-7.1: 交易量达到阈值后等级提升
  - `programmatic` TR-7.2: 高等级商店可上架更多物品
- **Notes**: 需要设计等级阈值表

## [ ] Task 8: 购物车系统
- **Priority**: low
- **Depends On**: Task 4
- **Description**: 
  - 在 ShopScreen 中添加购物车功能
  - 支持将物品加入购物车
  - 实现统一结算和总价折扣
  - 支持保存购物车清单
- **Acceptance Criteria Addressed**: FR-3.3
- **Test Requirements**:
  - `human-judgment` TR-8.1: 物品可添加到购物车
  - `programmatic` TR-8.2: 购物车总价折扣正确计算
- **Notes**: 需要处理购物车数据的保存和加载

## [ ] Task 9: 交易排行榜
- **Priority**: low
- **Depends On**: Task 1
- **Description**: 
  - 创建 TradeStatsConfig 管理交易统计数据
  - 实现日/周/月排行榜
  - 在 ShopScreen 中添加排行榜界面
- **Acceptance Criteria Addressed**: FR-2.2
- **Test Requirements**:
  - `human-judgment` TR-9.1: 排行榜正确显示玩家排名
  - `programmatic` TR-9.2: 交易数据正确统计
- **Notes**: 需要定期清理旧数据

## [ ] Task 10: 交易记录与市场行情
- **Priority**: low
- **Depends On**: Task 1
- **Description**: 
  - 创建 TradeHistoryConfig 管理交易记录
  - 在 ShopScreen 中添加交易记录界面
  - 实现价格走势显示（近7天）
  - 添加价格预警功能
- **Acceptance Criteria Addressed**: AC-8
- **Test Requirements**:
  - `human-judgment` TR-10.1: 交易记录正确显示
  - `human-judgment` TR-10.2: 价格走势图表清晰
- **Notes**: 需要处理大数据量的性能问题

## [ ] Task 11: 交易保护与商店审核
- **Priority**: low
- **Depends On**: Task 2
- **Description**: 
  - 实现贵重物品交易确认机制（>100金币）
  - 实现交易撤销功能（30秒内）
  - 添加商店审核流程
  - 实现举报和申诉机制
- **Acceptance Criteria Addressed**: AC-9
- **Test Requirements**:
  - `human-judgment` TR-11.1: 贵重物品交易弹出确认框
  - `programmatic` TR-11.2: 交易后30秒内可撤销
- **Notes**: 需要处理交易撤销的资金回滚

## [/ ] Task 12: 物品分类与标签
- **Priority**: low
- **Depends On**: None
- **Description**: 
  - 在 ShopScreen 中添加物品分类标签栏
  - 支持按类别筛选（武器、工具、材料、食物等）
  - 添加收藏物品功能
- **Acceptance Criteria Addressed**: FR-3.4
- **Test Requirements**:
  - `human-judgment` TR-12.1: 物品分类标签正确显示
  - `human-judgment` TR-12.2: 收藏功能正常工作
- **Notes**: 需要定义物品分类标准

## [ ] Task 13: 任务商店集成
- **Priority**: low
- **Depends On**: Task 6
- **Description**: 
  - 创建任务商店配置（任务ID与物品关联）
  - 实现任务完成后解锁物品
  - 在 ShopScreen 中显示任务进度
- **Acceptance Criteria Addressed**: FR-4.2
- **Test Requirements**:
  - `programmatic` TR-13.1: 任务完成后物品解锁
  - `human-judgment` TR-13.2: 任务进度正确显示
- **Notes**: 需要与现有任务系统集成