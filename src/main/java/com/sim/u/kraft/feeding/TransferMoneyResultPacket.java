package com.sim.u.kraft.feeding;

import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record TransferMoneyResultPacket(boolean success, String errorMessage) implements CustomPacketPayload {
    public static final Type<TransferMoneyResultPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "transfer_money_result"));
    public static final StreamCodec<FriendlyByteBuf, TransferMoneyResultPacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {
            buf.writeBoolean(packet.success());
            buf.writeUtf(packet.errorMessage() != null ? packet.errorMessage() : "");
        },
        buf -> {
            boolean success = buf.readBoolean();
            String errorMessage = buf.readUtf();
            return new TransferMoneyResultPacket(success, errorMessage.isEmpty() ? null : errorMessage);
        }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void sendToClient(net.minecraft.server.level.ServerPlayer player, boolean success, String errorMessage) {
        player.connection.send(new TransferMoneyResultPacket(success, errorMessage));
    }

    public static void handle(TransferMoneyResultPacket packet, net.neoforged.neoforge.network.handling.IPayloadContext context) {
        net.minecraft.client.Minecraft.getInstance().execute(() -> {
            net.minecraft.client.gui.screens.Screen currentScreen = net.minecraft.client.Minecraft.getInstance().screen;
            if (currentScreen instanceof TransferScreen transferScreen) {
                transferScreen.onTransferResult(packet.success(), packet.errorMessage());
            }
        });
    }
}