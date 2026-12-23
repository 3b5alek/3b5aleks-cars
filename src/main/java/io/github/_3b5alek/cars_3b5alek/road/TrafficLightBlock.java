package io.github._3b5alek.cars_3b5alek.road;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

/**
 * A traffic light: one light over the lane and one on the pole, seen from both ways along the road.
 *
 * <p>Each light works out its colour from the world's clock, which way its road runs and its crossing's plan
 * (TrafficPlan), so all lights along one road agree and those of the crossing road show red meanwhile. An empty
 * hand opens the crossing's screen. A redstone signal at the base holds a light on red, whatever the plan.
 */
public class TrafficLightBlock extends ColumnBlock implements EntityBlock {
    /** The colour showing. Only the four pieces with lamps look different. */
    public enum Light implements StringRepresentable {
        RED("red"), YELLOW("yellow"), GREEN("green"), BLINK("blink"), OFF("off");

        private final String name;

        Light(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }

        static Light of(TrafficPlan.Colour colour) {
            return switch (colour) {
                case RED -> RED;
                case YELLOW -> YELLOW;
                case GREEN -> GREEN;
                case BLINK -> BLINK;
                case OFF -> OFF;
            };
        }
    }

    public static final EnumProperty<Light> LIGHT = EnumProperty.create("light", Light.class);

    /** Looks at the clock at least this often: a wait stands still while nobody is near, and the clock does not. */
    private static final int LONGEST_WAIT = 20;
    /** How far from the base someone may stand who changes the crossing: the far lamp is four blocks from it. */
    private static final double REACH = 16;

    /** The pieces with lamps on them: the pole's light and the one over the lane. */
    public static final int[] LAMPS = {2, 3, 8, 9};

    public static final Kind ARM = new Kind(
            new int[][] {{0, 0}, {0, 1}, {0, 2}, {0, 3}, {0, 4}, {0, 5}, {1, 5}, {2, 5}, {3, 5}, {3, 4}}, -1,
            new VoxelShape[] {
                    Shapes.or(north(4, 0, 4, 12, 3, 12), north(6, 0, 6, 10, 16, 10)),
                    north(6, 0, 6, 10, 16, 10),
                    Shapes.or(north(6, 0, 6, 10, 16, 10), north(3, 7, 4, 13, 16, 12)),
                    Shapes.or(north(6, 0, 6, 10, 16, 10), north(3, 0, 4, 13, 13, 12)),
                    north(6, 0, 6, 10, 16, 10),
                    Shapes.or(north(6, 0, 6, 10, 15, 10), north(7, 10, 10, 9, 13, 16)),
                    north(7, 10, 0, 9, 13, 16), north(7, 10, 0, 9, 13, 16),
                    Shapes.or(north(7, 10, 0, 9, 13, 4), north(5, 0, 4, 11, 13, 12)),
                    north(5, 7, 4, 11, 16, 12)});

    public TrafficLightBlock(Properties properties) {
        super(properties, ARM);
        this.registerDefaultState(this.defaultBlockState().setValue(LIGHT, Light.RED));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LIGHT);
    }

    /** Shows the right colour now, and returns the ticks until it changes. {@code base} is the bottom piece. */
    private int refresh(ServerLevel level, BlockPos base, BlockState state) {
        Direction facing = state.getValue(FACING);
        TrafficPlan.Road road = TrafficLightBlockEntity.road(facing);
        boolean known = level.getChunkAt(base).getBlockEntity(base, LevelChunk.EntityCreationType.CHECK) != null;
        if (!(level.getBlockEntity(base) instanceof TrafficLightBlockEntity light)) {
            return LONGEST_WAIT;
        }
        if (!known) {
            // From before lights had settings: it has just got them, and players must hear of it.
            light.changed();
        }
        light.setHeld(level.hasNeighborSignal(base));
        long time = level.getGameTime();
        Light now = light.held() ? Light.RED : Light.of(light.plan().colour(road, time));
        for (int cell : LAMPS) {
            BlockPos at = cellPos(base, facing, cell);
            BlockState there = level.getBlockState(at);
            if (isPiece(there, state, cell) && there.getValue(LIGHT) != now) {
                level.setBlock(at, there.setValue(LIGHT, now), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
        int change = light.plan().untilChange(road, time);
        return change == TrafficPlan.NEVER ? LONGEST_WAIT : Mth.clamp(change, 1, LONGEST_WAIT);
    }

    /** A new light joins the crossing it is placed at. */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        super.setPlacedBy(level, pos, state, by, stack);
        if (level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof TrafficLightBlockEntity placed) {
            for (TrafficLightBlockEntity light : TrafficLightBlockEntity.crossing(level, pos)) {
                if (light != placed) {
                    placed.setPlan(light.plan());
                    refresh(server, pos, state);
                    return;
                }
            }
        }
    }

    /** An empty hand opens the crossing's screen; with something in it you can still build against the pole. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.getMainHandItem().isEmpty() || !player.mayBuild()) {
            return InteractionResult.PASS;
        }
        BlockPos base = basePos(pos, state);
        if (player instanceof ServerPlayer server && level.getBlockEntity(base) instanceof TrafficLightBlockEntity) {
            PacketDistributor.sendToPlayer(server, new OpenCrossingPayload(base));
        }
        return InteractionResult.SUCCESS;
    }

    /** Someone asks for other settings on the crossing's screen: every light there gets them. */
    static void change(ServerPlayer player, SetCrossingPayload wanted) {
        ServerLevel level = player.level();
        BlockPos base = wanted.light();
        if (player.isSpectator() || !player.mayBuild() || base.distToCenterSqr(player.position()) > REACH * REACH
                || !level.isLoaded(base) || !level.mayInteract(player, base)
                || !(level.getBlockEntity(base) instanceof TrafficLightBlockEntity light)) {
            return;
        }
        TrafficPlan plan = light.plan().change(wanted.mode(), wanted.northSouth(), wanted.eastWest(), wanted.hand(),
                level.getGameTime());
        for (TrafficLightBlockEntity other : TrafficLightBlockEntity.crossing(level, base)) {
            other.setPlan(plan);
            if (other.getBlockState().getBlock() instanceof TrafficLightBlock block) {
                block.refresh(level, other.getBlockPos(), other.getBlockState());
            }
        }
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(CELL) == 0 ? new TrafficLightBlockEntity(pos, state) : null;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (state.getValue(CELL) == 0 && !old.is(this)) {
            level.scheduleTick(pos, this, 1);
        }
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
            @Nullable Orientation orientation, boolean movedByPiston) {
        if (state.getValue(CELL) == 0 && level instanceof ServerLevel server) {
            refresh(server, pos, state);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(CELL) == 0) {
            level.scheduleTick(pos, this, refresh(level, pos, state));
        }
    }
}
