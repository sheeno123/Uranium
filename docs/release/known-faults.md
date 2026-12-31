# Uranium: known faults

State: 0.1.2+test17e, 30 December 2026. Uranium is a test version. If a world is important to you, make a copy first, as with every mod.

**In the picture**
- Joining a single player world takes longer, by a minute at most, because the loading screen stays until distant land is there. The switch `distant.loading` turns that off.
- With Fixed Trees, so in new worlds, distant trees are the real ones up to about 2,200 blocks away. Further away they can stand elsewhere, and change once when you come closer.
- With Ultra or Ultra Trees, distant land within 1,024 blocks stands bare until its real trees are there. After a teleport to new land that took about 5 seconds for the closest 256 blocks on a fast processor and about 12 with 4 cores, further away half a minute or more. During that time a tree can be cut off at the edge of the loaded chunks, or leaves hang in the air there.
- If you fly faster than your computer can follow, Ultra Trees rest: trees are guessed as usual, until you have stood still for a few seconds.
- With Ultra Trees in a fast flight, trees in a few places far away can vanish for a while when the land there gets finer or coarser. We saw it in simulated flights, not in the last games.
- With Ultra Trees, some trees can be cut off for some seconds when you come back to a place you left before its trees were finished. The same happens right after you switch Ultra Trees off, or when they begin to rest in a fast flight, on slow computers for about half a minute.
- Ultra Trees only differ in worlds made with Fixed Trees. New worlds are, unless you switched Fixed Trees off. In worlds made before, the trees of distant land stay as they are without Ultra Trees.
- The crowns of spruces on land you have already seen are worked out, not remembered: their lowest rings can be missing, a few leaves can be where the real tree has none, and further away they are somewhat too full.
- A tree far away can be cut off flat for a moment while the land around it is still being made.
- After joining or changing the render distance, houses you have already seen can be missing far away for some seconds, on a busy computer for a minute.
- Villages you have visited keep their stairs, fences and windows only close to you and in a zoom. Further away these are whole blocks.
- With data packs such as Terralith, boulders, cliffs and ponds are missing on distant land. Two switches bring them (`distant.boulders`, `distant.cliffs`), but the cliffs make distant land take clearly longer after joining.
- Short grass and leaves on the ground can be missing in the distance.
- At night a small corner can be missing in the light of a lamp on a post when you look at it slightly from the side.

**In the End**
- Chorus plants of distant land are a full block thick, so they look sturdier than the real ones.
- On servers, an island that is thicker than 16 blocks and that you explored with an older version can look like a slab until you visit it again.

**Speed**
- In a very fast flight the world can still fall behind, on 2 cores by more than half a minute. Chunks around you then come late.
- During such a flight more of distant land is missing or simple than before, on 2 cores much more.
- While distant land is still being made, some frames can take up to twice as long. That ends when it is finished.
- With Ultra Trees, distant land keeps its simple look longer after joining, about 33 seconds instead of 21, and there were 11 to 15 percent fewer frames between 30 and 60 seconds after it (a quiet PC with an AMD processor held to 4 cores, 4 GB, two games each). In flight a little more land is missing at the edge.
- On AMD cards a view from very high up was a few percent slower than in an older test version, measured on one card and not again since.

**In the game**
- A horse, boat or anything else you ride can vanish under you in very fast flight.

**Doesn't work together**
- While a shader pack of Iris is on, distant land is hidden.

**On unless you switch it off:** Fixed Trees. It only works in worlds you make with this version or later, or made with it switched on in an earlier version, and it needs no restart for that. New chunks take 10 to 14 percent longer in them, and distant land about one and a half times as long. In fast flight the slowest frames were up to a quarter slower on a laptop, and no slower on a faster PC. Leave it on for such a world: with it off, new land there grows as in Minecraft, and distant land can show trees that aren't there.

If something else goes wrong, press H in the game: it saves a report into the folder `uranium-reports`. Nothing is sent; you decide who gets it.
