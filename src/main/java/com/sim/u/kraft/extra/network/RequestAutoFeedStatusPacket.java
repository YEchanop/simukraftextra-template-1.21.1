package com.sim.u.kraft.extra.network;

import com.sim.u.kraft.extra.SimUKraftExtra;
import com.sim.u.kraft.extra.scheduler.ScheduleManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record RequestAutoFeedStatusPacket() implements CustomPacketPayload {
    public static final Type<RequestAutoFeedStatusPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "request_auto_feed_status"));
    public static final StreamCodec<FriendlyByteBuf, RequestAutoFeedStatusPacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {},
        buf -> new RequestAutoFeedStatusPacket()
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RequestAutoFeedStatusPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player != null) {
                boolean enabled = ScheduleManager.isAutoFeedEnabled();
                long secondsLeft = ScheduleManager.getSecondsUntilNextFeed();
                boolean running = ScheduleManager.isFeedRunning();
                player.connection.send(new AutoFeedStatusPacket(enabled, secondsLeft, running));
            }
        });
    }

    public static void send() {
        net.minecraft.client.Minecraft.getInstance().getConnection().send(new RequestAutoFeedStatusPacket());
    }
}
