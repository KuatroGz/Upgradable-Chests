package com.kuatrogs.betterchests;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.universe.world.connectedblocks.ConnectedBlockRuleSet;
import com.hypixel.hytale.server.core.universe.world.connectedblocks.CustomTemplateConnectedBlockRuleSet;

import java.util.Locale;
import java.util.Optional;

public enum ChestTier {
    WOOD(
            "Madera",
            "Wood",
            18,
            36,
            1,
            "Furniture_Crude_Chest_Small",
            "Furniture_Crude_Chest_Large",
            null
    ),
    COPPER(
            "Cobre",
            "Copper",
            22,
            45,
            1,
            "UpgradableChest_Copper_Chest_Small",
            "UpgradableChest_Copper_Chest_Large",
            "Ingredient_Bar_Copper"
    ),
    IRON(
            "Hierro",
            "Iron",
            27,
            54,
            1,
            "UpgradableChest_Iron_Chest_Small",
            "UpgradableChest_Iron_Chest_Large",
            "Ingredient_Bar_Iron"
    ),
    THORIUM(
            "Torio",
            "Thorium",
            27,
            54,
            2,
            "UpgradableChest_Thorium_Chest_Small",
            "UpgradableChest_Thorium_Chest_Large",
            "Ingredient_Bar_Thorium"
    ),
    COBALT(
            "Cobalto",
            "Cobalt",
            27,
            54,
            3,
            "UpgradableChest_Cobalt_Chest_Small",
            "UpgradableChest_Cobalt_Chest_Large",
            "Ingredient_Bar_Cobalt"
    ),
    ADAMANTITE(
            "Adamantita",
            "Adamantite",
            27,
            54,
            4,
            "UpgradableChest_Adamantite_Chest_Small",
            "UpgradableChest_Adamantite_Chest_Large",
            "Ingredient_Bar_Adamantite"
    );

    public static final int COLUMNS = 9;
    public static final int INGOTS_PER_STEP = 20;
    public static final int WOOD_PER_STEP = 10;
    public static final String DEFAULT_WOOD_ITEM_ID = "Wood_Oak_Trunk";
    public static final String WOOD_RESOURCE_TYPE = "Wood_Trunk";

    private final String displayNameEs;
    private final String displayNameEn;
    private final int smallCapacity;
    private final int largeCapacity;
    private final int stackMultiplier;
    private final String smallBlockId;
    private final String largeBlockId;
    private final String ingotItemId;

    ChestTier(
            String displayNameEs,
            String displayNameEn,
            int smallCapacity,
            int largeCapacity,
            int stackMultiplier,
            String smallBlockId,
            String largeBlockId,
            String ingotItemId
    ) {
        this.displayNameEs = displayNameEs;
        this.displayNameEn = displayNameEn;
        this.smallCapacity = smallCapacity;
        this.largeCapacity = largeCapacity;
        this.stackMultiplier = stackMultiplier;
        this.smallBlockId = smallBlockId;
        this.largeBlockId = largeBlockId;
        this.ingotItemId = ingotItemId;
    }

    public String getDisplayNameEs() {
        return displayNameEs;
    }

    public String getDisplayNameEn() {
        return displayNameEn;
    }

    public Message getTranslatedName() {
        return Message.translation("server.upgradablechest.tier." + name().toLowerCase(Locale.ROOT));
    }

    public String getTierLabel() {
        return displayNameEn.toUpperCase() + " TIER";
    }

    public String getRequirementsTitle() {
        return displayNameEn.toUpperCase() + " TIER REQUIREMENTS";
    }

    public int getSmallCapacity() {
        return smallCapacity;
    }

    public int getLargeCapacity() {
        return largeCapacity;
    }

    public int getCapacity(boolean isLarge) {
        return isLarge ? largeCapacity : smallCapacity;
    }

    public int getRows(boolean isLarge) {
        return getCapacity(isLarge) / COLUMNS;
    }

    public int getStackMultiplier() {
        return stackMultiplier;
    }

    /**
     * Returns the stack multiplier in half-steps (2 = x1, 3 = x1.5, 4 = x2, 6 = x3, 8 = x4):
     * <ul>
     *   <li>Small: Thorium x1.5 (3), Cobalt x2 (4), Adamantite x3 (6)</li>
     *   <li>Double: Thorium x2 (4), Cobalt x3 (6), Adamantite x4 (8)</li>
     * </ul>
     */
    public int getStackMultiplierHalfSteps(boolean isLarge) {
        return switch (this) {
            case WOOD, COPPER, IRON -> 2;
            case THORIUM -> isLarge ? 4 : 3;
            case COBALT -> isLarge ? 6 : 4;
            case ADAMANTITE -> isLarge ? 8 : 6;
        };
    }

    public static int effectiveMaxStackForHalfSteps(int baseMaxStack, int halfSteps) {
        if (baseMaxStack <= 1 || halfSteps <= 2) {
            return baseMaxStack;
        }
        return (int) Math.min(Integer.MAX_VALUE, ((long) baseMaxStack * halfSteps) / 2L);
    }

    public static String formatStackMultiplier(int halfSteps) {
        int clamped = Math.max(2, halfSteps);
        if (clamped % 2 == 0) {
            return Integer.toString(clamped / 2);
        }
        return (clamped / 2) + ".5";
    }

    public String getSmallBlockId() {
        return smallBlockId;
    }

    public String getLargeBlockId() {
        return largeBlockId;
    }

    public String getBlockId(boolean isLarge) {
        return isLarge ? largeBlockId : smallBlockId;
    }

    /**
     * Resolves the upgraded block ID for a specific chest style family (e.g. {@code "Ancient"},
     * {@code "Human_Ruins"}, {@code "Lumberjack"}, {@code "Tavern"}, {@code "Village"}, or
     * {@code "Crude"}).
     */
    public String getBlockId(String styleFamily, boolean isLarge) {
        if (this == WOOD) {
            return getBlockId(isLarge);
        }
        if (styleFamily == null || styleFamily.isBlank() || "Crude".equals(styleFamily)) {
            return getBlockId(isLarge);
        }
        String suffix = isLarge ? "_Chest_Large" : "_Chest_Small";
        return "UpgradableChest_" + styleFamily + "_" + displayNameEn + suffix;
    }

    /**
     * Resolves the individual (Small) chest item ID dropped when breaking a chest of this tier
     * and style family.
     */
    public String getSmallDropItemId(String styleFamily) {
        String fam = (styleFamily == null || styleFamily.isBlank()) ? "Crude" : styleFamily;
        if (this == WOOD) {
            if ("Dungeon_Chest_Epic".equals(fam)) {
                return "Furniture_Dungeon_Chest_Epic";
            }
            return "Furniture_" + fam + "_Chest_Small";
        }
        return getBlockId(fam, false);
    }

    /**
     * Strips Hytale's runtime state prefix ({@code "*"}) and suffix ({@code "_State_..."})
     * from a {@link BlockType#getId()} (e.g. {@code "*BetterChests_Ancient_Copper_Chest_Large_State_Definitions_CloseWindow"}
     * -> {@code "BetterChests_Ancient_Copper_Chest_Large"}).
     */
    public static String normalizeBlockId(String blockId) {
        if (blockId == null) {
            return null;
        }
        String clean = blockId.startsWith("*") ? blockId.substring(1) : blockId;
        int stateIdx = clean.indexOf("_State_");
        if (stateIdx > 0) {
            clean = clean.substring(0, stateIdx);
        }
        return clean;
    }

    /**
     * Extracts the chest style family from either a vanilla chest ID (e.g. {@code Furniture_Ancient_Chest_Small}
     * -> {@code "Ancient"}) or an upgraded BetterChests ID (e.g. {@code BetterChests_Human_Ruins_Copper_Chest_Large}
     * -> {@code "Human_Ruins"}, {@code BetterChests_Copper_Chest_Small} -> {@code "Crude"}).
     */
    public static String extractStyleFamily(String rawBlockId) {
        String blockId = normalizeBlockId(rawBlockId);
        if (blockId == null || blockId.isBlank()) {
            return "Crude";
        }
        if (blockId.startsWith("UpgradableChest_")) {
            String rest = blockId.substring("UpgradableChest_".length());
            if (rest.endsWith("_Chest_Large")) {
                rest = rest.substring(0, rest.length() - "_Chest_Large".length());
            } else if (rest.endsWith("_Chest_Small")) {
                rest = rest.substring(0, rest.length() - "_Chest_Small".length());
            }
            for (ChestTier tier : values()) {
                if (tier == WOOD) {
                    continue;
                }
                if (rest.equals(tier.displayNameEn)) {
                    return "Crude";
                }
                String tierSuffix = "_" + tier.displayNameEn;
                if (rest.endsWith(tierSuffix)) {
                    return rest.substring(0, rest.length() - tierSuffix.length());
                }
            }
            return "Crude";
        }
        if (blockId.startsWith("Furniture_")) {
            String rest = blockId.substring("Furniture_".length());
            if (rest.endsWith("_Chest_Large")) {
                return rest.substring(0, rest.length() - "_Chest_Large".length());
            }
            if (rest.endsWith("_Chest_Small")) {
                return rest.substring(0, rest.length() - "_Chest_Small".length());
            }
            if (rest.endsWith("_Large")) {
                return rest.substring(0, rest.length() - "_Large".length());
            }
            if (rest.endsWith("_Small")) {
                return rest.substring(0, rest.length() - "_Small".length());
            }
            return rest;
        }
        return "Crude";
    }

    public String getIngotItemId() {
        return ingotItemId;
    }

    public String getUpgradeKitItemId() {
        return this == WOOD ? null : "UpgradableChest_Upgrade_Kit_" + displayNameEn;
    }

    public static Optional<ChestTier> fromUpgradeKitItemId(String itemId) {
        if (itemId == null || itemId.isBlank()) {
            return Optional.empty();
        }
        for (ChestTier tier : values()) {
            String kitId = tier.getUpgradeKitItemId();
            if (kitId != null && kitId.equals(itemId)) {
                return Optional.of(tier);
            }
        }
        return Optional.empty();
    }

    public int getIngotCostPerStep() {
        return this == WOOD ? 0 : INGOTS_PER_STEP;
    }

    public int getWoodCostPerStep() {
        return this == WOOD ? 0 : WOOD_PER_STEP;
    }

    public boolean canUpgradeTo(ChestTier target) {
        return target != null && target.ordinal() == this.ordinal() + 1;
    }

    public Optional<ChestTier> nextTier() {
        ChestTier[] all = values();
        int nextIndex = this.ordinal() + 1;
        return nextIndex < all.length ? Optional.of(all[nextIndex]) : Optional.empty();
    }

    public Optional<ChestTier> previousTier() {
        int prevIndex = this.ordinal() - 1;
        return prevIndex >= 0 ? Optional.of(values()[prevIndex]) : Optional.empty();
    }

    public int effectiveMaxStack(int baseMaxStack) {
        if (baseMaxStack <= 1) {
            return baseMaxStack;
        }
        return baseMaxStack * stackMultiplier;
    }

    /**
     * Resolves a placed {@link BlockType} into a {@link ChestMatch} ONLY if it is a
     * unifiable chest (can merge into a double chest or is already a unified double chest).
     * Non-unifiable containers such as Legendary Chest or Small Red Christmas Packet
     * intentionally return {@link Optional#empty()}.
     */
    public static Optional<ChestMatch> fromBlockType(BlockType blockType) {
        if (blockType == null) {
            return Optional.empty();
        }
        String blockId = normalizeBlockId(blockType.getId());
        if (blockId != null && blockId.startsWith("UpgradableChest_")) {
            boolean isLarge = blockId.endsWith("_Chest_Large");
            boolean isSmall = blockId.endsWith("_Chest_Small");
            if (isLarge || isSmall) {
                for (ChestTier tier : values()) {
                    if (tier == WOOD) {
                        continue;
                    }
                    String token = "_" + tier.displayNameEn + "_Chest_";
                    if (blockId.contains(token)) {
                        return Optional.of(new ChestMatch(tier, isLarge));
                    }
                }
            }
        }

        // 1. Small chest that can unify into a double chest ("Double" connected-block rule)
        ConnectedBlockRuleSet ruleSet = blockType.getConnectedBlockRuleSet();
        if (ruleSet instanceof CustomTemplateConnectedBlockRuleSet customRules
                && customRules.getShapeNameToBlockPatternMap() != null
                && customRules.getShapeNameToBlockPatternMap().containsKey("Double")) {
            return Optional.of(new ChestMatch(WOOD, false));
        }

        // 2. Already-unified double chest (strictly "Chest_Large", excluding Legendary/special chests)
        if ("Chest_Large".equals(blockType.getHitboxType())) {
            return Optional.of(new ChestMatch(WOOD, true));
        }

        return Optional.empty();
    }

    public record ChestMatch(ChestTier tier, boolean isLarge) {
        public int capacity() {
            return tier.getCapacity(isLarge);
        }

        public int rows() {
            return tier.getRows(isLarge);
        }
    }
}
