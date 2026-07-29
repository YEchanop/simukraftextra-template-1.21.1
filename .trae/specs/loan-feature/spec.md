# Sim-U-Kraft-Extra 贷款功能 - 产品需求文档

## Overview
- **Summary**: 在经济系统GUI页面新增贷款功能，城市可以向系统贷款，30个游戏日还款，逾期每天递增2%利息
- **Purpose**: 为城市提供短期资金支持，增强经济系统玩法深度
- **Target Users**: 城市管理者（市长或有权限的成员）

## Goals
- 实现贷款申请功能，城市可以申请一定金额的贷款
- 实现贷款利息计算，30个游戏日还款期限，逾期每天递增2%
- 实现还款功能，城市可以随时偿还贷款（包括本金和利息）
- 在经济系统GUI中显示贷款状态和还款按钮

## Non-Goals (Out of Scope)
- 不支持多次贷款（一次只能有一笔贷款）
- 不支持部分还款（必须一次性还清）
- 不支持提前还款优惠

## Background & Context
- 当前经济系统已包含转账、交易、市场功能
- 城市资金通过 `SimuKraftCompat` 接口访问
- 游戏日通过 `level.getGameTime()` / 24000 计算
- 需要保存贷款数据到城市数据中

## Functional Requirements
- **FR-1**: 城市可以申请贷款，输入贷款金额
- **FR-2**: 贷款有30个游戏日的还款期限
- **FR-3**: 逾期后每天利息递增2%
- **FR-4**: 城市可以随时点击还款按钮偿还贷款
- **FR-5**: 经济系统GUI显示当前贷款状态（金额、到期日、利息、是否逾期）

## Non-Functional Requirements
- **NFR-1**: 贷款数据持久化存储
- **NFR-2**: 利息计算准确，基于游戏日计算
- **NFR-3**: 只有有权限的城市成员可以申请贷款

## Constraints
- **Technical**: 依赖 `SimuKraftCompat` 接口访问城市数据和资金
- **Business**: 一次只能有一笔贷款
- **Dependencies**: 需要新增网络包和GUI界面

## Assumptions
- 游戏日 = level.getGameTime() / 24000
- 贷款利息按复利计算（每天在当前欠款基础上增加2%）
- 还款时需要城市资金 >= 总欠款（本金+利息）

## Acceptance Criteria

### AC-1: 贷款申请
- **Given**: 玩家有权限且城市无未还清贷款
- **When**: 玩家在贷款界面输入金额并点击申请
- **Then**: 贷款成功，城市资金增加，记录贷款信息
- **Verification**: `programmatic`

### AC-2: 还款期限提醒
- **Given**: 城市有未还清贷款
- **When**: 打开经济系统界面
- **Then**: 显示贷款金额、剩余还款天数、当前利息
- **Verification**: `human-judgment`

### AC-3: 逾期利息计算
- **Given**: 贷款已超过30个游戏日
- **When**: 游戏时间推进
- **Then**: 每天利息自动增加2%
- **Verification**: `programmatic`

### AC-4: 还款功能
- **Given**: 城市有未还清贷款且资金足够
- **When**: 玩家点击还款按钮
- **Then**: 贷款还清，扣除相应资金，显示还款成功
- **Verification**: `programmatic`

### AC-5: 资金不足提示
- **Given**: 城市资金不足以偿还贷款
- **When**: 玩家点击还款按钮
- **Then**: 显示资金不足提示，贷款状态不变
- **Verification**: `human-judgment`

## Open Questions
- [ ] 贷款金额是否有上限？（默认无上限，但可配置）
- [ ] 是否需要添加贷款历史记录？