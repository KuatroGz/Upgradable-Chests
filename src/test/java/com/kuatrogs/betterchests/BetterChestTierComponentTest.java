package com.kuatrogs.betterchests;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class BetterChestTierComponentTest {

    @Test
    void smallChestRequiresOneKitPerTierAndDoubleChestRequiresTwo() {
        BetterChestTierComponent small = new BetterChestTierComponent(ChestTier.WOOD, false);
        assertEquals(1, small.requiredKitsPerTier());
        assertEquals(ChestTier.WOOD, small.getEffectiveTier());
        assertEquals(Optional.of(ChestTier.COPPER), small.getNextTier());

        BetterChestTierComponent smallCopper = small.withAddedKit(ChestTier.COPPER);
        assertEquals(ChestTier.COPPER, smallCopper.getEffectiveTier());
        assertEquals(1, smallCopper.getInstalledKits(ChestTier.COPPER));
        assertEquals(22, smallCopper.getCapacity());

        BetterChestTierComponent smallIron = smallCopper.withAddedKit(ChestTier.IRON);
        assertEquals(ChestTier.IRON, smallIron.getEffectiveTier());
        assertEquals(27, smallIron.getCapacity());
        assertEquals(3, smallIron.getRows());

        BetterChestTierComponent dbl = new BetterChestTierComponent(ChestTier.WOOD, true);
        assertEquals(2, dbl.requiredKitsPerTier());
        assertEquals(ChestTier.WOOD, dbl.getEffectiveTier());

        BetterChestTierComponent dblHalf = dbl.withAddedKit(ChestTier.COPPER);
        assertEquals(ChestTier.WOOD, dblHalf.getEffectiveTier());
        assertEquals(1, dblHalf.getInstalledKits(ChestTier.COPPER));
        assertEquals(1, dblHalf.getMissingKits(ChestTier.COPPER));
        assertEquals(40, dblHalf.getCapacity());
        assertEquals(Optional.of(ChestTier.COPPER), dblHalf.getNextTier());

        BetterChestTierComponent dblCopper = dblHalf.withAddedKit(ChestTier.COPPER);
        assertEquals(ChestTier.COPPER, dblCopper.getEffectiveTier());
        assertEquals(2, dblCopper.getInstalledKits(ChestTier.COPPER));
        assertEquals(0, dblCopper.getMissingKits(ChestTier.COPPER));
        assertEquals(45, dblCopper.getCapacity());
        assertEquals(5, dblCopper.getRows());
        assertEquals(Optional.of(ChestTier.IRON), dblCopper.getNextTier());

        BetterChestTierComponent dblIronHalf = dblCopper.withAddedKit(ChestTier.IRON);
        assertEquals(49, dblIronHalf.getCapacity());

        BetterChestTierComponent dblIronFull = dblIronHalf.withAddedKit(ChestTier.IRON);
        assertEquals(ChestTier.IRON, dblIronFull.getEffectiveTier());
        assertEquals(54, dblIronFull.getCapacity());
        assertEquals(6, dblIronFull.getRows());
    }

    @Test
    void mergingCopperSmallAndWoodSmallPreservesOneCopperKit() {
        BetterChestTierComponent copperSmall = new BetterChestTierComponent(ChestTier.COPPER, false);
        BetterChestTierComponent merged = copperSmall.mergedWith(null, true);

        assertTrue(merged.isLarge());
        assertEquals(ChestTier.WOOD, merged.getEffectiveTier());
        assertEquals(1, merged.getInstalledKits(ChestTier.COPPER));
        assertEquals(1, merged.getMissingKits(ChestTier.COPPER));
        assertEquals(40, merged.getCapacity());

        // Adding 1 more Copper kit completes Copper Large
        BetterChestTierComponent completed = merged.withAddedKit(ChestTier.COPPER);
        assertEquals(ChestTier.COPPER, completed.getEffectiveTier());
    }

    @Test
    void mergingTwoCopperSmallsImmediatelyProducesCopperLarge() {
        BetterChestTierComponent left = new BetterChestTierComponent(ChestTier.COPPER, false);
        BetterChestTierComponent right = new BetterChestTierComponent(ChestTier.COPPER, false);
        BetterChestTierComponent merged = left.mergedWith(right, true);

        assertTrue(merged.isLarge());
        assertEquals(ChestTier.COPPER, merged.getEffectiveTier());
        assertEquals(2, merged.getInstalledKits(ChestTier.COPPER));
    }

    @Test
    void mergingIronSmallAndWoodSmallPreservesBothCopperAndIronKits() {
        BetterChestTierComponent ironSmall = new BetterChestTierComponent(ChestTier.IRON, false);
        BetterChestTierComponent merged = ironSmall.mergedWith(null, true);

        assertEquals(ChestTier.WOOD, merged.getEffectiveTier());
        assertEquals(1, merged.getInstalledKits(ChestTier.COPPER));
        assertEquals(1, merged.getInstalledKits(ChestTier.IRON));

        // Add 1 Copper -> activates Copper Large while keeping 1/2 Iron
        BetterChestTierComponent afterCopper = merged.withAddedKit(ChestTier.COPPER);
        assertEquals(ChestTier.COPPER, afterCopper.getEffectiveTier());
        assertEquals(1, afterCopper.getInstalledKits(ChestTier.IRON));
        assertEquals(Optional.of(ChestTier.IRON), afterCopper.getNextTier());

        // Add 1 Iron -> activates Iron Large
        BetterChestTierComponent afterIron = afterCopper.withAddedKit(ChestTier.IRON);
        assertEquals(ChestTier.IRON, afterIron.getEffectiveTier());
    }

    @Test
    void clearAllKitsResetsInstalledCounts() {
        BetterChestTierComponent comp = new BetterChestTierComponent(ChestTier.IRON, true);
        assertTrue(comp.hasAnyInstalledKits());
        comp.clearAllKits();
        assertFalse(comp.hasAnyInstalledKits());
        assertEquals(ChestTier.WOOD, comp.getEffectiveTier());
    }

    @Test
    void formatsTierHudBadgeTextClearly() {
        BetterChestTierComponent halfCopper = new BetterChestTierComponent(ChestTier.WOOD, true).withAddedKit(ChestTier.COPPER);
        assertEquals("WOOD TIER  •  4 ROWS  •  COPPER (1/2)  •  SHIFT+CLICK: UPGRADE", ChestTierHud.formatBadgeText(halfCopper));

        BetterChestTierComponent thorium = new BetterChestTierComponent(ChestTier.THORIUM, true);
        assertEquals("THORIUM TIER  •  STACK x2  •  6 ROWS  •  SHIFT+CLICK: UPGRADE", ChestTierHud.formatBadgeText(thorium));

        BetterChestTierComponent adamantite = new BetterChestTierComponent(ChestTier.ADAMANTITE, true);
        assertEquals("ADAMANTITE TIER  •  STACK x4  •  6 ROWS", ChestTierHud.formatBadgeText(adamantite));
    }
}
