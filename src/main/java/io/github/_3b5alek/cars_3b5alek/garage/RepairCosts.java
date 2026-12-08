package io.github._3b5alek.cars_3b5alek.garage;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github._3b5alek.cars_3b5alek.CarsMod;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import org.jspecify.annotations.Nullable;

/**
 * What mends each broken part, read from data/cars_3b5alek/car_repair/default.json, which
 * tools/make-car-recipes.py writes and a data pack can replace.
 */
@EventBusSubscriber(modid = CarsMod.MODID)
public final class RepairCosts extends SimpleJsonResourceReloadListener<RepairCosts.File> {
    public record Cost(Item item, int count) {
        static final Codec<Cost> CODEC = RecordCodecBuilder.create(i -> i.group(
                BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(Cost::item),
                Codec.intRange(1, 64).fieldOf("count").forGetter(Cost::count)
        ).apply(i, Cost::new));
    }

    public record File(Map<String, Cost> costs) {
        static final Codec<File> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.unboundedMap(Codec.STRING, Cost.CODEC).fieldOf("costs").forGetter(File::costs)
        ).apply(i, File::new));
    }

    private static volatile Map<String, Cost> current = Map.of();

    private RepairCosts() {
        super(File.CODEC, FileToIdConverter.json("car_repair"));
    }

    /** Null if the data does not say, in which case the part cannot be repaired. */
    public static @Nullable Cost of(CarPartKind part) {
        return current.get(part.id());
    }

    @SubscribeEvent
    static void addListener(AddServerReloadListenersEvent event) {
        event.addListener(Identifier.fromNamespaceAndPath(CarsMod.MODID, "car_repair"), new RepairCosts());
    }

    @Override
    protected void apply(Map<Identifier, File> files, ResourceManager manager, ProfilerFiller profiler) {
        File file = files.get(Identifier.fromNamespaceAndPath(CarsMod.MODID, "default"));
        if (file == null) {
            CarsMod.LOGGER.error("No usable car_repair/default.json; broken parts cannot be repaired");
        }
        current = file == null ? Map.of() : file.costs();
    }
}
