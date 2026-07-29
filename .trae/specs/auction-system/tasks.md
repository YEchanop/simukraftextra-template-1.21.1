# Tasks

## 阶段一：数据结构与持久化

- [x] Task 1: 扩展 MarketItem 支持拍卖字段
  - [x] SubTask 1.1: 新增 `isAuction`、`endTime`、`minBidIncrement`、`currentHighestBid`、`highestBidderId` 字段
  - [x] SubTask 1.2: 新增 `Bid` 内部类（包含出价者ID、出价金额、出价时间）
  - [x] SubTask 1.3: 新增 `bidHistory` 列表字段
  - [x] SubTask 1.4: 添加构造方法和getter方法
  - [x] SubTask 1.5: 添加 `withNewBid()` 方法用于更新出价

- [x] Task 2: 扩展 MarketSavedData 持久化拍卖数据
  - [x] SubTask 2.1: 修改序列化/反序列化逻辑，保存拍卖字段
  - [x] SubTask 2.2: 实现出价历史记录的持久化
  - [x] SubTask 2.3: 添加获取所有进行中拍卖的方法 `getActiveAuctions()`
  - [x] SubTask 2.4: 添加获取玩家参与拍卖的方法 `getAuctionsByBidder(UUID)`

## 阶段二：网络通信

- [x] Task 3: 创建拍卖相关网络包
  - [x] SubTask 3.1: 创建 `CreateAuctionPacket`（客户端→服务端，创建拍卖）
  - [x] SubTask 3.2: 创建 `PlaceBidPacket`（客户端→服务端，出价）
  - [x] SubTask 3.3: 创建 `AuctionListPacket`（服务端→客户端，拍卖列表同步）
  - [x] SubTask 3.4: 创建 `AuctionEndPacket`（服务端→客户端，拍卖结束通知）
  - [x] SubTask 3.5: 在 `ModNetwork` 注册所有拍卖网络包

## 阶段三：服务端逻辑

- [x] Task 4: 实现拍卖创建逻辑
  - [x] SubTask 4.1: 在 `MarketService` 添加 `createAuction()` 方法
  - [x] SubTask 4.2: 校验起拍价、加价幅度、截止时间
  - [x] SubTask 4.3: 校验玩家城市归属和背包物品
  - [x] SubTask 4.4: 扣除物品并创建拍卖挂单

- [x] Task 5: 实现出价逻辑
  - [x] SubTask 5.1: 在 `MarketService` 添加 `placeBid()` 方法
  - [x] SubTask 5.2: 校验出价金额（≥当前最高价+加价幅度）
  - [x] SubTask 5.3: 校验出价者（不能是卖家）
  - [x] SubTask 5.4: 更新最高出价者和出价历史
  - [x] SubTask 5.5: 通知被超出价的原最高出价者

- [x] Task 6: 实现拍卖到期结算
  - [x] SubTask 6.1: 在服务端tick事件中添加拍卖到期检查
  - [x] SubTask 6.2: 实现成功结算逻辑（物品给买家，款项给卖家）
  - [x] SubTask 6.3: 实现流拍处理（物品退回卖家）
  - [x] SubTask 6.4: 实现资金不足处理（转给次高出价者或流拍）
  - [x] SubTask 6.5: 发送到期通知给买卖双方

- [x] Task 7: 扩展 PendingDeliveryHandler
  - [x] SubTask 7.1: 支持拍卖成交物品的投递
  - [x] SubTask 7.2: 支持流拍物品的退回投递
  - [x] SubTask 7.3: 支持拍卖款项的发放

## 阶段四：客户端界面

- [x] Task 8: 创建 AuctionScreen 拍卖界面
  - [x] SubTask 8.1: 创建拍卖列表视图（物品图标、当前最高价、剩余时间）
  - [x] SubTask 8.2: 创建拍卖详情视图（出价历史、出价输入框）
  - [x] SubTask 8.3: 添加剩余时间倒计时显示
  - [x] SubTask 8.4: 添加出价按钮和出价校验提示

- [x] Task 9: 在 MarketScreen 集成拍卖入口
  - [x] SubTask 9.1: 添加"拍卖"标签切换按钮
  - [x] SubTask 9.2: 实现"出售/收购/拍卖"三种模式切换
  - [x] SubTask 9.3: 添加"创建拍卖"按钮（在物品选择后）

## 阶段五：配置与汉化

- [x] Task 10: 添加配置项
  - [x] SubTask 10.1: 在 `Config.java` 添加拍卖相关配置（默认截止时间范围、最小加价幅度等）
  - [x] SubTask 10.2: 添加拍卖开关配置 `ENABLE_AUCTION`

- [x] Task 11: 补充汉化文本
  - [x] SubTask 11.1: 添加拍卖相关界面文本汉化（zh_cn.json）
  - [x] SubTask 11.2: 添加拍卖相关界面文本英文（en_us.json）
  - [x] SubTask 11.3: 添加拍卖相关通知消息汉化

## 阶段六：测试与验证

- [x] Task 12: 编译验证与功能测试
  - [x] SubTask 12.1: 编译通过，无错误
  - [ ] SubTask 12.2: 创建拍卖功能正常（需游戏内测试）
  - [ ] SubTask 12.3: 出价功能正常（需游戏内测试）
  - [ ] SubTask 12.4: 到期结算功能正常（需游戏内测试）
  - [ ] SubTask 12.5: 数据持久化正确（重启后不丢失）（需游戏内测试）
  - [ ] SubTask 12.6: 无黄色警告

# Task Dependencies
- Task 2 依赖 Task 1（数据结构扩展）
- Task 3 依赖 Task 1（网络包引用数据结构）
- Task 4、5、6 依赖 Task 2、3（持久化和网络包）
- Task 7 依赖 Task 6（到期结算逻辑）
- Task 8 依赖 Task 3（网络包通信）
- Task 9 依赖 Task 8（拍卖界面）
- Task 11 依赖 Task 8、9（界面文本）
- Task 12 依赖所有前置任务
- Task 1、3、10、11可部分并行
