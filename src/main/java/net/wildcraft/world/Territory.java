package net.wildcraft.world;

import org.bukkit.Material;

/** The eight kingdoms, each owning a 45-degree wedge around spawn. Angle 0 = +X (east), 90 = +Z (south). */
public enum Territory {
    FIRE(0, "The Inferno Kingdom", Material.POLISHED_BLACKSTONE_BRICKS),
    EARTH(1, "The Stone Kingdom", Material.STONE_BRICKS),
    NATURE(2, "The Emerald Kingdom", Material.MOSSY_STONE_BRICKS),
    OCEAN(3, "The Atlantis Kingdom", Material.PRISMARINE_BRICKS),
    WIND(4, "The Sky Kingdom", Material.QUARTZ_BRICKS),
    THUNDER(5, "The Storm Kingdom", Material.TUFF_BRICKS),
    VOID(6, "The Void Kingdom", Material.PURPUR_BLOCK),
    SHADOW(7, "The Dark Kingdom", Material.DEEPSLATE_BRICKS);

    private final int index; private final String title; private final Material road;
    Territory(int index, String title, Material road) { this.index = index; this.title = title; this.road = road; }
    public int index() { return index; }
    public String title() { return title; }
    public Material roadMat() { return road; }
    public double angleDeg() { return index * 45.0; }
    public static Territory byIndex(int i) { return values()[Math.floorMod(i, 8)]; }
    public static Territory byName(String s) {
        for (Territory t : values()) if (t.name().equalsIgnoreCase(s)) return t;
        return null;
    }
}
