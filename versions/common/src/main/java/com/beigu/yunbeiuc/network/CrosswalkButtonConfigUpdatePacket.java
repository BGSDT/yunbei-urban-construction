package com.beigu.yunbeiuc.network;

import com.beigu.yunbeiuc.api.ApiCompat;
import com.beigu.yunbeiuc.entity.CrosswalkButtonBlockEntity;
import com.beigu.yunbeiuc.entity.CrosswalkButtonBlockEntity.ButtonAction;
import com.beigu.yunbeiuc.entity.CrosswalkButtonBlockEntity.Target;
import com.beigu.yunbeiuc.entity.TrafficLightsBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class CrosswalkButtonConfigUpdatePacket {
    private final BlockPos pos;
    private final List<Target> targets;
    private final int targetPhase;
    private final int waitSeconds;

    public CrosswalkButtonConfigUpdatePacket(BlockPos pos, List<Target> targets,
                                             int targetPhase, int waitSeconds) {
        this.pos = pos;
        this.targets = targets == null ? new ArrayList<>() : new ArrayList<>(targets);
        this.targetPhase = targetPhase;
        this.waitSeconds = waitSeconds;
    }

    public CrosswalkButtonConfigUpdatePacket(FriendlyByteBuf buf) {
        this.pos = buf.readBlockPos();
        int count = buf.readVarInt();
        this.targets = new ArrayList<>();
        if (count >= 0 && count <= CrosswalkButtonBlockEntity.MAX_TARGETS) {
            for (int i = 0; i < count; i++) {
                String marker = buf.readUtf();
                String action = buf.readUtf();
                int duration = buf.readVarInt();
                targets.add(new Target(marker, ButtonAction.fromName(action), duration));
            }
        }
        this.targetPhase = buf.readVarInt();
        this.waitSeconds = buf.readVarInt();
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        buf.writeVarInt(targets.size());
        for (Target target : targets) {
            buf.writeUtf(target.getMarker());
            buf.writeUtf(target.getAction().getName());
            buf.writeVarInt(target.getDurationSeconds());
        }
        buf.writeVarInt(targetPhase);
        buf.writeVarInt(waitSeconds);
    }

    public void apply(ServerPlayer player) {
        Level world = ApiCompat.level(player);
        if (world == null) return;
        if (player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 64.0) {
            return;
        }
        if (!(world.getBlockEntity(pos) instanceof CrosswalkButtonBlockEntity button)) return;

        TrafficLightsBlockEntity anchor = null;
        for (BlockPos lightPos : button.getGroupPositions()) {
            if (!world.isLoaded(lightPos)) continue;
            if (world.getBlockEntity(lightPos) instanceof TrafficLightsBlockEntity light) {
                anchor = light;
                break;
            }
        }
        if (anchor == null) {
            message(player, "§c按钮绑定的组已失效，请重新用链接魔杖成组！");
            return;
        }

        if (!anchor.isMarkerGroup()) {
            int phaseCount = anchor.getPhaseCount();
            if (phaseCount <= 0) {
                message(player, "§c该固定相位组尚未设置时间表！");
                return;
            }
            if (targetPhase < 1 || targetPhase > phaseCount) {
                message(player, "§c目标相位必须在 §61~" + phaseCount + " §c之间！");
                return;
            }
            if (waitSeconds < 0 || waitSeconds > 300) {
                message(player, "§c等待秒数必须在 0~300 之间！");
                return;
            }
            button.setTargetPhase(targetPhase);
            button.setWaitSeconds(waitSeconds);
            return;
        }

        if (targets.isEmpty()) {
            message(player, "§c请至少配置一个目标红绿灯！");
            return;
        }

        Set<String> seen = new HashSet<>();
        List<String> missing = new ArrayList<>();
        for (Target target : targets) {
            String marker = target.getMarker();
            if (marker.isEmpty()) {
                message(player, "§c目标标识不能为空，只能使用字母和数字！");
                return;
            }
            if (!seen.add(marker)) {
                message(player, "§c目标标识 §6" + marker + " §c重复！");
                return;
            }
            if (!markerExists(world, button, marker)) {
                missing.add(marker);
            }
        }
        if (!missing.isEmpty()) {
            message(player, "§c本组没有标识 §6" + String.join("§c、§6", missing) + " §c的红绿灯！");
            return;
        }

        button.setTargets(targets);
    }

    private boolean markerExists(Level world, CrosswalkButtonBlockEntity button, String marker) {
        for (BlockPos lightPos : button.getGroupPositions()) {
            if (!world.isLoaded(lightPos)) continue;
            if (!(world.getBlockEntity(lightPos) instanceof TrafficLightsBlockEntity light)) continue;
            if (light.isMarkerGroup() && marker.equalsIgnoreCase(light.getMarkerId())) {
                return true;
            }
        }
        return false;
    }

    private void message(ServerPlayer player, String text) {
        ApiCompat.message(player, com.beigu.yunbeiuc.api.text.Text.literal(text), true);
    }
}
