package io.github.shiroha23.rpsideas.spell.trick;

import io.github.shiroha23.rpsideas.RPSIdeas;
import io.github.shiroha23.rpsideas.config.RPSConfig;
import io.github.shiroha23.rpsideas.entity.HailEntity;
import io.github.shiroha23.rpsideas.network.ModNetwork;
import io.github.shiroha23.rpsideas.spell.base.RPSErrors;
import io.github.shiroha23.rpsideas.spell.base.RPSParams;
import io.github.shiroha23.rpsideas.spell.base.RPSSpellHelpers;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import vazkii.psi.api.cad.CADComponentLookup;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.EnumSpellStat;
import vazkii.psi.api.spell.Spell;
import vazkii.psi.api.spell.SpellCompilationException;
import vazkii.psi.api.spell.SpellContext;
import vazkii.psi.api.spell.SpellMetadata;
import vazkii.psi.api.spell.SpellParam;
import vazkii.psi.api.spell.SpellRuntimeException;
import vazkii.psi.api.spell.StatLabel;
import vazkii.psi.api.spell.param.ParamAny;
import vazkii.psi.api.spell.param.ParamNumber;
import vazkii.psi.api.spell.param.ParamVector;
import vazkii.psi.api.spell.piece.PieceTrick;

import java.util.List;
import java.util.Objects;

/** Tricks that create things in the world or affect what clients see and hear. */
@EventBusSubscriber(modid = RPSIdeas.MOD_ID)
public final class PieceWorldTricks {

    /** Persistent-data key holding the game time when a conjured text display disappears. */
    private static final String TEXT_EXPIRY = "rpsideas:expires";

    private PieceWorldTricks() {}

    /** Removes conjured text once its time is up. */
    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Pre event) {
        if (event.getEntity() instanceof Display.TextDisplay display && !display.level().isClientSide()
                && display.getPersistentData().contains(TEXT_EXPIRY)
                && display.level().getGameTime() >= display.getPersistentData().getLong(TEXT_EXPIRY)) {
            display.discard();
        }
    }

    /** Summons a hailstone that floats or falls depending on its power, and hurts what it hits. */
    public static class SummonHail extends PieceTrick {

        private static final float POWER_DIVISOR = 5F;
        private SpellParam<Vector3> position;
        private SpellParam<Number> power;

        public SummonHail(Spell spell) {
            super(spell);
            setStatLabel(EnumSpellStat.POTENCY, new StatLabel(RPSParams.POWER, true).square().mul(0.8).add(20));
            setStatLabel(EnumSpellStat.COST, new StatLabel(RPSParams.POWER, true).square().mul(6).add(150));
        }

        @Override
        public void initParams() {
            addParam(position = new ParamVector(SpellParam.GENERIC_NAME_POSITION, SpellParam.RED, false, false));
            addParam(power = new ParamNumber(RPSParams.POWER, SpellParam.BLUE, false, true));
        }

        @Override
        public void addToMetadata(SpellMetadata meta) throws SpellCompilationException {
            super.addToMetadata(meta);
            double mass = RPSSpellHelpers.ensurePositiveAndNonzero(this, power, 0) / POWER_DIVISOR;
            meta.addStat(EnumSpellStat.COST, (int) multiplySafe(Math.max(1, mass), mass, 150));
            meta.addStat(EnumSpellStat.POTENCY, (int) Math.ceil(multiplySafe(Math.max(1, mass), mass, 20)));
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            float mass = (float) (RPSSpellHelpers.getNumber(this, context, power, 0.5) / POWER_DIVISOR);
            Vector3 pos = RPSSpellHelpers.getVector(this, context, position, true);
            Level level = context.caster.level();
            level.addFreshEntity(new HailEntity(level, context.caster, pos.toVec3D(), mass,
                    PieceConjureTricks.colorizer(context)));
            return null;
        }
    }

    /** Shows floating text (up to 32 characters) in the CAD's colour for a while. */
    public static class ConjureText extends PieceTrick {

        private static final int MAX_LENGTH = 32;
        private SpellParam<Vector3> position;
        private SpellParam<SpellParam.Any> text;
        private SpellParam<Number> time;

        public ConjureText(Spell spell) {
            super(spell);
            setStatLabel(EnumSpellStat.POTENCY, new StatLabel(SpellParam.GENERIC_NAME_TIME, true).mul(0.05));
        }

        @Override
        public void initParams() {
            addParam(position = new ParamVector(SpellParam.GENERIC_NAME_POSITION, SpellParam.RED, false, false));
            addParam(text = new ParamAny(RPSParams.TEXT, SpellParam.BLUE, false));
            addParam(time = new ParamNumber(SpellParam.GENERIC_NAME_TIME, SpellParam.CYAN, false, true));
        }

        @Override
        public void addToMetadata(SpellMetadata meta) throws SpellCompilationException {
            super.addToMetadata(meta);
            double ticks = RPSSpellHelpers.ensurePositiveAndNonzero(this, time, 0);
            meta.addStat(EnumSpellStat.POTENCY, (int) (Math.min(ticks, RPSConfig.get(RPSConfig.SERVER.conjuredTextMaxTicks)) / 20));
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            Vector3 pos = RPSSpellHelpers.getVector(this, context, position, true);
            String value = Objects.toString(getParamValue(context, text));
            int ticks = (int) RPSSpellHelpers.getBoundedNumber(this, context, time, RPSConfig.get(RPSConfig.SERVER.conjuredTextMaxTicks));
            if (value.length() > MAX_LENGTH) {
                throw new SpellRuntimeException(RPSErrors.TEXT);
            }
            if (value.isBlank()) {
                throw new SpellRuntimeException(SpellRuntimeException.NULL_TARGET);
            }
            Level level = context.caster.level();
            Display.TextDisplay display = EntityType.TEXT_DISPLAY.create(level);
            if (display == null) {
                return null;
            }
            int color = CADComponentLookup.color(level.registryAccess(), PieceConjureTricks.colorizer(context));
            Component component = Component.literal(value)
                    .withStyle(style -> style.withColor(TextColor.fromRgb(color & 0xFFFFFF)));
            display.moveTo(pos.x, pos.y, pos.z);
            CompoundTag tag = display.saveWithoutId(new CompoundTag());
            tag.putString(Display.TextDisplay.TAG_TEXT, Component.Serializer.toJson(component, level.registryAccess()));
            tag.putString(Display.TAG_BILLBOARD, Display.BillboardConstraints.CENTER.getSerializedName());
            tag.putInt("background", 0);
            display.load(tag);
            display.getPersistentData().putLong(TEXT_EXPIRY, level.getGameTime() + ticks);
            level.addFreshEntity(display);
            return null;
        }
    }

    /** Launches a firework that bursts in the CAD's colour after about {@code time} ticks. */
    public static class Firework extends PieceTrick {

        private SpellParam<Vector3> position;
        private SpellParam<Number> time;

        public Firework(Spell spell) {
            super(spell);
            setStatLabel(EnumSpellStat.COST, new StatLabel(SpellParam.GENERIC_NAME_TIME, true).mul(10));
        }

        @Override
        public void initParams() {
            addParam(position = new ParamVector(SpellParam.GENERIC_NAME_POSITION, SpellParam.BLUE, false, false));
            addParam(time = new ParamNumber(SpellParam.GENERIC_NAME_TIME, SpellParam.RED, false, false));
        }

        @Override
        public void addToMetadata(SpellMetadata meta) throws SpellCompilationException {
            super.addToMetadata(meta);
            double ticks = RPSSpellHelpers.evaluateNumber(this, time, 0);
            if (ticks < 0) {
                throw new SpellCompilationException(SpellCompilationException.NON_POSITIVE_VALUE, x, y);
            }
            meta.addStat(EnumSpellStat.COST, (int) multiplySafe(ticks, 10));
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            Vector3 pos = RPSSpellHelpers.getVector(this, context, position, true);
            int ticks = Math.min((int) RPSSpellHelpers.getNumber(this, context, time, 0), 200);
            Level level = context.caster.level();
            int color = CADComponentLookup.color(level.registryAccess(), PieceConjureTricks.colorizer(context)) & 0xFFFFFF;

            double roll = level.random.nextDouble();
            FireworkExplosion.Shape shape = roll > 0.9 ? FireworkExplosion.Shape.STAR
                    : roll > 0.25 ? FireworkExplosion.Shape.SMALL_BALL : FireworkExplosion.Shape.LARGE_BALL;
            boolean special = level.random.nextDouble() < 0.05;
            boolean twinkle = special && level.random.nextBoolean();
            FireworkExplosion explosion = new FireworkExplosion(shape, IntList.of(color), IntList.of(),
                    special && !twinkle, twinkle);
            ItemStack stack = new ItemStack(Items.FIREWORK_ROCKET);
            stack.set(DataComponents.FIREWORKS, new Fireworks(1, List.of(explosion)));

            FireworkRocketEntity rocket = new FireworkRocketEntity(level, context.caster, pos.x, pos.y, pos.z, stack);
            CompoundTag tag = rocket.saveWithoutId(new CompoundTag());
            tag.putInt("LifeTime", Math.max(ticks, 1));
            rocket.load(tag);
            level.addFreshEntity(rocket);
            return null;
        }
    }

    /** Muffles sounds around a position for everyone in the dimension. */
    public static class Silence extends PieceTrick {

        private SpellParam<Number> volume;
        private SpellParam<Number> time;
        private SpellParam<Vector3> position;
        private SpellParam<Number> radius;

        public Silence(Spell spell) {
            super(spell);
        }

        @Override
        public void initParams() {
            addParam(volume = new ParamNumber(SpellParam.GENERIC_NAME_VOLUME, SpellParam.RED, true, false));
            addParam(time = new ParamNumber(SpellParam.GENERIC_NAME_TIME, SpellParam.BLUE, true, true));
            addParam(position = new ParamVector(SpellParam.GENERIC_NAME_POSITION, SpellParam.GREEN, false, false));
            addParam(radius = new ParamNumber(SpellParam.GENERIC_NAME_RADIUS, SpellParam.YELLOW, true, true));
        }

        @Override
        public void addToMetadata(SpellMetadata meta) throws SpellCompilationException {
            super.addToMetadata(meta);
            RPSSpellHelpers.ensurePositiveAndNonzero(this, time, 400);
            double vol = RPSSpellHelpers.evaluateNumber(this, volume, 0);
            double rad = RPSSpellHelpers.ensurePositiveAndNonzero(this, radius, 1);
            if (vol < 0 || vol > 1) {
                throw new SpellCompilationException(RPSErrors.VOLUME, x, y);
            }
            if (rad > RPSConfig.get(RPSConfig.SERVER.silenceMaxRadius)) {
                throw new SpellCompilationException(RPSErrors.RADIUS, x, y);
            }
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            float vol = (float) RPSSpellHelpers.getNumber(this, context, volume, 0);
            int ticks = (int) Math.min(RPSSpellHelpers.getNumber(this, context, time, 400), RPSConfig.get(RPSConfig.SERVER.silenceMaxTicks));
            int rad = (int) Math.min(RPSSpellHelpers.getNumber(this, context, radius, 1), RPSConfig.get(RPSConfig.SERVER.silenceMaxRadius));
            Vector3 pos = RPSSpellHelpers.getVector(this, context, position, true);
            if (context.caster.level() instanceof ServerLevel level) {
                PacketDistributor.sendToPlayersInDimension(level,
                        new ModNetwork.Silence(pos.toBlockPos(), rad, vol, level.getGameTime() + ticks));
            }
            return null;
        }
    }

    /** Moves the caster's camera along a ray for a few seconds. */
    public static class Clairvoyance extends PieceTrick {

        private SpellParam<Number> time;
        private SpellParam<Vector3> ray;
        private SpellParam<Number> distance;

        public Clairvoyance(Spell spell) {
            super(spell);
        }

        @Override
        public void initParams() {
            addParam(time = new ParamNumber(SpellParam.GENERIC_NAME_TIME, SpellParam.GREEN, false, true));
            addParam(ray = new ParamVector(SpellParam.GENERIC_NAME_RAY, SpellParam.YELLOW, false, false));
            addParam(distance = new ParamNumber(SpellParam.GENERIC_NAME_DISTANCE, SpellParam.BLUE, false, true));
        }

        @Override
        public void addToMetadata(SpellMetadata meta) throws SpellCompilationException {
            super.addToMetadata(meta);
            double seconds = RPSSpellHelpers.ensurePositiveAndNonzero(this, time, 0);
            double dist = RPSSpellHelpers.ensurePositiveAndNonzero(this, distance, 0);
            if (dist >= SpellContext.MAX_DISTANCE) {
                throw new SpellCompilationException(RPSErrors.RADIUS, x, y);
            }
            meta.addStat(EnumSpellStat.COST, (int) multiplySafe(dist, dist, seconds, 5));
            meta.addStat(EnumSpellStat.POTENCY, (int) multiplySafe(dist, seconds, 1.5));
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            double seconds = RPSSpellHelpers.getNumber(this, context, time, 0);
            Vector3 rayVal = RPSSpellHelpers.getVector(this, context, ray, false);
            if (rayVal.isZero()) {
                throw new SpellRuntimeException(SpellRuntimeException.NULL_VECTOR);
            }
            double dist = RPSSpellHelpers.getBoundedNumber(this, context, distance, SpellContext.MAX_DISTANCE);
            Vec3 offset = rayVal.copy().normalize().multiply(dist).toVec3D();
            if (context.caster instanceof ServerPlayer player) {
                PacketDistributor.sendToPlayer(player, new ModNetwork.Clairvoyance((int) (seconds * 20), offset));
            }
            return null;
        }
    }
}
