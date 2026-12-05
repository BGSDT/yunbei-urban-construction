package com.beigu.yunbeiuc.item;

import com.beigu.yunbeiuc.YunbeiUrbanConstruction;
import com.beigu.yunbeiuc.api.item.CreativeTabHandle;
import com.beigu.yunbeiuc.api.mapper.VersionServices;
import com.beigu.yunbeiuc.api.resource.Id;
import com.beigu.yunbeiuc.api.resource.IdAdapter;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.Supplier;

public final class ModItemGroups {
    public static final CreativeTabHandle YUNBEIUC_MUNICIPAL_GROUP = VersionServices.creativeTabs().create(
            VersionServices.resources().create(YunbeiUrbanConstruction.MOD_ID, "municipal"),
            () -> new ItemStack(ModItems.ROAD_FLOWER_BOX_2.get()));

    public static final CreativeTabHandle YUNBEIUC_ROAD_GROUP = VersionServices.creativeTabs().create(
            VersionServices.resources().create(YunbeiUrbanConstruction.MOD_ID, "rb"),
            () -> new ItemStack(ModItems.ROAD_WITH_WHITE_DOUBLE_LINE.get()));

    public static final CreativeTabHandle YUNBEIUC_SIGN_GROUP = VersionServices.creativeTabs().create(
            VersionServices.resources().create(YunbeiUrbanConstruction.MOD_ID, "sign"),
            () -> new ItemStack(ModItems.SIGN_SPEED_LIMIT_005.get()));

    public static final CreativeTabHandle YUNBEIUC_WAND_GROUP = VersionServices.creativeTabs().create(
            VersionServices.resources().create(YunbeiUrbanConstruction.MOD_ID, "wand"),
            () -> new ItemStack(ModItems.WAND.get()));

    private ModItemGroups() {
    }

    public static void init() {
        // 路牌魔杖同时出现在魔杖页与道路标识页，并固定为第二个位置。
        placeSecond(ModItems.ALL_SIGN_ITEMS, ModItems.SIGN_WAND);
        placeSecond(ModItems.ALL_WAND_ITEMS, ModItems.SIGN_WAND);
        VersionServices.creativeTabs().registerTabs();
        VersionServices.creativeTabs().append(YUNBEIUC_MUNICIPAL_GROUP, ModItems.ALL_MUNICIPAL_ITEMS);
        VersionServices.creativeTabs().append(YUNBEIUC_ROAD_GROUP, ModItems.ALL_ROAD_ITEMS);
        VersionServices.creativeTabs().append(YUNBEIUC_SIGN_GROUP, ModItems.ALL_SIGN_ITEMS);
        VersionServices.creativeTabs().append(YUNBEIUC_WAND_GROUP, ModItems.ALL_WAND_ITEMS);
        // 旧版本没有 append API，需要物品自行补进魔杖页。
        VersionServices.creativeTabs().addTabItem(YUNBEIUC_WAND_GROUP, ModItems.SIGN_WAND);
    }

    private static void placeSecond(List<Supplier<? extends Item>> list,
                                    Supplier<? extends Item> item) {
        list.remove(item);
        if (list.isEmpty()) {
            list.add(item);
        } else {
            list.add(1, item);
        }
    }
}
