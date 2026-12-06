package com.beigu.yunbeiuc.entity;

import com.beigu.yunbeiuc.api.ApiCompat;
import com.beigu.yunbeiuc.api.mapper.BlockEntityMapper;
import com.beigu.yunbeiuc.api.mapper.VersionServices;
import com.beigu.yunbeiuc.api.nbt.NbtCompat;
import com.beigu.yunbeiuc.block.custom.traffic.CrosswalkButtonBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class CrosswalkButtonBlockEntity extends BlockEntityMapper {
    public static final int PRESS_VISIBLE_TICKS = 10;
    public static final int MAX_TARGETS = 6;

    public enum ButtonAction {
        RED("red"),
        GREEN("green");

        private final String name;

        ButtonAction(String name) {
            this.name = name;
        }

        public String getName() {
            return name;
        }

        public static ButtonAction fromName(String name) {
            for (ButtonAction action : values()) {
                if (action.name.equals(name)) {
                    return action;
                }
            }
            return RED;
        }
    }

    public static final class Target {
        private final String marker;
        private final ButtonAction action;
        private final int durationSeconds;

        public Target(String marker, ButtonAction action, int durationSeconds) {
            this.marker = normalizeMarker(marker);
            this.action = action == null ? ButtonAction.RED : action;
            this.durationSeconds = Math.max(1, Math.min(300, durationSeconds));
        }

        public String getMarker() {
            return marker;
        }

        public ButtonAction getAction() {
            return action;
        }

        public int getDurationSeconds() {
            return durationSeconds;
        }
    }

    private String groupId = null;
    private List<BlockPos> groupPositions = new ArrayList<>();
    private final List<Target> targets = new ArrayList<>();
    private int targetPhase = 1;
    private int waitSeconds = 0;
    private long pressedAtGameTime = Long.MIN_VALUE;

    public CrosswalkButtonBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CROSSWALK_BUTTON_BLOCK_ENTITY.get(), pos, state);
    }

    public void tick() {
        if (level == null || level.isClientSide()) return;
        BlockState state = getBlockState();
        if (!state.hasProperty(CrosswalkButtonBlock.PRESSED) || !state.getValue(CrosswalkButtonBlock.PRESSED)) {
            return;
        }
        long now = level.getGameTime();
        if (pressedAtGameTime == Long.MIN_VALUE || now - pressedAtGameTime >= PRESS_VISIBLE_TICKS) {
            level.setBlock(worldPosition, state.setValue(CrosswalkButtonBlock.PRESSED, false),
                    VersionServices.blocks().updateAll());
            markDirtyAndUpdate();
        }
    }

    public boolean press(Player player) {
        if (level == null || level.isClientSide()) return false;
        long now = level.getGameTime();
        BlockState state = getBlockState();
        boolean pressed = state.hasProperty(CrosswalkButtonBlock.PRESSED)
                && state.getValue(CrosswalkButtonBlock.PRESSED);
        if (pressed && pressedAtGameTime != Long.MIN_VALUE && now - pressedAtGameTime < PRESS_VISIBLE_TICKS) {
            return true;
        }

        if (groupId == null) {
            // 未配置的行人按钮按普通按钮处理：只播放按下动画，不提示
            pressButton(state, pressed, now);
            return true;
        }

        BlockPos anchorPos = groupPositions.isEmpty() ? null : groupPositions.get(0);
        TrafficLightsBlockEntity anchor = null;
        Map<String, TrafficLightsBlockEntity> markers = new HashMap<>();
        for (BlockPos pos : groupPositions) {
            if (!level.isLoaded(pos)) {
                clearGroup();
                message(player, "§c标识符组已失效，请重新用链接魔杖成组！");
                return false;
            }
            BlockEntity be = level.getBlockEntity(pos);
            if (!(be instanceof TrafficLightsBlockEntity tl)) {
                clearGroup();
                message(player, "§c标识符组已失效，请重新用链接魔杖成组！");
                return false;
            }
            if (pos.equals(anchorPos)) {
                anchor = tl;
            }
            if (tl.isMarkerGroup() && !tl.getMarkerId().isEmpty()) {
                markers.put(tl.getMarkerId().toUpperCase(Locale.ROOT), tl);
            }
        }

        if (anchor == null) {
            clearGroup();
            message(player, "§c标识符组已失效，请重新用链接魔杖成组！");
            return false;
        }

        String successMessage;
        if (anchor.isMarkerGroup()) {
            if (targets.isEmpty()) {
                // 尚未配置目标时也按普通按钮处理，不弹下方提示
                pressButton(state, pressed, now);
                return true;
            }
            List<String> applied = new ArrayList<>();
            List<String> missing = new ArrayList<>();
            for (Target target : targets) {
                TrafficLightsBlockEntity light = markers.get(target.getMarker());
                if (light == null) {
                    missing.add(target.getMarker());
                    continue;
                }
                int wait = light.getButtonWaitSeconds();
                int mode = target.getAction() == ButtonAction.RED ? 1 : 2;
                light.scheduleCrosswalkOverride(mode, wait * 20, target.getDurationSeconds() * 20);
                applied.add(target.getMarker());
            }
            if (applied.isEmpty()) {
                message(player, "§c本组没有配置目标标识的红绿灯！");
                return false;
            }
            successMessage = null;
            if (!missing.isEmpty()) {
                message(player, "§c未找到标识：" + String.join("§7、§6", missing));
            }
        } else {
            int phaseCount = anchor.getPhaseCount();
            if (phaseCount <= 0) {
                message(player, "§c该固定相位组尚未设置时间表！");
                return false;
            }
            if (targetPhase < 1 || targetPhase > phaseCount) {
                message(player, "§c目标相位必须在 §61~" + phaseCount + " §c之间！");
                return false;
            }
            if (!anchor.schedulePhaseJump(targetPhase - 1, waitSeconds)) {
                message(player, "§c该固定相位组尚未设置时间表！");
                return false;
            }
            successMessage = "§a已触发切换到相位 §6" + targetPhase
                    + " §a，等待 §6" + waitSeconds + " §a秒";
        }

        pressButton(state, pressed, now);
        if (successMessage != null) {
            message(player, successMessage);
        }
        return true;
    }

    private void pressButton(BlockState state, boolean pressed, long now) {
        if (state.hasProperty(CrosswalkButtonBlock.PRESSED) && !pressed) {
            level.setBlock(worldPosition, state.setValue(CrosswalkButtonBlock.PRESSED, true),
                    VersionServices.blocks().updateAll());
        }
        pressedAtGameTime = now;
        markDirtyAndUpdate();
        level.playSound(null, worldPosition, SoundEvents.METAL_PRESSURE_PLATE_CLICK_ON,
                SoundSource.BLOCKS, 1.0F, 1.0F);
        if (level instanceof ServerLevel serverLevel) {
            VersionServices.blocks().scheduleBlockTick(serverLevel, worldPosition,
                    getBlockState().getBlock(), 1);
        }
    }

    public void bindGroup(String groupId, List<BlockPos> lights) {
        this.groupId = groupId;
        this.groupPositions = lights == null ? new ArrayList<>() : new ArrayList<>(lights);
        markDirtyAndUpdate();
    }

    public void clearGroup() {
        this.groupId = null;
        this.groupPositions.clear();
        markDirtyAndUpdate();
    }

    public void onBrokenByPlayer(Player player) {
        if (level == null || level.isClientSide() || groupPositions.isEmpty()) return;
        BlockPos anchorPos = groupPositions.get(0);
        if (!level.isLoaded(anchorPos)) return;
        BlockEntity be = level.getBlockEntity(anchorPos);
        if (be instanceof TrafficLightsBlockEntity tl) {
            tl.removeButtonBinding(worldPosition);
        }
    }

    public String getGroupId() {
        return groupId;
    }

    public boolean isInGroup() {
        return groupId != null;
    }

    public List<BlockPos> getGroupPositions() {
        return Collections.unmodifiableList(groupPositions);
    }

    public List<Target> getTargets() {
        return Collections.unmodifiableList(targets);
    }

    public void setTargets(List<Target> newTargets) {
        targets.clear();
        if (newTargets != null) {
            Set<String> seen = new HashSet<>();
            for (Target target : newTargets) {
                if (target == null || target.getMarker().isEmpty()) continue;
                if (!seen.add(target.getMarker())) continue;
                targets.add(target);
                if (targets.size() >= MAX_TARGETS) break;
            }
        }
        markDirtyAndUpdate();
    }

    public int getTargetPhase() {
        return targetPhase;
    }

    public void setTargetPhase(int targetPhase) {
        this.targetPhase = Math.max(1, Math.min(999, targetPhase));
        markDirtyAndUpdate();
    }

    public int getWaitSeconds() {
        return waitSeconds;
    }

    public void setWaitSeconds(int waitSeconds) {
        this.waitSeconds = Math.max(0, Math.min(300, waitSeconds));
        markDirtyAndUpdate();
    }

    private static String normalizeMarker(String raw) {
        if (raw == null) return "";
        String cleaned = raw.trim().replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT);
        return cleaned.length() > 8 ? cleaned.substring(0, 8) : cleaned;
    }

    private void message(Player player, String text) {
        if (player != null && level != null && !level.isClientSide()) {
            ApiCompat.message(player, com.beigu.yunbeiuc.api.text.Text.literal(text), true);
        }
    }

    public void markDirtyAndUpdate() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(),
                    VersionServices.blocks().updateAll());
        }
    }

    @Nullable
    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return createUpdatePacket();
    }

    @Override
    public void loadCompat(CompoundTag nbt) {
        super.loadCompat(nbt);
        this.groupId = nbt.contains("groupId") ? NbtCompat.getString(nbt, "groupId") : null;
        this.targetPhase = Math.max(1, Math.min(999, NbtCompat.getInt(nbt, "targetPhase")));
        this.waitSeconds = Math.max(0, Math.min(300, NbtCompat.getInt(nbt, "waitSeconds")));
        this.pressedAtGameTime = nbt.contains("pressedAtGameTime")
                ? NbtCompat.getLong(nbt, "pressedAtGameTime") : Long.MIN_VALUE;

        groupPositions = new ArrayList<>();
        if (nbt.contains("groupPositions")) {
            CompoundTag tag = NbtCompat.getCompound(nbt, "groupPositions");
            int size = NbtCompat.getInt(tag, "size");
            for (int i = 0; i < size; i++) {
                groupPositions.add(readPos(tag, i));
            }
        }

        targets.clear();
        if (nbt.contains("targets")) {
            CompoundTag tag = NbtCompat.getCompound(nbt, "targets");
            int size = Math.min(MAX_TARGETS, NbtCompat.getInt(tag, "size"));
            for (int i = 0; i < size; i++) {
                CompoundTag entry = NbtCompat.getCompound(tag, "t" + i);
                targets.add(new Target(NbtCompat.getString(entry, "marker"),
                        ButtonAction.fromName(NbtCompat.getString(entry, "action")),
                        NbtCompat.getInt(entry, "duration")));
            }
        } else if (nbt.contains("targetMarker")) {
            targets.add(new Target(NbtCompat.getString(nbt, "targetMarker"),
                    ButtonAction.fromName(NbtCompat.getString(nbt, "buttonAction")),
                    NbtCompat.getInt(nbt, "durationSeconds")));
        }
    }

    @Override
    protected void saveAdditionalCompat(CompoundTag nbt) {
        if (groupId != null) {
            nbt.putString("groupId", groupId);
        }
        nbt.putInt("targetPhase", targetPhase);
        nbt.putInt("waitSeconds", waitSeconds);
        if (pressedAtGameTime != Long.MIN_VALUE) {
            nbt.putLong("pressedAtGameTime", pressedAtGameTime);
        }
        if (!groupPositions.isEmpty()) {
            CompoundTag tag = new CompoundTag();
            tag.putInt("size", groupPositions.size());
            for (int i = 0; i < groupPositions.size(); i++) {
                tag.put("pos" + i, writePos(groupPositions.get(i)));
            }
            nbt.put("groupPositions", tag);
        }
        if (!targets.isEmpty()) {
            CompoundTag tag = new CompoundTag();
            tag.putInt("size", targets.size());
            for (int i = 0; i < targets.size(); i++) {
                Target target = targets.get(i);
                CompoundTag entry = new CompoundTag();
                entry.putString("marker", target.getMarker());
                entry.putString("action", target.getAction().getName());
                entry.putInt("duration", target.getDurationSeconds());
                tag.put("t" + i, entry);
            }
            nbt.put("targets", tag);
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

    private static BlockPos readPos(CompoundTag tag, int index) {
        CompoundTag compound = NbtCompat.getCompound(tag, "pos" + index);
        return new BlockPos(NbtCompat.getInt(compound, "X"),
                NbtCompat.getInt(compound, "Y"), NbtCompat.getInt(compound, "Z"));
    }
}
