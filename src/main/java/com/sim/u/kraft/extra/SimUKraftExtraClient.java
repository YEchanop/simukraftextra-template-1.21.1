package com.sim.u.kraft.extra;

import com.mojang.blaze3d.platform.InputConstants;
import com.sim.u.kraft.extra.resurrection.GrimReaperEntity;
import com.sim.u.kraft.extra.resurrection.GrimReaperSummonService;
import net.minecraft.client.KeyMapping;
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
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.lwjgl.glfw.GLFW;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import com.sim.u.kraft.feeding.FeedingScreen;
import com.sim.u.kraft.feeding.TradeScreen;

@Mod(value = SimUKraftExtra.MODID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = SimUKraftExtra.MODID, value = Dist.CLIENT)
public class SimUKraftExtraClient {
    public static final KeyMapping FEEDING_KEY = new KeyMapping(
            "key.simukraftextra.feeding",
            KeyConflictContext.IN_GAME,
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
        event.register(FEEDING_KEY);
    }

    @SubscribeEvent
    static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(SimUKraftExtra.GRIM_REAPER.get(), GrimReaperRenderer::new);
    }

    @SubscribeEvent
    static void onRegisterClientCommands(RegisterClientCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("tradeview")
            .executes(context -> {
                Minecraft minecraft = Minecraft.getInstance();
                if (minecraft.player != null) {
                    minecraft.setScreen(new TradeScreen());
                }
                return 1;
            }));
    }

    @EventBusSubscriber(modid = SimUKraftExtra.MODID, value = Dist.CLIENT)
    public static class NeoForgeEvents {
        @SubscribeEvent
        public static void onClientTick(ClientTickEvent.Pre event) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player == null) return;

            if (FEEDING_KEY.consumeClick()) {
                if (!minecraft.player.isDeadOrDying() && minecraft.screen == null) {
                    minecraft.setScreen(new FeedingScreen());
                }
            }
        }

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
