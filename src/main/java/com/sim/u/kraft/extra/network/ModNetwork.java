package com.sim.u.kraft.extra.network;

import com.sim.u.kraft.shop.network.ShopBuyPacket;
import com.sim.u.kraft.shop.network.ShopSellPacket;
import com.sim.u.kraft.shop.network.ShopResultPacket;
import com.sim.u.kraft.shop.network.GetCityBalancePacket;
import com.sim.u.kraft.shop.network.CityBalancePacket;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.DirectionalPayloadHandler;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public class ModNetwork {

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");

        registrar.playToServer(
                    ShopBuyPacket.TYPE,
                    ShopBuyPacket.STREAM_CODEC,
                    ShopBuyPacket::handle
            );

            registrar.playToServer(
                    ShopSellPacket.TYPE,
                    ShopSellPacket.STREAM_CODEC,
                    ShopSellPacket::handle
            );

            registrar.playToClient(
                    ShopResultPacket.TYPE,
                    ShopResultPacket.STREAM_CODEC,
                    new DirectionalPayloadHandler<>(
                            (payload, context) -> context.enqueueWork(() -> ShopResultPacket.handle(payload, context)),
                            (payload, context) -> {}
                    )
            );

            registrar.playToServer(
                    GetCityBalancePacket.TYPE,
                    GetCityBalancePacket.STREAM_CODEC,
                    GetCityBalancePacket::handle
            );

            registrar.playToClient(
                    CityBalancePacket.TYPE,
                    CityBalancePacket.STREAM_CODEC,
                    new DirectionalPayloadHandler<>(
                            (payload, context) -> context.enqueueWork(() -> CityBalancePacket.handle(payload, context)),
                            (payload, context) -> {}
                    )
            );

            registrar.playToServer(
                    RenameCitizenPacket.TYPE,
                    RenameCitizenPacket.STREAM_CODEC,
                    RenameCitizenPacket::handle
            );

            registrar.playToServer(
                    RequestCitizenListPacket.TYPE,
                    RequestCitizenListPacket.STREAM_CODEC,
                    RequestCitizenListPacket::handle
            );

            registrar.playToClient(
                    CitizenListPacket.TYPE,
                    CitizenListPacket.STREAM_CODEC,
                    new DirectionalPayloadHandler<>(
                            (payload, context) -> context.enqueueWork(() -> CitizenListPacket.handle(payload, context)),
                            (payload, context) -> {}
                    )
            );

            registrar.playToServer(
                    RequestAutoFeedStatusPacket.TYPE,
                    RequestAutoFeedStatusPacket.STREAM_CODEC,
                    RequestAutoFeedStatusPacket::handle
            );

            registrar.playToClient(
                    AutoFeedStatusPacket.TYPE,
                    AutoFeedStatusPacket.STREAM_CODEC,
                    new DirectionalPayloadHandler<>(
                            (payload, context) -> context.enqueueWork(() -> AutoFeedStatusPacket.handle(payload, context)),
                            (payload, context) -> {}
                    )
            );

            registrar.playToServer(
                    com.sim.u.kraft.road.network.CreateRoadTaskPacket.TYPE,
                    com.sim.u.kraft.road.network.CreateRoadTaskPacket.STREAM_CODEC,
                    com.sim.u.kraft.road.network.CreateRoadTaskPacket::handle
            );

            registrar.playToServer(
                    com.sim.u.kraft.road.network.RoadUndoPacket.TYPE,
                    com.sim.u.kraft.road.network.RoadUndoPacket.STREAM_CODEC,
                    com.sim.u.kraft.road.network.RoadUndoPacket::handle
            );

            registrar.playToClient(
                    com.sim.u.kraft.road.network.RoadUndoStatePacket.TYPE,
                    com.sim.u.kraft.road.network.RoadUndoStatePacket.STREAM_CODEC,
                    new DirectionalPayloadHandler<>(
                            (payload, context) -> context.enqueueWork(() -> com.sim.u.kraft.road.network.RoadUndoStatePacket.handle(payload, context)),
                            (payload, context) -> {}
                    )
            );
    }
}