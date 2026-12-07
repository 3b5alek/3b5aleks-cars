package io.github._3b5alek.cars_3b5alek.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.StructureTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;

/**
 * Knows where villages will be before the game has made them, by running the game's own village planning for the
 * same seed. Roads are planned far ahead of the chunks, so they cannot wait to see the real village.
 */
public final class VillageFinder {
    /** A village never reaches further than this from the chunk it starts in. */
    private static final int REACH = 144;

    private final ServerLevel level;
    private final Map<String, Optional<Village>> known = new ConcurrentHashMap<>();

    public VillageFinder(ServerLevel level) {
        this.level = level;
    }

    /** Every village whose bounds touch this area. */
    public List<Village> within(Area area) {
        List<Village> found = new ArrayList<>();
        if (!this.level.getServer().getWorldGenSettings().options().generateStructures()) {
            return found;
        }
        ChunkGeneratorStructureState state = this.level.getChunkSource().getGeneratorState();
        for (Holder<StructureSet> set : state.possibleStructureSets()) {
            if (!(set.value().placement() instanceof RandomSpreadStructurePlacement placement)
                    || set.value().structures().stream()
                            .noneMatch(entry -> entry.structure().is(StructureTags.VILLAGE))) {
                continue;
            }
            int spacing = placement.spacing();
            for (int gx = Math.floorDiv((area.minX() - REACH) >> 4, spacing);
                    gx <= Math.floorDiv((area.maxX() + REACH) >> 4, spacing); gx++) {
                for (int gz = Math.floorDiv((area.minZ() - REACH) >> 4, spacing);
                        gz <= Math.floorDiv((area.maxZ() + REACH) >> 4, spacing); gz++) {
                    ChunkPos chunk = placement.getPotentialStructureChunk(state.getLevelSeed(), gx * spacing,
                            gz * spacing);
                    String key = set.getRegisteredName() + " " + chunk.x() + " " + chunk.z();
                    Optional<Village> village = this.known.get(key);
                    if (village == null) {
                        village = placement.isStructureChunk(state, chunk.x(), chunk.z())
                                ? plan(state, set.value().structures(), chunk) : Optional.empty();
                        this.known.put(key, village);
                    }
                    village.filter(v -> v.bounds().intersects(area)).ifPresent(found::add);
                }
            }
        }
        return found;
    }

    /** The same weighted choice, in the same order, as the game makes for a structure set. */
    private Optional<Village> plan(ChunkGeneratorStructureState state, List<StructureSet.StructureSelectionEntry> all,
            ChunkPos chunk) {
        List<StructureSet.StructureSelectionEntry> options = new ArrayList<>(all);
        WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(0L));
        random.setLargeFeatureSeed(state.getLevelSeed(), chunk.x(), chunk.z());
        int total = options.stream().mapToInt(StructureSet.StructureSelectionEntry::weight).sum();
        while (!options.isEmpty()) {
            int index = 0;
            if (all.size() > 1) {
                int choice = random.nextInt(total);
                for (StructureSet.StructureSelectionEntry option : options) {
                    choice -= option.weight();
                    if (choice < 0) {
                        break;
                    }
                    index++;
                }
            }
            StructureSet.StructureSelectionEntry selected = options.get(index);
            StructureStart start = start(state, selected.structure(), chunk);
            if (start.isValid()) {
                return selected.structure().is(StructureTags.VILLAGE) ? Optional.of(describe(start))
                        : Optional.empty();
            }
            options.remove(index);
            total -= selected.weight();
        }
        return Optional.empty();
    }

    private StructureStart start(ChunkGeneratorStructureState state, Holder<Structure> structure, ChunkPos chunk) {
        ChunkGenerator generator = this.level.getChunkSource().getGenerator();
        RandomState randomState = state.randomState();
        Climate.Sampler sampler = randomState.createClimateSampler(SamplerContext.builder().enableCaches().build());
        return structure.value().generate(structure, this.level.dimension(), this.level.registryAccess(), generator,
                generator.getBiomeSource(), sampler, randomState, this.level.getServer().getStructureTemplateManager(),
                state.getLevelSeed(), chunk, 0, this.level, structure.value().biomes()::contains);
    }

    private static Village describe(StructureStart start) {
        List<Area> buildings = new ArrayList<>();
        List<Area> paths = new ArrayList<>();
        Area bounds = null;
        for (StructurePiece piece : start.getPieces()) {
            BoundingBox box = piece.getBoundingBox();
            Area area = new Area(box.minX(), box.minZ(), box.maxX(), box.maxZ());
            bounds = bounds == null ? area : bounds.include(area);
            boolean path = piece instanceof PoolElementStructurePiece pool
                    && pool.getElement().getProjection() == StructureTemplatePool.Projection.TERRAIN_MATCHING;
            (path ? paths : buildings).add(area);
        }
        return new Village((bounds.minX() + bounds.maxX()) / 2, (bounds.minZ() + bounds.maxZ()) / 2, bounds,
                List.copyOf(buildings), List.copyOf(paths));
    }
}
