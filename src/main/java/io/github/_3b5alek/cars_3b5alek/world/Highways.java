package io.github._3b5alek.cars_3b5alek.world;

import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** Connects the {@link HighwayPlan} to a running world, and offers the /highway command to find the roads. */
public final class Highways {
    private static volatile Held held;

    private record Held(ServerLevel level, HighwayPlan plan) {
    }

    private Highways() {
    }

    public static synchronized HighwayPlan plan(ServerLevel level) {
        if (held == null || held.level != level) {
            ChunkGenerator generator = level.getChunkSource().getGenerator();
            RandomState random = level.getChunkSource().randomState();
            held = new Held(level, new HighwayPlan(level.getSeed(), generator.getSeaLevel(),
                    (x, z) -> generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, random)));
        }
        return held.plan;
    }

    public static void forget(ServerStoppedEvent event) {
        held = null;
    }

    public static void registerCommand(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("highway")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .executes(Highways::find));
    }

    /** Tells where the nearest junction, tunnel and bridge are. */
    private static int find(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getServer().getLevel(Level.OVERWORLD);
        HighwayPlan plan = plan(level);
        double x = source.getPosition().x;
        double z = source.getPosition().z;
        int ci = (int) Math.floor(x / HighwayPlan.SPACING);
        int cj = (int) Math.floor(z / HighwayPlan.SPACING);

        int[] blocks = new int[HighwayPlan.Mode.values().length];
        String[] names = {"Junction", "Tunnel entrance", "Bridge"};
        int[][] found = new int[3][];
        double[] closest = {Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE};
        for (int i = ci - 2; i <= ci + 2; i++) {
            for (int j = cj - 2; j <= cj + 2; j++) {
                for (boolean east : new boolean[] {true, false}) {
                    HighwayPlan.Segment segment = plan.segment(i, j, east);
                    HighwayPlan.Node node = segment.from();
                    consider(found, closest, 0, node.x(), node.height(), node.z(), x, z);
                    HighwayPlan.Mode before = HighwayPlan.Mode.GROUND;
                    for (double s = 0; s <= segment.length(); s += 4) {
                        HighwayPlan.Mode mode = segment.mode(s);
                        blocks[mode.ordinal()]++;
                        if (mode != before && mode != HighwayPlan.Mode.GROUND) {
                            // A little before the start of the stretch, so the view is from outside.
                            var sample = segment.sample(s - 8);
                            consider(found, closest, mode == HighwayPlan.Mode.TUNNEL ? 1 : 2,
                                    (int) Math.floor(sample.x()), Math.floorDiv(segment.quarters(s - 8) + 3, 4),
                                    (int) Math.floor(sample.z()), x, z);
                        }
                        before = mode;
                    }
                }
            }
        }
        for (int kind = 0; kind < names.length; kind++) {
            int[] at = found[kind];
            String text = at == null ? names[kind] + ": none nearby"
                    : names[kind] + ": /tp @s " + at[0] + " " + (at[1] + 1) + " " + at[2];
            source.sendSuccess(() -> Component.literal(text), false);
        }
        int all = Math.max(1, blocks[0] + blocks[1] + blocks[2]);
        String share = "Highways around here: " + 100 * blocks[0] / all + "% on the ground, "
                + 100 * blocks[1] / all + "% tunnel, " + 100 * blocks[2] / all + "% bridge";
        source.sendSuccess(() -> Component.literal(share), false);
        return 1;
    }

    private static void consider(int[][] found, double[] closest, int kind, int x, int y, int z, double fromX,
            double fromZ) {
        double distance = Math.hypot(x - fromX, z - fromZ);
        if (distance < closest[kind]) {
            closest[kind] = distance;
            found[kind] = new int[] {x, y, z};
        }
    }
}
