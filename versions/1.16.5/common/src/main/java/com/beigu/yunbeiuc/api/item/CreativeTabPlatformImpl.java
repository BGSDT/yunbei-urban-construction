package com.beigu.yunbeiuc.api.item;

import com.beigu.yunbeiuc.api.resource.Id;
import com.beigu.yunbeiuc.api.resource.IdAdapter;
import dev.architectury.registry.CreativeTabRegistry;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.Supplier;

public final class CreativeTabPlatformImpl implements CreativeTabPlatform {
    @Override public CreativeTabHandle create(Id id, Supplier<ItemStack> icon) { return new CreativeTabHandle(CreativeTabRegistry.create(IdAdapter.mc(id), icon)); }
    @Override public Item.Properties apply(Item.Properties properties, CreativeTabHandle tab) { return properties.tab((CreativeModeTab) tab.value()); }
    @Override public void append(CreativeTabHandle tab, List<Supplier<? extends Item>> items) {}
    @Override public void registerTabs() { }

    private static final java.util.Map<CreativeModeTab, java.util.List<Supplier<? extends Item>>> EXTRA_TABS =
            new java.util.HashMap<>();

    @Override
    public void addTabItem(CreativeTabHandle tab, Supplier<? extends Item> item) {
        EXTRA_TABS.computeIfAbsent((CreativeModeTab) tab.value(), key -> new java.util.ArrayList<>()).add(item);
    }

    /** 旧版本没有 append API：物品通过 fillItemCategory 补进额外创造页。 */
    public static boolean addExtraStack(Item item, CreativeModeTab tab,
                                        net.minecraft.core.NonNullList<ItemStack> items) {
        java.util.List<Supplier<? extends Item>> extras = EXTRA_TABS.get(tab);
        if (extras == null) return false;
        for (Supplier<? extends Item> extra : extras) {
            if (extra.get() == item) {
                items.add(Math.min(1, items.size()), new ItemStack(item));
                return true;
            }
        }
        return false;
    }
}
