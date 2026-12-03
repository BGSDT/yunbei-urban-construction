package com.beigu.yunbeiuc.render;

import com.beigu.yunbeiuc.entity.CustomSignBlockEntity.TextLineData;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.ToIntFunction;
import java.util.function.UnaryOperator;








public final class SignTextGroupRuntime {

    private SignTextGroupRuntime() {}

    
    public static final float UNITS_PER_FONT_PIXEL = 0.8f;
    
    public static final float SCROLL_ITEM_GAP = 16f;
    
    public static final float FONT_LINE_HEIGHT_PX = 9f;
    
    private static final float TEXTURE_SIZE_BLOCKS = 0.4f;
    
    private static final int MAX_SCROLL_COPIES = 24;

    
    public static final class Placement {
        private final boolean visible;
        private final float x, y, z;

        public Placement(boolean visible, float x, float y, float z) {
            this.visible = visible;
            this.x = x;
            this.y = y;
            this.z = z;
        }

        public boolean visible() { return visible; }
        public float x() { return x; }
        public float y() { return y; }
        public float z() { return z; }
    }

    public static int groupStart(List<TextLineData> lines, int index) {
        if (lines == null || index < 0 || index >= lines.size()) return -1;
        int groupId = lines.get(index).getGroupId();
        if (groupId <= 0) return -1;
        int start = index;
        while (start > 0 && lines.get(start - 1).getGroupId() == groupId) start--;
        return start;
    }

    public static int groupEnd(List<TextLineData> lines, int index) {
        if (lines == null || index < 0 || index >= lines.size()) return -1;
        int groupId = lines.get(index).getGroupId();
        if (groupId <= 0) return -1;
        int end = index;
        while (end + 1 < lines.size() && lines.get(end + 1).getGroupId() == groupId) end++;
        return end;
    }

    public static boolean isScrollGroupAt(List<TextLineData> lines, int index) {
        int start = groupStart(lines, index);
        return start >= 0 && lines.get(start).getContainerMode() == TextLineData.CONTAINER_SCROLL;
    }

    public static int activeIndex(List<TextLineData> lines, int index, long nowMs) {
        int start = groupStart(lines, index);
        if (start < 0) return index;
        if (lines.get(start).getContainerMode() == TextLineData.CONTAINER_SCROLL) return index;
        int end = groupEnd(lines, index);
        int count = end - start + 1;
        if (count <= 1) return start;
        int interval = Math.max(TextLineData.MIN_GROUP_INTERVAL_MS, lines.get(start).getGroupIntervalMs());
        long slot = Math.floorDiv(Math.max(0L, nowMs), (long) interval);
        int offset = (int) Math.floorMod(slot, (long) count);
        return start + offset;
    }

    public static boolean isRenderableAt(List<TextLineData> lines, int index) {
        return isRenderableAt(lines, index, System.currentTimeMillis());
    }

    public static boolean isRenderableAt(List<TextLineData> lines, int index, long nowMs) {
        if (lines == null || index < 0 || index >= lines.size()) return false;
        if (lines.get(index).getGroupId() <= 0) return true;
        return activeIndex(lines, index, nowMs) == index;
    }

    public static boolean isActiveInGroup(List<TextLineData> lines, int index) {
        if (lines == null || index < 0 || index >= lines.size()) return false;
        if (lines.get(index).getGroupId() <= 0) return false;
        return activeIndex(lines, index, System.currentTimeMillis()) == index;
    }

    
    public static List<Placement> scrollPlacements(List<TextLineData> lines, int index, long nowMs,
                                                   UnaryOperator<String> resolve,
                                                   ToIntFunction<String> widthPx) {
        int start = groupStart(lines, index);
        if (start < 0) return null;
        TextLineData leader = lines.get(start);
        if (leader.getContainerMode() != TextLineData.CONTAINER_SCROLL) return null;
        int end = groupEnd(lines, index);
        TextLineData line = lines.get(index);
        boolean isLeader = index == start;

        int dir = leader.getScrollDirection();
        boolean horizontal = dir == TextLineData.SCROLL_LEFT || dir == TextLineData.SCROLL_RIGHT;
        float window = horizontal ? leader.getContainerWidth() : leader.getContainerHeight();
        float speed = leader.getScrollSpeed() * 16f;
        
        boolean increasing = dir == TextLineData.SCROLL_RIGHT || dir == TextLineData.SCROLL_UP;

        int count = end - start + 1;
        float[] sizes = new float[count];
        float contentLength = 0f;
        for (int k = start; k <= end; k++) {
            TextLineData member = lines.get(k);
            float size = horizontal ? measureWidth(resolve, widthPx, member) : measureHeight(resolve, member);
            sizes[k - start] = size;
            contentLength += size;
            if (k < end) contentLength += SCROLL_ITEM_GAP;
        }

        
        float itemStart = 0f;
        for (int k = start; k < index; k++) itemStart += sizes[k - start] + SCROLL_ITEM_GAP;
        float itemSize = sizes[index - start];

        
        float loop = contentLength + SCROLL_ITEM_GAP;
        if (loop <= 1e-3f) loop = 1f;
        double travelled = Math.max(0L, nowMs) / 1000.0 * speed;
        float phase = (float) (travelled % loop);
        if (phase < 0f) phase += loop;

        
        
        
        float relX = line.getXOffset();
        float relY = line.getYOffset();
        float relZ = line.getZOffset();
        float alongRel = isLeader ? 0f : (horizontal ? relX : relY);

        
        
        float base = (increasing ? -window / 2f : window / 2f)
                + itemStart + alongRel
                + (increasing ? phase : -phase);

        float anchorX = leader.getXOffset();
        float anchorY = leader.getYOffset();
        int hAlign = line.getAlignment().hAlign;
        int vAlign = line.getAlignment().vAlign;

        float halfWindow = window / 2f;
        int firstCopy = (int) Math.ceil((-halfWindow - itemSize - base) / loop);
        int lastCopy = (int) Math.floor((halfWindow - base) / loop);
        if (lastCopy - firstCopy + 1 > MAX_SCROLL_COPIES) {
            lastCopy = firstCopy + MAX_SCROLL_COPIES - 1;
        }

        List<Placement> out = new ArrayList<>(Math.max(0, lastCopy - firstCopy + 1));
        for (int copy = firstCopy; copy <= lastCopy; copy++) {
            float boxStart = base + copy * loop;
            
            if (boxStart >= halfWindow || boxStart + itemSize <= -halfWindow) continue;

            float x, y;
            if (horizontal) {
                
                x = anchorX + boxStart + alignX(hAlign, itemSize);
                y = relY;
            } else {
                x = relX;
                y = anchorY + boxStart + alignY(vAlign, itemSize);
            }
            out.add(new Placement(true, x, y, relZ));
        }
        return out.isEmpty() ? Collections.emptyList() : out;
    }

    



    public static Placement editPlacement(List<TextLineData> lines, int index,
                                          UnaryOperator<String> resolve, ToIntFunction<String> widthPx) {
        int start = groupStart(lines, index);
        if (start < 0) return null;
        TextLineData leader = lines.get(start);
        if (leader.getContainerMode() != TextLineData.CONTAINER_SCROLL) return null;
        int end = groupEnd(lines, index);
        TextLineData line = lines.get(index);
        boolean isLeader = index == start;

        int dir = leader.getScrollDirection();
        boolean horizontal = dir == TextLineData.SCROLL_LEFT || dir == TextLineData.SCROLL_RIGHT;
        float itemStart = 0f;
        float itemSize = 0f;
        for (int k = start; k <= end; k++) {
            TextLineData member = lines.get(k);
            float size = horizontal ? measureWidth(resolve, widthPx, member) : measureHeight(resolve, member);
            if (k < index) itemStart += size + SCROLL_ITEM_GAP;
            if (k == index) itemSize = size;
        }

        float relX = line.getXOffset();
        float relY = line.getYOffset();
        float relZ = line.getZOffset();
        float alongRel = isLeader ? 0f : (horizontal ? relX : relY);
        float boxStart = itemStart + alongRel;

        float anchorX = leader.getXOffset();
        float anchorY = leader.getYOffset();
        int hAlign = line.getAlignment().hAlign;
        int vAlign = line.getAlignment().vAlign;
        float x, y;
        if (horizontal) {
            x = anchorX + boxStart + alignX(hAlign, itemSize);
            y = relY;
        } else {
            x = relX;
            y = anchorY + boxStart + alignY(vAlign, itemSize);
        }
        return new Placement(true, x, y, relZ);
    }

    private static float measureWidth(UnaryOperator<String> resolve, ToIntFunction<String> widthPx, TextLineData line) {
        String text = resolvedLineText(resolve, line);
        if (text == null) return 0f;
        String trimmed = text.trim();
        float fontSize = line.getFontSize();
        float scaleX = Math.abs(line.getScaleX());
        if (trimmed.startsWith("-rect")) {
            float width = parseCommandSize(trimmed, 1);
            if (!Float.isNaN(width)) return Math.abs(width) * fontSize * scaleX;
        } else if (trimmed.startsWith("-texture")) {
            
            return TEXTURE_SIZE_BLOCKS * 16f * fontSize * scaleX;
        }
        int px = widthPx == null ? 0 : widthPx.applyAsInt(text);
        return px * UNITS_PER_FONT_PIXEL * fontSize * scaleX;
    }

    private static float measureHeight(UnaryOperator<String> resolve, TextLineData line) {
        String text = resolvedLineText(resolve, line);
        String trimmed = text == null ? "" : text.trim();
        float fontSize = line.getFontSize();
        float scaleY = Math.abs(line.getScaleY());
        if (trimmed.startsWith("-rect")) {
            float height = parseCommandSize(trimmed, 2);
            if (!Float.isNaN(height)) return Math.abs(height) * fontSize * scaleY;
        } else if (trimmed.startsWith("-texture")) {
            return TEXTURE_SIZE_BLOCKS * 16f * fontSize * scaleY;
        }
        return FONT_LINE_HEIGHT_PX * UNITS_PER_FONT_PIXEL * fontSize * scaleY;
    }

    private static String resolvedLineText(UnaryOperator<String> resolve, TextLineData line) {
        String text = line.getText();
        if (text == null || text.isEmpty()) return null;
        String resolved = resolve == null ? text : resolve.apply(text);
        return resolved == null || resolved.isEmpty() ? null : resolved;
    }

    
    private static float parseCommandSize(String text, int index) {
        String[] parts = text.split("\\s+");
        if (parts.length <= index) return Float.NaN;
        try {
            return Float.parseFloat(parts[index]);
        } catch (NumberFormatException e) {
            return Float.NaN;
        }
    }

    
    private static float alignX(int hAlign, float width) {
        if (hAlign == 0) return 0f;
        if (hAlign == 2) return width;
        return width / 2f;
    }

    
    private static float alignY(int vAlign, float height) {
        if (vAlign == 0) return height;
        if (vAlign == 2) return 0f;
        return height / 2f;
    }
}
