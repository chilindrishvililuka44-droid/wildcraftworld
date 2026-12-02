# Setup - WILDCRAFT world (Paper 1.21.11, Java 21)

## 1. Build the plugin
Gradle: `gradle build` -> `build/libs/WildCraftWorld-1.0.0.jar`. Or upload to GitHub; the included
workflow builds the jar (Actions tab -> download artifact).

## 2. Install
1. Stop the server. Put `WildCraftWorld-1.0.0.jar` in `plugins/`.
2. In `server.properties` set `level-name=wildcraft` (a NEW world name, do not reuse an old world folder).
3. In `bukkit.yml` add:
```yaml
worlds:
  wildcraft:
    generator: WildCraftWorld
```
4. Start the server. The first start creates the world. Join, then as OP run `/wcw setup`.

If you use Multiverse instead: `/mv create wildcraft normal -g WildCraftWorld`.

## 3. Pre-generate (strongly recommended)
Install Chunky, then:
```
/chunky world wildcraft
/chunky center 0 0
/chunky radius 2900
/chunky start
```
This takes a while; do it before opening the server.

## 4. Look around
`/wcw info` lists capitals. `/wcw tp fire capital`, `/wcw tp void boss`, `/wcw tp spawn`.

## 5. Spawn protection (WorldGuard + WorldEdit, run in game as OP)
```
//world wildcraft
//pos1 -240,-64,-240
//pos2 240,320,240
/rg define spawn
/rg flag spawn pvp deny
/rg flag spawn build deny
/rg flag spawn mob-spawning deny
/rg flag spawn creeper-explosion deny
/rg flag spawn fire-spread deny
/rg flag spawn invincible allow
```
Everything outside spawn stays open PvP survival.

## Notes
- Untested here (no Minecraft server in my sandbox). If the build or world generation errors, send me the message.
- Vanilla structures are off so only WILDCRAFT structures appear; caves, ores, trees and mobs are on.
- Void kingdom has no ground on purpose; players fall into the void. Land via the bridge road or islands.

## 6. Build WILDCRAFT SPAWN (the lobby)
Stand near 0,0 in the world and run:
```
/wcw lobby build      (takes a minute or two; stay near spawn)
/wcw lobby tp
```
It builds: giant castle with throne hall, eight element portal pads on a ring of roads, spawn plaza with a
compass rose and fountain, marketplace with 4 NPC traders, quest guild with a Quest Master, information
pavilion with rule/element signs, trading hall, leaderboard hall (placeholder text), gardens with cherry trees,
lamp-lit roads and flowers. Step on an element pad to travel to that kingdom.
The lobby is protected (radius in `config.yml`): no building, no damage, no hostile mobs. Ops/`wildcraftworld.build` can build.
New players spawn there (`lobby.teleport-on-join`), and respawn there when they have no bed.
`/wcw lobby clear` removes the text displays and NPCs (not blocks).
NPC shops and live leaderboards need a shop plugin / placeholder plugin; the NPCs and text boards are placed ready for that.

### Lobby extras
Water moat with bridges at the four gates, a glowing element-colored rune ring, eight element obelisks, a floating
halo above the castle with a gold sky beam, drifting lights, and a permanent golden-hour sky for anyone inside the lobby
(per player, resets when they leave). Players get a WILDCRAFT welcome title when they arrive or respawn.
If you already built the lobby, run `/wcw lobby clear` then `/wcw lobby build` again to add the new parts (it overwrites in place).
