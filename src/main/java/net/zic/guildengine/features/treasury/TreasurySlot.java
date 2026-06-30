package net.zic.guildengine.features.treasury;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStack;


public record TreasurySlot(int slot, ItemStack stack) {

    public static final Codec<TreasurySlot> CODEC =
            RecordCodecBuilder.create(instance -> instance.group(
                    Codec.INT.fieldOf("slot").forGetter(TreasurySlot::slot),
                    ItemStack.CODEC.fieldOf("stack").forGetter(TreasurySlot::stack)
            ).apply(instance, TreasurySlot::new));

    public TreasurySlot {
        stack = stack.copy();
    }
}
