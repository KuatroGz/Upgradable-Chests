package com.kuatrogs.betterchests;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Pure, deterministic inventory transfer operations supporting multiplied stack limits
 * inside Better Chests (Thorium x2, Cobalt x3, Adamantite x4) while keeping player
 * inventory stacks strictly within vanilla base max stack sizes.
 */
public final class StackTransferService {

    private StackTransferService() {
    }

    public record SlotItem(String itemId, int quantity, int baseMaxStack, Object payload) {
        public SlotItem {
            Objects.requireNonNull(itemId, "itemId");
            if (quantity <= 0) {
                throw new IllegalArgumentException("quantity must be > 0");
            }
            if (baseMaxStack <= 0) {
                throw new IllegalArgumentException("baseMaxStack must be > 0");
            }
        }

        public SlotItem withQuantity(int newQuantity) {
            return new SlotItem(itemId, newQuantity, baseMaxStack, payload);
        }
    }

    public interface SlotStorage {
        int size();

        SlotItem get(int slot);

        void set(int slot, SlotItem item);

        boolean canStack(SlotItem a, SlotItem b);
    }

    public static int effectiveMaxStack(int baseMaxStack, int stackMultiplier) {
        if (baseMaxStack <= 1 || stackMultiplier <= 1) {
            return baseMaxStack;
        }
        return baseMaxStack * stackMultiplier;
    }

    /**
     * Inserts as much of {@code incoming} as possible into {@code target} using {@code multiplier}.
     * Returns the remaining uninserted {@link SlotItem}, or {@code null} if fully inserted.
     */
    public static SlotItem insert(SlotStorage target, SlotItem incoming, int multiplier) {
        if (incoming == null) {
            return null;
        }
        int remaining = incoming.quantity();
        int maxStack = effectiveMaxStack(incoming.baseMaxStack(), multiplier);

        // Pass 1: merge into existing matching stacks
        for (int i = 0; i < target.size() && remaining > 0; i++) {
            SlotItem existing = target.get(i);
            if (existing != null && existing.quantity() < maxStack && target.canStack(existing, incoming)) {
                int space = maxStack - existing.quantity();
                int toAdd = Math.min(space, remaining);
                target.set(i, existing.withQuantity(existing.quantity() + toAdd));
                remaining -= toAdd;
            }
        }

        // Pass 2: fill empty slots
        for (int i = 0; i < target.size() && remaining > 0; i++) {
            if (target.get(i) == null) {
                int toPlace = Math.min(maxStack, remaining);
                target.set(i, incoming.withQuantity(toPlace));
                remaining -= toPlace;
            }
        }

        return remaining > 0 ? incoming.withQuantity(remaining) : null;
    }

    /**
     * Moves one slot from player inventory into chest (using chest stack multiplier).
     */
    public static boolean depositSlot(SlotStorage playerInv, int playerSlot, SlotStorage chest, int chestMultiplier) {
        SlotItem item = playerInv.get(playerSlot);
        if (item == null) {
            return false;
        }
        SlotItem leftover = insert(chest, item, chestMultiplier);
        if (leftover == null) {
            playerInv.set(playerSlot, null);
            return true;
        }
        if (leftover.quantity() != item.quantity()) {
            playerInv.set(playerSlot, leftover);
            return true;
        }
        return false;
    }

    /**
     * Moves items from a chest slot into player inventory (always capped at baseMaxStack x1).
     * If {@code singleStandardStackOnly} is true, extracts at most one vanilla stack (e.g., 100 from 200).
     */
    public static boolean withdrawSlot(
            SlotStorage chest,
            int chestSlot,
            SlotStorage playerInv,
            boolean singleStandardStackOnly
    ) {
        SlotItem chestItem = chest.get(chestSlot);
        if (chestItem == null) {
            return false;
        }
        int toMove = singleStandardStackOnly
                ? Math.min(chestItem.quantity(), chestItem.baseMaxStack())
                : chestItem.quantity();

        SlotItem moving = chestItem.withQuantity(toMove);
        SlotItem leftover = insert(playerInv, moving, 1);

        int moved = toMove - (leftover == null ? 0 : leftover.quantity());
        if (moved <= 0) {
            return false;
        }

        int newChestQty = chestItem.quantity() - moved;
        chest.set(chestSlot, newChestQty > 0 ? chestItem.withQuantity(newChestQty) : null);
        return true;
    }

    /**
     * Deposits all items from player inventory into chest.
     */
    public static int depositAll(SlotStorage playerInv, SlotStorage chest, int chestMultiplier) {
        int movedSlots = 0;
        for (int i = 0; i < playerInv.size(); i++) {
            if (depositSlot(playerInv, i, chest, chestMultiplier)) {
                movedSlots++;
            }
        }
        return movedSlots;
    }

    /**
     * Takes as many items as fit from chest into player inventory (splitting oversized stacks to vanilla max).
     */
    public static int takeAll(SlotStorage chest, SlotStorage playerInv) {
        int movedSlots = 0;
        for (int i = 0; i < chest.size(); i++) {
            if (withdrawSlot(chest, i, playerInv, false)) {
                movedSlots++;
            }
        }
        return movedSlots;
    }

    /**
     * Quick Stack: moves items from player inventory that already exist in the chest.
     */
    public static int quickStack(SlotStorage playerInv, SlotStorage chest, int chestMultiplier) {
        int movedSlots = 0;
        for (int i = 0; i < playerInv.size(); i++) {
            SlotItem candidate = playerInv.get(i);
            if (candidate == null) {
                continue;
            }
            if (containsMatchingItem(chest, candidate)) {
                if (depositSlot(playerInv, i, chest, chestMultiplier)) {
                    movedSlots++;
                }
            }
        }
        return movedSlots;
    }

    /**
     * Sorts and compacts all items in a chest, merging stacks up to baseMaxStack * chestMultiplier.
     */
    public static void sortAndCompact(SlotStorage chest, int chestMultiplier) {
        List<SlotItem> compacted = new ArrayList<>();
        for (int i = 0; i < chest.size(); i++) {
            SlotItem item = chest.get(i);
            if (item == null) {
                continue;
            }
            int remaining = item.quantity();
            int maxStack = effectiveMaxStack(item.baseMaxStack(), chestMultiplier);
            for (int j = 0; j < compacted.size() && remaining > 0; j++) {
                SlotItem existing = compacted.get(j);
                if (existing.quantity() < maxStack && chest.canStack(existing, item)) {
                    int add = Math.min(maxStack - existing.quantity(), remaining);
                    compacted.set(j, existing.withQuantity(existing.quantity() + add));
                    remaining -= add;
                }
            }
            while (remaining > 0) {
                int chunk = Math.min(maxStack, remaining);
                compacted.add(item.withQuantity(chunk));
                remaining -= chunk;
            }
        }

        compacted.sort(Comparator.comparing(SlotItem::itemId)
                .thenComparing(Comparator.comparingInt(SlotItem::quantity).reversed()));

        for (int i = 0; i < chest.size(); i++) {
            chest.set(i, i < compacted.size() ? compacted.get(i) : null);
        }
    }

    /**
     * Splits an oversized chest stack into vanilla-safe stacks (each <= baseMaxStack) for safe world drops.
     */
    public static List<SlotItem> splitToStandardStacks(SlotItem item) {
        List<SlotItem> result = new ArrayList<>();
        if (item == null) {
            return result;
        }
        int remaining = item.quantity();
        int max = item.baseMaxStack();
        while (remaining > 0) {
            int chunk = Math.min(max, remaining);
            result.add(item.withQuantity(chunk));
            remaining -= chunk;
        }
        return result;
    }

    private static boolean containsMatchingItem(SlotStorage chest, SlotItem candidate) {
        for (int i = 0; i < chest.size(); i++) {
            SlotItem existing = chest.get(i);
            if (existing != null && chest.canStack(existing, candidate)) {
                return true;
            }
        }
        return false;
    }
}
