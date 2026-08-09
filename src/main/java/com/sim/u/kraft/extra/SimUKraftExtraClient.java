package com.sim.u.kraft.extra;

import com.sim.u.kraft.shop.ShopScreen;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

public class SimUKraftExtraClient {

    public static final KeyMapping SHOP_KEY = new KeyMapping(
            "key.simukraftextra.shop",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_K,
            "key.categories.simukraftextra"
    );

    public static final KeyMapping ROAD_LENGTH_UP = new KeyMapping("key.simukraftextra.road.length_up", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_KP_ADD, "key.categories.simukraftextra");
    public static final KeyMapping ROAD_LENGTH_DOWN = new KeyMapping("key.simukraftextra.road.length_down", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_KP_SUBTRACT, "key.categories.simukraftextra");
    public static final KeyMapping ROAD_CONFIRM = new KeyMapping("key.simukraftextra.road.confirm", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_KP_ENTER, "key.categories.simukraftextra");
    public static final KeyMapping ROAD_CANCEL = new KeyMapping("key.simukraftextra.road.cancel", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_KP_0, "key.categories.simukraftextra");
    public static final KeyMapping ROAD_ROTATE = new KeyMapping("key.simukraftextra.road.rotate", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_KP_7, "key.categories.simukraftextra");
    public static final KeyMapping ROAD_TEMPLATE_SELECT = new KeyMapping("key.simukraftextra.road.template_select", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.simukraftextra");
    public static final KeyMapping ROAD_MOVE_FWD = new KeyMapping("key.simukraftextra.road.move_fwd", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_I, "key.categories.simukraftextra");
    public static final KeyMapping ROAD_MOVE_BACK = new KeyMapping("key.simukraftextra.road.move_back", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_P, "key.categories.simukraftextra");
    public static final KeyMapping ROAD_MOVE_LEFT = new KeyMapping("key.simukraftextra.road.move_left", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, "key.categories.simukraftextra");
    public static final KeyMapping ROAD_MOVE_RIGHT = new KeyMapping("key.simukraftextra.road.move_right", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_L, "key.categories.simukraftextra");
    public static final KeyMapping ROAD_MOVE_UP = new KeyMapping("key.simukraftextra.road.move_up", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_U, "key.categories.simukraftextra");
    public static final KeyMapping ROAD_MOVE_DOWN = new KeyMapping("key.simukraftextra.road.move_down", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_O, "key.categories.simukraftextra");
    public static final KeyMapping ROAD_UNDO = new KeyMapping("key.simukraftextra.road.undo", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Z, "key.categories.simukraftextra");

    @EventBusSubscriber(modid = SimUKraftExtra.MODID, value = Dist.CLIENT)
    public static class ModBusEvents {
        @SubscribeEvent
        public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
            event.register(SHOP_KEY);
            event.register(ROAD_LENGTH_UP);
            event.register(ROAD_LENGTH_DOWN);
            event.register(ROAD_CONFIRM);
            event.register(ROAD_CANCEL);
            event.register(ROAD_ROTATE);
            event.register(ROAD_TEMPLATE_SELECT);
            event.register(ROAD_MOVE_FWD);
            event.register(ROAD_MOVE_BACK);
            event.register(ROAD_MOVE_LEFT);
            event.register(ROAD_MOVE_RIGHT);
            event.register(ROAD_MOVE_UP);
            event.register(ROAD_MOVE_DOWN);
            event.register(ROAD_UNDO);
        }
    }

    @EventBusSubscriber(modid = SimUKraftExtra.MODID, value = Dist.CLIENT)
    public static class NeoForgeEvents {
        @SubscribeEvent
        public static void onClientTick(ClientTickEvent.Post event) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;

            // 道路3D预览模式
            if (com.sim.u.kraft.road.RoadPreviewRenderer.isActive()) {
                // ESC 取消预览
                if (InputConstants.isKeyDown(mc.getWindow().getWindow(), GLFW.GLFW_KEY_ESCAPE)) {
                    com.sim.u.kraft.road.RoadPreviewRenderer.stop();
                    return;
                }

                if (mc.screen == null) {
                    while (ROAD_LENGTH_UP.consumeClick()) { com.sim.u.kraft.road.RoadPreviewRenderer.addLength(1); }
                    while (ROAD_LENGTH_DOWN.consumeClick()) { com.sim.u.kraft.road.RoadPreviewRenderer.addLength(-1); }
                    while (ROAD_CONFIRM.consumeClick()) { com.sim.u.kraft.road.RoadPreviewRenderer.confirm(); }
                    while (ROAD_CANCEL.consumeClick()) { com.sim.u.kraft.road.RoadPreviewRenderer.stop(); }
                    while (ROAD_ROTATE.consumeClick()) { com.sim.u.kraft.road.RoadPreviewRenderer.rotateDirection(); }
                    while (ROAD_MOVE_FWD.consumeClick()) { com.sim.u.kraft.road.RoadPreviewRenderer.moveForward(); }
                    while (ROAD_MOVE_BACK.consumeClick()) { com.sim.u.kraft.road.RoadPreviewRenderer.moveBack(); }
                    while (ROAD_MOVE_LEFT.consumeClick()) { com.sim.u.kraft.road.RoadPreviewRenderer.moveLeft(); }
                    while (ROAD_MOVE_RIGHT.consumeClick()) { com.sim.u.kraft.road.RoadPreviewRenderer.moveRight(); }
                    while (ROAD_MOVE_UP.consumeClick()) { com.sim.u.kraft.road.RoadPreviewRenderer.moveUp(); }
                    while (ROAD_MOVE_DOWN.consumeClick()) { com.sim.u.kraft.road.RoadPreviewRenderer.moveDown(); }
                    while (ROAD_TEMPLATE_SELECT.consumeClick()) {
                        com.sim.u.kraft.road.RoadPreviewRenderer.stop();
                        com.sim.u.kraft.road.RoadTemplateSelectScreen.open();
                    }
                }
                return;
            }

            if (mc.screen != null) return;

            long window = mc.getWindow().getWindow();
            boolean ctrlDown = InputConstants.isKeyDown(window, GLFW.GLFW_KEY_LEFT_CONTROL) ||
                    InputConstants.isKeyDown(window, GLFW.GLFW_KEY_RIGHT_CONTROL);

            // 撤销 Ctrl+Z
            if (ctrlDown && ROAD_UNDO.consumeClick()) {
                com.sim.u.kraft.road.network.RoadUndoPacket.send();
            }

            while (SHOP_KEY.consumeClick()) {
                mc.setScreen(new ShopScreen());
            }

            while (ROAD_TEMPLATE_SELECT.consumeClick()) {
                com.sim.u.kraft.road.RoadTemplateSelectScreen.open();
            }
        }
    }
}
