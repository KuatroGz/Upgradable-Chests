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
    void capsRowsAtIronAndAppliesStackMultipliers() {
        assertEquals(2, ChestTier.WOOD.getRows(false));
        assertEquals(4, ChestTier.WOOD.getRows(true));
        assertEquals(3, ChestTier.COPPER.getRows(false));
        assertEquals(6, ChestTier.COPPER.getRows(true));
        assertEquals(4, ChestTier.IRON.getRows(false));
        assertEquals(8, ChestTier.IRON.getRows(true));

        assertEquals(200, ChestTier.THORIUM.effectiveMaxStack(100));
        assertEquals(50, ChestTier.THORIUM.effectiveMaxStack(25));
        assertEquals(1, ChestTier.THORIUM.effectiveMaxStack(1));

        assertEquals(300, ChestTier.COBALT.effectiveMaxStack(100));
        assertEquals(400, ChestTier.ADAMANTITE.effectiveMaxStack(100));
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
