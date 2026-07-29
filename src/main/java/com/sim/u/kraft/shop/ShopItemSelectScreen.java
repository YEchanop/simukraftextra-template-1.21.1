package com.sim.u.kraft.shop;


import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ShopItemSelectScreen extends Screen {
    private static final int TEXT_COLOR = 0xFFFFFFFF;
    private static final int TEXT_COLOR_DARK = 0xFFA0B0C0;
    
    private static final int BG_PRIMARY = 0xFF1A1A2E;
    private static final int BG_CARD = 0xFF1E293B;
    private static final int BG_CARD_HOVER = 0xFF2D3A4F;
    private static final int BG_CARD_SELECTED = 0xFF1A4A7A;
    
    private static final int ACCENT_COLOR = 0xFF00D4FF;
    private static final int ACCENT_COLOR_DIM = 0xFF0099CC;
    private static final int BORDER_COLOR = 0xFF2A4A6A;
    
    private static final int INVENTORY_SLOT_SIZE = 22;
    private static final int ROUND_RADIUS = 8;

    private final ItemSelectCallback callback;

    private Button confirmButton;
    private Button cancelButton;
    private EditBox searchInput;
    private EditBox buyPriceInput;
    private EditBox sellPriceInput;
    private EditBox buyStackPriceInput;
    private EditBox sellStackPriceInput;
    private EditBox buyQuantityInput;
    private EditBox sellQuantityInput;

    private Button unlimitedBuyButton;
    private Button unlimitedSellButton;
    private Button buyPermissionButton;
    private boolean unlimitedBuy = false;
    private boolean unlimitedSell = false;
    private ShopItem.BuyPermission buyPermission = ShopItem.BuyPermission.BOTH;

    private List<Item> allItems = new ArrayList<>();
    private List<Item> filteredItems = new ArrayList<>();
    private Item selectedItem = null;
    private ItemCategoryType selectedCategory = ItemCategoryType.ALL;
    private final List<Button> categoryButtons = new ArrayList<>();

    private int scrollOffset = 0;
    private boolean isDraggingScrollbar = false;

    private int imageWidth = 560;
    private int imageHeight = 620;

    private int gridTop;
    private int gridBottom;
    private int gridHeight;

    private final Map<Item, String> displayNameCache = new HashMap<>();
    private final Map<Item, ItemStack> itemStackCache = new HashMap<>();
    private String cachedTitleText;
    private String cachedNoItemsFoundText;

    public interface ItemSelectCallback {
        void onItemSelected(Item item, double buyPrice, double sellPrice, double buyPricePerStack, double sellPricePerStack, int maxBuyQuantity, int maxSellQuantity, boolean unlimitedBuy, boolean unlimitedSell, ShopItem.BuyPermission buyPermission);
        void onCancel();
    }

    public ShopItemSelectScreen(ItemSelectCallback callback) {
        super(Component.translatable("screen.simukraftextra.select_item"));
        this.callback = callback;
    }

    @Override
    protected void init() {
        super.init();
        int leftPos = (this.width - imageWidth) / 2;
        int topPos = (this.height - imageHeight) / 2;

        searchInput = new EditBox(font, leftPos + 15, topPos + 45, imageWidth - 30, 24, Component.translatable("screen.simukraftextra.search_item"));
        searchInput.setMaxLength(50);
        searchInput.setBordered(true);
        searchInput.setResponder(this::onSearchChanged);
        addRenderableWidget(searchInput);

        ItemCategoryType[] categories = {
                ItemCategoryType.ALL, ItemCategoryType.BUILDING, ItemCategoryType.DECORATION,
                ItemCategoryType.REDSTONE,
                ItemCategoryType.TOOLS, ItemCategoryType.WEAPONS, ItemCategoryType.FOOD,
                ItemCategoryType.MATERIALS, ItemCategoryType.MISCELLANEOUS
        };
        String[] categoryLabels = {"全部", "建筑", "装饰", "红石", "工具", "战斗", "食物", "材料", "杂项"};
        int catBtnWidth = 42;
        int catBtnHeight = 20;
        int catGap = 4;
        int catsPerRow = 6;
        for (int i = 0; i < categories.length; i++) {
            int row = i / catsPerRow;
            int col = i % catsPerRow;
            int catX = leftPos + 15 + col * (catBtnWidth + catGap);
            int catY = topPos + 75 + row * (catBtnHeight + 2);
            ItemCategoryType cat = categories[i];
            String label = categoryLabels[i];
            Button catBtn = Button.builder(Component.literal(label), btn -> selectCategory(cat))
                    .bounds(catX, catY, catBtnWidth, catBtnHeight)
                    .build();
            addRenderableWidget(catBtn);
            categoryButtons.add(catBtn);
        }
        updateCategoryButtonStyles();

        buyPriceInput = new EditBox(font, leftPos + 15, topPos + imageHeight - 155, 70, 24, Component.translatable("screen.simukraftextra.buy_price"));
        buyPriceInput.setMaxLength(10);
        buyPriceInput.setBordered(true);
        buyPriceInput.setValue("0");
        buyPriceInput.setResponder(value -> {
            try {
                double price = Double.parseDouble(value);
                buyStackPriceInput.setValue(String.format("%.2f", price * 64));
            } catch (NumberFormatException ignored) {}
        });
        addRenderableWidget(buyPriceInput);

        sellPriceInput = new EditBox(font, leftPos + 95, topPos + imageHeight - 155, 70, 24, Component.translatable("screen.simukraftextra.sell_price"));
        sellPriceInput.setMaxLength(10);
        sellPriceInput.setBordered(true);
        sellPriceInput.setValue("0");
        sellPriceInput.setResponder(value -> {
            try {
                double price = Double.parseDouble(value);
                sellStackPriceInput.setValue(String.format("%.2f", price * 64));
            } catch (NumberFormatException ignored) {}
        });
        addRenderableWidget(sellPriceInput);

        buyStackPriceInput = new EditBox(font, leftPos + 15, topPos + imageHeight - 120, 70, 24, Component.translatable("screen.simukraftextra.buy_price"));
        buyStackPriceInput.setMaxLength(10);
        buyStackPriceInput.setBordered(true);
        buyStackPriceInput.setValue("0");
        addRenderableWidget(buyStackPriceInput);

        sellStackPriceInput = new EditBox(font, leftPos + 95, topPos + imageHeight - 120, 70, 24, Component.translatable("screen.simukraftextra.sell_price"));
        sellStackPriceInput.setMaxLength(10);
        sellStackPriceInput.setBordered(true);
        sellStackPriceInput.setValue("0");
        addRenderableWidget(sellStackPriceInput);

        buyQuantityInput = new EditBox(font, leftPos + 175, topPos + imageHeight - 155, 60, 24, Component.translatable("screen.simukraftextra.buy_quantity"));
        buyQuantityInput.setMaxLength(5);
        buyQuantityInput.setBordered(true);
        buyQuantityInput.setValue("64");
        addRenderableWidget(buyQuantityInput);

        sellQuantityInput = new EditBox(font, leftPos + 245, topPos + imageHeight - 155, 60, 24, Component.translatable("screen.simukraftextra.sell_quantity"));
        sellQuantityInput.setMaxLength(5);
        sellQuantityInput.setBordered(true);
        sellQuantityInput.setValue("64");
        addRenderableWidget(sellQuantityInput);

        unlimitedBuyButton = Button.builder(Component.translatable("button.simukraftextra.unlimited_buy"), btn -> toggleUnlimitedBuy())
                .bounds(leftPos + 315, topPos + imageHeight - 155, 75, 24)
                .build();
        addRenderableWidget(unlimitedBuyButton);

        unlimitedSellButton = Button.builder(Component.translatable("button.simukraftextra.unlimited_sell"), btn -> toggleUnlimitedSell())
                .bounds(leftPos + 400, topPos + imageHeight - 155, 75, 24)
                .build();
        addRenderableWidget(unlimitedSellButton);

        buyPermissionButton = Button.builder(Component.translatable(getPermissionTranslationKey()), btn -> toggleBuyPermission())
                .bounds(leftPos + 485, topPos + imageHeight - 155, 70, 24)
                .build();
        addRenderableWidget(buyPermissionButton);

        confirmButton = Button.builder(Component.translatable("button.simukraftextra.confirm"), (btn) -> confirm())
                .bounds(leftPos + imageWidth / 2 - 40, topPos + imageHeight - 90, 80, 24)
                .build();
        confirmButton.active = false;
        addRenderableWidget(confirmButton);

        cancelButton = Button.builder(Component.translatable("button.simukraftextra.cancel"), (btn) -> cancel())
                .bounds(leftPos + imageWidth - 95, topPos + imageHeight - 90, 80, 24)
                .build();
        addRenderableWidget(cancelButton);

        gridTop = topPos + 125;
        gridHeight = 4 * (INVENTORY_SLOT_SIZE + 2);
        gridBottom = gridTop + gridHeight;

        cachedTitleText = Component.translatable("screen.simukraftextra.select_item").getString();
        cachedNoItemsFoundText = Component.translatable("message.simukraftextra.market.no_items_found").getString();
        displayNameCache.clear();
        itemStackCache.clear();

        initItemList();
    }

    private void initItemList() {
        allItems.clear();
        java.util.Set<ResourceKey<Item>> added = new java.util.HashSet<>();

        for (Item item : BuiltInRegistries.ITEM) {
            if (item == null) continue;
            try {
                ResourceKey<Item> key = BuiltInRegistries.ITEM.getResourceKey(item).orElse(null);
                if (key == null) continue;
                String regName = key.location().toString();
                if (regName.equals("minecraft:air") || regName.equals("minecraft:structure_void")
                        || regName.equals("minecraft:barrier")) continue;
                ItemStack stack = item.getDefaultInstance();
                if (stack == null || stack.isEmpty()) continue;
                if (added.add(key)) {
                    allItems.add(item);
                }
            } catch (Exception ignored) {
            }
        }

        applyFilters();
    }

    private void selectCategory(ItemCategoryType category) {
        this.selectedCategory = category;
        updateCategoryButtonStyles();
        applyFilters();
    }

    private void updateCategoryButtonStyles() {
        ItemCategoryType[] categories = {
                ItemCategoryType.ALL, ItemCategoryType.BUILDING, ItemCategoryType.DECORATION,
                ItemCategoryType.REDSTONE,
                ItemCategoryType.TOOLS, ItemCategoryType.WEAPONS, ItemCategoryType.FOOD,
                ItemCategoryType.MATERIALS, ItemCategoryType.MISCELLANEOUS
        };
        for (int i = 0; i < categoryButtons.size() && i < categories.length; i++) {
            boolean selected = categories[i] == selectedCategory;
            categoryButtons.get(i).setMessage(Component.literal(
                    (selected ? "§l" : "") + getCategoryLabel(categories[i])
            ));
        }
    }

    private String getCategoryLabel(ItemCategoryType cat) {
        switch (cat) {
            case ALL: return "全部";
            case BUILDING: return "建筑";
            case DECORATION: return "装饰";
            case REDSTONE: return "红石";
            case TOOLS: return "工具";
            case WEAPONS: return "战斗";
            case FOOD: return "食物";
            case MATERIALS: return "材料";
            case MISCELLANEOUS: return "杂项";
            default: return cat.id();
        }
    }

    private void applyFilters() {
        String query = searchInput != null ? searchInput.getValue().trim().toLowerCase() : "";
        filteredItems.clear();

        for (Item item : allItems) {
            if (selectedCategory != ItemCategoryType.ALL) {
                ItemCategoryType itemCat = ItemCategoryType.fromItem(item);
                if (selectedCategory == ItemCategoryType.WEAPONS) {
                    if (itemCat != ItemCategoryType.WEAPONS && itemCat != ItemCategoryType.ARMOR) continue;
                } else {
                    if (itemCat != selectedCategory) continue;
                }
            }

            if (!query.isEmpty()) {
                String itemName = displayNameCache.computeIfAbsent(item, k -> k.getDefaultInstance().getDisplayName().getString()).toLowerCase();
                String itemLocalName = item.getName(item.getDefaultInstance()).getString().toLowerCase();
                String itemDescId = item.getDescriptionId().toLowerCase();
                String itemKey = BuiltInRegistries.ITEM.getKey(item).toString().toLowerCase();

                if (!itemName.contains(query) && !itemLocalName.contains(query)
                        && !itemDescId.contains(query) && !itemKey.contains(query)) {
                    continue;
                }
            }

            filteredItems.add(item);
        }
        scrollOffset = 0;
    }

    private void onSearchChanged(String text) {
        applyFilters();
    }

    private void confirm() {
        if (selectedItem != null) {
            double buyPrice = 0;
            double sellPrice = 0;
            double buyStackPrice = 0;
            double sellStackPrice = 0;
            int maxBuyQuantity = 64;
            int maxSellQuantity = 64;

            try {
                buyPrice = Double.parseDouble(buyPriceInput.getValue());
            } catch (NumberFormatException ignored) {}

            try {
                sellPrice = Double.parseDouble(sellPriceInput.getValue());
            } catch (NumberFormatException ignored) {}

            try {
                buyStackPrice = Double.parseDouble(buyStackPriceInput.getValue());
            } catch (NumberFormatException ignored) {}

            try {
                sellStackPrice = Double.parseDouble(sellStackPriceInput.getValue());
            } catch (NumberFormatException ignored) {}

            try {
                maxBuyQuantity = Integer.parseInt(buyQuantityInput.getValue());
            } catch (NumberFormatException ignored) {}

            try {
                maxSellQuantity = Integer.parseInt(sellQuantityInput.getValue());
            } catch (NumberFormatException ignored) {}

            callback.onItemSelected(selectedItem, buyPrice, sellPrice, buyStackPrice, sellStackPrice, maxBuyQuantity, maxSellQuantity, unlimitedBuy, unlimitedSell, buyPermission);
        }
    }

    private void toggleUnlimitedBuy() {
        unlimitedBuy = !unlimitedBuy;
        unlimitedBuyButton.setMessage(Component.translatable(unlimitedBuy ? "button.simukraftextra.unlimited_buy_on" : "button.simukraftextra.unlimited_buy"));
    }

    private void toggleUnlimitedSell() {
        unlimitedSell = !unlimitedSell;
        unlimitedSellButton.setMessage(Component.translatable(unlimitedSell ? "button.simukraftextra.unlimited_sell_on" : "button.simukraftextra.unlimited_sell"));
    }

    private void toggleBuyPermission() {
        switch (buyPermission) {
            case BOTH -> buyPermission = ShopItem.BuyPermission.CITIZEN_ONLY;
            case CITIZEN_ONLY -> buyPermission = ShopItem.BuyPermission.PLAYER_ONLY;
            case PLAYER_ONLY -> buyPermission = ShopItem.BuyPermission.BOTH;
        }
        buyPermissionButton.setMessage(Component.translatable(getPermissionTranslationKey()));
    }

    private String getPermissionTranslationKey() {
        return switch (buyPermission) {
            case BOTH -> "button.simukraftextra.permission_both";
            case CITIZEN_ONLY -> "button.simukraftextra.permission_citizen";
            case PLAYER_ONLY -> "button.simukraftextra.permission_player";
        };
    }

    private void cancel() {
        callback.onCancel();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double deltaX, double deltaY) {
        int leftPos = (this.width - imageWidth) / 2;

        if (mouseX >= leftPos + 15 && mouseX <= leftPos + imageWidth - 15
                && mouseY >= gridTop && mouseY <= gridBottom) {
            int rowHeight = INVENTORY_SLOT_SIZE + 2;
            int rowsPerPage = gridHeight / rowHeight;
            int maxScroll = Math.max(0, filteredItems.size() / 9 + 1 - rowsPerPage);
            scrollOffset = (int) Math.max(0, Math.min(maxScroll, scrollOffset - deltaY));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, deltaX, deltaY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int leftPos = (this.width - imageWidth) / 2;

            int cols = 9;
            int totalRows = (filteredItems.size() + cols - 1) / cols;
            int visibleRows = gridHeight / (INVENTORY_SLOT_SIZE + 2);
            
            if (totalRows > visibleRows) {
                int scrollbarWidth = 6;
                int scrollbarX = leftPos + imageWidth - 10;
                int scrollbarHeight = Math.max(20, (int) ((float) gridHeight / totalRows * visibleRows));
                int scrollbarY = gridTop + (int) ((float) scrollOffset / (totalRows - visibleRows) * (gridHeight - scrollbarHeight));

                if (mouseX >= scrollbarX && mouseX <= scrollbarX + scrollbarWidth
                        && mouseY >= scrollbarY && mouseY <= scrollbarY + scrollbarHeight) {
                    isDraggingScrollbar = true;
                    return true;
                }
            }

            int rows = gridHeight / (INVENTORY_SLOT_SIZE + 2);
            int startIndex = scrollOffset * cols;

            for (int row = 0; row < rows; row++) {
                for (int col = 0; col < cols; col++) {
                    int index = startIndex + row * cols + col;
                    if (index >= filteredItems.size()) break;

                    int slotX = leftPos + 15 + col * (INVENTORY_SLOT_SIZE + 2);
                    int slotY = gridTop + row * (INVENTORY_SLOT_SIZE + 2);

                    if (mouseX >= slotX && mouseX <= slotX + INVENTORY_SLOT_SIZE
                            && mouseY >= slotY && mouseY <= slotY + INVENTORY_SLOT_SIZE) {

                        selectedItem = filteredItems.get(index);
                        confirmButton.active = true;
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) {
            isDraggingScrollbar = false;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button == 0 && isDraggingScrollbar) {
            int cols = 9;
            int totalRows = (filteredItems.size() + cols - 1) / cols;
            int visibleRows = gridHeight / (INVENTORY_SLOT_SIZE + 2);
            
            if (totalRows > visibleRows) {
                int scrollbarHeight = Math.max(20, (int) ((float) gridHeight / totalRows * visibleRows));
                int maxScroll = totalRows - visibleRows;
                
                float scrollPercent = (float) ((mouseY - gridTop - scrollbarHeight / 2.0f) / (gridHeight - scrollbarHeight));
                scrollPercent = Math.max(0, Math.min(1, scrollPercent));
                
                scrollOffset = (int) (scrollPercent * maxScroll);
                return true;
            }
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        super.render(guiGraphics, mouseX, mouseY, partialTicks);

        int leftPos = (this.width - imageWidth) / 2;
        int topPos = (this.height - imageHeight) / 2;

        if (selectedItem != null) {
            int previewX = leftPos + 15;
            int previewY = topPos + 45;

            drawRoundedRect(guiGraphics, previewX, previewY - 2, 24, 24, 4, BG_CARD_SELECTED);
            guiGraphics.renderOutline(previewX, previewY - 2, 24, 24, ACCENT_COLOR);

            guiGraphics.pose().pushPose();
            guiGraphics.pose().translate(previewX + 2, previewY, 0);
            guiGraphics.pose().scale(0.6f, 0.6f, 0.6f);
            guiGraphics.renderItem(itemStackCache.computeIfAbsent(selectedItem, ItemStack::new), 0, 0);
            guiGraphics.pose().popPose();

            String itemName = selectedItem.getDefaultInstance().getDisplayName().getString();
            guiGraphics.drawString(font, itemName, previewX + 32, previewY + 6, ACCENT_COLOR, false);
        }

        drawItemGrid(guiGraphics, mouseX, mouseY, leftPos, topPos);

        int labelY = topPos + imageHeight - 170;
        guiGraphics.drawString(font, "购买价", leftPos + 20, labelY, TEXT_COLOR_DARK, false);
        guiGraphics.drawString(font, "出售价", leftPos + 100, labelY, TEXT_COLOR_DARK, false);
        guiGraphics.drawString(font, "限购数量", leftPos + 180, labelY, TEXT_COLOR_DARK, false);
        guiGraphics.drawString(font, "限售数量", leftPos + 250, labelY, TEXT_COLOR_DARK, false);

        int labelY2 = topPos + imageHeight - 135;
        guiGraphics.drawString(font, "组购买价(64个)", leftPos + 20, labelY2, 0xFF98FB98, false);
        guiGraphics.drawString(font, "组出售价(64个)", leftPos + 100, labelY2, 0xFFFFA07A, false);

        renderHoveredTooltip(guiGraphics, mouseX, mouseY);
    }

    private void renderHoveredTooltip(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        int leftPos = (this.width - imageWidth) / 2;
        int cols = 9;
        int rows = gridHeight / (INVENTORY_SLOT_SIZE + 2);
        int startIndex = scrollOffset * cols;

        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                int index = startIndex + row * cols + col;
                if (index >= filteredItems.size()) break;

                int slotX = leftPos + 15 + col * (INVENTORY_SLOT_SIZE + 2);
                int slotY = gridTop + row * (INVENTORY_SLOT_SIZE + 2);

                if (mouseX >= slotX && mouseX <= slotX + INVENTORY_SLOT_SIZE
                        && mouseY >= slotY && mouseY <= slotY + INVENTORY_SLOT_SIZE) {

                    Item item = filteredItems.get(index);
                    ItemStack stack = itemStackCache.computeIfAbsent(item, ItemStack::new);
                    guiGraphics.renderTooltip(font, stack, mouseX, mouseY);
                    return;
                }
            }
        }
    }

    private void drawItemGrid(GuiGraphics guiGraphics, int mouseX, int mouseY, int leftPos, int topPos) {
        int cols = 9;
        int rows = gridHeight / (INVENTORY_SLOT_SIZE + 2);
        int startIndex = scrollOffset * cols;

        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                int index = startIndex + row * cols + col;
                if (index >= filteredItems.size()) break;

                int slotX = leftPos + 15 + col * (INVENTORY_SLOT_SIZE + 2);
                int slotY = gridTop + row * (INVENTORY_SLOT_SIZE + 2);

                boolean isMouseOver = mouseX >= slotX && mouseX <= slotX + INVENTORY_SLOT_SIZE
                        && mouseY >= slotY && mouseY <= slotY + INVENTORY_SLOT_SIZE;

                Item item = filteredItems.get(index);
                boolean isSelected = selectedItem != null && selectedItem == item;

                int bgColor = isSelected ? BG_CARD_SELECTED : (isMouseOver ? BG_CARD_HOVER : BG_CARD);
                drawRoundedRect(guiGraphics, slotX, slotY, INVENTORY_SLOT_SIZE, INVENTORY_SLOT_SIZE, 3, bgColor);

                if (isSelected) {
                    guiGraphics.renderOutline(slotX, slotY, INVENTORY_SLOT_SIZE, INVENTORY_SLOT_SIZE, ACCENT_COLOR);
                } else if (isMouseOver) {
                    guiGraphics.renderOutline(slotX, slotY, INVENTORY_SLOT_SIZE, INVENTORY_SLOT_SIZE, BORDER_COLOR);
                }

                ItemStack stack = itemStackCache.computeIfAbsent(item, ItemStack::new);
                guiGraphics.pose().pushPose();
                guiGraphics.pose().translate(slotX + 2, slotY + 2, 0);
                guiGraphics.pose().scale(0.7f, 0.7f, 0.7f);
                guiGraphics.renderItem(stack, 0, 0);
                guiGraphics.pose().popPose();
            }
        }

        int totalRows = (filteredItems.size() + cols - 1) / cols;
        int visibleRows = gridHeight / (INVENTORY_SLOT_SIZE + 2);
        
        if (totalRows > visibleRows) {
            int scrollbarWidth = 6;
            int scrollbarX = leftPos + imageWidth - 10;
            int scrollbarHeight = Math.max(20, (int) ((float) gridHeight / totalRows * visibleRows));
            int scrollbarY = gridTop + (int) ((float) scrollOffset / (totalRows - visibleRows) * (gridHeight - scrollbarHeight));

            drawRoundedRect(guiGraphics, scrollbarX - 1, gridTop, scrollbarWidth + 2, gridHeight, 2, 0xFF2A2A4A);
            drawRoundedRect(guiGraphics, scrollbarX, scrollbarY, scrollbarWidth, scrollbarHeight, 2, ACCENT_COLOR_DIM);
        }

        if (filteredItems.isEmpty()) {
            guiGraphics.drawString(font, cachedNoItemsFoundText, leftPos + imageWidth / 2 - font.width(cachedNoItemsFoundText) / 2, gridTop + gridHeight / 2 - 8, TEXT_COLOR_DARK, false);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        guiGraphics.fill(0, 0, this.width, this.height, 0xAA000000);
        
        int leftPos = (this.width - imageWidth) / 2;
        int topPos = (this.height - imageHeight) / 2;

        drawRoundedRect(guiGraphics, leftPos, topPos, imageWidth, imageHeight, ROUND_RADIUS, BG_PRIMARY);
        guiGraphics.renderOutline(leftPos, topPos, imageWidth, imageHeight, BORDER_COLOR);

        int titleWidth = font.width(cachedTitleText);
        guiGraphics.drawString(font, cachedTitleText, leftPos + imageWidth / 2 - titleWidth / 2, topPos + 16, TEXT_COLOR, false);
    }

    private void drawRoundedRect(GuiGraphics guiGraphics, int x, int y, int width, int height, int radius, int color) {
        if (color == 0) return;
        
        guiGraphics.fill(x + radius, y, x + width - radius, y + height, color);
        guiGraphics.fill(x, y + radius, x + width, y + height - radius, color);
        
        guiGraphics.fill(x, y, x + radius, y + radius, color);
        guiGraphics.fill(x + width - radius, y, x + width, y + radius, color);
        guiGraphics.fill(x, y + height - radius, x + radius, y + height, color);
        guiGraphics.fill(x + width - radius, y + height - radius, x + width, y + height, color);
    }
}
