package com.sim.u.kraft.feeding.commands;

import com.sim.u.kraft.feeding.FeedingService;
import com.sim.u.kraft.feeding.FeedingService.FeedResult;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class FeedCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("feednpc")
                .requires(source -> source.hasPermission(2))
                .executes(FeedCommand::feedNpcs));
    }

    private static int feedNpcs(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        FeedResult result = FeedingService.feedAllNearbyNpcs(player);

        if (result.allAlreadyFull()) {
            context.getSource().sendFailure(Component.literal("所有 NPC 已经吃饱了，无法继续喂食"));
        } else if (result.getNpcCount() > 0) {
            final String message;
            if (result.getAlreadyFullCount() > 0) {
                message = "已消耗 " + result.getFoodCount() + " 个食物，喂食了 " + result.getNpcCount() + " 个 NPC（" + result.getAlreadyFullCount() + " 个已经吃饱）";
            } else {
                message = "已消耗 " + result.getFoodCount() + " 个食物，喂食了 " + result.getNpcCount() + " 个 NPC";
            }
            context.getSource().sendSuccess(() -> Component.literal(message), true);
        } else {
            context.getSource().sendFailure(Component.literal("没有找到需要喂食的 NPC 或背包中没有食物"));
        }

        return result.getNpcCount();
    }
}
