package com.sim.u.kraft.economy.market.network;

import com.sim.u.kraft.feeding.SimuKraftCompat;
import com.sim.u.kraft.economy.market.MarketItem;
import com.sim.u.kraft.economy.market.MarketSavedData;
import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public record GetAuctionsPacket() implements CustomPacketPayload {
    public static final Type<GetAuctionsPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "get_auctions"));
    public static final StreamCodec<FriendlyByteBuf, GetAuctionsPacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {},
        buf -> new GetAuctionsPacket()
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(GetAuctionsPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player == null) return;

            List<MarketItem> auctions = MarketSavedData.get(player.serverLevel()).getActiveAuctions();

            double playerCityBalance = 0;
            try {
                Optional<SimuKraftCompat.CityInfo> cityOpt = 
                    SimuKraftCompat.findPlayerCity(player.serverLevel(), player.getUUID());
                if (cityOpt.isPresent()) {
                    playerCityBalance = SimuKraftCompat.getCityBalance(player.serverLevel(), cityOpt.get().cityId());
                    if (Double.isNaN(playerCityBalance) || Double.isInfinite(playerCityBalance)) {
                        playerCityBalance = 0;
                    }
                }
            } catch (Exception e) {
                SimUKraftExtra.LOGGER.warn("Failed to get player city balance: {}", e.getMessage());
                playerCityBalance = 0;
            }

            List<AuctionListPacket.AuctionInfo> auctionInfos = new ArrayList<>();
            for (MarketItem item : auctions) {
                String creatorPlayerName = "";
                if (item.creatorPlayerId() != null) {
                    var serverPlayer = player.serverLevel().getServer().getPlayerList().getPlayer(item.creatorPlayerId());
                    if (serverPlayer != null) {
                        creatorPlayerName = serverPlayer.getName().getString();
                    }
                }

                double sellerCityBalance = 0;
                try {
                    sellerCityBalance = SimuKraftCompat.getCityBalance(player.serverLevel(), item.sellerCityId());
                } catch (Exception e) {
                    SimUKraftExtra.LOGGER.warn("Failed to get city balance for auction: {}", e.getMessage());
                }

                String highestBidderName = "";
                if (item.highestBidderId() != null) {
                    var bidderPlayer = player.serverLevel().getServer().getPlayerList().getPlayer(item.highestBidderId());
                    if (bidderPlayer != null) {
                        highestBidderName = bidderPlayer.getName().getString();
                    }
                }

                int bidderCount = (int) item.bidHistory().stream()
                        .map(MarketItem.Bid::bidderId)
                        .distinct()
                        .count();

                double totalBidAmount = item.bidHistory().stream()
                        .mapToDouble(MarketItem.Bid::amount)
                        .sum();

                auctionInfos.add(new AuctionListPacket.AuctionInfo(
                    item.listingId(),
                    item.getItemKey(),
                    item.quantity(),
                    item.pricePerUnit(),
                    item.currentHighestBid(),
                    item.endTime(),
                    item.sellerCityName(),
                    item.creatorPlayerId(),
                    creatorPlayerName,
                    sellerCityBalance,
                    highestBidderName,
                    bidderCount,
                    totalBidAmount
                ));
            }
            AuctionListPacket.sendToClient(player, auctionInfos, playerCityBalance);
        });
    }

    public static void send() {
        net.minecraft.client.Minecraft.getInstance().getConnection().send(new GetAuctionsPacket());
    }
}
