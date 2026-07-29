package com.sim.u.kraft.feeding;

import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

public record TeleportToNpcPacket(UUID npcUuid) implements CustomPacketPayload {
    public static final Type<TeleportToNpcPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "teleport_to_npc"));
    public static final StreamCodec<FriendlyByteBuf, TeleportToNpcPacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> buf.writeUUID(packet.npcUuid()),
        buf -> new TeleportToNpcPacket(buf.readUUID())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(TeleportToNpcPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player == null) return;
            
            boolean success = FeedingService.teleportToNpc(player, packet.npcUuid());
            
            if (success) {
                player.sendSystemMessage(Component.literal("传送成功"));
            } else {
                player.sendSystemMessage(Component.literal("传送失败：NPC未找到、权限不足或无法传送"));
            }
        });
    }

    public static void send(UUID npcUuid) {
        net.minecraft.client.Minecraft.getInstance().getConnection().send(new TeleportToNpcPacket(npcUuid));
    }
}
