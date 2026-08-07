package com.sim.u.kraft.road;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;

public class RoadCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("simukraft")
            .then(Commands.literal("road")
                .then(Commands.literal("list")
                    .executes(RoadCommand::listTemplates))
                .then(Commands.literal("create")
                    .then(Commands.argument("template", StringArgumentType.string())
                        .then(Commands.argument("direction", StringArgumentType.string())
                            .suggests((ctx, builder) -> {
                                for (Direction d : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
                                    builder.suggest(d.getName());
                                }
                                return builder.buildFuture();
                            })
                            .then(Commands.argument("length", IntegerArgumentType.integer(1, 256))
                                .executes(RoadCommand::createRoad)))))
            )
        );
    }

    private static int listTemplates(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = context.getSource().getPlayer();
        if (player == null) return 0;

        Collection<RoadTemplate> templates = RoadTemplateManager.getAll();
        if (templates.isEmpty()) {
            player.sendSystemMessage(Component.translatable("command.simukraftextra.road.no_templates").withStyle(ChatFormatting.YELLOW));
            return 0;
        }

        player.sendSystemMessage(Component.translatable("command.simukraftextra.road.list_header", templates.size()).withStyle(ChatFormatting.GOLD));
        for (String category : RoadTemplateManager.getCategories()) {
            player.sendSystemMessage(Component.literal("  §e[" + category + "]").withStyle(ChatFormatting.YELLOW));
            for (RoadTemplate t : RoadTemplateManager.getByCategory(category)) {
                player.sendSystemMessage(Component.literal("    §7- §f" + t.id() + " §8(" + t.displayName() + ", " + t.width() + "×" + t.height() + ")"));
            }
        }
        return 1;
    }

    private static int createRoad(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = context.getSource().getPlayer();
        if (player == null) return 0;

        String templateId = StringArgumentType.getString(context, "template");
        String dirStr = StringArgumentType.getString(context, "direction");
        int length = IntegerArgumentType.getInteger(context, "length");

        RoadTemplate template = RoadTemplateManager.get(templateId);
        if (template == null) {
            player.sendSystemMessage(Component.translatable("command.simukraftextra.road.template_not_found", templateId).withStyle(ChatFormatting.RED));
            return 0;
        }

        Direction dir = Direction.byName(dirStr);
        if (dir == null || dir.getAxis() == Direction.Axis.Y) {
            player.sendSystemMessage(Component.translatable("command.simukraftextra.road.invalid_direction").withStyle(ChatFormatting.RED));
            return 0;
        }

        BlockPos origin = player.blockPosition();
        boolean success = com.sim.u.kraft.feeding.SimuKraftCompat.createRoadBuildTask(
                player, template, origin, dir, length,
                SlopeMode.FLAT, 0, CurveMode.STRAIGHT, 0, 0);

        if (success) {
            player.sendSystemMessage(Component.translatable("command.simukraftextra.road.created", template.displayName(), length).withStyle(ChatFormatting.GREEN));
        } else {
            player.sendSystemMessage(Component.translatable("command.simukraftextra.road.create_failed").withStyle(ChatFormatting.RED));
        }
        return 1;
    }
}
