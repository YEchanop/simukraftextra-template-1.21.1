package com.sim.u.kraft.economy.market.network;

import com.sim.u.kraft.economy.market.MarketService;
import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record GetMarketItemsPacket(String searchQuery) implements CustomPacketPayload {
    public static final Type<GetMarketItemsPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "get_market_items"));
    public static final StreamCodec<FriendlyByteBuf, GetMarketItemsPacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> buf.writeUtf(packet.searchQuery),
        buf -> new GetMarketItemsPacket(buf.readUtf())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(GetMarketItemsPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player == null) return;

            var listings = MarketService.searchItems(player.serverLevel(), packet.searchQuery);
            MarketItemsResponsePacket.sendToClient(player, listings);
        });
    }

    public static void send(String searchQuery) {
        net.minecraft.client.Minecraft.getInstance().getConnection().send(new GetMarketItemsPacket(searchQuery));
    }
}