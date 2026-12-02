package net.wildcraft.world;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.block.sign.Side;
import org.bukkit.block.data.type.Lantern;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.type.Stairs;
import org.bukkit.entity.ArmorStand;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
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
        moat(); roads(); castle(); plaza(); portals(); zones(); flowers(); extras();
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

    /** Water moat around the castle (roads cross it as bridges because roads are placed after it). */
    private void moat() {
        for (int x = -40; x <= 40; x++) for (int z = -40; z <= 40; z++) {
            if (Math.abs(x) <= 33 && Math.abs(z) <= 33) continue;
            set(x, Y - 4, z, Material.STONE_BRICKS);
            box(x, Y - 3, z, x, Y, z, Material.WATER);
        }
    }

    /** Rune ring, element obelisks, bridge rails, tower foundations and the floating halo above the castle. */
    private void extras() {
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) cyl(sx * 30, sz * 30, Y - 3, Y, 8, 0, Material.STONE_BRICKS);
        for (int a = 0; a < 360; a += 90) {
            double r = Math.toRadians(a);
            for (int al = 33; al <= 41; al++) for (int side = -1; side <= 1; side += 2) {
                int x = (int) Math.round(al * Math.cos(r) - 3 * side * Math.sin(r)), z = (int) Math.round(al * Math.sin(r) + 3 * side * Math.cos(r));
                set(x, Y + 1, z, Material.STONE_BRICK_WALL);
                if (al == 33 || al == 41) lantern(x, Y + 2, z, false);
            }
        }
        for (double ang = 0; ang < 360; ang += 0.35) {
            double a = Math.toRadians(ang); Pal p = pal(Territory.byIndex((int) Math.round(ang / 45.0)));
            for (int rr = 62; rr <= 64; rr++) {
                int x = (int) Math.round(rr * Math.cos(a)), z = (int) Math.round(rr * Math.sin(a));
                if (roadDone.contains(((long) x << 32) ^ (z & 0xffffffffL))) continue;
                set(x, Y, z, (rr == 63 && ((int) (ang / 2)) % 5 == 0) ? p.light() : p.rose());
            }
        }
        for (Territory t : Territory.values()) {
            double a = Math.toRadians(t.angleDeg()); Pal p = pal(t);
            int x = (int) Math.round(66 * Math.cos(a) - 9 * Math.sin(a)), z = (int) Math.round(66 * Math.sin(a) + 9 * Math.cos(a));
            box(x - 1, Y + 1, z - 1, x + 1, Y + 2, z + 1, p.pillar()); box(x, Y + 3, z, x, Y + 22, z, p.pillar());
            for (int y = Y + 8; y <= Y + 20; y += 6) { set(x + 1, y, z, p.light()); set(x - 1, y, z, p.light()); set(x, y, z + 1, p.light()); set(x, y, z - 1, p.light()); }
            set(x, Y + 23, z, p.light()); box(x, Y + 24, z, x, Y + 27, z, Material.END_ROD);
            int nx = (int) Math.round(26 * Math.cos(a)), nz = (int) Math.round(26 * Math.sin(a));
            box(nx - 1, Y + 61, nz - 1, nx + 1, Y + 63, nz + 1, p.light());
        }
        for (double ang = 0; ang < 360; ang += 0.6) {
            double a = Math.toRadians(ang); int x = (int) Math.round(26 * Math.cos(a)), z = (int) Math.round(26 * Math.sin(a));
            set(x, Y + 62, z, ((int) (ang / 0.6)) % 12 == 0 ? Material.SEA_LANTERN : Material.QUARTZ_BRICKS);
        }
    }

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

    private static final Material[] STAINED = {Material.RED_STAINED_GLASS, Material.BROWN_STAINED_GLASS, Material.LIME_STAINED_GLASS, Material.CYAN_STAINED_GLASS,
            Material.WHITE_STAINED_GLASS, Material.YELLOW_STAINED_GLASS, Material.PURPLE_STAINED_GLASS, Material.BLACK_STAINED_GLASS};
    private static final Material[] WOOL = {Material.RED_WOOL, Material.ORANGE_WOOL, Material.LIME_WOOL, Material.LIGHT_BLUE_WOOL, Material.WHITE_WOOL, Material.YELLOW_WOOL, Material.PURPLE_WOOL, Material.BLACK_WOOL};

    private void cone(int cx, int cz, int y0, double r, int h, Material m) {
        for (int k = 0; k < h; k++) cyl(cx, cz, y0 + k, y0 + k, Math.max(0.5, r * (1 - k / (double) h)), 0, m);
    }
    private void flag(int x, int y, int z, Material wool) { box(x, y, z, x, y + 7, z, Material.END_ROD); box(x + 1, y + 4, z, x + 4, y + 7, z, wool); }
    private void crown(int cx, int cz, int y, double r) {   // corbel ring + merlons
        cyl(cx, cz, y, y, r + 1, r - 1.5, Material.STONE_BRICKS);
        for (int k = 0; k < 360; k += 18) { double a = Math.toRadians(k); set(cx + (int) Math.round((r + 1) * Math.cos(a)), y + 1, cz + (int) Math.round((r + 1) * Math.sin(a)), Material.STONE_BRICKS); }
    }
    /** Round tower with arrow slits, crown and a pointed roof topped by a golden finial. */
    private void tower(int cx, int cz, double r, int h, int coneH, Material roof) {
        cyl(cx, cz, Y + 1, Y + h, r, r - 2, Material.STONE_BRICKS);
        for (int y = Y + 7; y < Y + h - 4; y += 9) for (int k = 0; k < 360; k += 90) {
            double a = Math.toRadians(k);
            for (int t = 0; t < 3; t++) { int x = cx + (int) Math.round((r - t) * Math.cos(a)), z = cz + (int) Math.round((r - t) * Math.sin(a)); set(x, y, z, Material.AIR); set(x, y + 1, z, Material.AIR); }
        }
        crown(cx, cz, Y + h + 1, r);
        if (coneH > 0) { cone(cx, cz, Y + h + 2, r + 1.5, coneH, roof); set(cx, Y + h + 2 + coneH, cz, Material.GOLD_BLOCK); box(cx, Y + h + 3 + coneH, cz, cx, Y + h + 6 + coneH, cz, Material.END_ROD); }
    }
    private void drum(int cx, int cz, double r, int y1, int y2, int coneH, Material roof) {
        cyl(cx, cz, y1, y2, r, r - 2, Material.STONE_BRICKS);
        for (int k = 0; k < 360; k += 60) { double a = Math.toRadians(k); int x = cx + (int) Math.round(r * Math.cos(a)), z = cz + (int) Math.round(r * Math.sin(a)); set(x, y1 + 4, z, Material.GLASS); set(x, y1 + 5, z, Material.GLASS); }
        crown(cx, cz, y2 + 1, r);
        cone(cx, cz, y2 + 2, r + 1.5, coneH, roof); set(cx, y2 + 2 + coneH, cz, Material.GOLD_BLOCK); box(cx, y2 + 3 + coneH, cz, cx, y2 + 6 + coneH, cz, Material.END_ROD);
    }
    /** Pointed gate arch through a 3-thick wall, with a raised portcullis. dir = outward normal. */
    private void gate(int dx, int dz) {
        for (int d = 27; d <= 30; d++) for (int l = -4; l <= 4; l++) {
            int x = dx != 0 ? dx * d : l, z = dz != 0 ? dz * d : l;
            box(x, Y + 1, z, x, Y + 9, z, Material.AIR);
            for (int up = 1; up <= 4; up++) if (Math.abs(l) <= (int) Math.floor(Math.sqrt(20.25 - up * up))) set(x, Y + 9 + up, z, Material.AIR);
            if (d == 29 && Math.abs(l) <= 3) box(x, Y + 7, z, x, Y + 10, z, Material.IRON_BARS);
        }
        for (int l = -4; l <= 4; l += 8) { int x = dx != 0 ? dx * 30 : l, z = dz != 0 ? dz * 30 : l; lantern(x, Y + 8, z, true); }
        for (int side = -1; side <= 1; side += 2) tower(dx != 0 ? dx * 30 : side * 11, dz != 0 ? dz * 30 : side * 11, 5, 24, 13, Material.DEEPSLATE_TILES);
    }

    private void stair(int x, int y, int z, Material m, BlockFace facing) {
        Stairs d = (Stairs) m.createBlockData(); d.setFacing(facing);
        ops.add(() -> w.getBlockAt(x, y, z).setBlockData(d, false));
    }
    private void knight(double x, double z, float yaw, Material helm, Material chest, Material legs, Material boots, Material hand) {
        ops.add(() -> w.spawn(new Location(w, x, Y + 1, z, yaw, 0), ArmorStand.class, a -> {
            a.setGravity(false); a.setInvulnerable(true); a.setPersistent(true); a.setArms(true); a.setBasePlate(false);
            a.setItem(EquipmentSlot.HEAD, new ItemStack(helm)); a.setItem(EquipmentSlot.CHEST, new ItemStack(chest));
            a.setItem(EquipmentSlot.LEGS, new ItemStack(legs)); a.setItem(EquipmentSlot.FEET, new ItemStack(boots));
            a.setItem(EquipmentSlot.HAND, new ItemStack(hand));
            a.getPersistentDataContainer().set(LOBBY_KEY, PersistentDataType.BYTE, (byte) 1);
        }));
    }

    /** Furnishes the keep: banquet tables, gallery, element pedestals, hearths, bookshelves, chandeliers, knights. */
    private void interior() {
        for (int sx = -1; sx <= 1; sx += 2) {
            int tx = sx * 5;
            box(tx, Y + 1, -6, tx, Y + 1, 6, Material.DARK_OAK_SLAB);
            for (int z = -6; z <= 6; z += 4) lantern(tx, Y + 2, z, false);
            for (int z = -5; z <= 5; z += 2) { stair(tx - 1, Y + 1, z, Material.OAK_STAIRS, BlockFace.WEST); stair(tx + 1, Y + 1, z, Material.OAK_STAIRS, BlockFace.EAST); }
            // gallery with rail and posts
            box(sx * 8, Y + 16, -11, sx * 11, Y + 16, 11, Material.DARK_OAK_PLANKS);
            box(sx * 8, Y + 17, -11, sx * 8, Y + 17, 11, Material.DARK_OAK_FENCE);
            for (int z : new int[]{-10, -5, 0, 5, 10}) box(sx * 8, Y + 1, z, sx * 8, Y + 15, z, Material.DARK_OAK_LOG);
            // hearth with safe campfire behind bars, flanked by bookshelves
            box(sx * 8 - 2, Y + 1, 10, sx * 8 + 2, Y + 5, 11, Material.STONE_BRICKS);
            box(sx * 8 - 1, Y + 1, 10, sx * 8 + 1, Y + 3, 11, Material.AIR);
            set(sx * 8, Y + 1, 11, Material.CAMPFIRE); box(sx * 8 - 1, Y + 1, 10, sx * 8 + 1, Y + 2, 10, Material.IRON_BARS);
            box(sx * 8 - 2, Y + 6, 10, sx * 8 + 2, Y + 6, 11, Material.STONE_BRICK_SLAB);
            for (int k : new int[]{5, 6, 10, 11}) { if (sx > 0) box(k, Y + 1, 11, k, Y + 5, 11, Material.BOOKSHELF); else box(-k, Y + 1, 11, -k, Y + 5, 11, Material.BOOKSHELF); }
            set(sx * 10, Y + 1, -10, Material.POTTED_FERN); set(sx * 10, Y + 1, 10 - 1 - 3, Material.POTTED_BLUE_ORCHID);
            knight(sx * 3.0 + 0.5, -7.5, sx < 0 ? 270f : 90f, Material.NETHERITE_HELMET, Material.NETHERITE_CHESTPLATE, Material.NETHERITE_LEGGINGS, Material.NETHERITE_BOOTS, Material.NETHERITE_SWORD);
            knight(sx * 3.0 + 0.5, 0.5, sx < 0 ? 270f : 90f, Material.DIAMOND_HELMET, Material.DIAMOND_CHESTPLATE, Material.DIAMOND_LEGGINGS, Material.DIAMOND_BOOTS, Material.DIAMOND_SWORD);
            knight(sx * 3.0 + 0.5, 8.5, sx < 0 ? 270f : 90f, Material.GOLDEN_HELMET, Material.GOLDEN_CHESTPLATE, Material.GOLDEN_LEGGINGS, Material.GOLDEN_BOOTS, Material.GOLDEN_SWORD);
            // chandelier over each table
            box(tx, Y + 30, 0, tx, Y + 33, 0, Material.END_ROD);
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) { set(tx + d[0], Y + 30, d[1], Material.DARK_OAK_PLANKS); lantern(tx + d[0], Y + 29, d[1], true); }
        }
        // Hall of Elements: pedestals with glowing crystals and tapestries behind them
        int[] pz = {-6, -2, 2, 6};
        for (int i = 0; i < 8; i++) {
            Territory t = Territory.byIndex(i); Pal p = pal(t); int side = i < 4 ? -1 : 1, z = pz[i % 4], x = side * 9;
            box(x, Y + 1, z, x, Y + 2, z, Material.QUARTZ_PILLAR); set(x, Y + 3, z, p.light());
            box(side * 11, Y + 7, z, side * 11, Y + 14, z, WOOL[i]);
            text(x + 0.5, Y + 6, z + 0.5, "<bold>" + t.name(), 1.2f);
        }
        // great central chandelier
        box(0, Y + 29, 0, 0, Y + 33, 0, Material.END_ROD);
        for (int g = 0; g < 360; g += 30) { double a = Math.toRadians(g); int x = (int) Math.round(3 * Math.cos(a)), z = (int) Math.round(3 * Math.sin(a)); set(x, Y + 29, z, Material.DARK_OAK_PLANKS); lantern(x, Y + 28, z, true); }
        for (int r = 1; r <= 2; r++) { set(r, Y + 29, 0, Material.DARK_OAK_PLANKS); set(-r, Y + 29, 0, Material.DARK_OAK_PLANKS); set(0, Y + 29, r, Material.DARK_OAK_PLANKS); set(0, Y + 29, -r, Material.DARK_OAK_PLANKS); }
        lantern(0, Y + 28, 0, true);
    }

    /** Royal market in the castle courtyard: four stalls with trading NPCs, plus the Quest Master in the throne hall. */
    private void courtMarket() {
        Object[][] st = {{-19, "<gold>Blacksmith", Villager.Profession.ARMORER, "blacksmith", Material.RED_WOOL},
                {-11, "<light_purple>Alchemist", Villager.Profession.CLERIC, "alchemist", Material.PURPLE_WOOL},
                {11, "<aqua>Cartographer", Villager.Profession.CARTOGRAPHER, "cartographer", Material.LIGHT_BLUE_WOOL},
                {19, "<green>Royal Trader", Villager.Profession.SHEPHERD, "trader", Material.LIME_WOOL}};
        for (Object[] o : st) {
            int sx = (Integer) o[0], sz = 21;
            box(sx - 2, Y, sz - 2, sx + 2, Y, sz + 2, Material.SPRUCE_PLANKS);
            for (int dx = -2; dx <= 2; dx += 4) for (int dz = -2; dz <= 2; dz += 4) box(sx + dx, Y + 1, sz + dz, sx + dx, Y + 4, sz + dz, Material.DARK_OAK_FENCE);
            box(sx - 3, Y + 5, sz - 3, sx + 3, Y + 5, sz + 3, (Material) o[4]); box(sx - 2, Y + 6, sz - 2, sx + 2, Y + 6, sz + 2, Material.WHITE_WOOL);
            box(sx - 1, Y + 1, sz + 2, sx + 1, Y + 1, sz + 2, Material.BARREL);
            lantern(sx, Y + 4, sz - 2, true);
            npc(sx + 0.5, sz + 0.5, (String) o[1], (Villager.Profession) o[2], (String) o[3], 0f);
        }
        text(0.5, Y + 10, 21.5, "<gold><bold>ROYAL MARKET</bold>\n<gray>Right-click a trader to buy and sell", 2.2f);
        npc(6.5, -8.5, "<yellow>Quest Master", Villager.Profession.LIBRARIAN, "quest", 0f);
        text(6.5, Y + 4, -8.5, "<yellow>Quests", 1.2f);
    }

    private void castle() {
        // courtyard
        for (int x = -27; x <= 27; x++) for (int z = -27; z <= 27; z++) set(x, Y, z, ((x + z) & 1) == 0 ? Material.POLISHED_ANDESITE : Material.STONE_BRICKS);
        // curtain wall with battlements
        box(-30, Y + 1, -30, 30, Y + 14, 30, Material.STONE_BRICKS);
        box(-27, Y + 1, -27, 27, Y + 14, 27, Material.AIR);
        for (int x = -30; x <= 30; x++) for (int z = -30; z <= 30; z++)
            if ((Math.abs(x) >= 28 || Math.abs(z) >= 28) && ((x + z) & 1) == 0) set(x, Y + 15, z, Material.STONE_BRICKS);
        for (int k = -24; k <= 24; k += 12) for (int s = -1; s <= 1; s += 2) { box(k, Y + 1, s * 26, k, Y + 14, s * 26, Material.STONE_BRICKS); box(s * 26, Y + 1, k, s * 26, Y + 14, k, Material.STONE_BRICKS); }
        gate(0, 1); gate(0, -1); gate(1, 0); gate(-1, 0);
        // four great corner towers, two tiers, flags in element colours
        int[][] corners = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}}; int fi = 0;
        for (int[] c : corners) {
            int cx = c[0] * 30, cz = c[1] * 30;
            cyl(cx, cz, Y + 1, Y + 26, 7.5, 5.5, Material.STONE_BRICKS);
            for (int k = 0; k < 360; k += 90) { double a = Math.toRadians(k); for (int t = 0; t < 3; t++) { int x = cx + (int) Math.round((7.5 - t) * Math.cos(a)), z = cz + (int) Math.round((7.5 - t) * Math.sin(a)); set(x, Y + 10, z, Material.AIR); set(x, Y + 11, z, Material.AIR); set(x, Y + 20, z, Material.AIR); set(x, Y + 21, z, Material.AIR); } }
            crown(cx, cz, Y + 27, 7.5);
            drum(cx, cz, 5.5, Y + 28, Y + 38, 17, Material.DEEPSLATE_TILES);
            flag(cx, Y + 62, cz, WOOL[fi * 2]); fi++;
        }
        // keep
        box(-14, Y + 1, -14, 14, Y + 34, 14, Material.STONE_BRICKS);
        box(-11, Y + 1, -11, 11, Y + 33, 11, Material.AIR);
        for (int x = -11; x <= 11; x++) for (int z = -11; z <= 11; z++) set(x, Y, z, ((x / 3 + z / 3) & 1) == 0 ? Material.DEEPSLATE_TILES : Material.POLISHED_DEEPSLATE);
        for (int x = -14; x <= 14; x++) for (int z = -14; z <= 14; z++) if ((Math.abs(x) >= 13 || Math.abs(z) >= 13) && ((x + z) & 1) == 0) set(x, Y + 35, z, Material.STONE_BRICKS);
        for (int k = -12; k <= 12; k += 6) for (int s = -1; s <= 1; s += 2) {   // buttresses with pinnacles
            if (!(s == 1 && Math.abs(k) < 4)) { box(k, Y + 1, s * 15, k, Y + 36, s * 15, Material.POLISHED_ANDESITE); box(k, Y + 37, s * 15, k, Y + 38, s * 15, Material.STONE_BRICK_WALL); }
            box(s * 15, Y + 1, k, s * 15, Y + 36, k, Material.POLISHED_ANDESITE); box(s * 15, Y + 37, k, s * 15, Y + 38, k, Material.STONE_BRICK_WALL);
        }
        // great doors with arch
        for (int z = 12; z <= 15; z++) for (int l = -3; l <= 3; l++) { box(l, Y + 1, z, l, Y + 9, z, Material.AIR); for (int up = 1; up <= 3; up++) if (Math.abs(l) <= (int) Math.floor(Math.sqrt(12.5 - up * up))) set(l, Y + 9 + up, z, Material.AIR); }
        box(-4, Y + 1, 16, -4, Y + 12, 16, Material.GOLD_BLOCK); box(4, Y + 1, 16, 4, Y + 12, 16, Material.GOLD_BLOCK);
        // stained and clear glass windows
        int wi = 0;
        for (int k = -10; k <= 10; k += 4) {
            if (Math.abs(k) >= 4) for (int dz = 12; dz <= 14; dz++) { box(k, Y + 9, dz, k, Y + 17, dz, STAINED[wi % 8]); box(k, Y + 23, dz, k, Y + 29, dz, Material.GLASS); }
            for (int dz = 12; dz <= 14; dz++) { box(k, Y + 9, -dz, k, Y + 17, -dz, STAINED[(wi + 3) % 8]); box(k, Y + 23, -dz, k, Y + 29, -dz, Material.GLASS);
                box(dz, Y + 9, k, dz, Y + 17, k, STAINED[(wi + 5) % 8]); box(-dz, Y + 9, k, -dz, Y + 17, k, STAINED[(wi + 1) % 8]);
                box(dz, Y + 23, k, dz, Y + 29, k, Material.GLASS); box(-dz, Y + 23, k, -dz, Y + 29, k, Material.GLASS); }
            wi++;
        }
        // keep corner turrets and the central spire tower
        for (int[] c : corners) { int tx = c[0] * 14, tz = c[1] * 14; drum(tx, tz, 3.5, Y + 36, Y + 48, 12, Material.DEEPSLATE_TILES); flag(tx, Y + 66, tz, WOOL[fi % 8]); fi++; }
        box(-6, Y + 36, -6, 6, Y + 58, 6, Material.STONE_BRICKS); box(-4, Y + 36, -4, 4, Y + 57, 4, Material.AIR);
        for (int k = -4; k <= 4; k += 4) for (int y = Y + 44; y <= Y + 52; y += 8) for (int dz = 4; dz <= 6; dz++) { set(k, y, dz, Material.GLASS); set(k, y, -dz, Material.GLASS); set(dz, y, k, Material.GLASS); set(-dz, y, k, Material.GLASS); }
        for (int k = 0; k <= 16; k++) { int sz = 7 - (int) Math.round(7 * k / 16.0); box(-sz, Y + 59 + k, -sz, sz, Y + 59 + k, sz, Material.DEEPSLATE_TILES); }
        set(0, Y + 76, 0, Material.GOLD_BLOCK); box(0, Y + 77, 0, 0, Y + 90, 0, Material.END_ROD);
        // throne hall
        box(-1, Y + 1, -10, 1, Y + 1, 12, Material.RED_CARPET); box(-2, Y + 1, -10, -2, Y + 1, 12, Material.YELLOW_CARPET); box(2, Y + 1, -10, 2, Y + 1, 12, Material.YELLOW_CARPET);
        for (int z = -8; z <= 8; z += 4) for (int sx = -1; sx <= 1; sx += 2) { box(sx * 7, Y + 1, z, sx * 7, Y + 33, z, Material.POLISHED_DEEPSLATE); box(sx * 7, Y + 1, z, sx * 7, Y + 2, z, Material.QUARTZ_BLOCK); lantern(sx * 7 + sx * -1, Y + 33, z, true); }
        for (int st = 0; st < 3; st++) box(-5 + st, Y + 1 + st, -11, 5 - st, Y + 1 + st, -9 - st, Material.QUARTZ_BLOCK);
        set(0, Y + 4, -11, Material.GOLD_BLOCK); set(-1, Y + 4, -11, Material.GOLD_BLOCK); set(1, Y + 4, -11, Material.GOLD_BLOCK); box(0, Y + 5, -11, 0, Y + 8, -11, Material.GOLD_BLOCK); box(-1, Y + 5, -11, 1, Y + 7, -11, Material.GOLD_BLOCK);
        box(0, Y + 9, -11, 0, Y + 10, -11, Material.END_ROD);
        int[] tx = {-9, -5, 5, 9};
        for (int k = 0; k < 4; k++) box(tx[k], Y + 5, -11, tx[k], Y + 17, -11, WOOL[k * 2]);
        for (int x = -6; x <= 6; x += 6) for (int z = -4; z <= 8; z += 6) lantern(x, Y + 33, z, true);
        // courtyard fountain and lamp posts
        disc(0, 22, Y, 3.4, Material.WATER); cyl(0, 22, Y + 1, Y + 1, 4.4, 3.4, Material.QUARTZ_BLOCK); box(0, Y + 1, 22, 0, Y + 5, 22, Material.QUARTZ_PILLAR); set(0, Y + 6, 22, Material.SEA_LANTERN);
        for (int x = -20; x <= 20; x += 40) for (int z = 18; z <= 26; z += 8) { box(x, Y + 1, z, x, Y + 3, z, Material.COBBLESTONE_WALL); lantern(x, Y + 4, z, false); }
        interior();
        courtMarket();
        text(0.5, Y + 104, 0.5, "<gold><bold>WILDCRAFT</bold>\n<gray>Choose your element. Master your power. Rule the wild.", 5f);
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
        }
        text(mx + 0.5, Y + 9, mz + 0.5, "<gold><bold>OPEN MARKET</bold>\n<gray>Player stalls - the royal traders are inside the castle", 2.5f);
        // Quest guild (22.5 deg)
        int qx = 69, qz = 29;
        box(qx - 10, Y, qz - 6, qx + 10, Y, qz + 6, Material.SPRUCE_PLANKS);
        box(qx - 10, Y + 1, qz - 6, qx + 10, Y + 7, qz + 6, Material.DARK_OAK_PLANKS); box(qx - 9, Y + 1, qz - 5, qx + 9, Y + 7, qz + 5, Material.AIR);
        for (int sx = -10; sx <= 10; sx += 20) for (int sz = -6; sz <= 6; sz += 12) box(qx + sx, Y + 1, qz + sz, qx + sx, Y + 7, qz + sz, Material.DARK_OAK_LOG);
        for (int k = 0; k <= 6; k++) box(qx - 11, Y + 8 + k, qz - 7 + k, qx + 11, Y + 8 + k, qz + 7 - k, Material.DARK_OAK_PLANKS);
        box(qx - 1, Y + 1, qz + 6, qx + 1, Y + 4, qz + 6, Material.AIR);
        for (int x = -6; x <= 6; x += 4) { set(qx + x, Y + 4, qz + 6, Material.GLASS); }
        set(qx - 4, Y + 1, qz - 4, Material.LECTERN); set(qx + 4, Y + 1, qz - 4, Material.CARTOGRAPHY_TABLE);
        sign(qx - 6, Y + 1, qz + 8, "<gold>QUEST BOARD", "The Quest Master", "waits in the", "castle hall");
        sign(qx + 6, Y + 1, qz + 8, "<gold>QUESTS", "Hunt monsters", "Explore dungeons", "Defeat bosses");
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
