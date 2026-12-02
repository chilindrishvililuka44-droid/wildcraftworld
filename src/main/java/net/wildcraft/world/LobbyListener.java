package net.wildcraft.world;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import org.bukkit.*;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.*;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import net.kyori.adventure.text.Component;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Merchant;
import org.bukkit.inventory.MerchantRecipe;
import java.time.Duration;
import java.util.List;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.Map;
import java.util.UUID;

/** Lobby rules: protected area, spawn handling, element portals and NPC interaction. */
public final class LobbyListener implements Listener {
    private static final MiniMessage MM = MiniMessage.miniMessage();
    private final JavaPlugin pl;
    private final Map<UUID, Long> cooldown = new HashMap<>();
    private final Set<UUID> dusk = new HashSet<>();

    public LobbyListener(JavaPlugin pl) {
        this.pl = pl;
        Bukkit.getScheduler().runTaskTimer(pl, this::beams, 40L, 6L);
    }

    private World lobbyWorld() { return Bukkit.getWorld(pl.getConfig().getString("lobby.world", "wildcraft")); }
    public Location spawn() {
        World w = lobbyWorld(); if (w == null) return null;
        var c = pl.getConfig();
        return new Location(w, c.getDouble("lobby.spawn.x", 0.5), c.getDouble("lobby.spawn.y", 71), c.getDouble("lobby.spawn.z", 58.5), (float) c.getDouble("lobby.spawn.yaw", 180), 0f);
    }
    private boolean inLobby(Location l) {
        World w = lobbyWorld();
        return w != null && l.getWorld().equals(w) && Math.hypot(l.getX(), l.getZ()) < pl.getConfig().getDouble("lobby.radius", 230);
    }
    private boolean canBuild(Player p) { return p.hasPermission("wildcraftworld.build"); }

    @EventHandler(ignoreCancelled = true) public void onBreak(BlockBreakEvent e) { if (inLobby(e.getBlock().getLocation()) && !canBuild(e.getPlayer())) e.setCancelled(true); }
    @EventHandler(ignoreCancelled = true) public void onPlace(BlockPlaceEvent e) { if (inLobby(e.getBlock().getLocation()) && !canBuild(e.getPlayer())) e.setCancelled(true); }
    @EventHandler(ignoreCancelled = true) public void onBucket(PlayerBucketEmptyEvent e) { if (inLobby(e.getBlock().getLocation()) && !canBuild(e.getPlayer())) e.setCancelled(true); }
    @EventHandler(ignoreCancelled = true) public void onIgnite(BlockIgniteEvent e) { if (inLobby(e.getBlock().getLocation())) e.setCancelled(true); }
    @EventHandler(ignoreCancelled = true) public void onBurn(BlockBurnEvent e) { if (inLobby(e.getBlock().getLocation())) e.setCancelled(true); }
    @EventHandler(ignoreCancelled = true) public void onExplode(EntityExplodeEvent e) { if (inLobby(e.getLocation())) e.blockList().clear(); }
    @EventHandler(ignoreCancelled = true) public void onFood(FoodLevelChangeEvent e) { if (inLobby(e.getEntity().getLocation())) e.setCancelled(true); }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageEvent e) {
        Entity en = e.getEntity();
        if (en.getPersistentDataContainer().has(LobbyBuilder.NPC_KEY, PersistentDataType.STRING)) { e.setCancelled(true); return; }
        if (en instanceof Player && inLobby(en.getLocation()) && e.getCause() != EntityDamageEvent.DamageCause.VOID) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent e) {
        if (e.getSpawnReason() == CreatureSpawnEvent.SpawnReason.CUSTOM) return;
        if (inLobby(e.getLocation()) && e.getEntity() instanceof org.bukkit.entity.Monster) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onStand(PlayerArmorStandManipulateEvent e) {
        if (e.getRightClicked().getPersistentDataContainer().has(LobbyBuilder.LOBBY_KEY, PersistentDataType.BYTE)) e.setCancelled(true);
    }

    @EventHandler
    public void onNpc(PlayerInteractEntityEvent e) {
        String role = e.getRightClicked().getPersistentDataContainer().get(LobbyBuilder.NPC_KEY, PersistentDataType.STRING);
        if (role == null) return;
        e.setCancelled(true);
        Player p = e.getPlayer();
        if (role.equals("quest")) { p.sendMessage(MM.deserialize("<yellow>Quest Master: <gray>Quests are coming soon. Hunt monsters and clear dungeons in the meantime!")); return; }
        List<MerchantRecipe> list = recipes(role);
        if (list.isEmpty()) { p.sendMessage(MM.deserialize("<gray>This trader has nothing to sell yet.")); return; }
        Merchant m = Bukkit.createMerchant(MM.deserialize(pl.getConfig().getString("lobby.npcs." + role + ".title", "<gold>Trader")));
        m.setRecipes(list);
        p.openMerchant(m, true);
    }

    /** Trades come from config: "EMERALD:8 -> IRON_SWORD:1" or "A:1 + B:2 -> C:1". */
    private List<MerchantRecipe> recipes(String role) {
        List<MerchantRecipe> out = new ArrayList<>();
        for (String line : pl.getConfig().getStringList("lobby.npcs." + role + ".trades")) {
            try {
                String[] sp = line.split("->");
                MerchantRecipe r = new MerchantRecipe(item(sp[1]), 0, 100000, false);
                for (String c : sp[0].split("\\+")) r.addIngredient(item(c));
                out.add(r);
            } catch (Exception ex) { pl.getLogger().warning("Bad trade '" + line + "' for " + role + ": " + ex.getMessage()); }
        }
        return out;
    }

    private ItemStack item(String s) {
        String[] p = s.trim().split(":");
        Material m = Material.matchMaterial(p[0].trim());
        if (m == null) throw new IllegalArgumentException("unknown item " + p[0]);
        return new ItemStack(m, p.length > 1 ? Integer.parseInt(p[1].trim()) : 1);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        String mode = pl.getConfig().getString("lobby.teleport-on-join", "first");
        Location s = spawn();
        if (s == null || mode.equalsIgnoreCase("never")) return;
        if (mode.equalsIgnoreCase("always") || !e.getPlayer().hasPlayedBefore()) { e.getPlayer().teleport(s); welcome(e.getPlayer(), 30L); }
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent e) {
        Location s = spawn();
        if (s != null && !e.isBedSpawn() && !e.isAnchorSpawn()) { e.setRespawnLocation(s); welcome(e.getPlayer(), 10L); }
    }

    /** Stepping on an element pad sends you to the start of that kingdom's road. */
    @EventHandler
    public void onMove(PlayerMoveEvent e) {
        Location to = e.getTo();
        if (to == null || (e.getFrom().getBlockX() == to.getBlockX() && e.getFrom().getBlockZ() == to.getBlockZ())) return;
        if (!inLobby(to) || Math.hypot(to.getX(), to.getZ()) < 120) return;
        Player p = e.getPlayer();
        for (Territory t : Territory.values()) {
            int[] c = LobbyBuilder.portalCenter(t);
            if (Math.hypot(to.getX() - (c[0] + 0.5), to.getZ() - (c[1] + 0.5)) > 3.4 || Math.abs(to.getY() - (LobbyBuilder.Y + 1)) > 3) continue;
            long now = System.currentTimeMillis(); Long last = cooldown.get(p.getUniqueId());
            if (last != null && now - last < 3000) return;
            cooldown.put(p.getUniqueId(), now);
            double a = Math.toRadians(t.angleDeg()); int dx = (int) Math.round(420 * Math.cos(a)), dz = (int) Math.round(420 * Math.sin(a));
            World w = to.getWorld();
            p.teleport(new Location(w, dx + 0.5, w.getHighestBlockYAt(dx, dz) + 1, dz + 0.5, (float) (t.angleDeg() + 90), 0f));
            p.playSound(p.getLocation(), Sound.BLOCK_END_PORTAL_SPAWN, 0.6f, 1.4f);
            p.showTitle(Title.title(MM.deserialize("<bold>" + t.name() + "</bold>"), MM.deserialize("<gray>" + t.title()), Title.Times.times(Duration.ofMillis(300), Duration.ofMillis(1800), Duration.ofMillis(500))));
            return;
        }
    }

    private void welcome(Player p, long delay) {
        Bukkit.getScheduler().runTaskLater(pl, () -> {
            if (!p.isOnline()) return;
            p.showTitle(Title.title(MM.deserialize("<gold><bold>WILDCRAFT"), MM.deserialize("<gray>Choose your element. Master your power. Rule the wild."),
                    Title.Times.times(Duration.ofMillis(500), Duration.ofMillis(3000), Duration.ofMillis(800))));
            p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
        }, delay);
    }

    /** Golden-hour sky for anyone inside the lobby, plus floating lights and a sky beam above the castle. */
    private void ambience(World w) {
        for (Player p : w.getPlayers()) {
            boolean in = inLobby(p.getLocation());
            if (in && dusk.add(p.getUniqueId())) { p.setPlayerTime(12800, false); p.setPlayerWeather(WeatherType.CLEAR); }
            else if (!in && dusk.remove(p.getUniqueId())) { p.resetPlayerTime(); p.resetPlayerWeather(); }
        }
        for (UUID id : new ArrayList<>(dusk)) {
            Player p = Bukkit.getPlayer(id);
            if (p == null) { dusk.remove(id); continue; }
            if (!p.getWorld().equals(w)) { dusk.remove(id); p.resetPlayerTime(); p.resetPlayerWeather(); }
        }
        boolean near = false;
        for (Player p : w.getPlayers()) if (Math.hypot(p.getX(), p.getZ()) < 130) { near = true; break; }
        if (!near) return;
        java.util.concurrent.ThreadLocalRandom r = java.util.concurrent.ThreadLocalRandom.current();
        for (int i = 0; i < 8; i++) {
            double x = (r.nextDouble() - .5) * 110, z = (r.nextDouble() - .5) * 110, y = LobbyBuilder.Y + 2 + r.nextDouble() * 16;
            w.spawnParticle(Particle.END_ROD, x, y, z, 1, 0, 0, 0, 0.01);
            if (r.nextInt(3) == 0) w.spawnParticle(Particle.GLOW, x, y, z, 1, 0.2, 0.2, 0.2, 0);
        }
        Particle.DustOptions gold = new Particle.DustOptions(Color.fromRGB(255, 205, 60), 1.8f);
        for (int y = LobbyBuilder.Y + 56; y <= LobbyBuilder.Y + 150; y += 4) w.spawnParticle(Particle.DUST, 0.5, y, 0.5, 2, 0.2, 0.5, 0.2, 0, gold);
        for (Territory t : Territory.values()) {
            double a = Math.toRadians(t.angleDeg());
            w.spawnParticle(Particle.DUST, 26 * Math.cos(a) + 0.5, LobbyBuilder.Y + 64, 26 * Math.sin(a) + 0.5, 3, 0.5, 0.5, 0.5, 0, new Particle.DustOptions(colorOf(t), 1.5f));
        }
    }

    private static Color colorOf(Territory t) {
        return switch (t) { case FIRE -> Color.ORANGE; case EARTH -> Color.fromRGB(150, 110, 60); case NATURE -> Color.LIME; case OCEAN -> Color.AQUA;
            case WIND -> Color.WHITE; case THUNDER -> Color.YELLOW; case VOID -> Color.PURPLE; case SHADOW -> Color.fromRGB(90, 40, 120); };
    }

    private void beams() {
        World w = lobbyWorld(); if (w == null) return;
        ambience(w);
        if (w.getPlayers().isEmpty()) return;
        for (Territory t : Territory.values()) {
            int[] c = LobbyBuilder.portalCenter(t);
            boolean near = false;
            for (Player p : w.getPlayers()) if (Math.hypot(p.getX() - c[0], p.getZ() - c[1]) < 70) { near = true; break; }
            if (!near) continue;
            Color col = switch (t) { case FIRE -> Color.ORANGE; case EARTH -> Color.fromRGB(150, 110, 60); case NATURE -> Color.LIME; case OCEAN -> Color.AQUA;
                case WIND -> Color.WHITE; case THUNDER -> Color.YELLOW; case VOID -> Color.PURPLE; case SHADOW -> Color.fromRGB(90, 40, 120); };
            Particle.DustOptions d = new Particle.DustOptions(col, 1.6f);
            for (int y = 0; y < 14; y += 2) w.spawnParticle(Particle.DUST, c[0] + 0.5, LobbyBuilder.Y + 1 + y, c[1] + 0.5, 3, 0.9, 0.2, 0.9, 0, d);
            w.spawnParticle(Particle.END_ROD, c[0] + 0.5, LobbyBuilder.Y + 1, c[1] + 0.5, 2, 1.5, 0.1, 1.5, 0.02);
        }
    }
}
