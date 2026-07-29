package com.sim.u.kraft.feeding;

import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;


public record GetOnlinePlayersPacket() implements CustomPacketPayload {
    public static final Type<GetOnlinePlayersPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "get_online_players"));
    public static final StreamCodec<FriendlyByteBuf, GetOnlinePlayersPacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {},
        buf -> new GetOnlinePlayersPacket()
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(GetOnlinePlayersPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player == null) return;
            
            List<OnlinePlayersResponsePacket.PlayerInfo> players = new ArrayList<>();
            for (ServerPlayer onlinePlayer : player.server.getPlayerList().getPlayers()) {
                players.add(new OnlinePlayersResponsePacket.PlayerInfo(onlinePlayer.getUUID(), onlinePlayer.getName().getString()));
            }
            OnlinePlayersResponsePacket.sendToClient(player, players);
        });
    }

    public static void send() {
        net.minecraft.client.Minecraft.getInstance().getConnection().send(new GetOnlinePlayersPacket());
    }
}