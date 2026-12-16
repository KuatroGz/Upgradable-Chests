package com.kuatrogs.betterchests;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.CommandBase;

public final class BetterChestsCommand extends CommandBase {

    public BetterChestsCommand() {
        super("upgradablechest", "Muestra la progresión de Upgradable Chest (KuatroGs)");
    }

    @Override
    protected void executeSync(CommandContext context) {
        StringBuilder sb = new StringBuilder();
        sb.append("=== Upgradable Chest v1.0.0 (KuatroGs) ===\n");
        sb.append("Agáchate + Clic Derecho (o usa un Upgrade Kit con Clic Derecho) en cualquier cofre unificable (20 lingotes + 10 madera por paso):\n");
        for (ChestTier tier : ChestTier.values()) {
            sb.append(" - ")
                    .append(tier.getTierLabel())
                    .append(": Pequeño ").append(tier.getRows(false)).append(" filas (").append(tier.getSmallCapacity()).append(")")
                    .append(" | Doble ").append(tier.getRows(true)).append(" filas (").append(tier.getLargeCapacity()).append(")")
                    .append(" | Stack x").append(tier.getStackMultiplier())
                    .append("\n");
        }
        context.sendMessage(Message.raw(sb.toString().trim()));
    }
}
