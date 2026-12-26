package de.carve;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.HashMap;
import java.util.Map;

public class MenuScreen extends Screen {
    private static final int W = 520, H = 310;
    private static int category;
    private static final Map<String, Float> SWITCH = new HashMap<>();
    private final long opened = System.currentTimeMillis();
    private long lastFrame = System.currentTimeMillis();

    public MenuScreen() { super(Component.literal("Snow Visuals")); }

    /** The menu is scaled as a whole: bigger on big screens, still complete on small ones. */
    private float scale() { return Math.min(1.5f, Math.min((width - 8f) / W, (height - 8f) / H)); }
    private int left() { return (int) (width / scale() - W) / 2; }
    private int top() { return (int) (height / scale() - H) / 2; }
    private int cardX(int i) { return left() + 120 + (i % 3) * 132; }
    private int cardY(int i) { return top() + 36 + (i / 3) * 30; }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void button(GuiGraphicsExtractor g, String text, int x, int y, int w, boolean hover, int color) {
        CarveVisuals.round(g, x, y, w, 20, hover ? 0xFF33333A : 0xFF222228);
        g.text(font, text, x + 9, y + 6, color, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        long now = System.currentTimeMillis();
        float step = Math.min(1, (now - lastFrame) / 70f);
        lastFrame = now;
        g.fill(0, 0, width, height, 0x70000000);
        for (int i = 0; i < 90; i++) {
            int x = (int) ((i * 97 % 101) / 101.0 * width + Math.sin(now / 900.0 + i) * 6);
            int y = (int) ((now / (25.0 + i % 5 * 8) + i * 53) % height);
            int s = 1 + i % 3 / 2;
            g.fill(x, y, x + s, y + s, 0xA0FFFFFF);
        }
        float scale = scale();
        double mx = mouseX / scale, my = mouseY / scale;
        g.pose().pushMatrix();
        g.pose().scale(scale);
        int x = left(), y = top();
        // opening animation
        g.pose().translate(0f, (float) (24 * Math.pow(1 - Math.min(1, (now - opened) / 220.0), 3)));
        CarveVisuals.round(g, x - 2, y - 2, W + 4, H + 4, Settings.wave(0, 90));
        CarveVisuals.round(g, x, y, W, H, 0xF4101014);
        CarveVisuals.round(g, x + 5, y + 5, 108, H - 10, 0xFF18181D);
        g.text(font, "Snow Visuals", x + 16, y + 16, Settings.wave(0, 255), true);
        for (int c = 0; c < Settings.CATEGORIES.length; c++) {
            int by = y + 34 + c * 23;
            boolean hover = inside(mx, my, x + 10, by, 98, 20);
            if (c == category || hover) CarveVisuals.round(g, x + 10, by, 98, 20, c == category ? 0xFF30303A : 0xFF24242A);
            if (c == category) CarveVisuals.round(g, x + 13, by + 5, 3, 10, Settings.wave(0, 255));
            g.text(font, Settings.CATEGORIES[c], x + 21, by + 6, c == category ? 0xFFFFFFFF : 0xFF9A9A9A, false);
        }
        String[] side = {"Look: Sunset", "Look: Nacht", "HUD Editor", "Sky Lyrics", "Colors"};
        for (int i = 0; i < side.length; i++) {
            int by = y + H - 126 + i * 23;
            button(g, side[i], x + 10, by, 98, inside(mx, my, x + 10, by, 98, 20), i == 4 ? Settings.wave(0, 255) : 0xFFFFFFFF);
        }
        g.text(font, Settings.CATEGORIES[category], x + 120, y + 16, 0xFFFFFFFF, false);
        String help = "Rechtsklick: Einstellungen";
        g.text(font, help, x + W - 10 - font.width(help), y + 16, 0xFF6A6A6A, false);
        String[] modules = Settings.MODULES[category];
        for (int i = 0; i < modules.length; i++) {
            int cx = cardX(i), cy = cardY(i);
            boolean on = Settings.on(modules[i]), hover = inside(mx, my, cx, cy, 128, 26);
            float before = SWITCH.getOrDefault(modules[i], on ? 1f : 0f);
            float anim = before + ((on ? 1 : 0) - before) * step;
            SWITCH.put(modules[i], anim);
            CarveVisuals.round(g, cx, cy, 128, 26, hover ? 0xFF2A2A32 : 0xFF1C1C22);
            if (on) CarveVisuals.round(g, cx + 2, cy + 6, 3, 14, Settings.wave(i * 0.4, 255));
            g.text(font, font.plainSubstrByWidth(modules[i], 88), cx + 9, cy + 9, on ? 0xFFFFFFFF : 0xFF8A8A8A, false);
            int sx = cx + 102, sy = cy + 8;
            if (Settings.OPTIONS.containsKey(modules[i])) g.fill(sx - 4, sy + 4, sx - 2, sy + 6, 0xFFB0B0B0);
            CarveVisuals.round(g, sx, sy, 20, 10, on ? Settings.wave(i * 0.4, 255) : 0xFF3A3A42);
            CarveVisuals.round(g, sx + 1 + Math.round(anim * 10), sy + 1, 8, 8, on ? 0xFFFFFFFF : 0xFFB0B0B0);
        }
        g.pose().popMatrix();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x() / scale(), my = event.y() / scale();
        int x = left(), y = top();
        for (int i = 0; i < Settings.MODULES[category].length; i++) {
            String module = Settings.MODULES[category][i];
            if (!inside(mx, my, cardX(i), cardY(i), 128, 26)) continue;
            if (event.button() == 0) Settings.toggle(module);
            else if (event.button() == 1 && Settings.OPTIONS.containsKey(module)) minecraft.gui.setScreen(new OptionsScreen(module));
            return true;
        }
        if (event.button() == 0) {
            for (int c = 0; c < Settings.CATEGORIES.length; c++) {
                if (inside(mx, my, x + 10, y + 34 + c * 23, 98, 20)) {
                    category = c;
                    return true;
                }
            }
            for (int i = 0; i < 5; i++) {
                if (!inside(mx, my, x + 10, y + H - 126 + i * 23, 98, 20)) continue;
                if (i < 2) Settings.preset(i);
                else minecraft.gui.setScreen(i == 2 ? new HudEditorScreen() : i == 3 ? new LyricsScreen() : new ColorScreen());
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
