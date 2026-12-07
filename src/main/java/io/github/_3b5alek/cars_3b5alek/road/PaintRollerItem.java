package io.github._3b5alek.cars_3b5alek.road;

import io.github._3b5alek.cars_3b5alek.registry.ModDataComponents;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Hold right-click on asphalt, sweep your view or walk along the road, then release to paint the whole path.
 * A tap paints one block. Starting while sneaking erases instead.
 * Sneak + right-click away from asphalt switches the line style, which is saved on the roller.
 *
 * <p>The server follows the player's view and does all the painting, so a client cannot choose blocks by itself.
 */
public class PaintRollerItem extends Item {
    public static final int MAX_BLOCKS = 64;
    private static final double REACH = 16.0;
    /** Ignore jumps longer than this, so glancing away does not draw a line across the road. */
    private static final int MAX_GAP = 8;

    /** Strokes being drawn right now, on the server only. A new stroke replaces an abandoned one. */
    private static final Map<UUID, Stroke> STROKES = new HashMap<>();

    private static final class Stroke {
        final List<StrokePath.Cell> path = new ArrayList<>();
        final Map<StrokePath.Cell, Integer> heights = new HashMap<>();
        final boolean erase;
        /** The style chosen when the stroke started. */
        final RoadLine line;
        final ServerLevel level;
        int lastY;

        Stroke(ServerLevel level, boolean erase, RoadLine line) {
            this.level = level;
            this.erase = erase;
            this.line = line;
        }

        void add(BlockPos pos) {
            StrokePath.Cell cell = new StrokePath.Cell(pos.getX(), pos.getZ());
            if (!path.isEmpty()) {
                StrokePath.Cell last = path.get(path.size() - 1);
                if (Math.max(Math.abs(last.x() - cell.x()), Math.abs(last.z() - cell.z())) > MAX_GAP) {
                    return;
                }
            }
            heights.put(cell, pos.getY());
            lastY = pos.getY();
            StrokePath.extend(path, cell, MAX_BLOCKS);
        }

        /** The asphalt block in this column, near the height the stroke was drawn at. */
        BlockPos find(StrokePath.Cell cell) {
            int y = heights.getOrDefault(cell, lastY);
            for (int offset : new int[] {0, -1, 1, -2, 2}) {
                BlockPos pos = new BlockPos(cell.x(), y + offset, cell.z());
                if (level.getBlockState(pos).getBlock() instanceof AsphaltBlock) {
                    return pos;
                }
            }
            return null;
        }
    }

    /** Drops a half-drawn stroke, for a player who leaves while holding the button. */
    static void forget(UUID player) {
        STROKES.remove(player);
    }

    /** Drops every stroke when a server stops; singleplayer would otherwise keep the old world in memory. */
    static void forgetAll() {
        STROKES.clear();
    }

    public PaintRollerItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        Level level = context.getLevel();
        if (player == null || !(level.getBlockState(context.getClickedPos()).getBlock() instanceof AsphaltBlock)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel serverLevel) {
            Stroke stroke = new Stroke(serverLevel, player.isSecondaryUseActive(), style(context.getItemInHand()));
            stroke.add(context.getClickedPos());
            STROKES.put(player.getUUID(), stroke);
        }
        player.startUsingItem(context.getHand());
        return InteractionResult.CONSUME;
    }

    /** Reached when the click was not on asphalt: in the air, or on any other block. */
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!player.isSecondaryUseActive()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            ItemStack roller = player.getItemInHand(hand);
            roller.set(ModDataComponents.ROAD_LINE.get(), style(roller).nextPaint());
        }
        return InteractionResult.SUCCESS;
    }

    /** The style on this roller. A new one carries none yet and paints the yellow dashed centre line. */
    public static RoadLine style(ItemStack roller) {
        return roller.getOrDefault(ModDataComponents.ROAD_LINE.get(), RoadLine.CENTRE_DASHED);
    }

    @Override
    public int getUseDuration(ItemStack itemStack, LivingEntity user) {
        return 72000;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack itemStack) {
        return ItemUseAnimation.NONE;
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack itemStack, int ticksRemaining) {
        // In singleplayer the client shares this class and the player's UUID with the server, so keep out of STROKES.
        if (level.isClientSide()) {
            return;
        }
        Stroke stroke = STROKES.get(entity.getUUID());
        if (stroke == null || stroke.level != level) {
            return;
        }
        HitResult hit = entity.pick(REACH, 1.0F, false);
        if (hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK
                && level.getBlockState(blockHit.getBlockPos()).getBlock() instanceof AsphaltBlock) {
            stroke.add(blockHit.getBlockPos());
        }
        if (ticksRemaining % 4 == 0) {
            showPath(stroke);
        }
    }

    private static void showPath(Stroke stroke) {
        for (StrokePath.Cell cell : stroke.path) {
            BlockPos pos = stroke.find(cell);
            if (pos != null) {
                double top = stroke.level.getBlockState(pos).getShape(stroke.level, pos).max(Direction.Axis.Y);
                stroke.level.sendParticles(ParticleTypes.END_ROD,
                        pos.getX() + 0.5, pos.getY() + top + 0.1, pos.getZ() + 0.5, 1, 0.0, 0.0, 0.0, 0.0);
            }
        }
    }

    @Override
    public boolean releaseUsing(ItemStack itemStack, Level level, LivingEntity entity, int remainingTime) {
        // The client releases first; removing here would delete the stroke before the server paints it.
        if (level.isClientSide()) {
            return false;
        }
        Stroke stroke = STROKES.remove(entity.getUUID());
        if (stroke == null || stroke.level != level || !(entity instanceof Player player) || !player.mayBuild()) {
            return false;
        }
        paint(stroke, player, itemStack);
        return true;
    }

    private static void paint(Stroke stroke, Player player, ItemStack roller) {
        List<StrokePath.Cell> path = stroke.erase ? stroke.path : StrokePath.tidy(stroke.path);
        // Direction numbers run clockwise from north in steps of 45 degrees; the four facings are the even ones.
        int facing = switch (player.getDirection()) {
            case EAST -> 2;
            case SOUTH -> 4;
            case WEST -> 6;
            default -> 0;
        };
        List<StrokePath.Piece> pieces = StrokePath.pieces(path, facing);

        boolean wears = !stroke.erase && !player.hasInfiniteMaterials();
        int usesLeft = wears ? roller.getMaxDamage() - roller.getDamageValue() : Integer.MAX_VALUE;
        int painted = 0;

        for (int i = 0; i < path.size() && painted < usesLeft; i++) {
            BlockPos pos = stroke.find(path.get(i));
            if (pos == null || !stroke.level.mayInteract(player, pos)) {
                continue;
            }
            BlockState state = stroke.level.getBlockState(pos);
            BlockState next = stroke.erase
                    ? state.setValue(RoadLine.PROPERTY, RoadLine.NONE).setValue(RoadShape.PROPERTY, RoadShape.STRAIGHT)
                    : state.setValue(RoadLine.PROPERTY, stroke.line)
                            .setValue(RoadShape.PROPERTY, pieces.get(i).shape())
                            .setValue(AsphaltBlock.FACING, facingFor(pieces.get(i).quarterTurns()));
            if (next != state) {
                stroke.level.setBlock(pos, next, Block.UPDATE_ALL);
                painted++;
            }
        }

        if (wears && painted > 0) {
            roller.hurtAndBreak(painted, player, player.getUsedItemHand());
        }
    }

    private static Direction facingFor(int quarterTurns) {
        return switch (quarterTurns) {
            case 1 -> Direction.EAST;
            case 2 -> Direction.SOUTH;
            case 3 -> Direction.WEST;
            default -> Direction.NORTH;
        };
    }
}
