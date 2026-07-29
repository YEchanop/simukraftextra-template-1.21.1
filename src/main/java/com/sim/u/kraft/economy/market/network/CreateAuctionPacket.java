package com.sim.u.kraft.economy.market.network;

import com.sim.u.kraft.economy.market.MarketService;
import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record CreateAuctionPacket(String itemKey, int quantity, double startPrice, double minBidIncrement, long endTime) implements CustomPacketPayload {
    public static final Type<CreateAuctionPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "create_auction"));
    public static final StreamCodec<FriendlyByteBuf, CreateAuctionPacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {
            buf.writeUtf(packet.itemKey);
            buf.writeInt(packet.quantity);
            buf.writeDouble(packet.startPrice);
            buf.writeDouble(packet.minBidIncrement);
            buf.writeLong(packet.endTime);
        },
        buf -> new CreateAuctionPacket(buf.readUtf(), buf.readInt(), buf.readDouble(), buf.readDouble(), buf.readLong())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CreateAuctionPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player == null) return;

            try {
                String[] parts = packet.itemKey.split(":");
                ResourceLocation loc = ResourceLocation.fromNamespaceAndPath(parts[0], parts.length > 1 ? parts[1] : "");
                Item item = BuiltInRegistries.ITEM.get(loc);

                MarketService.createAuction(player, item, packet.quantity, packet.startPrice, packet.minBidIncrement, packet.endTime);
            } catch (Exception e) {
                SimUKraftExtra.LOGGER.warn("Failed to create auction: {}", e.getMessage());
            }
        });
    }

    public static void send(String itemKey, int quantity, double startPrice, double minBidIncrement, long endTime) {
        net.minecraft.client.Minecraft.getInstance().getConnection().send(new CreateAuctionPacket(itemKey, quantity, startPrice, minBidIncrement, endTime));
    }
}
