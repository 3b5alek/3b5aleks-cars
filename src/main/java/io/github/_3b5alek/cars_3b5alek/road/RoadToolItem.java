package io.github._3b5alek.cars_3b5alek.road;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.registry.ModDataComponents;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Creative tool for straight roads: click the start, click the end, check the sparkling outline, click again
 * to build. Sneak + click a block cancels. Sneak + right-click in the air opens the menu (handled by the client).
 * The server keeps the chosen points and does all the building.
 */
public class RoadToolItem extends Item {
    private static final class Selection {
        final ServerLevel level;
        final BlockPos start;
        @Nullable BlockPos end;

        Selection(ServerLevel level, BlockPos start) {
            this.level = level;
            this.start = start;
        }
    }

    private static final Map<UUID, Selection> SELECTIONS = new HashMap<>();

    public RoadToolItem(Item.Properties properties) {
        super(properties);
    }

    public static RoadToolSettings settings(ItemStack tool) {
        return tool.getOrDefault(ModDataComponents.ROAD_TOOL.get(), RoadToolSettings.DEFAULT);
    }

    static void forget(UUID player) {
        SELECTIONS.remove(player);
    }

    static void forgetAll() {
        SELECTIONS.clear();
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

    private static void click(ServerLevel level, Player player, BlockPos clicked, ItemStack tool) {
        if (!player.hasInfiniteMaterials() || !player.mayBuild()) {
            say(player, "creative_only");
            return;
        }
        UUID id = player.getUUID();
        if (player.isSecondaryUseActive()) {
            SELECTIONS.remove(id);
            say(player, "cancelled");
            return;
        }
        Selection selection = SELECTIONS.get(id);
        if (selection == null || selection.level != level) {
            SELECTIONS.put(id, new Selection(level, clicked.immutable()));
            say(player, "start");
        } else if (selection.end == null) {
            RoadPlan plan = plan(selection.start, clicked);
            if (plan.tooLong()) {
                say(player, "too_long", RoadPlan.MAX_LENGTH);
            } else if (plan.tooSteep()) {
                say(player, "too_steep", plan.lengthNeeded());
            } else {
                selection.end = clicked.immutable();
                say(player, "end", plan.length());
            }
        } else {
            RoadPlan plan = plan(selection.start, selection.end);
            String columns = settings(tool).columns();
            if (!RoadBuilder.canBuild(level, player, plan, columns)) {
                say(player, "blocked");
                return;
            }
            int kept = RoadBuilder.build(level, plan, columns);
            SELECTIONS.remove(id);
            say(player, kept == 0 ? "built" : "built_kept", kept);
        }
    }

    private static RoadPlan plan(BlockPos start, BlockPos end) {
        return RoadPlan.between(start.getX(), start.getY(), start.getZ(), end.getX(), end.getY(), end.getZ());
    }

    private static void say(Player player, String key, Object... values) {
        player.sendOverlayMessage(Component.translatable("road_tool." + CarsMod.MODID + "." + key, values));
    }

    /** Sparkles for the player holding the tool: the start block, then both edges of the planned road. */
    @Override
    public void inventoryTick(ItemStack tool, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
        if (!(owner instanceof ServerPlayer player) || level.getGameTime() % 10 != 0
                || (slot != EquipmentSlot.MAINHAND && slot != EquipmentSlot.OFFHAND)) {
            return;
        }
        Selection selection = SELECTIONS.get(player.getUUID());
        if (selection == null || selection.level != level) {
            return;
        }
        if (selection.end == null) {
            sparkle(level, player, selection.start.getX() + 0.5, selection.start.getY() + 1.2,
                    selection.start.getZ() + 0.5);
            return;
        }
        RoadPlan plan = plan(selection.start, selection.end);
        int width = settings(tool).columns().length();
        int first = -(width / 2);
        // The outer faces of the first and last column, measured in blocks to the right of the start.
        double[] edges = {first - 0.5, first + width - 0.5};
        for (int along = 0; along < plan.length(); along++) {
            for (double edge : edges) {
                double x = plan.startX() + 0.5 + plan.forwardX() * along - plan.forwardZ() * edge;
                double z = plan.startZ() + 0.5 + plan.forwardZ() * along + plan.forwardX() * edge;
                sparkle(level, player, x, plan.surfaceQuarters(along) / 4.0 + 0.2, z);
            }
        }
    }

    private static void sparkle(ServerLevel level, ServerPlayer player, double x, double y, double z) {
        level.sendParticles(player, ParticleTypes.END_ROD, true, false, x, y, z, 1, 0.0, 0.0, 0.0, 0.0);
    }
}
