package com.sim.u.kraft.economy.market.network;

import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public record AuctionListPacket(List<AuctionInfo> auctions, double playerCityBalance) implements CustomPacketPayload {
    public static final Type<AuctionListPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "auction_list"));
    public static final StreamCodec<FriendlyByteBuf, AuctionListPacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {
            buf.writeDouble(packet.playerCityBalance());
            buf.writeInt(packet.auctions.size());
            for (AuctionInfo info : packet.auctions) {
                buf.writeUUID(info.listingId());
                buf.writeUtf(info.itemKey());
                buf.writeInt(info.quantity());
                buf.writeDouble(info.startPrice());
                buf.writeDouble(info.currentHighestBid());
                buf.writeLong(info.endTime());
                buf.writeUtf(info.sellerCityName());
                buf.writeBoolean(info.creatorPlayerId() != null);
                if (info.creatorPlayerId() != null) {
                    buf.writeUUID(info.creatorPlayerId());
                }
                buf.writeUtf(info.creatorPlayerName());
                buf.writeDouble(info.sellerCityBalance());
                buf.writeUtf(info.highestBidderName());
                buf.writeInt(info.bidderCount());
                buf.writeDouble(info.totalBidAmount());
            }
        },
        buf -> {
            double playerCityBalance = buf.readDouble();
            int count = buf.readInt();
            List<AuctionInfo> auctions = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                UUID listingId = buf.readUUID();
                String itemKey = buf.readUtf();
                int quantity = buf.readInt();
                double startPrice = buf.readDouble();
                double currentHighestBid = buf.readDouble();
                long endTime = buf.readLong();
                String sellerCityName = buf.readUtf();
                UUID creatorPlayerId = buf.readBoolean() ? buf.readUUID() : null;
                String creatorPlayerName = buf.readUtf();
                double sellerCityBalance = buf.readDouble();
                String highestBidderName = buf.readUtf();
                int bidderCount = buf.readInt();
                double totalBidAmount = buf.readDouble();
                auctions.add(new AuctionInfo(listingId, itemKey, quantity, startPrice, currentHighestBid, endTime, sellerCityName, creatorPlayerId, creatorPlayerName, sellerCityBalance, highestBidderName, bidderCount, totalBidAmount));
            }
            return new AuctionListPacket(auctions, playerCityBalance);
        }
    );

    public record AuctionInfo(
            UUID listingId,
            String itemKey,
            int quantity,
            double startPrice,
            double currentHighestBid,
            long endTime,
            String sellerCityName,
            UUID creatorPlayerId,
            String creatorPlayerName,
            double sellerCityBalance,
            String highestBidderName,
            int bidderCount,
            double totalBidAmount
    ) {}

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void sendToClient(ServerPlayer player, List<AuctionInfo> auctions, double playerCityBalance) {
        PacketDistributor.sendToPlayer(player, new AuctionListPacket(auctions, playerCityBalance));
    }

    public static void handle(AuctionListPacket packet, net.neoforged.neoforge.network.handling.IPayloadContext context) {
        context.enqueueWork(() -> {
            var screen = net.minecraft.client.Minecraft.getInstance().screen;
            if (screen instanceof com.sim.u.kraft.economy.market.AuctionScreen auctionScreen) {
                auctionScreen.updateAuctions(packet.auctions(), packet.playerCityBalance());
            } else if (screen instanceof com.sim.u.kraft.economy.market.MarketScreen marketScreen) {
                marketScreen.updateAuctions(packet.auctions());
            }
        });
    }
}
