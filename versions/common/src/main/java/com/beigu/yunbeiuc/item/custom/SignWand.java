package com.beigu.yunbeiuc.item.custom;

import com.beigu.yunbeiuc.api.ApiCompat;
import com.beigu.yunbeiuc.api.mapper.ItemCompat;
import com.beigu.yunbeiuc.api.text.Text;
import com.beigu.yunbeiuc.network.SignFramePlacePacket;
import com.beigu.yunbeiuc.screen.SignFrameScreen;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * 路牌魔杖：右键空气选择路牌类型；右键两个墙面位置确定同一平面上的矩形区域并直接生成拼接路牌。
 */
public class SignWand extends ItemCompat {

    private static final int MAX_SPAN = 32;

    private static BlockPos firstCorner;
    private static Direction firstFacing = Direction.NORTH;
    private static String selectedKey = "";

    public SignWand(Properties properties) {
        super(properties);
    }

    public static void setSelectedKey(String key) {
        selectedKey = key == null ? "" : key;
    }

    public static String selectedKey() {
        return selectedKey;
    }

    public static BlockPos firstCorner() {
        return firstCorner;
    }

    public static Direction firstFacing() {
        return firstFacing;
    }

    @Override
    public void appendHoverTextCompat(ItemStack stack, List<Component> tooltip, TooltipFlag context) {
        tooltip.add(Text.translatable("item.yunbeiuc.sign_wand.tooltip"));
        tooltip.add(Text.translatable("item.yunbeiuc.sign_wand.tooltip2"));
    }

    @Override
    protected ApiCompat.UseResult useCompat(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            openScreen();
        }
        return ApiCompat.UseResult.SUCCESS;
    }

    @Environment(EnvType.CLIENT)
    private static void openScreen() {
        ApiCompat.setScreen(Minecraft.getInstance(), new SignFrameScreen());
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!context.getLevel().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        final Player player = context.getPlayer();
        final Direction face = context.getClickedFace();
        if (face.getAxis().isVertical()) {
            if (player != null) {
                ApiCompat.message(player, Text.literal("§c请点击方块的侧面"), true);
            }
            return InteractionResult.FAIL;
        }

        if (selectedKey.isEmpty()) {
            if (player != null) {
                ApiCompat.message(player, Text.literal("§e请先选择路牌类型"), true);
            }
            openScreen();
            return InteractionResult.SUCCESS;
        }

        final BlockPos cell = context.getClickedPos().relative(face);
        if (firstCorner != null && firstFacing == face && samePlane(firstCorner, cell, face)) {
            finishSelection(player, firstCorner, cell, face);
            firstCorner = null;
        } else {
            firstCorner = cell;
            firstFacing = face;
            if (player != null) {
                ApiCompat.message(player, Text.literal("§a已选起点，再右键同一面上的另一处"), true);
            }
        }
        return InteractionResult.SUCCESS;
    }

    private static void finishSelection(Player player, BlockPos a, BlockPos b, Direction face) {
        if (selectedKey.isEmpty()) {
            if (player != null) {
                ApiCompat.message(player, Text.literal("§e请先在界面选择路牌类型"), true);
            }
            firstCorner = a;
            firstFacing = face;
            openScreen();
            return;
        }

        final Direction right = face.getCounterClockWise();
        final int minU = Math.min(coord(a, right), coord(b, right));
        final int maxU = Math.max(coord(a, right), coord(b, right));
        final int minV = Math.min(a.getY(), b.getY());
        final int maxV = Math.max(a.getY(), b.getY());
        final int width = maxU - minU + 1;
        final int height = maxV - minV + 1;
        if (width > MAX_SPAN || height > MAX_SPAN) {
            if (player != null) {
                ApiCompat.message(player, Text.literal("§c一次最多 " + MAX_SPAN + "×" + MAX_SPAN), true);
            }
            return;
        }

        final BlockPos base = a.relative(right, minU - coord(a, right)).above(minV - a.getY());
        SignFramePlacePacket.send(base, face, width, height, selectedKey);
    }

    /**
     * 预览用矩形：起点与当前准星位置必须同面同平面，返回整体包围盒。
     */
    public static net.minecraft.world.phys.AABB previewBounds(BlockPos first, Direction face, BlockPos cell) {
        if (first == null || cell == null) return null;
        if (face.getAxis().isVertical()) return null;
        if (firstFacing != face || !samePlane(first, cell, face)) return null;

        final Direction right = face.getCounterClockWise();
        final int minU = Math.min(coord(first, right), coord(cell, right));
        final int maxU = Math.max(coord(first, right), coord(cell, right));
        final int minV = Math.min(first.getY(), cell.getY());
        final int maxV = Math.max(first.getY(), cell.getY());
        final int width = maxU - minU + 1;
        final int height = maxV - minV + 1;
        if (width > MAX_SPAN || height > MAX_SPAN) return null;

        final BlockPos base = first.relative(right, minU - coord(first, right)).above(minV - first.getY());
        final BlockPos last = base.relative(right, width - 1).above(height - 1);
        return new net.minecraft.world.phys.AABB(
                Math.min(base.getX(), last.getX()),
                base.getY(),
                Math.min(base.getZ(), last.getZ()),
                Math.max(base.getX(), last.getX()) + 1,
                base.getY() + height,
                Math.max(base.getZ(), last.getZ()) + 1);
    }

    private static boolean samePlane(BlockPos a, BlockPos b, Direction face) {
        return face.getAxis() == Direction.Axis.X ? a.getX() == b.getX() : a.getZ() == b.getZ();
    }

    private static int coord(BlockPos pos, Direction right) {
        return pos.getX() * right.getStepX() + pos.getZ() * right.getStepZ();
    }
}
