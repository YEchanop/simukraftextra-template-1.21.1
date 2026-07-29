package com.sim.u.kraft.economy.stock;

import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record GetStockListPacket() implements CustomPacketPayload {
    public static final Type<GetStockListPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "get_stock_list"));
    public static final StreamCodec<FriendlyByteBuf, GetStockListPacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {},
        buf -> new GetStockListPacket()
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(GetStockListPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player == null) return;

            StockService.initializeStocks(player.serverLevel());
            StockService.updateDailyPrices(player.serverLevel());

            StockListResponsePacket.sendToClient(player);
        });
    }

    public static void send() {
        net.minecraft.client.Minecraft.getInstance().getConnection().send(new GetStockListPacket());
    }
}