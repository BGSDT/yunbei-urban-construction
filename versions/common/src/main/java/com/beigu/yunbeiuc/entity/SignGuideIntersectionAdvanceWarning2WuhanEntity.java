package com.beigu.yunbeiuc.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

public class SignGuideIntersectionAdvanceWarning2WuhanEntity extends CustomSignBlockEntity {
    public SignGuideIntersectionAdvanceWarning2WuhanEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SIGN_GUIDE_INTERSECTION_ADVANCE_WARNING_2_WUHAN_LEFT_ENTITY.get(), pos, state);
        ensureDefaultTextLines();
    }

    @Override
    public void loadCompat(CompoundTag nbt) {
        super.loadCompat(nbt);
        if (!CustomSignBlockEntity.hasTextLinesData(nbt) && !hasCustomizedTextLines()) {
            ensureDefaultTextLines();
        }
    }

    @Override
    public void saveAdditionalCompat(CompoundTag nbt) {
        super.saveAdditionalCompat(nbt);
    }

    private void ensureDefaultTextLines() {
        if (!getTextLines().isEmpty()) return;
        List<TextLineData> lines = new ArrayList<>();
        lines.add(SignTextLinesHelper.centered("徐 东 大 街", 0f, 12f, 0.04f, 0xFFFFFF, "a"));
        lines.add(SignTextLinesHelper.centered("洪 山 广 场", 0f, 1f, 0.04f, 0xFFFFFF, "a"));
        lines.add(SignTextLinesHelper.centered("Xvdong St.", 0f, 9f, 0.03f, 0xFFFFFF, "b"));
        lines.add(SignTextLinesHelper.centered("Hongshan Square", 1f, -2f, 0.03f, 0xFFFFFF, "b"));
        setTextLines(lines);
    }
}
