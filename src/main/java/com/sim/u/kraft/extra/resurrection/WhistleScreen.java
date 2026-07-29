package com.sim.u.kraft.extra.resurrection;

import com.sim.u.kraft.feeding.CitizenManageActionPacket;
import com.sim.u.kraft.feeding.GetNpcListPacket;
import com.sim.u.kraft.feeding.NpcListPacket;
import com.sim.u.kraft.feeding.TeleportNpcToPlayerPacket;
import com.sim.u.kraft.feeding.TeleportToNpcPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class WhistleScreen extends Screen {

    private static final int TEXT_COLOR = 0xFFFFFF;
    private static final int TEXT_COLOR_DARK = 0xAAAAAA;
    private static final int BG_DARK = 0xFF1A1A2E;
    private static final int BG_DARKER = 0xFF16213E;
    private static final int HEADER_BG = 0xFF0F3460;
    private static final int BUTTON_BG = 0xFF0F3460;
    private static final int BUTTON_HOVER = 0xFF1A4A7A;
    private static final int BUTTON_TEXT = 0xFFFFFF;
    private static final int BORDER_COLOR = 0xFF3A6AAA;
    private static final int STATUS_COLOR = 0xFFFF00;
    private static final int BAR_FULL = 0xFF4CAF50;
    private static final int BAR_HALF = 0xFFFFC107;
    private static final int BAR_EMPTY = 0xFFF44336;

    private Button backButton;
    private Button recallAllButton;

    private String statusMessage = "";
    private List<NpcListPacket.NpcInfo> npcList = new ArrayList<>();
    private List<NpcListPacket.NpcInfo> filteredNpcList = new ArrayList<>();
    private String cityName = "";
    private int totalCitizens = 0;
    private boolean hasPermission = false;
    private int scrollOffset = 0;
    private int listTop;
    private int listBottom;
    private int listWidth;
    private int listHeight;
    private int buttonWidth = 36;
    private int imageWidth = 380;
    private int imageHeight = 420;

    private boolean showRenameDialog = false;
    private NpcListPacket.NpcInfo renamingNpc = null;
    private net.minecraft.client.gui.components.EditBox renameInput;

    private String cachedWhistleTitleText;
    private String cachedViewOnlyText;
    private String cachedSummonText;
    private String cachedGotoText;
    private String cachedRenameText;
    private String cachedNoCityMsgText;
    private String cachedNoCitizensText;
    private String cachedRenameNpcText;
    private String cachedConfirmText;
    private String cachedCancelText;
    private String cachedBackText;
    private String cachedRecallAllText;

    public WhistleScreen() {
        super(Component.translatable("screen.simukraftextra.whistle"));
    }

    @Override
    protected void init() {
        super.init();
        cachedWhistleTitleText = Component.translatable("screen.simukraftextra.whistle").getString();
        cachedViewOnlyText = Component.translatable("message.simukraftextra.feed.view_only").getString();
        cachedSummonText = Component.translatable("button.simukraftextra.summon").getString();
        cachedGotoText = Component.translatable("button.simukraftextra.goto").getString();
        cachedRenameText = Component.translatable("button.simukraftextra.rename").getString();
        cachedNoCityMsgText = Component.translatable("message.simukraftextra.feed.no_city_msg").getString();
        cachedNoCitizensText = Component.translatable("message.simukraftextra.feed.no_citizens").getString();
        cachedRenameNpcText = Component.translatable("screen.simukraftextra.rename_npc").getString();
        cachedConfirmText = Component.translatable("button.simukraftextra.confirm").getString();
        cachedCancelText = Component.translatable("button.simukraftextra.cancel").getString();
        cachedBackText = Component.translatable("button.simukraftextra.back").getString();
        cachedRecallAllText = Component.translatable("button.simukraftextra.recall_all").getString();

        int leftPos = (this.width - imageWidth) / 2;
        int topPos = (this.height - imageHeight) / 2;

        backButton = Button.builder(Component.literal(cachedBackText), (btn) -> onClose())
                .bounds(leftPos + imageWidth / 2 - 125, topPos + imageHeight - 35, 60, 24).build();
        addRenderableWidget(backButton);

        recallAllButton = Button.builder(Component.literal(cachedRecallAllText), (btn) -> recallAllIdle())
                .bounds(leftPos + imageWidth / 2 - 55, topPos + imageHeight - 35, 110, 24).build();
        addRenderableWidget(recallAllButton);

        listTop = topPos + 54;
        listBottom = topPos + imageHeight - 54;
        listWidth = imageWidth - 24;
        listHeight = listBottom - listTop;

        refreshNpcList();
    }

    private void refreshNpcList() {
        GetNpcListPacket.send();
    }

    public void updateNpcList(List<NpcListPacket.NpcInfo> npcs, String cityName, int totalCitizens, boolean hasPermission) {
        this.npcList = npcs.stream()
                .distinct()
                .collect(Collectors.toList());
        this.filteredNpcList = new ArrayList<>(this.npcList);
        this.cityName = cityName;
        this.totalCitizens = totalCitizens;
        this.hasPermission = hasPermission;
        this.scrollOffset = 0;
        if (hasPermission) {
            this.statusMessage = Component.translatable("message.simukraftextra.feed.city_info", cityName.isEmpty() ? Component.translatable("message.simukraftextra.feed.unknown").getString() : cityName, totalCitizens).getString();
        } else {
            this.statusMessage = Component.translatable("message.simukraftextra.feed.no_permission").getString();
        }
        this.recallAllButton.active = hasPermission;
    }

    private void recallAllIdle() {
        if (!hasPermission) return;
        for (NpcListPacket.NpcInfo info : filteredNpcList) {
            if (!isWorking(info)) {
                TeleportNpcToPlayerPacket.send(info.uuid());
            }
        }
        statusMessage = Component.translatable("message.simukraftextra.whistle.recalling").getString();
    }

    private static boolean isWorking(NpcListPacket.NpcInfo citizen) {
        String workStatus = citizen.workStatus();
        if (workStatus != null && !workStatus.isEmpty()) {
            String lower = workStatus.toLowerCase();
            if (lower.contains("空闲") || lower.contains("休息") || lower.contains("idle") || lower.contains("rest") || lower.contains("free")) {
                return false;
            }
            if (lower.contains("工作") || lower.contains("忙碌") || lower.contains("work") || lower.contains("busy") || lower.contains("劳动")) {
                return true;
            }
        }
        return false;
    }

    public void updateStatus(String status) {
        this.statusMessage = status;
        this.recallAllButton.active = this.hasPermission;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double deltaX, double deltaY) {
        int leftPos = (this.width - imageWidth) / 2;

        if (mouseX >= leftPos + 10 && mouseX <= leftPos + imageWidth - 10
            && mouseY >= listTop && mouseY <= listBottom) {
            int entryHeight = 50;
            int maxScroll = Math.max(0, filteredNpcList.size() * entryHeight - listHeight);
            scrollOffset = (int) Math.max(0, Math.min(maxScroll, scrollOffset - deltaY * entryHeight));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, deltaX, deltaY);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (showRenameDialog && renameInput != null && renameInput.isFocused()) {
            renameInput.charTyped(codePoint, modifiers);
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (showRenameDialog && renameInput != null) {
            if (keyCode == 257 || keyCode == 335) {
                String newName = renameInput.getValue().trim();
                if (!newName.isEmpty()) {
                    CitizenManageActionPacket.send(CitizenManageActionPacket.Action.RENAME, renamingNpc.uuid(), newName);
                }
                closeRenameDialog();
                return true;
            }
            if (keyCode == 256) {
                closeRenameDialog();
                return true;
            }
            if (renameInput.isFocused()) {
                renameInput.keyPressed(keyCode, scanCode, modifiers);
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (showRenameDialog && button == 0) {
            int dialogWidth = 220;
            int dialogHeight = 100;
            int dialogX = (this.width - dialogWidth) / 2;
            int dialogY = (this.height - dialogHeight) / 2;

            int confirmBtnX = dialogX + 30;
            int cancelBtnX = dialogX + 110;
            int btnY = dialogY + 68;

            if (mouseX >= confirmBtnX && mouseX <= confirmBtnX + 60 && mouseY >= btnY && mouseY <= btnY + 20) {
                String newName = renameInput.getValue().trim();
                if (!newName.isEmpty()) {
                    CitizenManageActionPacket.send(CitizenManageActionPacket.Action.RENAME, renamingNpc.uuid(), newName);
                }
                closeRenameDialog();
                return true;
            }

            if (mouseX >= cancelBtnX && mouseX <= cancelBtnX + 60 && mouseY >= btnY && mouseY <= btnY + 20) {
                closeRenameDialog();
                return true;
            }

            if (mouseX >= dialogX + 20 && mouseX <= dialogX + 200 && mouseY >= dialogY + 38 && mouseY <= dialogY + 62) {
                renameInput.setFocused(true);
                return true;
            }
        }

        if (button == 0 && hasPermission) {
            int leftPos = (this.width - imageWidth) / 2;

            int entryHeight = 50;
            int visibleEntries = listHeight / entryHeight;
            int startIndex = scrollOffset / entryHeight;
            int endIndex = Math.min(startIndex + visibleEntries + 1, filteredNpcList.size());

            int x = leftPos + 12;
            int y = listTop;

            for (int i = startIndex; i < endIndex; i++) {
                NpcListPacket.NpcInfo info = filteredNpcList.get(i);
                int entryTop = y + (i - startIndex) * entryHeight;

                if (entryTop > listBottom) break;

                if (mouseY >= entryTop && mouseY <= entryTop + entryHeight - 1) {
                    int renameBtnX = x + listWidth - buttonWidth - 4;
                    int teleportToBtnX = renameBtnX - buttonWidth - 2;
                    int teleportHereBtnX = teleportToBtnX - buttonWidth - 2;

                    if (mouseX >= renameBtnX && mouseX <= renameBtnX + buttonWidth) {
                        openRenameDialog(info);
                        return true;
                    }

                    if (mouseX >= teleportToBtnX && mouseX <= teleportToBtnX + buttonWidth) {
                        TeleportToNpcPacket.send(info.uuid());
                        return true;
                    }

                    if (mouseX >= teleportHereBtnX && mouseX <= teleportHereBtnX + buttonWidth) {
                        TeleportNpcToPlayerPacket.send(info.uuid());
                        return true;
                    }

                    break;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        super.render(guiGraphics, mouseX, mouseY, partialTicks);

        int leftPos = (this.width - imageWidth) / 2;
        int topPos = (this.height - imageHeight) / 2;

        guiGraphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, BG_DARKER);
        guiGraphics.renderOutline(leftPos, topPos, imageWidth, imageHeight, BORDER_COLOR);

        guiGraphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + 36, HEADER_BG);
        int titleWidth = font.width(cachedWhistleTitleText);
        guiGraphics.drawString(font, cachedWhistleTitleText, leftPos + imageWidth / 2 - titleWidth / 2, topPos + 12, TEXT_COLOR, false);

        Component countText = Component.translatable("message.simukraftextra.feed.display_count", filteredNpcList.size(), totalCitizens);
        guiGraphics.drawString(font, countText, leftPos + imageWidth / 2 - font.width(countText) / 2, topPos + 30, TEXT_COLOR_DARK, false);

        if (!hasPermission && !cityName.isEmpty()) {
            guiGraphics.drawString(font, cachedViewOnlyText, leftPos + imageWidth / 2 - font.width(cachedViewOnlyText) / 2, topPos + 50, 0xFFFF6666, false);
        }

        guiGraphics.fill(leftPos + 10, topPos + 50, leftPos + imageWidth - 10, topPos + imageHeight - 50, BG_DARK);
        guiGraphics.renderOutline(leftPos + 10, topPos + 50, imageWidth - 20, imageHeight - 100, BORDER_COLOR);

        drawNpcList(guiGraphics, mouseX, mouseY, leftPos, topPos, imageWidth, imageHeight);

        if (!statusMessage.isEmpty() && cityName.isEmpty()) {
            guiGraphics.drawString(font, statusMessage, leftPos + 10, topPos + 40, STATUS_COLOR, false);
        }
    }

    private void drawNpcList(GuiGraphics guiGraphics, int mouseX, int mouseY, int leftPos, int topPos, int imageWidth, int imageHeight) {
        int entryHeight = 50;
        int visibleEntries = listHeight / entryHeight;
        int startIndex = scrollOffset / entryHeight;
        int endIndex = Math.min(startIndex + visibleEntries + 1, filteredNpcList.size());

        int x = leftPos + 12;
        int y = listTop;

        for (int i = startIndex; i < endIndex; i++) {
            NpcListPacket.NpcInfo info = filteredNpcList.get(i);
            int entryTop = y + (i - startIndex) * entryHeight;

            if (entryTop > listBottom) break;

            boolean isMouseOver = mouseX >= x && mouseX <= x + listWidth
                && mouseY >= entryTop && mouseY <= entryTop + entryHeight;

            int bgColor = isMouseOver ? 0x333366 : 0x000000;
            guiGraphics.fill(x, entryTop, x + listWidth, entryTop + entryHeight - 1, bgColor);

            String name = info.name();
            if (name.length() > 14) {
                name = name.substring(0, 11) + "...";
            }

            int nameColor = TEXT_COLOR;
            if (info.isFull()) {
                nameColor = BAR_FULL;
            } else if (info.isHungry()) {
                nameColor = BAR_EMPTY;
            }

            guiGraphics.drawString(font, name, x + 4, entryTop + 3, nameColor, false);

            String workStatus = info.workStatus();
            if (workStatus != null && !workStatus.isEmpty()) {
                int statusColor = isWorking(info) ? BAR_HALF : BAR_FULL;
                String displayStatus = workStatus.length() > 8 ? workStatus.substring(0, 8) : workStatus;
                guiGraphics.drawString(font, displayStatus, x + 4, entryTop + 16, statusColor, false);
            }

            String levelInfo;
            if (info.maxLevel() > 0) {
                if (info.level() >= info.maxLevel()) {
                    levelInfo = "Lv." + info.level() + " MAX";
                } else {
                    levelInfo = "Lv." + info.level();
                }
            } else {
                levelInfo = "";
            }
            if (!levelInfo.isEmpty()) {
                guiGraphics.drawString(font, levelInfo, x + 4, entryTop + 29, TEXT_COLOR_DARK, false);
            }

            double percent = info.getHungerPercentage();
            int barWidth = 60;
            int barHeight = 5;
            int barX = x + 80;
            int barY = entryTop + 5;

            guiGraphics.fill(barX, barY, barX + barWidth, barY + barHeight, 0xFF333333);

            int filledWidth = (int) (barWidth * percent);
            int barColor = BAR_FULL;
            if (percent < 0.3) {
                barColor = BAR_EMPTY;
            } else if (percent < 0.7) {
                barColor = BAR_HALF;
            }

            if (filledWidth > 0) {
                guiGraphics.fill(barX, barY, barX + filledWidth, barY + barHeight, barColor);
            }

            if (hasPermission) {
                int renameBtnX = x + listWidth - buttonWidth - 4;
                int teleportToBtnX = renameBtnX - buttonWidth - 2;
                int teleportHereBtnX = teleportToBtnX - buttonWidth - 2;

                drawButton(guiGraphics, teleportHereBtnX, entryTop + 6, buttonWidth, 20, Component.literal(cachedSummonText),
                    mouseX >= teleportHereBtnX && mouseX <= teleportHereBtnX + buttonWidth
                    && mouseY >= entryTop + 6 && mouseY <= entryTop + 26);

                drawButton(guiGraphics, teleportToBtnX, entryTop + 6, buttonWidth, 20, Component.literal(cachedGotoText),
                    mouseX >= teleportToBtnX && mouseX <= teleportToBtnX + buttonWidth
                    && mouseY >= entryTop + 6 && mouseY <= entryTop + 26);

                drawButton(guiGraphics, renameBtnX, entryTop + 6, buttonWidth, 20, Component.literal(cachedRenameText),
                    mouseX >= renameBtnX && mouseX <= renameBtnX + buttonWidth
                    && mouseY >= entryTop + 6 && mouseY <= entryTop + 26);
            }
        }

        if (filteredNpcList.size() * entryHeight > listHeight) {
            int scrollbarWidth = 6;
            int scrollbarX = leftPos + imageWidth - 16;
            int scrollbarHeight = (int) ((float) listHeight / (filteredNpcList.size() * entryHeight) * listHeight);
            int scrollbarY = listTop + (int) ((float) scrollOffset / (filteredNpcList.size() * entryHeight - listHeight) * (listHeight - scrollbarHeight));

            guiGraphics.fill(scrollbarX, listTop, scrollbarX + scrollbarWidth, listBottom, 0xFF444444);
            guiGraphics.fill(scrollbarX, scrollbarY, scrollbarX + scrollbarWidth, scrollbarY + scrollbarHeight, 0xFF888888);
        }

        if (filteredNpcList.isEmpty()) {
            String emptyText = cityName.isEmpty() ? cachedNoCityMsgText : cachedNoCitizensText;
            guiGraphics.drawString(font, emptyText, x + listWidth / 2 - font.width(emptyText) / 2, listTop + listHeight / 2 - 8, TEXT_COLOR_DARK, false);
        }

        if (showRenameDialog) {
            drawRenameDialog(guiGraphics, mouseX, mouseY);
        }
    }

    private void openRenameDialog(NpcListPacket.NpcInfo npc) {
        this.showRenameDialog = true;
        this.renamingNpc = npc;
        this.renameInput = new net.minecraft.client.gui.components.EditBox(font, 0, 0, 180, 24, Component.literal(cachedRenameNpcText));
        this.renameInput.setValue(npc.name());
        this.renameInput.setMaxLength(20);
        this.renameInput.setBordered(true);
    }

    private void closeRenameDialog() {
        this.showRenameDialog = false;
        this.renamingNpc = null;
        this.renameInput = null;
    }

    private void drawRenameDialog(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        int dialogWidth = 220;
        int dialogHeight = 100;
        int dialogX = (this.width - dialogWidth) / 2;
        int dialogY = (this.height - dialogHeight) / 2;

        guiGraphics.fill(dialogX, dialogY, dialogX + dialogWidth, dialogY + dialogHeight, BG_DARK);
        guiGraphics.renderOutline(dialogX, dialogY, dialogWidth, dialogHeight, BORDER_COLOR);

        guiGraphics.drawString(font, cachedRenameNpcText, dialogX + dialogWidth / 2 - font.width(cachedRenameNpcText) / 2, dialogY + 12, TEXT_COLOR, false);

        int inputX = dialogX + 20;
        int inputY = dialogY + 38;
        renameInput.setX(inputX);
        renameInput.setY(inputY);
        renameInput.render(guiGraphics, mouseX, mouseY, 0);

        int confirmBtnX = dialogX + 30;
        int cancelBtnX = dialogX + 110;
        int btnY = dialogY + 68;

        boolean confirmHover = mouseX >= confirmBtnX && mouseX <= confirmBtnX + 60 && mouseY >= btnY && mouseY <= btnY + 20;
        boolean cancelHover = mouseX >= cancelBtnX && mouseX <= cancelBtnX + 60 && mouseY >= btnY && mouseY <= btnY + 20;

        guiGraphics.fill(confirmBtnX, btnY, confirmBtnX + 60, btnY + 20, confirmHover ? BUTTON_HOVER : BUTTON_BG);
        guiGraphics.drawString(font, cachedConfirmText, confirmBtnX + 30 - font.width(cachedConfirmText) / 2, btnY + 4, BUTTON_TEXT, false);

        guiGraphics.fill(cancelBtnX, btnY, cancelBtnX + 60, btnY + 20, cancelHover ? BUTTON_HOVER : BUTTON_BG);
        guiGraphics.drawString(font, cachedCancelText, cancelBtnX + 30 - font.width(cachedCancelText) / 2, btnY + 4, BUTTON_TEXT, false);
    }

    private void drawButton(GuiGraphics guiGraphics, int x, int y, int width, int height, Component text, boolean isHovered) {
        int bgColor = isHovered ? BUTTON_HOVER : BUTTON_BG;
        guiGraphics.fill(x, y, x + width, y + height, bgColor);
        guiGraphics.renderOutline(x, y, width, height, BORDER_COLOR);

        int textWidth = font.width(text);
        guiGraphics.drawString(font, text, x + width / 2 - textWidth / 2, y + height / 2 - 4, BUTTON_TEXT, false);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
    }
}
