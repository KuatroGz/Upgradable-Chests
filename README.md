<div align="center">

# Upgradable Chest

**Progressive mineral chest upgrades for Hytale 0.8 — 20 vanilla chest families, 200 custom upgraded chests, 5 custom 3D Upgrade Kits, and up to x4 stack storage.**

![Hytale](https://img.shields.io/badge/Hytale-0.8.x-2b6cb0?style=for-the-badge)
![Version](https://img.shields.io/badge/Version-1.0.3-4be38a?style=for-the-badge)
![Chests](https://img.shields.io/badge/Upgraded%20Chests-200-e59866?style=for-the-badge)
![License](https://img.shields.io/badge/License-MIT%20%2F%20ARR-805ad5?style=for-the-badge)

<br/>

![Upgradable Chest Showcase](docs/images/portada.png)

</div>

---

## Overview

**Upgradable Chest** lets you upgrade **every unifiable chest in Hytale** through 5 mineral tiers — **Copper, Iron, Thorium, Cobalt, and Adamantite** — while keeping each chest's original architectural style (Feran, Bamboo, Ancient, Goblin, Temple, Royal Magic, Village, and more).

Every chest continues to use **Hytale's 100% native container HUD** (free cursor drag-and-drop, split stacks, Shift+Click transfers, quick-action header buttons, and 3D chest preview) while expanding storage up to **6 rows (54 slots — fits 1080p cleanly with zero UI patches)** and multiplying stack sizes up to **x4 (400 blocks / 100 ingots per slot)**.

---

## Upgrade Progression

Upgrades follow a **strict sequential progression** (`Wood → Copper → Iron → Thorium → Cobalt → Adamantite`) — tiers cannot be skipped.

| Tier | Small Chest | Double Chest | Stack Multiplier *(Small / Double)* | Cost per Step |
| :--- | :---: | :---: | :---: | :--- |
| **Wood** *(Base)* | 2 rows *(18 slots)* | 4 rows *(36 slots)* | `x1` / `x1` | — |
| **Copper** | 22 slots *(+4)* | 5 rows *(45 slots)* | `x1` / `x1` | 20 Copper Ingots + 10 Any Tree Log |
| **Iron** | 3 rows *(27 slots)* | 6 rows *(54 slots)* | `x1` / `x1` | 20 Iron Ingots + 10 Any Tree Log |
| **Thorium** | 3 rows *(27 slots)* | 6 rows *(54 slots)* | **`x1.5`** / **`x2`** | 20 Thorium Ingots + 10 Any Tree Log |
| **Cobalt** | 3 rows *(27 slots)* | 6 rows *(54 slots)* | **`x2`** / **`x3`** | 20 Cobalt Ingots + 10 Any Tree Log |
| **Adamantite** | 3 rows *(27 slots)* | 6 rows *(54 slots)* | **`x3`** / **`x4`** | 20 Adamantite Ingots + 10 Any Tree Log |

---

## How to Upgrade Chests

You can upgrade any unifiable chest in **two ways**:

### 1. Upgrade Kits *(Instant Right-Click)*

<div align="center">
  <img src="docs/images/kits.png" alt="Upgrade Kits — Adamantite, Cobalt, Copper, Iron, Thorium" />
</div>

- Craft any tier's **Upgrade Kit** at the **Workbench → Survival** (`20 Ingots + 10 Any Tree Log`).
- Hold the kit and **Right-Click** any unifiable chest *(no crouching required)* to apply 1 upgrade step immediately.

### 2. In-World Upgrade Panel *(Crouch + Interact)*

- **Crouch + Interact (`Shift + F`)** on any unifiable chest to open the Workbench-style **`UPGRADE`** panel.
- Shows your current tier (`WOOD TIER` → `ADAMANTITE TIER`), live material counts from both your inventory and the chest itself, and upgrades in-place with a single click.

---

## HUD & Mechanics

- **100% Native Chest HUD:** Normal interact (`F`) always opens Hytale's native chest interface — keeping drag-and-drop, right-click half-stack split, Shift+Click quick move, character preview, and the 4 native quick-action buttons.
- **Automatic x2 / x3 / x4 Stacking:** Depositing items into **Thorium (`x2`)**, **Cobalt (`x3`)**, or **Adamantite (`x4`)** chests (via drag, Shift+Click, Put All, Quick Stack, or Sort) automatically compacts matching stacks up to `baseMaxStack × multiplier`.
- **Smart Double-Chest Upgrades:**
  - **Small chests** require **1 step** and transform immediately into their upgraded 3D model.
  - **Double chests** require **2 steps**:
    - **Step 1 (`1/2`):** Immediately grants **+1 row** *(e.g. 4 → 5 rows for Copper, 6 → 7 rows for Iron)* while keeping the current block model.
    - **Step 2 (`2/2`):** Grants **+1 more row** *(or activates x2/x3/x4)* and transforms the chest into its upgraded 3D Large model.
  - **Seamless Unification:** Placing two small chests of the same tier side-by-side automatically unifies them into the upgraded Large chest without losing items or upgrades.
- **Fair Chest Drops:**
  - Breaking a Small upgraded chest drops **1× upgraded Small chest**.
  - Breaking a Large upgraded chest drops **2× upgraded Small chests**.
  - Breaking a `1/2` partially upgraded double chest drops **1× upgraded Small chest + 1× base-tier Small chest** along with all stored items.
- **Safe Persistence & Stack Splitting:** All capacities and extra rows persist cleanly across world reloads, and breaking x2/x3/x4 chests safely splits oversized stacks into vanilla-safe drops so no items are ever lost.
- **Full Official Hytale Localization (8 Languages):** Automatically displays in **English (`en-US`, default)**, **Spanish (`es-ES`)**, **Portuguese (`pt-BR`)**, **French (`fr-FR`)**, **Russian (`ru-RU`)**, **Turkish (`tr-TR`)**, **Ukrainian (`uk-UA`)**, and **Simplified Chinese (`zh-CN`)**.

---

## Complete Chest Gallery (20 Families · 200 Upgraded Chests)

Every unifiable vanilla chest family has its own custom Small & Large textures and icons across all 5 mineral tiers:

> `Crude` · `Ancient` · `Desert` · `Epic Dungeon` · `Feran` · `Frozen Castle` · `Goblin` · `Human Ruins` · `Jungle (Bamboo)` · `Kweebec` · `Lumberjack` · `Royal Magic` · `Scarak Hive` · `Tavern` · `Dark Temple` · `Emerald Temple` · `Light Temple` · `Scarak Temple` · `Wind Temple` · `Village`

<div align="center">

![Chest Collection Part 1](docs/images/inventario_cofre_1.png)

![Chest Collection Part 2](docs/images/inventario_cofre_2.png)

![Chest Collection Part 3](docs/images/inventario_cofre_3.png)

</div>

---

## Commands

- `/upgradablechest` — Displays the upgrade tier progression and costs in chat.

---

## Installation & Building

### Players
1. Download `UpgradableChest-1.0.3.jar`.
2. Place it into your Hytale `UserData/Mods/` directory.
3. Launch Hytale and enjoy!

### Developers (Build from Source)
```bash
./gradlew clean test deployMod
```
Builds `build/libs/UpgradableChest-1.0.3.jar`, runs the JUnit test suite, and deploys directly to `UserData/Mods/`.

#### Optional 6-Row Native Scroll Patch *(1080p)*
Hytale 0.8's default client `ContainerPanel.ui` does not include a scrollbar for 7–8 row chests. You can apply or revert the native 6-row scrollbar patch locally with:
```bash
./gradlew patchClientScroll
./gradlew restoreClientScroll
```

---

## Commands & Config

- `/upgradablechest` — Shows tier progression and current settings.
- `/upgradablechest crouchmenu` — Toggles the `Crouch + Interact` upgrade menu on or off (`EnableCrouchUpgradeMenu` in `config.json`), letting you upgrade exclusively via **Upgrade Kits (Right-Click)** for seamless compatibility with mods like *Pick Up Chests & Stuff*.

---

## License

- **Source Code (`src/main/java/`, `src/test/java/`):** Licensed under the **MIT License**.
- **Art Assets (Textures, Icons, 3D Models in `src/main/resources/Common/`):** **All Rights Reserved** © 2026 **KuatroGs**. Modpack inclusion of the official unmodified JAR on CurseForge is permitted with credit. See [LICENSE](LICENSE) for full details.
