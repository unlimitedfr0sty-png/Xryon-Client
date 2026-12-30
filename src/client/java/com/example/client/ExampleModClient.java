package com.example.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

public class ExampleModClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        HudElementRegistry.addLast(
            Identifier.fromNamespaceAndPath("myclient", "fps"),
            graphics -> {
                Minecraft mc = Minecraft.getInstance();
                graphics.text(mc.font, "Xryon Client | FPS: " + mc.getFps(), 5, 5, 0xFFFFFFFF, true);
            }
        );
    }
}
