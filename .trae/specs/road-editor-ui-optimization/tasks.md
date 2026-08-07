# Tasks

- [x] Task 1: 统一配色方案
  - [x] SubTask 1.1: 将 RoadBlueprintExportScreen 的颜色常量与 RoadTemplateSelectScreen 统一（背景色、强调色、文字色、边框色、金色等）
  - [x] SubTask 1.2: 调整选中项高亮风格（使用白色/浅色背景 + 蓝色左边框强调条）
  - [x] SubTask 1.3: 统一按钮风格（蓝色主题按钮）
  - [x] SubTask 1.4: 统一折叠分区标题样式（蓝色左侧强调条 + 统一字体颜色）

- [x] Task 2: 性能优化 — 缓存机制
  - [x] SubTask 2.1: 添加 `groupedTemplatesCache` 和 `filteredTemplatesCache` 字段及脏标记 `cacheDirty`
  - [x] SubTask 2.2: 在搜索文本变化、分类展开/折叠、模板保存/删除/新建时设置 `cacheDirty = true`
  - [x] SubTask 2.3: 在 `render()` 中检查 `cacheDirty`，仅在脏时重新计算分组和过滤，否则使用缓存
  - [x] SubTask 2.4: 将 `calculateMaxScroll()` 结果缓存，仅在缓存脏时重新计算
  - [x] SubTask 2.5: 避免在 `render()` 中每帧调用 `updateEditBoxPositions()`，仅在折叠状态变化时调用

- [x] Task 3: 实时 JSON 校验
  - [x] SubTask 3.1: 添加 `layersJsonValid` 和 `blocksJsonValid` 布尔字段及错误信息字段
  - [x] SubTask 3.2: 在 EditBox 的 `setResponder` 回调中触发 JSON 解析校验
  - [x] SubTask 3.3: 校验失败时将编辑框边框渲染为红色，并在下方显示错误信息
  - [x] SubTask 3.4: 校验成功时恢复正常边框颜色

- [x] Task 4: 模板截面 3D 预览
  - [x] SubTask 4.1: 在右侧编辑器顶部添加 3D 截面预览区域（高度 80 像素）
  - [x] SubTask 4.2: 使用 BlockRenderDispatcher.renderSingleBlock() 渲染真实 3D 方块模型
  - [x] SubTask 4.3: 在 Layers/Blocks JSON 变化时重新解析并更新预览
  - [x] SubTask 4.4: 预览区域显示尺寸标注（宽×高×长）
  - [x] SubTask 4.5: 支持鼠标拖拽旋转 3D 预览（previewRotX/previewRotY）

- [x] Task 5: 键盘快捷键
  - [x] SubTask 5.1: 在 `keyPressed()` 中添加 Ctrl+S → 保存、Ctrl+N → 新建、Esc → 退出编辑的快捷键处理
  - [x] SubTask 5.2: 确保快捷键不与 EditBox 的默认行为冲突（仅当 EditBox 未聚焦时触发 Ctrl+N/Esc，Ctrl+S 始终触发）

- [x] Task 6: 模板复制功能
  - [x] SubTask 6.1: 添加"复制"按钮，位于删除按钮旁边
  - [x] SubTask 6.2: 点击复制时，以当前选中模板为基础进入新建模式，ID 清空，其他字段保留原值
  - [x] SubTask 6.3: 复制后自动聚焦 ID 输入框

- [x] Task 7: 布局与交互优化
  - [x] SubTask 7.1: 调整左侧面板宽度比例为 38%（已是，确认自适应）
  - [x] SubTask 7.2: 优化左侧滚动条点击区域至 10 像素宽，拖拽时有高亮反馈（已有，验证一致性）
  - [x] SubTask 7.3: 确保折叠分区点击后 EditBox 位置正确更新，不重叠（验证现有逻辑，修复如有问题）
  - [x] SubTask 7.4: 统一底部按钮栏布局，返回按钮位于最左侧

# Task Dependencies
- [Task 3] depends on [Task 1] (需要统一后的颜色方案来渲染校验状态)
- [Task 4] depends on [Task 1] (需要统一后的颜色方案来渲染预览区域)
- [Task 5] depends on [Task 6] (新建快捷键需要与复制功能协调)
- [Task 7] depends on [Task 1] (布局优化需要基于统一后的视觉风格)
- [Task 2] 可与 [Task 1] 并行执行（互不依赖）
- [Task 3]、[Task 4]、[Task 5]、[Task 6] 可并行执行（均依赖 Task 1 完成后）
