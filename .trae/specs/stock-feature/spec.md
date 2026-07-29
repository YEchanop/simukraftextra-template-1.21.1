# Sim-U-Kraft-Extra 股票系统 - 产品需求文档

## Overview
- **Summary**: 在经济系统中新增股票交易系统，支持城市进行股票投资，包括买入、卖出、持仓管理、每日行情更新等功能
- **Purpose**: 丰富经济系统玩法，为城市提供投资渠道，增加策略深度
- **Target Users**: 城市管理者（市长或有权限的成员）

## Goals
- 实现股票列表展示和实时行情
- 实现买入卖出功能，包含交易手续费
- 实现持仓管理和历史记录
- 实现每日自动更新股票价格
- 实现市场指数和走势图
- 数据持久化存储
- 在经济系统GUI中添加股票入口

## Non-Goals (Out of Scope)
- 限价单、止损单等高级订单类型（第一阶段）
- 股票分红（第一阶段）
- 排行榜（第一阶段）
- 合并贷款和股票到统一面板（保持独立）

## Background & Context
- 当前经济系统已包含转账、交易、市场、贷款功能
- 城市资金通过 `SimuKraftCompat` 接口访问
- 贷款系统当前使用内存存储，需要改为持久化存储
- 游戏日通过 `level.getGameTime()` / 24000 计算

## Functional Requirements
- **FR-1**: 显示股票列表，包含名称、价格、涨跌额、涨跌幅
- **FR-2**: 买入股票功能，输入数量后扣除城市资金（含手续费）
- **FR-3**: 卖出股票功能，输入数量后增加城市资金（含手续费）
- **FR-4**: 显示持仓列表，包含股票名称、持仓数量、成本价、市值
- **FR-5**: 显示交易历史记录
- **FR-6**: 显示市场指数（综合指数）和走势图
- **FR-7**: 每日自动更新所有股票价格
- **FR-8**: 交易手续费计算（买入卖出各收取一定比例）
- **FR-9**: 数据持久化，服务器重启后数据不丢失

## Non-Functional Requirements
- **NFR-1**: 使用 NeoForge SavedData 实现数据持久化
- **NFR-2**: 价格波动合理，基于随机游走模型
- **NFR-3**: 手续费比例可配置（默认1%）
- **NFR-4**: 只有有权限的城市成员可以交易股票

## Constraints
- **Technical**: 依赖 `SimuKraftCompat` 接口访问城市数据和资金
- **Business**: 股票价格受市场指数影响
- **Dependencies**: 需要新增网络包和GUI界面

## Assumptions
- 游戏日 = level.getGameTime() / 24000
- 初始股票数量固定（约10-15只）
- 股票价格每天随机波动，幅度受市场指数影响
- 手续费按交易金额的百分比计算
- 持仓和交易历史按城市存储

## Acceptance Criteria

### AC-1: 股票列表显示
- **Given**: 玩家打开股票界面
- **When**: 界面加载完成
- **Then**: 显示所有股票的名称、价格、涨跌额、涨跌幅
- **Verification**: `human-judgment`

### AC-2: 买入股票
- **Given**: 城市有足够资金，股票存在
- **When**: 玩家输入数量并点击买入
- **Then**: 资金减少（含手续费），持仓增加
- **Verification**: `programmatic`

### AC-3: 卖出股票
- **Given**: 城市持有该股票，数量足够
- **When**: 玩家输入数量并点击卖出
- **Then**: 持仓减少，资金增加（含手续费）
- **Verification**: `programmatic`

### AC-4: 持仓管理
- **Given**: 城市持有股票
- **When**: 打开持仓页面
- **Then**: 显示所有持仓的详细信息（数量、成本、市值、盈亏）
- **Verification**: `human-judgment`

### AC-5: 每日价格更新
- **Given**: 游戏时间推进到新的一天
- **When**: 新游戏日开始
- **Then**: 所有股票价格自动更新，市场指数重新计算
- **Verification**: `programmatic`

### AC-6: 手续费计算
- **Given**: 进行股票交易
- **When**: 交易完成
- **Then**: 手续费正确扣除（买入卖出各1%）
- **Verification**: `programmatic`

### AC-7: 数据持久化
- **Given**: 服务器重启
- **When**: 重新进入游戏
- **Then**: 股票价格、持仓、交易历史保持不变
- **Verification**: `human-judgment`

### AC-8: 市场指数
- **Given**: 打开股票界面
- **When**: 查看市场指数
- **Then**: 显示综合指数和涨跌情况
- **Verification**: `human-judgment`

## Open Questions
- [ ] 初始股票如何生成？（预设固定股票列表）
- [ ] 价格波动范围多大？（默认±10%）
- [ ] 是否需要添加更多高级功能？（限价单、分红、排行榜）