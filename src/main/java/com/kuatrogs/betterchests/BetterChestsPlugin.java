package com.kuatrogs.betterchests;

import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.Interaction;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import com.hypixel.hytale.server.core.util.Config;

public final class BetterChestsPlugin extends JavaPlugin {

    private final Config<UpgradableChestConfig> config;

    public BetterChestsPlugin(JavaPluginInit init) {
        super(init);
        this.config = withConfig("config", UpgradableChestConfig.CODEC);
    }

    @Override
    protected void setup() {
        getLogger().atInfo().log("Loading %s v%s by KuatroGs", getName(), getManifest().getVersion());

        UpgradableChestConfig.bind(this.config);
        this.config.save();

        // Persistent ECS component attached directly to any upgraded unifiable chest
        ComponentType<ChunkStore, BetterChestTierComponent> tierComponentType =
                getChunkStoreRegistry().registerComponent(
                        BetterChestTierComponent.class,
                        "UpgradableChest_Tier",
                        BetterChestTierComponent.CODEC
                );
        BetterChestTierComponent.setComponentType(tierComponentType);

        // Protect upgraded chest capacities & items across chunk reloads (BEFORE/AFTER ItemContainerSystems)
        getChunkStoreRegistry().registerSystem(new ChestCapacityPersistenceSystems.PreLoadSystem());
        getChunkStoreRegistry().registerSystem(new ChestCapacityPersistenceSystems.PostLoadSystem());

        // Preserve & merge invested upgrade steps when two small chests unify into a double chest
        getChunkStoreRegistry().registerSystem(new ChestDoubleMergeSystems.OnReplaceRefSystem());
        getChunkStoreRegistry().registerSystem(new ChestDoubleMergeSystems.OnReplaceHolderSystem());

        // Custom interactions: Right-Click Upgrade Kit + smart Open_Container override
        getCodecRegistry(Interaction.CODEC).register(
                "UpgradableChestApplyUpgrade",
                ChestUpgradeInteraction.class,
                ChestUpgradeInteraction.CODEC
        );
        getCodecRegistry(Interaction.CODEC).register(
                "UpgradableChestOpenContainer",
                BetterOpenContainerInteraction.class,
                BetterOpenContainerInteraction.CODEC
        );

        getEntityStoreRegistry().registerSystem(new ChestBreakSafetySystem());
        getCommandRegistry().registerCommand(new BetterChestsCommand());

        getLogger().atInfo().log("Upgradable Chest ready: 20 chest families (200 blocks) + 5 Upgrade Kits");
    }

    @Override
    protected void shutdown() {
        getLogger().atInfo().log("Stopping %s", getName());
    }
}
