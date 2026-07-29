package com.sim.u.kraft.extra.resurrection;

import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.UUID;

public final class GrimReaperSummonService {

    private GrimReaperSummonService() {
    }

    public static boolean trySummon(ServerLevel level, BlockPos pos, UUID playerUuid) {
        if (!isNightTime(level)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        if (state.is(Blocks.EMERALD_BLOCK)) {
            return handleEmeraldIgnition(level, pos, playerUuid);
        }
        return false;
    }

    private static boolean isNightTime(ServerLevel level) {
        long time = level.getDayTime() % 24000;
        return time >= 12500 && time <= 23500;
    }

    private static boolean handleEmeraldIgnition(ServerLevel level, BlockPos emeraldPos, UUID playerUuid) {
        if (!isValidSummonStructure(level, emeraldPos)) {
            return false;
        }
        summonGrimReaper(level, emeraldPos);
        return true;
    }

    private static boolean isValidSummonStructure(ServerLevel level, BlockPos emeraldPos) {
        int obsidianCount = 0;
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                if (dx == 0 && dz == 0) continue;
                double distance = Math.sqrt(dx * dx + dz * dz);
                if (distance >= 1 && distance <= 5) {
                    BlockPos checkPos = emeraldPos.offset(dx, 0, dz);
                    if (level.getBlockState(checkPos).is(Blocks.OBSIDIAN)) {
                        obsidianCount++;
                    }
                }
            }
        }
        return obsidianCount >= 4;
    }

    private static void summonGrimReaper(ServerLevel level, BlockPos emeraldPos) {
        level.setBlock(emeraldPos, Blocks.AIR.defaultBlockState(), 3);
        clearSurroundingObsidian(level, emeraldPos);
        level.playSound(null, emeraldPos, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 1.0F, 0.5F);
        level.sendParticles(ParticleTypes.EXPLOSION, emeraldPos.getX() + 0.5D, emeraldPos.getY() + 0.5D, emeraldPos.getZ() + 0.5D, 30, 1.0D, 1.0D, 1.0D, 0.2D);
        level.sendParticles(ParticleTypes.SMOKE, emeraldPos.getX() + 0.5D, emeraldPos.getY() + 1.0D, emeraldPos.getZ() + 0.5D, 50, 0.5D, 2.0D, 0.5D, 0.1D);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, emeraldPos.getX() + 0.5D, emeraldPos.getY() + 0.5D, emeraldPos.getZ() + 0.5D, 20, 0.5D, 1.0D, 0.5D, 0.1D);
        level.getServer().submit(() -> {
            try {
                Thread.sleep(500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            if (!level.isClientSide) {
                GrimReaperEntity grimReaper = SimUKraftExtra.GRIM_REAPER.get().create(level);
                if (grimReaper != null) {
                    grimReaper.moveTo(emeraldPos.getX() + 0.5D, emeraldPos.getY() + 1.0D, emeraldPos.getZ() + 0.5D, 0.0F, 0.0F);
                    level.addFreshEntity(grimReaper);
                    level.playSound(null, grimReaper.getX(), grimReaper.getY(), grimReaper.getZ(),
                            SoundEvents.WITHER_AMBIENT, SoundSource.HOSTILE, 1.0F, 0.5F);
                }
            }
        });
    }

    private static void clearSurroundingObsidian(ServerLevel level, BlockPos emeraldPos) {
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                if (dx == 0 && dz == 0) continue;
                double distance = Math.sqrt(dx * dx + dz * dz);
                if (distance >= 1 && distance <= 5) {
                    BlockPos checkPos = emeraldPos.offset(dx, 0, dz);
                    if (level.getBlockState(checkPos).is(Blocks.OBSIDIAN)) {
                        level.setBlock(checkPos, Blocks.AIR.defaultBlockState(), 3);
                        level.sendParticles(ParticleTypes.SMOKE, checkPos.getX() + 0.5D, checkPos.getY() + 0.5D, checkPos.getZ() + 0.5D, 5, 0.2D, 0.2D, 0.2D, 0.1D);
                    }
                }
            }
        }
    }
}
