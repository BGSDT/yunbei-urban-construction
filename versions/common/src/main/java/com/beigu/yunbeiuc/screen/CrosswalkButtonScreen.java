package com.beigu.yunbeiuc.screen;

import com.beigu.yunbeiuc.api.gui.GuiPlatform;
import com.beigu.yunbeiuc.api.mapper.VersionServices;
import com.beigu.yunbeiuc.api.network.NetworkCompat;
import com.beigu.yunbeiuc.api.text.Text;
import com.beigu.yunbeiuc.entity.CrosswalkButtonBlockEntity;
import com.beigu.yunbeiuc.entity.CrosswalkButtonBlockEntity.ButtonAction;
import com.beigu.yunbeiuc.entity.CrosswalkButtonBlockEntity.Target;
import com.beigu.yunbeiuc.entity.TrafficLightsBlockEntity;
import com.beigu.yunbeiuc.network.CrosswalkButtonConfigUpdatePacket;
import com.beigu.yunbeiuc.network.ModMessages;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class CrosswalkButtonScreen extends Screen {
    private static final GuiPlatform GUI = VersionServices.gui();
    private static final int PANEL_WIDTH = 292;
    private static final int PHASE_PANEL_HEIGHT = 190;
    private static final int ROW_HEIGHT = 23;

    private final BlockPos pos;
    private final List<TargetDraft> drafts = new ArrayList<>();
    private int targetPhase = 1;
    private String wait = "0";
    private boolean phaseMode;
    private int phaseCount;
    private boolean draggingPhase;

    private TextFieldWidget waitField;
    private Component errorMessage;

    private static final class TargetDraft {
        String marker;
        ButtonAction action;
        String duration;

        TargetDraft(String marker, ButtonAction action, String duration) {
            this.marker = marker == null ? "" : marker;
            this.action = action == null ? ButtonAction.RED : action;
            this.duration = duration == null ? "10" : duration;
        }
    }

    public CrosswalkButtonScreen(BlockPos pos) {
        super(titleFor(pos));
        this.pos = pos;
        Minecraft client = Minecraft.getInstance();
        if (client.level != null
                && client.level.getBlockEntity(pos) instanceof CrosswalkButtonBlockEntity be) {
            this.targetPhase = Math.max(1, be.getTargetPhase());
            this.wait = String.valueOf(be.getWaitSeconds());
            for (BlockPos lightPos : be.getGroupPositions()) {
                if (client.level.getBlockEntity(lightPos) instanceof TrafficLightsBlockEntity light) {
                    this.phaseMode = !light.isMarkerGroup();
                    this.phaseCount = light.getPhaseCount();
                    break;
                }
            }
            if (phaseCount > 0) {
                targetPhase = Math.min(targetPhase, phaseCount);
            }
            if (!phaseMode) {
                for (Target target : be.getTargets()) {
                    drafts.add(new TargetDraft(target.getMarker(), target.getAction(),
                            String.valueOf(target.getDurationSeconds())));
                }
                if (drafts.isEmpty()) {
                    drafts.add(new TargetDraft("", ButtonAction.RED, "10"));
                }
            }
        }
    }

    private static Component titleFor(BlockPos pos) {
        Minecraft client = Minecraft.getInstance();
        if (client.level != null) {
            return Text.translatable(client.level.getBlockState(pos).getBlock().getDescriptionId());
        }
        return Text.translatable("block.yunbeiuc.traffic_lights_crosswalk_button_1");
    }

    private int panelHeight() {
        return phaseMode ? PHASE_PANEL_HEIGHT : 124 + drafts.size() * ROW_HEIGHT;
    }

    private int panelX() {
        return (this.width - PANEL_WIDTH) / 2;
    }

    private int panelY() {
        return (this.height - panelHeight()) / 2;
    }

    @Override
    protected void init() {
        super.init();
        int panelX = panelX();
        int panelY = panelY();

        if (phaseMode) {
            waitField = GUI.createTextField(this.textRenderer, panelX + 66, panelY + 104,
                    160, 20, Text.literal("等待秒数"));
            GUI.setMaxLength(waitField, 3);
            GUI.setText(waitField, wait);
            GUI.setChangedListener(waitField, text -> wait = text);
            this.addDrawableChild(waitField);
        } else {
            int rowsTop = panelY + 52;
            for (int i = 0; i < drafts.size(); i++) {
                final int index = i;
                final TargetDraft draft = drafts.get(i);
                int y = rowsTop + i * ROW_HEIGHT;

                TextFieldWidget markerField = GUI.createTextField(this.textRenderer,
                        panelX + 14, y, 110, 20, Text.literal("标识"));
                GUI.setMaxLength(markerField, 8);
                GUI.setText(markerField, draft.marker);
                GUI.setChangedListener(markerField, text -> {
                    String filtered = text.toUpperCase(Locale.ROOT).replaceAll("[^A-Za-z0-9]", "");
                    if (filtered.length() > 8) {
                        filtered = filtered.substring(0, 8);
                    }
                    draft.marker = filtered;
                    if (!filtered.equals(text)) {
                        GUI.setText(markerField, filtered);
                    }
                });
                this.addDrawableChild(markerField);

                ButtonWidget actionButton = ButtonWidget.builderCompat(
                                Text.literal(actionLabel(draft.action)),
                                button -> {
                                    draft.action = draft.action == ButtonAction.RED
                                            ? ButtonAction.GREEN : ButtonAction.RED;
                                    button.setMessage(Text.literal(actionLabel(draft.action)));
                                })
                        .dimensions(panelX + 128, y, 70, 20)
                        .build();
                this.addDrawableChild(actionButton);

                TextFieldWidget durationField = GUI.createTextField(this.textRenderer,
                        panelX + 202, y, 50, 20, Text.literal("持续秒数"));
                GUI.setMaxLength(durationField, 3);
                GUI.setText(durationField, draft.duration);
                GUI.setChangedListener(durationField, text -> draft.duration = text);
                this.addDrawableChild(durationField);

                this.addDrawableChild(ButtonWidget.builderCompat(
                                Text.literal("§c×"),
                                button -> {
                                    if (index < drafts.size()) {
                                        drafts.remove(index);
                                        this.rebuildWidgetsCompat();
                                    }
                                })
                        .dimensions(panelX + 256, y, 20, 20)
                        .build());
            }

            if (drafts.size() < CrosswalkButtonBlockEntity.MAX_TARGETS) {
                this.addDrawableChild(ButtonWidget.builderCompat(
                                Text.literal("+ 添加目标"),
                                button -> {
                                    drafts.add(new TargetDraft("", ButtonAction.RED, "10"));
                                    this.rebuildWidgetsCompat();
                                })
                        .dimensions(panelX + 14, rowsTop + drafts.size() * ROW_HEIGHT + 2, 110, 20)
                        .build());
            }
        }

        int buttonY = phaseMode ? panelY + 156 : panelY + 96 + drafts.size() * ROW_HEIGHT;
        this.addDrawableChild(ButtonWidget.builderCompat(
                        Text.translatable("text.yunbeiuc.traffic_lights_timing.save"),
                        button -> saveAndClose())
                .dimensions(panelX + 71, buttonY, 70, 20)
                .build());
        this.addDrawableChild(ButtonWidget.builderCompat(
                        Text.translatable("text.yunbeiuc.traffic_lights_timing.cancel"),
                        button -> this.close())
                .dimensions(panelX + 161, buttonY, 70, 20)
                .build());
    }

    private static String actionLabel(ButtonAction action) {
        return action == ButtonAction.RED ? "动作: 变红" : "动作: 变绿";
    }

    private void saveAndClose() {
        int targetPhase = 1;
        int waitSeconds = 0;

        if (phaseMode) {
            try {
                waitSeconds = Integer.parseInt(GUI.getText(waitField).trim());
            } catch (NumberFormatException e) {
                errorMessage = Text.literal("§c等待秒数格式无效！");
                return;
            }
            if (phaseCount <= 0) {
                errorMessage = Text.literal("§c该固定相位组尚未设置时间表！");
                return;
            }
            if (targetPhase < 1 || targetPhase > phaseCount) {
                errorMessage = Text.literal("§c目标相位必须在 1~" + phaseCount + " 之间！");
                return;
            }
            targetPhase = Math.max(1, Math.min(targetPhase, phaseCount));
            if (waitSeconds < 0 || waitSeconds > 300) {
                errorMessage = Text.literal("§c等待秒数必须在 0~300 之间！");
                return;
            }
        }

        List<Target> targets = new ArrayList<>();
        if (!phaseMode) {
            if (drafts.isEmpty()) {
                errorMessage = Text.literal("§c请至少配置一个目标红绿灯！");
                return;
            }
            Set<String> seen = new HashSet<>();
            for (TargetDraft draft : drafts) {
                String marker = draft.marker == null ? "" : draft.marker.trim();
                if (marker.isEmpty()) {
                    errorMessage = Text.literal("§c目标标识不能为空！");
                    return;
                }
                int durationSeconds;
                try {
                    durationSeconds = Integer.parseInt(draft.duration.trim());
                } catch (NumberFormatException e) {
                    errorMessage = Text.literal("§c持续秒数格式无效！");
                    return;
                }
                if (durationSeconds < 1 || durationSeconds > 300) {
                    errorMessage = Text.literal("§c持续秒数必须在 1~300 之间！");
                    return;
                }
                if (!seen.add(marker)) {
                    errorMessage = Text.literal("§c目标标识 §6" + marker + " §c重复！");
                    return;
                }
                targets.add(new Target(marker, draft.action, durationSeconds));
            }
        }

        CrosswalkButtonConfigUpdatePacket packet = new CrosswalkButtonConfigUpdatePacket(
                pos, targets, targetPhase, waitSeconds);
        FriendlyByteBuf buf = NetworkCompat.newBuffer();
        packet.write(buf);
        NetworkCompat.sendToServer(ModMessages.UPDATE_CROSSWALK_BUTTON_CONFIG, buf);
        this.close();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context);
        int panelX = panelX();
        int panelY = panelY();

        context.fill(panelX, panelY, panelX + PANEL_WIDTH, panelY + panelHeight(), 0xAA333333);
        context.drawBorder(panelX, panelY, PANEL_WIDTH, panelHeight(), 0xFFCCCCCC);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title,
                panelX + PANEL_WIDTH / 2, panelY + 14, 0xFFCCCCCC);

        if (phaseMode) {
            int sliderX = panelX + 66;
            int sliderY = panelY + 46;
            int sliderW = 160;
            int maxPhase = Math.max(1, phaseCount);
            context.drawTextWithShadow(this.textRenderer, Text.literal("目标相位"),
                    sliderX, panelY + 34, 0xFFAAAAAA);
            String phaseValue = targetPhase + " / " + maxPhase;
            context.drawTextWithShadow(this.textRenderer, Text.literal(phaseValue),
                    sliderX + sliderW - this.textRenderer.width(phaseValue), panelY + 34, 0xFF66CCFF);

            context.fill(sliderX, sliderY + 8, sliderX + sliderW, sliderY + 12, 0xFF555555);
            float ratio = maxPhase <= 1 ? 0f : (targetPhase - 1) / (float) (maxPhase - 1);
            int fillW = Math.round(sliderW * ratio);
            if (fillW > 0) {
                context.fill(sliderX, sliderY + 8, sliderX + fillW, sliderY + 12, 0xFF66CCFF);
            }
            int knobX = sliderX + fillW;
            context.fill(knobX - 3, sliderY + 4, knobX + 3, sliderY + 16, 0xFFFFFFFF);
            context.drawBorder(knobX - 3, sliderY + 4, 6, 12, 0xFF222222);

            context.drawTextWithShadow(this.textRenderer, Text.literal("等待秒数（点击后）"),
                    panelX + 66, panelY + 92, 0xFFAAAAAA);
        } else {
            int headerY = panelY + 38;
            context.drawTextWithShadow(this.textRenderer, Text.literal("标识"),
                    panelX + 14, headerY, 0xFFAAAAAA);
            context.drawTextWithShadow(this.textRenderer, Text.literal("动作"),
                    panelX + 128, headerY, 0xFFAAAAAA);
            context.drawTextWithShadow(this.textRenderer, Text.literal("持续(秒)"),
                    panelX + 202, headerY, 0xFFAAAAAA);
            if (drafts.isEmpty()) {
                context.drawCenteredTextWithShadow(this.textRenderer,
                        Text.literal("§7尚未配置目标，点击下方添加"),
                        panelX + PANEL_WIDTH / 2, panelY + 66, 0xFFAAAAAA);
            }
        }

        if (errorMessage != null) {
            int errorY = phaseMode ? panelY + 142 : panelY + 78 + drafts.size() * ROW_HEIGHT;
            context.drawCenteredTextWithShadow(this.textRenderer, errorMessage,
                    panelX + PANEL_WIDTH / 2, errorY, 0xFFFF5555);
        }

        super.render(context, mouseX, mouseY, delta);
    }

    private boolean overPhaseSlider(double mouseX, double mouseY) {
        if (!phaseMode) return false;
        int sliderX = panelX() + 66;
        int sliderY = panelY() + 46;
        return mouseX >= sliderX - 4 && mouseX <= sliderX + 164
                && mouseY >= sliderY - 2 && mouseY <= sliderY + 22;
    }

    private void updatePhaseFromMouse(double mouseX) {
        int sliderX = panelX() + 66;
        int sliderW = 160;
        int maxPhase = Math.max(1, phaseCount);
        float ratio = (float) ((mouseX - sliderX) / (double) sliderW);
        ratio = Math.max(0f, Math.min(1f, ratio));
        targetPhase = 1 + Math.round(ratio * (maxPhase - 1));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && overPhaseSlider(mouseX, mouseY)) {
            draggingPhase = true;
            updatePhaseFromMouse(mouseX);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (draggingPhase && button == 0) {
            updatePhaseFromMouse(mouseX);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (draggingPhase && button == 0) {
            updatePhaseFromMouse(mouseX);
            draggingPhase = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean shouldPauseCompat() {
        return false;
    }
}
