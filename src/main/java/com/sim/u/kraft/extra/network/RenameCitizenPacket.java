package com.sim.u.kraft.extra.network;

import com.sim.u.kraft.extra.SimUKraftExtra;
import com.sim.u.kraft.feeding.SimuKraftCompat;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

public record RenameCitizenPacket(UUID citizenId, String newName) implements CustomPacketPayload {
    public static final Type<RenameCitizenPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "rename_citizen"));
    public static final StreamCodec<FriendlyByteBuf, RenameCitizenPacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {
            buf.writeUUID(packet.citizenId);
            buf.writeUtf(packet.newName);
        },
        buf -> new RenameCitizenPacket(buf.readUUID(), buf.readUtf())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RenameCitizenPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player == null) return;

            String name = packet.newName().trim();
            if (name.isEmpty() || name.length() > 32) {
                player.sendSystemMessage(Component.translatable(
                        name.isEmpty() ? "command.simukraftextra.rename.empty" : "command.simukraftextra.rename.too_long"));
                return;
            }

            ServerLevel level = player.serverLevel();
            SimuKraftCompat.CitizenInfo citizen = SimuKraftCompat.findCitizen(level, packet.citizenId()).orElse(null);
            if (citizen == null) {
                player.sendSystemMessage(Component.translatable("command.simukraftextra.rename.not_found"));
                return;
            }

            // 检查玩家是否有权限管理该市民所在城市
            SimuKraftCompat.CityInfo city = SimuKraftCompat.findPlayerCity(level, player.getUUID()).orElse(null);
            if (city == null || !city.cityId().equals(citizen.cityId())) {
                player.sendSystemMessage(Component.translatable("command.simukraftextra.rename.no_permission"));
                return;
            }

            String oldName = citizen.name();
            boolean ok = SimuKraftCompat.renameCitizen(level, packet.citizenId(), name);
            if (ok) {
                player.sendSystemMessage(Component.translatable("command.simukraftextra.rename.success", oldName, name));
            } else {
                player.sendSystemMessage(Component.translatable("command.simukraftextra.rename.failed"));
            }
        });
    }

    public static void send(UUID citizenId, String newName) {
        net.minecraft.client.Minecraft.getInstance().getConnection().send(new RenameCitizenPacket(citizenId, newName));
    }
}
