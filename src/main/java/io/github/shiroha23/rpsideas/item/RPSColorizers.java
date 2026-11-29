package io.github.shiroha23.rpsideas.item;

import io.github.shiroha23.rpsideas.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.DyedItemColor;
import vazkii.psi.api.cad.ICADColorizer;
import vazkii.psi.common.item.component.ItemCADColorizer;

import java.util.List;

/** Colorizers whose colour is worked out in code (not a fixed colour in the component data). */
public final class RPSColorizers {

    private RPSColorizers() {}

    /** Game-time based phase for colour animations; the same on client and server. */
    static float phase(float speed) {
        return (System.currentTimeMillis() / 50L) * speed;
    }

    /** Slides back and forth between two colours. */
    static int slide(int from, int to, float speed) {
        float t = (Mth.sin(phase(speed)) + 1) / 2;
        return FastColor.ARGB32.lerp(t, from | 0xFF000000, to | 0xFF000000) & 0xFFFFFF;
    }

    static int average(int a, int b) {
        return ((((a >> 16) & 0xFF) + ((b >> 16) & 0xFF)) >> 1) << 16
                | ((((a >> 8) & 0xFF) + ((b >> 8) & 0xFF)) >> 1) << 8
                | ((a & 0xFF) + (b & 0xFF)) >> 1;
    }

    static int colorOf(ItemStack colorizer) {
        if (!colorizer.isEmpty() && colorizer.getItem() instanceof ICADColorizer item) {
            return item.getColor(colorizer) & 0xFFFFFF;
        }
        return -1;
    }

    /**
     * Creative Suspension: an orange shimmer. A CAD with it has unlimited stats (see
     * {@link io.github.shiroha23.rpsideas.item.ComponentEvents}). Creative only.
     */
    public static class Creative extends ItemCADColorizer {
        public Creative(Properties properties) {
            super(properties);
        }

        @Override
        public int getColor(ItemStack stack) {
            return slide(0x9B3200, 0xFFAB00, 0.02F);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            super.appendHoverText(stack, context, tooltip, flag);
            tooltip.add(Component.translatable("item.rpsideas.creative_colorizer.desc").withStyle(ChatFormatting.AQUA));
        }
    }

    /**
     * Liquid Colorizer: can be dyed like leather armour, and can inherit another colorizer
     * (crafted with a water bucket). With both, the two colours are mixed.
     */
    public static class Liquid extends ItemCADColorizer {
        public Liquid(Properties properties) {
            super(properties);
        }

        @Override
        public int getColor(ItemStack stack) {
            DyedItemColor dyed = stack.get(DataComponents.DYED_COLOR);
            int color = dyed == null ? -1 : dyed.rgb() & 0xFFFFFF;
            int inherited = colorOf(ModDataComponents.get(stack, ModDataComponents.INHERITED_COLORIZER, 0));
            if (inherited != -1) {
                color = color == -1 ? inherited : average(color, inherited);
            }
            return color == -1 ? ICADColorizer.DEFAULT_SPELL_COLOR : color;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            super.appendHoverText(stack, context, tooltip, flag);
            ItemStack inherited = ModDataComponents.get(stack, ModDataComponents.INHERITED_COLORIZER, 0);
            if (!inherited.isEmpty()) {
                tooltip.add(Component.translatable("rpsideas.misc.color_inheritance")
                        .append(": ").append(inherited.getHoverName()).withStyle(ChatFormatting.GREEN));
            }
            DyedItemColor dyed = stack.get(DataComponents.DYED_COLOR);
            if (dyed != null && flag.isAdvanced()) {
                tooltip.add(Component.translatable("rpsideas.misc.color")
                        .append(String.format(": #%06X", dyed.rgb() & 0xFFFFFF)).withStyle(ChatFormatting.GREEN));
            }
        }
    }

    /** Cyclic Colorizer: slides between the colours of two colorizers it was crafted with. */
    public static class Cyclic extends ItemCADColorizer {
        public Cyclic(Properties properties) {
            super(properties);
        }

        @Override
        public int getColor(ItemStack stack) {
            int first = colorOf(ModDataComponents.get(stack, ModDataComponents.CYCLIC_COLORIZERS, 0));
            int last = colorOf(ModDataComponents.get(stack, ModDataComponents.CYCLIC_COLORIZERS, 1));
            if (first == -1) {
                first = last;
            }
            if (last == -1) {
                last = first;
            }
            return first == -1 ? ICADColorizer.DEFAULT_SPELL_COLOR : slide(first, last, 0.1F);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            super.appendHoverText(stack, context, tooltip, flag);
            for (int i = 0; i < 2; i++) {
                ItemStack part = ModDataComponents.get(stack, ModDataComponents.CYCLIC_COLORIZERS, i);
                if (!part.isEmpty()) {
                    tooltip.add(Component.translatable("rpsideas.misc.color_inheritance")
                            .append(": ").append(part.getHoverName()).withStyle(ChatFormatting.GREEN));
                }
            }
        }
    }
}
