package com.beigu.yunbeiuc.block.custom.traffic;

import com.beigu.yunbeiuc.entity.TrafficLightsBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;



public interface TrafficLightsLayoutPattern {
    boolean tryApply(Level world, List<TrafficLightsBlockEntity> members, List<BlockPos> positions, int phaseCount, @Nullable Player notifyPlayer);
}
