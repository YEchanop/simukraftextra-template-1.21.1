package com.sim.u.kraft.feeding;

import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record LoanStatusPacket(boolean hasLoan, double principal, double interest, double total, long remainingDays) implements CustomPacketPayload {
    public static final Type<LoanStatusPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "loan_status"));
    public static final StreamCodec<FriendlyByteBuf, LoanStatusPacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {
            buf.writeBoolean(packet.hasLoan());
            buf.writeDouble(packet.principal());
            buf.writeDouble(packet.interest());
            buf.writeDouble(packet.total());
            buf.writeLong(packet.remainingDays());
        },
        buf -> new LoanStatusPacket(buf.readBoolean(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readLong())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(LoanStatusPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (LoanScreen.currentScreen != null) {
                LoanScreen.currentScreen.updateLoanStatus(packet);
            }
        });
    }

    public static void sendToClient(net.minecraft.server.level.ServerPlayer player, boolean hasLoan, double principal, double interest, double total, long remainingDays) {
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, new LoanStatusPacket(hasLoan, principal, interest, total, remainingDays));
    }
}