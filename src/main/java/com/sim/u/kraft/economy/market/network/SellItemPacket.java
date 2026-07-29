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

public record SellItemPacket(String itemKey, int quantity, double pricePerUnit) implements CustomPacketPayload {
    public static final Type<SellItemPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "sell_item"));
    public static final StreamCodec<FriendlyByteBuf, SellItemPacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {
            buf.writeUtf(packet.itemKey);
            buf.writeInt(packet.quantity);
            buf.writeDouble(packet.pricePerUnit);
        },
        buf -> new SellItemPacket(buf.readUtf(), buf.readInt(), buf.readDouble())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SellItemPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player == null) return;

            try {
                String[] parts = packet.itemKey.split(":");
                ResourceLocation loc = ResourceLocation.fromNamespaceAndPath(parts[0], parts.length > 1 ? parts[1] : "");
                Item item = BuiltInRegistries.ITEM.get(loc);

                MarketService.SellResult result = MarketService.createListing(player, item, packet.quantity, packet.pricePerUnit);
                MarketResultPacket.sendToClient(player, MarketResultPacket.ResultType.SELL, result.success(), result.errorMessage(), result.listingId());
            } catch (Exception e) {
                MarketResultPacket.sendToClient(player, MarketResultPacket.ResultType.SELL, false, "物品不存在", null);
            }
        });
    }

    public static void send(String itemKey, int quantity, double pricePerUnit) {
        net.minecraft.client.Minecraft.getInstance().getConnection().send(new SellItemPacket(itemKey, quantity, pricePerUnit));
    }
}