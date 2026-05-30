package net.zic.guildengine.util;

public final class PlayerInventorySlots {

    public static final int MAIN_INVENTORY_SIZE = 36;

    private PlayerInventorySlots() {
    }

    public static boolean isMainInventorySlot(int slot) {
        return slot >= 0 && slot < MAIN_INVENTORY_SIZE;
    }
}
