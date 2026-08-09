# 道路系统扩展方向 - Product Requirement Document

## Overview
- **Summary**: 基于现有的道路系统（截面拉伸 + 模板驱动架构），分析并规划未来 5 个扩展方向，覆盖路口系统、道路网络连接、车道标记、多段路径设计和撤销重做等核心能力。
- **Purpose**: 现有系统已实现单段道路的生成（直线/坡度/曲线）、模板编辑、蓝图导入导出等基础能力。为提升系统的实用性和创造力，需扩展到支持复杂道路网络构建场景。
- **Target Users**: Minecraft 模组开发者、建造服务器管理员、城市建造爱好者。

## Goals
- [E1] 实现 T型、十字、环形三种路口模板的自动生成与衔接
- [E2] 支持多段道路路径设计，拖拽设置拐点，自动计算段间衔接
- [E3] 新增车道标记（车道线、斑马线、箭头指示）系统
- [E4] 支持 MCSTRUCT 结构块格式作为附加数据来源
- [E5] 引入撤销/重做栈，支持构建操作的回退

## Non-Goals (Out of Scope)
- 不修改现有模板格式的向后兼容性
- 不引入 GUI 跨平台渲染引擎重构
- 不实现在线服务器/客户端同步的蓝图分享市场
- 不重构底层 BlockState 序列化机制

## Background & Context
### 现有能力
- 数据格式：layers（密集网格）、blocks（稀疏列表+period）、NBT 结构引用
- 生成模式：直线水平、坡度（FLAT/TERRAIN/FIXED_ANGLE）、曲线（BEZIER/ARC）
- 编辑器：7 个分区、JSON 实时验证、滚动支持
- 外部接口：/simukraft road list/create 指令、CreateRoadTaskPacket 网络包
- 文件 IO：JSON+NBT 配对、structure 引用、ZIP 蓝图导入导出

### 技术约束
- Minecraft 1.21.1 + NeoForge 框架
- BlockPos/Direction 作为坐标系统
- 服务端通过 CreateRoadTaskPacket 接收客户端请求
- 模板以 `.json` + `.nbt` 文件对形式存储

## Functional Requirements

### E1: 路口系统
- **FR-E1.1**: 支持 T型路口模板的定义与加载
- **FR-E1.2**: 支持十字（十字路口）模板的定义与加载
- **FR-E1.3**: 支持环形路口模板的定义与加载
- **FR-E1.4**: 路口模板包含 4 个方向的接口定义（N/S/E/W）
- **FR-E1.5**: 路口自动识别相邻道路段并连接

### E2: 多段路径设计
- **FR-E2.1**: 支持在一个构建任务中设置多个拐点（waypoint）
- **FR-E2.2**: 段与段之间自动生成平滑过渡
- **FR-E2.3**: 支持不同段使用不同模板
- **FR-E2.4**: 路径总长度自动计算，材料统计准确

### E3: 车道标记系统
- **FR-E3.1**: 支持白色/黄色车道线（连续/虚线）
- **FR-E3.2**: 支持斑马线（人行横道）
- **FR-E3.3**: 支持方向箭头指示（直行/转弯）
- **FR-E3.4**: 车道标记数据内联在模板的新字段 `markings` 中

### E4: 多段路径设计
- **FR-E4.1**: 支持 `structures` 数组格式，可引用多个 NBT 结构
- **FR-E4.2**: 支持 MCSTRUCT 块状态格式（`minecraft:block` 前缀）
- **FR-E4.3**: 结构文件可按方向（正面/背面/左侧/右侧）选择加载

### E5: 撤销/重做（核心保障功能）
- **背景**: 道路系统每次操作可放置数十到数千方块，一旦方向错误、模板选择错误或长度设置错误，手动拆除成本极高。撤销功能是玩家敢用、愿意用道路系统的前提保障。
- **FR-E5.1**: 每次道路生成操作记录 BlockPos 变更列表（放置了哪些方块、原方块是什么）
- **FR-E5.2**: 支持撤销最近 N 次操作（N 可配置，默认 10）
- **FR-E5.3**: 重做恢复撤销的操作
- **FR-E5.4**: 撤销/重做通过数据包批量发送到服务端
- **FR-E5.5**: 撤销操作恢复原始地形（回填被替换的方块），而非简单放置空气
- **FR-E5.6**: 支持跨操作撤销（如：生成道路→生成路口→撤销两次可回到初始状态）

## Non-Functional Requirements
- **NFR-1**: 路口生成性能：单路口（≤ 2000 blocks）生成时间 ≤ 50ms
- **NFR-2**: 多段路径（≤ 20 段）总生成时间 ≤ 500ms
- **NFR-3**: 所有新功能保持与现有 `.json` 模板格式向后兼容
- **NFR-4**: 撤销栈最多保留 10 次操作，内存占用 ≤ 64MB

## Constraints
- **Technical**: Minecraft 1.21.1 API，BlockState 不可变性（每次放置新实例）
- **Business**: 需兼容现有预设模板（sidewalk、path、road、bridge 等）
- **Dependencies**: 依赖 SimuKraftCompat.createRoadBuildTask 作为实际方块放置入口

## Assumptions
- 路口生成时已有至少一条相邻道路段存在
- 车道标记使用 Carpet/Chalk 等非实体方块实现（或直接方块染色）
- MCSTRUCT 格式使用标准 Minecraft 结构块的序列化规范
- 撤销操作仅支持玩家自己的构建操作，不追踪自然方块变更

## Acceptance Criteria

### AC-E1.1: T型路口生成
- **Given**: 已存在一条 EAST-WEST 方向的道路
- **When**: 玩家选择 T型路口模板，放置在道路中点
- **Then**: 路口正确连接现有道路，并生成 NORTH 方向的岔路
- **Verification**: `programmatic`
- **Notes**: 通过 BlockPos 断言验证路口方块的正确位置

### AC-E1.2: 十字路口生成
- **Given**: 已存在两条正交道路
- **When**: 玩家选择十字路口模板，放置在交叉点
- **Then**: 路口方块正确填充交叉区域，无悬空/重叠
- **Verification**: `programmatic`

### AC-E2.1: 多段路径
- **Given**: 玩家设置 3 个拐点 A→B→C
- **When**: 选择自动路径生成
- **Then**: 生成 A→B 和 B→C 两段道路，B 点无缝衔接
- **Verification**: `programmatic`

### AC-E3.1: 车道线标记
- **Given**: 一个配置了 `markings` 的模板
- **When**: 生成道路
- **Then**: 车道线方块正确放置在路面上
- **Verification**: `programmatic`

### AC-E5.1: 撤销恢复原始地形
- **Given**: 草方块地形上生成了 120 方块的道路
- **When**: 玩家按撤销
- **Then**: 所有方块回到草方块状态（原始地形完全恢复）
- **Verification**: `programmatic`

### AC-E5.2: 跨操作撤销链
- **Given**: 玩家依次执行：生成道路→生成路口→生成第二条道路
- **When**: 连续撤销 3 次
- **Then**: 回到初始状态，无任何方块变更
- **Verification**: `programmatic`

### AC-E5.3: 重做恢复
- **Given**: 玩家撤销了 1 次操作
- **When**: 玩家按重做
- **Then**: 被撤销的道路/路口重新生成
- **Verification**: `programmatic`

### AC-E5.4: 栈深度限制
- **Given**: 玩家执行了 12 次操作
- **When**: 玩家撤销 12 次
- **Then**: 前 2 次操作因栈溢出无法撤销（最多保留 10 次）
- **Verification**: `programmatic`

### AC-E5.5: 撤销性能
- **Given**: 一次操作放置了 2000 方块
- **When**: 玩家按撤销
- **Then**: 撤销完成时间 ≤ 200ms，无卡顿
- **Verification**: `programmatic`

## Open Questions
- [ ] 路口与道路段的衔接是否需要玩家手动对齐？还是自动匹配？
- [ ] 车道标记的方块选择（白/ concrete / 染色羊毛 / 其他）？
- [ ] 撤销操作是否支持跨会话持久化？
- [ ] MCSTRUCT 格式是否需要支持 1.20+ 新的 block 序列化？
