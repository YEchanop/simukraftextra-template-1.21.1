package com.sim.u.kraft.shop.network;

import com.sim.u.kraft.extra.SimUKraftExtra;
import com.sim.u.kraft.shop.ShopScreen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.PacketDistributor;

public record ShopResultPacket(ResultType resultType, boolean success, String message, double amount) implements CustomPacketPayload {
    public enum ResultType {
        BUY,
        SELL
    }

    public static final Type<ShopResultPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "shop_result"));
    public static final StreamCodec<FriendlyByteBuf, ShopResultPacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {
            buf.writeEnum(packet.resultType);
            buf.writeBoolean(packet.success);
            buf.writeUtf(packet.message == null ? "" : packet.message);
            buf.writeDouble(packet.amount);
        },
        buf -> new ShopResultPacket(buf.readEnum(ResultType.class), buf.readBoolean(), buf.readUtf(), buf.readDouble())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ShopResultPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ShopScreen.setResult(packet.resultType, packet.success, packet.message, packet.amount);
        });
    }

    public static void sendToClient(ServerPlayer player, ResultType resultType, boolean success, String message, double amount) {
        PacketDistributor.sendToPlayer(player, new ShopResultPacket(resultType, success, message, amount));
    }
}