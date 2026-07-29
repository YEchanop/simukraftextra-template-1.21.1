# Sim-U-Kraft-Extra 股票系统 - 实施计划

## [ ] Task 1: 创建 stock 包结构和数据持久化
- **Priority**: high
- **Depends On**: None
- **Description**: 
  - 创建 `stock` 包目录结构
  - 创建 `StockSavedData` 类，使用 NeoForge SavedData 实现数据持久化
  - 设计数据结构：股票定义、价格历史、城市持仓、交易历史、市场指数
- **Acceptance Criteria Addressed**: AC-7
- **Test Requirements**:
  - `programmatic` TR-1.1: SavedData 正确保存和加载
  - `human-judgment` TR-1.2: 数据结构设计合理，支持扩展
- **Notes**: 同时修复 LoanService 也使用 SavedData 持久化

## [ ] Task 2: 创建股票服务 StockService
- **Priority**: high
- **Depends On**: Task 1
- **Description**: 
  - 创建 `StockService` 类，管理股票定义和价格
  - 实现初始股票生成（10-15只预设股票）
  - 实现每日价格更新算法（随机游走 + 市场指数影响）
  - 实现买入卖出逻辑，包含手续费计算
  - 实现持仓管理和交易历史记录
- **Acceptance Criteria Addressed**: AC-2, AC-3, AC-4, AC-5, AC-6
- **Test Requirements**:
  - `programmatic` TR-2.1: 买入后持仓增加，资金减少
  - `programmatic` TR-2.2: 卖出后持仓减少，资金增加
  - `programmatic` TR-2.3: 手续费计算正确
  - `programmatic` TR-2.4: 每日价格更新正确执行
- **Notes**: 手续费默认1%，价格波动±10%

## [ ] Task 3: 创建股票网络包
- **Priority**: high
- **Depends On**: Task 2
- **Description**: 
  - 创建 `GetStockListPacket` - 获取股票列表
  - 创建 `StockListResponsePacket` - 返回股票列表
  - 创建 `BuyStockPacket` - 买入请求
  - 创建 `SellStockPacket` - 卖出请求
  - 创建 `StockTradeResultPacket` - 交易结果
  - 创建 `GetStockPositionPacket` - 获取持仓
  - 创建 `GetStockHistoryPacket` - 获取交易历史
- **Acceptance Criteria Addressed**: AC-1, AC-2, AC-3, AC-4, AC-5
- **Test Requirements**:
  - `programmatic` TR-3.1: 所有网络包注册成功
  - `programmatic` TR-3.2: 网络通信正常工作
- **Notes**: 参考现有的网络包结构

## [ ] Task 4: 注册股票网络包
- **Priority**: high
- **Depends On**: Task 3
- **Description**: 
  - 在 `ModNetwork.java` 中注册股票相关网络包
- **Acceptance Criteria Addressed**: AC-1, AC-2, AC-3
- **Test Requirements**:
  - `programmatic` TR-4.1: 所有股票网络包注册成功
- **Notes**: 保持与现有网络包一致的注册方式

## [ ] Task 5: 创建股票GUI界面
- **Priority**: high
- **Depends On**: Task 3
- **Description**: 
  - 创建 `StockScreen.java` 主界面
  - 包含股票列表、实时行情、买入卖出操作区域
  - 创建持仓标签页和交易历史标签页
  - 显示市场指数和涨跌信息
- **Acceptance Criteria Addressed**: AC-1, AC-4, AC-5, AC-8
- **Test Requirements**:
  - `human-judgment` TR-5.1: 界面布局合理，信息清晰
  - `human-judgment` TR-5.2: 按钮功能正常，提示信息友好
- **Notes**: 走势图先用数字和箭头表示，后续再添加图形渲染

## [ ] Task 6: 在经济系统GUI中添加股票按钮
- **Priority**: medium
- **Depends On**: Task 5
- **Description**: 
  - 修改 `EconomyScreen.java` 添加股票按钮
  - 点击按钮打开股票界面
- **Acceptance Criteria Addressed**: AC-1
- **Test Requirements**:
  - `human-judgment` TR-6.1: 经济系统界面显示股票按钮
  - `human-judgment` TR-6.2: 点击按钮正确打开股票界面
- **Notes**: 在现有按钮下方添加新按钮

## [ ] Task 7: 添加翻译键
- **Priority**: medium
- **Depends On**: Task 5
- **Description**: 
  - 在 `en_us.json` 和 `zh_cn.json` 中添加股票相关翻译
- **Acceptance Criteria Addressed**: AC-1, AC-2, AC-3, AC-4
- **Test Requirements**:
  - `human-judgment` TR-7.1: 中英文翻译完整且准确
- **Notes**: 包括界面标题、按钮、提示信息、股票名称等

## [ ] Task 8: 集成每日价格更新事件
- **Priority**: high
- **Depends On**: Task 2
- **Description**: 
  - 在服务端 tick 事件中检测游戏日变化
  - 调用 StockService 更新股票价格和市场指数
- **Acceptance Criteria Addressed**: AC-5
- **Test Requirements**:
  - `programmatic` TR-8.1: 游戏日变化时股票价格正确更新
  - `programmatic` TR-8.2: 市场指数正确计算
- **Notes**: 使用 ServerTickEvent 或类似机制

## [ ] Task 9: 构建测试和验证
- **Priority**: high
- **Depends On**: All previous tasks
- **Description**: 
  - 运行 gradle build 验证编译通过
  - 测试股票买入卖出流程
  - 测试数据持久化
- **Acceptance Criteria Addressed**: All
- **Test Requirements**:
  - `programmatic` TR-9.1: 项目成功编译
  - `programmatic` TR-9.2: 股票功能完整测试通过
- **Notes**: 测试所有边界情况（资金不足、持仓不足等）