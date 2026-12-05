package com.beigu.yunbeiuc.network;

import com.beigu.yunbeiuc.api.ApiCompat;
import com.beigu.yunbeiuc.entity.TrafficLightsBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

public class TrafficLightsMarkerUpdatePacket {
    private final BlockPos pos;
    private final String markerId;

    public TrafficLightsMarkerUpdatePacket(BlockPos pos, String markerId) {
        this.pos = pos;
        this.markerId = markerId;
    }

    public TrafficLightsMarkerUpdatePacket(FriendlyByteBuf buf) {
        this.pos = buf.readBlockPos();
        this.markerId = buf.readUtf();
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        buf.writeUtf(markerId == null ? "" : markerId);
    }

    public void apply(ServerPlayer player) {
        Level world = ApiCompat.level(player);
        if (world == null) return;
        if (player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 64.0) {
            return;
        }
        if (!(world.getBlockEntity(pos) instanceof TrafficLightsBlockEntity entity)) return;
        if (!entity.isMarkerGroup()) {
            ApiCompat.message(player, com.beigu.yunbeiuc.api.text.Text.literal(
                    "§c该红绿灯不在标识符组中，无法设置标识！"), true);
            return;
        }
        entity.setMarkerId(markerId, player);
    }
}
