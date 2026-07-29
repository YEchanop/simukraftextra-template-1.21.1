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

public record BuyItemPacket(UUID listingId, int quantity) implements CustomPacketPayload {
    public static final Type<BuyItemPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "buy_item"));
    public static final StreamCodec<FriendlyByteBuf, BuyItemPacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {
            buf.writeUUID(packet.listingId);
            buf.writeInt(packet.quantity);
        },
        buf -> new BuyItemPacket(buf.readUUID(), buf.readInt())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(BuyItemPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player == null) return;

            MarketService.BuyResult result = MarketService.buyItem(player, packet.listingId, packet.quantity);
            MarketResultPacket.sendToClient(player, MarketResultPacket.ResultType.BUY, result.success(), result.errorMessage(), null);
        });
    }

    public static void send(UUID listingId, int quantity) {
        net.minecraft.client.Minecraft.getInstance().getConnection().send(new BuyItemPacket(listingId, quantity));
    }
}