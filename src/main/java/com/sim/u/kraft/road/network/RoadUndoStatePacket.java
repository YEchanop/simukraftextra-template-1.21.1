package com.sim.u.kraft.road.network;

import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record RoadUndoStatePacket(boolean canUndo, String undoDesc)
        implements CustomPacketPayload {

    public static final Type<RoadUndoStatePacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "road_undo_state"));

    public static final StreamCodec<FriendlyByteBuf, RoadUndoStatePacket> STREAM_CODEC = StreamCodec.of(
            (buf, pkt) -> {
                buf.writeBoolean(pkt.canUndo());
                buf.writeUtf(pkt.undoDesc());
            },
            buf -> new RoadUndoStatePacket(
                    buf.readBoolean(),
                    buf.readUtf()
            )
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RoadUndoStatePacket pkt, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (net.minecraft.client.Minecraft.getInstance().screen instanceof com.sim.u.kraft.road.RoadBlueprintExportScreen screen) {
                screen.updateUndoButton(pkt.canUndo(), pkt.undoDesc());
            }
        });
    }
}
