package com.sim.u.kraft.extra.resurrection;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public final class GrimReaperEntity extends Monster {
    private static final int TELEPORT_INTERVAL = 40;
    private static final int TELEPORT_RANGE = 8;
    private int teleportTimer;

    public GrimReaperEntity(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
        this.setCustomName(Component.translatable("entity.simukraftextra.grim_reaper"));
        this.setCustomNameVisible(true);
        this.setPersistenceRequired();
        this.teleportTimer = 0;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 400.0D)
                .add(Attributes.ATTACK_DAMAGE, 15.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.6D)
                .add(Attributes.FOLLOW_RANGE, 64.0D)
                .add(Attributes.ARMOR, 8.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0D, false));
        this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && this.getTarget() != null) {
            teleportTimer++;
            if (teleportTimer >= TELEPORT_INTERVAL && canTeleport()) {
                teleportToPlayerBehind();
                teleportTimer = 0;
            }
        }
    }

    private boolean canTeleport() {
        LivingEntity target = this.getTarget();
        if (target == null) {
            return false;
        }
        double distance = this.distanceTo(target);
        return distance > 3 && distance <= TELEPORT_RANGE;
    }

    private void teleportToPlayerBehind() {
        LivingEntity target = this.getTarget();
        if (target == null || !(level() instanceof ServerLevel serverLevel)) {
            return;
        }
        Vec3 look = target.getLookAngle().normalize();
        double behindX = target.getX() - look.x() * 2.0D;
        double behindY = target.getY() + 1.0D;
        double behindZ = target.getZ() - look.z() * 2.0D;
        if (isSafeToTeleport(serverLevel, behindX, behindY, behindZ)) {
            serverLevel.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY(), this.getZ(), 20, 0.5D, 1.0D, 0.5D, 0.1D);
            serverLevel.playSound(null, this.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 0.8F);
            this.moveTo(behindX, behindY, behindZ, this.getYRot(), this.getXRot());
            serverLevel.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY(), this.getZ(), 20, 0.5D, 1.0D, 0.5D, 0.1D);
            serverLevel.playSound(null, this.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 0.8F);
        }
    }

    private boolean isSafeToTeleport(ServerLevel level, double x, double y, double z) {
        return level.noCollision(this, new net.minecraft.world.phys.AABB(x - 0.5D, y, z - 0.5D, x + 0.5D, y + 2.0D, z + 0.5D));
    }

    @Override
    public boolean isInvulnerableTo(DamageSource damageSource) {
        if (damageSource.is(DamageTypes.ARROW)) {
            return true;
        }
        if (damageSource.is(DamageTypes.MOB_ATTACK) && damageSource.getEntity() instanceof Player) {
            return false;
        }
        return super.isInvulnerableTo(damageSource);
    }

    @Override
    public boolean canBeAffected(net.minecraft.world.effect.MobEffectInstance effectInstance) {
        return false;
    }

    private Player findNearestPlayer() {
        if (!(level() instanceof ServerLevel serverLevel)) {
            return null;
        }
        List<net.minecraft.server.level.ServerPlayer> players = serverLevel.getPlayers(player -> this.distanceTo(player) <= 64.0D);
        return players.isEmpty() ? null : players.get(0);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (this.getTarget() == null) {
            Player player = findNearestPlayer();
            if (player != null) {
                this.setTarget(player);
            }
        }
    }

    @Override
    public void playAmbientSound() {
        if (random.nextFloat() < 0.05F) {
            level().playSound(null, this.blockPosition(),
                    SoundEvents.WITHER_AMBIENT, SoundSource.HOSTILE, 0.5F, 0.6F);
        }
    }

    @Override
    protected void dropFromLootTable(net.minecraft.world.damagesource.DamageSource damageSource, boolean recentlyHit) {
        super.dropFromLootTable(damageSource, recentlyHit);
        if (recentlyHit && !level().isClientSide) {
            this.spawnAtLocation(new net.minecraft.world.item.ItemStack(com.sim.u.kraft.extra.SimUKraftExtra.RESURRECTION_WAND.get()));
        }
    }
}
