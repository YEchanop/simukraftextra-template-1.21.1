package com.sim.u.kraft.shop.network;

import com.sim.u.kraft.extra.SimUKraftExtra;
import com.sim.u.kraft.shop.ShopScreen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.PacketDistributor;

public record CityBalancePacket(double balance) implements CustomPacketPayload {
    public static final Type<CityBalancePacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "city_balance"));
    public static final StreamCodec<FriendlyByteBuf, CityBalancePacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> buf.writeDouble(packet.balance),
        buf -> new CityBalancePacket(buf.readDouble())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CityBalancePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ShopScreen.setCityBalance(packet.balance());
        });
    }

    public static void sendToClient(ServerPlayer player, double balance) {
        PacketDistributor.sendToPlayer(player, new CityBalancePacket(balance));
    }
}
