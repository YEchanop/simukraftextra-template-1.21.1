package com.sim.u.kraft.feeding.network;

import com.sim.u.kraft.feeding.FeedingService;
import com.sim.u.kraft.feeding.TradeItemsResultPacket;
import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

public record TradeAcceptPacket(UUID sellerUuid, UUID buyerUuid, double amount, ItemStack itemStack, String verificationCode) implements CustomPacketPayload {
    public static final Type<TradeAcceptPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "trade_accept"));
    public static final StreamCodec<FriendlyByteBuf, TradeAcceptPacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {
            buf.writeUUID(packet.sellerUuid());
            buf.writeUUID(packet.buyerUuid());
            buf.writeDouble(packet.amount());
            buf.writeVarInt(packet.itemStack().isEmpty() ? 0 : net.minecraft.core.registries.BuiltInRegistries.ITEM.getId(packet.itemStack().getItem()));
            buf.writeVarInt(packet.itemStack().getCount());
            buf.writeUtf(packet.verificationCode());
        },
        buf -> {
            UUID sellerUuid = buf.readUUID();
            UUID buyerUuid = buf.readUUID();
            double amount = buf.readDouble();
            int itemId = buf.readVarInt();
            int count = buf.readVarInt();
            ItemStack itemStack = itemId == 0 ? ItemStack.EMPTY : new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.byId(itemId), count);
            String code = buf.readUtf();
            return new TradeAcceptPacket(sellerUuid, buyerUuid, amount, itemStack, code);
        }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(TradeAcceptPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer buyer = (ServerPlayer) context.player();
            FeedingService.TradeResult result = FeedingService.processBuyerAccept(
                buyer,
                packet.sellerUuid(),
                packet.amount(),
                packet.itemStack()
            );
            TradeItemsResultPacket.sendToClient(buyer, result.success(), result.errorMessage());
        });
    }

    public static void send(UUID sellerUuid, UUID buyerUuid, double amount, ItemStack itemStack, String verificationCode) {
        net.minecraft.client.Minecraft.getInstance().getConnection().send(new TradeAcceptPacket(sellerUuid, buyerUuid, amount, itemStack, verificationCode));
    }
}