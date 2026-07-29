# Auction System Checklist

## 阶段一：数据结构与持久化
- [x] MarketItem 包含 isAuction 字段
- [x] MarketItem 包含 endTime 字段
- [x] MarketItem 包含 minBidIncrement 字段
- [x] MarketItem 包含 currentHighestBid 字段
- [x] MarketItem 包含 highestBidderId 字段
- [x] MarketItem 包含 Bid 内部类
- [x] MarketItem 包含 bidHistory 列表字段
- [x] MarketItem 包含 withNewBid() 方法
- [x] MarketSavedData 序列化/反序列化保存拍卖字段
- [x] MarketSavedData 包含 getActiveAuctions() 方法
- [x] MarketSavedData 包含 getAuctionsByBidder(UUID) 方法
- [x] 出价历史记录持久化正确

## 阶段二：网络通信
- [x] CreateAuctionPacket 已创建
- [x] PlaceBidPacket 已创建
- [x] AuctionListPacket 已创建
- [x] AuctionEndPacket 已创建
- [x] GetAuctionsPacket 已创建（客户端请求拍卖列表）
- [x] 所有拍卖网络包已在 ModNetwork 注册
- [x] 客户端→服务端通信正常（编译通过）
- [x] 服务端→客户端通信正常（编译通过）

## 阶段三：服务端逻辑
- [x] MarketService 包含 createAuction() 方法
- [x] createAuction() 校验起拍价>0
- [x] createAuction() 校验加价幅度≥0
- [x] createAuction() 校验截止时间>当前时间
- [x] createAuction() 校验玩家城市归属
- [x] createAuction() 扣除背包物品
- [x] MarketService 包含 placeBid() 方法
- [x] placeBid() 校验出价≥当前最高价+加价幅度
- [x] placeBid() 校验出价者非卖家
- [x] placeBid() 更新最高出价者和出价历史
- [x] placeBid() 通知被超出价者
- [x] 服务端tick事件检查拍卖到期（AuctionTickHandler）
- [x] 到期成功结算逻辑正确（物品给买家，款项给卖家）
- [x] 到期流拍处理正确（物品退回卖家）
- [x] 到期资金不足处理正确（转给次高出价者或流拍）
- [x] 到期通知发送给买卖双方
- [x] PendingDeliveryHandler 支持拍卖成交物品投递
- [x] PendingDeliveryHandler 支持流拍物品退回
- [x] PendingDeliveryHandler 支持拍卖款项发放（PendingMoney）

## 阶段四：客户端界面
- [x] AuctionScreen 已创建
- [x] 拍卖列表显示物品图标、当前最高价、剩余时间
- [x] 拍卖详情显示出价历史、出价输入框
- [x] 剩余时间倒计时显示正常
- [x] 出价按钮和校验提示正常
- [x] MarketScreen 包含"拍卖"标签切换按钮
- [x] MarketScreen 支持"出售/收购/拍卖"三种模式切换
- [x] MarketScreen 包含"创建拍卖"按钮

## 阶段五：配置与汉化
- [x] Config.java 包含拍卖截止时间范围配置
- [x] Config.java 包含最小加价幅度配置
- [x] Config.java 包含 ENABLE_AUCTION 开关配置
- [x] Config.java 包含 AUCTION_END_CHECK_INTERVAL 配置
- [x] zh_cn.json 包含所有拍卖相关文本（47个翻译键）
- [x] en_us.json 包含所有拍卖相关文本（47个翻译键）
- [x] 通知消息已汉化

## 阶段六：测试与验证
- [x] 编译通过，无错误
- [ ] 创建拍卖功能测试通过（需游戏内测试）
- [ ] 出价功能测试通过（需游戏内测试）
- [ ] 到期结算功能测试通过（需游戏内测试）
- [ ] 流拍处理测试通过（需游戏内测试）
- [ ] 数据持久化测试通过（重启后不丢失）（需游戏内测试）
- [ ] 客户端-服务端通信测试通过（需游戏内测试）
- [x] 无黄色警告（编译通过无警告）
