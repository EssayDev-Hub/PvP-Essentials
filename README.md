# PVP Essentials

A client-side Fabric utility suite for Minecraft **1.21.11** built for PVP players. Track your own mechanics (jump resets, hits, shield stuns, mace slams), inspect your opponents' gear and item usage, and customize a fully draggable HUD — all from one in-game GUI.

> **This mod is 100% client-side.** It does not modify gameplay, send extra packets, or give you any advantage the server doesn't already allow. It only reads information your client already receives.

---

## Features

### HUD Modules
Every module can be toggled, moved, recolored, and scaled independently via the GUI.

| Module | Description |
|---|---|
| **Jump Reset** | Tracks your jump reset timing with accuracy stats (perfect / early / late / miss) |
| **Reach** | Live display of your attack reach in blocks |
| **Coords** | XYZ position + facing direction |
| **FPS** | Frames per second |
| **CPS** | Clicks per second |
| **Angle** | Attack angle readout |
| **Hit Accuracy** | Landed hits vs. swings |
| **3-Block** | 3-block combo tracking (perfect / near / non-3) |
| **Stun Accuracy** | Shield stun success rate (stuns vs. disables) |
| **Mace Prediction** | Mace slam fall-distance prediction |
| **Hit Color** | Custom hit glow/outline on entities |
| **Fullbright** | Brightness boost without full gamma |
| **Opp Info** | Opponent info box: armor, held items, skin, consumable counts |
| **Ping** | Your latency |

Each HUD box supports:
- Per-module text color, background box + alpha, glow color/thickness
- Text scale
- Drag-to-move mode

### Opponent Tracking
The mod passively tracks nearby players while you play.

- **`/oppinfo <player>`** — combat report: jump reset accuracy, hit accuracy, stun accuracy, kills/deaths, fight history, and more.
- **`/oppinv <player>`** — item usage report: insta-health potions thrown, ender pearls, wind charges, golden/enchanted golden apples, cobwebs, totems, XP bottles, plus predicted armor durability.

Tracked items for the Opp Info box: webs, pearls, gaps, e-gaps, totems, insta-heal potions, damage taken — each individually toggleable.

### Performance Options
Optional client-side render reductions: no particles, no weather, no sky, no clouds.

---

## Keybinds

| Key | Action |
|---|---|
| **O** | Open the PVP Essentials settings GUI |
| **F6** | Reset all stats |

(Both are rebindable in *Options → Controls → PVP Essentials Client*.)

---

## Installation

1. Install the [Fabric Loader](https://fabricmc.net/use/) for Minecraft **1.21.11**.
2. Download [Fabric API](https://modrinth.com/mod/fabric-api) and drop it into your `mods` folder.
3. Drop `pvp-essentials-<version>.jar` into your `mods` folder.
4. Launch the game and press **O** in-game.

### Requirements
- Minecraft `~1.21.11`
- Fabric Loader `>=0.16.14`
- Fabric API (any recent build)
- Java `>=21`

---

## Configuration

Everything is stored in `config/pvp-essentials.json`, created on first launch. You can edit it by hand or just use the in-game GUI (recommended). The config also persists your session stats and opponent data; the file saves automatically when you close the game.

---

## Building from source

```bash
./gradlew build
```

The jar is output to `build/libs/pvp-essentials-<version>.jar`.

Requires Java 21+.

---

## Compatibility

- **ModMenu** supported — find PVP Essentials in the mod menu to open its settings screen.
- Client-only: safe to use on vanilla servers; nothing is installed server-side.

## License

[CC0-1.0](https://creativecommons.org/publicdomain/zero/1.0/)
