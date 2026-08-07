# Tasks

- [x] Task 1: 创建 IsoPreviewRenderer 等轴测渲染器
  - [x] SubTask 1.1: 创建 `IsoPreviewRenderer.java` 类，实现画家算法排序（按 z+x 降序、y 升序、x 升序排列方块）
  - [x] SubTask 1.2: 实现单立方体绘制方法（三个可见面：顶面最亮、左面中等、右面最暗）
  - [x] SubTask 1.3: 实现 BlockState → 颜色映射（使用 BlockColors 或预设颜色）
  - [x] SubTask 1.4: 实现自动缩放逻辑（适配预览区，最长边约 150 像素）
  - [x] SubTask 1.5: 添加预览尺寸限制（超过最大体积时返回 null，显示占位文字）

- [x] Task 2: 重构配色主题
  - [x] SubTask 2.1: 将颜色常量替换为 SimCityExpansion 风格（PANEL_BG、PREVIEW_BG、BORDER、ACCENT 等）
  - [x] SubTask 2.2: 添加辅助方法 `drawPanel(g,x,y,w,h)` 和 `drawPreviewPanel(g,x,y,w,h)`
  - [x] SubTask 2.3: 统一文字颜色（TITLE=白, LABEL=灰 0xFFC0C0C0, HINT=暗灰 0xFF808080）
  - [x] SubTask 2.4: 更新所有面板和预览区的渲染代码使用新主题

- [x] Task 3: 替换 3D 预览为等轴测渲染
  - [x] SubTask 3.1: 将 `render3DPreview()` 中的 BlockRenderDispatcher 调用替换为 `IsoPreviewRenderer.render()`
  - [x] SubTask 3.2: 保留鼠标拖拽旋转功能，调整旋转参数适配等轴测视图
  - [x] SubTask 3.3: 更新 `currentEditingTemplate()` 方法，确保提取 blocks 数据供等轴测渲染
  - [x] SubTask 3.4: 添加体积限制检查，过大模板显示占位提示

- [x] Task 4: 改进树形列表交互
  - [x] SubTask 4.1: 添加展开/折叠箭头指示器（▶/▼），缩进 10px
  - [x] SubTask 4.2: 选中行使用 0x70FFFFFF 半透明白色背景高亮
  - [x] SubTask 4.3: 悬停行使用 0x40FFFFFF 背景反馈
  - [x] SubTask 4.4: 统一行高、间距、字体大小

- [x] Task 5: 添加右键上下文菜单
  - [x] SubTask 5.1: 创建 `MiniContextMenu` 内部类，支持「复制」「删除」「导出」选项
  - [x] SubTask 5.2: 在 `mouseClicked` 中添加右键检测，在点击位置显示菜单
  - [x] SubTask 5.3: 在 `render` 中绘制菜单（置于最顶层）
  - [x] SubTask 5.4: 实现点击菜单外部自动关闭逻辑

- [x] Task 6: 调整布局比例
  - [x] SubTask 6.1: 右侧面板宽度调整为 `Math.max(200, width * 0.30f)`
  - [x] SubTask 6.2: 统一间距常量（PAD=10, GAP=4）
  - [x] SubTask 6.3: 优化底部按钮栏布局
  - [x] SubTask 6.4: 调整折叠分区行高和间距

# Task Dependencies
- [Task 1] 可独立执行
- [Task 2] 可与 [Task 1] 并行执行
- [Task 3] depends on [Task 1] + [Task 2]
- [Task 4] depends on [Task 2]
- [Task 5] 可与 [Task 3]、[Task 4] 并行执行
- [Task 6] depends on [Task 2]
