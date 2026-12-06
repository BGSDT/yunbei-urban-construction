package com.beigu.yunbeiuc.entity;

import com.beigu.yunbeiuc.api.ApiCompat;

import com.beigu.yunbeiuc.api.nbt.NbtCompat;

import com.beigu.yunbeiuc.api.mapper.VersionServices;
import com.beigu.yunbeiuc.signal.ClientRailGroupIndex;
import com.beigu.yunbeiuc.signal.RailPhaseBinding;
import com.beigu.yunbeiuc.signal.RailSignalRegistry;

import com.beigu.yunbeiuc.api.mapper.BlockEntityMapper;
import com.beigu.yunbeiuc.block.MunicipalBlocks;
import com.beigu.yunbeiuc.block.custom.traffic.TrafficLightsBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;

import java.util.*;



public class TrafficLightsBlockEntity extends BlockEntityMapper {
    private static final int MAX_PHASE_INDICES = 4;

    
    private static final Set<TrafficLightsBlockEntity> LOADED_LIGHTS =
            Collections.newSetFromMap(new WeakHashMap<>());

    private List<Integer> phaseIndices = new ArrayList<>();
    
    private int[] waitingAreaPatterns = new int[0];
    private String groupId = null;
    private List<BlockPos> groupPositions = new ArrayList<>();

    private List<RailPhaseBinding> railBindings = new ArrayList<>();

    private int[] phaseTimes = null;
    private int[] phaseDelays = null;
    private int phaseCount = 0;

    private int currentTick = 0;
    private int currentActivePhase = 0;
    private boolean cycleActive = false;
    private long cycleStartGameTime = Long.MIN_VALUE;

    private static final int MAX_MARKER_LENGTH = 8;
    private static final int OVERRIDE_BUFFER_TICKS = 3 * 20;
    private static final int OVERRIDE_NONE = 0;
    private static final int OVERRIDE_TO_RED = 1;
    private static final int OVERRIDE_TO_GREEN = 2;

    private GroupType groupType = GroupType.PHASE;
    private String markerId = "";
    private int buttonWaitSeconds = 0;
    private List<BlockPos> groupButtons = new ArrayList<>();

    private int phaseButtonTargetPhase = -1;
    private long phaseButtonTriggerGameTime = Long.MIN_VALUE;

    private int overrideMode = OVERRIDE_NONE;
    private long overrideStartGameTime = Long.MIN_VALUE;
    private int overrideDelayTicks = 0;
    private int overrideDurationTicks = 0;
    private int queuedGreenDelayTicks = 0;
    private int queuedGreenDurationTicks = 0;
    private TrafficLightsBlock.LightState overrideBackupState = TrafficLightsBlock.LightState.RED;

    private static final int YELLOW_DURATION = 3 * 20;
    private static final int FLASH_DURATION = 3 * 20;
    private static final int FLASH_INTERVAL = 10;

    private DirectionType directionType = DirectionType.STRAIGHT_CIRCLE;

    private int countdownDisplayMode = 0;
    private int countdownThreshold = 15;

    private boolean countdownFullDisplay = false;
    private int halfDisplayRedFrom = 15;
    private int halfDisplayGreenFrom = 15;
    private int countdownNumberMode = 0;
    private boolean hidePatternOnGreen = false;
    private boolean yellowFlashAlways = false;
    private boolean showBusText = true;
    private boolean blinkCountdownWithFlash = true;

    private boolean showSeconds = false;
    private int fixedSeconds = 10;

    private boolean pulseCountdown = false;
    private long pulseStartGameTime = Long.MIN_VALUE;
    private int lastCountdownDisplay = -1;

    public TrafficLightsBlockEntity(BlockPos pos, BlockState state) {
        this(ModBlockEntities.TRAFFIC_LIGHTS_BLOCK_ENTITY.get(), pos, state);
    }

    public TrafficLightsBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);

        Block block = state.getBlock();
        if (block == com.beigu.yunbeiuc.block.MunicipalBlocks.TRAFFIC_LIGHTS_FOGGY.get()) {
            this.directionType = DirectionType.COLOR_FLASH;
        }
        if (block == com.beigu.yunbeiuc.block.MunicipalBlocks.TRAFFIC_LIGHTS_GREEN_TAIPEI.get()) {
            this.countdownFullDisplay = true;
        }
    }

    public void tick() {
        if (level == null || level .isClientSide()) {
            return;
        }

        LOADED_LIGHTS.add(this);

        publishRailSignals();

        if (isMarkerGroup()) {
            if (level.getGameTime() % 40L == 0L) {
                verifyGroupIntegrity();
                if (worldPosition.equals(groupAnchor())) {
                    syncMarkerGroupConfig();
                }
            }
            tickCrosswalkOverride();
            return;
        }

        if (yellowFlashAlways && !isPavementSignal()) {
            forceYellowFlashState();
            return;
        }

        if (groupId != null && level.getGameTime() % 40L == 0L) {
            verifyGroupIntegrity();
        }

        if (!cycleActive || groupId == null || phaseTimes == null || phaseCount <= 0) {
            return;
        }

        normalizePhaseData();

        if (cycleStartGameTime == Long.MIN_VALUE) {
            cycleStartGameTime = level.getGameTime();
        }

        if (phaseButtonTargetPhase >= 0 && level.getGameTime() >= phaseButtonTriggerGameTime) {
            int targetPhase = phaseButtonTargetPhase;
            phaseButtonTargetPhase = -1;
            phaseButtonTriggerGameTime = Long.MIN_VALUE;
            jumpToPhase(targetPhase);
            markDirtyAndUpdate();
        }

        int previousPhase = currentActivePhase;
        refreshPhaseProgress();

        if (currentActivePhase != previousPhase || level.getGameTime() % 10L == 0L) {
            markDirtyAndUpdate();
        }

        syncGroupClock();
        updateLightState();
        // 每刻刷新线路信号，避免相位切换后注册表一直停留在红灯
        if (worldPosition.equals(groupAnchor())) {
            publishRailSignals();
        }
    }

    private void refreshPhaseProgress() {
        if (phaseTimes == null || phaseCount <= 0 || level == null) return;
        if (cycleStartGameTime == Long.MIN_VALUE) return;

        long totalCycleTicks = 0L;
        for (int i = 0; i < phaseCount; i++) {
            totalCycleTicks += (long) phaseTimes[i] * 20L;
        }
        if (totalCycleTicks <= 0L) return;

        long elapsed = (level.getGameTime() - cycleStartGameTime) % totalCycleTicks;
        if (elapsed < 0L) elapsed += totalCycleTicks;

        long accumulated = 0L;
        for (int i = 0; i < phaseCount; i++) {
            long duration = (long) phaseTimes[i] * 20L;
            if (elapsed < accumulated + duration) {
                currentActivePhase = i;
                currentTick = (int) (elapsed - accumulated);
                return;
            }
            accumulated += duration;
        }
        currentActivePhase = phaseCount - 1;
        currentTick = 0;
    }

    private void normalizePhaseData() {
        if (phaseTimes != null && phaseTimes.length > 0) {
            phaseCount = phaseTimes.length;
        } else {
            phaseTimes = null;
            phaseDelays = null;
            phaseCount = 0;
            phaseIndices.clear();
            currentActivePhase = 0;
            cycleActive = false;
            return;
        }
        if (phaseDelays == null || phaseDelays.length != phaseCount) {
            int[] normalizedDelays = new int[phaseCount];
            if (phaseDelays != null) {
                System.arraycopy(phaseDelays, 0, normalizedDelays, 0, Math.min(phaseDelays.length, phaseCount));
            }
            phaseDelays = normalizedDelays;
        }
        for (int i = 0; i < phaseCount; i++) {
            phaseDelays[i] = Math.max(0, Math.min(phaseDelays[i], phaseTimes[i]));
        }
        if (currentActivePhase < 0 || currentActivePhase >= phaseCount) {
            currentActivePhase = 0;
        }

        Set<Integer> deduped = new LinkedHashSet<>();
        for (Integer idx : phaseIndices) {
            if (idx != null && idx >= 0 && idx < phaseCount) {
                deduped.add(idx);
            }
        }
        List<Integer> normalized = new ArrayList<>(deduped);
        int maxAllowed = Math.min(MAX_PHASE_INDICES, phaseCount);
        if (normalized.size() > maxAllowed) {
            normalized = normalized.subList(0, maxAllowed);
        }
        phaseIndices = new ArrayList<>(normalized);

        if (railBindings != null && !railBindings.isEmpty()) {
            final long valid = maskOf(phaseCount);
            for (RailPhaseBinding binding : railBindings) {
                if ((binding.getPhaseMask() & ~valid) != 0L) {
                    binding.setPhaseMask(binding.getPhaseMask() & valid);
                }
            }
        }
    }

    private void updateLightState() {
        if (level == null || level .isClientSide() || phaseTimes == null || phaseCount <= 0) return;

        normalizePhaseData();
        refreshPhaseProgress();

        BlockState currentState = getBlockState();
        if (!currentState.hasProperty(TrafficLightsBlock.LIGHT_STATE)) return;

        Block currentBlock = currentState.getBlock();
        boolean isPavementLight = currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_BLACK.get()
                || currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_GRAY.get()
                || currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_GREEN_TAIPEI.get()
                || currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_INTEGRATION_GRAY.get()
                || currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_INTEGRATION_BLACK.get();

        
        if (yellowFlashAlways && !isPavementLight) {
            forceYellowFlashState();
            return;
        }

        TrafficLightsBlock.LightState lightState;

        int totalTicks = phaseTimes[currentActivePhase] * 20;
        int delayTicks = currentPhaseDelayTicks();
        int phaseEndTick = totalTicks - delayTicks;
        int yellowStartTick = phaseEndTick - YELLOW_DURATION;
        int flashStartTick = yellowStartTick - FLASH_DURATION;

        if (phaseIndices.contains(currentActivePhase)) {
            if (isPavementLight) {
                int walkFlashStartTick = Math.max(0, phaseEndTick - FLASH_DURATION - 2 * YELLOW_DURATION);
                int walkYellowStartTick = Math.max(walkFlashStartTick, phaseEndTick - 2 * YELLOW_DURATION);
                int walkRedStartTick = Math.max(walkYellowStartTick, yellowStartTick);
                if (currentTick < walkFlashStartTick) {
                    lightState = TrafficLightsBlock.LightState.GREEN;
                } else if (currentTick < walkYellowStartTick) {
                    int flashTick = currentTick - walkFlashStartTick;
                    int flashPhase = flashTick / FLASH_INTERVAL;
                    lightState = (flashPhase % 2 == 0) ? TrafficLightsBlock.LightState.GRAY : TrafficLightsBlock.LightState.GREEN;
                } else if (currentTick < walkRedStartTick) {
                    lightState = TrafficLightsBlock.LightState.YELLOW;
                } else {
                    lightState = TrafficLightsBlock.LightState.RED;
                }
            } else {
                if (currentTick >= phaseEndTick) {
                    lightState = TrafficLightsBlock.LightState.RED;
                } else if (currentTick < flashStartTick) {
                    lightState = TrafficLightsBlock.LightState.GREEN;
                } else if (currentTick < yellowStartTick) {
                    int flashTick = currentTick - flashStartTick;
                    int flashPhase = flashTick / FLASH_INTERVAL;
                    lightState = (flashPhase % 2 == 0) ? TrafficLightsBlock.LightState.GRAY : TrafficLightsBlock.LightState.GREEN;
                } else {
                    lightState = TrafficLightsBlock.LightState.YELLOW;
                }
            }
        } else {
            lightState = TrafficLightsBlock.LightState.RED;
        }

        if (currentState.getValue(TrafficLightsBlock.LIGHT_STATE) != lightState) {
            level.setBlock(worldPosition, currentState.setValue(TrafficLightsBlock.LIGHT_STATE, lightState), VersionServices.blocks().updateAll());
        }
    }

    private int currentPhaseDelayTicks() {
        if (phaseDelays == null || currentActivePhase < 0 || currentActivePhase >= phaseDelays.length) {
            return 0;
        }
        int delay = Math.max(0, Math.min(phaseDelays[currentActivePhase], phaseTimes[currentActivePhase]));
        return delay * 20;
    }

    private void syncGroupClock() {
        if (groupId == null || groupPositions.isEmpty() || level == null || level .isClientSide()) return;
        if (isMarkerGroup()) return;

        for (BlockPos pos : groupPositions) {
            if (pos.equals(this.worldPosition)) continue;
            if (!level.isLoaded(pos)) continue;
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof TrafficLightsBlockEntity tl) {
                tl.phaseTimes = this.phaseTimes;
                tl.phaseDelays = this.phaseDelays;
                tl.phaseCount = this.phaseCount;
                tl.cycleActive = this.cycleActive;
                tl.cycleStartGameTime = this.cycleStartGameTime;
                tl.railBindings = new ArrayList<>(this.railBindings);
                tl.updateLightState();
            } else {
                unloadGroup();
                return;
            }
        }
    }

    public List<RailPhaseBinding> getRailBindings() {
        return Collections.unmodifiableList(railBindings);
    }

    public BlockPos groupAnchor() {
        return groupPositions.isEmpty() ? worldPosition : groupPositions.get(0);
    }

    public static long maskOf(int phaseCount) {
        if (phaseCount <= 0) return 0L;
        if (phaseCount >= RailPhaseBinding.MAX_PHASES) return -1L;
        return (1L << phaseCount) - 1L;
    }

    public RailPhaseBinding findRailBinding(BlockPos start, BlockPos end) {
        for (RailPhaseBinding binding : railBindings) {
            if (binding.matches(start, end)) {
                return binding;
            }
        }
        return null;
    }

    public boolean addRailBinding(BlockPos start, BlockPos end, Player player) {
        if (level == null || level .isClientSide()) return false;
        if (start.equals(end)) {
            message(player, "§c起点与终点不能是同一个节点！");
            return false;
        }
        if (groupId == null) {
            message(player, "§c此红绿灯未链接到任何组！");
            return false;
        }

        final boolean isNew = findRailBinding(start, end) == null;
        if (isNew) {
            railBindings.add(new RailPhaseBinding(start, end, RailPhaseBinding.bit(0)));
        }

        propagateRailBindings();
        publishRailSignals();
        markGroupStateDirty();
        if (isNew) {
            message(player, "§a已链接线路 §6" + start.toShortString() + " → " + end.toShortString()
                    + " §7(共 " + railBindings.size() + " 条)。瞄准线路右键可编辑放行相位");
        } else {
            message(player, "§7这条线路已在本组中 §7(共 " + railBindings.size() + " 条)");
        }
        return true;
    }

    public boolean setRailBindingMask(BlockPos start, BlockPos end, long phaseMask, Player player) {
        if (level == null || level .isClientSide()) return false;
        final RailPhaseBinding binding = findRailBinding(start, end);
        if (binding == null) {
            message(player, "§c这条线路尚未链接到本组！");
            return false;
        }

        final long clamped = phaseMask & maskOf(phaseCount);
        if (binding.getPhaseMask() == clamped) {
            return true;
        }
        binding.setPhaseMask(clamped);

        propagateRailBindings();
        publishRailSignals();
        markGroupStateDirty();
        message(player, "§a已更新线路 §6" + start.toShortString() + " → " + end.toShortString()
                + " §a放行相位 §6" + describeMask(clamped, phaseCount)
                + " §7(共 " + railBindings.size() + " 条)");
        return true;
    }

    public static String describeMask(long mask, int phaseCount) {
        if (mask == 0L) return "无";
        final StringBuilder sb = new StringBuilder();
        final int limit = Math.min(phaseCount <= 0 ? RailPhaseBinding.MAX_PHASES : phaseCount,
                RailPhaseBinding.MAX_PHASES);
        for (int i = 0; i < limit; i++) {
            if ((mask & RailPhaseBinding.bit(i)) == 0L) continue;
            if (sb.length() > 0) sb.append(", ");
            sb.append(i + 1);
        }
        return sb.length() == 0 ? "无" : sb.toString();
    }

    public boolean removeRailBinding(BlockPos start, BlockPos end, Player player) {
        if (level == null || level .isClientSide()) return false;

        boolean removed = railBindings.removeIf(binding -> binding.matches(start, end));
        if (!removed) {
            message(player, "§c这条线路尚未链接到本组！");
            return false;
        }

        propagateRailBindings();
        publishRailSignals();
        markGroupStateDirty();
        message(player, "§a已解除线路 §6" + start.toShortString() + " → " + end.toShortString()
                + " §7(剩余 " + railBindings.size() + " 条)");
        return true;
    }

    public void clearRailBindings(Player player) {
        if (level == null || level .isClientSide()) return;
        final int count = railBindings.size();
        railBindings.clear();
        propagateRailBindings();
        RailSignalRegistry.removeGroup(groupAnchor());
        markGroupStateDirty();
        message(player, "§a已清空本组线路绑定 §7(共 " + count + " 条)");
    }

    private void propagateRailBindings() {
        if (level == null || level .isClientSide() || groupId == null) return;
        for (BlockPos pos : groupPositions) {
            if (pos.equals(this.worldPosition)) continue;
            if (!level.isLoaded(pos)) continue;
            if (level.getBlockEntity(pos) instanceof TrafficLightsBlockEntity tl && tl != this) {
                tl.railBindings = new ArrayList<>(this.railBindings);
            }
        }
    }

    private void publishRailSignals() {
        if (!(level instanceof ServerLevel serverLevel)) return;
        final BlockPos anchor = groupAnchor();
        if (!worldPosition.equals(anchor)) return;
        if (railBindings.isEmpty()) {
            RailSignalRegistry.removeGroup(anchor);
            return;
        }
        // 没有运行中的相位循环时不能把线路永久判红，否则整条线会一直堵死
        boolean running = cycleActive && phaseTimes != null && phaseCount > 0;
        for (RailPhaseBinding binding : railBindings) {
            boolean green = !running || isMaskActive(binding.getPhaseMask());
            RailSignalRegistry.publish(serverLevel, binding.railProduct(), anchor, binding.getPhaseMask(), green);
        }
    }

    public boolean isMaskActive(long mask) {
        if (mask == 0L) return false;
        if (!cycleActive || phaseTimes == null || phaseCount <= 0) return false;
        if (level == null || cycleStartGameTime == Long.MIN_VALUE) return false;
        normalizePhaseData();
        refreshPhaseProgress();
        return currentActivePhase >= 0
                && currentActivePhase < RailPhaseBinding.MAX_PHASES
                && (mask & RailPhaseBinding.bit(currentActivePhase)) != 0L;
    }

    public boolean isPhaseActive(int phaseIndex) {
        return isMaskActive(RailPhaseBinding.bit(phaseIndex));
    }

    private static void message(Player player, String text) {
        if (player != null) {
            ApiCompat.message(player, com.beigu.yunbeiuc.api.text.Text.literal(text), true);
        }
    }

    public int getGreenRemainingSeconds() {
        if (phaseTimes == null || phaseCount <= 0 || !cycleActive) return -1;

        normalizePhaseData();
        refreshPhaseProgress();

        if (!phaseIndices.contains(currentActivePhase)) return -1;

        Block currentBlock = getBlockState().getBlock();
        boolean isPavementLight = currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_BLACK.get()
                || currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_GRAY.get()
                || currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_GREEN_TAIPEI.get()
                || currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_INTEGRATION_GRAY.get()
                || currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_INTEGRATION_BLACK.get();

        int totalTicks = phaseTimes[currentActivePhase] * 20;
        int phaseEndTick = totalTicks - currentPhaseDelayTicks();

        if (isPavementLight) {
            int walkGreenEndTick = Math.max(0, phaseEndTick - 2 * YELLOW_DURATION);
            if (currentTick >= walkGreenEndTick) {
                return -1;
            }
            return (walkGreenEndTick - currentTick + 19) / 20;
        }

        int yellowStartTick = phaseEndTick - YELLOW_DURATION;
        if (currentTick >= yellowStartTick) {
            return -1;
        }
        return (yellowStartTick - currentTick + 19) / 20;
    }

    public int getYellowRemainingSeconds() {
        if (phaseTimes == null || phaseCount <= 0 || !cycleActive) return -1;

        normalizePhaseData();
        refreshPhaseProgress();

        if (!phaseIndices.contains(currentActivePhase)) return -1;

        Block currentBlock = getBlockState().getBlock();
        boolean isPavementLight = currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_BLACK.get()
                || currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_GRAY.get()
                || currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_GREEN_TAIPEI.get()
                || currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_INTEGRATION_GRAY.get()
                || currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_INTEGRATION_BLACK.get();

        int totalTicks = phaseTimes[currentActivePhase] * 20;
        int phaseEndTick = totalTicks - currentPhaseDelayTicks();

        if (isPavementLight) {
            int walkYellowStartTick = Math.max(0, phaseEndTick - 2 * YELLOW_DURATION);
            int walkRedStartTick = Math.max(walkYellowStartTick, phaseEndTick - YELLOW_DURATION);
            if (currentTick >= walkYellowStartTick && currentTick < walkRedStartTick) {
                return (walkRedStartTick - currentTick + 19) / 20;
            }
            return -1;
        }

        int yellowStartTick = phaseEndTick - YELLOW_DURATION;

        if (currentTick >= yellowStartTick && currentTick < phaseEndTick) {
            return (phaseEndTick - currentTick + 19) / 20;
        }
        return -1;
    }

    public int getRedRemainingSeconds() {
        if (phaseTimes == null || phaseCount <= 0 || !cycleActive) return -1;

        normalizePhaseData();
        refreshPhaseProgress();

        if (phaseIndices.isEmpty()) {
            long fallbackTicks = (long) phaseTimes[currentActivePhase] * 20L - currentTick;
            if (fallbackTicks < 0L) fallbackTicks = 0L;
            return (int) ((fallbackTicks + 19L) / 20L);
        }

        int totalTicks = phaseTimes[currentActivePhase] * 20;
        int phaseEndTick = totalTicks - currentPhaseDelayTicks();
        Block currentBlock = getBlockState().getBlock();
        boolean isPavementLight = currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_BLACK.get()
                || currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_GRAY.get()
                || currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_GREEN_TAIPEI.get()
                || currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_INTEGRATION_GRAY.get()
                || currentBlock == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_INTEGRATION_BLACK.get();
        int redStartTick = isPavementLight
                ? Math.max(0, phaseEndTick - 2 * YELLOW_DURATION)
                : phaseEndTick;
        if (phaseIndices.contains(currentActivePhase) && currentTick < redStartTick) {
            return -1;
        }

        int targetPhase = -1;
        for (int step = 1; step < phaseCount; step++) {
            int idx = (currentActivePhase + step) % phaseCount;
            if (phaseIndices.contains(idx)) {
                targetPhase = idx;
                break;
            }
        }
        if (targetPhase < 0) return -1;

        long remainingTicks = (long) totalTicks - currentTick;
        for (int step = 1; step < phaseCount; step++) {
            int idx = (currentActivePhase + step) % phaseCount;
            if (idx == targetPhase) break;
            remainingTicks += (long) phaseTimes[idx] * 20L;
        }
        if (remainingTicks < 0L) remainingTicks = 0L;

        return (int) ((remainingTicks + 19L) / 20L);
    }

    public LightTimingInfo getLightTimingInfo() {
        if (isMarkerGroup()) {
            if (overrideMode != OVERRIDE_NONE) {
                return buildOverrideTimingInfo();
            }
            return new LightTimingInfo("无", -1, -1, -1, -1);
        }
        if (phaseTimes == null || phaseCount <= 0 || !cycleActive) {
            return new LightTimingInfo("无", -1, -1, -1, -1);
        }

        BlockState currentState = getBlockState();
        if (!currentState.hasProperty(TrafficLightsBlock.LIGHT_STATE)) {
            return new LightTimingInfo("无", -1, -1, -1, -1);
        }

        TrafficLightsBlock.LightState lightState = currentState.getValue(TrafficLightsBlock.LIGHT_STATE);

        String activeColor;
        int activeRemaining;
        int redSec = -1;
        int yellowSec = -1;
        int greenSec = -1;

        switch (lightState) {
            case RED -> {
                redSec = getRedRemainingSeconds();
                activeColor = "红灯";
                activeRemaining = redSec;
            }
            case YELLOW -> {
                if (isPavementSignal()) {
                    redSec = getRedRemainingSeconds();
                    activeColor = "红灯";
                    activeRemaining = redSec;
                } else {
                    yellowSec = getYellowRemainingSeconds();
                    activeColor = "黄灯";
                    activeRemaining = yellowSec;
                }
            }
            default -> {
                greenSec = getGreenRemainingSeconds();
                activeColor = "绿灯";
                activeRemaining = greenSec;
            }
        }

        return new LightTimingInfo(activeColor, activeRemaining, redSec, yellowSec, greenSec);
    }

    public boolean setPhaseIndices(List<Integer> indices, Player player) {
        if (groupId == null) {
            if (player != null && !level .isClientSide()) {
                ApiCompat.message(player, com.beigu.yunbeiuc.api.text.Text.literal("§c此红绿灯未链接到任何组！"), true);
            }
            return false;
        }
        
        int effectiveCount = phaseCount > 0 ? phaseCount : MAX_PHASE_INDICES;
        int maxAllowed = Math.min(MAX_PHASE_INDICES, effectiveCount);
        List<Integer> cleaned = new ArrayList<>();
        for (Integer index : indices) {
            if (index == null || index < 0 || index >= effectiveCount || cleaned.contains(index)) {
                continue;
            }
            cleaned.add(index);
            if (cleaned.size() >= maxAllowed) {
                break;
            }
        }
        if (cleaned.isEmpty()) {
            cleaned.add(0);
        }
        this.phaseIndices = cleaned;
        if (player != null && !level .isClientSide()) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < cleaned.size(); i++) {
                if (i > 0) sb.append(", ");
                sb.append(cleaned.get(i) + 1);
            }
            ApiCompat.message(player, com.beigu.yunbeiuc.api.text.Text.literal("§a相位已设置为 §6" + sb + " §7(共" + effectiveCount + "个相位)"), true);
        }
        markGroupStateDirty();
        return true;
    }

    public void startCycle() {
        if (phaseTimes == null || phaseCount <= 0) return;
        this.cycleActive = true;
        this.cycleStartGameTime = (level != null) ? level.getGameTime() : Long.MIN_VALUE;
        this.currentTick = 0;
        this.currentActivePhase = 0;
        updateLightState();
        publishRailSignals();
        markDirtyAndUpdate();
    }

    public void stopCycle() {
        this.cycleActive = false;
        publishRailSignals();
        markDirtyAndUpdate();
    }

    private void verifyGroupIntegrity() {
        if (level == null || level.isClientSide() || groupPositions == null || groupPositions.isEmpty()) {
            return;
        }
        boolean missing = false;
        for (BlockPos pos : groupPositions) {
            if (pos.equals(worldPosition)) continue;
            if (!level.isLoaded(pos)) return;
            final BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof com.beigu.yunbeiuc.block.custom.traffic.TrafficLightsBlock) {
                continue;
            }
            if (state.isAir()) {
                missing = true;
                break;
            }
        }
        if (missing) {
            unloadGroup();
        }
    }

    public void unloadGroup() {
        if (groupId == null) return;

        stopCycle();
        finishOverride();

        if (level != null && !level .isClientSide()) {
            RailSignalRegistry.removeGroup(groupAnchor());
        }

        if (level != null && !level .isClientSide()) {
            for (BlockPos buttonPos : new ArrayList<>(groupButtons)) {
                if (!level.isLoaded(buttonPos)) continue;
                BlockEntity be = level.getBlockEntity(buttonPos);
                if (be instanceof CrosswalkButtonBlockEntity button) {
                    button.clearGroup();
                }
            }
        }

        if (level != null && !level .isClientSide() && groupPositions != null) {
            for (BlockPos pos : groupPositions) {
                if (pos.equals(this.worldPosition)) continue;
                BlockEntity be = level.getBlockEntity(pos);
                if (be instanceof TrafficLightsBlockEntity tl && tl != this) {
                    tl.finishOverride();
                    tl.groupId = null;
                    tl.groupPositions.clear();
                    tl.groupButtons.clear();
                    tl.groupType = GroupType.PHASE;
                    tl.markerId = "";
                    tl.buttonWaitSeconds = 0;
                    tl.phaseTimes = null;
                    tl.phaseCount = 0;
                    tl.phaseIndices.clear();
                    tl.railBindings.clear();
                    tl.directionType = DirectionType.STRAIGHT_CIRCLE;
                    tl.cycleStartGameTime = Long.MIN_VALUE;
                    tl.stopCycle();
                    tl.markGroupStateDirty();
                }
            }
        }

        groupId = null;
        groupPositions.clear();
        groupButtons.clear();
        groupType = GroupType.PHASE;
        markerId = "";
        buttonWaitSeconds = 0;
        phaseTimes = null;
        phaseCount = 0;
        phaseIndices.clear();
        railBindings.clear();
        directionType = DirectionType.STRAIGHT_CIRCLE;
        cycleStartGameTime = Long.MIN_VALUE;
        markGroupStateDirty();
    }

    public void setTimings(int phaseCount, int[] timings) {
        setTimings(phaseCount, timings, null);
    }

    public void setTimings(int phaseCount, int[] timings, int[] delays) {
        this.phaseTimes = timings;
        this.phaseDelays = delays;
        this.phaseCount = timings != null ? timings.length : 0;
        this.phaseIndices.clear();
        startCycle();
        markGroupStateDirty();
    }

    public int[] getPhaseDelays() {
        return phaseDelays;
    }

    public void setGroup(String groupId, List<BlockPos> positions) {
        setGroup(groupId, positions, GroupType.PHASE, new ArrayList<>());
    }

    public void setGroup(String groupId, List<BlockPos> positions, GroupType type, List<BlockPos> buttons) {
        if (type == GroupType.MARKER) {
            this.groupId = groupId;
            this.groupPositions = new ArrayList<>(positions);
            this.groupButtons = new ArrayList<>(buttons);
            this.groupType = GroupType.MARKER;
            this.phaseTimes = null;
            this.phaseDelays = null;
            this.phaseCount = 0;
            this.phaseIndices.clear();
            this.railBindings.clear();
            this.currentTick = 0;
            this.currentActivePhase = 0;
            this.cycleActive = false;
            this.cycleStartGameTime = Long.MIN_VALUE;
            this.phaseButtonTargetPhase = -1;
            this.phaseButtonTriggerGameTime = Long.MIN_VALUE;
            this.overrideMode = OVERRIDE_NONE;
            this.overrideStartGameTime = Long.MIN_VALUE;
            this.queuedGreenDelayTicks = 0;
            this.queuedGreenDurationTicks = 0;
            if (level != null && !level .isClientSide()) {
                RailSignalRegistry.removeGroup(groupAnchor());
            }
            markGroupStateDirty();
            return;
        }

        this.groupId = groupId;
        this.groupPositions = new ArrayList<>(positions);
        this.groupButtons = buttons == null ? new ArrayList<>() : new ArrayList<>(buttons);
        this.groupType = GroupType.PHASE;
        this.markerId = "";
        this.buttonWaitSeconds = 0;
        this.directionType = DirectionType.STRAIGHT_CIRCLE;
        this.phaseTimes = null;
        this.phaseDelays = null;
        this.phaseCount = 0;
        this.phaseIndices.clear();
        this.railBindings.clear();
        this.currentTick = 0;
        this.currentActivePhase = 0;
        this.cycleActive = false;
        this.cycleStartGameTime = Long.MIN_VALUE;
        if (level != null && !level .isClientSide()) {
            RailSignalRegistry.removeGroup(groupAnchor());
        }
        if (level != null && !level .isClientSide()) {
            BlockState state = getBlockState();
            if (state.hasProperty(TrafficLightsBlock.LIGHT_STATE)) {
                level.setBlock(worldPosition, state.setValue(TrafficLightsBlock.LIGHT_STATE, TrafficLightsBlock.LightState.RED), VersionServices.blocks().updateAll());
            }
        }
        markGroupStateDirty();
    }

    public boolean setStaticState(DirectionType direction, TrafficLightsBlock.LightState color,
                                   boolean showSeconds, int fixedSeconds, Player player) {
        if (isInGroup() && !isMarkerGroup()) {
            if (player != null && !level .isClientSide()) {
                ApiCompat.message(player, com.beigu.yunbeiuc.api.text.Text.literal("§c该红绿灯已加入相位组，无法单独设置静态状态！"), true);
            }
            return false;
        }
        if (isOverrideActive()) {
            if (player != null && !level .isClientSide()) {
                ApiCompat.message(player, com.beigu.yunbeiuc.api.text.Text.literal("§c该灯正在执行按钮覆盖，请稍后再设置静态状态！"), true);
            }
            return false;
        }
        this.directionType = direction;
        this.showSeconds = showSeconds;
        this.fixedSeconds = fixedSeconds;
        if (level != null && !level .isClientSide()) {
            BlockState state = getBlockState();
            if (state.hasProperty(TrafficLightsBlock.LIGHT_STATE)) {
                level.setBlock(worldPosition, state.setValue(TrafficLightsBlock.LIGHT_STATE, color), VersionServices.blocks().updateAll());
            }
        }
        markGroupStateDirty();
        return true;
    }

    public boolean hasTimings() {
        return phaseTimes != null && phaseCount > 0;
    }

    public boolean isInGroup() {
        return groupId != null;
    }

    public int getPhaseCount() {
        return phaseCount;
    }

    public int getActivePhase() {
        if (phaseTimes == null || phaseCount <= 0) return -1;
        refreshPhaseProgress();
        return currentActivePhase;
    }

    
    public int getCurrentPhaseTick() {
        if (phaseTimes == null || phaseCount <= 0) return 0;
        refreshPhaseProgress();
        return Math.max(0, currentTick);
    }

    
    public int getCurrentPhaseActiveTicks() {
        if (phaseTimes == null || phaseCount <= 0
                || currentActivePhase < 0 || currentActivePhase >= phaseCount) {
            return 0;
        }
        return Math.max(0, phaseTimes[currentActivePhase] * 20 - currentPhaseDelayTicks());
    }

    public boolean isCycleActive() {
        return cycleActive;
    }

    public TrafficLightsBlock.LightState getRailLightState(RailPhaseBinding binding) {
        if (binding == null || phaseTimes == null || phaseCount <= 0 || level == null) {
            return TrafficLightsBlock.LightState.RED;
        }
        refreshPhaseProgress();
        if (!cycleActive || currentActivePhase < 0 || currentActivePhase >= phaseCount) {
            return TrafficLightsBlock.LightState.RED;
        }

        if (!binding.isPhaseEnabled(currentActivePhase)) {
            return TrafficLightsBlock.LightState.RED;
        }

        final int totalTicks = phaseTimes[currentActivePhase] * 20;
        final int yellowStartTick = totalTicks - YELLOW_DURATION;
        final int flashStartTick = yellowStartTick - FLASH_DURATION;

        if (currentTick < flashStartTick) {
            return TrafficLightsBlock.LightState.GREEN;
        }
        if (currentTick < yellowStartTick) {
            final int flashPhase = (currentTick - flashStartTick) / FLASH_INTERVAL;
            return (flashPhase % 2 == 0)
                    ? TrafficLightsBlock.LightState.GRAY
                    : TrafficLightsBlock.LightState.GREEN;
        }
        return TrafficLightsBlock.LightState.YELLOW;
    }

    public List<Integer> getPhaseIndices() {
        return Collections.unmodifiableList(phaseIndices);
    }

    public int[] getWaitingAreaPatterns() {
        return waitingAreaPatterns.clone();
    }

    public int getWaitingAreaPattern(int phaseIndex) {
        if (phaseIndex < 0 || phaseIndex >= waitingAreaPatterns.length) {
            return -1;
        }
        int value = waitingAreaPatterns[phaseIndex];
        return value >= 0 && value <= 2 ? value : -1;
    }

    public void setWaitingAreaPatterns(int[] patterns) {
        this.waitingAreaPatterns = patterns == null ? new int[0] : patterns.clone();
        markDirtyAndUpdate();
    }

    public int[] getPhaseTimes() {
        return phaseTimes;
    }

    public String getGroupId() {
        return groupId;
    }

    public List<BlockPos> getGroupPositions() {
        return Collections.unmodifiableList(groupPositions);
    }

    public DirectionType getDirectionType() {
        return directionType;
    }

    public void setDirectionType(DirectionType directionType) {
        this.directionType = directionType;
        markGroupStateDirty();
    }

    public int getCountdownDisplayMode() {
        return countdownDisplayMode;
    }

    public void setCountdownDisplayMode(int mode) {
        this.countdownDisplayMode = mode;
        markGroupStateDirty();
    }

    public int getCountdownThreshold() {
        return countdownThreshold;
    }

    public void setCountdownThreshold(int threshold) {
        this.countdownThreshold = threshold;
        markGroupStateDirty();
    }

    public boolean isShowSeconds() {
        return showSeconds;
    }

    public void setShowSeconds(boolean showSeconds) {
        this.showSeconds = showSeconds;
        markGroupStateDirty();
    }

    public int getFixedSeconds() {
        return fixedSeconds;
    }

    public void setFixedSeconds(int fixedSeconds) {
        this.fixedSeconds = fixedSeconds;
        markGroupStateDirty();
    }

    public boolean isPulseCountdown() {
        return pulseCountdown;
    }

    public void setPulseCountdown(boolean pulseCountdown) {
        this.pulseCountdown = pulseCountdown;
        this.pulseStartGameTime = Long.MIN_VALUE;
        this.lastCountdownDisplay = -1;
        markGroupStateDirty();
    }

    public boolean isPavementSignal() {
        Block block = getBlockState().getBlock();
        return block == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_BLACK.get()
                || block == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_GRAY.get()
                || block == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_GREEN_TAIPEI.get()
                || block == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_INTEGRATION_GRAY.get()
                || block == MunicipalBlocks.TRAFFIC_LIGHTS_PAVEMENT_INTEGRATION_BLACK.get();
    }

    private void forceYellowFlashState() {
        BlockState state = getBlockState();
        if (state.hasProperty(TrafficLightsBlock.LIGHT_STATE)
                && state.getValue(TrafficLightsBlock.LIGHT_STATE) != TrafficLightsBlock.LightState.YELLOW) {
            level.setBlock(worldPosition,
                    state.setValue(TrafficLightsBlock.LIGHT_STATE, TrafficLightsBlock.LightState.YELLOW),
                    VersionServices.blocks().updateAll());
        }
    }

    public boolean isYellowFlashAlways() {
        return yellowFlashAlways;
    }

    public void setCountdownCondition(boolean fullDisplay, int redFrom, int greenFrom, int numberMode,
                                      boolean hidePatternOnGreen, boolean yellowFlashAlways,
                                      boolean blinkCountdownWithFlash, boolean showBusText) {
        this.countdownFullDisplay = fullDisplay;
        this.halfDisplayRedFrom = Math.max(0, Math.min(300, redFrom));
        this.halfDisplayGreenFrom = Math.max(0, Math.min(300, greenFrom));
        this.countdownNumberMode = Math.max(0, Math.min(2, numberMode));
        this.hidePatternOnGreen = hidePatternOnGreen;
        this.yellowFlashAlways = yellowFlashAlways;
        this.blinkCountdownWithFlash = blinkCountdownWithFlash;
        this.showBusText = showBusText;
        this.lastCountdownDisplay = -1;
        markGroupStateDirty();
    }

    public boolean isBlinkCountdownWithFlash() {
        return blinkCountdownWithFlash;
    }

    public boolean isShowBusText() {
        return showBusText;
    }

    public boolean isCountdownFullDisplay() {
        return countdownFullDisplay;
    }

    public int getHalfDisplayRedFrom() {
        return halfDisplayRedFrom;
    }

    public int getHalfDisplayGreenFrom() {
        return halfDisplayGreenFrom;
    }

    public int getCountdownNumberMode() {
        return countdownNumberMode;
    }

    public boolean isHidePatternOnGreen() {
        return hidePatternOnGreen;
    }

    
    public static void applyConditionsToAll(ServerLevel serverLevel, boolean pulseEnabled, boolean fullDisplay,
                                            int redFrom, int greenFrom, int numberMode, boolean hidePatternOnGreen,
                                            boolean yellowFlashAlways, boolean blinkCountdownWithFlash,
                                            boolean showBusText) {
        List<TrafficLightsBlockEntity> snapshot = new ArrayList<>(LOADED_LIGHTS);
        for (TrafficLightsBlockEntity light : snapshot) {
            if (light == null || light.isRemoved() || light.level != serverLevel) {
                continue;
            }
            light.applySharedConditions(pulseEnabled, fullDisplay, redFrom, greenFrom, numberMode,
                    hidePatternOnGreen, yellowFlashAlways, blinkCountdownWithFlash, showBusText);
        }
    }

    private void applySharedConditions(boolean pulseEnabled, boolean fullDisplay, int redFrom, int greenFrom,
                                       int numberMode, boolean hidePatternOnGreen, boolean yellowFlashAlways,
                                       boolean blinkCountdownWithFlash, boolean showBusText) {
        Block block = getBlockState().getBlock();
        boolean pavement = isPavementSignal();
        boolean countdownTimer = block == MunicipalBlocks.TRAFFIC_LIGHTS_COUNTDOWN_TIMER.get();
        boolean shanghai = block == MunicipalBlocks.TRAFFIC_LIGHTS_GRAY_SHANGHAI.get()
                || block == MunicipalBlocks.TRAFFIC_LIGHTS_BLACK_SHANGHAI.get();
        boolean taipei = block == MunicipalBlocks.TRAFFIC_LIGHTS_GREEN_TAIPEI.get();
        boolean yellowLight = block == MunicipalBlocks.TRAFFIC_LIGHTS_YELLOW_VERTICAL.get()
                || block == MunicipalBlocks.TRAFFIC_LIGHTS_YELLOW_HORIZONTAL.get();
        boolean hasCountdown = pavement || countdownTimer || shanghai || taipei;

        
        this.hidePatternOnGreen = hidePatternOnGreen;

        if (shanghai || taipei) {
            this.blinkCountdownWithFlash = blinkCountdownWithFlash;
        }

        if (yellowLight) {
            this.showBusText = showBusText;
        }

        
        if (!pavement && !countdownTimer) {
            this.yellowFlashAlways = yellowFlashAlways;
        }

        
        if (hasCountdown) {
            this.countdownNumberMode = Math.max(0, Math.min(2, numberMode));
        }
        
        if (hasCountdown && !pavement) {
            this.countdownFullDisplay = fullDisplay;
            this.halfDisplayRedFrom = Math.max(0, Math.min(300, redFrom));
            this.halfDisplayGreenFrom = Math.max(0, Math.min(300, greenFrom));
        }
        
        if (shanghai) {
            this.pulseCountdown = pulseEnabled;
            this.pulseStartGameTime = Long.MIN_VALUE;
        }

        this.lastCountdownDisplay = -1;
        markGroupStateDirty();
    }

    
    
    
    public String formatCountdown(int seconds) {
        int value = Math.max(0, seconds);
        if (countdownNumberMode == 2) {
            return Integer.toHexString(Math.min(value, 255)).toUpperCase();
        }
        if (countdownNumberMode == 1) {
            if (value < 100) {
                return String.valueOf(Math.min(value, 99));
            }
            int letterIndex = Math.min((value - 100) / 10, 25);
            char letter = (char) ('A' + letterIndex);
            return "" + letter + (value % 10);
        }
        return String.valueOf(Math.min(value, 99));
    }

    
    public static int parseCountdownInput(String text, int fallback) {
        if (text == null) {
            return fallback;
        }
        String value = text.trim().toUpperCase();
        if (value.isEmpty()) {
            return fallback;
        }
        if (value.length() == 2
                && value.charAt(0) >= 'A' && value.charAt(0) <= 'Z'
                && Character.isDigit(value.charAt(1))) {
            int parsed = 100 + (value.charAt(0) - 'A') * 10 + (value.charAt(1) - '0');
            return Math.max(0, Math.min(999, parsed));
        }
        try {
            return Math.max(0, Math.min(999, Integer.parseInt(value)));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public boolean shouldHideCountdown(int remaining, boolean isRed) {
        if (isPavementSignal()) {
            return !showSeconds;
        }
        
        if (yellowFlashAlways) {
            return true;
        }
        if (countdownFullDisplay) {
            return false;
        }
        int showFrom = isRed ? halfDisplayRedFrom : halfDisplayGreenFrom;
        return remaining > showFrom;
    }

    public boolean isCountdownPulseHidden() {
        if (!pulseCountdown || level == null || !level.isClientSide()) {
            return false;
        }
        Block block = getBlockState().getBlock();
        if (block != MunicipalBlocks.TRAFFIC_LIGHTS_GRAY_SHANGHAI.get()
                && block != MunicipalBlocks.TRAFFIC_LIGHTS_BLACK_SHANGHAI.get()) {
            return false;
        }
        if (!getBlockState().hasProperty(TrafficLightsBlock.LIGHT_STATE)) {
            return false;
        }
        long now = level.getGameTime();
        TrafficLightsBlock.LightState lightState = getBlockState().getValue(TrafficLightsBlock.LIGHT_STATE);
        int displayed;
        if (lightState == TrafficLightsBlock.LightState.GREEN) {
            displayed = getGreenRemainingSeconds();
        } else if (lightState == TrafficLightsBlock.LightState.RED) {
            displayed = getRedRemainingSeconds();
        } else {
            lastCountdownDisplay = -1;
            return false;
        }
        if (displayed != lastCountdownDisplay) {
            if (countdownFullDisplay) {
                
                if (lastCountdownDisplay < 0 && displayed >= 0) {
                    pulseStartGameTime = now;
                }
            } else {
                
                int trigger = lightState == TrafficLightsBlock.LightState.GREEN
                        ? halfDisplayGreenFrom : halfDisplayRedFrom;
                if (displayed == trigger) {
                    pulseStartGameTime = now;
                }
            }
            lastCountdownDisplay = displayed;
        }
        long elapsed = now - pulseStartGameTime;
        return pulseStartGameTime != Long.MIN_VALUE && elapsed >= 0L && elapsed < 5L;
    }

    @Override
    public void loadCompat(CompoundTag nbt) {
        super.loadCompat(nbt);
        if (nbt.contains("phaseIndices")) {
            int[] arr = NbtCompat.getIntArray(nbt, "phaseIndices");
            this.phaseIndices = new ArrayList<>();
            for (int v : arr) this.phaseIndices.add(v);
        } else if (nbt.contains("phaseIndex")) {
            int old = NbtCompat.getInt(nbt, "phaseIndex");
            this.phaseIndices = new ArrayList<>();
            if (old >= 0) this.phaseIndices.add(old);
        } else {
            this.phaseIndices = new ArrayList<>();
        }
        this.groupId = nbt.contains("groupId") ? NbtCompat.getString(nbt, "groupId") : null;
        this.groupType = GroupType.fromName(nbt.contains("groupType") ? NbtCompat.getString(nbt, "groupType") : "phase");
        this.markerId = normalizeMarker(NbtCompat.getString(nbt, "markerId"));
        this.buttonWaitSeconds = Math.max(0, Math.min(300, NbtCompat.getInt(nbt, "buttonWaitSeconds")));
        this.waitingAreaPatterns = nbt.contains("waitingAreaPatterns")
                ? NbtCompat.getIntArray(nbt, "waitingAreaPatterns")
                : new int[0];
        this.phaseCount = NbtCompat.getInt(nbt, "phaseCount");
        this.directionType = DirectionType.fromName(NbtCompat.getString(nbt, "directionType"));
        this.countdownDisplayMode = NbtCompat.getInt(nbt, "countdownDisplayMode");
        this.countdownThreshold = nbt.contains("countdownThreshold") ? NbtCompat.getInt(nbt, "countdownThreshold") : 15;
        this.showSeconds = NbtCompat.getBoolean(nbt, "showSeconds");
        this.fixedSeconds = nbt.contains("fixedSeconds") ? NbtCompat.getInt(nbt, "fixedSeconds") : 10;
        this.pulseCountdown = NbtCompat.getBoolean(nbt, "pulseCountdown");
        if (nbt.contains("countdownFullDisplay")) {
            this.countdownFullDisplay = NbtCompat.getBoolean(nbt, "countdownFullDisplay");
        } else {
            this.countdownFullDisplay = getBlockState().getBlock()
                    == MunicipalBlocks.TRAFFIC_LIGHTS_GREEN_TAIPEI.get();
        }
        this.halfDisplayRedFrom = nbt.contains("halfDisplayRedFrom") ? NbtCompat.getInt(nbt, "halfDisplayRedFrom") : 15;
        this.halfDisplayGreenFrom = nbt.contains("halfDisplayGreenFrom") ? NbtCompat.getInt(nbt, "halfDisplayGreenFrom") : 15;
        this.countdownNumberMode = nbt.contains("countdownNumberMode")
                ? NbtCompat.getInt(nbt, "countdownNumberMode")
                : (NbtCompat.getBoolean(nbt, "hexCountdown") ? 2 : 0);
        this.hidePatternOnGreen = NbtCompat.getBoolean(nbt, "hidePatternOnGreen");
        this.yellowFlashAlways = NbtCompat.getBoolean(nbt, "yellowFlashAlways");
        this.showBusText = nbt.contains("showBusText") ? NbtCompat.getBoolean(nbt, "showBusText") : true;
        this.blinkCountdownWithFlash = nbt.contains("blinkCountdownWithFlash")
                ? NbtCompat.getBoolean(nbt, "blinkCountdownWithFlash") : true;

        if (nbt.contains("phaseTimes")) {
            this.phaseTimes = NbtCompat.getIntArray(nbt, "phaseTimes");
            if (this.phaseTimes.length == 0) {
                this.phaseTimes = null;
            }
        }

        if (nbt.contains("phaseDelays")) {
            this.phaseDelays = NbtCompat.getIntArray(nbt, "phaseDelays");
            if (this.phaseDelays.length == 0) {
                this.phaseDelays = null;
            }
        }

        this.currentActivePhase = NbtCompat.getInt(nbt, "currentActivePhase");
        this.currentTick = NbtCompat.getInt(nbt, "currentTick");
        this.cycleActive = NbtCompat.getBoolean(nbt, "cycleActive");
        this.cycleStartGameTime = nbt.contains("cycleStartGameTime")
                ? NbtCompat.getLong(nbt, "cycleStartGameTime")
                : Long.MIN_VALUE;

        this.phaseButtonTargetPhase = NbtCompat.getInt(nbt, "phaseButtonTargetPhase");
        if (this.phaseButtonTargetPhase < 0) this.phaseButtonTargetPhase = -1;
        this.phaseButtonTriggerGameTime = nbt.contains("phaseButtonTriggerGameTime")
                ? NbtCompat.getLong(nbt, "phaseButtonTriggerGameTime")
                : Long.MIN_VALUE;

        this.overrideMode = NbtCompat.getInt(nbt, "overrideMode");
        this.overrideStartGameTime = nbt.contains("overrideStartGameTime")
                ? NbtCompat.getLong(nbt, "overrideStartGameTime")
                : Long.MIN_VALUE;
        this.overrideDelayTicks = Math.max(0, NbtCompat.getInt(nbt, "overrideDelayTicks"));
        this.overrideDurationTicks = Math.max(0, NbtCompat.getInt(nbt, "overrideDurationTicks"));
        this.queuedGreenDelayTicks = Math.max(0, NbtCompat.getInt(nbt, "queuedGreenDelayTicks"));
        this.queuedGreenDurationTicks = Math.max(0, NbtCompat.getInt(nbt, "queuedGreenDurationTicks"));
        try {
            this.overrideBackupState = TrafficLightsBlock.LightState.valueOf(
                    NbtCompat.getString(nbt, "overrideBackupState"));
        } catch (IllegalArgumentException ex) {
            this.overrideBackupState = TrafficLightsBlock.LightState.RED;
        }

        if (nbt.contains("groupPositions")) {
            CompoundTag positionsTag = NbtCompat.getCompound(nbt, "groupPositions");
            int size = NbtCompat.getInt(positionsTag, "size");
            groupPositions.clear();
            for (int i = 0; i < size; i++) {
                groupPositions.add(readPos(positionsTag, i));
            }
        }

        groupButtons = new ArrayList<>();
        if (nbt.contains("groupButtons")) {
            CompoundTag buttonsTag = NbtCompat.getCompound(nbt, "groupButtons");
            int size = NbtCompat.getInt(buttonsTag, "size");
            for (int i = 0; i < size; i++) {
                groupButtons.add(readPos(buttonsTag, i));
            }
        }

        railBindings = new ArrayList<>();
        if (nbt.contains("railBindings")) {
            CompoundTag bindingsTag = NbtCompat.getCompound(nbt, "railBindings");
            int size = NbtCompat.getInt(bindingsTag, "size");
            for (int i = 0; i < size; i++) {
                if (bindingsTag.contains("b" + i)) {
                    railBindings.add(RailPhaseBinding.fromNbt(NbtCompat.getCompound(bindingsTag, "b" + i)));
                }
            }
        }

        normalizePhaseData();

        if (level != null && level .isClientSide() && isInGroup() && !railBindings.isEmpty()) {
            ClientRailGroupIndex.register(level, groupAnchor());
        }
    }

    @Override
    protected void saveAdditionalCompat(CompoundTag nbt) {
        int[] indicesArray = new int[phaseIndices.size()];
        for (int i = 0; i < phaseIndices.size(); i++) indicesArray[i] = phaseIndices.get(i);
        nbt.putIntArray("phaseIndices", indicesArray);
        if (waitingAreaPatterns.length > 0) {
            nbt.putIntArray("waitingAreaPatterns", waitingAreaPatterns);
        }
        nbt.putString("directionType", this.directionType.getName());
        nbt.putInt("countdownDisplayMode", this.countdownDisplayMode);
        nbt.putInt("countdownThreshold", this.countdownThreshold);
        nbt.putBoolean("showSeconds", this.showSeconds);
        nbt.putInt("fixedSeconds", this.fixedSeconds);
        nbt.putBoolean("pulseCountdown", this.pulseCountdown);
        nbt.putBoolean("countdownFullDisplay", this.countdownFullDisplay);
        nbt.putInt("halfDisplayRedFrom", this.halfDisplayRedFrom);
        nbt.putInt("halfDisplayGreenFrom", this.halfDisplayGreenFrom);
        nbt.putInt("countdownNumberMode", this.countdownNumberMode);
        nbt.putBoolean("hidePatternOnGreen", this.hidePatternOnGreen);
        nbt.putBoolean("yellowFlashAlways", this.yellowFlashAlways);
        nbt.putBoolean("showBusText", this.showBusText);
        nbt.putBoolean("blinkCountdownWithFlash", this.blinkCountdownWithFlash);

        if (groupId != null) {
            nbt.putString("groupId", groupId);
        }

        nbt.putString("groupType", groupType.getName());
        if (markerId != null && !markerId.isEmpty()) {
            nbt.putString("markerId", markerId);
        }
        nbt.putInt("buttonWaitSeconds", buttonWaitSeconds);
        if (groupButtons != null && !groupButtons.isEmpty()) {
            CompoundTag buttonsTag = new CompoundTag();
            buttonsTag.putInt("size", groupButtons.size());
            for (int i = 0; i < groupButtons.size(); i++) {
                buttonsTag.put("pos" + i, writePos(groupButtons.get(i)));
            }
            nbt.put("groupButtons", buttonsTag);
        }

        nbt.putInt("phaseButtonTargetPhase", phaseButtonTargetPhase);
        if (phaseButtonTriggerGameTime != Long.MIN_VALUE) {
            nbt.putLong("phaseButtonTriggerGameTime", phaseButtonTriggerGameTime);
        }

        nbt.putInt("overrideMode", overrideMode);
        if (overrideStartGameTime != Long.MIN_VALUE) {
            nbt.putLong("overrideStartGameTime", overrideStartGameTime);
        }
        nbt.putInt("overrideDelayTicks", overrideDelayTicks);
        nbt.putInt("overrideDurationTicks", overrideDurationTicks);
        nbt.putInt("queuedGreenDelayTicks", queuedGreenDelayTicks);
        nbt.putInt("queuedGreenDurationTicks", queuedGreenDurationTicks);
        if (overrideMode != OVERRIDE_NONE) {
            nbt.putString("overrideBackupState", overrideBackupState.name());
        }

        nbt.putInt("phaseCount", phaseCount);

        if (phaseTimes != null) {
            nbt.putIntArray("phaseTimes", phaseTimes);
        }

        if (phaseDelays != null) {
            nbt.putIntArray("phaseDelays", phaseDelays);
        }

        nbt.putInt("currentActivePhase", currentActivePhase);
        nbt.putInt("currentTick", currentTick);
        nbt.putBoolean("cycleActive", cycleActive);
        if (cycleStartGameTime != Long.MIN_VALUE) {
            nbt.putLong("cycleStartGameTime", cycleStartGameTime);
        }

        if (groupPositions != null && !groupPositions.isEmpty()) {
            CompoundTag positionsTag = new CompoundTag();
            positionsTag.putInt("size", groupPositions.size());
            for (int i = 0; i < groupPositions.size(); i++) {
                positionsTag.put("pos" + i, writePos(groupPositions.get(i)));
            }
            nbt.put("groupPositions", positionsTag);
        }

        if (railBindings != null && !railBindings.isEmpty()) {
            CompoundTag bindingsTag = new CompoundTag();
            bindingsTag.putInt("size", railBindings.size());
            for (int i = 0; i < railBindings.size(); i++) {
                bindingsTag.put("b" + i, railBindings.get(i).toNbt());
            }
            nbt.put("railBindings", bindingsTag);
        }

        super.saveAdditionalCompat(nbt);
    }

    private static CompoundTag writePos(BlockPos pos) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("X", pos.getX());
        tag.putInt("Y", pos.getY());
        tag.putInt("Z", pos.getZ());
        return tag;
    }

    private static BlockPos readPos(CompoundTag positionsTag, int index) {
        Tag tag = positionsTag.get("pos" + index);
        if (tag instanceof IntArrayTag array) {
            int[] values = array.getAsIntArray();
            if (values.length >= 3) {
                return new BlockPos(values[0], values[1], values[2]);
            }
        }
        CompoundTag compound = NbtCompat.getCompound(positionsTag, "pos" + index);
        return new BlockPos(NbtCompat.getInt(compound, "X"), NbtCompat.getInt(compound, "Y"), NbtCompat.getInt(compound, "Z"));
    }

    @Nullable
    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return createUpdatePacket();
    }
    public void markDirtyAndUpdate() {
        setChanged();
        if (level != null && !level .isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), VersionServices.blocks().updateAll());
            pushUpdateToNearbyPlayers();
        }
    }

    private void pushUpdateToNearbyPlayers() {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (!serverLevel.isLoaded(worldPosition)) return;
        for (ServerPlayer player : serverLevel.players()) {
            if (player.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
                    worldPosition.getZ() + 0.5) > 96 * 96) {
                continue;
            }
            VersionServices.blocks().sendBlockEntityUpdate(player, serverLevel, worldPosition,
                    createUpdatePacket());
        }
    }

    public void markGroupStateDirty() {
        markDirtyAndUpdate();
    }

    public boolean isMarkerGroup() {
        return groupType == GroupType.MARKER && groupId != null;
    }

    public GroupType getGroupType() {
        return groupType;
    }

    public String getMarkerId() {
        return markerId == null ? "" : markerId;
    }

    public int getButtonWaitSeconds() {
        return buttonWaitSeconds;
    }

    public List<BlockPos> getGroupButtons() {
        return Collections.unmodifiableList(groupButtons);
    }

    public boolean isOverrideActive() {
        return overrideMode != OVERRIDE_NONE;
    }

    public void setGroupType(GroupType type) {
        GroupType target = type == null ? GroupType.PHASE : type;
        if (this.groupType == target) return;
        this.groupType = target;
        if (target == GroupType.MARKER) {
            finishOverride();
            phaseButtonTargetPhase = -1;
            phaseButtonTriggerGameTime = Long.MIN_VALUE;
            cycleActive = false;
            phaseTimes = null;
            phaseDelays = null;
            phaseCount = 0;
            phaseIndices.clear();
            railBindings.clear();
            if (level != null && !level .isClientSide()) {
                RailSignalRegistry.removeGroup(groupAnchor());
            }
        }
        if (level != null && !level .isClientSide() && worldPosition.equals(groupAnchor())) {
            broadcastGroupConfig();
        }
        markGroupStateDirty();
    }

    public void setButtonWaitSeconds(int seconds) {
        this.buttonWaitSeconds = Math.max(0, Math.min(300, seconds));
        if (level != null && !level .isClientSide() && worldPosition.equals(groupAnchor())) {
            broadcastGroupConfig();
        }
        markGroupStateDirty();
    }

    public static String normalizeMarker(String raw) {
        if (raw == null) return "";
        String cleaned = raw.trim().replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT);
        return cleaned.length() > MAX_MARKER_LENGTH ? cleaned.substring(0, MAX_MARKER_LENGTH) : cleaned;
    }

    public boolean setMarkerId(String id, Player player) {
        String cleaned = normalizeMarker(id);
        if (cleaned.isEmpty()) {
            if (player != null && level != null && !level .isClientSide()) {
                ApiCompat.message(player, com.beigu.yunbeiuc.api.text.Text.literal("§c标识不能为空，只能使用字母和数字！"), true);
            }
            return false;
        }
        if (isInGroup() && markerExistsInGroup(cleaned, worldPosition)) {
            if (player != null && level != null && !level .isClientSide()) {
                ApiCompat.message(player, com.beigu.yunbeiuc.api.text.Text.literal("§c标识 §6" + cleaned + " §c已被本组其他红绿灯使用！"), true);
            }
            return false;
        }
        this.markerId = cleaned;
        markGroupStateDirty();
        return true;
    }

    public void removeButtonBinding(BlockPos buttonPos) {
        if (groupButtons.remove(buttonPos)) {
            if (level != null && !level .isClientSide() && worldPosition.equals(groupAnchor())) {
                broadcastGroupConfig();
            }
            markGroupStateDirty();
        }
    }

    private boolean markerExistsInGroup(String candidate, BlockPos exclude) {
        if (level == null || candidate == null || candidate.isEmpty()) return false;
        for (BlockPos pos : groupPositions) {
            if (pos.equals(exclude)) continue;
            if (!level.isLoaded(pos)) continue;
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof TrafficLightsBlockEntity tl && candidate.equalsIgnoreCase(tl.markerId)) {
                return true;
            }
        }
        return false;
    }

    private void broadcastGroupConfig() {
        if (level == null || level .isClientSide() || groupPositions.isEmpty()) return;
        if (!worldPosition.equals(groupAnchor())) return;
        for (BlockPos pos : groupPositions) {
            if (pos.equals(worldPosition)) {
                markGroupStateDirty();
                continue;
            }
            if (!level.isLoaded(pos)) continue;
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof TrafficLightsBlockEntity tl) {
                tl.groupType = this.groupType;
                tl.buttonWaitSeconds = this.buttonWaitSeconds;
                tl.groupButtons = new ArrayList<>(this.groupButtons);
                if (this.groupType == GroupType.MARKER) {
                    tl.cycleActive = false;
                    tl.phaseTimes = null;
                    tl.phaseDelays = null;
                    tl.phaseCount = 0;
                    tl.phaseIndices.clear();
                    tl.railBindings.clear();
                    tl.cycleStartGameTime = Long.MIN_VALUE;
                }
                tl.markGroupStateDirty();
            }
        }
    }

    private void syncMarkerGroupConfig() {
        if (level == null || level .isClientSide() || !isMarkerGroup()) return;
        for (BlockPos pos : groupPositions) {
            if (pos.equals(worldPosition)) continue;
            if (!level.isLoaded(pos)) continue;
            BlockEntity be = level.getBlockEntity(pos);
            if (!(be instanceof TrafficLightsBlockEntity tl)) continue;
            boolean changed = false;
            if (tl.groupType != this.groupType) {
                tl.groupType = this.groupType;
                if (this.groupType == GroupType.MARKER) {
                    tl.cycleActive = false;
                    tl.phaseTimes = null;
                    tl.phaseDelays = null;
                    tl.phaseCount = 0;
                    tl.phaseIndices.clear();
                    tl.railBindings.clear();
                    tl.cycleStartGameTime = Long.MIN_VALUE;
                }
                changed = true;
            }
            if (tl.buttonWaitSeconds != this.buttonWaitSeconds) {
                tl.buttonWaitSeconds = this.buttonWaitSeconds;
                changed = true;
            }
            if (!tl.groupButtons.equals(this.groupButtons)) {
                tl.groupButtons = new ArrayList<>(this.groupButtons);
                changed = true;
            }
            if (changed) {
                tl.markGroupStateDirty();
            }
        }
    }

    public boolean supportsYellow() {
        return !isPavementSignal();
    }

    public boolean schedulePhaseJump(int phaseIndex, int waitSeconds) {
        if (level == null || level .isClientSide()) return false;
        if (phaseTimes == null || phaseCount <= 0) return false;
        if (phaseIndex < 0 || phaseIndex >= phaseCount) return false;
        this.phaseButtonTargetPhase = phaseIndex;
        this.phaseButtonTriggerGameTime = level.getGameTime()
                + Math.max(0, Math.min(300, waitSeconds)) * 20L;
        markDirtyAndUpdate();
        return true;
    }

    private void jumpToPhase(int phaseIndex) {
        if (phaseTimes == null || phaseCount <= 0 || level == null) return;
        if (phaseIndex < 0 || phaseIndex >= phaseCount) phaseIndex = 0;
        long offset = 0L;
        for (int i = 0; i < phaseIndex; i++) {
            offset += (long) Math.max(1, phaseTimes[i]) * 20L;
        }
        cycleActive = true;
        cycleStartGameTime = level.getGameTime() - offset;
        currentActivePhase = phaseIndex;
        currentTick = 0;
        publishRailSignals();
    }

    public void scheduleCrosswalkOverride(int mode, int delayTicks, int durationTicks) {
        if (mode != OVERRIDE_TO_RED && mode != OVERRIDE_TO_GREEN) return;
        if (level == null || level .isClientSide()) return;
        if (mode == OVERRIDE_TO_GREEN && overrideMode == OVERRIDE_TO_RED) {
            // 先排队，等红灯开始时的黄灯走完再变绿；不需要等整段红灯，末尾也不再加黄灯。
            queuedGreenDelayTicks = Math.max(0, delayTicks);
            queuedGreenDurationTicks = Math.max(20, durationTicks);
            markDirtyAndUpdate();
            return;
        }
        if (mode == OVERRIDE_TO_RED) {
            queuedGreenDelayTicks = 0;
            queuedGreenDurationTicks = 0;
        }
        if (overrideMode == OVERRIDE_NONE) {
            BlockState state = getBlockState();
            if (state.hasProperty(TrafficLightsBlock.LIGHT_STATE)) {
                overrideBackupState = state.getValue(TrafficLightsBlock.LIGHT_STATE);
            }
        }
        overrideMode = mode;
        overrideStartGameTime = level.getGameTime();
        overrideDelayTicks = Math.max(0, delayTicks);
        overrideDurationTicks = Math.max(20, durationTicks);
        applyOverrideState(overrideBackupState);
        markDirtyAndUpdate();
    }

    public void tickCrosswalkOverride() {
        if (overrideMode == OVERRIDE_NONE || level == null || level .isClientSide()) return;
        long elapsed = level.getGameTime() - overrideStartGameTime;
        if (elapsed < 0L) elapsed = 0L;
        int e2 = (int) Math.min(Integer.MAX_VALUE, elapsed) - overrideDelayTicks;

        TrafficLightsBlock.LightState state;
        if (e2 < 0) {
            state = overrideBackupState;
        } else if (overrideMode == OVERRIDE_TO_RED) {
            int yellowEnd = Math.min(OVERRIDE_BUFFER_TICKS, overrideDurationTicks);
            int totalEnd = overrideDurationTicks;
            if (e2 < yellowEnd) {
                state = supportsYellow()
                        ? TrafficLightsBlock.LightState.YELLOW : TrafficLightsBlock.LightState.RED;
            } else if (queuedGreenDurationTicks > 0) {
                // 排队绿灯只等开始的黄灯走完，之后直接开始绿灯。
                startQueuedGreen();
                return;
            } else if (e2 < totalEnd) {
                state = TrafficLightsBlock.LightState.RED;
            } else {
                // 红灯结束直接恢复原状态（红切绿不再插入黄灯）。
                finishOverride();
                return;
            }
        } else {
            // 先保持原本颜色 3 秒，再绿灯，最后 3 秒黄灯（无黄则红）。
            int leadEnd = Math.min(OVERRIDE_BUFFER_TICKS, overrideDurationTicks);
            int tail = Math.min(OVERRIDE_BUFFER_TICKS,
                    Math.max(0, overrideDurationTicks - leadEnd));
            int greenEnd = overrideDurationTicks - tail;
            if (e2 < leadEnd) {
                state = overrideBackupState;
            } else if (e2 < greenEnd) {
                state = TrafficLightsBlock.LightState.GREEN;
            } else if (e2 < overrideDurationTicks) {
                state = supportsYellow()
                        ? TrafficLightsBlock.LightState.YELLOW : TrafficLightsBlock.LightState.RED;
            } else {
                finishOverride();
                return;
            }
        }
        applyOverrideState(state);
    }

    private void applyOverrideState(TrafficLightsBlock.LightState state) {
        BlockState current = getBlockState();
        if (!current.hasProperty(TrafficLightsBlock.LIGHT_STATE)) return;
        if (current.getValue(TrafficLightsBlock.LIGHT_STATE) == state) return;
        level.setBlock(worldPosition, current.setValue(TrafficLightsBlock.LIGHT_STATE, state),
                VersionServices.blocks().updateAll());
    }

    private void finishOverride() {
        if (overrideMode == OVERRIDE_NONE) return;
        if (level != null && !level .isClientSide()) {
            applyOverrideState(overrideBackupState);
        }
        overrideMode = OVERRIDE_NONE;
        overrideStartGameTime = Long.MIN_VALUE;
        overrideDelayTicks = 0;
        overrideDurationTicks = 0;
        queuedGreenDelayTicks = 0;
        queuedGreenDurationTicks = 0;
        markDirtyAndUpdate();
    }

    private void startQueuedGreen() {
        if (level == null || level .isClientSide()) return;
        overrideMode = OVERRIDE_TO_GREEN;
        overrideStartGameTime = level.getGameTime();
        overrideDelayTicks = Math.max(0, queuedGreenDelayTicks);
        overrideDurationTicks = Math.max(20, queuedGreenDurationTicks);
        queuedGreenDelayTicks = 0;
        queuedGreenDurationTicks = 0;
        applyOverrideState(overrideBackupState);
        markDirtyAndUpdate();
    }

    private LightTimingInfo buildOverrideTimingInfo() {
        if (level == null || overrideMode == OVERRIDE_NONE) {
            return new LightTimingInfo("无", -1, -1, -1, -1);
        }
        long elapsed = level.getGameTime() - overrideStartGameTime;
        if (elapsed < 0L) elapsed = 0L;
        int e2 = (int) Math.min(Integer.MAX_VALUE, elapsed) - overrideDelayTicks;
        String color = "等待";
        int remaining;
        if (e2 < 0) {
            remaining = (int) ((-e2 + 19L) / 20L);
        } else if (overrideMode == OVERRIDE_TO_RED) {
            int yellowEnd = Math.min(OVERRIDE_BUFFER_TICKS, overrideDurationTicks);
            int totalEnd = overrideDurationTicks;
            if (e2 < yellowEnd) {
                color = supportsYellow() ? "黄灯" : "红灯";
                remaining = (yellowEnd - e2 + 19) / 20;
            } else if (e2 < totalEnd) {
                color = "红灯";
                remaining = (totalEnd - e2 + 19) / 20;
            } else {
                color = "无";
                remaining = -1;
            }
        } else {
            int leadEnd = Math.min(OVERRIDE_BUFFER_TICKS, overrideDurationTicks);
            int tail = Math.min(OVERRIDE_BUFFER_TICKS,
                    Math.max(0, overrideDurationTicks - leadEnd));
            int greenEnd = overrideDurationTicks - tail;
            if (e2 < leadEnd) {
                color = switch (overrideBackupState) {
                    case GREEN -> "绿灯";
                    case YELLOW -> "黄灯";
                    default -> "红灯";
                };
                remaining = (leadEnd - e2 + 19) / 20;
            } else if (e2 < greenEnd) {
                color = "绿灯";
                remaining = (greenEnd - e2 + 19) / 20;
            } else if (e2 < overrideDurationTicks) {
                color = supportsYellow() ? "黄灯" : "红灯";
                remaining = (overrideDurationTicks - e2 + 19) / 20;
            } else {
                color = "无";
                remaining = -1;
            }
        }
        return new LightTimingInfo(color, remaining, -1, -1, -1);
    }

    public enum GroupType {
        PHASE("phase"),
        MARKER("marker");

        private final String name;

        GroupType(String name) {
            this.name = name;
        }

        public String getName() {
            return name;
        }

        public static GroupType fromName(String name) {
            for (GroupType type : values()) {
                if (type.name.equals(name)) {
                    return type;
                }
            }
            return PHASE;
        }
    }

    public enum DirectionType {
        STRAIGHT_CIRCLE("straight"),
        STRAIGHT_ARROW("straight_arrow"),
        LEFT_TURN("left_turn"),
        RIGHT_TURN("right_turn"),
        TURN_AROUND("turn_around"),
        NON_MOTOR_VEHICLES("non_motor_vehicles"),
        NON_MOTOR_VEHICLES_LEFT_TURN("non_motor_vehicles_left_turn"),
        NON_MOTOR_VEHICLES_RIGHT_TURN("non_motor_vehicles_right_turn"),
        LANE_BOTTOM("lane_bottom"),
        LANE_BOTTOM_LEFT("lane_bottom_left"),
        LANE_BOTTOM_RIGHT("lane_bottom_right"),
        LANE_CLOSE("lane_close"),
        COLOR_FLASH("color_flash"),
        SLOW_FLASH("slow_flash");

        private final String name;

        DirectionType(String name) {
            this.name = name;
        }

        public String getName() {
            return name;
        }

        public static DirectionType fromName(String name) {
            for (DirectionType type : values()) {
                if (type.name.equals(name)) {
                    return type;
                }
            }
            return STRAIGHT_CIRCLE;
        }
    }

    public static class LightTimingInfo {
        private final String activeColor;
        private final int activeRemaining;
        private final int redRemaining;
        private final int yellowRemaining;
        private final int greenRemaining;

        public LightTimingInfo(String activeColor, int activeRemaining,
                               int redRemaining, int yellowRemaining, int greenRemaining) {
            this.activeColor = activeColor;
            this.activeRemaining = activeRemaining;
            this.redRemaining = redRemaining;
            this.yellowRemaining = yellowRemaining;
            this.greenRemaining = greenRemaining;
        }

        public String getActiveColor() { return activeColor; }
        public int getActiveRemaining() { return activeRemaining; }
        public int getRedRemaining() { return redRemaining; }
        public int getYellowRemaining() { return yellowRemaining; }
        public int getGreenRemaining() { return greenRemaining; }
    }
}
