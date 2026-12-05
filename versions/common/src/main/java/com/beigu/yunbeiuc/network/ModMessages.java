package com.beigu.yunbeiuc.network;
import com.beigu.yunbeiuc.api.mapper.VersionServices;

import com.beigu.yunbeiuc.YunbeiUrbanConstruction;
import dev.architectury.networking.NetworkManager;
import net.minecraft.server.level.ServerPlayer;
import com.beigu.yunbeiuc.api.resource.Id;
import com.beigu.yunbeiuc.api.resource.IdAdapter;
import com.beigu.yunbeiuc.api.network.NetworkCompat;


public class  ModMessages {

    public static final Id UPDATE_FLAG = id("update_flag");
    public static final Id UPDATE_ROAD_NAME_SIGN = id("update_road_name_sign");
    public static final Id UPDATE_TRAFFIC_LIGHTS = id("update_traffic_lights");
    public static final Id UPDATE_TRAFFIC_LIGHTS_TIMING = id("update_traffic_lights_timing");
    public static final Id UPDATE_TRAFFIC_LIGHTS_STATIC_STATE = id("update_traffic_lights_static_state");
    public static final Id UPDATE_TRAFFIC_LIGHTS_MOUNT_TYPE = id("update_traffic_lights_mount_type");
    public static final Id UPDATE_TRAFFIC_LIGHTS_PULSE = id("update_traffic_lights_pulse");
    public static final Id UPDATE_TRAFFIC_LIGHTS_COUNTDOWN = id("update_traffic_lights_countdown");
    public static final Id UPDATE_TRAFFIC_LIGHTS_WAITING_AREA = id("update_traffic_lights_waiting_area");
    public static final Id UPDATE_TRAFFIC_LIGHTS_GROUP_CONFIG = id("update_traffic_lights_group_config");
    public static final Id UPDATE_TRAFFIC_LIGHTS_MARKER = id("update_traffic_lights_marker");
    public static final Id UPDATE_CROSSWALK_BUTTON_CONFIG = id("update_crosswalk_button_config");
    public static final Id APPLY_ALL_TRAFFIC_LIGHTS_CONDITIONS = id("apply_all_traffic_lights_conditions");
    public static final Id APPLY_TRAFFIC_LIGHTS_PATTERN = id("apply_traffic_lights_pattern");
    public static final Id UPDATE_CUSTOM_SIGN = id("update_custom_sign");
    public static final Id UPDATE_CUSTOM_SIGN_FIELD = id("update_custom_sign_field");
    public static final Id UPDATE_RAIL_PHASE = id("update_rail_phase");
    public static final Id PLACE_SIGN_FRAME = id("place_sign_frame");
    public static final Id OPEN_SIGN_FRAME = id("open_sign_frame");
    private static Id id(String path) {
        return VersionServices.resources().create(YunbeiUrbanConstruction.MOD_ID, path);
    }

    public static void registerS2CPackets() {
        NetworkCompat.registerS2C(OPEN_SIGN_FRAME, (buf, context) -> {
            OpenSignFrameScreenPacket packet = new OpenSignFrameScreenPacket(buf);
            context.queue(packet::open);
        });
    }

    @SuppressWarnings("removal")
    public static void registerC2SPackets() {
        NetworkCompat.registerC2S(UPDATE_FLAG, (buf, context) -> {
            FlagUpdatePacket packet = new FlagUpdatePacket(buf);
            context.queue(() -> packet.apply((ServerPlayer) context.getPlayer()));
        });

        NetworkCompat.registerC2S(UPDATE_ROAD_NAME_SIGN, (buf, context) -> {
            RoadNameSignBlockUpdatePacket packet = new RoadNameSignBlockUpdatePacket(buf);
            context.queue(() -> packet.apply((ServerPlayer) context.getPlayer()));
        });

        NetworkCompat.registerC2S(UPDATE_TRAFFIC_LIGHTS, (buf, context) -> {
            TrafficLightsUpdatePacket packet = new TrafficLightsUpdatePacket(buf);
            context.queue(() -> packet.apply((ServerPlayer) context.getPlayer()));
        });

        NetworkCompat.registerC2S(UPDATE_TRAFFIC_LIGHTS_TIMING, (buf, context) -> {
            TrafficLightsTimingUpdatePacket packet = new TrafficLightsTimingUpdatePacket(buf);
            context.queue(() -> packet.apply((ServerPlayer) context.getPlayer()));
        });

        NetworkCompat.registerC2S(UPDATE_TRAFFIC_LIGHTS_STATIC_STATE, (buf, context) -> {
            TrafficLightsStaticStateUpdatePacket packet = new TrafficLightsStaticStateUpdatePacket(buf);
            context.queue(() -> packet.apply((ServerPlayer) context.getPlayer()));
        });

        NetworkCompat.registerC2S(UPDATE_TRAFFIC_LIGHTS_MOUNT_TYPE, (buf, context) -> {
            TrafficLightsMountTypeUpdatePacket packet = new TrafficLightsMountTypeUpdatePacket(buf);
            context.queue(() -> packet.apply((ServerPlayer) context.getPlayer()));
        });

        NetworkCompat.registerC2S(UPDATE_TRAFFIC_LIGHTS_PULSE, (buf, context) -> {
            TrafficLightsPulseUpdatePacket packet = new TrafficLightsPulseUpdatePacket(buf);
            context.queue(() -> packet.apply((ServerPlayer) context.getPlayer()));
        });

        NetworkCompat.registerC2S(UPDATE_TRAFFIC_LIGHTS_COUNTDOWN, (buf, context) -> {
            TrafficLightsCountdownUpdatePacket packet = new TrafficLightsCountdownUpdatePacket(buf);
            context.queue(() -> packet.apply((ServerPlayer) context.getPlayer()));
        });

        NetworkCompat.registerC2S(UPDATE_TRAFFIC_LIGHTS_WAITING_AREA, (buf, context) -> {
            TrafficLightsWaitingAreaUpdatePacket packet = new TrafficLightsWaitingAreaUpdatePacket(buf);
            context.queue(() -> packet.apply((ServerPlayer) context.getPlayer()));
        });

        NetworkCompat.registerC2S(UPDATE_TRAFFIC_LIGHTS_GROUP_CONFIG, (buf, context) -> {
            TrafficLightsGroupConfigUpdatePacket packet = new TrafficLightsGroupConfigUpdatePacket(buf);
            context.queue(() -> packet.apply((ServerPlayer) context.getPlayer()));
        });

        NetworkCompat.registerC2S(UPDATE_TRAFFIC_LIGHTS_MARKER, (buf, context) -> {
            TrafficLightsMarkerUpdatePacket packet = new TrafficLightsMarkerUpdatePacket(buf);
            context.queue(() -> packet.apply((ServerPlayer) context.getPlayer()));
        });

        NetworkCompat.registerC2S(UPDATE_CROSSWALK_BUTTON_CONFIG, (buf, context) -> {
            CrosswalkButtonConfigUpdatePacket packet = new CrosswalkButtonConfigUpdatePacket(buf);
            context.queue(() -> packet.apply((ServerPlayer) context.getPlayer()));
        });

        NetworkCompat.registerC2S(APPLY_ALL_TRAFFIC_LIGHTS_CONDITIONS, (buf, context) -> {
            TrafficLightsApplyAllConditionsPacket packet = new TrafficLightsApplyAllConditionsPacket(buf);
            context.queue(() -> packet.apply((ServerPlayer) context.getPlayer()));
        });

        NetworkCompat.registerC2S(APPLY_TRAFFIC_LIGHTS_PATTERN, (buf, context) -> {
            TrafficLightsPatternApplyPacket packet = new TrafficLightsPatternApplyPacket(buf);
            context.queue(() -> packet.apply((ServerPlayer) context.getPlayer()));
        });

        NetworkCompat.registerC2S(UPDATE_CUSTOM_SIGN, (buf, context) -> {
            CustomSignUpdatePacket packet = new CustomSignUpdatePacket(buf);
            context.queue(() -> packet.apply((ServerPlayer) context.getPlayer()));
        });

        NetworkCompat.registerC2S(UPDATE_CUSTOM_SIGN_FIELD, (buf, context) -> {
            CustomSignFieldUpdatePacket packet = new CustomSignFieldUpdatePacket(buf);
            context.queue(() -> packet.apply((ServerPlayer) context.getPlayer()));
        });

        NetworkCompat.registerC2S(UPDATE_RAIL_PHASE, (buf, context) -> {
            RailPhaseUpdatePacket packet = new RailPhaseUpdatePacket(buf);
            context.queue(() -> packet.apply((ServerPlayer) context.getPlayer()));
        });

        NetworkCompat.registerC2S(PLACE_SIGN_FRAME, (buf, context) -> {
            SignFramePlacePacket packet = new SignFramePlacePacket(buf);
            context.queue(() -> packet.apply((ServerPlayer) context.getPlayer()));
        });
    }
}
