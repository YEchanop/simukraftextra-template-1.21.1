package com.sim.u.kraft.extra.citizen;

import com.sim.u.kraft.extra.network.CitizenListPacket;
import com.sim.u.kraft.extra.network.RenameCitizenPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.ArrayList;
import java.util.List;

@OnlyIn(Dist.CLIENT)
public class CitizenManageScreen extends Screen {

    private static final int ENTRY_HEIGHT = 20;
    private static final int SCROLLBAR_WIDTH = 6;

    private List<CitizenListPacket.CitizenEntry> citizens = new ArrayList<>();
    private CitizenListPacket.CitizenEntry selected;
    private int scrollOffset;
    private EditBox renameInput;
    private Button renameButton;
    private Button backButton;
    private String statusMessage = "";

    public CitizenManageScreen() {
        super(Component.translatable("screen.simukraftextra.citizen_manage"));
    }

    public static void open(CitizenListPacket packet) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        CitizenManageScreen screen = new CitizenManageScreen();
        screen.citizens = new ArrayList<>(packet.citizens());
        mc.setScreen(screen);
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int listWidth = 300;
        int listLeft = centerX - listWidth / 2;
        int listTop = 40;

        int panelX = listLeft + listWidth + 20;
        int panelWidth = 200;

        renameInput = new EditBox(this.font, panelX, listTop + 30, panelWidth, 20,
                Component.translatable("screen.simukraftextra.rename_hint"));
        renameInput.setMaxLength(32);
        renameInput.setResponder(text -> updateButtons());

        renameButton = Button.builder(Component.translatable("button.simukraftextra.rename"), btn -> doRename())
                .bounds(panelX, listTop + 60, panelWidth, 20)
                .build();
        renameButton.active = false;

        backButton = Button.builder(Component.translatable("button.simukraftextra.back"), btn -> onClose())
                .bounds(listLeft, this.height - 35, 100, 20)
                .build();

        addRenderableWidget(renameInput);
        addRenderableWidget(renameButton);
        addRenderableWidget(backButton);
    }

    private void updateButtons() {
        String text = renameInput.getValue().trim();
        renameButton.active = selected != null && !text.isEmpty() && text.length() <= 32;
    }

    private void doRename() {
        if (selected == null) return;
        String newName = renameInput.getValue().trim();
        if (newName.isEmpty() || newName.length() > 32) return;

        RenameCitizenPacket.send(selected.citizenId(), newName);
        statusMessage = newName;
        for (int i = 0; i < citizens.size(); i++) {
            if (citizens.get(i).citizenId().equals(selected.citizenId())) {
                citizens.set(i, new CitizenListPacket.CitizenEntry(
                        selected.citizenId(), newName, selected.job(), selected.age(), selected.gender()));
                selected = citizens.get(i);
                break;
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        super.mouseClicked(mouseX, mouseY, button);

        int centerX = this.width / 2;
        int listWidth = 300;
        int listLeft = centerX - listWidth / 2;
        int listTop = 40;
        int listBottom = this.height - 80;

        if (mouseX >= listLeft && mouseX <= listLeft + listWidth - SCROLLBAR_WIDTH
                && mouseY >= listTop && mouseY <= listBottom) {
            int index = scrollOffset + (int) ((mouseY - listTop) / ENTRY_HEIGHT);
            if (index >= 0 && index < citizens.size()) {
                selected = citizens.get(index);
                renameInput.setValue(selected.name());
                updateButtons();
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta, double precise) {
        int listTop = 40;
        int listBottom = this.height - 80;
        int visibleCount = (listBottom - listTop) / ENTRY_HEIGHT;
        int maxOffset = Math.max(0, citizens.size() - visibleCount);
        scrollOffset = Math.max(0, Math.min(maxOffset, scrollOffset - (int) delta));
        return true;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(guiGraphics, mouseX, mouseY, partialTick);
        super.render(guiGraphics, mouseX, mouseY, partialTick);

        int centerX = this.width / 2;
        int listWidth = 300;
        int listLeft = centerX - listWidth / 2;
        int listTop = 40;
        int listBottom = this.height - 80;
        int visibleCount = (listBottom - listTop) / ENTRY_HEIGHT;

        guiGraphics.drawString(this.font, Component.translatable("screen.simukraftextra.citizen_manage"),
                listLeft, listTop - 20, 0xFFFFFF, false);

        guiGraphics.fill(listLeft, listTop, listLeft + listWidth, listBottom, 0xDD333333);

        for (int i = 0; i < visibleCount; i++) {
            int idx = scrollOffset + i;
            if (idx >= citizens.size()) break;
            CitizenListPacket.CitizenEntry entry = citizens.get(idx);
            int y = listTop + i * ENTRY_HEIGHT;
            boolean isSelected = selected != null && selected.citizenId().equals(entry.citizenId());
            if (isSelected) {
                guiGraphics.fill(listLeft, y, listLeft + listWidth - SCROLLBAR_WIDTH, y + ENTRY_HEIGHT - 1, 0xFF4444AA);
            }
            String text = entry.name() + " - " + entry.job() + " (" + entry.age() + ")";
            guiGraphics.drawString(this.font, text, listLeft + 5, y + 6, 0xFFFFFF, false);
        }

        int scrollbarX = listLeft + listWidth - SCROLLBAR_WIDTH;
        int maxOffset = Math.max(1, citizens.size() - visibleCount);
        int scrollbarHeight = Math.max(20, (listBottom - listTop) * visibleCount / Math.max(1, citizens.size()));
        int scrollbarY = listTop + (scrollOffset * (listBottom - listTop - scrollbarHeight) / maxOffset);
        guiGraphics.fill(scrollbarX, listTop, scrollbarX + SCROLLBAR_WIDTH, listBottom, 0xFF222222);
        guiGraphics.fill(scrollbarX, scrollbarY, scrollbarX + SCROLLBAR_WIDTH, scrollbarY + scrollbarHeight, 0xFF666666);

        int panelX = listLeft + listWidth + 20;
        if (selected != null) {
            guiGraphics.drawString(this.font, Component.translatable("screen.simukraftextra.selected_citizen", selected.name()),
                    panelX, listTop, 0xFFFFFF, false);
            guiGraphics.drawString(this.font, Component.translatable("screen.simukraftextra.citizen_job", selected.job()),
                    panelX, listTop + 12, 0xAAAAAA, false);
        } else {
            guiGraphics.drawString(this.font, Component.translatable("screen.simukraftextra.select_citizen"),
                    panelX, listTop, 0xAAAAAA, false);
        }

        if (!statusMessage.isEmpty()) {
            guiGraphics.drawString(this.font, Component.translatable("screen.simukraftextra.rename_success", statusMessage),
                    listLeft, listBottom + 10, 0x55FF55, false);
        }
    }
}
