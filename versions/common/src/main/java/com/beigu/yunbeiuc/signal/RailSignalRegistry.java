package com.beigu.yunbeiuc.signal;

import net.minecraft.core.BlockPos;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;



public final class RailSignalRegistry {

    public static final class Entry {
        public final BlockPos groupAnchor;
        public final long phaseMask;
        private volatile boolean green;
        private volatile long updatedAt;

        private Entry(BlockPos groupAnchor, long phaseMask, boolean green) {
            this.groupAnchor = groupAnchor;
            this.phaseMask = phaseMask;
            this.green = green;
            this.updatedAt = System.currentTimeMillis();
        }

        public boolean isGreen() {
            return green;
        }
    }

    private static final Map<UUID, Entry> ENTRIES = new ConcurrentHashMap<>();

    private RailSignalRegistry() {
    }

    public static void publish(UUID rail, BlockPos groupAnchor, long phaseMask, boolean green) {
        final Entry existing = ENTRIES.get(rail);
        if (existing != null && existing.groupAnchor.equals(groupAnchor)
                && existing.phaseMask == phaseMask) {
            existing.green = green;
            existing.updatedAt = System.currentTimeMillis();
            return;
        }
        ENTRIES.put(rail, new Entry(groupAnchor, phaseMask, green));
    }

    public static void remove(UUID rail) {
        ENTRIES.remove(rail);
    }

    public static void removeGroup(BlockPos groupAnchor) {
        if (groupAnchor == null) return;
        ENTRIES.values().removeIf(entry -> entry.groupAnchor.equals(groupAnchor));
    }

    public static Entry get(UUID rail) {
        return ENTRIES.get(rail);
    }

    public static boolean isBlocked(UUID rail) {
        final Entry entry = ENTRIES.get(rail);
        if (entry == null) return false;
        // 信号源长时间没有刷新（区块卸载/方块被拆）时按放行处理，避免线路永久堵死
        if (System.currentTimeMillis() - entry.updatedAt > 5000L) {
            ENTRIES.remove(rail, entry);
            return false;
        }
        return !entry.green;
    }

    public static void clear() {
        ENTRIES.clear();
    }

    public static int size() {
        return ENTRIES.size();
    }
}
