package io.github.shiroha23.rpsideas.effect;

import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.cad.EnumCADStat;
import vazkii.psi.api.cad.ICAD;
import vazkii.psi.common.core.handler.PlayerDataHandler;
import vazkii.psi.common.core.handler.PlayerData;
import vazkii.psi.common.platform.PsiPlayerDataSync;

/**
 * Changes a player's Psi every tick: {@code base + amplifier * perLevel} (negative drains).
 * Restored Psi first refills the CAD's overflow buffer, then the player's own Psi.
 * <p>
 * If {@code mergesInto} is set and the entity also has that effect, this effect is folded into it
 * instead (see {@link EffectEvents}).
 */
public class PsiChangeEffect extends MobEffect {

    private final int base;
    private final int perLevel;
    @Nullable
    final Holder<MobEffect> mergesInto;
    final int maxMergedAmplifier = 127;

    public PsiChangeEffect(MobEffectCategory category, int color, int base, int perLevel,
            @Nullable Holder<MobEffect> mergesInto) {
        super(category, color);
        this.base = base;
        this.perLevel = perLevel;
        this.mergesInto = mergesInto;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity instanceof ServerPlayer player) {
            changePsi(player, base + amplifier * perLevel);
        }
        return true;
    }

    public static void changePsi(Player player, int psi) {
        PlayerData data = PlayerDataHandler.get(player);
        if (psi < 0) {
            data.deductPsi(-psi, 40, true, true);
            return;
        }
        ItemStack cad = PsiAPI.getPlayerCAD(player);
        if (cad.isEmpty()) {
            return;
        }
        ICAD icad = (ICAD) cad.getItem();
        int overflow = icad.getStatValue(cad, EnumCADStat.OVERFLOW);
        if (icad.getStoredPsi(cad) < overflow) {
            icad.regenPsi(cad, Math.max(1, psi / 2));
        } else if (data.availablePsi < data.getTotalPsi()) {
            data.availablePsi = Math.min(data.getTotalPsi(), data.availablePsi + psi);
            data.save();
            if (player instanceof ServerPlayer serverPlayer) {
                CompoundTag tag = new CompoundTag();
                data.writeToNBT(tag);
                PsiPlayerDataSync.sendFull(serverPlayer, tag);
            }
        }
    }
}
