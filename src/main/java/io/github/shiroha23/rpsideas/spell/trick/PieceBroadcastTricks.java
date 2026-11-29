package io.github.shiroha23.rpsideas.spell.trick;

import io.github.shiroha23.rpsideas.spell.base.RPSErrors;
import io.github.shiroha23.rpsideas.spell.base.RPSParams;
import io.github.shiroha23.rpsideas.spell.base.RPSSpellHelpers;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.EnumSpellStat;
import vazkii.psi.api.spell.Spell;
import vazkii.psi.api.spell.SpellCompilationException;
import vazkii.psi.api.spell.SpellContext;
import vazkii.psi.api.spell.SpellMetadata;
import vazkii.psi.api.spell.SpellParam;
import vazkii.psi.api.spell.SpellRuntimeException;
import vazkii.psi.api.spell.StatLabel;
import vazkii.psi.api.spell.param.ParamNumber;
import vazkii.psi.api.spell.param.ParamVector;
import vazkii.psi.api.spell.piece.PieceSelector;
import vazkii.psi.api.spell.piece.PieceTrick;
import vazkii.psi.common.core.handler.PlayerData;
import vazkii.psi.common.core.handler.PlayerDataHandler;

import java.util.List;
import java.util.UUID;

/**
 * Inter-CAD messaging. Broadcast writes a number on a channel into the Psi data of every nearby player
 * holding a CAD; Receive Transmission reads it back. A caster's new broadcast clears the value its
 * previous broadcast left behind, if nobody has overwritten it since.
 */
public final class PieceBroadcastTricks {

    private static final String CHANNEL_PREFIX = "rpsideas:";
    private static final String LAST_RECEIVERS = "rpsideas:BroadcastedToWhat";
    private static final String LAST_CHANNEL = "rpsideas:BroadcastedChannel";
    private static final String LAST_SIGNAL = "rpsideas:BroadcastedSignal";
    private static final String CONTEXT_KEY = "rpsideas:BroadcastAny";

    private PieceBroadcastTricks() {}

    static String channelKey(int channel) {
        return CHANNEL_PREFIX + channel;
    }

    public static class Broadcast extends PieceTrick {

        private SpellParam<Number> channel;
        private SpellParam<Number> radius;
        private SpellParam<Vector3> position;
        private SpellParam<Number> signal;

        public Broadcast(Spell spell) {
            super(spell);
            setStatLabel(EnumSpellStat.POTENCY, new StatLabel(5));
            setStatLabel(EnumSpellStat.COST, new StatLabel(SpellParam.GENERIC_NAME_RADIUS, true).mul(5));
        }

        @Override
        public void initParams() {
            addParam(channel = new ParamNumber(RPSParams.CHANNEL, SpellParam.RED, true, true));
            addParam(radius = new ParamNumber(SpellParam.GENERIC_NAME_RADIUS, SpellParam.GREEN, false, true));
            addParam(position = new ParamVector(SpellParam.GENERIC_NAME_POSITION, SpellParam.BLUE, false, false));
            addParam(signal = new ParamNumber(SpellParam.GENERIC_NAME_NUMBER, SpellParam.YELLOW, false, false));
        }

        @Override
        public void addToMetadata(SpellMetadata meta) throws SpellCompilationException {
            super.addToMetadata(meta);
            double rad = RPSSpellHelpers.ensurePositiveAndNonzero(this, radius, SpellContext.MAX_DISTANCE);
            if (RPSSpellHelpers.evaluateNumber(this, channel, 0) < 0) {
                throw new SpellCompilationException(SpellCompilationException.NON_POSITIVE_VALUE, x, y);
            }
            meta.addStat(EnumSpellStat.COST, (int) multiplySafe(Math.min(rad, SpellContext.MAX_DISTANCE), 5));
            meta.addStat(EnumSpellStat.POTENCY, 5);
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            // One broadcast per cast
            if (context.customData.containsKey(CONTEXT_KEY)) {
                return null;
            }
            context.customData.put(CONTEXT_KEY, true);

            Vector3 pos = RPSSpellHelpers.getVector(this, context, position, true);
            double rad = RPSSpellHelpers.getBoundedNumber(this, context, radius, SpellContext.MAX_DISTANCE);
            int channelVal = (int) RPSSpellHelpers.getNumber(this, context, channel, 0);
            double signalVal = RPSSpellHelpers.getNumber(this, context, signal, 0);

            Level level = context.caster.level();
            AABB area = new AABB(pos.x - rad, pos.y - rad, pos.z - rad, pos.x + rad, pos.y + rad, pos.z + rad);
            List<Player> receivers = level.getEntitiesOfClass(Player.class, area,
                    p -> p != context.caster && context.isInRadius(p) && !PsiAPI.getPlayerCAD(p).isEmpty());
            if (receivers.isEmpty()) {
                return null;
            }
            PlayerData casterData = PlayerDataHandler.get(context.caster);
            clearPrevious(level, casterData.getCustomData());

            String key = channelKey(channelVal);
            ListTag sentTo = new ListTag();
            for (Player receiver : receivers) {
                PlayerData data = PlayerDataHandler.get(receiver);
                data.getCustomData().putDouble(key, signalVal);
                data.save();
                sentTo.add(NbtUtils.createUUID(receiver.getUUID()));
            }
            CompoundTag casterTag = casterData.getCustomData();
            casterTag.put(LAST_RECEIVERS, sentTo);
            casterTag.putInt(LAST_CHANNEL, channelVal);
            casterTag.putDouble(LAST_SIGNAL, signalVal);
            casterData.save();
            return null;
        }

        private static void clearPrevious(Level level, CompoundTag casterTag) {
            if (!casterTag.contains(LAST_RECEIVERS) || !casterTag.contains(LAST_CHANNEL)) {
                return;
            }
            String key = channelKey(casterTag.getInt(LAST_CHANNEL));
            double signal = casterTag.getDouble(LAST_SIGNAL);
            for (Tag entry : casterTag.getList(LAST_RECEIVERS, Tag.TAG_INT_ARRAY)) {
                UUID id = NbtUtils.loadUUID(entry);
                Player player = level.getPlayerByUUID(id);
                if (player != null) {
                    PlayerData data = PlayerDataHandler.get(player);
                    if (data.getCustomData().contains(key) && data.getCustomData().getDouble(key) == signal) {
                        data.getCustomData().remove(key);
                        data.save();
                    }
                }
            }
        }
    }

    /** The last number broadcast to the caster on a channel. */
    public static class Transmission extends PieceSelector {

        private SpellParam<Number> channel;

        public Transmission(Spell spell) {
            super(spell);
        }

        @Override
        public void initParams() {
            addParam(channel = new ParamNumber(RPSParams.CHANNEL, SpellParam.RED, true, true));
        }

        @Override
        public void addToMetadata(SpellMetadata meta) throws SpellCompilationException {
            super.addToMetadata(meta);
            if (RPSSpellHelpers.evaluateNumber(this, channel, 0) < 0) {
                throw new SpellCompilationException(SpellCompilationException.NON_POSITIVE_VALUE, x, y);
            }
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            String key = channelKey((int) RPSSpellHelpers.getNumber(this, context, channel, 0));
            CompoundTag data = PlayerDataHandler.get(context.caster).getCustomData();
            if (!data.contains(key)) {
                throw new SpellRuntimeException(RPSErrors.NO_MESSAGE);
            }
            return data.getDouble(key);
        }

        @Override
        public Class<?> getEvaluationType() {
            return Double.class;
        }
    }
}
