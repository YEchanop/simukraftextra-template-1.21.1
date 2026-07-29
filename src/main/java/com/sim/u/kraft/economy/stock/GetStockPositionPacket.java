package com.sim.u.kraft.economy.stock;

import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
public record GetStockPositionPacket() implements CustomPacketPayload {
    public static final Type<GetStockPositionPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "get_stock_position"));
    public static final StreamCodec<FriendlyByteBuf, GetStockPositionPacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {},
        buf -> new GetStockPositionPacket()
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(GetStockPositionPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player == null) return;

            StockPositionResponsePacket.sendToClient(player);
        });
    }

    public static void send() {
        net.minecraft.client.Minecraft.getInstance().getConnection().send(new GetStockPositionPacket());
    }
}