package com.beigu.yunbeiuc.block.custom.traffic;

import com.beigu.yunbeiuc.api.ApiCompat;
import com.beigu.yunbeiuc.api.mapper.TickingEntityBlockMapper;
import com.beigu.yunbeiuc.api.mapper.VersionServices;
import com.beigu.yunbeiuc.entity.CrosswalkButtonBlockEntity;
import com.beigu.yunbeiuc.item.ModItems;
import com.beigu.yunbeiuc.screen.CrosswalkButtonScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;

public class CrosswalkButtonBlock extends TickingEntityBlockMapper {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty PRESSED = BooleanProperty.create("pressed");

    // 立柱（模型由多段旋转体组成，整体近似为 5..11 的圆形柱）
    private static final VoxelShape POLE = Block.box(5, 0, 5, 11, 16, 11);

    // 1 型：正面灯箱、横臂与按钮头
    private static final VoxelShape SHAPE_1_NORTH = Shapes.or(POLE, Block.box(4.2, 0, 2.9, 11.8, 14.5, 5));
    private static final VoxelShape SHAPE_1_EAST = Shapes.or(POLE, Block.box(11, 0, 4.2, 13.1, 14.5, 11.8));
    private static final VoxelShape SHAPE_1_SOUTH = Shapes.or(POLE, Block.box(4.2, 0, 11, 11.8, 14.5, 13.1));
    private static final VoxelShape SHAPE_1_WEST = Shapes.or(POLE, Block.box(2.9, 0, 4.2, 5, 14.5, 11.8));

    // 2 型：更大的整面标志牌与两侧横臂
    private static final VoxelShape SHAPE_2_NORTH = Shapes.or(POLE, Block.box(2.2, 0, 2, 13.8, 16, 5));
    private static final VoxelShape SHAPE_2_EAST = Shapes.or(POLE, Block.box(11, 0, 2.2, 14, 16, 13.8));
    private static final VoxelShape SHAPE_2_SOUTH = Shapes.or(POLE, Block.box(2.2, 0, 11, 13.8, 16, 14));
    private static final VoxelShape SHAPE_2_WEST = Shapes.or(POLE, Block.box(2, 0, 2.2, 5, 16, 13.8));

    private final boolean wideSign;

    public CrosswalkButtonBlock(Properties properties) {
        this(properties, false);
    }

    public CrosswalkButtonBlock(Properties properties, boolean wideSign) {
        super(properties);
        this.wideSign = wideSign;
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(PRESSED, Boolean.FALSE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PRESSED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return this.defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        switch (state.getValue(FACING)) {
            case EAST:
                return wideSign ? SHAPE_2_EAST : SHAPE_1_EAST;
            case SOUTH:
                return wideSign ? SHAPE_2_SOUTH : SHAPE_1_SOUTH;
            case WEST:
                return wideSign ? SHAPE_2_WEST : SHAPE_1_WEST;
            case NORTH:
            default:
                return wideSign ? SHAPE_2_NORTH : SHAPE_1_NORTH;
        }
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public InteractionResult useCompat(BlockState state, Level world, BlockPos pos, Player player,
                                      InteractionHand hand, BlockHitResult hit) {
        ItemStack heldItem = player.getItemInHand(hand);
        if (heldItem.getItem() == ModItems.LINK_WAND.get()) {
            return InteractionResult.PASS;
        }
        if (heldItem.getItem() == ModItems.WAND.get()) {
            if (world.isClientSide()) {
                BlockEntity be = world.getBlockEntity(pos);
                if (be instanceof CrosswalkButtonBlockEntity) {
                    ApiCompat.setScreen(Minecraft.getInstance(), new CrosswalkButtonScreen(pos));
                }
            }
            return ApiCompat.sidedSuccess(world.isClientSide());
        }

        if (!world.isClientSide()) {
            BlockEntity be = world.getBlockEntity(pos);
            if (be instanceof CrosswalkButtonBlockEntity button) {
                button.press(player);
            }
        }
        return ApiCompat.sidedSuccess(world.isClientSide());
    }

    @Nullable
    @Override
    protected BlockEntity newBlockEntityCompat(BlockPos pos, BlockState state) {
        return new CrosswalkButtonBlockEntity(pos, state);
    }

    @Override
    protected void tickCompat(BlockState state, ServerLevel world, BlockPos pos) {
        BlockEntity be = world.getBlockEntity(pos);
        if (be instanceof CrosswalkButtonBlockEntity button) {
            button.tick();
        }
        if (state.hasProperty(PRESSED) && state.getValue(PRESSED)) {
            VersionServices.blocks().scheduleBlockTick(world, pos, this, 1);
        }
    }

    @Override
    public void onPlace(BlockState state, Level world, BlockPos pos, BlockState oldState, boolean notify) {
        if (!world.isClientSide()) {
            VersionServices.blocks().scheduleBlockTick(world, pos, this, 1);
        }
        super.onPlace(state, world, pos, oldState, notify);
    }

    @Override
    public void playerWillDestroyCompat(Level world, BlockPos pos, BlockState state, Player player) {
        if (!world.isClientSide()) {
            BlockEntity be = world.getBlockEntity(pos);
            if (be instanceof CrosswalkButtonBlockEntity button) {
                button.onBrokenByPlayer(player);
            }
        }
    }
}
