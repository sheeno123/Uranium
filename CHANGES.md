# What this fork changes

Based on Uranium 0.1.2+test17e for Minecraft 26.4.1, `nightly` at 8925cd36. Changed on 30 December 2026. This is an unofficial fork, under the same license (LGPL-3.0-only).

Each part below stands alone, so you can take one without the others. What can be seen or can clash has its own switch.

All numbers: Radeon RX 7900 XT, processor with 8 cores and 16 threads, 1920 x 1080, 12 chunks, 6 GB for Java, the same new world each time.

## Ours against test17e

New world, standing first, then 15 seconds of flight at 40 and at 80 blocks a second. One run each, before the last two small fixes (the text on the game's own loading screen, and the early start with a shader pack). The finished jar was checked again on Vulkan with other mods beside it: no errors, no guessed pieces.

| | test17e, Vulkan | here, Vulkan | test17e, OpenGL | here, OpenGL |
|---|---|---|---|---|
| Standing, fps (slowest 1 %) | 481 (77) | 505 (112) | 343 (69) | 577 (105) |
| 40 blocks a second | 436 (68) | 443 (65) | 350 (51) | 476 (67) |
| 80 blocks a second | 406 (61) | 465 (68) | 349 (48) | 495 (70) |
| Pieces shown with guessed trees, standing / 40 / 80 | 6187 / 5095 / 2762 | 0 / 0 / 0 | 5587 / 4914 / 2050 | 0 / 0 / 0 |
| Real chunks missing on average at 80 | 4.1 | 1.4 | 1.0 | 1.8 |
| Fine pieces still missing in view at the end of 80 | 72 | 1088 | 83 | 994 |
| From creating the world to playing | 7 s | 58 s | 7 s | 58 s |

Worse here: joining takes much longer, and in a very fast flight coarser land stays longer.

## 1. Distant trees don't change and don't come in waves (`distant.trees_at_once`)

**Problem.** A piece of land was made with guessed trees first, then alone with trees of its own, then once more with the real ones. The real ones came in stages, ring by ring around the player. So trees moved while you looked, quality went outward in waves, and much land was made two or three times.

**Change.** Each piece is made once, with the trees that it keeps. Until it is finished, the coarser land stays in its place. No guessed pieces, no pieces that grow alone and are repaired later, no `TreeStages`. With Ultra Trees the stages still work as before.

**Which trees are real.** As in test17e: in worlds with Fixed Trees, land up to about 2,200 blocks away shows the trees of the real chunks. When the real chunks came, 0.0 % of the pixels of a view changed; with trees that aren't exact it was 3.3 %.

**What is still wrong right after a flight** of 600 blocks at 40 blocks a second, against the finished picture with exact trees from the same place: 11.1 % of the pixels in test17e, 1.0 % here. One flight each, clouds off.

**Real chunks go first.** test17e lets distant land work before the chunk threads while more than 64 pieces are missing. Pieces with their real trees take longer, so that lasted for the whole flight and 120 to 160 real chunks were missing at 80 blocks a second. Now distant land only goes first until it is complete for the first time.

Files: `LandChoice`, `LandWorkers`, `DistantLand`.

## 2. Distant land is there when you join (`distant.loading`)

**Problem.** You came into the world while thousands of pieces were missing, and watched them appear.

**Change.** In single player the loading screen stays until distant land is finished all around, for 60 seconds at most. The world is paused for so long, so nothing can hurt the player. The loading screen says how much is there, also the game's own one. Here it stayed 45 to 57 seconds. While it waits, distant land may use all threads and more of the graphics card, as there are no frames to keep smooth.

Files: `LevelLoadTrackerMixin`, `LevelLoadingScreenMixin`, `LoadingScreen`, `DistantLand`, `en_us.json`.

## 3. Work is no longer done twice while loading

The stores for the ground of trees, for grown chunks and for lists of trees were so small that much was thrown away and worked out again: 127,000 chunks were grown where about 58,000 were needed. The stores now follow the memory that Java may use. With 6 GB they can hold up to 192, 64 and 128 MB, instead of 48, 8 and 32.

Files: `Floors`, `GrownChunks`, `Groves`.

## 4. Land behind hills isn't drawn on OpenGL either (`distant.hidden_land`)

**Problem.** On Vulkan `DistantGpuCuller` already leaves out what is hidden. On OpenGL everything in the direction of the camera was drawn, also behind a mountain.

**Change.** The graphics card tests a box around each piece against what is already drawn, real chunks too, and answers a few frames later without anybody waiting for it.

| View on OpenGL | before | after |
|---|---|---|
| on the ground, three measurements | 474 / 504 / 540 fps | 655 / 780 / 1032 fps |
| from high up | 443 fps | 564 fps |
| from high up, another view | 598 fps | 564 fps |

So it helps most where much is hidden, and can cost a little where nothing is. At most 0.12 % of the pixels differed with it on or off.

File: `HiddenLand` (new).

## 5. Distant land works beside Sodium

**Problem.** Distant land was switched off beside Sodium. Sodium draws its own sections, so the game's lists of them stay empty and distant land doesn't know which chunks are there.

**Change.** With Sodium, distant land asks it section by section, some chunks each frame. Also needed:
- The fog mixins run before Sodium copies the fog values. Otherwise the fog of the normal range covers everything.
- Sodium fades new chunks in, which left holes for a moment. That is off while distant land is shown.
- Water: Sodium doesn't build ground that it thinks nobody sees. Without a rule for that, water was drawn twice there.

Files: `RealChunks`, both `FogRendererMixin`, `SodiumFadeMixin` (new), `Modules`.

## 6. Iris: no broken picture

With a shader pack on, distant land is hidden and comes back when the pack is off. Before, it was off beside Iris altogether. Distant land inside a shader pack isn't done here. The early start of distant land while a world loads is off with a pack too: nobody saw it, and it took the processor from the real chunks. In three flights at 40 blocks a second 6 to 16 of those were missing on average, and none in two flights after the change.

Files: `ShaderPack` (new), `DistantLand`, `UraniumMixinPlugin`.

## Every changed file

| File | What changed | Part |
|---|---|---|
| `src/dev/uranium/client/distant/LandChoice.java` | Asks for each piece once, with its real trees, and no guessed ones in between | 1 |
| `src/dev/uranium/client/distant/LandWorkers.java` | No pieces that grow alone and are repaired later, more long tasks at once while the loading screen waits | 1, 2 |
| `src/dev/uranium/client/distant/DistantLand.java` | When distant land may go before real chunks, the wait while loading, the test for hidden pieces, hiding with a shader pack | 1, 2, 4, 6 |
| `src/dev/uranium/client/mixin/distant/loading/LevelLoadTrackerMixin.java` (new) | Keeps the loading screen until distant land is there, 60 seconds at most | 2 |
| `src/dev/uranium/client/mixin/distant/loading/LevelLoadingScreenMixin.java` (new) | Pauses the world for so long, and shows text and progress on the game's own loading screen | 2 |
| `src/dev/uranium/client/menu/page/loading/LoadingScreen.java` | The same text and progress on Uranium's loading screen | 2 |
| `resources/assets/uranium/lang/en_us.json` | The text "Building the far land" | 2 |
| `src/dev/uranium/distant/Floors.java` | Larger store for the ground of trees | 3 |
| `src/dev/uranium/distant/GrownChunks.java` | Larger store for grown chunks | 3 |
| `src/dev/uranium/distant/Groves.java` | Larger store for lists of trees | 3 |
| `src/dev/uranium/client/distant/HiddenLand.java` (new) | Asks the graphics card on OpenGL which pieces are behind something | 4 |
| `src/dev/uranium/client/distant/LandPiece.java` | Remembers whether a piece was hidden, and when that was asked | 4 |
| `src/dev/uranium/client/distant/RealChunks.java` | Asks Sodium which sections are there, with a rule for ground under water | 5 |
| `src/dev/uranium/client/mixin/core/FogRendererMixin.java` | Priority 600 instead of 1500, so it runs before Sodium copies the fog | 5 |
| `src/dev/uranium/client/mixin/distant/land/FogRendererMixin.java` | Priority 500, so it runs before the one above | 5 |
| `src/dev/uranium/client/mixin/distant/land/SodiumFadeMixin.java` (new) | No fading in of new chunks while distant land is shown | 5 |
| `src/dev/uranium/client/ShaderPack.java` (new) | Says whether a shader pack of Iris is on | 6 |
| `src/dev/uranium/mixin/UraniumMixinPlugin.java` | The warning about Iris says what happens now | 6 |
| `src/dev/uranium/module/Modules.java` | The three new switches. Sodium and Iris no longer turn distant land off | 1, 2, 4, 5, 6 |
| `resources/uranium.client.mixins.json` | Names the three new mixins | 2, 5 |
| `resources/fabric.mod.json` | Version `0.1.2+test17e.improved` | |
| `docs/release/known-faults.md` | Two faults that are gone taken out, the Iris one reworded, two new limits added | |
| `README.md` | A note at the top that this is a fork | |
| `CHANGES.md` (new) | This text | |

## Known limits

- Joining takes about 50 seconds longer because of part 2. Switch `distant.loading` off to come in at once and see coarser land first.
- Trees more than about 2,200 blocks away can still differ from the real ones and change once as you come closer.
- In worlds made without Fixed Trees, distant trees are never exact, as before.

## Not tested

- NVIDIA and Intel cards, Linux and macOS.
- Computers with few cores or little memory.
- Multiplayer servers.

## How this was made

- By an AI agent for the owner of this fork, who asked for each part and looked at it in the game.
- To find out why distant land failed beside Sodium and Iris, the agent looked at how those two work. No code was copied from them. Your rules ask agents not to look into other mods, so decide yourselves whether you want parts 5 and 6.
- The jar was built with a JDK 21 and a small script, because no JDK 25 was there. `build.py` wasn't run.

Agent: Claude Opus 5.6 via Claude Code, wrote the changes, the measurements and this text.
