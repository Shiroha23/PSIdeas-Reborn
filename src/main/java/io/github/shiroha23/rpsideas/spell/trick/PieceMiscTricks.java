package io.github.shiroha23.rpsideas.spell.trick;

import io.github.shiroha23.rpsideas.spell.base.RPSSpellHelpers;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.CompiledSpell;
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
import vazkii.psi.common.network.PsiNetwork;
import vazkii.psi.common.network.message.MessageSpamlessChat;

import java.util.ArrayList;
import java.util.List;

/** Inventory, flow control and debug tricks. */
public final class PieceMiscTricks {

    private PieceMiscTricks() {}

    /** Repairs one durability point of the casting tool, or of the target slot item, if it is socketable. */
    public static class Repair extends PieceTrick {

        public Repair(Spell spell) {
            super(spell);
            setStatLabel(EnumSpellStat.POTENCY, new StatLabel(3));
            setStatLabel(EnumSpellStat.COST, new StatLabel(600));
        }

        @Override
        public void addToMetadata(SpellMetadata meta) throws SpellCompilationException {
            super.addToMetadata(meta);
            meta.addStat(EnumSpellStat.POTENCY, 3);
            meta.addStat(EnumSpellStat.COST, 600);
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            if (!repair(context.tool)) {
                repair(context.caster.getInventory().getItem(context.getTargetSlot()));
            }
            return null;
        }

        /** Returns false when there was no item to look at. */
        private static boolean repair(ItemStack stack) {
            if (stack.isEmpty()) {
                return false;
            }
            if (stack.isDamageableItem() && stack.isDamaged() && ISocketable.isSocketable(stack)) {
                stack.setDamageValue(stack.getDamageValue() - 1);
            }
            return true;
        }
    }

    /** Sets the target slot to the inventory slot holding the item form of the block at a position. */
    public static class SlotMatch extends PieceTrick {

        private SpellParam<Vector3> position;

        public SlotMatch(Spell spell) {
            super(spell);
            setStatLabel(EnumSpellStat.COMPLEXITY, new StatLabel(2));
        }

        @Override
        public void initParams() {
            addParam(position = new ParamVector(SpellParam.GENERIC_NAME_POSITION, SpellParam.RED, false, false));
        }

        @Override
        public void addToMetadata(SpellMetadata meta) throws SpellCompilationException {
            super.addToMetadata(meta);
            meta.addStat(EnumSpellStat.COMPLEXITY, 1);
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            BlockPos pos = RPSSpellHelpers.getBlockPos(this, context, position);
            Item item = context.caster.level().getBlockState(pos).getBlock().asItem();
            Inventory inventory = context.caster.getInventory();
            for (int i = 0; i < inventory.items.size(); i++) {
                ItemStack stack = inventory.items.get(i);
                if (!stack.isEmpty() && stack.is(item)) {
                    context.customTargetSlot = true;
                    context.targetSlot = i;
                    break;
                }
            }
            return null;
        }
    }

    /** If the input is between -1 and 1, skips the next trick in the spell. */
    public static class SuppressNextTrick extends PieceTrick {

        private SpellParam<Number> target;

        public SuppressNextTrick(Spell spell) {
            super(spell);
            setStatLabel(EnumSpellStat.COMPLEXITY, new StatLabel(3));
            setStatLabel(EnumSpellStat.PROJECTION, null);
        }

        @Override
        public void initParams() {
            addParam(target = new ParamNumber(SpellParam.GENERIC_NAME_TARGET, SpellParam.BLUE, false, false));
        }

        @Override
        public void addToMetadata(SpellMetadata meta) throws SpellCompilationException {
            meta.addStat(EnumSpellStat.COMPLEXITY, 3);
        }

        @Override
        public Object execute(SpellContext context) throws SpellRuntimeException {
            double value = RPSSpellHelpers.getNumber(this, context, target, 1);
            if (Math.abs(value) >= 1 || context.actions == null) {
                return null;
            }
            // Actions run from the top of the stack, so the next trick is the topmost one below us
            List<CompiledSpell.Action> pending = new ArrayList<>(context.actions);
            for (int i = pending.size() - 1; i >= 0; i--) {
                CompiledSpell.Action action = pending.get(i);
                if (action.piece instanceof PieceTrick && action != context.currentAction) {
                    context.actions.remove(action);
                    break;
                }
            }
            return null;
        }
    }

    /** Debug with the piece's comment as a label. */
    public abstract static class LabeledDebug extends PieceTrick {

        private SpellParam<SpellParam.Any> targetParam;

        protected LabeledDebug(Spell spell) {
            super(spell);
            setStatLabel(EnumSpellStat.COMPLEXITY, null);
            setStatLabel(EnumSpellStat.PROJECTION, null);
        }

        @Override
        public void initParams() {
            addParam(targetParam = new ParamAny(SpellParam.GENERIC_NAME_TARGET, SpellParam.BLUE, false));
        }

        @Override
        public void addToMetadata(SpellMetadata meta) {
            // Free, like Psi's debug trick
        }

        protected MutableComponent message(SpellContext context) {
            Object value = getRawParamValue(context, targetParam);
            MutableComponent text = Component.literal(value == null ? "null" : value.toString());
            String label = comment == null ? "" : comment;
            if (label.isEmpty()) {
                return text;
            }
            return Component.literal("[" + label + "] ").withStyle(ChatFormatting.AQUA)
                    .append(text.withStyle(ChatFormatting.RESET));
        }
    }

    public static class LabeledDebugTrick extends LabeledDebug {
        public LabeledDebugTrick(Spell spell) {
            super(spell);
        }

        @Override
        public Object execute(SpellContext context) {
            context.caster.sendSystemMessage(message(context));
            return null;
        }
    }

    /** Like labeled debug, but each label replaces its own previous message instead of adding a new line. */
    public static class LabeledChanneledDebug extends LabeledDebug {
        public LabeledChanneledDebug(Spell spell) {
            super(spell);
        }

        @Override
        public Object execute(SpellContext context) {
            if (context.caster instanceof ServerPlayer player) {
                String label = comment == null ? "" : comment;
                int channel = "rps spamless".hashCode() ^ label.hashCode();
                PsiNetwork.sendToPlayer(player, new MessageSpamlessChat(message(context), channel));
            }
            return null;
        }
    }
}
