package io.github.shiroha23.rpsideas.entity;

import io.github.shiroha23.rpsideas.registry.ModEntities;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import vazkii.psi.api.cad.CADComponentLookup;
import vazkii.psi.api.internal.PsiRenderHelper;
import vazkii.psi.common.client.PsiClientRuntime;

/**
 * A hailstone conjured by Trick: Summon Hail. Light hailstones float, heavier ones fall. While nearly
 * still they grow "bonus mass"; moving fast melts it again. Damage grows with speed and mass.
 */
public class HailEntity extends ThrowableProjectile {

    private static final EntityDataAccessor<Float> MASS = SynchedEntityData.defineId(HailEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<ItemStack> COLORIZER = SynchedEntityData.defineId(HailEntity.class, EntityDataSerializers.ITEM_STACK);

    private static final String TAG_MASS = "mass";
    private static final String TAG_COLORIZER = "colorizer";
    private static final String TAG_TIME_ALIVE = "timeAlive";
    private static final String TAG_BONUS_MASS = "bonusMass";
    private static final byte EVENT_BURST = 3;

    private static final int MAX_ALIVE = 600;
    private static final float DRAG = 0.99F;
    private static final float GRAVITY = 0.03F;
    /** Speed the hailstone can move at without losing bonus mass. */
    private static final float STABLE_VELOCITY = 1.5F;
    /** Bonus mass gained per tick while still, out of 1000. */
    private static final float GAIN = 50F;
    /** Bonus mass lost per tick for each unit of speed above the stable speed. */
    private static final float MELT = 5F;
    private static final float BONUS_MASS_ADDITIVE = 0.75F;
    private static final float BONUS_MASS_MULTIPLIER = 0.25F;
    /** At or below this mass there is no gravity. */
    private static final float FLOATING_MASS = 0.75F;
    /** At or above this mass there is only gravity. */
    private static final float GRAVITY_MASS = 1F;
    private static final double MELTING_SPEED = 75;

    private int bonusMass;
    private int timeAlive;

    public HailEntity(EntityType<? extends HailEntity> type, Level level) {
        super(type, level);
    }

    public HailEntity(Level level, LivingEntity owner, Vec3 pos, float mass, ItemStack colorizer) {
        super(ModEntities.HAIL.get(), level);
        setOwner(owner);
        setPos(pos);
        entityData.set(MASS, mass);
        entityData.set(COLORIZER, colorizer.copy());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(MASS, 0F);
        builder.define(COLORIZER, ItemStack.EMPTY);
    }

    public float getMass() {
        return entityData.get(MASS);
    }

    public int getColor() {
        return CADComponentLookup.color(level().registryAccess(), entityData.get(COLORIZER));
    }

    private float bonusMassPercent() {
        return bonusMass / 1000F;
    }

    @Override
    protected double getDefaultGravity() {
        return 0;
    }

    @Override
    public void tick() {
        super.tick();
        if (isRemoved()) {
            return;
        }
        if (level().isClientSide()) {
            trailParticles();
            return;
        }
        Vec3 motion = getDeltaMovement();
        double speed = motion.length();
        if (timeAlive++ >= MAX_ALIVE || speed > MELTING_SPEED) {
            burst();
            return;
        }

        bonusMass += (int) (Math.max(GAIN * (1 - speed / STABLE_VELOCITY), 0) - Math.max(MELT * (speed - STABLE_VELOCITY), 0));
        bonusMass = Math.clamp(bonusMass, 0, 1000);

        float mass = getMass() + GRAVITY_MASS * bonusMassPercent();
        double fall = Math.clamp(getMass(), 0.5, 2) * GRAVITY;
        if (mass <= FLOATING_MASS) {
            motion = motion.scale(DRAG);
        } else if (mass >= GRAVITY_MASS) {
            motion = motion.subtract(0, fall, 0);
        } else {
            float ratio = Math.clamp((mass - FLOATING_MASS) / (GRAVITY_MASS - FLOATING_MASS), 0, 1);
            motion = motion.scale(DRAG + (1 - DRAG) * ratio).subtract(0, ratio * fall, 0);
        }
        setDeltaMovement(motion);
    }

    private float damage() {
        float bonus = bonusMassPercent();
        double effectiveMass = getMass() * (1 + BONUS_MASS_MULTIPLIER * bonus) + BONUS_MASS_ADDITIVE * bonus;
        return (float) Math.ceil(Math.sqrt(getDeltaMovement().length()) * Math.sqrt(effectiveMass) * 6.5) + 1;
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (level().isClientSide()) {
            return;
        }
        Entity target = result.getEntity();
        Entity owner = getOwner();
        DamageSource source = damageSources().indirectMagic(this, owner);
        target.hurt(source, damage());
        burst();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (level().isClientSide()) {
            return;
        }
        Direction side = result.getDirection();
        if (level().getBlockState(result.getBlockPos()).isFaceSturdy(level(), result.getBlockPos(), side)) {
            burst();
        }
    }

    private void burst() {
        level().broadcastEntityEvent(this, EVENT_BURST);
        discard();
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_BURST) {
            burstParticles();
        } else {
            super.handleEntityEvent(id);
        }
    }

    private void trailParticles() {
        int color = getColor();
        float r = PsiRenderHelper.r(color) / 255F;
        float g = PsiRenderHelper.g(color) / 255F;
        float b = PsiRenderHelper.b(color) / 255F;
        float size = 0.15F + 0.1F * Math.min(getMass(), 2);
        PsiClientRuntime.wisp(level(), getX(), getY() + getBbHeight() / 2, getZ(), r, g, b, size, 0, 0, 0, 0.5F);
    }

    private void burstParticles() {
        int color = getColor();
        float r = PsiRenderHelper.r(color) / 255F;
        float g = PsiRenderHelper.g(color) / 255F;
        float b = PsiRenderHelper.b(color) / 255F;
        for (int i = 0; i < 40; i++) {
            double theta = random.nextDouble() * Math.PI * 2;
            double phi = Math.acos(2 * random.nextDouble() - 1);
            float mx = (float) (Math.sin(phi) * Math.cos(theta)) * 0.15F;
            float my = (float) Math.cos(phi) * 0.15F;
            float mz = (float) (Math.sin(phi) * Math.sin(theta)) * 0.15F;
            PsiClientRuntime.sparkle(level(), getX(), getY(), getZ(), r, g, b, mx, my, mz, 1.2F, 12);
        }
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat(TAG_MASS, getMass());
        tag.putInt(TAG_TIME_ALIVE, timeAlive);
        tag.putInt(TAG_BONUS_MASS, bonusMass);
        ItemStack colorizer = entityData.get(COLORIZER);
        if (!colorizer.isEmpty()) {
            tag.put(TAG_COLORIZER, colorizer.save(registryAccess()));
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(MASS, tag.getFloat(TAG_MASS));
        timeAlive = tag.getInt(TAG_TIME_ALIVE);
        bonusMass = tag.getInt(TAG_BONUS_MASS);
        entityData.set(COLORIZER, tag.contains(TAG_COLORIZER)
                ? ItemStack.parseOptional(registryAccess(), tag.getCompound(TAG_COLORIZER))
                : ItemStack.EMPTY);
    }
}
