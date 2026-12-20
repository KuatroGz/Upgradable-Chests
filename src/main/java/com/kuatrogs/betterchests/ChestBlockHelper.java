package com.kuatrogs.betterchests;

import com.hypixel.hytale.component.AddReason;
import com.hypixel.hytale.component.Holder;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.event.EventPriority;
import com.hypixel.hytale.math.util.ChunkUtil;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.RotationTuple;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;
import com.hypixel.hytale.server.core.inventory.container.SimpleItemContainer;
import com.hypixel.hytale.server.core.inventory.transaction.ItemStackTransaction;
import com.hypixel.hytale.server.core.inventory.transaction.ListTransaction;
import com.hypixel.hytale.server.core.modules.block.BlockModule;
import com.hypixel.hytale.server.core.modules.block.components.ItemContainerBlock;
import com.hypixel.hytale.server.core.modules.entity.item.ItemComponent;
import com.hypixel.hytale.server.core.universe.world.SetBlockSettings;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.chunk.BlockOperations;
import com.hypixel.hytale.server.core.universe.world.chunk.section.BlockSection;
import com.hypixel.hytale.server.core.universe.world.chunk.section.ChunkSection;
import com.hypixel.hytale.server.core.universe.world.connectedblocks.ConnectedBlocksUtil;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkGrid;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.util.FillerBlockUtil;
import org.joml.Vector3d;
import org.joml.Vector3i;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Shared Hytale 0.8 ChunkGrid helpers for resolving chest block origin (handling double-chest fillers),
 * resizing {@link ItemContainerBlock} safely with dirty-save persistence, and applying upgrade kits.
 */
public final class ChestBlockHelper {

    /**
     * Signals {@link ChestDoubleMergeSystems} when an in-place visual block swap is in progress
     * so Small Iron/Thorium/Cobalt/Adamantite chests (capacity 36) are never mistaken for Large chests.
     */
    static final ThreadLocal<Boolean> IN_PLACE_SWAP_IS_LARGE = new ThreadLocal<>();

    /**
     * Identity-based tracking of containers with an attached stack-multiplier listener.
     * MUST use object identity (==) rather than WeakHashMap because SimpleItemContainer
     * overrides equals()/hashCode() by slot contents (two empty 72-slot chests are .equals()!).
     */
    private static final ConcurrentHashMap<IdentityContainerKey, AtomicInteger> ATTACHED_MULTIPLIERS =
            new ConcurrentHashMap<>();

    private static final class IdentityContainerKey {
        private final WeakReference<SimpleItemContainer> ref;
        private final int identityHash;

        IdentityContainerKey(SimpleItemContainer container) {
            this.ref = new WeakReference<>(container);
            this.identityHash = System.identityHashCode(container);
        }

        boolean isCleared() {
            return ref.get() == null;
        }

        @Override
        public int hashCode() {
            return identityHash;
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) {
                return true;
            }
            if (!(obj instanceof IdentityContainerKey other)) {
                return false;
            }
            SimpleItemContainer a = this.ref.get();
            SimpleItemContainer b = other.ref.get();
            return a != null && a == b;
        }
    }

    private ChestBlockHelper() {
    }

    public record ResolvedChest(
            Vector3i originPos,
            Ref<ChunkStore> sectionRef,
            Ref<ChunkStore> blockEntityRef,
            BlockType blockType,
            ItemContainerBlock containerBlock,
            BlockModule.BlockStateInfo blockStateInfo
    ) {
    }

    public record UpgradeResult(
            boolean success,
            boolean tierCompleted,
            ChestTier previousTier,
            ChestTier newEffectiveTier,
            ChestTier targetTier,
            int installedForTarget,
            int requiredForTarget,
            Message feedbackMessage
    ) {
    }

    public static ResolvedChest resolve(ChunkGrid chunkGrid, Vector3i targetPos) {
        if (chunkGrid == null || targetPos == null) {
            return null;
        }
        Store<ChunkStore> chunkStore = chunkGrid.getStore();
        Ref<ChunkStore> sectionRef = chunkGrid.getChunkSectionReferenceAtBlock(targetPos.x, targetPos.y, targetPos.z);
        if (sectionRef == null || !sectionRef.isValid()) {
            return null;
        }

        Vector3i origin = new Vector3i(targetPos);
        BlockSection blockSection = chunkStore.getComponent(sectionRef, BlockSection.getComponentType());
        BlockType blockType = null;
        if (blockSection != null) {
            int filler = blockSection.getFiller(targetPos.x, targetPos.y, targetPos.z);
            if (filler != 0) {
                origin.sub(
                        FillerBlockUtil.unpackX(filler),
                        FillerBlockUtil.unpackY(filler),
                        FillerBlockUtil.unpackZ(filler)
                );
                sectionRef = chunkGrid.getChunkSectionReferenceAtBlock(origin.x, origin.y, origin.z);
                if (sectionRef == null || !sectionRef.isValid()) {
                    return null;
                }
                blockSection = chunkStore.getComponent(sectionRef, BlockSection.getComponentType());
            }
            if (blockSection != null) {
                int blockId = blockSection.get(origin.x, origin.y, origin.z);
                blockType = BlockType.getAssetMap().getAsset(blockId);
            }
        }

        Ref<ChunkStore> blockEntityRef = BlockModule.getBlockEntity(chunkStore, sectionRef, origin.x, origin.y, origin.z);
        if (blockEntityRef == null || !blockEntityRef.isValid()) {
            return null;
        }

        ItemContainerBlock containerBlock = chunkStore.getComponent(blockEntityRef, ItemContainerBlock.getComponentType());
        if (containerBlock == null) {
            return null;
        }

        BlockModule.BlockStateInfo blockStateInfo = chunkStore.getComponent(blockEntityRef, BlockModule.BlockStateInfo.getComponentType());
        return new ResolvedChest(origin, sectionRef, blockEntityRef, blockType, containerBlock, blockStateInfo);
    }

    /**
     * Swaps a chest's placed block to its upgraded visual {@link BlockType} (e.g.
     * {@code BetterChests_Copper_Chest_Small} / {@code BetterChests_Copper_Chest_Large})
     * if that asset exists, preserving exact rotation, all items, and {@link BetterChestTierComponent}.
     */
    public static ResolvedChest swapChestVisualBlock(
            ChunkGrid chunkGrid,
            Vector3i originPos,
            ChestTier newTier,
            boolean isLarge
    ) {
        if (chunkGrid == null || originPos == null || newTier == null || newTier == ChestTier.WOOD) {
            return null;
        }

        Store<ChunkStore> chunkStore = chunkGrid.getStore();
        Ref<ChunkStore> sectionRef = chunkGrid.getChunkSectionReferenceAtBlock(originPos.x, originPos.y, originPos.z);
        if (sectionRef == null || !sectionRef.isValid()) {
            return null;
        }
        BlockSection blockSection = chunkStore.getComponent(sectionRef, BlockSection.getComponentType());
        if (blockSection == null) {
            return null;
        }

        int currentBlockId = blockSection.get(originPos.x, originPos.y, originPos.z);
        BlockType currentBlockType = BlockType.getAssetMap().getAsset(currentBlockId);
        String styleFamily = currentBlockType != null
                ? ChestTier.extractStyleFamily(currentBlockType.getId())
                : "Crude";

        String targetBlockId = newTier.getBlockId(styleFamily, isLarge);
        if (targetBlockId == null || targetBlockId.isBlank()) {
            return null;
        }
        int blockIndex = BlockType.getAssetMap().getIndex(targetBlockId);
        if (blockIndex == Integer.MIN_VALUE || blockIndex < 0) {
            return null;
        }
        BlockType targetBlockType = BlockType.getAssetMap().getAsset(blockIndex);
        if (targetBlockType == null) {
            return null;
        }

        int rotationIndex = blockSection.getRotationIndex(originPos.x, originPos.y, originPos.z);
        int settings = SetBlockSettings.NO_DROP_ITEMS | SetBlockSettings.NO_FIRE_ON_BREAK;
        if (isLarge) {
            settings |= SetBlockSettings.NO_UPDATE_NEIGHBOR_CONNECTIONS;
        }

        boolean replaced;
        IN_PLACE_SWAP_IS_LARGE.set(isLarge);
        try {
            replaced = BlockOperations.setBlock(
                    chunkGrid,
                    sectionRef,
                    originPos.x,
                    originPos.y,
                    originPos.z,
                    blockIndex,
                    targetBlockType,
                    rotationIndex,
                    0,
                    settings
            );
        } finally {
            IN_PLACE_SWAP_IS_LARGE.remove();
        }
        if (!replaced) {
            return null;
        }

        // For small chests, trigger Hytale's ConnectedBlocks check so two adjacent Copper chests
        // automatically unify into a Copper Large chest!
        if (!isLarge) {
            ConnectedBlocksUtil.setConnectedBlockAndNotifyNeighbors(
                    chunkGrid,
                    blockIndex,
                    RotationTuple.get(rotationIndex),
                    new Vector3i(0, 0, 0),
                    originPos,
                    sectionRef,
                    blockSection
            );
        }

        return resolve(chunkGrid, originPos);
    }

    /**
     * Merges matching stackable items in-place up to {@code baseMaxStack * halfSteps / 2} while
     * preserving slot order and strictly conserving total item quantities.
     */
    public static boolean compactStacksInPlace(ItemContainer container, int halfSteps) {
        if (container == null || halfSteps <= 2) {
            return false;
        }
        short cap = container.getCapacity();
        boolean changed = false;

        for (short i = 0; i < cap; i++) {
            ItemStack stackI = container.getItemStack(i);
            if (ItemStack.isEmpty(stackI)) {
                continue;
            }
            int baseMax = HytaleContainerAdapter.resolveBaseMaxStack(stackI);
            if (baseMax <= 1) {
                continue;
            }
            int effectiveMax = ChestTier.effectiveMaxStackForHalfSteps(baseMax, halfSteps);
            int qtyI = stackI.getQuantity();
            if (qtyI >= effectiveMax) {
                continue;
            }

            boolean modifiedI = false;
            for (short j = (short) (i + 1); j < cap && qtyI < effectiveMax; j++) {
                ItemStack stackJ = container.getItemStack(j);
                if (ItemStack.isEmpty(stackJ) || !ItemStack.isStackableWith(stackI, stackJ)) {
                    continue;
                }
                int qtyJ = stackJ.getQuantity();
                int transfer = Math.min(effectiveMax - qtyI, qtyJ);
                if (transfer <= 0) {
                    continue;
                }
                qtyI += transfer;
                qtyJ -= transfer;
                modifiedI = true;
                changed = true;
                if (qtyJ <= 0) {
                    container.removeItemStackFromSlot(j, false);
                } else {
                    container.setItemStackForSlot(j, stackJ.withQuantity(qtyJ), false);
                }
            }
            if (modifiedI) {
                container.setItemStackForSlot(i, stackI.withQuantity(qtyI), false);
            }
        }
        return changed;
    }

    private static long computeTotalQuantity(ItemContainer container) {
        if (container == null) {
            return 0L;
        }
        long total = 0L;
        short cap = container.getCapacity();
        for (short s = 0; s < cap; s++) {
            ItemStack stack = container.getItemStack(s);
            if (!ItemStack.isEmpty(stack)) {
                total += stack.getQuantity();
            }
        }
        return total;
    }

    /**
     * Attaches an idempotent change listener to a chest's {@link SimpleItemContainer} so
     * Thorium (x2), Cobalt (x3), and Adamantite (x4) chests automatically stack deposited items
     * and preserve multiplied stacks when using the native Hytale Sort button.
     */
    public static void ensureStackMultiplierListener(
            SimpleItemContainer container,
            Store<ChunkStore> chunkStore,
            Ref<ChunkStore> blockEntityRef
    ) {
        if (container == null || chunkStore == null || blockEntityRef == null || !blockEntityRef.isValid()) {
            return;
        }

        int currentHalfSteps = 2;
        if (BetterChestTierComponent.getComponentType() != null) {
            BetterChestTierComponent tierComp = chunkStore.getComponent(
                    blockEntityRef,
                    BetterChestTierComponent.getComponentType()
            );
            if (tierComp != null) {
                currentHalfSteps = tierComp.getStackMultiplierHalfSteps();
            }
        }

        // Prune GC'd container keys occasionally
        if (ATTACHED_MULTIPLIERS.size() > 256) {
            Iterator<IdentityContainerKey> it = ATTACHED_MULTIPLIERS.keySet().iterator();
            while (it.hasNext()) {
                if (it.next().isCleared()) {
                    it.remove();
                }
            }
        }

        IdentityContainerKey key = new IdentityContainerKey(container);
        AtomicInteger existingHalfSteps = ATTACHED_MULTIPLIERS.get(key);
        if (existingHalfSteps != null) {
            existingHalfSteps.set(currentHalfSteps);
            return;
        }

        AtomicInteger halfStepsHolder = new AtomicInteger(currentHalfSteps);
        AtomicInteger raced = ATTACHED_MULTIPLIERS.putIfAbsent(key, halfStepsHolder);
        if (raced != null) {
            raced.set(currentHalfSteps);
            return;
        }

        AtomicLong lastTotal = new AtomicLong(computeTotalQuantity(container));
        AtomicBoolean compacting = new AtomicBoolean(false);

        container.registerChangeEvent(EventPriority.LAST, ev -> {
            if (!compacting.compareAndSet(false, true)) {
                return;
            }
            try {
                long currentTotal = computeTotalQuantity(container);
                long prevTotal = lastTotal.getAndSet(currentTotal);

                int halfSteps = halfStepsHolder.get();
                if (halfSteps <= 2) {
                    return;
                }

                // Auto-merge when items are deposited (total increased) or after native Sort (ListTransaction)
                boolean isDeposit = currentTotal > prevTotal;
                boolean isBatchSort = ev.transaction() instanceof ListTransaction<?>;
                if (isDeposit || isBatchSort) {
                    if (compactStacksInPlace(container, halfSteps)) {
                        lastTotal.set(computeTotalQuantity(container));
                    }
                }
            } finally {
                compacting.set(false);
            }
        });
    }

    /**
     * Attaches the standard Hytale dirty-save listener to a {@link SimpleItemContainer} so any
     * item changes inside the chest are persisted when the chunk saves.
     */
    public static void attachDirtySaveListener(
            SimpleItemContainer container,
            Store<ChunkStore> chunkStore,
            BlockModule.BlockStateInfo blockStateInfo
    ) {
        if (container == null || chunkStore == null || blockStateInfo == null) {
            return;
        }
        container.registerChangeEvent(EventPriority.LAST, ev -> {
            World world = chunkStore.getExternalData().getWorld();
            if (world == null) {
                return;
            }
            if (world.isInThread()) {
                blockStateInfo.markNeedsSaving();
            } else {
                world.execute(blockStateInfo::markNeedsSaving);
            }
        });
    }

    /**
     * Resizes a chest's {@link SimpleItemContainer} in-place while preserving all existing stacks
     * (plus any stashed overflow stacks from chunk reload), re-attaching the dirty-save listener,
     * and marking the BlockEntity as needing save.
     */
    public static void resizeContainerInPlace(
            ItemContainerBlock containerBlock,
            short targetCap,
            Map<Short, ItemStack> extraRestoredStacks,
            Store<ChunkStore> chunkStore,
            BlockModule.BlockStateInfo blockStateInfo
    ) {
        ItemContainer oldContainer = containerBlock.getItemContainer();
        SimpleItemContainer newContainer = new SimpleItemContainer(targetCap);
        List<ItemStack> overflow = new ArrayList<>();
        if (oldContainer != null) {
            short oldCap = oldContainer.getCapacity();
            for (short s = 0; s < oldCap; s++) {
                ItemStack stack = oldContainer.getItemStack(s);
                if (ItemStack.isEmpty(stack)) {
                    continue;
                }
                if (s < targetCap) {
                    newContainer.setItemStackForSlot(s, stack, false);
                } else {
                    overflow.add(stack);
                }
            }
        }
        if (extraRestoredStacks != null) {
            for (Map.Entry<Short, ItemStack> entry : extraRestoredStacks.entrySet()) {
                short slot = entry.getKey();
                ItemStack stack = entry.getValue();
                if (ItemStack.isEmpty(stack)) {
                    continue;
                }
                if (slot >= 0 && slot < targetCap) {
                    newContainer.setItemStackForSlot(slot, stack, false);
                } else {
                    overflow.add(stack);
                }
            }
        }
        // Safely relocate any items from removed slots (e.g. migrating v1.0.2 8-row chests -> v1.0.3 6-row)
        List<ItemStack> unplacedDrops = new ArrayList<>();
        for (ItemStack stack : overflow) {
            ItemStackTransaction tx = newContainer.addItemStack(stack);
            ItemStack rem = tx != null ? tx.getRemainder() : stack;
            if (!ItemStack.isEmpty(rem)) {
                int baseMax = HytaleContainerAdapter.resolveBaseMaxStack(rem);
                int remaining = rem.getQuantity();
                while (remaining > 0) {
                    int chunk = Math.min(baseMax, remaining);
                    unplacedDrops.add(rem.withQuantity(chunk));
                    remaining -= chunk;
                }
            }
        }
        if (!unplacedDrops.isEmpty() && chunkStore != null && blockStateInfo != null) {
            Ref<ChunkStore> sectionRef = blockStateInfo.getSectionRef();
            if (sectionRef != null && sectionRef.isValid()) {
                ChunkSection chunkSection = chunkStore.getComponent(sectionRef, ChunkSection.getComponentType());
                World world = chunkStore.getExternalData().getWorld();
                if (chunkSection != null && world != null) {
                    int idx = blockStateInfo.getIndex();
                    double worldX = ChunkUtil.worldCoordFromLocalCoord(chunkSection.getX(), ChunkUtil.xFromIndex(idx)) + 0.5;
                    double worldY = ChunkUtil.worldCoordFromLocalCoord(chunkSection.getY(), ChunkUtil.yFromIndex(idx)) + 0.5;
                    double worldZ = ChunkUtil.worldCoordFromLocalCoord(chunkSection.getZ(), ChunkUtil.zFromIndex(idx)) + 0.5;
                    Store<EntityStore> entityStore = world.getEntityStore().getStore();
                    Holder<EntityStore>[] drops = ItemComponent.generateItemDrops(
                            entityStore,
                            unplacedDrops,
                            new Vector3d(worldX, worldY, worldZ),
                            Rotation3f.IDENTITY
                    );
                    if (drops != null && drops.length > 0) {
                        world.execute(() -> entityStore.addEntities(drops, AddReason.SPAWN));
                    }
                }
            }
        }
        containerBlock.setItemContainer(newContainer);
        attachDirtySaveListener(newContainer, chunkStore, blockStateInfo);
        if (blockStateInfo != null) {
            blockStateInfo.markNeedsSaving();
        }
    }

    /**
     * Attempts to install 1 upgrade kit of {@code targetTier} into the given chest.
     * Supports 1 kit per tier for small chests and 2 kits per tier for double chests.
     * Does NOT consume the kit from the player's inventory (caller consumes on {@code result.success()}).
     */
    public static UpgradeResult applyOneUpgradeKit(
            Store<ChunkStore> chunkStore,
            Ref<ChunkStore> blockEntityRef,
            ItemContainerBlock containerBlock,
            BlockModule.BlockStateInfo blockStateInfo,
            ChestTier detectedTier,
            boolean detectedIsLarge,
            ChestTier targetTier
    ) {
        BetterChestTierComponent existing = chunkStore.getComponent(
                blockEntityRef,
                BetterChestTierComponent.getComponentType()
        );
        ChestTier baseTier = detectedTier != null ? detectedTier : ChestTier.WOOD;
        BetterChestTierComponent currentComp;
        if (existing == null
                || existing.isLarge() != detectedIsLarge
                || existing.getEffectiveTier().ordinal() < baseTier.ordinal()) {
            currentComp = new BetterChestTierComponent(baseTier, detectedIsLarge);
        } else {
            currentComp = existing;
        }
        boolean isLarge = currentComp.isLarge();

        ChestTier currentTier = currentComp.getEffectiveTier();
        Optional<ChestTier> requiredNextOpt = currentComp.getNextTier();
        if (requiredNextOpt.isEmpty()) {
            return new UpgradeResult(
                    false, false, currentTier, currentTier, targetTier,
                    currentComp.getInstalledKits(targetTier), currentComp.requiredKitsPerTier(),
                    Message.translation("server.upgradablechest.msg.maxTier")
            );
        }

        ChestTier requiredNext = requiredNextOpt.get();
        if (targetTier != requiredNext) {
            return new UpgradeResult(
                    false, false, currentTier, currentTier, requiredNext,
                    currentComp.getInstalledKits(requiredNext), currentComp.requiredKitsPerTier(),
                    Message.translation("server.upgradablechest.msg.cannotSkip")
                            .param("current", currentTier.getTranslatedName())
                            .param("next", requiredNext.getTranslatedName())
            );
        }

        BetterChestTierComponent updatedComp = currentComp.withAddedKit(targetTier);
        ChestTier newEffectiveTier = updatedComp.getEffectiveTier();
        int installed = updatedComp.getInstalledKits(targetTier);
        int required = updatedComp.requiredKitsPerTier();
        boolean tierCompleted = newEffectiveTier.ordinal() > currentTier.ordinal();

        short oldCap = (short) currentComp.getCapacity();
        short targetCap = (short) updatedComp.getCapacity();
        if (targetCap != oldCap || containerBlock.getItemContainer() == null || containerBlock.getItemContainer().getCapacity() != targetCap) {
            resizeContainerInPlace(containerBlock, targetCap, null, chunkStore, blockStateInfo);
        } else if (blockStateInfo != null) {
            blockStateInfo.markNeedsSaving();
        }

        chunkStore.putComponent(
                blockEntityRef,
                BetterChestTierComponent.getComponentType(),
                updatedComp
        );

        int oldHalfSteps = currentComp.getStackMultiplierHalfSteps();
        int newHalfSteps = updatedComp.getStackMultiplierHalfSteps();

        SimpleItemContainer liveContainer = containerBlock.getItemContainer();
        ensureStackMultiplierListener(liveContainer, chunkStore, blockEntityRef);
        if (newHalfSteps > 2 && newHalfSteps > oldHalfSteps && liveContainer != null) {
            compactStacksInPlace(liveContainer, newHalfSteps);
        }

        Message feedback;
        if (tierCompleted) {
            if (newHalfSteps > 2) {
                feedback = Message.translation("server.upgradablechest.msg.upgradedStack")
                        .param("tier", newEffectiveTier.getTranslatedName())
                        .param("mult", ChestTier.formatStackMultiplier(newHalfSteps));
            } else if (targetCap % ChestTier.COLUMNS == 0) {
                feedback = Message.translation("server.upgradablechest.msg.upgradedRows")
                        .param("tier", newEffectiveTier.getTranslatedName())
                        .param("rows", updatedComp.getRows());
            } else {
                feedback = Message.translation("server.upgradablechest.msg.upgradedSlots")
                        .param("tier", newEffectiveTier.getTranslatedName())
                        .param("slots", targetCap);
            }
        } else {
            int missing = required - installed;
            if (newHalfSteps > oldHalfSteps) {
                feedback = Message.translation("server.upgradablechest.msg.stepInstalledStack")
                        .param("tier", targetTier.getTranslatedName())
                        .param("installed", installed)
                        .param("required", required)
                        .param("mult", ChestTier.formatStackMultiplier(newHalfSteps))
                        .param("missing", missing);
            } else if (targetCap > oldCap) {
                if (targetCap % ChestTier.COLUMNS == 0) {
                    feedback = Message.translation("server.upgradablechest.msg.stepInstalledRows")
                            .param("tier", targetTier.getTranslatedName())
                            .param("installed", installed)
                            .param("required", required)
                            .param("rows", updatedComp.getRows())
                            .param("missing", missing);
                } else {
                    feedback = Message.translation("server.upgradablechest.msg.stepInstalledSlots")
                            .param("tier", targetTier.getTranslatedName())
                            .param("installed", installed)
                            .param("required", required)
                            .param("slots", targetCap)
                            .param("missing", missing);
                }
            } else {
                feedback = Message.translation("server.upgradablechest.msg.stepInstalled")
                        .param("tier", targetTier.getTranslatedName())
                        .param("installed", installed)
                        .param("required", required)
                        .param("missing", missing);
            }
        }

        return new UpgradeResult(
                true, tierCompleted, currentTier, newEffectiveTier, targetTier,
                installed, required, feedback
        );
    }
}
