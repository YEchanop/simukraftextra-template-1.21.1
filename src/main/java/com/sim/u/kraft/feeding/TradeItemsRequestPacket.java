package com.sim.u.kraft.feeding;

import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

public record TradeItemsRequestPacket(UUID targetPlayerUuid, double amount, ItemStack itemStack) implements CustomPacketPayload {
    public static final Type<TradeItemsRequestPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "trade_items_request"));
    public static final StreamCodec<FriendlyByteBuf, TradeItemsRequestPacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {
            buf.writeUUID(packet.targetPlayerUuid());
            buf.writeDouble(packet.amount());
            buf.writeVarInt(packet.itemStack().isEmpty() ? 0 : net.minecraft.core.registries.BuiltInRegistries.ITEM.getId(packet.itemStack().getItem()));
            buf.writeVarInt(packet.itemStack().getCount());
        },
        buf -> {
            UUID uuid = buf.readUUID();
            double amount = buf.readDouble();
            int itemId = buf.readVarInt();
            int count = buf.readVarInt();
            ItemStack itemStack = itemId == 0 ? ItemStack.EMPTY : new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.byId(itemId), count);
            return new TradeItemsRequestPacket(uuid, amount, itemStack);
        }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(TradeItemsRequestPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player == null) return;

            String verificationCode = FeedingService.generateTradeVerificationCode(player, packet.targetPlayerUuid(), packet.amount(), packet.itemStack());
            boolean success = verificationCode != null;

            TradeItemsResponsePacket.sendToClient(player, verificationCode, success);
        });
    }

    public static void send(UUID targetPlayerUuid, double amount, ItemStack itemStack) {
        net.minecraft.client.Minecraft.getInstance().getConnection().send(new TradeItemsRequestPacket(targetPlayerUuid, amount, itemStack));
    }
}