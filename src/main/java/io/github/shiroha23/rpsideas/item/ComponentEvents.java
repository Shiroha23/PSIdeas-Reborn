package io.github.shiroha23.rpsideas.item;

import io.github.shiroha23.rpsideas.RPSIdeas;
import io.github.shiroha23.rpsideas.effect.ModEffects;
import io.github.shiroha23.rpsideas.registry.ModItems;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.cad.CADStatEvent;
import vazkii.psi.api.cad.EnumCADComponent;
import vazkii.psi.api.cad.EnumCADStat;
import vazkii.psi.api.cad.ICAD;
import vazkii.psi.api.cad.RegenPsiEvent;
import vazkii.psi.api.event.PsiEvents;
import vazkii.psi.api.spell.PreSpellCastEvent;
import vazkii.psi.api.spell.SpellCastEvent;
import vazkii.psi.common.core.handler.PlayerData;
import vazkii.psi.common.core.handler.PlayerDataHandler;
import vazkii.psi.common.platform.PsiPlayerDataSync;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Behaviour of the special CAD components.
 * <ul>
 * <li>Overclocked / underclocked ivory assembly: spell cooldown x1.2 / x0.75.</li>
 * <li>Overvolted ebony assembly: each cast adds or stacks Burnout (up to level 4, 2 minutes); casting
 * costs 1% more Psi per Burnout level.</li>
 * <li>Undervolted ebony assembly: +1 projection; each cast adds or stacks Affinity; casting costs 1% less
 * Psi per Affinity level.</li>
 * <li>When the stacked effect would pass 2 minutes it stops stacking until it runs out; after it ends
 * there is a cooldown of 15 seconds per level before it stacks again.</li>
 * <li>Unstable battery: +10 regen, but any damage empties your Psi.</li>
 * <li>Twinflow battery: +5 regen, refills your Psi from the CAD buffer, regenerates you before the CAD.</li>
 * <li>Shielded battery: taking damage does not drain Psi.</li>
 * <li>Creative Suspension colorizer: every CAD stat becomes unlimited.</li>
 * </ul>
 */
@EventBusSubscriber(modid = RPSIdeas.MOD_ID)
public final class ComponentEvents {

    private static final String TAG_OVERFLOW = "rpsAssemblyOverflow";
    private static final String TAG_COOLDOWN = "rpsAssemblyCooldown";
    private static final int MAX_STACKED_DURATION = 2400;
    private static final int MAX_STACKED_AMPLIFIER = 3;

    private ComponentEvents() {}

    /** Registers the listeners on Psi's own event bus. Called from the mod constructor. */
    public static void registerPsiListeners() {
        PsiEvents.register(PreSpellCastEvent.class, ComponentEvents::onPreCast);
        PsiEvents.register(SpellCastEvent.class, ComponentEvents::onCast);
        PsiEvents.register(CADStatEvent.class, ComponentEvents::onCadStat);
        PsiEvents.register(RegenPsiEvent.class, ComponentEvents::onRegen);
    }

    static ItemStack component(ItemStack cad, EnumCADComponent type) {
        if (cad.isEmpty() || !(cad.getItem() instanceof ICAD icad)) {
            return ItemStack.EMPTY;
        }
        return icad.getComponentInSlot(cad, type);
    }

    static boolean has(ItemStack cad, EnumCADComponent type, Item item) {
        return component(cad, type).is(item);
    }

    // ---- Assemblies ----

    private static void onPreCast(PreSpellCastEvent event) {
        ItemStack cad = event.getCad();
        Player player = event.getPlayer();
        if (RPSTools.isCuffed(player)) {
            event.setCancellationMessage("rpsideas.cancellation.cuffed");
            event.setCooldown(40);
            event.setCanceled(true);
            return;
        }
        if (has(cad, EnumCADComponent.ASSEMBLY, ModItems.OVERCLOCKED_CAD_ASSEMBLY.get())) {
            event.setCooldown((int) (event.getCooldown() * 1.2));
        } else if (has(cad, EnumCADComponent.ASSEMBLY, ModItems.UNDERCLOCKED_CAD_ASSEMBLY.get())) {
            event.setCooldown((int) (event.getCooldown() * 0.75));
        } else if (has(cad, EnumCADComponent.ASSEMBLY, ModItems.OVERVOLTED_CAD_ASSEMBLY.get())) {
            MobEffectInstance burnout = player.getEffect(ModEffects.BURNOUT);
            if (burnout != null) {
                event.setCost((int) Math.ceil(event.getCost() * (1 + 0.01 * burnout.getAmplifier())));
            }
        } else if (has(cad, EnumCADComponent.ASSEMBLY, ModItems.UNDERVOLTED_CAD_ASSEMBLY.get())) {
            MobEffectInstance affinity = player.getEffect(ModEffects.AFFINITY);
            if (affinity != null) {
                event.setCost((int) Math.ceil(event.getCost() * (1 - 0.01 * affinity.getAmplifier())));
            }
        }
    }

    private static void onCast(SpellCastEvent event) {
        if (event.player.level().isClientSide()) {
            return;
        }
        if (has(event.cad, EnumCADComponent.ASSEMBLY, ModItems.OVERVOLTED_CAD_ASSEMBLY.get())) {
            stack(event.player, ModEffects.BURNOUT, 10 * 20, 0);
        } else if (has(event.cad, EnumCADComponent.ASSEMBLY, ModItems.UNDERVOLTED_CAD_ASSEMBLY.get())) {
            stack(event.player, ModEffects.AFFINITY, 15 * 20, 1);
        }
    }

    /** Adds the effect, or extends and strengthens an active one, respecting overflow and cooldown. */
    private static void stack(Player player, Holder<MobEffect> effect, int addedTicks, int startAmplifier) {
        PlayerData data = PlayerDataHandler.get(player);
        CompoundTag custom = data.getCustomData();
        if (custom.contains(TAG_OVERFLOW) || custom.getInt(TAG_COOLDOWN) > 0) {
            return;
        }
        MobEffectInstance current = player.getEffect(effect);
        if (current == null) {
            player.addEffect(new MobEffectInstance(effect, addedTicks, startAmplifier));
            return;
        }
        if (current.getDuration() >= MAX_STACKED_DURATION) {
            custom.putBoolean(TAG_OVERFLOW, true);
            save(player, data);
            return;
        }
        int duration = Math.min(current.getDuration() + addedTicks, MAX_STACKED_DURATION);
        int amplifier = Math.min(current.getAmplifier() + 1, MAX_STACKED_AMPLIFIER);
        player.addEffect(new MobEffectInstance(effect, duration, amplifier));
    }

    @SubscribeEvent
    public static void onEffectRemoved(MobEffectEvent.Remove event) {
        endStacking(event.getEntity(), event.getEffectInstance());
    }

    @SubscribeEvent
    public static void onEffectExpired(MobEffectEvent.Expired event) {
        endStacking(event.getEntity(), event.getEffectInstance());
    }

    private static void endStacking(net.minecraft.world.entity.LivingEntity entity, MobEffectInstance effect) {
        if (!(entity instanceof Player player) || effect == null || player.level().isClientSide()) {
            return;
        }
        if (!effect.is(ModEffects.BURNOUT) && !effect.is(ModEffects.AFFINITY)) {
            return;
        }
        PlayerData data = PlayerDataHandler.get(player);
        data.getCustomData().remove(TAG_OVERFLOW);
        data.getCustomData().putInt(TAG_COOLDOWN, 15 * 20 * effect.getAmplifier());
        save(player, data);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }
        PlayerData data = PlayerDataHandler.get(player);
        CompoundTag custom = data.getCustomData();
        if (custom.contains(TAG_COOLDOWN)) {
            int left = custom.getInt(TAG_COOLDOWN) - 1;
            if (left <= 0) {
                custom.remove(TAG_COOLDOWN);
            } else {
                custom.putInt(TAG_COOLDOWN, left);
            }
            data.save();
        }
        twinflowRefill(player, data);
    }

    private static void onCadStat(CADStatEvent event) {
        ItemStack cad = event.getCad();
        if (has(cad, EnumCADComponent.DYE, ModItems.CREATIVE_COLORIZER.get())) {
            event.setStatValue(-1);
        } else if (event.getStat() == EnumCADStat.PROJECTION
                && has(cad, EnumCADComponent.ASSEMBLY, ModItems.UNDERVOLTED_CAD_ASSEMBLY.get())) {
            event.setStatValue(event.getStatValue() + 1);
        }
    }

    // ---- Batteries ----

    private static void onRegen(RegenPsiEvent event) {
        ItemStack cad = event.getCad();
        if (has(cad, EnumCADComponent.BATTERY, ModItems.UNSTABLE_BATTERY.get())) {
            event.addRegen(10);
        } else if (has(cad, EnumCADComponent.BATTERY, ModItems.TWINFLOW_BATTERY.get())) {
            event.addRegen(5);
            event.regenCadFirst(false);
        }
    }

    private static void twinflowRefill(Player player, PlayerData data) {
        ItemStack cad = PsiAPI.getPlayerCAD(player);
        if (!has(cad, EnumCADComponent.BATTERY, ModItems.TWINFLOW_BATTERY.get())) {
            return;
        }
        ICAD icad = (ICAD) cad.getItem();
        int amount = Math.min(data.getTotalPsi() - data.availablePsi, icad.getStoredPsi(cad));
        if (amount > 0) {
            int taken = icad.consumePsi(cad, amount);
            if (taken > 0) {
                data.availablePsi = Math.min(data.getTotalPsi(), data.availablePsi + taken);
                save(player, data);
            }
        }
    }

    /** Psi each hurt player had before Psi (or another mod) took any for the damage; see {@link #onDamage}. */
    private static final Map<UUID, Integer> PSI_BEFORE_DAMAGE = new ConcurrentHashMap<>();

    /** Runs before Psi's own damage handler (also on LivingDamageEvent.Pre) takes Psi away. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void beforeDamage(LivingDamageEvent.Pre event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide()) {
            PSI_BEFORE_DAMAGE.put(player.getUUID(), PlayerDataHandler.get(player).availablePsi);
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        Integer psiBefore = event.getEntity() instanceof Player hurt ? PSI_BEFORE_DAMAGE.remove(hurt.getUUID()) : null;
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide()
                || event.getNewDamage() < 1) {
            return;
        }
        ItemStack cad = PsiAPI.getPlayerCAD(player);
        PlayerData data = PlayerDataHandler.get(player);
        if (has(cad, EnumCADComponent.BATTERY, ModItems.UNSTABLE_BATTERY.get())) {
            data.availablePsi = 0;
            data.regenCooldown = 20;
            save(player, data);
        } else if (has(cad, EnumCADComponent.BATTERY, ModItems.SHIELDED_BATTERY.get())) {
            // Give back the Psi that was actually lost to this hit. Measured rather than computed, so
            // nothing is handed out when something else stops damage from taking Psi
            int restored = psiBefore == null ? 0 : Math.min(psiBefore, data.getTotalPsi()) - data.availablePsi;
            if (restored > 0) {
                data.availablePsi += restored;
                save(player, data);
            }
        }
    }

    private static void save(Player player, PlayerData data) {
        data.save();
        if (player instanceof ServerPlayer serverPlayer) {
            CompoundTag tag = new CompoundTag();
            data.writeToNBT(tag);
            PsiPlayerDataSync.sendFull(serverPlayer, tag);
        }
    }
}
