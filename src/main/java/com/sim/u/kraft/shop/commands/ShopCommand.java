package com.sim.u.kraft.shop.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.sim.u.kraft.extra.Config;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class ShopCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("shop")
                .requires(source -> Config.ENABLE_SHOP_SYSTEM.get())
                .executes(ShopCommand::openShop)
                .then(Commands.argument("name", StringArgumentType.string())
                        .executes(ShopCommand::openSpecificShop)));
    }

    private static int openShop(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = context.getSource().getPlayer();
        if (player != null) {
            player.sendSystemMessage(Component.translatable("command.simukraftextra.shop.open"));
        }
        return 1;
    }

    private static int openSpecificShop(CommandContext<CommandSourceStack> context) {
        String shopName = StringArgumentType.getString(context, "name");
        ServerPlayer player = context.getSource().getPlayer();
        if (player != null) {
            player.sendSystemMessage(Component.translatable("command.simukraftextra.shop.open_specific", shopName));
        }
        return 1;
    }
}