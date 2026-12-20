# Changelog

All notable changes to **Upgradable Chest** will be documented in this file.

## [1.0.3] - 2026-12-19
> Sorry for the inconvenience to everyone who experienced clipped chest rows on 1080p screens in `v1.0.0–1.0.2`, and sorry for having to nerf chest capacity from 8 rows down to 6 rows (and rebalance Small chest stacks) — due to current Hytale 0.8 UI limitations that mods cannot override, this is the cleanest way to keep the native HUD bug-free for everyone. Once Hytale adds native container scrolling, we'll revisit higher row counts!

### Changed
- **6-Row Cap for Hytale UI Compatibility:** Due to current Hytale 0.8 UI limitations that cannot be modified by mods (vanilla `ContainerPanel.ui` does not support scrolling yet, causing 7–8 row chests to clip off-screen on 1080p monitors), chest height is now capped at **6 rows (54 slots)** so every player gets a clean, unclipped native HUD out of the box:
  - **Copper:** Small `22 slots` (+4) | Double `45 slots` (5 full rows — +1 free bonus slot when unified; 1/2 upgrade gives `40 slots`).
  - **Iron:** Small `27 slots` (3 full rows) | Double `54 slots` (6 full rows; 1/2 upgrade gives `49 slots`).
  - **Thorium:** Small `x1.5` stack | Double 1/2 `x1.5` | Double full **`x2`** stack (`27` / `54` slots).
  - **Cobalt:** Small `x2` stack | Double 1/2 `x2.5` | Double full **`x3`** stack (`27` / `54` slots).
  - **Adamantite:** Small `x3` stack | Double 1/2 `x3.5` | Double full **`x4`** stack (`27` / `54` slots).
- Updated all 200 chest block definitions and all 8 official Hytale language files with accurate slot/row feedback.

### Fixed
- **Safe World Migration:** Existing chests from `v1.0.0–1.0.2` with items in rows 7–8 automatically relocate those items into free slots (or safely drop any overflow on the ground) so zero items are lost on update.

## [1.0.2] - 2026-12-16
### Added
- Persistent configuration option `EnableCrouchUpgradeMenu` in `config.json` (enabled by default) so players/servers can disable the `Crouch + Interact` upgrade menu and upgrade exclusively via **Upgrade Kits (Right-Click)** for full compatibility with mods that use `Crouch + Interact` (such as *Pick Up Chests & Stuff*).
- In-game toggle command `/upgradablechest crouchmenu` to enable or disable the `Crouch + Interact` menu immediately without restarting.

### Fixed
- Full compatibility with *Pick Up Chests & Stuff* and protection/claim plugins: picking up an upgraded Thorium, Cobalt, or Adamantite chest no longer splits oversized x2/x3/x4 stacks or pushes excess items into the player's inventory.
- When an upgraded chest with oversized x2/x3/x4 stacks is genuinely broken, excess split stacks now drop cleanly on the ground alongside the rest of the chest's contents instead of going into the player's inventory.

## [1.0.1] - 2026-12-16
### Added
- Full localization support for **all 8 official Hytale 0.8 languages** in a single unified JAR:
  - English (`en-US`, primary default)
  - Spanish (`es-ES`)
  - Portuguese — Brazil (`pt-BR`)
  - French (`fr-FR`)
  - Russian (`ru-RU`)
  - Turkish (`tr-TR`)
  - Ukrainian (`uk-UA`)
  - Simplified Chinese (`zh-CN`)
- Every upgraded chest (200 blocks), Upgrade Kit (5 items), tier name, and in-game chat message now translates automatically to match the player's Hytale language setting.

### Changed
- Switched `/upgradablechest` command output and server logs to English as the primary default language.

## [1.0.0] - 2026-12-16
### Added
- Support for all **20 unifiable vanilla chest families** (200 custom upgraded Small & Large chests across Copper, Iron, Thorium, Cobalt, and Adamantite).
- **5 custom 3D Upgrade Kits** (`Copper`, `Iron`, `Thorium`, `Cobalt`, `Adamantite`) craftable at the Workbench (`20 Ingots + 10 Any Tree Log`) with instant Right-Click upgrading.
- Workbench-style **`UPGRADE`** panel via Crouch + Interact (`Shift + F`) using direct materials.
- Automatic **x2 (Thorium)**, **x3 (Cobalt)**, and **x4 (Adamantite)** stack compaction inside Hytale's 100% native chest HUD.
- Smart double-chest unification, 1+1 partial-upgrade break drops, chunk-reload capacity persistence, and safe oversized-stack splitting on break.
