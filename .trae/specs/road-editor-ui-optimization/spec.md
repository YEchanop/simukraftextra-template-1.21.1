# 道路模板编辑器 UI 大规模优化 Spec

## Why
当前 `RoadBlueprintExportScreen` 存在三类问题：
1. **视觉风格不统一**：与 `RoadTemplateSelectScreen` 的配色方案存在明显差异（背景色、强调色、文字色、边框色均不同），导致两个界面切换时视觉割裂。
2. **性能瓶颈**：`render()` 每帧重新计算模板分组、过滤列表、滚动条范围和 EditBox 位置，造成不必要的 CPU 开销。
3. **交互体验不足**：缺少实时 JSON 校验反馈、模板预览、键盘快捷键、模板复制等常用功能。

## What Changes
- **统一配色方案**：将编辑器颜色常量与模板选择界面统一，采用同一套色板
- **性能优化**：缓存模板分组/过滤结果，仅在数据变化时重新计算；减少每帧的冗余计算
- **布局优化**：改善左右面板比例、折叠分区行为、滚动条交互
- **功能增强**：
  - 实时 JSON 校验反馈（输入时即时提示格式错误）
  - 编辑器内嵌模板截面预览（2D 彩色网格）
  - 键盘快捷键（Ctrl+S 保存、Ctrl+N 新建、Esc 退出编辑）
  - 模板复制功能（一键复制现有模板为基础创建新模板）
  - 右键上下文菜单（复制、删除、导出）

## Impact
- Affected specs: road-stretch-build（道路系统基础功能）
- Affected code:
  - `RoadBlueprintExportScreen.java` — 主要修改对象，涉及颜色常量、render 逻辑、缓存机制、交互处理
  - `RoadTemplateSelectScreen.java` — 参照其配色方案，可能微调以达成统一

## ADDED Requirements

### Requirement: 统一视觉风格
编辑器界面 SHALL 与模板选择界面使用统一的配色方案和视觉语言。

#### Scenario: 配色统一
- **WHEN** 玩家在模板选择界面和编辑器界面之间切换
- **THEN** 两个界面使用相同的背景色、强调色、文字色、边框色，视觉过渡自然

#### Scenario: 视觉层次清晰
- **WHEN** 玩家查看编辑器界面
- **THEN** 选中项有白色/浅色背景高亮，折叠分区标题有蓝色左侧强调条，按钮使用统一的蓝色主题

### Requirement: 实时 JSON 校验
编辑器 SHALL 在用户编辑 Layers JSON 或 Blocks JSON 时提供实时格式校验反馈。

#### Scenario: 输入合法 JSON
- **WHEN** 用户在 JSON 编辑框中输入合法的 JSON 内容
- **THEN** 编辑框边框显示为正常颜色，无错误提示

#### Scenario: 输入非法 JSON
- **WHEN** 用户输入的 JSON 存在语法错误（如缺少引号、括号不匹配）
- **THEN** 编辑框边框变为红色，并在下方显示简短的错误信息

### Requirement: 模板截面预览
编辑器 SHALL 在右侧面板显示当前编辑模板的 2D 截面预览。

#### Scenario: 显示截面预览
- **WHEN** 用户选中或编辑一个模板
- **THEN** 在编辑器顶部或底部显示该模板截面的 2D 彩色网格预览（每个方块用对应颜色表示）

#### Scenario: 实时更新预览
- **WHEN** 用户修改 Layers JSON 或 Blocks JSON
- **THEN** 截面预览实时更新，反映修改后的方块布局

### Requirement: 键盘快捷键
编辑器 SHALL 支持常用键盘快捷键操作。

#### Scenario: 保存快捷键
- **WHEN** 用户在编辑模式下按 Ctrl+S
- **THEN** 触发保存操作（等同于点击"保存修改"按钮）

#### Scenario: 新建快捷键
- **WHEN** 用户按 Ctrl+N
- **THEN** 触发新建模板操作（等同于点击"+ 新建模板"按钮）

#### Scenario: 退出编辑快捷键
- **WHEN** 用户在编辑模式下按 Esc
- **THEN** 退出编辑模式（等同于点击"取消编辑"按钮）

### Requirement: 模板复制功能
编辑器 SHALL 提供一键复制现有模板的功能。

#### Scenario: 复制模板
- **WHEN** 用户选中一个模板并点击"复制"按钮
- **THEN** 以该模板为基础创建一个新模板编辑状态，ID 清空等待用户输入，其他字段保留原值

### Requirement: 性能缓存
编辑器 SHALL 缓存模板分组和过滤结果，避免每帧重新计算。

#### Scenario: 数据未变化时使用缓存
- **WHEN** 模板列表、搜索文本、分类展开状态均未变化
- **THEN** 渲染时使用缓存的分组结果和过滤列表，不重新计算

#### Scenario: 数据变化时刷新缓存
- **WHEN** 搜索文本改变、分类展开/折叠、模板保存/删除/新建
- **THEN** 标记缓存为脏，下一帧渲染时重新计算并更新缓存

## MODIFIED Requirements

### Requirement: 布局优化
编辑器布局 SHALL 改善左右面板比例和滚动条交互体验。

#### Scenario: 面板比例
- **WHEN** 窗口尺寸变化
- **THEN** 左侧面板宽度约为总宽度的 35%-40%，右侧编辑器占据剩余空间，确保编辑字段有足够宽度

#### Scenario: 滚动条交互
- **WHEN** 用户拖拽左侧滚动条
- **THEN** 滚动条响应灵敏，点击区域宽度至少 10 像素，拖拽时有视觉高亮反馈

#### Scenario: 折叠分区行为
- **WHEN** 用户点击折叠分区标题
- **THEN** 分区内容平滑隐藏/显示，EditBox 位置正确更新，不出现重叠或错位

## REMOVED Requirements
（无）
