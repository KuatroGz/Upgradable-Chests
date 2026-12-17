package com.kuatrogs.betterchests;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.CommandBase;

public final class BetterChestsCommand extends CommandBase {

    public BetterChestsCommand() {
        super("upgradablechest", "Shows Upgradable Chest tier progression and settings (KuatroGs)");
        addSubCommand(new ToggleCrouchMenuCommand());
    }

    @Override
    protected void executeSync(CommandContext context) {
        boolean crouchMenuEnabled = UpgradableChestConfig.isCrouchUpgradeMenuEnabled();
        StringBuilder sb = new StringBuilder();
        sb.append("=== Upgradable Chest v1.0.2 (KuatroGs) ===\n");
        sb.append("Crouch + Interact menu: ").append(crouchMenuEnabled ? "ENABLED" : "DISABLED")
                .append(" (use /upgradablechest crouchmenu to toggle)\n");
        sb.append("Upgrade via Right-Click with an Upgrade Kit")
                .append(crouchMenuEnabled ? " or Crouch + Interact" : "")
                .append(" on any unifiable chest (20 ingots + 10 wood per step):\n");
        for (ChestTier tier : ChestTier.values()) {
            sb.append(" - ")
                    .append(tier.getTierLabel())
                    .append(": Small ").append(tier.getRows(false)).append(" rows (").append(tier.getSmallCapacity()).append(")")
                    .append(" | Double ").append(tier.getRows(true)).append(" rows (").append(tier.getLargeCapacity()).append(")")
                    .append(" | Stack x").append(tier.getStackMultiplier())
                    .append("\n");
        }
        context.sendMessage(Message.raw(sb.toString().trim()));
    }

    private static final class ToggleCrouchMenuCommand extends CommandBase {

        ToggleCrouchMenuCommand() {
            super("crouchmenu", "Toggles the Crouch + Interact upgrade menu on or off");
        }

        @Override
        protected void executeSync(CommandContext context) {
            boolean enabled = UpgradableChestConfig.toggleCrouchUpgradeMenu();
            if (enabled) {
                context.sendMessage(Message.raw(
                        "[Upgradable Chest] Crouch + Interact upgrade menu is now ENABLED."
                ));
            } else {
                context.sendMessage(Message.raw(
                        "[Upgradable Chest] Crouch + Interact upgrade menu is now DISABLED. Use Upgrade Kits (Right-Click) to upgrade chests."
                ));
            }
        }
    }
}
