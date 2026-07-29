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

public record SendMessagePacket(UUID listingId, String content, UUID replyTo) implements CustomPacketPayload {
    public static final Type<SendMessagePacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "send_message"));
    public static final StreamCodec<FriendlyByteBuf, SendMessagePacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {
            buf.writeUUID(packet.listingId);
            buf.writeUtf(packet.content);
            buf.writeBoolean(packet.replyTo != null);
            if (packet.replyTo != null) {
                buf.writeUUID(packet.replyTo);
            }
        },
        buf -> {
            UUID listingId = buf.readUUID();
            String content = buf.readUtf();
            UUID replyTo = buf.readBoolean() ? buf.readUUID() : null;
            return new SendMessagePacket(listingId, content, replyTo);
        }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SendMessagePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player == null) return;

            MarketService.MessageResult result = MarketService.addMessage(player, packet.listingId, packet.content, packet.replyTo);
            MessagesResponsePacket.sendToClient(player, result.success(), result.message(), packet.listingId, result.messages());
        });
    }

    public static void send(UUID listingId, String content, UUID replyTo) {
        net.minecraft.client.Minecraft.getInstance().getConnection().send(new SendMessagePacket(listingId, content, replyTo));
    }
}