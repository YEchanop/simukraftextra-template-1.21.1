# 道路线段拉伸建造 Spec

## Why
当前建造系统基于建筑结构文件（.nbt），适合房屋等固定形状建筑。但道路建造需要沿一条线重复铺设相同截面（如路面+路基），手动逐段放置效率极低。需要一种"框选截面 → 拉伸成线段"的快速建造方式，并参考天际线2的道路模板系统，提供多种预设道路模板供玩家选择。

## What Changes
- 新增"道路建造盒"概念：玩家框选一小段截面（如1×3×1的路面结构），然后沿指定方向拉伸成任意长度的道路
- 新增道路模板系统：内置多种预设模板（参考天际线2分类），支持自定义模板
- 新增道路建造工具/指令：`/simukraft road` 系列指令
- 新增道路建造界面：模板选择、方向、长度的GUI
- 道路建造盒与现有建造材料供应系统对接，自动购买所需材料

## Impact
- Affected specs: 建造材料供应系统（BuilderSupply）需识别道路建造任务
- Affected code: SimuKraftCompat（反射获取建造任务）、BuilderSupplyTickHandler、ScheduleManager
- 依赖主模组的建造盒（BuildBox）系统，需等主模组提供道路盒API

## ADDED Requirements

### Requirement: 道路模板系统
系统 SHALL 提供多种预设道路模板，参考天际线2的道路分类体系。

#### Scenario: 预设模板列表
- **WHEN** 玩家打开道路建造界面
- **THEN** 系统展示以下预设模板分类：
  - **小路**：砂砾小路（1格宽）、土路（1格宽）、木板路（1格宽）
  - **普通道路**：2车道道路（3格宽，中间路面两侧人行道）、2车道带绿化带（5格宽）
  - **大道**：4车道道路（5格宽）、4车道带绿化带（7格宽）、6车道道路（7格宽）
  - **高速公路**：2车道高速（3格宽，无行人区）、3车道高速（5格宽）
  - **人行道**：纯人行道（1格宽）、带灯人行道（1格宽）
  - **桥梁**：2车道木桥、4车道石桥

#### Scenario: 模板截面结构
- **WHEN** 玩家选择某个预设模板
- **THEN** 系统展示该模板的截面方块布局（如2车道道路 = 石头|平滑石头|石头|平滑石头|石头，两侧各一行石头台阶做人行道）

#### Scenario: 自定义模板
- **WHEN** 玩家使用道路工具框选一段截面
- **THEN** 系统记录该区域内的方块作为自定义模板，玩家可命名保存

#### Scenario: 模板存储
- **WHEN** 玩家保存自定义模板
- **THEN** 模板以JSON格式存储在 `config/simukraftextra/road_templates/` 目录下，重启后保留

### Requirement: 道路截面框选
系统 SHALL 提供让玩家框选一小段方块截面作为道路模板的功能。

#### Scenario: 框选截面
- **WHEN** 玩家使用道路工具选择两个对角点
- **THEN** 系统记录该区域内的方块作为道路截面模板

### Requirement: 线段拉伸
系统 SHALL 提供将截面模板沿指定方向拉伸指定长度的功能。

#### Scenario: 拉伸道路
- **WHEN** 玩家指定方向（东/西/南/北）和长度
- **THEN** 系统将截面模板沿该方向复制延伸，生成完整道路结构

#### Scenario: 材料计算
- **WHEN** 道路拉伸长度确定后
- **THEN** 系统根据截面模板 × 长度计算总材料需求

### Requirement: 小键盘快捷操作
系统 SHALL 提供小键盘按键用于道路预览和放置操作，无需打开GUI即可快速操作。

#### Scenario: 小键盘按键映射
- **WHEN** 玩家手持道路工具
- **THEN** 以下小键盘按键生效：
  - **Numpad 8** — 向北预览/延伸
  - **Numpad 2** — 向南预览/延伸
  - **Numpad 4** — 向西预览/延伸
  - **Numpad 6** — 向东预览/延伸
  - **Numpad +** — 增加预览长度（+1格）
  - **Numpad -** — 减少预览长度（-1格）
  - **Numpad Enter** — 确认放置，创建道路建造任务
  - **Numpad 0** — 取消预览/清除
  - **Numpad 5** — 切换模板（循环切换已选模板列表）

#### Scenario: 预览模式
- **WHEN** 玩家按方向键（Numpad 8/2/4/6）选择方向
- **THEN** 系统在世界中以半透明方块预览道路走向和范围，按 +/- 调整长度实时更新预览

#### Scenario: 确认放置
- **WHEN** 预览满意后按 Numpad Enter
- **THEN** 系统创建道路建造任务，预览消失

### Requirement: 道路建造任务
系统 SHALL 将道路建造创建为建造任务，与现有建造市民系统对接。

#### Scenario: 创建道路任务
- **WHEN** 玩家确认道路参数后
- **THEN** 系统创建道路建造任务，分配给建造市民执行

#### Scenario: 材料自动供应
- **WHEN** 道路建造任务激活
- **THEN** BuilderSupply 自动识别并供应道路所需材料

### Requirement: 道路建造指令
系统 SHALL 提供道路建造相关指令。

#### Scenario: 创建道路
- **WHEN** 玩家执行 `/simukraft road create <模板名> <方向> <长度>`
- **THEN** 系统使用指定模板创建道路建造任务

#### Scenario: 查看状态
- **WHEN** 玩家执行 `/simukraft road status`
- **THEN** 系统显示当前所有道路建造任务的进度

#### Scenario: 列出模板
- **WHEN** 玩家执行 `/simukraft road list`
- **THEN** 系统列出所有可用模板（预设+自定义）

#### Scenario: 保存自定义模板
- **WHEN** 玩家执行 `/simukraft road save <名称>`
- **THEN** 系统将当前框选的截面保存为自定义模板

## MODIFIED Requirements

### Requirement: 建造材料供应
现有 BuilderSupplyTickHandler 需扩展以识别道路建造任务类型，除了建筑结构任务外还需处理道路拉伸任务。道路任务的材料需求计算方式为：截面材料 × 拉伸长度。

## REMOVED Requirements
（无）
