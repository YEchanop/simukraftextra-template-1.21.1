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

public record CitizenManageActionPacket(Action action, UUID npcUuid, String newName) implements CustomPacketPayload {
    public static final Type<CitizenManageActionPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "citizen_manage_action"));
    public static final StreamCodec<FriendlyByteBuf, CitizenManageActionPacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {
            buf.writeEnum(packet.action());
            buf.writeUUID(packet.npcUuid());
            buf.writeUtf(packet.newName() != null ? packet.newName() : "");
        },
        buf -> new CitizenManageActionPacket(buf.readEnum(Action.class), buf.readUUID(), buf.readUtf())
    );

    public enum Action {
        DISMISS,
        EXILE,
        RENAME
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CitizenManageActionPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player == null) return;
            
            boolean success = false;
            String message = "";
            
            switch (packet.action()) {
                case DISMISS -> {
                    success = FeedingService.fireCitizen(player, packet.npcUuid());
                    message = success ? "解雇成功" : "解雇失败";
                }
                case EXILE -> {
                    success = FeedingService.exileCitizen(player, packet.npcUuid());
                    message = success ? "流放成功" : "流放失败";
                }
                case RENAME -> {
                    success = FeedingService.renameNpc(player, packet.npcUuid(), packet.newName());
                    message = success ? "重命名成功" : "重命名失败";
                }
            }
            
            player.sendSystemMessage(Component.literal(message));
            
            FeedingService.NpcListResult result = FeedingService.getNpcListInCity(player);
            NpcListPacket.sendToClient(player, result.npcs(), result.cityName(), result.totalCitizens(), result.hasPermission());
        });
    }

    public static void send(Action action, UUID npcUuid) {
        send(action, npcUuid, "");
    }

    public static void send(Action action, UUID npcUuid, String newName) {
        net.minecraft.client.Minecraft.getInstance().getConnection().send(new CitizenManageActionPacket(action, npcUuid, newName));
    }
}
