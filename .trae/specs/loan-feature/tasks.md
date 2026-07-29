# Sim-U-Kraft-Extra 贷款功能 - 实施计划

## [ ] Task 1: 创建贷款数据模型和服务
- **Priority**: high
- **Depends On**: None
- **Description**: 
  - 创建 `LoanData` 类存储贷款信息（本金、贷款日、已还款、是否逾期）
  - 创建 `LoanService` 类处理贷款逻辑（申请、利息计算、还款）
  - 在 `FeedingService` 中添加贷款相关方法
- **Acceptance Criteria Addressed**: AC-1, AC-3, AC-4
- **Test Requirements**:
  - `programmatic` TR-1.1: 贷款申请成功后城市资金增加
  - `programmatic` TR-1.2: 利息计算正确，逾期每天增加2%
  - `programmatic` TR-1.3: 还款后贷款状态更新为已还清
- **Notes**: 使用游戏日计算到期日，利息按复利计算

## [ ] Task 2: 创建贷款网络包
- **Priority**: high
- **Depends On**: Task 1
- **Description**: 
  - 创建 `RequestLoanPacket` - 申请贷款
  - 创建 `LoanStatusPacket` - 返回贷款状态
  - 创建 `RepayLoanPacket` - 还款请求
  - 创建 `LoanResultPacket` - 还款结果
- **Acceptance Criteria Addressed**: AC-1, AC-4
- **Test Requirements**:
  - `programmatic` TR-2.1: 贷款申请网络包正确发送和处理
  - `programmatic` TR-2.2: 贷款状态正确同步到客户端
  - `programmatic` TR-2.3: 还款请求正确处理并返回结果
- **Notes**: 参考现有的 TransferMoney 网络包结构

## [ ] Task 3: 注册贷款网络包
- **Priority**: high
- **Depends On**: Task 2
- **Description**: 
  - 在 `ModNetwork.java` 中注册贷款相关网络包
  - 添加客户端到服务端和服务端到客户端的通信通道
- **Acceptance Criteria Addressed**: AC-1, AC-4
- **Test Requirements**:
  - `programmatic` TR-3.1: 所有贷款网络包注册成功
  - `programmatic` TR-3.2: 网络通信正常工作
- **Notes**: 保持与现有网络包一致的注册方式

## [ ] Task 4: 创建贷款GUI界面
- **Priority**: high
- **Depends On**: Task 2
- **Description**: 
  - 创建 `LoanScreen.java` 贷款界面
  - 包含贷款金额输入框、申请按钮、还款按钮
  - 显示贷款状态信息（金额、到期日、利息）
- **Acceptance Criteria Addressed**: AC-2, AC-4, AC-5
- **Test Requirements**:
  - `human-judgment` TR-4.1: 界面布局合理，信息清晰
  - `human-judgment` TR-4.2: 按钮功能正常，提示信息友好
- **Notes**: 参考 TransferScreen 的界面风格

## [ ] Task 5: 在经济系统GUI中添加贷款按钮
- **Priority**: medium
- **Depends On**: Task 4
- **Description**: 
  - 修改 `EconomyScreen.java` 添加贷款按钮
  - 点击按钮打开贷款界面
- **Acceptance Criteria Addressed**: AC-2
- **Test Requirements**:
  - `human-judgment` TR-5.1: 经济系统界面显示贷款按钮
  - `human-judgment` TR-5.2: 点击按钮正确打开贷款界面
- **Notes**: 在现有按钮下方添加新按钮

## [ ] Task 6: 添加翻译键
- **Priority**: medium
- **Depends On**: Task 4
- **Description**: 
  - 在 `en_us.json` 和 `zh_cn.json` 中添加贷款相关翻译
- **Acceptance Criteria Addressed**: AC-2, AC-4, AC-5
- **Test Requirements**:
  - `human-judgment` TR-6.1: 中英文翻译完整且准确
- **Notes**: 包括界面标题、按钮、提示信息等

## [ ] Task 7: 集成游戏日利息更新
- **Priority**: high
- **Depends On**: Task 1
- **Description**: 
  - 在服务端 tick 事件中检测游戏日变化
  - 自动计算逾期贷款的利息
- **Acceptance Criteria Addressed**: AC-3
- **Test Requirements**:
  - `programmatic` TR-7.1: 游戏日变化时利息正确增加
  - `programmatic` TR-7.2: 未逾期贷款不计算逾期利息
- **Notes**: 使用 `ServerTickEvent` 或类似机制

## [ ] Task 8: 构建测试和验证
- **Priority**: high
- **Depends On**: All previous tasks
- **Description**: 
  - 运行 gradle build 验证编译通过
  - 测试贷款申请、还款流程
- **Acceptance Criteria Addressed**: All
- **Test Requirements**:
  - `programmatic` TR-8.1: 项目成功编译
  - `programmatic` TR-8.2: 贷款功能完整测试通过
- **Notes**: 测试所有边界情况（资金不足、逾期还款等）