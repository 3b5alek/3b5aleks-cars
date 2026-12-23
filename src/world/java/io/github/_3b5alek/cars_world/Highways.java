package io.github._3b5alek.cars_world;

import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.core.registries.Registries;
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

/** Connects the {@link RoadNetwork} to a running world, and offers the /highway command to find things. */
public final class Highways {
    private static volatile Held held;

    private record Held(ServerLevel level, RoadNetwork network) {
    }

    private Highways() {
    }

    public static RoadNetwork network(ServerLevel level) {
        Held current = held;
        if (current != null && current.level == level) {
            return current.network;
        }
        synchronized (Highways.class) {
            if (held == null || held.level != level) {
                ChunkGenerator generator = level.getChunkSource().getGenerator();
                RandomState random = level.getChunkSource().randomState();
                VillageFinder villages = new VillageFinder(level);
                // Roads are kept a few blocks above the sea. A flat world has no sea but ground close to
                // the bottom, where that rule would lift every road a block above the grass.
                int seaLevel = generator instanceof FlatLevelSource ? level.getMinY() - 8 : generator.getSeaLevel();
                held = new Held(level, new RoadNetwork(level.getSeed(), seaLevel,
                        (x, z) -> generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, random),
                        villages::within));
            }
            return held.network;
        }
    }

    public static void forget(ServerStoppedEvent event) {
        held = null;
    }

    public static void registerCommand(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("highway")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .executes(Highways::find));
    }

    public static final ResourceKey<PlacedFeature> HIGHWAY = ResourceKey.create(Registries.PLACED_FEATURE,
            Identifier.fromNamespaceAndPath(CarsWorldMod.MODID, "highway"));

    /** Whether any biome of this world places highways. */
    private static boolean generatesRoads(ServerLevel level) {
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        return generator.getBiomeSource().possibleBiomes().stream()
                .flatMap(biome -> generator.getBiomeGenerationSettings(biome).features().stream())
                .anyMatch(features -> features.stream().anyMatch(feature -> feature.is(HIGHWAY)));
    }

    private static final String[] NAMES = {"Junction", "Tunnel entrance", "Bridge", "Village street", "Building lot",
            "City lot", "Fuel station"};

    /** Tells where the nearest of each interesting thing is. */
    private static int find(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        if (!generatesRoads(source.getServer().getLevel(Level.OVERWORLD))) {
            source.sendFailure(Component.literal("This world does not generate highways. "
                    + "Flat worlds topped with water or nothing have none."));
            return 0;
        }
        RoadNetwork network = network(source.getServer().getLevel(Level.OVERWORLD));
        double x = source.getPosition().x;
        double z = source.getPosition().z;
        int ci = (int) Math.floor(x / RoadNetwork.SPACING);
        int cj = (int) Math.floor(z / RoadNetwork.SPACING);

        int[][] found = new int[NAMES.length][];
        double[] closest = new double[NAMES.length];
        java.util.Arrays.fill(closest, Double.MAX_VALUE);
        int[] blocks = new int[RoadNetwork.Mode.values().length];
        for (int i = ci - 2; i <= ci + 2; i++) {
            for (int j = cj - 2; j <= cj + 2; j++) {
                for (boolean east : new boolean[] {true, false}) {
                    RoadNetwork.Highway highway = network.highway(i, j, east);
                    RoadNetwork.Node node = highway.from();
                    consider(found, closest, 0, node.x(), node.height(), node.z(), x, z);
                    RoadNetwork.Road road = highway.road();
                    RoadNetwork.Mode before = RoadNetwork.Mode.GROUND;
                    for (double s = 0; s <= road.length(); s += 4) {
                        RoadNetwork.Mode mode = road.mode(s);
                        blocks[mode.ordinal()]++;
                        if (mode != before && mode != RoadNetwork.Mode.GROUND) {
                            // A little before the start of the stretch, so the view is from outside.
                            point(found, closest, mode == RoadNetwork.Mode.TUNNEL ? 1 : 2, road, s - 8, x, z);
                        }
                        before = mode;
                    }
                    for (RoadNetwork.Branch branch : highway.branches()) {
                        int kind = branch.village() != null ? 3 : branch.station() >= 0 ? 6 : branch.lotHalf() > 40 ? 5 : 4;
                        point(found, closest, kind, branch.road(), branch.road().length() - 4, x, z);
                    }
                }
            }
        }
        // City lots are rare, so look further for one, ring by ring.
        for (int ring = 3; ring <= 5 && found[5] == null; ring++) {
            for (int i = ci - ring; i <= ci + ring; i++) {
                for (int j = cj - ring; j <= cj + ring; j++) {
                    if (Math.max(Math.abs(i - ci), Math.abs(j - cj)) != ring) {
                        continue;
                    }
                    for (boolean east : new boolean[] {true, false}) {
                        for (RoadNetwork.Branch branch : network.highway(i, j, east).branches()) {
                            if (branch.lotHalf() > 40) {
                                point(found, closest, 5, branch.road(), branch.road().length() - 4, x, z);
                            }
                        }
                    }
                }
            }
        }
        for (int kind = 0; kind < NAMES.length; kind++) {
            int[] at = found[kind];
            String text = at == null ? NAMES[kind] + ": none nearby"
                    : NAMES[kind] + ": /tp @s " + at[0] + " " + (at[1] + 1) + " " + at[2];
            source.sendSuccess(() -> Component.literal(text), false);
        }
        int all = Math.max(1, blocks[0] + blocks[1] + blocks[2]);
        String share = "Highways around here: " + 100 * blocks[0] / all + "% on the ground, "
                + 100 * blocks[1] / all + "% tunnel, " + 100 * blocks[2] / all + "% bridge";
        source.sendSuccess(() -> Component.literal(share), false);
        return 1;
    }

    private static void point(int[][] found, double[] closest, int kind, RoadNetwork.Road road, double s, double x,
            double z) {
        var sample = road.sample(s);
        consider(found, closest, kind, (int) Math.floor(sample.x()), Math.floorDiv(road.quarters(s) + 3, 4),
                (int) Math.floor(sample.z()), x, z);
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
