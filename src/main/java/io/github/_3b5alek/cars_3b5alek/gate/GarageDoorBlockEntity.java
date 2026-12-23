package io.github._3b5alek.cars_3b5alek.gate;

import io.github._3b5alek.cars_3b5alek.registry.ModBlockEntities;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

/**
 * Remembers whom the door opens for. Only the lowest corner of a door works: it looks who is coming and
 * moves the whole door a quarter of a block each tick.
 */
public class GarageDoorBlockEntity extends BlockEntity {
    private static final int LOOK_EVERY = 2;
    /** Ticks the door is open before the car is there; a car that is still speeding up needs them. */
    private static final int SPARE = 25;
    /** Stays open this long after the last reason to be open. */
    private static final int LINGER = 30;
    private static final double NEAR = 6;

    private GateAccess access = GateAccess.NOBODY;
    private long openUntil;
    private boolean moving;

    public GarageDoorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GARAGE_DOOR.get(), pos, state);
    }

    public GateAccess access() {
        return access;
    }

    void setAccess(GateAccess access) {
        this.access = access;
        this.setChanged();
    }

    void tick(Level level, BlockPos pos, BlockState state) {
        boolean look = level.getGameTime() % LOOK_EVERY == 0;
        if (!look && !moving) {
            return;
        }
        moving = false;
        Direction back = Direction.get(Direction.AxisDirection.NEGATIVE, state.getValue(GarageDoorBlock.AXIS));
        if (GarageDoorBlock.same(state, level.getBlockState(pos.below()))
                || GarageDoorBlock.same(state, level.getBlockState(pos.relative(back)))) {
            return;
        }
        List<BlockPos> door = GarageDoorBlock.whole(level, pos, state);
        if (!door.stream().min(Comparator.<BlockPos>comparingInt(Vec3i::getY).thenComparingInt(Vec3i::getX)
                .thenComparingInt(Vec3i::getZ)).orElse(pos).equals(pos)) {
            return;
        }
        AABB opening = new AABB(pos);
        for (BlockPos at : door) {
            opening = opening.minmax(new AABB(at));
        }
        int rows = (int) Math.round(opening.getYsize());
        int lifted = 0;
        for (BlockPos at : door) {
            int cover = level.getBlockState(at).getValue(GarageDoorBlock.COVER);
            if (cover < 4) {
                lifted = Math.max(lifted, 4 * (at.getY() - pos.getY() + 1) - cover);
            }
        }
        // A lip stays at the top, to see and to take the door down by.
        int open = rows * 4 - 1;
        long now = level.getGameTime();
        if (look && (powered(level, door) || someoneComes(level, opening, open)
                || lifted > 0 && GateAccess.occupied(level, opening))) {
            openUntil = now + LINGER;
        }
        int wanted = now < openUntil ? open : 0;
        if (lifted == wanted) {
            return;
        }
        if (lifted == 0 || lifted == open) {
            level.playSound(null, opening.getCenter().x, opening.getCenter().y, opening.getCenter().z,
                    lifted == 0 ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 0.8F, 0.6F);
        }
        moving = true;
        int next = lifted + Integer.signum(wanted - lifted);
        for (BlockPos at : door) {
            BlockState there = level.getBlockState(at);
            int cover = Math.clamp(4 * (at.getY() - pos.getY() + 1) - next, 0, 4);
            if (there.getValue(GarageDoorBlock.COVER) != cover) {
                level.setBlock(at, there.setValue(GarageDoorBlock.COVER, cover),
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
    }

    private static boolean powered(Level level, List<BlockPos> door) {
        return door.stream().anyMatch(level::hasNeighborSignal);
    }

    private boolean someoneComes(Level level, AABB opening, int ticksToOpen) {
        if (access.keys().isEmpty()) {
            return false;
        }
        for (Player player : level.players()) {
            // Time to open, to notice, and for a far server's answer.
            if (GateAccess.coming(player, opening, NEAR, ticksToOpen + SPARE) && access.opensFor(player)) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("Access", GateAccess.CODEC, access);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        access = input.read("Access", GateAccess.CODEC).orElse(GateAccess.NOBODY);
    }
}
