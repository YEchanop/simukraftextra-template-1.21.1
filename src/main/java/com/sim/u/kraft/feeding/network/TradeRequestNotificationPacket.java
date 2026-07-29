package com.sim.u.kraft.feeding.network;

import com.sim.u.kraft.feeding.TradeScreen;
import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

public record TradeRequestNotificationPacket(UUID sellerUuid, String sellerName, ItemStack itemStack) implements CustomPacketPayload {
    public static final Type<TradeRequestNotificationPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "trade_request_notification"));
    public static final StreamCodec<FriendlyByteBuf, TradeRequestNotificationPacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {
            buf.writeUUID(packet.sellerUuid());
            buf.writeUtf(packet.sellerName());
            buf.writeVarInt(packet.itemStack().isEmpty() ? 0 : net.minecraft.core.registries.BuiltInRegistries.ITEM.getId(packet.itemStack().getItem()));
            buf.writeVarInt(packet.itemStack().getCount());
        },
        buf -> {
            UUID uuid = buf.readUUID();
            String name = buf.readUtf();
            int itemId = buf.readVarInt();
            int count = buf.readVarInt();
            ItemStack itemStack = itemId == 0 ? ItemStack.EMPTY : new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.byId(itemId), count);
            return new TradeRequestNotificationPacket(uuid, name, itemStack);
        }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(TradeRequestNotificationPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            TradeScreen.onTradeRequestReceived(packet);
        });
    }

    public static void send(ServerPlayer targetPlayer, ServerPlayer seller, ItemStack itemStack) {
        PacketDistributor.sendToPlayer(targetPlayer, new TradeRequestNotificationPacket(
            seller.getUUID(),
            seller.getName().getString(),
            itemStack
        ));
    }
}