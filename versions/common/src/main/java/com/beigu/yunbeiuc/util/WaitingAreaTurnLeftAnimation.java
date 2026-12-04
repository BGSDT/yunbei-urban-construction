package com.beigu.yunbeiuc.util;

import com.beigu.yunbeiuc.api.resource.Id;
import com.beigu.yunbeiuc.block.custom.traffic.TrafficLightsBlock;

public final class WaitingAreaTurnLeftAnimation {
    public static final int PATTERN_AUTO = -1;
    public static final int PATTERN_RED = 0;
    public static final int PATTERN_ENTER = 1;
    public static final int PATTERN_GREEN = 2;
    public static final int FRAME_TICKS = 10;

    private static final String TEXTURE_DIR = "textures/block/lights/waiting_area_turn_left/";
    private static final Id RED_FRAME = Id.yunbeiuc(TEXTURE_DIR + "red.png");
    private static final Id ENTER_TO_GREEN_FRAME = Id.yunbeiuc(TEXTURE_DIR + "enter_to_green.png");
    private static final Id GREEN_TO_RED_FRAME = Id.yunbeiuc(TEXTURE_DIR + "green_to_red.png");
    private static final Id[] ENTER_FRAMES = frames("enter", 4);
    private static final Id[] GREEN_FRAMES = frames("green", 4);

    private static final int TAIL_TICKS = 3 * 20;

    private WaitingAreaTurnLeftAnimation() {
    }

    public static String patternLabel(int pattern) {
        if (pattern == PATTERN_RED) {
            return "全红";
        }
        if (pattern == PATTERN_ENTER) {
            return "可进入不可左转";
        }
        if (pattern == PATTERN_GREEN) {
            return "全绿";
        }
        return "自动(跟随灯色)";
    }

    public static String statusLabel(int pattern, TrafficLightsBlock.LightState lightState) {
        return patternLabel(resolvePattern(pattern, lightState));
    }

    public static int nextPattern(int pattern) {
        if (pattern == PATTERN_AUTO) {
            return PATTERN_RED;
        }
        if (pattern == PATTERN_RED) {
            return PATTERN_ENTER;
        }
        if (pattern == PATTERN_ENTER) {
            return PATTERN_GREEN;
        }
        return PATTERN_AUTO;
    }

    public static Id frame(int pattern, TrafficLightsBlock.LightState lightState,
                           int elapsedTicks, boolean cycleActive, int activeTicks) {
        int resolved = resolvePattern(pattern, lightState);
        if (resolved == PATTERN_RED) {
            return RED_FRAME;
        }

        int time;
        if (cycleActive) {
            time = Math.max(0, elapsedTicks);
            if (activeTicks > 0 && time >= activeTicks) {
                time = activeTicks - 1;
            }
        } else {
            time = (int) ((System.currentTimeMillis() / 50L) % 100000L);
        }

        return resolved == PATTERN_GREEN ? greenFrame(time, activeTicks) : enterFrame(time, activeTicks);
    }

    private static int resolvePattern(int pattern, TrafficLightsBlock.LightState lightState) {
        if (pattern == PATTERN_RED || pattern == PATTERN_ENTER || pattern == PATTERN_GREEN) {
            return pattern;
        }
        if (lightState == TrafficLightsBlock.LightState.YELLOW) {
            return PATTERN_ENTER;
        }
        if (lightState == TrafficLightsBlock.LightState.GREEN) {
            return PATTERN_GREEN;
        }
        return PATTERN_RED;
    }

    private static Id enterFrame(int time, int window) {
        if (window > 0 && time >= window - TAIL_TICKS) {
            int inTail = Math.max(0, time - (window - TAIL_TICKS));
            int inCycle = (inTail / FRAME_TICKS) % 2;
            return inCycle == 0 ? ENTER_TO_GREEN_FRAME : ENTER_FRAMES[ENTER_FRAMES.length - 1];
        }
        return ENTER_FRAMES[(time / FRAME_TICKS) % ENTER_FRAMES.length];
    }

    private static Id greenFrame(int time, int window) {
        if (window > 0 && time >= window - TAIL_TICKS) {
            return GREEN_TO_RED_FRAME;
        }
        return GREEN_FRAMES[(time / FRAME_TICKS) % GREEN_FRAMES.length];
    }

    private static Id[] frames(String prefix, int count) {
        Id[] result = new Id[count];
        for (int i = 0; i < count; i++) {
            result[i] = Id.yunbeiuc(TEXTURE_DIR + prefix + "_" + (i + 1) + ".png");
        }
        return result;
    }
}
