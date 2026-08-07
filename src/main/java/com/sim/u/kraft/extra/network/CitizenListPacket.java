package com.sim.u.kraft.extra.network;

import com.sim.u.kraft.extra.SimUKraftExtra;
import com.sim.u.kraft.feeding.SimuKraftCompat;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public record CitizenListPacket(List<CitizenEntry> citizens) implements CustomPacketPayload {
    public static final Type<CitizenListPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "citizen_list"));
    public static final StreamCodec<FriendlyByteBuf, CitizenListPacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {
            buf.writeVarInt(packet.citizens().size());
            for (CitizenEntry entry : packet.citizens()) {
                buf.writeUUID(entry.citizenId());
                buf.writeUtf(entry.name());
                buf.writeUtf(entry.job());
                buf.writeInt(entry.age());
                buf.writeUtf(entry.gender());
            }
        },
        buf -> {
            int size = buf.readVarInt();
            List<CitizenEntry> citizens = new ArrayList<>(size);
            for (int i = 0; i < size; i++) {
                citizens.add(new CitizenEntry(
                        buf.readUUID(),
                        buf.readUtf(),
                        buf.readUtf(),
                        buf.readInt(),
                        buf.readUtf()));
            }
            return new CitizenListPacket(citizens);
        }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public record CitizenEntry(UUID citizenId, String name, String job, int age, String gender) {}

    public static void handle(CitizenListPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            com.sim.u.kraft.extra.citizen.CitizenManageScreen.open(packet);
        });
    }

    public static void request() {
        net.minecraft.client.Minecraft.getInstance().getConnection().send(new RequestCitizenListPacket());
    }

    public static void sendToClient(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        SimuKraftCompat.CityInfo city = SimuKraftCompat.findPlayerCity(level, player.getUUID()).orElse(null);
        List<CitizenEntry> entries = new ArrayList<>();
        if (city != null) {
            List<SimuKraftCompat.CitizenInfo> citizens = SimuKraftCompat.listCitizensByCity(level, city.cityId());
            for (SimuKraftCompat.CitizenInfo c : citizens) {
                entries.add(new CitizenEntry(c.uuid(), c.name(), c.jobName(), c.age(), c.gender()));
            }
        }
        player.connection.send(new CitizenListPacket(entries));
    }
}
