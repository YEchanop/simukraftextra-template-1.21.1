package com.sim.u.kraft.extra.network;

import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record AutoFeedStatusPacket(boolean enabled, long secondsLeft, boolean running) implements CustomPacketPayload {
    public static final Type<AutoFeedStatusPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "auto_feed_status"));
    public static final StreamCodec<FriendlyByteBuf, AutoFeedStatusPacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {
            buf.writeBoolean(packet.enabled());
            buf.writeLong(packet.secondsLeft());
            buf.writeBoolean(packet.running());
        },
        buf -> new AutoFeedStatusPacket(buf.readBoolean(), buf.readLong(), buf.readBoolean())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private static boolean lastEnabled;
    private static long lastSecondsLeft;
    private static boolean lastRunning;

    public static boolean isEnabled() { return lastEnabled; }
    public static long getSecondsLeft() { return lastSecondsLeft; }
    public static boolean isRunning() { return lastRunning; }

    public static void handle(AutoFeedStatusPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            lastEnabled = packet.enabled();
            lastSecondsLeft = packet.secondsLeft();
            lastRunning = packet.running();
        });
    }
}
