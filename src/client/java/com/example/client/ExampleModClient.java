package com.example.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Properties;

public class ExampleModClient implements ClientModInitializer {
    static final String[] NAMES = {"FPS", "Coordinates", "Direction", "Clock", "Keystrokes", "CPS", "Sprint",
        "Date", "Speed", "Health", "Food", "Saturation", "Armor", "XP Level", "Held Item", "Durability",
        "Ping", "Server IP", "Memory", "World Day", "Play Time", "Yaw Pitch", "Air", "Players", "Sneak", "Boss Bar", "Armor HUD", "Crosshair",
        "Halo", "Wings", "Trail", "Aura",
        "Crown", "Party Hat", "Horns", "Boots", "Cape", "Hearts",
        "Santa Pet", "Robot Pet", "Dragon Wings", "Rainbow Cape"};
    static final String[] EXTRAS = {"Text Boxes", "Snow", "VSync", "Shadows", "Bobbing", "Full Bright"};
    static final int N = NAMES.length;
    static final boolean[] ON = new boolean[N];
    static final int[] X = new int[N], Y = new int[N];
    static final float[] SIZE = new float[N];
    static final long START = System.currentTimeMillis();
    static {
        for (int i = 0; i < N; i++) {
            X[i] = i < 7 ? 5 : i < 16 ? 120 : 250;
            Y[i] = i < 7 ? 5 + i * 14 : i < 16 ? 5 + (i - 7) * 14 : 5 + (i - 16) * 14;
            SIZE[i] = 1;
        }
        ON[0] = ON[1] = ON[3] = ON[4] = ON[5] = ON[25] = true;
        X[25] = -1; Y[25] = 2;
        X[26] = 5; Y[26] = 150;
        X[27] = -100; Y[27] = -100;
        for (int i = 28; i < N; i++) { X[i] = -100; Y[i] = -100; }
        Y[4] = 70;
    }
    static final String[] COLOR_NAMES = {"White", "Gold", "Aqua", "Pink", "Green"};
    static final int[] COLORS = {0xFFFFFFFF, 0xFFFFD700, 0xFF55FFFF, 0xFFFF77DD, 0xFF55FF77};
    static int color = 1;
    static boolean background = true, snow = true;
    static final String[] STYLES = {"Cross", "Dot", "Box", "T-Shape"};
    static int crossStyle = 0, crossLength = 5, crossGap = 2, crossThick = 1, crossColor = 4;
    static final ArrayDeque<Long> CLICKS = new ArrayDeque<>();
    static boolean wasAttacking;

    @Override
    public void onInitializeClient() {
        load();
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof AvatarRenderer<?> avatar) helper.register(new CosmeticLayer(avatar));
        });
        KeyMapping key = KeyMappingHelper.registerKeyMapping(new KeyMapping(
            "Open MagnetClient Menu", InputConstants.Type.KEYBOARD, InputConstants.KEY_RSHIFT,
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath("myclient", "main"))));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.gui.screen() instanceof TitleScreen) mc.gui.setScreen(new MainMenu());
            while (key.consumeClick()) mc.gui.setScreen(new ModMenu());
            if (ON[6] && mc.player != null) mc.options.keySprint.setDown(true);
            if (ON[24] && mc.player != null) mc.options.keyShift.setDown(true);
            cosmetics(mc);
            boolean attacking = mc.options.keyAttack.isDown();
            if (attacking && !wasAttacking) CLICKS.add(System.currentTimeMillis());
            wasAttacking = attacking;
            while (!CLICKS.isEmpty() && System.currentTimeMillis() - CLICKS.peek() > 1000) CLICKS.poll();
        });

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("myclient", "hud"), (g, delta) -> drawHud(g));

        HudElementRegistry.replaceElement(VanillaHudElements.BOSS_BAR, original -> (g, delta) -> {
            if (X[25] < 0) X[25] = g.guiWidth() / 2 - 91;
            if (!ON[25]) return;
            g.pose().pushMatrix();
            g.pose().translate((float) X[25], (float) Y[25]);
            g.pose().scale(SIZE[25], SIZE[25]);
            g.pose().translate(91 - g.guiWidth() / 2f, -2f);
            original.extractRenderState(g, delta);
            g.pose().popMatrix();
        });

        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, original -> (g, delta) -> {
            if (!ON[27]) original.extractRenderState(g, delta);
            else if (Minecraft.getInstance().options.getCameraType().isFirstPerson()) drawCrosshair(g, g.guiWidth() / 2, g.guiHeight() / 2);
        });
    }

    static int ticks;

    static void cosmetics(Minecraft mc) {
        var p = mc.player;
        if (p == null || mc.level == null || mc.isPaused()) return;
        ticks++;
        double x = p.getX(), y = p.getY(), z = p.getZ();
        if (ON[30] && Math.hypot(x - p.xo, z - p.zo) > 0.05) spark(mc, ParticleTypes.FLAME, x, y + 0.1, z);
        if (ON[31] && !mc.options.getCameraType().isFirstPerson() && ticks % 2 == 0) {
            double a = ticks * 0.2;
            spark(mc, ParticleTypes.ELECTRIC_SPARK, x + Math.cos(a) * 0.8, y + 1 + Math.sin(a * 0.7) * 0.8, z + Math.sin(a) * 0.8);
        }
        if (ON[37] && ticks % 20 == 0) spark(mc, ParticleTypes.HEART, x, y + 2.3, z);
    }

    static void spark(Minecraft mc, ParticleOptions type, double x, double y, double z) {
        mc.level.addParticle(type, x, y, z, 0, 0, 0);
    }

    // Each box is {x, y, z, width, height, depth} in pixels
    static ModelPart boxes(float[]... list) {
        CubeListBuilder cubes = CubeListBuilder.create().texOffs(0, 0);
        for (float[] b : list) cubes.addBox(b[0], b[1], b[2], b[3], b[4], b[5]);
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("main", cubes, PartPose.ZERO);
        return LayerDefinition.create(mesh, 16, 16).bakeRoot();
    }

    static float[] box(float x, float y, float z, float w, float h, float d) {
        return new float[] {x, y, z, w, h, d};
    }

    static class CosmeticLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
        private final ModelPart halo = boxes(box(-4, -13, -4, 8, 1, 1), box(-4, -13, 3, 8, 1, 1), box(-4, -13, -3, 1, 1, 6), box(3, -13, -3, 1, 1, 6));
        private final ModelPart crown = boxes(box(-4.5f, -10, -4.5f, 9, 2, 1), box(-4.5f, -10, 3.5f, 9, 2, 1), box(-4.5f, -10, -3.5f, 1, 2, 7), box(3.5f, -10, -3.5f, 1, 2, 7),
            box(-4.5f, -12, -4.5f, 1, 2, 1), box(3.5f, -12, -4.5f, 1, 2, 1), box(-4.5f, -12, 3.5f, 1, 2, 1), box(3.5f, -12, 3.5f, 1, 2, 1), box(-0.5f, -12, -4.5f, 1, 2, 1));
        private final ModelPart hat = boxes(box(-4, -10, -4, 8, 2, 8), box(-3, -12, -3, 6, 2, 6), box(-2, -14, -2, 4, 2, 4), box(-1, -16, -1, 2, 2, 2));
        private final ModelPart pom = boxes(box(-1.5f, -18, -1.5f, 3, 2, 3));
        private final ModelPart horns = boxes(box(-6, -8, -1, 2, 2, 2), box(-7, -11, -1, 2, 3, 2), box(4, -8, -1, 2, 2, 2), box(5, -11, -1, 2, 3, 2));
        private final ModelPart boot = boxes(box(-2.5f, 8, -2.5f, 5, 4.5f, 5));
        private final ModelPart leftWing = boxes(box(0, -1, 0, 4, 10, 1), box(4, -4, 0, 4, 11, 1), box(8, -6, 0, 4, 9, 1), box(12, -6, 0, 3, 5, 1));
        private final ModelPart rightWing = boxes(box(-4, -1, 0, 4, 10, 1), box(-8, -4, 0, 4, 11, 1), box(-12, -6, 0, 4, 9, 1), box(-15, -6, 0, 3, 5, 1));

        private final ModelPart santaRed = boxes(box(-2.5f, -8, -2.5f, 5, 2, 5), box(-1.5f, -10, -1.5f, 3, 2, 3), box(-2, -1, -1.5f, 4, 4, 3));
        private final ModelPart santaWhite = boxes(box(-0.5f, -11, -0.5f, 1, 1, 1), box(-2.5f, -3, -3, 5, 3, 1), box(-3, -6.5f, -3, 6, 1, 6));
        private final ModelPart santaSkin = boxes(box(-2, -6, -2, 4, 5, 4));
        private final ModelPart santaDark = boxes(box(-2, 3, -1, 1.5f, 2, 2), box(0.5f, 3, -1, 1.5f, 2, 2), box(-1.5f, -5, -2.2f, 1, 1, 1), box(0.5f, -5, -2.2f, 1, 1, 1));
        private final ModelPart botWhite = boxes(box(-3, -7, -3, 6, 6, 6), box(-2, -1, -1.5f, 4, 4, 3), box(-3.5f, 0, -1, 1.5f, 3, 2), box(2, 0, -1, 1.5f, 3, 2));
        private final ModelPart botDark = boxes(box(-2.5f, -6, -3.2f, 5, 4, 1), box(-1.5f, 3, -1, 1, 2, 2), box(0.5f, 3, -1, 1, 2, 2));
        private final ModelPart botEyes = boxes(box(-1.8f, -5, -3.4f, 1.2f, 1.2f, 1), box(0.6f, -5, -3.4f, 1.2f, 1.2f, 1));
        private final ModelPart[] wingParts = wingStrips();
        private static final Identifier WING = Identifier.fromNamespaceAndPath("modid", "wing.png");

        // 4 strips for each side, so the wing can bend in a wave
        private static ModelPart[] wingStrips() {
            ModelPart[] parts = new ModelPart[8];
            for (int i = 0; i < parts.length; i++) {
                MeshDefinition mesh = new MeshDefinition();
                mesh.getRoot().addOrReplaceChild("main", CubeListBuilder.create().texOffs((i % 4) * 16, 0).addBox(0, -10, 0, 8, 24, 0), PartPose.ZERO);
                parts[i] = LayerDefinition.create(mesh, 64, 32).bakeRoot();
            }
            return parts;
        }

        private void dragonWings(PoseStack pose, SubmitNodeCollector c, int light) {
            double time = System.currentTimeMillis() / 220.0;
            for (int side = 0; side < 2; side++) {
                float x = side == 0 ? 1 : -1, z = 2.6f, y = 2;
                for (int k = 0; k < 4; k++) {
                    float bend = 0.55f + (float) Math.sin(time) * 0.3f + (float) Math.sin(time - k * 1.1) * 0.12f * k;
                    float angle = side == 0 ? -bend : (float) Math.PI + bend;
                    ModelPart part = wingParts[side * 4 + k];
                    part.setPos(x, y, z);
                    part.yRot = angle;
                    part.xScale = 0.8f;
                    part.yScale = 0.8f;
                    c.submitModelPart(part, pose, RenderTypes.entityCutout(WING), light, OverlayTexture.NO_OVERLAY, null);
                    x += (float) Math.cos(angle) * 6.4f;
                    z -= (float) Math.sin(angle) * 6.4f;
                    y += (float) Math.sin(time - k * 1.1) * 0.5f;
                }
            }
        }

        private final ModelPart[] strips = new ModelPart[6];
        private static final String[] RAINBOW = {"red_wool", "orange_wool", "yellow_wool", "lime_wool", "light_blue_wool", "purple_wool"};

        private void extras(PoseStack pose, SubmitNodeCollector c, int light) {
            double time = System.currentTimeMillis() / 300.0;
            if (ON[38]) {
                for (ModelPart part : new ModelPart[] {santaRed, santaWhite, santaSkin, santaDark}) {
                    part.setPos(15, -4 + (float) Math.sin(time) * 2, 3);
                    part.yRot = (float) Math.sin(time * 0.5) * 0.4f;
                }
                draw(santaRed, "red_wool", pose, c, light);
                draw(santaWhite, "white_wool", pose, c, light);
                draw(santaSkin, "birch_planks", pose, c, light);
                draw(santaDark, "black_wool", pose, c, light);
            }
            if (ON[39]) {
                for (ModelPart part : new ModelPart[] {botWhite, botDark, botEyes}) {
                    part.setPos(-15, -4 + (float) Math.cos(time) * 2, 3);
                    part.yRot = (float) Math.cos(time * 0.5) * 0.4f;
                }
                draw(botWhite, "quartz_block_side", pose, c, light);
                draw(botDark, "black_wool", pose, c, light);
                draw(botEyes, "glowstone", pose, c, 15728880);
            }
        }

        CosmeticLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) { super(parent);
            for (int i = 0; i < strips.length; i++) strips[i] = boxes(box(-5, 0, 0, 10, 2.6f, 0.8f));
        }

        private void draw(ModelPart part, String block, PoseStack pose, SubmitNodeCollector collector, int light) {
            collector.submitModelPart(part, pose, RenderTypes.entityCutout(Identifier.withDefaultNamespace("textures/block/" + block + ".png")),
                light, OverlayTexture.NO_OVERLAY, null);
        }

        private void on(ModelPart body, PoseStack pose, Runnable action) {
            pose.pushPose();
            body.translateAndRotate(pose);
            action.run();
            pose.popPose();
        }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector c, int light, AvatarRenderState state, float yRot, float xRot) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || state.id != mc.player.getId() || state.isInvisible) return;
            PlayerModel model = getParentModel();
            on(model.head, pose, () -> {
                if (ON[28]) draw(halo, "glowstone", pose, c, 15728880);
                if (ON[32]) draw(crown, "gold_block", pose, c, light);
                if (ON[33]) {
                    draw(hat, "red_wool", pose, c, light);
                    draw(pom, "white_wool", pose, c, light);
                }
                if (ON[35]) draw(horns, "redstone_block", pose, c, light);
            });
            on(model.body, pose, () -> {
                if (ON[29]) {
                    float flap = 0.5f + (float) Math.sin(System.currentTimeMillis() / 250.0) * 0.25f;
                    leftWing.setPos(1, 2, 2.5f);
                    rightWing.setPos(-1, 2, 2.5f);
                    leftWing.yRot = -flap;
                    rightWing.yRot = flap;
                    draw(leftWing, "quartz_block_side", pose, c, light);
                    draw(rightWing, "quartz_block_side", pose, c, light);
                }
                if (ON[36] || ON[41]) {
                    double time = System.currentTimeMillis() / 200.0;
                    for (int i = 0; i < strips.length; i++) {
                        strips[i].setPos(0, i * 2.5f, 2.6f + i * 0.5f + (float) Math.sin(time - i * 0.8) * i * 0.35f);
                        String color = ON[41] ? RAINBOW[(i + (int) (time / 2)) % RAINBOW.length] : "purple_wool";
                        draw(strips[i], color, pose, c, light);
                    }
                }
                if (ON[40]) dragonWings(pose, c, light);
            });
            extras(pose, c, light);
            if (ON[34]) {
                on(model.rightLeg, pose, () -> draw(boot, "diamond_block", pose, c, light));
                on(model.leftLeg, pose, () -> draw(boot, "diamond_block", pose, c, light));
            }
        }
    }

    static int widthOf(int i) { return Math.round((i == 4 ? 64 : i == 25 ? 182 : i == 26 ? 50 : 100) * SIZE[i]); }
    static int heightOf(int i) { return Math.round((i == 4 ? 74 : i == 25 ? 18 : i == 26 ? 72 : 12) * SIZE[i]); }

    static void drawArmor(GuiGraphicsExtractor g, Minecraft mc) {
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        for (int i = 0; i < slots.length; i++) {
            var stack = mc.player.getItemBySlot(slots[i]);
            if (stack.isEmpty()) continue;
            g.item(stack, 0, i * 18);
            if (stack.isDamageableItem()) g.text(mc.font, "" + (stack.getMaxDamage() - stack.getDamageValue()), 20, i * 18 + 4, COLORS[color], true);
        }
    }

    static void drawCrosshair(GuiGraphicsExtractor g, int x, int y) {
        int c = COLORS[crossColor], len = crossLength, gap = crossGap, w = crossThick;
        if (crossStyle == 1) { g.fill(x - w, y - w, x + w, y + w, c); return; }
        if (crossStyle == 2) {
            int r = gap + len;
            g.fill(x - r, y - r, x + r, y - r + w, c);
            g.fill(x - r, y + r - w, x + r, y + r, c);
            g.fill(x - r, y - r, x - r + w, y + r, c);
            g.fill(x + r - w, y - r, x + r, y + r, c);
            return;
        }
        g.fill(x - gap - len, y, x - gap, y + w, c);
        g.fill(x + gap + w, y, x + gap + w + len, y + w, c);
        g.fill(x, y + gap + w, x + w, y + gap + w + len, c);
        if (crossStyle == 0) g.fill(x, y - gap - len, x + w, y - gap, c);
    }

    static String text(Minecraft mc, int i) {
        var p = mc.player;
        var item = p.getMainHandItem();
        switch (i) {
            case 0: return "FPS: " + mc.getFps();
            case 1: return "XYZ: " + p.getBlockX() + " " + p.getBlockY() + " " + p.getBlockZ();
            case 2: return "Facing: " + p.getDirection().getName();
            case 3: return "Time: " + java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"));
            case 5: return "CPS: " + CLICKS.size();
            case 6: return "Sprint: Toggled";
            case 7: return "Date: " + java.time.LocalDate.now();
            case 8: return String.format("Speed: %.1f b/s", Math.hypot(p.getX() - p.xo, p.getZ() - p.zo) * 20);
            case 9: return "Health: " + (int) Math.ceil(p.getHealth());
            case 10: return "Food: " + p.getFoodData().getFoodLevel();
            case 11: return "Saturation: " + (int) p.getFoodData().getSaturationLevel();
            case 12: return "Armor: " + p.getArmorValue();
            case 13: return "Level: " + p.experienceLevel;
            case 14: return "Holding: " + item.getHoverName().getString();
            case 15: return "Durability: " + (item.isDamageableItem() ? "" + (item.getMaxDamage() - item.getDamageValue()) : "-");
            case 16: {
                var info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(p.getUUID());
                return "Ping: " + (info == null ? 0 : info.getLatency()) + " ms";
            }
            case 17: return "IP: " + (mc.getCurrentServer() == null ? "Singleplayer" : mc.getCurrentServer().ip);
            case 18: return "RAM: " + (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / 1048576 + " MB";
            case 19: return "Day: " + mc.level.getGameTime() / 24000;
            case 20: return "Played: " + (System.currentTimeMillis() - START) / 60000 + " min";
            case 21: return "Yaw " + Math.round(p.getYRot() % 360) + " Pitch " + Math.round(p.getXRot());
            case 22: return "Air: " + p.getAirSupply() / 20;
            case 23: return "Players: " + mc.level.players().size();
            default: return "Sneak: Toggled";
        }
    }

    static void drawHud(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        for (int i = 0; i < N; i++) {
            if (!ON[i] || i == 25 || i >= 27) continue;
            g.pose().pushMatrix();
            g.pose().translate((float) X[i], (float) Y[i]);
            g.pose().scale(SIZE[i], SIZE[i]);
            if (i == 4) drawKeys(g, mc, 0, 0);
            else if (i == 26) drawArmor(g, mc);
            else {
                String t = text(mc, i);
                if (background) g.fill(-2, -2, mc.font.width(t) + 2, 10, 0x90000000);
                g.text(mc.font, t, 0, 0, COLORS[color], true);
            }
            g.pose().popMatrix();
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
        for (int i = 0; i < NAMES.length; i++) p.setProperty("mod" + i, ON[i] + "," + X[i] + "," + Y[i] + "," + SIZE[i]);
        p.setProperty("cross", crossStyle + "," + crossLength + "," + crossGap + "," + crossThick + "," + crossColor);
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
                if (v.length > 3) SIZE[i] = Float.parseFloat(v[3]);
            }
            String[] c = p.getProperty("cross", "0,5,2,1,4").split(",");
            crossStyle = Integer.parseInt(c[0]);
            crossLength = Integer.parseInt(c[1]);
            crossGap = Integer.parseInt(c[2]);
            crossThick = Integer.parseInt(c[3]);
            crossColor = Integer.parseInt(c[4]);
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
        private int page;

        ModMenu() { super(Component.literal("Mod Menu")); }

        private int count() { return 28 + EXTRAS.length; }
        private int item(int slot) { return slot < 28 ? slot : N + slot - 28; }
        private int pages() { return (count() + 8) / 9; }

        private boolean on(int i) {
            if (i < N) return ON[i];
            var o = minecraft.options;
            return switch (i - N) {
                case 0 -> background;
                case 1 -> snow;
                case 2 -> o.enableVsync().get();
                case 3 -> o.entityShadows().get();
                case 4 -> o.bobView().get();
                default -> o.gamma().get() >= 1.0;
            };
        }

        private void toggle(int i) {
            var o = minecraft.options;
            boolean next = !on(i);
            if (i < N) {
                ON[i] = next;
                if (i == 6 && !next) o.keySprint.setDown(false);
                if (i == 24 && !next) o.keyShift.setDown(false);
            } else switch (i - N) {
                case 0 -> background = next;
                case 1 -> snow = next;
                case 2 -> o.enableVsync().set(next);
                case 3 -> o.entityShadows().set(next);
                case 4 -> o.bobView().set(next);
                default -> o.gamma().set(next ? 1.0 : 0.5);
            }
            o.save();
            save();
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
            int l = width / 2 - 160, t = height / 2 - 105;
            if (in(e.x(), e.y(), l, t + 40, 40, 22)) return true;
            if (in(e.x(), e.y(), l, t + 66, 40, 22)) { minecraft.gui.setScreen(new HudEditor()); return true; }
            if (in(e.x(), e.y(), l, t + 92, 40, 22)) { color = (color + 1) % COLORS.length; save(); return true; }
            if (in(e.x(), e.y(), l, t + 118, 40, 22)) { minecraft.gui.setScreen(new CrosshairEditor()); return true; }
            if (in(e.x(), e.y(), l, t + 144, 40, 22)) { minecraft.gui.setScreen(new CosmeticsMenu()); return true; }
            if (in(e.x(), e.y(), l + 140, t + 8, 20, 20)) page = (page + pages() - 1) % pages();
            if (in(e.x(), e.y(), l + 190, t + 8, 20, 20)) page = (page + 1) % pages();
            for (int k = 0; k < 9 && page * 9 + k < count(); k++) {
                if (in(e.x(), e.y(), l + 50 + (k % 3) * 89, t + 36 + (k / 3) * 57, 84, 52)) {
                    toggle(item(page * 9 + k));
                    return true;
                }
            }
            return super.mouseClicked(e, doubleClick);
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
            int l = width / 2 - 160, t = height / 2 - 105;
            g.fill(l, t, l + 320, t + 210, 0xF0141416);
            g.fill(l, t, l + 42, t + 210, 0xFF0C0C0E);
            big(g, "§lM", l + 21, t + 10, 2, 0xFFFFFFFF);
            String[] side = {"MODS", "HUD", "COLOR", "AIM", "COS"};
            for (int i = 0; i < side.length; i++) {
                int y = t + 40 + i * 26;
                if (i == 0 || in(mx, my, l, y, 40, 22)) g.fill(l + 3, y, l + 39, y + 22, 0xFFC8323C);
                g.centeredText(font, side[i], l + 21, y + 7, 0xFFFFFFFF);
            }
            g.fill(l + 50, t + 8, l + 130, t + 28, 0xFFC8323C);
            g.centeredText(font, "§lMod Menu", l + 90, t + 14, 0xFFFFFFFF);
            g.centeredText(font, "<", l + 150, t + 14, 0xFFFFFFFF);
            g.centeredText(font, (page + 1) + "/" + pages(), l + 175, t + 14, 0xFFFFFFFF);
            g.centeredText(font, ">", l + 200, t + 14, 0xFFFFFFFF);
            g.text(font, "Color: " + COLOR_NAMES[color], l + 222, t + 14, COLORS[color], true);
            for (int k = 0; k < 9 && page * 9 + k < count(); k++) {
                int i = item(page * 9 + k);
                String name = i < N ? NAMES[i] : EXTRAS[i - N];
                int x = l + 50 + (k % 3) * 89, y = t + 36 + (k / 3) * 57;
                g.fill(x, y, x + 84, y + 52, in(mx, my, x, y, 84, 52) ? 0xFF33333A : 0xFF222226);
                big(g, name.substring(0, 1), x + 42, y + 5, 2, on(i) ? COLORS[color] : 0xFF777777);
                g.text(font, name, x + 4, y + 39, 0xFFFFFFFF, false);
                int sx = x + 64;
                g.fill(sx, y + 26, sx + 16, y + 34, on(i) ? 0xFFE0404A : 0xFF55555C);
                int knob = on(i) ? sx + 9 : sx + 1;
                g.fill(knob, y + 27, knob + 6, y + 33, 0xFFFFFFFF);
            }
        }
    }

    static class CosmeticsMenu extends Screen {
        static final int[] ITEMS = {28, 32, 33, 35, 29, 40, 36, 41, 34, 38, 39, 30, 31, 37};

        CosmeticsMenu() { super(Component.literal("Cosmetics")); }

        @Override
        public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
            for (int k = 0; k < ITEMS.length; k++) {
                if (!in(e.x(), e.y(), width / 2 - 154 + (k % 3) * 104, height / 2 - 70 + (k / 3) * 30, 100, 26)) continue;
                int i = ITEMS[k];
                boolean next = !ON[i];
                if (next) {
                    for (int[] group : new int[][] {{32, 33}, {29, 40}, {36, 41}}) {
                        if (i == group[0] || i == group[1]) { ON[group[0]] = false; ON[group[1]] = false; }
                    }
                }
                ON[i] = next;
                save();
                return true;
            }
            return super.mouseClicked(e, doubleClick);
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
            g.fill(width / 2 - 165, height / 2 - 105, width / 2 + 165, height / 2 + 100, 0xF0141416);
            g.fill(width / 2 - 165, height / 2 - 105, width / 2 + 165, height / 2 - 80, 0xFF5B2DB0);
            g.centeredText(font, "§lCOSMETICS  §r(press F5 in game to see them)", width / 2, height / 2 - 96, 0xFFFFFFFF);
            for (int k = 0; k < ITEMS.length; k++) {
                int i = ITEMS[k], x = width / 2 - 154 + (k % 3) * 104, y = height / 2 - 70 + (k / 3) * 30;
                g.fill(x, y, x + 100, y + 26, ON[i] ? 0xFFC8323C : in(mx, my, x, y, 100, 26) ? 0xFF33333A : 0xFF222226);
                g.centeredText(font, NAMES[i], x + 50, y + 9, 0xFFFFFFFF);
            }
        }
    }

    static class HudEditor extends Screen {
        private int dragging = -1, offsetX, offsetY;

        HudEditor() { super(Component.literal("HUD Editor")); }

        @Override
        public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
            for (int i = N - 1; i >= 0; i--) {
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
        public boolean mouseScrolled(double mx, double my, double sx, double sy) {
            for (int i = N - 1; i >= 0; i--) {
                if (ON[i] && in(mx, my, X[i], Y[i], widthOf(i), heightOf(i))) {
                    SIZE[i] = Math.max(0.5f, Math.min(3f, SIZE[i] + (sy > 0 ? 0.1f : -0.1f)));
                    save();
                    return true;
                }
            }
            return false;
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
            g.centeredText(font, "Drag to move. Mouse wheel to resize. Esc when done.", width / 2, height / 2, 0xFFFFD700);
            for (int i = 0; i < NAMES.length; i++) {
                if (ON[i] && i < 27) g.fill(X[i] - 2, Y[i] - 2, X[i] + widthOf(i), Y[i] + heightOf(i), 0x508246E6);
            }
            drawHud(g);
            if (ON[25]) g.fill(X[25], Y[25] + Math.round(9 * SIZE[25]), X[25] + widthOf(25), Y[25] + Math.round(14 * SIZE[25]), 0xFFB050E0);
        }
    }

    static class CrosshairEditor extends Screen {
        CrosshairEditor() { super(Component.literal("Crosshair Editor")); }

        private String[] rows() {
            return new String[] {"Custom: " + (ON[27] ? "ON" : "OFF"), "Style: " + STYLES[crossStyle], "Length: " + crossLength,
                "Gap: " + crossGap, "Thickness: " + crossThick, "Color: " + COLOR_NAMES[crossColor]};
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
            for (int i = 0; i < 6; i++) {
                if (!in(e.x(), e.y(), width / 2 - 70, height / 2 - 40 + i * 22, 140, 20)) continue;
                if (i == 0) ON[27] = !ON[27];
                if (i == 1) crossStyle = (crossStyle + 1) % STYLES.length;
                if (i == 2) crossLength = crossLength % 12 + 1;
                if (i == 3) crossGap = (crossGap + 1) % 8;
                if (i == 4) crossThick = crossThick % 4 + 1;
                if (i == 5) crossColor = (crossColor + 1) % COLORS.length;
                save();
                return true;
            }
            return super.mouseClicked(e, doubleClick);
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
            g.fill(width / 2 - 90, height / 2 - 100, width / 2 + 90, height / 2 + 100, 0xF0141416);
            g.centeredText(font, "Crosshair (click to change)", width / 2, height / 2 - 92, 0xFFFFFFFF);
            drawCrosshair(g, width / 2, height / 2 - 62);
            String[] rows = rows();
            for (int i = 0; i < rows.length; i++) {
                int y = height / 2 - 40 + i * 22;
                g.fill(width / 2 - 70, y, width / 2 + 70, y + 20, in(mx, my, width / 2 - 70, y, 140, 20) ? 0xFFC8323C : 0xFF222226);
                g.centeredText(font, rows[i], width / 2, y + 6, 0xFFFFFFFF);
            }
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
            else if (in(e.x(), e.y(), x, t + 81, 130, 22)) minecraft.gui.setScreen(new CosmeticsMenu());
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
            button(g, "Cosmetics", t + 81, 0xFF1E1E22, mx, my);
            button(g, "§dQUIT GAME", height - 40, 0xFF2A1430, mx, my);
            g.text(font, "Happy New Year 2027", 6, height - 14, 0xFFFFD700, false);
        }
    }
}
