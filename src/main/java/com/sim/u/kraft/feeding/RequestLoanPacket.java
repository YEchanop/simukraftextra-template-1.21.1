package com.sim.u.kraft.feeding;

import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record RequestLoanPacket(double amount) implements CustomPacketPayload {
    public static final Type<RequestLoanPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "request_loan"));
    public static final StreamCodec<FriendlyByteBuf, RequestLoanPacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> buf.writeDouble(packet.amount()),
        buf -> new RequestLoanPacket(buf.readDouble())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RequestLoanPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player == null) return;

            LoanService.LoanResult result = LoanService.requestLoan(player, packet.amount());
            LoanResultPacket.sendToClient(player, result.success(), result.message(), false);
        });
    }

    public static void send(double amount) {
        net.minecraft.client.Minecraft.getInstance().getConnection().send(new RequestLoanPacket(amount));
    }
}