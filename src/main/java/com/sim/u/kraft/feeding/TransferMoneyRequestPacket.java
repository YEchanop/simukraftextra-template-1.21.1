package com.sim.u.kraft.feeding;

import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

public record TransferMoneyRequestPacket(UUID targetPlayerUuid, double amount) implements CustomPacketPayload {
    public static final Type<TransferMoneyRequestPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "transfer_money_request"));
    public static final StreamCodec<FriendlyByteBuf, TransferMoneyRequestPacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {
            buf.writeUUID(packet.targetPlayerUuid());
            buf.writeDouble(packet.amount());
        },
        buf -> new TransferMoneyRequestPacket(buf.readUUID(), buf.readDouble())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(TransferMoneyRequestPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player == null) return;

            String verificationCode = FeedingService.generateTransferVerificationCode(player, packet.targetPlayerUuid(), packet.amount());
            boolean success = verificationCode != null;

            TransferMoneyResponsePacket.sendToClient(player, verificationCode, success);
        });
    }

    public static void send(UUID targetPlayerUuid, double amount) {
        net.minecraft.client.Minecraft.getInstance().getConnection().send(new TransferMoneyRequestPacket(targetPlayerUuid, amount));
    }
}