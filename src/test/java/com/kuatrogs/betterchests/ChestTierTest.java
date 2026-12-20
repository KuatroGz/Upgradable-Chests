package com.kuatrogs.betterchests;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ChestTierTest {

    @Test
    void enforcesStrictSequentialUpgradesWithoutSkipping() {
        assertTrue(ChestTier.WOOD.canUpgradeTo(ChestTier.COPPER));
        assertTrue(ChestTier.COPPER.canUpgradeTo(ChestTier.IRON));
        assertTrue(ChestTier.IRON.canUpgradeTo(ChestTier.THORIUM));
        assertTrue(ChestTier.THORIUM.canUpgradeTo(ChestTier.COBALT));
        assertTrue(ChestTier.COBALT.canUpgradeTo(ChestTier.ADAMANTITE));

        assertFalse(ChestTier.WOOD.canUpgradeTo(ChestTier.IRON));
        assertFalse(ChestTier.IRON.canUpgradeTo(ChestTier.ADAMANTITE));
        assertFalse(ChestTier.COPPER.canUpgradeTo(ChestTier.THORIUM));
        assertFalse(ChestTier.IRON.canUpgradeTo(ChestTier.COBALT));

        assertFalse(ChestTier.IRON.canUpgradeTo(ChestTier.IRON));
        assertFalse(ChestTier.ADAMANTITE.canUpgradeTo(ChestTier.COBALT));
        assertFalse(ChestTier.ADAMANTITE.canUpgradeTo(null));
    }

    @Test
    void definesDirectMaterialCostsAndTierLabels() {
        assertEquals("WOOD TIER", ChestTier.WOOD.getTierLabel());
        assertEquals(0, ChestTier.WOOD.getIngotCostPerStep());
        assertEquals(0, ChestTier.WOOD.getWoodCostPerStep());

        assertEquals("COPPER TIER", ChestTier.COPPER.getTierLabel());
        assertEquals("COPPER TIER REQUIREMENTS", ChestTier.COPPER.getRequirementsTitle());
        assertEquals("Ingredient_Bar_Copper", ChestTier.COPPER.getIngotItemId());
        assertEquals("UpgradableChest_Upgrade_Kit_Copper", ChestTier.COPPER.getUpgradeKitItemId());
        assertEquals(java.util.Optional.of(ChestTier.COPPER), ChestTier.fromUpgradeKitItemId("UpgradableChest_Upgrade_Kit_Copper"));
        assertEquals(20, ChestTier.COPPER.getIngotCostPerStep());
        assertEquals(10, ChestTier.COPPER.getWoodCostPerStep());

        assertEquals("ADAMANTITE TIER", ChestTier.ADAMANTITE.getTierLabel());
        assertEquals("ADAMANTITE TIER REQUIREMENTS", ChestTier.ADAMANTITE.getRequirementsTitle());
        assertEquals("Ingredient_Bar_Adamantite", ChestTier.ADAMANTITE.getIngotItemId());
        assertEquals(20, ChestTier.ADAMANTITE.getIngotCostPerStep());
        assertEquals(10, ChestTier.ADAMANTITE.getWoodCostPerStep());
    }

    @Test
    void capsRowsAtSixAndAppliesStackMultipliers() {
        assertEquals(18, ChestTier.WOOD.getSmallCapacity());
        assertEquals(36, ChestTier.WOOD.getLargeCapacity());
        assertEquals(22, ChestTier.COPPER.getSmallCapacity());
        assertEquals(45, ChestTier.COPPER.getLargeCapacity());
        assertEquals(27, ChestTier.IRON.getSmallCapacity());
        assertEquals(54, ChestTier.IRON.getLargeCapacity());

        assertEquals(2, ChestTier.WOOD.getRows(false));
        assertEquals(4, ChestTier.WOOD.getRows(true));
        assertEquals(5, ChestTier.COPPER.getRows(true));
        assertEquals(3, ChestTier.IRON.getRows(false));
        assertEquals(6, ChestTier.IRON.getRows(true));

        // Partial 1/2 kit progression on double chests (+4 first kit, +5 second kit)
        assertEquals(40, new BetterChestTierComponent(true, 1, 0, 0, 0, 0).getCapacity());
        assertEquals(45, new BetterChestTierComponent(true, 2, 0, 0, 0, 0).getCapacity());
        assertEquals(49, new BetterChestTierComponent(true, 2, 1, 0, 0, 0).getCapacity());
        assertEquals(54, new BetterChestTierComponent(true, 2, 2, 0, 0, 0).getCapacity());
        assertEquals(22, new BetterChestTierComponent(false, 1, 0, 0, 0, 0).getCapacity());
        assertEquals(27, new BetterChestTierComponent(false, 1, 1, 0, 0, 0).getCapacity());

        assertEquals(200, ChestTier.THORIUM.effectiveMaxStack(100));
        assertEquals(50, ChestTier.THORIUM.effectiveMaxStack(25));
        assertEquals(1, ChestTier.THORIUM.effectiveMaxStack(1));

        assertEquals(300, ChestTier.COBALT.effectiveMaxStack(100));
        assertEquals(400, ChestTier.ADAMANTITE.effectiveMaxStack(100));

        // Half-step stack multipliers: Small x1.5 / x2 / x3, Double 1/2 x1.5 / x2.5 / x3.5, Double full x2 / x3 / x4
        assertEquals(3, new BetterChestTierComponent(ChestTier.THORIUM, false).getStackMultiplierHalfSteps());
        assertEquals(4, new BetterChestTierComponent(ChestTier.COBALT, false).getStackMultiplierHalfSteps());
        assertEquals(6, new BetterChestTierComponent(ChestTier.ADAMANTITE, false).getStackMultiplierHalfSteps());

        assertEquals(3, new BetterChestTierComponent(ChestTier.IRON, true).withAddedKit(ChestTier.THORIUM).getStackMultiplierHalfSteps());
        assertEquals(4, new BetterChestTierComponent(ChestTier.THORIUM, true).getStackMultiplierHalfSteps());
        assertEquals(5, new BetterChestTierComponent(ChestTier.THORIUM, true).withAddedKit(ChestTier.COBALT).getStackMultiplierHalfSteps());
        assertEquals(6, new BetterChestTierComponent(ChestTier.COBALT, true).getStackMultiplierHalfSteps());
        assertEquals(7, new BetterChestTierComponent(ChestTier.COBALT, true).withAddedKit(ChestTier.ADAMANTITE).getStackMultiplierHalfSteps());
        assertEquals(8, new BetterChestTierComponent(ChestTier.ADAMANTITE, true).getStackMultiplierHalfSteps());

        assertEquals(150, ChestTier.effectiveMaxStackForHalfSteps(100, 3));
        assertEquals(250, ChestTier.effectiveMaxStackForHalfSteps(100, 5));
        assertEquals(350, ChestTier.effectiveMaxStackForHalfSteps(100, 7));
        assertEquals("1.5", ChestTier.formatStackMultiplier(3));
        assertEquals("2", ChestTier.formatStackMultiplier(4));
        assertEquals("3.5", ChestTier.formatStackMultiplier(7));
        assertEquals("4", ChestTier.formatStackMultiplier(8));
    }

    @Test
    void resolvesPerFamilyStyleAndUpgradedBlockIds() {
        assertEquals("Crude", ChestTier.extractStyleFamily("Furniture_Crude_Chest_Small"));
        assertEquals("Crude", ChestTier.extractStyleFamily("UpgradableChest_Copper_Chest_Large"));
        assertEquals("Ancient", ChestTier.extractStyleFamily("Furniture_Ancient_Chest_Small"));
        assertEquals("Ancient", ChestTier.extractStyleFamily("UpgradableChest_Ancient_Iron_Chest_Large"));
        assertEquals("Human_Ruins", ChestTier.extractStyleFamily("Furniture_Human_Ruins_Chest_Large"));
        assertEquals("Human_Ruins", ChestTier.extractStyleFamily("UpgradableChest_Human_Ruins_Adamantite_Chest_Small"));
        assertEquals("Ancient", ChestTier.extractStyleFamily("*UpgradableChest_Ancient_Copper_Chest_Large_State_Definitions_CloseWindow"));
        assertEquals("Human_Ruins", ChestTier.extractStyleFamily("*Furniture_Human_Ruins_Chest_Large_State_Definitions_OpenWindow"));

        assertEquals("UpgradableChest_Copper_Chest_Small", ChestTier.COPPER.getBlockId("Crude", false));
        assertEquals("UpgradableChest_Ancient_Copper_Chest_Large", ChestTier.COPPER.getBlockId("Ancient", true));
        assertEquals("UpgradableChest_Human_Ruins_Thorium_Chest_Small", ChestTier.THORIUM.getBlockId("Human_Ruins", false));
    }
}
