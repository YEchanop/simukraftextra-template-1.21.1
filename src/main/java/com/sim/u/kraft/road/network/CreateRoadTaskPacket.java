package com.sim.u.kraft.road.network;

import com.sim.u.kraft.extra.SimUKraftExtra;
import com.sim.u.kraft.feeding.SimuKraftCompat;
import com.sim.u.kraft.road.CurveMode;
import com.sim.u.kraft.road.RoadTemplate;
import com.sim.u.kraft.road.RoadTemplateManager;
import com.sim.u.kraft.road.SlopeMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * 客户端发送：创建道路建造任务
 */
public record CreateRoadTaskPacket(
    String templateId,
    int originX, int originY, int originZ,
    String direction,
    int length,
    String slopeMode,
    double slopeAngle,
    String curveMode,
    double curvature,
    double arcRadius
) implements CustomPacketPayload {
    public static final Type<CreateRoadTaskPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "create_road_task"));
    public static final StreamCodec<FriendlyByteBuf, CreateRoadTaskPacket> STREAM_CODEC = StreamCodec.of(
        (buf, pkt) -> {
            buf.writeUtf(pkt.templateId());
            buf.writeInt(pkt.originX());
            buf.writeInt(pkt.originY());
            buf.writeInt(pkt.originZ());
            buf.writeUtf(pkt.direction());
            buf.writeInt(pkt.length());
            buf.writeUtf(pkt.slopeMode());
            buf.writeDouble(pkt.slopeAngle());
            buf.writeUtf(pkt.curveMode());
            buf.writeDouble(pkt.curvature());
            buf.writeDouble(pkt.arcRadius());
        },
        buf -> new CreateRoadTaskPacket(
            buf.readUtf(), buf.readInt(), buf.readInt(), buf.readInt(), buf.readUtf(), buf.readInt(),
            buf.readUtf(), buf.readDouble(), buf.readUtf(), buf.readDouble(), buf.readDouble()
        )
    );

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(CreateRoadTaskPacket pkt, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;

            RoadTemplate template = RoadTemplateManager.get(pkt.templateId());
            if (template == null) {
                player.sendSystemMessage(Component.translatable("command.simukraftextra.road.template_not_found", pkt.templateId()).withStyle(net.minecraft.ChatFormatting.RED));
                return;
            }

            Direction dir = Direction.byName(pkt.direction());
            if (dir == null || dir.getAxis() == Direction.Axis.Y) {
                player.sendSystemMessage(Component.translatable("command.simukraftextra.road.invalid_direction").withStyle(net.minecraft.ChatFormatting.RED));
                return;
            }

            BlockPos origin = new BlockPos(pkt.originX(), pkt.originY(), pkt.originZ());

            SlopeMode slope = SlopeMode.valueOf(pkt.slopeMode());
            CurveMode curve = CurveMode.valueOf(pkt.curveMode());

            boolean success = SimuKraftCompat.createRoadBuildTask(
                    player, template, origin, dir, pkt.length(),
                    slope, pkt.slopeAngle(), curve, pkt.curvature(), pkt.arcRadius());

            if (success) {
                player.sendSystemMessage(Component.translatable("command.simukraftextra.road.created", template.displayName(), pkt.length()).withStyle(net.minecraft.ChatFormatting.GREEN));
            } else {
                player.sendSystemMessage(Component.translatable("command.simukraftextra.road.create_failed").withStyle(net.minecraft.ChatFormatting.RED));
            }
        });
    }

    public static void send(String templateId, BlockPos origin, Direction direction, int length,
                             SlopeMode slopeMode, double slopeAngle, CurveMode curveMode,
                             double curvature, double arcRadius) {
        net.minecraft.client.Minecraft.getInstance().getConnection().send(
            new CreateRoadTaskPacket(templateId, origin.getX(), origin.getY(), origin.getZ(),
                    direction.getName(), length,
                    slopeMode.name(), slopeAngle, curveMode.name(), curvature, arcRadius)
        );
    }
}
