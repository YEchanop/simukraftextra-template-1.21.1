package com.sim.u.kraft.feeding;

import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public record OnlinePlayersResponsePacket(List<PlayerInfo> players) implements CustomPacketPayload {
    public static final Type<OnlinePlayersResponsePacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "online_players_response"));
    public static final StreamCodec<FriendlyByteBuf, OnlinePlayersResponsePacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {
            buf.writeInt(packet.players.size());
            for (PlayerInfo info : packet.players) {
                buf.writeUUID(info.uuid());
                buf.writeUtf(info.name());
            }
        },
        buf -> {
            int count = buf.readInt();
            List<PlayerInfo> players = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                UUID uuid = buf.readUUID();
                String name = buf.readUtf();
                players.add(new PlayerInfo(uuid, name));
            }
            return new OnlinePlayersResponsePacket(players);
        }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public record PlayerInfo(UUID uuid, String name) {}

    public static void sendToClient(net.minecraft.server.level.ServerPlayer player, List<PlayerInfo> players) {
        player.connection.send(new OnlinePlayersResponsePacket(players));
    }

    public static void handle(OnlinePlayersResponsePacket packet, net.neoforged.neoforge.network.handling.IPayloadContext context) {
        net.minecraft.client.Minecraft.getInstance().execute(() -> {
            net.minecraft.client.gui.screens.Screen currentScreen = net.minecraft.client.Minecraft.getInstance().screen;
            if (currentScreen instanceof TransferScreen transferScreen) {
                transferScreen.updatePlayerList(packet.players());
            } else if (currentScreen instanceof TradeScreen tradeScreen) {
                tradeScreen.updatePlayerList(packet.players());
            }
        });
    }
}