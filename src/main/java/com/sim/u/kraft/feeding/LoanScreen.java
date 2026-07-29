package com.sim.u.kraft.feeding;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class LoanScreen extends Screen {
    public static LoanScreen currentScreen = null;

    private static final int TEXT_COLOR = 0xFFFFFF;
    private static final int TEXT_COLOR_WARNING = 0xFF6666;
    private static final int TEXT_COLOR_SUCCESS = 0x66FF66;
    private static final int BG_DARK = 0xFF1A1A2E;
    private static final int BG_DARKER = 0xFF16213E;
    private static final int HEADER_BG = 0xFF0F3460;
    private static final int BORDER_COLOR = 0xFF3A6AAA;

    private Button requestButton;
    private Button repayButton;
    private Button backButton;
    private EditBox amountInput;

    private boolean hasLoan = false;
    private double principal = 0;
    private double interest = 0;
    private double total = 0;
    private long remainingDays = 0;

    private String message = "";
    private boolean messageSuccess = false;

    private int imageWidth = 320;
    private int imageHeight = 300;

    private String cachedTitleText;
    private String cachedAmountText;
    private String cachedInterestText;
    private String cachedCurrentText;
    private String cachedPrincipalText;
    private String cachedInterestAmountText;
    private String cachedTotalText;

    public LoanScreen() {
        super(Component.translatable("screen.simukraftextra.loan"));
    }

    @Override
    protected void init() {
        super.init();
        currentScreen = this;

        cachedTitleText = Component.translatable("screen.simukraftextra.loan").getString();
        cachedAmountText = Component.translatable("screen.simukraftextra.loan.amount").getString();
        cachedInterestText = Component.translatable("screen.simukraftextra.loan.interest").getString();
        cachedCurrentText = Component.translatable("screen.simukraftextra.loan.current").getString();
        cachedPrincipalText = Component.translatable("screen.simukraftextra.loan.principal").getString();
        cachedInterestAmountText = Component.translatable("screen.simukraftextra.loan.interest_amount").getString();
        cachedTotalText = Component.translatable("screen.simukraftextra.loan.total").getString();

        int leftPos = (this.width - imageWidth) / 2;
        int topPos = (this.height - imageHeight) / 2;

        int buttonWidth = 180;
        int buttonHeight = 30;

        amountInput = new EditBox(font, leftPos + imageWidth / 2 - buttonWidth / 2, topPos + 60, buttonWidth, 24, Component.translatable("screen.simukraftextra.loan.amount"));
        amountInput.setMaxLength(16);
        addRenderableWidget(amountInput);

        requestButton = Button.builder(Component.translatable("button.simukraftextra.loan.request"), (btn) -> requestLoan())
                .bounds(leftPos + imageWidth / 2 - buttonWidth / 2, topPos + 95, buttonWidth, buttonHeight).build();
        addRenderableWidget(requestButton);

        repayButton = Button.builder(Component.translatable("button.simukraftextra.loan.repay"), (btn) -> repayLoan())
                .bounds(leftPos + imageWidth / 2 - buttonWidth / 2, topPos + 200, buttonWidth, buttonHeight).build();
        addRenderableWidget(repayButton);

        backButton = Button.builder(Component.translatable("button.simukraftextra.back"), (btn) -> closeScreen())
                .bounds(leftPos + imageWidth / 2 - buttonWidth / 2, topPos + 250, buttonWidth, buttonHeight).build();
        addRenderableWidget(backButton);

        GetLoanStatusPacket.send();
    }

    @Override
    public void removed() {
        super.removed();
        currentScreen = null;
    }

    private void requestLoan() {
        String amountStr = amountInput.getValue().trim();
        if (amountStr.isEmpty()) {
            message = "请输入贷款金额";
            messageSuccess = false;
            return;
        }

        try {
            double amount = Double.parseDouble(amountStr);
            if (amount <= 0) {
                message = "贷款金额必须大于0";
                messageSuccess = false;
                return;
            }
            RequestLoanPacket.send(amount);
            message = "";
        } catch (NumberFormatException e) {
            message = "请输入有效的金额";
            messageSuccess = false;
        }
    }

    private void repayLoan() {
        RepayLoanPacket.send();
        message = "";
    }

    private void closeScreen() {
        Minecraft.getInstance().setScreen(new EconomyScreen());
    }

    public void updateLoanStatus(LoanStatusPacket packet) {
        this.hasLoan = packet.hasLoan();
        this.principal = packet.principal();
        this.interest = packet.interest();
        this.total = packet.total();
        this.remainingDays = packet.remainingDays();
        this.message = "";
    }

    public void handleLoanResult(LoanResultPacket packet) {
        if (packet.success()) {
            messageSuccess = true;
            if (packet.isRepay()) {
                message = "还款成功！共偿还 " + packet.message();
                hasLoan = false;
                principal = 0;
                interest = 0;
                total = 0;
                remainingDays = 0;
            } else {
                message = "贷款成功！";
                GetLoanStatusPacket.send();
            }
        } else {
            messageSuccess = false;
            message = packet.message();
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        super.render(guiGraphics, mouseX, mouseY, partialTicks);

        int leftPos = (this.width - imageWidth) / 2;
        int topPos = (this.height - imageHeight) / 2;

        guiGraphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, BG_DARKER);
        guiGraphics.renderOutline(leftPos, topPos, imageWidth, imageHeight, BORDER_COLOR);

        guiGraphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + 36, HEADER_BG);
        String title = cachedTitleText;
        int titleWidth = font.width(title);
        guiGraphics.drawString(font, title, leftPos + imageWidth / 2 - titleWidth / 2, topPos + 12, TEXT_COLOR, false);

        guiGraphics.fill(leftPos + 10, topPos + 50, leftPos + imageWidth - 10, topPos + imageHeight - 50, BG_DARK);
        guiGraphics.renderOutline(leftPos + 10, topPos + 50, imageWidth - 20, imageHeight - 100, BORDER_COLOR);

        if (!hasLoan) {
            String label = cachedAmountText;
            guiGraphics.drawString(font, label, leftPos + imageWidth / 2 - font.width(label) / 2, topPos + 48, TEXT_COLOR, false);

            String info = Component.translatable("screen.simukraftextra.loan.info", LoanService.REPAYMENT_DAYS).getString();
            guiGraphics.drawString(font, info, leftPos + imageWidth / 2 - font.width(info) / 2, topPos + 135, TEXT_COLOR, false);

            String interestInfo = cachedInterestText;
            guiGraphics.drawString(font, interestInfo, leftPos + imageWidth / 2 - font.width(interestInfo) / 2, topPos + 155, TEXT_COLOR_WARNING, false);
        } else {
            String loanTitle = cachedCurrentText;
            guiGraphics.drawString(font, loanTitle, leftPos + imageWidth / 2 - font.width(loanTitle) / 2, topPos + 50, TEXT_COLOR, false);

            int lineY = topPos + 75;

            String principalText = cachedPrincipalText + ": " + String.format("%.2f", principal);
            guiGraphics.drawString(font, principalText, leftPos + 20, lineY, TEXT_COLOR, false);

            String interestText = cachedInterestAmountText + ": " + String.format("%.2f", interest);
            guiGraphics.drawString(font, interestText, leftPos + 20, lineY + 18, interest > 0 ? TEXT_COLOR_WARNING : TEXT_COLOR, false);

            String totalText = cachedTotalText + ": " + String.format("%.2f", total);
            guiGraphics.drawString(font, totalText, leftPos + 20, lineY + 36, TEXT_COLOR, false);

            String daysText;
            if (remainingDays > 0) {
                daysText = Component.translatable("screen.simukraftextra.loan.remaining_days", remainingDays).getString();
                guiGraphics.drawString(font, daysText, leftPos + 20, lineY + 54, TEXT_COLOR, false);
            } else {
                daysText = Component.translatable("screen.simukraftextra.loan.overdue", -remainingDays).getString();
                guiGraphics.drawString(font, daysText, leftPos + 20, lineY + 54, TEXT_COLOR_WARNING, false);
            }

            requestButton.visible = false;
            amountInput.visible = false;
            repayButton.visible = true;
        }

        if (!message.isEmpty()) {
            int msgColor = messageSuccess ? TEXT_COLOR_SUCCESS : TEXT_COLOR_WARNING;
            guiGraphics.drawString(font, message, leftPos + imageWidth / 2 - font.width(message) / 2, topPos + 175, msgColor, false);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
    }
}