package com.sim.u.kraft.economy.market.network;

import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.UUID;

public record AuctionEndPacket(
        UUID listingId,
        boolean success,
        String winnerName,
        double finalPrice,
        String itemKey
) implements CustomPacketPayload {
    public static final Type<AuctionEndPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "auction_end"));
    public static final StreamCodec<FriendlyByteBuf, AuctionEndPacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {
            buf.writeUUID(packet.listingId);
            buf.writeBoolean(packet.success);
            buf.writeUtf(packet.winnerName != null ? packet.winnerName : "");
            buf.writeDouble(packet.finalPrice);
            buf.writeUtf(packet.itemKey != null ? packet.itemKey : "");
        },
        buf -> {
            UUID listingId = buf.readUUID();
            boolean success = buf.readBoolean();
            String winnerName = buf.readUtf();
            double finalPrice = buf.readDouble();
            String itemKey = buf.readUtf();
            return new AuctionEndPacket(listingId, success, winnerName, finalPrice, itemKey);
        }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void sendToClient(ServerPlayer player, UUID listingId, boolean success, String winnerName, double finalPrice, String itemKey) {
        PacketDistributor.sendToPlayer(player, new AuctionEndPacket(listingId, success, winnerName != null ? winnerName : "", finalPrice, itemKey != null ? itemKey : ""));
    }

    public static void handle(AuctionEndPacket packet, net.neoforged.neoforge.network.handling.IPayloadContext context) {
        context.enqueueWork(() -> {
            var screen = net.minecraft.client.Minecraft.getInstance().screen;
            if (screen instanceof com.sim.u.kraft.economy.market.AuctionScreen auctionScreen) {
                auctionScreen.onAuctionEnd(packet.listingId(), packet.success(), packet.winnerName(), packet.finalPrice(), packet.itemKey());
            } else if (screen instanceof com.sim.u.kraft.economy.market.MarketScreen marketScreen) {
                marketScreen.onAuctionEnd(packet.listingId(), packet.success(), packet.winnerName(), packet.finalPrice(), packet.itemKey());
            }
        });
    }
}
