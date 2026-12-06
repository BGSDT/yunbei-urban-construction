package com.beigu.yunbeiuc.screen;
import com.beigu.yunbeiuc.api.ApiCompat;
import com.beigu.yunbeiuc.api.network.NetworkCompat;

import com.beigu.yunbeiuc.api.text.Text;

import com.beigu.yunbeiuc.block.custom.traffic.TrafficLightsBlock;
import com.beigu.yunbeiuc.entity.TrafficLightsBlockEntity;
import com.beigu.yunbeiuc.network.ModMessages;
import com.beigu.yunbeiuc.network.TrafficLightsMarkerUpdatePacket;
import com.beigu.yunbeiuc.network.TrafficLightsStaticStateUpdatePacket;
import com.beigu.yunbeiuc.network.TrafficLightsMountTypeUpdatePacket;
import com.beigu.yunbeiuc.api.gui.GuiPlatform;
import com.beigu.yunbeiuc.api.mapper.VersionServices;
import dev.architectury.networking.NetworkManager;
import io.netty.buffer.Unpooled;
import net.minecraft.world.level.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;



public class TrafficLightsStaticStateScreen extends Screen {
    private final BlockPos pos;

    private final List<DirectionOption> options;
    private DirectionListWidget listWidget;
    private DirectionOption selectedOption;
    private TrafficLightsBlock.LightState selectedColor = TrafficLightsBlock.LightState.RED;
    private ButtonWidget mountTypeButton;
    private TrafficLightsBlock.MountType pendingMountType;

    private int panelX;
    private int panelY;

    private TextFieldWidget markerField;
    private boolean markerGroup;
    private String markerId = "";

    private static final GuiPlatform GUI = VersionServices.gui();
    private static final int RIGHT_PANEL_WIDTH = 200;
    private static final int RIGHT_PANEL_HEIGHT = 270;

    private int panelHeight() {
        return markerGroup ? 300 : RIGHT_PANEL_HEIGHT;
    }

    public TrafficLightsStaticStateScreen(BlockPos pos) {
        super(Text.translatable("text.yunbeiuc.traffic_lights_static_state.title"));
        this.pos = pos;

        this.options = createDirectionOptions();
        TrafficLightsBlockEntity blockEntity = Minecraft.getInstance().level != null
                ? (TrafficLightsBlockEntity) Minecraft.getInstance().level.getBlockEntity(pos) : null;

        if (blockEntity != null) {
            this.markerGroup = blockEntity.isMarkerGroup();
            this.markerId = blockEntity.getMarkerId();
            for (DirectionOption option : options) {
                if (option.getDirectionType() == blockEntity.getDirectionType()) {
                    this.selectedOption = option;
                    break;
                }
            }
            var state = blockEntity.getBlockState();
            if (state.hasProperty(TrafficLightsBlock.LIGHT_STATE)) {
                this.selectedColor = state.getValue(TrafficLightsBlock.LIGHT_STATE);
            }
        }
        if (this.selectedOption == null && !options.isEmpty()) {
            this.selectedOption = options.get(0);
        }
    }

    @Override
    protected void init() {
        super.init();

        TrafficLightsBlockEntity blockEntity = Minecraft.getInstance().level != null
                ? (TrafficLightsBlockEntity) Minecraft.getInstance().level.getBlockEntity(pos) : null;
        Block currentBlock = blockEntity != null ? blockEntity.getBlockState().getBlock() : null;

        boolean isPavement = currentBlock == com.beigu.yunbeiuc.block.MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_GRAY.get()
                || currentBlock == com.beigu.yunbeiuc.block.MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_BLACK.get()
                || currentBlock == com.beigu.yunbeiuc.block.MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_GREEN_TAIPEI.get();

        boolean isWaitingAreaStraight = currentBlock == com.beigu.yunbeiuc.block.MunicipalBlocks.TRAFFIC_LIGHTS_WAITING_AREA_STRAIGHT.get();
        boolean isWaitingArea = currentBlock == com.beigu.yunbeiuc.block.MunicipalBlocks.TRAFFIC_LIGHTS_WAITING_AREA_TURN_LEFT.get()
                || isWaitingAreaStraight;

        if (!isPavement && !isWaitingArea) {
            int listWidth = this.width / 3;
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

            int rightAreaX = this.width / 3;
            int rightAreaWidth = this.width * 2 / 3;
            this.panelX = rightAreaX + (rightAreaWidth - RIGHT_PANEL_WIDTH) / 2;
            this.panelY = (this.height - panelHeight()) / 2;
        } else {
            this.panelX = (this.width - RIGHT_PANEL_WIDTH) / 2;
            this.panelY = (this.height - panelHeight()) / 2;
        }

        if (markerGroup) {
            markerField = GUI.createTextField(this.textRenderer, panelX + 20, panelY + 42,
                    160, 20, Text.literal("标识"));
            GUI.setMaxLength(markerField, 8);
            GUI.setText(markerField, markerId);
            GUI.setChangedListener(markerField, text -> {
                String filtered = text.toUpperCase(java.util.Locale.ROOT)
                        .replaceAll("[^A-Za-z0-9]", "");
                if (filtered.length() > 8) {
                    filtered = filtered.substring(0, 8);
                }
                markerId = filtered;
                if (!filtered.equals(text)) {
                    GUI.setText(markerField, filtered);
                }
            });
            this.addDrawableChild(markerField);
        }

        if (markerGroup && blockEntity != null && blockEntity.getGroupId() != null) {
            this.addDrawableChild(ButtonWidget.builderCompat(
                            Text.literal("组设置 / 时间表"),
                            button -> ApiCompat.setScreen(Minecraft.getInstance(),
                                    new TrafficLightsTimingScreen(blockEntity.getGroupId(),
                                            blockEntity.getGroupPositions())))
                    .dimensions(panelX + 30, panelY + 235, 140, 20)
                    .build());
        }

        int colorButtonY = panelY + (markerGroup ? 135 : 100);

        if (isPavement) {
            this.addDrawableChild(
                    ButtonWidget.builderCompat(Text.translatable("text.yunbeiuc.traffic_lights_static_state.color.red"),
                                    button -> this.selectedColor = TrafficLightsBlock.LightState.RED)
                            .dimensions(panelX + 20, colorButtonY, 160, 20)
                            .build()
            );
            this.addDrawableChild(
                    ButtonWidget.builderCompat(Text.translatable("text.yunbeiuc.traffic_lights_static_state.color.green"),
                                    button -> this.selectedColor = TrafficLightsBlock.LightState.GREEN)
                            .dimensions(panelX + 20, colorButtonY + 25, 160, 20)
                            .build()
            );
        } else if (isWaitingArea) {
            this.addDrawableChild(
                    ButtonWidget.builderCompat(Text.literal("全红"),
                                    button -> this.selectedColor = TrafficLightsBlock.LightState.RED)
                            .dimensions(panelX + 20, colorButtonY, 160, 20)
                            .build()
            );
            this.addDrawableChild(
                    ButtonWidget.builderCompat(Text.literal(isWaitingAreaStraight ? "可进入不可直行" : "可进入不可左转"),
                                    button -> this.selectedColor = TrafficLightsBlock.LightState.YELLOW)
                            .dimensions(panelX + 20, colorButtonY + 25, 160, 20)
                            .build()
            );
            this.addDrawableChild(
                    ButtonWidget.builderCompat(Text.literal("全绿"),
                                    button -> this.selectedColor = TrafficLightsBlock.LightState.GREEN)
                            .dimensions(panelX + 20, colorButtonY + 50, 160, 20)
                            .build()
            );
        } else {
            this.addDrawableChild(
                    ButtonWidget.builderCompat(Text.translatable("text.yunbeiuc.traffic_lights_static_state.color.red"),
                                    button -> this.selectedColor = TrafficLightsBlock.LightState.RED)
                            .dimensions(panelX + 20, colorButtonY, 160, 20)
                            .build()
            );
            this.addDrawableChild(
                    ButtonWidget.builderCompat(Text.translatable("text.yunbeiuc.traffic_lights_static_state.color.yellow"),
                                    button -> this.selectedColor = TrafficLightsBlock.LightState.YELLOW)
                            .dimensions(panelX + 20, colorButtonY + 25, 160, 20)
                            .build()
            );
            this.addDrawableChild(
                    ButtonWidget.builderCompat(Text.translatable("text.yunbeiuc.traffic_lights_static_state.color.green"),
                                    button -> this.selectedColor = TrafficLightsBlock.LightState.GREEN)
                            .dimensions(panelX + 20, colorButtonY + 50, 160, 20)
                            .build()
            );
        }

        this.addDrawableChild(
                ButtonWidget.builderCompat(Text.translatable("text.yunbeiuc.traffic_lights_static_state.save"), button -> saveAndClose())
                        .dimensions(panelX + 30, panelY + (markerGroup ? 260 : 210), 60, 20)
                        .build()
        );
        this.addDrawableChild(
                ButtonWidget.builderCompat(Text.translatable("text.yunbeiuc.traffic_lights_static_state.cancel"), button -> this.close())
                        .dimensions(panelX + 110, panelY + (markerGroup ? 260 : 210), 60, 20)
                        .build()
        );

        if (mountTypeButton != null) {
            this.remove(mountTypeButton);
        }
        TrafficLightsBlock.MountType currentMountType = getCurrentMountType();
        if (pendingMountType == null) {
            pendingMountType = currentMountType;
        }
        mountTypeButton = this.addDrawableChild(
                ButtonWidget.builderCompat(
                        Text.literal(pendingMountType.getDisplayName()),
                        button -> toggleMountType())
                        .dimensions(panelX + 30, panelY + (markerGroup ? 210 : 185), 140, 20)
                        .build()
        );
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context);

        TrafficLightsBlockEntity blockEntity = Minecraft.getInstance().level != null
                ? (TrafficLightsBlockEntity) Minecraft.getInstance().level.getBlockEntity(pos) : null;
        Block currentBlock = blockEntity != null ? blockEntity.getBlockState().getBlock() : null;

        boolean isPavement = currentBlock == com.beigu.yunbeiuc.block.MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_GRAY.get()
                || currentBlock == com.beigu.yunbeiuc.block.MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_BLACK.get()
                || currentBlock == com.beigu.yunbeiuc.block.MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_GREEN_TAIPEI.get();

        boolean isWaitingArea = currentBlock == com.beigu.yunbeiuc.block.MunicipalBlocks.TRAFFIC_LIGHTS_WAITING_AREA_TURN_LEFT.get()
                || currentBlock == com.beigu.yunbeiuc.block.MunicipalBlocks.TRAFFIC_LIGHTS_WAITING_AREA_STRAIGHT.get();

        if (!isPavement && !isWaitingArea) {
            int listAreaWidth = this.width / 3;

            context.drawCenteredTextWithShadow(
                    this.textRenderer,
                    this.title,
                    listAreaWidth / 2,
                    10,
                    0xFFFFFF
            );

            if (selectedOption != null) {
                context.drawTextWithShadow(
                        this.textRenderer,
                        Text.translatable("text.yunbeiuc.traffic_lights_static_state.current_selection",
                                Text.translatable(selectedOption.getTranslationKey())),
                        10,
                        this.height - 55,
                        0xFFFFFF
                );
            }
        } else {
            context.drawCenteredTextWithShadow(
                    this.textRenderer,
                    this.title,
                    this.width / 2,
                    10,
                    0xFFFFFF
            );
        }

        context.fill(panelX, panelY, panelX + RIGHT_PANEL_WIDTH, panelY + panelHeight(), 0xAA333333);
        context.drawBorder(panelX, panelY, RIGHT_PANEL_WIDTH, panelHeight(), 0xFFCCCCCC);

        context.drawCenteredTextWithShadow(
                this.textRenderer,
                Text.translatable("text.yunbeiuc.traffic_lights_static_state.settings_title"),
                panelX + RIGHT_PANEL_WIDTH / 2,
                panelY + 12,
                0xFFCCCCCC
        );

        if (markerGroup) {
            context.drawTextWithShadow(
                    this.textRenderer,
                    Text.literal("标识（字母/数字）"),
                    panelX + 20, panelY + 28,
                    0xFFAAAAAA
            );
        }

        context.drawTextWithShadow(
                this.textRenderer,
                Text.translatable("text.yunbeiuc.traffic_lights_static_state.color_label"),
                panelX + 20, panelY + (markerGroup ? 70 : 40),
                0xFFAAAAAA
        );

        if (selectedOption != null) {
            int previewSize = 40;
            int previewX = panelX + 20;
            int previewY = panelY + (markerGroup ? 85 : 55);
            int iconColor = colorToRgb(selectedColor);
            context.fill(previewX, previewY, previewX + previewSize, previewY + previewSize, 0xFF000000 | iconColor);
            context.drawBorder(previewX, previewY, previewSize, previewSize, 0xFFFFFFFF);
        }

        context.drawCenteredTextWithShadow(
                this.textRenderer,
                Text.literal("§e设置链接组时间序列后数据将被清除"),
                panelX + RIGHT_PANEL_WIDTH / 2,
                panelY + panelHeight() - 12,
                0xFEB300
        );

        super.render(context, mouseX, mouseY, delta);
    }

    private int colorToRgb(TrafficLightsBlock.LightState state) {
        return switch (state) {
            case RED -> 0xFF0000;
            case YELLOW -> 0xFEB300;
            case GREEN -> 0x2FD899;
            case GRAY -> 0x888888;
        };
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
            TrafficLightsBlockEntity blockEntity = (TrafficLightsBlockEntity) this.client.level.getBlockEntity(pos);
            Block currentBlock = blockEntity != null ? blockEntity.getBlockState().getBlock() : null;

            boolean isPavement = currentBlock == com.beigu.yunbeiuc.block.MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_GRAY.get()
                    || currentBlock == com.beigu.yunbeiuc.block.MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_BLACK.get();

            TrafficLightsBlockEntity.DirectionType selectedDirection;
            if (isPavement) {
                selectedDirection = TrafficLightsBlockEntity.DirectionType.STRAIGHT_CIRCLE;
            } else if (selectedOption != null) {
                selectedDirection = selectedOption.getDirectionType();
            } else {
                selectedDirection = TrafficLightsBlockEntity.DirectionType.STRAIGHT_CIRCLE;
            }

            boolean showSeconds = blockEntity != null ? blockEntity.isShowSeconds() : false;
            int fixedSeconds = blockEntity != null ? blockEntity.getFixedSeconds() : 10;

            if (markerGroup && markerId != null && !markerId.isEmpty()) {
                TrafficLightsMarkerUpdatePacket markerPacket =
                        new TrafficLightsMarkerUpdatePacket(pos, markerId);
                FriendlyByteBuf markerBuf = NetworkCompat.newBuffer();
                markerPacket.write(markerBuf);
                NetworkCompat.sendToServer(ModMessages.UPDATE_TRAFFIC_LIGHTS_MARKER, markerBuf);
            }

            TrafficLightsStaticStateUpdatePacket packet =
                    new TrafficLightsStaticStateUpdatePacket(pos, selectedDirection, selectedColor, showSeconds, fixedSeconds);
            FriendlyByteBuf buf = NetworkCompat.newBuffer();
            packet.write(buf);
            NetworkCompat.sendToServer(ModMessages.UPDATE_TRAFFIC_LIGHTS_STATIC_STATE, buf);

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

        public AbstractOptionListWidget.Icon getIcon() {
            return com.beigu.yunbeiuc.util.TrafficLightsDirectionIcons.get(directionType);
        }
    }

    private class DirectionListWidget extends AbstractOptionListWidget<DirectionOption> {
        public DirectionListWidget(Minecraft client, int width, int height, int top, int bottom, int itemHeight,
                                    List<DirectionOption> directionOptions, Consumer<DirectionOption> onSelect) {
            super(client, width, height, top, bottom, itemHeight, directionOptions,
                    option -> option == selectedOption, onSelect,
                    option -> Text.translatable(option.getTranslationKey()), DirectionOption::getColor,
                    DirectionOption::getIcon);
        }
    }

    @Override
    public boolean shouldPauseCompat() {
        return false;
    }

    private TrafficLightsBlock.MountType getCurrentMountType() {
        if (Minecraft.getInstance().level == null) return TrafficLightsBlock.MountType.AUTO;
        TrafficLightsBlockEntity blockEntity = (TrafficLightsBlockEntity) Minecraft.getInstance().level.getBlockEntity(pos);
        if (blockEntity != null && blockEntity.getBlockState().hasProperty(TrafficLightsBlock.TYPE)) {
            return blockEntity.getBlockState().getValue(TrafficLightsBlock.TYPE);
        }
        return TrafficLightsBlock.MountType.AUTO;
    }

    private void toggleMountType() {
        pendingMountType = pendingMountType == TrafficLightsBlock.MountType.AUTO ?
                TrafficLightsBlock.MountType.SIMPLE :
                pendingMountType == TrafficLightsBlock.MountType.SIMPLE ?
                        TrafficLightsBlock.MountType.POLE : TrafficLightsBlock.MountType.AUTO;

        if (mountTypeButton != null) {
            mountTypeButton.setMessage(Text.literal(pendingMountType.getDisplayName()));
        }
    }
}
