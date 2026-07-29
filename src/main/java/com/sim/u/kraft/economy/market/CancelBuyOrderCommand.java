package com.sim.u.kraft.economy.market;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class CancelBuyOrderCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("cancelbuyorder")
                .executes(CancelBuyOrderCommand::listMyBuyOrders)
                .then(Commands.argument("index", StringArgumentType.word())
                        .executes(CancelBuyOrderCommand::cancelBuyOrder)));
    }

    private static int listMyBuyOrders(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        var level = player.serverLevel();

        var cityOpt = com.sim.u.kraft.feeding.SimuKraftCompat.findPlayerCity(level, player.getUUID());
        if (cityOpt.isEmpty()) {
            context.getSource().sendFailure(Component.literal("您未加入任何城市"));
            return 0;
        }

        var city = cityOpt.get();
        var myOrders = MarketService.getListingsBySeller(level, city.cityId()).stream()
                .filter(item -> item.isBuyOrder())
                .toList();

        if (myOrders.isEmpty()) {
            context.getSource().sendSuccess(() -> Component.literal("您没有正在进行的收购订单"), false);
            return 0;
        }

        context.getSource().sendSuccess(() -> Component.literal("您的收购订单："), false);
        for (int i = 0; i < myOrders.size(); i++) {
            var order = myOrders.get(i);
            String itemName = order.getItemName();
            String msg = String.format("  [%d] %s x %d/%d @ %.2f 金币/个",
                    i + 1, itemName, order.remainingQuantity(), order.quantity(), order.pricePerUnit());
            context.getSource().sendSuccess(() -> Component.literal(msg), false);
        }
        context.getSource().sendSuccess(() -> Component.literal("使用 /cancelbuyorder <序号> 取消订单"), false);

        return myOrders.size();
    }

    private static int cancelBuyOrder(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        String indexStr = StringArgumentType.getString(context, "index");
        var level = player.serverLevel();

        try {
            int index = Integer.parseInt(indexStr);
            if (index < 1) {
                context.getSource().sendFailure(Component.literal("序号必须大于0"));
                return 0;
            }

            var cityOpt = com.sim.u.kraft.feeding.SimuKraftCompat.findPlayerCity(level, player.getUUID());
            if (cityOpt.isEmpty()) {
                context.getSource().sendFailure(Component.literal("您未加入任何城市"));
                return 0;
            }

            var city = cityOpt.get();
            var myOrders = MarketService.getListingsBySeller(level, city.cityId()).stream()
                    .filter(item -> item.isBuyOrder())
                    .toList();

            if (index > myOrders.size()) {
                context.getSource().sendFailure(Component.literal("序号超出范围，您只有 " + myOrders.size() + " 个收购订单"));
                return 0;
            }

            var order = myOrders.get(index - 1);
            var result = MarketService.delistItem(player, order.listingId());

            if (result.success()) {
                context.getSource().sendSuccess(() -> Component.literal("收购订单已取消，资金已退还"), true);
                return 1;
            } else {
                context.getSource().sendFailure(Component.literal(result.errorMessage()));
                return 0;
            }
        } catch (NumberFormatException e) {
            context.getSource().sendFailure(Component.literal("请输入有效的序号数字"));
            return 0;
        }
    }
}
