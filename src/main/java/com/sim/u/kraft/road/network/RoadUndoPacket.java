package com.sim.u.kraft.road.network;

import com.sim.u.kraft.extra.SimUKraftExtra;
import com.sim.u.kraft.road.RoadUndoStack;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record RoadUndoPacket() implements CustomPacketPayload {

    public static final Type<RoadUndoPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "road_undo"));

    public static final StreamCodec<FriendlyByteBuf, RoadUndoPacket> STREAM_CODEC = StreamCodec.of(
            (buf, pkt) -> {},
            buf -> new RoadUndoPacket()
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RoadUndoPacket pkt, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;

            if (!RoadUndoStack.canUndo(player)) {
                player.sendSystemMessage(Component.literal("§7无可撤销的操作").withStyle(net.minecraft.ChatFormatting.GRAY));
                syncState(player);
                return;
            }
            RoadUndoStack.UndoResult result = RoadUndoStack.undoWithVerification(player);
            if (result.success) {
                player.sendSystemMessage(Component.literal("§e已撤销: " + result.blocksRestored + " 方块"));
            } else {
                player.sendSystemMessage(Component.literal("§c无法撤销: " + result.failReason)
                        .withStyle(net.minecraft.ChatFormatting.RED));
            }
            syncState(player);
        });
    }

    private static void syncState(ServerPlayer player) {
        boolean canUndo = RoadUndoStack.canUndo(player);
        String undoDesc = RoadUndoStack.getUndoDescription(player);
        player.connection.send(new RoadUndoStatePacket(canUndo, undoDesc));
    }

    public static void send() {
        var conn = net.minecraft.client.Minecraft.getInstance().getConnection();
        if (conn != null) {
            conn.send(new RoadUndoPacket());
        } else {
            SimUKraftExtra.LOGGER.warn("[RoadUndo] 无法发送撤销包: 连接为空");
        }
    }
}
