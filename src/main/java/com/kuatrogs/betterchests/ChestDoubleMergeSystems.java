package com.kuatrogs.betterchests;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Holder;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.dependency.Dependency;
import com.hypixel.hytale.component.dependency.Order;
import com.hypixel.hytale.component.dependency.SystemDependency;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.EntityEventSystem;
import com.hypixel.hytale.component.system.EntityHolderEventSystem;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;
import com.hypixel.hytale.server.core.inventory.container.SimpleItemContainer;
import com.hypixel.hytale.server.core.modules.block.BlockReplaceEvent;
import com.hypixel.hytale.server.core.modules.block.components.ItemContainerBlock;
import com.hypixel.hytale.server.core.modules.block.system.ItemContainerSystems;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;

import java.util.Set;

/**
 * Preserves and merges {@link BetterChestTierComponent} upgrade kits when two small chests
 * unify into a double chest via Hytale's {@link BlockReplaceEvent}.
 * <ul>
 *   <li>Copper small (1/1) + Wood small (0/1) -> Double chest with 1/2 Copper kit preserved.</li>
 *   <li>Copper small (1/1) + Copper small (1/1) -> Double chest with 2/2 Copper kits (54 slots immediately).</li>
 * </ul>
 */
public final class ChestDoubleMergeSystems {

    private ChestDoubleMergeSystems() {
    }

    private static void handleMerge(BetterChestTierComponent oldComp, BlockReplaceEvent event) {
        if (oldComp == null || !oldComp.hasAnyInstalledKits()) {
            return;
        }
        Holder<ChunkStore> newEntity = event.getNewEntity();
        if (newEntity == null) {
            return;
        }
        ItemContainerBlock newContainerBlock = newEntity.getComponent(ItemContainerBlock.getComponentType());
        if (newContainerBlock == null) {
            return;
        }

        BetterChestTierComponent existingNew = newEntity.getComponent(BetterChestTierComponent.getComponentType());
        Boolean inPlaceSwapIsLarge = ChestBlockHelper.IN_PLACE_SWAP_IS_LARGE.get();
        boolean resultIsLarge = (inPlaceSwapIsLarge != null) ? inPlaceSwapIsLarge : true;
        BetterChestTierComponent merged = oldComp.mergedWith(existingNew, resultIsLarge);
        newEntity.putComponent(BetterChestTierComponent.getComponentType(), merged);

        // Clear kits on the old chest so its subsequent RemoveReason.REMOVE won't drop duplicates
        oldComp.clearAllKits();

        // Pre-resize the new chest container BEFORE ItemContainerSystems.OnReplaced moves items
        short targetCap = (short) merged.getCapacity();
        ItemContainer currentNewContainer = newContainerBlock.getItemContainer();
        if (currentNewContainer == null || currentNewContainer.getCapacity() < targetCap) {
            SimpleItemContainer resized = new SimpleItemContainer(targetCap);
            if (currentNewContainer != null) {
                short oldCap = currentNewContainer.getCapacity();
                for (short s = 0; s < oldCap && s < targetCap; s++) {
                    ItemStack stack = currentNewContainer.getItemStack(s);
                    if (!ItemStack.isEmpty(stack)) {
                        resized.setItemStackForSlot(s, stack, false);
                    }
                }
            }
            newContainerBlock.setItemContainer(resized);
        }
    }

    public static final class OnReplaceRefSystem extends EntityEventSystem<ChunkStore, BlockReplaceEvent> {

        private final Query<ChunkStore> query;
        private final Set<Dependency<ChunkStore>> dependencies;

        public OnReplaceRefSystem() {
            super(BlockReplaceEvent.class);
            this.query = BetterChestTierComponent.getComponentType();
            this.dependencies = Set.of(
                    new SystemDependency<>(Order.BEFORE, ItemContainerSystems.OnReplaced.class)
            );
        }

        @Override
        public Query<ChunkStore> getQuery() {
            return query;
        }

        @Override
        public Set<Dependency<ChunkStore>> getDependencies() {
            return dependencies;
        }

        @Override
        public void handle(
                int index,
                ArchetypeChunk<ChunkStore> archetypeChunk,
                Store<ChunkStore> store,
                CommandBuffer<ChunkStore> commandBuffer,
                BlockReplaceEvent event
        ) {
            BetterChestTierComponent oldComp = archetypeChunk.getComponent(index, BetterChestTierComponent.getComponentType());
            handleMerge(oldComp, event);
        }
    }

    public static final class OnReplaceHolderSystem extends EntityHolderEventSystem<ChunkStore, BlockReplaceEvent> {

        private final Query<ChunkStore> query;
        private final Set<Dependency<ChunkStore>> dependencies;

        public OnReplaceHolderSystem() {
            super(BlockReplaceEvent.class);
            this.query = BetterChestTierComponent.getComponentType();
            this.dependencies = Set.of(
                    new SystemDependency<>(Order.BEFORE, ItemContainerSystems.OnReplacedHolder.class)
            );
        }

        @Override
        public Query<ChunkStore> getQuery() {
            return query;
        }

        @Override
        public Set<Dependency<ChunkStore>> getDependencies() {
            return dependencies;
        }

        @Override
        public void handle(
                Holder<ChunkStore> holder,
                Store<ChunkStore> store,
                CommandBuffer<ChunkStore> commandBuffer,
                BlockReplaceEvent event
        ) {
            BetterChestTierComponent oldComp = holder.getComponent(BetterChestTierComponent.getComponentType());
            handleMerge(oldComp, event);
        }
    }
}
