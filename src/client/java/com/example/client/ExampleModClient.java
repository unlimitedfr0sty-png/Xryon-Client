package com.example.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class ExampleModClient implements ClientModInitializer {
    static final String[] NAMES = {"FPS", "Coordinates", "Direction", "Clock", "Toggle Sprint"};
    static final boolean[] ON = {true, true, false, false, false};

    @Override
    public void onInitializeClient() {
        KeyMapping key = KeyMappingHelper.registerKeyMapping(new KeyMapping(
            "Open MagnetClient Menu", InputConstants.Type.KEYBOARD, InputConstants.KEY_RSHIFT,
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath("myclient", "main"))));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.gui.screen() instanceof TitleScreen) mc.gui.setScreen(new MainMenu());
            while (key.consumeClick()) mc.gui.setScreen(new ModMenu());
            if (ON[4] && mc.player != null) mc.options.keySprint.setDown(true);
        });

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("myclient", "hud"), g -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;
            String[] text = {
                "FPS: " + mc.getFps(),
                "XYZ: " + mc.player.getBlockX() + " " + mc.player.getBlockY() + " " + mc.player.getBlockZ(),
                "Facing: " + mc.player.getDirection().getName(),
                java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
            };
            int y = 5;
            for (int i = 0; i < text.length; i++) {
                if (!ON[i]) continue;
                g.text(mc.font, text[i], 5, y, 0xFFFFFFFF, true);
                y += 12;
            }
        });
    }

    static class ModMenu extends Screen {
        ModMenu() { super(Component.literal("MagnetClient Mod Menu")); }

        @Override
        protected void init() {
            for (int i = 0; i < NAMES.length; i++) {
                int n = i;
                addRenderableWidget(Button.builder(label(n), b -> {
                    ON[n] = !ON[n];
                    if (n == 4 && !ON[n]) minecraft.options.keySprint.setDown(false);
                    b.setMessage(label(n));
                }).bounds(width / 2 - 155 + (i % 2) * 160, height / 2 - 40 + (i / 2) * 30, 150, 24).build());
            }
        }

        private Component label(int n) {
            return Component.literal(NAMES[n] + (ON[n] ? "  §aON" : "  §cOFF"));
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
            g.fill(width / 2 - 170, height / 2 - 75, width / 2 + 170, height / 2 + 60, 0xE0141018);
            g.fill(width / 2 - 170, height / 2 - 75, width / 2 + 170, height / 2 - 52, 0xFF8246E6);
            g.centeredText(font, "MAGNETCLIENT MOD MENU", width / 2, height / 2 - 68, 0xFFFFFFFF);
            super.extractRenderState(g, mx, my, delta);
        }
    }

    static class MainMenu extends Screen {
        MainMenu() { super(Component.literal("MagnetClient")); }

        @Override
        protected void init() {
            add("Singleplayer", 0, () -> minecraft.gui.setScreen(new SelectWorldScreen(this)));
            add("Multiplayer", 1, () -> minecraft.gui.setScreen(new JoinMultiplayerScreen(this)));
            add("Options", 2, () -> minecraft.gui.setScreen(new OptionsScreen(this, minecraft.options, false)));
            add("Quit Game", 3, () -> minecraft.stop());
        }

        private void add(String name, int row, Runnable action) {
            addRenderableWidget(Button.builder(Component.literal(name), b -> action.run())
                .bounds(width / 2 - 90, height / 2 - 30 + row * 28, 180, 22).build());
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
            g.fill(0, 0, width, height, 0xB0000000);
            g.centeredText(font, "MAGNETCLIENT", width / 2, height / 2 - 60, 0xFFB98CFF);
            super.extractRenderState(g, mx, my, delta);
        }
    }
}
