package com.sim.u.kraft.economy.market.network;

import com.sim.u.kraft.economy.market.MarketItem;
import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public record MarketItemsResponsePacket(List<ListingInfo> listings) implements CustomPacketPayload {
    public static final Type<MarketItemsResponsePacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "market_items_response"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MarketItemsResponsePacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {
            buf.writeInt(packet.listings.size());
            for (ListingInfo info : packet.listings) {
                buf.writeUUID(info.listingId());
                buf.writeUUID(info.sellerCityId());
                buf.writeUtf(info.sellerCityName());
                buf.writeUtf(info.itemKey());
                ItemStack.STREAM_CODEC.encode(buf, info.itemStack());
                buf.writeInt(info.quantity());
                buf.writeInt(info.remainingQuantity());
                buf.writeDouble(info.pricePerUnit());
                buf.writeLong(info.createdAt());
                buf.writeBoolean(info.buyOrder());
                buf.writeBoolean(info.creatorPlayerId() != null);
                if (info.creatorPlayerId() != null) {
                    buf.writeUUID(info.creatorPlayerId());
                }
                buf.writeUtf(info.creatorPlayerName() != null ? info.creatorPlayerName() : "");
            }
        },
        buf -> {
            int count = buf.readInt();
            List<ListingInfo> listings = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                UUID listingId = buf.readUUID();
                UUID sellerCityId = buf.readUUID();
                String sellerCityName = buf.readUtf();
                String itemKey = buf.readUtf();
                ItemStack itemStack = ItemStack.STREAM_CODEC.decode(buf);
                int quantity = buf.readInt();
                int remainingQuantity = buf.readInt();
                double pricePerUnit = buf.readDouble();
                long createdAt = buf.readLong();
                boolean buyOrder = buf.readBoolean();
                boolean hasCreator = buf.readBoolean();
                UUID creatorPlayerId = hasCreator ? buf.readUUID() : null;
                String creatorPlayerName = buf.readUtf();
                listings.add(new ListingInfo(listingId, sellerCityId, sellerCityName, itemKey, itemStack, quantity, remainingQuantity, pricePerUnit, createdAt, buyOrder, creatorPlayerId, creatorPlayerName));
            }
            return new MarketItemsResponsePacket(listings);
        }
    );

    public record ListingInfo(
            UUID listingId,
            UUID sellerCityId,
            String sellerCityName,
            String itemKey,
            ItemStack itemStack,
            int quantity,
            int remainingQuantity,
            double pricePerUnit,
            long createdAt,
            boolean buyOrder,
            UUID creatorPlayerId,
            String creatorPlayerName
    ) {}

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void sendToClient(ServerPlayer player, List<MarketItem> marketItems) {
        List<ListingInfo> listings = new ArrayList<>();
        for (MarketItem item : marketItems) {
            String playerName = "";
            if (item.creatorPlayerId() != null) {
                ServerPlayer creator = player.server.getPlayerList().getPlayer(item.creatorPlayerId());
                if (creator != null) {
                    playerName = creator.getName().getString();
                }
            }
            listings.add(new ListingInfo(
                item.listingId(),
                item.sellerCityId(),
                item.sellerCityName(),
                item.getItemKey(),
                item.itemStack(),
                item.quantity(),
                item.remainingQuantity(),
                item.pricePerUnit(),
                item.createdAt(),
                item.isBuyOrder(),
                item.creatorPlayerId(),
                playerName
            ));
        }
        PacketDistributor.sendToPlayer(player, new MarketItemsResponsePacket(listings));
    }

    public static void handle(MarketItemsResponsePacket packet, net.neoforged.neoforge.network.handling.IPayloadContext context) {
        context.enqueueWork(() -> {
            var screen = net.minecraft.client.Minecraft.getInstance().screen;
            if (screen instanceof com.sim.u.kraft.economy.market.MarketScreen marketScreen) {
                marketScreen.updateListings(packet.listings());
            } else if (screen instanceof com.sim.u.kraft.economy.market.BuyItemScreen buyItemScreen) {
                buyItemScreen.updateListing(packet.listings());
            }
        });
    }
}
