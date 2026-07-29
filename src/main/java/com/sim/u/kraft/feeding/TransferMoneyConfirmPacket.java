package com.sim.u.kraft.feeding;

import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

public record TransferMoneyConfirmPacket(UUID targetPlayerUuid, double amount, String verificationCode) implements CustomPacketPayload {
    public static final Type<TransferMoneyConfirmPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "transfer_money_confirm"));
    public static final StreamCodec<FriendlyByteBuf, TransferMoneyConfirmPacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {
            buf.writeUUID(packet.targetPlayerUuid());
            buf.writeDouble(packet.amount());
            buf.writeUtf(packet.verificationCode());
        },
        buf -> new TransferMoneyConfirmPacket(buf.readUUID(), buf.readDouble(), buf.readUtf())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(TransferMoneyConfirmPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player == null) return;

            FeedingService.TransferResult result = FeedingService.confirmTransfer(player, packet.targetPlayerUuid(), packet.amount(), packet.verificationCode());

            TransferMoneyResultPacket.sendToClient(player, result.success(), result.errorMessage());
        });
    }

    public static void send(UUID targetPlayerUuid, double amount, String verificationCode) {
        net.minecraft.client.Minecraft.getInstance().getConnection().send(new TransferMoneyConfirmPacket(targetPlayerUuid, amount, verificationCode));
    }
}