package net.wildcraft.world;

import java.util.*;

/** Master layout: where every kingdom landmark sits. Structures (stage 2) are built from this table. */
public final class Layout {
    private Layout() {}
    public static final int WORLD_RADIUS = 2800, SPAWN_RADIUS = 220;

    public record Landmark(Territory territory, String id, String type, int x, int z, int y, int radius, boolean floating) {}
    private record Spec(String id, String type, double along, double perp, int radius) {}
    private record Level(int y, boolean floating) {}

    private static final List<Spec> SPECS = List.of(
            new Spec("capital", "capital", 1500, 0, 95),
            new Spec("temple", "temple", 1050, 330, 45),
            new Spec("boss", "boss", 2350, 0, 70),
            new Spec("village1", "village", 800, -250, 40),
            new Spec("village2", "village", 1250, 400, 40),
            new Spec("village3", "village", 1800, -580, 40),
            new Spec("dungeon1", "dungeon", 1700, 520, 18),
            new Spec("dungeon2", "dungeon", 2000, -450, 18),
            new Spec("wonder", "wonder", 2050, 620, 35));

    private static final Map<Territory, List<Landmark>> BY = new EnumMap<>(Territory.class);
    private static final List<Landmark> ALL = new ArrayList<>();

    static {
        for (Territory t : Territory.values()) {
            double a = Math.toRadians(t.angleDeg());
            List<Landmark> list = new ArrayList<>();
            for (Spec s : SPECS) {
                int x = (int) Math.round(s.along() * Math.cos(a) - s.perp() * Math.sin(a));
                int z = (int) Math.round(s.along() * Math.sin(a) + s.perp() * Math.cos(a));
                Level lv = level(t, s.type());
                list.add(new Landmark(t, s.id(), s.type(), x, z, lv.y(), s.radius(), lv.floating()));
            }
            BY.put(t, Collections.unmodifiableList(list));
            ALL.addAll(list);
        }
    }

    private static Level level(Territory t, String type) {
        switch (t) {
            case WIND:
                if (type.equals("dungeon")) return new Level(70, false);
                return new Level(switch (type) { case "capital" -> 175; case "temple" -> 190; case "boss" -> 205; case "village" -> 155; default -> 220; }, true);
            case VOID:
                return new Level(switch (type) { case "capital" -> 125; case "temple" -> 145; case "boss" -> 105; case "village" -> 115; case "dungeon" -> 95; default -> 165; }, true);
            case THUNDER:
                if (type.equals("temple")) return new Level(250, true);
                if (type.equals("wonder")) return new Level(262, true);
                return new Level(90, false);
            case EARTH: case FIRE: return new Level(72, false);
            default: return new Level(70, false);
        }
    }

    public static List<Landmark> of(Territory t) { return BY.get(t); }
    public static List<Landmark> all() { return ALL; }
    public static Landmark find(Territory t, String id) {
        for (Landmark l : BY.get(t)) if (l.id().equalsIgnoreCase(id)) return l;
        return null;
    }
    /** Main road ends just before the boss arena. */
    public static double roadEnd() { return 2290; }
}
