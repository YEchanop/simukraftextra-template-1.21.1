package com.sim.u.kraft.feeding;

import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
public record GetLoanStatusPacket() implements CustomPacketPayload {
    public static final Type<GetLoanStatusPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "get_loan_status"));
    public static final StreamCodec<FriendlyByteBuf, GetLoanStatusPacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {},
        buf -> new GetLoanStatusPacket()
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(GetLoanStatusPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player == null) return;

            var cityOpt = SimuKraftCompat.findPlayerCity(player.serverLevel(), player.getUUID());
            if (cityOpt.isEmpty()) {
                LoanStatusPacket.sendToClient(player, false, 0, 0, 0, 0);
                return;
            }

            LoanService.LoanData loan = LoanService.getCityLoan(cityOpt.get().cityId());
            if (loan == null || loan.isRepaid()) {
                LoanStatusPacket.sendToClient(player, false, 0, 0, 0, 0);
                return;
            }

            double principal = loan.principal();
            double total = LoanService.calculateTotalRepayment(player.serverLevel(), loan);
            double interest = total - principal;
            long remainingDays = LoanService.getRemainingDays(player.serverLevel(), loan);

            LoanStatusPacket.sendToClient(player, true, principal, interest, total, remainingDays);
        });
    }

    public static void send() {
        net.minecraft.client.Minecraft.getInstance().getConnection().send(new GetLoanStatusPacket());
    }
}