# What these backports change

Based on Uranium 0.1.2+test5 for Minecraft 26.4.1, with some parts of 0.1.2+test17e. Changed in December 2026.

They are no full copies. The original has many more parts. What the usual performance mods of these versions already do (Embeddium, Sodium, Lithium and others) was left out, and so was everything that needs the Vulkan renderer of Minecraft 26.4.1.

All numbers: Radeon RX 7900 XT, processor with 8 cores and 16 threads, 2560 x 1080, together with the other performance mods. No other computer was tested.

## What is in there

32 parts for 1.20.1 and 33 for 1.21.1, each with a switch in the settings: particles, startup, collisions, mobs, villagers, chunks, light, biomes, zoom, fullbright, Uranium's menus, Uranium's own shaders and distant land. The last three are simpler than in the original. `module/Modules.java` describes every part.

## Distant land

This is where most is different.

- **Draws on OpenGL.** The original uses pipelines of 26.4.1 that these versions don't have.
- **Works inside shader packs.** Distant land is drawn with the pack's own programs (`PackLand`), distant water with the pack's water. Where a pack has steps in between that land can't go through, as Eclipse does, another program of the same pack is used.
- **Real block textures far away** (`LandPaints`, `land_paint.glsl`), so distant trees don't look flat.
- **There when you join.** In single player the loading screen stays until the land is there, 60 seconds at most. The world is paused for so long.
- **Land behind hills isn't drawn** (`HiddenLand`). The graphics card says what is hidden. Only with shader packs, where it helps most.
- **Real chunks go first.** In a fast flight distant land took so much of the processor that real chunks stopped loading. Now it holds back when chunks nearby are missing (`LandWorkers`).
- **Trees at their real places** (`LandPlants`, `Neighbors`). The nearer part of distant land grows its trees from the seed of the world. In a test on 1.21.1 about two thirds of them stood where the real ones are. By luck it would be 0 to 17 %. Others can still move when you come closer.
- **No holes and no double water** (`RealChunks`). Embeddium and Sodium draw a circle of chunks and leave out ground that nobody sees. Distant land follows the same rules.
- **Shorter ranges**, from 64 chunks on.

| fps | 1.20.1 | 1.21.1 |
|---|---|---|
| Distant land 256 chunks, no shader pack | 1676 to 1735 | 1665 to 1731 |
| with MakeUp, fast setup | 747 to 825 | 787 to 870 |
| with MakeUp, default | 503 to 589 | 535 to 621 |

Three open views each, 8 real chunks, Forge and NeoForge. With Eclipse in a pack of many mods on 1.21.1: 58 to 74 fps before, 178 to 237 after.

## Taken from 0.1.2+test17e

| Part | How |
|---|---|
| Closing a world (`world.closing`) | Nearly as it is there. Closing a world after a very fast flight could end in an error before the last save |
| Closed chests (`world.still_chests`) | Nearly as it is there. Lids that don't move are skipped |
| Saving full containers (`world.saved_items`, only 1.21.1) | Rewritten for this version |
| Colors where biomes meet (`BiomeBlend`) | After `BlendedColors`, about 60 % of the lines are the same |
| Distant land stops when memory runs out (`LandWorkers`) | After `LandHeap` |

## Fixes for other mods

- **VulkanMod (1.20.1, unofficial Forge port):** crashes in fullscreen and when the GUI scale changes. Not tried again with the newest version.
- **Better FPS Distance:** it hides finished chunks, which left holes in distant land.
- **Mushroom blocks** in distant land show the right sides.

## Fixed in our own code

- **Joining a server (Forge 1.20.1):** some builds gave one method of Uranium's loading screen a wrong name, so the screen for joining a server never went on. Now it has a name that the build can't mix up.

## Fabric

The code is that of the Forge and NeoForge folders. `build.gradle` replaces what a loader does, and stops when a replaced line no longer fits. The fixes for VulkanMod and Better FPS Distance aren't in there.

## Known limits

- Trees in distant land can still change once when you come closer.
- On servers distant land doesn't know the seed, so the loading screen doesn't wait there.
- Beside Sodium the part "Mob models" is off.

## Not tested

NVIDIA and Intel cards, Linux and macOS, computers with few cores or little memory, and playing on servers for longer.

## How this was made

By an AI agent for the owner of this fork, who asked for each part and looked at it in the game.

Agent: Claude Opus 5.6 via Claude Code, wrote the backports, the measurements and this text.
