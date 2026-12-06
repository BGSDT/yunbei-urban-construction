package com.beigu.yunbeiuc.screen;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

public class TextFieldWidget extends EditBox {
    public TextFieldWidget(Font font, int x, int y, int width, int height, Component label) {
        super(font, x, y, width, height, label);
    }

    public String getText() { return super.getValue(); }
    public void setText(String value) { super.setValue(value); }
    public void setChangedListener(Consumer<String> listener) { super.setResponder(listener); }
    public void setPlaceholder(Component placeholder) { super.setHint(placeholder); }
    public void setPosition(int x, int y) { super.setX(x); super.setY(y); }

    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        extractRenderState(context.getGraphics(), mouseX, mouseY, delta);
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return super.keyPressed(new KeyEvent(keyCode, scanCode, modifiers));
    }

    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        return super.keyReleased(new KeyEvent(keyCode, scanCode, modifiers));
    }
}
