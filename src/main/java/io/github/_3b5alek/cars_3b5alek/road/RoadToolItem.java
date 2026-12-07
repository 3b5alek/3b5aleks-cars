package io.github._3b5alek.cars_3b5alek.road;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.registry.ModDataComponents;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Creative tool for roads. Click the start, then the end: the way you face at each click is the way the road
 * runs there, and clicking an existing road carries on from it. A see-through shadow shows the result; a third
 * click builds it. Sneak + click a block cancels. Sneak + right-click in the air opens the menu (client side).
 */
public class RoadToolItem extends Item {
    /** How far to either side of a clicked road block to look for its centre line. */
    private static final int CENTRE_SEARCH = 16;

    /** A chosen point: the block and the direction of travel there. */
    public record Anchor(BlockPos pos, int direction) {
    }

    public RoadToolItem(Item.Properties properties) {
        super(properties);
    }

    public static RoadToolSettings settings(ItemStack tool) {
        return tool.getOrDefault(ModDataComponents.ROAD_TOOL.get(), RoadToolSettings.DEFAULT);
    }

    /**
     * The point a click on this block would choose. Used for building and for the preview, so they agree.
     * Facing along a road carries on from its centre line; facing across it starts a side road at the
     * clicked block.
     */
    public static Anchor anchor(Level level, BlockPos clicked, double yaw) {
        Anchor free = new Anchor(clicked.immutable(), RoadDirection.fromYaw(yaw));
        BlockState state = level.getBlockState(clicked);
        if (!(state.getBlock() instanceof AsphaltBlock)) {
            return free;
        }
        boolean painted = state.getValue(RoadLine.PROPERTY) != RoadLine.NONE;
        if (painted && roadDirection(state, yaw) < 0) {
            return free;
        }
        // Look to both sides for the line that marks the middle of the road, one block face at a time:
        // a diagonal walk could slip between the blocks of a diagonal line.
        int across = (RoadDirection.fromYaw(yaw) + 2) % 8;
        int acrossX = (int) Math.signum(Math.round(RoadDirection.x(across) * 2));
        int acrossZ = (int) Math.signum(Math.round(RoadDirection.z(across) * 2));
        int reach = acrossX != 0 && acrossZ != 0 ? 2 * CENTRE_SEARCH : CENTRE_SEARCH;
        boolean[] open = {true, true};
        for (int distance = 0; distance <= reach; distance++) {
            for (int side = 0; side < 2; side++) {
                if (!open[side]) {
                    continue;
                }
                int sign = side == 0 ? 1 : -1;
                int alongX = acrossZ == 0 ? distance : acrossX == 0 ? 0 : (distance + 1) / 2;
                int alongZ = acrossX == 0 ? distance : acrossZ == 0 ? 0 : distance / 2;
                BlockPos pos = clicked.offset(sign * acrossX * alongX, 0, sign * acrossZ * alongZ);
                BlockState there = level.getBlockState(pos);
                if (!(there.getBlock() instanceof AsphaltBlock)) {
                    open[side] = false;
                    continue;
                }
                RoadLine line = there.getValue(RoadLine.PROPERTY);
                if (line == RoadLine.CENTRE_DASHED || line == RoadLine.CENTRE_SOLID) {
                    int direction = roadDirection(there, yaw);
                    return direction < 0 ? free : new Anchor(pos.immutable(), direction);
                }
            }
        }
        return painted ? new Anchor(clicked.immutable(), roadDirection(state, yaw)) : free;
    }

    /**
     * The way a painted line leads that is closest to where the player looks, or -1 if the player looks
     * across it rather than along it.
     */
    private static int roadDirection(BlockState state, double yaw) {
        RoadShape shape = state.getValue(RoadShape.PROPERTY);
        int turns = AsphaltBlock.quarterTurns(state.getValue(AsphaltBlock.FACING));
        int best = -1;
        double closest = 60;
        for (int end : new int[] {shape.firstEnd(), shape.secondEnd()}) {
            int direction = RoadDirection.fromPiece(end + 2 * turns);
            double difference = RoadDirection.between(yaw, direction * 45);
            if (difference <= closest) {
                closest = difference;
                best = direction;
            }
        }
        return best;
    }

    public static RoadCurve curve(Anchor start, Anchor end, String columns) {
        return RoadCurve.between(start.pos().getX(), start.pos().getY(), start.pos().getZ(), start.direction(),
                end.pos().getX(), end.pos().getY(), end.pos().getZ(), end.direction(), columns);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        if (context.getLevel() instanceof ServerLevel level) {
            click(level, player, context.getClickedPos(), context.getItemInHand());
        }
        return InteractionResult.SUCCESS;
    }

    /** Only sneaking does anything in the air: the client opens the menu. */
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return player.isSecondaryUseActive() ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    /** Saving a point on the tool must not look like switching items. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }

    private static void click(ServerLevel level, Player player, BlockPos clicked, ItemStack tool) {
        if (!player.hasInfiniteMaterials() || !player.mayBuild()) {
            say(player, "creative_only");
            return;
        }
        if (player.isSecondaryUseActive()) {
            tool.remove(ModDataComponents.ROAD_SELECTION.get());
            say(player, "cancelled");
            return;
        }
        RoadSelection selection = tool.get(ModDataComponents.ROAD_SELECTION.get());
        if (selection == null || selection.start().dimension() != level.dimension()) {
            Anchor start = anchor(level, clicked, player.getYRot());
            tool.set(ModDataComponents.ROAD_SELECTION.get(), new RoadSelection(
                    GlobalPos.of(level.dimension(), start.pos()), start.direction(), Optional.empty(), 0));
            say(player, "start");
            return;
        }
        Anchor start = new Anchor(selection.start().pos(), selection.startDirection());
        String columns = settings(tool).columns();
        if (selection.end().isEmpty()) {
            Anchor end = anchor(level, clicked, player.getYRot());
            RoadCurve curve = curve(start, end, columns);
            if (check(player, curve)) {
                tool.set(ModDataComponents.ROAD_SELECTION.get(), new RoadSelection(selection.start(),
                        selection.startDirection(), Optional.of(GlobalPos.of(level.dimension(), end.pos())),
                        end.direction()));
                say(player, "end", (int) Math.round(curve.length()) + 1);
            }
            return;
        }
        // Checked again: the menu may have changed the road since the end was chosen.
        RoadCurve curve = curve(start, new Anchor(selection.end().get().pos(), selection.endDirection()), columns);
        if (!check(player, curve)) {
            return;
        }
        List<RoadCurve.Cell> cells = curve.cells();
        if (!RoadBuilder.canBuild(level, player, cells)) {
            say(player, "blocked");
            return;
        }
        int kept = RoadBuilder.build(level, curve, cells, columns);
        tool.remove(ModDataComponents.ROAD_SELECTION.get());
        say(player, kept == 0 ? "built" : "built_kept", kept);
    }

    /** True if the road can be built; otherwise tells the player why not. */
    private static boolean check(Player player, RoadCurve curve) {
        RoadCurve.Problem problem = curve.problem();
        if (problem == RoadCurve.Problem.NONE) {
            return true;
        }
        Object value = switch (problem) {
            case TOO_LONG -> RoadCurve.MAX_LENGTH;
            case TOO_STEEP -> curve.lengthNeeded();
            case TOO_SHARP -> (int) Math.ceil(curve.minimumRadius());
            default -> 0;
        };
        say(player, problem.name().toLowerCase(Locale.ROOT), value);
        return false;
    }

    private static void say(Player player, String key, Object... values) {
        player.sendOverlayMessage(Component.translatable("road_tool." + CarsMod.MODID + "." + key, values));
    }
}
