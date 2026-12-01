package net.wildcraft.world;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;
import java.util.Random;

public final class WildChunkGenerator extends ChunkGenerator {
    private static final int NONE = Terrain.NONE;

    @Override
    public void generateNoise(WorldInfo info, Random rnd, int cx, int cz, ChunkData d) {
        Terrain T = Terrain.of(info.getSeed());
        int min = info.getMinHeight();
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                Terrain.Col c = T.sample(cx * 16 + lx, cz * 16 + lz);
                d.setBlock(lx, min, lz, Material.BEDROCK);
                if (c.h != NONE && c.h > min + 1) ground(d, lx, lz, c, min);
                if (c.islandTop != NONE) island(d, lx, lz, c);
            }
        }
    }

    private void ground(ChunkData d, int lx, int lz, Terrain.Col c, int min) {
        int h = c.h;
        if (c.bridge) {   // thin causeway over the void
            d.setRegion(lx, h - 3, lz, lx + 1, h, lz + 1, c.filler);
            d.setBlock(lx, h, lz, c.top);
            return;
        }
        int dsTop = Math.min(0, h - 3);
        if (dsTop > min + 1) d.setRegion(lx, min + 1, lz, lx + 1, dsTop, lz + 1, Material.DEEPSLATE);
        if (h - 3 > 0) d.setRegion(lx, Math.max(min + 1, 0), lz, lx + 1, h - 3, lz + 1, Material.STONE);
        d.setRegion(lx, Math.max(min + 1, h - 3), lz, lx + 1, h, lz + 1, c.filler);
        d.setBlock(lx, h, lz, c.top);
        if (c.lavaTop != NONE && c.lavaTop > h) d.setRegion(lx, h + 1, lz, lx + 1, c.lavaTop + 1, lz + 1, Material.LAVA);
        else if (c.waterTop != NONE && c.waterTop > h) d.setRegion(lx, h + 1, lz, lx + 1, c.waterTop + 1, lz + 1, Material.WATER);
        else if (h < Terrain.SEA - 1) d.setRegion(lx, h + 1, lz, lx + 1, Terrain.SEA, lz + 1, Material.WATER);
    }

    private void island(ChunkData d, int lx, int lz, Terrain.Col c) {
        int top = c.islandTop, bot = Math.min(c.islandBot, top - 1);
        int bodyTop = Math.max(bot, top - 3);
        if (bodyTop > bot) d.setRegion(lx, bot, lz, lx + 1, bodyTop, lz + 1, c.islandBody);
        d.setRegion(lx, bodyTop, lz, lx + 1, top, lz + 1, c.islandFiller);
        d.setBlock(lx, top, lz, c.islandTopMat);
    }

    @Override public boolean shouldGenerateCaves() { return true; }
    @Override public boolean shouldGenerateDecorations() { return true; }
    @Override public boolean shouldGenerateMobs() { return true; }
    @Override public boolean shouldGenerateStructures() { return false; }

    @Override public Location getFixedSpawnLocation(World world, Random random) {
        return new Location(world, 0.5, Terrain.SPAWN_Y + 1, 0.5);
    }
}
