package io.github._3b5alek.cars_3b5alek.money;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jspecify.annotations.Nullable;

/**
 * Everyone's jobs. A player has three offers a day, the same at every desk, and does one job at a time; an offer
 * that was done is used up for that day. Saved with the world.
 */
public class JobBoard extends SavedData {
    /** Offers a day. */
    public static final int OFFERS = 3;
    /** By the world's age, so that jobs go on coming in a world where the sun stands still. */
    private static final int DAY = 24000;
    /** How far from the station's pump the loading arm may be, and from the arm the one who gets paid, in blocks. */
    private static final int ARM_REACH = 32;
    private static final int PLAYER_REACH = 64;

    /** One player's job, and which offers of {@code day} they have done (a bit each). */
    private record Entry(Optional<Job> job, long day, int done) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
                Job.CODEC.optionalFieldOf("job").forGetter(Entry::job), Codec.LONG.fieldOf("day").forGetter(Entry::day),
                Codec.INT.fieldOf("done").forGetter(Entry::done)).apply(i, Entry::new));
        static final Entry NEW = new Entry(Optional.empty(), 0, 0);
    }

    private static final Codec<JobBoard> CODEC = Codec.unboundedMap(UUIDUtil.STRING_CODEC, Entry.CODEC)
            .fieldOf("players").xmap(JobBoard::new, board -> board.players).codec();
    private static final SavedDataType<JobBoard> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(CarsMod.MODID, "jobs"), () -> new JobBoard(Map.of()), CODEC);

    private final Map<UUID, Entry> players;

    private JobBoard(Map<UUID, Entry> players) {
        this.players = new HashMap<>(players);
    }

    public static JobBoard get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    private Entry entry(Player player) {
        return this.players.getOrDefault(player.getUUID(), Entry.NEW);
    }

    public @Nullable Job job(Player player) {
        return entry(player).job.orElse(null);
    }

    private void set(Player player, @Nullable Job job) {
        Entry before = entry(player);
        this.players.put(player.getUUID(), new Entry(Optional.ofNullable(job), before.day, before.done));
        setDirty();
    }

    private static long today(ServerLevel level) {
        return level.getServer().overworld().getGameTime() / DAY;
    }

    public boolean isDone(ServerLevel level, Player player, int number) {
        Entry entry = entry(player);
        return entry.day == today(level) && (entry.done & 1 << number) != 0;
    }

    /** Today's offers for this player: parts to bring, and fuel for a station if one is known far enough from this desk. */
    public List<Job> offers(ServerLevel level, BlockPos desk, Player player) {
        PriceList prices = PriceList.current();
        long day = today(level);
        List<Job> offers = new ArrayList<>();
        RandomSource random = RandomSource.create(level.getSeed() ^ player.getUUID().getLeastSignificantBits()
                ^ day * 341873128712L);
        List<PriceList.Order> orders = new ArrayList<>(prices.orders());
        for (int number = 0; number < OFFERS && !orders.isEmpty(); number++) {
            PriceList.Order order = orders.remove(random.nextInt(orders.size()));
            int count = order.least() + random.nextInt(Math.max(1, order.most() - order.least() + 1));
            offers.add(new Job(day, number, order.item(), count, count * order.pay(), Optional.empty(), 0));
        }
        Job fuel = fuel(level, desk, prices.fuel(), day, random);
        if (fuel != null) {
            if (!offers.isEmpty()) {
                offers.removeFirst();
            }
            offers.addFirst(fuel);
        }
        return offers;
    }

    private static @Nullable Job fuel(ServerLevel level, BlockPos desk, PriceList.FuelPay pay, long day, RandomSource random) {
        if (level.dimension() != Level.OVERWORLD) {
            return null;
        }
        double which = random.nextDouble();
        double load = random.nextDouble();
        List<FuelStops.Stop> stops = FuelStops.get(level).between(desk, pay.nearest(), pay.furthest(), pay.least() * 1000);
        if (stops.isEmpty()) {
            return null;
        }
        FuelStops.Stop stop = stops.get((int) (which * stops.size()));
        int most = Math.clamp(stop.room() / 1000, pay.least(), Math.max(pay.least(), pay.most()));
        int buckets = pay.least() + (int) (load * (most - pay.least() + 1));
        double coins = buckets * pay.perBucket() + FuelStops.distance(desk, stop.pump()) / 100 * pay.perHundredBlocks();
        return new Job(day, 0, ModItems.FUEL_BUCKET.get(), buckets, Math.max(1, (int) Math.round(coins)),
                Optional.of(stop.pump()), 0);
    }

    /** Takes one of today's offers. False if it is done, or another job is not finished yet. */
    public boolean take(ServerLevel level, BlockPos desk, ServerPlayer player, int number) {
        if (job(player) != null || isDone(level, player, number)) {
            return false;
        }
        for (Job offer : offers(level, desk, player)) {
            if (offer.number() == number) {
                set(player, offer);
                offer.station().ifPresent(at -> player.sendSystemMessage(text("fuel_taken", offer.count(), at.getX(), at.getZ())));
                return true;
            }
        }
        return false;
    }

    public void drop(Player player) {
        if (job(player) != null) {
            set(player, null);
        }
    }

    /** How many of an item a player carries; only plain ones count, as with the coins. */
    public static int carried(Player player, Item item) {
        Inventory inventory = player.getInventory();
        int count = 0;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            count += stack.is(item) ? stack.getCount() : 0;
        }
        return count;
    }

    /** Hands the ordered parts over for the coins. False if there are too few. */
    public boolean handIn(ServerLevel level, ServerPlayer player) {
        Job job = job(player);
        if (job == null || job.isFuel() || carried(player, job.item()) < job.count()) {
            return false;
        }
        Inventory inventory = player.getInventory();
        int left = job.count();
        for (int slot = 0; slot < inventory.getContainerSize() && left > 0; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.is(job.item())) {
                int taken = Math.min(left, stack.getCount());
                inventory.removeItem(slot, taken);
                left -= taken;
            }
        }
        finish(level, player, job);
        return true;
    }

    private void finish(ServerLevel level, ServerPlayer player, Job job) {
        long today = today(level);
        Entry before = entry(player);
        // A job from an earlier day uses up none of today's.
        int done = before.day == today ? before.done : 0;
        if (job.day() == today) {
            done |= 1 << job.number();
        }
        this.players.put(player.getUUID(), new Entry(Optional.empty(), today, done));
        setDirty();
        Coins.give(player, job.pay());
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5F, 1.4F);
        player.sendSystemMessage(text("paid", job.pay()));
    }

    /**
     * A loading arm moved fuel: out of a trailer (more than 0) or into one (less). Out counts for whoever has a
     * delivery to a station here and is near; in counts against it, so fuel from that station itself earns nothing.
     */
    public static void unloaded(ServerLevel level, BlockPos arm, int amount) {
        if (amount == 0 || level.dimension() != Level.OVERWORLD) {
            return;
        }
        JobBoard board = get(level);
        ServerPlayer nearest = null;
        double closest = PLAYER_REACH * PLAYER_REACH;
        for (ServerPlayer player : level.players()) {
            Job job = board.job(player);
            double distance = player.distanceToSqr(arm.getX() + 0.5, arm.getY() + 0.5, arm.getZ() + 0.5);
            if (job != null && job.isFuel() && distance < closest
                    && FuelStops.distance(job.station().get(), arm) <= ARM_REACH) {
                nearest = player;
                closest = distance;
            }
        }
        if (nearest == null) {
            return;
        }
        Job job = board.job(nearest);
        Job now = job.withDelivered(job.delivered() + amount);
        if (now.delivered() >= now.count() * 1000) {
            board.finish(level, nearest, now);
            return;
        }
        board.set(nearest, now);
        if (now.buckets() != job.buckets()) {
            nearest.sendOverlayMessage(text("progress", now.buckets(), now.count()));
        }
    }

    public static Component text(String key, Object... values) {
        return Component.translatable("job." + CarsMod.MODID + "." + key, values);
    }
}
