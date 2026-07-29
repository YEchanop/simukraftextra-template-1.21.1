package com.sim.u.kraft.feeding;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class FeedingScreen extends Screen {
    
    private static final int TEXT_COLOR = 0xFFFFFF;
    private static final int BG_DARKER = 0xFF16213E;
    private static final int HEADER_BG = 0xFF0F3460;
    private static final int BORDER_COLOR = 0xFF3A6AAA;
    
    private Button economyButton;
    private String cachedFeedingTitleText;
    
    private static final int IMAGE_WIDTH = 320;
    private static final int IMAGE_HEIGHT = 140;
    
    public FeedingScreen() {
        super(Component.translatable("screen.simukraftextra.feeding"));
    }
    
    @Override
    protected void init() {
        super.init();
        cachedFeedingTitleText = Component.translatable("screen.simukraftextra.feeding").getString();
        int leftPos = (this.width - IMAGE_WIDTH) / 2;
        int topPos = (this.height - IMAGE_HEIGHT) / 2;
        
        int buttonWidth = 180;
        int buttonHeight = 28;
        int buttonY = topPos + 70;
        
        economyButton = Button.builder(Component.translatable("button.simukraftextra.economy"), (btn) -> openEconomyScreen())
                .bounds(leftPos + IMAGE_WIDTH / 2 - buttonWidth / 2, buttonY, buttonWidth, buttonHeight).build();
        addRenderableWidget(economyButton);
    }
    
    private void openEconomyScreen() {
        Minecraft.getInstance().setScreen(new EconomyScreen());
    }
    
    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        super.render(guiGraphics, mouseX, mouseY, partialTicks);
        
        int leftPos = (this.width - IMAGE_WIDTH) / 2;
        int topPos = (this.height - IMAGE_HEIGHT) / 2;
        
        guiGraphics.fill(leftPos, topPos, leftPos + IMAGE_WIDTH, topPos + IMAGE_HEIGHT, BG_DARKER);
        guiGraphics.renderOutline(leftPos, topPos, IMAGE_WIDTH, IMAGE_HEIGHT, BORDER_COLOR);
        
        guiGraphics.fill(leftPos, topPos, leftPos + IMAGE_WIDTH, topPos + 36, HEADER_BG);
        int titleWidth = font.width(cachedFeedingTitleText);
        guiGraphics.drawString(font, cachedFeedingTitleText, leftPos + IMAGE_WIDTH / 2 - titleWidth / 2, topPos + 12, TEXT_COLOR, false);
    }
    
    @Override
    public boolean isPauseScreen() {
        return false;
    }
    
    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
    }
}
