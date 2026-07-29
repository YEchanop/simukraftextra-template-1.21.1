package com.sim.u.kraft.economy.market.network;

import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.UUID;

public record MarketResultPacket(
        ResultType resultType,
        boolean success,
        String message,
        UUID listingId
) implements CustomPacketPayload {
    public static final Type<MarketResultPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "market_result"));
    public static final StreamCodec<FriendlyByteBuf, MarketResultPacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {
            buf.writeEnum(packet.resultType);
            buf.writeBoolean(packet.success);
            buf.writeUtf(packet.message != null ? packet.message : "");
            buf.writeBoolean(packet.listingId != null);
            if (packet.listingId != null) {
                buf.writeUUID(packet.listingId);
            }
        },
        buf -> {
            ResultType resultType = buf.readEnum(ResultType.class);
            boolean success = buf.readBoolean();
            String message = buf.readUtf();
            UUID listingId = buf.readBoolean() ? buf.readUUID() : null;
            return new MarketResultPacket(resultType, success, message, listingId);
        }
    );

    public enum ResultType {
        SELL, BUY, DELIST, RESTOCK
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void sendToClient(ServerPlayer player, ResultType resultType, boolean success, String message, UUID listingId) {
        PacketDistributor.sendToPlayer(player, new MarketResultPacket(resultType, success, message != null ? message : "", listingId));
    }

    public static void handle(MarketResultPacket packet, net.neoforged.neoforge.network.handling.IPayloadContext context) {
        context.enqueueWork(() -> {
            var screen = net.minecraft.client.Minecraft.getInstance().screen;
            if (screen instanceof com.sim.u.kraft.economy.market.MarketScreen marketScreen) {
                marketScreen.onMarketResult(packet.resultType(), packet.success(), packet.message());
            } else if (screen instanceof com.sim.u.kraft.economy.market.BuyItemScreen buyItemScreen) {
                buyItemScreen.onMarketResult(packet.resultType(), packet.success(), packet.message());
            } else if (screen instanceof com.sim.u.kraft.economy.market.AuctionScreen auctionScreen) {
                auctionScreen.onMarketResult(packet.resultType(), packet.success(), packet.message());
            }
        });
    }
}