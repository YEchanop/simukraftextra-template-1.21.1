# Tasks

- [ ] Task 1: 等待主模组道路盒API就绪
  - [ ] 确认主模组是否提供道路建造盒（Road BuildBox）的API或数据结构
  - [ ] 确认道路建造任务的存储格式（SQLite表结构等）

- [ ] Task 2: 实现道路模板系统
  - [ ] 创建 RoadTemplate 数据类（名称、分类、截面方块列表、宽度、高度）
  - [ ] 创建预设模板JSON文件（小路/普通道路/大道/高速/人行道/桥梁）
  - [ ] 实现 RoadTemplateManager（加载预设+自定义模板、保存自定义模板）
  - [ ] 自定义模板存储到 `config/simukraftextra/road_templates/`

- [ ] Task 3: 实现道路截面框选工具
  - [ ] 创建道路工具物品（RoadToolItem），右键选择对角点
  - [ ] 记录截面区域方块数据，可保存为自定义模板

- [ ] Task 4: 实现线段拉伸逻辑
  - [ ] 根据截面模板 + 方向 + 长度生成完整道路方块列表
  - [ ] 计算总材料需求（截面材料 × 长度）
  - [ ] 实现预览模式（半透明方块显示道路走向）

- [ ] Task 4.5: 实现小键盘快捷操作
  - [ ] 注册小键盘按键映射（Numpad 8/2/4/6方向，+/-长度，Enter确认，0取消，5切换模板）
  - [ ] 客户端Tick事件处理：手持道路工具时监听小键盘输入
  - [ ] 预览渲染：方向和长度变化时实时更新半透明方块预览
  - [ ] Numpad Enter 发送网络包创建道路建造任务

- [ ] Task 5: 创建道路建造任务
  - [ ] 将道路建造写入SQLite，与建造市民系统对接
  - [ ] 建造市民按顺序放置道路方块

- [ ] Task 6: 扩展BuilderSupply支持道路任务
  - [ ] BuilderSupplyTickHandler 识别道路建造任务类型
  - [ ] 按道路材料需求自动购买供应

- [ ] Task 7: 道路建造指令
  - [ ] `/simukraft road create <模板名> <方向> <长度>` — 创建道路
  - [ ] `/simukraft road status` — 查看道路建造进度
  - [ ] `/simukraft road list` — 列出所有可用模板
  - [ ] `/simukraft road save <名称>` — 保存当前框选为自定义模板

- [ ] Task 8: 道路建造GUI界面
  - [ ] 模板选择面板（分类浏览预设+自定义模板）
  - [ ] 方向和长度设置
  - [ ] 材料需求预览和费用估算
  - [ ] 确认创建按钮

# Task Dependencies
- Task 2 ~ Task 8 全部依赖 Task 1（主模组API）
- Task 3 依赖 Task 2（需要模板数据结构）
- Task 4 依赖 Task 2（需要模板数据）
- Task 4.5 依赖 Task 3 + Task 4（需要道路工具物品和拉伸逻辑）
- Task 5 依赖 Task 4（需要拉伸逻辑生成方块列表）
- Task 6 依赖 Task 5（需要道路任务数据结构）
- Task 7 依赖 Task 2 + Task 4（需要模板和拉伸逻辑）
- Task 8 依赖 Task 2 + Task 4 + Task 7（需要模板、拉伸、指令）
