package com.sim.u.kraft.feeding;

import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record TransferMoneyResponsePacket(String verificationCode, boolean success) implements CustomPacketPayload {
    public static final Type<TransferMoneyResponsePacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "transfer_money_response"));
    public static final StreamCodec<FriendlyByteBuf, TransferMoneyResponsePacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {
            buf.writeBoolean(packet.success());
            if (packet.success() && packet.verificationCode() != null) {
                buf.writeUtf(packet.verificationCode());
            }
        },
        buf -> {
            boolean success = buf.readBoolean();
            String verificationCode = success ? buf.readUtf() : null;
            return new TransferMoneyResponsePacket(verificationCode, success);
        }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void sendToClient(net.minecraft.server.level.ServerPlayer player, String verificationCode, boolean success) {
        player.connection.send(new TransferMoneyResponsePacket(verificationCode, success));
    }

    public static void handle(TransferMoneyResponsePacket packet, net.neoforged.neoforge.network.handling.IPayloadContext context) {
        net.minecraft.client.Minecraft.getInstance().execute(() -> {
            net.minecraft.client.gui.screens.Screen currentScreen = net.minecraft.client.Minecraft.getInstance().screen;
            if (currentScreen instanceof TransferScreen transferScreen) {
                transferScreen.onVerificationCodeReceived(packet.verificationCode(), packet.success());
            }
        });
    }
}