# 道路模板编辑器 UI 重构 Spec

## Why
当前 `RoadBlueprintExportScreen` 在视觉风格、3D 预览效果、树形列表交互和右键菜单方面与参考项目 `SimCityExpansion` 的设计存在明显差距。用户要求参考该项目的 UI 设计理念对编辑器进行大规模重构。

## What Changes
- **配色主题重构**：采用 SimCityExpansion 的深色半透明面板风格（`PANEL_BG=0xA0000000`, `PREVIEW_BG=0x30000000`, `BORDER=0xFF999999`），替换现有亮色主题
- **3D 预览重构**：改用等轴测立方体渲染（IsoPreview 风格），使用画家算法进行体素绘制，支持面着色（顶面最亮、左面中等、右面最暗）
- **树形列表重构**：改进分类树的缩进、展开箭头、悬停/选中高亮效果，参考 TreeView 实现
- **右键上下文菜单**：添加右键菜单支持（复制、删除、导出），参考 ContextMenu 实现
- **布局比例调整**：右侧信息面板宽度增至 200px，统一间距常量（PAD=10, GAP=4），优化底部按钮栏

## Impact
- Affected code:
  - `RoadBlueprintExportScreen.java` — 主要重构对象
  - 可能新增辅助类：`IsoPreviewRenderer.java`（等轴测渲染工具）、`MiniContextMenu.java`（迷你上下文菜单）

## ADDED Requirements

### Requirement: 等轴测 3D 预览
编辑器 SHALL 使用等轴测立方体渲染器替代 BlockRenderDispatcher 进行 3D 预览。

#### Scenario: 等轴测渲染效果
- **WHEN** 用户选中一个模板
- **THEN** 预览区显示由彩色立方体组成的等轴测 3D 视图，每个立方体有三个可见面（顶面最亮、左面中等、右面最暗），立方体间有黑色边线

#### Scenario: 画家算法排序
- **WHEN** 渲染多个方块
- **THEN** 按照绘制顺序（从远到近：z+x 降序）绘制，确保遮挡关系正确

#### Scenario: 预览缩放
- **WHEN** 模板尺寸较大
- **THEN** 自动调整立方体尺寸使整个预览适配预览区域，最长边约 150 像素

### Requirement: 右键上下文菜单
编辑器 SHALL 在模板条目上支持右键上下文菜单。

#### Scenario: 右键显示菜单
- **WHEN** 用户在模板列表条目上右键点击
- **THEN** 在点击位置弹出上下文菜单，包含「复制」「删除」「导出」选项

#### Scenario: 点击外部关闭
- **WHEN** 用户点击菜单外部区域
- **THEN** 上下文菜单自动关闭

### Requirement: 深色半透明面板主题
编辑器 SHALL 采用深色半透明面板风格。

#### Scenario: 面板样式
- **WHEN** 渲染面板
- **THEN** 面板使用 0xA0000000 半透明黑色填充，1px 灰色边框（0xFF999999），预览区使用更透明的 0x30000000

#### Scenario: 文字色彩
- **WHEN** 渲染文字
- **THEN** 标题使用白色（0xFFFFFFFF），标签使用灰色（0xFFC0C0C0），提示文字使用暗灰（0xFF808080）

### Requirement: 改进的树形列表
编辑器 SHALL 提供更精致的树形列表交互。

#### Scenario: 展开/折叠指示
- **WHEN** 分类可展开/折叠
- **THEN** 显示 ▶/▼ 箭头指示器，缩进使用 10px 间距

#### Scenario: 选中高亮
- **WHEN** 用户选中模板
- **THEN** 选中行使用半透明白色背景（0x70FFFFFF）高亮

#### Scenario: 悬停反馈
- **WHEN** 鼠标悬停在模板条目上
- **THEN** 悬停行使用 0x40FFFFFF 背景高亮

## MODIFIED Requirements

### Requirement: 3D 预览交互
预览区 SHALL 保留鼠标拖拽旋转功能，但使用等轴测渲染替代模型渲染。

#### Scenario: 拖拽旋转
- **WHEN** 用户在预览区拖拽
- **THEN** 视角可以旋转，X 轴限制在 ±89°

### Requirement: 右侧面板布局
右侧面板宽度 SHALL 调整为 200px（或窗口的 30%），预览区高度至少 80px。

## REMOVED Requirements

### Requirement: BlockRenderDispatcher 3D 渲染（已替换）
**Reason**: 参考项目的等轴测立方体渲染在 GUI 中性能更好、无渲染层依赖、不阻塞主线程，且视觉风格统一
**Migration**: 改用 IsoPreview 风格渲染器，保留用户交互功能
