package com.sim.u.kraft.economy.market.network;

import com.sim.u.kraft.economy.market.MarketItem;
import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public record MessagesResponsePacket(boolean success, String message, UUID listingId, List<MessageInfo> messages) implements CustomPacketPayload {
    public static final Type<MessagesResponsePacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "messages_response"));
    public static final StreamCodec<FriendlyByteBuf, MessagesResponsePacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {
            buf.writeBoolean(packet.success);
            buf.writeUtf(packet.message != null ? packet.message : "");
            buf.writeBoolean(packet.listingId != null);
            if (packet.listingId != null) {
                buf.writeUUID(packet.listingId);
            }
            buf.writeInt(packet.messages.size());
            for (MessageInfo msg : packet.messages) {
                buf.writeUUID(msg.messageId());
                buf.writeUUID(msg.senderId());
                buf.writeUtf(msg.senderName());
                buf.writeUtf(msg.content());
                buf.writeLong(msg.timestamp());
                buf.writeBoolean(msg.replyTo() != null);
                if (msg.replyTo() != null) {
                    buf.writeUUID(msg.replyTo());
                }
            }
        },
        buf -> {
            boolean success = buf.readBoolean();
            String message = buf.readUtf();
            UUID listingId = buf.readBoolean() ? buf.readUUID() : null;
            int count = buf.readInt();
            List<MessageInfo> messages = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                UUID messageId = buf.readUUID();
                UUID senderId = buf.readUUID();
                String senderName = buf.readUtf();
                String content = buf.readUtf();
                long timestamp = buf.readLong();
                UUID replyTo = buf.readBoolean() ? buf.readUUID() : null;
                messages.add(new MessageInfo(messageId, senderId, senderName, content, timestamp, replyTo));
            }
            return new MessagesResponsePacket(success, message, listingId, messages);
        }
    );

    public record MessageInfo(
            UUID messageId,
            UUID senderId,
            String senderName,
            String content,
            long timestamp,
            UUID replyTo
    ) {}

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void sendToClient(ServerPlayer player, boolean success, String message, UUID listingId, List<MarketItem.Message> messages) {
        List<MessageInfo> infos = new ArrayList<>();
        if (messages != null) {
            for (MarketItem.Message msg : messages) {
                infos.add(new MessageInfo(msg.messageId(), msg.senderId(), msg.senderName(), msg.content(), msg.timestamp(), msg.replyTo()));
            }
        }
        PacketDistributor.sendToPlayer(player, new MessagesResponsePacket(success, message, listingId, infos));
    }

    public static void handle(MessagesResponsePacket packet, net.neoforged.neoforge.network.handling.IPayloadContext context) {
        context.enqueueWork(() -> {
            var screen = net.minecraft.client.Minecraft.getInstance().screen;
            if (screen instanceof com.sim.u.kraft.economy.market.BuyItemScreen buyItemScreen) {
                buyItemScreen.onMessagesResponse(packet);
            } else if (screen instanceof com.sim.u.kraft.economy.market.AuctionScreen auctionScreen) {
                auctionScreen.onMessagesResponse(packet);
            }
        });
    }
}