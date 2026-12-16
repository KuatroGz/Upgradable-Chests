# Changelog

All notable changes to **Upgradable Chest** will be documented in this file.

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
