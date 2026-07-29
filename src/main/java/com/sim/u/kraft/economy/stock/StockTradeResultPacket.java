package com.sim.u.kraft.economy.stock;

import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record StockTradeResultPacket(boolean success, String message, boolean isBuy) implements CustomPacketPayload {
    public static final Type<StockTradeResultPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "stock_trade_result"));
    public static final StreamCodec<FriendlyByteBuf, StockTradeResultPacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {
            buf.writeBoolean(packet.success());
            buf.writeUtf(packet.message() != null ? packet.message() : "");
            buf.writeBoolean(packet.isBuy());
        },
        buf -> new StockTradeResultPacket(buf.readBoolean(), buf.readUtf(), buf.readBoolean())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(StockTradeResultPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (StockScreen.currentScreen != null) {
                StockScreen.currentScreen.handleTradeResult(packet);
            }
        });
    }

    public static void sendToClient(net.minecraft.server.level.ServerPlayer player, boolean success, String message, boolean isBuy) {
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, new StockTradeResultPacket(success, message, isBuy));
    }
}