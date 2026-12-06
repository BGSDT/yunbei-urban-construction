package com.beigu.yunbeiuc.screen;

import com.beigu.yunbeiuc.api.ApiCompat;
import com.beigu.yunbeiuc.api.text.Text;
import com.beigu.yunbeiuc.entity.CustomSignBlockEntity;
import com.beigu.yunbeiuc.util.EditorModeSettings;
import net.minecraft.client.Minecraft;

/**
 * 首次使用时的编辑模式选择界面。
 */
public class EditorModeSelectScreen extends Screen {

    private final CustomSignBlockEntity blockEntity;

    private int panelX, panelY, panelW, panelH;
    private int cardW, cardH, card1X, card2X, cardY;

    public EditorModeSelectScreen(CustomSignBlockEntity blockEntity) {
        super(Text.literal("选择编辑模式"));
        this.blockEntity = blockEntity;
    }

    @Override
    protected void init() {
        super.init();
        panelW = Math.min(600, this.width - 40);
        panelH = Math.min(320, this.height - 40);
        panelX = (this.width - panelW) / 2;
        panelY = (this.height - panelH) / 2;
        cardW = (panelW - 36) / 2;
        cardH = panelH - 84;
        card1X = panelX + 12;
        card2X = card1X + cardW + 12;
        cardY = panelY + 40;

        this.addDrawableChild(ButtonWidget.builderCompat(Text.literal("使用精简模式"),
                b -> choose(false)).dimensions(card1X + 12, cardY + cardH - 30, cardW - 24, 20).build());
        this.addDrawableChild(ButtonWidget.builderCompat(Text.literal("使用专业模式"),
                b -> choose(true)).dimensions(card2X + 12, cardY + cardH - 30, cardW - 24, 20).build());
    }

    private void choose(boolean complex) {
        EditorModeSettings.setMode(complex ? EditorModeSettings.Mode.COMPLEX : EditorModeSettings.Mode.SIMPLE);
        TextDisplayScreen screen = new TextDisplayScreen(blockEntity);
        ApiCompat.setScreen(Minecraft.getInstance(), screen);
        if (complex) {
            Minecraft.getInstance().execute(() -> {
                if (ApiCompat.currentScreen(Minecraft.getInstance()) == screen) ComplexEditorOverlay.open(screen);
            });
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0xB0101418);
        context.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0xF01E2128);
        context.drawBorder(panelX, panelY, panelW, panelH, 0xFF9AA4B2);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("选择编辑模式"),
                panelX + panelW / 2, panelY + 12, 0xFF66FFCC);
        context.drawCenteredTextWithShadow(textRenderer,
                Text.literal("首次使用选择后会自动记住，可在编辑器中随时切换"),
                panelX + panelW / 2, panelY + 26, 0xFFAAAAAA);

        drawCard(context, card1X, cardY, cardW, cardH, "精简模式", false);
        drawCard(context, card2X, cardY, cardW, cardH, "专业模式", true);

        super.render(context, mouseX, mouseY, delta);
    }

    private void drawCard(DrawContext context, int x, int y, int w, int h, String title, boolean complex) {
        context.fill(x, y, x + w, y + h, 0xFF151A20);
        context.drawBorder(x, y, w, h, 0xFF55606C);
        context.drawText(textRenderer, Text.literal(title), x + 10, y + 7, 0xFF66FFCC, false);
        int px = x + 8, py = y + 22, pw = w - 16, ph = h - 60;
        context.fill(px, py, px + pw, py + ph, 0xFF2A2F36);
        context.drawBorder(px, py, pw, ph, 0xFF66707C);
        if (complex) drawComplexPreview(context, px, py, pw, ph);
        else drawSimplePreview(context, px, py, pw, ph);
    }

    private void drawSimplePreview(DrawContext context, int x, int y, int w, int h) {
        context.fill(x + 4, y + 4, x + w - 4, y + 20, 0xFF3A4048);
        context.drawText(textRenderer, Text.literal("文本行标签"), x + 8, y + 7, 0xFFB8C4D0, false);
        context.fill(x + 4, y + h - 34, x + w - 4, y + h - 4, 0xFF343A44);
        context.fill(x + 8, y + h - 29, x + w - 8, y + h - 18, 0xFF1A1E24);
        context.drawText(textRenderer, Text.literal("文本内容输入"), x + 11, y + h - 28, 0xFF8A96A4, false);
        context.drawText(textRenderer, Text.literal("位移  旋转  缩放  字体  对齐"),
                x + 8, y + h - 14, 0xFF66FFCC, false);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("世界视图"),
                x + w / 2, y + h / 2 - 8, 0xFF7F8A96);
    }

    private void drawComplexPreview(DrawContext context, int x, int y, int w, int h) {
        int leftW = Math.max(30, w / 4);
        int rightW = Math.max(26, w / 5);
        int bottomH = Math.max(24, h / 4);
        context.fill(x, y, x + leftW, y + h, 0xFF262C34);
        context.fill(x + w - rightW, y, x + w, y + h, 0xFF262C34);
        context.fill(x, y, x + w, y + 12, 0xFF3A4048);
        context.fill(x + leftW + 2, y + h - bottomH, x + w - rightW - 2, y + h, 0xFF20252C);
        context.drawText(textRenderer, Text.literal("属性"), x + 3, y + 3, 0xFFB8C4D0, false);
        context.drawText(textRenderer, Text.literal("文本行"), x + w - rightW + 3, y + 3, 0xFFB8C4D0, false);
        int vw = (w - leftW - rightW - 8) / 3;
        for (int i = 0; i < 3; i++) {
            int vx = x + leftW + 2 + i * (vw + 2);
            context.drawBorder(vx, y + h - bottomH + 3, vw - 2, bottomH - 6, 0xFF66707C);
            context.drawCenteredTextWithShadow(textRenderer, Text.literal(i == 0 ? "上" : i == 1 ? "右" : "前"),
                    vx + (vw - 2) / 2, y + h - bottomH + 6, 0xFF66FFCC);
        }
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("世界视图 + Gizmo"),
                x + leftW + (w - leftW - rightW) / 2, y + h / 2 - bottomH / 2, 0xFF7F8A96);
    }

    @Override
    public boolean shouldPauseCompat() {
        return false;
    }
}
