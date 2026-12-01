package net.wildcraft.world;

import org.bukkit.Difficulty;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.plugin.java.JavaPlugin;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class WildCraftWorld extends JavaPlugin implements TabExecutor {
    private LobbyListener lobby;
    @Override public void onEnable() {
        saveDefaultConfig();
        getCommand("wcw").setExecutor(this); getCommand("wcw").setTabCompleter(this);
        lobby = new LobbyListener(this);
        getServer().getPluginManager().registerEvents(lobby, this);
    }

    @Override public ChunkGenerator getDefaultWorldGenerator(String worldName, String id) { return new WildChunkGenerator(); }
    @Override public BiomeProvider getDefaultBiomeProvider(String worldName, String id) { return new WildBiomeProvider(); }

    @Override public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
        if (!s.hasPermission("wildcraftworld.admin")) { s.sendMessage("No permission."); return true; }
        String sub = a.length == 0 ? "info" : a[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "info" -> {
                s.sendMessage("WILDCRAFT - CHOOSE YOUR ELEMENT. MASTER YOUR POWER. RULE THE WILD.");
                for (Territory t : Territory.values()) {
                    Layout.Landmark cap = Layout.find(t, "capital");
                    s.sendMessage(t.name() + " (" + t.title() + ") capital at " + cap.x() + ", " + cap.y() + ", " + cap.z());
                }
            }
            case "tp" -> {
                if (!(s instanceof Player p)) return true;
                if (a.length < 2) { s.sendMessage("Usage: /wcw tp <spawn|territory> [capital|temple|boss|village1-3|dungeon1-2|wonder]"); return true; }
                World w = p.getWorld();
                if (a[1].equalsIgnoreCase("spawn")) { p.teleport(new Location(w, 0.5, Terrain.SPAWN_Y + 1, 0.5)); return true; }
                Territory t = Territory.byName(a[1]);
                Layout.Landmark lm = t == null ? null : Layout.find(t, a.length > 2 ? a[2] : "capital");
                if (lm == null) { s.sendMessage("Unknown territory or landmark."); return true; }
                int y = lm.floating() ? lm.y() + 2 : w.getHighestBlockYAt(lm.x(), lm.z()) + 1;
                p.teleport(new Location(w, lm.x() + 0.5, y, lm.z() + 0.5));
                s.sendMessage("Teleported to " + t.name() + " " + lm.id());
            }
            case "setup" -> {
                World w = s instanceof Player p ? p.getWorld() : getServer().getWorlds().get(0);
                w.getWorldBorder().setCenter(0, 0);
                w.getWorldBorder().setSize(Layout.WORLD_RADIUS * 2 + 200);
                w.setSpawnLocation(0, Terrain.SPAWN_Y + 1, 0);
                w.setDifficulty(Difficulty.HARD);
                s.sendMessage("World border set to " + (Layout.WORLD_RADIUS * 2 + 200) + " blocks, spawn set, difficulty hard.");
            }
            case "lobby" -> {
                String act = a.length > 1 ? a[1].toLowerCase(Locale.ROOT) : "";
                if (!(s instanceof Player p)) { s.sendMessage("Run this in game."); return true; }
                switch (act) {
                    case "tp" -> { Location sp = lobby.spawn(); if (sp == null) s.sendMessage("Lobby world not loaded."); else p.teleport(sp); }
                    case "clear" -> s.sendMessage("Removed " + LobbyBuilder.clearEntities(p.getWorld()) + " lobby entities (blocks stay).");
                    case "build" -> {
                        LobbyBuilder b = new LobbyBuilder(this, p.getWorld());
                        b.build(() -> s.sendMessage("WILDCRAFT SPAWN finished. Use /wcw lobby tp"));
                        s.sendMessage("Building WILDCRAFT SPAWN (" + b.size() + " steps, a minute or two). Stay near 0,0 so chunks stay loaded.");
                    }
                    default -> s.sendMessage("Usage: /wcw lobby <build|clear|tp>");
                }
            }
            default -> s.sendMessage("Usage: /wcw <info|tp|setup|lobby>");
        }
        return true;
    }

    @Override public List<String> onTabComplete(CommandSender s, Command c, String l, String[] a) {
        List<String> out = new ArrayList<>();
        if (a.length == 1) out.addAll(List.of("info", "tp", "setup", "lobby"));
        else if (a.length == 2 && a[0].equalsIgnoreCase("lobby")) out.addAll(List.of("build", "clear", "tp"));
        else if (a.length == 2 && a[0].equalsIgnoreCase("tp")) { out.add("spawn"); for (Territory t : Territory.values()) out.add(t.name().toLowerCase()); }
        else if (a.length == 3 && a[0].equalsIgnoreCase("tp")) out.addAll(List.of("capital", "temple", "boss", "village1", "village2", "village3", "dungeon1", "dungeon2", "wonder"));
        String last = a.length == 0 ? "" : a[a.length - 1].toLowerCase(Locale.ROOT);
        out.removeIf(x -> !x.startsWith(last));
        return out;
    }
}
