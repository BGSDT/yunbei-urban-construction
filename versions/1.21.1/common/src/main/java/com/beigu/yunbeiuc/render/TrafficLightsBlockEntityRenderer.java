package com.beigu.yunbeiuc.render;

import com.beigu.yunbeiuc.api.ApiCompat;
import com.beigu.yunbeiuc.api.resource.Id;
import com.beigu.yunbeiuc.api.resource.IdAdapter;
import com.beigu.yunbeiuc.util.WaitingAreaTurnLeftAnimation;
import com.beigu.yunbeiuc.util.WaitingAreaStraightAnimation;

import com.beigu.yunbeiuc.YunbeiUrbanConstruction;
import com.beigu.yunbeiuc.block.MunicipalBlocks;
import com.beigu.yunbeiuc.block.custom.traffic.TrafficLightsBlock;
import com.beigu.yunbeiuc.entity.TrafficLightsBlockEntity;
import com.beigu.yunbeiuc.item.ModItems;
import com.beigu.yunbeiuc.util.CustomFontRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.chat.Component;
import com.beigu.yunbeiuc.api.text.Text;
import net.minecraft.core.Direction;
import com.mojang.math.Axis;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;



public class TrafficLightsBlockEntityRenderer implements BlockEntityRenderer<TrafficLightsBlockEntity> {
    private final Font textRenderer;

    private static final float FOGGY_PATTERN_SIZE = 0.26f;

    public TrafficLightsBlockEntityRenderer(BlockEntityRendererProvider.Context ctx) {
        this.textRenderer = ctx.getFont();
    }

    private static final float WARNING_CROSSING_PATTERN_Y = 1.0625f;
    private static final float WARNING_CROSSING_PATTERN_Z = 0.12f;

    private float getZOffset(TrafficLightsBlock.MountType mountType, Block currentBlock) {
        if (isWarningCrossingBlock(currentBlock)) return WARNING_CROSSING_PATTERN_Z;
        if (currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_GREEN_TAIPEI.get()) return 0.16f;
        if (currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_FRAME.get()) return 0.15f;
        if (currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_COUNTDOWN_TIMER_FRAME.get()) return 0.15f;
        if (mountType == TrafficLightsBlock.MountType.POLE) {
            if (isPavementBlock(currentBlock)) return -0.46f;
            else if (currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_FOGGY.get()) return -0.75f;
            else if ((currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_COUNTDOWN_TIMER.get() || currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_COUNTDOWN_TIMER_FRAME.get())) return -0.74f;
            else return -0.53f;
        }
        if (mountType == TrafficLightsBlock.MountType.SIMPLE) {
            if (isPavementBlock(currentBlock)) return -0.33f;
            else if (currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_FOGGY.get()) return -0.40f;
            else if ((currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_COUNTDOWN_TIMER.get() || currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_COUNTDOWN_TIMER_FRAME.get())) return -0.35f;
            else return -0.33f;
        }
        return -0.53f;
    }

    private boolean isPavementBlock(Block currentBlock) {
        return currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_BLACK.get()
                || currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_GRAY.get()
                || currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_GREEN_TAIPEI.get();
    }

    private static boolean isWarningCrossingBlock(Block block) {
        return block == MunicipalBlocks.INSTRUMENT_WARNING_CROSSING_FLUORESCENT_RED.get()
                || block == MunicipalBlocks.INSTRUMENT_WARNING_CROSSING_FLUORESCENT_RED_TEXT.get()
                || block == MunicipalBlocks.INSTRUMENT_WARNING_CROSSING_FLUORESCENT_GREEN_TEXT.get();
    }

    private static final ResourceLocation LEFT_TURN_RED = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/left_turn_red.png");
    private static final ResourceLocation LEFT_TURN_YELLOW = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/left_turn_yellow.png");
    private static final ResourceLocation LEFT_TURN_GREEN = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/left_turn_green.png");
    private static final ResourceLocation STRAIGHT_CIRCLE_RED = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/straight_red.png");
    private static final ResourceLocation STRAIGHT_CIRCLE_YELLOW = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/straight_yellow.png");
    private static final ResourceLocation STRAIGHT_CIRCLE_GREEN = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/straight_green.png");
    private static final ResourceLocation STRAIGHT_ARROW_RED = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/straight_arrow_red.png");
    private static final ResourceLocation STRAIGHT_ARROW_YELLOW = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/straight_arrow_yellow.png");
    private static final ResourceLocation STRAIGHT_ARROW_GREEN = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/straight_arrow_green.png");
    private static final ResourceLocation RIGHT_TURN_RED = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/right_turn_red.png");
    private static final ResourceLocation RIGHT_TURN_YELLOW = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/right_turn_yellow.png");
    private static final ResourceLocation RIGHT_TURN_GREEN = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/right_turn_green.png");
    private static final ResourceLocation TURN_AROUND_RED = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/turn_around_red.png");
    private static final ResourceLocation TURN_AROUND_YELLOW = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/turn_around_yellow.png");
    private static final ResourceLocation TURN_AROUND_GREEN = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/turn_around_green.png");
    private static final ResourceLocation NON_MOTOR_VEHICLES_RED = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/non_motor_vehicles_red.png");
    private static final ResourceLocation NON_MOTOR_VEHICLES_YELLOW = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/non_motor_vehicles_yellow.png");
    private static final ResourceLocation NON_MOTOR_VEHICLES_GREEN = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/non_motor_vehicles_green.png");
    private static final ResourceLocation NON_MOTOR_VEHICLES_LEFT_TURN_RED = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/non_motor_vehicles_left_turn_red.png");
    private static final ResourceLocation NON_MOTOR_VEHICLES_LEFT_TURN_YELLOW = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/non_motor_vehicles_left_turn_yellow.png");
    private static final ResourceLocation NON_MOTOR_VEHICLES_LEFT_TURN_GREEN = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/non_motor_vehicles_left_turn_green.png");
    private static final ResourceLocation NON_MOTOR_VEHICLES_RIGHT_TURN_RED = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/non_motor_vehicles_right_turn_red.png");
    private static final ResourceLocation NON_MOTOR_VEHICLES_RIGHT_TURN_YELLOW = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/non_motor_vehicles_right_turn_yellow.png");
    private static final ResourceLocation NON_MOTOR_VEHICLES_RIGHT_TURN_GREEN = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/non_motor_vehicles_right_turn_green.png");
    private static final ResourceLocation LANE_BOTTOM_RED = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/lane_bottom_red.png");
    private static final ResourceLocation LANE_BOTTOM_YELLOW = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/lane_bottom_yellow.png");
    private static final ResourceLocation LANE_BOTTOM_GREEN = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/lane_bottom_green.png");
    private static final ResourceLocation LANE_BOTTOM_LEFT_RED = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/lane_bottom_left_red.png");
    private static final ResourceLocation LANE_BOTTOM_LEFT_YELLOW = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/lane_bottom_left_yellow.png");
    private static final ResourceLocation LANE_BOTTOM_LEFT_GREEN = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/lane_bottom_left_green.png");
    private static final ResourceLocation LANE_BOTTOM_RIGHT_RED = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/lane_bottom_right_red.png");
    private static final ResourceLocation LANE_BOTTOM_RIGHT_YELLOW = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/lane_bottom_right_yellow.png");
    private static final ResourceLocation LANE_BOTTOM_RIGHT_GREEN = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/lane_bottom_right_green.png");
    private static final ResourceLocation LANE_CLOSE_RED = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/lane_close_red.png");
    private static final ResourceLocation LANE_CLOSE_YELLOW = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/lane_close_yellow.png");
    private static final ResourceLocation LANE_CLOSE_GREEN = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/lane_close_green.png");
    private static final ResourceLocation PAVEMENT_RED = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/pavement_red.png");
    private static final ResourceLocation PAVEMENT_GREEN = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/pavement_green.png");
    private static final ResourceLocation PAVEMENT_RED_TAIPEI = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/pavement_red_taipei.png");
    private static final ResourceLocation[] PAVEMENT_GREEN_TAIPEI_FRAMES = {
            ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/pavement_green_taipei_1.png"),
            ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/pavement_green_taipei_2.png"),
            ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/pavement_green_taipei_3.png"),
            ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/pavement_green_taipei_4.png"),
            ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/pavement_green_taipei_5.png")
    };
    private static final ResourceLocation SLOW_RED = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/slow_red.png");
    private static final ResourceLocation SLOW_YELLOW = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/slow_yellow.png");
    private static final ResourceLocation SLOW_GREEN = ResourceLocation.fromNamespaceAndPath(YunbeiUrbanConstruction.MOD_ID, "textures/block/lights/slow_green.png");

    @Override
    public void render(TrafficLightsBlockEntity entity, float tickDelta, PoseStack matrices, MultiBufferSource vertexConsumers, int light, int overlay) {
        TrafficLightsBlockEntity.DirectionType directiontype = entity.getDirectionType();

        Direction facing = entity.getBlockState().getValue(TrafficLightsBlock.FACING);
        TrafficLightsBlock.LightState type = entity.getBlockState().getValue(TrafficLightsBlock.LIGHT_STATE);
        TrafficLightsBlock.MountType mountType = TrafficLightsBlock.resolveMountType(entity.getLevel(), entity.getBlockPos(), entity.getBlockState());
        Block currentBlock = entity.getBlockState().getBlock();
        renderPhaseText(entity, matrices, vertexConsumers, light, currentBlock);
        if (currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_WAITING_AREA_TURN_LEFT.get()
                || currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_WAITING_AREA_STRAIGHT.get()) {
            renderWaitingArea(entity, matrices, vertexConsumers, light, overlay, facing, type, mountType);
            return;
        }
        boolean pulseHidden = entity.isCountdownPulseHidden();
        boolean hideOnGreen = entity.isHidePatternOnGreen()
                && type == TrafficLightsBlock.LightState.GREEN;
        if ((currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_COUNTDOWN_TIMER.get() || currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_COUNTDOWN_TIMER_FRAME.get())){
            renderText(entity, matrices, vertexConsumers, light, facing, type, mountType, currentBlock, pulseHidden, hideOnGreen);
            return;
        } else if (currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_GRAY_SHANGHAI.get() ||
                currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_BLACK_SHANGHAI.get() ||
                currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_GREEN_TAIPEI.get()) {
            renderTimeText(entity, matrices, vertexConsumers, light, facing, type, mountType, currentBlock, pulseHidden, hideOnGreen);
        }
        if (!hideOnGreen && !(entity.isYellowFlashAlways() && ((System.currentTimeMillis() / 500) % 2 == 0))) {
            renderLogo(matrices, vertexConsumers, light, overlay, facing, directiontype, type, currentBlock, mountType);
        }
        renderBusText(entity, matrices, vertexConsumers, light, facing, type, currentBlock, mountType);

        if (isPavementBlock(currentBlock) && entity.isShowSeconds()) {
            renderPavementSeconds(entity, matrices, vertexConsumers, light, facing, type, mountType, currentBlock, pulseHidden || hideOnGreen);
        }
    }

    private void renderPavementSeconds(TrafficLightsBlockEntity entity, PoseStack matrices, MultiBufferSource vertexConsumers, int light, Direction facing, TrafficLightsBlock.LightState lightState, TrafficLightsBlock.MountType mountType, Block currentBlock, boolean hideNumber) {
        int remaining;
        if (entity.isInGroup()) {
            TrafficLightsBlockEntity.LightTimingInfo info = entity.getLightTimingInfo();

            remaining = info.getActiveRemaining();
            if (remaining < 0) {
                return;
            }
        } else {
            remaining = entity.getFixedSeconds();
        }

        int color = (lightState == TrafficLightsBlock.LightState.RED) ? 0xFF0000 : 0x2FD899;

        float logoY = (lightState == TrafficLightsBlock.LightState.RED || lightState == TrafficLightsBlock.LightState.YELLOW)
                ? 3.85f / 16f : -3.85f / 16f;
        if (currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_GREEN_TAIPEI.get()) logoY = (lightState == TrafficLightsBlock.LightState.RED || lightState == TrafficLightsBlock.LightState.YELLOW)
                ? 3.3875f / 16f : -3.3875f / 16f;
        float y = -logoY;
        float z = getZOffset(mountType, currentBlock);

        matrices.pushPose();

        matrices.translate(0.5, 0.5, 0.5);
        matrices.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        float x = 0f;
        if (currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_GREEN_TAIPEI.get()) x = 5f / 16f;
        matrices.translate(0.2f + x, y, z);

        float scaleValue = 0.07f;
        matrices.scale(scaleValue, -scaleValue, scaleValue);

        String text = entity.formatCountdown(remaining);

        CustomFontRenderer.renderText(
                matrices, vertexConsumers, "88", 0X2e3134,
                0, -2.5f, 0,
                0.035f,
                light,
                CustomFontRenderer.TextAlignment.RIGHT,
                "ds_digital",
                1,
                1.4f
        );

        if (hideNumber) {
            matrices.popPose();
            return;
        }

        if (lightState == TrafficLightsBlock.LightState.GRAY){
            matrices.popPose();
            return;
        }

        matrices.translate(0f, 0.0f, 0.01f);

        CustomFontRenderer.renderText(
                matrices, vertexConsumers, text, color,
                0, -2.5f, 0,
                0.035f,
                light,
                CustomFontRenderer.TextAlignment.RIGHT,
                "ds_digital",
                1,
                1.4f
        );

        matrices.popPose();
    }

    private void renderLogo(PoseStack matrices, MultiBufferSource vertexConsumers, int light, int overlay, Direction facing, TrafficLightsBlockEntity.DirectionType directionType, TrafficLightsBlock.LightState lightState, Block currentBlock, TrafficLightsBlock.MountType mountType) {
        ResourceLocation texture;

        if (directionType == TrafficLightsBlockEntity.DirectionType.COLOR_FLASH) {
            long currentTimeMillis = System.currentTimeMillis();
            int flashPhase = (int) ((currentTimeMillis / 500) % 2);
            if (flashPhase == 0) {
                return;
            }
        }

        if (directionType == TrafficLightsBlockEntity.DirectionType.SLOW_FLASH) {
            long currentTimeMillis = System.currentTimeMillis();
            int flashPhase = (int) ((currentTimeMillis / 500) % 2);
            if (flashPhase == 0) {
                return;
            }
        }

        if (isPavementBlock(currentBlock)) {
            texture = switch (lightState) {
                case RED, YELLOW -> PAVEMENT_RED;
                case GREEN -> PAVEMENT_GREEN;
                default -> null;
            };
            if (currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_GREEN_TAIPEI.get()) {
                texture = switch (lightState) {
                    case RED, YELLOW -> PAVEMENT_RED_TAIPEI;
                    case GREEN -> getAnimatedGreenTaipeiFrame();
                    default -> null;
                };
            }
        } else {
            texture = switch (directionType) {
                case LEFT_TURN -> switch (lightState) {
                    case RED -> LEFT_TURN_RED;
                    case YELLOW -> LEFT_TURN_YELLOW;
                    case GREEN -> LEFT_TURN_GREEN;
                    case GRAY -> null;
                };
                case STRAIGHT_CIRCLE, COLOR_FLASH -> switch (lightState) {
                    case RED -> STRAIGHT_CIRCLE_RED;
                    case YELLOW -> STRAIGHT_CIRCLE_YELLOW;
                    case GREEN -> STRAIGHT_CIRCLE_GREEN;
                    case GRAY -> null;
                };
                case STRAIGHT_ARROW -> switch (lightState) {
                    case RED -> STRAIGHT_ARROW_RED;
                    case YELLOW -> STRAIGHT_ARROW_YELLOW;
                    case GREEN -> STRAIGHT_ARROW_GREEN;
                    case GRAY -> null;
                };
                case RIGHT_TURN -> switch (lightState) {
                    case RED -> RIGHT_TURN_RED;
                    case YELLOW -> RIGHT_TURN_YELLOW;
                    case GREEN -> RIGHT_TURN_GREEN;
                    case GRAY -> null;
                };
                case TURN_AROUND -> switch (lightState) {
                    case RED -> TURN_AROUND_RED;
                    case YELLOW -> TURN_AROUND_YELLOW;
                    case GREEN -> TURN_AROUND_GREEN;
                    case GRAY -> null;
                };
                case NON_MOTOR_VEHICLES -> switch (lightState) {
                    case RED -> NON_MOTOR_VEHICLES_RED;
                    case YELLOW -> NON_MOTOR_VEHICLES_YELLOW;
                    case GREEN -> NON_MOTOR_VEHICLES_GREEN;
                    case GRAY -> null;
                };
                case NON_MOTOR_VEHICLES_LEFT_TURN -> switch (lightState) {
                    case RED -> NON_MOTOR_VEHICLES_LEFT_TURN_RED;
                    case YELLOW -> NON_MOTOR_VEHICLES_LEFT_TURN_YELLOW;
                    case GREEN -> NON_MOTOR_VEHICLES_LEFT_TURN_GREEN;
                    case GRAY -> null;
                };
                case NON_MOTOR_VEHICLES_RIGHT_TURN -> switch (lightState) {
                    case RED -> NON_MOTOR_VEHICLES_RIGHT_TURN_RED;
                    case YELLOW -> NON_MOTOR_VEHICLES_RIGHT_TURN_YELLOW;
                    case GREEN -> NON_MOTOR_VEHICLES_RIGHT_TURN_GREEN;
                    case GRAY -> null;
                };
                case LANE_BOTTOM -> switch (lightState) {
                    case RED -> LANE_BOTTOM_RED;
                    case YELLOW -> LANE_BOTTOM_YELLOW;
                    case GREEN -> LANE_BOTTOM_GREEN;
                    case GRAY -> null;
                };
                case LANE_BOTTOM_LEFT -> switch (lightState) {
                    case RED -> LANE_BOTTOM_LEFT_RED;
                    case YELLOW -> LANE_BOTTOM_LEFT_YELLOW;
                    case GREEN -> LANE_BOTTOM_LEFT_GREEN;
                    case GRAY -> null;
                };
                case LANE_BOTTOM_RIGHT -> switch (lightState) {
                    case RED -> LANE_BOTTOM_RIGHT_RED;
                    case YELLOW -> LANE_BOTTOM_RIGHT_YELLOW;
                    case GREEN -> LANE_BOTTOM_RIGHT_GREEN;
                    case GRAY -> null;
                };
                case LANE_CLOSE -> switch (lightState) {
                    case RED -> LANE_CLOSE_RED;
                    case YELLOW -> LANE_CLOSE_YELLOW;
                    case GREEN -> LANE_CLOSE_GREEN;
                    case GRAY -> null;
                };
                case SLOW_FLASH -> switch (lightState) {
                    case RED -> SLOW_RED;
                    case YELLOW -> SLOW_YELLOW;
                    case GREEN -> SLOW_GREEN;
                    case GRAY -> null;
                };
            };
        }

        if (texture == null) {
            return;
        }

        if (isWarningCrossingBlock(currentBlock)
                && !com.beigu.yunbeiuc.block.MunicipalBlocks.isWarningCrossingLit(currentBlock, lightState)) {
            return;
        }

        matrices.pushPose();

        matrices.translate(0.5, 0.5, 0.5);
        matrices.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));

        float arrowSize = currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_FOGGY.get() ? FOGGY_PATTERN_SIZE : 0.4f;
        float halfSize = arrowSize / 2f;
        float x = 0;
        float y = 0;
        float z = 0;

        if (isWarningCrossingBlock(currentBlock)) {
            x = 0f;
            y = WARNING_CROSSING_PATTERN_Y;
            z = WARNING_CROSSING_PATTERN_Z;
        } else if (isPavementBlock(currentBlock)) {
            if (currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_GREEN_TAIPEI.get()) x = 5f / 16f;
            y = switch (lightState) {
                case RED, YELLOW -> 3.85f / 16f;
                case GREEN -> -3.85f / 16f;
                default -> 0f;
            };
            if (currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_GREEN_TAIPEI.get()) {
                y = switch (lightState) {
                    case RED, YELLOW -> 3.3875f / 16f;
                    case GREEN -> -3.3875f / 16f;
                    default -> 0f;
                };
            }
            z = getZOffset(mountType, currentBlock);
        } else if (currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_GRAY_SINGLE_HORIZONTAL.get() ||
                currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_BLACK_SINGLE_HORIZONTAL.get() ||
                currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_FOGGY.get()) {
            x = 0;
            y = 0;
            z = getZOffset(mountType, currentBlock);
        } else if (currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_GRAY_SINGLE_VERTICAL.get() ||
                currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_BLACK_SINGLE_VERTICAL.get()) {
            x = 0;
            y = 0;
            z = getZOffset(mountType, currentBlock);
        } else if (currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_GRAY_HORIZONTAL.get() ||
                currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_BLACK_HORIZONTAL.get()
                || currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_YELLOW_HORIZONTAL.get()
                || currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_GRAY_ROUND_HORIZONTAL.get()
                || currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_FRAME.get()) {
            x = switch (lightState) {
                case RED -> -7.75f / 16f;
                case GREEN -> 7.75f / 16f;
                default -> 0f;
            };
            z = getZOffset(mountType, currentBlock);
        } else if (currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_GREEN_TAIPEI.get()) {
            x = switch (lightState) {
                case RED -> -3.9f / 16f;
                case GREEN -> 11.6f / 16f;
                default -> 3.85f / 16f;
            };
            z = getZOffset(mountType, currentBlock);
        } else if (currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_GRAY_VERTICAL.get()
                || currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_GRAY_ROUND_VERTICAL.get() ||
                currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_BLACK_VERTICAL.get() ||
                currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_YELLOW_VERTICAL.get() ||
                currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_GRAY_SHANGHAI.get() ||
                currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_BLACK_SHANGHAI.get()) {
            y = switch (lightState) {
                case RED -> 7.75f / 16f;
                case GREEN -> -7.75f / 16f;
                default -> 0f;
            };
            z = getZOffset(mountType, currentBlock);
        }

        matrices.translate(x, y, z);

        VertexConsumer consumer = vertexConsumers.getBuffer(ApiCompat.entityCutout(texture));
        Matrix4f positionMatrix = matrices.last().pose();

        consumer.addVertex(positionMatrix, -halfSize, -halfSize, 0).setColor(255, 255, 255, 255).setUv(0.0f, 1.0f).setOverlay(overlay).setLight(light).setNormal(matrices.last(), 0, 0, 1);
        consumer.addVertex(positionMatrix, halfSize, -halfSize, 0).setColor(255, 255, 255, 255).setUv(1.0f, 1.0f).setOverlay(overlay).setLight(light).setNormal(matrices.last(), 0, 0, 1);
        consumer.addVertex(positionMatrix, halfSize, halfSize, 0).setColor(255, 255, 255, 255).setUv(1.0f, 0.0f).setOverlay(overlay).setLight(light).setNormal(matrices.last(), 0, 0, 1);
        consumer.addVertex(positionMatrix, -halfSize, halfSize, 0).setColor(255, 255, 255, 255).setUv(0.0f, 0.0f).setOverlay(overlay).setLight(light).setNormal(matrices.last(), 0, 0, 1);

        matrices.popPose();
    }

    
    private void renderWaitingArea(TrafficLightsBlockEntity entity, PoseStack matrices, MultiBufferSource vertexConsumers, int light, int overlay,
                                   Direction facing, TrafficLightsBlock.LightState lightState, TrafficLightsBlock.MountType mountType) {
        int waitingPhase = entity.getActivePhase();
        int waitingPattern = entity.getWaitingAreaPattern(waitingPhase);
        boolean waitingCycle = waitingPhase >= 0 && entity.isCycleActive();
        int waitingTick = entity.getCurrentPhaseTick();
        int waitingActiveTicks = entity.getCurrentPhaseActiveTicks();
        boolean straight = entity.getBlockState().getBlock() == MunicipalBlocks.TRAFFIC_LIGHTS_WAITING_AREA_STRAIGHT.get();
        Id frameId = straight
                ? WaitingAreaStraightAnimation.frame(waitingPattern, lightState, waitingTick, waitingCycle, waitingActiveTicks)
                : WaitingAreaTurnLeftAnimation.frame(waitingPattern, lightState, waitingTick, waitingCycle, waitingActiveTicks);
        if (frameId == null) {
            return;
        }

        
        float z = mountType == TrafficLightsBlock.MountType.POLE ? 0.5f - 20.95f / 16f : 0.5f - 15.2f / 16f;
        float halfWidth = 8.75f / 16f;
        float halfHeight = 8.75f / 16f;

        matrices.pushPose();
        matrices.translate(0.5, 0.5, 0.5);
        matrices.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        matrices.translate(0, 0, z);

        VertexConsumer consumer = vertexConsumers.getBuffer(ApiCompat.entityCutout(IdAdapter.mc(frameId)));
        Matrix4f positionMatrix = matrices.last().pose();

        consumer.addVertex(positionMatrix, -halfWidth, -halfHeight, 0).setColor(255, 255, 255, 255).setUv(0.0f, 1.0f).setOverlay(overlay).setLight(light).setNormal(matrices.last(), 0, 0, 1);
        consumer.addVertex(positionMatrix, halfWidth, -halfHeight, 0).setColor(255, 255, 255, 255).setUv(1.0f, 1.0f).setOverlay(overlay).setLight(light).setNormal(matrices.last(), 0, 0, 1);
        consumer.addVertex(positionMatrix, halfWidth, halfHeight, 0).setColor(255, 255, 255, 255).setUv(1.0f, 0.0f).setOverlay(overlay).setLight(light).setNormal(matrices.last(), 0, 0, 1);
        consumer.addVertex(positionMatrix, -halfWidth, halfHeight, 0).setColor(255, 255, 255, 255).setUv(0.0f, 0.0f).setOverlay(overlay).setLight(light).setNormal(matrices.last(), 0, 0, 1);

        matrices.popPose();
    }

    private void renderPhaseText(TrafficLightsBlockEntity entity, PoseStack matrices, MultiBufferSource vertexConsumers, int light, Block currentBlock) {
        Minecraft client = Minecraft.getInstance();
        Player player = client.player;

        if (player == null || !isHoldingWand(player)) {
            return;
        }

        if (!entity.isInGroup() || (!entity.isMarkerGroup() && !entity.hasTimings())) {
            return;
        }

        matrices.pushPose();

        matrices.translate(0.5, 2, 0.5);

        matrices.mulPose(client.getEntityRenderDispatcher().cameraOrientation());

        float scale = 0.025f;
        matrices.scale(-scale, -scale, scale);

        String directionText = getDirectionText(entity.getDirectionType());
        if (isPavementBlock(currentBlock)) directionText = "人行道";
        if ((currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_COUNTDOWN_TIMER.get() || currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_COUNTDOWN_TIMER_FRAME.get())) directionText = "倒计时器";
        String phaseText;
        if (entity.isMarkerGroup()) {
            String marker = entity.getMarkerId();
            phaseText = "标识: " + (marker == null || marker.isEmpty() ? "未分配" : marker);
        } else if (currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_WAITING_AREA_TURN_LEFT.get()
                || currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_WAITING_AREA_STRAIGHT.get()) {
            TrafficLightsBlock.LightState lightState = entity.getBlockState().getValue(TrafficLightsBlock.LIGHT_STATE);
            int waitingPattern = entity.getWaitingAreaPattern(entity.getActivePhase());
            phaseText = "状态: " + (currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_WAITING_AREA_STRAIGHT.get()
                    ? WaitingAreaStraightAnimation.statusLabel(waitingPattern, lightState)
                    : WaitingAreaTurnLeftAnimation.statusLabel(waitingPattern, lightState));
        } else {
            List<Integer> phaseIndices = new ArrayList<>(entity.getPhaseIndices());
            Collections.sort(phaseIndices);
            if (phaseIndices.isEmpty()) {
                phaseText = "相位: - / " + entity.getPhaseCount();
            } else {
                String joined = phaseIndices.stream().map(i -> String.valueOf(i + 1)).collect(Collectors.joining(","));
                phaseText = "相位: " + joined + " / " + entity.getPhaseCount();
            }
        }

        int directionWidth = textRenderer.width(directionText);
        int phaseWidth = textRenderer.width(phaseText);
        int maxWidth = Math.max(directionWidth, phaseWidth);

        int lineHeight = textRenderer.lineHeight + 2;
        int totalHeight = lineHeight * 2;

        float padding = 4;
        float bgX1 = -maxWidth / 2f - padding;
        float bgY1 = -padding;
        float bgX2 = maxWidth / 2f + padding;
        float bgY2 = totalHeight + padding;

        Matrix4f matrix = matrices.last().pose();

        textRenderer.drawInBatch(
                Text.literal(directionText),
                -directionWidth / 2f,
                0,
                0xFFFFFF,
                false,
                matrices.last().pose(),
                vertexConsumers,
                Font.DisplayMode.NORMAL,
                0x80000000,
                light
        );

        textRenderer.drawInBatch(
                Text.literal(phaseText),
                -phaseWidth / 2f,
                lineHeight,
                0xFFFFFF,
                false,
                matrices.last().pose(),
                vertexConsumers,
                Font.DisplayMode.NORMAL,
                0x80000000,
                light
        );

        matrices.popPose();
    }

    private void renderText(TrafficLightsBlockEntity entity, PoseStack matrices, MultiBufferSource vertexConsumers, int light, Direction facing, TrafficLightsBlock.LightState lightState, TrafficLightsBlock.MountType mountType, Block currentBlock, boolean pulseHidden, boolean hideOnGreen) {
        int remaining;
        boolean showSeconds = entity.isShowSeconds();
        boolean isPavement = entity.isPavementSignal();

        if (entity.isInGroup()) {
            TrafficLightsBlockEntity.LightTimingInfo info = entity.getLightTimingInfo();

            remaining = info.getActiveRemaining();
            if (remaining < 0) {
                return;
            }
        } else {
            if (!showSeconds) {
                return;
            }
            if (lightState == TrafficLightsBlock.LightState.YELLOW) {
                return;
            }
            remaining = entity.getFixedSeconds();
        }

        int color = switch (lightState) {
            case RED -> 0xFF0000;
            case YELLOW -> isPavement ? 0xFF0000 : 0xFEB300;
            case GREEN -> 0x2FD899;
            default -> isPavement ? 0x2FD899 : 0xFFFFFF;
        };

        matrices.pushPose();

        matrices.translate(0.5, 0.5, 0.5);
        matrices.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));

        float scaleValue = currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_COUNTDOWN_TIMER_FRAME.get()
                ? 0.045f : 0.085f;
        float xOffset = currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_COUNTDOWN_TIMER_FRAME.get()
                ? -0.35f : 0.0f;
        matrices.translate(0.5f + xOffset, 0.0f, getZOffset(mountType, currentBlock));
        matrices.scale(scaleValue, -scaleValue, scaleValue);

        CustomFontRenderer.renderText(
                matrices, vertexConsumers, "88", 0X2e3134,
                0, -6f, 0,
                0.07f,
                light,
                CustomFontRenderer.TextAlignment.RIGHT,
                "ds_digital",
                1,
                1.4f
        );

        if (lightState == TrafficLightsBlock.LightState.GRAY && !isPavement){
            matrices.popPose();
            return;
        }

        if (!isPavement && (pulseHidden || hideOnGreen
                || entity.shouldHideCountdown(remaining, lightState == TrafficLightsBlock.LightState.RED))) {
            matrices.popPose();
            return;
        }

        matrices.translate(0f, 0.0f, 0.01f);

        String text = entity.formatCountdown(remaining);
        CustomFontRenderer.renderText(
                matrices, vertexConsumers, text, color,
                0, -6f, 0,
                0.07f,
                light,
                CustomFontRenderer.TextAlignment.RIGHT,
                "ds_digital",
                1,
                1.4f
        );

        matrices.popPose();
    }

    private void renderBusText(TrafficLightsBlockEntity entity, PoseStack matrices, MultiBufferSource vertexConsumers, int light, Direction facing, TrafficLightsBlock.LightState lightState, Block currentBlock, TrafficLightsBlock.MountType mountType) {
        if (currentBlock != MunicipalBlocks.TRAFFIC_LIGHTS_YELLOW_VERTICAL.get()
                && currentBlock != MunicipalBlocks.TRAFFIC_LIGHTS_YELLOW_HORIZONTAL.get()) {
            return;
        }
        if (!entity.isShowBusText()) {
            return;
        }
        if (lightState == TrafficLightsBlock.LightState.YELLOW) {
            return;
        }

        int color = switch (lightState) {
            case RED -> 0xFF0000;
            case GREEN -> 0x2FD899;
            default -> 0xFFFFFF;
        };

        matrices.pushPose();
        matrices.translate(0.5, 0.5, 0.5);
        matrices.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        matrices.translate(0f, 0f, getZOffset(mountType, currentBlock) + 0.01f);
        float busScale = 0.028f;
        matrices.scale(busScale * 0.75f, -busScale, busScale);

        String text = "公交";
        int width = textRenderer.width(text);
        textRenderer.drawInBatch(
                Text.literal(text).withStyle(s -> s.withBold(true)),
                -width / 2f,
                -4f,
                color,
                false,
                matrices.last().pose(),
                vertexConsumers,
                Font.DisplayMode.NORMAL,
                0,
                light
        );

        matrices.popPose();
    }

    private void renderTimeText(TrafficLightsBlockEntity entity, PoseStack matrices, MultiBufferSource vertexConsumers, int light, Direction facing, TrafficLightsBlock.LightState lightState, TrafficLightsBlock.MountType mountType, Block currentBlock, boolean pulseHidden, boolean hideOnGreen) {
        int remaining;
        boolean showSeconds = entity.isShowSeconds();
        boolean isTaipei = currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_GREEN_TAIPEI.get();
        boolean isPavement = entity.isPavementSignal();

        if (lightState == TrafficLightsBlock.LightState.YELLOW && !isTaipei && !isPavement) {
            return;
        }

        if (entity.isInGroup()) {
            TrafficLightsBlockEntity.LightTimingInfo info = entity.getLightTimingInfo();

            remaining = info.getActiveRemaining();
            if (remaining < 0) {
                return;
            }
        } else {
            if (!showSeconds) {
                return;
            }
            remaining = entity.getFixedSeconds();
        }

        int color = switch (lightState) {
            case RED -> 0xFF0000;
            case YELLOW -> isPavement ? 0xFF0000 : 0xFEB300;
            case GREEN -> 0x2FD899;
            default -> isPavement ? 0x2FD899 : 0xFFFFFF;
        };

        matrices.pushPose();

        matrices.translate(0.5, 0.5, 0.5);
        matrices.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));

        float scaleValue = 0.085f;
        float textX = isTaipei ? -11.65f / 16f + 0.25f : 0.25f;
        matrices.translate(textX, 0.0f, getZOffset(mountType, currentBlock) + 0.02f);
        matrices.scale(scaleValue, -scaleValue, scaleValue);

        CustomFontRenderer.renderText(
                matrices, vertexConsumers, "88", 0X2e3134,
                0, -2.5f, 0,
                0.035f,
                light,
                CustomFontRenderer.TextAlignment.RIGHT,
                "ds_digital",
                1,
                1.4f
        );

        if (!isPavement && (pulseHidden || hideOnGreen
                || (lightState == TrafficLightsBlock.LightState.GRAY && entity.isBlinkCountdownWithFlash())
                || entity.shouldHideCountdown(remaining, lightState == TrafficLightsBlock.LightState.RED))) {
            matrices.popPose();
            return;
        }
        if (lightState == TrafficLightsBlock.LightState.GRAY) {
            color = 0x2FD899;
        }

        matrices.translate(0f, 0.0f, 0.01f);

        String text = entity.formatCountdown(remaining);
        CustomFontRenderer.renderText(
                matrices, vertexConsumers, text, color,
                0, -2.5f, 0,
                0.035f,
                light,
                CustomFontRenderer.TextAlignment.RIGHT,
                "ds_digital",
                1,
                1.4f
        );

        matrices.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(TrafficLightsBlockEntity blockEntity) {
        return true;
    }

    private boolean isHoldingWand(Player player) {
        return player.getMainHandItem().is(ModItems.WAND.get()) ||
                player.getOffhandItem().is(ModItems.WAND.get());
    }

    private String getDirectionText(TrafficLightsBlockEntity.DirectionType type) {
        return switch (type) {
            case STRAIGHT_CIRCLE -> "直行（圆形）";
            case STRAIGHT_ARROW -> "直行（箭头）";
            case LEFT_TURN -> "左转";
            case RIGHT_TURN -> "右转";
            case TURN_AROUND -> "掉头";
            case NON_MOTOR_VEHICLES -> "非机动车";
            case NON_MOTOR_VEHICLES_LEFT_TURN -> "非机动车（左转）";
            case NON_MOTOR_VEHICLES_RIGHT_TURN -> "非机动车（右转）";
            case LANE_BOTTOM -> "车道开启（正下方）";
            case LANE_BOTTOM_LEFT -> "车道开启（左下方）";
            case LANE_BOTTOM_RIGHT -> "车道开启（右下方）";
            case LANE_CLOSE -> "车道关闭";
            case COLOR_FLASH -> "色闪";
            case SLOW_FLASH -> "慢闪";
        };
    }

    private ResourceLocation getAnimatedGreenTaipeiFrame() {
        long currentTimeMillis = System.currentTimeMillis();
        int cyclePosition = (int) ((currentTimeMillis / 100) % 10);

        int frameIndex;
        if (cyclePosition <= 4) {
            frameIndex = cyclePosition;
        } else {
            frameIndex = 9 - cyclePosition;
        }

        return PAVEMENT_GREEN_TAIPEI_FRAMES[frameIndex];
    }

    @Override
    public int getViewDistance() {
        return 256;
    }
}
