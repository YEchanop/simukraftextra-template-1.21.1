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

public record PlaceBidPacket(UUID listingId, double bidAmount) implements CustomPacketPayload {
    public static final Type<PlaceBidPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "place_bid"));
    public static final StreamCodec<FriendlyByteBuf, PlaceBidPacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {
            buf.writeUUID(packet.listingId);
            buf.writeDouble(packet.bidAmount);
        },
        buf -> new PlaceBidPacket(buf.readUUID(), buf.readDouble())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PlaceBidPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player == null) return;

            MarketService.placeBid(player, packet.listingId, packet.bidAmount);
        });
    }

    public static void send(UUID listingId, double bidAmount) {
        net.minecraft.client.Minecraft.getInstance().getConnection().send(new PlaceBidPacket(listingId, bidAmount));
    }
}
