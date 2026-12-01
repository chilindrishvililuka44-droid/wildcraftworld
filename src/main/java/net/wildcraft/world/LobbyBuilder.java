package net.wildcraft.world;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.block.sign.Side;
import org.bukkit.block.data.type.Lantern;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.Villager;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;
import java.util.*;

/** Builds WILDCRAFT SPAWN (the lobby) around 0,0 on the flat Y=70 plateau, a few thousand blocks per tick. */
public final class LobbyBuilder {
    public static final int Y = 70, PORTAL_R = 150;
    private static final MiniMessage MM = MiniMessage.miniMessage();
    private final World w;
    private final JavaPlugin pl;
    private final List<Runnable> ops = new ArrayList<>();
    private final Set<Long> roadDone = new HashSet<>();
    public static NamespacedKey LOBBY_KEY, NPC_KEY;

    public LobbyBuilder(JavaPlugin pl, World w) {
        this.pl = pl; this.w = w;
        LOBBY_KEY = new NamespacedKey(pl, "lobby_entity"); NPC_KEY = new NamespacedKey(pl, "lobby_npc");
    }

    // ---------- helpers ----------
    private void set(int x, int y, int z, Material m) { ops.add(() -> w.getBlockAt(x, y, z).setType(m, false)); }
    private void box(int x1, int y1, int z1, int x2, int y2, int z2, Material m) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++)
            for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) set(x, y, z, m);
    }
    private void disc(int cx, int cz, int y, double r, Material m) {
        int ri = (int) Math.ceil(r);
        for (int x = -ri; x <= ri; x++) for (int z = -ri; z <= ri; z++) if (x * x + z * z <= r * r) set(cx + x, y, cz + z, m);
    }
    private void cyl(int cx, int cz, int y1, int y2, double r, double inner, Material m) {
        int ri = (int) Math.ceil(r);
        for (int x = -ri; x <= ri; x++) for (int z = -ri; z <= ri; z++) { double d = x * x + z * z; if (d <= r * r && d >= inner * inner) for (int y = y1; y <= y2; y++) set(cx + x, y, cz + z, m); }
    }
    private void lantern(int x, int y, int z, boolean hanging) {
        Lantern d = (Lantern) Material.LANTERN.createBlockData(); d.setHanging(hanging);
        ops.add(() -> w.getBlockAt(x, y, z).setBlockData(d, false));
    }
    private void sign(int x, int y, int z, String... lines) {
        ops.add(() -> {
            Block b = w.getBlockAt(x, y, z); b.setType(Material.OAK_SIGN, false);
            if (b.getState() instanceof Sign s) { for (int i = 0; i < Math.min(4, lines.length); i++) s.getSide(Side.FRONT).line(i, MM.deserialize(lines[i])); s.update(true, false); }
        });
    }
    private void text(double x, double y, double z, String mm, float scale) {
        ops.add(() -> w.spawn(new Location(w, x, y, z), TextDisplay.class, td -> {
            td.text(MM.deserialize(mm)); td.setBillboard(Display.Billboard.CENTER); td.setPersistent(true); td.setShadowed(true);
            td.setBackgroundColor(Color.fromARGB(150, 10, 10, 20)); td.setBrightness(new Display.Brightness(15, 15));
            td.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(scale, scale, scale), new AxisAngle4f()));
            td.getPersistentDataContainer().set(LOBBY_KEY, PersistentDataType.BYTE, (byte) 1);
        }));
    }
    private void npc(double x, double z, String name, Villager.Profession prof, String role, float yaw) {
        ops.add(() -> w.spawn(new Location(w, x, Y + 1, z, yaw, 0), Villager.class, v -> {
            v.setAI(false); v.setInvulnerable(true); v.setSilent(true); v.setPersistent(true); v.setProfession(prof);
            v.customName(MM.deserialize(name)); v.setCustomNameVisible(true);
            v.getPersistentDataContainer().set(NPC_KEY, PersistentDataType.STRING, role);
            v.getPersistentDataContainer().set(LOBBY_KEY, PersistentDataType.BYTE, (byte) 1);
        }));
    }

    // ---------- palettes ----------
    private record Pal(Material floor, Material pillar, Material light, Material pad, Material rose) {}
    private static Pal pal(Territory t) {
        return switch (t) {
            case FIRE -> new Pal(Material.POLISHED_BLACKSTONE_BRICKS, Material.BLACKSTONE, Material.SHROOMLIGHT, Material.MAGMA_BLOCK, Material.ORANGE_CONCRETE);
            case EARTH -> new Pal(Material.STONE_BRICKS, Material.MOSSY_COBBLESTONE, Material.OCHRE_FROGLIGHT, Material.CHISELED_STONE_BRICKS, Material.BROWN_CONCRETE);
            case NATURE -> new Pal(Material.MOSSY_STONE_BRICKS, Material.STRIPPED_OAK_LOG, Material.VERDANT_FROGLIGHT, Material.MOSS_BLOCK, Material.GREEN_CONCRETE);
            case OCEAN -> new Pal(Material.PRISMARINE_BRICKS, Material.DARK_PRISMARINE, Material.SEA_LANTERN, Material.DARK_PRISMARINE, Material.CYAN_CONCRETE);
            case WIND -> new Pal(Material.QUARTZ_BRICKS, Material.QUARTZ_PILLAR, Material.PEARLESCENT_FROGLIGHT, Material.CHISELED_QUARTZ_BLOCK, Material.WHITE_CONCRETE);
            case THUNDER -> new Pal(Material.TUFF_BRICKS, Material.WAXED_CUT_COPPER, Material.GLOWSTONE, Material.GOLD_BLOCK, Material.YELLOW_CONCRETE);
            case VOID -> new Pal(Material.PURPUR_BLOCK, Material.PURPUR_PILLAR, Material.PEARLESCENT_FROGLIGHT, Material.CRYING_OBSIDIAN, Material.PURPLE_CONCRETE);
            case SHADOW -> new Pal(Material.DEEPSLATE_BRICKS, Material.POLISHED_DEEPSLATE, Material.SOUL_LANTERN, Material.OBSIDIAN, Material.BLACK_CONCRETE);
        };
    }
    public static int[] portalCenter(Territory t) {
        double a = Math.toRadians(t.angleDeg());
        return new int[]{(int) Math.round(PORTAL_R * Math.cos(a)), (int) Math.round(PORTAL_R * Math.sin(a))};
    }

    // ---------- build ----------
    public void build(Runnable done) {
        roads(); castle(); plaza(); portals(); zones(); flowers();
        final int total = ops.size();
        new BukkitRunnable() {
            int i = 0;
            @Override public void run() {
                int end = Math.min(total, i + 3000);
                for (; i < end; i++) { try { ops.get(i).run(); } catch (Throwable ignored) { } }
                if (i >= total) { cancel(); ops.clear(); done.run(); }
            }
        }.runTaskTimer(pl, 1L, 1L);
    }
    public int size() { return ops.size(); }

    private void roadCell(int x, int z, Material m) {
        long k = ((long) x << 32) ^ (z & 0xffffffffL);
        if (!roadDone.add(k)) return;
        set(x, Y, z, m); box(x, Y + 1, z, x, Y + 6, z, Material.AIR);
    }

    private void roads() {
        for (Territory t : Territory.values()) {
            double a = Math.toRadians(t.angleDeg()); Material m = t.roadMat();
            for (int al = 28; al <= PORTAL_R - 8; al++) for (int pe = -2; pe <= 2; pe++)
                roadCell((int) Math.round(al * Math.cos(a) - pe * Math.sin(a)), (int) Math.round(al * Math.sin(a) + pe * Math.cos(a)), m);
            for (int al = 40; al <= PORTAL_R - 12; al += 12) for (int side = -1; side <= 1; side += 2) {
                int x = (int) Math.round(al * Math.cos(a) - 3.5 * side * Math.sin(a)), z = (int) Math.round(al * Math.sin(a) + 3.5 * side * Math.cos(a));
                box(x, Y + 1, z, x, Y + 3, z, Material.COBBLESTONE_WALL); lantern(x, Y + 4, z, false);
            }
        }
        for (double ang = 0; ang < 360; ang += 0.3) {
            double a = Math.toRadians(ang);
            for (int rr = 108; rr <= 112; rr++) roadCell((int) Math.round(rr * Math.cos(a)), (int) Math.round(rr * Math.sin(a)), Material.POLISHED_ANDESITE);
        }
        for (double ang = 0; ang < 360; ang += 6) {
            double a = Math.toRadians(ang); int x = (int) Math.round(114.5 * Math.cos(a)), z = (int) Math.round(114.5 * Math.sin(a));
            box(x, Y + 1, z, x, Y + 3, z, Material.COBBLESTONE_WALL); lantern(x, Y + 4, z, false);
        }
    }

    private void castle() {
        // courtyard floor
        for (int x = -27; x <= 27; x++) for (int z = -27; z <= 27; z++) set(x, Y, z, ((x + z) & 1) == 0 ? Material.POLISHED_ANDESITE : Material.STONE_BRICKS);
        // curtain wall
        box(-30, Y + 1, -30, 30, Y + 12, 30, Material.STONE_BRICKS);
        box(-27, Y + 1, -27, 27, Y + 12, 27, Material.AIR);
        for (int x = -30; x <= 30; x++) for (int z = -30; z <= 30; z++)
            if ((Math.abs(x) >= 28 || Math.abs(z) >= 28) && ((x + z) & 1) == 0) set(x, Y + 13, z, Material.STONE_BRICKS);
        box(-4, Y + 1, 27, 4, Y + 9, 30, Material.AIR); box(-4, Y + 1, -30, 4, Y + 9, -27, Material.AIR);
        box(27, Y + 1, -4, 30, Y + 9, 4, Material.AIR); box(-30, Y + 1, -4, -27, Y + 9, 4, Material.AIR);
        for (int g = -5; g <= 5; g += 10) { lantern(g, Y + 9, 29, true); }
        // corner towers
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) {
            int cx = sx * 30, cz = sz * 30;
            cyl(cx, cz, Y + 1, Y + 30, 6.5, 4.5, Material.STONE_BRICKS);
            cyl(cx, cz, Y + 31, Y + 31, 7.5, 0, Material.STONE_BRICK_SLAB);
            for (int k = 0; k < 12; k++) cyl(cx, cz, Y + 32 + k, Y + 32 + k, 7.0 - k * 0.6, 0, Material.DEEPSLATE_TILES);
            box(cx, Y + 44, cz, cx, Y + 47, cz, Material.END_ROD);
            for (int y = Y + 10; y <= Y + 24; y += 7) { set(cx + 7, y, cz, Material.GLASS); set(cx - 7, y, cz, Material.GLASS); set(cx, y, cz + 7, Material.GLASS); set(cx, y, cz - 7, Material.GLASS); }
        }
        // keep
        box(-12, Y + 1, -12, 12, Y + 30, 12, Material.STONE_BRICKS);
        box(-10, Y + 1, -10, 10, Y + 29, 10, Material.AIR);
        for (int x = -10; x <= 10; x++) for (int z = -10; z <= 10; z++) set(x, Y, z, Material.DEEPSLATE_TILES);
        box(-2, Y + 1, 10, 2, Y + 7, 12, Material.AIR);
        for (int f : new int[]{8, 18}) for (int k = -9; k <= 9; k += 6) {
            for (int dy = 0; dy < 3; dy++) { set(k, Y + f + dy, 12, Material.GLASS); set(k, Y + f + dy, -12, Material.GLASS); set(12, Y + f + dy, k, Material.GLASS); set(-12, Y + f + dy, k, Material.GLASS); }
        }
        box(-1, Y + 1, -9, 1, Y + 1, 9, Material.RED_CARPET);
        box(-1, Y + 1, -10, 1, Y + 1, -10, Material.QUARTZ_BLOCK); box(0, Y + 2, -10, 0, Y + 5, -10, Material.QUARTZ_PILLAR);
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) { box(sx * 8, Y + 1, sz * 8, sx * 8, Y + 29, sz * 8, Material.POLISHED_DEEPSLATE); lantern(sx * 4, Y + 29, sz * 4, true); }
        for (int k = 0; k <= 13; k++) { int s = 13 - k; box(-s, Y + 31 + k, -s, s, Y + 31 + k, s, Material.DEEPSLATE_TILES); }
        box(0, Y + 45, 0, 0, Y + 52, 0, Material.END_ROD); set(0, Y + 44, 0, Material.SEA_LANTERN);
        text(0.5, Y + 62, 0.5, "<gold><bold>WILDCRAFT</bold>\n<gray>Choose your element. Master your power. Rule the wild.", 4f);
    }

    private void plaza() {
        int cz = 48;
        for (int x = -10; x <= 10; x++) for (int z = -10; z <= 10; z++) {
            double d = Math.hypot(x, z); if (d > 10) continue;
            double ang = Math.toDegrees(Math.atan2(z, x)); if (ang < 0) ang += 360;
            Territory t = Territory.byIndex((int) Math.round(ang / 45.0));
            set(x, Y, cz + z, d < 4.5 ? Material.QUARTZ_BLOCK : pal(t).rose());
        }
        disc(0, cz, Y, 2.9, Material.WATER);
        cyl(0, cz, Y + 1, Y + 1, 4.4, 3.2, Material.QUARTZ_BLOCK);
        box(0, Y + 1, cz, 0, Y + 4, cz, Material.QUARTZ_PILLAR); box(0, Y + 5, cz, 0, Y + 6, cz, Material.END_ROD);
        text(0.5, Y + 9, cz + 0.5, "<gold><bold>WILDCRAFT SPAWN</bold>\n<gray>Eight kingdoms. One wild world.", 2.5f);
    }

    private void portals() {
        for (Territory t : Territory.values()) {
            int[] c = portalCenter(t); int cx = c[0], cz = c[1]; Pal p = pal(t);
            disc(cx, cz, Y, 11, p.floor()); cyl(cx, cz, Y + 1, Y + 1, 11, 10, p.floor());
            disc(cx, cz, Y, 4.2, p.light()); disc(cx, cz, Y, 3.2, p.pad());
            for (int k = 0; k < 8; k++) {
                double a = Math.toRadians(k * 45 + 22.5); int px = cx + (int) Math.round(8 * Math.cos(a)), pz = cz + (int) Math.round(8 * Math.sin(a));
                box(px, Y + 1, pz, px, Y + 9, pz, p.pillar()); set(px, Y + 10, pz, p.light());
            }
            text(cx + 0.5, Y + 14, cz + 0.5, "<bold>" + t.name() + "</bold>\n<gray>" + t.title() + "\n<dark_gray>Step on the glowing pad", 2.2f);
        }
    }

    private void zones() {
        // Marketplace (157.5 deg)
        int mx = -69, mz = 29;
        disc(mx, mz, Y, 15, Material.POLISHED_ANDESITE);
        Material[] roofs = {Material.RED_WOOL, Material.WHITE_WOOL, Material.ORANGE_WOOL, Material.WHITE_WOOL};
        Object[][] npcs = {{"<gold>Blacksmith", Villager.Profession.ARMORER}, {"<light_purple>Alchemist", Villager.Profession.CLERIC}, {"<aqua>Cartographer", Villager.Profession.CARTOGRAPHER}, {"<green>Trader", Villager.Profession.SHEPHERD}};
        for (int k = 0; k < 4; k++) {
            int sx = mx + (k % 2 == 0 ? -6 : 6), sz = mz + (k < 2 ? -5 : 5);
            box(sx - 2, Y, sz - 2, sx + 2, Y, sz + 2, Material.SPRUCE_PLANKS);
            for (int dx = -2; dx <= 2; dx += 4) for (int dz = -2; dz <= 2; dz += 4) box(sx + dx, Y + 1, sz + dz, sx + dx, Y + 3, sz + dz, Material.SPRUCE_FENCE);
            box(sx - 2, Y + 4, sz - 2, sx + 2, Y + 4, sz + 2, roofs[k]);
            box(sx - 1, Y + 1, sz + (k < 2 ? 2 : -2), sx + 1, Y + 1, sz + (k < 2 ? 2 : -2), Material.BARREL);
            npc(sx + 0.5, sz + 0.5, (String) npcs[k][0], (Villager.Profession) npcs[k][1], "market", k < 2 ? 0f : 180f);
        }
        text(mx + 0.5, Y + 9, mz + 0.5, "<gold><bold>MARKETPLACE</bold>\n<gray>Buy and sell with the traders", 2.5f);
        // Quest guild (22.5 deg)
        int qx = 69, qz = 29;
        box(qx - 10, Y, qz - 6, qx + 10, Y, qz + 6, Material.SPRUCE_PLANKS);
        box(qx - 10, Y + 1, qz - 6, qx + 10, Y + 7, qz + 6, Material.DARK_OAK_PLANKS); box(qx - 9, Y + 1, qz - 5, qx + 9, Y + 7, qz + 5, Material.AIR);
        for (int sx = -10; sx <= 10; sx += 20) for (int sz = -6; sz <= 6; sz += 12) box(qx + sx, Y + 1, qz + sz, qx + sx, Y + 7, qz + sz, Material.DARK_OAK_LOG);
        for (int k = 0; k <= 6; k++) box(qx - 11, Y + 8 + k, qz - 7 + k, qx + 11, Y + 8 + k, qz + 7 - k, Material.DARK_OAK_PLANKS);
        box(qx - 1, Y + 1, qz + 6, qx + 1, Y + 4, qz + 6, Material.AIR);
        for (int x = -6; x <= 6; x += 4) { set(qx + x, Y + 4, qz + 6, Material.GLASS); }
        set(qx - 4, Y + 1, qz - 4, Material.LECTERN); set(qx + 4, Y + 1, qz - 4, Material.CARTOGRAPHY_TABLE);
        sign(qx - 6, Y + 1, qz + 8, "<gold>QUEST BOARD", "Talk to the", "Quest Master", "for adventures");
        sign(qx + 6, Y + 1, qz + 8, "<gold>QUESTS", "Hunt monsters", "Explore dungeons", "Defeat bosses");
        npc(qx + 0.5, qz - 1.5, "<yellow>Quest Master", Villager.Profession.LIBRARIAN, "quest", 0f);
        text(qx + 0.5, Y + 16, qz + 0.5, "<gold><bold>ADVENTURERS' GUILD</bold>\n<gray>Quests and bounties", 2.5f);
        // Info pavilion (202.5 deg)
        int ix = -69, iz = -29;
        disc(ix, iz, Y, 8, Material.STONE_BRICKS);
        for (int k = 0; k < 8; k++) { double a = Math.toRadians(k * 45); int px = ix + (int) Math.round(7 * Math.cos(a)), pz = iz + (int) Math.round(7 * Math.sin(a)); box(px, Y + 1, pz, px, Y + 6, pz, Material.STONE_BRICK_WALL); }
        disc(ix, iz, Y + 7, 8, Material.DARK_OAK_PLANKS); box(ix, Y + 1, iz, ix, Y + 6, iz, Material.AIR);
        sign(ix - 3, Y + 1, iz - 3, "<gold>WELCOME", "to WILDCRAFT", "Choose your element.", "Rule the wild.");
        sign(ix + 3, Y + 1, iz - 3, "<red>RULES", "No cheating", "Respect players", "Build outside spawn");
        sign(ix - 3, Y + 1, iz + 3, "<aqua>ELEMENTS", "Fire Earth Nature", "Ocean Wind Thunder", "Void Shadow");
        sign(ix + 3, Y + 1, iz + 3, "<green>HOW TO", "Pick a power card.", "F = power mode,", "keys 1-4 cast.");
        text(ix + 0.5, Y + 11, iz + 0.5, "<aqua><bold>INFORMATION</bold>\n<gray>Rules, elements and help", 2.5f);
        // Trading hall (247.5 deg)
        int tx = -29, tz = -69;
        box(tx - 7, Y, tz - 7, tx + 7, Y, tz + 7, Material.POLISHED_DIORITE);
        for (int dx = -7; dx <= 7; dx += 14) for (int dz = -7; dz <= 7; dz += 14) box(tx + dx, Y + 1, tz + dz, tx + dx, Y + 6, tz + dz, Material.QUARTZ_PILLAR);
        box(tx - 8, Y + 7, tz - 8, tx + 8, Y + 7, tz + 8, Material.SPRUCE_SLAB);
        for (int k = -4; k <= 4; k += 4) { set(tx + k, Y + 1, tz - 3, Material.SMITHING_TABLE); set(tx + k, Y + 1, tz + 3, Material.SMITHING_TABLE); }
        sign(tx, Y + 1, tz + 6, "<green>SAFE TRADING", "PvP is off here.", "Trade face to face", "with trusted players.");
        text(tx + 0.5, Y + 11, tz + 0.5, "<green><bold>TRADING HALL</bold>\n<gray>Safe trading zone", 2.5f);
        // Leaderboard hall (292.5 deg)
        int lx = 29, lz = -69;
        disc(lx, lz, Y, 9, Material.POLISHED_DEEPSLATE);
        for (int k = -6; k <= 6; k += 6) { box(lx + k, Y + 1, lz, lx + k, Y + 6, lz, Material.QUARTZ_PILLAR); set(lx + k, Y + 7, lz, Material.SEA_LANTERN); }
        text(lx - 5.5, Y + 10, lz + 0.5, "<gold><bold>TOP LEVELS</bold>\n<gray>1. -\n2. -\n3. -", 2f);
        text(lx + 0.5, Y + 10, lz + 0.5, "<red><bold>TOP KILLERS</bold>\n<gray>1. -\n2. -\n3. -", 2f);
        text(lx + 6.5, Y + 10, lz + 0.5, "<aqua><bold>TOP EXPLORERS</bold>\n<gray>1. -\n2. -\n3. -", 2f);
        // Gardens (67.5 / 112.5 deg)
        for (int gx : new int[]{28, -28}) {
            int gz = 66;
            disc(gx, gz, Y, 4, Material.WATER); cyl(gx, gz, Y, Y, 5.4, 4.2, Material.STONE_BRICKS);
            for (int k = 0; k < 4; k++) {
                double a = Math.toRadians(k * 90 + 45); int px = gx + (int) Math.round(9 * Math.cos(a)), pz = gz + (int) Math.round(9 * Math.sin(a));
                box(px, Y + 1, pz, px, Y + 6, pz, Material.CHERRY_LOG);
                for (int dx = -3; dx <= 3; dx++) for (int dy = 0; dy <= 3; dy++) for (int dz = -3; dz <= 3; dz++)
                    if (dx * dx + dy * dy * 2 + dz * dz <= 9) set(px + dx, Y + 6 + dy, pz + dz, Material.CHERRY_LEAVES);
            }
        }
    }

    private void flowers() {
        Material[] fl = {Material.POPPY, Material.DANDELION, Material.CORNFLOWER, Material.AZURE_BLUET, Material.OXEYE_DAISY, Material.ALLIUM, Material.SHORT_GRASS};
        Random r = new Random(42);
        for (int x = -205; x <= 205; x += 2) for (int z = -205; z <= 205; z += 2) {
            if (x * x + z * z > 205 * 205 || r.nextInt(3) != 0) continue;
            Material m = fl[r.nextInt(fl.length)]; int fx = x + r.nextInt(2), fz = z + r.nextInt(2);
            ops.add(() -> { Block g = w.getBlockAt(fx, Y, fz); if (g.getType() == Material.GRASS_BLOCK && g.getRelative(0, 1, 0).getType().isAir()) g.getRelative(0, 1, 0).setType(m, false); });
        }
    }

    /** Removes lobby text displays and NPCs (blocks stay). */
    public static int clearEntities(World w) {
        int n = 0;
        for (org.bukkit.entity.Entity e : w.getEntities())
            if (e.getPersistentDataContainer().has(LOBBY_KEY, PersistentDataType.BYTE)) { e.remove(); n++; }
        return n;
    }
}
