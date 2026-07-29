package com.sim.u.kraft.builder_supply.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.sim.u.kraft.extra.Config;
import com.sim.u.kraft.extra.SimUKraftExtra;
import com.sim.u.kraft.builder_supply.BuilderSupplyTickHandler;
import com.sim.u.kraft.feeding.SimuKraftCompat;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class BuilderSupplyCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("buildersupply")
                .requires(source -> Config.ENABLE_SHOP_SYSTEM.get() && Config.ENABLE_BUILDER_SUPPLY.get())
                .executes(BuilderSupplyCommand::supplyNow)
                .then(Commands.literal("now")
                        .executes(BuilderSupplyCommand::supplyNow))
                .then(Commands.literal("status")
                        .executes(BuilderSupplyCommand::showStatus)));
    }

    /**
     * 立即为所有活跃建造任务补充材料
     */
    private static int supplyNow(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = context.getSource().getPlayer();
        if (player == null) return 0;

        var tasks = SimuKraftCompat.getActiveBuildTasks(player.serverLevel());
        if (tasks.isEmpty()) {
            player.sendSystemMessage(Component.translatable("command.simukraftextra.builder_supply.no_tasks"));
            return 0;
        }

        player.sendSystemMessage(Component.translatable("command.simukraftextra.builder_supply.starting", tasks.size()));

        try {
            BuilderSupplyTickHandler handler = new BuilderSupplyTickHandler();
            handler.runOnce(player.getServer());
            player.sendSystemMessage(Component.translatable("command.simukraftextra.builder_supply.done"));
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("[BuilderSupplyCommand] 执行异常: {}", e.getMessage());
            player.sendSystemMessage(Component.translatable("command.simukraftextra.builder_supply.error", e.getMessage()));
        }

        return 1;
    }

    /**
     * 显示当前活跃建造任务状态
     */
    private static int showStatus(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = context.getSource().getPlayer();
        if (player == null) return 0;

        var tasks = SimuKraftCompat.getActiveBuildTasks(player.serverLevel());
        if (tasks.isEmpty()) {
            player.sendSystemMessage(Component.translatable("command.simukraftextra.builder_supply.no_tasks"));
            return 0;
        }

        player.sendSystemMessage(Component.translatable("command.simukraftextra.builder_supply.status_header", tasks.size()));
        for (var task : tasks) {
            int totalNeeded = task.requiredMaterials().values().stream().mapToInt(Integer::intValue).sum();
            player.sendSystemMessage(Component.literal(
                    "  - pos=" + task.position()
                    + " | cityId=" + (task.cityId() != null ? task.cityId().toString().substring(0, 8) + "..." : "null")
                    + " | 材料=" + task.requiredMaterials().size() + "种/" + totalNeeded + "个"
            ));
        }

        return 1;
    }
}
