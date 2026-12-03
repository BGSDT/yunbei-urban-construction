package com.beigu.yunbeiuc.api.registry;


public final class RegistrationContext {
    private static final ThreadLocal<String> ITEM_NAME = new ThreadLocal<>();

    private RegistrationContext() {
    }

    public static void beginItem(String name) {
        ITEM_NAME.set(name);
    }

    public static void endItem() {
        ITEM_NAME.remove();
    }

    public static String currentItem() {
        return ITEM_NAME.get();
    }
}
