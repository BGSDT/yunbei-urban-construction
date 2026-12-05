package com.beigu.yunbeiuc.item.custom;

import com.beigu.yunbeiuc.api.ApiCompat;

import com.beigu.yunbeiuc.api.mapper.ItemCompat;
import com.beigu.yunbeiuc.api.mapper.VersionServices;
import com.beigu.yunbeiuc.api.text.Text;
import com.beigu.yunbeiuc.block.custom.traffic.TrafficLightsPavementIntegrationBlock;
import com.beigu.yunbeiuc.entity.CrosswalkButtonBlockEntity;
import com.beigu.yunbeiuc.entity.TrafficLightsBlockEntity;
import com.beigu.yunbeiuc.signal.mtr.RailRaycast;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import com.beigu.yunbeiuc.api.resource.Id;
import com.beigu.yunbeiuc.api.resource.IdAdapter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;



public class LinkWand extends ItemCompat {

    private static final Map<UUID, Session> SESSIONS = new ConcurrentHashMap<>();

    private static final class Session {
        final List<BlockPos> lights = new CopyOnWriteArrayList<>();
        final List<BlockPos> buttons = new CopyOnWriteArrayList<>();
        final List<BlockPos[]> rails = new CopyOnWriteArrayList<>();
        BlockPos pendingStart;

        void clearPending() {
            lights.clear();
            buttons.clear();
            rails.clear();
            pendingStart = null;
        }
    }

    private static Session sessionOf(Player player) {
        return SESSIONS.computeIfAbsent(player.getUUID(), uuid -> new Session());
    }

    public LinkWand(Properties settings) {
        super(settings);
    }

    public static List<BlockPos> getPlayerLinkedPositions(UUID playerId) {
        final Session session = SESSIONS.get(playerId);
        return session == null ? null : session.lights;
    }

    public static void clearPlayerLinking(Player player) {
        SESSIONS.remove(player.getUUID());
    }

    @Override
    public void appendHoverTextCompat(ItemStack stack, List<Component> tooltip, TooltipFlag context) {
        tooltip.add(Text.translatable("item.yunbeiuc.link_wand.tooltip"));
        tooltip.add(Text.translatable("item.yunbeiuc.link_wand.tooltip2"));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        final Level world = context.getLevel();
        BlockPos pos = context.getClickedPos();
        final Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;

        final BlockState clickedState = world.getBlockState(pos);
        if (clickedState.getBlock() instanceof TrafficLightsPavementIntegrationBlock
                && clickedState.hasProperty(TrafficLightsPavementIntegrationBlock.PART)) {
            final TrafficLightsPavementIntegrationBlock.TriplePart part =
                    clickedState.getValue(TrafficLightsPavementIntegrationBlock.PART);
            switch (part) {
                case BOTTOM:
                    break;
                case MIDDLE:
                    pos = pos.below();
                    break;
                case TOP:
                    pos = pos.below(2);
                    break;
            }
        }

        if (isMtrRailNode(world, pos)) {
            if (world.isClientSide()) return ApiCompat.sidedSuccess(true);
            handleRailNode(player, pos);
            return ApiCompat.sidedSuccess(false);
        }

        if (world.isClientSide()) return InteractionResult.SUCCESS;

        final BlockEntity blockEntity = world.getBlockEntity(pos);
        if (blockEntity instanceof TrafficLightsBlockEntity) {
            handleLight(player, pos);
            return InteractionResult.SUCCESS;
        }
        if (blockEntity instanceof CrosswalkButtonBlockEntity) {
            handleButton(player, pos);
            return InteractionResult.SUCCESS;
        }

        ApiCompat.message(player, Text.literal("§c这不是红绿灯、过街按钮或可链接节点！"), true);
        return InteractionResult.FAIL;
    }

    @Override
    protected ApiCompat.UseResult useCompat(Level level, Player player, InteractionHand hand) {
        final ItemStack stack = player.getItemInHand(hand);

        if (level.isClientSide()) {
            return player.isShiftKeyDown()
                    ? ApiCompat.UseResult.SUCCESS
                    : ApiCompat.UseResult.PASS;
        }

        if (player.isShiftKeyDown()) {
            final Session session = SESSIONS.get(player.getUUID());
            if (session != null) session.clearPending();
            ApiCompat.message(player, Text.literal(
                    "§7已清空本次链接进度（待成组红绿灯 / 待成组按钮 / 待链接节点 / 未完成的起点）"), true);
            return ApiCompat.UseResult.SUCCESS;
        }
        return ApiCompat.UseResult.PASS;
    }

    private static void handleLight(Player player, BlockPos pos) {
        final Level world = ApiCompat.level(player);
        final Session session = sessionOf(player);
        if (!(world.getBlockEntity(pos) instanceof TrafficLightsBlockEntity light)) return;

        if (player.isShiftKeyDown()) {
            finalizeGroup(player, world, session);
            return;
        }

        if (light.isInGroup()) {
            ApiCompat.message(player, Text.literal(
                    "§c该红绿灯已有相位序列！要往那一组加节点，请重新组一次网。"), true);
            return;
        }

        if (session.lights.contains(pos)) {
            session.lights.remove(pos);
            if (session.lights.isEmpty()) {
                ApiCompat.message(player, Text.literal("§c已清空链接组"), true);
            } else {
                ApiCompat.message(player, Text.literal("§a已成功链接 §6§l" + session.lights.size()
                        + " §a个红绿灯 §7| §eshift+右键完成链接"), true);
            }
        } else {
            session.lights.add(pos);
            ApiCompat.message(player, Text.literal("§a已成功链接 §6§l" + session.lights.size()
                    + " §a个红绿灯 §7| §eshift+右键完成链接"), true);
        }
    }

    private static void handleButton(Player player, BlockPos pos) {
        final Level world = ApiCompat.level(player);
        final Session session = sessionOf(player);
        if (!(world.getBlockEntity(pos) instanceof CrosswalkButtonBlockEntity button)) return;

        if (player.isShiftKeyDown()) {
            finalizeGroup(player, world, session);
            return;
        }

        if (button.isInGroup()) {
            ApiCompat.message(player, Text.literal("§c该按钮已加入标识符组！"), true);
            return;
        }

        if (session.buttons.contains(pos)) {
            session.buttons.remove(pos);
            ApiCompat.message(player, Text.literal("§7已移除按钮，当前待成组按钮 §6"
                    + session.buttons.size() + " §7个"), true);
        } else {
            session.buttons.add(pos);
            ApiCompat.message(player, Text.literal("§a已链接按钮 §6§l" + session.buttons.size()
                    + " §a个 §7| §eshift+右键完成成组（含按钮将创建标识符组）"), true);
        }
    }

    private static void finalizeGroup(Player player, Level world, Session session) {
        if (session.lights.isEmpty()) {
            ApiCompat.message(player, Text.literal("§c你需要至少链接1个红绿灯！"), true);
            return;
        }
        final boolean markerGroup = !session.buttons.isEmpty();
        if (!markerGroup && session.lights.size() < 2) {
            ApiCompat.message(player, Text.literal("§c你需要链接至少2个红绿灯！"), true);
            return;
        }

        for (BlockPos linkedPos : session.lights) {
            if (!(world.getBlockEntity(linkedPos) instanceof TrafficLightsBlockEntity tl)) {
                ApiCompat.message(player, Text.literal("§c一些已链接的红绿灯不再有效！"), true);
                session.clearPending();
                return;
            }
            if (tl.isInGroup()) {
                ApiCompat.message(player, Text.literal(
                        "§c红绿灯 §6" + linkedPos.toShortString() + " §c已有相位序列！"), true);
                session.clearPending();
                return;
            }
        }

        for (BlockPos buttonPos : session.buttons) {
            if (!(world.getBlockEntity(buttonPos) instanceof CrosswalkButtonBlockEntity button)) {
                ApiCompat.message(player, Text.literal("§c一些已链接的按钮不再有效！"), true);
                session.clearPending();
                return;
            }
            if (button.isInGroup()) {
                ApiCompat.message(player, Text.literal(
                        "§c按钮 §6" + buttonPos.toShortString() + " §c已加入标识符组！"), true);
                session.clearPending();
                return;
            }
        }

        final String groupId = UUID.randomUUID().toString();
        final List<BlockPos> finalPositions = new ArrayList<>(session.lights);
        final List<BlockPos> finalButtons = new ArrayList<>(session.buttons);
        // 链接时只建组，不直接把组切换成标识符组；类型交给时间表页面选择，保存后才生效。
        for (BlockPos linkedPos : finalPositions) {
            if (world.getBlockEntity(linkedPos) instanceof TrafficLightsBlockEntity tl) {
                tl.setGroup(groupId, finalPositions, TrafficLightsBlockEntity.GroupType.PHASE, finalButtons);
            }
        }
        if (markerGroup) {
            for (BlockPos buttonPos : finalButtons) {
                if (world.getBlockEntity(buttonPos) instanceof CrosswalkButtonBlockEntity button) {
                    button.bindGroup(groupId, finalPositions);
                }
            }
        }

        final BlockPos anchor = finalPositions.get(0);
        int linked = 0;
        if (world.getBlockEntity(anchor) instanceof TrafficLightsBlockEntity group) {
            for (BlockPos[] rail : session.rails) {
                if (group.addRailBinding(rail[0], rail[1], player)) linked++;
            }
        }

        if (markerGroup) {
            ApiCompat.message(player, Text.literal("§a已创建按钮组：§6" + finalPositions.size()
                    + " §a盏灯 / §6" + finalButtons.size() + " §a个按钮"), true);
            ApiCompat.message(player, Text.literal("§7请用 §e普通魔杖 §7右键红绿灯打开时间表，"
                    + "默认就是标识符页，填完保存后才切换为标识符组。"), true);
        } else {
            ApiCompat.message(player, Text.literal("§a已成功链接 §6§l" + finalPositions.size()
                    + " §a个红绿灯" + (linked > 0 ? "§a，并链接了 §6§l" + linked + " §a条线路" : "")), true);
            ApiCompat.message(player, Text.literal("§7请用 §e普通魔杖 §7右键任意已链接的红绿灯设置时间表，"
                    + "设好之前这些线路会保持红灯"), true);
        }

        session.clearPending();
    }

    private static void handleRailNode(Player player, BlockPos pos) {
        final Session session = sessionOf(player);

        if (session.pendingStart == null) {
            session.pendingStart = pos.immutable();
            ApiCompat.message(player, Text.literal("§a已选择起点 §6" + pos.toShortString()
                    + "§a，请右键另一个节点作为终点"), true);
            return;
        }
        if (session.pendingStart.equals(pos)) {
            session.pendingStart = null;
            ApiCompat.message(player, Text.literal("§7已取消起点选择"), true);
            return;
        }

        final BlockPos start = session.pendingStart;
        session.pendingStart = null;

        session.rails.add(new BlockPos[]{start, pos.immutable()});
        ApiCompat.message(player, Text.literal("§a已记录线路 §6" + start.toShortString()
                + " §a→ §6" + pos.toShortString() + "§a（共 §6" + session.rails.size() + " §6条）"
                + (session.lights.isEmpty()
                        ? "§7，别忘了右键红绿灯组网"
                        : "§7，Shift+右键红绿灯成组时会一起链接")), true);
    }

    private static boolean isMtrRailNode(Level level, BlockPos pos) {
        // 方速万向节点、ANTE 直线节点都继承 mtr.block.BlockNode，按类识别；
        // mtr:rail 的 ID 判断保留，兼容没有 BlockNode 类的 MTR 4 构建。
        if (RailRaycast.isRailNode(level, pos)) return true;
        try {
            final Id id = VersionServices.registries().blockId(level.getBlockState(pos).getBlock());
            return id != null && "mtr".equals(id.namespace()) && "rail".equals(id.path());
        } catch (Throwable t) {
            return false;
        }
    }
}
