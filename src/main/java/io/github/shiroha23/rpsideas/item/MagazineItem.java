package io.github.shiroha23.rpsideas.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.shiroha23.rpsideas.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.cad.CADComponentLookup;
import vazkii.psi.api.cad.EnumCADStat;
import vazkii.psi.api.cad.ICAD;
import vazkii.psi.api.cad.ISocketable;
import vazkii.psi.api.capability.PsiCapabilities;
import vazkii.psi.api.spell.CompiledSpell;
import vazkii.psi.api.spell.EnumSpellStat;
import vazkii.psi.api.spell.ISpellAcceptor;
import vazkii.psi.api.spell.Spell;
import vazkii.psi.common.core.handler.PsiSoundHandler;

import java.util.ArrayList;
import java.util.List;

/**
 * Spell Magazine: a spare set of spell bullets. It is built around a CAD socket, which decides how many
 * bullets it holds and how big a spell may be. Load bullets in Psi's CAD assembler (it is socketable);
 * sneak-use swaps the bullets with those in your CAD.
 */
public class MagazineItem extends Item {

    /** The socket the magazine was built with: its item and the stats that matter here. */
    public record Socket(ResourceLocation item, int sockets, int bandwidth) {
        public static final Codec<Socket> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.fieldOf("item").forGetter(Socket::item),
                Codec.INT.fieldOf("sockets").forGetter(Socket::sockets),
                Codec.INT.fieldOf("bandwidth").forGetter(Socket::bandwidth)
        ).apply(i, Socket::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, Socket> STREAM_CODEC = StreamCodec.composite(
                ResourceLocation.STREAM_CODEC, Socket::item,
                ByteBufCodecs.VAR_INT, Socket::sockets,
                ByteBufCodecs.VAR_INT, Socket::bandwidth,
                Socket::new);

        public static Socket of(HolderLookup.Provider registries, ItemStack socket) {
            return new Socket(BuiltInRegistries.ITEM.getKey(socket.getItem()),
                    CADComponentLookup.statValue(registries, socket, EnumCADStat.SOCKETS),
                    CADComponentLookup.statValue(registries, socket, EnumCADStat.BANDWIDTH));
        }

        public Item socketItem() {
            return BuiltInRegistries.ITEM.get(item);
        }
    }

    public MagazineItem(Properties properties) {
        super(properties);
    }

    public static ItemStack withSocket(Item magazine, HolderLookup.Provider registries, ItemStack socket) {
        ItemStack stack = new ItemStack(magazine);
        stack.set(ModDataComponents.MAGAZINE_SOCKET.get(), Socket.of(registries, socket));
        return stack;
    }

    public static Socket socket(ItemStack magazine) {
        return magazine.getOrDefault(ModDataComponents.MAGAZINE_SOCKET.get(),
                new Socket(PsiAPI.location("cad_socket_basic"), 4, 7));
    }

    static int bandwidthOf(ItemStack bullet) {
        ISpellAcceptor acceptor = PsiCapabilities.spellAcceptor(bullet);
        if (acceptor == null) {
            return 0;
        }
        Spell spell = acceptor.getSpell();
        return spell == null ? 0 : new CompiledSpell(spell).metadata.getStat(EnumSpellStat.BANDWIDTH);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack magazine = player.getItemInHand(hand);
        if (!player.isSecondaryUseActive()) {
            return InteractionResultHolder.pass(magazine);
        }
        ItemStack cad = PsiAPI.getPlayerCAD(player);
        if (cad.isEmpty() || level.isClientSide()) {
            return InteractionResultHolder.sidedSuccess(magazine, level.isClientSide());
        }
        ISocketable cadSockets = PsiCapabilities.socketable(cad);
        ISocketable magSockets = PsiCapabilities.socketable(magazine);
        if (cadSockets == null || magSockets == null) {
            return InteractionResultHolder.fail(magazine);
        }

        int needed = 0;
        int bandwidthNeeded = 0;
        for (int i = 0; cadSockets.isSocketSlotAvailable(i); i++) {
            ItemStack bullet = cadSockets.getBulletInSocket(i);
            if (!bullet.isEmpty()) {
                needed = i + 1;
                bandwidthNeeded = Math.max(bandwidthNeeded, bandwidthOf(bullet));
            }
        }
        for (int i = 0; magSockets.isSocketSlotAvailable(i); i++) {
            if (!magSockets.getBulletInSocket(i).isEmpty()) {
                needed = Math.max(needed, i + 1);
            }
        }
        int cadSlots = ((ICAD) cad.getItem()).getStatValue(cad, EnumCADStat.SOCKETS);
        Socket socket = socket(magazine);
        boolean fitsBandwidth = socket.bandwidth() < 0 || socket.bandwidth() >= bandwidthNeeded;
        boolean fitsSlots = (cadSlots < 0 || cadSlots >= needed) && (socket.sockets() < 0 || socket.sockets() >= needed);
        if (!fitsBandwidth || !fitsSlots) {
            player.displayClientMessage(Component.translatable(fitsBandwidth
                    ? "rpsideas.misc.slot_mismatch" : "rpsideas.misc.too_complex_bullet").withStyle(ChatFormatting.RED), true);
            level.playSound(null, player.blockPosition(), PsiSoundHandler.compileError.get(), SoundSource.PLAYERS, 0.5F, 1F);
            return InteractionResultHolder.fail(magazine);
        }
        for (int i = 0; i < needed; i++) {
            ItemStack fromMag = magSockets.getBulletInSocket(i);
            ItemStack fromCad = cadSockets.getBulletInSocket(i);
            magSockets.setBulletInSocket(i, fromCad);
            cadSockets.setBulletInSocket(i, fromMag);
        }
        level.playSound(null, player.blockPosition(), PsiSoundHandler.bulletCreate.get(), SoundSource.PLAYERS, 0.5F, 1F);
        player.getCooldowns().addCooldown(this, 10);
        return InteractionResultHolder.success(magazine);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Socket socket = socket(stack);
        tooltip.add(Component.translatable("item.rpsideas.magazine.desc").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("psi.component.socket").withStyle(ChatFormatting.GREEN)
                .append(Component.literal(": ").withStyle(ChatFormatting.GRAY))
                .append(new ItemStack(socket.socketItem()).getHoverName().copy().withStyle(ChatFormatting.GRAY)));
        tooltip.add(Component.literal(" ").append(Component.translatable("psi.cadstat.sockets")).append(": " + inf(socket.sockets()))
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal(" ").append(Component.translatable("psi.cadstat.bandwidth")).append(": " + inf(socket.bandwidth()))
                .withStyle(ChatFormatting.AQUA));
        ItemContainerContents bullets = stack.getOrDefault(ModDataComponents.MAGAZINE_BULLETS.get(), ItemContainerContents.EMPTY);
        int selected = stack.getOrDefault(ModDataComponents.MAGAZINE_SELECTED.get(), 0);
        for (int i = 0; i < bullets.getSlots(); i++) {
            ItemStack bullet = bullets.getStackInSlot(i);
            if (!bullet.isEmpty()) {
                tooltip.add(Component.literal("| ").append(bullet.getHoverName())
                        .withStyle(i == selected ? ChatFormatting.BOLD : ChatFormatting.WHITE));
            }
        }
    }

    private static String inf(int value) {
        return value < 0 ? "∞" : String.valueOf(value);
    }

    /** Psi socketable view of a magazine, stored in data components. */
    public static class Socketable implements ISocketable {

        private final ItemStack magazine;

        public Socketable(ItemStack magazine) {
            this.magazine = magazine;
        }

        private int slots() {
            int sockets = socket(magazine).sockets();
            return sockets < 0 ? ISocketable.MAX_ASSEMBLER_SLOTS : Math.min(sockets, ISocketable.MAX_ASSEMBLER_SLOTS);
        }

        @Override
        public boolean isSocketSlotAvailable(int slot) {
            return slot >= 0 && slot < slots();
        }

        @Override
        public List<Integer> getRadialMenuSlots() {
            List<Integer> list = new ArrayList<>();
            for (int i = 0; i < slots(); i++) {
                list.add(i);
            }
            return list;
        }

        private NonNullList<ItemStack> bullets() {
            NonNullList<ItemStack> list = NonNullList.withSize(ISocketable.MAX_ASSEMBLER_SLOTS, ItemStack.EMPTY);
            magazine.getOrDefault(ModDataComponents.MAGAZINE_BULLETS.get(), ItemContainerContents.EMPTY).copyInto(list);
            return list;
        }

        @Override
        public ItemStack getBulletInSocket(int slot) {
            return isSocketSlotAvailable(slot) ? bullets().get(slot) : ItemStack.EMPTY;
        }

        @Override
        public void setBulletInSocket(int slot, ItemStack bullet) {
            if (!isSocketSlotAvailable(slot)) {
                return;
            }
            NonNullList<ItemStack> list = bullets();
            list.set(slot, bullet.copy());
            magazine.set(ModDataComponents.MAGAZINE_BULLETS.get(), ItemContainerContents.fromItems(list));
        }

        @Override
        public int getSelectedSlot() {
            return magazine.getOrDefault(ModDataComponents.MAGAZINE_SELECTED.get(), 0);
        }

        @Override
        public void setSelectedSlot(int slot) {
            magazine.set(ModDataComponents.MAGAZINE_SELECTED.get(), slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack bullet) {
            if (!isSocketSlotAvailable(slot) || !ISpellAcceptor.isContainer(bullet)) {
                return false;
            }
            int bandwidth = socket(magazine).bandwidth();
            return bandwidth < 0 || bandwidthOf(bullet) <= bandwidth;
        }

        @Override
        public boolean canLoopcast() {
            return false;
        }
    }
}
