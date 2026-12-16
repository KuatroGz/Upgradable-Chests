package com.kuatrogs.betterchests;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.CommandBase;

public final class BetterChestsCommand extends CommandBase {

    public BetterChestsCommand() {
        super("upgradablechest", "Shows Upgradable Chest tier progression (KuatroGs)");
    }

    @Override
    protected void executeSync(CommandContext context) {
        StringBuilder sb = new StringBuilder();
        sb.append("=== Upgradable Chest v1.0.1 (KuatroGs) ===\n");
        sb.append("Crouch + Interact (or Right-Click with an Upgrade Kit) on any unifiable chest (20 ingots + 10 wood per step):\n");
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
}
