package com.kuatrogs.betterchests;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Persistent ECS BlockEntity component stored directly on any upgraded chest.
 * Tracks installed upgrade kits per tier (1 kit per tier for small chests, 2 kits per tier
 * for double chests), preserving the chest's original visual style across world saves and
 * double-chest unifications.
 */
public final class BetterChestTierComponent implements Component<ChunkStore> {

    public static final BuilderCodec<BetterChestTierComponent> CODEC =
            BuilderCodec.builder(BetterChestTierComponent.class, BetterChestTierComponent::new)
                    .append(new KeyedCodec<>("Tier", Codec.STRING), (c, v) -> c.legacyTierName = v, c -> c.getEffectiveTier().name())
                    .add()
                    .append(new KeyedCodec<>("IsLarge", Codec.BOOLEAN), (c, v) -> c.isLarge = v, c -> c.isLarge)
                    .add()
                    .append(new KeyedCodec<>("CopperKits", Codec.INTEGER), (c, v) -> { c.copperKits = Math.max(0, v); c.hasExplicitKits = true; }, c -> c.getInstalledKits(ChestTier.COPPER))
                    .add()
                    .append(new KeyedCodec<>("IronKits", Codec.INTEGER), (c, v) -> { c.ironKits = Math.max(0, v); c.hasExplicitKits = true; }, c -> c.getInstalledKits(ChestTier.IRON))
                    .add()
                    .append(new KeyedCodec<>("ThoriumKits", Codec.INTEGER), (c, v) -> { c.thoriumKits = Math.max(0, v); c.hasExplicitKits = true; }, c -> c.getInstalledKits(ChestTier.THORIUM))
                    .add()
                    .append(new KeyedCodec<>("CobaltKits", Codec.INTEGER), (c, v) -> { c.cobaltKits = Math.max(0, v); c.hasExplicitKits = true; }, c -> c.getInstalledKits(ChestTier.COBALT))
                    .add()
                    .append(new KeyedCodec<>("AdamantiteKits", Codec.INTEGER), (c, v) -> { c.adamantiteKits = Math.max(0, v); c.hasExplicitKits = true; }, c -> c.getInstalledKits(ChestTier.ADAMANTITE))
                    .add()
                    .build();

    private static ComponentType<ChunkStore, BetterChestTierComponent> componentType;

    private String legacyTierName = ChestTier.WOOD.name();
    private boolean isLarge = false;
    private boolean hasExplicitKits = false;

    private int copperKits = 0;
    private int ironKits = 0;
    private int thoriumKits = 0;
    private int cobaltKits = 0;
    private int adamantiteKits = 0;

    public BetterChestTierComponent() {
    }

    public BetterChestTierComponent(ChestTier completedTier, boolean isLarge) {
        this.isLarge = isLarge;
        this.hasExplicitKits = true;
        int req = isLarge ? 2 : 1;
        ChestTier target = completedTier != null ? completedTier : ChestTier.WOOD;
        this.legacyTierName = target.name();
        for (ChestTier t : ChestTier.values()) {
            if (t != ChestTier.WOOD && t.ordinal() <= target.ordinal()) {
                setRawKits(t, req);
            }
        }
    }

    public BetterChestTierComponent(
            boolean isLarge,
            int copperKits,
            int ironKits,
            int thoriumKits,
            int cobaltKits,
            int adamantiteKits
    ) {
        this.isLarge = isLarge;
        this.hasExplicitKits = true;
        this.copperKits = Math.max(0, copperKits);
        this.ironKits = Math.max(0, ironKits);
        this.thoriumKits = Math.max(0, thoriumKits);
        this.cobaltKits = Math.max(0, cobaltKits);
        this.adamantiteKits = Math.max(0, adamantiteKits);
        this.legacyTierName = getEffectiveTier().name();
    }

    public static void setComponentType(ComponentType<ChunkStore, BetterChestTierComponent> type) {
        componentType = type;
    }

    public static ComponentType<ChunkStore, BetterChestTierComponent> getComponentType() {
        return componentType;
    }

    private void ensureMigrated() {
        if (hasExplicitKits) {
            return;
        }
        hasExplicitKits = true;
        if (legacyTierName == null || legacyTierName.isBlank()) {
            return;
        }
        ChestTier legacyTier;
        try {
            legacyTier = ChestTier.valueOf(legacyTierName);
        } catch (IllegalArgumentException ignored) {
            return;
        }
        int req = requiredKitsPerTier();
        for (ChestTier t : ChestTier.values()) {
            if (t != ChestTier.WOOD && t.ordinal() <= legacyTier.ordinal()) {
                setRawKits(t, req);
            }
        }
    }

    public boolean isLarge() {
        return isLarge;
    }

    public int requiredKitsPerTier() {
        return isLarge ? 2 : 1;
    }

    /**
     * Computes exact slot capacity including partial upgrades on double chests,
     * staying within 6 rows (54 slots) so Hytale's vanilla 1080p UI never clips:
     * <ul>
     *   <li>Small: Wood 18 (2 rows) -> Copper 22 (+4 slots) -> Iron+ 27 (3 rows, +5 slots)</li>
     *   <li>Double: Wood 36 (4 rows) -> 1/2 Copper 40 (+4) -> 2/2 Copper 45 (5 rows, +5)
     *       -> 1/2 Iron 49 (+4) -> 2/2 Iron+ 54 (6 rows, +5)</li>
     * </ul>
     */
    public int getCapacity() {
        ensureMigrated();
        if (!isLarge) {
            int slots = ChestTier.WOOD.getSmallCapacity();
            if (copperKits >= 1) {
                slots += 4;
            }
            if (ironKits >= 1) {
                slots += 5;
            }
            return slots;
        }

        int slots = ChestTier.WOOD.getLargeCapacity();
        int c = Math.min(copperKits, 2);
        if (c == 1) {
            slots += 4;
        } else if (c >= 2) {
            slots += 9;
        }
        int i = Math.min(ironKits, 2);
        if (i == 1) {
            slots += 4;
        } else if (i >= 2) {
            slots += 9;
        }
        return slots;
    }

    public int getRows() {
        return getCapacity() / ChestTier.COLUMNS;
    }

    /**
     * Returns the live stack multiplier in half-steps (2 = x1, 3 = x1.5, ..., 8 = x4),
     * including partial 1/2 kit bonuses on double chests:
     * <ul>
     *   <li>Small: Wood/Copper/Iron x1 (2) -> Thorium x1.5 (3) -> Cobalt x2 (4) -> Adamantite x3 (6)</li>
     *   <li>Double: Wood/Copper/Iron x1 (2) -> 1/2 Thorium x1.5 (3) -> 2/2 Thorium x2 (4)
     *       -> 1/2 Cobalt x2.5 (5) -> 2/2 Cobalt x3 (6) -> 1/2 Adamantite x3.5 (7) -> 2/2 Adamantite x4 (8)</li>
     * </ul>
     */
    public int getStackMultiplierHalfSteps() {
        ensureMigrated();
        ChestTier active = getEffectiveTier();
        if (!isLarge) {
            return active.getStackMultiplierHalfSteps(false);
        }

        int halfSteps = active.getStackMultiplierHalfSteps(true);
        Optional<ChestTier> nextOpt = active.nextTier();
        if (nextOpt.isPresent()) {
            ChestTier next = nextOpt.get();
            if ((next == ChestTier.THORIUM || next == ChestTier.COBALT || next == ChestTier.ADAMANTITE)
                    && getRawKits(next) >= 1) {
                halfSteps += 1; // +0.5x immediately on 1/2 kit
            }
        }
        return halfSteps;
    }

    /**
     * Returns the highest active {@link ChestTier} for which this tier and all preceding
     * upgrade tiers have at least {@link #requiredKitsPerTier()} kits installed.
     */
    public ChestTier getEffectiveTier() {
        ensureMigrated();
        int req = requiredKitsPerTier();
        ChestTier active = ChestTier.WOOD;
        for (ChestTier tier : ChestTier.values()) {
            if (tier == ChestTier.WOOD) {
                continue;
            }
            if (getRawKits(tier) >= req) {
                active = tier;
            } else {
                break;
            }
        }
        return active;
    }

    public ChestTier getTier() {
        return getEffectiveTier();
    }

    public Optional<ChestTier> getNextTier() {
        return getEffectiveTier().nextTier();
    }

    public int getInstalledKits(ChestTier tier) {
        ensureMigrated();
        return getRawKits(tier);
    }

    public int getMissingKits(ChestTier tier) {
        if (tier == null || tier == ChestTier.WOOD) {
            return 0;
        }
        return Math.max(0, requiredKitsPerTier() - getInstalledKits(tier));
    }

    public boolean hasAnyInstalledKits() {
        ensureMigrated();
        return copperKits > 0 || ironKits > 0 || thoriumKits > 0 || cobaltKits > 0 || adamantiteKits > 0;
    }

    public BetterChestTierComponent withAddedKit(ChestTier tier) {
        ensureMigrated();
        BetterChestTierComponent copy = copyInternal();
        if (tier != null && tier != ChestTier.WOOD) {
            copy.setRawKits(tier, copy.getRawKits(tier) + 1);
            copy.legacyTierName = copy.getEffectiveTier().name();
        }
        return copy;
    }

    public BetterChestTierComponent mergedWith(BetterChestTierComponent other, boolean resultIsLarge) {
        ensureMigrated();
        int c = this.copperKits;
        int i = this.ironKits;
        int t = this.thoriumKits;
        int co = this.cobaltKits;
        int a = this.adamantiteKits;
        if (other != null) {
            other.ensureMigrated();
            c += other.copperKits;
            i += other.ironKits;
            t += other.thoriumKits;
            co += other.cobaltKits;
            a += other.adamantiteKits;
        }
        return new BetterChestTierComponent(resultIsLarge, c, i, t, co, a);
    }

    public List<ItemStack> toUpgradeItemStacks() {
        ensureMigrated();
        List<ItemStack> drops = new ArrayList<>();
        int totalSteps = 0;
        for (ChestTier tier : ChestTier.values()) {
            if (tier == ChestTier.WOOD || tier.getIngotItemId() == null) {
                continue;
            }
            int steps = getRawKits(tier);
            if (steps > 0) {
                drops.add(new ItemStack(tier.getIngotItemId(), steps * tier.getIngotCostPerStep()));
                totalSteps += steps;
            }
        }
        if (totalSteps > 0) {
            drops.add(new ItemStack(ChestTier.DEFAULT_WOOD_ITEM_ID, totalSteps * ChestTier.WOOD_PER_STEP));
        }
        return drops;
    }

    public void clearAllKits() {
        hasExplicitKits = true;
        copperKits = 0;
        ironKits = 0;
        thoriumKits = 0;
        cobaltKits = 0;
        adamantiteKits = 0;
        legacyTierName = ChestTier.WOOD.name();
    }

    private int getRawKits(ChestTier tier) {
        if (tier == null) {
            return 0;
        }
        return switch (tier) {
            case WOOD -> 0;
            case COPPER -> copperKits;
            case IRON -> ironKits;
            case THORIUM -> thoriumKits;
            case COBALT -> cobaltKits;
            case ADAMANTITE -> adamantiteKits;
        };
    }

    private void setRawKits(ChestTier tier, int count) {
        int clamped = Math.max(0, count);
        switch (tier) {
            case WOOD -> {}
            case COPPER -> copperKits = clamped;
            case IRON -> ironKits = clamped;
            case THORIUM -> thoriumKits = clamped;
            case COBALT -> cobaltKits = clamped;
            case ADAMANTITE -> adamantiteKits = clamped;
        }
    }

    private BetterChestTierComponent copyInternal() {
        ensureMigrated();
        return new BetterChestTierComponent(isLarge, copperKits, ironKits, thoriumKits, cobaltKits, adamantiteKits);
    }

    @Override
    public Component<ChunkStore> clone() {
        return copyInternal();
    }
}
