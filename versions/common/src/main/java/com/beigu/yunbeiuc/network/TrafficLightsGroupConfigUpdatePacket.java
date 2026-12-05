package com.beigu.yunbeiuc.network;

import com.beigu.yunbeiuc.api.ApiCompat;
import com.beigu.yunbeiuc.entity.TrafficLightsBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

public class TrafficLightsGroupConfigUpdatePacket {
    private final String groupId;
    private final List<BlockPos> positions;
    private final String groupType;
    private final int waitSeconds;

    public TrafficLightsGroupConfigUpdatePacket(String groupId, List<BlockPos> positions,
                                                String groupType, int waitSeconds) {
        this.groupId = groupId;
        this.positions = new ArrayList<>(positions);
        this.groupType = groupType;
        this.waitSeconds = waitSeconds;
    }

    public TrafficLightsGroupConfigUpdatePacket(FriendlyByteBuf buf) {
        this.groupId = buf.readUtf();
        int size = buf.readVarInt();
        this.positions = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            this.positions.add(buf.readBlockPos());
        }
        this.groupType = buf.readUtf();
        this.waitSeconds = buf.readVarInt();
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(groupId == null ? "" : groupId);
        buf.writeVarInt(positions.size());
        for (BlockPos pos : positions) {
            buf.writeBlockPos(pos);
        }
        buf.writeUtf(groupType == null ? "phase" : groupType);
        buf.writeVarInt(waitSeconds);
    }

    public void apply(ServerPlayer player) {
        Level world = ApiCompat.level(player);
        if (world == null || positions.isEmpty() || groupId == null || groupId.isEmpty()) return;
        if (waitSeconds < 0 || waitSeconds > 300) return;
        if (!"phase".equals(groupType) && !"marker".equals(groupType)) return;

        BlockPos anchorPos = positions.get(0);
        if (player.distanceToSqr(anchorPos.getX() + 0.5, anchorPos.getY() + 0.5,
                anchorPos.getZ() + 0.5) > 64.0) {
            return;
        }

        for (BlockPos pos : positions) {
            if (!world.isLoaded(pos)) {
                message(player, "§c标识符组配置失败：部分红绿灯未加载！");
                return;
            }
            if (!(world.getBlockEntity(pos) instanceof TrafficLightsBlockEntity tl)
                    || !groupId.equals(tl.getGroupId())) {
                message(player, "§c标识符组配置失败：组已失效，请重新成组！");
                return;
            }
        }

        if (!(world.getBlockEntity(anchorPos) instanceof TrafficLightsBlockEntity anchor)) {
            return;
        }
        anchor.setGroupType(TrafficLightsBlockEntity.GroupType.fromName(groupType));
        anchor.setButtonWaitSeconds(waitSeconds);
    }

    private void message(ServerPlayer player, String text) {
        ApiCompat.message(player, com.beigu.yunbeiuc.api.text.Text.literal(text), true);
    }
}
