package com.sim.u.kraft.shop.network;

import com.sim.u.kraft.shop.ShopItem;
import com.sim.u.kraft.shop.ShopService;
import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ShopSellPacket(String itemKey, double buyPrice, double sellPrice, int maxBuyQuantity, int maxSellQuantity, int quantity) implements CustomPacketPayload {
    public static final Type<ShopSellPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "shop_sell"));
    public static final StreamCodec<FriendlyByteBuf, ShopSellPacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {
            buf.writeUtf(packet.itemKey);
            buf.writeDouble(packet.buyPrice);
            buf.writeDouble(packet.sellPrice);
            buf.writeInt(packet.maxBuyQuantity);
            buf.writeInt(packet.maxSellQuantity);
            buf.writeInt(packet.quantity);
        },
        buf -> new ShopSellPacket(buf.readUtf(), buf.readDouble(), buf.readDouble(), buf.readInt(), buf.readInt(), buf.readInt())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ShopSellPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player == null) return;

            try {
                ShopItem shopItem = new ShopItem(packet.itemKey(), packet.buyPrice(), packet.sellPrice(), packet.maxBuyQuantity(), packet.maxSellQuantity());
                ShopService.SellResult result = ShopService.sellItem(player, shopItem, packet.quantity());
                ShopResultPacket.sendToClient(player, ShopResultPacket.ResultType.SELL, result.success(), result.errorMessage(), result.totalEarned());
            } catch (Exception e) {
                SimUKraftExtra.LOGGER.error("商店出售失败", e);
                ShopResultPacket.sendToClient(player, ShopResultPacket.ResultType.SELL, false, "出售失败: " + e.getMessage(), 0);
            }
        });
    }

    public static void send(ShopItem item, int quantity) {
        net.minecraft.client.Minecraft.getInstance().getConnection().send(new ShopSellPacket(item.itemKey(), item.buyPrice(), item.sellPrice(), item.maxBuyQuantity(), item.maxSellQuantity(), quantity));
    }
}