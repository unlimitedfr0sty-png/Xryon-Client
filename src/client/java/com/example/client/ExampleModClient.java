package com.example.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Properties;

public class ExampleModClient implements ClientModInitializer {
    static final String[] NAMES = {"FPS", "Coordinates", "Direction", "Clock", "Keystrokes", "CPS", "Toggle Sprint"};
    static final boolean[] ON = {true, true, false, true, true, true, false};
    static final int[] X = {5, 5, 5, 5, 5, 5, 5};
    static final int[] Y = {5, 19, 33, 47, 70, 150, 164};
    static final String[] COLOR_NAMES = {"White", "Gold", "Aqua", "Pink", "Green"};
    static final int[] COLORS = {0xFFFFFFFF, 0xFFFFD700, 0xFF55FFFF, 0xFFFF77DD, 0xFF55FF77};
    static int color = 1;
    static boolean background = true, snow = true;
    static final ArrayDeque<Long> CLICKS = new ArrayDeque<>();
    static boolean wasAttacking;

    @Override
    public void onInitializeClient() {
        load();
        KeyMapping key = KeyMappingHelper.registerKeyMapping(new KeyMapping(
            "Open MagnetClient Menu", InputConstants.Type.KEYBOARD, InputConstants.KEY_RSHIFT,
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath("myclient", "main"))));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.gui.screen() instanceof TitleScreen) mc.gui.setScreen(new MainMenu());
            while (key.consumeClick()) mc.gui.setScreen(new ModMenu());
            if (ON[6] && mc.player != null) mc.options.keySprint.setDown(true);
            boolean attacking = mc.options.keyAttack.isDown();
            if (attacking && !wasAttacking) CLICKS.add(System.currentTimeMillis());
            wasAttacking = attacking;
            while (!CLICKS.isEmpty() && System.currentTimeMillis() - CLICKS.peek() > 1000) CLICKS.poll();
        });

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("myclient", "hud"), (g, delta) -> drawHud(g));
    }

    static int widthOf(int i) { return i == 4 ? 64 : 110; }
    static int heightOf(int i) { return i == 4 ? 74 : 12; }

    static void drawHud(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        String[] text = {
            "FPS: " + mc.getFps(),
            "XYZ: " + mc.player.getBlockX() + " " + mc.player.getBlockY() + " " + mc.player.getBlockZ(),
            "Facing: " + mc.player.getDirection().getName(),
            "Time: " + java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")),
            "", "CPS: " + CLICKS.size(), "Sprint: Toggled"
        };
        for (int i = 0; i < NAMES.length; i++) {
            if (!ON[i]) continue;
            if (i == 4) { drawKeys(g, mc, X[i], Y[i]); continue; }
            if (background) g.fill(X[i] - 2, Y[i] - 2, X[i] + mc.font.width(text[i]) + 2, Y[i] + 10, 0x90000000);
            g.text(mc.font, text[i], X[i], Y[i], COLORS[color], true);
        }
    }

    static void drawKeys(GuiGraphicsExtractor g, Minecraft mc, int x, int y) {
        key(g, mc, "W", x + 22, y, 20, mc.options.keyUp.isDown());
        key(g, mc, "A", x, y + 22, 20, mc.options.keyLeft.isDown());
        key(g, mc, "S", x + 22, y + 22, 20, mc.options.keyDown.isDown());
        key(g, mc, "D", x + 44, y + 22, 20, mc.options.keyRight.isDown());
        key(g, mc, "LMB", x, y + 44, 31, mc.options.keyAttack.isDown());
        key(g, mc, "RMB", x + 33, y + 44, 31, mc.options.keyUse.isDown());
        g.fill(x, y + 66, x + 64, y + 74, mc.options.keyJump.isDown() ? 0xD0FFFFFF : 0x90000000);
        g.fill(x + 20, y + 69, x + 44, y + 71, COLORS[color]);
    }

    static void key(GuiGraphicsExtractor g, Minecraft mc, String name, int x, int y, int w, boolean down) {
        g.fill(x, y, x + w, y + 20, down ? 0xD0FFFFFF : 0x90000000);
        g.centeredText(mc.font, name, x + w / 2, y + 6, down ? 0xFF000000 : COLORS[color]);
    }

    static void drawSnow(GuiGraphicsExtractor g, int width, int height) {
        if (!snow) return;
        long t = System.currentTimeMillis() / 30;
        for (int i = 0; i < 90; i++) {
            int x = (int) ((i * 97L + (long) (Math.sin((t + i * 20) / 30.0) * 8)) % width);
            int y = (int) ((i * 53L + t * (1 + i % 3) / 2) % height);
            g.fill(x, y, x + 1 + i % 2, y + 1 + i % 2, 0xCCFFFFFF);
        }
    }

    static void drawFireworks(GuiGraphicsExtractor g, int width, int height) {
        long now = System.currentTimeMillis();
        for (int f = 0; f < 4; f++) {
            long time = now + f * 450;
            int round = (int) (time / 1800);
            double p = (time % 1800) / 1800.0;
            int cx = width / 8 + (f % 2) * width * 3 / 4 + (round * 37 % 41) - 20;
            int cy = height / 5 + (f / 2) * height / 3 + (round * 23 % 31) - 15;
            int c = (((int) (255 * (1 - p))) << 24) | (COLORS[1 + (round + f) % 4] & 0xFFFFFF);
            for (int s = 0; s < 20; s++) {
                double a = s * Math.PI / 10;
                int x = cx + (int) (Math.cos(a) * p * 45);
                int y = cy + (int) (Math.sin(a) * p * 45 + p * p * 15);
                g.fill(x, y, x + 2, y + 2, c);
            }
        }
    }

    static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("magnetclient.properties"); }

    static void save() {
        Properties p = new Properties();
        for (int i = 0; i < NAMES.length; i++) p.setProperty("mod" + i, ON[i] + "," + X[i] + "," + Y[i]);
        p.setProperty("style", color + "," + background + "," + snow);
        try (var out = Files.newOutputStream(file())) { p.store(out, "MagnetClient"); }
        catch (Exception e) { System.err.println("MagnetClient could not save: " + e); }
    }

    static void load() {
        if (!Files.exists(file())) return;
        Properties p = new Properties();
        try (var in = Files.newInputStream(file())) {
            p.load(in);
            for (int i = 0; i < NAMES.length; i++) {
                String[] v = p.getProperty("mod" + i, ON[i] + "," + X[i] + "," + Y[i]).split(",");
                ON[i] = Boolean.parseBoolean(v[0]);
                X[i] = Integer.parseInt(v[1]);
                Y[i] = Integer.parseInt(v[2]);
            }
            String[] s = p.getProperty("style", "1,true,true").split(",");
            color = Integer.parseInt(s[0]) % COLORS.length;
            background = Boolean.parseBoolean(s[1]);
            snow = Boolean.parseBoolean(s[2]);
        } catch (Exception e) { System.err.println("MagnetClient could not load: " + e); }
    }

    static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    static void big(GuiGraphicsExtractor g, String text, int x, int y, float size, int c) {
        g.pose().pushMatrix();
        g.pose().translate((float) x, (float) y);
        g.pose().scale(size, size);
        g.centeredText(Minecraft.getInstance().font, text, 0, 0, c);
        g.pose().popMatrix();
    }

    static class ModMenu extends Screen {
        static final String[] CARDS = {"FPS", "Coordinates", "Direction", "Clock", "Keystrokes", "CPS", "Sprint", "Text Boxes", "Snow"};
        static final String[] ICONS = {"FPS", "XYZ", "N", "12:00", "WASD", "CPS", ">>", "[ ]", "*"};
        static final String[] SIDE = {"MODS", "HUD", "COLOR"};

        ModMenu() { super(Component.literal("Mod Menu")); }

        private boolean on(int i) { return i < 7 ? ON[i] : i == 7 ? background : snow; }

        @Override
        public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
            int l = width / 2 - 160, t = height / 2 - 105;
            if (in(e.x(), e.y(), l, t + 66, 40, 22)) minecraft.gui.setScreen(new HudEditor());
            if (in(e.x(), e.y(), l, t + 92, 40, 22)) { color = (color + 1) % COLORS.length; save(); }
            for (int i = 0; i < CARDS.length; i++) {
                if (!in(e.x(), e.y(), l + 50 + (i % 3) * 89, t + 36 + (i / 3) * 57, 84, 52)) continue;
                if (i < 7) ON[i] = !ON[i];
                else if (i == 7) background = !background;
                else snow = !snow;
                if (i == 6 && !ON[6]) minecraft.options.keySprint.setDown(false);
                save();
                return true;
            }
            return super.mouseClicked(e, doubleClick);
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
            int l = width / 2 - 160, t = height / 2 - 105;
            g.fill(l, t, l + 320, t + 210, 0xF0141416);
            g.fill(l, t, l + 42, t + 210, 0xFF0C0C0E);
            big(g, "§lM", l + 21, t + 10, 2, 0xFFFFFFFF);
            for (int i = 0; i < SIDE.length; i++) {
                int y = t + 40 + i * 26;
                if (i == 0 || in(mx, my, l, y, 40, 22)) g.fill(l + 3, y, l + 39, y + 22, 0xFFC8323C);
                g.centeredText(font, SIDE[i], l + 21, y + 7, 0xFFFFFFFF);
            }
            g.fill(l + 50, t + 8, l + 130, t + 28, 0xFFC8323C);
            g.centeredText(font, "§lMod Menu", l + 90, t + 14, 0xFFFFFFFF);
            g.text(font, "Color: " + COLOR_NAMES[color], l + 220, t + 14, COLORS[color], true);
            for (int i = 0; i < CARDS.length; i++) {
                int x = l + 50 + (i % 3) * 89, y = t + 36 + (i / 3) * 57;
                g.fill(x, y, x + 84, y + 52, in(mx, my, x, y, 84, 52) ? 0xFF33333A : 0xFF222226);
                big(g, ICONS[i], x + 42, y + 7, 1.5f, 0xFFDDDDDD);
                g.text(font, CARDS[i], x + 4, y + 39, 0xFFFFFFFF, false);
                int sx = x + 64;
                g.fill(sx, y + 26, sx + 16, y + 34, on(i) ? 0xFFE0404A : 0xFF55555C);
                int knob = on(i) ? sx + 9 : sx + 1;
                g.fill(knob, y + 27, knob + 6, y + 33, 0xFFFFFFFF);
            }
        }
    }

    static class HudEditor extends Screen {
        private int dragging = -1, offsetX, offsetY;

        HudEditor() { super(Component.literal("HUD Editor")); }

        @Override
        public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
            for (int i = NAMES.length - 1; i >= 0; i--) {
                if (ON[i] && e.x() >= X[i] && e.x() <= X[i] + widthOf(i) && e.y() >= Y[i] && e.y() <= Y[i] + heightOf(i)) {
                    dragging = i;
                    offsetX = (int) e.x() - X[i];
                    offsetY = (int) e.y() - Y[i];
                    return true;
                }
            }
            return super.mouseClicked(e, doubleClick);
        }

        @Override
        public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
            if (dragging < 0) return false;
            X[dragging] = Math.max(0, Math.min(width - widthOf(dragging), (int) e.x() - offsetX));
            Y[dragging] = Math.max(0, Math.min(height - heightOf(dragging), (int) e.y() - offsetY));
            return true;
        }

        @Override
        public boolean mouseReleased(MouseButtonEvent e) {
            dragging = -1;
            save();
            return true;
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
            g.centeredText(font, "Drag your HUD boxes. Press Esc when done.", width / 2, height / 2, 0xFFFFD700);
            for (int i = 0; i < NAMES.length; i++) {
                if (ON[i]) g.fill(X[i] - 2, Y[i] - 2, X[i] + widthOf(i), Y[i] + heightOf(i), 0x508246E6);
            }
            drawHud(g);
        }
    }

    static class MainMenu extends Screen {
        MainMenu() { super(Component.literal("MagnetClient")); }

        private void button(GuiGraphicsExtractor g, String name, int y, int c, int mx, int my) {
            int x = width / 2 - 65;
            g.fill(x, y, x + 130, y + 22, in(mx, my, x, y, 130, 22) ? 0xFF5A2D6E : c);
            g.centeredText(font, name, width / 2, y + 7, 0xFFFFFFFF);
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
            int x = width / 2 - 65, t = height / 2 - 25;
            if (in(e.x(), e.y(), x, t, 130, 22)) minecraft.gui.setScreen(new SelectWorldScreen(this));
            else if (in(e.x(), e.y(), x, t + 27, 130, 22)) minecraft.gui.setScreen(new JoinMultiplayerScreen(this));
            else if (in(e.x(), e.y(), x, t + 54, 130, 22)) minecraft.gui.setScreen(new ModMenu());
            else if (in(e.x(), e.y(), x, height - 40, 130, 22)) minecraft.stop();
            else return super.mouseClicked(e, doubleClick);
            return true;
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
            g.fill(0, 0, width, height, 0xFF121214);
            drawSnow(g, width, height);
            String user = minecraft.getUser().getName();
            g.fill(width - font.width(user) - 20, 8, width - 8, 26, 0xFF1E1E22);
            g.text(font, user, width - font.width(user) - 14, 13, 0xFFFFFFFF, false);
            big(g, "§lM", width / 2, height / 2 - 88, 4, 0xFFFFFFFF);
            g.centeredText(font, "§lMAGNET §rCLIENT", width / 2, height / 2 - 45, 0xFFFFFFFF);
            int t = height / 2 - 25;
            button(g, "Singleplayer", t, 0xFF1E1E22, mx, my);
            button(g, "Multiplayer", t + 27, 0xFF1E1E22, mx, my);
            button(g, "Mod Menu", t + 54, 0xFFB030C0, mx, my);
            button(g, "§dQUIT GAME", height - 40, 0xFF2A1430, mx, my);
            g.text(font, "Happy New Year 2027", 6, height - 14, 0xFFFFD700, false);
        }
    }
}
