package com.beigu.yunbeiuc.screen;

import com.beigu.yunbeiuc.api.gui.GuiPlatform;
import com.beigu.yunbeiuc.api.mapper.VersionServices;
import com.beigu.yunbeiuc.api.text.Text;
import com.beigu.yunbeiuc.block.custom.sign.SignFrameEntryRegistry;
import com.beigu.yunbeiuc.item.custom.SignWand;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 路牌魔杖的类型选择界面：只选择要拼接的 _custom 路牌类别，不再绘制网格。
 */
public class SignFrameScreen extends Screen {
    private static final GuiPlatform GUI = VersionServices.gui();

    private static final int PANEL_W = 340;
    private static final int PANEL_H = 168;
    private static final int LIST_ROW_H = 16;

    private int selectedEntry = -1;
    private int listScroll;
    private String search = "";

    private TextFieldWidget searchField;

    public SignFrameScreen() {
        super(Text.translatable("item.yunbeiuc.sign_wand"));
    }

    private int panelX() {
        return (this.width - PANEL_W) / 2;
    }

    private int panelY() {
        return Math.max(8, this.height - PANEL_H - 20);
    }

    private int listX() {
        return panelX() + 10;
    }

    private int listY() {
        return panelY() + 48;
    }

    private int listW() {
        return PANEL_W - 20;
    }

    private int listH() {
        return PANEL_H - 48 - 30;
    }

    private int visibleRows() {
        return Math.max(1, listH() / LIST_ROW_H);
    }

    @Override
    protected void init() {
        super.init();

        searchField = GUI.createTextField(this.textRenderer, panelX() + 10, panelY() + 24,
                PANEL_W - 20, 18, Text.literal("搜索"));
        GUI.setMaxLength(searchField, 48);
        GUI.setText(searchField, search);
        GUI.setChangedListener(searchField, text -> {
            search = text == null ? "" : text;
            listScroll = 0;
        });
        this.addDrawableChild(searchField);

        this.addDrawableChild(ButtonWidget.builderCompat(
                        Text.literal("取消"),
                        button -> onClose())
                .dimensions(panelX() + 10, panelY() + PANEL_H - 25, 70, 18)
                .build());

        this.addDrawableChild(ButtonWidget.builderCompat(
                        Text.literal("确定"),
                        button -> confirm())
                .dimensions(panelX() + PANEL_W - 80, panelY() + PANEL_H - 25, 70, 18)
                .build());

        if (selectedEntry < 0) {
            selectedEntry = indexOfKey(SignWand.selectedKey());
            if (selectedEntry < 0) {
                List<Integer> families = filteredEntries();
                if (!families.isEmpty()) selectedEntry = families.get(0);
            }
        }
    }

    private int indexOfKey(String key) {
        if (key == null || key.isEmpty()) return -1;
        List<SignFrameEntryRegistry.Entry> all = SignFrameEntryRegistry.entries();
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).isFamily() && all.get(i).key().equals(key)) return i;
        }
        return -1;
    }

    private List<Integer> filteredEntries() {
        List<Integer> result = new ArrayList<>();
        List<SignFrameEntryRegistry.Entry> all = SignFrameEntryRegistry.entries();
        String query = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        for (int i = 0; i < all.size(); i++) {
            SignFrameEntryRegistry.Entry entry = all.get(i);
            if (!entry.isFamily()) continue;
            String label = entry.label().toLowerCase(Locale.ROOT);
            if (query.isEmpty() || label.contains(query) || entry.key().contains(query)) {
                result.add(i);
            }
        }
        return result;
    }

    private int rowAt(double mouseX, double mouseY) {
        if (mouseX < listX() || mouseX >= listX() + listW()) return -1;
        if (mouseY < listY() || mouseY >= listY() + listH()) return -1;
        return (int) ((mouseY - listY()) / LIST_ROW_H);
    }

    private void confirm() {
        List<SignFrameEntryRegistry.Entry> all = SignFrameEntryRegistry.entries();
        if (selectedEntry >= 0 && selectedEntry < all.size()) {
            SignWand.setSelectedKey(all.get(selectedEntry).key());
        }
        onClose();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int x = panelX();
        int y = panelY();
        context.fill(x, y, x + PANEL_W, y + PANEL_H, 0xF01E2128);
        context.drawBorder(x, y, PANEL_W, PANEL_H, 0xFF9AA4B2);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, x + PANEL_W / 2, y + 8, 0xFF66FFCC);

        renderEntryList(context, mouseX, mouseY);
        super.render(context, mouseX, mouseY, delta);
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
            context.drawText(this.textRenderer, Text.literal(entry.label()), lx + 18, ry + 4,
                    selected ? 0xFF66FFCC : 0xFFDDDDDD, false);
        }
        context.disableScissor();

        if (filtered.isEmpty()) {
            context.drawText(this.textRenderer, Text.literal("没有匹配的可拼接路牌"), lx + 4, ly + 6,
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

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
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
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean shouldPauseCompat() {
        return false;
    }
}
