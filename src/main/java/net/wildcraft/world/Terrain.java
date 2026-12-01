package net.wildcraft.world;

import org.bukkit.Material;
import org.bukkit.block.Biome;
import org.bukkit.util.noise.SimplexOctaveGenerator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

/** Column sampler: one pure function (x,z) -> everything the generator needs. Deterministic per seed. */
public final class Terrain {
    public static final int NONE = Integer.MIN_VALUE, SEA = 63, SPAWN_Y = 70, ROAD_Y = 70;
    private static final double SPAWN_FLAT = Layout.SPAWN_RADIUS, SPAWN_END = 380, BLEND = 140, PAD_BLEND = 30;
    private static final Map<Long, Terrain> INSTANCES = new ConcurrentHashMap<>();
    public static Terrain of(long seed) { return INSTANCES.computeIfAbsent(seed, Terrain::new); }

    public static final List<Biome> BIOMES = List.of(Biome.MEADOW, Biome.BADLANDS, Biome.STONY_PEAKS, Biome.WINDSWEPT_HILLS,
            Biome.WINDSWEPT_FOREST, Biome.DRIPSTONE_CAVES, Biome.LUSH_CAVES, Biome.CHERRY_GROVE, Biome.FLOWER_FOREST, Biome.FOREST,
            Biome.OLD_GROWTH_BIRCH_FOREST, Biome.DEEP_OCEAN, Biome.LUKEWARM_OCEAN, Biome.WARM_OCEAN, Biome.BEACH, Biome.JUNGLE,
            Biome.PALE_GARDEN, Biome.DARK_FOREST, Biome.JAGGED_PEAKS, Biome.END_HIGHLANDS);

    public static final class Col {
        public Territory t;
        public boolean spawn, road, bridge, pad;
        public int h = NONE, waterTop = NONE, lavaTop = NONE, islandTop = NONE, islandBot = NONE;
        public Material top = Material.GRASS_BLOCK, filler = Material.DIRT;
        public Material islandTopMat = Material.GRASS_BLOCK, islandFiller = Material.DIRT, islandBody = Material.STONE;
        public Biome biome = Biome.MEADOW, islandBiome = Biome.MEADOW;
    }

    private final SimplexOctaveGenerator hill, ridge, detail, river, island, patch, volc, mix;
    private final ConcurrentHashMap<Long, Col> cache = new ConcurrentHashMap<>();

    private Terrain(long seed) {
        Random r = new Random(seed);
        hill = mk(r, 6, 1 / 220.0); ridge = mk(r, 5, 1 / 260.0); detail = mk(r, 4, 1 / 40.0); river = mk(r, 3, 1 / 320.0);
        island = mk(r, 3, 1 / 170.0); patch = mk(r, 2, 1 / 50.0); volc = mk(r, 3, 1 / 420.0); mix = mk(r, 2, 1 / 300.0);
    }

    private static SimplexOctaveGenerator mk(Random r, int oct, double scale) {
        SimplexOctaveGenerator g = new SimplexOctaveGenerator(r, oct);
        g.setScale(scale);
        return g;
    }
    private static double n(SimplexOctaveGenerator g, double x, double z) { return g.noise(x, z, 0.5, 0.5, true); }
    private static double smooth(double a, double b, double v) { double t = Math.max(0, Math.min(1, (v - a) / (b - a))); return t * t * (3 - 2 * t); }
    private static double lerp(double a, double b, double t) { return a + (b - a) * t; }

    public Col sample(int x, int z) {
        long key = ((long) x << 32) ^ (z & 0xffffffffL);
        Col c = cache.get(key);
        if (c == null) {
            if (cache.size() > 60000) cache.clear();
            c = compute(x, z);
            cache.put(key, c);
        }
        return c;
    }

    public Biome biome(int x, int y, int z) {
        Col c = sample(x, z);
        if (c.islandTop != NONE && y >= c.islandBot - 4) return c.islandBiome;
        if (c.h != NONE && y < Math.min(c.h, 50) - 14) {
            if (c.t == Territory.EARTH) return Biome.DRIPSTONE_CAVES;
            if (c.t == Territory.NATURE) return Biome.LUSH_CAVES;
        }
        return c.biome;
    }

    private double baseHeight(Territory t, double x, double z, Col col) {
        double h = n(hill, x, z), d = n(detail, x, z), rg = 1 - Math.abs(n(ridge, x, z));
        switch (t) {
            case EARTH: return 85 + h * 20 + rg * rg * 95 + d * 4;
            case THUNDER: return 110 + h * 30 + rg * rg * 140 + d * 4;
            case FIRE: {
                double v = Math.max(-1, Math.min(1, n(volc, x, z) * 1.35));
                double vc = Math.max(0, v - 0.22) / 0.78, raw = Math.pow(vc, 1.1) * 140;
                double cone = raw <= 80 ? raw : 80 - (raw - 80) * 1.5;
                if (col != null && raw >= 95) col.lavaTop = 132;   // crater lava lake
                return 72 + h * 12 + d * 2.5 + cone;
            }
            case NATURE: return 70 + h * 14 + rg * rg * 28 + d * 4;
            case OCEAN: {
                double im = n(island, x + 3000, z), base = 38 + h * 22 + d * 3;
                return im > 0.45 ? base + (im - 0.45) / 0.55 * 55 : base;
            }
            case SHADOW: return 74 + h * 22 + rg * rg * 20 + d * 4;
            case WIND: {
                double v = n(volc, x + 5000, z), spire = Math.pow(Math.max(0, v - 0.3) / 0.7, 1.5) * 110;
                return 68 + h * 10 + d * 3 + spire;
            }
            default: return -200;   // VOID: no ground
        }
    }

    private Col compute(int x, int z) {
        Col c = new Col();
        double r = Math.hypot(x, z);
        double ang = Math.toDegrees(Math.atan2(z, x)); if (ang < 0) ang += 360;
        double pos = ang / 45.0; int i0 = (int) Math.round(pos); double dpos = pos - i0;
        Territory A = Territory.byIndex(i0), B = Territory.byIndex(i0 + (dpos >= 0 ? 1 : -1));
        double w2 = 0.5 * (1 - smooth(0, BLEND, r * (0.5 - Math.abs(dpos)) * Math.PI / 4.0));
        c.t = A;

        double h = baseHeight(A, x, z, c);
        if (w2 > 0.002) { h = lerp(h, baseHeight(B, x, z, null), w2); if (w2 > 0.15) c.lavaTop = NONE; }

        double sw = 1 - smooth(SPAWN_FLAT, SPAWN_END, r);
        if (sw > 0) { h = lerp(h, SPAWN_Y, sw); if (sw > 0.01) c.lavaTop = NONE; }
        c.spawn = sw > 0.5;

        // main road: spawn -> capital -> boss arena along the territory bisector
        double th = Math.toRadians(A.angleDeg());
        double along = x * Math.cos(th) + z * Math.sin(th), perp = Math.abs(-x * Math.sin(th) + z * Math.cos(th));
        double rw = 0;
        if (along > SPAWN_FLAT - 30 && along < Layout.roadEnd() && perp < 10) {
            rw = 1 - smooth(3.5, 10, perp);
            if (perp <= 3.5) c.road = true;
        }
        if (A != Territory.VOID && rw > 0) h = lerp(h, ROAD_Y, rw);

        // landmark pads (flat ground) and floating landmark islands
        boolean nearPad = false;
        for (Layout.Landmark L : Layout.of(A)) {
            double d = Math.hypot(x - L.x(), z - L.z());
            if (L.floating()) {
                if (d < L.radius()) {
                    double m = 1 - d / L.radius();
                    int top = L.y(), thick = (int) (6 + Math.min(40, L.radius() * 0.45) * Math.pow(m, 0.7));
                    if (c.islandTop == NONE || top > c.islandTop) { c.islandTop = top; c.islandBot = top - thick; c.pad = true; }
                }
            } else if (d < L.radius() + PAD_BLEND) {
                double pw = 1 - smooth(L.radius(), L.radius() + PAD_BLEND, d);
                h = lerp(h, L.y(), pw); nearPad = true;
                if (d <= L.radius()) c.pad = true;
            }
        }

        // rivers: lava channels (Fire) and water rivers (Nature)
        if (!c.road && rw == 0 && !nearPad && sw < 0.01 && r > 420 && w2 < 0.15) {
            double rn = Math.abs(n(river, x, z));
            if (A == Territory.FIRE && rn < 0.04 && h > 66) {
                double depth = 1 - rn / 0.04;
                c.lavaTop = (int) Math.round(h) - 3;
                h = h - 8 * smooth(0, 0.6, depth);
            } else if (A == Territory.NATURE && rn < 0.035 && h > 64) {
                double depth = 1 - rn / 0.035;
                h = lerp(h, 57, smooth(0, 0.8, depth));
                c.waterTop = SEA - 1;
            }
        }

        if (c.islandTop == NONE && r > 400 && w2 < 0.5) islands(c, x, z, w2);

        if (A == Territory.VOID) { if (c.road) { c.h = ROAD_Y; c.bridge = true; } else c.h = NONE; }
        else c.h = h < 2 ? NONE : (int) Math.round(h);
        if (c.h != NONE && c.lavaTop != NONE && c.lavaTop <= c.h) c.lavaTop = NONE;

        surface(c, x, z);
        c.biome = groundBiome(c, x, z);
        c.islandBiome = switch (A) { case WIND -> Biome.CHERRY_GROVE; case VOID -> Biome.END_HIGHLANDS; default -> Biome.STONY_PEAKS; };
        return c;
    }

    /** Noise-driven floating islands for Wind, Void and (rarely) Thunder. */
    private void islands(Col c, int x, int z, double w2) {
        double thr, base, maxT;
        switch (c.t) {
            case WIND: thr = 0.30; base = 150 + n(patch, x, z) * 18; maxT = 42; break;
            case VOID: thr = 0.12; base = 105 + n(mix, x, z) * 45; maxT = 55; break;
            case THUNDER: thr = 0.58; base = 225 + n(patch, x, z) * 12; maxT = 26; break;
            default: return;
        }
        double m = (n(island, x + 1000.0 * c.t.index(), z) - thr) / (1 - thr);
        if (m <= 0) return;
        m *= (1 - 2 * w2);
        if (m < 0.04) return;
        c.islandTop = (int) base;
        c.islandBot = c.islandTop - Math.max(2, (int) (maxT * Math.pow(m, 0.6)));
    }

    private void surface(Col c, int x, int z) {
        Territory t = c.t; int h = c.h; double p = n(patch, x, z);
        Material top = Material.GRASS_BLOCK, fill = Material.DIRT;
        if (!c.spawn) switch (t) {
            case FIRE: top = p > 0.55 ? Material.MAGMA_BLOCK : (h > 150 ? Material.BASALT : Material.BLACKSTONE); fill = Material.BASALT; break;
            case EARTH:
                if (h > 150) { top = Material.STONE; fill = Material.STONE; }
                else if (h > 110 || p > 0.25) { top = p > 0.2 ? Material.ANDESITE : Material.COBBLESTONE; fill = Material.STONE; }
                break;
            case NATURE: top = p > 0.4 ? Material.MOSS_BLOCK : Material.GRASS_BLOCK; break;
            case OCEAN: if (h != NONE && h <= SEA + 2) { top = Material.SAND; fill = Material.SANDSTONE; } break;
            case SHADOW: top = p > 0.5 ? Material.BLACKSTONE : (p > 0.0 ? Material.COARSE_DIRT : Material.PODZOL); break;
            case THUNDER:
                if (h > 230) { top = Material.SNOW_BLOCK; fill = Material.STONE; }
                else if (h > 180) { top = p > 0.5 ? Material.CALCITE : Material.STONE; fill = Material.STONE; }
                else if (h > 130) { top = Material.STONE; fill = Material.STONE; }
                break;
            case VOID: top = Material.END_STONE; fill = Material.END_STONE; break;
            case WIND: if (h > 110) { top = Material.DIORITE; fill = Material.STONE; } break;
        }
        if (h != NONE && h < SEA - 1 && !c.road) {
            if (c.lavaTop != NONE) { top = Material.BASALT; fill = Material.BLACKSTONE; }
            else if (t == Territory.OCEAN) { top = p > 0.3 ? Material.GRAVEL : Material.SAND; fill = Material.SANDSTONE; }
            else { top = Material.GRAVEL; fill = Material.DIRT; }
        }
        if (c.road) { top = t.roadMat(); fill = t.roadMat(); }
        c.top = top; c.filler = fill;
        switch (t) {
            case WIND -> { c.islandTopMat = Material.GRASS_BLOCK; c.islandFiller = Material.DIRT; c.islandBody = Material.STONE; }
            case VOID -> { c.islandTopMat = Material.END_STONE; c.islandFiller = Material.END_STONE; c.islandBody = Material.END_STONE; }
            case THUNDER -> { c.islandTopMat = Material.COBBLED_DEEPSLATE; c.islandFiller = Material.DEEPSLATE; c.islandBody = Material.DEEPSLATE; }
            default -> { }
        }
    }

    private Biome groundBiome(Col c, int x, int z) {
        if (c.spawn) return Biome.MEADOW;
        int h = c.h == NONE ? 0 : c.h; double m = n(mix, x, z);
        switch (c.t) {
            case FIRE: return Biome.BADLANDS;
            case EARTH: return h > 125 ? Biome.STONY_PEAKS : (m > 0.2 ? Biome.WINDSWEPT_FOREST : Biome.WINDSWEPT_HILLS);
            case NATURE: return m > 0.35 ? Biome.CHERRY_GROVE : (m > -0.1 ? Biome.FLOWER_FOREST : (m > -0.4 ? Biome.OLD_GROWTH_BIRCH_FOREST : Biome.FOREST));
            case OCEAN: return h < 40 ? Biome.DEEP_OCEAN : (h < 55 ? Biome.LUKEWARM_OCEAN : (h < SEA ? Biome.WARM_OCEAN : (h <= SEA + 3 ? Biome.BEACH : Biome.JUNGLE)));
            case SHADOW: return m > 0.3 ? Biome.PALE_GARDEN : Biome.DARK_FOREST;
            case THUNDER: return h > 190 ? Biome.JAGGED_PEAKS : (h > 140 ? Biome.STONY_PEAKS : Biome.WINDSWEPT_HILLS);
            case VOID: return Biome.END_HIGHLANDS;
            default: return h > 120 ? Biome.STONY_PEAKS : Biome.MEADOW;
        }
    }
}
