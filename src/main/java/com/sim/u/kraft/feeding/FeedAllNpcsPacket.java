package com.sim.u.kraft.feeding;

import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.Optional;

public record FeedAllNpcsPacket() implements CustomPacketPayload {
    public static final Type<FeedAllNpcsPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "feed_all_npcs"));
    public static final StreamCodec<FriendlyByteBuf, FeedAllNpcsPacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {},
        buf -> new FeedAllNpcsPacket()
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(FeedAllNpcsPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player == null) return;
            
            Optional<SimuKraftCompat.CityInfo> cityOpt = SimuKraftCompat.findPlayerCity(player.serverLevel(), player.getUUID());
            if (cityOpt.isEmpty()) {
                player.sendSystemMessage(Component.literal("你没有所属城市"));
                return;
            }
            
            if (!SimuKraftCompat.hasMemberPermission(player.serverLevel(), cityOpt.get().cityId(), player.getUUID())) {
                player.sendSystemMessage(Component.literal("你没有足够的权限执行此操作"));
                return;
            }
            
            FeedingService.FeedResult result = FeedingService.feedAllNearbyNpcs(player);
            
            FeedingService.NpcListResult listResult = FeedingService.getNpcListInCity(player);
            NpcListPacket.sendToClient(player, listResult.npcs(), listResult.cityName(), listResult.totalCitizens(), listResult.hasPermission());
            
            if (result.allAlreadyFull()) {
                player.sendSystemMessage(Component.literal("所有 NPC 已经吃饱了"));
            } else if (result.getNpcCount() > 0) {
                player.sendSystemMessage(Component.literal("消耗 " + result.getFoodCount() + " 食物，喂食 " + result.getNpcCount() + " NPC"));
            } else {
                player.sendSystemMessage(Component.literal("没有需要喂食的 NPC 或背包中没有食物"));
            }
        });
    }

    public static void send() {
        net.minecraft.client.Minecraft.getInstance().getConnection().send(new FeedAllNpcsPacket());
    }
}
