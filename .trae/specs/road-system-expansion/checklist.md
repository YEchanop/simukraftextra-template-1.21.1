# 道路系统扩展方向 - Verification Checklist

## E1: 路口系统
- [ ] Checkpoint 1: T型路口模板 JSON 含 `"intersection": "T"` 能被 RoadTemplateManager 正确加载
- [ ] Checkpoint 2: 十字路口生成无方块重叠（BlockPos 去重）
- [ ] Checkpoint 3: 环形路口生成符合预期的圆形路径
- [ ] Checkpoint 4: 路口模板在 RoadBlueprintExportScreen 中正确显示和编辑
- [ ] Checkpoint 5: 路口生成性能 ≤ 50ms（2000 blocks 以内）

## E2: 多段路径设计
- [ ] Checkpoint 6: 3 拐点路径生成 2 段道路，段间无缝衔接
- [ ] Checkpoint 7: 各段可独立选择模板
- [ ] Checkpoint 8: 路径材料统计 = 各段材料之和
- [ ] Checkpoint 9: 路径编辑器支持拖拽拐点

## E3: 车道标记系统
- [ ] Checkpoint 10: 虚线车道线按 spacing 周期生成
- [ ] Checkpoint 11: 斑马线在指定位置正确生成
- [ ] Checkpoint 12: 箭头指示方块正确朝向
- [ ] Checkpoint 13: 标记不影响路面主要功能（车辆通行）

## E4: 多结构文件支持
- [ ] Checkpoint 14: `"structures"` 数组字段被正确解析
- [ ] Checkpoint 15: MCSTRUCT 格式文件正确加载 block 列表
- [ ] Checkpoint 16: 按方向过滤的结构文件只在指定方向加载
- [ ] Checkpoint 17: 新格式与现有 JSON/NBT 格式向后兼容

## E5: 撤销/重做
- [ ] Checkpoint 18: 3 次连续撤销回退所有 3 次操作
- [ ] Checkpoint 19: 重做恢复被撤销的操作
- [ ] Checkpoint 20: 栈深度超过 10 时最早操作被 FIFO 丢弃
- [ ] Checkpoint 21: 撤销/重做通过网络包正确同步
- [ ] Checkpoint 22: 只追踪道路系统放置的方块，不追踪手动操作

## 集成
- [ ] Checkpoint 23: 所有扩展方向的单元测试通过
- [ ] Checkpoint 24: 新增示例模板文件能被加载和使用
- [ ] Checkpoint 25: xy.md 文档更新完整，涵盖所有新功能
- [ ] Checkpoint 26: 所有新功能与现有系统无冲突
