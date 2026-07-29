package com.sim.u.kraft.feeding;

import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record RepayLoanPacket() implements CustomPacketPayload {
    public static final Type<RepayLoanPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "repay_loan"));
    public static final StreamCodec<FriendlyByteBuf, RepayLoanPacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {},
        buf -> new RepayLoanPacket()
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RepayLoanPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player == null) return;

            LoanService.LoanResult result = LoanService.repayLoan(player);
            LoanResultPacket.sendToClient(player, result.success(), result.message(), true);
        });
    }

    public static void send() {
        net.minecraft.client.Minecraft.getInstance().getConnection().send(new RepayLoanPacket());
    }
}