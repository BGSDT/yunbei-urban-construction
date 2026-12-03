package com.beigu.yunbeiuc.block.custom.pole;

import com.beigu.yunbeiuc.block.custom.DirectionBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class FrameBlock extends DirectionBlock {
    private static final VoxelShape SHAPE_NS = Block.box(0, 0, 6.75, 16, 16, 9.25);
    private static final VoxelShape SHAPE_EW = Block.box(6.75, 0, 0, 9.25, 16, 16);

    public FrameBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        Direction facing = state.getValue(FACING);
        return facing.getAxis() == Direction.Axis.X ? SHAPE_EW : SHAPE_NS;
    }
}
