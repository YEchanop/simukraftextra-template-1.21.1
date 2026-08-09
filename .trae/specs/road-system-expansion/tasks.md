# 道路系统扩展方向 - Implementation Plan

## [ ] Task 1: 路口模板数据模型与加载
- **Priority**: high
- **Depends On**: None
- **Description**:
  - 在 `RoadTemplate` 中扩展路口模板的 Record 结构，新增 `connections` 字段表示 4 方向接口
  - 在 `RoadTemplateManager.loadTemplate()` 中识别路口模板类型
  - 创建 `IntersectionTemplate` 子 Record，包含 `type`（T/CROSS/ROUNDABOUT）、`connections`、`centerBlock`
  - 在 JSON 解析中支持 `"intersection"` 字段
- **Acceptance Criteria Addressed**: AC-E1.1, AC-E1.2
- **Test Requirements**:
  - `programmatic` TR-1.1: 加载含 `"intersection": "T"` 的 JSON 返回合法 IntersectionTemplate
  - `programmatic` TR-1.2: 路口模板 `getAllBlocks()` 返回路口区域所有方块坐标
  - `human-judgement` TR-1.3: 路口模板在 RoadBlueprintExportScreen 中正确显示
- **Notes**: 路口模板复用现有 RoadTemplate 字段，通过新增 `intersection` 字段区分

## [ ] Task 2: 路口生成与自动衔接逻辑
- **Priority**: high
- **Depends On**: Task 1
- **Description**:
  - 扩展 `RoadStretchService` 新增 `generateIntersectionBlocks()` 方法
  - 实现 3 种路口类型：T（三路）、CROSS（四路）、ROUNDABOUT（环形）
  - 路口自动检测相邻方向已有道路段并对齐
  - 创建 `IntersectionPatterns` 工具类管理路口预设图案
- **Acceptance Criteria Addressed**: AC-E1.1, AC-E1.2
- **Test Requirements**:
  - `programmatic` TR-2.1: T型路口在 EAST-WEST 道路中点生成 NORTH 岔路
  - `programmatic` TR-2.2: 十字路口生成方块无重叠（BlockPos 去重验证）
  - `human-judgement` TR-2.3: 环形路口视觉上环行流畅，无尖角
- **Notes**: 路口尺寸 ≤ 7x7，使用缓存优化生成性能

## [ ] Task 3: 多段路径数据模型与编辑器
- **Priority**: high
- **Depends On**: None
- **Description**:
  - 创建 `RoadPath` Record，包含 `waypoints: List<Waypoint>` 和 `segments: List<Segment>`
  - `Waypoint` 含 `position`、`templateId`、`direction`
  - `Segment` 含 `from`、`to`、`templateId`、`curveMode`、`slopeMode`
  - 在 `RoadBlueprintExportScreen` 中新增"路径设计"模式
  - 支持拖拽拐点、选择各段模板、自动计算段间过渡
- **Acceptance Criteria Addressed**: AC-E2.1, AC-E2.2
- **Test Requirements**:
  - `programmatic` TR-3.1: 3 个拐点的路径生成 2 段道路，段间无缝衔接
  - `programmatic` TR-3.2: 路径材料统计 = 各段材料之和
  - `human-judgement` TR-3.3: 路径编辑器 GUI 直观，拖拽流畅
- **Notes**: 可作为独立 Screen 或嵌入现有编辑器

## [ ] Task 4: 车道标记系统
- **Priority**: medium
- **Depends On**: None
- **Description**:
  - 扩展 `RoadTemplate` 新增 `markings: List<Marking>` 字段
  - `Marking` Record：`type`（LANE_DASHED/LANE_SOLID/CROSSWALK/ARROW）、`xOffset`、`yOffset`、`width`、`spacing`
  - 在 `RoadStretchService.generateBlocks()` 中为每段道路附加标记方块
  - 标记方块使用白色/灰色 concrete 或 chalk
- **Acceptance Criteria Addressed**: AC-E3.1, AC-E3.2
- **Test Requirements**:
  - `programmatic` TR-4.1: 车道线（虚线）按 period 在路面上生成
  - `programmatic` TR-4.2: 斑马线在指定位置生成横向条纹
  - `human-judgement` TR-4.3: 标记视觉效果自然，与路面颜色对比清晰
- **Notes**: 标记层高度与路面相同（y=0），使用 periodic 生成

## [ ] Task 5: 多结构文件（MCSTRUCT）支持
- **Priority**: medium
- **Depends On**: None
- **Description**:
  - 扩展 JSON 解析支持 `"structures"` 数组字段
  - 每个结构条目含 `"file"`、`"`direction` 过滤条件
  - 支持加载 MCSTRUCT 格式（block 存储在 NBT 列表中）
  - 在 `RoadTemplate.loadBlocksFromNbt()` 中增加 MCSTRUCT 解析路径
- **Acceptance Criteria Addressed**: AC-E4.1, AC-E4.2
- **Test Requirements**:
  - `programmatic` TR-5.1: `structures` 数组中每个文件按配置加载
  - `programmatic` TR-5.2: MCSTRUCT 格式文件正确解析 block 列表
  - `human-judgement` TR-5.3: 编辑器下拉选择结构文件时显示方向选项
- **Notes**: 格式兼容性通过文件头 magic number 检测

## [ ] Task 6: 撤销/重做栈（核心保障功能）
- **Priority**: high（核心保障——玩家敢用道路系统的前提）
- **Depends On**: None
- **Description**:
  - 创建 `RoadUndoStack` 类，管理 `List<UndoEntry>`
  - `UndoEntry` 含 `blocksPlaced: Map<BlockPos, BlockState>`（放置的新方块）和 `blocksOverwritten: Map<BlockPos, BlockState>`（被替换的原方块）
  - 创建 `UndoPacket` 网络包，客户端请求撤销/重做
  - 在 `RoadStretchService`/路口/路径生成前记录原始方块状态
  - 实现 `undo()`：恢复被替换方块，清除新放置方块
  - 实现 `redo()`：重新放置新方块，再次替换原方块
  - 默认栈深度 10，可通过 Config 配置
  - 支持跨操作链式撤销（道路→路口→撤销→道路→...）
- **Acceptance Criteria Addressed**: AC-E5.1, AC-E5.2, AC-E5.3, AC-E5.4
- **Test Requirements**:
  - `programmatic` TR-6.1: 3 次操作后撤销 3 次，所有方块回退到原始状态
  - `programmatic` TR-6.2: 重做恢复撤销的方块
  - `programmatic` TR-6.3: 栈深度超过 10 时最早操作被 FIFO 丢弃
  - `programmatic` TR-6.4: 撤销恢复原始地形（回填被替换的草方块/土方块），而非空气
  - `programmatic` TR-6.5: 跨操作撤销：生成道路→生成路口→撤销两次 → 回到初始状态
  - `human-judgement` TR-6.6: 撤销/重做响应无卡顿，Chat 反馈清晰（"已撤销：道路生成（120 方块）"）
- **Notes**: 仅追踪玩家通过道路系统放置的方块，不追踪手动放置/自然变化。撤销必须恢复原始地形（undo 前是什么方块，undo 后就回到什么方块）

## [ ] Task 7: 集成测试与文档更新
- **Priority**: medium
- **Depends On**: Task 1, 2, 3, 4, 5, 6
- **Description**:
  - 为每个扩展方向编写单元测试
  - 更新 `xy.md` 架构文档
  - 编写示例模板文件（T型路口、十字、车道标记等）
- **Acceptance Criteria Addressed**: AC-E1.1 through AC-E5.3
- **Test Requirements**:
  - `programmatic` TR-7.1: 所有单元测试通过
  - `human-judgement` TR-7.2: 文档清晰记录新扩展的使用方式
