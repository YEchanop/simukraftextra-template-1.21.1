package com.sim.u.kraft.road;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.io.File;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;

@OnlyIn(Dist.CLIENT)
public class RoadBlueprintExportScreen extends Screen {

    // 注意：所有面板背景必须 100% 不透明（alpha=FF），否则会透过面板看到后方 Minecraft 游戏场景/物品栏图标，造成"重叠"观感和点击误导
    private static final int ROOT_BG = 0xFF000000;
    private static final int PANEL_BG = 0xFF101010;
    private static final int BORDER = 0xFF999999;
    private static final int ACCENT = 0xFF4A90D9;
    private static final int TITLE = 0xFFFFFFFF;
    private static final int LABEL = 0xFFC0C0C0;
    private static final int VALUE = 0xFFFFFFFF;
    private static final int COUNT = 0xFFA0A0A0;
    private static final int HINT = 0xFF808080;
    private static final int MESSAGE_OK = 0xFF55FF55;
    private static final int MESSAGE_WARN = 0xFFFFD860;
    private static final int MESSAGE_ERROR = 0xFFFF6060;
    private static final int SELECT_COLOR = 0xFF305070;
    private static final int HOVER_COLOR = 0xB0505050;
    private static final int BTN_BG = 0xFF303030;
    private static final int BTN_BG_HOVER = 0xFF505050;
    private static final int BTN_BG_DISABLED = 0xFF202020;
    private static final int BTN_BORDER = 0xFF999999;
    private static final int BTN_TEXT = 0xFFE0E0E0;
    private static final int COLOR_RED = 0xFFFF6060;
    private static final int COLOR_WHITE = 0xFFFFFFFF;

    // 反射：访问 EditBox 内部字段（cursor/display/highlight）。不同映射下字段名不同，逐一尝试。
    private static final Field EF_DISPLAY;
    private static final Field EF_HIGHLIGHT;
    static {
        EF_DISPLAY = findEditField("displayPos", "displayPosition", "f_94136_", "d_94136_", "field_21359_g");
        EF_HIGHLIGHT = findEditField("highlightPos", "selectionPos", "selectionPosition", "f_94137_", "d_94137_", "field_21360_h");
        if (EF_DISPLAY != null) EF_DISPLAY.setAccessible(true);
        if (EF_HIGHLIGHT != null) EF_HIGHLIGHT.setAccessible(true);
    }
    private static Field findEditField(String... names) {
        for (String n : names) {
            try { return EditBox.class.getDeclaredField(n); } catch (NoSuchFieldException ignore) {}
        }
        return null;
    }
    private static int fieldInt(Field f, EditBox box, int def) {
        if (f == null || box == null) return def;
        try { return f.getInt(box); } catch (IllegalAccessException e) { return def; }
    }

    private static final int PAD = 10;
    private static final int GAP = 4;

    private static void drawPanel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, PANEL_BG);
        g.fill(x, y, x + w, y + 1, BORDER);
        g.fill(x, y + h - 1, x + w, y + h, BORDER);
        g.fill(x, y + 1, x + 1, y + h - 1, BORDER);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, BORDER);
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final List<RoadTemplate> allTemplates;
    private Set<String> selectedIds = new LinkedHashSet<>();
    private Set<String> expandedCategories = new LinkedHashSet<>();
    private String searchText = "";
    private RoadTemplate selected;
    private int leftScroll = 0;
    private int maxScroll = 0;
    private int rightScroll = 0;
    private int rightMaxScroll = 0;

    private boolean draggingLeftScrollbar = false;
    private boolean draggingRightScrollbar = false;
    private int scrollbarDragOffset = 0;

    private boolean creatingNew = false;

    // JSON validation state
    private boolean layersJsonValid = true;
    private boolean blocksJsonValid = true;
    private String layersJsonError = "";
    private String blocksJsonError = "";

    // Caches for performance (invalidated via cacheDirty)
    private Map<String, List<RoadTemplate>> groupedTemplatesCache;
    private List<RoadTemplate> filteredTemplatesCache;
    private List<RoadTemplate> visibleTemplatesCache;
    private boolean cacheDirty = true;
    private int cachedMaxScroll = -1;

    private final Set<String> collapsedSections = new HashSet<>();
    private static final String SECTION_BASIC = "basic";
    private static final String SECTION_PRICE = "price";
    private static final String SECTION_SIZE = "size";
    private static final String SECTION_STRUCT = "struct";
    private static final String SECTION_OFFSET = "offset";
    private static final String SECTION_LAYERS = "layers";
    private static final String SECTION_BLOCKS = "blocks";

    // UI elements - left panel
    private EditBox searchBox;
    private Button backBtn;
    private Button refreshBtn, openDirBtn;

    // UI elements - right panel (edit mode)
    private EditBox nameBox, authorBox, categoryBox, descBox, amountBox, versionBox;
    private EditBox widthBox, heightBox, lengthBox;
    private EditBox idBox, structureBox;
    private EditBox originXBox, originYBox, originZBox;
    private EditBox layersJsonBox, blocksJsonBox;

    // Buttons
    private Button selectAllBtn, invertBtn;
    private Button batchExportBtn;
    private Button saveBtn, cancelBtn;
    private Button undoBtn;
    private Button newTemplateBtn;
    private Button deleteBtn;
    private Button duplicateBtn;

    // Layout
    private int leftPanelX, leftPanelW;
    private int rightPanelX, rightPanelW;
    private int listTop, listBottom;
    private int rightTop, rightBottom;
    private int bottomBarY;
    private int bottomLeftEnd, bottomRightStart;  // 中间文字居中区间 [bottomLeftEnd, bottomRightStart]

    // Hitboxes
    private final List<int[]> categoryHeaderHitboxes = new ArrayList<>();
    private final List<int[]> templateRowHitboxes = new ArrayList<>();

    private MiniContextMenu activeContextMenu = null;

    private class MiniContextMenu {
        int x, y, width;
        List<String> items;
        Runnable[] actions;

        MiniContextMenu(int mx, int my, List<String> items, Runnable[] actions) {
            this.items = items;
            this.actions = actions;
            net.minecraft.client.gui.Font font = Minecraft.getInstance().font;
            this.width = 60;
            for (String item : items) this.width = Math.max(this.width, font.width(item) + 12);
            this.x = Math.max(0, Math.min(mx, Minecraft.getInstance().getWindow().getGuiScaledWidth() - width - 2));
            this.y = Math.max(0, Math.min(my, Minecraft.getInstance().getWindow().getGuiScaledHeight() - items.size() * 14 - 6));
        }

        int height() { return items.size() * 14 + 6; }

        void render(GuiGraphics g, int mouseX, int mouseY) {
            g.fill(x, y, x + width, y + height(), 0xF0101010);
            g.fill(x, y, x + width, y + 1, BORDER);
            g.fill(x, y + height() - 1, x + width, y + height(), BORDER);
            g.fill(x, y, x + 1, y + height(), BORDER);
            g.fill(x + width - 1, y, x + width, y + height(), BORDER);
            net.minecraft.client.gui.Font font = Minecraft.getInstance().font;
            for (int i = 0; i < items.size(); i++) {
                int rowY = y + 3 + i * 14;
                boolean hovered = mouseX >= x && mouseX < x + width && mouseY >= rowY && mouseY < rowY + 14;
                if (hovered) g.fill(x + 1, rowY, x + width - 1, rowY + 14, 0x40FFFFFF);
                g.drawString(font, items.get(i), x + 6, rowY + 3, BTN_TEXT, true);
            }
        }

        boolean handleClick(double mx, double my) {
            for (int i = 0; i < items.size(); i++) {
                int rowY = y + 3 + i * 14;
                if (mx >= x && mx < x + width && my >= rowY && my < rowY + 14) {
                    if (actions[i] != null) actions[i].run();
                    return true;
                }
            }
            return false;
        }

        boolean contains(double mx, double my) {
            return mx >= x && mx < x + width && my >= y && my < y + height();
        }
    }

    public RoadBlueprintExportScreen() {
        super(Component.translatable("screen.simukraftextra.road_blueprint_export"));
        this.allTemplates = new ArrayList<>(RoadTemplateManager.getAll());
        for (String cat : RoadTemplateManager.getCategories()) {
            expandedCategories.add(cat);
        }
    }

    public static void open() {
        Minecraft mc = Minecraft.getInstance();
        mc.setScreen(new RoadBlueprintExportScreen());
    }

    @Override
    protected void init() {
        rightPanelW = Math.max(200, (int)(this.width * 0.30f));
        rightPanelX = this.width - rightPanelW - 20;
        leftPanelX = 8;
        leftPanelW = rightPanelX - leftPanelX - 4;
        listTop = 64;
        listBottom = this.height - 44;
        rightTop = 80;
        rightBottom = this.height - 44;
        bottomBarY = this.height - 26;

        final int gap = 4;

        // ============= 底部栏布局：左组 4 个 + 中间文字 + 右组 8 个 =============
        int wBack    = Math.min(60, Math.max(44, this.font.width(Component.translatable("button.simukraftextra.back").getString())    + 10));
        int wUndo    = Math.min(52, Math.max(40, this.font.width("撤销") + 10));
        int wRefresh = Math.min(52, Math.max(38, this.font.width("刷新") + 10));
        int wOpenDir = Math.min(62, Math.max(52, this.font.width("打开目录") + 10));
        int wNewTpl  = Math.min(88, Math.max(72, this.font.width("+ 新建模板") + 12));
        int wDel     = Math.max(40, this.font.width("删除") + 12);
        int wDup     = Math.max(40, this.font.width("复制") + 12);
        int wSelAll  = Math.max(40, this.font.width("全选") + 12);
        int wInvert  = Math.max(40, this.font.width("反选") + 12);
        int wBatch   = Math.min(96, Math.max(76, this.font.width("批量导出 (0)") + 12));
        int wSave    = Math.min(68, Math.max(56, this.font.width("保存修改") + 12));
        int wCancel  = Math.min(68, Math.max(56, this.font.width("取消编辑") + 12));

        // 左组X
        int xBack     = 8;
        int xUndo     = xBack + wBack + gap;
        int xRefresh  = xUndo + wUndo + gap;
        int xOpenDir  = xRefresh + wRefresh + gap;
        int leftEnd   = xOpenDir + wOpenDir;
        int minTextSpace = 140;

        // 右组（从右往左倒排）
        int xCancel   = this.width - wCancel - gap;
        int xSave     = xCancel   - gap - wSave;
        int xBatch    = xSave     - gap - wBatch;
        int xInvert   = xBatch    - gap - wInvert;
        int xSelAll   = xInvert   - gap - wSelAll;
        int xDup      = xSelAll   - gap - wDup;
        int xDel      = xDup      - gap - wDel;
        int xNewTpl   = xDel      - gap - wNewTpl;
        int rightStart = xNewTpl;

        // 检查空间是否足够
        int totalGroupW = leftEnd + minTextSpace + (this.width - xNewTpl);
        int availableForAll = this.width - gap;
        if (totalGroupW > availableForAll) {
            int minWBack    = this.font.width(Component.translatable("button.simukraftextra.back").getString())    + 4;
            int minWUndo    = this.font.width("撤销") + 4;
            int minWRefresh = this.font.width("刷新") + 4;
            int minWOpenDir = this.font.width("打开目录") + 4;
            int minWNewTpl  = this.font.width("+ 新建") + 4;
            int minWDel     = this.font.width("删除") + 4;
            int minWDup     = this.font.width("复制") + 4;
            int minWSelAll  = this.font.width("全选") + 4;
            int minWInvert  = this.font.width("反选") + 4;
            int minWBatch   = this.font.width("批量导出") + 4;
            int minWSave    = this.font.width("保存") + 4;
            int minWCancel  = this.font.width("取消") + 4;

            int leftIdealSum = wBack + wUndo + wRefresh + wOpenDir;
            int rightIdealSum = wNewTpl + wDel + wDup + wSelAll + wInvert + wBatch + wSave + wCancel;
            int leftMinSum = minWBack + minWUndo + minWRefresh + minWOpenDir;
            int rightMinSum = minWNewTpl + minWDel + minWDup + minWSelAll + minWInvert + minWBatch + minWSave + minWCancel;
            int want = this.width;
            float scale;
            if (leftMinSum + rightMinSum + gap * (3 + 7) + minTextSpace + 8 >= want) {
                scale = (float) (want - (gap * 10 + minTextSpace + 8)) / (float) (leftMinSum + rightMinSum);
                wBack = Math.max(24, (int) (minWBack * scale));
                wUndo = Math.max(28, (int) (minWUndo * scale));
                wRefresh = Math.max(24, (int) (minWRefresh * scale));
                wOpenDir = Math.max(32, (int) (minWOpenDir * scale));
                wNewTpl = Math.max(32, (int) (minWNewTpl * scale));
                wDel = Math.max(24, (int) (minWDel * scale));
                wDup = Math.max(24, (int) (minWDup * scale));
                wSelAll = Math.max(24, (int) (minWSelAll * scale));
                wInvert = Math.max(24, (int) (minWInvert * scale));
                wBatch = Math.max(40, (int) (minWBatch * scale));
                wSave = Math.max(28, (int) (minWSave * scale));
                wCancel = Math.max(28, (int) (minWCancel * scale));
            } else {
                scale = (float) (want - (gap * 10 + minTextSpace + 8)) / (float) (leftIdealSum + rightIdealSum);
                wBack = (int) (wBack * scale);
                wUndo = (int) (wUndo * scale);
                wRefresh = (int) (wRefresh * scale);
                wOpenDir = (int) (wOpenDir * scale);
                wNewTpl = (int) (wNewTpl * scale);
                wDel = (int) (wDel * scale);
                wDup = (int) (wDup * scale);
                wSelAll = (int) (wSelAll * scale);
                wInvert = (int) (wInvert * scale);
                wBatch = (int) (wBatch * scale);
                wSave = (int) (wSave * scale);
                wCancel = (int) (wCancel * scale);
            }
            // 重新计算X
            xBack = 8;
            xUndo = xBack + wBack + gap;
            xRefresh = xUndo + wUndo + gap;
            xOpenDir = xRefresh + wRefresh + gap;
            leftEnd = xOpenDir + wOpenDir;

            xCancel   = this.width - wCancel - gap;
            xSave     = xCancel   - gap - wSave;
            xBatch    = xSave     - gap - wBatch;
            xInvert   = xBatch    - gap - wInvert;
            xSelAll   = xInvert   - gap - wSelAll;
            xDup      = xSelAll   - gap - wDup;
            xDel      = xDup      - gap - wDel;
            xNewTpl   = xDel      - gap - wNewTpl;
            rightStart = xNewTpl;
        }
        // 所有按钮都在底部栏一行
        int yBottomOps = bottomBarY;

        backBtn = Button.builder(Component.translatable("button.simukraftextra.back"),
                btn -> onClose())
                .bounds(xBack, bottomBarY, wBack, 20)
                .build();
        addRenderableWidget(backBtn);

        undoBtn = Button.builder(Component.literal("撤销"),
                btn -> com.sim.u.kraft.road.network.RoadUndoPacket.send())
                .bounds(xUndo, bottomBarY, wUndo, 20)
                .build();
        undoBtn.active = false;
        addRenderableWidget(undoBtn);

        searchBox = new EditBox(this.font, leftPanelX + 8, 44, leftPanelW - 16, 16,
                Component.literal("搜索模板..."));
        searchBox.setMaxLength(64);
        addRenderableWidget(searchBox);

        initEditBoxes();

        refreshBtn = Button.builder(Component.literal("刷新"),
                btn -> {
                    RoadTemplateManager.reload();
                    allTemplates.clear();
                    allTemplates.addAll(RoadTemplateManager.getAll());
                    cacheDirty = true;
                    leftScroll = 0;
                })
                .bounds(xRefresh, bottomBarY, wRefresh, 20)
                .build();
        openDirBtn = Button.builder(Component.literal("打开目录"),
                btn -> openTemplateDirectory())
                .bounds(xOpenDir, bottomBarY, wOpenDir, 20)
                .build();
        addRenderableWidget(refreshBtn);
        addRenderableWidget(openDirBtn);

        newTemplateBtn = Button.builder(Component.literal("+ 新建模板"),
                btn -> startNewTemplate())
                .bounds(xNewTpl, yBottomOps, wNewTpl, 20)
                .build();
        addRenderableWidget(newTemplateBtn);

        deleteBtn = Button.builder(Component.literal("删除"),
                btn -> deleteSelectedTemplates())
                .bounds(xDel, yBottomOps, wDel, 20)
                .build();
        deleteBtn.active = false;
        addRenderableWidget(deleteBtn);

        duplicateBtn = Button.builder(Component.literal("复制"),
                btn -> duplicateSelectedTemplate())
                .bounds(xDup, yBottomOps, wDup, 20)
                .build();
        duplicateBtn.active = false;
        addRenderableWidget(duplicateBtn);

        selectAllBtn = Button.builder(Component.literal("全选"),
                btn -> {
                    for (RoadTemplate t : getVisibleTemplates()) selectedIds.add(t.id());
                })
                .bounds(xSelAll, yBottomOps, wSelAll, 20)
                .build();
        invertBtn = Button.builder(Component.literal("反选"),
                btn -> {
                    Set<String> newSel = new LinkedHashSet<>();
                    for (RoadTemplate t : getVisibleTemplates()) {
                        if (!selectedIds.contains(t.id())) newSel.add(t.id());
                    }
                    Set<String> filteredIds = getVisibleTemplates().stream().map(RoadTemplate::id).collect(Collectors.toSet());
                    selectedIds.removeIf(id -> filteredIds.contains(id));
                    selectedIds.addAll(newSel);
                })
                .bounds(xInvert, yBottomOps, wInvert, 20)
                .build();
        addRenderableWidget(selectAllBtn);
        addRenderableWidget(invertBtn);

        batchExportBtn = Button.builder(Component.literal("批量导出 (0)"),
                btn -> doBatchExport())
                .bounds(xBatch, bottomBarY, wBatch, 20)
                .build();
        batchExportBtn.active = false;
        addRenderableWidget(batchExportBtn);

        saveBtn = Button.builder(Component.literal("保存修改"),
                btn -> saveEditedTemplate())
                .bounds(xSave, bottomBarY, wSave, 20)
                .build();
        saveBtn.active = false;
        addRenderableWidget(saveBtn);

        cancelBtn = Button.builder(Component.literal("取消编辑"),
                btn -> {
                    setEditBoxesActive(false);
                    creatingNew = false;
                    selected = null;
                    saveBtn.active = false;
                    cancelBtn.active = false;
                    deleteBtn.active = false;
                    duplicateBtn.active = false;
                    rightScroll = 0;
                })
                .bounds(xCancel, bottomBarY, wCancel, 20)
                .build();
        cancelBtn.active = false;
        addRenderableWidget(cancelBtn);

        bottomLeftEnd = leftEnd;
        bottomRightStart = rightStart;
    }

    private void initEditBoxes() {
        int rpX = rightPanelX + 12;
        int rpW = rightPanelW - 24;
        int fieldX = rpX + 72;
        int fieldW = rpW - 76;

        idBox = makeBox(fieldX, 96, fieldW);
        nameBox = makeBox(fieldX, 116, fieldW);
        authorBox = makeBox(fieldX, 136, fieldW);
        categoryBox = makeBox(fieldX, 156, fieldW);
        descBox = makeBox(fieldX, 176, fieldW);
        amountBox = makeBox(fieldX, 234, fieldW / 2 - 2);
        versionBox = makeBox(fieldX + fieldW / 2 + 2, 234, fieldW / 2 - 2);

        int thirdW = (fieldW - 8) / 3;
        widthBox = makeBox(fieldX, 282, thirdW);
        heightBox = makeBox(fieldX + thirdW + 4, 282, thirdW);
        lengthBox = makeBox(fieldX + 2 * thirdW + 8, 282, thirdW);

        structureBox = makeBox(fieldX, 320, fieldW);

        int offW = (fieldW - 8) / 3;
        originXBox = makeBox(fieldX, 358, offW);
        originYBox = makeBox(fieldX + offW + 4, 358, offW);
        originZBox = makeBox(fieldX + 2 * offW + 8, 358, offW);

        layersJsonBox = makeBox(fieldX, 396, fieldW);
        layersJsonBox.setMaxLength(4000);
        layersJsonBox.setResponder(text -> validateLayersJson(text));
        blocksJsonBox = makeBox(fieldX, 436, fieldW);
        blocksJsonBox.setMaxLength(4000);
        blocksJsonBox.setResponder(text -> validateBlocksJson(text));

        EditBox[] all = {idBox, nameBox, authorBox, categoryBox, descBox, amountBox, versionBox,
                widthBox, heightBox, lengthBox, structureBox, originXBox, originYBox, originZBox,
                layersJsonBox, blocksJsonBox};
        for (EditBox b : all) {
            b.setEditable(false);
            addRenderableWidget(b);
        }
    }

    private EditBox makeBox(int x, int y, int w) {
        EditBox box = new EditBox(this.font, x, y, w, 16, Component.literal(""));
        box.setMaxLength(512);
        return box;
    }

    private void updateEditBoxPositions() {
        updateEditBoxPositions(0);
    }

    private void updateEditBoxPositions(int scrollY) {
        int rpX = rightPanelX + 12;
        int rpW = rightPanelW - 24;
        int fieldX = rpX + 72;
        int fieldW = rpW - 76;

        int y = (rightTop + 2) - scrollY;

        // Section 1: 基本信息
        y += 20;
        idBox.setPosition(fieldX, y);        idBox.setWidth(fieldW);
        nameBox.setPosition(fieldX, y + 20);  nameBox.setWidth(fieldW);
        authorBox.setPosition(fieldX, y + 40);authorBox.setWidth(fieldW);
        categoryBox.setPosition(fieldX, y + 60);categoryBox.setWidth(fieldW);
        descBox.setPosition(fieldX, y + 80);  descBox.setWidth(fieldW);
        y += 116;

        // Section 2: 价格与版本
        y += 20;
        int halfW = fieldW / 2 - 2;
        amountBox.setPosition(fieldX, y);                   amountBox.setWidth(halfW);
        versionBox.setPosition(fieldX + fieldW / 2 + 2, y); versionBox.setWidth(halfW);
        y += 28;

        // Section 3: 尺寸
        y += 20;
        int thirdW = (fieldW - 8) / 3;
        widthBox.setPosition(fieldX, y);                   widthBox.setWidth(thirdW);
        heightBox.setPosition(fieldX + thirdW + 4, y);     heightBox.setWidth(thirdW);
        lengthBox.setPosition(fieldX + 2 * thirdW + 8, y); lengthBox.setWidth(thirdW);
        y += 28;

        // Section 4: 结构文件
        y += 20;
        structureBox.setPosition(fieldX, y); structureBox.setWidth(fieldW);
        y += 48;

        // Section 5: 原点偏移
        y += 20;
        int offW = (fieldW - 8) / 3;
        originXBox.setPosition(fieldX, y);                   originXBox.setWidth(offW);
        originYBox.setPosition(fieldX + offW + 4, y);        originYBox.setWidth(offW);
        originZBox.setPosition(fieldX + 2 * offW + 8, y);    originZBox.setWidth(offW);
        y += 48;

        // Section 6: Layers JSON
        y += 20;
        layersJsonBox.setPosition(fieldX, y + 14); layersJsonBox.setWidth(fieldW);
        y += 62;

        // Section 7: Blocks JSON
        y += 20;
        blocksJsonBox.setPosition(fieldX, y + 14); blocksJsonBox.setWidth(fieldW);
    }

    private void setEditBoxesActive(boolean active) {
        EditBox[] all = {idBox, nameBox, authorBox, categoryBox, descBox, amountBox, versionBox,
                widthBox, heightBox, lengthBox, structureBox, originXBox, originYBox, originZBox,
                layersJsonBox, blocksJsonBox};
        for (EditBox b : all) {
            b.setEditable(active);
            if (!active) b.setValue("");
        }
    }

    private String layersToJson(List<List<net.minecraft.world.level.block.state.BlockState>> layers) {
        if (layers == null || layers.isEmpty()) return "";
        StringBuilder sb = new StringBuilder("[");
        for (int y = 0; y < layers.size(); y++) {
            if (y > 0) sb.append(",");
            sb.append("[");
            List<net.minecraft.world.level.block.state.BlockState> layer = layers.get(y);
            for (int x = 0; x < layer.size(); x++) {
                if (x > 0) sb.append(",");
                sb.append("\"").append(layer.get(x).getBlock().builtInRegistryHolder().key().location()).append("\"");
            }
            sb.append("]");
        }
        sb.append("]");
        return sb.toString();
    }

    private String blocksToJson(List<RoadTemplate.TemplateBlock> blocks) {
        if (blocks == null || blocks.isEmpty()) return "";
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < blocks.size(); i++) {
            if (i > 0) sb.append(",");
            RoadTemplate.TemplateBlock tb = blocks.get(i);
            sb.append("{\"x\":").append(tb.x()).append(",\"y\":").append(tb.y())
                    .append(",\"z\":").append(tb.z());
            if (tb.period() > 1) sb.append(",\"period\":").append(tb.period());
            sb.append(",\"block\":\"").append(tb.state().getBlock().builtInRegistryHolder().key().location())
                    .append("\"}");
        }
        sb.append("]");
        return sb.toString();
    }

    private List<List<net.minecraft.world.level.block.state.BlockState>> parseLayersJson(String json) {
        try {
            com.google.gson.JsonParser parser = new com.google.gson.JsonParser();
            com.google.gson.JsonElement elem = parser.parse(json);
            if (!elem.isJsonArray()) return null;

            List<List<net.minecraft.world.level.block.state.BlockState>> result = new ArrayList<>();
            for (com.google.gson.JsonElement rowElem : elem.getAsJsonArray()) {
                if (!rowElem.isJsonArray()) return null;
                List<net.minecraft.world.level.block.state.BlockState> row = new ArrayList<>();
                for (com.google.gson.JsonElement cellElem : rowElem.getAsJsonArray()) {
                    String blockId = cellElem.getAsString();
                    net.minecraft.resources.ResourceLocation rl = net.minecraft.resources.ResourceLocation.parse(blockId);
                    net.minecraft.world.level.block.state.BlockState state = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getOptional(rl)
                            .map(b -> b.defaultBlockState())
                            .orElse(net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
                    row.add(state);
                }
                result.add(row);
            }
            return result;
        } catch (Exception e) {
            return null;
        }
    }

    private List<RoadTemplate.TemplateBlock> parseBlocksJson(String json) {
        try {
            com.google.gson.JsonParser parser = new com.google.gson.JsonParser();
            com.google.gson.JsonElement elem = parser.parse(json);
            if (!elem.isJsonArray()) return null;

            List<RoadTemplate.TemplateBlock> result = new ArrayList<>();
            for (com.google.gson.JsonElement blockElem : elem.getAsJsonArray()) {
                if (!blockElem.isJsonObject()) return null;
                com.google.gson.JsonObject obj = blockElem.getAsJsonObject();

                int x = obj.has("x") ? obj.get("x").getAsInt() : 0;
                int y = obj.has("y") ? obj.get("y").getAsInt() : 0;
                int z = obj.has("z") ? obj.get("z").getAsInt() : 0;
                int period = obj.has("period") ? obj.get("period").getAsInt() : 1;
                String blockId = obj.has("block") ? obj.get("block").getAsString() : "minecraft:stone";

                net.minecraft.resources.ResourceLocation rl = net.minecraft.resources.ResourceLocation.parse(blockId);
                net.minecraft.world.level.block.state.BlockState state = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getOptional(rl)
                        .map(b -> b.defaultBlockState())
                        .orElse(net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());

                result.add(new RoadTemplate.TemplateBlock(x, y, z, period, state));
            }
            return result;
        } catch (Exception e) {
            return null;
        }
    }

    private void validateLayersJson(String text) {
        if (text.trim().isEmpty()) {
            layersJsonValid = true;
            layersJsonError = "";
            return;
        }
        try {
            List<List<net.minecraft.world.level.block.state.BlockState>> result = parseLayersJson(text);
            if (result == null) {
                layersJsonValid = false;
                layersJsonError = "格式错误: 需为数组格式";
            } else {
                layersJsonValid = true;
                layersJsonError = "";
            }
        } catch (Exception e) {
            layersJsonValid = false;
            layersJsonError = "解析错误: " + e.getMessage();
        }
    }

    private void validateBlocksJson(String text) {
        if (text.trim().isEmpty()) {
            blocksJsonValid = true;
            blocksJsonError = "";
            return;
        }
        try {
            List<RoadTemplate.TemplateBlock> result = parseBlocksJson(text);
            if (result == null) {
                blocksJsonValid = false;
                blocksJsonError = "格式错误: 需为数组格式";
            } else {
                blocksJsonValid = true;
                blocksJsonError = "";
            }
        } catch (Exception e) {
            blocksJsonValid = false;
            blocksJsonError = "解析错误: " + e.getMessage();
        }
    }

    private void loadEditBoxes(RoadTemplate t) {
        selected = t;
        creatingNew = false;
        setEditBoxesActive(true);
        idBox.setValue(t.id());
        nameBox.setValue(t.displayName());
        authorBox.setValue(t.author() != null ? t.author() : "");
        categoryBox.setValue(t.category());
        descBox.setValue(t.description() != null ? t.description() : "");
        amountBox.setValue(t.amount() > 0 ? String.format("%.1f", t.amount()) : "");
        versionBox.setValue(String.valueOf(t.version()));
        widthBox.setValue(String.valueOf(t.width()));
        heightBox.setValue(String.valueOf(t.height()));
        lengthBox.setValue(String.valueOf(t.length()));
        structureBox.setValue(t.structureFile() != null ? t.structureFile() : "");
        originXBox.setValue(String.valueOf(t.originOffset().getX()));
        originYBox.setValue(String.valueOf(t.originOffset().getY()));
        originZBox.setValue(String.valueOf(t.originOffset().getZ()));
        layersJsonBox.setValue(layersToJson(t.layers()));
        blocksJsonBox.setValue(blocksToJson(t.blocks()));
        layersJsonValid = true;
        layersJsonError = "";
        blocksJsonValid = true;
        blocksJsonError = "";
        saveBtn.active = true;
        cancelBtn.active = true;
        deleteBtn.active = true;
        duplicateBtn.active = true;
        rightScroll = 0;
    }

    private void startNewTemplate() {
        creatingNew = true;
        selected = null;
        setEditBoxesActive(true);
        idBox.setValue("");
        nameBox.setValue("");
        authorBox.setValue("");
        categoryBox.setValue("custom");
        descBox.setValue("");
        amountBox.setValue("");
        versionBox.setValue("1");
        widthBox.setValue("1");
        heightBox.setValue("1");
        lengthBox.setValue("1");
        structureBox.setValue("");
        originXBox.setValue("0");
        originYBox.setValue("0");
        originZBox.setValue("0");
        layersJsonBox.setValue("");
        blocksJsonBox.setValue("");
        layersJsonValid = true;
        layersJsonError = "";
        blocksJsonValid = true;
        blocksJsonError = "";
        saveBtn.active = true;
        cancelBtn.active = true;
        deleteBtn.active = false;
        duplicateBtn.active = false;
        rightScroll = 0;
        idBox.setFocused(true);
        cacheDirty = true;
    }

    private void duplicateSelectedTemplate() {
        RoadTemplate source = selected;
        if (source == null) return;
        creatingNew = true;
        selected = null;
        setEditBoxesActive(true);
        idBox.setValue("");
        nameBox.setValue(source.displayName() + "_copy");
        authorBox.setValue(source.author() != null ? source.author() : "");
        categoryBox.setValue(source.category());
        descBox.setValue(source.description() != null ? source.description() : "");
        amountBox.setValue(source.amount() > 0 ? String.format("%.1f", source.amount()) : "");
        versionBox.setValue("1");
        widthBox.setValue(String.valueOf(source.width()));
        heightBox.setValue(String.valueOf(source.height()));
        lengthBox.setValue(String.valueOf(source.length()));
        structureBox.setValue(source.structureFile() != null ? source.structureFile() : "");
        originXBox.setValue(String.valueOf(source.originOffset().getX()));
        originYBox.setValue(String.valueOf(source.originOffset().getY()));
        originZBox.setValue(String.valueOf(source.originOffset().getZ()));
        layersJsonBox.setValue(layersToJson(source.layers()));
        blocksJsonBox.setValue(blocksToJson(source.blocks()));
        layersJsonValid = true;
        layersJsonError = "";
        blocksJsonValid = true;
        blocksJsonError = "";
        saveBtn.active = true;
        cancelBtn.active = true;
        deleteBtn.active = false;
        duplicateBtn.active = false;
        rightScroll = 0;
        idBox.setFocused(true);
    }

    private void deleteSelectedTemplates() {
        if (selected == null) return;
        Path dir = RoadTemplateManager.getTemplateDirPath();
        try {
            File jsonFile = dir.resolve(selected.id() + ".json").toFile();
            File nbtFile = dir.resolve(selected.id() + ".nbt").toFile();
            if (jsonFile.exists()) jsonFile.delete();
            if (nbtFile.exists()) nbtFile.delete();
            selectedIds.remove(selected.id());
            RoadTemplateManager.reload();
            allTemplates.clear();
            allTemplates.addAll(RoadTemplateManager.getAll());
            cacheDirty = true;
            setEditBoxesActive(false);
            selected = null;
            saveBtn.active = false;
            cancelBtn.active = false;
            deleteBtn.active = false;
            duplicateBtn.active = false;
            Minecraft.getInstance().gui.getChat().addMessage(
                    Component.literal("已删除模板: " + selected.id()));
        } catch (Exception e) {
            Minecraft.getInstance().gui.getChat().addMessage(
                    Component.literal("删除失败: " + e.getMessage()));
        }
    }

    private List<RoadTemplate> getFilteredTemplates() {
        if (cacheDirty || filteredTemplatesCache == null) {
            String query = searchText.toLowerCase().trim();
            filteredTemplatesCache = allTemplates.stream()
                    .filter(t -> {
                        if (query.isEmpty()) return true;
                        return t.displayName().toLowerCase().contains(query)
                                || t.id().toLowerCase().contains(query)
                                || (t.author() != null && t.author().toLowerCase().contains(query));
                    })
                    .collect(Collectors.toList());
        }
        return filteredTemplatesCache;
    }

    private Map<String, List<RoadTemplate>> getGroupedTemplates() {
        if (cacheDirty || groupedTemplatesCache == null) {
            groupedTemplatesCache = getFilteredTemplates().stream()
                    .collect(Collectors.groupingBy(RoadTemplate::category, LinkedHashMap::new, Collectors.toList()));
        }
        return groupedTemplatesCache;
    }

    private List<RoadTemplate> getVisibleTemplates() {
        if (cacheDirty || visibleTemplatesCache == null) {
            String query = searchText.toLowerCase().trim();
            visibleTemplatesCache = allTemplates.stream()
                    .filter(t -> {
                        if (!expandedCategories.contains(t.category())) {
                            return false;
                        }
                        if (query.isEmpty()) return true;
                        return t.displayName().toLowerCase().contains(query)
                                || t.id().toLowerCase().contains(query)
                                || (t.author() != null && t.author().toLowerCase().contains(query));
                    })
                    .collect(Collectors.toList());
        }
        return visibleTemplatesCache;
    }

    private int calculateMaxScroll() {
        if (!cacheDirty && cachedMaxScroll >= 0) return cachedMaxScroll;
        int listX = leftPanelX + 4;
        int listW = leftPanelW - 8;
        int visibleH = listBottom - listTop - 8;

        Map<String, List<RoadTemplate>> grouped = getGroupedTemplates();
        int contentH = 0;
        for (Map.Entry<String, List<RoadTemplate>> entry : grouped.entrySet()) {
            contentH += 18;
            if (expandedCategories.contains(entry.getKey())) {
                contentH += entry.getValue().size() * 14;
            }
            contentH += 2;
        }
        contentH += 8;

        cachedMaxScroll = Math.max(0, contentH - visibleH);
        return cachedMaxScroll;
    }

    private int calculateRightMaxScroll() {
        int contentBottom = 390;
        int visibleBottom = rightBottom - 6;
        return Math.max(0, contentBottom - visibleBottom);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g, mouseX, mouseY, partialTick);

        if (!searchBox.getValue().equals(searchText)) {
            searchText = searchBox.getValue();
            cacheDirty = true;
            leftScroll = 0;
        }

        maxScroll = calculateMaxScroll();
        if (leftScroll > maxScroll) leftScroll = maxScroll;
        if (leftScroll < 0) leftScroll = 0;
        // 注意：rightMaxScroll / rightScroll 每帧由 renderRightEditor 末尾根据实际内容高度计算 + clamp，不能在此清零

        g.fill(0, 0, this.width, 36, ROOT_BG);
        g.fill(0, 36, this.width, 37, BORDER);

        g.drawString(this.font, "道路模板管理器", 12, 12, TITLE, false);
        String subtitle = "共 " + allTemplates.size() + " 个 | 已选 " + selectedIds.size() + " 个";
        g.drawString(this.font, subtitle, this.width - 12 - this.font.width(subtitle), 16, LABEL, false);

        drawPanel(g, leftPanelX, 40, leftPanelW, this.height - 80);

        drawPanel(g, rightPanelX, 40, this.width - 8 - rightPanelX, this.height - 80);

        g.drawString(this.font, "搜索:", leftPanelX + 8, 28, LABEL, false);

        searchBox.render(g, mouseX, mouseY, partialTick);

        g.drawString(this.font, creatingNew ? "新建模板" : "模板详情 / 编辑器", rightPanelX + 12, 52, TITLE, false);
        g.fill(rightPanelX + 12, 70, rightPanelX + rightPanelW - 12, 71, BORDER);

        categoryHeaderHitboxes.clear();
        templateRowHitboxes.clear();

        renderLeftList(g, mouseX, mouseY);
        renderRightEditor(g);

        drawPanel(g, 0, this.height - 40, this.width, 14);

        String status = getVisibleTemplates().size() + " 个模板 | 已选 " + selectedIds.size();
        int statusW = this.font.width(status);
        int availableW = Math.max(0, bottomRightStart - bottomLeftEnd - 8);
        int statusX = bottomLeftEnd + 4;
        if (availableW > statusW) {
            statusX = bottomLeftEnd + 4 + (availableW - statusW) / 2;
        }
        g.drawString(this.font, status, statusX, this.height - 32, LABEL, false);

        batchExportBtn.setMessage(Component.literal("批量导出 (" + selectedIds.size() + ")"));
        batchExportBtn.active = !selectedIds.isEmpty();

        renderScrollbar(g);
        renderRightScrollbar(g);

        backBtn.render(g, mouseX, mouseY, partialTick);
        refreshBtn.render(g, mouseX, mouseY, partialTick);
        openDirBtn.render(g, mouseX, mouseY, partialTick);
        newTemplateBtn.render(g, mouseX, mouseY, partialTick);
        deleteBtn.render(g, mouseX, mouseY, partialTick);
        duplicateBtn.render(g, mouseX, mouseY, partialTick);
        selectAllBtn.render(g, mouseX, mouseY, partialTick);
        invertBtn.render(g, mouseX, mouseY, partialTick);
        batchExportBtn.render(g, mouseX, mouseY, partialTick);
        saveBtn.render(g, mouseX, mouseY, partialTick);
        cancelBtn.render(g, mouseX, mouseY, partialTick);

        if (activeContextMenu != null) {
            activeContextMenu.render(g, mouseX, mouseY);
        }

        cacheDirty = false;
    }

    private void renderScrollbar(GuiGraphics g) {
        if (maxScroll <= 0) return;

        int sbX = leftPanelX + leftPanelW - 4;
        int sbTop = listTop + 4;
        int sbBot = listBottom - 4;
        int sbH = sbBot - sbTop;

        g.fill(sbX, sbTop, sbX + 3, sbBot, PANEL_BG);
        g.fill(sbX, sbTop, sbX + 1, sbBot, BORDER);
        g.fill(sbX + 2, sbTop, sbX + 3, sbBot, BORDER);

        int contentH = sbH + maxScroll;
        int thumbH = Math.max(8, (int) ((float) sbH / contentH * sbH));
        int thumbY = sbTop + (int) ((float) leftScroll / maxScroll * (sbH - thumbH));

        int thumbColor = draggingLeftScrollbar ? COLOR_WHITE : ACCENT;
        int thumbBorderColor = draggingLeftScrollbar ? ACCENT : ACCENT;
        g.fill(sbX, thumbY, sbX + 3, thumbY + thumbH, thumbColor);
        g.fill(sbX, thumbY, sbX + 1, thumbY + thumbH, thumbBorderColor);

        int hotX = leftPanelX + leftPanelW - 8;
        g.fill(hotX, sbTop, hotX + 1, sbBot, draggingLeftScrollbar ? ACCENT : PANEL_BG);
    }

    private void renderRightScrollbar(GuiGraphics g) {
        if (rightMaxScroll <= 0) return;

        int sbX = rightPanelX + rightPanelW - 4;
        int sbTop = rightTop + 4;
        int sbBot = rightBottom - 4;
        int sbH = sbBot - sbTop;

        g.fill(sbX, sbTop, sbX + 3, sbBot, PANEL_BG);
        g.fill(sbX, sbTop, sbX + 1, sbBot, BORDER);
        g.fill(sbX + 2, sbTop, sbX + 3, sbBot, BORDER);

        int contentH = sbH + rightMaxScroll;
        int thumbH = Math.max(8, (int) ((float) sbH / contentH * sbH));
        int thumbY = sbTop + (int) ((float) rightScroll / rightMaxScroll * (sbH - thumbH));

        int thumbColor = draggingRightScrollbar ? COLOR_WHITE : ACCENT;
        int thumbBorderColor = draggingRightScrollbar ? ACCENT : ACCENT;
        g.fill(sbX, thumbY, sbX + 3, thumbY + thumbH, thumbColor);
        g.fill(sbX, thumbY, sbX + 1, thumbY + thumbH, thumbBorderColor);

        int hotX = rightPanelX + rightPanelW - 8;
        g.fill(hotX, sbTop, hotX + 1, sbBot, draggingRightScrollbar ? ACCENT : PANEL_BG);
    }

    private void renderLeftList(GuiGraphics g, int mouseX, int mouseY) {
        int listX = leftPanelX + 4;
        int listW = leftPanelW - 8;
        int contentTop = listTop;
        int contentBottom = listBottom;

        g.fill(listX, contentTop, listX + listW, contentBottom, PANEL_BG);

        Map<String, List<RoadTemplate>> grouped = getGroupedTemplates();

        int y = contentTop + 4 - leftScroll;

        g.enableScissor(listX, contentTop, listX + listW, contentBottom);

        for (Map.Entry<String, List<RoadTemplate>> entry : grouped.entrySet()) {
            String cat = entry.getKey();
            List<RoadTemplate> templates = entry.getValue();
            boolean expanded = expandedCategories.contains(cat);

            int headerH = 18;
            int headerY = y;

            if (headerY + headerH >= contentTop && headerY <= contentBottom) {
                boolean headerHover = mouseX >= listX && mouseX <= listX + listW &&
                        mouseY >= headerY && mouseY <= headerY + headerH;
                g.fill(listX, headerY, listX + listW, headerY + headerH, headerHover ? HOVER_COLOR : PANEL_BG);

                g.drawString(this.font, expanded ? "▼" : "▶", listX + 6, headerY + 4, LABEL, false);
                String catName = Component.translatable("screen.simukraftextra.road_category." + cat).getString();
                g.drawString(this.font, catName + " (" + templates.size() + ")", listX + 18, headerY + 4, TITLE, false);
            }

            categoryHeaderHitboxes.add(new int[]{listX, headerY, listW, headerH, expanded ? 1 : 0});

            y += headerH;

            if (expanded) {
                for (RoadTemplate t : templates) {
                    int rowH = 14;
                    int rowY = y;

                    if (rowY + rowH >= contentTop && rowY <= contentBottom) {
                        boolean isSelected = selectedIds.contains(t.id());
                        boolean hovered = mouseX >= listX + 10 && mouseX <= listX + listW - 4 &&
                                mouseY >= rowY && mouseY <= rowY + rowH;

                        int rowBg = isSelected ? SELECT_COLOR : (hovered ? HOVER_COLOR : PANEL_BG);
                        g.fill(listX + 2, rowY, listX + listW - 2, rowY + rowH, rowBg);

                        if (isSelected) {
                            g.fill(listX + 2, rowY, listX + 3, rowY + rowH, ACCENT);
                        }

                        int cbX = listX + 10;
                        int cbY = rowY + 2;
                        int cbSize = 10;
                        g.fill(cbX, cbY, cbX + cbSize, cbY + cbSize, PANEL_BG);
                        g.fill(cbX, cbY, cbX + cbSize, cbY + 1, BORDER);
                        g.fill(cbX, cbY + cbSize - 1, cbX + cbSize, cbY + cbSize, BORDER);
                        g.fill(cbX, cbY, cbX + 1, cbY + cbSize, BORDER);
                        g.fill(cbX + cbSize - 1, cbY, cbX + cbSize, cbY + cbSize, BORDER);
                        if (isSelected) {
                            g.fill(cbX + 2, cbY + 2, cbX + cbSize - 2, cbY + cbSize - 2, ACCENT);
                        }

                        String name = t.displayName();
                        int maxNameW = listW - 28;
                        if (this.font.width(name) > maxNameW) {
                            name = this.font.plainSubstrByWidth(name, maxNameW - 4) + "...";
                        }
                        g.drawString(this.font, name, cbX + cbSize + 3, rowY + 3, TITLE, false);

                        String info = t.amount() > 0 ? "￥" + String.format("%.1f", t.amount()) : "免费";
                        int infoW = this.font.width(info);
                        g.drawString(this.font, info, listX + listW - infoW - 8, rowY + 3,
                                t.amount() > 0 ? 0xFFFFD700 : HINT, false);
                    }

                    templateRowHitboxes.add(new int[]{listX + 2, rowY, listW - 4, rowH,
                            t.id().hashCode()});
                    y += rowH;
                }
            }
            y += 2;
        }

        g.disableScissor();
    }

    private final List<int[]> sectionHeaderHitboxes = new ArrayList<>();

    private void renderRightEditor(GuiGraphics g) {
        int rpX = rightPanelX + 12;
        int rpW = rightPanelW - 24;
        int fieldX = rpX + 72;
        int fieldW = rpW - 76;

        sectionHeaderHitboxes.clear(); // unused now but keep for future

        // ============ 空状态（无选中 & 非新建）：不受 scissor，直接居中画 ============
        if (selected == null && !creatingNew) {
            g.enableScissor(rightPanelX + 4, rightTop - 4, rightPanelX + rightPanelW - 4, rightBottom);
            String msg1 = "点击左侧模板查看详情";
            String msg2 = "或点击「+ 新建模板」创建新模板";
            g.drawString(this.font, msg1,
                    rightPanelX + rightPanelW / 2 - this.font.width(msg1) / 2,
                    this.height / 2 - 20, HINT, false);
            g.drawString(this.font, msg2,
                    rightPanelX + rightPanelW / 2 - this.font.width(msg2) / 2,
                    this.height / 2 - 6, HINT, false);

            String fieldsHeader = "支持的字段:";
            g.drawString(this.font, fieldsHeader, rightPanelX + rightPanelW / 2 - this.font.width(fieldsHeader) / 2, this.height / 2 + 20, LABEL, false);
            String[] fields = {"id, category, displayName, author, description", "version, amount, width, height, length", "structure, originOffset, layers, blocks"};
            for (int i = 0; i < fields.length; i++) {
                g.drawString(this.font, fields[i],
                        rightPanelX + rightPanelW / 2 - this.font.width(fields[i]) / 2,
                        this.height / 2 + 36 + i * 14, HINT, false);
            }
            g.disableScissor();
            return;
        }

        int headerX = rightPanelX + 4;
        int headerW = rightPanelW - 8;

        // sections 直接从面板顶部下方开始
        int sectionScissorTop = rightTop + 2;
        g.enableScissor(rightPanelX + 4, sectionScissorTop, rightPanelX + rightPanelW - 4, rightBottom);
        int y = (rightTop + 2) - rightScroll;

        final int baseY1 = y;
        y = renderSection(g, headerX, y, headerW, "基本信息", () -> {
            int contentY = baseY1 + 20;
            g.drawString(this.font, "ID:", rpX, contentY + 4, LABEL, false);
            g.drawString(this.font, "名称:", rpX, contentY + 24, LABEL, false);
            g.drawString(this.font, "作者:", rpX, contentY + 44, LABEL, false);
            g.drawString(this.font, "分类:", rpX, contentY + 64, LABEL, false);
            g.drawString(this.font, "描述:", rpX, contentY + 84, LABEL, false);

            renderField(g, idBox, fieldX, contentY, fieldW);
            renderField(g, nameBox, fieldX, contentY + 20, fieldW);
            renderField(g, authorBox, fieldX, contentY + 40, fieldW);
            renderField(g, categoryBox, fieldX, contentY + 60, fieldW);
            renderField(g, descBox, fieldX, contentY + 80, fieldW);
            g.drawString(this.font, "可用: road / path / avenue / highway / sidewalk / bridge / custom", fieldX, contentY + 100, HINT, false);
        }, 116);

        final int baseY2 = y;
        y = renderSection(g, headerX, y, headerW, "价格与版本", () -> {
            int contentY = baseY2 + 20;
            g.drawString(this.font, "基础价:", fieldX, contentY + 4, LABEL, false);
            g.drawString(this.font, "版本:", fieldX + fieldW / 2 + 2, contentY + 4, LABEL, false);

            int halfW = fieldW / 2 - 2;
            renderField(g, amountBox, fieldX, contentY, halfW);
            renderField(g, versionBox, fieldX + fieldW / 2 + 2, contentY, halfW);
        }, 28);

        final int baseY3 = y;
        y = renderSection(g, headerX, y, headerW, "尺寸", () -> {
            int contentY = baseY3 + 20;
            int thirdW = (fieldW - 8) / 3;
            g.drawString(this.font, "宽:", fieldX, contentY + 4, LABEL, false);
            g.drawString(this.font, "高:", fieldX + thirdW + 4, contentY + 4, LABEL, false);
            g.drawString(this.font, "长:", fieldX + 2 * thirdW + 8, contentY + 4, LABEL, false);

            renderField(g, widthBox, fieldX, contentY, thirdW);
            renderField(g, heightBox, fieldX + thirdW + 4, contentY, thirdW);
            renderField(g, lengthBox, fieldX + 2 * thirdW + 8, contentY, thirdW);
        }, 28);

        final int baseY4 = y;
        y = renderSection(g, headerX, y, headerW, "结构文件 (.nbt)", () -> {
            int contentY = baseY4 + 20;
            g.drawString(this.font, "NBT:", rpX, contentY + 4, LABEL, false);
            renderField(g, structureBox, fieldX, contentY, fieldW);
            g.drawString(this.font, "可选，留空则使用内置结构", fieldX, contentY + 20, HINT, false);
        }, 48);

        final int baseY5 = y;
        y = renderSection(g, headerX, y, headerW, "原点偏移", () -> {
            int contentY = baseY5 + 20;
            int offW = (fieldW - 8) / 3;
            g.drawString(this.font, "X:", fieldX, contentY + 4, LABEL, false);
            g.drawString(this.font, "Y:", fieldX + offW + 4, contentY + 4, LABEL, false);
            g.drawString(this.font, "Z:", fieldX + 2 * offW + 8, contentY + 4, LABEL, false);

            renderField(g, originXBox, fieldX, contentY, offW);
            renderField(g, originYBox, fieldX + offW + 4, contentY, offW);
            renderField(g, originZBox, fieldX + 2 * offW + 8, contentY, offW);
            g.drawString(this.font, "可选，默认 0/0/0", fieldX, contentY + 20, HINT, false);
        }, 48);

        final int baseY6 = y;
        y = renderSection(g, headerX, y, headerW, "Layers JSON (密集网格) 可选", () -> {
            int contentY = baseY6 + 20;
            g.drawString(this.font, "格式: [[\"block_id\",\"block_id\"],[...]]", rpX, contentY + 4, HINT, false);
            int layersY = contentY + 14;
            g.drawString(this.font, "Layers:", rpX, layersY + 4, LABEL, false);
            renderField(g, layersJsonBox, fieldX, layersY, fieldW);
            g.drawString(this.font, "可选，留空则使用默认路面层", fieldX, layersY + 20, HINT, false);
        }, 62);

        final int baseY7 = y;
        y = renderSection(g, headerX, y, headerW, "Blocks JSON (稀疏列表) 可选", () -> {
            int contentY = baseY7 + 20;
            g.drawString(this.font, "格式: [{\"x\":0,\"y\":1,\"z\":0,\"period\":5,\"block\":\"id\"}]", rpX, contentY + 4, HINT, false);
            int blocksY = contentY + 14;
            g.drawString(this.font, "Blocks:", rpX, blocksY + 4, LABEL, false);
            renderField(g, blocksJsonBox, fieldX, blocksY, fieldW);
            g.drawString(this.font, "可选，留空则不生成额外方块", fieldX, blocksY + 20, HINT, false);
        }, 62);

        g.disableScissor();

        // 计算实际滚动范围（y 已被 -rightScroll 偏移，需加回）
        int contentEnd = y + 4 + rightScroll;
        int visibleEnd = rightBottom - 8;
        rightMaxScroll = Math.max(0, contentEnd - visibleEnd);
        if (rightScroll > rightMaxScroll) rightScroll = rightMaxScroll;
        if (rightScroll < 0) rightScroll = 0;

        // 更新 EditBox 实际位置（考虑滚动）
        updateEditBoxPositions(rightScroll);
    }

    private int renderSection(GuiGraphics g, int x, int y, int w, String title, Runnable contentRenderer, int contentHeight) {
        g.fill(x, y, x + w, y + 18, PANEL_BG);
        g.fill(x, y, x + 2, y + 18, ACCENT);
        g.drawString(this.font, title, x + 8, y + 5, TITLE, false);
        g.fill(x, y + 17, x + w, y + 18, BORDER);

        int contentY = y + 20;
        contentRenderer.run();
        return contentY + contentHeight;
    }

    private void renderField(GuiGraphics g, EditBox box, int x, int y, int w) {
        boolean invalid = false;
        String errorMsg = "";
        if (box == layersJsonBox && !layersJsonValid) {
            invalid = true;
            errorMsg = layersJsonError;
        } else if (box == blocksJsonBox && !blocksJsonValid) {
            invalid = true;
            errorMsg = blocksJsonError;
        }
        int borderColor = invalid ? COLOR_RED : BORDER;
        if (box.isFocused()) borderColor = TITLE;

        g.fill(x - 2, y - 1, x + w + 2, y + 15, PANEL_BG);
        g.fill(x - 2, y - 1, x + w + 2, y, borderColor);
        g.fill(x - 2, y + 14, x + w + 2, y + 15, borderColor);
        g.fill(x - 2, y - 1, x - 1, y + 15, borderColor);
        g.fill(x + w + 1, y - 1, x + w + 2, y + 15, borderColor);

        String val = box.getValue();
        // displayPos/highlightPos 反射获取（NeoForge 未直接暴露）；cursorPos 使用公开 getCursorPosition
        int displayPos = fieldInt(EF_DISPLAY, box, 0);
        int cursorPos = box.getCursorPosition();
        int highlightPos = fieldInt(EF_HIGHLIGHT, box, cursorPos);
        displayPos = Math.max(0, Math.min(displayPos, val.length()));
        cursorPos = Math.max(0, Math.min(cursorPos, val.length()));
        highlightPos = Math.max(0, Math.min(highlightPos, val.length()));
        int textMaxW = w - 4;
        int textX = x + 2;
        int textY = y + 3;
        int textTop = y + 2;
        int textBottom = y + 13;

        if (val.isEmpty() && !box.isFocused()) {
            String ph = getPlaceholder(box);
            if (this.font.width(ph) > textMaxW) {
                ph = this.font.plainSubstrByWidth(ph, textMaxW - 4) + "...";
            }
            g.drawString(this.font, ph, textX, textY, HINT, false);
        } else {
            String visibleVal = val.substring(displayPos);
            String display = visibleVal;
            if (this.font.width(display) > textMaxW) {
                display = this.font.plainSubstrByWidth(display, textMaxW);
            }
            int dispLen = display.length();

            // 选中文字高亮（蓝色底）：仅当 focused 且 cursor != highlight 时绘制
            if (box.isFocused() && cursorPos != highlightPos) {
                int selStart = Math.min(cursorPos, highlightPos);
                int selEnd = Math.max(cursorPos, highlightPos);
                // 相对当前可见 display 的起始偏移（以 displayPos 为 0）
                int relStart = Math.max(0, selStart - displayPos);
                int relEnd = Math.min(dispLen, selEnd - displayPos);
                if (relStart < relEnd) {
                    String before = display.substring(0, relStart);
                    String selText = display.substring(relStart, relEnd);
                    int sx = textX + this.font.width(before);
                    int sw = this.font.width(selText);
                    g.fill(sx, textTop, sx + Math.max(1, sw), textBottom, 0xFF0000FF);
                }
            }

            g.drawString(this.font, display, textX, textY, TITLE, false);

            // 光标：按 cursorPos 相对于 displayPos 的偏移定位，闪烁
            if (box.isFocused()) {
                int relCursor = Math.max(0, Math.min(cursorPos - displayPos, dispLen));
                String beforeCursor = display.substring(0, relCursor);
                int cx = textX + this.font.width(beforeCursor);
                long tick = System.currentTimeMillis() / 500;
                if (tick % 2 == 0) {
                    g.fill(cx, textTop, cx + 1, textBottom, TITLE);
                }
            }
        }

        if (invalid && !errorMsg.isEmpty()) {
            String displayErr = errorMsg;
            if (this.font.width(displayErr) > textMaxW) {
                displayErr = this.font.plainSubstrByWidth(displayErr, textMaxW - 4) + "...";
            }
            g.drawString(this.font, displayErr, x + 2, y + 16, COLOR_RED, false);
        }
    }

    private String getPlaceholder(EditBox box) {
        if (box == idBox) return "模板ID (英文数字下划线)";
        if (box == nameBox) return "模板显示名称";
        if (box == authorBox) return "作者";
        if (box == categoryBox) return "分类 (road/path/avenue/highway/sidewalk/bridge/custom)";
        if (box == descBox) return "模板描述";
        if (box == amountBox) return "价格 (0=免费)";
        if (box == versionBox) return "版本号";
        if (box == widthBox) return "宽度";
        if (box == heightBox) return "高度";
        if (box == lengthBox) return "长度";
        if (box == structureBox) return "结构文件名 (如: structure.nbt)";
        if (box == originXBox) return "X";
        if (box == originYBox) return "Y";
        if (box == originZBox) return "Z";
        if (box == layersJsonBox) return "[[\"block_id\",\"block_id\"],[...]]";
        if (box == blocksJsonBox) return "[{\"x\":0,\"y\":1,\"z\":0,\"period\":5,\"block\":\"id\"}]";
        return "";
    }

    private int parseIntSafe(String s, int def) {
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return def; }
    }

    private double parseDoubleSafe(String s, double def) {
        try { return Double.parseDouble(s.trim()); } catch (Exception e) { return def; }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        // ===== 优先处理自定义高优先级 hitboxes =====

        // 1. 分类标题（左侧）
        if (button == 0) {
            for (int[] hb : categoryHeaderHitboxes) {
                if (mouseX >= hb[0] && mouseX <= hb[0] + hb[2] &&
                        mouseY >= hb[1] && mouseY <= hb[1] + hb[3]) {
                    Map<String, List<RoadTemplate>> grouped = getGroupedTemplates();
                    int idx = 0;
                    for (Map.Entry<String, List<RoadTemplate>> entry : grouped.entrySet()) {
                        if (idx < categoryHeaderHitboxes.size() && categoryHeaderHitboxes.get(idx) == hb) {
                            String cat = entry.getKey();
                            if (expandedCategories.contains(cat)) {
                                expandedCategories.remove(cat);
                            } else {
                                expandedCategories.add(cat);
                            }
                            cacheDirty = true;
                            leftScroll = 0;
                            return true;
                        }
                        idx++;
                    }
                }
            }
        }

        // 3. 自定义 EditBox 点击范围（覆盖 super 点击，保证动态位置生效）
        if ((selected != null || creatingNew) && button == 0) {
            EditBox[] boxes = {idBox, nameBox, authorBox, categoryBox, descBox, amountBox, versionBox,
                    widthBox, heightBox, lengthBox, structureBox, originXBox, originYBox, originZBox,
                    layersJsonBox, blocksJsonBox};

            // EditBox 实际可视上界
            int editBoxVisibleTop = rightTop + 2;
            EditBox clickedBox = null;
            for (EditBox b : boxes) {
                // 使用可视边界（renderField 绘制范围：x-2 到 x+w+2, y-1 到 y+15）
                int bx = b.getX() - 2;
                int by = b.getY() - 1;
                int bw = b.getWidth() + 4;
                int bh = 16;
                if (mouseX >= bx && mouseX <= bx + bw &&
                        mouseY >= by && mouseY <= by + bh &&
                        by + bh >= editBoxVisibleTop && by <= rightBottom) {
                    clickedBox = b;
                    break;
                }
            }
            if (clickedBox != null) {
                for (EditBox bb : boxes) if (bb.isFocused() && bb != clickedBox) bb.setFocused(false);
                if (!clickedBox.isFocused()) clickedBox.setFocused(true);
                // 手动计算光标位置（绕过 EditBox 内部 clicked() 的严格边界检查）
                String val = clickedBox.getValue();
                int textStartX = clickedBox.getX() + 2;
                int textAreaW = clickedBox.getWidth() - 4;
                int relX = (int) Math.max(0, Math.min(mouseX - textStartX, textAreaW));
                int pos = 0;
                float acc = 0;
                for (int i = 0; i < val.length(); i++) {
                    float cw = this.font.width(String.valueOf(val.charAt(i)));
                    if (acc + cw / 2 > relX) break;
                    acc += cw;
                    pos = i + 1;
                }
                clickedBox.setCursorPosition(pos);
                return true;
            }
            // 点击右侧面板空白：失焦所有
            if (mouseX >= rightPanelX + 4 && mouseX <= rightPanelX + rightPanelW - 4 &&
                    mouseY >= editBoxVisibleTop && mouseY <= rightBottom) {
                for (EditBox bb : boxes) if (bb.isFocused()) bb.setFocused(false);
            }
        }

        if (super.mouseClicked(mouseX, mouseY, button)) return true;

        if (button == 0 && activeContextMenu != null) {
            if (activeContextMenu.contains(mouseX, mouseY)) {
                if (activeContextMenu.handleClick(mouseX, mouseY)) {
                    activeContextMenu = null;
                    return true;
                }
            }
            activeContextMenu = null;
        }

        if (button == 1) {
            for (int[] hb : templateRowHitboxes) {
                if (mouseX >= hb[0] && mouseX <= hb[0] + hb[2] &&
                        mouseY >= hb[1] && mouseY <= hb[1] + hb[3]) {
                    int templateIdHash = hb[4];
                    for (RoadTemplate t : getFilteredTemplates()) {
                        if (t.id().hashCode() == templateIdHash) {
                            if (selectedIds.contains(t.id())) {
                                selectedIds.remove(t.id());
                                selected = null;
                                creatingNew = false;
                                saveBtn.active = false;
                                cancelBtn.active = false;
                                deleteBtn.active = false;
                                duplicateBtn.active = false;
                            } else {
                                selectedIds.add(t.id());
                                loadEditBoxes(t);
                                List<String> menuItems = List.of("复制", "删除", "导出");
                                activeContextMenu = new MiniContextMenu((int) mouseX, (int) mouseY, menuItems, new Runnable[]{
                                        () -> duplicateSelectedTemplate(),
                                        () -> deleteSelectedTemplates(),
                                        () -> exportSelectedTemplates()
                                });
                            }
                            cacheDirty = true;
                            return true;
                        }
                    }
                }
            }
            if (activeContextMenu != null && !activeContextMenu.contains(mouseX, mouseY)) {
                activeContextMenu = null;
            }
        }

        if (button == 0) {
            int leftSbX = leftPanelX + leftPanelW - 8;
            int leftSbTop = listTop + 4;
            int leftSbBot = listBottom - 4;
            int leftSbH = leftSbBot - leftSbTop;
            int leftContentH = leftSbH + maxScroll;
            int leftThumbH = Math.max(8, (int) ((float) leftSbH / leftContentH * leftSbH));
            int leftThumbY = leftSbTop + (int) ((float) leftScroll / maxScroll * (leftSbH - leftThumbH));

            if (mouseX >= leftSbX && mouseX <= leftSbX + 10 &&
                    mouseY >= leftSbTop && mouseY <= leftSbBot) {
                if (mouseY >= leftThumbY && mouseY <= leftThumbY + leftThumbH) {
                    draggingLeftScrollbar = true;
                    scrollbarDragOffset = (int) mouseY - leftThumbY;
                } else {
                    float ratio = (float) (mouseY - leftSbTop - leftThumbH / 2) / (leftSbH - leftThumbH);
                    ratio = Math.max(0, Math.min(1, ratio));
                    leftScroll = (int) (ratio * maxScroll);
                    draggingLeftScrollbar = true;
                    scrollbarDragOffset = leftThumbH / 2;
                }
                return true;
            }

            int rightSbX = rightPanelX + rightPanelW - 8;
            int rightSbTop = rightTop + 4;
            int rightSbBot = rightBottom - 4;
            int rightSbH = rightSbBot - rightSbTop;
            int rightContentH = rightSbH + rightMaxScroll;
            int rightThumbH = Math.max(8, (int) ((float) rightSbH / rightContentH * rightSbH));
            int rightThumbY = rightSbTop + (int) ((float) rightScroll / rightMaxScroll * (rightSbH - rightThumbH));

            if (mouseX >= rightSbX && mouseX <= rightSbX + 10 &&
                    mouseY >= rightSbTop && mouseY <= rightSbBot) {
                if (mouseY >= rightThumbY && mouseY <= rightThumbY + rightThumbH) {
                    draggingRightScrollbar = true;
                    scrollbarDragOffset = (int) mouseY - rightThumbY;
                } else {
                    float ratio = (float) (mouseY - rightSbTop - rightThumbH / 2) / (rightSbH - rightThumbH);
                    ratio = Math.max(0, Math.min(1, ratio));
                    rightScroll = (int) (ratio * rightMaxScroll);
                    draggingRightScrollbar = true;
                    scrollbarDragOffset = rightThumbH / 2;
                }
                return true;
            }
        }

        for (int[] hb : templateRowHitboxes) {
            if (mouseX >= hb[0] && mouseX <= hb[0] + hb[2] &&
                    mouseY >= hb[1] && mouseY <= hb[1] + hb[3]) {
                int templateIdHash = hb[4];
                for (RoadTemplate t : getFilteredTemplates()) {
                    if (t.id().hashCode() == templateIdHash) {
                        if (button == 0) {
                            if (hasShiftDown()) {
                                if (selectedIds.contains(t.id())) {
                                    selectedIds.remove(t.id());
                                } else {
                                    selectedIds.add(t.id());
                                }
                                loadEditBoxes(t);
                            } else {
                                if (selectedIds.contains(t.id()) && selected != null
                                        && selected.id().equals(t.id())) {
                                    selectedIds.remove(t.id());
                                    selected = null;
                                    creatingNew = false;
                                    saveBtn.active = false;
                                    cancelBtn.active = false;
                                    deleteBtn.active = false;
                                    duplicateBtn.active = false;
                                } else {
                                    selectedIds.clear();
                                    selectedIds.add(t.id());
                                    loadEditBoxes(t);
                                }
                            }
                        }
                        cacheDirty = true;
                        return true;
                    }
                }
            }
        }

        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // Ctrl+S 保存
        if (hasControlDown() && keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_S) {
            if (selected != null || creatingNew) {
                saveEditedTemplate();
                return true;
            }
        }
        // Ctrl+N 新建
        if (hasControlDown() && keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_N) {
            // 检查没有 EditBox 聚焦
            boolean anyFocused = false;
            EditBox[] ctrlBoxes = {searchBox, idBox, nameBox, authorBox, categoryBox, descBox, amountBox, versionBox,
                    widthBox, heightBox, lengthBox, structureBox, originXBox, originYBox, originZBox,
                    layersJsonBox, blocksJsonBox};
            for (EditBox box : ctrlBoxes) {
                if (box.isFocused()) anyFocused = true;
            }
            if (!anyFocused) {
                startNewTemplate();
                return true;
            }
        }
        // Esc 退出编辑
        if (keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) {
            if (selected != null || creatingNew) {
                // 退出编辑模式
                setEditBoxesActive(false);
                creatingNew = false;
                selected = null;
                saveBtn.active = false;
                cancelBtn.active = false;
                deleteBtn.active = false;
                duplicateBtn.active = false;
                rightScroll = 0;
                return true;
            }
            onClose();
            return true;
        }

        // 先转发给聚焦的 EditBox（支持退格/方向键等）
        EditBox[] boxes = {searchBox, idBox, nameBox, authorBox, categoryBox, descBox, amountBox, versionBox,
                widthBox, heightBox, lengthBox, structureBox, originXBox, originYBox, originZBox,
                layersJsonBox, blocksJsonBox};
        for (EditBox box : boxes) {
            if (box.isFocused()) {
                return box.keyPressed(keyCode, scanCode, modifiers);
            }
        }

        if (super.keyPressed(keyCode, scanCode, modifiers)) return true;
        return false;
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        EditBox[] boxes = {searchBox, idBox, nameBox, authorBox, categoryBox, descBox, amountBox, versionBox,
                widthBox, heightBox, lengthBox, structureBox, originXBox, originYBox, originZBox,
                layersJsonBox, blocksJsonBox};
        for (EditBox box : boxes) {
            if (box.isFocused()) {
                return box.charTyped(codePoint, modifiers);
            }
        }
        if (super.charTyped(codePoint, modifiers)) return true;
        return false;
    }

    private void openTemplateDirectory() {
        try {
            File dir = RoadTemplateManager.getTemplateDirPath().toFile();
            if (dir.exists()) {
                String os = System.getProperty("os.name").toLowerCase();
                ProcessBuilder pb;
                if (os.contains("windows")) {
                    pb = new ProcessBuilder("explorer", dir.getAbsolutePath());
                } else if (os.contains("mac")) {
                    pb = new ProcessBuilder("open", dir.getAbsolutePath());
                } else {
                    pb = new ProcessBuilder("xdg-open", dir.getAbsolutePath());
                }
                pb.start();
            }
        } catch (Exception e) {
        }
    }

    private void saveEditedTemplate() {
        String idVal = idBox.getValue().trim();
        if (idVal.isEmpty()) {
            Minecraft.getInstance().gui.getChat().addMessage(Component.literal("模板ID不能为空"));
            return;
        }
        if (!idVal.matches("[a-zA-Z0-9_]+")) {
            Minecraft.getInstance().gui.getChat().addMessage(Component.literal("模板ID只能包含英文字母、数字和下划线"));
            return;
        }

        String catVal = categoryBox.getValue().trim();
        if (catVal.isEmpty()) catVal = "custom";

        String nameVal = nameBox.getValue().trim();
        if (nameVal.isEmpty()) nameVal = idVal;

        double amountVal = 0;
        try {
            String s = amountBox.getValue().trim();
            if (!s.isEmpty()) amountVal = Double.parseDouble(s);
        } catch (NumberFormatException e) {}

        int versionVal = 1;
        try {
            String s = versionBox.getValue().trim();
            if (!s.isEmpty()) versionVal = Math.max(1, Integer.parseInt(s));
        } catch (NumberFormatException e) {}

        int w = 1, h = 1, l = 1;
        try { String s = widthBox.getValue().trim(); if (!s.isEmpty()) w = Math.max(1, Integer.parseInt(s)); } catch (Exception ignored) {}
        try { String s = heightBox.getValue().trim(); if (!s.isEmpty()) h = Math.max(1, Integer.parseInt(s)); } catch (Exception ignored) {}
        try { String s = lengthBox.getValue().trim(); if (!s.isEmpty()) l = Math.max(1, Integer.parseInt(s)); } catch (Exception ignored) {}

        int ox = 0, oy = 0, oz = 0;
        try { String s = originXBox.getValue().trim(); if (!s.isEmpty()) ox = Integer.parseInt(s); } catch (Exception ignored) {}
        try { String s = originYBox.getValue().trim(); if (!s.isEmpty()) oy = Integer.parseInt(s); } catch (Exception ignored) {}
        try { String s = originZBox.getValue().trim(); if (!s.isEmpty()) oz = Integer.parseInt(s); } catch (Exception ignored) {}

        String structVal = structureBox.getValue().trim();

        String layersJsonStr = layersJsonBox.getValue().trim();
        String blocksJsonStr = blocksJsonBox.getValue().trim();

        List<List<net.minecraft.world.level.block.state.BlockState>> parsedLayers = null;
        List<RoadTemplate.TemplateBlock> parsedBlocks = null;

        if (!layersJsonStr.isEmpty()) {
            try {
                parsedLayers = parseLayersJson(layersJsonStr);
                if (parsedLayers == null) {
                    Minecraft.getInstance().gui.getChat().addMessage(
                            Component.literal("Layers JSON 格式错误"));
                    return;
                }
            } catch (Exception e) {
                Minecraft.getInstance().gui.getChat().addMessage(
                        Component.literal("Layers JSON 解析失败: " + e.getMessage()));
                return;
            }
        }

        if (!blocksJsonStr.isEmpty()) {
            try {
                parsedBlocks = parseBlocksJson(blocksJsonStr);
                if (parsedBlocks == null) {
                    Minecraft.getInstance().gui.getChat().addMessage(
                            Component.literal("Blocks JSON 格式错误"));
                    return;
                }
            } catch (Exception e) {
                Minecraft.getInstance().gui.getChat().addMessage(
                        Component.literal("Blocks JSON 解析失败: " + e.getMessage()));
                return;
            }
        }

        if (creatingNew) {
            Path dir = RoadTemplateManager.getTemplateDirPath();
            try {
                Files.createDirectories(dir);

                JsonObject obj = new JsonObject();
                obj.addProperty("id", idVal);
                obj.addProperty("category", catVal);
                obj.addProperty("displayName", nameVal);
                String authorVal = authorBox.getValue().trim();
                if (!authorVal.isEmpty()) obj.addProperty("author", authorVal);
                String descVal = descBox.getValue().trim();
                if (!descVal.isEmpty()) obj.addProperty("description", descVal);
                obj.addProperty("version", versionVal);
                if (amountVal > 0) obj.addProperty("amount", amountVal);
                obj.addProperty("size", w + " x " + h + " x " + l);
                if (!structVal.isEmpty()) obj.addProperty("structure", structVal);
                if (ox != 0 || oy != 0 || oz != 0) {
                    JsonObject oo = new JsonObject();
                    oo.addProperty("x", ox);
                    oo.addProperty("y", oy);
                    oo.addProperty("z", oz);
                    obj.add("originOffset", oo);
                }

                if (!layersJsonStr.isEmpty()) {
                    com.google.gson.JsonParser parser = new com.google.gson.JsonParser();
                    obj.add("layers", parser.parse(layersJsonStr));
                }
                if (!blocksJsonStr.isEmpty()) {
                    com.google.gson.JsonParser parser = new com.google.gson.JsonParser();
                    obj.add("blocks", parser.parse(blocksJsonStr));
                }

                Path target = dir.resolve(idVal + ".json");
                Files.writeString(target, GSON.toJson(obj));

                RoadTemplateManager.reload();
                allTemplates.clear();
                allTemplates.addAll(RoadTemplateManager.getAll());
                cacheDirty = true;

                RoadTemplate newT = RoadTemplateManager.get(idVal);
                if (newT != null) {
                    selected = newT;
                    creatingNew = false;
                    loadEditBoxes(newT);
                    expandedCategories.add(newT.category());
                    Minecraft.getInstance().gui.getChat().addMessage(
                            Component.literal("已创建模板: " + idVal + " -> " + target));
                }
            } catch (Exception e) {
                Minecraft.getInstance().gui.getChat().addMessage(
                        Component.literal("创建失败: " + e.getMessage()));
            }
        } else {
            if (selected == null) return;

            List<List<net.minecraft.world.level.block.state.BlockState>> useLayers = parsedLayers != null ? parsedLayers : selected.layers();
            List<RoadTemplate.TemplateBlock> useBlocks = parsedBlocks != null ? parsedBlocks : selected.blocks();

            RoadTemplate updated = new RoadTemplate(
                    idVal,
                    catVal,
                    nameVal,
                    authorBox.getValue().trim(),
                    descBox.getValue().trim(),
                    versionVal + 1,
                    amountVal,
                    w, h, l,
                    new BlockPos(ox, oy, oz),
                    useLayers,
                    useBlocks,
                    structVal.isEmpty() ? null : structVal
            );

            RoadTemplateManager.saveTemplateJson(updated);
            RoadTemplateManager.reload();
            allTemplates.clear();
            allTemplates.addAll(RoadTemplateManager.getAll());
            cacheDirty = true;

            RoadTemplate refreshed = RoadTemplateManager.get(idVal);
            if (refreshed != null) {
                selected = refreshed;
                loadEditBoxes(refreshed);
                Minecraft.getInstance().gui.getChat().addMessage(
                        Component.literal("已保存模板: " + idVal));
            } else {
                setEditBoxesActive(false);
                selected = null;
                saveBtn.active = false;
                cancelBtn.active = false;
                deleteBtn.active = false;
                duplicateBtn.active = false;
            }
        }
    }

    private void doBatchExport() {
        if (selectedIds.isEmpty()) return;

        List<RoadTemplate> toExport = new ArrayList<>();
        for (String id : selectedIds) {
            RoadTemplate t = RoadTemplateManager.get(id);
            if (t != null) toExport.add(t);
        }
        if (toExport.isEmpty()) return;

        String name = "road_blueprint_" + System.currentTimeMillis() + ".zip";
        File exportDir = new File(RoadTemplateManager.getTemplateDirPath().toFile().getParentFile(), "exports");
        exportDir.mkdirs();
        File zipFile = new File(exportDir, name);

        boolean success = RoadBlueprintIO.exportMultiple(toExport, zipFile);
        String msg = success ? "批量导出成功: " + toExport.size() + " 个模板 -> " + zipFile.getAbsolutePath()
                            : "批量导出失败";
        Minecraft.getInstance().gui.getChat().addMessage(Component.literal(msg));
    }

    private void exportSelectedTemplates() {
        if (selected == null) return;
        List<RoadTemplate> toExport = new ArrayList<>();
        toExport.add(selected);
        String name = "road_blueprint_" + System.currentTimeMillis() + ".zip";
        File exportDir = new File(RoadTemplateManager.getTemplateDirPath().toFile().getParentFile(), "exports");
        exportDir.mkdirs();
        File zipFile = new File(exportDir, name);
        boolean success = RoadBlueprintIO.exportMultiple(toExport, zipFile);
        String msg = success ? "导出成功: " + selected.id() + " -> " + zipFile.getAbsolutePath()
                            : "导出失败";
        Minecraft.getInstance().gui.getChat().addMessage(Component.literal(msg));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta, double precise) {
        int listX = leftPanelX + 4;
        int listW = leftPanelW - 8;
        if (mouseX >= listX && mouseX <= listX + listW &&
                mouseY >= listTop && mouseY <= listBottom) {
            leftScroll = Math.max(0, Math.min(maxScroll, leftScroll - (int) (delta * 20)));
            return true;
        }

        if (mouseX >= rightPanelX + 4 && mouseX <= rightPanelX + rightPanelW - 4 &&
                mouseY >= rightTop && mouseY <= rightBottom) {
            rightScroll = Math.max(0, Math.min(rightMaxScroll, rightScroll - (int) (delta * 30)));
            return true;
        }

        return super.mouseScrolled(mouseX, mouseY, delta, precise);
    }

    private static EditBox findFocusedBox(EditBox[] boxes) {
        for (EditBox b : boxes) if (b.isFocused()) return b;
        return null;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        // 先转发给已聚焦的 EditBox（支持拖选文字）
        if (button == 0 && (selected != null || creatingNew)) {
            EditBox[] boxes = {idBox, nameBox, authorBox, categoryBox, descBox, amountBox, versionBox,
                    widthBox, heightBox, lengthBox, structureBox, originXBox, originYBox, originZBox,
                    layersJsonBox, blocksJsonBox, searchBox};
            EditBox fb = findFocusedBox(boxes);
            if (fb != null) fb.mouseDragged(mouseX, mouseY, button, dragX, dragY);
        }

        if (draggingLeftScrollbar && button == 0) {
            int leftSbTop = listTop + 4;
            int leftSbBot = listBottom - 4;
            int leftSbH = leftSbBot - leftSbTop;
            int leftContentH = leftSbH + maxScroll;
            int leftThumbH = Math.max(8, (int) ((float) leftSbH / leftContentH * leftSbH));
            int thumbAreaH = leftSbH - leftThumbH;
            if (thumbAreaH > 0) {
                float ratio = (float) (mouseY - scrollbarDragOffset - leftSbTop) / thumbAreaH;
                ratio = Math.max(0, Math.min(1, ratio));
                leftScroll = (int) (ratio * maxScroll);
            }
            return true;
        }

        if (draggingRightScrollbar && button == 0) {
            int rightSbTop = rightTop + 4;
            int rightSbBot = rightBottom - 4;
            int rightSbH = rightSbBot - rightSbTop;
            int rightContentH = rightSbH + rightMaxScroll;
            int rightThumbH = Math.max(8, (int) ((float) rightSbH / rightContentH * rightSbH));
            int thumbAreaH = rightSbH - rightThumbH;
            if (thumbAreaH > 0) {
                float ratio = (float) (mouseY - scrollbarDragOffset - rightSbTop) / thumbAreaH;
                ratio = Math.max(0, Math.min(1, ratio));
                rightScroll = (int) (ratio * rightMaxScroll);
            }
            return true;
        }

        if (button == 0 && mouseX >= leftPanelX && mouseX <= leftPanelX + leftPanelW &&
                mouseY >= listTop && mouseY <= listBottom) {
            leftScroll = Math.max(0, Math.min(maxScroll, leftScroll - (int) dragY));
            return true;
        }
        if (button == 0 && mouseX >= rightPanelX + 8 && mouseX <= rightPanelX + rightPanelW &&
                mouseY >= rightTop && mouseY <= rightBottom) {
            rightScroll = Math.max(0, Math.min(rightMaxScroll, rightScroll - (int) dragY));
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        // 先转发给已聚焦的 EditBox（完成拖选）
        if (button == 0 && (selected != null || creatingNew)) {
            EditBox[] boxes = {idBox, nameBox, authorBox, categoryBox, descBox, amountBox, versionBox,
                    widthBox, heightBox, lengthBox, structureBox, originXBox, originYBox, originZBox,
                    layersJsonBox, blocksJsonBox, searchBox};
            EditBox fb = findFocusedBox(boxes);
            if (fb != null) fb.mouseReleased(mouseX, mouseY, button);
        }

        if (draggingLeftScrollbar || draggingRightScrollbar) {
            draggingLeftScrollbar = false;
            draggingRightScrollbar = false;
            return true;
        }
        if (activeContextMenu != null && button == 0) {
            if (activeContextMenu.handleClick(mouseX, mouseY)) {
                activeContextMenu = null;
                return true;
            }
            activeContextMenu = null;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    public void updateUndoButton(boolean canUndo, String undoDesc) {
        if (undoBtn != null) {
            undoBtn.active = canUndo;
            String label = canUndo && !undoDesc.isEmpty() ? "撤销: " + undoDesc : "撤销";
            undoBtn.setMessage(net.minecraft.network.chat.Component.literal(label));
        }
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(new RoadTemplateSelectScreen());
    }
}
