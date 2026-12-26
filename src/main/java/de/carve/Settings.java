package de.carve;

import net.fabricmc.loader.api.FabricLoader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class Settings {
    public static final String[] CATEGORIES = {"Player", "Combat", "World", "Sky", "HUD"};
    public static final String[][] MODULES = {
            {"China Hat", "Halo", "Wings", "Orbit Orbs", "Trail", "Foot Aura",
                    "Crown", "Spiral Aura", "Atom Rings", "Sparkles", "Butterflies", "Footsteps", "Glass Body",
                    "Player Glow", "Ghost Trail", "Hide Armor",
                    "Devil Horns", "Saturn Ring", "Orbit Hearts", "Snow Cloud", "Breadcrumbs"},
            {"Target ESP", "Target HUD", "Hit Slash", "Hit Stars", "Hit Sound", "Hit Marker", "Kill Hearts",
                    "Hit Ring", "Damage Numbers", "Kill Beam",
                    "Jello Circle", "Ghost Souls", "Target Crystals", "Hit Cubes", "Kill Lightning", "Combo Counter"},
            {"Jump Circles", "Landing Ripple", "Snow Particles", "Fireflies", "Sakura Petals", "Block Outline", "Rain", "Rain Ripples", "Wet Floor", "Glow Particles", "Bubbles", "Heart Particles"},
            {"Sky Lyrics", "Aurora", "Starfield", "Shooting Stars", "Sky Lanterns", "Sky Ring", "Sky Color", "Constellations", "Big Moon"},
            {"Top Bar", "Potions", "Inventory", "Info Bar", "Keystrokes", "CPS", "Clock", "Crosshair", "Module List",
                    "Armor HUD", "Compass", "Now Playing", "Hotkeys", "Cooldowns",
                    "Dynamic Island", "Radar", "Totem Counter", "Session Info", "Speed Graph", "Low HP Vignette"}};

    private static final java.util.Set<String> OFF_BY_DEFAULT = java.util.Set.of(
            "Halo", "Wings", "Orbit Orbs", "Trail", "Foot Aura",
            "Keystrokes", "CPS", "Clock", "Crosshair", "Module List",
            "Crown", "Spiral Aura", "Atom Rings", "Sparkles", "Butterflies", "Footsteps",
            "Hit Ring", "Damage Numbers", "Kill Beam", "Fireflies", "Sakura Petals", "Block Outline",
            "Aurora", "Starfield", "Shooting Stars", "Sky Lanterns", "Sky Ring",
            "Armor HUD", "Compass", "Now Playing",
            "Glass Body", "Rain", "Rain Ripples", "Sky Color",
            "Wet Floor", "Glow Particles",
            "Player Glow", "Ghost Trail", "Hide Armor", "Hotkeys", "Cooldowns",
            "Devil Horns", "Saturn Ring", "Orbit Hearts", "Snow Cloud", "Breadcrumbs", "Jello Circle", "Ghost Souls",
            "Target Crystals", "Hit Cubes", "Kill Lightning", "Combo Counter", "Bubbles", "Heart Particles",
            "Constellations", "Big Moon", "Dynamic Island", "Radar", "Totem Counter", "Session Info", "Speed Graph",
            "Low HP Vignette");

    record Opt(String label, int def, int min, int max, int step, String unit) {}

    private static Opt pct(String label) { return new Opt(label, 100, 25, 200, 25, "%"); }

    static final java.util.Map<String, java.util.List<Opt>> OPTIONS = java.util.Map.ofEntries(
            opts("Aurora", pct("Helligkeit"), pct("Höhe"), new Opt("Lücken", 100, 0, 200, 25, "%"), new Opt("Tempo", 100, 0, 300, 25, "%"),
                    new Opt("Bänder", 3, 1, 4, 1, ""), pct("Qualität")),
            opts("China Hat", pct("Größe"), pct("Höhe"), pct("Deckkraft")),
            opts("Halo", pct("Größe"), pct("Höhe")),
            opts("Glass Body", pct("Deckkraft")),
            opts("Target ESP", new Opt("Stil", 1, 1, 2, 1, ""), new Opt("Farbe", 1, 1, 2, 1, ""), pct("Größe")),
            opts("Wet Floor", pct("Spiegelung"), pct("Pfützen")),
            opts("Glow Particles", pct("Menge")),
            opts("Rain", pct("Menge"), pct("Tempo"), pct("Länge")),
            opts("Rain Ripples", pct("Menge"), pct("Größe")),
            opts("Sky Color", pct("Stärke"), new Opt("Stil", 1, 1, 4, 1, "")),
            opts("Sky Lyrics", new Opt("Leuchten", 100, 0, 200, 25, "%"), new Opt("Neigung", 0, 0, 200, 25, "%")),
            opts("Snow Particles", pct("Menge"), pct("Größe")),
            opts("Fireflies", pct("Menge")),
            opts("Sakura Petals", pct("Menge")),
            opts("Starfield", pct("Menge")),
            opts("Trail", pct("Länge")),
            opts("Jump Circles", pct("Größe")),
            opts("Landing Ripple", pct("Größe")),
            opts("Foot Aura", pct("Größe")),
            opts("Orbit Orbs", pct("Tempo"), pct("Abstand")));

    private static java.util.Map.Entry<String, java.util.List<Opt>> opts(String module, Opt... list) {
        return java.util.Map.entry(module, java.util.List.of(list));
    }

    static int value(String module, Opt o) {
        return Math.max(o.min(), Math.min(o.max(), number(module + "." + o.label(), o.def())));
    }

    /** Factor for percent options (100 % = 1.0), the plain number for counts. */
    static double opt(String module, String label) {
        for (Opt o : OPTIONS.get(module)) {
            if (o.label().equals(label)) return o.unit().isEmpty() ? value(module, o) : value(module, o) / 100.0;
        }
        return 1;
    }

    private static final Properties DATA = new Properties();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("snowvisuals.properties");

    public static void load() {
        if (!Files.exists(FILE)) return;
        try (var in = Files.newInputStream(FILE)) { DATA.load(in); }
        catch (IOException e) { System.err.println("Snow Visuals: " + e.getMessage()); }
    }

    public static void save() {
        try (var out = Files.newOutputStream(FILE)) { DATA.store(out, "Snow Visuals"); }
        catch (IOException e) { System.err.println("Snow Visuals: " + e.getMessage()); }
    }

    public static boolean on(String key) { return Boolean.parseBoolean(DATA.getProperty(key, String.valueOf(!OFF_BY_DEFAULT.contains(key)))); }

    static String toggled = "";
    static long toggledAt;

    public static void toggle(String key) {
        DATA.setProperty(key, String.valueOf(!on(key)));
        toggled = key;
        toggledAt = System.currentTimeMillis();
        save();
    }

    /** Color of the glass skin: mostly white with a hint of the theme color. */
    public static int glass() {
        int theme = wave(0, 255), out = 0;
        for (int shift = 0; shift <= 16; shift += 8) out |= ((((theme >> shift) & 255) + 255) / 2) << shift;
        return ((int) Math.min(220, 85 * opt("Glass Body", "Deckkraft")) << 24) | out;
    }

    private static void enable(boolean value, String... modules) {
        for (String module : modules) DATA.setProperty(module, String.valueOf(value));
    }

    /** One-click looks: 0 = sunset with puddles and glass skin, 1 = blue night with particles. */
    static void preset(int which) {
        if (which == 0) {
            enable(true, "Sky Color", "Wet Floor", "Rain", "Glass Body", "Halo");
            enable(false, "Aurora", "China Hat", "Glow Particles", "Snow Particles", "Rain Ripples", "Starfield");
            set("Sky Color.Stil", 2);
        } else {
            enable(true, "Sky Color", "Aurora", "Glass Body", "China Hat", "Glow Particles", "Starfield");
            enable(false, "Wet Floor", "Rain", "Rain Ripples", "Halo", "Snow Particles");
            set("Sky Color.Stil", 3);
        }
        save();
    }

    public static int rgb(int slot) {
        try { return Integer.parseInt(DATA.getProperty("color" + slot, slot == 0 ? "ff5fa8" : slot == 2 ? "45f0b0" : "ffffff"), 16); }
        catch (NumberFormatException e) { return 0xFF5FA8; }
    }

    public static void setRgb(int slot, int rgb) { DATA.setProperty("color" + slot, Integer.toHexString(rgb & 0xFFFFFF)); }

    public static int color(int alpha) { return (alpha << 24) | rgb(0); }

    public static int number(String key, int def) {
        try {
            int value = Integer.parseInt(DATA.getProperty(key, String.valueOf(def)));
            // size, height and distance are steps 0..4
            return key.matches("lyrics(Size|Height|Distance)") ? Math.max(0, Math.min(4, value)) : value;
        } catch (NumberFormatException e) { return def; }
    }

    public static void set(String key, int value) { DATA.setProperty(key, String.valueOf(value)); save(); }

    /** Animated blend between primary and secondary color. */
    public static int wave(double offset, int alpha) {
        double t = (Math.sin(System.currentTimeMillis() / 600.0 + offset) + 1) / 2;
        int a = rgb(0), b = rgb(1), out = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int x = (a >> shift) & 255, y = (b >> shift) & 255;
            out |= (int) (x + (y - x) * t) << shift;
        }
        return (alpha << 24) | out;
    }
}
