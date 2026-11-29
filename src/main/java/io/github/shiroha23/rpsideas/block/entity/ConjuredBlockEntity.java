package io.github.shiroha23.rpsideas.block.entity;

import io.github.shiroha23.rpsideas.block.ConjuredBlock;
import io.github.shiroha23.rpsideas.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import vazkii.psi.api.cad.CADComponentLookup;
import vazkii.psi.common.client.PsiClientRuntime;
import vazkii.psi.api.internal.PsiRenderHelper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Timer, colour and (for stars) rays of a {@link ConjuredBlock}. The particles that make the block
 * visible are spawned from the client tick.
 */
public class ConjuredBlockEntity extends BlockEntity {

    public static final String TAG_FELL_AT = "FellAt";
    private static final String TAG_TIME = "time";
    private static final String TAG_COLORIZER = "colorizer";
    private static final String TAG_RAYS = "rays";
    private static final int MAX_RAYS = 64;

    /** Ticks left, or -1 for no time limit. */
    private int time = -1;
    private ItemStack colorizer = ItemStack.EMPTY;
    private final List<Vec3> rays = new ArrayList<>();
    /** Game time when a falling gravity block left its old position, or -1. */
    private long fellAt = -1;
    private int particleCounter;

    public ConjuredBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.CONJURED_BLOCK_ENTITY.get(), pos, state);
    }

    public void setup(int time, ItemStack colorizer) {
        this.time = time > 0 ? time : -1;
        this.colorizer = colorizer.copy();
        sync();
    }

    public void addRay(Vec3 ray) {
        if (rays.size() < MAX_RAYS && !rays.contains(ray)) {
            rays.add(ray);
            sync();
        }
    }

    public List<Vec3> rays() {
        return rays;
    }

    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public void serverTick() {
        if (time < 0) {
            return;
        }
        if (fellAt >= 0) {
            // Time spent as a falling block counts too
            time -= (int) Math.min(time, level.getGameTime() - fellAt);
            fellAt = -1;
        }
        if (time == 0) {
            level.removeBlock(worldPosition, false);
        } else {
            time--;
        }
    }

    // ---- Client particles ----

    public void clientTick() {
        if (!(getBlockState().getBlock() instanceof ConjuredBlock block)) {
            return;
        }
        int color = CADComponentLookup.color(level.registryAccess(), colorizer);
        float r = PsiRenderHelper.r(color) / 255F;
        float g = PsiRenderHelper.g(color) / 255F;
        float b = PsiRenderHelper.b(color) / 255F;
        switch (block.kind()) {
            case ETHEREAL, GRAVITY, PULSAR -> edgeParticles(r, g, b);
            case PULSAR_LIGHT -> {
                if (Math.random() < 0.5 || particleCounter == 0) {
                    lightParticle(r, g, b);
                }
                particleCounter = (particleCounter + 1) % 10;
            }
            case STAR -> {
                for (Vec3 ray : rays) {
                    rayParticles(ray, r, g, b);
                }
                PsiClientRuntime.wisp(level, worldPosition.getX() + .5, worldPosition.getY() + .5,
                        worldPosition.getZ() + .5, r, g, b, 0.25F, 0, 0, 0, 1);
            }
        }
    }

    /** Sparkles along the cube edges that do not touch another block of the same kind. */
    private void edgeParticles(float r, float g, float b) {
        BlockState state = getBlockState();
        // Edge numbering: http://cns-alumni.bu.edu/~lavanya/Graphics/cs580/p5/web-page/cube_edges.gif
        boolean[] edges = new boolean[12];
        Arrays.fill(edges, true);
        if (state.getValue(ConjuredBlock.BLOCK_DOWN)) removeEdges(edges, 0, 1, 2, 3);
        if (state.getValue(ConjuredBlock.BLOCK_UP)) removeEdges(edges, 4, 5, 6, 7);
        if (state.getValue(ConjuredBlock.BLOCK_NORTH)) removeEdges(edges, 3, 7, 8, 11);
        if (state.getValue(ConjuredBlock.BLOCK_SOUTH)) removeEdges(edges, 1, 5, 9, 10);
        if (state.getValue(ConjuredBlock.BLOCK_EAST)) removeEdges(edges, 2, 6, 10, 11);
        if (state.getValue(ConjuredBlock.BLOCK_WEST)) removeEdges(edges, 0, 4, 8, 9);

        double x = worldPosition.getX();
        double y = worldPosition.getY();
        double z = worldPosition.getZ();
        edge(edges[0], r, g, b, x, y, z, 0, 0, 1);
        edge(edges[1], r, g, b, x, y, z + 1, 1, 0, 0);
        edge(edges[2], r, g, b, x + 1, y, z, 0, 0, 1);
        edge(edges[3], r, g, b, x, y, z, 1, 0, 0);
        edge(edges[4], r, g, b, x, y + 1, z, 0, 0, 1);
        edge(edges[5], r, g, b, x, y + 1, z + 1, 1, 0, 0);
        edge(edges[6], r, g, b, x + 1, y + 1, z, 0, 0, 1);
        edge(edges[7], r, g, b, x, y + 1, z, 1, 0, 0);
        edge(edges[8], r, g, b, x, y, z, 0, 1, 0);
        edge(edges[9], r, g, b, x, y, z + 1, 0, 1, 0);
        edge(edges[10], r, g, b, x + 1, y, z + 1, 0, 1, 0);
        edge(edges[11], r, g, b, x + 1, y, z, 0, 1, 0);
    }

    private static void removeEdges(boolean[] edges, int... indices) {
        for (int i : indices) {
            edges[i] = false;
        }
    }

    private void edge(boolean show, float r, float g, float b, double x, double y, double z,
            double dx, double dy, double dz) {
        if (!show || Math.random() >= 0.3) {
            return;
        }
        float m = 0.1F;
        double px = x + Math.random() * dx;
        double py = y + Math.random() * dy;
        double pz = z + Math.random() * dz;
        PsiClientRuntime.sparkle(level, px, py, pz, r, g, b, (float) dx * m, (float) dy * m, (float) dz * m, 1.25F, 20);
    }

    private void lightParticle(float r, float g, float b) {
        double w = 0.15;
        double h = 0.05;
        double x = worldPosition.getX() + 0.5 + (Math.random() - 0.5) * w;
        double y = worldPosition.getY() + 0.25 + (Math.random() - 0.5) * h;
        double z = worldPosition.getZ() + 0.5 + (Math.random() - 0.5) * w;
        float size = 0.2F + (float) Math.random() * 0.1F;
        float motion = 0.01F + (float) Math.random() * 0.015F;
        PsiClientRuntime.wisp(level, x, y, z, r, g, b, size, 0, -motion, 0, 1);
    }

    private void rayParticles(Vec3 ray, float r, float g, float b) {
        double jitter = 0.05;
        double sx = worldPosition.getX() + .5 + (Math.random() - .5) * jitter;
        double sy = worldPosition.getY() + .5 + (Math.random() - .5) * jitter;
        double sz = worldPosition.getZ() + .5 + (Math.random() - .5) * jitter;
        double stepsPer = Math.random() * 6 + 0.0001;
        double length = Math.max(ray.length(), 0.0001);
        Vec3 dir = ray.scale(1 / length);
        int steps = (int) (length * stepsPer);
        for (int step = 0; step < steps; step++) {
            Vec3 at = dir.scale(step / stepsPer);
            PsiClientRuntime.wisp(level, sx + at.x, sy + at.y, sz + at.z, r, g, b, 0.125F, 0, 0, 0, 1);
        }
    }

    // ---- Saving and syncing ----

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt(TAG_TIME, time);
        if (!colorizer.isEmpty()) {
            tag.put(TAG_COLORIZER, colorizer.save(registries));
        }
        if (!rays.isEmpty()) {
            ListTag list = new ListTag();
            for (Vec3 ray : rays) {
                CompoundTag v = new CompoundTag();
                v.putDouble("x", ray.x);
                v.putDouble("y", ray.y);
                v.putDouble("z", ray.z);
                list.add(v);
            }
            tag.put(TAG_RAYS, list);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        time = tag.contains(TAG_TIME) ? tag.getInt(TAG_TIME) : -1;
        colorizer = tag.contains(TAG_COLORIZER)
                ? ItemStack.parseOptional(registries, tag.getCompound(TAG_COLORIZER))
                : ItemStack.EMPTY;
        rays.clear();
        for (Tag t : tag.getList(TAG_RAYS, Tag.TAG_COMPOUND)) {
            CompoundTag v = (CompoundTag) t;
            rays.add(new Vec3(v.getDouble("x"), v.getDouble("y"), v.getDouble("z")));
        }
        fellAt = tag.contains(TAG_FELL_AT) ? tag.getLong(TAG_FELL_AT) : -1;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
