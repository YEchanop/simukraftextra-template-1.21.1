package com.sim.u.kraft.extra;

import com.sim.u.kraft.extra.resurrection.GrimReaperEntity;
import com.sim.u.kraft.extra.resurrection.GrimReaperSummonService;
import com.sim.u.kraft.shop.ShopScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

@Mod(value = SimUKraftExtra.MODID, dist = Dist.CLIENT)
public class SimUKraftExtraClient {

    /** 商店快捷键：K */
    public static final KeyMapping SHOP_KEY = new KeyMapping(
            "key.simukraftextra.shop",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_K,
            "key.categories.simukraftextra"
    );

    public SimUKraftExtraClient(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        NeoForge.EVENT_BUS.register(NeoForgeEvents.class);
    }

    @SubscribeEvent
    static void onClientSetup(FMLClientSetupEvent event) {
        SimUKraftExtra.LOGGER.info("HELLO FROM CLIENT SETUP");
        SimUKraftExtra.LOGGER.info("MINECRAFT NAME >> {}", Minecraft.getInstance().getUser().getName());
    }

    @SubscribeEvent
    static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(SHOP_KEY);
    }

    @EventBusSubscriber(modid = SimUKraftExtra.MODID, value = Dist.CLIENT)
    public static class NeoForgeEvents {
        @SubscribeEvent
        public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
            Player player = event.getEntity();
            if (player == null) return;
            if (!(player.level() instanceof ServerLevel serverLevel)) return;
            if (!(player instanceof ServerPlayer serverPlayer)) return;

            BlockPos pos = event.getPos();
            if (serverLevel.getBlockState(pos).is(Blocks.EMERALD_BLOCK)) {
                if (player.getMainHandItem().is(Items.FLINT_AND_STEEL) || player.getOffhandItem().is(Items.FLINT_AND_STEEL)) {
                    GrimReaperSummonService.trySummon(serverLevel, pos, serverPlayer.getUUID());
                }
            }
        }

        @SubscribeEvent
        public static void onClientTick(ClientTickEvent.Post event) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.screen != null) return;

            while (SHOP_KEY.consumeClick()) {
                mc.setScreen(new ShopScreen());
            }
        }
    }

    @SubscribeEvent
    static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(SimUKraftExtra.GRIM_REAPER.get(), GrimReaperRenderer::new);
    }

    public static class GrimReaperRenderer extends MobRenderer<GrimReaperEntity, PlayerModel<GrimReaperEntity>> {
        private static final ResourceLocation GRIM_REAPER_TEXTURE = ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "textures/entity/grim_reaper/grim_reaper.png");

        public GrimReaperRenderer(EntityRendererProvider.Context context) {
            super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true), 0.6F);
        }

        @Override
        public ResourceLocation getTextureLocation(GrimReaperEntity entity) {
            return GRIM_REAPER_TEXTURE;
        }
    }
}