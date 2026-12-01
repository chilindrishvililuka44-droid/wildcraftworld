package net.wildcraft.world;

import org.bukkit.block.Biome;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.WorldInfo;
import java.util.List;

public final class WildBiomeProvider extends BiomeProvider {
    @Override public Biome getBiome(WorldInfo info, int x, int y, int z) { return Terrain.of(info.getSeed()).biome(x, y, z); }
    @Override public List<Biome> getBiomes(WorldInfo info) { return Terrain.BIOMES; }
}
