package com.sim.u.kraft.economy.market.network;

import com.sim.u.kraft.economy.market.MarketService;
import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

public record DelistItemPacket(UUID listingId) implements CustomPacketPayload {
    public static final Type<DelistItemPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "delist_item"));
    public static final StreamCodec<FriendlyByteBuf, DelistItemPacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> buf.writeUUID(packet.listingId),
        buf -> new DelistItemPacket(buf.readUUID())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(DelistItemPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player == null) return;

            MarketService.DelistResult result = MarketService.delistItem(player, packet.listingId);
            MarketResultPacket.sendToClient(player, MarketResultPacket.ResultType.DELIST, result.success(), result.errorMessage(), null);
        });
    }

    public static void send(UUID listingId) {
        net.minecraft.client.Minecraft.getInstance().getConnection().send(new DelistItemPacket(listingId));
    }
}