package io.github._3b5alek.cars_3b5alek.vehicle;

import io.github._3b5alek.cars_3b5alek.registry.ModSounds;
import io.github._3b5alek.cars_3b5alek.road.RaceTracks;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

/**
 * The lap one car is on. Kept by the server, from the driver crossing a line until they get out. A lap
 * counts once every checkpoint of the line has been passed, in any order.
 */
class RaceRun {
    /** Further than any car goes in a tick: it was moved, not driven. */
    private static final double JUMP = 12;

    private @Nullable UUID driver;
    private @Nullable BlockPos line;
    /** In milliseconds of game time, to a fraction of a tick. */
    private double started;
    private final Set<BlockPos> passed = new HashSet<>();
    private int last;

    private record Crossing(RaceTracks.Gate gate, double when) {
    }

    void moved(ServerLevel level, @Nullable ServerPlayer by, Vec3 from, Vec3 to) {
        if (by == null || !by.getUUID().equals(this.driver)) {
            this.line = null;
            this.last = 0;
            this.driver = by == null ? null : by.getUUID();
        }
        double distance = from.distanceToSqr(to);
        if (by == null || distance == 0 || distance > JUMP * JUMP) {
            return;
        }
        RaceTracks tracks = RaceTracks.get(level);
        List<Crossing> crossings = new ArrayList<>(1);
        for (RaceTracks.Gate gate : tracks.gates()) {
            double along = gate.crossed(from, to);
            if (along >= 0) {
                crossings.add(new Crossing(gate, along));
            }
        }
        crossings.sort(Comparator.comparingDouble(Crossing::when));
        for (Crossing crossing : crossings) {
            crossed(level, tracks, by, crossing.gate(), (level.getGameTime() + crossing.when()) * 50);
        }
    }

    private void crossed(ServerLevel level, RaceTracks tracks, ServerPlayer by, RaceTracks.Gate gate, double now) {
        if (!gate.isLine()) {
            if (this.line != null && gate.line().get().equals(this.line) && this.passed.add(gate.a())) {
                int all = tracks.checkpoints(this.line);
                by.sendOverlayMessage(RaceTracks.text("checkpoint", this.passed.size(), all,
                        RaceTracks.time((int) (now - this.started))));
                beep(level, by, 1.0F);
                show(tracks, by, now);
            }
            return;
        }
        int all = tracks.checkpoints(gate.a());
        if (all == 0) {
            by.sendOverlayMessage(RaceTracks.text("needs_checkpoint"));
            return;
        }
        if (gate.a().equals(this.line) && this.passed.size() >= all) {
            this.last = (int) (now - this.started);
            boolean record = tracks.finish(gate.a(), by, this.last);
            by.sendOverlayMessage(RaceTracks.text(record ? "lap_record" : "lap", RaceTracks.time(this.last)));
            if (record) {
                Component news = RaceTracks.text("record", by.getDisplayName(), RaceTracks.time(this.last));
                level.players().stream().filter(near -> near.distanceToSqr(by) < 128 * 128)
                        .forEach(near -> near.sendSystemMessage(news));
            }
        } else if (gate.a().equals(this.line) && !this.passed.isEmpty()) {
            by.sendOverlayMessage(RaceTracks.text("missed", all - this.passed.size()));
        } else {
            by.sendOverlayMessage(RaceTracks.text("go"));
        }
        this.line = gate.a();
        this.started = now;
        this.passed.clear();
        beep(level, by, 1.5F);
        show(tracks, by, now);
    }

    private static void beep(ServerLevel level, ServerPlayer by, float pitch) {
        level.playSound(null, by.getX(), by.getY(), by.getZ(), ModSounds.KEY_BEEP.get(),
                net.minecraft.sounds.SoundSource.PLAYERS, 0.7F, pitch);
    }

    private void show(RaceTracks tracks, ServerPlayer by, double now) {
        // The crossing was a moment ago; the screen's clock goes on from the present.
        int running = (int) ((by.level().getGameTime() + 1) * 50.0 - this.started);
        PacketDistributor.sendToPlayer(by, new RacePayload(running, this.passed.size(), tracks.checkpoints(this.line),
                this.last, tracks.record(this.line)));
    }
}
