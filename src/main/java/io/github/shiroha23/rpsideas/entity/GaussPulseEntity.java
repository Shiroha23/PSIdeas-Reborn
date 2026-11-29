package io.github.shiroha23.rpsideas.entity;

import io.github.shiroha23.rpsideas.effect.ModEffects;
import io.github.shiroha23.rpsideas.registry.ModEntities;
import io.github.shiroha23.rpsideas.registry.ModItems;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import vazkii.psi.api.cad.ICADColorizer;
import vazkii.psi.api.internal.PsiRenderHelper;
import vazkii.psi.common.client.PsiClientRuntime;
import vazkii.psi.common.core.handler.PsiSoundHandler;

import java.util.List;

/**
 * The shot of the Gauss Rifle. It flies fast and straight, hurts and shocks what it hits, and bursts
 * when it stops, hurting and shocking everything within 5 blocks. A shot fired with a Gauss Bullet
 * that hits nothing drops the bullet again.
 */
public class GaussPulseEntity extends ThrowableProjectile {

    public enum Ammo {
        /** Fired with Psi only. */
        PSI(ICADColorizer.DEFAULT_SPELL_COLOR & 0xFFFFFF, 2F, 100, false),
        /** A bullet shot that already hit something, or a creative bullet shot. */
        DEPLETED(0xB87333, 8F, 25, false),
        /** Fired with a Gauss Bullet. */
        AMMO(0xB87333, 8F, 25, true),
        /** Fired without enough Psi left. */
        BLOOD(0xFF0000, 10F, 100, false);

        public final int color;
        public final float damage;
        public final int shockDuration;
        public final boolean dropsItem;

        Ammo(int color, float damage, int shockDuration, boolean dropsItem) {
            this.color = color;
            this.damage = damage;
            this.shockDuration = shockDuration;
            this.dropsItem = dropsItem;
        }
    }

    private static final EntityDataAccessor<Byte> AMMO = SynchedEntityData.defineId(GaussPulseEntity.class, EntityDataSerializers.BYTE);
    private static final int MAX_ALIVE = 600;
    private static final byte EVENT_BURST = 3;

    @Nullable
    private Direction ejectFacing;

    public GaussPulseEntity(EntityType<? extends GaussPulseEntity> type, Level level) {
        super(type, level);
    }

    public GaussPulseEntity(Level level, LivingEntity shooter, Ammo ammo) {
        super(ModEntities.GAUSS_PULSE.get(), shooter, level);
        setAmmo(ammo);
        shootFromRotation(shooter, shooter.getXRot(), shooter.getYRot(), 0F, 4.5F, 0F);
        // Do not inherit the shooter's own movement
        Vec3 own = shooter.getDeltaMovement();
        setDeltaMovement(getDeltaMovement().subtract(own.x, shooter.onGround() ? 0 : own.y, own.z));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(AMMO, (byte) Ammo.PSI.ordinal());
    }

    public Ammo getAmmo() {
        return Ammo.values()[Math.floorMod(entityData.get(AMMO), Ammo.values().length)];
    }

    public void setAmmo(Ammo ammo) {
        entityData.set(AMMO, (byte) ammo.ordinal());
    }

    @Override
    protected double getDefaultGravity() {
        return 0;
    }

    @Override
    public void tick() {
        Vec3 before = position();
        super.tick();
        if (isRemoved()) {
            return;
        }
        if (level().isClientSide()) {
            sparkle(4, getDeltaMovement().normalize());
            return;
        }
        // Stops when it lives too long or barely moves any more
        if (tickCount > MAX_ALIVE || position().distanceToSqr(before) < 1) {
            burst();
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (level().isClientSide()) {
            return;
        }
        Entity target = result.getEntity();
        if (target == getOwner()) {
            return;
        }
        if (getAmmo() == Ammo.AMMO) {
            setAmmo(Ammo.DEPLETED);
        }
        target.hurt(damageSources().indirectMagic(this, getOwner()), getAmmo().damage);
        if (target instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(ModEffects.PSISHOCK, getAmmo().shockDuration));
        }
        if (!(target instanceof EnderMan)) {
            setPos(result.getLocation());
            burst();
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (level().isClientSide()) {
            return;
        }
        setPos(result.getLocation());
        ejectFacing = result.getDirection();
        burst();
    }

    private void burst() {
        if (isRemoved()) {
            return;
        }
        Entity owner = getOwner();
        level().playSound(null, getX(), getY(), getZ(), PsiSoundHandler.compileError.get(), SoundSource.PLAYERS, 1F, 1F);
        List<LivingEntity> near = level().getEntitiesOfClass(LivingEntity.class, new AABB(blockPosition()).inflate(5),
                e -> e != owner && e.distanceToSqr(this) <= 25);
        if (!near.isEmpty() || getAmmo() != Ammo.AMMO) {
            for (LivingEntity entity : near) {
                if (entity instanceof Player || !entity.hasEffect(ModEffects.PSISHOCK)) {
                    entity.addEffect(new MobEffectInstance(ModEffects.PSISHOCK, getAmmo().shockDuration));
                }
                entity.hurt(damageSources().indirectMagic(this, owner), getAmmo().damage);
            }
            level().broadcastEntityEvent(this, EVENT_BURST);
        } else {
            dropBullet();
        }
        discard();
    }

    /** The bullet bounces back off the surface it hit. */
    private void dropBullet() {
        Vec3 motion = getDeltaMovement().normalize().scale(1 / 4.5);
        if (ejectFacing != null) {
            Vec3 normal = Vec3.atLowerCornerOf(ejectFacing.getNormal());
            motion = motion.subtract(normal.scale(2 * motion.dot(normal))).add(normal.scale(0.25));
        } else {
            motion = motion.scale(-1);
        }
        ItemEntity item = new ItemEntity(level(), getX(), getY(), getZ(), new ItemStack(ModItems.GAUSS_BULLET.get()));
        item.setDeltaMovement(motion);
        item.setPickUpDelay(40);
        level().addFreshEntity(item);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_BURST) {
            for (int i = 0; i < 40; i++) {
                double theta = random.nextDouble() * Math.PI * 2;
                double phi = Math.acos(2 * random.nextDouble() - 1);
                sparkle(1, new Vec3(Math.sin(phi) * Math.cos(theta), Math.cos(phi), Math.sin(phi) * Math.sin(theta)));
            }
        } else {
            super.handleEntityEvent(id);
        }
    }

    private void sparkle(int count, Vec3 direction) {
        int color = getAmmo().color;
        float r = PsiRenderHelper.r(color) / 255F;
        float g = PsiRenderHelper.g(color) / 255F;
        float b = PsiRenderHelper.b(color) / 255F;
        for (int i = 0; i < count; i++) {
            Vec3 look = direction.add((random.nextDouble() - 0.5) * 0.6, (random.nextDouble() - 0.5) * 0.6,
                    (random.nextDouble() - 0.5) * 0.6).normalize().scale(0.15);
            PsiClientRuntime.sparkle(level(), getX(), getY(), getZ(), r, g, b,
                    (float) look.x, (float) look.y, (float) look.z, 1.2F, 12);
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte("ammo", (byte) getAmmo().ordinal());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(AMMO, tag.getByte("ammo"));
    }
}
