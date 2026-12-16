package com.kuatrogs.betterchests;

import com.hypixel.hytale.component.AddReason;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Holder;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.EntityEventSystem;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.event.events.ecs.BreakBlockEvent;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;
import com.hypixel.hytale.server.core.inventory.container.SimpleItemContainer;
import com.hypixel.hytale.server.core.modules.entity.item.ItemComponent;
import com.hypixel.hytale.server.core.universe.world.SetBlockSettings;
import com.hypixel.hytale.server.core.universe.world.chunk.BlockOperations;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkGrid;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;
import org.joml.Vector3i;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Handles breaking upgraded Better Chests safely:
 * <ol>
 *   <li>Fully upgraded chests (Small or Large): split any oversized x2/x3/x4 stacks to vanilla-safe
 *       sizes, while letting the block's own DropList drop 1 or 2 individual upgraded Small chests.</li>
 *   <li>Double chests with a partial (1/2) upgrade: cancel the vanilla 2x drop and cleanly drop
 *       all stored items + 1 upgraded Small chest (next tier) + 1 current-tier Small chest.</li>
 * </ol>
 */
public final class ChestBreakSafetySystem extends EntityEventSystem<EntityStore, BreakBlockEvent> {

    private final Query<EntityStore> query;

    public ChestBreakSafetySystem() {
        super(BreakBlockEvent.class);
        this.query = Player.getComponentType();
    }

    @Override
    public Query<EntityStore> getQuery() {
        return query;
    }

    @Override
    public void handle(
            int index,
            ArchetypeChunk<EntityStore> archetypeChunk,
            Store<EntityStore> store,
            CommandBuffer<EntityStore> commandBuffer,
            BreakBlockEvent event
    ) {
        if (event.isCancelled() || BetterChestTierComponent.getComponentType() == null) {
            return;
        }

        ChunkGrid chunkGrid = event.getChunkGrid();
        ChestBlockHelper.ResolvedChest resolved = ChestBlockHelper.resolve(chunkGrid, event.getTargetBlock());
        if (resolved == null) {
            return;
        }

        BetterChestTierComponent tierComp = chunkGrid.getStore().getComponent(
                resolved.blockEntityRef(),
                BetterChestTierComponent.getComponentType()
        );
        if (tierComp == null) {
            return;
        }

        Ref<EntityStore> playerRef = archetypeChunk.getReferenceTo(index);
        Player player = archetypeChunk.getComponent(index, Player.getComponentType());
        if (player == null || player.getInventory() == null) {
            return;
        }

        ChestTier effectiveTier = tierComp.getEffectiveTier();
        Optional<ChestTier> nextOpt = tierComp.getNextTier();
        boolean hasPartialUpgrade = tierComp.isLarge()
                && nextOpt.isPresent()
                && tierComp.getInstalledKits(nextOpt.get()) > 0;

        ItemContainer container = resolved.containerBlock().getItemContainer();

        if (hasPartialUpgrade) {
            // Double chest with 1/2 upgrade: drop 1 upgraded Small chest + 1 current-tier Small chest + all items
            List<ItemStack> allDrops = new ArrayList<>();
            if (container != null) {
                short cap = container.getCapacity();
                for (short s = 0; s < cap; s++) {
                    ItemStack stack = container.getItemStack(s);
                    if (ItemStack.isEmpty(stack)) {
                        continue;
                    }
                    int baseMax = HytaleContainerAdapter.resolveBaseMaxStack(stack);
                    int remaining = stack.getQuantity();
                    while (remaining > 0) {
                        int chunk = Math.min(baseMax, remaining);
                        allDrops.add(stack.withQuantity(chunk));
                        remaining -= chunk;
                    }
                    container.removeItemStackFromSlot(s, false);
                }
            }

            String styleFamily = resolved.blockType() != null
                    ? ChestTier.extractStyleFamily(resolved.blockType().getId())
                    : "Crude";
            String upgradedSmallId = nextOpt.get().getSmallDropItemId(styleFamily);
            String currentSmallId = effectiveTier.getSmallDropItemId(styleFamily);
            allDrops.add(new ItemStack(upgradedSmallId, 1));
            allDrops.add(new ItemStack(currentSmallId, 1));

            tierComp.clearAllKits();
            event.setCancelled(true);

            Vector3i origin = resolved.originPos();
            int settings = SetBlockSettings.NO_DROP_ITEMS | SetBlockSettings.NO_FIRE_ON_BREAK;
            BlockOperations.setBlock(
                    chunkGrid,
                    resolved.sectionRef(),
                    origin.x,
                    origin.y,
                    origin.z,
                    0,
                    BlockType.EMPTY,
                    0,
                    0,
                    settings
            );

            Vector3d dropPos = new Vector3d(origin.x + 0.5, origin.y + 0.5, origin.z + 0.5);
            Holder<EntityStore>[] drops = ItemComponent.generateItemDrops(
                    store,
                    allDrops,
                    dropPos,
                    Rotation3f.ZERO
            );
            if (drops != null && drops.length > 0) {
                commandBuffer.addEntities(drops, AddReason.SPAWN);
            }
            return;
        }

        // Standard upgraded chest (Small or fully-upgraded Large):
        // DropList already drops 1x or 2x upgraded Small chests; only split oversized x2/x3/x4 stacks.
        if (effectiveTier.getStackMultiplier() > 1 && container != null) {
            List<ItemStack> overflowStacks = new ArrayList<>();
            short cap = container.getCapacity();
            for (short s = 0; s < cap; s++) {
                ItemStack stack = container.getItemStack(s);
                if (ItemStack.isEmpty(stack)) {
                    continue;
                }
                int baseMax = HytaleContainerAdapter.resolveBaseMaxStack(stack);
                if (stack.getQuantity() > baseMax) {
                    int excess = stack.getQuantity() - baseMax;
                    container.setItemStackForSlot(s, stack.withQuantity(baseMax), false);
                    while (excess > 0) {
                        int chunk = Math.min(baseMax, excess);
                        overflowStacks.add(stack.withQuantity(chunk));
                        excess -= chunk;
                    }
                }
            }

            if (!overflowStacks.isEmpty()) {
                SimpleItemContainer.addOrDropItemStacks(
                        commandBuffer,
                        playerRef,
                        player.getInventory().getCombinedStorageFirst(),
                        overflowStacks
                );
            }
        }
    }
}
