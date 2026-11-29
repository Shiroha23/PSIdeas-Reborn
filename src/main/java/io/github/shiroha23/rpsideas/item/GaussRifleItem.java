package io.github.shiroha23.rpsideas.item;

import io.github.shiroha23.rpsideas.config.RPSConfig;
import io.github.shiroha23.rpsideas.entity.GaussPulseEntity;
import io.github.shiroha23.rpsideas.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.cad.ICAD;
import vazkii.psi.common.core.handler.PlayerData;
import vazkii.psi.common.core.handler.PlayerDataHandler;
import vazkii.psi.common.core.handler.PsiSoundHandler;

import java.util.List;

/**
 * Gauss Rifle: fires a fast pulse that hurts and shocks. With a Gauss Bullet in the off hand (or
 * anywhere in the inventory) a shot costs a bullet and some Psi, without one it costs more Psi (see the SERVER config). If you
 * do not have that much left, the shot is fired with your own blood: it hurts more but you are left
 * unable to regenerate for a while. Needs a CAD.
 */
public class GaussRifleItem extends Item {


    public GaussRifleItem(Properties properties) {
        super(properties);
    }

    static ItemStack findAmmo(Player player) {
        if (player.getOffhandItem().is(ModItems.GAUSS_BULLET.get())) {
            return player.getOffhandItem();
        }
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(ModItems.GAUSS_BULLET.get())) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack rifle = player.getItemInHand(hand);
        ItemStack cad = PsiAPI.getPlayerCAD(player);
        PlayerData data = PlayerDataHandler.get(player);
        if (cad.isEmpty() || !(player.isCreative() || data.getAvailablePsi() > 0)) {
            return InteractionResultHolder.pass(rifle);
        }
        ItemStack ammo = findAmmo(player);
        boolean hasBullet = !ammo.isEmpty();
        boolean outOfPsi = false;
        int cooldown = (int) (3 * player.getCurrentItemAttackStrengthDelay());

        if (!level.isClientSide() && !player.isCreative()) {
            if (hasBullet) {
                data.deductPsi(RPSConfig.get(RPSConfig.SERVER.gaussBulletShotCost), 10, true);
                ammo.shrink(1);
            } else {
                int battery = ((ICAD) cad.getItem()).getStoredPsi(cad);
                int cost = RPSConfig.get(RPSConfig.SERVER.gaussShotCost);
                outOfPsi = data.getAvailablePsi() + battery < cost;
                data.deductPsi(cost, cooldown + 10 + (outOfPsi ? 50 : 0), true);
            }
        }

        GaussPulseEntity.Ammo kind = hasBullet
                ? (player.isCreative() ? GaussPulseEntity.Ammo.DEPLETED : GaussPulseEntity.Ammo.AMMO)
                : outOfPsi ? GaussPulseEntity.Ammo.BLOOD : GaussPulseEntity.Ammo.PSI;
        if (!level.isClientSide()) {
            level.addFreshEntity(new GaussPulseEntity(level, player, kind));
        }

        // Recoil
        Vec3 look = player.getLookAngle();
        player.setDeltaMovement(player.getDeltaMovement().subtract(0.5 * look.x, 0.25 * look.y, 0.5 * look.z));
        player.swing(hand);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                (kind == GaussPulseEntity.Ammo.BLOOD ? PsiSoundHandler.compileError : PsiSoundHandler.cadShoot).get(),
                SoundSource.PLAYERS, 1F, 1F);
        player.getCooldowns().addCooldown(this, Math.max(cooldown, 1));
        return InteractionResultHolder.sidedSuccess(rifle, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.rpsideas.gauss_rifle.desc").withStyle(ChatFormatting.GRAY));
    }
}
