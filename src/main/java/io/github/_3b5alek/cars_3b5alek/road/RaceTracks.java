package io.github._3b5alek.cars_3b5alek.road;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.registry.ModBlocks;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * All race posts of one dimension: which two make a gate, which checkpoints belong to which line, and each
 * line's best laps. Saved with the world, so a race works however far apart the gates are.
 */
public class RaceTracks extends SavedData {
    /** The second post pairs with a lone one at most this far off, in blocks. */
    private static final int WIDEST = 32;
    /** A new gate becomes a checkpoint of a line at most this far off. */
    private static final int LONGEST = 1500;
    private static final int KEPT = 5;

    /** One player's best lap, in milliseconds. */
    public record Lap(UUID player, String name, int time) {
        static final Codec<Lap> CODEC = RecordCodecBuilder.create(i -> i.group(
                UUIDUtil.CODEC.fieldOf("player").forGetter(Lap::player), Codec.STRING.fieldOf("name").forGetter(Lap::name),
                Codec.INT.fieldOf("time").forGetter(Lap::time)).apply(i, Lap::new));
    }

    /**
     * Two posts to drive between. A line has no {@code line}; a checkpoint names the first post of the line it
     * belongs to, or its own if that line is gone.
     */
    public record Gate(BlockPos a, BlockPos b, Optional<BlockPos> line, List<Lap> best) {
        static final Codec<Gate> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockPos.CODEC.fieldOf("a").forGetter(Gate::a), BlockPos.CODEC.fieldOf("b").forGetter(Gate::b),
                BlockPos.CODEC.optionalFieldOf("line").forGetter(Gate::line),
                Lap.CODEC.listOf().optionalFieldOf("best", List.of()).forGetter(Gate::best)).apply(i, Gate::new));

        public boolean isLine() {
            return line.isEmpty();
        }

        boolean has(BlockPos post) {
            return a.equals(post) || b.equals(post);
        }

        Gate with(List<Lap> laps) {
            return new Gate(a, b, line, List.copyOf(laps));
        }

        /** How far along the way from one point to the other the gate is crossed (0 to 1), or -1 if it is not. */
        public double crossed(Vec3 from, Vec3 to) {
            double ax = a.getX() + 0.5, az = a.getZ() + 0.5;
            double gx = b.getX() + 0.5 - ax, gz = b.getZ() + 0.5 - az;
            double mx = to.x - from.x, mz = to.z - from.z;
            double cross = mx * gz - mz * gx;
            if (Math.abs(cross) < 1.0E-9 || to.y < Math.min(a.getY(), b.getY()) - 3 || to.y > Math.max(a.getY(), b.getY()) + 5) {
                return -1;
            }
            double along = ((ax - from.x) * gz - (az - from.z) * gx) / cross;
            double across = ((ax - from.x) * mz - (az - from.z) * mx) / cross;
            // Ending exactly on the line counts now, so starting on it must not count again.
            return along > 0 && along <= 1 && across >= 0 && across <= 1 ? along : -1;
        }
    }

    private static final Codec<RaceTracks> CODEC = RecordCodecBuilder.create(i -> i.group(
            BlockPos.CODEC.listOf().optionalFieldOf("alone", List.of()).forGetter(tracks -> tracks.alone),
            Gate.CODEC.listOf().optionalFieldOf("gates", List.of()).forGetter(tracks -> tracks.gates)
    ).apply(i, RaceTracks::new));

    private static final SavedDataType<RaceTracks> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(CarsMod.MODID, "race_tracks"), RaceTracks::new, CODEC);

    /** Posts still waiting for their partner. */
    private final List<BlockPos> alone;
    private final List<Gate> gates;

    private RaceTracks() {
        this(List.of(), List.of());
    }

    private RaceTracks(List<BlockPos> alone, List<Gate> gates) {
        this.alone = new ArrayList<>(alone);
        this.gates = new ArrayList<>(gates);
    }

    public static RaceTracks get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    public List<Gate> gates() {
        return gates;
    }

    public @Nullable Gate gate(BlockPos post) {
        return gates.stream().filter(gate -> gate.has(post)).findFirst().orElse(null);
    }

    /** How many checkpoints a lap of this line has to pass. */
    public int checkpoints(BlockPos line) {
        return (int) gates.stream().filter(gate -> gate.line().equals(Optional.of(line))).count();
    }

    private @Nullable Gate nearestLine(BlockPos to, @Nullable Gate except) {
        return gates.stream().filter(gate -> gate.isLine() && gate != except && gate.a().closerThan(to, LONGEST))
                .min(Comparator.comparingDouble(gate -> gate.a().distSqr(to))).orElse(null);
    }

    void addPost(ServerLevel level, BlockPos post, @Nullable Player by) {
        removePost(level, post);
        BlockPos other = alone.stream().filter(at -> at.closerThan(post, WIDEST) && !at.closerThan(post, 1.9)
                && Math.abs(at.getY() - post.getY()) <= 3).min(Comparator.comparingDouble(post::distSqr)).orElse(null);
        setDirty();
        if (other == null) {
            alone.add(post);
            say(by, "first", WIDEST);
            return;
        }
        alone.remove(other);
        Gate line = nearestLine(post, null);
        gates.add(new Gate(other, post, line == null ? Optional.empty() : Optional.of(line.a()), List.of()));
        show(level, gates.getLast());
        if (line == null) {
            say(by, "line_made");
        } else {
            forget(line.a());
            say(by, "checkpoint_made", checkpoints(line.a()), line.a().getX(), line.a().getZ());
        }
    }

    void removePost(ServerLevel level, BlockPos post) {
        if (alone.remove(post)) {
            setDirty();
        }
        Gate gate = gate(post);
        if (gate == null) {
            return;
        }
        gates.remove(gate);
        alone.add(gate.a().equals(post) ? gate.b() : gate.a());
        left(gate);
        setDirty();
    }

    /** A line or checkpoint is gone: its checkpoints join the nearest other line, and that track's times start over. */
    private void left(Gate gone) {
        if (gone.line().isPresent()) {
            forget(gone.line().get());
            return;
        }
        for (int i = 0; i < gates.size(); i++) {
            Gate gate = gates.get(i);
            if (gate.line().equals(Optional.of(gone.a()))) {
                Gate other = nearestLine(gate.a(), gone);
                gates.set(i, new Gate(gate.a(), gate.b(), Optional.of(other == null ? gate.a() : other.a()), List.of()));
                if (other != null) {
                    forget(other.a());
                }
            }
        }
    }

    /** Times on a track that has changed say nothing any more. */
    private void forget(BlockPos line) {
        gates.replaceAll(gate -> gate.isLine() && gate.a().equals(line) ? gate.with(List.of()) : gate);
    }

    private static void show(ServerLevel level, Gate gate) {
        ModBlocks.RACE_POST.get().setFlag(level, gate.a(), !gate.isLine());
        ModBlocks.RACE_POST.get().setFlag(level, gate.b(), !gate.isLine());
    }

    /** Turns a line into a checkpoint of the nearest other line, or a checkpoint into a line. */
    void change(ServerLevel level, BlockPos post, Player by) {
        Gate gate = gate(post);
        if (gate == null) {
            say(by, "first", WIDEST);
            return;
        }
        Gate line = gate.isLine() ? nearestLine(post, gate) : null;
        if (gate.isLine() && line == null) {
            say(by, "only_line");
            return;
        }
        Gate changed = new Gate(gate.a(), gate.b(), line == null ? Optional.empty() : Optional.of(line.a()), List.of());
        gates.set(gates.indexOf(gate), changed);
        left(gate);
        show(level, changed);
        setDirty();
        if (line == null) {
            say(by, "line_made");
        } else {
            forget(line.a());
            say(by, "checkpoint_made", checkpoints(line.a()), line.a().getX(), line.a().getZ());
        }
    }

    /** What this post is, and for a line the best laps. */
    void tell(BlockPos post, Player to) {
        Gate gate = gate(post);
        if (gate == null) {
            say(to, "first", WIDEST);
        } else if (!gate.isLine()) {
            BlockPos line = gate.line().get();
            if (gate(line) == null || line.equals(gate.a())) {
                say(to, "no_line");
            } else {
                say(to, "is_checkpoint", line.getX(), line.getZ());
            }
        } else if (checkpoints(gate.a()) == 0) {
            say(to, "needs_checkpoint");
        } else {
            to.sendSystemMessage(text("best", checkpoints(gate.a())));
            for (int i = 0; i < gate.best().size(); i++) {
                Lap lap = gate.best().get(i);
                to.sendSystemMessage(text("best.lap", i + 1, lap.name(), time(lap.time())));
            }
            if (gate.best().isEmpty()) {
                to.sendSystemMessage(text("best.none"));
            }
        }
    }

    /** Notes a finished lap. True if it is the line's new record. */
    public boolean finish(BlockPos line, Player player, int time) {
        Gate gate = gate(line);
        if (gate == null) {
            return false;
        }
        boolean record = gate.best().isEmpty() || time < gate.best().getFirst().time();
        List<Lap> best = new ArrayList<>(gate.best());
        Lap before = best.stream().filter(lap -> lap.player().equals(player.getUUID())).findFirst().orElse(null);
        if (before == null || time < before.time()) {
            best.remove(before);
            best.add(new Lap(player.getUUID(), player.getGameProfile().name(), time));
            best.sort(Comparator.comparingInt(Lap::time));
            gates.set(gates.indexOf(gate), gate.with(best.subList(0, Math.min(KEPT, best.size()))));
            setDirty();
        }
        return record;
    }

    /** The line's record in milliseconds, or 0 with none. */
    public int record(BlockPos line) {
        Gate gate = gate(line);
        return gate == null || gate.best().isEmpty() ? 0 : gate.best().getFirst().time();
    }

    /** "1:02.35". */
    public static String time(int millis) {
        return "%d:%02d.%02d".formatted(millis / 60000, millis / 1000 % 60, millis / 10 % 100);
    }

    public static Component text(String key, Object... values) {
        return Component.translatable("race." + CarsMod.MODID + "." + key, values);
    }

    private static void say(@Nullable Player to, String key, Object... values) {
        if (to != null) {
            to.sendOverlayMessage(text(key, values));
        }
    }
}
