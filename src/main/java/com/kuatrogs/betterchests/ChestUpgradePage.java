package com.kuatrogs.betterchests;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.pages.InteractiveCustomUIPage;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.modules.block.BlockModule;
import com.hypixel.hytale.server.core.modules.block.components.ItemContainerBlock;
import com.hypixel.hytale.server.core.ui.ItemGridSlot;
import com.hypixel.hytale.server.core.ui.builder.EventData;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkGrid;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3i;

import java.util.Optional;

/**
 * Workbench-style Chest Upgrade Panel opened via Crouch + Right-Click on any unifiable chest.
 * Normal Right-Click opens the 100% native Hytale chest HUD with 6-row scroll and x2/x3/x4 stacking.
 */
public final class ChestUpgradePage extends InteractiveCustomUIPage<ChestUpgradePage.UpgradeUiEvent> {

    private static final String UI_LAYOUT = "Pages/UpgradableChest/ChestUpgradePage.ui";

    private final PlayerRef playerRef;
    private final ChunkGrid chunkGrid;
    private final Vector3i originPos;
    private final Store<ChunkStore> chunkStore;
    private Ref<ChunkStore> blockEntityRef;
    private ItemContainerBlock containerBlock;
    private BlockModule.BlockStateInfo blockStateInfo;
    private ChestTier detectedTier;
    private final boolean detectedIsLarge;
    private final String chestDisplayName;
    private String chestBlockItemId;

    public ChestUpgradePage(
            PlayerRef playerRef,
            ChunkGrid chunkGrid,
            Vector3i originPos,
            Ref<ChunkStore> blockEntityRef,
            ItemContainerBlock containerBlock,
            BlockModule.BlockStateInfo blockStateInfo,
            ChestTier detectedTier,
            boolean detectedIsLarge,
            String chestDisplayName,
            String chestBlockItemId
    ) {
        super(playerRef, CustomPageLifetime.CanDismissOrCloseThroughInteraction, UpgradeUiEvent.CODEC);
        this.playerRef = playerRef;
        this.chunkGrid = chunkGrid;
        this.originPos = new Vector3i(originPos);
        this.chunkStore = chunkGrid.getStore();
        this.blockEntityRef = blockEntityRef;
        this.containerBlock = containerBlock;
        this.blockStateInfo = blockStateInfo;
        this.detectedTier = detectedTier != null ? detectedTier : ChestTier.WOOD;
        this.detectedIsLarge = detectedIsLarge;
        this.chestDisplayName = chestDisplayName;
        this.chestBlockItemId = chestBlockItemId;
    }

    @Override
    public void build(
            Ref<EntityStore> ref,
            UICommandBuilder cmd,
            UIEventBuilder events,
            Store<EntityStore> store
    ) {
        cmd.append(UI_LAYOUT);
        refreshUi(ref, cmd, store);
        events.addEventBinding(CustomUIEventBindingType.Activating, "#BtnUpgrade", EventData.of("Action", "UPGRADE"));
    }

    @Override
    public void handleDataEvent(Ref<EntityStore> ref, Store<EntityStore> store, UpgradeUiEvent data) {
        if (data == null || !"UPGRADE".equals(data.action)) {
            return;
        }
        if (blockEntityRef == null || !blockEntityRef.isValid()) {
            return;
        }
        Player player = store.getComponent(ref, Player.getComponentType());
        if (player == null) {
            return;
        }

        BetterChestTierComponent currentComp = resolveTierComponent();
        Optional<ChestTier> nextOpt = currentComp.getNextTier();
        if (nextOpt.isEmpty()) {
            playerRef.sendMessage(Message.translation("server.upgradablechest.msg.maxTier"));
            return;
        }

        ChestTier nextTier = nextOpt.get();
        boolean consumed = ChestMaterialService.consumeMaterials(
                player.getInventory(),
                containerBlock.getItemContainer(),
                nextTier,
                1
        );
        if (!consumed) {
            playerRef.sendMessage(Message.translation("server.upgradablechest.msg.missingMaterials")
                    .param("ingots", nextTier.getIngotCostPerStep())
                    .param("tier", nextTier.getTranslatedName())
                    .param("wood", nextTier.getWoodCostPerStep()));
            return;
        }

        ChestBlockHelper.UpgradeResult result = ChestBlockHelper.applyOneUpgradeKit(
                chunkStore,
                blockEntityRef,
                containerBlock,
                blockStateInfo,
                detectedTier,
                detectedIsLarge,
                nextTier
        );

        // If this tier has a dedicated visual chest block asset (e.g. Copper), swap the 3D block in-place
        if (result.success() && result.tierCompleted()) {
            this.detectedTier = result.newEffectiveTier();
            ChestBlockHelper.ResolvedChest swapped = ChestBlockHelper.swapChestVisualBlock(
                    chunkGrid,
                    originPos,
                    result.newEffectiveTier(),
                    currentComp.isLarge()
            );
            if (swapped != null) {
                this.blockEntityRef = swapped.blockEntityRef();
                this.containerBlock = swapped.containerBlock();
                this.blockStateInfo = swapped.blockStateInfo();
                if (swapped.blockType() != null) {
                    Item item = swapped.blockType().getItem();
                    if (item != null) {
                        this.chestBlockItemId = item.getId();
                    }
                }
            }
        }

        playerRef.sendMessage(result.feedbackMessage());

        UICommandBuilder update = new UICommandBuilder();
        refreshUi(ref, update, store);
        sendUpdate(update, false);
    }

    private BetterChestTierComponent resolveTierComponent() {
        if (blockEntityRef != null && blockEntityRef.isValid() && BetterChestTierComponent.getComponentType() != null) {
            BetterChestTierComponent comp = chunkStore.getComponent(blockEntityRef, BetterChestTierComponent.getComponentType());
            if (comp != null) {
                return comp;
            }
        }
        return new BetterChestTierComponent(detectedTier, detectedIsLarge);
    }

    private void refreshUi(Ref<EntityStore> ref, UICommandBuilder cmd, Store<EntityStore> store) {
        BetterChestTierComponent tierComp = resolveTierComponent();
        ChestTier activeTier = tierComp.getEffectiveTier();

        cmd.set("#ChestNameTitle.Text", chestDisplayName);
        cmd.set("#TierLabel.Text", activeTier.getTierLabel());
        cmd.set("#TierLabel.Style.TextColor", ChestTierHud.resolveTierColor(tierComp));

        if (chestBlockItemId != null && !chestBlockItemId.isBlank()) {
            cmd.set("#ChestIconPreview.Slots", new ItemGridSlot[]{new ItemGridSlot(new ItemStack(chestBlockItemId, 1))});
        }

        int cap = tierComp.getCapacity();
        int halfSteps = tierComp.getStackMultiplierHalfSteps();
        String sizeText = (cap % ChestTier.COLUMNS == 0)
                ? (tierComp.getRows() + " ROWS (" + cap + " SLOTS)")
                : (cap + " SLOTS");
        String stats = sizeText
                + (halfSteps > 2 ? "  •  STACK x" + ChestTier.formatStackMultiplier(halfSteps) : "");
        cmd.set("#TierStats.Text", stats);

        Player player = store.getComponent(ref, Player.getComponentType());
        Optional<ChestTier> nextOpt = tierComp.getNextTier();

        if (nextOpt.isEmpty()) {
            cmd.set("#RequirementsTitle.Text", "MAX TIER REACHED");
            cmd.set("#IngotSlot.Slots", new ItemGridSlot[]{new ItemGridSlot(new ItemStack(ChestTier.ADAMANTITE.getIngotItemId(), 1))});
            cmd.set("#IngotCount.Text", "MAX");
            cmd.set("#IngotCount.Style.TextColor", "#ffd166");
            cmd.set("#WoodCount.Text", "MAX");
            cmd.set("#WoodCount.Style.TextColor", "#ffd166");
            cmd.set("#StepHint.Text", "Adamantite Tier (Max)");
            cmd.set("#BtnUpgrade.Text", "MAX TIER");
            return;
        }

        ChestTier nextTier = nextOpt.get();
        int installed = tierComp.getInstalledKits(nextTier);
        int required = tierComp.requiredKitsPerTier();

        cmd.set("#RequirementsTitle.Text", nextTier.getRequirementsTitle());

        ChestMaterialService.MaterialCheck check = ChestMaterialService.checkMaterials(
                player != null ? player.getInventory() : null,
                containerBlock.getItemContainer(),
                nextTier,
                1
        );

        cmd.set("#IngotSlot.Slots", new ItemGridSlot[]{new ItemGridSlot(new ItemStack(nextTier.getIngotItemId(), 1))});

        cmd.set("#IngotCount.Text", check.ingotsHave() + "/" + check.ingotsNeed());
        cmd.set("#IngotCount.Style.TextColor", check.hasEnoughIngots() ? "#4be38a" : "#ff6b6b");

        cmd.set("#WoodCount.Text", check.woodHave() + "/" + check.woodNeed());
        cmd.set("#WoodCount.Style.TextColor", check.hasEnoughWood() ? "#4be38a" : "#ff6b6b");

        String stepText = required > 1
                ? "Step " + installed + "/" + required + "  (20 Ingots + 10 Any Wood)"
                : "20 Ingots + 10 Any Wood";
        cmd.set("#StepHint.Text", stepText);
        cmd.set("#BtnUpgrade.Text", check.canAfford() ? "UPGRADE" : "MISSING MATERIALS");
    }

    public static final class UpgradeUiEvent {
        public static final BuilderCodec<UpgradeUiEvent> CODEC = BuilderCodec.builder(UpgradeUiEvent.class, UpgradeUiEvent::new)
                .append(new KeyedCodec<>("Action", Codec.STRING), (e, v) -> e.action = v, e -> e.action)
                .add()
                .build();

        public String action;
    }
}
