package com.sim.u.kraft.shop.network;

import com.sim.u.kraft.extra.SimUKraftExtra;
import com.sim.u.kraft.feeding.SimuKraftCompat;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.Optional;


public record GetCityBalancePacket() implements CustomPacketPayload {
    public static final Type<GetCityBalancePacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "get_city_balance"));
    public static final StreamCodec<FriendlyByteBuf, GetCityBalancePacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {},
        buf -> new GetCityBalancePacket()
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(GetCityBalancePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player == null) return;

            try {
                double balance = 0;
                Optional<SimuKraftCompat.CityInfo> cityOpt = SimuKraftCompat.findPlayerCity(player.serverLevel(), player.getUUID());
                if (cityOpt.isPresent()) {
                    balance = SimuKraftCompat.getCityBalance(player.serverLevel(), cityOpt.get().cityId());
                }
                CityBalancePacket.sendToClient(player, balance);
            } catch (Exception e) {
                CityBalancePacket.sendToClient(player, 0);
            }
        });
    }

    public static void send() {
        net.minecraft.client.Minecraft.getInstance().getConnection().send(new GetCityBalancePacket());
    }
}
