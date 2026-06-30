package net.zic.guildengine.features.treasury;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


public final class OrganizationTreasury {

    public static final Codec<OrganizationTreasury> CODEC =
            RecordCodecBuilder.create(instance -> instance.group(
                    TreasurySlot.CODEC.listOf()
                            .optionalFieldOf("slots", List.of())
                            .forGetter(OrganizationTreasury::slotsForSaving)
            ).apply(instance, OrganizationTreasury::new));

    private final Map<Integer, ItemStack> stacks = new LinkedHashMap<>();

    private OrganizationTreasury(List<TreasurySlot> savedSlots) {
        for (TreasurySlot slot : savedSlots) {
            if (slot.slot() >= 0 && !slot.stack().isEmpty()) {
                stacks.put(slot.slot(), slot.stack().copy());
            }
        }
    }

    public static OrganizationTreasury empty() {
        return new OrganizationTreasury(List.of());
    }

    public OrganizationTreasury copy() {
        return new OrganizationTreasury(slotsForSaving());
    }

    public List<TreasurySlot> occupiedSlots(int capacity) {
        List<TreasurySlot> visible = new ArrayList<>();

        for (Map.Entry<Integer, ItemStack> entry : stacks.entrySet()) {
            if (entry.getKey() >= 0 && entry.getKey() < capacity && !entry.getValue().isEmpty()) {
                visible.add(new TreasurySlot(entry.getKey(), entry.getValue()));
            }
        }

        visible.sort(java.util.Comparator.comparingInt(TreasurySlot::slot));
        return List.copyOf(visible);
    }

    public int occupiedSlotCount(int capacity) {
        return occupiedSlots(capacity).size();
    }

    public int itemCount(int capacity) {
        return occupiedSlots(capacity).stream()
                .mapToInt(slot -> slot.stack().getCount())
                .sum();
    }


    public ItemStack insert(ItemStack input, int capacity) {
        return insert(input, capacity, input.getMaxStackSize());
    }

    public ItemStack insert(ItemStack input, int capacity, int stackLimit) {
        ItemStack remaining = input.copy();

        if (remaining.isEmpty() || capacity <= 0 || stackLimit <= 0) {
            return remaining;
        }

        for (int slot = 0; slot < capacity && !remaining.isEmpty(); slot++) {
            ItemStack stored = stacks.get(slot);

            if (stored == null || stored.isEmpty()
                    || !ItemStack.isSameItemSameComponents(stored, remaining)
                    || stored.getCount() >= slotLimit(stored, stackLimit)) {
                continue;
            }

            int moved = Math.min(
                    remaining.getCount(),
                    slotLimit(stored, stackLimit) - stored.getCount()
            );

            stored.grow(moved);
            remaining.shrink(moved);
        }

        for (int slot = 0; slot < capacity && !remaining.isEmpty(); slot++) {
            ItemStack stored = stacks.get(slot);

            if (stored != null && !stored.isEmpty()) {
                continue;
            }

            int moved = Math.min(remaining.getCount(), slotLimit(remaining, stackLimit));
            ItemStack deposited = remaining.copy();
            deposited.setCount(moved);
            stacks.put(slot, deposited);
            remaining.shrink(moved);
        }

        return remaining;
    }

    public ItemStack extract(int slot, int capacity) {
        if (slot < 0 || slot >= capacity) {
            return ItemStack.EMPTY;
        }

        ItemStack stack = stacks.remove(slot);
        return stack == null ? ItemStack.EMPTY : stack;
    }


    public ItemStack extractUpTo(int slot, int amount, int capacity) {
        if (slot < 0 || slot >= capacity || amount <= 0) {
            return ItemStack.EMPTY;
        }

        ItemStack stored = stacks.get(slot);
        if (stored == null || stored.isEmpty()) {
            return ItemStack.EMPTY;
        }

        return extractAmount(slot, Math.min(amount, stored.getCount()), capacity);
    }

    public ItemStack extractAmount(int slot, int amount, int capacity) {
        if (slot < 0 || slot >= capacity || amount <= 0) {
            return ItemStack.EMPTY;
        }

        ItemStack stored = stacks.get(slot);
        if (stored == null || stored.isEmpty() || amount > stored.getCount()) {
            return ItemStack.EMPTY;
        }

        ItemStack extracted = stored.copy();
        extracted.setCount(amount);
        stored.shrink(amount);
        if (stored.isEmpty()) {
            stacks.remove(slot);
        }
        return extracted;
    }

    public boolean canInsertFully(ItemStack input, int capacity) {
        return canInsertFully(input, capacity, input.getMaxStackSize());
    }

    public boolean canInsertFully(ItemStack input, int capacity, int stackLimit) {
        if (input.isEmpty()) {
            return true;
        }
        return copy().insert(input, capacity, stackLimit).isEmpty();
    }

    public int countItem(Item item, int capacity) {
        return occupiedSlots(capacity).stream()
                .map(TreasurySlot::stack)
                .filter(stack -> stack.is(item))
                .mapToInt(ItemStack::getCount)
                .sum();
    }

    public boolean extractItem(Item item, int amount, int capacity) {
        if (amount <= 0 || countItem(item, capacity) < amount) {
            return false;
        }

        int remaining = amount;
        for (int slot = 0; slot < capacity && remaining > 0; slot++) {
            ItemStack stored = stacks.get(slot);
            if (stored == null || stored.isEmpty() || !stored.is(item)) {
                continue;
            }

            int removed = Math.min(remaining, stored.getCount());
            stored.shrink(removed);
            remaining -= removed;
            if (stored.isEmpty()) {
                stacks.remove(slot);
            }
        }

        return remaining == 0;
    }

    private static int slotLimit(ItemStack stack, int stackLimit) {
        return stack.getMaxStackSize() <= 1 ? 1 : Math.max(stack.getMaxStackSize(), stackLimit);
    }

    private List<TreasurySlot> slotsForSaving() {
        List<TreasurySlot> saved = new ArrayList<>();

        for (Map.Entry<Integer, ItemStack> entry : stacks.entrySet()) {
            if (!entry.getValue().isEmpty()) {
                saved.add(new TreasurySlot(entry.getKey(), entry.getValue()));
            }
        }

        saved.sort(java.util.Comparator.comparingInt(TreasurySlot::slot));
        return List.copyOf(saved);
    }
}
