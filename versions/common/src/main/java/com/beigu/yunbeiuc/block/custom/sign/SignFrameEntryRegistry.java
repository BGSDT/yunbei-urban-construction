package com.beigu.yunbeiuc.block.custom.sign;

import com.beigu.yunbeiuc.api.mapper.VersionServices;
import com.beigu.yunbeiuc.api.text.Text;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 拼搭界面使用的类型条目。
 * 同一套 1~16 的 _custom 路牌会合并成一个可拼接条目，其余仅带 _custom 的方块单独列出。
 */
public final class SignFrameEntryRegistry {
    private static final Pattern NUMBERED = Pattern.compile("^(.*)_(\\d+)$");
    private static final String[] FAMILY_ORDER = {
            "warning", "guide", "expressway", "travel", "notice", "construction"
    };
    private static final int[] PALETTE = {
            0x66CCFF, 0x66FF99, 0xFFD966, 0xFF9966,
            0xCC99FF, 0x66FFEE, 0xFFFF99, 0xFF88AA
    };

    private static List<Entry> entries;

    private SignFrameEntryRegistry() {
    }

    public static final class Entry {
        private final String key;
        private final String displayKey;
        private final boolean family;
        private final int color;
        private final int[] variants;
        private final int singleType;

        private Entry(String key, String displayKey, boolean family, int color, int[] variants, int singleType) {
            this.key = key;
            this.displayKey = displayKey;
            this.family = family;
            this.color = color;
            this.variants = variants;
            this.singleType = singleType;
        }

        public String key() {
            return key;
        }

        public boolean isFamily() {
            return family;
        }

        public int color() {
            return color;
        }

        public int singleType() {
            return singleType;
        }

        public String label() {
            String value = Text.translatable(displayKey).getString();
            return value == null || value.isEmpty() || value.equals(displayKey) ? key : value;
        }

        public int typeForNumber(int number) {
            if (!family) return singleType;
            int index = number >= 1 && number < variants.length ? variants[number] : 0;
            if (index != 0) return index;
            for (int i = 1; i < variants.length; i++) {
                if (variants[i] != 0) return variants[i];
            }
            return singleType;
        }
    }

    public static List<Entry> entries() {
        if (entries != null) return entries;
        List<Block> all = SignFrameTypeRegistry.types();
        Map<String, TreeMap<Integer, Integer>> families = new LinkedHashMap<>();
        List<Integer> singles = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) {
            String path = VersionServices.registries().blockId(all.get(i)).path().toLowerCase(Locale.ROOT);
            if (!path.contains("_custom")) continue;
            Matcher matcher = NUMBERED.matcher(path);
            if (matcher.matches()) {
                int number;
                try {
                    number = Integer.parseInt(matcher.group(2));
                } catch (NumberFormatException e) {
                    singles.add(i);
                    continue;
                }
                if (number >= 1 && number <= 16) {
                    families.computeIfAbsent(matcher.group(1), ignored -> new TreeMap<>()).put(number, i);
                    continue;
                }
            }
            singles.add(i);
        }

        List<Entry> result = new ArrayList<>();
        for (Map.Entry<String, TreeMap<Integer, Integer>> family : families.entrySet()) {
            String base = family.getKey();
            if (family.getValue().size() < 16) {
                for (int typeIndex : family.getValue().values()) {
                    result.add(singleEntry(all.get(typeIndex), typeIndex));
                }
                continue;
            }
            int[] variants = new int[17];
            for (Map.Entry<Integer, Integer> variant : family.getValue().entrySet()) {
                variants[variant.getKey()] = variant.getValue();
            }
            String shortKey = base.startsWith("sign_custom_") ? base.substring("sign_custom_".length()) : base;
            result.add(new Entry(base,
                    "gui.yunbeiuc.sign_frame.family." + shortKey,
                    true, colorFor(base), variants, -1));
        }
        for (int typeIndex : singles) {
            result.add(singleEntry(all.get(typeIndex), typeIndex));
        }

        result.sort((a, b) -> {
            int priorityA = a.family ? familyPriority(a.key) : 100;
            int priorityB = b.family ? familyPriority(b.key) : 100;
            if (priorityA != priorityB) return Integer.compare(priorityA, priorityB);
            return a.label().compareToIgnoreCase(b.label());
        });
        entries = result;
        return entries;
    }

    public static Entry entryByKey(String key) {
        if (key == null) return null;
        for (Entry entry : entries()) {
            if (entry.key().equals(key)) return entry;
        }
        return null;
    }

    /**
     * 与 RoadPoleLed#determineType 一致：按矩形四周边界决定取 1~16 中的哪一块拼接模型。
     */
    public static int variantNumber(int x, int y, int w, int h) {
        boolean leftEdge = x == 0;
        boolean rightEdge = x == w - 1;
        boolean topEdge = y == h - 1;
        boolean bottomEdge = y == 0;

        if (h >= 3 && w >= 3) {
            int col = leftEdge ? 0 : (rightEdge ? 2 : 1);
            int row = topEdge ? 0 : (bottomEdge ? 2 : 1);
            return row * 3 + col + 1;
        }
        if (h == 2 && w >= 2) {
            int row = topEdge ? 0 : 2;
            int col = leftEdge ? 0 : (rightEdge ? 2 : 1);
            return row * 3 + col + 1;
        }
        if (h >= 2 && w == 2) {
            int row = topEdge ? 0 : (bottomEdge ? 2 : 1);
            int col = leftEdge ? 0 : 2;
            return row * 3 + col + 1;
        }
        if (h == 1 && w >= 2) {
            int col = leftEdge ? 0 : (rightEdge ? 2 : 1);
            return 10 + col;
        }
        if (h >= 2 && w == 1) {
            int row = topEdge ? 0 : (bottomEdge ? 2 : 1);
            return 13 + row;
        }
        return 16;
    }

    public static int colorForType(int typeIndex) {
        Block block = SignFrameTypeRegistry.byIndex(typeIndex);
        if (block == null) return 0xFF888888;
        return colorFor(VersionServices.registries().blockId(block).path());
    }

    private static Entry singleEntry(Block block, int typeIndex) {
        String path = VersionServices.registries().blockId(block).path();
        return new Entry(path, block.getDescriptionId(), false, colorFor(path), null, typeIndex);
    }

    private static int familyPriority(String key) {
        String shortKey = key.startsWith("sign_custom_") ? key.substring("sign_custom_".length()) : key;
        for (int i = 0; i < FAMILY_ORDER.length; i++) {
            if (FAMILY_ORDER[i].equals(shortKey)) return i;
        }
        return 50;
    }

    private static int colorFor(String path) {
        String p = path.toLowerCase(Locale.ROOT);
        if (p.contains("warning") || p.contains("alert")) return 0xFFD966;
        if (p.contains("guide")) return 0x66FF99;
        if (p.contains("expressway")) return 0x66CCFF;
        if (p.contains("travel") || p.contains("tourist")) return 0xCC99FF;
        if (p.contains("notice")) return 0xFF9966;
        if (p.contains("construction")) return 0xFF8844;
        if (p.contains("prohibit") || p.contains("_no")) return 0xFF6666;
        int hash = 0;
        for (int i = 0; i < p.length(); i++) hash = hash * 31 + p.charAt(i);
        return PALETTE[Math.floorMod(hash, PALETTE.length)];
    }
}
