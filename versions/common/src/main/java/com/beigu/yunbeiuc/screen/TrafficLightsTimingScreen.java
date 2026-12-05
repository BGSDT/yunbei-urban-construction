package com.beigu.yunbeiuc.screen;

import com.beigu.yunbeiuc.api.ApiCompat;
import com.beigu.yunbeiuc.api.network.NetworkCompat;

import com.beigu.yunbeiuc.api.text.Text;

import com.beigu.yunbeiuc.api.gui.GuiPlatform;
import com.beigu.yunbeiuc.api.gui.RenderPlatform;
import com.beigu.yunbeiuc.api.mapper.VersionServices;
import com.beigu.yunbeiuc.block.custom.traffic.TrafficLightsBlock;
import com.beigu.yunbeiuc.entity.TrafficLightsBlockEntity;
import com.beigu.yunbeiuc.network.ModMessages;
import com.beigu.yunbeiuc.network.TrafficLightsGroupConfigUpdatePacket;
import com.beigu.yunbeiuc.network.TrafficLightsTimingUpdatePacket;
import com.beigu.yunbeiuc.network.TrafficLightsMarkerUpdatePacket;
import com.beigu.yunbeiuc.network.TrafficLightsMountTypeUpdatePacket;
import dev.architectury.networking.NetworkManager;
import io.netty.buffer.Unpooled;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;



public class TrafficLightsTimingScreen extends Screen {
    private static final GuiPlatform GUI = VersionServices.gui();
    private static final RenderPlatform RENDER = VersionServices.render();

    private final String groupId;
    private final List<BlockPos> positions;

    private int phaseCount = 4;
    private final List<TextFieldWidget> timingFields = new ArrayList<>();
    private final List<String> savedValues = new ArrayList<>();
    private TextFieldWidget delayField;
    private String savedDelay = "0";
    private TextFieldWidget waitField;
    private String savedWait = "0";
    private final List<TextFieldWidget> markerIdFields = new ArrayList<>();
    private final List<String> markerIdValues = new ArrayList<>();
    private boolean markerValuesInitialized = false;
    private TrafficLightsBlockEntity.GroupType pendingGroupType = TrafficLightsBlockEntity.GroupType.PHASE;

    private ButtonWidget saveButton;
    private ButtonWidget mountTypeButton;
    private TrafficLightsBlock.MountType pendingMountType;
    private Component errorMessage = null;

    private static final int PANEL_WIDTH = 260;
    private static final int COLUMNS = 4;
    private static final int FIELD_WIDTH = 50;
    private static final int FIELD_HEIGHT = 20;
    private static final int FIELD_GAP_X = 10;
    private static final int FIELD_GAP_Y = 28;
    private static final int FIELDS_START_Y = 88;
    private static final int MARKER_ID_START_Y = 114;
    private static final int MARKER_ID_GAP_Y = 24;
    private static final int MARKER_ID_COLUMNS = 2;
    private static final int MIN_PHASE_COUNT = 2;
    private static final int MAX_PHASE_COUNT = 16;

    public TrafficLightsTimingScreen(String groupId, List<BlockPos> positions) {
        super(Text.translatable("text.yunbeiuc.traffic_lights_timing.title"));
        this.groupId = groupId;
        this.positions = positions;
        for (int i = 0; i < MAX_PHASE_COUNT; i++) {
            savedValues.add("40");
        }
        if (!positions.isEmpty()
                && Minecraft.getInstance().level != null
                && Minecraft.getInstance().level.getBlockEntity(positions.get(0)) instanceof TrafficLightsBlockEntity be) {
            // 刚链接、还没配过时间表的组先默认打开标识符页；已配置的组沿用保存时的类型。
            pendingGroupType = be.getPhaseTimes() == null
                    ? TrafficLightsBlockEntity.GroupType.MARKER
                    : be.getGroupType();
            savedWait = String.valueOf(be.getButtonWaitSeconds());
            int[] times = be.getPhaseTimes();
            if (times != null && times.length >= MIN_PHASE_COUNT) {
                phaseCount = Math.min(times.length, MAX_PHASE_COUNT);
                for (int i = 0; i < phaseCount; i++) {
                    savedValues.set(i, String.valueOf(times[i]));
                }
                int[] delays = be.getPhaseDelays();
                if (delays != null && delays.length > 0) {
                    savedDelay = String.valueOf(delays[0]);
                }
            }
        }
    }

    @Override
    protected void init() {
        super.init();
        rebuildLayout();
    }

    private int panelX() {
        return (this.width - PANEL_WIDTH) / 2;
    }

    private int panelY() {
        return (this.height - panelHeight()) / 2;
    }

    private int rows() {
        return (phaseCount + COLUMNS - 1) / COLUMNS;
    }

    private int panelHeight() {
        if (isMarkerMode()) {
            int rows = Math.max(1, (positions.size() + MARKER_ID_COLUMNS - 1) / MARKER_ID_COLUMNS);
            return Math.max(200, MARKER_ID_START_Y + rows * MARKER_ID_GAP_Y + 90);
        }
        return delayFieldY() + FIELD_HEIGHT + 100;
    }

    private int markerIdRows() {
        return Math.max(1, (positions.size() + MARKER_ID_COLUMNS - 1) / MARKER_ID_COLUMNS);
    }

    private int delaySectionY() {
        return FIELDS_START_Y + rows() * FIELD_GAP_Y + 4;
    }

    private int delayFieldY() {
        return delaySectionY() + 14;
    }

    private boolean isMarkerMode() {
        return pendingGroupType == TrafficLightsBlockEntity.GroupType.MARKER;
    }

    private int errorY() {
        return panelHeight() - 78;
    }

    private void toggleGroupType() {
        if (waitField != null) {
            savedWait = GUI.getText(waitField);
        }
        pendingGroupType = isMarkerMode()
                ? TrafficLightsBlockEntity.GroupType.PHASE
                : TrafficLightsBlockEntity.GroupType.MARKER;
        errorMessage = null;
        rebuildLayout();
    }

    private void rebuildLayout() {
        for (TextFieldWidget field : timingFields) {
            this.remove(field);
        }
        timingFields.clear();
        if (delayField != null) {
            this.remove(delayField);
            delayField = null;
        }
        if (waitField != null) {
            this.remove(waitField);
            waitField = null;
        }
        for (TextFieldWidget field : markerIdFields) {
            this.remove(field);
        }
        markerIdFields.clear();
        this.clearChildren();

        int panelX = panelX();
        int panelY = panelY();

        this.addDrawableChild(
                GUI.createButton(
                        Text.literal(isMarkerMode() ? "§e类型: 标识符组" : "§e类型: 固定相位组"),
                        panelX + PANEL_WIDTH / 2 - 70, panelY + 28, 140, 20,
                        button -> toggleGroupType())
        );

        if (isMarkerMode()) {
            waitField = GUI.createTextField(
                    this.textRenderer,
                    panelX + (PANEL_WIDTH - FIELD_WIDTH) / 2,
                    panelY + 80,
                    FIELD_WIDTH, FIELD_HEIGHT,
                    Text.literal("等待秒数")
            );
            GUI.setMaxLength(waitField, 3);
            GUI.setText(waitField, savedWait);
            GUI.setChangedListener(waitField, text -> savedWait = text);
            this.addDrawableChild(waitField);

            ensureMarkerValues();
            int cellW = (PANEL_WIDTH - 30) / MARKER_ID_COLUMNS;
            for (int i = 0; i < positions.size(); i++) {
                int col = i % MARKER_ID_COLUMNS;
                int row = i / MARKER_ID_COLUMNS;
                int x = panelX + 15 + col * cellW;
                int y = panelY + MARKER_ID_START_Y + row * MARKER_ID_GAP_Y;
                TextFieldWidget field = GUI.createTextField(this.textRenderer,
                        x + 36, y, 54, FIELD_HEIGHT, Text.literal("标识"));
                GUI.setMaxLength(field, 8);
                GUI.setText(field, markerIdValues.get(i));
                final int index = i;
                GUI.setChangedListener(field, text -> markerIdValues.set(index, text));
                this.addDrawableChild(field);
                markerIdFields.add(field);
            }
        } else {
            this.addDrawableChild(
                    GUI.createButton(Text.literal("-"), panelX + PANEL_WIDTH / 2 - 45,
                            panelY + 50, 20, 20, button -> changePhaseCount(-1))
            );
            this.addDrawableChild(
                    GUI.createButton(Text.literal("+"), panelX + PANEL_WIDTH / 2 + 25,
                            panelY + 50, 20, 20, button -> changePhaseCount(1))
            );

            for (int i = 0; i < phaseCount; i++) {
                int col = i % COLUMNS;
                int row = i / COLUMNS;
                int x = panelX + 15 + col * (FIELD_WIDTH + FIELD_GAP_X);
                int y = panelY + FIELDS_START_Y + row * FIELD_GAP_Y + 12;

                TextFieldWidget field = GUI.createTextField(
                        this.textRenderer, x, y, FIELD_WIDTH, FIELD_HEIGHT,
                        Text.literal("相位" + (i + 1))
                );
                GUI.setMaxLength(field, 4);
                GUI.setText(field, savedValues.get(i));
                final int index = i;
                GUI.setChangedListener(field, text -> savedValues.set(index, text));
                this.addDrawableChild(field);
                timingFields.add(field);
            }

            delayField = GUI.createTextField(
                    this.textRenderer,
                    panelX + (PANEL_WIDTH - FIELD_WIDTH) / 2,
                    panelY + delayFieldY(),
                    FIELD_WIDTH, FIELD_HEIGHT,
                    Text.literal("相位延迟")
            );
            GUI.setMaxLength(delayField, 3);
            GUI.setText(delayField, savedDelay);
            GUI.setChangedListener(delayField, text -> savedDelay = text);
            this.addDrawableChild(delayField);
        }

        int buttonY = panelY + panelHeight() - 35;
        this.saveButton = this.addDrawableChild(
                GUI.createButton(Text.translatable("text.yunbeiuc.traffic_lights_timing.save"),
                        panelX + 40, buttonY, 80, 20, button -> saveAndClose())
        );
        this.addDrawableChild(
                GUI.createButton(Text.translatable("text.yunbeiuc.traffic_lights_timing.cancel"),
                        panelX + PANEL_WIDTH - 120, buttonY, 80, 20, button -> this.close())
        );

        if (mountTypeButton != null) {
            this.remove(mountTypeButton);
        }
        TrafficLightsBlock.MountType currentMountType = getCurrentMountType();
        if (pendingMountType == null) {
            pendingMountType = currentMountType;
        }
        int mountTypeY = panelY + panelHeight() - 60;
        mountTypeButton = this.addDrawableChild(
                GUI.createButton(
                        Text.literal(pendingMountType.getDisplayName()),
                        panelX + PANEL_WIDTH / 2 - 70, mountTypeY, 140, 20, button -> toggleMountType())
        );

        this.setFocused(waitField != null ? waitField : (timingFields.isEmpty() ? null : timingFields.get(0)));
    }

    private void changePhaseCount(int delta) {
        for (int i = 0; i < timingFields.size(); i++) {
            savedValues.set(i, GUI.getText(timingFields.get(i)));
        }
        if (delayField != null) {
            savedDelay = GUI.getText(delayField);
        }
        int newCount = phaseCount + delta;
        if (newCount < MIN_PHASE_COUNT || newCount > MAX_PHASE_COUNT) return;
        phaseCount = newCount;
        errorMessage = null;
        rebuildLayout();
    }

    private void ensureMarkerValues() {
        if (markerValuesInitialized && markerIdValues.size() == positions.size()) return;
        markerValuesInitialized = true;
        markerIdValues.clear();
        Set<String> used = new HashSet<>();
        for (BlockPos pos : positions) {
            String id = "";
            if (Minecraft.getInstance().level != null
                    && Minecraft.getInstance().level.getBlockEntity(pos) instanceof TrafficLightsBlockEntity tl) {
                id = tl.getMarkerId();
            }
            id = TrafficLightsBlockEntity.normalizeMarker(id);
            markerIdValues.add(id);
            if (!id.isEmpty()) used.add(id);
        }
        int next = 1;
        for (int i = 0; i < markerIdValues.size(); i++) {
            if (!markerIdValues.get(i).isEmpty()) continue;
            String candidate;
            do {
                candidate = "A" + next++;
            } while (used.contains(candidate));
            used.add(candidate);
            markerIdValues.set(i, candidate);
        }
    }

    private void sendMarkerUpdate(BlockPos pos, String markerId) {
        TrafficLightsMarkerUpdatePacket packet = new TrafficLightsMarkerUpdatePacket(pos, markerId);
        FriendlyByteBuf buf = NetworkCompat.newBuffer();
        packet.write(buf);
        NetworkCompat.sendToServer(ModMessages.UPDATE_TRAFFIC_LIGHTS_MARKER, buf);
    }

    private void saveAndClose() {
        if (isMarkerMode()) {
            int wait;
            try {
                wait = Integer.parseInt(GUI.getText(waitField).trim());
            } catch (NumberFormatException e) {
                errorMessage = Text.literal("§c等待秒数格式无效！请输入数字。");
                return;
            }
            if (wait < 0 || wait > 300) {
                errorMessage = Text.literal("§c等待秒数必须在 0~300 之间！");
                return;
            }

            ensureMarkerValues();
            List<String> normalized = new ArrayList<>();
            Set<String> seen = new HashSet<>();
            for (int i = 0; i < markerIdFields.size(); i++) {
                String id = TrafficLightsBlockEntity.normalizeMarker(GUI.getText(markerIdFields.get(i)));
                if (id.isEmpty()) {
                    errorMessage = Text.literal("§c第 " + (i + 1) + " 盏灯的标识不能为空，只能使用字母和数字！");
                    return;
                }
                if (!seen.add(id)) {
                    errorMessage = Text.literal("§c标识 §6" + id + " §c重复，请修改后再保存！");
                    return;
                }
                normalized.add(id);
            }

            sendGroupConfig("marker", wait);
            for (int i = 0; i < positions.size() && i < normalized.size(); i++) {
                String current = "";
                if (Minecraft.getInstance().level != null
                        && Minecraft.getInstance().level.getBlockEntity(positions.get(i)) instanceof TrafficLightsBlockEntity tl) {
                    current = TrafficLightsBlockEntity.normalizeMarker(tl.getMarkerId());
                }
                if (!normalized.get(i).equals(current)) {
                    sendMarkerUpdate(positions.get(i), normalized.get(i));
                }
            }
            sendMountChanges();
            this.close();
            return;
        }

        int[] timings = new int[phaseCount];
        for (int i = 0; i < phaseCount; i++) {
            String text = GUI.getText(timingFields.get(i));
            try {
                timings[i] = Integer.parseInt(text.trim());
            } catch (NumberFormatException e) {
                errorMessage = Text.literal("§c格式无效！请输入数字。(相位" + (i + 1) + ")");
                return;
            }
            if (timings[i] < 7) {
                errorMessage = Text.literal("§c时间至少需要7秒！(相位" + (i + 1) + ")");
                return;
            }
            if (timings[i] > 300) {
                errorMessage = Text.literal("§c时间不能超过300秒！(相位" + (i + 1) + ")");
                return;
            }
        }

        String delayText = GUI.getText(delayField);
        int delay;
        try {
            delay = Integer.parseInt(delayText.trim());
        } catch (NumberFormatException e) {
            errorMessage = Text.literal("§c延迟格式无效！请输入数字。");
            return;
        }
        if (delay < 0) {
            errorMessage = Text.literal("§c延迟不能为负数！");
            return;
        }
        int maxDelay = Integer.MAX_VALUE;
        for (int i = 0; i < phaseCount; i++) {
            maxDelay = Math.min(maxDelay, timings[i] - 6);
        }
        if (delay > maxDelay) {
            errorMessage = Text.literal("§c延迟最多 " + maxDelay + " 秒！");
            return;
        }

        int[] delays = new int[phaseCount];
        for (int i = 0; i < phaseCount; i++) {
            delays[i] = delay;
        }

        sendGroupConfig("phase", 0);

        TrafficLightsTimingUpdatePacket packet = new TrafficLightsTimingUpdatePacket(groupId, positions, timings, delays);
        FriendlyByteBuf buf = NetworkCompat.newBuffer();
        packet.write(buf);
        NetworkCompat.sendToServer(ModMessages.UPDATE_TRAFFIC_LIGHTS_TIMING, buf);

        sendMountChanges();

        this.close();
    }

    private void sendGroupConfig(String type, int waitSeconds) {
        TrafficLightsGroupConfigUpdatePacket packet =
                new TrafficLightsGroupConfigUpdatePacket(groupId, positions, type, waitSeconds);
        FriendlyByteBuf buf = NetworkCompat.newBuffer();
        packet.write(buf);
        NetworkCompat.sendToServer(ModMessages.UPDATE_TRAFFIC_LIGHTS_GROUP_CONFIG, buf);
    }

    private void sendMountChanges() {
        if (pendingMountType == null) return;
        TrafficLightsBlock.MountType currentType = getCurrentMountType();
        if (pendingMountType == currentType) return;
        for (BlockPos pos : positions) {
            TrafficLightsMountTypeUpdatePacket mountPacket = new TrafficLightsMountTypeUpdatePacket(pos, pendingMountType);
            FriendlyByteBuf mountBuf = NetworkCompat.newBuffer();
            mountPacket.write(mountBuf);
            NetworkCompat.sendToServer(ModMessages.UPDATE_TRAFFIC_LIGHTS_MOUNT_TYPE, mountBuf);
        }
    }

    private void openPatternEditor() {
        ApiCompat.setScreen(Minecraft.getInstance(), new TrafficLightsPatternEditorScreen());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context);

        int panelX = panelX();
        int panelY = panelY();
        int panelHeight = panelHeight();

        RENDER.fill(context, panelX, panelY, panelX + PANEL_WIDTH, panelY + panelHeight, 0xAA333333);
        RENDER.drawBorder(context, panelX, panelY, PANEL_WIDTH, panelHeight, 0xFFCCCCCC);

        RENDER.drawCenteredText(
                context,
                this.textRenderer,
                this.title,
                panelX + PANEL_WIDTH / 2,
                panelY + 12,
                0xFFCCCCCC
        );

        if (isMarkerMode()) {
            RENDER.drawCenteredText(
                    context,
                    this.textRenderer,
                    Text.literal("按钮点击后等待（秒）"),
                    panelX + PANEL_WIDTH / 2,
                    panelY + 62,
                    0xFFCCCCCC
            );
            RENDER.drawCenteredText(
                    context,
                    this.textRenderer,
                    Text.literal("各灯标识（保存后应用）"),
                    panelX + PANEL_WIDTH / 2,
                    panelY + 100,
                    0xFFAAAAAA
            );
            int cellW = (PANEL_WIDTH - 30) / MARKER_ID_COLUMNS;
            for (int i = 0; i < positions.size(); i++) {
                int col = i % MARKER_ID_COLUMNS;
                int row = i / MARKER_ID_COLUMNS;
                int x = panelX + 15 + col * cellW;
                int y = panelY + MARKER_ID_START_Y + row * MARKER_ID_GAP_Y;
                RENDER.drawText(context, this.textRenderer, Text.literal("灯" + (i + 1)),
                        x, y + 6, 0xFFAAAAAA, true);
            }
        } else {
            RENDER.drawCenteredText(
                    context,
                    this.textRenderer,
                    Text.translatable("text.yunbeiuc.traffic_lights_timing.phase_count", phaseCount),
                    panelX + PANEL_WIDTH / 2,
                    panelY + 58,
                    0xFFFFFF00
            );

            for (int i = 0; i < phaseCount; i++) {
                int col = i % COLUMNS;
                int row = i / COLUMNS;
                int x = panelX + 15 + col * (FIELD_WIDTH + FIELD_GAP_X);
                int y = panelY + FIELDS_START_Y + row * FIELD_GAP_Y;
                RENDER.drawText(context, this.textRenderer, Text.literal("相位" + (i + 1)),
                        x, y, 0xFFAAAAAA, true);
            }

            RENDER.drawCenteredText(
                    context,
                    this.textRenderer,
                    Text.literal("相位延迟（秒）"),
                    panelX + PANEL_WIDTH / 2,
                    panelY + delaySectionY(),
                    0xFFCCCCCC
            );
        }

        if (errorMessage != null) {
            RENDER.drawCenteredText(
                    context,
                    this.textRenderer,
                    errorMessage,
                    panelX + PANEL_WIDTH / 2,
                    panelY + errorY(),
                    0xFFFF5555
            );
        }

        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) {
            this.close();
            return true;
        } else if (keyCode == 257 || keyCode == 335) {
            saveAndClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean shouldPauseCompat() {
        return false;
    }

    private TrafficLightsBlock.MountType getCurrentMountType() {
        if (positions.isEmpty()) return TrafficLightsBlock.MountType.AUTO;
        BlockPos pos = positions.get(0);
        if (Minecraft.getInstance().level == null) return TrafficLightsBlock.MountType.AUTO;
        if (Minecraft.getInstance().level.getBlockEntity(pos) instanceof TrafficLightsBlockEntity blockEntity) {
            if (blockEntity.getBlockState().hasProperty(TrafficLightsBlock.TYPE)) {
                return blockEntity.getBlockState().getValue(TrafficLightsBlock.TYPE);
            }
        }
        return TrafficLightsBlock.MountType.AUTO;
    }

    private void toggleMountType() {
        if (positions.isEmpty()) return;

        pendingMountType = pendingMountType == TrafficLightsBlock.MountType.AUTO ?
                TrafficLightsBlock.MountType.SIMPLE :
                pendingMountType == TrafficLightsBlock.MountType.SIMPLE ?
                        TrafficLightsBlock.MountType.POLE : TrafficLightsBlock.MountType.AUTO;

        if (mountTypeButton != null) {
            GUI.setButtonMessage(mountTypeButton,
                    Text.literal(pendingMountType.getDisplayName()));
        }
    }
}
