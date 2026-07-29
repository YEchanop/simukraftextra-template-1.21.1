package com.sim.u.kraft.feeding;

import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record TradeItemsResponsePacket(String verificationCode, boolean success) implements CustomPacketPayload {
    public static final Type<TradeItemsResponsePacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "trade_items_response"));
    public static final StreamCodec<FriendlyByteBuf, TradeItemsResponsePacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {
            buf.writeBoolean(packet.success());
            if (packet.success() && packet.verificationCode() != null) {
                buf.writeUtf(packet.verificationCode());
            }
        },
        buf -> {
            boolean success = buf.readBoolean();
            String verificationCode = success ? buf.readUtf() : null;
            return new TradeItemsResponsePacket(verificationCode, success);
        }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void sendToClient(net.minecraft.server.level.ServerPlayer player, String verificationCode, boolean success) {
        player.connection.send(new TradeItemsResponsePacket(verificationCode, success));
    }

    public static void handle(TradeItemsResponsePacket packet, net.neoforged.neoforge.network.handling.IPayloadContext context) {
        net.minecraft.client.Minecraft.getInstance().execute(() -> {
            net.minecraft.client.gui.screens.Screen currentScreen = net.minecraft.client.Minecraft.getInstance().screen;
            if (currentScreen instanceof TradeScreen tradeScreen) {
                tradeScreen.onVerificationCodeReceived(packet.verificationCode(), packet.success());
            }
        });
    }
}