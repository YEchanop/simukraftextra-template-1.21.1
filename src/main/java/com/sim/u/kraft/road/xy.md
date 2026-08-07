# 道路系统功能与架构总结

## 1. 概述
道路系统实现了"截面拉伸"核心机制，允许玩家通过选择预设或自定义模板，在 Minecraft 世界中快速构建道路网络。系统支持直线、坡度、曲线三种生成模式，并提供了所见即所得的在线模板编辑与批量导出功能。

## 2. 核心特性
*   **混合数据驱动**：支持 `layers`（密集网格）、`blocks`（稀疏列表，含 `period` 周期）和 `.nbt`（原生结构）三种数据格式定义道路截面。
*   **周期方块支持**：通过 `period` 字段支持路灯、栏杆等周期性装饰物的自动生成，避免在 NBT 文件中冗余定义。
*   **在线模板编辑器**：提供完整的 GUI 界面，支持新建、编辑、删除和保存 `.json` 模板文件，所有分区始终展开以确保操作可达性。
*   **版本热更新**：内置 `version` 字段比对机制，自动覆盖旧版预设模板，同时保留用户自定义内容。
*   **经济系统集成**：支持固定价格（`amount`）或基于材料的动态计价，与商店系统对接实现自动购买。

## 3. 系统架构

### 3.1 文件结构
```
src/main/java/com/sim/u/kraft/road/
├── RoadTemplate.java              # 核心数据结构 (Record)
├── RoadTemplateManager.java       # 模板加载与版本管理
├── RoadTemplateSelectScreen.java  # 模板选择界面 (卡片网格+预览)
├── RoadBlueprintExportScreen.java # 模板编辑与批量管理界面 (核心)
├── RoadPreviewRenderer.java       # 世界中 3D 预览渲染
├── RoadStretchService.java        # 截面拉伸逻辑 (直线/坡度/曲线)
├── RoadCurveHelper.java           # 曲线计算工具
├── RoadFavorites.java             # 收藏管理
├── RoadBlueprintIO.java           # 蓝图导出/导入
├── SlopeMode.java                 # 坡度模式枚举
├── CurveMode.java                 # 曲线模式枚举
├── RoadCommand.java               # /simukraft road 指令
├── RoadToolState.java             # 运行时状态管理
└── network/
    └── CreateRoadTaskPacket.java  # 客户端→服务端网络包
```

### 3.2 数据流与交互流程
1.  **模板定义**：模板通过 `.json` 文件定义（支持 `layers`, `blocks`, `structure`）。
2.  **加载与管理**：`RoadTemplateManager` 从外部目录加载模板，执行版本检查，并提供查询 API。
3.  **UI 交互**：
    *   **选择阶段**：`RoadTemplateSelectScreen` 展示卡片网格，支持搜索、分类、分页和 3D 预览。
    *   **编辑阶段**：`RoadBlueprintExportScreen` 提供高级编辑功能，支持 JSON 格式校验、字段编辑和文件保存。
4.  **世界生成**：确认后，客户端发送 `CreateRoadTaskPacket` 到服务端。
5.  **方块生成**：`RoadStretchService` 解析参数，沿指定方向拉伸截面，处理坡度/曲线逻辑，调用 `SimuKraftCompat` 执行建造。

## 4. 核心模块详解

### 4.1 RoadTemplate (数据结构)
*   **Record 定义**：`id`, `category`, `displayName`, `author`, `description`, `version`, `amount`, `width`, `height`, `length`, `originOffset`, `layers`, `blocks`, `structureFile`。
*   **TemplateBlock**：嵌套 Record，包含 `x`, `y`, `z`, `period`, `state`。`period` 字段控制方块的生成周期（默认 1）。
*   **材料计算**：`calculateMaterials(length)` 方法考虑 `period` 字段，使用公式 `count = (length - z + period - 1) / period` 精确计算周期方块的数量。
*   **可用分类**：`road`, `path`, `avenue`, `highway`, `sidewalk`, `bridge`, `custom`。

### 4.2 RoadTemplateManager (管理器)
*   **加载逻辑**：优先从 `config/simukraftextra/road_templates/` 加载。
*   **版本更新**：`checkAndUpdatePresets()` 对比 JAR 内置版本与外部文件版本，仅当内置版本更高时才覆盖。
*   **保存逻辑**：`saveTemplateJson()` 在保存时自动将 `version` +1，防止用户修改被自动更新机制覆盖。

### 4.3 RoadStretchService (拉伸逻辑)
*   **核心循环**：遍历道路长度 `i`，对每个截面方块计算世界坐标。
*   **周期判断**：`if (tb.period() > 1 && (i - tb.z() + 10000) % tb.period() != 0) continue;`
*   **坡度支持**：将平面方块自动替换为楼梯/半砖，支持 `FLAT`, `TERRAIN`, `FIXED_ANGLE` 模式。
*   **曲线支持**：使用 `RoadCurveHelper` 计算贝塞尔/圆弧曲线路径，并沿路径放置截面。

### 4.4 RoadBlueprintExportScreen (编辑器)
这是功能最复杂的 UI 组件，主要特性包括：
*   **左右分栏布局**：左侧为模板树形列表（支持展开/折叠分类、多选、搜索），右侧为详细编辑器。
*   **7 个分区（始终展开）**：
    1.  **基本信息**：ID、名称、作者、分类（含可用值提示）、描述。
    2.  **价格与版本**：基础价、版本号。
    3.  **尺寸**：宽、高、长。
    4.  **结构文件 (.nbt)（可选）**：关联的 `.nbt` 文件名。
    5.  **原点偏移（可选）**：X, Y, Z 坐标。
    6.  **Layers JSON（密集网格，可选）**：`[["block_id","block_id"],...]` 格式，留空使用默认路面层。
    7.  **Blocks JSON（稀疏列表，可选）**：`[{"x":0,"y":1,"z":0,"period":5,"block":"id"}]` 格式，留空不生成额外方块。
*   **动态布局**：
    *   右侧编辑器支持独立的滚动条（支持鼠标拖拽和滚轮滚动）。
    *   列宽自适应窗口大小。
    *   面板背景完全不透明，避免视觉重叠。
*   **JSON 验证与解析**：
    *   内置 `parseLayersJson` 和 `parseBlocksJson` 方法。
    *   实时验证 JSON 格式，错误时在对应输入框下方显示错误提示。
    *   `blocksToJson` 方法序列化时自动处理 `period` 字段（仅当 `period > 1` 时输出）。
*   **批量操作**：
    *   支持多选模板进行批量删除。
    *   支持批量导出为 `.zip` 蓝图文件。
*   **保存逻辑**：
    *   `saveEditedTemplate()` 验证所有字段（ID 格式、数值范围）。
    *   保存成功后自动 `reload` 模板管理器。
*   **EditBox 交互**：
    *   点击输入框时手动计算光标位置，支持精确定位。
    *   鼠标拖动选中文字，支持复制/剪切操作。
    *   键盘事件优先转发给聚焦的 EditBox，确保输入无延迟。

## 5. 关键实现细节

### 5.1 周期方块 (Period)
*   **定义**：在 `blocks` 数组中，设置 `"period": N`。
*   **生成**：每 `N` 格生成一次。
*   **材料**：材料数量 = `ceil((总长度 - 起始Z) / N)`。
*   **示例**：`{"x": 1, "y": 1, "z": 0, "period": 5, "block": "minecraft:lantern"}` 表示在第 0, 5, 10... 格处放置灯笼。

### 5.2 JSON 格式说明
编辑器提供格式提示和 placeholder：
*   **Layers**：`[["block_id","block_id"],...]`
*   **Blocks**：`[{"x":0,"y":1,"z":0,"period":5,"block":"id"}]`
*   **period 可选**：每隔 N 格生成一次（默认 1）

### 5.3 坐标转换
*   **截面坐标** (x, y, z) → **世界坐标** (worldX, worldY, worldZ)
*   **方向处理**：根据 `direction` 计算 `crossDx`, `crossDz`，实现截面法向量与拉伸方向的垂直。

### 5.4 模板加载模式
系统支持三种模板数据来源，可灵活组合使用：

| 模式 | 文件结构 | 说明 |
|------|---------|------|
| **纯 JSON** | `template.json` | 方块数据内联在 JSON 的 `layers` 或 `blocks` 字段中 |
| **JSON + NBT（同名配对）** | `template.json` + `template.nbt` | JSON 只提供元数据，方块数据从同名 `.nbt` 文件加载 |
| **JSON + structure 引用** | `template.json` + `external.nbt` | JSON 中 `"structure": "external.nbt"` 指定外部 NBT 结构文件 |

**加载优先级**：
1. 若 JSON 包含 `layers`/`blocks` 字段 → 使用 JSON 内联数据
2. 若 JSON 包含 `structure` 字段 → 按引用文件路径加载 NBT
3. 若存在同名 `.nbt` 文件且 JSON 无数据字段 → 从同名 NBT 文件读取（推荐做法）

**示例 1**（纯 JSON —— 内联 layers + blocks）：
```
# sidewalk_lit.json —— 所有数据内联在 JSON 中
{
  "id": "sidewalk_lit",
  "category": "sidewalk",
  "displayName": "带灯人行道",
  "author": "SimUKraft",
  "version": 1,
  "preset": true,
  "layers": [
    ["minecraft:stone_bricks", "minecraft:stone_bricks"]
  ],
  "blocks": [
    {
      "x": 1,
      "y": 1,
      "z": 0,
      "period": 5,
      "block": "minecraft:lantern"
    }
  ]
}
# layers: 密集网格定义路面（layers[y][x]，y从下到上）
# blocks: 稀疏列表定义周期方块（路灯，每5格生成一个）
# 无需外部文件，单文件即可加载
```

**示例 2**（JSON + 同名 NBT 配对）：
```
# dirt_path.json —— 仅包含元数据
{
  "id": "dirt_path",
  "category": "path",
  "displayName": "土路",
  "author": "SimUKraft",
  "version": 1,
  "amount": 0
}

# dirt_path.nbt —— 方块数据由 NBT 结构文件提供
# 系统自动将同名的 .nbt 与 .json 关联
```

**示例 3**（JSON + structure 引用）：
```
# custom_road.json —— 通过 structure 字段引用外部 NBT
{
  "id": "custom_road",
  "category": "road",
  "displayName": "自定义道路",
  "author": "Player",
  "version": 1,
  "amount": 500,
  "structure": "my_road_schematic.nbt"
}

# my_road_schematic.nbt —— 与 JSON 同目录的 NBT 结构文件
# 系统通过 structure 字段定位并加载该 NBT 文件
# 适用于多个模板复用同一份结构文件的场景
```

### 5.5 滚动计算
*   右侧编辑器内容高度由各 section 累计得出。
*   `rightMaxScroll = max(0, contentEnd - visibleEnd)`
*   滚动范围每帧重新计算，并在渲染后 clamp。

## 6. 配置与扩展
*   **外部目录**：所有模板和配置均存储在 `config/simukraftextra/` 下，支持热更新。
*   **蓝图系统**：`.zip` 格式的蓝图文件可直接放入 `road_templates/` 目录进行加载，便于社区分享。
*   **配置开关**：通过 `Config.ENABLE_ROAD_MATERIAL` 等开关控制材料需求、自动购买等行为。

## 7. 总结
该道路系统通过模块化的设计、混合数据驱动的架构和完善的工具链（编辑器、预览、导出），为玩家提供了强大且易用的道路建造体验。其核心优势在于将复杂的体素构建过程抽象为简单的"模板选择+参数调整"流程，同时保留了极高的灵活性和扩展性。编辑器界面经过多轮迭代优化，确保了所有输入框的点击可达性、滚动流畅性和格式提示的准确性。
