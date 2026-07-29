package com.sim.u.kraft.economy.market;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public class MarketReloadCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("market_reload")
                .requires(source -> source.hasPermission(4))
                .executes(MarketReloadCommand::execute));
    }

    private static int execute(CommandContext<CommandSourceStack> context) {
        MarketBlacklistConfig.load();
        
        context.getSource().sendSuccess(() -> Component.literal("[市场] 黑名单配置已重新加载"), true);
        
        return 1;
    }
}