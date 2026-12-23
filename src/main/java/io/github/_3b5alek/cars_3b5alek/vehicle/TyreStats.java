package io.github._3b5alek.cars_3b5alek.vehicle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github._3b5alek.cars_3b5alek.CarsMod;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;

/**
 * What the road and wear do to the tyres, read from data/cars_3b5alek/car_tyres/default.json (a data pack can
 * replace it). Lists go by kind of wheel: basic, sports, off-road, snow. A grip is the share of the normal
 * braking, turning and holding on that is left.
 *
 * @param speed how fast each kind is on a dry, clear road, as a share of normal
 * @param life how many blocks a set lasts until it is worn out
 * @param wornFrom from this share of the life on, wear starts to be felt
 * @param wornSpeed the share of the speed left on worn out tyres
 * @param wornGrip the share of the grip left on worn out tyres
 */
public record TyreStats(List<Double> wet, List<Double> snow, List<Double> ice, List<Double> speed, List<Double> life,
        double wornFrom, double wornSpeed, double wornGrip) {
    /** What the car stands on. */
    public enum Surface {
        CLEAR, WET, SNOW, ICE
    }

    private static final Codec<List<Double>> KINDS = Codec.doubleRange(0.05, 1).listOf(4, 4);

    public static final Codec<TyreStats> CODEC = RecordCodecBuilder.create(i -> i.group(
            KINDS.fieldOf("wet_grip").forGetter(TyreStats::wet),
            KINDS.fieldOf("snow_grip").forGetter(TyreStats::snow),
            KINDS.fieldOf("ice_grip").forGetter(TyreStats::ice),
            KINDS.fieldOf("clear_speed").forGetter(TyreStats::speed),
            Codec.doubleRange(1, 1.0E9).listOf(4, 4).fieldOf("life").forGetter(TyreStats::life),
            Codec.doubleRange(0, 0.99).fieldOf("worn_from").forGetter(TyreStats::wornFrom),
            Codec.doubleRange(0.1, 1).fieldOf("worn_speed").forGetter(TyreStats::wornSpeed),
            Codec.doubleRange(0.05, 1).fieldOf("worn_grip").forGetter(TyreStats::wornGrip)
    ).apply(i, TyreStats::new));

    private static final List<Double> ALL = List.of(1.0, 1.0, 1.0, 1.0);
    /** Used only if the data file is missing or broken: the road and wear do nothing. */
    private static final TyreStats PLAIN = new TyreStats(ALL, ALL, ALL, ALL, List.of(1.0E9, 1.0E9, 1.0E9, 1.0E9), 0.5, 1, 1);

    private static volatile TyreStats current = PLAIN;

    public static TyreStats current() {
        return current;
    }

    /** How worn out the tyres feel, from 0 to 1. */
    private double felt(int wear) {
        return Math.clamp((wear / (double) CarExtras.WORN_OUT - wornFrom) / (1 - wornFrom), 0, 1);
    }

    /** Whether wear is felt at all yet. */
    public boolean isWorn(int wear) {
        return felt(wear) > 0;
    }

    /** What this car can do on this ground with its tyres as they are. */
    CarStats.Tuning on(CarStats.Tuning car, int wheels, Surface surface, int wear) {
        double grip = switch (surface) {
            case CLEAR -> 1.0;
            case WET -> wet.get(wheels);
            case SNOW -> snow.get(wheels);
            case ICE -> ice.get(wheels);
        };
        double felt = felt(wear);
        boolean winter = surface == Surface.SNOW || surface == Surface.ICE;
        return car.gripping(grip * (1 - (1 - wornGrip) * felt),
                (winter ? 1 : speed.get(wheels)) * (1 - (1 - wornSpeed) * felt));
    }

    /** What driving this far adds to the wear. */
    double wear(int wheels, double blocks) {
        return blocks / life.get(wheels) * CarExtras.WORN_OUT;
    }

    /** Reads the file whenever the server loads its data packs, including on /reload. */
    @EventBusSubscriber(modid = CarsMod.MODID)
    static final class Loader extends SimpleJsonResourceReloadListener<TyreStats> {
        private Loader() {
            super(CODEC, FileToIdConverter.json("car_tyres"));
        }

        @SubscribeEvent
        static void addListener(AddServerReloadListenersEvent event) {
            event.addListener(Identifier.fromNamespaceAndPath(CarsMod.MODID, "car_tyres"), new Loader());
        }

        @Override
        protected void apply(Map<Identifier, TyreStats> files, ResourceManager manager, ProfilerFiller profiler) {
            TyreStats loaded = files.get(Identifier.fromNamespaceAndPath(CarsMod.MODID, "default"));
            if (loaded == null) {
                CarsMod.LOGGER.error("No usable car_tyres/default.json; tyres never wear or slip");
            }
            current = loaded == null ? PLAIN : loaded;
        }
    }
}
