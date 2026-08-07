package com.sim.u.kraft.extra.network;

import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record RequestCitizenListPacket() implements CustomPacketPayload {
    public static final Type<RequestCitizenListPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "request_citizen_list"));
    public static final StreamCodec<FriendlyByteBuf, RequestCitizenListPacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {},
        buf -> new RequestCitizenListPacket()
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RequestCitizenListPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player != null) {
                CitizenListPacket.sendToClient(player);
            }
        });
    }
}
