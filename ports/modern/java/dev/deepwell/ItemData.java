package dev.deepwell;

import java.util.function.Consumer;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;

/** The old custom keys stay together in minecraft:custom_data. Never mutate a shared component. */
public final class ItemData {
    private ItemData() {}

    public static boolean has(ItemStack stack) {
        return stack.contains(DataComponentTypes.CUSTOM_DATA);
    }
    public static NbtCompound read(ItemStack stack) {
        return stack.getOrDefault(DataComponentTypes.CUSTOM_DATA,NbtComponent.DEFAULT).copyNbt();
    }
    public static void write(ItemStack stack,NbtCompound data) {
        if (data.isEmpty()) stack.remove(DataComponentTypes.CUSTOM_DATA);
        else stack.set(DataComponentTypes.CUSTOM_DATA,NbtComponent.of(data));
    }
    public static void update(ItemStack stack,Consumer<NbtCompound> change) {
        var data=read(stack);
        change.accept(data);
        write(stack,data);
    }
    public static boolean unsuitable(ItemStack stack,RegistryWrapper.WrapperLookup registries,int budget) {
        if (stack.contains(DataComponentTypes.BLOCK_ENTITY_DATA) || stack.contains(DataComponentTypes.CONTAINER))
            return true;
        return stack.encode(registries).getSizeInBytes()>budget;
    }
}
