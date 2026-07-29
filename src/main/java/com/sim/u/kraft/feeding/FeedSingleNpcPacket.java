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

public record FeedSingleNpcPacket(UUID npcUuid) implements CustomPacketPayload {
    public static final Type<FeedSingleNpcPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "feed_single_npc"));
    public static final StreamCodec<FriendlyByteBuf, FeedSingleNpcPacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> buf.writeUUID(packet.npcUuid()),
        buf -> new FeedSingleNpcPacket(buf.readUUID())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(FeedSingleNpcPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player == null) return;
            
            boolean success = FeedingService.feedSingleNpc(player, packet.npcUuid());
            
            if (success) {
                player.sendSystemMessage(Component.literal("喂食成功"));
            } else {
                player.sendSystemMessage(Component.literal("喂食失败：NPC未找到、权限不足或背包中没有食物"));
            }
            
            FeedingService.NpcListResult result = FeedingService.getNpcListInCity(player);
            NpcListPacket.sendToClient(player, result.npcs(), result.cityName(), result.totalCitizens(), result.hasPermission());
        });
    }

    public static void send(UUID npcUuid) {
        net.minecraft.client.Minecraft.getInstance().getConnection().send(new FeedSingleNpcPacket(npcUuid));
    }
}
