package com.beigu.yunbeiuc.item.custom;

import com.beigu.yunbeiuc.api.ApiCompat;
import com.beigu.yunbeiuc.block.custom.sign.CustomSignFrameBlock;
import com.beigu.yunbeiuc.screen.SignFrameScreen;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 手持框架物品右键已放置的框架时，优先打开拼搭界面而不是再放一个框架。
 */
public class CustomSignFrameItem extends BlockItem {
    public CustomSignFrameItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof CustomSignFrameBlock) {
            if (level.isClientSide()) {
                openScreen(pos, state.getValue(CustomSignFrameBlock.FACING));
            }
            return InteractionResult.SUCCESS;
        }
        return super.useOn(context);
    }

    @Environment(EnvType.CLIENT)
    private void openScreen(BlockPos pos, Direction facing) {
        ApiCompat.setScreen(Minecraft.getInstance(), new SignFrameScreen(pos, facing));
    }
}
