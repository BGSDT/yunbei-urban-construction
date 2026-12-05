package com.beigu.yunbeiuc.screen;

import com.beigu.yunbeiuc.api.input.Keys;
import com.beigu.yunbeiuc.api.text.Text;
import com.beigu.yunbeiuc.entity.CustomSignBlockEntity;
import com.beigu.yunbeiuc.entity.CustomSignBlockEntity.TextLineData;
import com.beigu.yunbeiuc.render.TextGizmo;
import com.beigu.yunbeiuc.util.EditorModeSettings;
import com.beigu.yunbeiuc.util.PresetManager;
import com.beigu.yunbeiuc.screen.TextDisplayScreen.Category;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * 复杂编辑模式：独立渲染层叠加在 TextDisplayScreen 之上，复用 TextGizmo。
 */
public final class ComplexEditorOverlay {
    static boolean isVisible = false;
    private static ComplexEditorOverlay active;

    private static final int COMPLEX_TOP_HEIGHT = 20;
    private static final float SCALE_DISPLAY_FACTOR = 16f;
    private static final String[] COMPLEX_VIEW_TITLES = {"上", "右", "前"};

    private final TextDisplayScreen parent;
    private final CustomSignBlockEntity blockEntity;
    private final List<TextDisplayScreen.TextLineWidget> textLineWidgets;
    private final LinkedHashSet<Integer> selectedLineIndices;
    private Font textRenderer;
    private int width, height;
    private int selectedIndex = -1;

    private boolean showLineList = true;
    private boolean addMenuOpen = false;
    private final Map<AbstractWidget, String[]> widgetTips = new HashMap<>();
    private boolean snapGrid = false;
    private boolean lockX = false, lockY = false, lockZ = false;

    private final List<AbstractWidget> complexWidgets = new ArrayList<>();
    private final Map<Integer, TextFieldWidget> complexFieldsByType = new HashMap<>();
    private final List<ButtonWidget> complexLineButtons = new ArrayList<>();
    private int complexLineScroll = 0;
    private int cxLineHeaderY, cxLineTop;
    private static final int COMPLEX_LINE_ROWS = 4;
    private static final int PRESET_ROWS = 5;
    private int presetDialog = 0;
    private TextFieldWidget presetNameField;
    private final List<String> presetDialogNames = new ArrayList<>();
    private int presetDialogScroll = 0;
    private int dlgX, dlgY, dlgW, dlgH;
    private boolean complexFieldSuppress = false;
    private final float[] complexViewZoom = {1f, 1f, 1f};

    private int complexDragView = -1;
    private double complexDragStartX, complexDragStartY;
    private final Map<Integer, float[]> complexDragStarts = new HashMap<>();

    private boolean boxSelecting = false;
    private boolean boxSelectionAdditive = false;
    private double boxStartX, boxStartY, boxCurrentX, boxCurrentY;
    private boolean rotatingView = false;

    private int cxLeftW, cxRightW, cxTopH, cxBottomH;
    private int cxPanelX, cxPanelW;
    private int cxCategoryY, cxBodyTitleY;
    private int cxRow1Y, cxRow2Y;
    private int cxPosTitleY, cxPosRow1, cxPosRow2, cxPosRow3;
    private int cxRotTitleY, cxRotRow1, cxRotRow2, cxRotRow3;
    private int cxScaleTitleY, cxScaleRow1, cxScaleRow2, cxScaleRow3, cxScaleRow4;
    private int cxAlignTitleY, cxAlignY;
    private int cxContentTop, cxRightScroll, cxRightMaxScroll, cxRightContentH;
    private boolean buildingRightContent;

    private ComplexEditorOverlay(TextDisplayScreen parent) {
        this.parent = parent;
        this.blockEntity = parent.overlaySign();
        this.textLineWidgets = parent.overlayLines();
        this.selectedLineIndices = parent.overlaySelection();
        refreshAliases();
        this.selectedIndex = parent.overlaySelectedIndex();
    }

    static boolean isParent(TextDisplayScreen screen) {
        return active != null && active.parent == screen;
    }

    static void open(TextDisplayScreen screen) {
        if (active != null) active.clearWidgets();
        active = new ComplexEditorOverlay(screen);
        isVisible = true;
        screen.overlaySetCategory(TextDisplayScreen.Category.FONT);
        screen.overlayHideSimpleUi();
        active.rebuildWidgets();
    }

    static void onParentRebuilt(TextDisplayScreen screen) {
        if (active == null || active.parent != screen) return;
        active.clearWidgets();
        active.refreshAliases();
        active.selectedIndex = screen.overlaySelectedIndex();
        screen.overlayHideSimpleUi();
        active.rebuildWidgets();
    }

    static void onScreenClosed(TextDisplayScreen screen) {
        if (active == null || active.parent != screen) return;
        active.clearWidgets();
        active = null;
        isVisible = false;
    }

    static void close() {
        if (active == null) return;
        TextDisplayScreen screen = active.parent;
        active.clearWidgets();
        active = null;
        isVisible = false;
        // 仅本次会话返回精简页面，不覆盖玩家已保存的模式偏好。
        screen.overlayRestoreSimpleUi();
    }

    static void render(DrawContext context, int mouseX, int mouseY, float delta) {
        if (active != null) {
            active.refreshAliases();
            active.renderOverlay(context, mouseX, mouseY, delta);
        }
    }

    static boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return active != null && active.handleKeyPressed(keyCode, scanCode, modifiers);
    }

    static boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        return active != null && active.handleKeyReleased(keyCode, scanCode, modifiers);
    }

    static boolean mouseClicked(double mouseX, double mouseY, int button) {
        return active != null && active.handleMouseClicked(mouseX, mouseY, button);
    }

    static boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        return active != null && active.handleMouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    static boolean mouseReleased(double mouseX, double mouseY, int button) {
        return active != null && active.handleMouseReleased(mouseX, mouseY, button);
    }

    static boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        return active != null && active.handleMouseScrolled(mouseX, mouseY, amount);
    }

    static boolean isTextFieldFocused() {
        return active != null && active.isAnyFieldFocused();
    }

    static boolean isOverPanel(double mouseX, double mouseY) {
        return active != null && active.isOverPanelInternal(mouseX, mouseY);
    }

    private void refreshAliases() {
        this.textRenderer = parent.textRenderer;
        this.width = parent.width;
        this.height = parent.height;
    }

    private void clearWidgets() {
        for (AbstractWidget widget : complexWidgets) parent.removeOverlayWidget(widget);
        complexWidgets.clear();
        complexFieldsByType.clear();
        complexLineButtons.clear();
        widgetTips.clear();
    }

    private void selectOnlyLine(int index) {
        parent.overlaySelectOnly(index);
        selectedIndex = parent.overlaySelectedIndex();
    }

    private void syncSelection() {
        selectedIndex = parent.overlaySelectedIndex();
    }

    private List<Integer> selectedTargets() {
        syncSelection();
        return parent.overlaySelectedTargets();
    }

    private void syncAndUpdateClient() {
        parent.overlaySync();
    }

    private void sendUpdateToServer() {
        parent.overlaySend();
    }

    private void addTextLineWidget(String text) {
        parent.overlayAddLine(text);
        syncSelection();
        rebuildWidgets();
    }

    private void duplicateSelectedLine() {
        parent.overlayDuplicateLine();
        syncSelection();
        rebuildWidgets();
    }

    private void requestDeleteLine(int index) {
        parent.overlayDeleteLine(index);
        syncSelection();
        rebuildWidgets();
    }

    private String lineButtonLabel(String text) {
        return parent.overlayLineLabel(text);
    }

    private String fitLabel(String text, int maxWidth) {
        return parent.overlayFit(text, maxWidth);
    }

    private String fmt(float value) {
        return parent.overlayFmt(value);
    }

    private String getHAlignText(int h) {
        return parent.overlayHAlign(h);
    }

    private String getVAlignText(int v) {
        return parent.overlayVAlign(v);
    }

    private CustomSignBlockEntity.TextAlignment getAlignment(int h, int v) {
        return parent.overlayAlignment(h, v);
    }

    private void releaseGizmo() {
        parent.overlayReleaseGizmo();
    }

    private boolean tryGrabGizmo(double mouseX, double mouseY) {
        return parent.overlayTryGrabGizmo(mouseX, mouseY);
    }

    private boolean trySelectLine(double mouseX, double mouseY, boolean additive) {
        boolean ok = parent.overlayTrySelectLine(mouseX, mouseY, additive);
        syncSelection();
        return ok;
    }

    private void dispatchWidgetClickCompat(double mouseX, double mouseY, int button) {
        parent.overlayDispatchClick(mouseX, mouseY, button);
    }

    private boolean hasControlDown() {
        return parent.ctrlDown();
    }

    private boolean hasShiftDown() {
        return parent.shiftDown();
    }

    private boolean hasAltDown() {
        return parent.altDown();
    }

    private void openColorPickerForType(int type) {
        parent.overlayOpenColorPicker(type);
    }

    private void cycleColorByType(int type, int dir) {
        parent.overlayCycleColor(type, dir);
    }

    private void rotateView(double deltaX, double deltaY) {
        parent.overlayRotateView(deltaX, deltaY);
    }

    private void refreshSelectionUi() {
        releaseGizmo();
        syncSelection();
        rebuildWidgets();
    }

    private void selectCategory(TextDisplayScreen.Category category) {
        parent.overlaySetCategory(category);
        rebuildWidgets();
    }

    private void closeOverlay() {
        close();
    }

    private boolean isAnyFieldFocused() {
        for (TextFieldWidget field : complexFieldsByType.values()) {
            if (field != null && field.isFocused()) return true;
        }
        return false;
    }

    private void beginBoxSelection(double mouseX, double mouseY, boolean additive) {
        boxSelecting = true;
        boxSelectionAdditive = additive;
        boxStartX = boxCurrentX = mouseX;
        boxStartY = boxCurrentY = mouseY;
    }

    private void finishBoxSelection() {
        double dx = boxCurrentX - boxStartX;
        double dy = boxCurrentY - boxStartY;
        if (!boxSelectionAdditive) selectedLineIndices.clear();
        if (dx * dx + dy * dy >= 16.0) {
            for (int index : TextGizmo.pickLinesInRect(boxStartX, boxStartY, boxCurrentX, boxCurrentY)) {
                if (index >= 0 && index < textLineWidgets.size()) selectedLineIndices.add(index);
            }
        }
        boxSelecting = false;
        parent.overlaySyncSelectedIndex();
        syncSelection();
        rebuildWidgets();
    }

    private boolean handleKeyPressed(int keyCode, int scanCode, int modifiers) {
        if (presetDialog != 0) {
            if (keyCode == Keys.ESCAPE) {
                closePresetDialog();
                return true;
            }
            if (presetDialog == 1) {
                if (keyCode == Keys.ENTER) {
                    savePresetFromDialog();
                    return true;
                }
                if (presetNameField != null
                        && presetNameField.keyPressed(keyCode, scanCode, modifiers)) {
                    return true;
                }
            }
            return true;
        }
        if (isAnyFieldFocused()) {
            for (TextFieldWidget field : complexFieldsByType.values()) {
                if (field != null && field.isFocused()
                        && field.keyPressed(keyCode, scanCode, modifiers)) {
                    return true;
                }
            }
            return false;
        }
        if (keyCode == Keys.ESCAPE) {
            // ESC 直接退出编辑器，不再切回精简页面；只有「返回」按钮才切换。
            parent.onClose();
            return true;
        }
        boolean handled = parent.overlayShortcut(keyCode);
        if (handled) {
            syncSelection();
            rebuildWidgets();
        }
        return handled;
    }

    private boolean handleKeyReleased(int keyCode, int scanCode, int modifiers) {
        for (TextFieldWidget field : complexFieldsByType.values()) {
            if (field != null && field.isFocused()
                    && field.keyReleased(keyCode, scanCode, modifiers)) {
                return true;
            }
        }
        return false;
    }

    private int addMenuWidth() {
        String[] labels = parent.overlayAddLabels();
        int w = 118;
        for (String label : labels) {
            w = Math.max(w, complexTextWidth(label) + 24);
        }
        return Math.min(w, Math.max(118, width - 12));
    }

    private int addMenuItemAt(double mouseX, double mouseY) {
        if (!addMenuOpen) return -1;
        String[] labels = parent.overlayAddLabels();
        int w = addMenuWidth();
        int x = width - w - 6;
        int y = 22;
        if (mouseX < x || mouseX >= x + w) return -1;
        if (mouseY < y || mouseY >= y + labels.length * 19) return -1;
        return (int) ((mouseY - y) / 19);
    }

    private void drawAddMenu(DrawContext context, int mouseX, int mouseY) {
        if (!addMenuOpen) return;
        String[] labels = parent.overlayAddLabels();
        int w = addMenuWidth();
        int x = width - w - 6;
        int y = 22;
        int h = labels.length * 19 + 2;
        context.getMatrices().pushPose();
        context.getMatrices().translate(0, 0, 300);
        context.fill(x, y, x + w, y + h, 0xF0101418);
        context.drawBorder(x, y, w, h, 0xFF66FFCC);
        int hot = addMenuItemAt(mouseX, mouseY);
        for (int i = 0; i < labels.length; i++) {
            int iy = y + 1 + i * 19;
            if (i == hot) context.fill(x + 1, iy, x + w - 1, iy + 18, 0xFF2E4A44);
            context.drawText(textRenderer, Text.literal(labels[i]), x + 8, iy + 5,
                    i == hot ? 0xFF66FFCC : 0xFFDDDDDD, false);
        }
        context.getMatrices().popPose();
        if (hot >= 0 && hot < labels.length) {
            parent.overlayTooltip(context, mouseX, mouseY, labels[hot], null,
                    "选择要添加到当前路牌的内容");
        }
    }

    private void drawWidgetTooltips(DrawContext context, int mouseX, int mouseY) {
        if (addMenuOpen && addMenuItemAt(mouseX, mouseY) >= 0) return;
        for (Map.Entry<AbstractWidget, String[]> entry : widgetTips.entrySet()) {
            AbstractWidget widget = entry.getKey();
            if (widget == null || !widget.visible || !widget.isMouseOver(mouseX, mouseY)) continue;
            String[] tip = entry.getValue();
            if (tip == null || tip.length == 0) return;
            String[] desc = tip.length > 1
                    ? java.util.Arrays.copyOfRange(tip, 1, tip.length) : new String[0];
            parent.overlayTooltip(context, mouseX, mouseY, tip[0], null, desc);
            return;
        }
    }

    private boolean handleMouseClicked(double mouseX, double mouseY, int button) {
        refreshAliases();
        if (presetDialog != 0) {
            return handlePresetDialogClick(mouseX, mouseY, button);
        }
        syncSelection();
        if (addMenuOpen) {
            int item = addMenuItemAt(mouseX, mouseY);
            addMenuOpen = false;
            if (item >= 0) {
                parent.overlayRunAddAction(item);
                syncSelection();
                rebuildWidgets();
                return true;
            }
        }
        boolean consumed = parent.overlayDispatchClick(mouseX, mouseY, button);
        if (consumed) return true;
        if (button == 1) {
            rotatingView = true;
            return true;
        }
        if (button == 0) {
            int view = complexViewAt(mouseX, mouseY);
            if (view >= 0 && beginComplexViewDrag(view, mouseX, mouseY)) return true;
            if (!isOverPanelInternal(mouseX, mouseY)) {
                if (tryGrabGizmo(mouseX, mouseY)) return true;
                if (trySelectLine(mouseX, mouseY, hasShiftDown())) {
                    rebuildWidgets();
                    return true;
                }
                beginBoxSelection(mouseX, mouseY, hasShiftDown());
            }
        }
        return true;
    }

    private boolean handleMouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (parent.overlayHasGizmoGrab()) {
            parent.overlayApplyGizmoDrag(mouseX, mouseY);
            return true;
        }
        if (complexDragView >= 0 && button == 0) {
            updateComplexViewDrag(mouseX, mouseY);
            return true;
        }
        if (boxSelecting && button == 0) {
            boxCurrentX = mouseX;
            boxCurrentY = mouseY;
            return true;
        }
        if (rotatingView && button == 1) {
            rotateView(deltaX, deltaY);
            return true;
        }
        return parent.overlayDispatchDrag(mouseX, mouseY, button, deltaX, deltaY);
    }

    private boolean handleMouseReleased(double mouseX, double mouseY, int button) {
        if (parent.overlayHasGizmoGrab()) {
            parent.overlayFinishGizmoDrag();
            syncSelection();
            rebuildWidgets();
            return true;
        }
        if (complexDragView >= 0 && button == 0) {
            complexDragView = -1;
            complexDragStarts.clear();
            syncAndUpdateClient();
            sendUpdateToServer();
            return true;
        }
        if (rotatingView && button == 1) {
            rotatingView = false;
            return true;
        }
        if (boxSelecting && button == 0) {
            boxCurrentX = mouseX;
            boxCurrentY = mouseY;
            finishBoxSelection();
            return true;
        }
        return parent.overlayDispatchRelease(mouseX, mouseY, button);
    }

    private boolean handleMouseScrolled(double mouseX, double mouseY, double amount) {
        if (amount == 0.0) return false;
        refreshAliases();
        computeComplexLayout();
        int view = complexViewAt(mouseX, mouseY);
        if (view >= 0) {
            float factor = amount > 0 ? 1.1f : 1f / 1.1f;
            complexViewZoom[view] = Math.max(0.4f, Math.min(4f, complexViewZoom[view] * factor));
            return true;
        }
        if (presetDialog == 2 && presetDialogNames.size() > PRESET_ROWS) {
            int max = presetDialogNames.size() - PRESET_ROWS;
            presetDialogScroll = Math.max(0, Math.min(max,
                    presetDialogScroll + (amount < 0 ? 1 : -1)));
            return true;
        }
        if (mouseX >= cxPanelX && mouseY >= cxLineTop
                && mouseY < cxLineTop + COMPLEX_LINE_ROWS * 19) {
            int max = Math.max(0, textLineWidgets.size() - COMPLEX_LINE_ROWS);
            int next = Math.max(0, Math.min(max, complexLineScroll + (amount < 0 ? 1 : -1)));
            if (next != complexLineScroll) {
                complexLineScroll = next;
                rebuildWidgets();
            }
            return true;
        }
        if (mouseX >= cxPanelX && mouseY >= cxContentTop && cxRightMaxScroll > 0) {
            int next = Math.max(0, Math.min(cxRightMaxScroll,
                    cxRightScroll + (amount < 0 ? 18 : -18)));
            if (next != cxRightScroll) {
                cxRightScroll = next;
                rebuildWidgets();
            }
            return true;
        }
        return false;
    }

    private void openPresetDialog(int kind) {
        presetDialog = kind;
        presetDialogScroll = 0;
        presetDialogNames.clear();
        if (kind == 2) presetDialogNames.addAll(PresetManager.getPresets().keySet());
        rebuildWidgets();
    }

    private void closePresetDialog() {
        presetDialog = 0;
        if (presetNameField != null) {
            parent.removeOverlayWidget(presetNameField);
            presetNameField = null;
        }
        rebuildWidgets();
    }

    private void buildPresetDialogWidgets() {
        dlgW = Math.min(260, width - 40);
        dlgH = presetDialog == 1 ? 96 : 28 + PRESET_ROWS * 20 + 34;
        dlgX = (width - dlgW) / 2;
        dlgY = (height - dlgH) / 2;
        if (presetDialog == 1) {
            presetNameField = new TextFieldWidget(textRenderer, dlgX + 10, dlgY + 32,
                    dlgW - 20, 18, Text.literal("预设名称"));
            presetNameField.setMaxLength(64);
            addComplexWidget(presetNameField);
            parent.overlayFocusWidget(presetNameField);
        } else {
            presetDialogScroll = Math.max(0, Math.min(presetDialogScroll,
                    Math.max(0, presetDialogNames.size() - PRESET_ROWS)));
        }
    }

    private void savePresetFromDialog() {
        if (presetNameField == null) return;
        String name = presetNameField.getText().trim();
        if (name.isEmpty()) return;
        List<TextDisplayScreen.TextLineWidget> all = parent.overlayLines();
        List<Integer> targets = new ArrayList<>(parent.overlaySelection());
        if (targets.isEmpty()) {
            for (int i = 0; i < all.size(); i++) targets.add(i);
        }
        List<TextLineData> lines = new ArrayList<>();
        for (int index : targets) {
            if (index >= 0 && index < all.size()) lines.add(all.get(index).data.copy());
        }
        if (lines.isEmpty()) return;
        PresetManager.addPreset(name, lines);
        closePresetDialog();
    }

    private boolean handlePresetDialogClick(double mouseX, double mouseY, int button) {
        if (button != 0) return true;
        if (presetDialog == 1) {
            if (presetNameField != null && LayoutHelper.isMouseInRect(mouseX, mouseY,
                    presetNameField.getX(), presetNameField.getY(),
                    presetNameField.getWidth(), presetNameField.getHeight())) {
                return false;
            }
            if (LayoutHelper.isMouseInRect(mouseX, mouseY, dlgX + dlgW - 124, dlgY + dlgH - 30, 56, 20)) {
                savePresetFromDialog();
                return true;
            }
            if (LayoutHelper.isMouseInRect(mouseX, mouseY, dlgX + dlgW - 62, dlgY + dlgH - 30, 52, 20)) {
                closePresetDialog();
                return true;
            }
            return true;
        }
        for (int i = 0; i < PRESET_ROWS; i++) {
            int index = presetDialogScroll + i;
            if (index >= presetDialogNames.size()) break;
            if (LayoutHelper.isMouseInRect(mouseX, mouseY, dlgX + 10, dlgY + 28 + i * 20, dlgW - 20, 19)) {
                String name = presetDialogNames.get(index);
                if (parent.overlayLoadPreset(name)) closePresetDialog();
                return true;
            }
        }
        if (LayoutHelper.isMouseInRect(mouseX, mouseY, dlgX + dlgW / 2 - 26, dlgY + dlgH - 30, 52, 20)) {
            closePresetDialog();
            return true;
        }
        return true;
    }

    private void drawPresetDialogBackdrop(DrawContext context) {
        if (presetDialog == 0) return;
        context.fill(0, 0, width, height, 0x80000000);
        context.fill(dlgX, dlgY, dlgX + dlgW, dlgY + dlgH, 0xF01E2128);
        context.drawBorder(dlgX, dlgY, dlgW, dlgH, 0xFF9AA4B2);
        String title = presetDialog == 1 ? "保存预设" : "读取预设";
        context.drawText(textRenderer, Text.literal(title), dlgX + 10, dlgY + 10, 0xFF66FFCC, false);
    }

    private void drawPresetDialog(DrawContext context, int mouseX, int mouseY) {
        if (presetDialog == 0) return;
        if (presetDialog == 1) {
            drawDialogButton(context, "保存", dlgX + dlgW - 124, dlgY + dlgH - 30, 56, mouseX, mouseY);
            drawDialogButton(context, "取消", dlgX + dlgW - 62, dlgY + dlgH - 30, 52, mouseX, mouseY);
            return;
        }
        if (presetDialogNames.isEmpty()) {
            context.drawText(textRenderer, Text.literal("暂无预设"), dlgX + 12, dlgY + 34,
                    0xFFAAAAAA, false);
        }
        for (int i = 0; i < PRESET_ROWS; i++) {
            int index = presetDialogScroll + i;
            if (index >= presetDialogNames.size()) break;
            int y = dlgY + 28 + i * 20;
            boolean hover = LayoutHelper.isMouseInRect(mouseX, mouseY, dlgX + 10, y, dlgW - 20, 19);
            context.fill(dlgX + 10, y, dlgX + dlgW - 10, y + 19,
                    hover ? 0xFF2E4A44 : 0xFF2A2F36);
            context.drawText(textRenderer, Text.literal(presetDialogNames.get(index)),
                    dlgX + 16, y + 6, hover ? 0xFF66FFCC : 0xFFDDDDDD, false);
        }
        drawDialogButton(context, "取消", dlgX + dlgW / 2 - 26, dlgY + dlgH - 30, 52, mouseX, mouseY);
    }

    private void drawDialogButton(DrawContext context, String label, int x, int y, int w,
                                  int mouseX, int mouseY) {
        boolean hover = LayoutHelper.isMouseInRect(mouseX, mouseY, x, y, w, 20);
        context.fill(x, y, x + w, y + 20, hover ? 0xFF3A5A52 : 0xFF2A2F36);
        context.drawBorder(x, y, w, 20, 0xFF66707C);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal(label), x + w / 2, y + 6,
                0xFFE0E0E0);
    }

    private void drawLineListScrollbar(DrawContext context) {
        if (textLineWidgets.size() <= COMPLEX_LINE_ROWS) return;
        int x = cxPanelX + cxPanelW - 3;
        int top = cxLineTop;
        int bottom = cxLineTop + COMPLEX_LINE_ROWS * 19;
        int viewH = bottom - top;
        int max = textLineWidgets.size() - COMPLEX_LINE_ROWS;
        int thumbH = Math.max(14, viewH * COMPLEX_LINE_ROWS / textLineWidgets.size());
        int thumbY = top + (viewH - thumbH) * complexLineScroll / Math.max(1, max);
        context.fill(x, top, x + 2, bottom, 0x40FFFFFF);
        context.fill(x, thumbY, x + 2, thumbY + thumbH, 0xFF9AA4B2);
    }

    private void drawRightScrollbar(DrawContext context) {
        if (cxRightMaxScroll <= 0) return;
        int barX = width - 3;
        int top = cxContentTop;
        int bottom = height - 18;
        int viewH = Math.max(1, bottom - top);
        int thumbH = Math.max(16, viewH * viewH / Math.max(1, cxRightContentH));
        int thumbY = top + (viewH - thumbH) * cxRightScroll / Math.max(1, cxRightMaxScroll);
        context.fill(barX, top, barX + 2, bottom, 0x40FFFFFF);
        context.fill(barX, thumbY, barX + 2, thumbY + thumbH, 0xFF9AA4B2);
    }


    private static int clampComplex(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private int complexTextWidth(String text) {
        return textRenderer == null ? text.length() * 6 : textRenderer.width(Text.literal(text));
    }

    private int complexRowHeight() {
        return height < 450 ? 15 : 18;
    }

    private int complexFieldHeight() {
        return complexRowHeight() - 2;
    }

    private void computeComplexLayout() {
        cxTopH = COMPLEX_TOP_HEIGHT;
        cxLeftW = clampComplex(width / 6, 118, 164);
        cxRightW = Math.min(clampComplex(width / 4, 190, 236), Math.max(160, width / 2));
        cxPanelX = width - cxRightW;
        cxPanelW = cxRightW;
        cxBottomH = 0;

        int rowH = complexRowHeight();
        int step = rowH + 2;
        cxCategoryY = cxTopH + 8;
        cxLineHeaderY = cxCategoryY + rowH + 4;
        cxLineTop = cxLineHeaderY + 15;
        cxContentTop = cxLineTop + COMPLEX_LINE_ROWS * 19 + 4;

        // 右侧属性面板一次性排完所有分类，超出窗口时整体滚动。
        int y = 0;
        cxBodyTitleY = y; y += 13;
        cxRow1Y = y; y += rowH + 4;
        cxRow2Y = y; y += rowH + 12;
        cxPosTitleY = y; y += 13;
        cxPosRow1 = y; y += step;
        cxPosRow2 = y; y += step;
        cxPosRow3 = y; y += step + 12;
        cxRotTitleY = y; y += 13;
        cxRotRow1 = y; y += step;
        cxRotRow2 = y; y += step;
        cxRotRow3 = y; y += step + 12;
        cxScaleTitleY = y; y += 13;
        cxScaleRow1 = y; y += step;
        cxScaleRow2 = y; y += step;
        cxScaleRow3 = y; y += step;
        cxScaleRow4 = y; y += step + 12;
        cxAlignTitleY = y; y += 13;
        cxAlignY = y; y += rowH + 10;
        cxRightContentH = y;

        int viewH = Math.max(20, height - 18 - cxContentTop);
        cxRightMaxScroll = Math.max(0, cxRightContentH - viewH);
        cxRightScroll = Math.max(0, Math.min(cxRightMaxScroll, cxRightScroll));

        int base = cxContentTop - cxRightScroll;
        cxBodyTitleY += base;
        cxRow1Y += base;
        cxRow2Y += base;
        cxPosTitleY += base;
        cxPosRow1 += base;
        cxPosRow2 += base;
        cxPosRow3 += base;
        cxRotTitleY += base;
        cxRotRow1 += base;
        cxRotRow2 += base;
        cxRotRow3 += base;
        cxScaleTitleY += base;
        cxScaleRow1 += base;
        cxScaleRow2 += base;
        cxScaleRow3 += base;
        cxScaleRow4 += base;
        cxAlignTitleY += base;
        cxAlignY += base;
    }

    private static Component coloredText(String text, int rgb) {
        return Text.literal(text).withStyle(style ->
                style.withColor(net.minecraft.network.chat.TextColor.fromRgb(rgb)));
    }

    private void addComplexWidget(AbstractWidget widget) {
        complexWidgets.add(widget);
        parent.addOverlayWidget(widget);
    }

    private void addComplexWidget(AbstractWidget widget, int y, int h) {
        addComplexWidget(widget);
        if (buildingRightContent) {
            int viewTop = cxContentTop;
            int viewBottom = height - 18;
            widget.visible = y >= viewTop && y + h <= viewBottom;
        }
    }

    private ButtonWidget complexButton(Component label, int x, int y, int w, int h, Runnable action) {
        ButtonWidget button = ButtonWidget.builderCompat(label, b -> action.run())
                .dimensions(x, y, w, h).build();
        addComplexWidget(button, y, h);
        return button;
    }

    private void rebuildWidgets() {
        rebuildComplexWidgets();
    }

    private void rebuildComplexWidgets() {
        for (AbstractWidget widget : complexWidgets) parent.removeOverlayWidget(widget);
        complexWidgets.clear();
        complexFieldsByType.clear();
        complexLineButtons.clear();
        widgetTips.clear();
        refreshAliases();
        computeComplexLayout();
        if (presetDialog != 0) {
            buildPresetDialogWidgets();
            return;
        }

        int tx = 90;
        int ty = 1;
        int limit = width - 82;
        tx = addToolbarButton(tx, ty, limit, coloredText("吸附" + (snapGrid ? "✓" : ""),
                snapGrid ? 0x66FFCC : 0xCCCCCC), () -> { snapGrid = !snapGrid; rebuildWidgets(); },
                "吸附", "开启后位置自动对齐到整格");
        tx = addToolbarButton(tx, ty, limit, coloredText("锁X", lockX ? 0xFF7777 : 0xCCCCCC),
                () -> { lockX = !lockX; rebuildWidgets(); }, "锁定 X", "开启后禁止修改 X 轴位置");
        tx = addToolbarButton(tx, ty, limit, coloredText("锁Y", lockY ? 0xFF7777 : 0xCCCCCC),
                () -> { lockY = !lockY; rebuildWidgets(); }, "锁定 Y", "开启后禁止修改 Y 轴位置");
        tx = addToolbarButton(tx, ty, limit, coloredText("锁Z", lockZ ? 0xFF7777 : 0xCCCCCC),
                () -> { lockZ = !lockZ; rebuildWidgets(); }, "锁定 Z", "开启后禁止修改 Z 轴位置");
        tx = addToolbarButton(tx, ty, limit, coloredText("图案", 0xCCCCCC), this::openComplexPattern,
                "图案", "打开图案与字体选择界面");
        addToolbarButton(tx, ty, limit, coloredText("设置", 0xCCCCCC), this::openComplexSettings,
                "设置", "打开云北路牌全局设置");


        rebuildComplexLeftPanel();
        rebuildComplexLineList();
        ButtonWidget returnButton = complexButton(Text.literal("精简模式"), 6, 1, 68, 18,
                this::closeOverlay);
        addTip(returnButton, "精简模式", "切换回精简模式，不改变默认编辑模式");
        updateComplexFieldValues();
    }

    private Component categoryLabel(String name, Category category) {
        boolean active = parent.overlayCategory() == category;
        return coloredText((active ? "●" : "") + name, active ? 0x66FFCC : 0xCCCCCC);
    }

    private int addToolbarButton(int x, int y, int limit, Component label, Runnable action, String... tip) {
        int w = Math.max(34, complexTextWidth(label.getString()) + 12);
        if (x + w > limit) return x;
        ButtonWidget button = complexButton(label, x, y, w, 18, action);
        if (tip.length > 0) addTip(button, tip[0], java.util.Arrays.copyOfRange(tip, 1, tip.length));
        return x + w + 3;
    }

    private void addTip(AbstractWidget widget, String title, String... descriptions) {
        if (widget == null) return;
        String[] parts = new String[descriptions.length + 1];
        parts[0] = title;
        System.arraycopy(descriptions, 0, parts, 1, descriptions.length);
        widgetTips.put(widget, parts);
    }

    private void openComplexPattern() {
        PatternAndFontOverlay.targetScreen = parent;
        PatternAndFontOverlay.isVisible = true;
        PatternAndFontOverlay.selectSidebarTop(PatternAndFontOverlay.NAV_TOP_HOME);
    }

    private void openComplexSettings() {
        SignGlobalSettingsOverlay.open(parent);
    }

    private TextLineData complexSelectedData() {
        return selectedIndex >= 0 && selectedIndex < textLineWidgets.size()
                ? textLineWidgets.get(selectedIndex).data : null;
    }

    private void rebuildComplexLeftPanel() {
        int pad = 6;
        int gap = 3;
        int rowH = complexRowHeight();
        Category[] order = {Category.FONT, Category.POSITION, Category.ROTATION, Category.SCALE, Category.ALIGN};
        String[] names = {"字体", "位移", "旋转", "缩放", "对齐"};
        int tabW = Math.max(24, (cxPanelW - pad * 2 - gap * 4) / 5);
        Category current = parent.overlayCategory();
        for (int i = 0; i < order.length; i++) {
            Category category = order[i];
            ButtonWidget tab = complexButton(
                    coloredText(names[i], current == category ? 0x66FFCC : 0xBBBBBB),
                    cxPanelX + pad + i * (tabW + gap), cxCategoryY, tabW, rowH,
                    () -> selectCategory(category));
            addTip(tab, names[i], "切换左侧属性分类");
        }

        TextLineData sel = complexSelectedData();
        // 所有分类的控件一次性铺开，由右侧滚动条滚动。
        buildingRightContent = true;
        rebuildFontPanel(sel, pad, gap, rowH);
        addComplexValueRow(0, "X", cxPosRow1);
        addComplexValueRow(1, "Y", cxPosRow2);
        addComplexValueRow(4, "Z", cxPosRow3);
        addComplexValueRow(5, "X", cxRotRow1);
        addComplexValueRow(6, "Y", cxRotRow2);
        addComplexValueRow(7, "Z", cxRotRow3);
        addComplexValueRow(2, "尺寸", cxScaleRow1);
        addComplexValueRow(8, "X", cxScaleRow2);
        addComplexValueRow(9, "Y", cxScaleRow3);
        addComplexValueRow(10, "Z", cxScaleRow4);
        rebuildAlignPanel(sel, pad, rowH);
        buildingRightContent = false;
    }

    private void rebuildFontPanel(TextLineData sel, int pad, int gap, int rowH) {
        int bw = 20;
        int bx = cxPanelX + pad;
        ButtonWidget boldBtn = complexButton(Text.literal("B").withStyle(s -> s.withBold(true)), bx, cxRow1Y, bw, rowH,
                () -> complexFormatToggle(d -> d.setBold(!d.isBold())));
        addTip(boldBtn, "加粗", "切换当前文本行加粗");
        bx += bw + gap;
        ButtonWidget italicBtn = complexButton(Text.literal("I").withStyle(s -> s.withItalic(true)), bx, cxRow1Y, bw, rowH,
                () -> complexFormatToggle(d -> d.setItalic(!d.isItalic())));
        addTip(italicBtn, "斜体", "切换当前文本行斜体");
        bx += bw + gap;
        ButtonWidget underlineBtn = complexButton(Text.literal("U").withStyle(s -> s.withUnderlined(true)), bx, cxRow1Y, bw, rowH,
                () -> complexFormatToggle(d -> d.setUnderline(!d.isUnderline())));
        addTip(underlineBtn, "下划线", "切换当前文本行下划线");
        bx += bw + gap;
        ButtonWidget sizeBtn = complexButton(Text.literal("S"), bx, cxRow1Y, bw, rowH, () -> complexStepValue(2, 1));
        addTip(sizeBtn, "字号", "点击增大字号，可在“缩放”分类精确输入");
        bx += bw + gap;
        ButtonWidget textColorBtn = complexButton(coloredText("■", complexColorOf(3)), bx, cxRow1Y, 30, rowH,
                () -> complexColorAction(3));
        addTip(textColorBtn, "文本颜色", "左键切换颜色，Ctrl+点击打开色盘");
        bx += 30 + gap;
        ButtonWidget clearBtn = complexButton(Text.literal("✕"), bx, cxRow1Y, bw, rowH, this::complexClearFormat);
        addTip(clearBtn, "清空格式", "重置颜色、字号、加粗、斜体、下划线、阴影、描边与对齐");

        int row2W = (cxPanelW - pad * 2 - gap * 2) / 3;
        ButtonWidget shadowBtn = complexButton(coloredText("阴影", sel != null && sel.isShadow() ? 0x66FFCC : 0xCCCCCC),
                cxPanelX + pad, cxRow2Y, row2W, rowH, () -> complexFormatToggle(d -> d.setShadow(!d.isShadow())));
        addTip(shadowBtn, "阴影", "原版文字阴影，点击开关");
        ButtonWidget outlineBtn = complexButton(coloredText("描边", sel != null && sel.isOutline() ? 0x66FFCC : 0xCCCCCC),
                cxPanelX + pad + row2W + gap, cxRow2Y, row2W, rowH,
                () -> complexFormatToggle(d -> d.setOutline(!d.isOutline())));
        addTip(outlineBtn, "描边", "点击开关文字描边");
        ButtonWidget glowBtn = complexButton(coloredText("发光", sel != null && sel.isGlowing() ? 0x66FFCC : 0xCCCCCC),
                cxPanelX + pad + (row2W + gap) * 2, cxRow2Y, row2W, rowH,
                () -> complexFormatToggle(d -> d.setGlowing(!d.isGlowing())));
        addTip(glowBtn, "发光", "点击开关文字发光效果");

    }

    private void rebuildAlignPanel(TextLineData sel, int pad, int rowH) {
        String align = sel == null ? "对齐方式"
                : "对齐：" + getHAlignText(sel.getAlignment().hAlign) + "/" + getVAlignText(sel.getAlignment().vAlign);
        ButtonWidget alignBtn = complexButton(Text.literal(align), cxPanelX + pad, cxAlignY,
                cxPanelW - pad * 2, rowH, this::complexCycleAlign);
        addTip(alignBtn, "对齐方式", "依次切换水平、垂直对齐");
    }

    private void addComplexValueRow(int type, String label, int y) {
        int pad = 6;
        int labelW = 30;
        int btnW = 16;
        int fh = complexFieldHeight();
        int fx = cxPanelX + pad + labelW;
        int fw = Math.max(30, cxPanelW - pad * 2 - labelW - btnW * 2 - 4);
        String valueName = complexValueName(type);
        ButtonWidget minus = complexButton(Text.literal("−"), fx, y + 1, btnW, fh,
                () -> complexStepValue(type, -1));
        addTip(minus, valueName, "减少数值", "Shift 大步长，Alt 精细步长");
        TextFieldWidget field = new TextFieldWidget(textRenderer, fx + btnW + 2, y, fw, fh,
                Text.literal(label));
        field.setMaxLength(16);
        field.setText(formatComplexValue(complexSelectedData(), type));
        field.setChangedListener(text -> {
            if (!complexFieldSuppress) applyComplexField(type, text);
        });
        addComplexWidget(field, y, fh);
        addTip(field, valueName, "可直接输入精确数值");
        complexFieldsByType.put(type, field);
        ButtonWidget plus = complexButton(Text.literal("+"), fx + btnW + 2 + fw + 2, y + 1, btnW, fh,
                () -> complexStepValue(type, 1));
        addTip(plus, valueName, "增加数值", "Shift 大步长，Alt 精细步长");
    }

    private static String complexValueName(int type) {
        return switch (type) {
            case 0 -> "X 位移";
            case 1 -> "Y 位移";
            case 4 -> "Z 位移";
            case 5 -> "X 旋转";
            case 6 -> "Y 旋转";
            case 7 -> "Z 旋转";
            case 8 -> "X 缩放";
            case 9 -> "Y 缩放";
            case 10 -> "Z 缩放";
            case 2 -> "字号";
            default -> "数值";
        };
    }

    private int complexColorOf(int type) {
        TextLineData data = complexSelectedData();
        if (data == null) return 0xFFFFFF;
        return type == 3 ? data.getColor() : data.getOutlineColor();
    }

    private String formatComplexValue(TextLineData data, int type) {
        if (data == null) return "0";
        return switch (type) {
            case 0 -> fmt(data.getXOffset());
            case 1 -> fmt(data.getYOffset());
            case 4 -> fmt(data.getZOffset());
            case 5 -> fmt(data.getRotX());
            case 6 -> fmt(data.getRotY());
            case 7 -> fmt(data.getRotZ());
            case 8 -> fmt(data.getScaleX() * SCALE_DISPLAY_FACTOR);
            case 9 -> fmt(data.getScaleY() * SCALE_DISPLAY_FACTOR);
            case 10 -> fmt(data.getScaleZ() * SCALE_DISPLAY_FACTOR);
            case 2 -> fmt(data.getFontSize() * SCALE_DISPLAY_FACTOR);
            default -> "0";
        };
    }

    private float complexDisplayValue(TextLineData data, int type) {
        return switch (type) {
            case 0 -> data.getXOffset();
            case 1 -> data.getYOffset();
            case 4 -> data.getZOffset();
            case 5 -> data.getRotX();
            case 6 -> data.getRotY();
            case 7 -> data.getRotZ();
            case 8 -> data.getScaleX() * SCALE_DISPLAY_FACTOR;
            case 9 -> data.getScaleY() * SCALE_DISPLAY_FACTOR;
            case 10 -> data.getScaleZ() * SCALE_DISPLAY_FACTOR;
            case 2 -> data.getFontSize() * SCALE_DISPLAY_FACTOR;
            default -> 0f;
        };
    }

    private void complexSetValue(TextLineData data, int type, float value) {
        switch (type) {
            case 0 -> { if (!lockX) data.setXOffset(value); }
            case 1 -> { if (!lockY) data.setYOffset(value); }
            case 4 -> { if (!lockZ) data.setZOffset(value); }
            case 5 -> data.setRotX(value);
            case 6 -> data.setRotY(value);
            case 7 -> data.setRotZ(value);
            case 8 -> data.setScaleX(Math.max(0.1f, value / SCALE_DISPLAY_FACTOR));
            case 9 -> data.setScaleY(Math.max(0.1f, value / SCALE_DISPLAY_FACTOR));
            case 10 -> data.setScaleZ(Math.max(0.1f, value / SCALE_DISPLAY_FACTOR));
            case 2 -> data.setFontSize(Math.max(0.1f, value / SCALE_DISPLAY_FACTOR));
            default -> { }
        }
    }

    private static boolean isComplexPositionType(int type) {
        return type == 0 || type == 1 || type == 4;
    }

    private float complexStepSize(int type) {
        float step;
        if (isComplexPositionType(type)) step = 0.25f;
        else if (type >= 5 && type <= 7) step = 1f;
        else step = 0.25f;
        if (hasShiftDown()) step *= 4f;
        if (hasAltDown()) step *= 0.25f;
        return step;
    }

    private void complexStepValue(int type, int dir) {
        if (selectedIndex < 0 || selectedIndex >= textLineWidgets.size()) return;
        float step = complexStepSize(type);
        for (int index : selectedTargets()) {
            TextLineData data = textLineWidgets.get(index).data;
            float value = complexDisplayValue(data, type) + step * dir;
            if (snapGrid && isComplexPositionType(type)) value = Math.round(value);
            complexSetValue(data, type, value);
        }
        syncAndUpdateClient();
        sendUpdateToServer();
        updateComplexFieldValues();
    }

    private void applyComplexField(int type, String text) {
        if (selectedIndex < 0 || selectedIndex >= textLineWidgets.size()) return;
        String trimmed = text == null ? "" : text.trim();
        if (trimmed.isEmpty() || trimmed.equals("-") || trimmed.equals(".") || trimmed.equals("-.")) return;
        float value;
        try {
            value = Float.parseFloat(trimmed);
        } catch (NumberFormatException e) {
            return;
        }
        if (!Float.isFinite(value)) return;
        for (int index : selectedTargets()) {
            complexSetValue(textLineWidgets.get(index).data, type, value);
        }
        syncAndUpdateClient();
        sendUpdateToServer();
    }

    private void updateComplexFieldValues() {
        TextLineData data = complexSelectedData();
        if (data == null || complexFieldsByType.isEmpty()) return;
        complexFieldSuppress = true;
        for (var entry : complexFieldsByType.entrySet()) {
            TextFieldWidget field = entry.getValue();
            if (field != null) field.setText(formatComplexValue(data, entry.getKey()));
        }
        complexFieldSuppress = false;
    }

    private void complexFormatToggle(java.util.function.Consumer<TextLineData> action) {
        if (selectedIndex < 0 || selectedIndex >= textLineWidgets.size()) return;
        for (int index : selectedTargets()) action.accept(textLineWidgets.get(index).data);
        syncAndUpdateClient();
        sendUpdateToServer();
        rebuildWidgets();
    }

    private void complexClearFormat() {
        if (selectedIndex < 0 || selectedIndex >= textLineWidgets.size()) return;
        for (int index : selectedTargets()) {
            TextLineData data = textLineWidgets.get(index).data;
            data.setBold(false);
            data.setItalic(false);
            data.setUnderline(false);
            data.setShadow(false);
            data.setOutline(false);
            data.setColor(0xFFFFFF);
            data.setFontSize(1.0f);
            data.setAlignment(CustomSignBlockEntity.TextAlignment.CENTER_CENTER);
        }
        syncAndUpdateClient();
        sendUpdateToServer();
        rebuildWidgets();
    }

    private void complexColorAction(int type) {
        if (selectedIndex < 0 || selectedIndex >= textLineWidgets.size()) return;
        if (hasControlDown()) {
            openColorPickerForType(type);
            return;
        }
        cycleColorByType(type, 1);
        rebuildWidgets();
    }

    private void complexCycleAlign() {
        if (selectedIndex < 0 || selectedIndex >= textLineWidgets.size()) return;
        TextLineData data = textLineWidgets.get(selectedIndex).data;
        int h = data.getAlignment().hAlign + 1;
        int v = data.getAlignment().vAlign;
        if (h > 2) { h = 0; v = (v + 1) % 3; }
        for (int index : selectedTargets()) {
            textLineWidgets.get(index).data.setAlignment(getAlignment(h, v));
        }
        syncAndUpdateClient();
        sendUpdateToServer();
        rebuildWidgets();
    }

    private int complexLineVisibleRows() {
        return COMPLEX_LINE_ROWS;
    }

    private void rebuildComplexLineList() {
        if (!showLineList) return;
        int rx = cxPanelX + 6;
        int rw = cxPanelW - 12;
        int btnW = 20;
        int headerY = cxLineHeaderY;
        ButtonWidget savePreset = complexButton(Text.literal("存"), rx, headerY, btnW, 14,
                () -> openPresetDialog(1));
        addTip(savePreset, "保存预设", "把当前选中的文本行保存为预设");
        ButtonWidget loadPreset = complexButton(Text.literal("读"), rx + btnW + 3, headerY, btnW, 14,
                () -> openPresetDialog(2));
        addTip(loadPreset, "读取预设", "从预设中追加文本行");

        int triW = btnW / 2;
        ButtonWidget addMenuButton = complexButton(Text.literal("▼"), rx + rw - triW, headerY, triW, 14,
                () -> addMenuOpen = !addMenuOpen);
        addTip(addMenuButton, "添加内容", "普通文本行 / 矩形 / 图片 / 轮播容器 / 滚动容器");
        int plusX = rx + rw - triW - 3 - btnW;
        ButtonWidget addLineButton = complexButton(Text.literal("+"), plusX, headerY, btnW, 14,
                () -> addTextLineWidget("Text"));
        addTip(addLineButton, "添加文本行", "直接追加一条普通文本行");
        complexButton(Text.literal("复"), plusX - btnW - 3, headerY, btnW, 14,
                this::duplicateSelectedLine);
        complexButton(Text.literal("×"), plusX - btnW * 2 - 6, headerY, btnW, 14, () -> {
            if (selectedIndex >= 0 && selectedIndex < textLineWidgets.size()) requestDeleteLine(selectedIndex);
        });

        int visible = complexLineVisibleRows();
        complexLineScroll = Math.max(0, Math.min(complexLineScroll,
                Math.max(0, textLineWidgets.size() - visible)));
        int rowH = 19;
        for (int i = 0; i < visible; i++) {
            int index = complexLineScroll + i;
            if (index >= textLineWidgets.size()) break;
            String label = (index + 1) + ". " + lineButtonLabel(blockEntity.resolvePlaceholders(
                    textLineWidgets.get(index).data.getText()));
            if (label.endsWith(". ")) label += "(空行)";
            label = fitLabel(label, rw - 8);
            final int select = index;
            ButtonWidget button = ButtonWidget.builderCompat(Text.literal(label), b -> {
                selectOnlyLine(select);
                refreshSelectionUi();
            }).dimensions(rx, cxLineTop + i * rowH, rw, rowH - 1).build();
            addComplexWidget(button, cxLineTop + i * rowH, rowH - 1);
            complexLineButtons.add(button);
        }
    }

    private int complexViewAt(double mouseX, double mouseY) {
        computeComplexLayout();
        int vx = 2;
        int vw = cxLeftW - 4;
        int vy = cxTopH + 2;
        int vh = height - vy - 2;
        int gap = 4;
        int tileH = (vh - gap * 4) / 3;
        if (tileH <= 20) return -1;
        for (int i = 0; i < 3; i++) {
            int y = vy + gap + i * (tileH + gap);
            if (mouseX >= vx && mouseX < vx + vw && mouseY >= y && mouseY < y + tileH) return i;
        }
        return -1;
    }

    private boolean isOverPanelInternal(double mouseX, double mouseY) {
        computeComplexLayout();
        if (mouseY < cxTopH) return true;
        if (mouseX < cxLeftW) return true;
        return mouseX >= cxPanelX;
    }

    private static int complexViewAxisA(int view) {
        return view == 1 ? 4 : 0;
    }

    private static int complexViewAxisB(int view) {
        return view == 0 ? 4 : 1;
    }

    private boolean beginComplexViewDrag(int view, double mouseX, double mouseY) {
        if (selectedIndex < 0 || selectedIndex >= textLineWidgets.size()) return false;
        complexDragView = view;
        complexDragStartX = mouseX;
        complexDragStartY = mouseY;
        complexDragStarts.clear();
        int typeA = complexViewAxisA(view);
        int typeB = complexViewAxisB(view);
        for (int index : selectedTargets()) {
            TextLineData data = textLineWidgets.get(index).data;
            complexDragStarts.put(index, new float[]{
                    complexDisplayValue(data, typeA), complexDisplayValue(data, typeB)});
        }
        releaseGizmo();
        return true;
    }

    private void updateComplexViewDrag(double mouseX, double mouseY) {
        if (complexDragView < 0) return;
        int typeA = complexViewAxisA(complexDragView);
        int typeB = complexViewAxisB(complexDragView);
        float ppm = 4f * complexViewZoom[complexDragView];
        float deltaA = (float) ((mouseX - complexDragStartX) / ppm);
        float deltaB = (float) ((mouseY - complexDragStartY) / ppm);
        if (complexDragView != 0) deltaB = -deltaB;
        for (var entry : complexDragStarts.entrySet()) {
            int index = entry.getKey();
            if (index < 0 || index >= textLineWidgets.size()) continue;
            TextLineData data = textLineWidgets.get(index).data;
            float a = entry.getValue()[0] + deltaA;
            float b = entry.getValue()[1] + deltaB;
            if (snapGrid) {
                a = Math.round(a);
                b = Math.round(b);
            } else {
                a = Math.round(a * 2f) / 2f;
                b = Math.round(b * 2f) / 2f;
            }
            complexSetValue(data, typeA, a);
            complexSetValue(data, typeB, b);
        }
        syncAndUpdateClient();
        updateComplexFieldValues();
    }

    private void renderOverlay(DrawContext context, int mouseX, int mouseY, float delta) {
        computeComplexLayout();
        context.fill(0, 0, width, cxTopH, 0xF01E2128);
        context.drawBorder(0, 0, width, cxTopH, 0xFF9AA4B2);
        context.fill(cxPanelX, cxTopH, width, height, 0xE61E2128);
        context.drawBorder(cxPanelX, cxTopH, cxPanelW, height - cxTopH, 0xFF9AA4B2);

        context.enableScissor(cxPanelX, cxContentTop, width, height - 18);
        drawComplexSection(context, "字体与颜色", cxBodyTitleY);
        drawComplexSection(context, "位置偏移", cxPosTitleY);
        drawComplexRowLabel(context, "X", cxPosRow1);
        drawComplexRowLabel(context, "Y", cxPosRow2);
        drawComplexRowLabel(context, "Z", cxPosRow3);
        drawComplexSection(context, "旋转角度", cxRotTitleY);
        drawComplexRowLabel(context, "X", cxRotRow1);
        drawComplexRowLabel(context, "Y", cxRotRow2);
        drawComplexRowLabel(context, "Z", cxRotRow3);
        drawComplexSection(context, "缩放尺寸", cxScaleTitleY);
        drawComplexRowLabel(context, "尺寸", cxScaleRow1);
        drawComplexRowLabel(context, "X", cxScaleRow2);
        drawComplexRowLabel(context, "Y", cxScaleRow3);
        drawComplexRowLabel(context, "Z", cxScaleRow4);
        drawComplexSection(context, "对齐方式", cxAlignTitleY);
        context.disableScissor();
        drawRightScrollbar(context);

        drawComplexViews(context);
        context.drawText(textRenderer, Text.literal("文本行"), cxPanelX + 54, cxLineHeaderY + 3,
                0xFFCCCCCC, false);

        drawPresetDialogBackdrop(context);
        parent.renderOverlayWidgetsOnly(context, mouseX, mouseY, delta);
        drawPresetDialog(context, mouseX, mouseY);
        drawAddMenu(context, mouseX, mouseY);
        drawWidgetTooltips(context, mouseX, mouseY);

        for (int i = 0; i < complexLineButtons.size(); i++) {
            int index = complexLineScroll + i;
            if (index == selectedIndex) {
                ButtonWidget button = complexLineButtons.get(i);
                context.drawBorder(button.getX() - 1, button.getY() - 1,
                        button.getWidth() + 2, button.getHeight() + 2, 0xFF66FFCC);
            }
        }
        drawLineListScrollbar(context);
        if (textLineWidgets.isEmpty()) {
            context.drawCenteredTextWithShadow(textRenderer,
                    Text.literal("暂无文本行，点击 + 添加文本"),
                    cxPanelX + cxPanelW / 2, cxLineTop + 22, 0xFFAAAAAA);
        }

        for (int index : selectedLineIndices) {
            if (index == selectedIndex) continue;
            float[] rect = TextGizmo.lineRect(index);
            if (rect == null) continue;
            int x = Math.round(rect[0]);
            int y = Math.round(rect[1]);
            int w = Math.max(1, Math.round(rect[2] - rect[0]));
            int h = Math.max(1, Math.round(rect[3] - rect[1]));
            context.drawBorder(x, y, w, h, 0xFF55AAFF);
        }

        if (boxSelecting) {
            int x0 = (int) Math.min(boxStartX, boxCurrentX);
            int y0 = (int) Math.min(boxStartY, boxCurrentY);
            int x1 = (int) Math.max(boxStartX, boxCurrentX);
            int y1 = (int) Math.max(boxStartY, boxCurrentY);
            context.fill(x0, y0, x1, y1, 0x3344AAFF);
            context.drawBorder(x0, y0, Math.max(1, x1 - x0), Math.max(1, y1 - y0), 0xFF66CCFF);
        }

        if (selectedLineIndices.size() > 1) {
            String hint = "已选 " + selectedLineIndices.size() + " 项 · Shift+左键增减选择 · 拖拽框选 · 右键拖动视角";
            int badgeWidth = textRenderer.width(Text.literal(hint)) + 10;
            context.fill(5, 5, 5 + badgeWidth, 9 + textRenderer.lineHeight, 0xAA222233);
            context.drawBorder(5, 5, badgeWidth, textRenderer.lineHeight + 4, 0xFF66FFCC);
            context.drawText(textRenderer, Text.literal(hint), 10, 7, 0xFF66FFCC, false);
        }

        String tip = "三视图拖拽微调 · 滚轮缩放视图 · 方向键微调 · 右键拖动视角";
        context.drawText(textRenderer, Text.literal(tip), cxPanelX + 6,
                height - 12, 0xFFAAAAAA, false);
    }

    private void drawComplexSection(DrawContext context, String text, int y) {
        context.drawText(textRenderer, Text.literal(text), cxPanelX + 6, y, 0xFF88CCFF, false);
    }

    private void drawComplexRowLabel(DrawContext context, String text, int rowY) {
        context.drawText(textRenderer, Text.literal(text), cxPanelX + 6,
                rowY + (complexRowHeight() - textRenderer.lineHeight) / 2, 0xFFCCCCCC, false);
    }

    private void drawComplexViews(DrawContext context) {
        context.fill(0, cxTopH, cxLeftW, height, 0xE612151A);
        context.drawBorder(0, cxTopH, cxLeftW, height - cxTopH, 0xFF9AA4B2);
        int vx = 2;
        int vw = cxLeftW - 4;
        int vy = cxTopH + 2;
        int vh = height - vy - 2;
        int gap = 4;
        int tileH = (vh - gap * 4) / 3;
        if (tileH <= 20) return;
        for (int i = 0; i < 3; i++) {
            int y = vy + gap + i * (tileH + gap);
            drawComplexView(context, i, vx, y, vw, tileH);
        }
    }

    private void drawComplexView(DrawContext context, int index, int x, int y, int w, int h) {
        context.fill(x, y, x + w, y + h, 0xFF12151A);
        context.drawBorder(x, y, w, h, 0xFF55606C);
        context.drawText(textRenderer, Text.literal(COMPLEX_VIEW_TITLES[index]), x + 4, y + 3,
                0xFF66FFCC, false);
        String zoom = String.format(java.util.Locale.ROOT, "%.2f×", complexViewZoom[index]);
        context.drawText(textRenderer, Text.literal(zoom), x + w - 4 - complexTextWidth(zoom), y + 3,
                0xFFCCCCCC, false);

        int gx0 = x + 4, gx1 = x + w - 4;
        int gy0 = y + 16, gy1 = y + h - 4;
        int cx = (gx0 + gx1) / 2, cy = (gy0 + gy1) / 2;
        context.enableScissor(gx0, gy0, gx1, gy1);
        int step = Math.max(8, Math.round(16f * complexViewZoom[index]));
        for (int gx = cx; gx <= gx1; gx += step) {
            context.fill(gx, gy0, gx + 1, gy1, 0x22FFFFFF);
            int mirror = cx - (gx - cx);
            if (gx != cx) context.fill(mirror, gy0, mirror + 1, gy1, 0x22FFFFFF);
        }
        for (int gy = cy; gy <= gy1; gy += step) {
            context.fill(gx0, gy, gx1, gy + 1, 0x22FFFFFF);
            int mirror = cy - (gy - cy);
            if (gy != cy) context.fill(gx0, mirror, gx1, mirror + 1, 0x22FFFFFF);
        }

        TextLineData data = complexSelectedData();
        if (data != null) {
            int typeA = complexViewAxisA(index);
            int typeB = complexViewAxisB(index);
            float a = complexDisplayValue(data, typeA);
            float b = complexDisplayValue(data, typeB);
            float ppm = 4f * complexViewZoom[index];
            int px = Math.round(cx + a * ppm);
            int py = Math.round(cy + (index == 0 ? b * ppm : -b * ppm));
            int colorA = 0xFFFF6666;
            int colorB = index == 0 ? 0xFF66AAFF : 0xFF66FF99;
            context.fill(px - 24, py, px + 25, py + 1, colorA);
            context.fill(px, py - 24, px + 1, py + 25, colorB);
            context.fill(px - 27, py - 3, px - 21, py + 3, colorA);
            context.fill(px + 21, py - 3, px + 27, py + 3, colorA);
            context.fill(px - 3, py - 27, px + 3, py - 21, colorB);
            context.fill(px - 3, py + 21, px + 3, py + 27, colorB);
            context.drawBorder(px - 9, py - 9, 18, 18, 0xFFFFFFFF);
            context.drawText(textRenderer, Text.literal(index == 1 ? "Z" : "X"),
                    px + 29, py - 4, colorA, false);
            context.drawText(textRenderer, Text.literal(index == 0 ? "Z" : "Y"),
                    px - 16, py + 29, colorB, false);
        }
        context.disableScissor();
    }

}

