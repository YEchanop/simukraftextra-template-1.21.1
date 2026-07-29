package com.sim.u.kraft.economy.market;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ItemSelectScreen extends Screen {
    private static final int TEXT_COLOR = 0xFFFFFFFF;
    private static final int TEXT_COLOR_DARK = 0xFFA0B0C0;
    private static final int TEXT_COLOR_DISABLED = 0xFF607080;
    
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
    private Button buyOrderButton;
    private Button sellButton;
    private Button toggleInventoryButton;

    private EditBox searchInput;

    private List<Item> allItems = new ArrayList<>();
    private List<Item> filteredItems = new ArrayList<>();
    private ItemStack selectedItem = ItemStack.EMPTY;
    private int selectedSlotIndex = -1;

    private int scrollOffset = 0;
    private boolean isDraggingScrollbar = false;

    private int imageWidth = 560;
    private int imageHeight = 580;

    private EditBox quantityInput;
    private EditBox priceInput;

    private int gridTop;
    private int gridBottom;
    private int gridHeight;

    private boolean showPlayerInventory = false;

    // ======== FPS 优化：渲染缓存 ========
    private final Map<Item, String> displayNameCache = new HashMap<>();
    private final Map<Item, ItemStack> itemStackCache = new HashMap<>();
    private String cachedQuantityLabelText;
    private String cachedPriceLabelText;
    private String cachedNoItemsFoundText;

    public interface ItemSelectCallback {
        void onItemSelected(ItemStack item, int quantity, double pricePerUnit);
        void onCreateBuyOrder(ItemStack item, int quantity, double pricePerUnit);
        void onSellItem(ItemStack item, int quantity, double pricePerUnit);
        void onCancel();
    }

    public ItemSelectScreen(ItemSelectCallback callback) {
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

        quantityInput = new EditBox(font, leftPos + 15, topPos + imageHeight - 100, 120, 24, Component.translatable("screen.simukraftextra.quantity"));
        quantityInput.setMaxLength(10);
        quantityInput.setValue("1");
        quantityInput.setBordered(true);
        addRenderableWidget(quantityInput);

        priceInput = new EditBox(font, leftPos + imageWidth - 135, topPos + imageHeight - 100, 120, 24, Component.translatable("screen.simukraftextra.price"));
        priceInput.setMaxLength(15);
        priceInput.setBordered(true);
        addRenderableWidget(priceInput);

        confirmButton = Button.builder(Component.translatable("button.simukraftextra.confirm"), (btn) -> confirm())
                .bounds(leftPos + 15, topPos + imageHeight - 60, 80, 24)
                .build();
        confirmButton.active = false;
        addRenderableWidget(confirmButton);

        sellButton = Button.builder(Component.translatable("button.simukraftextra.sell"), (btn) -> sellItem())
                .bounds(leftPos + imageWidth - 180, topPos + imageHeight - 60, 80, 24)
                .build();
        sellButton.active = false;
        addRenderableWidget(sellButton);

        buyOrderButton = Button.builder(Component.translatable("button.simukraftextra.buy_order"), (btn) -> createBuyOrder())
                .bounds(leftPos + imageWidth / 2 - 40, topPos + imageHeight - 60, 80, 24)
                .build();
        buyOrderButton.active = false;
        addRenderableWidget(buyOrderButton);

        cancelButton = Button.builder(Component.translatable("button.simukraftextra.cancel"), (btn) -> cancel())
                .bounds(leftPos + imageWidth - 95, topPos + imageHeight - 60, 80, 24)
                .build();
        addRenderableWidget(cancelButton);

        toggleInventoryButton = Button.builder(Component.translatable("button.simukraftextra.inventory"), (btn) -> toggleInventory())
                .bounds(leftPos + imageWidth / 2 - 40, topPos + imageHeight - 150, 80, 24)
                .build();
        addRenderableWidget(toggleInventoryButton);

        gridTop = topPos + 80;
        gridBottom = topPos + imageHeight - 170;
        gridHeight = gridBottom - gridTop;

        // FPS 优化：初始化翻译缓存
        cachedQuantityLabelText = Component.translatable("screen.simukraftextra.quantity_label").getString();
        cachedPriceLabelText = Component.translatable("screen.simukraftextra.price_label").getString();
        cachedNoItemsFoundText = Component.translatable("message.simukraftextra.market.no_items_found").getString();
        displayNameCache.clear();
        itemStackCache.clear();

        initItemList();
    }

    private void initItemList() {
        allItems.clear();
        for (Item item : BuiltInRegistries.ITEM) {
            if (!item.getDefaultInstance().getDescriptionId().contains("air")) {
                allItems.add(item);
            }
        }
        filteredItems = new ArrayList<>(allItems);
    }

    private void onSearchChanged(String text) {
        String query = text.trim().toLowerCase();
        filteredItems.clear();
        
        if (query.isEmpty()) {
            filteredItems.addAll(allItems);
        } else {
            for (Item item : allItems) {
                String itemName = displayNameCache.computeIfAbsent(item, k -> k.getDefaultInstance().getDisplayName().getString()).toLowerCase();
                String itemKey = BuiltInRegistries.ITEM.getKey(item).toString().toLowerCase();
                
                if (itemName.contains(query) || itemKey.contains(query)) {
                    filteredItems.add(item);
                }
            }
        }
        scrollOffset = 0;
    }

    private void confirm() {
        if (!selectedItem.isEmpty()) {
            int quantity = 1;
            double pricePerUnit = 0;
            
            try {
                quantity = Integer.parseInt(quantityInput.getValue().trim());
            } catch (NumberFormatException e) {
                quantity = 1;
            }
            
            try {
                pricePerUnit = Double.parseDouble(priceInput.getValue().trim());
            } catch (NumberFormatException e) {
                pricePerUnit = 0;
            }
            
            callback.onItemSelected(selectedItem, quantity, pricePerUnit);
        }
    }

    private void createBuyOrder() {
        if (!selectedItem.isEmpty()) {
            int quantity = 1;
            double pricePerUnit = 0;
            
            try {
                quantity = Integer.parseInt(quantityInput.getValue().trim());
            } catch (NumberFormatException e) {
                quantity = 1;
            }
            
            try {
                pricePerUnit = Double.parseDouble(priceInput.getValue().trim());
            } catch (NumberFormatException e) {
                pricePerUnit = 0;
            }
            
            callback.onCreateBuyOrder(selectedItem, quantity, pricePerUnit);
        }
    }

    private void sellItem() {
        if (!selectedItem.isEmpty()) {
            int quantity = 1;
            double pricePerUnit = 0;
            
            try {
                quantity = Integer.parseInt(quantityInput.getValue().trim());
            } catch (NumberFormatException e) {
                quantity = 1;
            }
            
            try {
                pricePerUnit = Double.parseDouble(priceInput.getValue().trim());
            } catch (NumberFormatException e) {
                pricePerUnit = 0;
            }
            
            callback.onSellItem(selectedItem, quantity, pricePerUnit);
        }
    }

    private void toggleInventory() {
        showPlayerInventory = !showPlayerInventory;
        if (!showPlayerInventory) {
            selectedSlotIndex = -1;
        }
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
            int topPos = (this.height - imageHeight) / 2;

            if (!showPlayerInventory) {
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
            }

            if (showPlayerInventory) {
                int inventoryStartY = topPos + imageHeight - 145;
                int cols = 9;
                
                for (int row = 0; row < 3; row++) {
                    for (int col = 0; col < cols; col++) {
                        int slotIndex = row * cols + col;
                        int slotX = leftPos + 15 + col * (INVENTORY_SLOT_SIZE + 2);
                        int slotY = inventoryStartY + row * (INVENTORY_SLOT_SIZE + 2);

                        if (mouseX >= slotX && mouseX <= slotX + INVENTORY_SLOT_SIZE
                                && mouseY >= slotY && mouseY <= slotY + INVENTORY_SLOT_SIZE) {

                            Player player = Minecraft.getInstance().player;
                            if (player != null) {
                                ItemStack stack = player.getInventory().getItem(slotIndex);
                                if (!stack.isEmpty()) {
                                    selectedItem = stack.copy();
                                    selectedSlotIndex = slotIndex;
                                    quantityInput.setValue(String.valueOf(stack.getCount()));
                                    confirmButton.active = true;
                                    buyOrderButton.active = true;
                                    sellButton.active = true;
                                    return true;
                                }
                            }
                        }
                    }
                }
            } else {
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
                            selectedItem = new ItemStack(item, 1);
                            selectedSlotIndex = -1;
                            confirmButton.active = true;
                            buyOrderButton.active = true;
                            sellButton.active = false;
                            return true;
                        }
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

        drawRoundedRect(guiGraphics, leftPos, topPos, imageWidth, imageHeight, ROUND_RADIUS, BG_PRIMARY);
        guiGraphics.renderOutline(leftPos, topPos, imageWidth, imageHeight, BORDER_COLOR);

        Component title = Component.translatable("screen.simukraftextra.select_item");
        int titleWidth = font.width(title);
        guiGraphics.drawString(font, title, leftPos + imageWidth / 2 - titleWidth / 2, topPos + 16, TEXT_COLOR, false);

        if (!selectedItem.isEmpty()) {
            int previewX = leftPos + 15;
            int previewY = topPos + 45;

            drawRoundedRect(guiGraphics, previewX, previewY - 2, 24, 24, 4, BG_CARD_SELECTED);
            guiGraphics.renderOutline(previewX, previewY - 2, 24, 24, ACCENT_COLOR);

            guiGraphics.pose().pushPose();
            guiGraphics.pose().translate(previewX + 2, previewY, 0);
            guiGraphics.pose().scale(0.6f, 0.6f, 0.6f);
            guiGraphics.renderItem(selectedItem, 0, 0);
            guiGraphics.pose().popPose();

            String itemName = selectedItem.getDisplayName().getString();
            guiGraphics.drawString(font, itemName, previewX + 32, previewY + 6, ACCENT_COLOR, false);
        } else {
            guiGraphics.drawString(font, Component.translatable("message.simukraftextra.market.no_item_selected"),
                    leftPos + 15, topPos + 51, TEXT_COLOR_DISABLED, false);
        }

        if (showPlayerInventory) {
            drawPlayerInventory(guiGraphics, mouseX, mouseY, leftPos, topPos);
        } else {
            drawItemGrid(guiGraphics, mouseX, mouseY, leftPos, topPos);
        }

        guiGraphics.drawString(font, cachedQuantityLabelText, leftPos + 15, topPos + imageHeight - 105, TEXT_COLOR_DARK, false);
        guiGraphics.drawString(font, cachedPriceLabelText, leftPos + imageWidth - 135, topPos + imageHeight - 105, TEXT_COLOR_DARK, false);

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
                boolean isSelected = !selectedItem.isEmpty() && selectedItem.is(item);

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

    private void drawPlayerInventory(GuiGraphics guiGraphics, int mouseX, int mouseY, int leftPos, int topPos) {
        Player player = Minecraft.getInstance().player;
        if (player == null) return;

        int cols = 9;
        int inventoryStartY = topPos + imageHeight - 145;

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < cols; col++) {
                int slotIndex = row * cols + col;
                int slotX = leftPos + 15 + col * (INVENTORY_SLOT_SIZE + 2);
                int slotY = inventoryStartY + row * (INVENTORY_SLOT_SIZE + 2);

                boolean isMouseOver = mouseX >= slotX && mouseX <= slotX + INVENTORY_SLOT_SIZE
                        && mouseY >= slotY && mouseY <= slotY + INVENTORY_SLOT_SIZE;

                ItemStack stack = player.getInventory().getItem(slotIndex);
                boolean isSelected = selectedSlotIndex == slotIndex;

                int bgColor = isSelected ? BG_CARD_SELECTED : (isMouseOver ? BG_CARD_HOVER : BG_CARD);
                drawRoundedRect(guiGraphics, slotX, slotY, INVENTORY_SLOT_SIZE, INVENTORY_SLOT_SIZE, 3, bgColor);

                if (isSelected) {
                    guiGraphics.renderOutline(slotX, slotY, INVENTORY_SLOT_SIZE, INVENTORY_SLOT_SIZE, ACCENT_COLOR);
                } else if (isMouseOver) {
                    guiGraphics.renderOutline(slotX, slotY, INVENTORY_SLOT_SIZE, INVENTORY_SLOT_SIZE, BORDER_COLOR);
                }

                if (!stack.isEmpty()) {
                    guiGraphics.pose().pushPose();
                    guiGraphics.pose().translate(slotX + 2, slotY + 2, 0);
                    guiGraphics.pose().scale(0.7f, 0.7f, 0.7f);
                    guiGraphics.renderItem(stack, 0, 0);
                    guiGraphics.pose().popPose();

                    if (stack.getCount() > 1) {
                        String countStr = String.valueOf(stack.getCount());
                        guiGraphics.drawString(font, countStr, slotX + INVENTORY_SLOT_SIZE - font.width(countStr) - 2, slotY + INVENTORY_SLOT_SIZE - 10, TEXT_COLOR, false);
                    }
                }
            }
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        guiGraphics.fill(0, 0, this.width, this.height, 0xAA000000);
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