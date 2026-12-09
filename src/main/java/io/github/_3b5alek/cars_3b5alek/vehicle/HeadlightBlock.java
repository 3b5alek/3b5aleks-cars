package io.github._3b5alek.cars_3b5alek.vehicle;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The invisible light a car's headlights put on the road. It looks after itself: every half second
 * it checks for a car with its lights on nearby and goes away when there is none, so a crash, an
 * unloaded chunk or a car that vanished never leaves lights behind in the world.
 */
public class HeadlightBlock extends LightBlock {
    private static final int CHECK = 10;
    private static final double NEAR = 24;

    public HeadlightBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        level.scheduleTick(pos, this, CHECK);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getEntitiesOfClass(CarEntity.class, new AABB(pos).inflate(NEAR), CarEntity::isLightsOn).isEmpty()) {
            level.removeBlock(pos, false);
        } else {
            level.scheduleTick(pos, this, CHECK);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hitResult) {
        return InteractionResult.PASS;
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        return ItemStack.EMPTY;
    }
}
