package com.kuatrogs.betterchests;

import com.hypixel.hytale.protocol.ItemResourceType;
import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import com.hypixel.hytale.server.core.inventory.Inventory;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Counts and consumes chest upgrade materials (ingots + any wood type) across the player's
 * inventory (hotbar + storage) and the target chest itself, mirroring Hytale's Workbench.
 */
public final class ChestMaterialService {

    private ChestMaterialService() {
    }

    public record MaterialCheck(
            int ingotsHave,
            int ingotsNeed,
            int woodHave,
            int woodNeed
    ) {
        public boolean hasEnoughIngots() {
            return ingotsHave >= ingotsNeed;
        }

        public boolean hasEnoughWood() {
            return woodHave >= woodNeed;
        }

        public boolean canAfford() {
            return hasEnoughIngots() && hasEnoughWood();
        }
    }

    public static boolean isAnyWood(ItemStack stack) {
        if (ItemStack.isEmpty(stack)) {
            return false;
        }
        Item item = stack.getItem();
        if (item != null && item.getResourceTypes() != null) {
            for (ItemResourceType rt : item.getResourceTypes()) {
                if (rt != null && rt.id != null) {
                    if (ChestTier.WOOD_RESOURCE_TYPE.equals(rt.id) || rt.id.startsWith("Wood_")) {
                        return true;
                    }
                }
            }
        }
        String id = stack.getItemId();
        if (id == null || !id.startsWith("Wood_")) {
            return false;
        }
        return id.contains("Trunk")
                || id.contains("Log")
                || id.contains("Planks")
                || id.contains("Beam")
                || id.endsWith("_Wood")
                || id.contains("Softwood")
                || id.contains("Hardwood")
                || id.contains("Darkwood")
                || id.contains("Lightwood")
                || id.contains("Deadwood")
                || id.contains("Redwood")
                || id.contains("Bamboo");
    }

    public static boolean isExactItem(ItemStack stack, String itemId) {
        return !ItemStack.isEmpty(stack) && itemId != null && itemId.equals(stack.getItemId());
    }

    public static MaterialCheck checkMaterials(
            Inventory playerInventory,
            ItemContainer chestContainer,
            ChestTier targetTier,
            int stepsNeeded
    ) {
        int ingotsNeed = targetTier.getIngotCostPerStep() * Math.max(1, stepsNeeded);
        int woodNeed = targetTier.getWoodCostPerStep() * Math.max(1, stepsNeeded);

        List<ItemContainer> sources = collectSources(playerInventory, chestContainer);
        String ingotId = targetTier.getIngotItemId();

        int ingotsHave = countMatching(sources, s -> isExactItem(s, ingotId));
        int woodHave = countMatching(sources, ChestMaterialService::isAnyWood);

        return new MaterialCheck(ingotsHave, ingotsNeed, woodHave, woodNeed);
    }

    /**
     * Atomically verifies and consumes the required ingots and wood from player inventory
     * (hotbar -> storage) and then the chest itself.
     */
    public static boolean consumeMaterials(
            Inventory playerInventory,
            ItemContainer chestContainer,
            ChestTier targetTier,
            int stepsNeeded
    ) {
        MaterialCheck check = checkMaterials(playerInventory, chestContainer, targetTier, stepsNeeded);
        if (!check.canAfford()) {
            return false;
        }

        List<ItemContainer> sources = collectSources(playerInventory, chestContainer);
        String ingotId = targetTier.getIngotItemId();

        consumeMatching(sources, s -> isExactItem(s, ingotId), check.ingotsNeed());
        consumeMatching(sources, ChestMaterialService::isAnyWood, check.woodNeed());
        return true;
    }

    private static List<ItemContainer> collectSources(Inventory playerInventory, ItemContainer chestContainer) {
        List<ItemContainer> sources = new ArrayList<>(3);
        if (playerInventory != null) {
            if (playerInventory.getHotbar() != null) {
                sources.add(playerInventory.getHotbar());
            }
            if (playerInventory.getStorage() != null) {
                sources.add(playerInventory.getStorage());
            }
        }
        if (chestContainer != null) {
            sources.add(chestContainer);
        }
        return sources;
    }

    private static int countMatching(List<ItemContainer> sources, Predicate<ItemStack> matcher) {
        int total = 0;
        for (ItemContainer container : sources) {
            short cap = container.getCapacity();
            for (short s = 0; s < cap; s++) {
                ItemStack stack = container.getItemStack(s);
                if (matcher.test(stack)) {
                    total += stack.getQuantity();
                }
            }
        }
        return total;
    }

    private static void consumeMatching(List<ItemContainer> sources, Predicate<ItemStack> matcher, int amount) {
        int remaining = amount;
        for (ItemContainer container : sources) {
            if (remaining <= 0) {
                return;
            }
            short cap = container.getCapacity();
            for (short s = 0; s < cap && remaining > 0; s++) {
                ItemStack stack = container.getItemStack(s);
                if (!matcher.test(stack)) {
                    continue;
                }
                int qty = stack.getQuantity();
                int take = Math.min(qty, remaining);
                if (take >= qty) {
                    container.removeItemStackFromSlot(s, false);
                } else {
                    container.setItemStackForSlot(s, stack.withQuantity(qty - take), false);
                }
                remaining -= take;
            }
        }
    }
}
