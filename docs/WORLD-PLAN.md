# WILDCRAFT - World Plan

**CHOOSE YOUR ELEMENT. MASTER YOUR POWER. RULE THE WILD.**

## How the world is generated (and why)

Hand-built or schematic-only worlds can't be huge *and* natural. WILDCRAFT uses a hybrid:

1. **Custom terrain generator (Stage 1 - included).** The `WildCraftWorld` Paper plugin generates the whole
   world (about 5,800 x 5,800 blocks) from code: 8 kingdoms in wedges around a central spawn, kingdom-specific
   mountains, volcanoes, oceans, floating islands, lava/water rivers, roads, and flat pads where landmarks go.
   Vanilla caves, ores, trees, flowers and mobs are generated on top, so it is a real survival world with lots of
   untouched natural land.
2. **Structures (Stage 2).** Castles, temples, villages, dungeons and boss arenas are generated as WorldEdit
   `.schem` files by a script and pasted at the coordinates in the table below. Files, not descriptions.
3. **Spawn city, portals, NPCs, protection (Stage 3).** Built on the 440-block flat spawn plateau.
4. **Bosses, loot, dungeons, quests (Stage 4).**

I cannot upload anything to your host. You run the plugin on your Paper 1.21.11 server and the world is created there.

## Map (north is -Z, east is +X)

```
                 VOID (N)
        THUNDER           SHADOW
          (NW)              (NE)
  WIND (W)       SPAWN        FIRE (E)
          (SW)              (SE)
        OCEAN             EARTH
                NATURE (S)
```

- Spawn plateau: radius 220 at Y=70, blending into terrain until radius 380 (protected area).
- Each kingdom: 45 degree wedge, 140-block blend zone between neighbours.
- Neighbours make sense: Fire-Earth, Earth-Nature, Nature-Ocean, Ocean-Wind, Wind-Thunder, Thunder-Void, Void-Shadow, Shadow-Fire.
- Main road (7 wide) runs spawn -> capital -> boss arena in every kingdom (stone-brick causeway over oceans, thin bridge over the void).
- World border radius 2900 (`/wcw setup`).

## Terrain per kingdom (Stage 1)

| Kingdom | Terrain |
|---|---|
| Earth | Rugged mountains up to about Y200, stone/andesite slopes, dripstone caves underground |
| Fire | Volcanoes with crater lava lakes, lava rivers, blackstone/basalt/magma ground, badlands biome |
| Nature | Rolling forested hills, cherry groves, flower forests, birch forests, rivers, lush caves |
| Ocean | Deep ocean, warm reefs, jungle islands, beaches |
| Shadow | Dark forest and pale garden, podzol/coarse dirt/blackstone ground |
| Thunder | Very tall peaks up to about Y280 (snow, calcite), rare dark floating rock islands |
| Void | No ground: dense purple-biome end-stone floating islands with chorus, void below |
| Wind | Meadow lowlands with white spires, large floating cherry-grove islands at Y150+ |

## Landmark coordinates

Every kingdom has the same 9 landmark slots (capital, temple, boss arena, 3 villages, 2 dungeon entrances,
1 unique wonder). Pads are already flattened by the generator; floating ones already have an island under them.
Stage 2 builds the structures at exactly these spots.

### Fire - The Inferno Kingdom (East, angle 0 deg)

| Landmark | X | Y | Z | Radius | Type |
|---|---|---|---|---|---|
| capital | 1500 | 72 | 0 | 95 | ground pad |
| temple | 1050 | 72 | 330 | 45 | ground pad |
| boss | 2350 | 72 | 0 | 70 | ground pad |
| village1 | 800 | 72 | -250 | 40 | ground pad |
| village2 | 1250 | 72 | 400 | 40 | ground pad |
| village3 | 1800 | 72 | -580 | 40 | ground pad |
| dungeon1 | 1700 | 72 | 520 | 18 | ground pad |
| dungeon2 | 2000 | 72 | -450 | 18 | ground pad |
| wonder | 2050 | 72 | 620 | 35 | ground pad |

### Earth - The Stone Kingdom (South-East, angle 45 deg)

| Landmark | X | Y | Z | Radius | Type |
|---|---|---|---|---|---|
| capital | 1061 | 72 | 1061 | 95 | ground pad |
| temple | 509 | 72 | 976 | 45 | ground pad |
| boss | 1662 | 72 | 1662 | 70 | ground pad |
| village1 | 742 | 72 | 389 | 40 | ground pad |
| village2 | 601 | 72 | 1167 | 40 | ground pad |
| village3 | 1683 | 72 | 863 | 40 | ground pad |
| dungeon1 | 834 | 72 | 1570 | 18 | ground pad |
| dungeon2 | 1732 | 72 | 1096 | 18 | ground pad |
| wonder | 1011 | 72 | 1888 | 35 | ground pad |

### Nature - The Emerald Kingdom (South, angle 90 deg)

| Landmark | X | Y | Z | Radius | Type |
|---|---|---|---|---|---|
| capital | 0 | 70 | 1500 | 95 | ground pad |
| temple | -330 | 70 | 1050 | 45 | ground pad |
| boss | 0 | 70 | 2350 | 70 | ground pad |
| village1 | 250 | 70 | 800 | 40 | ground pad |
| village2 | -400 | 70 | 1250 | 40 | ground pad |
| village3 | 580 | 70 | 1800 | 40 | ground pad |
| dungeon1 | -520 | 70 | 1700 | 18 | ground pad |
| dungeon2 | 450 | 70 | 2000 | 18 | ground pad |
| wonder | -620 | 70 | 2050 | 35 | ground pad |

### Ocean - The Atlantis Kingdom (South-West, angle 135 deg)

| Landmark | X | Y | Z | Radius | Type |
|---|---|---|---|---|---|
| capital | -1061 | 70 | 1061 | 95 | ground pad |
| temple | -976 | 70 | 509 | 45 | ground pad |
| boss | -1662 | 70 | 1662 | 70 | ground pad |
| village1 | -389 | 70 | 742 | 40 | ground pad |
| village2 | -1167 | 70 | 601 | 40 | ground pad |
| village3 | -863 | 70 | 1683 | 40 | ground pad |
| dungeon1 | -1570 | 70 | 834 | 18 | ground pad |
| dungeon2 | -1096 | 70 | 1732 | 18 | ground pad |
| wonder | -1888 | 70 | 1011 | 35 | ground pad |

### Wind - The Sky Kingdom (West, angle 180 deg)

| Landmark | X | Y | Z | Radius | Type |
|---|---|---|---|---|---|
| capital | -1500 | 175 | 0 | 95 | floating island |
| temple | -1050 | 190 | -330 | 45 | floating island |
| boss | -2350 | 205 | 0 | 70 | floating island |
| village1 | -800 | 155 | 250 | 40 | floating island |
| village2 | -1250 | 155 | -400 | 40 | floating island |
| village3 | -1800 | 155 | 580 | 40 | floating island |
| dungeon1 | -1700 | 70 | -520 | 18 | ground pad |
| dungeon2 | -2000 | 70 | 450 | 18 | ground pad |
| wonder | -2050 | 220 | -620 | 35 | floating island |

### Thunder - The Storm Kingdom (North-West, angle 225 deg)

| Landmark | X | Y | Z | Radius | Type |
|---|---|---|---|---|---|
| capital | -1061 | 90 | -1061 | 95 | ground pad |
| temple | -509 | 250 | -976 | 45 | floating island |
| boss | -1662 | 90 | -1662 | 70 | ground pad |
| village1 | -742 | 90 | -389 | 40 | ground pad |
| village2 | -601 | 90 | -1167 | 40 | ground pad |
| village3 | -1683 | 90 | -863 | 40 | ground pad |
| dungeon1 | -834 | 90 | -1570 | 18 | ground pad |
| dungeon2 | -1732 | 90 | -1096 | 18 | ground pad |
| wonder | -1011 | 262 | -1888 | 35 | floating island |

### Void - The Void Kingdom (North, angle 270 deg)

| Landmark | X | Y | Z | Radius | Type |
|---|---|---|---|---|---|
| capital | 0 | 125 | -1500 | 95 | floating island |
| temple | 330 | 145 | -1050 | 45 | floating island |
| boss | 0 | 105 | -2350 | 70 | floating island |
| village1 | -250 | 115 | -800 | 40 | floating island |
| village2 | 400 | 115 | -1250 | 40 | floating island |
| village3 | -580 | 115 | -1800 | 40 | floating island |
| dungeon1 | 520 | 95 | -1700 | 18 | floating island |
| dungeon2 | -450 | 95 | -2000 | 18 | floating island |
| wonder | 620 | 165 | -2050 | 35 | floating island |

### Shadow - The Dark Kingdom (North-East, angle 315 deg)

| Landmark | X | Y | Z | Radius | Type |
|---|---|---|---|---|---|
| capital | 1061 | 70 | -1061 | 95 | ground pad |
| temple | 976 | 70 | -509 | 45 | ground pad |
| boss | 1662 | 70 | -1662 | 70 | ground pad |
| village1 | 389 | 70 | -742 | 40 | ground pad |
| village2 | 1167 | 70 | -601 | 40 | ground pad |
| village3 | 863 | 70 | -1683 | 40 | ground pad |
| dungeon1 | 1570 | 70 | -834 | 18 | ground pad |
| dungeon2 | 1096 | 70 | -1732 | 18 | ground pad |
| wonder | 1888 | 70 | -1011 | 35 | ground pad |

Full machine-readable list: `landmarks.csv`.

## Stage roadmap

- **Stage 1 (done): world plan + terrain generator plugin + roads + landmark pads.**
- Stage 2: schematic generator -> 8 capitals, 8 temples, 8 boss arenas, villages, dungeons, wonders + paste script.
- Stage 3: WILDCRAFT SPAWN (giant castle, 8 portals, marketplace, quest hall, info area, trading hall, gardens),
  WorldGuard protection, NPCs, leaderboards.
- Stage 4: dungeon loot, boss mechanics, quests.
