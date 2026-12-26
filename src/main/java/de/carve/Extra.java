package de.carve;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** The visual-client style extras added in 1.8.0. */
final class Extra {
    private record Cube(Vec3 pos, Vec3 velocity, long start) {}
    private record Bolt(Vec3 pos, long start) {}

    private static final List<Cube> cubes = new ArrayList<>();
    private static final List<Bolt> bolts = new ArrayList<>();
    private static final Deque<Vec3> crumbs = new ArrayDeque<>();
    private static final Deque<Double> speeds = new ArrayDeque<>();
    private static final long SESSION = System.currentTimeMillis();
    private static LivingEntity watched;
    private static long hitAt;
    private static int combo, kills, hits;

    static void clear() {
        cubes.clear();
        bolts.clear();
        crumbs.clear();
        speeds.clear();
        watched = null;
        combo = 0;
    }

    static void hit(LivingEntity e) {
        watched = e;
        hitAt = System.currentTimeMillis();
        combo++;
        hits++;
        if (!Settings.on("Hit Cubes")) return;
        Vec3 c = e.position().add(0, e.getBbHeight() * 0.6, 0);
        for (int i = 0; i < 10; i++) {
            Vec3 v = new Vec3(Math.random() - 0.5, Math.random() - 0.1, Math.random() - 0.5).scale(3);
            cubes.add(new Cube(c, v, hitAt));
        }
    }

    static void tick(Minecraft mc) {
        long now = System.currentTimeMillis();
        if (mc.player.hurtTime > 0 || now - hitAt > 3000) combo = 0;
        if (watched != null && now - hitAt > 5000) watched = null;
        if (watched != null && !watched.isAlive()) {
            kills++;
            if (Settings.on("Kill Lightning")) bolts.add(new Bolt(watched.position(), now));
            watched = null;
        }
        Vec3 p = mc.player.position();
        if (crumbs.isEmpty() || crumbs.peekFirst().distanceTo(p) > 0.35) crumbs.addFirst(p);
        while (crumbs.size() > 60) crumbs.removeLast();
        Vec3 v = mc.player.getDeltaMovement();
        speeds.addLast(Math.hypot(v.x, v.z) * 20);
        while (speeds.size() > 60) speeds.removeFirst();
    }

    private static double hash(int i, int salt) {
        double v = Math.sin(i * 127.1 + salt * 311.7) * 43758.5453;
        return v - Math.floor(v);
    }

    private static double wrap(double value, double center, double size) {
        double r = (value - center + size / 2) % size;
        return center + (r < 0 ? r + size : r) - size / 2;
    }

    private static Vec3 circle(Vec3 c, double radius, double a) {
        return c.add(Math.cos(a) * radius, 0, Math.sin(a) * radius);
    }

    private static void dot(Vec3 p, Vec3 right, Vec3 up, double size, int color) {
        CarveVisuals.quad(p.add(right.scale(size)), p.add(up.scale(size)), p.subtract(right.scale(size)), p.subtract(up.scale(size)), color);
    }

    private static void orb(Vec3 p, Vec3 right, Vec3 up, double size, double offset, int alpha) {
        dot(p, right, up, size * 2.4, Settings.wave(offset, alpha / 6));
        dot(p, right, up, size * 1.4, Settings.wave(offset, alpha / 2));
        dot(p, right, up, size * 0.6, (alpha << 24) | 0xFFFFFF);
    }

    private static void heart(Vec3 c, Vec3 right, Vec3 up, double s, int color) {
        Vec3 last = null;
        for (int i = 0; i <= 20; i++) {
            double t = i * Math.PI / 10;
            double x = Math.pow(Math.sin(t), 3);
            double y = (13 * Math.cos(t) - 5 * Math.cos(2 * t) - 2 * Math.cos(3 * t) - Math.cos(4 * t)) / 16;
            Vec3 p = c.add(right.scale(x * s)).add(up.scale(y * s));
            if (last != null) CarveVisuals.quad(c, last, p, c, color);
            last = p;
        }
    }

    private static void cube(Vec3 c, double s, int color) {
        Vec3[] p = new Vec3[8];
        for (int i = 0; i < 8; i++) p[i] = c.add((i & 1) == 0 ? -s : s, (i & 2) == 0 ? -s : s, (i & 4) == 0 ? -s : s);
        for (int i = 0; i < 8; i++) {
            for (int bit = 1; bit <= 4; bit <<= 1) if ((i & bit) == 0) Gizmos.line(p[i], p[i | bit], color, 1.5f);
        }
    }

    /** target is null unless it is in line of sight. */
    static void render(Minecraft mc, float partial, long now, LivingEntity target) {
        double time = now / 1000.0;
        Vec3 pos = mc.player.getPosition(partial);
        double yaw = Math.toRadians(mc.player.getViewYRot(partial)), pitch = Math.toRadians(mc.player.getViewXRot(partial));
        Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3 up = new Vec3(-Math.sin(yaw) * Math.sin(pitch), Math.cos(pitch), Math.cos(yaw) * Math.sin(pitch));
        boolean visible = !mc.options.getCameraType().isFirstPerson() && !mc.player.isInvisible();
        double head = mc.player.isCrouching() ? 1.5 : 1.85;

        if (visible && Settings.on("Devil Horns")) {
            double body = Math.toRadians(mc.player.getViewYRot(partial));
            Vec3 side = new Vec3(Math.cos(body), 0, Math.sin(body));
            for (int d = -1; d <= 1; d += 2) {
                Vec3 last = pos.add(side.scale(d * 0.18)).add(0, head, 0);
                for (int i = 1; i <= 7; i++) {
                    Vec3 p = pos.add(side.scale(d * (0.18 + Math.sin(i / 7.0 * 2.2) * 0.2))).add(0, head + i * 0.048, 0);
                    Gizmos.line(last, p, Settings.wave(i * 0.2, 80), 14f - i * 1.6f);
                    Gizmos.line(last, p, Settings.wave(i * 0.2, 255), 7f - i * 0.8f);
                    last = p;
                }
            }
        }
        if (visible && Settings.on("Saturn Ring")) {
            Vec3 c = pos.add(0, 0.95, 0);
            for (int k = 0; k < 3; k++) {
                double r = 0.85 + k * 0.1;
                Vec3 last = circle(c, r, 0).add(0, Math.sin(time) * 0.28 * r, 0);
                for (int i = 1; i <= 48; i++) {
                    double a = i * Math.PI / 24;
                    Vec3 p = circle(c, r, a).add(0, Math.sin(a + time) * 0.28 * r, 0);
                    Gizmos.line(last, p, Settings.wave(a + k, 200 - k * 55), 2.5f - k * 0.5f);
                    last = p;
                }
            }
        }
        if (visible && Settings.on("Orbit Hearts")) {
            for (int i = 0; i < 5; i++) {
                double a = time * 1.4 + i * Math.PI * 2 / 5;
                Vec3 p = circle(pos.add(0, 1.1 + Math.sin(a * 2) * 0.3, 0), 0.9, a);
                heart(p, right, up, 0.13, Settings.wave(i, 70));
                heart(p, right, up, 0.085, Settings.wave(i, 240));
            }
        }
        if (visible && Settings.on("Snow Cloud")) {
            Vec3 c = pos.add(0, head + 0.75, 0);
            for (int i = 0; i < 9; i++) {
                Vec3 p = circle(c, 0.12 + 0.28 * hash(i, 1), i * 0.7 + time * 0.3).add(0, hash(i, 2) * 0.12, 0);
                dot(p, right, up, 0.19, 0x50E8F0FF);
                dot(p, right, up, 0.11, 0x90FFFFFF);
            }
            for (int i = 0; i < 18; i++) {
                double fall = (time * 0.6 + hash(i, 3)) % 1;
                Vec3 p = circle(c, 0.4 * hash(i, 4), hash(i, 5) * 6.28).add(0, -fall * 0.7, 0);
                dot(p, right, up, 0.02, ((int) (230 * (1 - fall)) << 24) | 0xFFFFFF);
            }
        }
        if (Settings.on("Breadcrumbs")) {
            Vec3 last = null;
            int i = 0;
            for (Vec3 c : crumbs) {
                Vec3 p = c.add(0, 0.08, 0);
                // a jump in the list means you were teleported
                if (last != null && last.distanceTo(p) < 8) CarveVisuals.glow(last, p, i * 0.15, 255 - i * 4);
                last = p;
                i++;
            }
        }

        if (target != null) {
            Vec3 base = target.getPosition(partial);
            double width = target.getBbWidth() + 0.2, height = target.getBbHeight();
            if (Settings.on("Jello Circle")) {
                double y = height * (Math.sin(time * 2.6) + 1) / 2, trail = -Math.cos(time * 2.6) * 0.45;
                for (int i = 0; i < 48; i++) {
                    double a = i * Math.PI / 24, b = a + Math.PI / 24;
                    Vec3 p = circle(base.add(0, y, 0), width, a), q = circle(base.add(0, y, 0), width, b);
                    for (int k = 0; k < 6; k++) {
                        double from = trail * k / 6, to = trail * (k + 1) / 6;
                        CarveVisuals.quad(p.add(0, from, 0), q.add(0, from, 0), q.add(0, to, 0), p.add(0, to, 0), Settings.wave(a, 90 - k * 14));
                    }
                    Gizmos.line(p, q, Settings.wave(a, 255), 2.5f);
                }
            }
            if (Settings.on("Ghost Souls")) {
                for (int k = 0; k < 3; k++) {
                    for (int i = 0; i < 16; i++) {
                        double a = time * 3.4 - i * 0.11 + k * Math.PI * 2 / 3;
                        Vec3 p = circle(base.add(0, height * 0.5 + Math.sin(a * 1.3 + k) * height * 0.35, 0), width, a);
                        orb(p, right, up, 0.11 * (1 - i / 20.0), k * 2, 210 - i * 12);
                    }
                }
            }
            if (Settings.on("Target Crystals")) {
                for (int i = 0; i < 8; i++) {
                    double a = time + i * Math.PI / 4;
                    Vec3 p = circle(base.add(0, height * (0.2 + 0.6 * hash(i, 6)), 0), width + 0.15, a);
                    Vec3 top = p.add(0, 0.17, 0), bottom = p.add(0, -0.17, 0);
                    Vec3 r = right.scale(0.065);
                    CarveVisuals.quad(top, p.add(r), bottom, p.subtract(r), Settings.wave(i, 190));
                    Gizmos.line(top, bottom, 0xE0FFFFFF, 1.2f);
                }
            }
        }

        cubes.removeIf(c -> now - c.start() > 800);
        for (Cube c : cubes) {
            double age = (now - c.start()) / 1000.0;
            Vec3 p = c.pos().add(c.velocity().scale((1 - Math.exp(-4 * age)) / 4)).add(0, -0.8 * age * age, 0);
            cube(p, 0.06 * (1 - age), Settings.wave(age * 4, 255));
        }
        bolts.removeIf(b -> now - b.start() > 500);
        for (Bolt b : bolts) {
            double t = (now - b.start()) / 500.0;
            int alpha = (int) (255 * (1 - t));
            Vec3 last = b.pos();
            for (int i = 1; i <= 14; i++) {
                Vec3 p = b.pos().add((hash(i, 7) - 0.5) * 0.9, i * 0.9, (hash(i, 8) - 0.5) * 0.9);
                Gizmos.line(last, p, Settings.wave(i * 0.3, alpha / 4), 14f);
                Gizmos.line(last, p, (alpha << 24) | 0xFFFFFF, 3f);
                last = p;
            }
            CarveVisuals.glowRing(b.pos().add(0, 0.05, 0), 0.3 + t * 2.5, 0, alpha);
        }

        if (Settings.on("Bubbles")) {
            for (int i = 0; i < 45; i++) {
                Vec3 p = new Vec3(wrap(hash(i, 9) * 20 + Math.sin(time * 0.6 + i) * 0.4, pos.x, 20),
                        wrap(hash(i, 10) * 7 + time * 0.3, pos.y + 2.5, 7), wrap(hash(i, 11) * 20, pos.z, 20));
                double r = 0.06 + 0.09 * hash(i, 12);
                Vec3 last = p.add(right.scale(r));
                for (int k = 1; k <= 12; k++) {
                    double a = k * Math.PI / 6;
                    Vec3 q = p.add(right.scale(Math.cos(a) * r)).add(up.scale(Math.sin(a) * r));
                    Gizmos.line(last, q, Settings.wave(i, 170), 1.3f);
                    last = q;
                }
                dot(p.add(right.scale(-r * 0.4)).add(up.scale(r * 0.4)), right, up, r * 0.2, 0xD0FFFFFF);
            }
        }
        if (Settings.on("Heart Particles")) {
            for (int i = 0; i < 40; i++) {
                double life = (time * 0.12 + hash(i, 13)) % 1;
                Vec3 p = new Vec3(wrap(hash(i, 14) * 20, pos.x, 20), pos.y + life * 5, wrap(hash(i, 15) * 20, pos.z, 20));
                heart(p, right, up, 0.11, Settings.wave(i, (int) (220 * Math.sin(Math.PI * life))));
            }
        }

        Vec3 eye = pos.add(0, 1.6, 0);
        if (Settings.on("Constellations")) {
            for (int g = 0; g < 9; g++) {
                Vec3 last = null;
                for (int i = 0; i < 6; i++) {
                    double a = g * 0.7 + (hash(g * 10 + i, 16) - 0.5) * 0.5, e = 0.3 + (g % 3) * 0.3 + (hash(g * 10 + i, 17) - 0.5) * 0.3;
                    Vec3 p = eye.add(new Vec3(Math.cos(a) * Math.cos(e), Math.sin(e), Math.sin(a) * Math.cos(e)).scale(58));
                    if (last != null) Gizmos.line(last, p, Settings.wave(g, 110), 1.3f);
                    orb(p, right, up, 0.3, g, (int) (190 + 60 * Math.sin(time * 2 + i + g)));
                    last = p;
                }
            }
        }
        if (Settings.on("Big Moon")) {
            Vec3 c = eye.add(20, 30, 40);
            Vec3 n = c.subtract(eye).normalize();
            Vec3 x = n.cross(new Vec3(0, 1, 0)).normalize(), y = x.cross(n).normalize();
            double[] size = {9, 7, 5.6, 4.5};
            int[] color = {Settings.wave(0, 18), Settings.wave(0, 40), Settings.wave(1, 90), 0xF0FFF8E8};
            for (int k = 0; k < 4; k++) {
                for (int i = 0; i < 40; i++) {
                    double a = i * Math.PI / 20, b = a + Math.PI / 20;
                    CarveVisuals.quad(c, c.add(x.scale(Math.cos(a) * size[k])).add(y.scale(Math.sin(a) * size[k])),
                            c.add(x.scale(Math.cos(b) * size[k])).add(y.scale(Math.sin(b) * size[k])), c, color[k]);
                }
            }
        }
    }

    static void hud(Minecraft mc, GuiGraphicsExtractor g, long now) {
        int w = g.guiWidth(), h = g.guiHeight();
        if (Settings.on("Low HP Vignette")) {
            float health = mc.player.getHealth() / mc.player.getMaxHealth();
            if (health < 0.4f) {
                double strength = (1 - health / 0.4) * (0.75 + 0.25 * Math.sin(now / 180.0));
                for (int i = 0; i < 24; i++) {
                    int color = ((int) (strength * 130 * Math.pow(1 - i / 24.0, 2)) << 24) | 0xE0102A;
                    g.fill(i * 2, i * 2, w - i * 2, i * 2 + 2, color);
                    g.fill(i * 2, h - i * 2 - 2, w - i * 2, h - i * 2, color);
                    g.fill(i * 2, i * 2 + 2, i * 2 + 2, h - i * 2 - 2, color);
                    g.fill(w - i * 2 - 2, i * 2 + 2, w - i * 2, h - i * 2 - 2, color);
                }
            }
        }
        if (Settings.on("Combo Counter") && (combo > 1 || HudEditorScreen.open)) {
            String text = combo + "x Combo";
            int tw = mc.font.width(text) + 16, x = w / 2 - tw / 2, y = h / 2 + 30;
            CarveVisuals.begin(g, "Combo Counter", x, y, tw, 16);
            CarveVisuals.panel(g, x, y, tw, 16);
            g.text(mc.font, text, x + 8, y + 4, now - hitAt < 150 ? 0xFFFFFFFF : Settings.wave(0, 255), true);
            CarveVisuals.end(g);
        }
        if (Settings.on("Dynamic Island")) {
            boolean toggled = now - Settings.toggledAt < 1800;
            String text = toggled ? Settings.toggled + (Settings.on(Settings.toggled) ? "  an" : "  aus")
                    : !Lyrics.lines.isEmpty() ? mc.font.plainSubstrByWidth(Lyrics.title, 150)
                    : "Snow Visuals  |  " + mc.getFps() + " FPS";
            int tw = mc.font.width(text) + 26, x = w / 2 - tw / 2, y = 52;
            CarveVisuals.begin(g, "Dynamic Island", x, y, tw, 18);
            CarveVisuals.round(g, x, y, tw, 18, 0xF0000000);
            CarveVisuals.round(g, x + 6, y + 6, 6, 6, toggled && !Settings.on(Settings.toggled) ? 0xFFFF4A5E : Settings.wave(0, 255));
            g.text(mc.font, text, x + 17, y + 5, 0xFFFFFFFF, false);
            CarveVisuals.end(g);
        }
        if (Settings.on("Radar")) {
            int size = 70, x = w - size - 5, y = h - 190, cx = x + size / 2, cy = y + size / 2;
            CarveVisuals.begin(g, "Radar", x, y, size, size);
            CarveVisuals.panel(g, x, y, size, size);
            g.fill(cx, y + 5, cx + 1, y + size - 5, 0x40FFFFFF);
            g.fill(x + 5, cy, x + size - 5, cy + 1, 0x40FFFFFF);
            double yaw = Math.toRadians(mc.player.getYRot());
            for (var e : mc.level.entitiesForRendering()) {
                // only players you can actually see, so it is no wallhack
                if (!(e instanceof Player other) || e == mc.player || other.isInvisible() || !mc.player.hasLineOfSight(other)) continue;
                double dx = other.getX() - mc.player.getX(), dz = other.getZ() - mc.player.getZ();
                int px = cx + (int) (-dx * Math.cos(yaw) - dz * Math.sin(yaw));
                int py = cy + (int) (dx * Math.sin(yaw) - dz * Math.cos(yaw));
                if (Math.abs(px - cx) < 31 && Math.abs(py - cy) < 31) g.fill(px - 1, py - 1, px + 2, py + 2, Settings.wave(0, 255));
            }
            g.fill(cx - 1, cy - 1, cx + 2, cy + 2, 0xFFFFFFFF);
            CarveVisuals.end(g);
        }
        if (Settings.on("Totem Counter")) {
            int count = 0;
            for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) {
                ItemStack stack = mc.player.getInventory().getItem(i);
                if (stack.getItem() == Items.TOTEM_OF_UNDYING) count += stack.getCount();
            }
            if (count > 0 || HudEditorScreen.open) {
                int x = w / 2 - 120, y = h - 22;
                CarveVisuals.begin(g, "Totem Counter", x, y, 24, 20);
                CarveVisuals.panel(g, x, y, 24, 20);
                g.item(new ItemStack(Items.TOTEM_OF_UNDYING), x + 3, y + 2);
                g.text(mc.font, String.valueOf(count), x + 16, y + 11, 0xFFFFFFFF, true);
                CarveVisuals.end(g);
            }
        }
        if (Settings.on("Session Info")) {
            int x = w - 115, y = 180;
            long s = (now - SESSION) / 1000;
            String[][] rows = {{"Spielzeit", String.format("%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60)},
                    {"Treffer", String.valueOf(hits)}, {"Kills", String.valueOf(kills)}};
            CarveVisuals.begin(g, "Session Info", x, y, 110, 52);
            CarveVisuals.panel(g, x, y, 110, 52);
            g.text(mc.font, "Session", x + 6, y + 6, Settings.wave(0, 255), false);
            for (int i = 0; i < 3; i++) {
                g.text(mc.font, rows[i][0], x + 6, y + 18 + i * 11, 0xFFFFFFFF, false);
                g.text(mc.font, rows[i][1], x + 104 - mc.font.width(rows[i][1]), y + 18 + i * 11, 0xFF9A9A9A, false);
            }
            CarveVisuals.end(g);
        }
        if (Settings.on("Speed Graph")) {
            int x = 180, y = h - 45;
            CarveVisuals.begin(g, "Speed Graph", x, y, 130, 40);
            CarveVisuals.panel(g, x, y, 130, 40);
            int i = 0;
            double last = 0;
            for (double speed : speeds) {
                int bar = (int) Math.max(1, Math.min(24, speed * 2.4));
                g.fill(x + 5 + i * 2, y + 36 - bar, x + 6 + i * 2, y + 36, Settings.wave(i * 0.1, 220));
                i++;
                last = speed;
            }
            g.text(mc.font, String.format("%.1f BPS", last), x + 6, y + 4, 0xFFFFFFFF, false);
            CarveVisuals.end(g);
        }
    }
}
