package io.github._3b5alek.cars_3b5alek.money;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.garage.Assembly;
import io.github._3b5alek.cars_3b5alek.garage.CarPartItem;
import io.github._3b5alek.cars_3b5alek.garage.CarPartKind;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBuild;
import io.github._3b5alek.cars_3b5alek.vehicle.CarExtras;
import io.github._3b5alek.cars_3b5alek.vehicle.CarItem;
import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;

/**
 * What the dealer asks and pays, read from data/cars_3b5alek/car_prices/default.json, which a data pack can
 * replace. Only the server has it; the dealer's screen is sent the {@link Goods} when it opens.
 *
 * @param orders the parts people order; never anything the dealer sells, or buying and handing in would earn
 */
public record PriceList(Goods goods, List<Order> orders, FuelPay fuel) {
    /** One kind of order: between {@code least} and {@code most} of an item, at {@code pay} coins each. */
    public record Order(Item item, int least, int most, int pay) {
        static final Codec<Order> CODEC = RecordCodecBuilder.create(i -> i.group(
                BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(Order::item),
                Codec.intRange(1, 64).fieldOf("least").forGetter(Order::least),
                Codec.intRange(1, 64).fieldOf("most").forGetter(Order::most),
                Codec.intRange(1, 1000).fieldOf("pay").forGetter(Order::pay)
        ).apply(i, Order::new));
    }

    /** Fuel deliveries: how many buckets, what they pay, and how far off the station is, in blocks. */
    public record FuelPay(int least, int most, double perBucket, double perHundredBlocks, int nearest, int furthest) {
        static final Codec<FuelPay> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(1, 32).fieldOf("least_buckets").forGetter(FuelPay::least),
                Codec.intRange(1, 32).fieldOf("most_buckets").forGetter(FuelPay::most),
                Codec.doubleRange(0, 1000).fieldOf("per_bucket").forGetter(FuelPay::perBucket),
                Codec.doubleRange(0, 1000).fieldOf("per_hundred_blocks").forGetter(FuelPay::perHundredBlocks),
                Codec.intRange(64, 100000).fieldOf("nearest").forGetter(FuelPay::nearest),
                Codec.intRange(64, 100000).fieldOf("furthest").forGetter(FuelPay::furthest)
        ).apply(i, FuelPay::new));
    }

    /** What is bought and sold: coins for each part, and the share of that the dealer pays for one. */
    public record Goods(double share, Map<String, Integer> parts) {
        public static final StreamCodec<ByteBuf, Goods> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.DOUBLE, Goods::share,
                ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.VAR_INT), Goods::parts,
                Goods::new);

        /** Coins for a new part, or 0 if it is not for sale. */
        public int part(CarPartKind kind) {
            return parts.getOrDefault(kind.id(), 0);
        }

        /** Coins for a new car: all its parts together. 0 if one of them is not for sale. */
        public int car(CarBuild build) {
            Assembly pieces = new Assembly();
            pieces.takeApart(build);
            int sum = 0;
            for (CarPartKind kind : pieces.parts()) {
                if (part(kind) == 0) {
                    return 0;
                }
                sum += part(kind);
            }
            return sum;
        }

        /** What the dealer pays for {@code count} of this item; 0 for what it does not take. */
        public int offer(ItemStack stack, int count) {
            double worth = 0;
            if (stack.getItem() instanceof CarPartItem part) {
                worth = part(part.kind) * tread(CarPartItem.wear(stack));
            } else if (stack.is(ModItems.CAR.get())) {
                Assembly pieces = new Assembly();
                pieces.takeApart(CarItem.build(stack));
                double tread = tread(CarItem.extras(stack).wear());
                for (CarPartKind kind : pieces.parts()) {
                    worth += part(kind) * (kind.slot == CarPartKind.Slot.WHEEL ? tread : 1);
                }
            }
            return (int) Math.floor(worth * count * share + 1.0E-6);
        }

        private static double tread(int wear) {
            return CarExtras.tread(wear) / 100.0;
        }
    }

    private static final Codec<PriceList> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.doubleRange(0, 1).fieldOf("sell_share").forGetter(list -> list.goods.share),
            Codec.unboundedMap(Codec.STRING, Codec.intRange(0, 100000)).fieldOf("parts").forGetter(list -> list.goods.parts),
            Order.CODEC.listOf().fieldOf("orders").forGetter(PriceList::orders),
            FuelPay.CODEC.fieldOf("fuel").forGetter(PriceList::fuel)
    ).apply(i, (share, parts, orders, fuel) -> new PriceList(new Goods(share, parts), orders, fuel)));

    private static final PriceList NOTHING = new PriceList(new Goods(0, Map.of()), List.of(),
            new FuelPay(1, 1, 0, 0, 64, 64));

    private static volatile PriceList current = NOTHING;

    /** Only for the server's side: a client that is not the host has nothing here. */
    public static PriceList current() {
        return current;
    }

    @EventBusSubscriber(modid = CarsMod.MODID)
    static final class Loader extends SimpleJsonResourceReloadListener<PriceList> {
        private Loader() {
            super(CODEC, FileToIdConverter.json("car_prices"));
        }

        @SubscribeEvent
        static void addListener(AddServerReloadListenersEvent event) {
            event.addListener(Identifier.fromNamespaceAndPath(CarsMod.MODID, "car_prices"), new Loader());
        }

        @Override
        protected void apply(Map<Identifier, PriceList> files, ResourceManager manager, ProfilerFiller profiler) {
            PriceList list = files.get(Identifier.fromNamespaceAndPath(CarsMod.MODID, "default"));
            if (list == null) {
                CarsMod.LOGGER.error("No usable car_prices/default.json; the dealer has nothing to sell");
            }
            current = list == null ? NOTHING : list;
        }
    }
}
