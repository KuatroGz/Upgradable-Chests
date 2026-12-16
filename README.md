# Upgradable Chest

**Upgradable Chest** is a Hytale 0.8 mod by **KuatroGs** that adds progressive mineral upgrades (**Copper, Iron, Thorium, Cobalt, and Adamantite**) to all **20 unifiable vanilla chest families** (200 custom upgraded chest variants + 5 custom 3D Upgrade Kits) while preserving the native Hytale chest HUD and interaction physics.

---

## Features

- **All 20 Unifiable Vanilla Chest Families Supported:**
  - `Crude`, `Ancient`, `Desert`, `Epic Dungeon`, `Feran`, `Frozen Castle`, `Goblin`, `Human Ruins`, `Jungle (Bamboo)`, `Kweebec`, `Lumberjack`, `Royal Magic`, `Scarak Hive`, `Tavern`, `Dark Temple`, `Emerald Temple`, `Light Temple`, `Scarak Temple`, `Wind Temple`, and `Village`.
  - Non-unifiable containers (such as Legendary Chest or Small Red Christmas Packet) remain untouched.
- **5 Progressive Tiers (Strict Order — No Skipping):**

| Tier | Small Chest | Double Chest | Stack Multiplier | Cost per Step |
| --- | --- | --- | --- | --- |
| **Wood** (Base) | 2 rows (18) | 4 rows (36) | x1 | — |
| **Copper** | 3 rows (27) | 6 rows (54) | x1 | 20 Copper Ingots + 10 Any Tree Log |
| **Iron** | 4 rows (36) | 8 rows (72) | x1 | 20 Iron Ingots + 10 Any Tree Log |
| **Thorium** | 4 rows (36) | 8 rows (72) | **x2** | 20 Thorium Ingots + 10 Any Tree Log |
| **Cobalt** | 4 rows (36) | 8 rows (72) | **x3** | 20 Cobalt Ingots + 10 Any Tree Log |
| **Adamantite** | 4 rows (36) | 8 rows (72) | **x4** | 20 Adamantite Ingots + 10 Any Tree Log |

- **Two Ways to Upgrade:**
  1. **Upgrade Kits (Workbench → Survival):** Craft `Upgrade Kit Copper` through `Upgrade Kit Adamantite` (`20 ingots + 10 Any Tree Log`) and **Right-Click** any unifiable chest directly (no crouching needed).
  2. **In-World Upgrade Panel:** **Crouch + Interact** on any unifiable chest to open the Workbench-style `UPGRADE` panel and spend materials directly from your inventory or the chest itself.
- **Smart Double-Chest Rules:**
  - Small chests require **1 step**; double chests require **2 steps** (each Copper/Iron step immediately grants **+1 row**).
  - Unifying two small chests preserves all installed upgrades (e.g., Copper Small + Wood Small → 5-row Double Chest with `1/2` Copper progress; Copper Small + Copper Small → Large Copper Chest immediately).
  - Breaking an upgraded chest always drops individual upgraded Small chests (and breaking a `1/2` partially upgraded double chest drops **1 upgraded Small chest + 1 base-tier Small chest**).
- **100% Native Chest HUD & Safe Persistence:**
  - Keeps Hytale's native chest HUD (free cursor drag-and-drop, split stacks, shift-click, quick actions, 3D preview).
  - Protects upgraded capacities and extra-row items across chunk/world reloads and safely splits x2/x3/x4 stacks on break.

---

## Commands

- `/upgradablechest` — Displays the upgrade progression table in chat.

---

## Building from Source

```bash
./gradlew clean test deployMod
```

The built mod JAR is output to `build/libs/UpgradableChest-1.0.0.jar` and copied to your Hytale `UserData/Mods/` directory.

### Optional Client 6-Row Scroll Patch (for 1080p)
Hytale 0.8's client `ContainerPanel.ui` does not include a scrollbar by default for 7–8 row chests. For local testing at 1080p, you can apply/revert the 6-row native scrollbar patch with:

```bash
./gradlew patchClientScroll
./gradlew restoreClientScroll
```

---

## License

- **Source Code (`src/main/java/`, `src/test/java/`):** Licensed under the **MIT License**.
- **Art Assets (Textures, Icons, 3D Models in `src/main/resources/Common/`):** **All Rights Reserved** © 2026 KuatroGs. See [LICENSE](LICENSE) for full details.
