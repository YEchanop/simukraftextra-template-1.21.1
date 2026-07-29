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

public record ShopBuyPacket(String itemKey, double buyPrice, double sellPrice, int maxBuyQuantity, int maxSellQuantity, int quantity) implements CustomPacketPayload {
    public static final Type<ShopBuyPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "shop_buy"));
    public static final StreamCodec<FriendlyByteBuf, ShopBuyPacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {
            buf.writeUtf(packet.itemKey);
            buf.writeDouble(packet.buyPrice);
            buf.writeDouble(packet.sellPrice);
            buf.writeInt(packet.maxBuyQuantity);
            buf.writeInt(packet.maxSellQuantity);
            buf.writeInt(packet.quantity);
        },
        buf -> new ShopBuyPacket(buf.readUtf(), buf.readDouble(), buf.readDouble(), buf.readInt(), buf.readInt(), buf.readInt())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ShopBuyPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player == null) return;

            try {
                ShopItem shopItem = new ShopItem(packet.itemKey(), packet.buyPrice(), packet.sellPrice(), packet.maxBuyQuantity(), packet.maxSellQuantity());
                ShopService.BuyResult result = ShopService.buyItem(player, shopItem, packet.quantity());
                ShopResultPacket.sendToClient(player, ShopResultPacket.ResultType.BUY, result.success(), result.errorMessage(), result.totalCost());
            } catch (Exception e) {
                SimUKraftExtra.LOGGER.error("商店购买失败", e);
                ShopResultPacket.sendToClient(player, ShopResultPacket.ResultType.BUY, false, "购买失败: " + e.getMessage(), 0);
            }
        });
    }

    public static void send(ShopItem item, int quantity) {
        net.minecraft.client.Minecraft.getInstance().getConnection().send(new ShopBuyPacket(item.itemKey(), item.buyPrice(), item.sellPrice(), item.maxBuyQuantity(), item.maxSellQuantity(), quantity));
    }
}