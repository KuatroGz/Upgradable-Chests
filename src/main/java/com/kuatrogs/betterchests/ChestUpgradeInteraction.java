package com.kuatrogs.betterchests;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.InteractionContext;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.inventory.Inventory;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.modules.interaction.interaction.CooldownHandler;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.client.SimpleBlockInteraction;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkGrid;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3i;

import java.util.Optional;

/**
 * Secondary (Right-Click) item interaction for Better Chests Upgrade Kits.
 * No crouching needed: simply aim at any unifiable chest and Right-Click to apply 1 upgrade step.
 * <ul>
 *   <li>Small chest: 1 kit completes the tier and immediately transforms the 3D chest block.</li>
 *   <li>Double chest: 1st kit adds +1 row immediately without transforming yet; 2nd kit completes
 *       the tier (+1 more row) and transforms the chest into the upgraded 3D Large chest.</li>
 * </ul>
 */
public final class ChestUpgradeInteraction extends SimpleBlockInteraction {

    public static final BuilderCodec<ChestUpgradeInteraction> CODEC =
            BuilderCodec.builder(ChestUpgradeInteraction.class, ChestUpgradeInteraction::new, SimpleBlockInteraction.CODEC)
                    .build();

    public ChestUpgradeInteraction() {
    }

    @Override
    protected void interactWithBlock(
            World world,
            CommandBuffer<EntityStore> commandBuffer,
            InteractionType interactionType,
            InteractionContext context,
            ItemStack heldItem,
            ChunkGrid chunkGrid,
            Vector3i targetPos,
            CooldownHandler cooldownHandler
    ) {
        Ref<EntityStore> entityRef = context.getEntity();
        Player player = commandBuffer.getComponent(entityRef, Player.getComponentType());
        PlayerRef playerRef = commandBuffer.getComponent(entityRef, PlayerRef.getComponentType());
        if (player == null || playerRef == null || ItemStack.isEmpty(heldItem)) {
            return;
        }

        Optional<ChestTier> targetTierOpt = ChestTier.fromUpgradeKitItemId(heldItem.getItemId());
        if (targetTierOpt.isEmpty()) {
            return;
        }

        ChestBlockHelper.ResolvedChest resolved = ChestBlockHelper.resolve(chunkGrid, targetPos);
        if (resolved == null || resolved.blockType() == null) {
            return;
        }

        Optional<ChestTier.ChestMatch> matchOpt = ChestTier.fromBlockType(resolved.blockType());
        if (matchOpt.isEmpty()) {
            playerRef.sendMessage(Message.raw("[Upgradable Chest] Este bloque no es un cofre unificable mejorable."));
            return;
        }

        ChestTier detectedTier = matchOpt.get().tier();
        boolean detectedIsLarge = matchOpt.get().isLarge();
        ChestTier targetTier = targetTierOpt.get();

        ChestBlockHelper.UpgradeResult result = ChestBlockHelper.applyOneUpgradeKit(
                chunkGrid.getStore(),
                resolved.blockEntityRef(),
                resolved.containerBlock(),
                resolved.blockStateInfo(),
                detectedTier,
                detectedIsLarge,
                targetTier
        );

        if (result.success()) {
            Inventory inventory = player.getInventory();
            if (inventory != null && inventory.getHotbar() != null) {
                inventory.getHotbar().removeItemStackFromSlot(inventory.getActiveHotbarSlot(), 1);
            }

            // Transform the 3D chest block ONLY when the tier is completed (1/1 small, 2/2 double)
            if (result.tierCompleted()) {
                ChestBlockHelper.swapChestVisualBlock(
                        chunkGrid,
                        resolved.originPos(),
                        result.newEffectiveTier(),
                        detectedIsLarge
                );
            }
        }

        playerRef.sendMessage(Message.raw(result.feedbackMessage()));
    }

    @Override
    protected void simulateInteractWithBlock(
            InteractionType interactionType,
            InteractionContext context,
            ItemStack heldItem,
            World world,
            ChunkGrid chunkGrid,
            Vector3i targetPos
    ) {
        // Server-authoritative upgrade
    }
}
