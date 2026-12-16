package com.kuatrogs.betterchests;

import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;
import com.kuatrogs.betterchests.StackTransferService.SlotItem;
import com.kuatrogs.betterchests.StackTransferService.SlotStorage;

/**
 * Adapts a Hytale {@link ItemContainer} to {@link SlotStorage}, preserving item metadata,
 * durability, and quality while supporting multiplied stack counts inside Better Chests.
 */
public final class HytaleContainerAdapter implements SlotStorage {

    private final ItemContainer container;

    public HytaleContainerAdapter(ItemContainer container) {
        this.container = container;
    }

    @Override
    public int size() {
        return container.getCapacity();
    }

    @Override
    public SlotItem get(int slot) {
        ItemStack stack = container.getItemStack((short) slot);
        if (ItemStack.isEmpty(stack)) {
            return null;
        }
        int baseMax = resolveBaseMaxStack(stack);
        return new SlotItem(stack.getItemId(), stack.getQuantity(), baseMax, stack);
    }

    @Override
    public void set(int slot, SlotItem item) {
        if (item == null || item.quantity() <= 0) {
            container.removeItemStackFromSlot((short) slot, false);
            return;
        }
        ItemStack base = (ItemStack) item.payload();
        ItemStack updated = base.withQuantity(item.quantity());
        container.setItemStackForSlot((short) slot, updated, false);
    }

    @Override
    public boolean canStack(SlotItem a, SlotItem b) {
        if (a == null || b == null) {
            return false;
        }
        ItemStack stackA = (ItemStack) a.payload();
        ItemStack stackB = (ItemStack) b.payload();
        return ItemStack.isStackableWith(stackA, stackB);
    }

    public static int resolveBaseMaxStack(ItemStack stack) {
        Item item = stack.getItem();
        if (item == null) {
            return 100;
        }
        return Math.max(1, item.getMaxStack());
    }
}
