# Upgradable Chest

**Progressive mineral chest upgrades for Hytale 0.8 — 20 vanilla chest families, 200 custom upgraded chests, 5 custom 3D Upgrade Kits, full 8-language support, and up to x4 stack storage.**

![Upgradable Chest Showcase](https://raw.githubusercontent.com/KuatroGz/Upgradable-Chests/main/docs/images/portada.png)

***

## Overview

**Upgradable Chest** lets you upgrade **every unifiable chest in Hytale** through 5 mineral tiers — **Copper, Iron, Thorium, Cobalt, and Adamantite** — while keeping each chest's original architectural style (Feran, Bamboo, Ancient, Goblin, Temple, Royal Magic, Village, and more).

Every chest continues to use **Hytale's 100% native container HUD** (free cursor drag-and-drop, split stacks, Shift+Click transfers, quick-action header buttons, and 3D chest preview) while expanding storage up to **6 rows (54 slots — fits 1080p cleanly with zero UI patches)** and multiplying stack sizes up to **x4 (400 blocks / 100 ingots per slot)**.

***

## Upgrade Progression

Upgrades follow a **strict sequential progression** (Wood -> Copper -> Iron -> Thorium -> Cobalt -> Adamantite) — tiers cannot be skipped.

> *Note: Due to current Hytale 0.8 UI limitations (vanilla `ContainerPanel.ui` cannot be modified by mods and does not support scrolling yet), maximum chest height is currently capped at **6 rows (54 slots)** so it displays cleanly on all monitors.*

| Tier | Small Chest | Double Chest | Stack Multiplier *(Small / Double)* | Cost per Step |
| :--- | :---: | :---: | :---: | :--- |
| **Wood** *(Base)* | 2 rows *(18 slots)* | 4 rows *(36 slots)* | `x1` / `x1` | — |
| **Copper** | 22 slots *(+4)* | 5 rows *(45 slots)* | `x1` / `x1` | 20 Copper Ingots + 10 Any Tree Log |
| **Iron** | 3 rows *(27 slots)* | 6 rows *(54 slots)* | `x1` / `x1` | 20 Iron Ingots + 10 Any Tree Log |
| **Thorium** | 3 rows *(27 slots)* | 6 rows *(54 slots)* | **x1.5** / **x2** | 20 Thorium Ingots + 10 Any Tree Log |
| **Cobalt** | 3 rows *(27 slots)* | 6 rows *(54 slots)* | **x2** / **x3** | 20 Cobalt Ingots + 10 Any Tree Log |
| **Adamantite** | 3 rows *(27 slots)* | 6 rows *(54 slots)* | **x3** / **x4** | 20 Adamantite Ingots + 10 Any Tree Log |

***

## How to Upgrade Chests

You can upgrade any unifiable chest in **two ways**:

### 1. Upgrade Kits *(Instant Right-Click)*

![Upgrade Kits — Adamantite, Cobalt, Copper, Iron, Thorium](https://raw.githubusercontent.com/KuatroGz/Upgradable-Chests/main/docs/images/kits.png)

* Craft any tier's **Upgrade Kit** at the **Workbench -> Survival** (`20 Ingots + 10 Any Tree Log`).
* Hold the kit and **Right-Click** any unifiable chest *(no crouching required)* to apply 1 upgrade step immediately.

### 2. In-World Upgrade Panel *(Crouch + Interact)*

* **Crouch + Interact (`Shift + F`)** on any unifiable chest to open the Workbench-style **UPGRADE** panel.
* Shows your current tier (`WOOD TIER` to `ADAMANTITE TIER`), live material counts from both your inventory and the chest itself, and upgrades in-place with a single click.
* Can be disabled anytime with `/upgradablechest crouchmenu` for full compatibility with mods that use `Crouch + Interact` (such as *Pick Up Chests & Stuff*).

***

## HUD & Mechanics

* **100% Native Chest HUD:** Normal interact (`F`) always opens Hytale's native chest interface — keeping drag-and-drop, right-click half-stack split, Shift+Click quick move, character preview, and the 4 native quick-action buttons.
* **Progressive Stack Multipliers (up to x4):** Depositing items into **Thorium**, **Cobalt**, or **Adamantite** chests automatically compacts matching stacks up to `x1.5 / x2 / x3` on Small chests and `x2 / x3 / x4` on Double chests.
* **Smart Double-Chest Upgrades:**
  * **Small chests** require **1 step** and transform immediately into their upgraded 3D model.
  * **Double chests** require **2 steps**: Step 1 (`1/2`) immediately grants an intermediate boost (`+4 slots` on Copper/Iron, `+0.5x stack` on Thorium/Cobalt/Adamantite); Step 2 (`2/2`) completes the tier (`+5 slots` to close the row or `+0.5x stack`) and transforms into the upgraded 3D Large model.
* **Seamless Unification:** Placing two small chests of the same tier side-by-side automatically unifies them into the upgraded Large chest without losing items or upgrades *(two Small Copper chests unify into 45 slots — +1 free bonus slot!)*.
* **Fair Chest Drops & Mod Compatibility:**
  * Breaking a Small upgraded chest drops **1x upgraded Small chest**.
  * Breaking a Large upgraded chest drops **2x upgraded Small chests**.
  * Breaking a `1/2` partially upgraded double chest drops **1x upgraded Small chest + 1x base-tier Small chest** along with all stored items.
  * Fully compatible with *Pick Up Chests & Stuff* and protection plugins.
* **Safe Persistence & Stack Splitting:** All capacities and extra slots persist cleanly across world reloads, and breaking x1.5–x4 chests safely splits oversized stacks into vanilla-safe drops on the ground so no items are ever lost.
* **Full Official Hytale Localization (8 Languages):** Automatically displays in **English (`en-US`)**, **Spanish (`es-ES`)**, **Portuguese (`pt-BR`)**, **French (`fr-FR`)**, **Russian (`ru-RU`)**, **Turkish (`tr-TR`)**, **Ukrainian (`uk-UA`)**, and **Simplified Chinese (`zh-CN`)**.

***

## Complete Chest Gallery (20 Families · 200 Upgraded Chests)

Every unifiable vanilla chest family has its own custom Small & Large textures and icons across all 5 mineral tiers:

Crude · Ancient · Desert · Epic Dungeon · Feran · Frozen Castle · Goblin · Human Ruins · Jungle (Bamboo) · Kweebec · Lumberjack · Royal Magic · Scarak Hive · Tavern · Dark Temple · Emerald Temple · Light Temple · Scarak Temple · Wind Temple · Village

![Chest Collection Part 1](https://raw.githubusercontent.com/KuatroGz/Upgradable-Chests/main/docs/images/inventario_cofre_1.png)

![Chest Collection Part 2](https://raw.githubusercontent.com/KuatroGz/Upgradable-Chests/main/docs/images/inventario_cofre_2.png)

![Chest Collection Part 3](https://raw.githubusercontent.com/KuatroGz/Upgradable-Chests/main/docs/images/inventario_cofre_3.png)

***

## Commands & Config

* `/upgradablechest` — Displays the upgrade tier progression, stack multipliers, and current settings in chat.
* `/upgradablechest crouchmenu` — Toggles the `Crouch + Interact` upgrade menu on or off (`EnableCrouchUpgradeMenu` in `config.json`), letting you upgrade exclusively via **Upgrade Kits (Right-Click)**.

***

## Credits & Source

* **Author:** KuatroGs
* **Source Code:** [GitHub — KuatroGz/Upgradable-Chests](https://github.com/KuatroGz/Upgradable-Chests)
* **Modpacks:** You are welcome to include the official unmodified CurseForge JAR in CurseForge modpacks with credit.
