package com.kuatrogs.betterchests;

import com.hypixel.hytale.component.AddReason;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Holder;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.RemoveReason;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.dependency.Dependency;
import com.hypixel.hytale.component.dependency.Order;
import com.hypixel.hytale.component.dependency.SystemDependency;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.RefSystem;
import com.hypixel.hytale.math.util.ChunkUtil;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;
import com.hypixel.hytale.server.core.modules.block.BlockModule;
import com.hypixel.hytale.server.core.modules.block.components.ItemContainerBlock;
import com.hypixel.hytale.server.core.modules.block.system.ItemContainerSystems;
import com.hypixel.hytale.server.core.modules.entity.item.ItemComponent;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.chunk.section.ChunkSection;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Prevents Hytale's {@link ItemContainerSystems.OnAddedOrRemoved} from shrinking upgraded chests
 * back to vanilla capacity (18/36 slots) or spilling items from rows 5-8 onto the floor when
 * chunks reload, and safely drops installed upgrade kits if a chest is removed outside player break.
 */
public final class ChestCapacityPersistenceSystems {

    private static final ConcurrentHashMap<Ref<ChunkStore>, Map<Short, ItemStack>> STASHED_ITEMS =
            new ConcurrentHashMap<>();

    private ChestCapacityPersistenceSystems() {
    }

    public static final class PreLoadSystem extends RefSystem<ChunkStore> {

        private final Query<ChunkStore> query;
        private final Set<Dependency<ChunkStore>> dependencies;

        public PreLoadSystem() {
            this.query = Query.and(
                    BetterChestTierComponent.getComponentType(),
                    ItemContainerBlock.getComponentType(),
                    BlockModule.BlockStateInfo.getComponentType()
            );
            this.dependencies = Set.of(
                    new SystemDependency<>(Order.BEFORE, ItemContainerSystems.OnAddedOrRemoved.class)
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
        public void onEntityAdded(
                Ref<ChunkStore> ref,
                AddReason reason,
                Store<ChunkStore> store,
                CommandBuffer<ChunkStore> commandBuffer
        ) {
            ItemContainerBlock containerBlock = commandBuffer.getComponent(ref, ItemContainerBlock.getComponentType());
            if (containerBlock == null) {
                return;
            }
            ItemContainer container = containerBlock.getItemContainer();
            if (container == null) {
                return;
            }

            // Temporarily stash all stacks so OnAddedOrRemoved never ejects overflow items onto the floor
            short cap = container.getCapacity();
            Map<Short, ItemStack> stash = new HashMap<>();
            for (short s = 0; s < cap; s++) {
                ItemStack stack = container.getItemStack(s);
                if (!ItemStack.isEmpty(stack)) {
                    stash.put(s, stack);
                    container.removeItemStackFromSlot(s, false);
                }
            }
            if (!stash.isEmpty()) {
                STASHED_ITEMS.put(ref, stash);
            }
        }

        @Override
        public void onEntityRemove(
                Ref<ChunkStore> ref,
                RemoveReason reason,
                Store<ChunkStore> store,
                CommandBuffer<ChunkStore> commandBuffer
        ) {
            STASHED_ITEMS.remove(ref);
            if (reason == RemoveReason.UNLOAD) {
                return;
            }

            // Right before ItemContainerSystems.OnAddedOrRemoved drops remaining items onto the floor,
            // split any oversized x2/x3/x4 stacks into vanilla-safe drops at the chest's position.
            // If another mod (like Pick Up Chests & Stuff) already emptied the container before removal,
            // nothing is touched or dropped.
            BetterChestTierComponent tierComp = commandBuffer.getComponent(ref, BetterChestTierComponent.getComponentType());
            if (tierComp == null || tierComp.getEffectiveTier().getStackMultiplier() <= 1) {
                return;
            }
            ItemContainerBlock containerBlock = commandBuffer.getComponent(ref, ItemContainerBlock.getComponentType());
            if (containerBlock == null || containerBlock.getItemContainer() == null) {
                return;
            }

            ItemContainer container = containerBlock.getItemContainer();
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

            if (overflowStacks.isEmpty()) {
                return;
            }

            BlockModule.BlockStateInfo blockStateInfo = commandBuffer.getComponent(ref, BlockModule.BlockStateInfo.getComponentType());
            if (blockStateInfo == null) {
                return;
            }
            Ref<ChunkStore> sectionRef = blockStateInfo.getSectionRef();
            if (sectionRef == null || !sectionRef.isValid()) {
                return;
            }
            ChunkSection chunkSection = commandBuffer.getComponent(sectionRef, ChunkSection.getComponentType());
            if (chunkSection == null) {
                return;
            }

            int idx = blockStateInfo.getIndex();
            double worldX = ChunkUtil.worldCoordFromLocalCoord(chunkSection.getX(), ChunkUtil.xFromIndex(idx)) + 0.5;
            double worldY = ChunkUtil.worldCoordFromLocalCoord(chunkSection.getY(), ChunkUtil.yFromIndex(idx));
            double worldZ = ChunkUtil.worldCoordFromLocalCoord(chunkSection.getZ(), ChunkUtil.zFromIndex(idx)) + 0.5;

            World world = store.getExternalData().getWorld();
            if (world == null) {
                return;
            }
            Store<EntityStore> entityStore = world.getEntityStore().getStore();
            Holder<EntityStore>[] drops = ItemComponent.generateItemDrops(
                    entityStore,
                    overflowStacks,
                    new Vector3d(worldX, worldY, worldZ),
                    Rotation3f.IDENTITY
            );
            if (drops != null && drops.length > 0) {
                world.execute(() -> entityStore.addEntities(drops, AddReason.SPAWN));
            }
        }
    }

    public static final class PostLoadSystem extends RefSystem<ChunkStore> {

        private final Query<ChunkStore> query;
        private final Set<Dependency<ChunkStore>> dependencies;

        public PostLoadSystem() {
            this.query = Query.and(
                    BetterChestTierComponent.getComponentType(),
                    ItemContainerBlock.getComponentType(),
                    BlockModule.BlockStateInfo.getComponentType()
            );
            this.dependencies = Set.of(
                    new SystemDependency<>(Order.AFTER, ItemContainerSystems.OnAddedOrRemoved.class)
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
        public void onEntityAdded(
                Ref<ChunkStore> ref,
                AddReason reason,
                Store<ChunkStore> store,
                CommandBuffer<ChunkStore> commandBuffer
        ) {
            BetterChestTierComponent tierComp = commandBuffer.getComponent(ref, BetterChestTierComponent.getComponentType());
            ItemContainerBlock containerBlock = commandBuffer.getComponent(ref, ItemContainerBlock.getComponentType());
            BlockModule.BlockStateInfo blockStateInfo = commandBuffer.getComponent(ref, BlockModule.BlockStateInfo.getComponentType());
            Map<Short, ItemStack> stash = STASHED_ITEMS.remove(ref);

            if (tierComp == null || containerBlock == null) {
                return;
            }

            short desiredCap = (short) tierComp.getCapacity();
            ItemContainer current = containerBlock.getItemContainer();
            if (current == null || current.getCapacity() != desiredCap || (stash != null && !stash.isEmpty())) {
                ChestBlockHelper.resizeContainerInPlace(containerBlock, desiredCap, stash, store, blockStateInfo);
            }
            ChestBlockHelper.ensureStackMultiplierListener(containerBlock.getItemContainer(), store, ref);
        }

        @Override
        public void onEntityRemove(
                Ref<ChunkStore> ref,
                RemoveReason reason,
                Store<ChunkStore> store,
                CommandBuffer<ChunkStore> commandBuffer
        ) {
            STASHED_ITEMS.remove(ref);
            if (reason == RemoveReason.UNLOAD) {
                return;
            }

            // Right before ItemContainerSystems.OnAddedOrRemoved drops remaining items onto the floor,
            // split any oversized x2/x3/x4 stacks into vanilla-safe drops at the chest's position.
            // If another mod (like Pick Up Chests & Stuff) already emptied the container before removal,
            // nothing is touched or dropped.
            BetterChestTierComponent tierComp = commandBuffer.getComponent(ref, BetterChestTierComponent.getComponentType());
            if (tierComp == null || tierComp.getEffectiveTier().getStackMultiplier() <= 1) {
                return;
            }
            ItemContainerBlock containerBlock = commandBuffer.getComponent(ref, ItemContainerBlock.getComponentType());
            if (containerBlock == null || containerBlock.getItemContainer() == null) {
                return;
            }

            ItemContainer container = containerBlock.getItemContainer();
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

            if (overflowStacks.isEmpty()) {
                return;
            }

            BlockModule.BlockStateInfo blockStateInfo = commandBuffer.getComponent(ref, BlockModule.BlockStateInfo.getComponentType());
            if (blockStateInfo == null) {
                return;
            }
            Ref<ChunkStore> sectionRef = blockStateInfo.getSectionRef();
            if (sectionRef == null || !sectionRef.isValid()) {
                return;
            }
            ChunkSection chunkSection = commandBuffer.getComponent(sectionRef, ChunkSection.getComponentType());
            if (chunkSection == null) {
                return;
            }

            int idx = blockStateInfo.getIndex();
            double worldX = ChunkUtil.worldCoordFromLocalCoord(chunkSection.getX(), ChunkUtil.xFromIndex(idx)) + 0.5;
            double worldY = ChunkUtil.worldCoordFromLocalCoord(chunkSection.getY(), ChunkUtil.yFromIndex(idx));
            double worldZ = ChunkUtil.worldCoordFromLocalCoord(chunkSection.getZ(), ChunkUtil.zFromIndex(idx)) + 0.5;

            World world = store.getExternalData().getWorld();
            if (world == null) {
                return;
            }
            Store<EntityStore> entityStore = world.getEntityStore().getStore();
            Holder<EntityStore>[] drops = ItemComponent.generateItemDrops(
                    entityStore,
                    overflowStacks,
                    new Vector3d(worldX, worldY, worldZ),
                    Rotation3f.IDENTITY
            );
            if (drops != null && drops.length > 0) {
                world.execute(() -> entityStore.addEntities(drops, AddReason.SPAWN));
            }
        }
    }
}
