package com.sim.u.kraft.feeding;

import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public record NpcListPacket(List<NpcInfo> npcs, String cityName, int totalCitizens, boolean hasPermission) implements CustomPacketPayload {
    public static final Type<NpcListPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "npc_list"));
    public static final StreamCodec<FriendlyByteBuf, NpcListPacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {
            buf.writeInt(packet.npcs.size());
            for (NpcInfo info : packet.npcs) {
                buf.writeUUID(info.uuid());
                buf.writeUtf(info.name());
                buf.writeDouble(info.currentHunger());
                buf.writeDouble(info.maxHunger());
                buf.writeUtf(info.jobType());
                buf.writeUtf(info.jobId() != null ? info.jobId() : "");
                buf.writeUtf(info.jobName() != null ? info.jobName() : "");
                buf.writeDouble(info.health());
                buf.writeDouble(info.happiness());
                buf.writeUtf(info.workStatus());
                buf.writeUtf(info.gender() != null ? info.gender() : "");
                buf.writeInt(info.age());
                buf.writeInt(info.lifespan());
                buf.writeInt(info.level());
                buf.writeInt(info.xp());
                buf.writeInt(info.maxLevel());
                buf.writeUtf(info.homeInfo() != null ? info.homeInfo() : "");
                buf.writeUtf(info.workplaceInfo() != null ? info.workplaceInfo() : "");
                buf.writeInt(info.bedCount());
                buf.writeInt(info.unitCount());
                buf.writeBoolean(info.pregnant());
                buf.writeInt(info.pregnancyDays());
                buf.writeBoolean(info.married());
                buf.writeUtf(info.spouseName() != null ? info.spouseName() : "");
                buf.writeUtf(info.familyName() != null ? info.familyName() : "");
                buf.writeUtf(info.clanName() != null ? info.clanName() : "");
            }
            buf.writeUtf(packet.cityName() != null ? packet.cityName() : "");
            buf.writeInt(packet.totalCitizens());
            buf.writeBoolean(packet.hasPermission());
        },
        buf -> {
            int count = buf.readInt();
            List<NpcInfo> npcs = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                UUID uuid = buf.readUUID();
                String name = buf.readUtf();
                double currentHunger = buf.readDouble();
                double maxHunger = buf.readDouble();
                String jobType = buf.readUtf();
                String jobId = buf.readUtf();
                String jobName = buf.readUtf();
                double health = buf.readDouble();
                double happiness = buf.readDouble();
                String workStatus = buf.readUtf();
                String gender = buf.readUtf();
                int age = buf.readInt();
                int lifespan = buf.readInt();
                int level = buf.readInt();
                int xp = buf.readInt();
                int maxLevel = buf.readInt();
                String homeInfo = buf.readUtf();
                String workplaceInfo = buf.readUtf();
                int bedCount = buf.readInt();
                int unitCount = buf.readInt();
                boolean pregnant = buf.readBoolean();
                int pregnancyDays = buf.readInt();
                boolean married = buf.readBoolean();
                String spouseName = buf.readUtf();
                String familyName = buf.readUtf();
                String clanName = buf.readUtf();
                npcs.add(new NpcInfo(uuid, name, currentHunger, maxHunger, jobType, jobId, jobName, health, happiness, workStatus, gender, age, lifespan, level, xp, maxLevel, homeInfo, workplaceInfo, bedCount, unitCount, pregnant, pregnancyDays, married, spouseName, familyName, clanName));
            }
            String cityName = buf.readUtf();
            int totalCitizens = buf.readInt();
            boolean hasPermission = buf.readBoolean();
            return new NpcListPacket(npcs, cityName, totalCitizens, hasPermission);
        }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public record NpcInfo(UUID uuid, String name, double currentHunger, double maxHunger,
                          String jobType, String jobId, String jobName, double health, double happiness, String workStatus, String gender,
                          int age, int lifespan, int level, int xp, int maxLevel, String homeInfo, String workplaceInfo, int bedCount, int unitCount, boolean pregnant, int pregnancyDays, boolean married, String spouseName, String familyName, String clanName) {
        public double getHungerPercentage() {
            if (maxHunger <= 0) return 1.0;
            return currentHunger / maxHunger;
        }
        
        public boolean isFull() {
            return getHungerPercentage() >= 0.95;
        }
        
        public boolean isHungry() {
            return getHungerPercentage() < 0.5;
        }
    }

    public static void sendToClient(net.minecraft.server.level.ServerPlayer player, List<NpcInfo> npcs, String cityName, int totalCitizens, boolean hasPermission) {
        player.connection.send(new NpcListPacket(npcs, cityName, totalCitizens, hasPermission));
    }

    public static void handle(NpcListPacket packet, net.neoforged.neoforge.network.handling.IPayloadContext context) {
        net.minecraft.client.Minecraft.getInstance().execute(() -> {
            net.minecraft.client.gui.screens.Screen currentScreen = net.minecraft.client.Minecraft.getInstance().screen;
            if (currentScreen instanceof com.sim.u.kraft.extra.resurrection.WhistleScreen whistleScreen) {
                whistleScreen.updateNpcList(packet.npcs(), packet.cityName(), packet.totalCitizens(), packet.hasPermission());
            }
        });
    }
}
