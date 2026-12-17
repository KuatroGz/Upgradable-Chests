package com.kuatrogs.betterchests;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.server.core.util.Config;

/**
 * Persistent plugin configuration stored in {@code config.json} inside the plugin's data directory.
 */
public final class UpgradableChestConfig {

    public static final BuilderCodec<UpgradableChestConfig> CODEC =
            BuilderCodec.builder(UpgradableChestConfig.class, UpgradableChestConfig::new)
                    .append(
                            new KeyedCodec<>("EnableCrouchUpgradeMenu", Codec.BOOLEAN),
                            (cfg, value) -> cfg.enableCrouchUpgradeMenu = value != null ? value : true,
                            cfg -> cfg.enableCrouchUpgradeMenu
                    )
                    .add()
                    .build();

    private static volatile Config<UpgradableChestConfig> activeConfig;

    private boolean enableCrouchUpgradeMenu = true;

    public UpgradableChestConfig() {
    }

    public boolean isEnableCrouchUpgradeMenu() {
        return enableCrouchUpgradeMenu;
    }

    public void setEnableCrouchUpgradeMenu(boolean enableCrouchUpgradeMenu) {
        this.enableCrouchUpgradeMenu = enableCrouchUpgradeMenu;
    }

    static void bind(Config<UpgradableChestConfig> config) {
        activeConfig = config;
    }

    public static boolean isCrouchUpgradeMenuEnabled() {
        Config<UpgradableChestConfig> cfg = activeConfig;
        if (cfg == null) {
            return true;
        }
        UpgradableChestConfig data = cfg.get();
        return data == null || data.isEnableCrouchUpgradeMenu();
    }

    public static boolean toggleCrouchUpgradeMenu() {
        Config<UpgradableChestConfig> cfg = activeConfig;
        if (cfg == null) {
            return true;
        }
        UpgradableChestConfig data = cfg.get();
        if (data == null) {
            return true;
        }
        boolean next = !data.isEnableCrouchUpgradeMenu();
        data.setEnableCrouchUpgradeMenu(next);
        cfg.save();
        return next;
    }
}
