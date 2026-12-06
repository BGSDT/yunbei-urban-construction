package com.beigu.yunbeiuc.entity;

import com.beigu.yunbeiuc.YunbeiUrbanConstruction;
import com.beigu.yunbeiuc.block.MunicipalBlocks;
import com.beigu.yunbeiuc.block.SignBlocks;
import com.beigu.yunbeiuc.block.custom.sign.SignImageBlock;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import com.beigu.yunbeiuc.api.mapper.VersionServices;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class ModBlockEntities {

    public static final DeferredRegister<BlockEntityType<?>> BES =
            VersionServices.registries().blockEntityTypes(YunbeiUrbanConstruction.MOD_ID);

    public static final RegistrySupplier<BlockEntityType<TrafficLightsBlockEntity>> TRAFFIC_LIGHTS_BLOCK_ENTITY =
            BES.register("traffic_lights_block_entity",
                    () -> VersionServices.blockEntities().create(TrafficLightsBlockEntity::new,
                            MunicipalBlocks.TRAFFIC_LIGHTS_GRAY_VERTICAL.get(),
                            MunicipalBlocks.TRAFFIC_LIGHTS_BLACK_VERTICAL.get(),
                            MunicipalBlocks.TRAFFIC_LIGHTS_YELLOW_VERTICAL.get(),
                            MunicipalBlocks.TRAFFIC_LIGHTS_YELLOW_HORIZONTAL.get(),
                            MunicipalBlocks.TRAFFIC_LIGHTS_GRAY_HORIZONTAL.get(),
                            MunicipalBlocks.TRAFFIC_LIGHTS_BLACK_HORIZONTAL.get(),
                            MunicipalBlocks.TRAFFIC_LIGHTS_GRAY_SINGLE_HORIZONTAL.get(),
                            MunicipalBlocks.TRAFFIC_LIGHTS_BLACK_SINGLE_HORIZONTAL.get(),
                            MunicipalBlocks.TRAFFIC_LIGHTS_GRAY_SINGLE_VERTICAL.get(),
                            MunicipalBlocks.TRAFFIC_LIGHTS_BLACK_SINGLE_VERTICAL.get(),
                            MunicipalBlocks.TRAFFIC_LIGHTS_FOGGY.get(),
                            MunicipalBlocks.TRAFFIC_LIGHTS_GRAY_SHANGHAI.get(),
                            MunicipalBlocks.TRAFFIC_LIGHTS_BLACK_SHANGHAI.get(),
                            MunicipalBlocks.TRAFFIC_LIGHTS_COUNTDOWN_TIMER.get(),
                            MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_GRAY.get(),
                            MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_BLACK.get(),
                            MunicipalBlocks.TRAFFIC_LIGHTS_GREEN_TAIPEI.get(),
                            MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_GREEN_TAIPEI.get(),
                            MunicipalBlocks.TRAFFIC_LIGHTS_WAITING_AREA_TURN_LEFT.get(),
                            MunicipalBlocks.TRAFFIC_LIGHTS_WAITING_AREA_STRAIGHT.get(),
                            MunicipalBlocks.TRAFFIC_LIGHTS_FRAME.get(),
                            MunicipalBlocks.TRAFFIC_LIGHTS_COUNTDOWN_TIMER_FRAME.get(),
                            MunicipalBlocks.TRAFFIC_LIGHTS_GRAY_ROUND_VERTICAL.get(),
                            MunicipalBlocks.TRAFFIC_LIGHTS_GRAY_ROUND_HORIZONTAL.get()));

    public static final RegistrySupplier<BlockEntityType<CrosswalkButtonBlockEntity>> CROSSWALK_BUTTON_BLOCK_ENTITY =
            BES.register("traffic_lights_crosswalk_button_entity",
                    () -> VersionServices.blockEntities().create(CrosswalkButtonBlockEntity::new,
                            MunicipalBlocks.TRAFFIC_LIGHTS_CROSSWALK_BUTTON_1.get(),
                            MunicipalBlocks.TRAFFIC_LIGHTS_CROSSWALK_BUTTON_2.get()));

    public static final RegistrySupplier<BlockEntityType<TrafficLightsBlockEntity>> INSTRUMENT_WARNING_CROSSING_FLUORESCENT_ENTITY =
            BES.register("instrument_warning_crossing_fluorescent_entity",
                    () -> VersionServices.blockEntities().create(TrafficLightsBlockEntity::new,
                            MunicipalBlocks.INSTRUMENT_WARNING_CROSSING_FLUORESCENT_RED.get(),
                            MunicipalBlocks.INSTRUMENT_WARNING_CROSSING_FLUORESCENT_RED_TEXT.get(),
                            MunicipalBlocks.INSTRUMENT_WARNING_CROSSING_FLUORESCENT_GREEN_TEXT.get()));

    public static final RegistrySupplier<BlockEntityType<TrafficLightsPavementIntegrationBlockEntity>> TRAFFIC_LIGHTS_PAVEMENT_INTEGRATION_BLOCK_ENTITY =
            BES.register("traffic_lights_pavement_integration_block_entity",
                    () -> VersionServices.blockEntities().create(TrafficLightsPavementIntegrationBlockEntity::new,
                            MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_INTEGRATION_GRAY.get(),
                            MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_INTEGRATION_BLACK.get()));

    public static final RegistrySupplier<BlockEntityType<RoadPoleTextDisplayEntity>> ROAD_POLE_TEXT_DISPLAY_ENTITY =
            BES.register("road_pole_text_display_entity",
                    () -> VersionServices.blockEntities().create(RoadPoleTextDisplayEntity::new,
                            MunicipalBlocks.ROAD_POLE_TEXT_DISPLAY.get()));

    public static final RegistrySupplier<BlockEntityType<RoadPoleLedEntity>> ROAD_POLE_LED_ENTITY =
            BES.register("road_pole_led_entity",
                    () -> VersionServices.blockEntities().create(RoadPoleLedEntity::new,
                            MunicipalBlocks.ROAD_POLE_LED.get()));

    public static final RegistrySupplier<BlockEntityType<FlagBlockEntity>> FLAG_BLOCK_ENTITY =
            BES.register("flag_block_entity",
                    () -> VersionServices.blockEntities().create(FlagBlockEntity::new,
                            MunicipalBlocks.ROAD_POLE_FLAG.get()));

    public static final RegistrySupplier<BlockEntityType<RoadNameSignBlockEntity>> ROAD_NAME_SIGN_BLOCK_ENTITY =
            BES.register("road_name_sign_block_entity",
                    () -> VersionServices.blockEntities().create(RoadNameSignBlockEntity::new,
                            MunicipalBlocks.ROAD_NAME_SIGN_RC.get(),
                            MunicipalBlocks.ROAD_NAME_SIGN_RA.get()));

    public static final RegistrySupplier<BlockEntityType<GantryFrameLedEntity>> GANTRY_FRAME_LED_ENTITY =
            BES.register("gantry_frame_led_entity",
                    () -> VersionServices.blockEntities().create(GantryFrameLedEntity::new,
                            MunicipalBlocks.GANTRY_FRAME_LED.get()));

    public static final RegistrySupplier<BlockEntityType<SignGuideIntersectionAdvanceWarning1WuhanEntity>> SIGN_GUIDE_INTERSECTION_ADVANCE_WARNING_1_WUHAN_ENTITY =
            BES.register("sign_guide_intersection_advance_warning_1_wuhan_entity",
                    () -> VersionServices.blockEntities().create(SignGuideIntersectionAdvanceWarning1WuhanEntity::new,
                            SignBlocks.SIGN_GUIDE_INTERSECTION_ADVANCE_WARNING_1_WUHAN_LEFT.get(),
                            SignBlocks.SIGN_GUIDE_INTERSECTION_ADVANCE_WARNING_1_WUHAN_STRAIGHT.get(),
                            SignBlocks.SIGN_GUIDE_INTERSECTION_ADVANCE_WARNING_1_WUHAN_RIGHT.get()));
    public static final RegistrySupplier<BlockEntityType<SignGuideIntersectionAdvanceWarning2WuhanEntity>> SIGN_GUIDE_INTERSECTION_ADVANCE_WARNING_2_WUHAN_LEFT_ENTITY =
            BES.register("sign_guide_intersection_advance_warning_2_wuhan_left_entity",
                    () -> VersionServices.blockEntities().create(SignGuideIntersectionAdvanceWarning2WuhanEntity::new,
                            SignBlocks.SIGN_GUIDE_INTERSECTION_ADVANCE_WARNING_2_WUHAN_LEFT.get(),
                            SignBlocks.SIGN_GUIDE_INTERSECTION_ADVANCE_WARNING_2_WUHAN_STRAIGHT.get(),
                            SignBlocks.SIGN_GUIDE_INTERSECTION_ADVANCE_WARNING_2_WUHAN_RIGHT.get()));
    public static final RegistrySupplier<BlockEntityType<SignGuideIntersectionAdvanceWarning3WuhanEntity>> SIGN_GUIDE_INTERSECTION_ADVANCE_WARNING_3_WUHAN_LEFT_ENTITY =
            BES.register("sign_guide_intersection_advance_warning_3_wuhan_left_entity",
                    () -> VersionServices.blockEntities().create(SignGuideIntersectionAdvanceWarning3WuhanEntity::new,
                            SignBlocks.SIGN_GUIDE_INTERSECTION_ADVANCE_WARNING_3_WUHAN_LEFT.get(),
                            SignBlocks.SIGN_GUIDE_INTERSECTION_ADVANCE_WARNING_3_WUHAN_STRAIGHT.get(),
                            SignBlocks.SIGN_GUIDE_INTERSECTION_ADVANCE_WARNING_3_WUHAN_RIGHT.get()));

    public static final RegistrySupplier<BlockEntityType<SignGuideIntersectionAdvanceWarning1Entity>> SIGN_GUIDE_INTERSECTION_ADVANCE_WARNING_1_ENTITY =
            BES.register("sign_guide_intersection_advance_warning_1_entity",
                    () -> VersionServices.blockEntities().create(SignGuideIntersectionAdvanceWarning1Entity::new,
                            SignBlocks.SIGN_GUIDE_INTERSECTION_ADVANCE_WARNING_1.get(),
                            SignBlocks.SIGN_GUIDE_INTERSECTION_ADVANCE_WARNING_2.get()));

    public static final RegistrySupplier<BlockEntityType<SignGuideIntersectionAdvanceWarning3Entity>> SIGN_GUIDE_INTERSECTION_ADVANCE_WARNING_3_ENTITY =
            BES.register("sign_guide_intersection_advance_warning_3_entity",
                    () -> VersionServices.blockEntities().create(SignGuideIntersectionAdvanceWarning3Entity::new,
                            SignBlocks.SIGN_GUIDE_INTERSECTION_ADVANCE_WARNING_3.get(),
                            SignBlocks.SIGN_GUIDE_INTERSECTION_ADVANCE_WARNING_4.get()));

    public static final RegistrySupplier<BlockEntityType<SignGuideIntersectionAdvanceWarning5Entity>> SIGN_GUIDE_INTERSECTION_ADVANCE_WARNING_5_ENTITY =
            BES.register("sign_guide_intersection_advance_warning_5_entity",
                    () -> VersionServices.blockEntities().create(SignGuideIntersectionAdvanceWarning5Entity::new,
                            SignBlocks.SIGN_GUIDE_INTERSECTION_ADVANCE_WARNING_5.get()));

    public static final RegistrySupplier<BlockEntityType<SignGuideIntersectionAdvanceWarning6Entity>> SIGN_GUIDE_INTERSECTION_ADVANCE_WARNING_6_ENTITY =
            BES.register("sign_guide_intersection_advance_warning_6_entity",
                    () -> VersionServices.blockEntities().create(SignGuideIntersectionAdvanceWarning6Entity::new,
                            SignBlocks.SIGN_GUIDE_INTERSECTION_ADVANCE_WARNING_6.get(),
                            SignBlocks.SIGN_GUIDE_INTERSECTION_ADVANCE_WARNING_8.get()));

    public static final RegistrySupplier<BlockEntityType<SignGuideIntersectionAdvanceWarning7Entity>> SIGN_GUIDE_INTERSECTION_ADVANCE_WARNING_7_ENTITY =
            BES.register("sign_guide_intersection_advance_warning_7_entity",
                    () -> VersionServices.blockEntities().create(SignGuideIntersectionAdvanceWarning7Entity::new,
                            SignBlocks.SIGN_GUIDE_INTERSECTION_ADVANCE_WARNING_7.get()));

    public static final RegistrySupplier<BlockEntityType<SignGuideIntersectionWarning1Entity>> SIGN_GUIDE_INTERSECTION_WARNING_1_ENTITY =
            BES.register("sign_guide_intersection_warning_1_entity",
                    () -> VersionServices.blockEntities().create(SignGuideIntersectionWarning1Entity::new,
                            SignBlocks.SIGN_GUIDE_INTERSECTION_WARNING_1.get(),
                            SignBlocks.SIGN_GUIDE_INTERSECTION_WARNING_2.get(),
                            SignBlocks.SIGN_GUIDE_INTERSECTION_WARNING_3.get(),
                            SignBlocks.SIGN_GUIDE_INTERSECTION_WARNING_6.get(),
                            SignBlocks.SIGN_GUIDE_DISTANCE_TO_TUNNEL_EXIT_1.get(),
                            SignBlocks.SIGN_GUIDE_DISTANCE_TO_TUNNEL_EXIT_2.get(),
                            SignBlocks.SIGN_GUIDE_DISTANCE_TO_TUNNEL_EXIT_3.get(),
                            SignBlocks.SIGN_GUIDE_DISTANCE_TO_TUNNEL_EXIT_4.get(),
                            SignBlocks.SIGN_GUIDE_DISTANCE_TO_TUNNEL_EXIT_5.get(),
                            SignBlocks.SIGN_GUIDE_DISTANCE_TO_TUNNEL_EXIT_6.get(),
                            SignBlocks.SIGN_GUIDE_ODOMETER.get()));

    public static final RegistrySupplier<BlockEntityType<SignGuideIntersectionWarning4Entity>> SIGN_GUIDE_INTERSECTION_WARNING_4_ENTITY =
            BES.register("sign_guide_intersection_warning_4_entity",
                    () -> VersionServices.blockEntities().create(SignGuideIntersectionWarning4Entity::new,
                            SignBlocks.SIGN_GUIDE_INTERSECTION_WARNING_4.get(),
                            SignBlocks.SIGN_GUIDE_INTERSECTION_WARNING_5.get()));

    public static final RegistrySupplier<BlockEntityType<SignGuideConfirmation1Entity>> SIGN_GUIDE_CONFIRMATION_1_ENTITY =
            BES.register("sign_guide_confirmation_1_entity",
                    () -> VersionServices.blockEntities().create(SignGuideConfirmation1Entity::new,
                            SignBlocks.SIGN_GUIDE_CONFIRMATION_1.get(),
                            SignBlocks.SIGN_GUIDE_CONFIRMATION_2.get()));

    public static final RegistrySupplier<BlockEntityType<SignGuideLaneIndicator1Entity>> SIGN_GUIDE_LANE_INDICATOR_1_ENTITY =
            BES.register("sign_guide_lane_indicator_1_entity",
                    () -> VersionServices.blockEntities().create(SignGuideLaneIndicator1Entity::new,
                            SignBlocks.SIGN_GUIDE_LANE_INDICATOR_1.get()));

    public static final RegistrySupplier<BlockEntityType<SignGuideRoadsideFacilityOverloadCheckpoint1Entity>> SIGN_GUIDE_ROADSIDE_FACILITY_OVERLOAD_CHECKPOINT_1_ENTITY =
            BES.register("sign_guide_roadside_facility_overload_checkpoint_1_entity",
                    () -> VersionServices.blockEntities().create(SignGuideRoadsideFacilityOverloadCheckpoint1Entity::new,
                            SignBlocks.SIGN_GUIDE_ROADSIDE_FACILITY_OVERLOAD_CHECKPOINT_1.get()));

    public static final RegistrySupplier<BlockEntityType<SignExpresswayEntranceAdvance1Entity>> SIGN_EXPRESSWAY_ENTRANCE_ADVANCE_1_ENTITY =
            BES.register("sign_expressway_entrance_advance_1_entity",
                    () -> VersionServices.blockEntities().create(SignExpresswayEntranceAdvance1Entity::new,
                            SignBlocks.SIGN_EXPRESSWAY_ENTRANCE_ADVANCE_1.get(),
                            SignBlocks.SIGN_EXPRESSWAY_ENTRANCE_ADVANCE_2.get(),
                            SignBlocks.SIGN_EXPRESSWAY_ENTRANCE_ADVANCE_3.get()));

    public static final RegistrySupplier<BlockEntityType<SignExpresswayEntranceAdvance4Entity>> SIGN_EXPRESSWAY_ENTRANCE_ADVANCE_4_ENTITY =
            BES.register("sign_expressway_entrance_advance_4_entity",
                    () -> VersionServices.blockEntities().create(SignExpresswayEntranceAdvance4Entity::new,
                            SignBlocks.SIGN_EXPRESSWAY_ENTRANCE_ADVANCE_4.get(),
                            SignBlocks.SIGN_EXPRESSWAY_ENTRANCE_ADVANCE_5.get(),
                            SignBlocks.SIGN_EXPRESSWAY_ENTRANCE_ADVANCE_6.get()));

    public static final RegistrySupplier<BlockEntityType<SignExpresswayEntranceAdvance7Entity>> SIGN_EXPRESSWAY_ENTRANCE_ADVANCE_7_ENTITY =
            BES.register("sign_expressway_entrance_advance_7_entity",
                    () -> VersionServices.blockEntities().create(SignExpresswayEntranceAdvance7Entity::new,
                            SignBlocks.SIGN_EXPRESSWAY_ENTRANCE_ADVANCE_7.get(),
                            SignBlocks.SIGN_EXPRESSWAY_ENTRANCE_ADVANCE_8.get(),
                            SignBlocks.SIGN_EXPRESSWAY_ENTRANCE_ADVANCE_9.get()));

    public static final RegistrySupplier<BlockEntityType<SignExpresswayEntranceAdvance10Entity>> SIGN_EXPRESSWAY_ENTRANCE_ADVANCE_10_ENTITY =
            BES.register("sign_expressway_entrance_advance_10_entity",
                    () -> VersionServices.blockEntities().create(SignExpresswayEntranceAdvance10Entity::new,
                            SignBlocks.SIGN_EXPRESSWAY_ENTRANCE_ADVANCE_10.get(),
                            SignBlocks.SIGN_EXPRESSWAY_ENTRANCE_ADVANCE_11.get(),
                            SignBlocks.SIGN_EXPRESSWAY_ENTRANCE_ADVANCE_12.get()));

    public static final RegistrySupplier<BlockEntityType<SignExpresswayEntranceAdvance13Entity>> SIGN_EXPRESSWAY_ENTRANCE_ADVANCE_13_ENTITY =
            BES.register("sign_expressway_entrance_advance_13_entity",
                    () -> VersionServices.blockEntities().create(SignExpresswayEntranceAdvance13Entity::new,
                            SignBlocks.SIGN_EXPRESSWAY_ENTRANCE_ADVANCE_13.get(),
                            SignBlocks.SIGN_EXPRESSWAY_ENTRANCE_ADVANCE_14.get(),
                            SignBlocks.SIGN_EXPRESSWAY_ENTRANCE_ADVANCE_15.get()));

    public static final RegistrySupplier<BlockEntityType<SignExpresswayDirection1Entity>> SIGN_EXPRESSWAY_DIRECTION_1_ENTITY =
            BES.register("sign_expressway_direction_1_entity",
                    () -> VersionServices.blockEntities().create(SignExpresswayDirection1Entity::new,
                            SignBlocks.SIGN_EXPRESSWAY_DIRECTION_1.get(),
                            SignBlocks.SIGN_EXPRESSWAY_DIRECTION_2.get()));

    public static final RegistrySupplier<BlockEntityType<SignExpresswayDirection3Entity>> SIGN_EXPRESSWAY_DIRECTION_3_ENTITY =
            BES.register("sign_expressway_direction_3_entity",
                    () -> VersionServices.blockEntities().create(SignExpresswayDirection3Entity::new,
                            SignBlocks.SIGN_EXPRESSWAY_DIRECTION_3.get(),
                            SignBlocks.SIGN_EXPRESSWAY_DIRECTION_4.get()));

    public static final RegistrySupplier<BlockEntityType<SignExpresswayDirection5Entity>> SIGN_EXPRESSWAY_DIRECTION_5_ENTITY =
            BES.register("sign_expressway_direction_5_entity",
                    () -> VersionServices.blockEntities().create(SignExpresswayDirection5Entity::new,
                            SignBlocks.SIGN_EXPRESSWAY_DIRECTION_5.get(),
                            SignBlocks.SIGN_EXPRESSWAY_DIRECTION_6.get()));

    public static final RegistrySupplier<BlockEntityType<SignExpresswayNamingNumberEntity>> SIGN_EXPRESSWAY_NAMING_NUMBER_ENTITY =
            BES.register("sign_expressway_naming_number_entity",
                    () -> VersionServices.blockEntities().create(SignExpresswayNamingNumberEntity::new,
                            SignBlocks.SIGN_EXPRESSWAY_NAMING_NUMBER_1.get(),
                            SignBlocks.SIGN_EXPRESSWAY_NAMING_NUMBER_2.get()));

    public static final RegistrySupplier<BlockEntityType<SignExpresswayRoadNameEntity>> SIGN_EXPRESSWAY_ROAD_NAME_ENTITY =
            BES.register("sign_expressway_road_name_entity",
                    () -> VersionServices.blockEntities().create(SignExpresswayRoadNameEntity::new,
                            SignBlocks.SIGN_EXPRESSWAY_ROAD_NAME.get()));

    public static final RegistrySupplier<BlockEntityType<SignExpresswayDistanceFromLocation1Entity>> SIGN_EXPRESSWAY_DISTANCE_FROM_LOCATION_1_ENTITY =
            BES.register("sign_expressway_distance_from_location_1_entity",
                    () -> VersionServices.blockEntities().create(SignExpresswayDistanceFromLocation1Entity::new,
                            SignBlocks.SIGN_EXPRESSWAY_DISTANCE_FROM_LOCATION_1.get()));

    public static final RegistrySupplier<BlockEntityType<SignExpresswayDistanceFromLocation2Entity>> SIGN_EXPRESSWAY_DISTANCE_FROM_LOCATION_2_ENTITY =
            BES.register("sign_expressway_distance_from_location_2_entity",
                    () -> VersionServices.blockEntities().create(SignExpresswayDistanceFromLocation2Entity::new,
                            SignBlocks.SIGN_EXPRESSWAY_DISTANCE_FROM_LOCATION_2.get()));

    public static final RegistrySupplier<BlockEntityType<SignExpresswayDistanceFromLocation3Entity>> SIGN_EXPRESSWAY_DISTANCE_FROM_LOCATION_3_ENTITY =
            BES.register("sign_expressway_distance_from_location_3_entity",
                    () -> VersionServices.blockEntities().create(SignExpresswayDistanceFromLocation3Entity::new,
                            SignBlocks.SIGN_EXPRESSWAY_DISTANCE_FROM_LOCATION_3.get()));

    public static final RegistrySupplier<BlockEntityType<SignExpresswayDistanceFromLocation4Entity>> SIGN_EXPRESSWAY_DISTANCE_FROM_LOCATION_4_ENTITY =
            BES.register("sign_expressway_distance_from_location_4_entity",
                    () -> VersionServices.blockEntities().create(SignExpresswayDistanceFromLocation4Entity::new,
                            SignBlocks.SIGN_EXPRESSWAY_DISTANCE_FROM_LOCATION_4.get()));

    public static final RegistrySupplier<BlockEntityType<SignExpresswayDistanceFromLocation5Entity>> SIGN_EXPRESSWAY_DISTANCE_FROM_LOCATION_5_ENTITY =
            BES.register("sign_expressway_distance_from_location_5_entity",
                    () -> VersionServices.blockEntities().create(SignExpresswayDistanceFromLocation5Entity::new,
                            SignBlocks.SIGN_EXPRESSWAY_DISTANCE_FROM_LOCATION_5.get()));

    public static final RegistrySupplier<BlockEntityType<SignExpresswayDistanceFromLocation6Entity>> SIGN_EXPRESSWAY_DISTANCE_FROM_LOCATION_6_ENTITY =
            BES.register("sign_expressway_distance_from_location_6_entity",
                    () -> VersionServices.blockEntities().create(SignExpresswayDistanceFromLocation6Entity::new,
                            SignBlocks.SIGN_EXPRESSWAY_DISTANCE_FROM_LOCATION_6.get()));

    public static final RegistrySupplier<BlockEntityType<SignExpresswayExit8Entity>> SIGN_EXPRESSWAY_EXIT_8_ENTITY =
            BES.register("sign_expressway_exit_8_entity",
                    () -> VersionServices.blockEntities().create(SignExpresswayExit8Entity::new,
                            SignBlocks.SIGN_EXPRESSWAY_EXIT_8.get()));

    public static final RegistrySupplier<BlockEntityType<SignExpresswayExit1Entity>> SIGN_EXPRESSWAY_EXIT_1_ENTITY =
            BES.register("sign_expressway_exit_1_entity",
                    () -> VersionServices.blockEntities().create(SignExpresswayExit1Entity::new,
                            SignBlocks.SIGN_EXPRESSWAY_EXIT_1.get(),
                            SignBlocks.SIGN_EXPRESSWAY_EXIT_2.get(),
                            SignBlocks.SIGN_EXPRESSWAY_EXIT_3.get()));
    public static final RegistrySupplier<BlockEntityType<SignExpresswayExit4Entity>> SIGN_EXPRESSWAY_EXIT_4_ENTITY =
            BES.register("sign_expressway_exit_4_entity",
                    () -> VersionServices.blockEntities().create(SignExpresswayExit4Entity::new,
                            SignBlocks.SIGN_EXPRESSWAY_EXIT_4.get(),
                            SignBlocks.SIGN_EXPRESSWAY_EXIT_5.get(),
                            SignBlocks.SIGN_EXPRESSWAY_EXIT_6.get()));
    public static final RegistrySupplier<BlockEntityType<ZonesBoard1Entity>> ZONES_BOARD_RED_ENTITY =
            BES.register("zones_board_red_entity",
                    () -> VersionServices.blockEntities().create(ZonesBoard1Entity::new,
                            SignBlocks.ZONES_BOARD_RED.get(),
                            SignBlocks.ZONES_BOARD_YELLOW.get(),
                            SignBlocks.ZONES_BOARD_WHITE.get()));
    public static final RegistrySupplier<BlockEntityType<ZonesBoard1Entity>> ZONES_BOARD_1_ENTITY =
            BES.register("zones_board_1_entity",
                    () -> VersionServices.blockEntities().create(ZonesBoard1Entity::new,
                            SignBlocks.ZONES_BOARD_RED.get(),
                            SignBlocks.ZONES_BOARD_YELLOW.get(),
                            SignBlocks.ZONES_BOARD_WHITE.get()));

    public static final RegistrySupplier<BlockEntityType<ZonesBoardImageEntity>> ZONES_BOARD_IMAGE_ENTITY =
            BES.register("zones_board_image_entity",
                    () -> VersionServices.blockEntities().create(ZonesBoardImageEntity::new,
                            SignBlocks.ZONES_BOARD_IMAGE.get()));

    public static final RegistrySupplier<BlockEntityType<ZonesBoardTimeRange1Entity>> ZONES_BOARD_TIME_RANGE_1_ENTITY =
            BES.register("zones_board_time_range_1_entity",
                    () -> VersionServices.blockEntities().create(ZonesBoardTimeRange1Entity::new,
                            SignBlocks.ZONES_BOARD_TIME_RANGE_1.get()));

    public static final RegistrySupplier<BlockEntityType<ZonesBoardTimeRange2Entity>> ZONES_BOARD_TIME_RANGE_2_ENTITY =
            BES.register("zones_board_time_range_2_entity",
                    () -> VersionServices.blockEntities().create(ZonesBoardTimeRange2Entity::new,
                            SignBlocks.ZONES_BOARD_TIME_RANGE_2.get()));

    public static final RegistrySupplier<BlockEntityType<ZonesBoardOverWeightEntity>> ZONES_BOARD_OVER_WEIGHT_ENTITY =
            BES.register("zones_board_over_weight_entity",
                    () -> VersionServices.blockEntities().create(ZonesBoardOverWeightEntity::new,
                            SignBlocks.ZONES_BOARD_OVER_WEIGHT.get(),
                            SignBlocks.ZONES_BOARD_TIME_LIMIT.get(),
                            SignBlocks.ZONES_BOARD_SUGGESTED_SPEED.get(),
                            SignBlocks.ZONES_BOARD_LENGTH.get(),
                            SignBlocks.ZONES_BOARD_DISTANCE_LENGTH.get(),
                            SignBlocks.ZONES_BOARD_DISTANCE_LENGTH_LEFT.get(),
                            SignBlocks.ZONES_BOARD_DISTANCE_LENGTH_RIGHT.get()));

    public static final RegistrySupplier<BlockEntityType<SignGuideIntersectionAdvanceWarning1WuhanEntity>> SIGN_GUIDE_INTERSECTION_ADVANCE_WARNING_1_WUHAN_LEFT_ENTITY =
            BES.register("sign_guide_intersection_advance_warning_1_wuhan_left_entity",
                    () -> VersionServices.blockEntities().create(SignGuideIntersectionAdvanceWarning1WuhanEntity::new,
                            SignBlocks.SIGN_GUIDE_INTERSECTION_ADVANCE_WARNING_1_WUHAN_LEFT.get(),
                            SignBlocks.SIGN_GUIDE_INTERSECTION_ADVANCE_WARNING_1_WUHAN_STRAIGHT.get(),
                            SignBlocks.SIGN_GUIDE_INTERSECTION_ADVANCE_WARNING_1_WUHAN_RIGHT.get()));
    public static final RegistrySupplier<BlockEntityType<CustomSignBlockEntity>> CUSTOM_SIGN_BLOCK_ENTITY =
            BES.register("custom_sign_block_entity",
                    () -> VersionServices.blockEntities().create(CustomSignBlockEntity::new, withImageSigns(
                            SignBlocks.SIGN_CUSTOM_EXPRESSWAY_1.get(),
                            SignBlocks.SIGN_CUSTOM_EXPRESSWAY_2.get(),
                            SignBlocks.SIGN_CUSTOM_EXPRESSWAY_3.get(),
                            SignBlocks.SIGN_CUSTOM_EXPRESSWAY_4.get(),
                            SignBlocks.SIGN_CUSTOM_EXPRESSWAY_5.get(),
                            SignBlocks.SIGN_CUSTOM_EXPRESSWAY_6.get(),
                            SignBlocks.SIGN_CUSTOM_EXPRESSWAY_7.get(),
                            SignBlocks.SIGN_CUSTOM_EXPRESSWAY_8.get(),
                            SignBlocks.SIGN_CUSTOM_EXPRESSWAY_9.get(),
                            SignBlocks.SIGN_CUSTOM_EXPRESSWAY_10.get(),
                            SignBlocks.SIGN_CUSTOM_EXPRESSWAY_11.get(),
                            SignBlocks.SIGN_CUSTOM_EXPRESSWAY_12.get(),
                            SignBlocks.SIGN_CUSTOM_EXPRESSWAY_13.get(),
                            SignBlocks.SIGN_CUSTOM_EXPRESSWAY_14.get(),
                            SignBlocks.SIGN_CUSTOM_EXPRESSWAY_15.get(),
                            SignBlocks.SIGN_CUSTOM_EXPRESSWAY_16.get(),
                            SignBlocks.SIGN_CUSTOM_EXPRESSWAY_EXIT_1.get(),
                            SignBlocks.SIGN_CUSTOM_EXPRESSWAY_EXIT_2.get(),
                            SignBlocks.SIGN_CUSTOM_EXPRESSWAY_EXIT_3.get(),
                            SignBlocks.SIGN_CUSTOM_GUIDE_1.get(),
                            SignBlocks.SIGN_CUSTOM_GUIDE_2.get(),
                            SignBlocks.SIGN_CUSTOM_GUIDE_3.get(),
                            SignBlocks.SIGN_CUSTOM_GUIDE_4.get(),
                            SignBlocks.SIGN_CUSTOM_GUIDE_5.get(),
                            SignBlocks.SIGN_CUSTOM_GUIDE_6.get(),
                            SignBlocks.SIGN_CUSTOM_GUIDE_7.get(),
                            SignBlocks.SIGN_CUSTOM_GUIDE_8.get(),
                            SignBlocks.SIGN_CUSTOM_GUIDE_9.get(),
                            SignBlocks.SIGN_CUSTOM_GUIDE_10.get(),
                            SignBlocks.SIGN_CUSTOM_GUIDE_11.get(),
                            SignBlocks.SIGN_CUSTOM_GUIDE_12.get(),
                            SignBlocks.SIGN_CUSTOM_GUIDE_13.get(),
                            SignBlocks.SIGN_CUSTOM_GUIDE_14.get(),
                            SignBlocks.SIGN_CUSTOM_GUIDE_15.get(),
                            SignBlocks.SIGN_CUSTOM_GUIDE_16.get(),
                            SignBlocks.SIGN_CUSTOM_WARNING_1.get(),
                            SignBlocks.SIGN_CUSTOM_WARNING_2.get(),
                            SignBlocks.SIGN_CUSTOM_WARNING_3.get(),
                            SignBlocks.SIGN_CUSTOM_WARNING_4.get(),
                            SignBlocks.SIGN_CUSTOM_WARNING_5.get(),
                            SignBlocks.SIGN_CUSTOM_WARNING_6.get(),
                            SignBlocks.SIGN_CUSTOM_WARNING_7.get(),
                            SignBlocks.SIGN_CUSTOM_WARNING_8.get(),
                            SignBlocks.SIGN_CUSTOM_WARNING_9.get(),
                            SignBlocks.SIGN_CUSTOM_WARNING_10.get(),
                            SignBlocks.SIGN_CUSTOM_WARNING_11.get(),
                            SignBlocks.SIGN_CUSTOM_WARNING_12.get(),
                            SignBlocks.SIGN_CUSTOM_WARNING_13.get(),
                            SignBlocks.SIGN_CUSTOM_WARNING_14.get(),
                            SignBlocks.SIGN_CUSTOM_WARNING_15.get(),
                            SignBlocks.SIGN_CUSTOM_WARNING_16.get(),
                            SignBlocks.SIGN_CUSTOM_TRAVEL_1.get(),
                            SignBlocks.SIGN_CUSTOM_TRAVEL_2.get(),
                            SignBlocks.SIGN_CUSTOM_TRAVEL_3.get(),
                            SignBlocks.SIGN_CUSTOM_TRAVEL_4.get(),
                            SignBlocks.SIGN_CUSTOM_TRAVEL_5.get(),
                            SignBlocks.SIGN_CUSTOM_TRAVEL_6.get(),
                            SignBlocks.SIGN_CUSTOM_TRAVEL_7.get(),
                            SignBlocks.SIGN_CUSTOM_TRAVEL_8.get(),
                            SignBlocks.SIGN_CUSTOM_TRAVEL_9.get(),
                            SignBlocks.SIGN_CUSTOM_TRAVEL_10.get(),
                            SignBlocks.SIGN_CUSTOM_TRAVEL_11.get(),
                            SignBlocks.SIGN_CUSTOM_TRAVEL_12.get(),
                            SignBlocks.SIGN_CUSTOM_TRAVEL_13.get(),
                            SignBlocks.SIGN_CUSTOM_TRAVEL_14.get(),
                            SignBlocks.SIGN_CUSTOM_TRAVEL_15.get(),
                            SignBlocks.SIGN_CUSTOM_TRAVEL_16.get(),
                            SignBlocks.SIGN_CUSTOM_NOTICE_1.get(),
                            SignBlocks.SIGN_CUSTOM_NOTICE_2.get(),
                            SignBlocks.SIGN_CUSTOM_NOTICE_3.get(),
                            SignBlocks.SIGN_CUSTOM_NOTICE_4.get(),
                            SignBlocks.SIGN_CUSTOM_NOTICE_5.get(),
                            SignBlocks.SIGN_CUSTOM_NOTICE_6.get(),
                            SignBlocks.SIGN_CUSTOM_NOTICE_7.get(),
                            SignBlocks.SIGN_CUSTOM_NOTICE_8.get(),
                            SignBlocks.SIGN_CUSTOM_NOTICE_9.get(),
                            SignBlocks.SIGN_CUSTOM_NOTICE_10.get(),
                            SignBlocks.SIGN_CUSTOM_NOTICE_11.get(),
                            SignBlocks.SIGN_CUSTOM_NOTICE_12.get(),
                            SignBlocks.SIGN_CUSTOM_NOTICE_13.get(),
                            SignBlocks.SIGN_CUSTOM_NOTICE_14.get(),
                            SignBlocks.SIGN_CUSTOM_NOTICE_15.get(),
                            SignBlocks.SIGN_CUSTOM_NOTICE_16.get(),
                            SignBlocks.SIGN_CUSTOM_CONSTRUCTION_1.get(),
                            SignBlocks.SIGN_CUSTOM_CONSTRUCTION_2.get(),
                            SignBlocks.SIGN_CUSTOM_CONSTRUCTION_3.get(),
                            SignBlocks.SIGN_CUSTOM_CONSTRUCTION_4.get(),
                            SignBlocks.SIGN_CUSTOM_CONSTRUCTION_5.get(),
                            SignBlocks.SIGN_CUSTOM_CONSTRUCTION_6.get(),
                            SignBlocks.SIGN_CUSTOM_CONSTRUCTION_7.get(),
                            SignBlocks.SIGN_CUSTOM_CONSTRUCTION_8.get(),
                            SignBlocks.SIGN_CUSTOM_CONSTRUCTION_9.get(),
                            SignBlocks.SIGN_CUSTOM_CONSTRUCTION_10.get(),
                            SignBlocks.SIGN_CUSTOM_CONSTRUCTION_11.get(),
                            SignBlocks.SIGN_CUSTOM_CONSTRUCTION_12.get(),
                            SignBlocks.SIGN_CUSTOM_CONSTRUCTION_13.get(),
                            SignBlocks.SIGN_CUSTOM_CONSTRUCTION_14.get(),
                            SignBlocks.SIGN_CUSTOM_CONSTRUCTION_15.get(),
                            SignBlocks.SIGN_CUSTOM_CONSTRUCTION_16.get(),
                            SignBlocks.SIGN_CUSTOM_STOP_SIMPLE.get(),
                            SignBlocks.SIGN_CUSTOM_YIELD_SIMPLE.get(),
                            SignBlocks.SIGN_CUSTOM_NO_SIMPLE_1.get(),
                            SignBlocks.SIGN_CUSTOM_NO_SIMPLE_2.get(),
                            SignBlocks.SIGN_CUSTOM_NO_SIMPLE_3.get(),
                            SignBlocks.SIGN_CUSTOM_CANCEL_SIMPLE.get(),
                            SignBlocks.SIGN_CUSTOM_WIDTH_LIMIT_SIMPLE.get(),
                            SignBlocks.SIGN_CUSTOM_HEIGHT_LIMIT_SIMPLE.get(),
                            SignBlocks.SIGN_CUSTOM_ALEX_WEIGHT_LIMIT_SIMPLE.get(),
                            SignBlocks.SIGN_CUSTOM_INDICATION_SIMPLE_1.get(),
                            SignBlocks.SIGN_CUSTOM_INDICATION_SIMPLE_2.get(),
                            SignBlocks.SIGN_CUSTOM_INDICATION_SIMPLE_3.get(),
                            SignBlocks.SIGN_CUSTOM_INDICATION_SIMPLE_FLUORESCENCE.get(),
                            SignBlocks.SIGN_CUSTOM_MIN_SPEED_LIMIT_SIMPLE.get(),
                            SignBlocks.SIGN_CUSTOM_NO_ENTRY_SIMPLE.get(),
                            SignBlocks.SIGN_CUSTOM_LANE_DIRECTION_SIMPLE_1.get(),
                            SignBlocks.SIGN_CUSTOM_LANE_DIRECTION_SIMPLE_2.get(),
                            SignBlocks.SIGN_CUSTOM_LANE_DIRECTION_SIMPLE_3.get(),
                            SignBlocks.SIGN_CUSTOM_LANE_DIRECTION_SIMPLE_4.get(),
                            SignBlocks.SIGN_CUSTOM_ZONES_BOARD_SIMPLE.get(),
                            SignBlocks.SIGN_CUSTOM_ZONES_BOARD_SIMPLE_2.get(),
                            SignBlocks.SIGN_CUSTOM_ZONES_BOARD_RAMP.get(),
                            SignBlocks.SIGN_CUSTOM_ZONES_BOARD_FLUORESCENCE.get(),
                            SignBlocks.SIGN_CUSTOM_ZONES_BOARD_FLUORESCENCE_2.get(),
                            SignBlocks.SIGN_CUSTOM_ZONES_BOARD_WARNING.get(),
                            SignBlocks.SIGN_CUSTOM_ZONES_BOARD_TRUCK_RIGHT.get(),
                            SignBlocks.SIGN_CUSTOM_ZONES_BOARD_LARGE_TRUCK_RIGHT.get(),
                            SignBlocks.SIGN_CUSTOM_WARNING_SIMPLE_1.get(),
                            SignBlocks.SIGN_CUSTOM_WARNING_SIMPLE_2.get(),
                            SignBlocks.SIGN_CUSTOM_WARNING_SIMPLE_3.get(),
                            SignBlocks.SIGN_CUSTOM_WARNING_SIMPLE_4.get(),
                            SignBlocks.SIGN_CUSTOM_WARNING_SIMPLE_FLUORESCENCE.get(),
                            SignBlocks.WALL_TEXT_DISPLAY.get())));

    private static Block[] withImageSigns(Block... base) {
        List<Block> blocks = new ArrayList<>(Arrays.asList(base));
        for (RegistrySupplier<Block> entry : SignBlocks.entries()) {
            Block block = entry.get();
            if (block instanceof SignImageBlock) {
                blocks.add(block);
            }
        }
        return blocks.toArray(new Block[0]);
    }

    public static void init() {
        BES.register();
    }
}
