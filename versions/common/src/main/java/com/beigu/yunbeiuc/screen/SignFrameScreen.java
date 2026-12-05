package com.beigu.yunbeiuc.screen;

import com.beigu.yunbeiuc.api.gui.GuiPlatform;
import com.beigu.yunbeiuc.api.mapper.VersionServices;
import com.beigu.yunbeiuc.api.text.Text;
import com.beigu.yunbeiuc.block.custom.sign.SignFrameEntryRegistry;
import com.beigu.yunbeiuc.render.SignFramePreviewClient;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 自定义路牌框架拼搭界面：只保留带 _custom 的类型。
 * 同一套 1~16 的路牌合并成可拼接条目，拖拽矩形后按位置自动取对应的拼接块。
 */
public class SignFrameScreen extends Screen {
    private static final GuiPlatform GUI = VersionServices.gui();

    private static final int PANEL_W = 420;
    private static final int PANEL_H = 196;
    private static final int GRID_COLS = 16;
    private static final int GRID_ROWS = 10;
    private static final int CELL = 12;
    private static final int LIST_ROW_H = 16;

    private final BlockPos anchor;
    private final Direction facing;
    private final Map<Integer, Integer> cells = new LinkedHashMap<>();

    private int selectedEntry;
    private int listScroll;
    private String search = "";
    private String errorMessage = "";

    private boolean dragging;
    private int dragStartX, dragStartY, dragCurrentX, dragCurrentY;

    private TextFieldWidget searchField;

    public SignFrameScreen(BlockPos anchor, Direction facing) {
        super(Text.translatable("block.yunbeiuc.custom_sign_frame"));
        this.anchor = anchor;
        this.facing = facing;
        Map<Integer, Integer> draft = SignFramePreviewClient.draft(anchor);
        if (draft != null) {
            this.cells.putAll(draft);
        }
    }

    public BlockPos anchorPos() {
        return anchor;
    }

    public Direction facingDir() {
        return facing;
    }

    public Map<Integer, Integer> previewCells() {
        Map<Integer, Integer> preview = new LinkedHashMap<>(cells);
        if (dragging) {
            SignFrameEntryRegistry.Entry entry = selectedEntry();
            if (entry != null) {
                Rect rect = dragRect();
                int w = rect.maxX - rect.minX + 1;
                int h = rect.maxY - rect.minY + 1;
                for (int y = rect.minY; y <= rect.maxY; y++) {
                    for (int x = rect.minX; x <= rect.maxX; x++) {
                        int key = key(x, y);
                        if (preview.containsKey(key)) continue;
                        int number = variantNumber(x - rect.minX, rect.maxY - y, w, h);
                        preview.put(key, entry.typeForNumber(number));
                    }
                }
            }
        }
        return preview;
    }

    private int panelX() {
        return (this.width - PANEL_W) / 2;
    }

    private int panelY() {
        // 面板靠下，尽量把世界中央的拼搭预览露出来
        return Math.max(8, this.height - PANEL_H - 28);
    }

    private int gridX() {
        return panelX() + 12;
    }

    private int gridY() {
        return panelY() + 30;
    }

    private int listX() {
        return panelX() + 216;
    }

    private int listY() {
        return panelY() + 52;
    }

    private int listW() {
        return PANEL_W - 216 - 12;
    }

    private int listH() {
        // 右侧列表在底部按钮上方结束，避免盖住“完成并预览/取消”
        return PANEL_H - 52 - 44;
    }

    private int visibleRows() {
        return Math.max(1, listH() / LIST_ROW_H);
    }

    private int infoY() {
        return Math.min(panelY() + PANEL_H + 6, height - 26);
    }

    @Override
    protected void init() {
        super.init();

        searchField = GUI.createTextField(this.textRenderer, listX(), panelY() + 28,
                listW(), 18, Text.literal("搜索"));
        GUI.setMaxLength(searchField, 48);
        GUI.setText(searchField, search);
        GUI.setChangedListener(searchField, text -> {
            search = text == null ? "" : text;
            listScroll = 0;
        });
        this.addDrawableChild(searchField);

        this.addDrawableChild(ButtonWidget.builderCompat(
                        Text.literal("清空"),
                        button -> {
                            cells.clear();
                            errorMessage = "";
                        })
                .dimensions(panelX() + 12, panelY() + 158, 60, 20)
                .build());

        this.addDrawableChild(ButtonWidget.builderCompat(
                        Text.literal("完成并预览"),
                        button -> done())
                .dimensions(panelX() + 236, panelY() + 158, 82, 20)
                .build());

        this.addDrawableChild(ButtonWidget.builderCompat(
                        Text.literal("取消"),
                        button -> cancel())
                .dimensions(panelX() + 328, panelY() + 158, 80, 20)
                .build());
    }

    private List<Integer> filteredEntries() {
        List<Integer> result = new ArrayList<>();
        List<SignFrameEntryRegistry.Entry> all = SignFrameEntryRegistry.entries();
        String query = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        for (int i = 0; i < all.size(); i++) {
            SignFrameEntryRegistry.Entry entry = all.get(i);
            String label = entry.label().toLowerCase(Locale.ROOT);
            if (query.isEmpty() || label.contains(query) || entry.key().contains(query)) {
                result.add(i);
            }
        }
        return result;
    }

    private SignFrameEntryRegistry.Entry selectedEntry() {
        List<SignFrameEntryRegistry.Entry> all = SignFrameEntryRegistry.entries();
        return selectedEntry >= 0 && selectedEntry < all.size() ? all.get(selectedEntry) : null;
    }

    private int rowAt(double mouseX, double mouseY) {
        if (mouseX < listX() || mouseX >= listX() + listW()) return -1;
        if (mouseY < listY() || mouseY >= listY() + listH()) return -1;
        return (int) ((mouseY - listY()) / LIST_ROW_H);
    }

    private int cellAtX(double mouseX) {
        if (mouseX < gridX() || mouseX >= gridX() + GRID_COLS * CELL) return -1;
        return (int) ((mouseX - gridX()) / CELL);
    }

    private int cellAtY(double mouseY) {
        if (mouseY < gridY() || mouseY >= gridY() + GRID_ROWS * CELL) return -1;
        return GRID_ROWS - 1 - (int) ((mouseY - gridY()) / CELL);
    }

    private static int key(int x, int y) {
        return (x << 8) | y;
    }

    static int variantNumber(int x, int y, int w, int h) {
        if (w == 3 && h == 3) return 1 + y * 3 + x;
        if (w == 3 && h == 1) return 10 + x;
        if (w == 1 && h == 3) return 13 + y;
        if (w == 1 && h == 1) return 16;
        if (w == 3 && h == 2) return (y == 0 ? 1 : 7) + x;
        if (h == 1) return 10 + Math.floorMod(x, 3);
        if (w == 1) return 13 + Math.floorMod(y, 3);
        return 1 + Math.floorMod(y, 3) * 3 + Math.floorMod(x, 3);
    }

    private Rect dragRect() {
        return new Rect(Math.min(dragStartX, dragCurrentX), Math.min(dragStartY, dragCurrentY),
                Math.max(dragStartX, dragCurrentX), Math.max(dragStartY, dragCurrentY));
    }

    private boolean dragOverlaps() {
        Rect rect = dragRect();
        for (int y = rect.minY; y <= rect.maxY; y++) {
            for (int x = rect.minX; x <= rect.maxX; x++) {
                if (cells.containsKey(key(x, y))) return true;
            }
        }
        return false;
    }

    private void finishDrag() {
        if (!dragging) return;
        dragging = false;
        SignFrameEntryRegistry.Entry entry = selectedEntry();
        if (entry == null) {
            errorMessage = "§c请先在右侧选择一个路牌类型";
            return;
        }
        Rect rect = dragRect();
        if (dragOverlaps()) {
            errorMessage = "§c拖拽区域内已有路牌，不能覆盖";
            return;
        }
        int w = rect.maxX - rect.minX + 1;
        int h = rect.maxY - rect.minY + 1;
        for (int y = rect.minY; y <= rect.maxY; y++) {
            for (int x = rect.minX; x <= rect.maxX; x++) {
                int number = variantNumber(x - rect.minX, rect.maxY - y, w, h);
                cells.put(key(x, y), entry.typeForNumber(number));
            }
        }
        errorMessage = "";
    }

    private void done() {
        if (cells.isEmpty()) {
            errorMessage = "§c请先在网格中拼搭至少一个路牌";
            return;
        }
        SignFramePreviewClient.saveDraft(anchor, cells);
        SignFramePreviewClient.start(anchor, facing, cells);
        close();
    }

    private void cancel() {
        SignFramePreviewClient.saveDraft(anchor, cells);
        close();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int x = panelX();
        int y = panelY();
        context.fill(x, y, x + PANEL_W, y + PANEL_H, 0xF01E2128);
        context.drawBorder(x, y, PANEL_W, PANEL_H, 0xFF9AA4B2);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, x + PANEL_W / 2, y + 7, 0xFF66FFCC);

        renderGrid(context, mouseX, mouseY);
        renderEntryList(context, mouseX, mouseY);

        context.drawText(this.textRenderer, Text.literal("已拼搭 " + cells.size() + " 块"),
                panelX() + 12, panelY() + 181, 0xFF88CCFF, false);
        if (!errorMessage.isEmpty()) {
            context.drawText(this.textRenderer, Text.literal(errorMessage),
                    panelX() + 100, panelY() + 181, 0xFFFF6666, false);
        }

        super.render(context, mouseX, mouseY, delta);
        renderInfoBar(context);
    }

    private void renderGrid(DrawContext context, int mouseX, int mouseY) {
        int gx = gridX();
        int gy = gridY();
        context.fill(gx - 1, gy - 1, gx + GRID_COLS * CELL + 1, gy + GRID_ROWS * CELL + 1, 0xFF12151A);
        for (int col = 0; col < GRID_COLS; col++) {
            for (int row = 0; row < GRID_ROWS; row++) {
                int x0 = gx + col * CELL;
                int y0 = gy + row * CELL;
                context.fill(x0, y0, x0 + CELL - 1, y0 + CELL - 1, 0xFF262B33);
            }
        }
        for (Map.Entry<Integer, Integer> entry : cells.entrySet()) {
            int c = entry.getKey();
            int col = (c >> 8) & 0xFF;
            int worldY = c & 0xFF;
            if (col >= GRID_COLS || worldY >= GRID_ROWS) continue;
            int x0 = gx + col * CELL;
            int y0 = gy + (GRID_ROWS - 1 - worldY) * CELL;
            context.fill(x0, y0, x0 + CELL - 1, y0 + CELL - 1,
                    0xC0000000 | SignFrameEntryRegistry.colorForType(entry.getValue()));
        }

        if (dragging) {
            Rect rect = dragRect();
            boolean overlap = dragOverlaps();
            for (int worldY = rect.minY; worldY <= rect.maxY; worldY++) {
                for (int col = rect.minX; col <= rect.maxX; col++) {
                    int x0 = gx + col * CELL;
                    int y0 = gy + (GRID_ROWS - 1 - worldY) * CELL;
                    context.drawBorder(x0, y0, CELL - 1, CELL - 1,
                            overlap ? 0xFFFF5555 : 0xFFFFFFFF);
                }
            }
        } else {
            int hoverX = cellAtX(mouseX);
            int hoverY = cellAtY(mouseY);
            if (hoverX >= 0 && hoverY >= 0) {
                int x0 = gx + hoverX * CELL;
                int y0 = gy + (GRID_ROWS - 1 - hoverY) * CELL;
                context.drawBorder(x0, y0, CELL - 1, CELL - 1, 0xAAFFFFFF);
            }
        }
    }

    private void renderEntryList(DrawContext context, int mouseX, int mouseY) {
        List<SignFrameEntryRegistry.Entry> all = SignFrameEntryRegistry.entries();
        List<Integer> filtered = filteredEntries();
        int maxScroll = Math.max(0, filtered.size() - visibleRows());
        listScroll = Math.max(0, Math.min(listScroll, maxScroll));
        int lx = listX();
        int ly = listY();
        int lw = listW();
        int lh = listH();

        context.fill(lx - 1, ly - 1, lx + lw + 1, ly + lh + 1, 0xFF12151A);
        context.enableScissor(lx, ly, lx + lw, ly + lh);
        int rowIndex = rowAt(mouseX, mouseY);
        for (int i = 0; i < visibleRows(); i++) {
            int index = listScroll + i;
            if (index >= filtered.size()) break;
            int entryIndex = filtered.get(index);
            SignFrameEntryRegistry.Entry entry = all.get(entryIndex);
            int ry = ly + i * LIST_ROW_H;
            boolean selected = entryIndex == selectedEntry;
            if (selected) {
                context.fill(lx, ry, lx + lw, ry + LIST_ROW_H, 0xFF2F5A5F);
            } else if (i == rowIndex) {
                context.fill(lx, ry, lx + lw, ry + LIST_ROW_H, 0x55336688);
            }
            context.fill(lx + 3, ry + 3, lx + 13, ry + LIST_ROW_H - 3, 0xFF000000 | entry.color());
            String label = entry.label();
            if (entry.isFamily()) label += " · 16";
            context.drawText(this.textRenderer, Text.literal(label), lx + 18, ry + 4,
                    selected ? 0xFF66FFCC : 0xFFDDDDDD, false);
        }
        context.disableScissor();

        if (filtered.isEmpty()) {
            context.drawText(this.textRenderer, Text.literal("没有匹配的 _custom 路牌"), lx + 4, ly + 6,
                    0xFF888888, false);
        }
        if (maxScroll > 0) {
            int trackH = lh - 2;
            int thumbH = Math.max(10, trackH * visibleRows() / Math.max(1, filtered.size()));
            int thumbY = ly + 1 + (trackH - thumbH) * listScroll / maxScroll;
            context.fill(lx + lw - 4, ly + 1, lx + lw - 1, ly + lh - 1, 0x55000000);
            context.fill(lx + lw - 4, thumbY, lx + lw - 1, thumbY + thumbH, 0xFFBBBBBB);
        }
    }

    private void renderInfoBar(DrawContext context) {
        int bx = panelX();
        int by = infoY();
        int bw = PANEL_W;
        int bh = 22;
        context.fill(bx, by, bx + bw, by + bh, 0xB0101418);
        context.drawBorder(bx, by, bw, bh, 0x8899A4B2);

        SignFrameEntryRegistry.Entry entry = selectedEntry();
        int color = entry == null ? 0xFF888888 : entry.color();
        context.fill(bx + 6, by + 5, bx + 18, by + 17, 0xFF000000 | color);

        String name = entry == null ? "未选择类型" : entry.label();
        String typeInfo = entry != null && entry.isFamily() ? "可拼接" : "单件";
        context.drawText(this.textRenderer, Text.literal(name + " · " + typeInfo),
                bx + 24, by + 7, 0xFFEEEEEE, false);

        String hint;
        int hintColor = 0xFFAAAAAA;
        if (dragging) {
            Rect rect = dragRect();
            int w = rect.maxX - rect.minX + 1;
            int h = rect.maxY - rect.minY + 1;
            if (dragOverlaps()) {
                hint = w + "×" + h + " · 区域已被占用";
                hintColor = 0xFFFF6666;
            } else {
                hint = w + "×" + h + " · " + (w * h) + " 块 · 松开左键放置";
            }
        } else {
            hint = "左键拖拽区域放置 · 右键单格清除";
        }
        context.drawText(this.textRenderer, Text.literal(hint),
                bx + bw - 8 - this.textRenderer.width(hint), by + 7, hintColor, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        int cx = cellAtX(mouseX);
        int cy = cellAtY(mouseY);
        if (cx >= 0 && cy >= 0) {
            if (button == 0) {
                dragging = true;
                dragStartX = cx;
                dragStartY = cy;
                dragCurrentX = cx;
                dragCurrentY = cy;
                errorMessage = "";
            } else if (button == 1) {
                cells.remove(key(cx, cy));
                errorMessage = "";
            }
            return true;
        }
        int row = rowAt(mouseX, mouseY);
        if (row >= 0 && button == 0) {
            List<Integer> filtered = filteredEntries();
            int index = listScroll + row;
            if (index >= 0 && index < filtered.size()) {
                selectedEntry = filtered.get(index);
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (dragging && button == 0) {
            int cx = cellAtX(mouseX);
            int cy = cellAtY(mouseY);
            if (cx >= 0 && cy >= 0) {
                dragCurrentX = cx;
                dragCurrentY = cy;
            }
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (dragging && button == 0) {
            finishDrag();
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolledCompat(double mouseX, double mouseY, double amount) {
        if (mouseX >= listX() && mouseX < listX() + listW()
                && mouseY >= listY() && mouseY < listY() + listH()) {
            listScroll += amount < 0 ? 1 : -1;
            return true;
        }
        return super.mouseScrolledCompat(mouseX, mouseY, amount);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) {
            cancel();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean shouldPauseCompat() {
        return false;
    }

    private static final class Rect {
        final int minX, minY, maxX, maxY;

        Rect(int minX, int minY, int maxX, int maxY) {
            this.minX = minX;
            this.minY = minY;
            this.maxX = maxX;
            this.maxY = maxY;
        }
    }
}
