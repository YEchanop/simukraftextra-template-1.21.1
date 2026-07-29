package com.sim.u.kraft.extra.network;

import com.sim.u.kraft.feeding.FeedAllNpcsPacket;
import com.sim.u.kraft.feeding.NpcListPacket;
import com.sim.u.kraft.feeding.FeedSingleNpcPacket;
import com.sim.u.kraft.feeding.TeleportToNpcPacket;
import com.sim.u.kraft.feeding.TeleportNpcToPlayerPacket;
import com.sim.u.kraft.feeding.GetNpcListPacket;
import com.sim.u.kraft.feeding.CitizenManageActionPacket;
import com.sim.u.kraft.feeding.TradeItemsRequestPacket;
import com.sim.u.kraft.feeding.TradeItemsResponsePacket;
import com.sim.u.kraft.feeding.TradeItemsConfirmPacket;
import com.sim.u.kraft.feeding.TradeItemsResultPacket;
import com.sim.u.kraft.feeding.network.TradeRequestNotificationPacket;
import com.sim.u.kraft.feeding.network.TradeAcceptPacket;
import com.sim.u.kraft.feeding.GetOnlinePlayersPacket;
import com.sim.u.kraft.feeding.OnlinePlayersResponsePacket;
import com.sim.u.kraft.feeding.TransferMoneyRequestPacket;
import com.sim.u.kraft.feeding.TransferMoneyResponsePacket;
import com.sim.u.kraft.feeding.TransferMoneyConfirmPacket;
import com.sim.u.kraft.feeding.TransferMoneyResultPacket;
import com.sim.u.kraft.feeding.RequestLoanPacket;
import com.sim.u.kraft.feeding.GetLoanStatusPacket;
import com.sim.u.kraft.feeding.RepayLoanPacket;
import com.sim.u.kraft.feeding.LoanStatusPacket;
import com.sim.u.kraft.feeding.LoanResultPacket;
import com.sim.u.kraft.economy.market.network.GetMarketItemsPacket;
import com.sim.u.kraft.economy.market.network.MarketItemsResponsePacket;
import com.sim.u.kraft.economy.market.network.SellItemPacket;
import com.sim.u.kraft.economy.market.network.BuyItemPacket;
import com.sim.u.kraft.economy.market.network.DelistItemPacket;
import com.sim.u.kraft.economy.market.network.RestockItemPacket;
import com.sim.u.kraft.economy.market.network.MarketResultPacket;
import com.sim.u.kraft.economy.market.network.CreateBuyOrderPacket;
import com.sim.u.kraft.economy.market.network.CreateAuctionPacket;
import com.sim.u.kraft.economy.market.network.PlaceBidPacket;
import com.sim.u.kraft.economy.market.network.AuctionListPacket;
import com.sim.u.kraft.economy.market.network.AuctionEndPacket;
import com.sim.u.kraft.economy.market.network.GetAuctionsPacket;
import com.sim.u.kraft.economy.market.network.SendMessagePacket;
import com.sim.u.kraft.economy.market.network.MessagesResponsePacket;
import com.sim.u.kraft.shop.network.ShopBuyPacket;
import com.sim.u.kraft.shop.network.ShopSellPacket;
import com.sim.u.kraft.shop.network.ShopResultPacket;
import com.sim.u.kraft.shop.network.GetCityBalancePacket;
import com.sim.u.kraft.shop.network.CityBalancePacket;
import com.sim.u.kraft.economy.stock.GetStockListPacket;
import com.sim.u.kraft.economy.stock.StockListResponsePacket;
import com.sim.u.kraft.economy.stock.BuyStockPacket;
import com.sim.u.kraft.economy.stock.SellStockPacket;
import com.sim.u.kraft.economy.stock.StockTradeResultPacket;
import com.sim.u.kraft.economy.stock.GetStockPositionPacket;
import com.sim.u.kraft.economy.stock.StockPositionResponsePacket;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.DirectionalPayloadHandler;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public class ModNetwork {

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");

        registrar.playToServer(
                FeedAllNpcsPacket.TYPE,
                FeedAllNpcsPacket.STREAM_CODEC,
                FeedAllNpcsPacket::handle
        );

        registrar.playToClient(
                NpcListPacket.TYPE,
                NpcListPacket.STREAM_CODEC,
                new DirectionalPayloadHandler<>(
                        (payload, context) -> context.enqueueWork(() -> NpcListPacket.handle(payload, context)),
                        (payload, context) -> {}
                )
        );

        registrar.playToServer(
                FeedSingleNpcPacket.TYPE,
                FeedSingleNpcPacket.STREAM_CODEC,
                FeedSingleNpcPacket::handle
        );

        registrar.playToServer(
                TeleportToNpcPacket.TYPE,
                TeleportToNpcPacket.STREAM_CODEC,
                TeleportToNpcPacket::handle
        );

        registrar.playToServer(
                TeleportNpcToPlayerPacket.TYPE,
                TeleportNpcToPlayerPacket.STREAM_CODEC,
                TeleportNpcToPlayerPacket::handle
        );

        registrar.playToServer(
                CitizenManageActionPacket.TYPE,
                CitizenManageActionPacket.STREAM_CODEC,
                CitizenManageActionPacket::handle
        );

        registrar.playToServer(
                GetNpcListPacket.TYPE,
                GetNpcListPacket.STREAM_CODEC,
                GetNpcListPacket::handle
        );

        registrar.playToServer(
                    TradeItemsRequestPacket.TYPE,
                    TradeItemsRequestPacket.STREAM_CODEC,
                    TradeItemsRequestPacket::handle
            );

            registrar.playToClient(
                    TradeItemsResponsePacket.TYPE,
                    TradeItemsResponsePacket.STREAM_CODEC,
                    new DirectionalPayloadHandler<>(
                            (payload, context) -> context.enqueueWork(() -> TradeItemsResponsePacket.handle(payload, context)),
                            (payload, context) -> {}
                    )
            );

            registrar.playToServer(
                    TradeItemsConfirmPacket.TYPE,
                    TradeItemsConfirmPacket.STREAM_CODEC,
                    TradeItemsConfirmPacket::handle
            );

            registrar.playToClient(
                    TradeItemsResultPacket.TYPE,
                    TradeItemsResultPacket.STREAM_CODEC,
                    new DirectionalPayloadHandler<>(
                            (payload, context) -> context.enqueueWork(() -> TradeItemsResultPacket.handle(payload, context)),
                            (payload, context) -> {}
                    )
            );

            registrar.playToClient(
                    TradeRequestNotificationPacket.TYPE,
                    TradeRequestNotificationPacket.STREAM_CODEC,
                    TradeRequestNotificationPacket::handle
            );

            registrar.playToServer(
                    TradeAcceptPacket.TYPE,
                    TradeAcceptPacket.STREAM_CODEC,
                    TradeAcceptPacket::handle
            );

        registrar.playToServer(
                    GetOnlinePlayersPacket.TYPE,
                    GetOnlinePlayersPacket.STREAM_CODEC,
                    GetOnlinePlayersPacket::handle
            );

            registrar.playToClient(
                    OnlinePlayersResponsePacket.TYPE,
                    OnlinePlayersResponsePacket.STREAM_CODEC,
                    new DirectionalPayloadHandler<>(
                            (payload, context) -> context.enqueueWork(() -> OnlinePlayersResponsePacket.handle(payload, context)),
                            (payload, context) -> {}
                    )
            );

            registrar.playToServer(
                    TransferMoneyRequestPacket.TYPE,
                    TransferMoneyRequestPacket.STREAM_CODEC,
                    TransferMoneyRequestPacket::handle
            );

            registrar.playToClient(
                    TransferMoneyResponsePacket.TYPE,
                    TransferMoneyResponsePacket.STREAM_CODEC,
                    new DirectionalPayloadHandler<>(
                            (payload, context) -> context.enqueueWork(() -> TransferMoneyResponsePacket.handle(payload, context)),
                            (payload, context) -> {}
                    )
            );

            registrar.playToServer(
                    TransferMoneyConfirmPacket.TYPE,
                    TransferMoneyConfirmPacket.STREAM_CODEC,
                    TransferMoneyConfirmPacket::handle
            );

            registrar.playToClient(
                    TransferMoneyResultPacket.TYPE,
                    TransferMoneyResultPacket.STREAM_CODEC,
                    new DirectionalPayloadHandler<>(
                            (payload, context) -> context.enqueueWork(() -> TransferMoneyResultPacket.handle(payload, context)),
                            (payload, context) -> {}
                    )
            );

        registrar.playToServer(
                    GetMarketItemsPacket.TYPE,
                    GetMarketItemsPacket.STREAM_CODEC,
                    GetMarketItemsPacket::handle
            );

            registrar.playToClient(
                    MarketItemsResponsePacket.TYPE,
                    MarketItemsResponsePacket.STREAM_CODEC,
                    new DirectionalPayloadHandler<>(
                            (payload, context) -> context.enqueueWork(() -> MarketItemsResponsePacket.handle(payload, context)),
                            (payload, context) -> {}
                    )
            );

            registrar.playToServer(
                    SellItemPacket.TYPE,
                    SellItemPacket.STREAM_CODEC,
                    SellItemPacket::handle
            );

            registrar.playToServer(
                    BuyItemPacket.TYPE,
                    BuyItemPacket.STREAM_CODEC,
                    BuyItemPacket::handle
            );

            registrar.playToServer(
                    DelistItemPacket.TYPE,
                    DelistItemPacket.STREAM_CODEC,
                    DelistItemPacket::handle
            );

            registrar.playToServer(
                    RestockItemPacket.TYPE,
                    RestockItemPacket.STREAM_CODEC,
                    RestockItemPacket::handle
            );

            registrar.playToServer(
                    CreateBuyOrderPacket.TYPE,
                    CreateBuyOrderPacket.STREAM_CODEC,
                    CreateBuyOrderPacket::handle
            );

            registrar.playToClient(
                    MarketResultPacket.TYPE,
                    MarketResultPacket.STREAM_CODEC,
                    new DirectionalPayloadHandler<>(
                            (payload, context) -> context.enqueueWork(() -> MarketResultPacket.handle(payload, context)),
                            (payload, context) -> {}
                    )
            );

            registrar.playToServer(
                    CreateAuctionPacket.TYPE,
                    CreateAuctionPacket.STREAM_CODEC,
                    CreateAuctionPacket::handle
            );

            registrar.playToServer(
                    PlaceBidPacket.TYPE,
                    PlaceBidPacket.STREAM_CODEC,
                    PlaceBidPacket::handle
            );

            registrar.playToServer(
                    GetAuctionsPacket.TYPE,
                    GetAuctionsPacket.STREAM_CODEC,
                    GetAuctionsPacket::handle
            );

            registrar.playToClient(
                    AuctionListPacket.TYPE,
                    AuctionListPacket.STREAM_CODEC,
                    new DirectionalPayloadHandler<>(
                            (payload, context) -> context.enqueueWork(() -> AuctionListPacket.handle(payload, context)),
                            (payload, context) -> {}
                    )
            );

            registrar.playToClient(
                    AuctionEndPacket.TYPE,
                    AuctionEndPacket.STREAM_CODEC,
                    new DirectionalPayloadHandler<>(
                            (payload, context) -> context.enqueueWork(() -> AuctionEndPacket.handle(payload, context)),
                            (payload, context) -> {}
                    )
            );

            registrar.playToServer(
                    SendMessagePacket.TYPE,
                    SendMessagePacket.STREAM_CODEC,
                    SendMessagePacket::handle
            );

            registrar.playToClient(
                    MessagesResponsePacket.TYPE,
                    MessagesResponsePacket.STREAM_CODEC,
                    new DirectionalPayloadHandler<>(
                            (payload, context) -> context.enqueueWork(() -> MessagesResponsePacket.handle(payload, context)),
                            (payload, context) -> {}
                    )
            );

        registrar.playToServer(
                    RequestLoanPacket.TYPE,
                    RequestLoanPacket.STREAM_CODEC,
                    RequestLoanPacket::handle
            );

            registrar.playToServer(
                    GetLoanStatusPacket.TYPE,
                    GetLoanStatusPacket.STREAM_CODEC,
                    GetLoanStatusPacket::handle
            );

            registrar.playToServer(
                    RepayLoanPacket.TYPE,
                    RepayLoanPacket.STREAM_CODEC,
                    RepayLoanPacket::handle
            );

            registrar.playToClient(
                    LoanStatusPacket.TYPE,
                    LoanStatusPacket.STREAM_CODEC,
                    new DirectionalPayloadHandler<>(
                            (payload, context) -> context.enqueueWork(() -> LoanStatusPacket.handle(payload, context)),
                            (payload, context) -> {}
                    )
            );

            registrar.playToClient(
                    LoanResultPacket.TYPE,
                    LoanResultPacket.STREAM_CODEC,
                    new DirectionalPayloadHandler<>(
                            (payload, context) -> context.enqueueWork(() -> LoanResultPacket.handle(payload, context)),
                            (payload, context) -> {}
                    )
            );

        registrar.playToServer(
                    GetStockListPacket.TYPE,
                    GetStockListPacket.STREAM_CODEC,
                    GetStockListPacket::handle
            );

            registrar.playToClient(
                    StockListResponsePacket.TYPE,
                    StockListResponsePacket.STREAM_CODEC,
                    new DirectionalPayloadHandler<>(
                            (payload, context) -> context.enqueueWork(() -> StockListResponsePacket.handle(payload, context)),
                            (payload, context) -> {}
                    )
            );

            registrar.playToServer(
                    BuyStockPacket.TYPE,
                    BuyStockPacket.STREAM_CODEC,
                    BuyStockPacket::handle
            );

            registrar.playToServer(
                    SellStockPacket.TYPE,
                    SellStockPacket.STREAM_CODEC,
                    SellStockPacket::handle
            );

            registrar.playToClient(
                    StockTradeResultPacket.TYPE,
                    StockTradeResultPacket.STREAM_CODEC,
                    new DirectionalPayloadHandler<>(
                            (payload, context) -> context.enqueueWork(() -> StockTradeResultPacket.handle(payload, context)),
                            (payload, context) -> {}
                    )
            );

            registrar.playToServer(
                    GetStockPositionPacket.TYPE,
                    GetStockPositionPacket.STREAM_CODEC,
                    GetStockPositionPacket::handle
            );

            registrar.playToClient(
                    StockPositionResponsePacket.TYPE,
                    StockPositionResponsePacket.STREAM_CODEC,
                    new DirectionalPayloadHandler<>(
                            (payload, context) -> context.enqueueWork(() -> StockPositionResponsePacket.handle(payload, context)),
                            (payload, context) -> {}
                    )
            );

        registrar.playToServer(
                    ShopBuyPacket.TYPE,
                    ShopBuyPacket.STREAM_CODEC,
                    ShopBuyPacket::handle
            );

            registrar.playToServer(
                    ShopSellPacket.TYPE,
                    ShopSellPacket.STREAM_CODEC,
                    ShopSellPacket::handle
            );

            registrar.playToClient(
                    ShopResultPacket.TYPE,
                    ShopResultPacket.STREAM_CODEC,
                    new DirectionalPayloadHandler<>(
                            (payload, context) -> context.enqueueWork(() -> ShopResultPacket.handle(payload, context)),
                            (payload, context) -> {}
                    )
            );

            registrar.playToServer(
                    GetCityBalancePacket.TYPE,
                    GetCityBalancePacket.STREAM_CODEC,
                    GetCityBalancePacket::handle
            );

            registrar.playToClient(
                    CityBalancePacket.TYPE,
                    CityBalancePacket.STREAM_CODEC,
                    new DirectionalPayloadHandler<>(
                            (payload, context) -> context.enqueueWork(() -> CityBalancePacket.handle(payload, context)),
                            (payload, context) -> {}
                    )
            );
    }
}