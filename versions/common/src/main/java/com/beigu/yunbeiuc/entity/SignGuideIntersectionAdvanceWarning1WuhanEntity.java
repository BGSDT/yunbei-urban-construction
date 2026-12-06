package com.beigu.yunbeiuc.entity;

import com.beigu.yunbeiuc.block.SignBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

public class SignGuideIntersectionAdvanceWarning1WuhanEntity extends CustomSignBlockEntity {
    public SignGuideIntersectionAdvanceWarning1WuhanEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SIGN_GUIDE_INTERSECTION_ADVANCE_WARNING_1_WUHAN_LEFT_ENTITY.get(), pos, state);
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
        if (isBlockType(SignBlocks.SIGN_GUIDE_INTERSECTION_ADVANCE_WARNING_1_WUHAN_RIGHT)) {
            lines.add(SignTextLinesHelper.centered("沌阳大道", 16.5f, 12f, 0.023f, 0x275AA8, "a"));
            lines.add(SignTextLinesHelper.centered("东风大道", 16.5f, -12f, 0.023f, 0x275AA8, "a"));
            lines.add(SignTextLinesHelper.centered("枫树六路", -6f, 12f, 0.035f, 0xFFFFFF, "a"));
            lines.add(SignTextLinesHelper.centered("Fengshu Rd.(No.6)", -6f, 9f, 0.027f, 0xFFFFFF, "b"));
            lines.add(SignTextLinesHelper.centered("枫树三路", -6f, 2f, 0.035f, 0xFFFFFF, "a"));
            lines.add(SignTextLinesHelper.centered("Fengshu Rd.(No.3)", -6f, -1f, 0.027f, 0xFFFFFF, "b"));
            lines.add(SignTextLinesHelper.centered("车城南路", -6f, -9f, 0.035f, 0xFFFFFF, "a"));
            lines.add(SignTextLinesHelper.centered("Checheng Rd.(S)", -6f, -12f, 0.027f, 0xFFFFFF, "b"));
        } else {
            lines.add(SignTextLinesHelper.centered("沌阳大道", -16.5f, 12f, 0.023f, 0x275AA8, "a"));
            lines.add(SignTextLinesHelper.centered("东风大道", -16.5f, -12f, 0.023f, 0x275AA8, "a"));
            lines.add(SignTextLinesHelper.centered("枫树六路", 6f, 12f, 0.035f, 0xFFFFFF, "a"));
            lines.add(SignTextLinesHelper.centered("Fengshu Rd.(No.6)", 6f, 9f, 0.027f, 0xFFFFFF, "b"));
            lines.add(SignTextLinesHelper.centered("枫树三路", 6f, 2f, 0.035f, 0xFFFFFF, "a"));
            lines.add(SignTextLinesHelper.centered("Fengshu Rd.(No.3)", 6f, -1f, 0.027f, 0xFFFFFF, "b"));
            lines.add(SignTextLinesHelper.centered("车城南路", 6f, -9f, 0.035f, 0xFFFFFF, "a"));
            lines.add(SignTextLinesHelper.centered("Checheng Rd.(S)", 6f, -12f, 0.027f, 0xFFFFFF, "b"));
        }
        setTextLines(lines);
    }
}
