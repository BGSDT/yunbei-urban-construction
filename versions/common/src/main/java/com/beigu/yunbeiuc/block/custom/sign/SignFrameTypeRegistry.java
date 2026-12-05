package com.beigu.yunbeiuc.block.custom.sign;

import com.beigu.yunbeiuc.api.mapper.VersionServices;
import com.beigu.yunbeiuc.block.SignBlocks;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * 客户端/服务端共用的路牌类型顺序表。
 * 网络包只传下标，避免跨版本解析注册名。
 */
public final class SignFrameTypeRegistry {
    private static List<Block> types;

    private SignFrameTypeRegistry() {
    }

    public static List<Block> types() {
        if (types == null) {
            List<Block> list = new ArrayList<>();
            for (var entry : SignBlocks.entries()) {
                Block block = entry.get();
                if (block instanceof CustomSignTypeBlock) {
                    list.add(block);
                }
            }
            list.sort(Comparator.comparing(block -> VersionServices.registries().blockId(block).path()));
            types = Collections.unmodifiableList(list);
        }
        return types;
    }

    public static int indexOf(Block block) {
        return types().indexOf(block);
    }

    public static Block byIndex(int index) {
        List<Block> list = types();
        return index >= 0 && index < list.size() ? list.get(index) : null;
    }
}
