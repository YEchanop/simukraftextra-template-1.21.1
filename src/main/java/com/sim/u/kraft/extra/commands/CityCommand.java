package com.sim.u.kraft.extra.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.sim.u.kraft.feeding.SimuKraftCompat;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.UUID;

public class CityCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("simukraft")
                .then(Commands.literal("city")
                        .then(Commands.literal("leave")
                                .executes(context -> leaveCity(context.getSource())))
                        .then(Commands.literal("delete")
                                .requires(source -> source.hasPermission(2))
                                .then(Commands.argument("cityName", StringArgumentType.string())
                                        .executes(context -> deleteCityByName(
                                                context.getSource(),
                                                StringArgumentType.getString(context, "cityName"))))))
                .then(Commands.literal("citizen")
                        .then(Commands.literal("manage")
                                .executes(context -> openCitizenManage(context.getSource())))));
    }

    private static int openCitizenManage(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.translatable("command.simukraftextra.city.player_only"));
            return 0;
        }
        com.sim.u.kraft.extra.network.CitizenListPacket.sendToClient(player);
        return 1;
    }

    private static int leaveCity(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.translatable("command.simukraftextra.city.player_only"));
            return 0;
        }
        ServerLevel level = player.serverLevel();
        SimuKraftCompat.CityInfo city = SimuKraftCompat.findPlayerCity(level, player.getUUID()).orElse(null);
        if (city == null) {
            source.sendFailure(Component.translatable("command.simukraftextra.city.leave.no_city"));
            return 0;
        }
        if (SimuKraftCompat.isMayor(level, city.cityId(), player.getUUID())) {
            source.sendFailure(Component.translatable("command.simukraftextra.city.leave.is_mayor"));
            return 0;
        }
        boolean ok = SimuKraftCompat.removePlayerFromCity(level, city.cityId(), player.getUUID());
        if (!ok) {
            source.sendFailure(Component.translatable("command.simukraftextra.city.leave.failed"));
            return 0;
        }
        SimuKraftCompat.syncHudToPlayer(player);
        source.sendSuccess(() -> Component.translatable("command.simukraftextra.city.leave.success", city.cityName()), true);
        return 1;
    }

    private static int deleteCityByName(CommandSourceStack source, String cityName) {
        ServerLevel level = source.getServer().overworld();
        SimuKraftCompat.CityInfo city = SimuKraftCompat.findCityByName(level, cityName).orElse(null);
        if (city == null) {
            source.sendFailure(Component.translatable("command.simukraftextra.city.delete.not_found", cityName));
            return 0;
        }
        List<ServerPlayer> onlineMembers = SimuKraftCompat.getOnlineCityMembers(level, city.cityId());
        UUID operatorId = source.getPlayer() != null ? source.getPlayer().getUUID() : new UUID(0, 0);
        boolean ok = SimuKraftCompat.deleteCity(level, city.cityId(), operatorId);
        if (!ok) {
            source.sendFailure(Component.translatable("command.simukraftextra.city.delete.failed"));
            return 0;
        }
        Component notifyMsg = Component.translatable("command.simukraftextra.city.delete.notify", city.cityName());
        SimuKraftCompat.notifyCityGroup(onlineMembers, notifyMsg);
        SimuKraftCompat.syncHudToCityGroup(level, city.cityId(), onlineMembers);
        SimuKraftCompat.syncChunksToAll(level);
        source.sendSuccess(() -> Component.translatable("command.simukraftextra.city.delete.success", city.cityName()), true);
        return 1;
    }
}
