package com.beigu.yunbeiuc.entity;

import com.beigu.yunbeiuc.block.SignBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

public class SignGuideIntersectionAdvanceWarning3WuhanEntity extends CustomSignBlockEntity {
    public SignGuideIntersectionAdvanceWarning3WuhanEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SIGN_GUIDE_INTERSECTION_ADVANCE_WARNING_3_WUHAN_LEFT_ENTITY.get(), pos, state);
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
        if (isBlockType(SignBlocks.SIGN_GUIDE_INTERSECTION_ADVANCE_WARNING_3_WUHAN_RIGHT)) {
            lines.add(SignTextLinesHelper.centered("二 环 线", -4f, 11f, 0.04f, 0x275AA8, "a"));
            lines.add(SignTextLinesHelper.centered("二七长江大桥", 0f, 1f, 0.04f, 0xFFFFFF, "a"));
            lines.add(SignTextLinesHelper.centered("3rd Ring Rd.", 0f, 8.5f, 0.023f, 0x275AA8, "b"));
            lines.add(SignTextLinesHelper.centered("Erqi Yangtze River Bridge", 0f, -2f, 0.03f, 0xFFFFFF, "b"));
            lines.add(SignTextLinesHelper.centered("(哈基米路段)", 10.5f, 10.5f, 0.015f, 0x275AA8, "a"));
            lines.add(SignTextLinesHelper.left("m", -4.5f, -11.5f, 0.031f, 0xFFFFFF, "b"));
            lines.add(SignTextLinesHelper.right("200", -5f, -11f, 0.041f, 0xFFFFFF, "b"));
        } else {
            lines.add(SignTextLinesHelper.centered("二 环 线", -4f, 11f, 0.04f, 0x275AA8, "a"));
            lines.add(SignTextLinesHelper.centered("二七长江大桥", 0f, 1f, 0.04f, 0xFFFFFF, "a"));
            lines.add(SignTextLinesHelper.centered("3rd Ring Rd.", 0f, 8.5f, 0.023f, 0x275AA8, "b"));
            lines.add(SignTextLinesHelper.centered("Erqi Yangtze River Bridge", 0f, -2f, 0.03f, 0xFFFFFF, "b"));
            lines.add(SignTextLinesHelper.centered("(哈基米路段)", 10.5f, 10.5f, 0.015f, 0x275AA8, "a"));
            lines.add(SignTextLinesHelper.left("m", 10.5f, -11.5f, 0.031f, 0xFFFFFF, "b"));
            lines.add(SignTextLinesHelper.right("200", 10f, -11f, 0.041f, 0xFFFFFF, "b"));
        }
        setTextLines(lines);
    }
}
