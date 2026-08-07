# Checklist

- [x] IsoPreviewRenderer 实现画家算法排序（z+x 降序），遮挡关系正确
- [x] 单立方体绘制包含三个可见面的着色差异（顶面最亮、左面中等、右面最暗）
- [x] BlockState → 颜色映射正常工作
- [x] 预览自动缩放适配区域，最长边约 150 像素
- [x] 体积限制检查：超大模板显示占位提示
- [x] 配色常量已替换为 SimCityExpansion 风格
- [x] drawPanel/drawPreviewPanel 辅助方法可复用
- [x] 文字颜色统一（TITLE 白, LABEL 灰, HINT 暗灰）
- [x] 3D 预览已从 BlockRenderDispatcher 切换到 IsoPreviewRenderer
- [x] 鼠标拖拽旋转功能保留
- [x] 展开/折叠箭头指示器正确显示
- [x] 选中行高亮使用 0x70FFFFFF
- [x] 悬停行反馈使用 0x40FFFFFF
- [x] 右键上下文菜单显示「复制」「删除」「导出」选项
- [x] 点击菜单外部自动关闭
- [x] 右侧面板宽度 ≥ 200px
- [x] 间距常量统一（PAD=10, GAP=4）
- [x] 编译通过，无警告
