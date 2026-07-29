package com.sim.u.kraft.feeding;

import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record LoanResultPacket(boolean success, String message, boolean isRepay) implements CustomPacketPayload {
    public static final Type<LoanResultPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "loan_result"));
    public static final StreamCodec<FriendlyByteBuf, LoanResultPacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {
            buf.writeBoolean(packet.success());
            buf.writeUtf(packet.message() != null ? packet.message() : "");
            buf.writeBoolean(packet.isRepay());
        },
        buf -> new LoanResultPacket(buf.readBoolean(), buf.readUtf(), buf.readBoolean())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(LoanResultPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (LoanScreen.currentScreen != null) {
                LoanScreen.currentScreen.handleLoanResult(packet);
            }
        });
    }

    public static void sendToClient(net.minecraft.server.level.ServerPlayer player, boolean success, String message, boolean isRepay) {
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, new LoanResultPacket(success, message, isRepay));
    }
}