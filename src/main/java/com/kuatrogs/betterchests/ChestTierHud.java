package com.kuatrogs.betterchests;

import com.hypixel.hytale.server.core.entity.entities.player.hud.CustomUIHud;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;

import java.util.Optional;

/**
 * Lightweight, display-only HUD badge shown at the top of the screen while a unifiable
 * Better Chest is open, displaying its tier (WOOD TIER -> ADAMANTITE TIER), row count,
 * stack multiplier, and next-tier upgrade hint (Crouch + Right-Click).
 */
public final class ChestTierHud extends CustomUIHud {

    public static final String HUD_KEY = "UpgradableChest_TierBadge";
    private static final String UI_LAYOUT = "Pages/UpgradableChest/ChestTierHud.ui";

    private final String badgeText;
    private final String textColor;

    public ChestTierHud(PlayerRef playerRef, BetterChestTierComponent tierComp) {
        super(playerRef, HUD_KEY, 100);
        this.badgeText = formatBadgeText(tierComp);
        this.textColor = resolveTierColor(tierComp);
    }

    @Override
    protected void build(UICommandBuilder cmd) {
        cmd.append(UI_LAYOUT);
        cmd.set("#TierLabel.Text", badgeText);
        cmd.set("#TierLabel.Style.TextColor", textColor);
    }

    public static String formatBadgeText(BetterChestTierComponent comp) {
        ChestTier active = comp.getEffectiveTier();
        int rows = comp.getRows();
        StringBuilder sb = new StringBuilder();

        sb.append(active.getTierLabel());

        int halfSteps = comp.getStackMultiplierHalfSteps();
        if (halfSteps > 2) {
            sb.append("  •  STACK x").append(ChestTier.formatStackMultiplier(halfSteps));
        }

        sb.append("  •  ").append(rows).append(" ROWS");

        Optional<ChestTier> nextOpt = comp.getNextTier();
        if (nextOpt.isPresent()) {
            ChestTier next = nextOpt.get();
            int installed = comp.getInstalledKits(next);
            int required = comp.requiredKitsPerTier();
            if (installed > 0) {
                sb.append("  •  ").append(next.getDisplayNameEn().toUpperCase())
                        .append(" (").append(installed).append("/").append(required).append(")");
            }
            sb.append("  •  SHIFT+CLICK: UPGRADE");
        }

        return sb.toString();
    }

    public static String resolveTierColor(BetterChestTierComponent comp) {
        ChestTier displayTier = comp.getEffectiveTier();
        Optional<ChestTier> nextOpt = comp.getNextTier();
        if (displayTier == ChestTier.WOOD && nextOpt.isPresent() && comp.getInstalledKits(nextOpt.get()) > 0) {
            displayTier = nextOpt.get();
        }
        return switch (displayTier) {
            case WOOD -> "#c8a882";
            case COPPER -> "#e59866";
            case IRON -> "#d5e1ed";
            case THORIUM -> "#4be38a";
            case COBALT -> "#58a6ff";
            case ADAMANTITE -> "#ff5c77";
        };
    }
}
