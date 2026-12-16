package com.kuatrogs.betterchests;

import com.kuatrogs.betterchests.StackTransferService.SlotItem;
import com.kuatrogs.betterchests.StackTransferService.SlotStorage;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class StackTransferServiceTest {

    private static final class ArrayStorage implements SlotStorage {
        private final SlotItem[] slots;

        ArrayStorage(int size) {
            this.slots = new SlotItem[size];
        }

        @Override
        public int size() {
            return slots.length;
        }

        @Override
        public SlotItem get(int slot) {
            return slots[slot];
        }

        @Override
        public void set(int slot, SlotItem item) {
            slots[slot] = item;
        }

        @Override
        public boolean canStack(SlotItem a, SlotItem b) {
            return a.itemId().equals(b.itemId());
        }
    }

    @Test
    void thoriumDoublesStackSizeForMaterialsAndOres() {
        ArrayStorage chest = new ArrayStorage(36);
        assertNull(StackTransferService.insert(chest, new SlotItem("Wood", 100, 100, null), 2));
        assertNull(StackTransferService.insert(chest, new SlotItem("Wood", 100, 100, null), 2));
        assertEquals(200, chest.get(0).quantity());
        assertNull(chest.get(1));

        assertNull(StackTransferService.insert(chest, new SlotItem("Ore_Iron", 25, 25, null), 2));
        assertNull(StackTransferService.insert(chest, new SlotItem("Ore_Iron", 25, 25, null), 2));
        assertEquals(50, chest.get(1).quantity());
    }

    @Test
    void cobaltAndAdamantiteScaleStacks3xAnd4x() {
        ArrayStorage cobalt = new ArrayStorage(36);
        for (int i = 0; i < 3; i++) {
            assertNull(StackTransferService.insert(cobalt, new SlotItem("Stone", 100, 100, null), 3));
        }
        assertEquals(300, cobalt.get(0).quantity());

        ArrayStorage adamantite = new ArrayStorage(36);
        for (int i = 0; i < 4; i++) {
            assertNull(StackTransferService.insert(adamantite, new SlotItem("Ore_Copper", 25, 25, null), 4));
        }
        assertEquals(100, adamantite.get(0).quantity());
    }

    @Test
    void nonStackableToolsStayAtOneEvenInAdamantite() {
        ArrayStorage chest = new ArrayStorage(36);
        assertNull(StackTransferService.insert(chest, new SlotItem("Sword_Iron", 1, 1, null), 4));
        assertNull(StackTransferService.insert(chest, new SlotItem("Sword_Iron", 1, 1, null), 4));
        assertEquals(1, chest.get(0).quantity());
        assertEquals(1, chest.get(1).quantity());
    }

    @Test
    void withdrawingFromOversizedStackRespectsPlayerVanillaMaxStack() {
        ArrayStorage chest = new ArrayStorage(36);
        ArrayStorage player = new ArrayStorage(36);
        chest.set(0, new SlotItem("Wood", 250, 100, null));

        // Single click extracts 1 vanilla stack (100), leaving 150 in chest
        assertTrue(StackTransferService.withdrawSlot(chest, 0, player, true));
        assertEquals(100, player.get(0).quantity());
        assertEquals(150, chest.get(0).quantity());

        // Take all splits remaining 150 into 100 + 50 in player inventory
        assertEquals(1, StackTransferService.takeAll(chest, player));
        assertNull(chest.get(0));
        assertEquals(100, player.get(1).quantity());
        assertEquals(50, player.get(2).quantity());
    }

    @Test
    void quickStackAndSortCompactWithMultiplier() {
        ArrayStorage chest = new ArrayStorage(10);
        ArrayStorage player = new ArrayStorage(10);

        chest.set(0, new SlotItem("Ore_Iron", 20, 25, null));
        chest.set(2, new SlotItem("Ore_Iron", 25, 25, null));
        player.set(0, new SlotItem("Ore_Iron", 25, 25, null));
        player.set(1, new SlotItem("Dirt", 50, 100, null));

        int moved = StackTransferService.quickStack(player, chest, 4);
        assertEquals(1, moved);
        assertNull(player.get(0));
        assertNotNull(player.get(1)); // Dirt not in chest, stays in player inv

        StackTransferService.sortAndCompact(chest, 4);
        assertEquals(70, chest.get(0).quantity());
        assertNull(chest.get(1));
    }

    @Test
    void splitToStandardStacksBreaksOversizedStacksForSafeDrops() {
        List<SlotItem> drops = StackTransferService.splitToStandardStacks(new SlotItem("Wood", 350, 100, null));
        assertEquals(4, drops.size());
        assertEquals(100, drops.get(0).quantity());
        assertEquals(100, drops.get(1).quantity());
        assertEquals(100, drops.get(2).quantity());
        assertEquals(50, drops.get(3).quantity());
    }
}
