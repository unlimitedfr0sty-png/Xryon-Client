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
import net.minecraft.client.gui.components.Button;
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

    static class ModMenu extends Screen {
        ModMenu() { super(Component.literal("MagnetClient Mod Menu")); }

        @Override
        protected void init() {
            int left = width / 2 - 155, top = height / 2 - 70;
            for (int i = 0; i < NAMES.length; i++) {
                int n = i;
                addRenderableWidget(Button.builder(label(NAMES[n], ON[n]), b -> {
                    ON[n] = !ON[n];
                    if (n == 6 && !ON[n]) minecraft.options.keySprint.setDown(false);
                    b.setMessage(label(NAMES[n], ON[n]));
                    save();
                }).bounds(left + (i % 2) * 160, top + (i / 2) * 24, 150, 20).build());
            }
            add("Text: " + COLOR_NAMES[color], left, top + 106, 100, () -> { color = (color + 1) % COLORS.length; save(); rebuildWidgets(); });
            add("Boxes: " + (background ? "ON" : "OFF"), left + 105, top + 106, 100, () -> { background = !background; save(); rebuildWidgets(); });
            add("Snow: " + (snow ? "ON" : "OFF"), left + 210, top + 106, 100, () -> { snow = !snow; save(); rebuildWidgets(); });
            add("Move HUD (drag and drop)", left, top + 132, 310, () -> minecraft.gui.setScreen(new HudEditor()));
        }

        private Component label(String name, boolean on) {
            return Component.literal(name + (on ? "  §aON" : "  §cOFF"));
        }

        private void add(String name, int x, int y, int w, Runnable action) {
            addRenderableWidget(Button.builder(Component.literal(name), b -> action.run()).bounds(x, y, w, 20).build());
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
            int l = width / 2 - 170, t = height / 2 - 105;
            g.fill(l, t, l + 340, t + 200, 0xF0100C1C);
            g.fill(l, t, l + 340, t + 28, 0xFF5B2DB0);
            g.fill(l, t + 28, l + 340, t + 30, 0xFFFFD700);
            g.centeredText(font, "§lMAGNETCLIENT §r§e* HAPPY 2027 *", width / 2, t + 10, 0xFFFFFFFF);
            super.extractRenderState(g, mx, my, delta);
            drawSnow(g, width, height);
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

        @Override
        protected void init() {
            add("Singleplayer", 0, () -> minecraft.gui.setScreen(new SelectWorldScreen(this)));
            add("Multiplayer", 1, () -> minecraft.gui.setScreen(new JoinMultiplayerScreen(this)));
            add("Quit Game", 2, () -> minecraft.stop());
        }

        private void add(String name, int row, Runnable action) {
            addRenderableWidget(Button.builder(Component.literal(name), b -> action.run())
                .bounds(width / 2 - 100, height / 2 - 5 + row * 26, 200, 22).build());
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
            for (int i = 0; i < 16; i++) {
                g.fill(0, i * height / 16, width, (i + 1) * height / 16, 0xFF000000 | ((6 + i * 3) << 16) | ((4 + i) << 8) | (24 + i * 6));
            }
            drawFireworks(g, width, height);
            g.pose().pushMatrix();
            g.pose().translate(width / 2f, height / 2f - 70);
            g.pose().scale(3, 3);
            g.centeredText(font, "§lMAGNET", 0, 0, 0xFFFFFFFF);
            g.pose().popMatrix();
            g.centeredText(font, "* HAPPY NEW YEAR 2027 *", width / 2, height / 2 - 35, 0xFFFFD700);
            g.fill(width / 2 - 110, height / 2 - 14, width / 2 + 110, height / 2 + 80, 0x80000000);
            super.extractRenderState(g, mx, my, delta);
            drawSnow(g, width, height);
        }
    }
}
