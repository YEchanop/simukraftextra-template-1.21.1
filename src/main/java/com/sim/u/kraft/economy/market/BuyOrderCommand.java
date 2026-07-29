package com.sim.u.kraft.economy.market;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public class BuyOrderCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("buyorder")
                .then(Commands.argument("quantity", IntegerArgumentType.integer(1))
                        .then(Commands.argument("price", DoubleArgumentType.doubleArg(0.01))
                                .executes(BuyOrderCommand::createBuyOrder))));
    }

    private static int createBuyOrder(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        int quantity = IntegerArgumentType.getInteger(context, "quantity");
        double price = DoubleArgumentType.getDouble(context, "price");

        ItemStack heldItem = player.getMainHandItem();
        if (heldItem.isEmpty()) {
            context.getSource().sendFailure(Component.literal("请手持要收购的物品"));
            return 0;
        }

        MarketService.BuyOrderResult result = MarketService.createBuyOrder(player, heldItem.getItem(), quantity, price);

        if (result.success()) {
            context.getSource().sendSuccess(() -> Component.literal("收购订单创建成功！收购 " + quantity + " 个 " + heldItem.getItem().getDescriptionId() + "，单价 " + price + " 金币"), true);
            return 1;
        } else {
            context.getSource().sendFailure(Component.literal(result.errorMessage()));
            return 0;
        }
    }
}
