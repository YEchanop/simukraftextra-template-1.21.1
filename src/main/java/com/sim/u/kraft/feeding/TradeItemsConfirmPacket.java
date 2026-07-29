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

public record TradeItemsConfirmPacket(UUID targetPlayerUuid, double amount, ItemStack itemStack, String verificationCode) implements CustomPacketPayload {
    public static final Type<TradeItemsConfirmPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "trade_items_confirm"));
    public static final StreamCodec<FriendlyByteBuf, TradeItemsConfirmPacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {
            buf.writeUUID(packet.targetPlayerUuid());
            buf.writeDouble(packet.amount());
            buf.writeVarInt(packet.itemStack().isEmpty() ? 0 : net.minecraft.core.registries.BuiltInRegistries.ITEM.getId(packet.itemStack().getItem()));
            buf.writeVarInt(packet.itemStack().getCount());
            buf.writeUtf(packet.verificationCode());
        },
        buf -> {
            UUID uuid = buf.readUUID();
            double amount = buf.readDouble();
            int itemId = buf.readVarInt();
            int count = buf.readVarInt();
            ItemStack itemStack = itemId == 0 ? ItemStack.EMPTY : new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.byId(itemId), count);
            String verificationCode = buf.readUtf();
            return new TradeItemsConfirmPacket(uuid, amount, itemStack, verificationCode);
        }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(TradeItemsConfirmPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player == null) return;

            FeedingService.TradeResult result = FeedingService.confirmTrade(player, packet.targetPlayerUuid(), packet.amount(), packet.itemStack(), packet.verificationCode());

            TradeItemsResultPacket.sendToClient(player, result.success(), result.errorMessage());
        });
    }

    public static void send(UUID targetPlayerUuid, double amount, ItemStack itemStack, String verificationCode) {
        net.minecraft.client.Minecraft.getInstance().getConnection().send(new TradeItemsConfirmPacket(targetPlayerUuid, amount, itemStack, verificationCode));
    }
}