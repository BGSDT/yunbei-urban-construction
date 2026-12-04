package com.beigu.yunbeiuc.screen;

import com.beigu.yunbeiuc.api.ApiCompat;
import com.beigu.yunbeiuc.api.network.NetworkCompat;

import com.beigu.yunbeiuc.api.text.Text;

import com.beigu.yunbeiuc.YunbeiUrbanConstruction;
import com.beigu.yunbeiuc.block.MunicipalBlocks;
import com.beigu.yunbeiuc.block.custom.traffic.TrafficLightsBlock;
import com.beigu.yunbeiuc.entity.TrafficLightsBlockEntity;
import com.beigu.yunbeiuc.network.ModMessages;
import com.beigu.yunbeiuc.network.TrafficLightsCountdownUpdatePacket;
import com.beigu.yunbeiuc.network.TrafficLightsUpdatePacket;
import com.beigu.yunbeiuc.network.TrafficLightsMountTypeUpdatePacket;
import com.beigu.yunbeiuc.network.TrafficLightsWaitingAreaUpdatePacket;
import com.beigu.yunbeiuc.util.WaitingAreaTurnLeftAnimation;
import com.beigu.yunbeiuc.util.WaitingAreaStraightAnimation;
import dev.architectury.networking.NetworkManager;
import io.netty.buffer.Unpooled;
import net.minecraft.world.level.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import com.beigu.yunbeiuc.api.resource.Id;
import com.beigu.yunbeiuc.api.resource.IdAdapter;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;



public class TrafficLightsScreen extends Screen {
    private final BlockPos pos;
    private final TrafficLightsBlockEntity blockEntity;
    private final boolean isPavement;
    private final boolean isCountdownTimer;
    private final boolean isWaitingArea;
    private final boolean isStraightWaitingArea;

    private final List<DirectionOption> options;
    private DirectionListWidget listWidget;
    private DirectionOption selectedOption;

    private PhaseListWidget phaseListWidget;
    private final List<PhaseOption> phaseOptions = new ArrayList<>();
    private int selectedPhase;
    private int[] waitingAreaPatterns = new int[0];

    private List<Integer> phaseIndices;
    private int phaseCount;
    private final List<PhaseSliderWidget> phaseSliders = new ArrayList<>();
    private final List<ButtonWidget> phaseRemoveButtons = new ArrayList<>();
    private boolean phaseIndicesInitialized = false;
    private ButtonWidget addPhaseButton;
    private int panelX;
    private int panelY;

    private ButtonWidget displayModeButton;
    private TextFieldWidget thresholdField;
    private int displayMode;
    private int threshold;

    private ButtonWidget countdownDisplayButton;
    private ButtonWidget countdownNumberModeButton;
    private TextFieldWidget countdownRedField;
    private TextFieldWidget countdownGreenField;
    private boolean countdownFullDisplay;
    private int countdownNumberMode;
    private int countdownRedFrom = 15;
    private int countdownGreenFrom = 15;

    private ButtonWidget showSecondsButton;
    private boolean showSeconds;

    private ButtonWidget saveButton;
    private ButtonWidget cancelButton;
    private ButtonWidget patternPresetButton;
    private ButtonWidget timingButton;
    private ButtonWidget mountTypeButton;
    private TrafficLightsBlock.MountType pendingMountType;

    private static final int RIGHT_PANEL_WIDTH = 200;
    private static final int WA_BUTTON_START_Y = 40;
    private static final int WA_BUTTON_ROW_HEIGHT = 26;
    private static final int MAX_PHASE_SLIDERS = 4;
    private static final int PHASE_SLIDER_START_Y = 68;
    private static final int PHASE_SLIDER_ROW_HEIGHT = 28;
    private static final int PREVIEW_SIZE = 50;
    private static final int PANEL_BOTTOM_MARGIN = 20;

    private static final int PAVEMENT_ROW_GAP = 8;
    private static final int PAVEMENT_BOTTOM_MARGIN = 30;

    public TrafficLightsScreen(BlockPos pos) {
        super(Text.translatable("text.yunbeiuc.traffic_lights.title"));
        this.pos = pos;
        this.blockEntity = (TrafficLightsBlockEntity) Minecraft.getInstance().level.getBlockEntity(pos);

        Block currentBlock = blockEntity.getBlockState().getBlock();
        this.isPavement = currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_GRAY.get()
                || currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_BLACK.get()
                || currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_GREEN_TAIPEI.get()
                || currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_INTEGRATION_GRAY.get()
                || currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_INTEGRATION_BLACK.get();
        this.isCountdownTimer = currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_COUNTDOWN_TIMER.get()
                || currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_COUNTDOWN_TIMER_FRAME.get();
        this.isStraightWaitingArea = currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_WAITING_AREA_STRAIGHT.get();
        this.isWaitingArea = currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_WAITING_AREA_TURN_LEFT.get()
                || this.isStraightWaitingArea;

        this.phaseCount = blockEntity.getPhaseCount();
        if (this.phaseCount <= 0) this.phaseCount = 4;
        this.waitingAreaPatterns = loadWaitingAreaPatterns(blockEntity, this.phaseCount);
        this.phaseIndices = new ArrayList<>(blockEntity.getPhaseIndices());
        if (this.phaseIndices.isEmpty()) {
            this.phaseIndices.add(0);
        }
        this.options = createDirectionOptions();

        this.displayMode = blockEntity.getCountdownDisplayMode();
        this.threshold = blockEntity.getCountdownThreshold();
        this.countdownFullDisplay = blockEntity.isCountdownFullDisplay();
        this.countdownNumberMode = blockEntity.getCountdownNumberMode();
        this.countdownRedFrom = blockEntity.getHalfDisplayRedFrom();
        this.countdownGreenFrom = blockEntity.getHalfDisplayGreenFrom();

        this.showSeconds = blockEntity.isShowSeconds();

        boolean isFoggy = currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_FOGGY.get();
        TrafficLightsBlockEntity.DirectionType currentDirection = blockEntity.getDirectionType();
        if (isFoggy && currentDirection == TrafficLightsBlockEntity.DirectionType.STRAIGHT_CIRCLE) {
            currentDirection = TrafficLightsBlockEntity.DirectionType.COLOR_FLASH;
        }

        for (DirectionOption option : options) {
            if (option.getDirectionType() == currentDirection) {
                this.selectedOption = option;
                break;
            }
        }
        if (this.selectedOption == null && !options.isEmpty()) {
            this.selectedOption = options.get(0);
        }
    }

    @Override
    protected void init() {
        super.init();

        if (!phaseIndicesInitialized && this.client != null && this.client.level != null) {
            if (this.client.level.getBlockEntity(this.pos) instanceof TrafficLightsBlockEntity entity) {
                List<Integer> existingPhaseIndices = entity.getPhaseIndices();
                if (!existingPhaseIndices.isEmpty()) {
                    this.phaseIndices = new ArrayList<>(existingPhaseIndices);
                }
                this.phaseCount = entity.getPhaseCount();
                if (this.phaseCount <= 0) this.phaseCount = 4;
                if (isWaitingArea) {
                    this.waitingAreaPatterns = loadWaitingAreaPatterns(entity, this.phaseCount);
                }
            }
        }
        this.phaseIndicesInitialized = true;

        int panelX, panelY;

        if (!isPavement && !isCountdownTimer) {
            int listWidth = this.width / 3;
            if (isWaitingArea) {
                phaseOptions.clear();
                for (int i = 0; i < phaseCount; i++) {
                    PhaseOption option = new PhaseOption(i, patternColor(i));
                    option.selected = i == selectedPhase;
                    phaseOptions.add(option);
                }
                this.phaseListWidget = new PhaseListWidget(
                        this.client,
                        listWidth,
                        this.height,
                        40,
                        this.height - 60,
                        30,
                        phaseOptions,
                        this::setSelectedPhase
                );
                this.addDrawableChild(this.phaseListWidget);
            } else {
                this.listWidget = new DirectionListWidget(
                        this.client,
                        listWidth,
                        this.height,
                        40,
                        this.height - 60,
                        30,
                        this.options,
                        this::setSelectedOption
                );
                this.addDrawableChild(this.listWidget);
            }

            int rightAreaX = this.width / 3;
            int rightAreaWidth = this.width * 2 / 3;
            panelX = rightAreaX + (rightAreaWidth - RIGHT_PANEL_WIDTH) / 2;
            panelY = (this.height - (isWaitingArea ? getWaitingAreaPanelHeight() : getTrafficPanelHeight())) / 2;
        } else {
            panelX = (this.width - RIGHT_PANEL_WIDTH) / 2;
            panelY = (this.height - (isPavement ? getPanelHeight() : getTrafficPanelHeight())) / 2;
        }

        this.panelX = panelX;
        this.panelY = panelY;

        if (!isWaitingArea && phaseCount > 1) {
            rebuildPhaseSliders();
        }

        if (isCountdownTimer) {
            int rowY = panelY + getPreviewYOffset();

            countdownDisplayButton = this.addDrawableChild(
                    ButtonWidget.builderCompat(
                            Text.literal(countdownFullDisplay ? "全显" : "半显"),
                            button -> {
                                countdownFullDisplay = !countdownFullDisplay;
                                button.setMessage(Text.literal(countdownFullDisplay ? "全显" : "半显"));
                                applyCountdownLayoutVisibility();
                                sendCountdownCondition();
                            })
                            .dimensions(panelX + 110, rowY, 80, 20)
                            .build()
            );

            countdownNumberModeButton = this.addDrawableChild(
                    ButtonWidget.builderCompat(
                            Text.literal(countdownNumberModeName(countdownNumberMode)),
                            button -> {
                                countdownNumberMode = (countdownNumberMode + 1) % 3;
                                button.setMessage(Text.literal(countdownNumberModeName(countdownNumberMode)));
                                sendCountdownCondition();
                            })
                            .dimensions(panelX + 110, rowY + 28, 80, 20)
                            .build()
            );

            countdownRedField = new TextFieldWidget(this.textRenderer, panelX + 44, rowY + 28, 55, 20, Text.literal("红灯起始"));
            countdownRedField.setMaxLength(3);
            countdownRedField.setText(String.valueOf(countdownRedFrom));
            countdownRedField.setChangedListener(text -> sendCountdownCondition());
            this.addDrawableChild(countdownRedField);

            countdownGreenField = new TextFieldWidget(this.textRenderer, panelX + 128, rowY + 28, 55, 20, Text.literal("绿灯起始"));
            countdownGreenField.setMaxLength(3);
            countdownGreenField.setText(String.valueOf(countdownGreenFrom));
            countdownGreenField.setChangedListener(text -> sendCountdownCondition());
            this.addDrawableChild(countdownGreenField);

            applyCountdownLayoutVisibility();
        }

        if (isPavement) {
            showSecondsButton = this.addDrawableChild(
                    ButtonWidget.builderCompat(
                            Text.literal(showSeconds ? "显示秒数: 开" : "显示秒数: 关"),
                            button -> {
                                showSeconds = !showSeconds;
                                button.setMessage(Text.literal(showSeconds ? "显示秒数: 开" : "显示秒数: 关"));
                            })
                            .dimensions(panelX + 30, panelY + getShowSecondsYOffset(), 140, 20)
                            .build()
            );
        }

        if (isWaitingArea) {
            int startY = panelY + WA_BUTTON_START_Y;
            int[] patternValues = {
                    WaitingAreaTurnLeftAnimation.PATTERN_RED,
                    WaitingAreaTurnLeftAnimation.PATTERN_ENTER,
                    WaitingAreaTurnLeftAnimation.PATTERN_GREEN
            };
            for (int i = 0; i < patternValues.length; i++) {
                final int patternValue = patternValues[i];
                this.addDrawableChild(
                        ButtonWidget.builderCompat(
                                Text.literal(isStraightWaitingArea
                                        ? WaitingAreaStraightAnimation.patternLabel(patternValue)
                                        : WaitingAreaTurnLeftAnimation.patternLabel(patternValue)),
                                b -> setPhasePattern(patternValue))
                                .dimensions(panelX + 20, startY + i * WA_BUTTON_ROW_HEIGHT, RIGHT_PANEL_WIDTH - 40, 20)
                                .build()
                );
            }
        }

        int buttonsYOffset = isPavement ? getPavementButtonsYOffset()
                : isWaitingArea ? getWaitingAreaButtonsYOffset()
                : getButtonsYOffset();

        int buttonW = 81;
        int buttonGap = 8;
        int colLeft = panelX + 15;
        int colRight = colLeft + buttonW + buttonGap;

        saveButton = this.addDrawableChild(
                ButtonWidget.builderCompat(Text.translatable("text.yunbeiuc.traffic_lights.save"), button -> saveAndClose())
                        .dimensions(colLeft, panelY + buttonsYOffset, buttonW, 20)
                        .build()
        );

        cancelButton = this.addDrawableChild(
                ButtonWidget.builderCompat(Text.translatable("text.yunbeiuc.traffic_lights.cancel"), button -> this.close())
                        .dimensions(colRight, panelY + buttonsYOffset, buttonW, 20)
                        .build()
        );

        if (!isWaitingArea) {
            patternPresetButton = this.addDrawableChild(
                    ButtonWidget.builderCompat(Text.literal("相位预设"),
                                    button -> openPatternSelectScreen())
                            .dimensions(colLeft, panelY + buttonsYOffset + 25, buttonW, 20)
                            .build()
            );
        }

        if (timingButton != null) {
            this.remove(timingButton);
        }
        timingButton = this.addDrawableChild(
                ButtonWidget.builderCompat(Text.literal("时间表"), button -> openTimingScreen())
                        .dimensions(colRight, panelY + buttonsYOffset + 25, buttonW, 20)
                        .build()
        );

        Block currentBlock = blockEntity != null ? blockEntity.getBlockState().getBlock() : null;
        boolean isIntegration = currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_INTEGRATION_GRAY.get()
                || currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_INTEGRATION_BLACK.get();

        if (!isIntegration) {
            TrafficLightsBlock.MountType currentMountType = blockEntity != null && blockEntity.getBlockState().hasProperty(TrafficLightsBlock.TYPE) ?
                    blockEntity.getBlockState().getValue(TrafficLightsBlock.TYPE) : TrafficLightsBlock.MountType.AUTO;
            pendingMountType = currentMountType;
            mountTypeButton = this.addDrawableChild(
                    ButtonWidget.builderCompat(
                            Text.literal(currentMountType.getDisplayName()),
                            button -> toggleMountType())
                            .dimensions(colLeft, panelY + buttonsYOffset + 50, buttonW * 2 + buttonGap, 20)
                            .build()
            );
        }

        if (!isPavement && !isCountdownTimer && !isWaitingArea) {
            this.addDrawableChild(
                    ButtonWidget.builderCompat(Text.literal("附加条件"), button -> openConditionScreen())
                            .dimensions(colLeft, panelY + buttonsYOffset + 75, buttonW * 2 + buttonGap, 20)
                            .build()
            );
        }
    }

    private void relayoutPavementControls() {
        panelX = (this.width - RIGHT_PANEL_WIDTH) / 2;
        panelY = (this.height - getPanelHeight()) / 2;

        rebuildPhaseSliders();

        if (showSecondsButton != null) {
            this.remove(showSecondsButton);
        }
        showSecondsButton = this.addDrawableChild(
                ButtonWidget.builderCompat(
                        Text.literal(showSeconds ? "显示秒数: 开" : "显示秒数: 关"),
                        button -> {
                            showSeconds = !showSeconds;
                            button.setMessage(Text.literal(showSeconds ? "显示秒数: 开" : "显示秒数: 关"));
                        })
                        .dimensions(panelX + 30, panelY + getShowSecondsYOffset(), 140, 20)
                        .build()
        );

        int buttonsYOffset = getPavementButtonsYOffset();
        int buttonW = 81;
        int buttonGap = 8;
        int colLeft = panelX + 15;
        int colRight = colLeft + buttonW + buttonGap;

        if (saveButton != null) {
            this.remove(saveButton);
        }
        saveButton = this.addDrawableChild(
                ButtonWidget.builderCompat(Text.translatable("text.yunbeiuc.traffic_lights.save"), button -> saveAndClose())
                        .dimensions(colLeft, panelY + buttonsYOffset, buttonW, 20)
                        .build()
        );

        if (cancelButton != null) {
            this.remove(cancelButton);
        }
        cancelButton = this.addDrawableChild(
                ButtonWidget.builderCompat(Text.translatable("text.yunbeiuc.traffic_lights.cancel"), button -> this.close())
                        .dimensions(colRight, panelY + buttonsYOffset, buttonW, 20)
                        .build()
        );

        if (patternPresetButton != null) {
            this.remove(patternPresetButton);
        }
        patternPresetButton = this.addDrawableChild(
                ButtonWidget.builderCompat(Text.literal("相位预设"),
                                button -> openPatternSelectScreen())
                        .dimensions(colLeft, panelY + buttonsYOffset + 25, buttonW, 20)
                        .build()
        );

        if (timingButton != null) {
            this.remove(timingButton);
        }
        timingButton = this.addDrawableChild(
                ButtonWidget.builderCompat(Text.literal("时间表"), button -> openTimingScreen())
                        .dimensions(colRight, panelY + buttonsYOffset + 25, buttonW, 20)
                        .build()
        );

        Block currentBlock = blockEntity != null ? blockEntity.getBlockState().getBlock() : null;
        boolean isIntegration = currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_INTEGRATION_GRAY.get()
                || currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_INTEGRATION_BLACK.get();

        if (!isIntegration) {
            if (mountTypeButton != null) {
                this.remove(mountTypeButton);
            }
            TrafficLightsBlock.MountType currentMountType = blockEntity != null && blockEntity.getBlockState().hasProperty(TrafficLightsBlock.TYPE) ?
                    blockEntity.getBlockState().getValue(TrafficLightsBlock.TYPE) : TrafficLightsBlock.MountType.AUTO;
            if (pendingMountType == null) {
                pendingMountType = currentMountType;
            }
            mountTypeButton = this.addDrawableChild(
                    ButtonWidget.builderCompat(
                            Text.literal(pendingMountType.getDisplayName()),
                            button -> toggleMountType())
                            .dimensions(colLeft, panelY + buttonsYOffset + 50, buttonW * 2 + buttonGap, 20)
                            .build()
            );
        }
    }

    private static String countdownNumberModeName(int mode) {
        return switch (mode) {
            case 2 -> "十六进制";
            case 1 -> "百起步十";
            default -> "99";
        };
    }

    private void applyCountdownLayoutVisibility() {
        if (countdownNumberModeButton != null) {
            countdownNumberModeButton.visible = countdownFullDisplay;
            countdownNumberModeButton.active = countdownFullDisplay;
        }
        if (countdownRedField != null) {
            countdownRedField.visible = !countdownFullDisplay;
            countdownRedField.active = !countdownFullDisplay;
        }
        if (countdownGreenField != null) {
            countdownGreenField.visible = !countdownFullDisplay;
            countdownGreenField.active = !countdownFullDisplay;
        }
    }

    private int parseCountdownSeconds(TextFieldWidget field, int fallback) {
        if (field == null) {
            return fallback;
        }
        String text = field.getText().trim();
        if (text.isEmpty()) {
            return fallback;
        }
        try {
            return Math.max(0, Math.min(300, Integer.parseInt(text)));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private void sendCountdownCondition() {
        if (!isCountdownTimer) {
            return;
        }
        countdownRedFrom = parseCountdownSeconds(countdownRedField, countdownRedFrom);
        countdownGreenFrom = parseCountdownSeconds(countdownGreenField, countdownGreenFrom);
        TrafficLightsCountdownUpdatePacket packet = new TrafficLightsCountdownUpdatePacket(
                pos, countdownFullDisplay, countdownRedFrom, countdownGreenFrom,
                countdownNumberMode, blockEntity != null && blockEntity.isHidePatternOnGreen(),
                blockEntity != null && blockEntity.isYellowFlashAlways(),
                blockEntity == null || blockEntity.isBlinkCountdownWithFlash(),
                blockEntity != null && blockEntity.isShowBusText());
        FriendlyByteBuf buf = NetworkCompat.newBuffer();
        packet.write(buf);
        NetworkCompat.sendToServer(ModMessages.UPDATE_TRAFFIC_LIGHTS_COUNTDOWN, buf);
    }

    private void toggleMountType() {
        if (blockEntity == null || !blockEntity.getBlockState().hasProperty(TrafficLightsBlock.TYPE)) return;

        pendingMountType = pendingMountType == TrafficLightsBlock.MountType.AUTO ?
                TrafficLightsBlock.MountType.SIMPLE :
                pendingMountType == TrafficLightsBlock.MountType.SIMPLE ?
                        TrafficLightsBlock.MountType.POLE : TrafficLightsBlock.MountType.AUTO;

        if (mountTypeButton != null) {
            mountTypeButton.setMessage(Text.literal(pendingMountType.getDisplayName()));
        }
    }

    private int getPavementSliderRows() {
        return (isPavement && phaseCount > 1) ? phaseIndices.size() : 0;
    }

    private int getShowSecondsYOffset() {
        return PHASE_SLIDER_START_Y + getPavementSliderRows() * PHASE_SLIDER_ROW_HEIGHT + PAVEMENT_ROW_GAP;
    }

    private int getPavementButtonsYOffset() {
        return getShowSecondsYOffset() + 20 + PAVEMENT_ROW_GAP;
    }

    private int getPanelHeight() {
        int buttonsYOffset = getPavementButtonsYOffset();
        int patternButtonY = buttonsYOffset + 25;
        return patternButtonY + 20 + PAVEMENT_BOTTOM_MARGIN;
    }

    
    private int getSliderRows() {
        return Math.max(1, Math.min(phaseIndices.size(), MAX_PHASE_SLIDERS));
    }

    private int getPreviewYOffset() {
        return PHASE_SLIDER_START_Y + getSliderRows() * PHASE_SLIDER_ROW_HEIGHT + 10;
    }

    private int getButtonsYOffset() {
        return getPreviewYOffset() + PREVIEW_SIZE + 15;
    }

    private int getWaitingAreaButtonsYOffset() {
        return WA_BUTTON_START_Y + 3 * WA_BUTTON_ROW_HEIGHT + 8;
    }

    private int getWaitingAreaPanelHeight() {
        return getWaitingAreaButtonsYOffset() + 70 + PANEL_BOTTOM_MARGIN;
    }

    private static int[] loadWaitingAreaPatterns(TrafficLightsBlockEntity entity, int count) {
        int[] patterns = new int[count];
        int[] stored = entity != null ? entity.getWaitingAreaPatterns() : new int[0];
        for (int i = 0; i < count; i++) {
            patterns[i] = i < stored.length ? stored[i] : WaitingAreaTurnLeftAnimation.PATTERN_AUTO;
        }
        return patterns;
    }

    private int getTrafficPanelHeight() {
        int extra = isCountdownTimer ? 70 : 95;
        return getButtonsYOffset() + extra + PANEL_BOTTOM_MARGIN;
    }

    private void openTimingScreen() {
        if (blockEntity == null || blockEntity.getGroupId() == null) return;
        ApiCompat.setScreen(Minecraft.getInstance(), new TrafficLightsTimingScreen(
                blockEntity.getGroupId(), blockEntity.getGroupPositions()));
    }

    private void openPatternSelectScreen() {
        ApiCompat.setScreen(Minecraft.getInstance(), new TrafficLightsPatternCategorySelectScreen(pos));
    }

    private void setSelectedPhase(PhaseOption option) {
        this.selectedPhase = option.index;
        for (PhaseOption entry : phaseOptions) {
            entry.selected = entry.index == this.selectedPhase;
        }
    }

    private int patternColor(int index) {
        int value = index >= 0 && index < waitingAreaPatterns.length
                ? waitingAreaPatterns[index] : WaitingAreaTurnLeftAnimation.PATTERN_AUTO;
        return switch (value) {
            case WaitingAreaTurnLeftAnimation.PATTERN_RED -> 0xFF0000;
            case WaitingAreaTurnLeftAnimation.PATTERN_ENTER -> 0xFEB300;
            case WaitingAreaTurnLeftAnimation.PATTERN_GREEN -> 0x2FD899;
            default -> 0x888888;
        };
    }

    private void setPhasePattern(int pattern) {
        if (selectedPhase < 0 || selectedPhase >= waitingAreaPatterns.length) return;
        waitingAreaPatterns[selectedPhase] = pattern;
        if (selectedPhase < phaseOptions.size()) {
            phaseOptions.get(selectedPhase).color = patternColor(selectedPhase);
        }
        syncWaitingAreaPatterns();
    }

    private void syncWaitingAreaPatterns() {
        int[] toSave = new int[phaseCount];
        for (int i = 0; i < phaseCount; i++) {
            toSave[i] = i < waitingAreaPatterns.length
                    ? waitingAreaPatterns[i] : WaitingAreaTurnLeftAnimation.PATTERN_AUTO;
        }
        if (blockEntity != null) {
            blockEntity.setWaitingAreaPatterns(toSave);
        }
        TrafficLightsWaitingAreaUpdatePacket packet = new TrafficLightsWaitingAreaUpdatePacket(pos, toSave);
        FriendlyByteBuf buf = NetworkCompat.newBuffer();
        packet.write(buf);
        NetworkCompat.sendToServer(ModMessages.UPDATE_TRAFFIC_LIGHTS_WAITING_AREA, buf);
    }

    private void openConditionScreen() {
        ApiCompat.setScreen(Minecraft.getInstance(), new TrafficLightsConditionScreen(pos));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context);

        int panelX, panelY;

        if (!isPavement && !isCountdownTimer && !isWaitingArea) {
            int listAreaWidth = this.width / 3;
            int rightAreaX = this.width / 3;
            int rightAreaWidth = this.width * 2 / 3;
            panelX = rightAreaX + (rightAreaWidth - RIGHT_PANEL_WIDTH) / 2;
            panelY = (this.height - getTrafficPanelHeight()) / 2;

            context.drawCenteredTextWithShadow(
                    this.textRenderer,
                    Text.translatable("text.yunbeiuc.traffic_lights.title"),
                    listAreaWidth / 2,
                    10,
                    0xFFFFFF
            );

            if (selectedOption != null) {
                context.drawTextWithShadow(
                        this.textRenderer,
                        Text.translatable("text.yunbeiuc.traffic_lights.current_selection",
                                Text.translatable(selectedOption.getTranslationKey())),
                        10,
                        this.height - 55,
                        0xFFFFFF
                );
            }
        } else if (isWaitingArea) {
            int listAreaWidth = this.width / 3;
            int rightAreaX = this.width / 3;
            int rightAreaWidth = this.width * 2 / 3;
            panelX = rightAreaX + (rightAreaWidth - RIGHT_PANEL_WIDTH) / 2;
            panelY = (this.height - getWaitingAreaPanelHeight()) / 2;

            context.drawCenteredTextWithShadow(
                    this.textRenderer,
                    Text.translatable("text.yunbeiuc.traffic_lights.title"),
                    listAreaWidth / 2,
                    10,
                    0xFFFFFF
            );
        } else {
            panelX = (this.width - RIGHT_PANEL_WIDTH) / 2;
            panelY = (this.height - (isPavement ? getPanelHeight() : getTrafficPanelHeight())) / 2;

            context.drawCenteredTextWithShadow(
                    this.textRenderer,
                    Text.translatable("text.yunbeiuc.traffic_lights.title"),
                    this.width / 2,
                    10,
                    0xFFFFFF
            );
        }

        int panelHeight = isPavement ? getPanelHeight()
                : isWaitingArea ? getWaitingAreaPanelHeight()
                : getTrafficPanelHeight();
        context.fill(panelX, panelY, panelX + RIGHT_PANEL_WIDTH, panelY + panelHeight, 0xAA333333);
        context.drawBorder(panelX, panelY, RIGHT_PANEL_WIDTH, panelHeight, 0xFFCCCCCC);

        context.drawCenteredTextWithShadow(
                this.textRenderer,
                Text.translatable("text.yunbeiuc.traffic_lights.settings_title"),
                panelX + RIGHT_PANEL_WIDTH / 2,
                panelY + 12,
                0xFFCCCCCC
        );

        if (isWaitingArea) {
            context.drawTextWithShadow(
                    this.textRenderer,
                    Text.literal("相位 " + (selectedPhase + 1) + " 图案"),
                    panelX + 20, panelY + 28,
                    0xFFAAAAAA
            );
        } else {
            context.drawTextWithShadow(
                    this.textRenderer,
                    Text.translatable("text.yunbeiuc.traffic_lights.phase_label"),
                    panelX + 20, panelY + 42,
                    0xFFAAAAAA
            );

            context.drawTextWithShadow(
                    this.textRenderer,
                    Text.translatable("text.yunbeiuc.traffic_lights.phase_value",
                            formatPhaseIndicesText(), phaseCount),
                    panelX + 20, panelY + 52,
                    0xFFFFFF00
            );
        }

        if (isCountdownTimer) {
            int rowY = panelY + getPreviewYOffset();
            context.drawTextWithShadow(
                    this.textRenderer,
                    Text.literal("读秒显示:"),
                    panelX + 20, rowY + 6,
                    0xFFAAAAAA
            );
            if (countdownFullDisplay) {
                context.drawTextWithShadow(
                        this.textRenderer,
                        Text.literal("数字模式:"),
                        panelX + 20, rowY + 34,
                        0xFFAAAAAA
                );
            } else {
                context.drawTextWithShadow(
                        this.textRenderer,
                        Text.literal("红灯"),
                        panelX + 22, rowY + 34,
                        0xFFAAAAAA
                );
                context.drawTextWithShadow(
                        this.textRenderer,
                        Text.literal("绿灯"),
                        panelX + 106, rowY + 34,
                        0xFFAAAAAA
                );
            }
        }

        if (!isPavement && !isCountdownTimer && !isWaitingArea && selectedOption != null) {
            int previewSize = PREVIEW_SIZE;
            int previewX = panelX + 10;
            int previewY = panelY + getPreviewYOffset();

            context.fill(previewX - 2, previewY - 2, previewX + previewSize + 2, previewY + previewSize + 2, 0xFF000000);
            context.drawBorder(previewX - 2, previewY - 2, previewSize + 4, previewSize + 4, 0xFFFFFFFF);

            int iconColor = selectedOption.getColor();
            int iconSize = 40;
            int iconX = previewX + (previewSize - iconSize) / 2;
            int iconY = previewY + (previewSize - iconSize) / 2;
            context.fill(iconX, iconY, iconX + iconSize, iconY + iconSize, 0xFF000000 | iconColor);

            context.drawTextWithShadow(
                    this.textRenderer,
                    Text.translatable(selectedOption.getTranslationKey()),
                    previewX + previewSize + 8,
                    previewY + 10,
                    0xFFFFFF
            );

            context.drawTextWithShadow(
                    this.textRenderer,
                    Text.translatable("text.yunbeiuc.traffic_lights.current_phase",
                            formatPhaseIndicesText(), phaseCount),
                    previewX + previewSize + 8,
                    previewY + 30,
                    0xFFAAAAAA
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

    private void saveAndClose() {
        if (this.client != null && this.client.level != null) {
            TrafficLightsBlockEntity.DirectionType selectedDirection = selectedOption != null ?
                    selectedOption.getDirectionType() : TrafficLightsBlockEntity.DirectionType.STRAIGHT_CIRCLE;

            int[] phaseIndicesArray = new int[phaseIndices.size()];
            for (int i = 0; i < phaseIndices.size(); i++) phaseIndicesArray[i] = phaseIndices.get(i);

            int finalDisplayMode = displayMode;
            int finalThreshold = threshold;

            if (isCountdownTimer) {
                sendCountdownCondition();
            }

            if (isWaitingArea) {
                syncWaitingAreaPatterns();
            } else {
                TrafficLightsUpdatePacket packet =
                        new TrafficLightsUpdatePacket(pos, phaseIndicesArray, selectedDirection, finalDisplayMode, finalThreshold, showSeconds);
                FriendlyByteBuf buf = NetworkCompat.newBuffer();
                packet.write(buf);
                NetworkCompat.sendToServer(ModMessages.UPDATE_TRAFFIC_LIGHTS, buf);
            }

            if (pendingMountType != null && blockEntity != null && blockEntity.getBlockState().hasProperty(TrafficLightsBlock.TYPE)) {
                TrafficLightsBlock.MountType currentType = blockEntity.getBlockState().getValue(TrafficLightsBlock.TYPE);
                if (pendingMountType != currentType) {
                    TrafficLightsMountTypeUpdatePacket mountPacket = new TrafficLightsMountTypeUpdatePacket(pos, pendingMountType);
                    FriendlyByteBuf mountBuf = NetworkCompat.newBuffer();
                    mountPacket.write(mountBuf);
                    NetworkCompat.sendToServer(ModMessages.UPDATE_TRAFFIC_LIGHTS_MOUNT_TYPE, mountBuf);
                }
            }
        }
        this.close();
    }

    public void setSelectedOption(DirectionOption option) {
        this.selectedOption = option;
    }

    private String formatPhaseIndicesText() {
        if (phaseIndices.isEmpty()) return "-";
        List<Integer> sorted = new ArrayList<>(phaseIndices);
        Collections.sort(sorted);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < sorted.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(sorted.get(i) + 1);
        }
        return sb.toString();
    }

    private void rebuildPhaseSliders() {
        for (PhaseSliderWidget slider : phaseSliders) {
            this.remove(slider);
        }
        phaseSliders.clear();
        for (ButtonWidget button : phaseRemoveButtons) {
            this.remove(button);
        }
        phaseRemoveButtons.clear();
        if (addPhaseButton != null) {
            this.remove(addPhaseButton);
            addPhaseButton = null;
        }

        int maxSliders = Math.min(MAX_PHASE_SLIDERS, phaseCount);

        for (int i = 0; i < phaseIndices.size(); i++) {
            final int slotIndex = i;
            int y = panelY + PHASE_SLIDER_START_Y + i * PHASE_SLIDER_ROW_HEIGHT;
            PhaseSliderWidget slider = this.addDrawableChild(
                    new PhaseSliderWidget(panelX + 20, y, 140, 20, phaseIndices.get(i), phaseCount, slotIndex)
            );
            phaseSliders.add(slider);

            if (i > 0) {
                ButtonWidget removeButton = this.addDrawableChild(
                        ButtonWidget.builderCompat(Text.literal("×"), button -> removePhaseSlider(slotIndex))
                                .dimensions(panelX + 165, y, 15, 20)
                                .build()
                );
                phaseRemoveButtons.add(removeButton);
            }
        }

        if (phaseSliders.size() < maxSliders) {
            int firstRowY = panelY + PHASE_SLIDER_START_Y;
            addPhaseButton = this.addDrawableChild(
                    ButtonWidget.builderCompat(Text.literal("+"), button -> openPhaseSelectScreen())
                            .dimensions(panelX + 165, firstRowY, 15, 20)
                            .build()
            );
        }
    }

    
    private void openPhaseSelectScreen() {
        ApiCompat.setScreen(Minecraft.getInstance(), new TrafficLightsPhaseMultiSelectScreen(
                this,
                Math.max(1, phaseCount),
                new ArrayList<>(phaseIndices),
                phases -> this.phaseIndices = new ArrayList<>(phases)
        ));
    }

    private void removePhaseSlider(int slotIndex) {
        if (slotIndex <= 0 || slotIndex >= phaseIndices.size()) return;
        phaseIndices.remove(slotIndex);
        if (isPavement) {
            relayoutPavementControls();
        } else {
            rebuildWidgetsCompat();
        }
    }

    private List<DirectionOption> createDirectionOptions() {
        List<DirectionOption> options = new ArrayList<>();
        options.add(new DirectionOption(TrafficLightsBlockEntity.DirectionType.STRAIGHT_CIRCLE,
                "text.yunbeiuc.traffic_lights.direction.straight_circle"));
        options.add(new DirectionOption(TrafficLightsBlockEntity.DirectionType.STRAIGHT_ARROW,
                "text.yunbeiuc.traffic_lights.direction.straight_arrow"));
        options.add(new DirectionOption(TrafficLightsBlockEntity.DirectionType.LEFT_TURN,
                "text.yunbeiuc.traffic_lights.direction.left_turn"));
        options.add(new DirectionOption(TrafficLightsBlockEntity.DirectionType.RIGHT_TURN,
                "text.yunbeiuc.traffic_lights.direction.right_turn"));
        options.add(new DirectionOption(TrafficLightsBlockEntity.DirectionType.TURN_AROUND,
                "text.yunbeiuc.traffic_lights.direction.turn_around"));
        options.add(new DirectionOption(TrafficLightsBlockEntity.DirectionType.NON_MOTOR_VEHICLES,
                "text.yunbeiuc.traffic_lights.direction.non_motor_vehicles"));
        options.add(new DirectionOption(TrafficLightsBlockEntity.DirectionType.NON_MOTOR_VEHICLES_LEFT_TURN,
                "text.yunbeiuc.traffic_lights.direction.non_motor_vehicles_left_turn"));
        options.add(new DirectionOption(TrafficLightsBlockEntity.DirectionType.NON_MOTOR_VEHICLES_RIGHT_TURN,
                "text.yunbeiuc.traffic_lights.direction.non_motor_vehicles_right_turn"));
        options.add(new DirectionOption(TrafficLightsBlockEntity.DirectionType.COLOR_FLASH,
                "text.yunbeiuc.traffic_lights.direction.color_flash"));
        options.add(new DirectionOption(TrafficLightsBlockEntity.DirectionType.SLOW_FLASH,
                "text.yunbeiuc.traffic_lights.direction.slow_flash"));
        options.add(new DirectionOption(TrafficLightsBlockEntity.DirectionType.LANE_BOTTOM,
                "text.yunbeiuc.traffic_lights.direction.lane_bottom"));
        options.add(new DirectionOption(TrafficLightsBlockEntity.DirectionType.LANE_BOTTOM_LEFT,
                "text.yunbeiuc.traffic_lights.direction.lane_bottom_left"));
        options.add(new DirectionOption(TrafficLightsBlockEntity.DirectionType.LANE_BOTTOM_RIGHT,
                "text.yunbeiuc.traffic_lights.direction.lane_bottom_right"));
        options.add(new DirectionOption(TrafficLightsBlockEntity.DirectionType.LANE_CLOSE,
                "text.yunbeiuc.traffic_lights.direction.lane_close"));        return options;
    }

    private class PhaseSliderWidget extends SliderWidget {
        private final int phaseCount;
        private final int slotIndex;
        private int currentPhase;

        public PhaseSliderWidget(int x, int y, int width, int height, int initialPhase, int phaseCount, int slotIndex) {
            super(x, y, width, height,
                    Text.literal("相位: " + (initialPhase + 1) + " / " + phaseCount),
                    (double) initialPhase / Math.max(1, phaseCount - 1));
            this.phaseCount = phaseCount;
            this.slotIndex = slotIndex;
            this.currentPhase = initialPhase;
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            this.setMessage(Text.literal("相位: " + (currentPhase + 1) + " / " + phaseCount));
        }

                public void onClickCompat(double mouseX, double mouseY) {
            snapToMouse(mouseX);
        }

                protected void onDragCompat(double mouseX, double mouseY, double deltaX, double deltaY) {
            snapToMouse(mouseX);
        }

        private void snapToMouse(double mouseX) {
            double raw = Mth.clamp((mouseX - (this.getX() + 4)) / (double) (this.getWidth() - 8), 0.0, 1.0);
            int steps = Math.max(1, phaseCount - 1);
            int snapped = Math.max(0, Math.min((int) Math.round(raw * steps), phaseCount - 1));
            this.value = (double) snapped / steps;
            applyValue();
        }

        @Override
        protected void applyValue() {
            int steps = Math.max(1, phaseCount - 1);
            int desired = Math.max(0, Math.min((int) Math.round(this.value * steps), phaseCount - 1));

            int resolved = desired;
            if (isTaken(resolved)) {
                resolved = -1;
                for (int offset = 1; offset < phaseCount; offset++) {
                    int upper = desired + offset;
                    int lower = desired - offset;
                    if (upper < phaseCount && !isTaken(upper)) {
                        resolved = upper;
                        break;
                    }
                    if (lower >= 0 && !isTaken(lower)) {
                        resolved = lower;
                        break;
                    }
                }
                if (resolved < 0) resolved = currentPhase;
            }

            currentPhase = resolved;
            this.value = (double) currentPhase / steps;
            if (slotIndex < phaseIndices.size()) {
                phaseIndices.set(slotIndex, currentPhase);
            }
            updateMessage();
        }

        private boolean isTaken(int candidate) {
            for (int i = 0; i < phaseIndices.size(); i++) {
                if (i != slotIndex && phaseIndices.get(i) == candidate) return true;
            }
            return false;
        }
    }

    private static class DirectionOption {
        private final TrafficLightsBlockEntity.DirectionType directionType;
        private final String translationKey;

        public DirectionOption(TrafficLightsBlockEntity.DirectionType directionType, String translationKey) {
            this.directionType = directionType;
            this.translationKey = translationKey;
        }

        public TrafficLightsBlockEntity.DirectionType getDirectionType() {
            return directionType;
        }

        public String getTranslationKey() {
            return translationKey;
        }

        public int getColor() {
            return switch (directionType) {
                case STRAIGHT_CIRCLE -> 0x00AA00;
                case STRAIGHT_ARROW -> 0x006600;
                case LEFT_TURN -> 0x0000FF;
                case RIGHT_TURN -> 0xFF6600;
                case TURN_AROUND -> 0xAA00AA;
                case NON_MOTOR_VEHICLES -> 0x00AAAA;
                case NON_MOTOR_VEHICLES_LEFT_TURN -> 0x0088AA;
                case NON_MOTOR_VEHICLES_RIGHT_TURN -> 0x00AA88;
                case LANE_BOTTOM -> 0x00CC00;
                case LANE_BOTTOM_LEFT -> 0x00CC44;
                case LANE_BOTTOM_RIGHT -> 0x00CC88;
                case LANE_CLOSE -> 0xCC0000;
                case COLOR_FLASH -> 0xFFAA00;
                case SLOW_FLASH -> 0xFFCC00;
            };
        }
    }

    private static class PhaseOption {
        private final int index;
        private boolean selected;
        private int color;

        private PhaseOption(int index, int color) {
            this.index = index;
            this.color = color;
        }

        public boolean isSelected() {
            return selected;
        }

        public int getColor() {
            return color;
        }
    }

    private class PhaseListWidget extends AbstractOptionListWidget<PhaseOption> {
        public PhaseListWidget(Minecraft client, int width, int height, int top, int bottom, int itemHeight,
                               List<PhaseOption> entries, Consumer<PhaseOption> onSelect) {
            super(client, width, height, top, bottom, itemHeight, entries,
                    PhaseOption::isSelected, onSelect,
                    option -> Text.literal("相位 " + (option.index + 1)), PhaseOption::getColor);
        }
    }

    private class DirectionListWidget extends AbstractOptionListWidget<DirectionOption> {
        public DirectionListWidget(Minecraft client, int width, int height, int top, int bottom, int itemHeight,
                                    List<DirectionOption> directionOptions, Consumer<DirectionOption> onSelect) {
            super(client, width, height, top, bottom, itemHeight, directionOptions,
                    option -> option == selectedOption, onSelect,
                    option -> Text.translatable(option.getTranslationKey()), DirectionOption::getColor,
                    option -> com.beigu.yunbeiuc.util.TrafficLightsDirectionIcons.get(option.getDirectionType()));
        }
    }

    @Override
    public boolean shouldPauseCompat() {
        return false;
    }
}
