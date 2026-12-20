package com.kuatrogs.betterchests;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import com.hypixel.hytale.server.core.entity.InteractionContext;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.movement.MovementStatesComponent;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.modules.interaction.interaction.CooldownHandler;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.server.OpenContainerInteraction;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkGrid;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3i;

import java.util.Optional;

/**
 * Extends vanilla {@link OpenContainerInteraction}:
 * <ul>
 *   <li>Normal Right-Click: opens 100% native Hytale chest HUD (with 6-row native scroll
 *       and x2/x3/x4 auto-stacking for Thorium/Cobalt/Adamantite).</li>
 *   <li>Crouch + Right-Click on any unifiable chest: opens the Workbench-style {@link ChestUpgradePage}.</li>
 *   <li>Non-unifiable containers (Legendary Chest, Small Red Christmas Packet, barrels, etc.)
 *       are 100% untouched vanilla containers.</li>
 * </ul>
 */
public final class BetterOpenContainerInteraction extends OpenContainerInteraction {

    public static final BuilderCodec<BetterOpenContainerInteraction> CODEC =
            BuilderCodec.builder(BetterOpenContainerInteraction.class, BetterOpenContainerInteraction::new, OpenContainerInteraction.CODEC)
                    .build();

    public BetterOpenContainerInteraction() {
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
        ChestBlockHelper.ResolvedChest resolved = ChestBlockHelper.resolve(chunkGrid, targetPos);
        if (resolved != null && resolved.blockType() != null) {
            Optional<ChestTier.ChestMatch> matchOpt = ChestTier.fromBlockType(resolved.blockType());
            if (matchOpt.isPresent()) {
                ChestTier detectedTier = matchOpt.get().tier();
                boolean detectedIsLarge = matchOpt.get().isLarge();

                BetterChestTierComponent tierComp = BetterChestTierComponent.getComponentType() != null
                        ? chunkGrid.getStore().getComponent(resolved.blockEntityRef(), BetterChestTierComponent.getComponentType())
                        : null;

                // Initialize or self-heal BetterChestTierComponent from the BlockType ground truth
                if (BetterChestTierComponent.getComponentType() != null
                        && ((tierComp == null && detectedTier != ChestTier.WOOD)
                        || (tierComp != null && (tierComp.isLarge() != detectedIsLarge
                                || tierComp.getEffectiveTier().ordinal() < detectedTier.ordinal())))) {
                    tierComp = new BetterChestTierComponent(detectedTier, detectedIsLarge);
                    chunkGrid.getStore().putComponent(
                            resolved.blockEntityRef(),
                            BetterChestTierComponent.getComponentType(),
                            tierComp
                    );
                    if (resolved.blockStateInfo() != null) {
                        resolved.blockStateInfo().markNeedsSaving();
                    }
                }

                if (tierComp != null) {
                    short desiredCap = (short) tierComp.getCapacity();
                    if (resolved.containerBlock().getItemContainer() == null
                            || resolved.containerBlock().getItemContainer().getCapacity() != desiredCap) {
                        ChestBlockHelper.resizeContainerInPlace(
                                resolved.containerBlock(),
                                desiredCap,
                                null,
                                chunkGrid.getStore(),
                                resolved.blockStateInfo()
                        );
                    }
                    ChestBlockHelper.ensureStackMultiplierListener(
                            resolved.containerBlock().getItemContainer(),
                            chunkGrid.getStore(),
                            resolved.blockEntityRef()
                    );
                    int halfSteps = tierComp.getStackMultiplierHalfSteps();
                    if (halfSteps > 2) {
                        ChestBlockHelper.compactStacksInPlace(resolved.containerBlock().getItemContainer(), halfSteps);
                    }
                }

                // Crouch + Right-Click -> Workbench-style UPGRADE panel
                Ref<EntityStore> entityRef = context.getEntity();
                MovementStatesComponent movement = commandBuffer.getComponent(entityRef, MovementStatesComponent.getComponentType());
                boolean isCrouching = movement != null
                        && movement.getMovementStates() != null
                        && movement.getMovementStates().crouching;

                if (isCrouching && UpgradableChestConfig.isCrouchUpgradeMenuEnabled()) {
                    Player player = commandBuffer.getComponent(entityRef, Player.getComponentType());
                    PlayerRef playerRef = commandBuffer.getComponent(entityRef, PlayerRef.getComponentType());
                    if (player != null && playerRef != null) {
                        Store<EntityStore> store = entityRef.getStore();
                        String chestTitle = detectedIsLarge ? "LARGE CHEST" : "SMALL CHEST";
                        Item blockItem = resolved.blockType().getItem();
                        String blockItemId = blockItem != null ? blockItem.getId() : null;

                        ChestUpgradePage page = new ChestUpgradePage(
                                playerRef,
                                chunkGrid,
                                resolved.originPos(),
                                resolved.blockEntityRef(),
                                resolved.containerBlock(),
                                resolved.blockStateInfo(),
                                detectedTier,
                                detectedIsLarge,
                                chestTitle,
                                blockItemId
                        );
                        player.getPageManager().openCustomPage(entityRef, store, page);
                        return;
                    }
                }
            }
        }

        // Normal Right-Click -> 100% native Hytale HUD
        super.interactWithBlock(world, commandBuffer, interactionType, context, heldItem, chunkGrid, targetPos, cooldownHandler);
    }
}
