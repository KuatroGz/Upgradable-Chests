# Changelog

All notable changes to **Upgradable Chest** will be documented in this file.

## [1.0.1] - 2026-12-16
### Changed
- Switched all in-game chat notifications, server logs, and `/upgradablechest` command output to **English (`en-US`)** as the primary default language.
- Added full native **Spanish (`es-ES`)** localization via Hytale's `Message.translation` system (automatically displayed for Spanish-language clients in a single unified JAR).

## [1.0.0] - 2026-12-16
### Added
- Support for all **20 unifiable vanilla chest families** (200 custom upgraded Small & Large chests across Copper, Iron, Thorium, Cobalt, and Adamantite).
- **5 custom 3D Upgrade Kits** (`Copper`, `Iron`, `Thorium`, `Cobalt`, `Adamantite`) craftable at the Workbench (`20 Ingots + 10 Any Tree Log`) with instant Right-Click upgrading.
- Workbench-style **`UPGRADE`** panel via Crouch + Interact (`Shift + F`) using direct materials.
- Automatic **x2 (Thorium)**, **x3 (Cobalt)**, and **x4 (Adamantite)** stack compaction inside Hytale's 100% native chest HUD.
- Smart double-chest unification, 1+1 partial-upgrade break drops, chunk-reload capacity persistence, and safe oversized-stack splitting on break.
