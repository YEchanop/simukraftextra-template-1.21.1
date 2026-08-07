package com.sim.u.kraft.road;

import com.sim.u.kraft.extra.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@OnlyIn(Dist.CLIENT)
public class RoadTemplateSelectScreen extends Screen {

    private static final int CARD_WIDTH = 170;
    private static final int CARD_HEIGHT = 80;
    private static final int CARD_GAP = 8;
    private static final int CARDS_PER_ROW = 3;
    private static final int CATEGORY_BUTTON_HEIGHT = 24;

    // 右侧面板布局常量（基础值，会根据屏幕高度自动压缩）
    private static final int PANEL_MARGIN_X = 24;          // 面板到右侧屏幕边缘距离
    private static final int PANEL_WIDTH = 256;
    private static final int PANEL_PADDING_BOTTOM = 8;    // 面板底部留白
    private static final int PANEL_TOP_PAD = 8;           // 面板顶部留白
    private static final int PREVIEW_MIN_H = 60;           // 预览区最小高度
    private static final int PREVIEW_TITLE_H = 16;         // 预览区标题占用

    // 区块默认高度（大屏）
    private static final int DIR_PANEL_H_DEF = 100;       // 方向按钮区高度
    private static final int PREVIEW_BTN_H_DEF = 34;      // 预览按钮区（含间距）
    private static final int CURVE_PANEL_H_DEF = 56;      // 曲线区（按钮+子行）
    private static final int SLOPE_PANEL_H_DEF = 56;      // 坡度区（按钮+子行）
    private static final int LEN_PANEL_H_DEF = 90;        // 长度+费用区（约2行长度+3行费用）
    // 区块最小高度（压缩后下限）
    private static final int DIR_PANEL_H_MIN = 84;
    private static final int PREVIEW_BTN_H_MIN = 30;
    private static final int CURVE_PANEL_H_MIN = 48;
    private static final int SLOPE_PANEL_H_MIN = 48;
    private static final int LEN_PANEL_H_MIN = 72;
    // 区块间距
    private static final int GAP_DEF = 8;
    private static final int GAP_MIN = 4;

    private static final int COLOR_BG_PANEL = 0xFF1E2A3E;
    private static final int COLOR_BG_CARD = 0xFF283650;
    private static final int COLOR_BG_CARD_HOVER = 0xFF344668;
    private static final int COLOR_BORDER = 0xFF3A5070;
    private static final int COLOR_ACCENT = 0xFF5588FF;
    private static final int COLOR_ACCENT_LIGHT = 0xFF7AA5FF;
    private static final int COLOR_TEXT = 0xFFFFFFFF;
    private static final int COLOR_TEXT_SECONDARY = 0xFFAAAAAA;
    private static final int COLOR_TEXT_DIM = 0xFF888888;
    private static final int COLOR_GOLD = 0xFFFFD700;

    private final List<RoadTemplate> allTemplates;
    private List<RoadTemplate> visibleTemplates;
    private RoadTemplate selected;
    private int scrollOffset;
    private String currentCategory = "all";

    private Direction direction;
    private int length;

    private float rotX = 30.0F;
    private float rotY = -45.0F;
    private boolean isDragging = false;
    private double lastMouseX = 0;
    private double lastMouseY = 0;
    private int previewAreaX, previewAreaY, previewAreaW, previewAreaH;

    private Button backButton;
    private Button previewButton;
    private Button prevPageBtn, nextPageBtn;
    private Button dirNorthBtn, dirSouthBtn, dirEastBtn, dirWestBtn;
    private Button lenUpBtn, lenDownBtn;
    private Button rotateLeftBtn, rotateRightBtn;
    private Button exportBtn;
    private Button slopeModeBtn, slopeAngleBtn, slopeAngleDownBtn;
    private Button curveModeBtn, curvatureBtn, curvatureDownBtn;

    public RoadTemplateSelectScreen() {
        super(Component.translatable("screen.simukraftextra.road_template_select"));
        this.allTemplates = new ArrayList<>(RoadTemplateManager.getAll());
        this.visibleTemplates = new ArrayList<>(allTemplates);
        String currentId = RoadToolState.getCurrentTemplateId();
        for (RoadTemplate t : allTemplates) {
            if (t.id().equals(currentId)) {
                this.selected = t;
                break;
            }
        }
        this.direction = RoadToolState.getPreviewDirection();
        this.length = RoadToolState.getPreviewLength();
    }

    public static void open() {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        mc.setScreen(new RoadTemplateSelectScreen());
    }

    /**
     * 面板布局参数（基于当前屏幕尺寸动态计算）。
     * 自适应布局策略：
     *   1) 先按默认高度从底向上堆叠所有固定区块（预览按钮/曲线/坡度/长度费用）
     *   2) 从顶向下放置方向区块
     *   3) 若两部分发生重叠，按比例压缩所有非预览区块高度并缩小间距
     *   4) 预览区填充中间弹性空间，保证至少 PREVIEW_MIN_H
     */
    private class PanelLayout {
        final int x, top, bottom, w;
        // 方向按钮区
        final int dirPanelH;
        final int dirY;
        final int dirCenterY;
        // 预览区（弹性高度）
        final int previewY;
        final int previewH;
        // 长度+费用区
        final int lenPanelH;
        final int lenY;
        // 坡度区
        final int slopePanelH;
        final int slopeY;
        // 曲线区
        final int curvePanelH;
        final int curveY;
        // 预览按钮
        final int previewBtnH;
        final int previewBtnY;
        // 间距（动态）
        final int gap;

        PanelLayout() {
            x = Math.max(0, width - PANEL_WIDTH - PANEL_MARGIN_X);
            w = PANEL_WIDTH;
            bottom = height - PANEL_PADDING_BOTTOM;
            top = PANEL_TOP_PAD;

            // 初始使用默认值
            int dirH   = DIR_PANEL_H_DEF;
            int lenH   = LEN_PANEL_H_DEF;
            int slpH   = SLOPE_PANEL_H_DEF;
            int crvH   = CURVE_PANEL_H_DEF;
            int btnH   = PREVIEW_BTN_H_DEF;
            int g      = GAP_DEF;

            // --- 迭代压缩：如果空间不够，逐步减小区块高度直到满足约束 ---
            for (int iter = 0; iter < 20; iter++) {
                // 从底向上：各固定区块顶部Y（不包含上方间距）
                int btnTop = bottom - btnH;
                int crvTop = btnTop  - g - crvH;
                int slpTop = crvTop  - g - slpH;
                int lenTop = slpTop  - g - lenH;
                // 从顶向下：方向区底部Y
                int dirBot = top + dirH;
                // 中间弹性预览区可用高度（方向区底部 -> 长度区顶部 之间，扣除标题和间距）
                int avail = lenTop - g - dirBot - PREVIEW_TITLE_H - g;

                if (avail >= PREVIEW_MIN_H) {
                    break; // 空间足够
                }

                // 否则压缩各区块（按比例，每轮减2%，但不低于最小值）
                dirH = Math.max(DIR_PANEL_H_MIN, dirH - 2);
                lenH = Math.max(LEN_PANEL_H_MIN, lenH - 2);
                slpH = Math.max(SLOPE_PANEL_H_MIN, slpH - 2);
                crvH = Math.max(CURVE_PANEL_H_MIN, crvH - 2);
                btnH = Math.max(PREVIEW_BTN_H_MIN, btnH - 1);
                g    = Math.max(GAP_MIN, g - 1);
            }

            dirPanelH   = dirH;
            lenPanelH   = lenH;
            slopePanelH = slpH;
            curvePanelH = crvH;
            previewBtnH = btnH;
            gap         = g;

            // --- 最终布局计算 ---
            previewBtnY = bottom - previewBtnH;
            curveY      = previewBtnY - gap - curvePanelH;
            slopeY      = curveY      - gap - slopePanelH;
            lenY        = slopeY      - gap - lenPanelH;

            dirY = top + 6;
            dirCenterY = dirY + dirPanelH / 2 + 4;

            int dirBot = top + dirPanelH;
            int previewStartAfter = dirBot + gap;
            int previewEndBefore  = lenY - gap;
            previewY = previewStartAfter + PREVIEW_TITLE_H;
            previewH = Math.max(PREVIEW_MIN_H, previewEndBefore - previewY - 4);
        }
    }

    private PanelLayout layout() {
        return new PanelLayout();
    }

    @Override
    protected void init() {
        // 返回按钮 - 左下角
        backButton = Button.builder(Component.translatable("button.simukraftextra.back"), btn -> onClose())
                .bounds(20, this.height - 36, 80, 22)
                .build();
        addRenderableWidget(backButton);

        // 管理按钮 - 返回按钮右侧（打开批量管理/编辑器页面）
        exportBtn = Button.builder(Component.literal("批量管理"), btn -> {
            RoadBlueprintExportScreen.open();
        })
                .bounds(108, this.height - 36, 72, 22)
                .build();
        exportBtn.active = true;
        addRenderableWidget(exportBtn);

        int centerX = this.width / 2;

        // 右侧控制面板 - 使用动态布局（自底向上+自适应压缩，适配GUI缩放）
        PanelLayout L = layout();
        int panelX = L.x;
        int panelW = L.w;

        // 分类按钮：左边留20px间距，右边到面板左侧留gap
        List<String> categories = new ArrayList<>();
        categories.add("all");
        categories.add("favorite");
        categories.addAll(RoadTemplateManager.getCategories());
        int btnCount = categories.size();
        int catAreaLeft = 20;
        int catAreaRight = panelX - 8;
        int catMaxWidth = Math.max(400, catAreaRight - catAreaLeft);
        int btnWidth = Math.min(72, (catMaxWidth - (btnCount - 1) * 4) / btnCount);
        btnWidth = Math.max(44, btnWidth); // 最小44px，防止3X下按钮太窄
        int totalBtnWidth = btnCount * btnWidth + (btnCount - 1) * 4;
        // 分类按钮居中在可用区域内，不超过面板左侧
        int btnStartX = Math.max(catAreaLeft, catAreaLeft + (catMaxWidth - totalBtnWidth) / 2);
        // 确保最右侧按钮不超出面板左侧
        if (btnStartX + totalBtnWidth > catAreaRight) {
            btnStartX = catAreaRight - totalBtnWidth;
        }
        int btnY = 48;

        for (int i = 0; i < categories.size(); i++) {
            String cat = categories.get(i);
            int bx = btnStartX + i * (btnWidth + 4);
            Button catBtn = Button.builder(
                    Component.translatable("screen.simukraftextra.road_category." + cat),
                    btn -> selectCategory(cat))
                    .bounds(bx, btnY, btnWidth, CATEGORY_BUTTON_HEIGHT)
                    .build();
            addRenderableWidget(catBtn);
        }

        // 方向按钮 - 十字布局（根据dirPanelH动态调整尺寸）
        int dirBtnSize = 26;
        if (L.dirPanelH < DIR_PANEL_H_DEF - 4) {
            dirBtnSize = 22; // 压缩后缩小按钮
        }
        int dirCenterX = panelX + panelW / 2;
        int dirCenterY = L.dirCenterY;

        dirNorthBtn = Button.builder(Component.literal("↑"), btn -> setDirection(Direction.NORTH))
                .bounds(dirCenterX - dirBtnSize / 2, dirCenterY - dirBtnSize - 2, dirBtnSize, dirBtnSize)
                .build();
        dirSouthBtn = Button.builder(Component.literal("↓"), btn -> setDirection(Direction.SOUTH))
                .bounds(dirCenterX - dirBtnSize / 2, dirCenterY + 2, dirBtnSize, dirBtnSize)
                .build();
        dirWestBtn = Button.builder(Component.literal("←"), btn -> setDirection(Direction.WEST))
                .bounds(dirCenterX - dirBtnSize - 2, dirCenterY - dirBtnSize / 2, dirBtnSize, dirBtnSize)
                .build();
        dirEastBtn = Button.builder(Component.literal("→"), btn -> setDirection(Direction.EAST))
                .bounds(dirCenterX + 2, dirCenterY - dirBtnSize / 2, dirBtnSize, dirBtnSize)
                .build();

        addRenderableWidget(dirNorthBtn);
        addRenderableWidget(dirSouthBtn);
        addRenderableWidget(dirWestBtn);
        addRenderableWidget(dirEastBtn);

        // 旋转按钮（放置在方向按钮左右两侧）
        int rotBtnSize = dirBtnSize;
        rotateLeftBtn = Button.builder(Component.literal("⟲"), btn -> rotateDirection(-1))
                .bounds(panelX + 12, dirCenterY - rotBtnSize / 2, rotBtnSize, rotBtnSize)
                .build();
        rotateRightBtn = Button.builder(Component.literal("⟳"), btn -> rotateDirection(1))
                .bounds(panelX + panelW - 12 - rotBtnSize, dirCenterY - rotBtnSize / 2, rotBtnSize, rotBtnSize)
                .build();
        addRenderableWidget(rotateLeftBtn);
        addRenderableWidget(rotateRightBtn);

        // 长度调节（按钮高度根据lenPanelH动态调整）
        int lenBtnH = Math.min(24, Math.max(18, L.lenPanelH / 4));
        lenDownBtn = Button.builder(Component.literal("-"), btn -> changeLength(-1))
                .bounds(panelX + 30, L.lenY, 34, lenBtnH)
                .build();
        lenUpBtn = Button.builder(Component.literal("+"), btn -> changeLength(1))
                .bounds(panelX + panelW - 64, L.lenY, 34, lenBtnH)
                .build();
        addRenderableWidget(lenDownBtn);
        addRenderableWidget(lenUpBtn);

        // 坡度按钮（高度根据slopePanelH动态）
        int slopeBtnH = Math.min(20, Math.max(16, (L.slopePanelH - L.gap) / 2));
        slopeModeBtn = Button.builder(Component.literal("坡度:水平"), btn -> cycleSlopeMode())
                .bounds(panelX + 12, L.slopeY, panelW - 24, slopeBtnH)
                .build();
        addRenderableWidget(slopeModeBtn);
        int slopeY2 = L.slopeY + slopeBtnH + L.gap;
        int slopeSubH = Math.min(20, Math.max(16, L.slopePanelH - slopeBtnH - L.gap));
        slopeAngleBtn = Button.builder(Component.literal("角度:0°"), btn -> addSlopeAngle(5))
                .bounds(panelX + 12, slopeY2, (panelW - 28) / 2, slopeSubH)
                .build();
        slopeAngleDownBtn = Button.builder(Component.literal("-"), btn -> addSlopeAngle(-5))
                .bounds(panelX + 12 + (panelW - 28) / 2 + 4, slopeY2, 20, slopeSubH)
                .build();
        addRenderableWidget(slopeAngleBtn);
        addRenderableWidget(slopeAngleDownBtn);

        // 曲线按钮（高度根据curvePanelH动态）
        int curveBtnH = Math.min(20, Math.max(16, (L.curvePanelH - L.gap) / 2));
        curveModeBtn = Button.builder(Component.literal("曲线:直线"), btn -> cycleCurveMode())
                .bounds(panelX + 12, L.curveY, panelW - 24, curveBtnH)
                .build();
        addRenderableWidget(curveModeBtn);
        int curveY2 = L.curveY + curveBtnH + L.gap;
        int curveSubH = Math.min(20, Math.max(16, L.curvePanelH - curveBtnH - L.gap));
        curvatureBtn = Button.builder(Component.literal("弯曲:0.5"), btn -> addCurvature(0.1))
                .bounds(panelX + 12, curveY2, (panelW - 28) / 2, curveSubH)
                .build();
        curvatureDownBtn = Button.builder(Component.literal("-"), btn -> addCurvature(-0.1))
                .bounds(panelX + 12 + (panelW - 28) / 2 + 4, curveY2, 20, curveSubH)
                .build();
        addRenderableWidget(curvatureBtn);
        addRenderableWidget(curvatureDownBtn);

        // 预览按钮（底部，高度根据previewBtnH动态）
        int pBtnH = Math.max(22, L.previewBtnH - 4);
        int pBtnY = L.previewBtnY + (L.previewBtnH - pBtnH) / 2;
        previewButton = Button.builder(Component.translatable("button.simukraftextra.road_preview"), btn -> doPreview())
                .bounds(panelX + 12, pBtnY, panelW - 24, pBtnH)
                .build();
        previewButton.active = selected != null;
        addRenderableWidget(previewButton);

        // 上一页/下一页按钮（卡片网格下方）
        int gridBottom = getGridBottom();
        int pageBtnWidth = 60;
        int pageBtnY = gridBottom + 8;
        int pageBtnGap = 12;
        int totalPageW = pageBtnWidth * 2 + pageBtnGap;
        int pageStartX = getGridLeft() + (getGridRight() - getGridLeft() - totalPageW) / 2;

        prevPageBtn = Button.builder(Component.literal("上一页"), btn -> goPrevPage())
                .bounds(pageStartX, pageBtnY, pageBtnWidth, 22)
                .build();
        nextPageBtn = Button.builder(Component.literal("下一页"), btn -> goNextPage())
                .bounds(pageStartX + pageBtnWidth + pageBtnGap, pageBtnY, pageBtnWidth, 22)
                .build();
        addRenderableWidget(prevPageBtn);
        addRenderableWidget(nextPageBtn);
        updatePageButtons();

        updateDirectionButtons();
        updateSlopeButtons();
        updateCurveButtons();
    }

    private void rotateDirection(int delta) {
        Direction[] dirs = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
        int idx = 0;
        for (int i = 0; i < dirs.length; i++) {
            if (dirs[i] == direction) { idx = i; break; }
        }
        idx = (idx + delta + dirs.length) % dirs.length;
        setDirection(dirs[idx]);
    }

    private void setDirection(Direction dir) {
        this.direction = dir;
        RoadToolState.setPreviewDirection(dir);
        updateDirectionButtons();
    }

    private void updateDirectionButtons() {
        dirNorthBtn.active = direction != Direction.NORTH;
        dirSouthBtn.active = direction != Direction.SOUTH;
        dirEastBtn.active = direction != Direction.EAST;
        dirWestBtn.active = direction != Direction.WEST;
    }

    private void changeLength(int delta) {
        this.length = Math.max(1, Math.min(256, this.length + delta));
        RoadToolState.setPreviewLength(this.length);
    }

    private void cycleSlopeMode() {
        RoadToolState.cycleSlopeMode();
        updateSlopeButtons();
    }

    private void addSlopeAngle(double delta) {
        RoadToolState.addSlopeAngle(delta);
        updateSlopeButtons();
    }

    private void cycleCurveMode() {
        RoadToolState.cycleCurveMode();
        updateCurveButtons();
    }

    private void addCurvature(double delta) {
        RoadToolState.addCurvature(delta);
        updateCurveButtons();
    }

    private void updateSlopeButtons() {
        SlopeMode mode = RoadToolState.getSlopeMode();
        String modeLabel = switch (mode) {
            case FLAT -> "坡度:水平";
            case TERRAIN -> "坡度:地形";
            case FIXED_ANGLE -> "坡度:角度";
        };
        slopeModeBtn.setMessage(Component.literal(modeLabel));
        slopeAngleBtn.setMessage(Component.literal("角度:" + (int) RoadToolState.getSlopeAngle() + "°"));
        slopeAngleBtn.active = mode == SlopeMode.FIXED_ANGLE;
        slopeAngleDownBtn.active = mode == SlopeMode.FIXED_ANGLE;
    }

    private void updateCurveButtons() {
        CurveMode mode = RoadToolState.getCurveMode();
        String modeLabel = switch (mode) {
            case STRAIGHT -> "曲线:直线";
            case BEZIER -> "曲线:贝塞尔";
            case ARC -> "曲线:圆弧";
        };
        curveModeBtn.setMessage(Component.literal(modeLabel));
        curvatureBtn.setMessage(Component.literal(String.format("弯曲:%.1f", RoadToolState.getCurvature())));
        curvatureBtn.active = mode != CurveMode.STRAIGHT;
        curvatureDownBtn.active = mode != CurveMode.STRAIGHT;
    }

    private void doPreview() {
        if (selected == null) return;
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.player != null) {
            BlockPos startPos = mc.player.blockPosition();
            RoadPreviewRenderer.start(selected, startPos, direction, length);
            onClose();
        }
    }

    private void doExport() {
        if (selected == null) return;
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.player == null) return;

        // 导出目录：config/simukraftextra/blueprints/
        java.nio.file.Path blueprintsDir = java.nio.file.Path.of("config", "simukraftextra", "blueprints");
        try {
            java.nio.file.Files.createDirectories(blueprintsDir);
        } catch (java.io.IOException e) {
            mc.player.displayClientMessage(Component.translatable("message.simukraftextra.road_export_failed", e.getMessage()), false);
            return;
        }

        java.io.File zipFile = blueprintsDir.resolve(selected.id() + ".zip").toFile();
        boolean success = RoadBlueprintIO.exportBlueprint(selected, zipFile);

        if (success) {
            mc.player.displayClientMessage(
                    Component.translatable("message.simukraftextra.road_export_success", selected.displayName(), zipFile.getAbsolutePath()),
                    false);
        } else {
            mc.player.displayClientMessage(Component.translatable("message.simukraftextra.road_export_failed", selected.id()), false);
        }
    }

    private void selectCategory(String category) {
        this.scrollOffset = 0;
        this.currentCategory = category;
        if (category.equals("all")) {
            this.visibleTemplates = new ArrayList<>(allTemplates);
        } else if (category.equals("favorite")) {
            java.util.Set<String> favs = RoadFavorites.getAll();
            this.visibleTemplates = new ArrayList<>();
            for (RoadTemplate t : allTemplates) {
                if (favs.contains(t.id())) {
                    this.visibleTemplates.add(t);
                }
            }
        } else {
            this.visibleTemplates = RoadTemplateManager.getByCategory(category);
        }
        if (prevPageBtn != null) updatePageButtons();
    }

    private int getPageSize() {
        int gridTop = getGridTop();
        int gridBottom = getGridBottom();
        int rowCount = CARD_HEIGHT + CARD_GAP;
        int visibleRows = Math.max(1, (gridBottom - gridTop) / rowCount);
        return visibleRows * CARDS_PER_ROW;
    }

    private int getTotalPages() {
        int pageSize = getPageSize();
        return Math.max(1, (visibleTemplates.size() + pageSize - 1) / pageSize);
    }

    private int getCurrentPage() {
        return scrollOffset / getPageSize() + 1;
    }

    private void goPrevPage() {
        int pageSize = getPageSize();
        scrollOffset = Math.max(0, scrollOffset - pageSize);
        updatePageButtons();
    }

    private void goNextPage() {
        int pageSize = getPageSize();
        int totalRows = (visibleTemplates.size() + CARDS_PER_ROW - 1) / CARDS_PER_ROW;
        int gridTop = getGridTop();
        int gridBottom = getGridBottom();
        int rowCount = CARD_HEIGHT + CARD_GAP;
        int visibleRows = (gridBottom - gridTop) / rowCount;
        int maxOffset = Math.max(0, (totalRows - visibleRows) * CARDS_PER_ROW);
        scrollOffset = Math.min(maxOffset, scrollOffset + pageSize);
        updatePageButtons();
    }

    private void updatePageButtons() {
        if (prevPageBtn == null) return;
        prevPageBtn.active = scrollOffset > 0;
        int pageSize = getPageSize();
        int totalRows = (visibleTemplates.size() + CARDS_PER_ROW - 1) / CARDS_PER_ROW;
        int gridTop = getGridTop();
        int gridBottom = getGridBottom();
        int rowCount = CARD_HEIGHT + CARD_GAP;
        int visibleRows = (gridBottom - gridTop) / rowCount;
        int maxOffset = Math.max(0, (totalRows - visibleRows) * CARDS_PER_ROW);
        nextPageBtn.active = scrollOffset < maxOffset;
    }

    private int getGridLeft() {
        return 20;
    }

    private int getGridTop() {
        return 90;
    }

    private int getGridRight() {
        // 基于实际面板位置留间距，而非硬编码width-250
        PanelLayout L = layout();
        return Math.max(getGridLeft() + 200, L.x - 16);
    }

    private int getGridBottom() {
        // 返回按钮和导出按钮顶部上方留空间
        return this.height - 48;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        // 预览区拖拽检测
        if (selected != null && mouseX >= previewAreaX && mouseX <= previewAreaX + previewAreaW
                && mouseY >= previewAreaY && mouseY <= previewAreaY + previewAreaH) {
            isDragging = true;
            lastMouseX = mouseX;
            lastMouseY = mouseY;
            return true;
        }

        super.mouseClicked(mouseX, mouseY, button);

        int gridLeft = getGridLeft();
        int gridTop = getGridTop();
        int gridRight = getGridRight();
        int gridBottom = getGridBottom();

        if (mouseX >= gridLeft && mouseX <= gridRight && mouseY >= gridTop && mouseY <= gridBottom) {
            int rowWidth = CARDS_PER_ROW * CARD_WIDTH + (CARDS_PER_ROW - 1) * CARD_GAP;
            int startX = gridLeft + ((gridRight - gridLeft) - rowWidth) / 2;

            int rowCount = (CARD_HEIGHT + CARD_GAP);
            int visibleRows = (gridBottom - gridTop) / rowCount;
            int startRow = scrollOffset / CARDS_PER_ROW;
            int startIdx = startRow * CARDS_PER_ROW;

            for (int i = startIdx; i < visibleTemplates.size(); i++) {
                int row = (i - startIdx) / CARDS_PER_ROW;
                int col = (i - startIdx) % CARDS_PER_ROW;
                if (row >= visibleRows) break;

                int x = startX + col * (CARD_WIDTH + CARD_GAP);
                int y = gridTop + row * rowCount;

                if (mouseX >= x && mouseX <= x + CARD_WIDTH && mouseY >= y && mouseY <= y + CARD_HEIGHT) {
                    RoadTemplate clicked = visibleTemplates.get(i);
                    // 检测是否点击了星星区域（右上角 16x16）
                    if (mouseX >= x + CARD_WIDTH - 18 && mouseX <= x + CARD_WIDTH
                            && mouseY >= y && mouseY <= y + 16) {
                        RoadFavorites.toggle(clicked.id());
                        // 如果当前在收藏分类，刷新列表
                        if ("favorite".equals(currentCategory)) {
                            selectCategory("favorite");
                        }
                        return true;
                    }
                    selected = clicked;
                    RoadToolState.setCurrentTemplateId(selected.id());
                    previewButton.active = true;
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta, double precise) {
        int gridTop = getGridTop();
        int gridBottom = getGridBottom();
        int rowCount = (CARD_HEIGHT + CARD_GAP);
        int visibleRows = (gridBottom - gridTop) / rowCount;
        int totalRows = (visibleTemplates.size() + CARDS_PER_ROW - 1) / CARDS_PER_ROW;
        int maxOffset = Math.max(0, (totalRows - visibleRows) * CARDS_PER_ROW);
        scrollOffset = Math.max(0, Math.min(maxOffset, scrollOffset - (int) delta * CARDS_PER_ROW));
        updatePageButtons();
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (isDragging) {
            double dx = mouseX - lastMouseX;
            double dy = mouseY - lastMouseY;
            rotY += (float) dx * 0.5F;
            rotX += (float) dy * 0.5F;
            // 限制X轴旋转角度
            rotX = Math.max(-89.0F, Math.min(89.0F, rotX));
            lastMouseX = mouseX;
            lastMouseY = mouseY;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        isDragging = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(guiGraphics, mouseX, mouseY, partialTick);

        int centerX = this.width / 2;

        // 标题
        guiGraphics.drawString(this.font, Component.translatable("screen.simukraftextra.road_template_select"),
                centerX - this.font.width(Component.translatable("screen.simukraftextra.road_template_select")) / 2,
                14, COLOR_TEXT, false);

        // 当前分类计数
        String countStr = Component.translatable("screen.simukraftextra.road_template_count", visibleTemplates.size()).getString();
        guiGraphics.drawString(this.font, countStr,
                centerX - this.font.width(countStr) / 2, 32, COLOR_ACCENT_LIGHT, false);

        // 右侧控制面板背景 - 动态布局（适配GUI缩放）
        PanelLayout L = layout();
        int panelX = L.x;
        int panelW = L.w;
        int panelTop = L.top;
        int panelBottom = L.bottom;

        // 面板外框
        guiGraphics.fill(panelX - 2, panelTop - 2, panelX + panelW + 2, panelBottom + 2, COLOR_BORDER);
        guiGraphics.fill(panelX, panelTop, panelX + panelW, panelBottom, COLOR_BG_PANEL);

        super.render(guiGraphics, mouseX, mouseY, partialTick);

        // 渲染卡片网格
        renderCardGrid(guiGraphics);

        // 页码显示（上一页/下一页按钮之间）
        int gridBottom2 = getGridBottom();
        int pageBtnWidth2 = 60;
        int pageBtnGap2 = 12;
        int totalPageW2 = pageBtnWidth2 * 2 + pageBtnGap2;
        int pageStartX2 = getGridLeft() + (getGridRight() - getGridLeft() - totalPageW2) / 2;
        int pageLabelX = pageStartX2 + pageBtnWidth2 + pageBtnGap2 / 2;
        int pageLabelY = gridBottom2 + 13;
        String pageStr = getCurrentPage() + "/" + getTotalPages();
        guiGraphics.drawString(this.font, pageStr,
                pageLabelX - this.font.width(pageStr) / 2, pageLabelY, COLOR_TEXT, false);

        // 方向面板标题（居中）
        String dirTitle = Component.translatable("screen.simukraftextra.road_direction").getString();
        guiGraphics.drawString(this.font, dirTitle,
                panelX + panelW / 2 - this.font.width(dirTitle) / 2, L.dirY, COLOR_TEXT_SECONDARY, false);
        String dirName = Component.translatable("screen.simukraftextra.direction." + direction.getName()).getString();
        // 方向名称显示在方向按钮下方，dirCenterY是十字中心，中心到下按钮底部+2间距
        int dirNameY = L.dirCenterY + (L.dirPanelH < DIR_PANEL_H_DEF - 4 ? 14 : 16);
        guiGraphics.drawString(this.font, dirName,
                panelX + panelW / 2 - this.font.width(dirName) / 2, dirNameY, COLOR_ACCENT_LIGHT, false);

        // 分隔线（方向区下方，使用动态dirPanelH）
        int separatorY = L.top + L.dirPanelH + L.gap / 2;
        guiGraphics.fill(panelX + 12, separatorY, panelX + panelW - 12, separatorY + 1, COLOR_BORDER);

        // 3D预览（方向面板下方，弹性高度）
        if (selected != null) {
            renderPreview(guiGraphics, panelX, L.previewY, L.previewH, selected);
        } else {
            renderEmptyPreview(guiGraphics, panelX, L.previewY, panelW, L.previewH);
        }

        // 分隔线（预览区下方/长度区上方，使用动态gap）
        int sep2Y = L.lenY - L.gap / 2 - 1;
        guiGraphics.fill(panelX + 12, sep2Y, panelX + panelW - 12, sep2Y + 1, COLOR_BORDER);

        // 长度面板标题（居中）- 根据lenPanelH压缩间距
        int lenTitleOffset = Math.max(10, 14 - (LEN_PANEL_H_DEF - L.lenPanelH) / 6);
        String lenTitle = Component.translatable("screen.simukraftextra.road_length").getString();
        guiGraphics.drawString(this.font, lenTitle,
                panelX + panelW / 2 - this.font.width(lenTitle) / 2, L.lenY - lenTitleOffset, COLOR_TEXT_SECONDARY, false);
        String lenStr = String.valueOf(length);
        // 长度数值显示在+/-按钮的中间行
        int lenValY = L.lenY + (Math.min(24, Math.max(18, L.lenPanelH / 4)) / 2 - 4);
        guiGraphics.drawString(this.font, lenStr,
                panelX + panelW / 2 - this.font.width(lenStr) / 2, lenValY, COLOR_GOLD, false);

        // 总价 - 根据lenPanelH动态调整行间距，确保不超出长度区范围
        if (selected != null) {
            boolean matEnabled = Config.ENABLE_ROAD_MATERIAL.get();
            double baseCost = RoadStretchService.calculateBaseCost(selected, length);

            // 计算可用行空间，根据lenPanelH动态分配每行间距
            int priceStartY = L.lenY + Math.min(24, Math.max(18, L.lenPanelH / 4)) + Math.max(2, L.gap);
            // 根据压缩程度调整行高：未压缩12px，压缩后最小9px
            int rowGap = Math.max(9, 12 - (LEN_PANEL_H_DEF - L.lenPanelH) / 8);
            // 行数：标题 + 基础价(+可选材料价) + 合计，最多4行
            int maxRows = matEnabled ? 4 : 3;
            // 如果空间不够，继续减小行高
            int availH = (L.lenY + L.lenPanelH) - priceStartY;
            int needed = maxRows * rowGap;
            if (needed > availH) {
                rowGap = Math.max(8, availH / maxRows);
            }

            String totalTitle = Component.translatable("screen.simukraftextra.road_total_cost").getString();
            guiGraphics.drawString(this.font, totalTitle,
                    panelX + panelW / 2 - this.font.width(totalTitle) / 2, priceStartY, COLOR_TEXT_SECONDARY, false);
            int lineY = priceStartY + rowGap;

            // 基础价格
            String baseStr;
            int baseColor;
            if (baseCost > 0) {
                baseStr = "基础: ￥" + String.format("%.1f", baseCost);
                baseColor = COLOR_GOLD;
            } else {
                baseStr = "基础: 免费";
                baseColor = COLOR_TEXT_DIM;
            }
            guiGraphics.drawString(this.font, baseStr,
                    panelX + panelW / 2 - this.font.width(baseStr) / 2, lineY, baseColor, false);
            lineY += rowGap;

            // 材料费用
            if (matEnabled) {
                String matStr = "材料: 按商店价";
                guiGraphics.drawString(this.font, matStr,
                        panelX + panelW / 2 - this.font.width(matStr) / 2, lineY, COLOR_TEXT_DIM, false);
                lineY += rowGap;
            }

            // 合计
            String totalStr = "合计: ￥" + String.format("%.1f", baseCost) + (matEnabled ? "+材料" : "");
            guiGraphics.drawString(this.font, totalStr,
                    panelX + panelW / 2 - this.font.width(totalStr) / 2, lineY, COLOR_ACCENT_LIGHT, false);
        }
    }

    private void renderCardGrid(GuiGraphics guiGraphics) {
        int gridLeft = getGridLeft();
        int gridTop = getGridTop();
        int gridRight = getGridRight();
        int gridBottom = getGridBottom();

        int rowWidth = CARDS_PER_ROW * CARD_WIDTH + (CARDS_PER_ROW - 1) * CARD_GAP;
        int startX = gridLeft + ((gridRight - gridLeft) - rowWidth) / 2;

        int rowCount = CARD_HEIGHT + CARD_GAP;
        int visibleRows = (gridBottom - gridTop) / rowCount;
        int startRow = scrollOffset / CARDS_PER_ROW;
        int startIdx = startRow * CARDS_PER_ROW;

        for (int i = startIdx; i < visibleTemplates.size(); i++) {
            int row = (i - startIdx) / CARDS_PER_ROW;
            int col = (i - startIdx) % CARDS_PER_ROW;
            if (row >= visibleRows) break;

            RoadTemplate t = visibleTemplates.get(i);
            int x = startX + col * (CARD_WIDTH + CARD_GAP);
            int y = gridTop + row * rowCount;
            boolean isSelected = selected != null && selected.id().equals(t.id());

            renderCard(guiGraphics, x, y, t, isSelected);
        }
    }

    private void renderCard(GuiGraphics guiGraphics, int x, int y, RoadTemplate t, boolean isSelected) {
        int borderColor = isSelected ? COLOR_ACCENT : COLOR_BORDER;
        int bgColor = isSelected ? COLOR_BG_CARD_HOVER : COLOR_BG_CARD;

        // 卡片外框和背景
        guiGraphics.fill(x, y, x + CARD_WIDTH, y + CARD_HEIGHT, borderColor);
        guiGraphics.fill(x + 1, y + 1, x + CARD_WIDTH - 1, y + CARD_HEIGHT - 1, bgColor);

        // 选中标记 - 左侧蓝色条
        if (isSelected) {
            guiGraphics.fill(x, y, x + 4, y + CARD_HEIGHT, COLOR_ACCENT);
        }

        // 模板名称
        String name = t.displayName();
        int maxNameWidth = CARD_WIDTH - 50;
        if (this.font.width(name) > maxNameWidth) {
            name = this.font.plainSubstrByWidth(name, maxNameWidth - 6) + "...";
        }
        guiGraphics.drawString(this.font, name, x + (isSelected ? 12 : 10), y + 7, COLOR_TEXT, false);

        // 分类标签
        String catLabel = Component.translatable("screen.simukraftextra.road_category." + t.category()).getString();
        guiGraphics.drawString(this.font, catLabel, x + 10, y + 21, COLOR_ACCENT_LIGHT, false);

        // 描述
        if (t.description() != null && !t.description().isEmpty()) {
            String desc = t.description();
            int descMaxW = CARD_WIDTH - 24;
            if (this.font.width(desc) > descMaxW) {
                desc = this.font.plainSubstrByWidth(desc, descMaxW - 6) + "...";
            }
            guiGraphics.drawString(this.font, desc, x + 10, y + 35, COLOR_TEXT_SECONDARY, false);
        }

        // 尺寸和作者
        String size = t.length() + "×" + t.width() + "×" + t.height();
        guiGraphics.drawString(this.font, size, x + 10, y + 49, COLOR_TEXT_DIM, false);

        if (t.author() != null && !t.author().isEmpty()) {
            String author = t.author();
            int authorMaxW = CARD_WIDTH - 75;
            if (this.font.width(author) > authorMaxW) {
                author = this.font.plainSubstrByWidth(author, authorMaxW - 4) + "...";
            }
            guiGraphics.drawString(this.font, "作者: " + author, x + 55, y + 49, COLOR_TEXT_DIM, false);
        }

        // 价格
        String priceStr;
        int priceColor;
        boolean matEnabled = Config.ENABLE_ROAD_MATERIAL.get();
        if (t.amount() > 0 && matEnabled) {
            priceStr = "￥" + String.format("%.1f", t.amount()) + "/格+材料";
            priceColor = COLOR_GOLD;
        } else if (t.amount() > 0) {
            priceStr = "￥" + String.format("%.1f", t.amount()) + "/格";
            priceColor = COLOR_GOLD;
        } else if (matEnabled) {
            priceStr = "按材料计价";
            priceColor = COLOR_TEXT_DIM;
        } else {
            priceStr = "免费建造";
            priceColor = COLOR_TEXT_DIM;
        }
        guiGraphics.drawString(this.font, priceStr, x + 10, y + 63, priceColor, false);

        // 右侧小预览图
        renderMiniPreview(guiGraphics, x + CARD_WIDTH - 38, y + 6, t);

        // 收藏星星（右上角）
        boolean isFav = RoadFavorites.isFavorite(t.id());
        String star = isFav ? "★" : "☆";
        int starColor = isFav ? COLOR_GOLD : COLOR_TEXT_DIM;
        guiGraphics.drawString(this.font, star, x + CARD_WIDTH - 14, y + 3, starColor, false);
    }

    private void renderMiniPreview(GuiGraphics guiGraphics, int x, int y, RoadTemplate t) {
        int cellSize = 4;
        int previewW = Math.max(t.width(), 1) * cellSize;
        int previewH = Math.max(t.height(), 1) * cellSize;

        // 背景
        guiGraphics.fill(x - 1, y - 1, x + previewW + 1, y + previewH + 1, 0xFF0A1020);

        // 格子
        for (RoadTemplate.TemplateBlock tb : t.getAllBlocks()) {
            if (tb.state().isAir()) continue;
            if (tb.z() != 0) continue;
            if (tb.x() < 0 || tb.x() >= t.width() || tb.y() < 0 || tb.y() >= t.height()) continue;
            int drawY = y + (t.height() - 1 - tb.y()) * cellSize;
            int drawX = x + tb.x() * cellSize;
            int color = getBlockColor(tb.state());
            guiGraphics.fill(drawX, drawY, drawX + cellSize, drawY + cellSize, 0xFF000000 | color);
        }
    }

    private void renderEmptyPreview(GuiGraphics guiGraphics, int panelX, int startY, int panelW, int areaH) {
        int areaX = panelX + 10;
        int areaY = startY;
        int areaW = panelW - 20;

        // 预览背景
        guiGraphics.fill(areaX - 1, areaY - 1, areaX + areaW + 1, areaY + areaH + 1, COLOR_BORDER);
        guiGraphics.fill(areaX, areaY, areaX + areaW, areaY + areaH, 0xFF141E2E);

        String hint = Component.translatable("screen.simukraftextra.select_template").getString();
        guiGraphics.drawString(this.font, hint,
                areaX + areaW / 2 - this.font.width(hint) / 2, areaY + areaH / 2 - 4, COLOR_TEXT_DIM, false);
    }
    private void renderPreview(GuiGraphics guiGraphics, int panelX, int startY, int areaH, RoadTemplate t) {
        int previewLen = Math.min(10, Math.max(4, length));
        int panelW = PANEL_WIDTH;

        // 预览区域
        int areaX = panelX + 10;
        int areaY = startY;
        int areaW = panelW - 20;
        // 保存预览区范围用于拖拽检测
        previewAreaX = areaX;
        previewAreaY = areaY;
        previewAreaW = areaW;
        previewAreaH = areaH;

        // 标题（居中）
        String title = Component.translatable("screen.simukraftextra.selected_template", t.displayName()).getString();
        guiGraphics.drawString(this.font, title,
                panelX + panelW / 2 - this.font.width(title) / 2, areaY - 16, COLOR_TEXT, false);

        // 预览背景带边框
        guiGraphics.fill(areaX - 1, areaY - 1, areaX + areaW + 1, areaY + areaH + 1, COLOR_BORDER);
        guiGraphics.fill(areaX, areaY, areaX + areaW, areaY + areaH, 0xFF141E2E);

        // 生成道路方块
        Map<BlockPos, BlockState> blocks = RoadStretchService.generateBlocks(
                t, BlockPos.ZERO, Direction.SOUTH, previewLen);

        Minecraft mc = Minecraft.getInstance();
        BlockRenderDispatcher blockRenderer = mc.getBlockRenderer();

        // 计算所有方块的包围盒以居中
        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE;
        int minY = Integer.MAX_VALUE, maxY = Integer.MIN_VALUE;
        int minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE;
        for (BlockPos pos : blocks.keySet()) {
            if (pos.getX() < minX) minX = pos.getX();
            if (pos.getX() > maxX) maxX = pos.getX();
            if (pos.getY() < minY) minY = pos.getY();
            if (pos.getY() > maxY) maxY = pos.getY();
            if (pos.getZ() < minZ) minZ = pos.getZ();
            if (pos.getZ() > maxZ) maxZ = pos.getZ();
        }
        float midX = (minX + maxX) / 2.0F;
        float midY = (minY + maxY) / 2.0F;
        float midZ = (minZ + maxZ) / 2.0F;

        // 根据包围盒尺寸动态计算缩放 - 使用更保守的估算确保所有方块可见
        float sizeX = (maxX - minX) + 1.0F;
        float sizeY = (maxY - minY) + 1.0F;
        float sizeZ = (maxZ - minZ) + 1.0F;
        float maxDim = Math.max(Math.max(sizeX, sizeY), sizeZ);
        // 预留足够空间，考虑旋转后对角线放大
        float fitScaleX = (areaW * 0.65F) / Math.max(maxDim * 1.8F, 1.0F);
        float fitScaleY = (areaH * 0.65F) / Math.max(maxDim * 1.8F, 1.0F);
        float scale = Math.min(14.0F, Math.min(fitScaleX, fitScaleY));
        scale = Math.max(2.0F, scale);

        int centerX = areaX + areaW / 2;
        int centerY = areaY + areaH / 2;

        // 启用剪刀以限制在预览区域内
        guiGraphics.enableScissor(areaX, areaY, areaX + areaW, areaY + areaH);

        // 保存GL状态并启用深度测试
        com.mojang.blaze3d.systems.RenderSystem.enableDepthTest();
        com.mojang.blaze3d.systems.RenderSystem.depthFunc(org.lwjgl.opengl.GL11.GL_LEQUAL);

        // 使用游戏渲染缓冲源（支持实体/方块的多渲染层）
        net.minecraft.client.renderer.MultiBufferSource.BufferSource bufferSource = mc.renderBuffers().bufferSource();
        com.mojang.blaze3d.vertex.PoseStack poseStack = new com.mojang.blaze3d.vertex.PoseStack();

        // 设置整个场景的变换：先移到屏幕中心，再翻转Y，再做3D变换
        poseStack.pushPose();
        poseStack.translate(centerX, centerY, 0);
        // 翻转Y轴并缩放（GUI Y向下，3D Y向上）
        poseStack.scale(scale, -scale, scale);
        // 应用拖拽的旋转
        poseStack.mulPose(com.mojang.math.Axis.XP.rotationDegrees(rotX));
        poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(rotY));
        // 居中到方块群中心
        poseStack.translate(-midX, -midY, -midZ);

        for (BlockPos pos : blocks.keySet()) {
            BlockState state = blocks.get(pos);
            if (state.isAir()) continue;

            poseStack.pushPose();
            poseStack.translate(pos.getX(), pos.getY(), pos.getZ());

            blockRenderer.renderSingleBlock(state, poseStack, bufferSource,
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);

            poseStack.popPose();
        }

        poseStack.popPose();
        // 刷新所有渲染层（实体方块、半透明等）
        bufferSource.endBatch();

        // 恢复GUI的深度测试状态
        com.mojang.blaze3d.systems.RenderSystem.disableDepthTest();
        com.mojang.blaze3d.systems.RenderSystem.depthFunc(org.lwjgl.opengl.GL11.GL_ALWAYS);

        guiGraphics.disableScissor();

        // 信息行（居中）
        int infoY = areaY + areaH + 6;
        String sizeStr = Component.translatable("screen.simukraftextra.template_size", t.length(), t.width(), t.height()).getString();
        guiGraphics.drawString(this.font, sizeStr,
                panelX + panelW / 2 - this.font.width(sizeStr) / 2, infoY, COLOR_TEXT_SECONDARY, false);

    }

    private void renderIsoBlock(GuiGraphics g, int cx, int cy, int size, int color) {
        int r = (color >> 16) & 0xFF;
        int g2 = (color >> 8) & 0xFF;
        int b = color & 0xFF;
        int topColor = 0xFF000000 | (shade(r, 1.15) << 16) | (shade(g2, 1.15) << 8) | shade(b, 1.15);
        int leftColor = 0xFF000000 | (shade(r, 0.75) << 16) | (shade(g2, 0.75) << 8) | shade(b, 0.75);
        int rightColor = 0xFF000000 | (shade(r, 0.90) << 16) | (shade(g2, 0.90) << 8) | shade(b, 0.90);
        int h = size / 2;
        int w = size;
        fillDiamond(g, cx, cy - h, w, topColor);
        fillLeftFace(g, cx - w / 2, cy, w, h, leftColor);
        fillRightFace(g, cx, cy, w, h, rightColor);
    }

    private int shade(int v, double factor) {
        int r = (int) (v * factor);
        return Math.max(0, Math.min(255, r));
    }

    private void fillDiamond(GuiGraphics g, int cx, int cy, int w, int color) {
        int h = w / 2;
        for (int y = 0; y <= h; y++) {
            int dx = w * (h - y) / h;
            g.fill(cx - dx, cy + y, cx + dx, cy + y + 1, color);
            if (y != 0) {
                g.fill(cx - dx, cy - y, cx + dx, cy - y + 1, color);
            }
        }
    }

    private void fillLeftFace(GuiGraphics g, int x, int y, int w, int h, int color) {
        for (int i = 0; i < h; i++) {
            int dx = w * i / (2 * h);
            g.fill(x + w / 2 - dx, y + i, x + w / 2 + 1, y + i + 1, color);
        }
    }

    private void fillRightFace(GuiGraphics g, int x, int y, int w, int h, int color) {
        for (int i = 0; i < h; i++) {
            int dx = w * i / (2 * h);
            g.fill(x, y + i, x + w / 2 + dx + 1, y + i + 1, color);
        }
    }

    private int getBlockColor(BlockState state) {
        String name = state.getBlock().toString();
        if (name.contains("gravel")) return 0x8B7355;
        if (name.contains("dirt_path") || name.contains("grass_path")) return 0x8B7355;
        if (name.contains("plank") || name.contains("oak")) return 0xDAA520;
        if (name.contains("stone") && !name.contains("smooth")) return 0x909090;
        if (name.contains("smooth_stone")) return 0xB8B8B8;
        if (name.contains("stone_brick")) return 0x808080;
        if (name.contains("slab")) return 0xA0A0A0;
        if (name.contains("grass")) return 0x3CB371;
        if (name.contains("lantern")) return 0xFFD700;
        if (name.contains("fence")) return 0xCD853F;
        if (name.contains("wall")) return 0x707070;
        if (name.contains("concrete")) return 0x606060;
        if (name.contains("asphalt") || name.contains("black")) return 0x303030;
        return 0x666666;
    }
}
