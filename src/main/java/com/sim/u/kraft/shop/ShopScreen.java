package com.sim.u.kraft.shop;

import com.sim.u.kraft.extra.Config;
import com.sim.u.kraft.feeding.EconomyScreen;
import com.sim.u.kraft.shop.network.ShopBuyPacket;
import com.sim.u.kraft.shop.network.ShopSellPacket;
import com.sim.u.kraft.shop.network.ShopResultPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;

public class ShopScreen extends Screen {
    private static final int TEXT_COLOR = 0xFFFFFFFF;
    private static final int TEXT_COLOR_DARK = 0xFFA0B0C0;
    private static final int BG_PRIMARY = 0xFF1A1A2E;
    private static final int BG_CARD = 0xFF1E293B;
    private static final int BG_CARD_HOVER = 0xFF2D3A4F;
    private static final int ACCENT_COLOR = 0xFF00D4FF;
    private static final int BORDER_COLOR = 0xFF2A4A6A;
    private static final int STATUS_SUCCESS = 0xFF4CAF50;
    private static final int STATUS_ERROR = 0xFFFF5252;

    private enum Mode {
        SHOP_LIST,
        SHOP_EDIT,
        CREATE_SHOP
    }

    private Mode currentMode = Mode.SHOP_LIST;
    private String currentShopName = "";
    private List<ShopItem> currentShopItems = new ArrayList<>();
    private List<String> shopNames = new ArrayList<>();

    private Button backButton;
    private Button createShopButton;
    private Button saveShopButton;
    private Button deleteShopButton;
    private Button removeItemButton;
    private Button shopBuyButton;
    private Button shopSellButton;

    private EditBox shopNameInput;
    private EditBox tradeQuantityInput;
    private EditBox searchInput;

    private String statusMessage = "";
    private int statusColor = TEXT_COLOR;

    private int scrollOffset = 0;
    private boolean isDraggingScrollbar = false;

    private int imageWidth = 800;
    private int imageHeight = 600;
    private int leftPos;
    private int topPos;
    private int gridTop;
    private int gridBottom;
    private int gridWidth;
    private int gridHeight;

    private ShopItem selectedItem = null;
    private int selectedItemIndex = -1;

    private ItemCategoryType selectedCategory = ItemCategoryType.ALL;
    private Set<String> favoriteItems = new HashSet<>();
    private Button favoriteButton;

    private double cityBalance = 0;

    // ======== FPS 优化：渲染缓存 ========
    private List<ShopItem> cachedFilteredItems = null;
    private String lastSearchText = null;
    private ItemCategoryType lastCategory = null;
    private final Map<String, ItemStack> itemStackCache = new HashMap<>();
    private final Map<ShopItem, String> displayNameCache = new HashMap<>();
    private final Map<ShopItem.BuyPermission, String> permissionCache = new HashMap<>();
    private String cachedGoldPerItem;
    private String cachedGoldPerStack;

    public ShopScreen() {
        super(Component.translatable("screen.simukraftextra.shop"));
        currentInstance = this;
    }

    @Override
    protected void init() {
        super.init();
        this.leftPos = (this.width - imageWidth) / 2;
        this.topPos = (this.height - imageHeight) / 2;

        backButton = Button.builder(Component.translatable("button.simukraftextra.back"), btn -> openEconomyScreen())
                .bounds(leftPos + 10, topPos + imageHeight - 85, 80, 24)
                .build();
        addRenderableWidget(backButton);

        loadShopNames();

        if (currentMode == Mode.SHOP_LIST) {
            initShopListMode(leftPos, topPos);
        } else if (currentMode == Mode.SHOP_EDIT) {
            initShopEditMode(leftPos, topPos);
        } else if (currentMode == Mode.CREATE_SHOP) {
            initCreateShopMode(leftPos, topPos);
        }

        com.sim.u.kraft.shop.network.GetCityBalancePacket.send();

        // FPS 优化：初始化翻译缓存
        cachedGoldPerItem = Component.translatable("screen.simukraftextra.gold_per_item").getString();
        cachedGoldPerStack = Component.translatable("screen.simukraftextra.gold_per_stack").getString();
        permissionCache.clear();
    }

    private void initShopListMode(int leftPos, int topPos) {
        if (Config.ENABLE_SHOP_EDIT.get()) {
            createShopButton = Button.builder(Component.translatable("button.simukraftextra.create_shop"), btn -> switchToCreateShop())
                    .bounds(leftPos + imageWidth - 100, topPos + 50, 90, 24)
                    .build();
            addRenderableWidget(createShopButton);
        }

        gridTop = topPos + 95;
        gridBottom = topPos + imageHeight - 50;
        gridWidth = imageWidth - 40;
        gridHeight = gridBottom - gridTop;
    }

    private void initShopEditMode(int leftPos, int topPos) {
        searchInput = new EditBox(font, leftPos + 10, topPos + 50, 250, 24, Component.translatable("screen.simukraftextra.search"));
        searchInput.setMaxLength(30);
        searchInput.setBordered(true);
        searchInput.setResponder(value -> {
            scrollOffset = 0;
            cachedFilteredItems = null;
        });
        addRenderableWidget(searchInput);

        int categoryY = topPos + 80;
        int categoryX = leftPos + 10;
        int categoryButtonWidth = 50;
        int categoryButtonHeight = 20;
        int categoryGap = 3;

        ItemCategoryType[] categories = Arrays.stream(ItemCategoryType.values())
                .filter(c -> c != ItemCategoryType.NATURAL && c != ItemCategoryType.FUNCTIONAL && c != ItemCategoryType.SPAWN_EGGS)
                .toArray(ItemCategoryType[]::new);
        int currentX = categoryX;
        for (ItemCategoryType category : categories) {
            Button categoryButton = Button.builder(Component.translatable(category.translationKey()), btn -> {
                selectedCategory = category;
                scrollOffset = 0;
                cachedFilteredItems = null;
            })
                    .bounds(currentX, categoryY, categoryButtonWidth, categoryButtonHeight)
                    .build();
            addRenderableWidget(categoryButton);
            currentX += categoryButtonWidth + categoryGap;
        }

        if (Config.ENABLE_SHOP_EDIT.get()) {
            saveShopButton = Button.builder(Component.translatable("button.simukraftextra.save"), btn -> saveCurrentShop())
                    .bounds(leftPos + imageWidth - 100, topPos + 50, 70, 24)
                    .build();
            addRenderableWidget(saveShopButton);

            deleteShopButton = Button.builder(Component.translatable("button.simukraftextra.delete"), btn -> deleteCurrentShop())
                    .bounds(leftPos + imageWidth - 180, topPos + 50, 70, 24)
                    .build();
            addRenderableWidget(deleteShopButton);

            int rightPanelX = leftPos + imageWidth - 180;

            Button selectItemButton = Button.builder(Component.translatable("button.simukraftextra.add_item"), btn -> openItemSelectScreen())
                    .bounds(rightPanelX, topPos + 95, 130, 24)
                    .build();
            addRenderableWidget(selectItemButton);

            removeItemButton = Button.builder(Component.translatable("button.simukraftextra.remove"), btn -> removeSelectedItem())
                    .bounds(rightPanelX, topPos + 130, 130, 24)
                    .build();
            removeItemButton.active = false;
            addRenderableWidget(removeItemButton);

            gridTop = topPos + 105;
            gridBottom = topPos + imageHeight - 50;
            gridWidth = imageWidth - 180;
        } else {
            gridTop = topPos + 105;
            gridBottom = topPos + imageHeight - 135;
            gridWidth = imageWidth - 40;
        }
        gridBottom = topPos + imageHeight - 135;
        gridHeight = gridBottom - gridTop;

        favoriteButton = Button.builder(Component.translatable("button.simukraftextra.favorite"), btn -> toggleFavorite())
                .bounds(leftPos + imageWidth - 85, topPos + imageHeight - 155, 75, 24)
                .build();
        favoriteButton.active = false;
        addRenderableWidget(favoriteButton);

        shopBuyButton = Button.builder(Component.translatable("button.simukraftextra.shop_buy"), btn -> handleBuy())
                .bounds(leftPos + imageWidth - 85, topPos + imageHeight - 125, 75, 24)
                .build();
        shopBuyButton.active = false;
        addRenderableWidget(shopBuyButton);

        shopSellButton = Button.builder(Component.translatable("button.simukraftextra.shop_sell"), btn -> handleSell())
                .bounds(leftPos + imageWidth - 85, topPos + imageHeight - 95, 75, 24)
                .build();
        shopSellButton.active = false;
        addRenderableWidget(shopSellButton);

        tradeQuantityInput = new EditBox(font, leftPos + imageWidth - 85, topPos + imageHeight - 75, 75, 24, Component.translatable("screen.simukraftextra.quantity"));
        tradeQuantityInput.setMaxLength(5);
        tradeQuantityInput.setValue("1");
        tradeQuantityInput.setBordered(true);
        addRenderableWidget(tradeQuantityInput);

        loadCurrentShop();
    }

    private void initCreateShopMode(int leftPos, int topPos) {
        shopNameInput = new EditBox(font, leftPos + 10, topPos + 50, 200, 24, Component.translatable("screen.simukraftextra.shop_name"));
        shopNameInput.setMaxLength(32);
        shopNameInput.setBordered(true);
        addRenderableWidget(shopNameInput);

        Button confirmCreateButton = Button.builder(Component.translatable("button.simukraftextra.confirm"), btn -> confirmCreateShop())
                .bounds(leftPos + 220, topPos + 50, 80, 24)
                .build();
        addRenderableWidget(confirmCreateButton);

        Button cancelCreateButton = Button.builder(Component.translatable("button.simukraftextra.cancel"), btn -> switchToShopList())
                .bounds(leftPos + 310, topPos + 50, 70, 24)
                .build();
        addRenderableWidget(cancelCreateButton);
    }

    private void switchToCreateShop() {
        currentMode = Mode.CREATE_SHOP;
        clearWidgets();
        init();
    }

    private void switchToShopList() {
        currentMode = Mode.SHOP_LIST;
        currentShopName = "";
        currentShopItems.clear();
        selectedItem = null;
        selectedItemIndex = -1;
        clearWidgets();
        init();
    }

    private void editShop(String shopName) {
        currentMode = Mode.SHOP_EDIT;
        currentShopName = shopName;
        selectedItem = null;
        selectedItemIndex = -1;
        clearWidgets();
        init();
    }

    private void loadShopNames() {
        shopNames = ShopConfig.getShopNames();
    }

    private void loadCurrentShop() {
        currentShopItems = ShopConfig.loadShop(currentShopName);
    }

    private void confirmCreateShop() {
        String name = shopNameInput.getValue().trim();
        if (name.isEmpty()) {
            setStatus("商店名称不能为空", STATUS_ERROR);
            return;
        }

        if (ShopConfig.shopExists(name)) {
            setStatus("商店名称已存在", STATUS_ERROR);
            return;
        }

        ShopConfig.saveShop(name, new ArrayList<>());
        setStatus("商店创建成功", STATUS_SUCCESS);
        editShop(name);
    }

    private void saveCurrentShop() {
        if (ShopConfig.saveShop(currentShopName, currentShopItems)) {
            setStatus("商店保存成功", STATUS_SUCCESS);
        } else {
            setStatus("保存失败", STATUS_ERROR);
        }
    }

    private void deleteCurrentShop() {
        if (ShopConfig.deleteShop(currentShopName)) {
            setStatus("商店删除成功", STATUS_SUCCESS);
            switchToShopList();
        } else {
            setStatus("删除失败", STATUS_ERROR);
        }
    }

    private void removeSelectedItem() {
        if (selectedItemIndex >= 0 && selectedItemIndex < currentShopItems.size()) {
            currentShopItems.remove(selectedItemIndex);
            selectedItem = null;
            selectedItemIndex = -1;
            if (removeItemButton != null) {
                removeItemButton.active = false;
            }
            if (shopBuyButton != null) {
                shopBuyButton.active = false;
            }
            if (shopSellButton != null) {
                shopSellButton.active = false;
            }
            if (favoriteButton != null) {
                favoriteButton.active = false;
            }
            setStatus("物品已删除", STATUS_SUCCESS);
        }
    }

    private void toggleFavorite() {
        if (selectedItem == null) return;
        
        String itemKey = selectedItem.itemKey();
        if (favoriteItems.contains(itemKey)) {
            favoriteItems.remove(itemKey);
            setStatus(Component.translatable("screen.simukraftextra.removed_favorite").getString(), STATUS_SUCCESS);
        } else {
            favoriteItems.add(itemKey);
            setStatus(Component.translatable("screen.simukraftextra.added_favorite").getString(), STATUS_SUCCESS);
        }
        updateFavoriteButton();
    }

    private void updateFavoriteButton() {
        if (favoriteButton == null || selectedItem == null) return;
        
        boolean isFavorite = favoriteItems.contains(selectedItem.itemKey());
        favoriteButton.setMessage(Component.translatable(isFavorite ? "button.simukraftextra.unfavorite" : "button.simukraftextra.favorite"));
    }

    private List<ShopItem> getFilteredItems() {
        String searchText = searchInput != null ? searchInput.getValue().trim().toLowerCase() : "";
        if (cachedFilteredItems != null && searchText.equals(lastSearchText) && selectedCategory == lastCategory) {
            return cachedFilteredItems;
        }
        lastSearchText = searchText;
        lastCategory = selectedCategory;

        List<ShopItem> filtered = new ArrayList<>();
        for (ShopItem item : currentShopItems) {
            boolean matchSearch = searchText.isEmpty();
            if (!searchText.isEmpty()) {
                Item mcItem = ShopConfig.getItemFromKey(item.itemKey());
                if (mcItem != null) {
                    String itemDescId = mcItem.getDescriptionId().toLowerCase();
                    String itemLocalName = mcItem.getName(new net.minecraft.world.item.ItemStack(mcItem)).getString().toLowerCase();
                    String itemKeyLower = item.itemKey().toLowerCase();
                    if (itemDescId.contains(searchText) || itemLocalName.contains(searchText) || itemKeyLower.contains(searchText)) {
                        matchSearch = true;
                    }
                }
            }
            
            boolean matchCategory = selectedCategory == ItemCategoryType.ALL;
            if (selectedCategory == ItemCategoryType.FAVORITE) {
                matchCategory = favoriteItems.contains(item.itemKey());
            } else if (selectedCategory != ItemCategoryType.ALL) {
                Item mcItem = ShopConfig.getItemFromKey(item.itemKey());
                if (mcItem != null && ItemCategoryType.fromItem(mcItem) == selectedCategory) {
                    matchCategory = true;
                }
            }
            
            if (matchSearch && matchCategory) {
                filtered.add(item);
            }
        }
        cachedFilteredItems = filtered;
        return filtered;
    }

    private void handleBuy() {
        if (selectedItem == null) {
            setStatus(Component.translatable("screen.simukraftextra.no_item_selected").getString(), STATUS_ERROR);
            return;
        }
        
        int quantity;
        try {
            quantity = Integer.parseInt(tradeQuantityInput.getValue().trim());
        } catch (NumberFormatException e) {
            setStatus(Component.translatable("screen.simukraftextra.invalid_quantity").getString(), STATUS_ERROR);
            return;
        }
        
        if (quantity <= 0) {
            setStatus(Component.translatable("screen.simukraftextra.quantity_must_positive").getString(), STATUS_ERROR);
            return;
        }
        
        if (!selectedItem.unlimitedBuy() && quantity > selectedItem.maxBuyQuantity()) {
            setStatus(String.format(Component.translatable("screen.simukraftextra.exceed_max_buy").getString(), selectedItem.maxBuyQuantity()), STATUS_ERROR);
            return;
        }
        
        setStatus(Component.translatable("screen.simukraftextra.processing").getString(), TEXT_COLOR);
        ShopBuyPacket.send(selectedItem, quantity);
    }

    private void handleSell() {
        if (selectedItem == null) {
            setStatus(Component.translatable("screen.simukraftextra.no_item_selected").getString(), STATUS_ERROR);
            return;
        }
        
        int quantity;
        try {
            quantity = Integer.parseInt(tradeQuantityInput.getValue().trim());
        } catch (NumberFormatException e) {
            setStatus(Component.translatable("screen.simukraftextra.invalid_quantity").getString(), STATUS_ERROR);
            return;
        }
        
        if (quantity <= 0) {
            setStatus(Component.translatable("screen.simukraftextra.quantity_must_positive").getString(), STATUS_ERROR);
            return;
        }
        
        if (!selectedItem.unlimitedSell() && quantity > selectedItem.maxSellQuantity()) {
            setStatus(String.format(Component.translatable("screen.simukraftextra.exceed_max_sell").getString(), selectedItem.maxSellQuantity()), STATUS_ERROR);
            return;
        }
        
        setStatus(Component.translatable("screen.simukraftextra.processing").getString(), TEXT_COLOR);
        ShopSellPacket.send(selectedItem, quantity);
    }

    private static ShopScreen currentInstance;

    public ShopScreen(Component title) {
        super(title);
        currentInstance = this;
    }

    public static void setResult(ShopResultPacket.ResultType resultType, boolean success, String message, double amount) {
        if (currentInstance != null) {
            if (success) {
                if (resultType == ShopResultPacket.ResultType.BUY) {
                    currentInstance.setStatus(String.format(Component.translatable("screen.simukraftextra.shop_buy_success").getString(), amount), STATUS_SUCCESS);
                } else {
                    currentInstance.setStatus(String.format(Component.translatable("screen.simukraftextra.shop_sell_success").getString(), amount), STATUS_SUCCESS);
                }
                com.sim.u.kraft.shop.network.GetCityBalancePacket.send();
            } else {
                currentInstance.setStatus(message, STATUS_ERROR);
            }
        }
    }

    public static void setCityBalance(double balance) {
        if (currentInstance != null) {
            currentInstance.cityBalance = balance;
        }
    }

    private void openItemSelectScreen() {
        final Screen currentScreen = this;
        ShopItemSelectScreen screen = new ShopItemSelectScreen(new ShopItemSelectScreen.ItemSelectCallback() {
            @Override
            public void onItemSelected(Item item, double buyPrice, double sellPrice, double buyPricePerStack, double sellPricePerStack, int maxBuyQuantity, int maxSellQuantity, boolean unlimitedBuy, boolean unlimitedSell, ShopItem.BuyPermission buyPermission) {
                String itemKey = ShopConfig.getItemKey(item);
                
                if (buyPrice < 0 || sellPrice < 0 || buyPricePerStack < 0 || sellPricePerStack < 0) {
                    setStatus("价格不能为负数", STATUS_ERROR);
                    Minecraft.getInstance().setScreen(currentScreen);
                    return;
                }

                if (buyPrice == 0 && sellPrice == 0) {
                    setStatus("购买价和出售价不能同时为0", STATUS_ERROR);
                    Minecraft.getInstance().setScreen(currentScreen);
                    return;
                }

                if (!unlimitedBuy && maxBuyQuantity <= 0) {
                    setStatus("购买数量必须大于0", STATUS_ERROR);
                    Minecraft.getInstance().setScreen(currentScreen);
                    return;
                }

                if (!unlimitedSell && maxSellQuantity <= 0) {
                    setStatus("出售数量必须大于0", STATUS_ERROR);
                    Minecraft.getInstance().setScreen(currentScreen);
                    return;
                }

                currentShopItems.removeIf(si -> si.itemKey().equals(itemKey));
                currentShopItems.add(new ShopItem(itemKey, buyPrice, sellPrice, buyPricePerStack, sellPricePerStack, maxBuyQuantity, maxSellQuantity, unlimitedBuy, unlimitedSell, buyPermission));
                
                ShopConfig.saveShop(currentShopName, currentShopItems);
                
                setStatus("物品添加成功", STATUS_SUCCESS);
                Minecraft.getInstance().setScreen(currentScreen);
            }

            @Override
            public void onCancel() {
                Minecraft.getInstance().setScreen(currentScreen);
            }
        });
        Minecraft.getInstance().setScreen(screen);
    }

    private long statusMessageTime = 0;
    private static final long STATUS_MESSAGE_DURATION = 30000L;

    private void setStatus(String message, int color) {
        statusMessage = message;
        statusColor = color;
        statusMessageTime = System.currentTimeMillis();
    }

    @Override
    public void tick() {
        super.tick();
        if (!statusMessage.isEmpty() && System.currentTimeMillis() - statusMessageTime > STATUS_MESSAGE_DURATION) {
            statusMessage = "";
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);

        int leftPos = (this.width - imageWidth) / 2;
        int topPos = (this.height - imageHeight) / 2;

        drawBorderedBox(guiGraphics, leftPos, topPos, imageWidth, imageHeight, BG_PRIMARY, BORDER_COLOR);

        guiGraphics.drawString(font, title, leftPos + 15, topPos + 20, TEXT_COLOR, false);

        if (!statusMessage.isEmpty()) {
            guiGraphics.drawString(font, statusMessage, leftPos + 15, topPos + 70, statusColor, false);
        }

        if (currentMode == Mode.SHOP_LIST) {
            renderShopList(guiGraphics, leftPos, topPos, mouseX, mouseY);
        } else if (currentMode == Mode.SHOP_EDIT) {
            renderShopEdit(guiGraphics, mouseX, mouseY);
        } else if (currentMode == Mode.CREATE_SHOP) {
            guiGraphics.drawString(font, Component.translatable("screen.simukraftextra.enter_shop_name"), leftPos + 15, topPos + 90, TEXT_COLOR_DARK, false);
        }
    }

    private void renderShopList(GuiGraphics guiGraphics, int leftPos, int topPos, int mouseX, int mouseY) {
        guiGraphics.drawString(font, Component.translatable("screen.simukraftextra.shops"), leftPos + 15, topPos + 55, TEXT_COLOR_DARK, false);

        int itemHeight = 40;
        int totalHeight = shopNames.size() * itemHeight;
        int maxScroll = Math.max(0, totalHeight - gridHeight);

        int startIndex = scrollOffset / itemHeight;
        int visibleCount = gridHeight / itemHeight;

        for (int i = startIndex; i < Math.min(startIndex + visibleCount + 1, shopNames.size()); i++) {
            int y = gridTop + (i - startIndex) * itemHeight - scrollOffset % itemHeight;
            if (y < gridTop - itemHeight || y > gridBottom) continue;

            String shopName = shopNames.get(i);
            boolean isHovered = mouseX >= leftPos + 15 && mouseX <= leftPos + gridWidth - 15 &&
                    mouseY >= y && mouseY <= y + itemHeight;

            int bgColor = isHovered ? BG_CARD_HOVER : BG_CARD;
            drawBorderedBox(guiGraphics, leftPos + 15, y, gridWidth - 30, itemHeight, bgColor, BORDER_COLOR);

            guiGraphics.drawString(font, shopName, leftPos + 30, y + 15, TEXT_COLOR, false);
        }

        drawScrollbar(guiGraphics, leftPos + imageWidth - 12, topPos, maxScroll, totalHeight);
    }

    private void renderShopEdit(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(font, Component.translatable("screen.simukraftextra.shop").getString() + ": " + currentShopName, this.leftPos + 15, this.topPos + 55, TEXT_COLOR_DARK, false);

        String balanceStr = String.format("%.2f %s", cityBalance,
                Component.translatable("screen.simukraftextra.gold_coin").getString());
        int balanceWidth = font.width(balanceStr);
        guiGraphics.drawString(font, balanceStr, this.leftPos + imageWidth - balanceWidth - 15, this.topPos + 55, STATUS_SUCCESS, false);

        int textX = this.leftPos + 55;
        guiGraphics.drawString(font, Component.translatable("screen.simukraftextra.item_name"), textX, this.topPos + 75, TEXT_COLOR_DARK, false);
        guiGraphics.drawString(font, Component.translatable("screen.simukraftextra.unit_price").getString(), textX + 120, this.topPos + 75, STATUS_SUCCESS, false);
        guiGraphics.drawString(font, Component.translatable("screen.simukraftextra.stack_price").getString(), textX + 200, this.topPos + 75, STATUS_SUCCESS, false);
        guiGraphics.drawString(font, Component.translatable("screen.simukraftextra.sell_price_header").getString(), textX + 310, this.topPos + 75, STATUS_ERROR, false);

        List<ShopItem> filteredItems = getFilteredItems();
        int itemHeight = 60;
        int totalHeight = filteredItems.size() * itemHeight;
        int maxScroll = Math.max(0, totalHeight - gridHeight);

        int startIndex = scrollOffset / itemHeight;
        int visibleCount = gridHeight / itemHeight;

        for (int i = startIndex; i < Math.min(startIndex + visibleCount + 1, filteredItems.size()); i++) {
            int y = gridTop + (i - startIndex) * itemHeight - scrollOffset % itemHeight;
            if (y < gridTop - itemHeight || y > gridBottom) continue;

            ShopItem item = filteredItems.get(i);
            int originalIndex = currentShopItems.indexOf(item);
            boolean isSelected = originalIndex == selectedItemIndex;
            boolean isHovered = mouseX >= this.leftPos + 15 && mouseX <= this.leftPos + gridWidth - 15 &&
                    mouseY >= y && mouseY <= y + itemHeight;

            int bgColor = isSelected ? 0xFF1A4A7A : (isHovered ? BG_CARD_HOVER : BG_CARD);
            drawBorderedBox(guiGraphics, this.leftPos + 15, y, gridWidth - 30, itemHeight, bgColor, BORDER_COLOR);

            ItemStack stack = itemStackCache.computeIfAbsent(item.itemKey(), k -> item.createStack(1));
            guiGraphics.renderItem(stack, this.leftPos + 25, y + 8);

            guiGraphics.drawString(font, getItemDisplayName(item), textX, y + 10, TEXT_COLOR, false);
            if (item.buyPrice() > 0) {
                guiGraphics.drawString(font, item.buyPrice() + cachedGoldPerItem, textX + 120, y + 10, STATUS_SUCCESS, false);
            }
            if (item.buyPricePerStack() > 0) {
                guiGraphics.drawString(font, item.buyPricePerStack() + cachedGoldPerStack, textX + 200, y + 10, 0xFF98FB98, false);
            }
            if (item.sellPrice() > 0) {
                guiGraphics.drawString(font, item.sellPrice() + cachedGoldPerItem, textX + 310, y + 10, STATUS_ERROR, false);
            }
            if (item.sellPricePerStack() > 0) {
                guiGraphics.drawString(font, item.sellPricePerStack() + cachedGoldPerStack, textX + 310, y + 28, 0xFFFFA07A, false);
            }

            if (favoriteItems.contains(item.itemKey())) {
                guiGraphics.drawString(font, Component.translatable("screen.simukraftextra.favorite_tag").getString(), textX + 240, y + 10, 0xFFFFD700, false);
            }
            
            if (item.unlimitedBuy()) {
                guiGraphics.drawString(font, "∞", textX + 240, y + 25, STATUS_SUCCESS, false);
            }
            
            if (item.unlimitedSell()) {
                guiGraphics.drawString(font, "∞", textX + 360, y + 25, STATUS_ERROR, false);
            }

            String permissionStr = getPermissionDisplayString(item.buyPermission());
            guiGraphics.drawString(font, permissionStr, textX + 480, y + 25, ACCENT_COLOR, false);
        }

        if (filteredItems.isEmpty()) {
            guiGraphics.drawString(font, Component.translatable("screen.simukraftextra.no_items"), this.leftPos + 15, gridTop + 20, TEXT_COLOR_DARK, false);
        }

        drawScrollbar(guiGraphics, this.leftPos + gridWidth + 5, this.topPos, maxScroll, totalHeight);

        int rightPanelX = this.leftPos + imageWidth - 160;
        guiGraphics.drawString(font, Component.translatable("screen.simukraftextra.add_item"), rightPanelX, this.topPos + 75, TEXT_COLOR_DARK, false);

        if (selectedItem != null) {
            guiGraphics.drawString(font, Component.translatable("screen.simukraftextra.selected"), rightPanelX, this.topPos + 280, TEXT_COLOR_DARK, false);
            guiGraphics.renderItem(selectedItem.createStack(1), rightPanelX, this.topPos + 295);
            guiGraphics.drawString(font, getItemDisplayName(selectedItem), rightPanelX + 25, this.topPos + 300, TEXT_COLOR, false);
        }
    }

    private String getItemDisplayName(ShopItem item) {
        String cached = displayNameCache.get(item);
        if (cached != null) return cached;
        String name = item.getItemName();
        if (name.startsWith("item.") || name.startsWith("block.")) {
            name = Component.translatable(name).getString();
        }
        displayNameCache.put(item, name);
        return name;
    }

    private String getPermissionDisplayString(ShopItem.BuyPermission permission) {
        String cached = permissionCache.get(permission);
        if (cached != null) return cached;
        String result = switch (permission) {
            case BOTH -> Component.translatable("screen.simukraftextra.permission_both").getString();
            case CITIZEN_ONLY -> Component.translatable("screen.simukraftextra.permission_citizen").getString();
            case PLAYER_ONLY -> Component.translatable("screen.simukraftextra.permission_player").getString();
        };
        permissionCache.put(permission, result);
        return result;
    }

    private void drawBorderedBox(GuiGraphics guiGraphics, int x, int y, int width, int height, int bgColor, int borderColor) {
        guiGraphics.fill(x, y, x + width, y + height, bgColor);
        guiGraphics.fill(x, y, x + width, y + 1, borderColor);
        guiGraphics.fill(x, y + height - 1, x + width, y + height, borderColor);
        guiGraphics.fill(x, y, x + 1, y + height, borderColor);
        guiGraphics.fill(x + width - 1, y, x + width, y + height, borderColor);
    }

    private void drawScrollbar(GuiGraphics guiGraphics, int x, int topPos, int maxScroll, int totalHeight) {
        if (maxScroll <= 0) return;

        int scrollbarHeight = (int) ((float) gridHeight / totalHeight * gridHeight);
        scrollbarHeight = Math.max(20, scrollbarHeight);

        float scrollPercent = (float) scrollOffset / maxScroll;
        int scrollbarY = gridTop + (int) (scrollPercent * (gridHeight - scrollbarHeight));

        guiGraphics.fill(x, scrollbarY, x + 6, scrollbarY + scrollbarHeight, ACCENT_COLOR);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }

        int leftPos = (this.width - imageWidth) / 2;

        if (currentMode == Mode.SHOP_LIST) {
            int scrollbarX = leftPos + imageWidth - 12;
            if (mouseX >= scrollbarX && mouseX <= scrollbarX + 6 && mouseY >= gridTop && mouseY <= gridBottom) {
                isDraggingScrollbar = true;
                return true;
            }

            int itemHeight = 40;
            int startIndex = scrollOffset / itemHeight;
            for (int i = startIndex; i < Math.min(startIndex + gridHeight / itemHeight + 1, shopNames.size()); i++) {
                int y = gridTop + (i - startIndex) * itemHeight - scrollOffset % itemHeight;
                if (mouseX >= leftPos + 15 && mouseX <= leftPos + gridWidth - 15 &&
                        mouseY >= y && mouseY <= y + itemHeight) {
                    editShop(shopNames.get(i));
                    return true;
                }
            }
        } else if (currentMode == Mode.SHOP_EDIT) {
            int scrollbarX = leftPos + gridWidth + 5;
            if (mouseX >= scrollbarX && mouseX <= scrollbarX + 6 && mouseY >= gridTop && mouseY <= gridBottom) {
                isDraggingScrollbar = true;
                return true;
            }

            if (mouseY >= gridBottom) {
                return false;
            }

            List<ShopItem> filteredItems = getFilteredItems();
            int itemHeight = 60;
            int startIndex = scrollOffset / itemHeight;
            for (int i = startIndex; i < Math.min(startIndex + gridHeight / itemHeight + 1, filteredItems.size()); i++) {
                int y = gridTop + (i - startIndex) * itemHeight - scrollOffset % itemHeight;
                if (mouseX >= this.leftPos + 15 && mouseX <= this.leftPos + gridWidth - 15 &&
                        mouseY >= y && mouseY <= y + itemHeight) {
                    ShopItem item = filteredItems.get(i);
                    selectedItem = item;
                    selectedItemIndex = currentShopItems.indexOf(item);
                    if (removeItemButton != null) {
                        removeItemButton.active = true;
                    }
                    if (shopBuyButton != null) {
                        shopBuyButton.active = selectedItem.buyPrice() > 0;
                    }
                    if (shopSellButton != null) {
                        shopSellButton.active = selectedItem.sellPrice() > 0;
                    }
                    if (favoriteButton != null) {
                        favoriteButton.active = true;
                    }
                    updateFavoriteButton();
                    return true;
                }
            }
        }

        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (isDraggingScrollbar) {
            int itemHeight = currentMode == Mode.SHOP_LIST ? 40 : 60;
            int totalHeight = (currentMode == Mode.SHOP_LIST ? shopNames.size() : currentShopItems.size()) * itemHeight;
            int maxScroll = Math.max(0, totalHeight - gridHeight);

            if (maxScroll > 0) {
                float scrollPercent = (float) (mouseY - gridTop) / gridHeight;
                scrollPercent = Math.max(0, Math.min(1, scrollPercent));
                scrollOffset = (int) (scrollPercent * maxScroll);
            }
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        isDraggingScrollbar = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double deltaX, double deltaY) {
        int scrollbarX = currentMode == Mode.SHOP_LIST ? leftPos + imageWidth - 12 : leftPos + gridWidth + 5;

        if (mouseX >= leftPos + 15 && mouseX <= scrollbarX && mouseY >= gridTop && mouseY <= gridBottom) {
            int itemHeight = currentMode == Mode.SHOP_LIST ? 40 : 60;
            int totalHeight = (currentMode == Mode.SHOP_LIST ? shopNames.size() : currentShopItems.size()) * itemHeight;
            int maxScroll = Math.max(0, totalHeight - gridHeight);

            scrollOffset = (int) Math.max(0, Math.min(maxScroll, scrollOffset - deltaY * itemHeight));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, deltaX, deltaY);
    }

    private void openEconomyScreen() {
        Minecraft.getInstance().setScreen(new EconomyScreen());
    }

    protected void clearWidgets() {
        this.children().clear();
        this.renderables.clear();
    }

    @Override
    public void removed() {
        super.removed();
        currentInstance = null;
    }
}