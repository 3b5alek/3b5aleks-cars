package io.github._3b5alek.cars_3b5alek.vehicle;

import io.github._3b5alek.cars_3b5alek.registry.ModBlocks;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.fuel.FuelCanItem;
import io.github._3b5alek.cars_3b5alek.fuel.FuelStats;
import io.github._3b5alek.cars_3b5alek.fuel.FuelStatsLoader;
import io.github._3b5alek.cars_3b5alek.fuel.Fueled;
import io.github._3b5alek.cars_3b5alek.garage.Assembly;
import io.github._3b5alek.cars_3b5alek.garage.CarPartKind;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.entity.vehicle.VehicleEntity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.entity.PartEntity;

/**
 * A car: one seat, arcade driving. What it is made of (see CarBuild) changes its looks, size and,
 * through CarStats, how it drives.
 *
 * The server does all the moving. It reads which keys the driver holds (vanilla already sends
 * them) and clients only show the result. That is unlike a boat, where the driver's own game
 * moves it: this cannot be cheated as easily, but on a distant server it reacts a bit late.
 */
public class CarEntity extends VehicleEntity implements Fueled {
    public static final TagKey<Block> FAST_ROAD =
            TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(CarsMod.MODID, "fast_road"));

    /** A car takes about twice the beating a boat does. */
    private static final float TOUGHNESS = 2.0F;
    /** No single blow does more than this (after toughness), so even an axe needs several. */
    private static final float MOST_PER_HIT = 1.5F;
    /**
     * How fast dents are forgotten, per tick. A punch adds 5 and punches are 5 ticks apart,
     * so this has to be well below 1 or fists could never break the car (it breaks above 40).
     */
    private static final float DAMAGE_FADE = 0.25F;

    private static final ResourceKey<DamageType> HIT = ResourceKey.create(Registries.DAMAGE_TYPE,
            Identifier.fromNamespaceAndPath(CarsMod.MODID, "car_hit"));

    private static final EntityDataAccessor<Integer> DATA_BUILD =
            SynchedEntityData.defineId(CarEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_FUEL_PERCENT =
            SynchedEntityData.defineId(CarEntity.class, EntityDataSerializers.INT);
    /** The entity id of the trailer or car this truck pulls, or -1. */
    private static final EntityDataAccessor<Integer> DATA_TRAILER =
            SynchedEntityData.defineId(CarEntity.class, EntityDataSerializers.INT);
    /** Where the fifth wheel is on the semi tractor's drawing, in sixteenths from the nose. */
    private static final int HITCH_Z = 70;
    /** The entity id of the tow truck pulling this car, or -1, and whether it hangs by its tail. */
    private static final EntityDataAccessor<Integer> DATA_TOWED_BY =
            SynchedEntityData.defineId(CarEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_TOWED_BACKWARDS =
            SynchedEntityData.defineId(CarEntity.class, EntityDataSerializers.BOOLEAN);
    /** Where a car's bumper hangs behind the tow truck, in sixteenths from the truck's nose, and how high. */
    private static final int HOOK_Z = 95;
    private static final double HOOK_LIFT = 0.72;
    /** How close a car's bumper must be to the hook for G to pick it up, in blocks. */
    private static final double HOOK_REACH = 3.5;
    /** Each tick what is left of the gap shrinks to this share, so the car slides onto the hook. */
    private static final double REEL = 0.85;
    /** How far a towed car can swing out behind its truck, in degrees. */
    private static final float MOST_FOLD = 60;
    /** While towed: where it was before the truck last placed it, and when; see TankTrailerEntity. */
    private Vec3 towedFrom = Vec3.ZERO;
    private float towedFromYaw;
    private long towedAt = -1;
    private Vec3 reel = Vec3.ZERO;
    /** Client only: the heading the server last told of, or NaN. */
    private float toldYaw = Float.NaN;
    /** The lap this car is on. */
    private final RaceRun race = new RaceRun();
    /** Saved: the trailer or car this truck pulls, to find it again after loading. */
    private java.util.@org.jspecify.annotations.Nullable UUID trailerId;
    private static final EntityDataAccessor<Boolean> DATA_LIGHTS =
            SynchedEntityData.defineId(CarEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_DOORS =
            SynchedEntityData.defineId(CarEntity.class, EntityDataSerializers.BOOLEAN);
    /** Who sits where: entity ids by seat, the driver's seat first, -1 for an empty seat. */
    private static final EntityDataAccessor<String> DATA_SEATS =
            SynchedEntityData.defineId(CarEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> DATA_PLATE =
            SynchedEntityData.defineId(CarEntity.class, EntityDataSerializers.STRING);
    /** The paint shop's colour: 0 for the factory paint, otherwise a dye's number + 1. */
    private static final EntityDataAccessor<Integer> DATA_PAINT =
            SynchedEntityData.defineId(CarEntity.class, EntityDataSerializers.INT);
    /** Which keys fit (0 for none yet) and whether the car is locked; see CarLock. */
    private static final EntityDataAccessor<Long> DATA_LOCK =
            SynchedEntityData.defineId(CarEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> DATA_LOCKED =
            SynchedEntityData.defineId(CarEntity.class, EntityDataSerializers.BOOLEAN);
    /** Who fitted the first key. Only the server keeps this. */
    private java.util.Optional<java.util.UUID> lockOwner = java.util.Optional.empty();
    /** Which lamps are lit besides the headlights: the bits LEFT, RIGHT, HAZARD, BRAKE and REVERSE. */
    private static final EntityDataAccessor<Byte> DATA_SIGNALS =
            SynchedEntityData.defineId(CarEntity.class, EntityDataSerializers.BYTE);
    public static final int LEFT = 1;
    public static final int RIGHT = 2;
    public static final int HAZARD = 4;
    public static final int BRAKE = 8;
    public static final int REVERSE = 16;
    /** All four corners flash for a moment: the car's answer to its key. */
    public static final int FLASH = 64;
    /** A police car's light bar and siren. */
    public static final int SIREN = 32;
    /** A tow truck's amber bar, while it pulls a car. Never stored: clients work it out. */
    public static final int BEACON = 256;
    private static final int FLASH_TICKS = 32;
    private int flashing;
    /** An indicator switches itself off once the car has turned this far its way and the steering is let go. */
    private static final float TURN_DONE = 30.0F;
    private float turnedSinceSignal;
    private int hornWait;

    /** The solid boxes along the car. On a server their ids follow the car's, as they are made right after it. */
    private final CarPart[] parts = new CarPart[CarFootprint.BOXES];
    /** To count one explosion or sweep once, however many boxes it touches. */
    private long lastHitTime = -1;
    private Entity lastHitter;

    /**
     * What is in the boot. Only the slots the storage level gives are ever shown. It lives on
     * the car in the world, never on the car item: a broken car drops its contents.
     */
    private final SimpleContainer storage = new SimpleContainer(54) {
        /** Closes the screen once the car is gone or far away, so nothing can be taken twice. */
        @Override
        public boolean stillValid(Player player) {
            return !CarEntity.this.isRemoved() && player.level() == CarEntity.this.level()
                    && player.distanceToSqr(CarEntity.this) <= 64 && !CarEntity.this.lockedFor(player);
        }
    };

    /** The disc in the radio, shown to everyone, and the world's age when it began to play (0 while off). */
    private static final EntityDataAccessor<ItemStack> DATA_DISC =
            SynchedEntityData.defineId(CarEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Long> DATA_RADIO_SINCE =
            SynchedEntityData.defineId(CarEntity.class, EntityDataSerializers.LONG);
    /** The radio's slot. A disc put in plays at once, as in a jukebox. */
    private final SimpleContainer radio = new SimpleContainer(1) {
        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            ItemStack disc = this.getItem(0);
            if (!CarEntity.this.level().isClientSide()
                    && !ItemStack.matches(disc, CarEntity.this.entityData.get(DATA_DISC))) {
                CarEntity.this.entityData.set(DATA_DISC, disc.copy());
                playRadio(true);
            }
        }

        @Override
        public boolean stillValid(Player player) {
            return CarEntity.this.storage.stillValid(player);
        }
    };
    /** Client only: the song this game has started for the car, by when it began. */
    public long heardSince;
    /** Client only: how far through a wipe the blades are, in ticks; 0 is parked. */
    private int wiping;
    private boolean wet;
    private static final int WIPE = 26;

    /** For this long after getting out, a player still answers for what the car hits. */
    private static final int STILL_THE_DRIVER_TICKS = 40;
    private Player lastDriver;
    private long lastDriverTime;

    /** How far the car has dropped since it last stood on something. */
    private double fallen;
    private boolean crashed;

    /** The lean of the drawn car, worked out by each client for itself. */
    private CarTilt tilt = CarTilt.LEVEL;
    private CarTilt tiltBefore = CarTilt.LEVEL;

    /** For turning the drawn wheels, also worked out by each client: blocks rolled and steering angle. */
    private double rolled;
    private double rolledBefore;
    private float steer;
    private float steerBefore;
    /** Client only: the doors open for a moment when someone gets in or out. */
    private float doorOpen;
    private float doorOpenBefore;
    private int doorTimer;
    private int ridersSeen = -1;
    /** Server only: the invisible light blocks this car's headlights have placed on the road. */
    /** The headlight glow this game has put on the road (client only). */
    private final java.util.Map<BlockPos, Long> beams = new java.util.HashMap<>();
    /** Where the headlight light was last worked out from, on this player's game. */
    private @org.jspecify.annotations.Nullable Vec3 beamFrom;
    private float beamYaw;

    public CarEntity(EntityType<? extends CarEntity> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
        for (int i = 0; i < this.parts.length; i++) {
            this.parts[i] = new CarPart(this, i);
        }
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public PartEntity<?>[] getParts() {
        return this.parts;
    }

    /** Gives the boxes on a client the same ids they have on the server. */
    @Override
    public void recreateFromPacket(ClientboundAddEntityPacket packet) {
        super.recreateFromPacket(packet);
        for (int i = 0; i < this.parts.length; i++) {
            this.parts[i].setId(packet.getId() + 1 + i);
        }
        placeParts();
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (DATA_BUILD.equals(accessor)) {
            for (CarPart part : this.parts) {
                part.refreshDimensions();
            }
        }
    }

    private void placeParts() {
        CarBody body = this.getBuild().body();
        for (int i = 0; i < this.parts.length; i++) {
            CarPart part = this.parts[i];
            double[] offset = CarFootprint.offset(body, i, this.getYRot());
            part.xo = part.xOld = part.getX();
            part.yo = part.yOld = part.getY();
            part.zo = part.zOld = part.getZ();
            part.setPos(this.getX() + offset[0], this.getY(), this.getZ() + offset[1]);
        }
    }

    /** The boxes the car would fill at this spot and angle. Also used to see if there is room to place one. */
    public static List<AABB> boxes(CarBuild build, Vec3 at, float yRot) {
        List<AABB> boxes = new ArrayList<>(CarFootprint.BOXES);
        double half = CarFootprint.side(build.body()) / 2;
        for (int i = 0; i < CarFootprint.BOXES; i++) {
            double[] offset = CarFootprint.offset(build.body(), i, yRot);
            double x = at.x + offset[0];
            double z = at.z + offset[1];
            boxes.add(new AABB(x - half, at.y, z - half, x + half, at.y + CarFootprint.height(build, i), z + half));
        }
        return boxes;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        super.defineSynchedData(entityData);
        entityData.define(DATA_BUILD, 0);
        entityData.define(DATA_PLATE, "");
        entityData.define(DATA_PAINT, 0);
        entityData.define(DATA_SIGNALS, (byte) 0);
        entityData.define(DATA_LIGHTS, false);
        entityData.define(DATA_DOORS, false);
        entityData.define(DATA_SEATS, "");
        entityData.define(DATA_FUEL_PERCENT, 100);
        entityData.define(DATA_TRAILER, -1);
        entityData.define(DATA_TOWED_BY, -1);
        entityData.define(DATA_TOWED_BACKWARDS, false);
        entityData.define(DATA_LOCK, 0L);
        entityData.define(DATA_LOCKED, false);
        entityData.define(DATA_DISC, ItemStack.EMPTY);
        entityData.define(DATA_RADIO_SINCE, 0L);
    }

    public net.minecraft.world.Container radio() {
        return this.radio;
    }

    /** When the song began, by the world's age, or 0 while the radio is off. */
    public long radioSince() {
        return this.entityData.get(DATA_RADIO_SINCE);
    }

    /** The song on the disc in the radio, or null. */
    public net.minecraft.world.item.@org.jspecify.annotations.Nullable JukeboxSong song() {
        return net.minecraft.world.item.JukeboxSong.fromStack(this.entityData.get(DATA_DISC))
                .map(net.minecraft.core.Holder::value).orElse(null);
    }

    /** Starts the disc from the beginning, or switches the radio off. */
    public void playRadio(boolean on) {
        this.entityData.set(DATA_RADIO_SINCE, on && song() != null ? Math.max(1, this.level().getGameTime()) : 0L);
    }

    private void tickRadio() {
        if (radioSince() != 0) {
            var song = song();
            if (song == null || song.hasFinished(this.level().getGameTime() - radioSince())) {
                playRadio(false);
            }
        }
    }

    /** Someone driving in rain or snow has the wipers going; a wipe once begun is finished. */
    private void moveWipers() {
        if (this.tickCount % 10 == 0) {
            this.wet = this.getDriver() != null && this.level().precipitationAt(this.blockPosition().above(2))
                    != net.minecraft.world.level.biome.Biome.Precipitation.NONE;
        }
        if (this.wiping > 0 || this.wet) {
            this.wiping = this.wiping >= WIPE ? this.wet ? 1 : 0 : this.wiping + 1;
        }
    }

    /** Where the blades are: 0 parked, 1 at the far end. */
    public float getWipe(float partialTicks) {
        float through = this.wiping == 0 ? 0 : (this.wiping - 1 + partialTicks) / WIPE;
        return (1 - Mth.cos(through * Mth.TWO_PI)) / 2;
    }

    /** Fuel burnt but not yet taken off the tank, as use per tick is rarely a whole number. */
    private double burnt;

    /** For the dial; the server keeps the exact amount. */
    public int getFuelPercent() {
        return this.entityData.get(DATA_FUEL_PERCENT);
    }

    private void showFuel() {
        this.entityData.set(DATA_FUEL_PERCENT, FuelStatsLoader.current().percent(this.getBuild(), this.fuel));
    }

    @Override
    public double distanceFromHose(Vec3 from) {
        return this.position().distanceTo(from);
    }

    @Override
    public int fuelCapacity() {
        return FuelStatsLoader.current().capacity(this.getBuild());
    }

    /** Pours fuel in; returns how much fitted. */
    public int addFuel(int offered) {
        FuelStats stats = FuelStatsLoader.current();
        CarBuild build = this.getBuild();
        int in = stats.level(build, this.fuel);
        int used = Math.clamp(stats.capacity(build) - in, 0, offered);
        this.fuel = in + used;
        showFuel();
        return used;
    }

    /** How worn the tyres are (see CarExtras). Only the server keeps this. */
    private int wear;
    /** Wear too small to count yet, as with {@link #burnt}. */
    private double rubbed;

    public int getWear() {
        return this.wear;
    }

    /** What is in the tank, or CarExtras.FULL. Only the server keeps this. */
    private int fuel = CarExtras.FULL;

    public String getPlate() {
        return this.entityData.get(DATA_PLATE);
    }

    public CarExtras getExtras() {
        return new CarExtras(this.fuel, this.getPlate(), this.getPaint(), this.lock(), this.wear);
    }

    public void setExtras(CarExtras extras) {
        this.fuel = extras.fuel();
        this.wear = extras.wear();
        this.entityData.set(DATA_PLATE, extras.plate());
        this.entityData.set(DATA_PAINT, extras.paint());
        setLock(extras.lock());
        if (!this.level().isClientSide()) {
            showFuel();
        }
    }

    public boolean isBootEmpty() {
        return this.storage.isEmpty();
    }

    public CarBuild getBuild() {
        return CarBuild.unpack(this.entityData.get(DATA_BUILD));
    }

    public void setBuild(CarBuild build) {
        this.entityData.set(DATA_BUILD, build.pack());
    }

    @Override
    public void tick() {
        if (this.getHurtTime() > 0) {
            this.setHurtTime(this.getHurtTime() - 1);
        }
        if (this.getDamage() > 0) {
            this.setDamage(Math.max(0, this.getDamage() - DAMAGE_FADE));
        }
        if (this.hornWait > 0) {
            this.hornWait--;
        }
        if (this.flashing > 0 && --this.flashing == 0) {
            setSignal(FLASH, false);
        }
        // If the truck has already placed this car this tick, "where it was" is where it was before that.
        boolean placed = this.towedAt == this.level().getGameTime();
        super.tick();
        boolean towed = towTruck() != null;
        if (placed && towed) {
            rememberTowedFrom();
        }
        Vec3 before = this.position();
        float yawBefore = this.getYRot();
        if (this.isLocalInstanceAuthoritative() && !towed) {
            drive();
            if (this.level() instanceof ServerLevel level) {
                if (this.crashed) {
                    // Too long a drop: the car comes apart. Hitting walls never does this.
                    this.destroy(level, this.damageSources().fall());
                    return;
                }
                hitWhatIsInTheWay(level, this.position().subtract(before));
                this.race.moved(level, this.getDriver() instanceof ServerPlayer driver ? driver : null, before, this.position());
            }
        }
        this.applyEffectsFromBlocks();
        if (!this.level().isClientSide() && !towed) {
            matchWhatClientsSee();
        }
        if (this.level().isClientSide()) {
            shineHeadlights(this.level());
            moveWipers();
        } else {
            tickRadio();
        }
        placeParts();
        pullTrailer(before, yawBefore);
        if (this.level().isClientSide()) {
            this.tiltBefore = this.tilt;
            this.tilt = this.tilt.towards(wantedTilt(), 0.35F);
            if (!towed) {
                turnWheels();
            }
            moveDoors();
        }
    }

    /**
     * Keeps the car where players' games will put it, to the last bit. The server sends positions
     * in steps of 1/4096 block and headings in steps of 1.4 degrees; a car between those steps stood
     * a little apart on each game, and anyone walking into it or standing on it was pushed back by
     * the server over and over (the "vibrating"). Positions always land on a step (too small to see);
     * the heading does once the car stands still, so steering is untouched.
     */
    private void matchWhatClientsSee() {
        double x = Math.round(this.getX() * 4096.0) / 4096.0;
        double y = Math.round(this.getY() * 4096.0) / 4096.0;
        double z = Math.round(this.getZ() * 4096.0) / 4096.0;
        if (x != this.getX() || y != this.getY() || z != this.getZ()) {
            this.setPos(x, y, z);
        }
        if (this.getDriver() == null && this.getDeltaMovement().horizontalDistanceSqr() < 1.0E-6) {
            float heading = Mth.floor(this.getYRot() * 256.0F / 360.0F) * 360.0F / 256.0F;
            if (heading != this.getYRot() && canTurnTo(heading)) {
                this.setYRot(heading);
                this.yRotO = heading;
            }
        }
    }

    private void moveDoors() {
        int riders = this.getPassengers().size();
        if (ridersSeen >= 0 && riders != ridersSeen) {
            doorTimer = 24;
        }
        ridersSeen = riders;
        doorOpenBefore = doorOpen;
        float target = doorTimer > 0 || this.entityData.get(DATA_DOORS) ? 1.0F : 0.0F;
        doorTimer = Math.max(0, doorTimer - 1);
        doorOpen += Math.max(-0.15F, Math.min(0.15F, target - doorOpen));
    }

    /**
     * Lights the road ahead the way dynamic-light mods do: only on this player's own game, every
     * tick, with invisible light blocks the server never sees. Nothing is saved in the world, other
     * players' games light their own view, and the light follows the car without a delay.
     */
    private void shineHeadlights(Level level) {
        boolean on = isLightsOn() && !this.isRemoved();
        // Only work again once the car has moved about a block or turned a little: every change of
        // light makes the game rebuild the chunks round it.
        if (on && beamFrom != null && beamFrom.distanceToSqr(this.position()) < 0.6
                && Math.abs(Mth.wrapDegrees(this.getYRot() - beamYaw)) < 4) {
            return;
        }
        if (!on && beams.isEmpty()) {
            return;
        }
        beamFrom = on ? this.position() : null;
        beamYaw = this.getYRot();
        java.util.Map<BlockPos, Integer> wanted = new java.util.HashMap<>();
        if (on) {
            Vec3 ahead = Vec3.directionFromRotation(0, this.getYRot());
            Vec3 side = new Vec3(-ahead.z, 0, ahead.x);
            // A glow round the car, then a cone that widens and fades along the road.
            wanted.put(BlockPos.containing(this.getX(), this.getY() + 1, this.getZ()), 10);
            for (int distance = 3; distance <= 27; distance += 3) {
                int light = Math.max(7, 15 - distance / 4);
                double half = Math.min(4.5, 0.8 + distance * 0.22);
                int across = half < 2 ? 0 : half < 3.5 ? 1 : 2;
                for (int k = -across; k <= across; k++) {
                    double sx = across == 0 ? 0 : half * k / across;
                    double x = this.getX() + ahead.x * distance + side.x * sx;
                    double z = this.getZ() + ahead.z * distance + side.z * sx;
                    BlockPos spot = roadAirAbove(level, BlockPos.containing(x, this.getY() + 0.5, z));
                    if (spot != null) {
                        wanted.merge(spot, k == 0 ? light : light - 1, Math::max);
                    }
                }
            }
        }
        for (var it = beams.entrySet().iterator(); it.hasNext(); ) {
            BlockPos old = it.next().getKey();
            if (!wanted.containsKey(old)) {
                if (level.getBlockState(old).is(ModBlocks.HEADLIGHT.get())) {
                    level.setBlock(old, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
                it.remove();
            }
        }
        for (var beam : wanted.entrySet()) {
            net.minecraft.world.level.block.state.BlockState state = ModBlocks.HEADLIGHT.get().defaultBlockState().setValue(LightBlock.LEVEL, beam.getValue());
            if (level.getBlockState(beam.getKey()) != state) {
                level.setBlock(beam.getKey(), state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
            beams.put(beam.getKey(), 0L);
        }
    }

    /** The first empty block just above the ground near {@code at}, where the beam meets the road. */
    private static @org.jspecify.annotations.Nullable BlockPos roadAirAbove(Level level, BlockPos at) {
        for (int up = 2; up >= -3; up--) {
            BlockPos spot = at.above(up);
            net.minecraft.world.level.block.state.BlockState there = level.getBlockState(spot);
            boolean free = there.isAir() || there.is(ModBlocks.HEADLIGHT.get());
            if (free && !level.getBlockState(spot.below()).getCollisionShape(level, spot.below()).isEmpty()) {
                return spot;
            }
        }
        return null;
    }

    public boolean isLightsOn() {
        return this.entityData.get(DATA_LIGHTS);
    }

    public boolean areDoorsHeldOpen() {
        return this.entityData.get(DATA_DOORS);
    }

    /** The car screen's doors button: holds both doors open, or lets them close. */
    public void toggleDoors() {
        this.entityData.set(DATA_DOORS, !areDoorsHeldOpen());
    }

    /** The boot's contents; the car screen shows its slots. */
    public net.minecraft.world.Container bootContainer() {
        return this.storage;
    }

    /** Rows of boot slots the build gives (0 when the car has no boot). */
    public int bootRows() {
        CarBuild build = this.getBuild();
        return build.storage() > 0 ? Math.min(6, build.storage() * build.body().rowsPerLevel) : 0;
    }

    /** Opens the car's own screen (the E key while riding): fuel, doors, lights, parts and the boot. */
    public void openScreen(Player player) {
        if (refuses(player)) {
            return;
        }
        player.openMenu(new SimpleMenuProvider((id, inventory, who) -> new CarMenu(id, inventory, this),
                this.getDisplayName()), buf -> buf.writeVarInt(this.getId()));
    }

    public void toggleLights() {
        this.entityData.set(DATA_LIGHTS, !isLightsOn());
    }

    /** The lamps lit besides the headlights, as the bits LEFT, RIGHT, HAZARD, BRAKE and REVERSE. */
    public int getSignals() {
        return this.entityData.get(DATA_SIGNALS);
    }

    private void setSignal(int bit, boolean on) {
        int now = getSignals();
        int next = on ? now | bit : now & ~bit;
        if (next != now) {
            this.entityData.set(DATA_SIGNALS, (byte) next);
        }
    }

    /** The driver's horn key: everyone near hears it. A short wait between honks. */
    public void honk() {
        if (this.hornWait == 0) {
            this.level().playSound(null, this.getX(), this.getY() + 0.5, this.getZ(),
                    io.github._3b5alek.cars_3b5alek.registry.ModSounds.horn(this.getBuild().body()),
                    net.minecraft.sounds.SoundSource.NEUTRAL, 2.0F, 1.0F);
            this.hornWait = 6;
        }
    }

    public boolean hasSiren() {
        return this.getBuild().body() == CarBody.POLICE;
    }

    /** Whether the siren can be heard: switched on, with someone at the wheel. */
    public boolean isWailing() {
        return (getSignals() & SIREN) != 0 && this.getDriver() != null;
    }

    /** The indicator keys: LEFT or RIGHT on (the other one goes off) or off again, or the hazard lights. */
    public void signal(int which) {
        if (which == SIREN) {
            setSignal(SIREN, hasSiren() && (getSignals() & SIREN) == 0);
            return;
        }
        if (which == HAZARD) {
            setSignal(HAZARD, (getSignals() & HAZARD) == 0);
            return;
        }
        boolean on = (getSignals() & which) == 0;
        setSignal(LEFT | RIGHT, false);
        setSignal(which, on);
        this.turnedSinceSignal = 0;
    }

    /**
     * Brake and reverse lamps follow the pedals; an indicator goes off by itself after the turn,
     * once the steering is let go.
     */
    private void showPedals(Input input, double speed, float turned) {
        boolean driven = this.getDriver() != null;
        setSignal(BRAKE, driven && (input.jump() || input.backward() && speed > 0.01 || input.forward() && speed < -0.01));
        setSignal(REVERSE, driven && speed < -0.005 && !input.forward());
        int side = getSignals() & (LEFT | RIGHT);
        if (side != 0) {
            float way = side == LEFT ? -turned : turned;
            if (way > 0) {
                this.turnedSinceSignal += way;
            }
            if (this.turnedSinceSignal >= TURN_DONE && !input.left() && !input.right()) {
                setSignal(LEFT | RIGHT, false);
            }
        }
    }

    // ---- Lock and key ----

    /** The car's lock. On a client, without the owner. */
    public CarLock lock() {
        return new CarLock(this.entityData.get(DATA_LOCK), isLocked(), this.lockOwner);
    }

    public boolean isLocked() {
        return this.entityData.get(DATA_LOCKED);
    }

    private void setLock(CarLock lock) {
        this.entityData.set(DATA_LOCK, lock.id());
        this.entityData.set(DATA_LOCKED, lock.locked() && lock.id() != 0);
        this.lockOwner = lock.owner();
    }

    /** Whether the car is locked and this player carries no key for it. Works on both sides. */
    public boolean lockedFor(Player player) {
        return isLocked() && lock().stops(player);
    }

    /** Tells the player why nothing happens. True if the lock keeps them out. */
    private boolean refuses(Player player) {
        if (!lockedFor(player)) {
            return false;
        }
        if (!this.level().isClientSide()) {
            player.sendOverlayMessage(Component.translatable("key." + CarsMod.MODID + ".car.locked"));
        }
        return true;
    }

    /** A fitting key was pressed: locks or unlocks, with a beep and a flash of the corner lamps. */
    void turnKey(Player player) {
        boolean locked = !isLocked();
        this.entityData.set(DATA_LOCKED, locked);
        answerKey(locked);
        player.sendOverlayMessage(Component.translatable("key." + CarsMod.MODID + (locked ? ".car.lock" : ".car.unlock")));
    }

    private void answerKey(boolean locked) {
        this.flashing = FLASH_TICKS;
        setSignal(FLASH, true);
        this.level().playSound(null, this.getX(), this.getY() + 0.5, this.getZ(),
                io.github._3b5alek.cars_3b5alek.registry.ModSounds.KEY_BEEP.get(),
                net.minecraft.sounds.SoundSource.NEUTRAL, 0.8F, locked ? 1.0F : 1.3F);
    }

    /**
     * A key used on the car itself. A blank key is cut to fit a car that has no key yet, which also locks
     * it, or replaces a lost one for the player who fitted the first.
     */
    private void useKey(Player player, InteractionHand hand, ItemStack key) {
        long cut = CarKeyItem.lockOf(key);
        long id = this.entityData.get(DATA_LOCK);
        String text = "key." + CarsMod.MODID + ".car.";
        if (cut != 0) {
            if (cut == id) {
                turnKey(player);
            } else {
                player.sendOverlayMessage(Component.translatable(text + "wrong"));
            }
            return;
        }
        boolean first = id == 0;
        if (!first && !this.lockOwner.equals(java.util.Optional.of(player.getUUID()))) {
            player.sendOverlayMessage(Component.translatable(text + "taken"));
            return;
        }
        if (first) {
            while (id == 0) {
                id = java.util.concurrent.ThreadLocalRandom.current().nextLong();
            }
            setLock(new CarLock(id, true, java.util.Optional.of(player.getUUID())));
        }
        ItemStack fitted = CarKeyItem.cutFor(this, id);
        fitted.set(DataComponents.CUSTOM_NAME, key.get(DataComponents.CUSTOM_NAME));
        if (key.getCount() > 1) {
            key.shrink(1);
            if (!player.getInventory().add(fitted)) {
                Containers.dropItemStack(this.level(), player.getX(), player.getY(), player.getZ(), fitted);
            }
        } else {
            player.setItemInHand(hand, fitted);
        }
        answerKey(isLocked());
        player.sendOverlayMessage(Component.translatable(text + (first ? "fitted" : "again")));
    }

    public int getPaint() {
        return this.entityData.get(DATA_PAINT);
    }

    public void setPaint(int paint) {
        this.entityData.set(DATA_PAINT, CarExtras.cleanPaint(paint));
    }

    public float getDoorOpen(float partialTicks) {
        return doorOpenBefore + (doorOpen - doorOpenBefore) * partialTicks;
    }

    private void turnWheels() {
        Vec3 ahead = Vec3.directionFromRotation(0, this.getYRot());
        double forward = (this.getX() - this.xo) * ahead.x + (this.getZ() - this.zo) * ahead.z;
        if (Math.abs(forward) > 3) {
            forward = 0; // moved by something other than driving
        }
        this.rolledBefore = this.rolled;
        this.rolled += forward;
        // The front wheels point the way the car is turning; backing up, that is the other way round.
        float wanted = Math.abs(forward) < 0.01 ? 0
                : Mth.clamp(Mth.wrapDegrees(this.getYRot() - this.yRotO) * 5 * (float) Math.signum(forward), -20, 20);
        this.steerBefore = this.steer;
        this.steer += (wanted - this.steer) * 0.3F;
    }

    public double getRolled(float partialTicks) {
        return Mth.lerp(partialTicks, this.rolledBefore, this.rolled);
    }

    public float getSteer(float partialTicks) {
        return Mth.lerp(partialTicks, this.steerBefore, this.steer);
    }

    /** Smooths the movement clients see between the server's updates. */
    @Override
    protected InterpolationHandler createInterpolationHandler() {
        return new TowedInterpolation(LinearInterpolationHandler.create(this, 3), () -> towTruck() != null,
                yRot -> this.toldYaw = yRot);
    }

    private void drive() {
        Input input = this.getDriver() instanceof ServerPlayer driver ? driver.getLastClientInput() : Input.EMPTY;
        // Someone left sitting in a locked car cannot drive off with it.
        if ((input.forward() || input.backward()) && refuses((Player) this.getDriver())) {
            input = Input.EMPTY;
        }
        boolean fastRoad = this.level().getBlockState(BlockPos.containing(this.getX(), this.getY() - 0.05, this.getZ()))
                .is(FAST_ROAD);

        CarStats.Tuning car = CarStatsLoader.current().tune(this.getBuild());
        car = TyreStats.current().on(car, this.getBuild().wheels(), surface(fastRoad), this.wear);
        car = burnFuel(car, input);
        Vec3 from = this.position();
        boolean rolling = this.onGround();
        Vec3 motion = this.getDeltaMovement();
        Vec3 ahead = Vec3.directionFromRotation(0, this.getYRot());
        double speed = motion.x * ahead.x + motion.z * ahead.z;
        Vec3 sideways = new Vec3(motion.x - ahead.x * speed, 0, motion.z - ahead.z * speed);

        // In the air the wheels can neither push nor steer.
        float yawBefore = this.getYRot();
        if (this.onGround()) {
            speed = Driving.speed(car, speed, input.forward(), input.backward(), input.jump(), fastRoad);
            float turned = this.getYRot() + Driving.turn(car, speed, input.left(), input.right());
            if (turned != this.getYRot() && canTurnTo(turned)) {
                this.setYRot(turned);
            }
            ahead = Vec3.directionFromRotation(0, this.getYRot());
            sideways = sideways.scale(Driving.slide(car, speed, fastRoad));
        }
        if (this.isInWater()) {
            speed *= 0.8;
            sideways = sideways.scale(0.8);
        }

        this.setDeltaMovement(ahead.x * speed + sideways.x, motion.y, ahead.z * speed + sideways.z);
        this.applyGravity();
        moveWholeCar();
        if (!this.level().isClientSide()) {
            showPedals(input, speed, Mth.wrapDegrees(this.getYRot() - yawBefore));
            if (rolling) {
                wearTyres(this.position().subtract(from).horizontalDistance());
            }
        }
    }

    /** Ice and snow anywhere; rain only makes roads slippery, not grass and sand. */
    private TyreStats.Surface surface(boolean road) {
        BlockPos at = BlockPos.containing(this.getX(), this.getY() + 0.05, this.getZ());
        var below = this.level().getBlockState(BlockPos.containing(this.getX(), this.getY() - 0.05, this.getZ()));
        if (below.is(net.minecraft.tags.BlockTags.ICE)) {
            return TyreStats.Surface.ICE;
        }
        if (below.is(net.minecraft.tags.BlockTags.SNOW) || this.level().getBlockState(at).is(net.minecraft.tags.BlockTags.SNOW)) {
            return TyreStats.Surface.SNOW;
        }
        return road && this.level().isRainingAt(at.above()) ? TyreStats.Surface.WET : TyreStats.Surface.CLEAR;
    }

    /** Tyres wear by the distance driven, except for creative drivers. Tells the driver when it begins to be felt. */
    private void wearTyres(double blocks) {
        if (blocks == 0 || this.wear >= CarExtras.WORN_OUT || !(this.getDriver() instanceof Player driver)
                || driver.hasInfiniteMaterials()) {
            return;
        }
        TyreStats tyres = TyreStats.current();
        this.rubbed += tyres.wear(this.getBuild().wheels(), blocks);
        int whole = (int) this.rubbed;
        if (whole == 0) {
            return;
        }
        this.rubbed -= whole;
        int before = this.wear;
        this.wear = Math.min(CarExtras.WORN_OUT, before + whole);
        if (this.wear == CarExtras.WORN_OUT) {
            driver.sendOverlayMessage(Component.translatable("car." + CarsMod.MODID + ".tyres_out"));
        } else if (tyres.isWorn(this.wear) && !tyres.isWorn(before)) {
            driver.sendOverlayMessage(Component.translatable("car." + CarsMod.MODID + ".tyres_worn"));
        }
    }

    /**
     * Takes this tick's fuel while a pedal is held (creative drivers use none), and slows an empty
     * car to a crawl.
     */
    private CarStats.Tuning burnFuel(CarStats.Tuning car, Input input) {
        if (!(this.getDriver() instanceof ServerPlayer driver) || driver.hasInfiniteMaterials()) {
            return car;
        }
        FuelStats stats = FuelStatsLoader.current();
        CarBuild build = this.getBuild();
        int in = stats.level(build, this.fuel);
        if (in > 0 && (input.forward() || input.backward())) {
            this.burnt += stats.use(build);
            int whole = (int) this.burnt;
            this.burnt -= whole;
            this.fuel = Math.max(0, in - whole);
            showFuel();
        }
        return stats.level(build, this.fuel) > 0 ? car : car.crawling(stats.emptySpeed());
    }

    /**
     * Vanilla only collides the entity's own box, which is just the middle of the car. So the
     * movement is first cut down to what every box can do, and only then given to vanilla.
     */
    private void moveWholeCar() {
        Vec3 wanted = this.getDeltaMovement();
        List<AABB> boxes = boxes(this.getBuild(), this.position(), this.getYRot());
        boxes.add(this.getBoundingBox());

        AABB reach = this.getBoundingBox();
        for (AABB box : boxes) {
            reach = reach.minmax(box);
        }
        reach = reach.expandTowards(wanted).expandTowards(0, this.maxUpStep(), 0).expandTowards(0, -this.maxUpStep(), 0);
        List<VoxelShape> obstacles = new ArrayList<>(this.level().getEntityCollisions(this, reach));
        this.level().getBlockCollisions(this, reach).forEach(obstacles::add);

        Vec3 allowed = limit(boxes, wanted, obstacles);
        boolean blocked = allowed.x != wanted.x || allowed.z != wanted.z;
        if (blocked && (this.onGround() || wanted.y < 0 && allowed.y != wanted.y)) {
            Vec3 stepped = stepUp(boxes, wanted, allowed, obstacles);
            if (stepped.horizontalDistanceSqr() > allowed.horizontalDistanceSqr()) {
                allowed = stepped;
            }
        }

        double height = this.getY();
        this.move(MoverType.SELF, allowed);

        boolean supported = wanted.y < 0 && allowed.y > wanted.y;
        if (supported) {
            // Something under the nose or tail holds the car up, which vanilla cannot see.
            this.setOnGround(true);
            this.resetFallDistance();
        }
        countFall(height - this.getY());
        Vec3 now = this.getDeltaMovement();
        double kept = allowed.y - Math.max(wanted.y, 0) > 0.6 ? AFTER_BIG_STEP : 1;
        this.setDeltaMovement(allowed.x == wanted.x ? now.x * kept : 0, supported ? 0 : now.y,
                allowed.z == wanted.z ? now.z * kept : 0);
    }

    /** Adds up a drop and judges it on landing. Teleports are not counted, as they do not move the car this way. */
    private void countFall(double down) {
        if (this.isInWater()) {
            this.fallen = 0;
            return;
        }
        this.fallen += Math.max(0, down);
        if (this.onGround()) {
            // Nobody can wreck a locked car by hauling it over an edge.
            if (this.fallen > CarStatsLoader.current().fallLimit() && (!isLocked() || this.getDriver() != null)) {
                this.crashed = true;
            }
            this.fallen = 0;
        }
    }

    /**
     * Hurts and throws whatever the moving car runs into, more the faster it goes. The driver counts
     * as the attacker, so the usual rules (such as PvP being off) apply. Only living things: hurting
     * a dropped item would destroy it.
     */
    private void hitWhatIsInTheWay(ServerLevel level, Vec3 moved) {
        if (this.getDriver() instanceof Player player) {
            this.lastDriver = player;
            this.lastDriverTime = level.getGameTime();
        }
        CarStats stats = CarStatsLoader.current();
        double speed = moved.horizontalDistance();
        if (speed < stats.hitMinSpeed()) {
            return;
        }
        List<AABB> boxes = boxes(this.getBuild(), this.position(), this.getYRot());
        AABB reach = boxes.getFirst();
        for (AABB box : boxes) {
            reach = reach.minmax(box);
        }
        LivingEntity driver = whoAnswersForHits(level);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, reach.inflate(0.1))) {
            Vec3 towards = victim.position().subtract(this.position());
            if (!victim.isAlive() || victim.isSpectator() || victim.getVehicle() instanceof CarEntity
                    || victim.getRootVehicle() == this
                    // Only what is on the side the car is moving towards.
                    || towards.x * moved.x + towards.z * moved.z <= 0
                    // Someone standing on the car is not under it.
                    || boxes.stream().noneMatch(box -> box.inflate(0.1).intersects(victim.getBoundingBox())
                            && victim.getY() < box.maxY - 0.2)) {
                continue;
            }
            // With nobody to answer for it, a rolling car only shoves. Otherwise getting out just
            // before the impact would get round the PvP setting.
            if (driver == null || victim.hurtServer(level, level.damageSources().source(HIT, this, driver),
                    (float) (speed * stats.hitDamage()))) {
                victim.push(moved.x * 1.2, 0.25 + speed * 0.2, moved.z * 1.2);
                victim.syncVelocity = true;
            }
        }
    }

    private LivingEntity whoAnswersForHits(ServerLevel level) {
        if (this.getDriver() instanceof LivingEntity driver) {
            return driver;
        }
        boolean justLeft = this.lastDriver != null && !this.lastDriver.isRemoved()
                && level.getGameTime() - this.lastDriverTime <= STILL_THE_DRIVER_TICKS;
        return justLeft ? this.lastDriver : null;
    }

    /** Lifts every box by up to a step, moves across and sets down again. */
    private Vec3 stepUp(List<AABB> boxes, Vec3 wanted, Vec3 allowed, List<VoxelShape> obstacles) {
        List<AABB> grounded = shifted(boxes, new Vec3(0, wanted.y < 0 ? allowed.y : 0, 0));
        double up = limit(grounded, new Vec3(0, this.maxUpStep(), 0), obstacles).y;
        List<AABB> raised = shifted(grounded, new Vec3(0, up, 0));
        Vec3 across = limit(raised, new Vec3(wanted.x, 0, wanted.z), obstacles);
        double down = limit(shifted(raised, across), new Vec3(0, -up, 0), obstacles).y;
        double base = wanted.y < 0 ? allowed.y : 0;
        return new Vec3(across.x, base + up + down, across.z);
    }

    /** The part of a movement all the boxes can make together: down or up first, then across. */
    private static Vec3 limit(List<AABB> boxes, Vec3 movement, List<VoxelShape> obstacles) {
        double[] done = {movement.x, movement.y, movement.z};
        Direction.Axis[] order = Math.abs(movement.x) < Math.abs(movement.z)
                ? new Direction.Axis[] {Direction.Axis.Y, Direction.Axis.Z, Direction.Axis.X}
                : new Direction.Axis[] {Direction.Axis.Y, Direction.Axis.X, Direction.Axis.Z};
        Vec3 moved = Vec3.ZERO;
        for (Direction.Axis axis : order) {
            double distance = done[axis.ordinal()];
            for (AABB box : boxes) {
                distance = Shapes.collide(axis, box.move(moved), obstacles, distance);
            }
            done[axis.ordinal()] = distance;
            moved = moved.add(axis == Direction.Axis.X ? distance : 0, axis == Direction.Axis.Y ? distance : 0,
                    axis == Direction.Axis.Z ? distance : 0);
        }
        return new Vec3(done[0], done[1], done[2]);
    }

    private static List<AABB> shifted(List<AABB> boxes, Vec3 by) {
        return new ArrayList<>(boxes.stream().map(box -> box.move(by)).toList());
    }

    /**
     * A turn is refused if it would swing a box into something. Boxes that are already inside
     * something are ignored, so a car can never end up unable to steer, and anything low enough
     * to drive over does not count.
     */
    private boolean canTurnTo(float yRot) {
        CarBuild build = this.getBuild();
        List<AABB> before = boxes(build, this.position(), this.getYRot());
        List<AABB> after = boxes(build, this.position(), yRot);
        for (int i = 0; i < after.size(); i++) {
            if (!isFree(after.get(i)) && isFree(before.get(i))) {
                return false;
            }
        }
        return true;
    }

    private boolean isFree(AABB box) {
        AABB aboveSteps = box.setMinY(box.minY + this.maxUpStep()).deflate(1.0E-5);
        return this.level().noBlockCollision(this, aboveSteps)
                && this.level().getEntityCollisions(this, aboveSteps).isEmpty();
    }

    @Override
    protected double getDefaultGravity() {
        return 0.08;
    }

    /** High enough for road layers and slabs; off-road wheels climb one full block, never two. */
    @Override
    public float maxUpStep() {
        return this.getBuild().wheels() == CarBuild.OFFROAD ? 1.0F : 0.6F;
    }

    /** What is left of the speed after climbing a full block, so a staircase of blocks is slow going. */
    private static final double AFTER_BIG_STEP = 0.55;

    /** A click on one of the boxes: the rearmost pair is the boot, if the car has one. */
    InteractionResult interactPart(int row, Player player, InteractionHand hand, Vec3 location) {
        if (!lockedFor(player) && !player.getItemInHand(hand).is(ModItems.CAR_KEY.get())
                && row == this.getBuild().body().rows() - 1 && this.getBuild().storage() > 0 && !player.isSecondaryUseActive()
                && !player.getItemInHand(hand).is(ModItems.FUEL_CAN.get())) {
            if (!this.level().isClientSide()) {
                openStorage(player);
            }
            return InteractionResult.SUCCESS;
        }
        return this.interact(player, hand, location);
    }

    private void openStorage(Player player) {
        CarBuild build = this.getBuild();
        // Vans and trucks get two rows for each level, up to a double chest.
        int rows = Math.min(6, build.storage() * build.body().rowsPerLevel);
        MenuType<ChestMenu> type = switch (rows) {
            case 1 -> MenuType.GENERIC_9x1;
            case 2 -> MenuType.GENERIC_9x2;
            case 3 -> MenuType.GENERIC_9x3;
            case 4 -> MenuType.GENERIC_9x4;
            case 5 -> MenuType.GENERIC_9x5;
            default -> MenuType.GENERIC_9x6;
        };
        player.openMenu(new SimpleMenuProvider(
                (id, inventory, who) -> new ChestMenu(type, id, inventory, this.storage, rows),
                Component.translatable("car." + CarsMod.MODID + ".storage")));
    }

    // ---- Towing ----

    /** The semi tractor pulls the tank trailer, the tow truck any car. */
    public boolean canTow() {
        return isTowTruck() || this.getBuild().body() == CarBody.SEMI_TRACTOR;
    }

    public boolean isTowTruck() {
        return this.getBuild().body() == CarBody.TOW_TRUCK;
    }

    /** The point the trailer's pin rests on (the fifth wheel over the back axles), or where a towed car's bumper hangs. */
    public Vec3 hitch() {
        double behind = ((isTowTruck() ? HOOK_Z : HITCH_Z) - this.getBuild().body().length / 2.0) / 16;
        return this.position().subtract(Vec3.directionFromRotation(0, this.getYRot()).scale(behind));
    }

    private @org.jspecify.annotations.Nullable Entity pulled() {
        int id = this.entityData.get(DATA_TRAILER);
        return id >= 0 ? stillThere(this.level().getEntity(id)) : null;
    }

    /** The thing itself if a truck can go on pulling it: a trailer or a car that is still in the world. */
    private static @org.jspecify.annotations.Nullable Entity stillThere(@org.jspecify.annotations.Nullable Entity found) {
        return (found instanceof TankTrailerEntity || found instanceof CarEntity) && !found.isRemoved() ? found : null;
    }

    /** Whether a trailer or a car is hitched to this truck (and loaded). */
    public boolean pulls() {
        return pulled() != null;
    }

    /** The trailer this truck pulls, if it is loaded. */
    public @org.jspecify.annotations.Nullable TankTrailerEntity trailer() {
        return pulled() instanceof TankTrailerEntity trailer ? trailer : null;
    }

    /** The tow truck pulling this car, if it is. */
    public @org.jspecify.annotations.Nullable CarEntity towTruck() {
        int id = this.entityData.get(DATA_TOWED_BY);
        return id >= 0 && this.level().getEntity(id) instanceof CarEntity truck && !truck.isRemoved()
                && truck.entityData.get(DATA_TRAILER) == this.getId() ? truck : null;
    }

    /** Which end of this car hangs on a tow truck's hook: 1 the front, -1 the back, 0 when it is not towed. */
    public int liftedEnd() {
        return towTruck() == null ? 0 : this.entityData.get(DATA_TOWED_BACKWARDS) ? -1 : 1;
    }

    /** Finds the saved trailer or car again once both are loaded, then sets it behind the truck. */
    private void pullTrailer(Vec3 before, float yawBefore) {
        Entity pulled = pulled();
        if (this.level() instanceof ServerLevel level && pulled == null && this.trailerId != null) {
            pulled = stillThere(level.getEntity(this.trailerId));
            if (pulled != null) {
                hitchUp(pulled);
            } else if (this.entityData.get(DATA_TRAILER) >= 0) {
                // It was there and has gone (picked up, or destroyed).
                dropTrailer();
            }
        }
        if (pulled instanceof TankTrailerEntity trailer) {
            trailer.follow(this, hitch());
        } else if (pulled instanceof CarEntity car && car.towTruck() == this) {
            boolean follows = car.beTowed(this);
            if (this.level().isClientSide()) {
                return;
            }
            Vec3 hook = hitch();
            if (Math.abs(car.getY() - this.getY()) > 4 || car.bumper(car.liftedEnd()).distanceToSqr(hook.x, car.getY(), hook.z) > 64) {
                // Moved apart by something else, or hanging over an edge.
                dropTrailer();
            } else if (!follows) {
                // The car behind is stuck on something: the truck is held back too, rather than pulling it through.
                this.setPos(before);
                this.setYRot(yawBefore);
                this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
                placeParts();
                if (this.getDriver() instanceof Player driver) {
                    driver.sendOverlayMessage(Component.translatable("tow." + CarsMod.MODID + ".stuck"));
                }
            }
        }
    }

    /** Joins the two, whether just now or again after loading. */
    private void hitchUp(Entity pulled) {
        this.trailerId = pulled.getUUID();
        this.entityData.set(DATA_TRAILER, pulled.getId());
        if (pulled instanceof TankTrailerEntity trailer) {
            trailer.setTruck(this);
        } else if (pulled instanceof CarEntity car) {
            Vec3 hook = hitch();
            car.entityData.set(DATA_TOWED_BY, this.getId());
            car.entityData.set(DATA_TOWED_BACKWARDS, car.bumper(-1).distanceToSqr(hook) < car.bumper(1).distanceToSqr(hook));
            car.towedAt = -1;
        }
    }

    /** The middle of the front (1) or back (-1) bumper. */
    private Vec3 bumper(int end) {
        return this.position().add(Vec3.directionFromRotation(0, this.getYRot())
                .scale(end * this.getBuild().body().length / 32.0));
    }

    /** What G would hitch now: the nearest free trailer, or for a tow truck the nearest car nobody sits in. */
    public @org.jspecify.annotations.Nullable Entity trailerInReach() {
        if (!canTow() || pulls()) {
            return null;
        }
        Vec3 hitch = hitch();
        Vec3 forward = Vec3.directionFromRotation(0, this.getYRot());
        AABB around = new AABB(hitch, hitch).inflate(10, 3, 10);
        Entity best = null;
        double reach = isTowTruck() ? HOOK_REACH : TankTrailerEntity.HITCH_REACH;
        double bestDistance = reach * reach;
        List<Entity> all = new ArrayList<>();
        if (isTowTruck()) {
            all.addAll(this.level().getEntitiesOfClass(CarEntity.class, around, car -> car != this
                    && car.towTruck() == null && !car.pulls() && car.getPassengers().isEmpty()));
        } else {
            all.addAll(this.level().getEntitiesOfClass(TankTrailerEntity.class, around, trailer -> !trailer.isHitched()));
        }
        for (Entity one : all) {
            Vec3[] ends = one instanceof CarEntity car ? new Vec3[] {car.bumper(1), car.bumper(-1)}
                    : new Vec3[] {((TankTrailerEntity) one).pin()};
            for (Vec3 pin : ends) {
                double distance = pin.distanceToSqr(hitch.x, pin.y, hitch.z);
                boolean behind = (pin.x - this.getX()) * forward.x + (pin.z - this.getZ()) * forward.z < 0;
                if (behind && Math.abs(pin.y - hitch.y) < 1.5 && distance < bestDistance) {
                    best = one;
                    bestDistance = distance;
                }
            }
        }
        return best;
    }

    /** G: hitch what is near the back of the truck, or let go of what it pulls. */
    void toggleHitch(Player driver) {
        if (refuses(driver)) {
            return;
        }
        String text = (isTowTruck() ? "tow." : "trailer.") + CarsMod.MODID;
        if (!canTow()) {
            driver.sendOverlayMessage(Component.translatable("trailer." + CarsMod.MODID + ".cannot_tow"));
            return;
        }
        if (this.trailerId != null) {
            dropTrailer();
            driver.sendOverlayMessage(Component.translatable(text + ".unhitched"));
            return;
        }
        Entity best = trailerInReach();
        if (best == null) {
            driver.sendOverlayMessage(Component.translatable(text + ".none_near"));
            return;
        }
        hitchUp(best);
        if (isTowTruck()) {
            this.playSound(SoundEvents.CHAIN_PLACE, 1.0F, 0.8F);
        }
        driver.sendOverlayMessage(Component.translatable(text + ".hitched"));
    }

    /** Lets go of the trailer or car: it stays where it is. */
    void dropTrailer() {
        Entity pulled = pulled();
        if (pulled == null && this.trailerId != null && this.level() instanceof ServerLevel level) {
            pulled = stillThere(level.getEntity(this.trailerId));
        }
        this.trailerId = null;
        this.entityData.set(DATA_TRAILER, -1);
        if (pulled instanceof TankTrailerEntity trailer) {
            trailer.setTruck(null);
        } else if (pulled instanceof CarEntity car) {
            car.entityData.set(DATA_TOWED_BY, -1);
            car.fallen = 0;
        }
    }

    /**
     * Keeps what is towed from folding into its truck when backing up in a turn: past {@code most} degrees it
     * is pushed along instead. Hitched at a sharper angle than that, it comes round bit by bit.
     */
    static float unfolded(float heading, float before, float truck, float most) {
        float limit = Math.max(most, Math.abs(Mth.wrapDegrees(before - truck)) * (float) REEL);
        return truck + Mth.clamp(Mth.wrapDegrees(heading - truck), -limit, limit);
    }

    private void rememberTowedFrom() {
        this.xo = this.xOld = this.towedFrom.x;
        this.yo = this.yOld = this.towedFrom.y;
        this.zo = this.zOld = this.towedFrom.z;
        this.yRotO = this.towedFromYaw;
    }

    /**
     * Follows the tow truck (called by it, right after it has moved): the bumper goes to the hook and the car
     * swings round the axle still on the road, as a real one does. It rides up and down with the ground. False
     * if something is in the way; then it stays where it is.
     */
    private boolean beTowed(CarEntity truck) {
        int end = this.entityData.get(DATA_TOWED_BACKWARDS) ? -1 : 1;
        Vec3 hook = truck.hitch();
        // Just picked up from a little way off: slide onto the hook.
        if (this.level().getGameTime() - this.towedAt > 2) {
            Vec3 pin = bumper(end);
            this.reel = new Vec3(pin.x - hook.x, 0, pin.z - hook.z);
            this.toldYaw = Float.NaN;
        }
        Vec3 shorter = this.reel.lengthSqr() < 1.0E-4 ? Vec3.ZERO : this.reel.scale(REEL);
        CarBody body = this.getBuild().body();
        double rolling = end > 0 ? body.rearAxleAhead() : body.frontAxleAhead();
        Vec3 axle = this.position().add(Vec3.directionFromRotation(0, this.getYRot()).scale(rolling));
        Vec3 to = null;
        float yaw = this.getYRot();
        for (Vec3 slack : new Vec3[] {shorter, this.reel}) {
            Vec3 at = hook.add(slack);
            Vec3 towards = new Vec3(at.x - axle.x, 0, at.z - axle.z);
            yaw = towards.lengthSqr() < 1.0E-6 ? this.getYRot()
                    : (float) Math.toDegrees(Math.atan2(-towards.x * end, towards.z * end));
            if (!Float.isNaN(this.toldYaw)) {
                // Backing up, small differences between two games would grow: lean towards the server's heading.
                yaw += Mth.wrapDegrees(this.toldYaw - yaw) * 0.1F;
            }
            float turned = end > 0 ? 0 : 180;
            yaw = unfolded(yaw + turned, this.getYRot() + turned, truck.getYRot(), MOST_FOLD) - turned;
            Vec3 middle = at.subtract(Vec3.directionFromRotation(0, yaw).scale(end * body.length / 32.0));
            to = onGround(new Vec3(middle.x, this.getY(), middle.z), yaw, truck.maxUpStep());
            if (to != null) {
                this.reel = slack;
                break;
            }
            if (this.level().isClientSide()) {
                to = new Vec3(middle.x, this.getY(), middle.z);
                break;
            }
        }
        this.towedFrom = this.position();
        this.towedFromYaw = this.getYRot();
        this.towedAt = this.level().getGameTime();
        rememberTowedFrom();
        if (to != null) {
            this.setPos(to);
            this.setYRot(yaw);
        }
        this.setDeltaMovement(Vec3.ZERO);
        this.setOnGround(true);
        this.resetFallDistance();
        this.fallen = 0;
        placeParts();
        if (this.level().isClientSide()) {
            turnWheels();
        }
        return to != null;
    }

    /**
     * Where the whole car stands at this spot and heading: on the highest ground under it, at most a step up from
     * here, or a little lower where there is none. Null if it does not fit there; boxes that are already in
     * something do not count, so a car is never stuck for good.
     */
    private @org.jspecify.annotations.Nullable Vec3 onGround(Vec3 at, float yaw, double step) {
        CarBuild build = this.getBuild();
        for (double rise : new double[] {step + 0.05, 0.05}) {
            List<AABB> raised = boxes(build, at.add(0, rise, 0), yaw);
            List<AABB> now = boxes(build, this.position().add(0, rise, 0), this.getYRot());
            boolean fits = true;
            for (int i = 0; i < raised.size() && fits; i++) {
                fits = isClear(raised.get(i)) || !isClear(now.get(i));
            }
            if (!fits) {
                continue;
            }
            Vec3 down = new Vec3(0, -rise - 0.6, 0);
            AABB reach = raised.getFirst();
            for (AABB box : raised) {
                reach = reach.minmax(box);
            }
            List<VoxelShape> ground = new ArrayList<>();
            this.level().getBlockCollisions(this, reach.expandTowards(down)).forEach(ground::add);
            return at.add(0, rise + limit(raised, down, ground).y, 0);
        }
        return null;
    }

    private boolean isClear(AABB box) {
        AABB inside = box.deflate(1.0E-4);
        return this.level().noBlockCollision(this, inside) && this.level().getEntityCollisions(this, inside).isEmpty();
    }

    /** Hanging by one bumper, the other end's wheels on the road. */
    private CarTilt hangingFrom(CarEntity truck) {
        CarBody body = this.getBuild().body();
        int end = liftedEnd();
        double rolling = end > 0 ? body.rearAxleAhead() : body.frontAxleAhead();
        double ground = groundBelow(rolling);
        ground = Double.isNaN(ground) ? 0 : ground;
        double behind = (HOOK_Z - truck.getBuild().body().length / 2.0) / 16;
        double hook = truck.getY() + truck.tilt.heightAt(-behind) + HOOK_LIFT - this.getY();
        double slope = Mth.clamp((hook - ground) / (end * body.length / 32.0 - rolling), -0.7, 0.7);
        return new CarTilt((float) Math.atan(slope), (float) (ground - rolling * slope));
    }

    /** A truck and what it pulls overlap at the hitch: they must not stop each other. */
    @Override
    public boolean canCollideWith(Entity other) {
        Entity whole = other instanceof net.neoforged.neoforge.entity.PartEntity<?> part ? part.getParent() : other;
        if (whole instanceof TankTrailerEntity trailer && trailer.truck() == this
                || whole instanceof CarEntity car && (car.towTruck() == this || this.towTruck() == car)) {
            return false;
        }
        return super.canCollideWith(other);
    }

    /** Whatever removes the car for good (breaking, creative, /kill), the boot is emptied onto the ground. */
    @Override
    public void remove(Entity.RemovalReason reason) {
        if (this.level().isClientSide()) {
            // Take this game's headlight glow off the road.
            for (BlockPos old : beams.keySet()) {
                if (this.level().getBlockState(old).is(ModBlocks.HEADLIGHT.get())) {
                    this.level().setBlock(old, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
            beams.clear();
        }
        if (!this.level().isClientSide() && reason.shouldDestroy()) {
            dropTrailer();
            Containers.dropContents(this.level(), this, this.storage);
            Containers.dropContents(this.level(), this, this.radio);
        }
        super.remove(reason);
    }

    /** Sneak and click with an empty hand: the whole car goes into the inventory, unharmed. */
    private InteractionResult pickUp(Player player) {
        if (this.level().isClientSide() || this.isRemoved()) {
            return InteractionResult.SUCCESS;
        }
        if (!this.storage.isEmpty()) {
            player.sendOverlayMessage(Component.translatable("car." + CarsMod.MODID + ".empty_storage"));
            return InteractionResult.SUCCESS;
        }
        ItemStack stack = CarItem.stack(this.getBuild(), this.getExtras());
        stack.set(DataComponents.CUSTOM_NAME, this.getCustomName());
        // The disc comes along; a car item has no radio slot to keep it in.
        ItemStack disc = this.radio.removeItemNoUpdate(0);
        // Gone first, so that it can never be picked up twice.
        this.discard();
        if (!disc.isEmpty() && !player.getInventory().add(disc)) {
            Containers.dropItemStack(this.level(), player.getX(), player.getY(), player.getZ(), disc);
        }
        if (!player.getInventory().add(stack)) {
            Containers.dropItemStack(this.level(), player.getX(), player.getY(), player.getZ(), stack);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        ItemStack held = player.getItemInHand(hand);
        if (held.is(ModItems.CAR_KEY.get()) && !player.isSpectator()) {
            if (!this.level().isClientSide()) {
                useKey(player, hand, held);
            }
            return InteractionResult.SUCCESS;
        }
        if (!player.isSpectator() && refuses(player)) {
            return InteractionResult.SUCCESS;
        }
        // The station's nozzle fills the car from that station.
        if (held.is(ModItems.FUEL_NOZZLE.get()) && !player.isSpectator()) {
            net.minecraft.core.BlockPos station = io.github._3b5alek.cars_3b5alek.fuel.FuelNozzleItem.station(held);
            if (!this.level().isClientSide() && station != null) {
                io.github._3b5alek.cars_3b5alek.fuel.FuelStationBlock.fuelFromNozzle(this.level(), station, this, player);
            }
            return InteractionResult.SUCCESS;
        }
        // Sneak with a can: draw fuel out of this car into the can, to carry to another car.
        if (player.isSecondaryUseActive() && !player.isSpectator()
                && (held.is(ModItems.EMPTY_CAN.get()) || held.is(ModItems.FUEL_CAN.get()))) {
            if (!this.level().isClientSide()) {
                siphonInto(player, hand, held);
            }
            return InteractionResult.SUCCESS;
        }
        if (held.is(ModItems.FUEL_CAN.get()) && !player.isSpectator()) {
            if (!this.level().isClientSide()) {
                pourFrom(player, hand, held);
            }
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive() && hand == InteractionHand.MAIN_HAND
                && player.getItemInHand(hand).isEmpty() && this.getPassengers().isEmpty() && !player.isSpectator()) {
            return pickUp(player);
        }
        InteractionResult result = super.interact(player, hand, location);
        if (result != InteractionResult.PASS) {
            return result;
        }
        if (player.isSecondaryUseActive() || !this.canAddPassenger(player)) {
            return InteractionResult.PASS;
        }
        if (!this.level().isClientSide()) {
            player.startRiding(this);
        }
        return InteractionResult.SUCCESS;
    }

    /**
     * Fills a can from this car's tank. A tenth of the tank always stays in, so a car someone drained
     * can still reach a station; nobody can drain a car another player is driving.
     */
    private void siphonInto(Player player, InteractionHand hand, ItemStack can) {
        if (this.getDriver() instanceof Player driver && driver != player) {
            player.sendOverlayMessage(Component.translatable("car." + CarsMod.MODID + ".siphon_driven"));
            return;
        }
        FuelStats stats = FuelStatsLoader.current();
        CarBuild build = this.getBuild();
        int in = stats.level(build, this.fuel);
        int keep = stats.capacity(build) / 10;
        int had = can.is(ModItems.FUEL_CAN.get()) ? FuelCanItem.amount(can) : 0;
        int moved = Math.clamp(Math.min(stats.canSize() - had, in - keep), 0, Integer.MAX_VALUE);
        if (moved <= 0) {
            player.sendOverlayMessage(Component.translatable(had >= stats.canSize()
                    ? "car." + CarsMod.MODID + ".can_full" : "car." + CarsMod.MODID + ".siphon_low", getFuelPercent()));
            return;
        }
        this.fuel = in - moved;
        showFuel();
        ItemStack filled = FuelCanItem.filled(had + moved);
        if (can.getCount() > 1) {
            can.shrink(1);
            if (!player.getInventory().add(filled)) {
                Containers.dropItemStack(this.level(), player.getX(), player.getY(), player.getZ(), filled);
            }
        } else {
            player.setItemInHand(hand, filled);
        }
        this.playSound(SoundEvents.BUCKET_FILL, 0.7F, 1.2F);
        player.sendOverlayMessage(Component.translatable("car." + CarsMod.MODID + ".siphoned",
                Math.round(100F * (had + moved) / stats.canSize()), getFuelPercent()));
    }

    private void pourFrom(Player player, InteractionHand hand, ItemStack can) {
        int used = addFuel(FuelCanItem.amount(can));
        if (used > 0 && !player.hasInfiniteMaterials()) {
            player.setItemInHand(hand, FuelCanItem.after(can, used));
        }
        if (used > 0) {
            this.playSound(SoundEvents.BUCKET_EMPTY, 0.7F, 1.2F);
        }
        player.sendOverlayMessage(Component.translatable("car." + CarsMod.MODID + ".fuel", getFuelPercent()));
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return this.getPassengers().size() < this.getBuild().body().seatCount();
    }

    public float getTiltPitch(float partialTicks) {
        return Mth.lerp(partialTicks, this.tiltBefore.pitch(), this.tilt.pitch());
    }

    public float getTiltDrop(float partialTicks) {
        return Mth.lerp(partialTicks, this.tiltBefore.drop(), this.tilt.drop());
    }

    /** Level in the air; otherwise whatever puts both axles on the ground below them. */
    private CarTilt wantedTilt() {
        CarEntity truck = towTruck();
        if (truck != null) {
            return hangingFrom(truck);
        }
        CarBody body = this.getBuild().body();
        double front = groundBelow(body.frontAxleAhead());
        double rear = groundBelow(body.rearAxleAhead());
        // A long car on a steep ramp has one axle well below its base; only lean when both wheels have
        // ground under them, and not when it rests on its belly with both ends hanging (a crest).
        if (Double.isNaN(front) || Double.isNaN(rear) || Math.max(front, rear) < -1.2) {
            return CarTilt.LEVEL;
        }
        return CarTilt.over(body.frontAxleAhead(), body.rearAxleAhead(), front, rear);
    }

    /** Ground height under an axle (both wheels averaged), from the car's base, or NaN if none is near. */
    private double groundBelow(double ahead) {
        double total = 0;
        double track = this.getBuild().body().width / 45.0;
        for (double side : new double[] {-track, track}) {
            Vec3 at = this.position().add(new Vec3(side, 0, ahead).yRot(-this.getYRot() * Mth.DEG_TO_RAD));
            AABB column = new AABB(at.x - 0.01, at.y - 3.2, at.z - 0.01, at.x + 0.01, at.y + 0.05, at.z + 0.01);
            double highest = Double.NaN;
            for (VoxelShape shape : this.level().getBlockCollisions(this, column)) {
                double top = shape.max(Direction.Axis.Y) - at.y;
                if (top <= 0.05 && !(top <= highest)) {
                    highest = top;
                }
            }
            total += Math.min(0, highest);
        }
        return total / 2;
    }

    private int[] seats() {
        int count = this.getBuild().body().seatCount();
        int[] seats = new int[count];
        java.util.Arrays.fill(seats, -1);
        String saved = this.entityData.get(DATA_SEATS);
        if (!saved.isEmpty()) {
            String[] parts = saved.split(",");
            for (int i = 0; i < Math.min(count, parts.length); i++) {
                seats[i] = Integer.parseInt(parts[i]);
            }
        }
        return seats;
    }

    private void setSeats(int[] seats) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < seats.length; i++) {
            text.append(i == 0 ? "" : ",").append(seats[i]);
        }
        this.entityData.set(DATA_SEATS, text.toString());
    }

    /** The seat a rider sits in (0 is the driver's); riders without one yet go by boarding order. */
    public int seatOf(Entity passenger) {
        int[] seats = seats();
        for (int i = 0; i < seats.length; i++) {
            if (seats[i] == passenger.getId()) {
                return i;
            }
        }
        return Math.max(0, this.getPassengers().indexOf(passenger));
    }

    /** Whoever is in the driver's seat, or null when it is empty (then the car does not drive). */
    public @org.jspecify.annotations.Nullable Entity getDriver() {
        int id = seats()[0];
        if (id < 0) {
            return this.entityData.get(DATA_SEATS).isEmpty() ? this.getFirstPassenger() : null;
        }
        for (Entity rider : this.getPassengers()) {
            if (rider.getId() == id) {
                return rider;
            }
        }
        return null;
    }

    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        if (!this.level().isClientSide()) {
            int[] seats = seats();
            for (int i = 0; i < seats.length; i++) {
                if (seats[i] < 0) {
                    seats[i] = passenger.getId();
                    break;
                }
            }
            setSeats(seats);
        }
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (!this.level().isClientSide()) {
            int[] seats = seats();
            for (int i = 0; i < seats.length; i++) {
                if (seats[i] == passenger.getId()) {
                    seats[i] = -1;
                }
            }
            setSeats(seats);
        }
    }

    /** Moves a rider to the next free seat (any rider, driver or not). Returns the new seat, or -1. */
    public int nextSeat(Entity rider) {
        int[] seats = seats();
        int from = seatOf(rider);
        for (int step = 1; step < seats.length; step++) {
            int to = (from + step) % seats.length;
            if (seats[to] < 0) {
                for (int i = 0; i < seats.length; i++) {
                    if (seats[i] == rider.getId()) {
                        seats[i] = -1;
                    }
                }
                seats[to] = rider.getId();
                setSeats(seats);
                return to;
            }
        }
        return -1;
    }

    /** Puts everyone in a drawn seat, the driver first. Seats ride up on off-road wheels. */
    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        CarBuild build = this.getBuild();
        CarBody body = build.body();
        int[] seat = body.seat(this.seatOf(passenger));
        double ahead = (body.length / 2.0 - seat[2]) / 16.0;
        // The seat goes down and up with the drawn car (only clients lean it).
        return new Vec3((body.centreX - seat[0]) / 16.0,
                (seat[1] + build.lift()) / 16.0 + this.tilt.heightAt(ahead), ahead)
                .yRot(-this.getYRot() * Mth.DEG_TO_RAD);
    }

    /** Out of the driver's door, else the other side, else wherever vanilla would put you. */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        // Just past the side of the car, and a little further if that is taken.
        double clear = this.getBuild().body().width / 32.0 + 0.675;
        for (double side : new double[] {clear, -clear, clear + 0.6, -clear - 0.6}) {
            Vec3 at = this.position().add(new Vec3(side, 0, 0).yRot(-this.getYRot() * Mth.DEG_TO_RAD));
            for (int down = 0; down <= 1; down++) {
                BlockPos block = BlockPos.containing(at.x, this.getY() + 0.5 - down, at.z);
                double floor = this.level().getBlockFloorHeight(block);
                if (!DismountHelper.isBlockFloorValid(floor)) {
                    continue;
                }
                Vec3 target = new Vec3(at.x, block.getY() + floor, at.z);
                for (Pose pose : passenger.getDismountPoses()) {
                    if (DismountHelper.canDismountTo(this.level(), target, passenger, pose)) {
                        passenger.setPose(pose);
                        return target;
                    }
                }
            }
        }
        return super.getDismountLocationForPassenger(passenger);
    }

    /** Turns the driver's view along with the car. */
    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction moveFunction) {
        super.positionRider(passenger, moveFunction);
        if (this.level().isClientSide() && passenger.isLocalInstanceAuthoritative()) {
            float turned = Mth.wrapDegrees(this.getYRot() - this.yRotO);
            passenger.setYRot(passenger.getYRot() + turned);
            passenger.setYHeadRot(passenger.getYHeadRot() + turned);
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        // A locked car takes blows only from someone with its key (and /kill): no axes, explosions or lava.
        if (isLocked() && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)
                && !(source.getEntity() instanceof Player player && !lockedFor(player))) {
            return false;
        }
        if (level.getGameTime() == this.lastHitTime && source.getDirectEntity() != null
                && source.getDirectEntity() == this.lastHitter) {
            return false;
        }
        this.lastHitTime = level.getGameTime();
        this.lastHitter = source.getDirectEntity();
        // Light panels break sooner.
        float fragility = (float) CarStatsLoader.current().tune(this.getBuild()).damage();
        return super.hurtServer(level, source, Math.min(MOST_PER_HIT, damage / TOUGHNESS) * fragility);
    }

    @Override
    public boolean isPickable() {
        return !this.isRemoved();
    }

    @Override
    public boolean canBeCollidedWith(Entity other) {
        return true;
    }

    /** Heavy: walking or hitting into it does not shove it. */
    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected Item getDropItem() {
        return ModItems.CAR.get();
    }

    @Override
    public ItemStack getPickResult() {
        return CarItem.stack(this.getBuild(), this.getExtras());
    }

    /** A wrecked car, by blows or by a fall, comes apart into its parts, all of them broken. */
    @Override
    protected void destroy(ServerLevel level, DamageSource source) {
        CarBuild build = this.getBuild();
        this.kill(level);
        if (level.getGameRules().get(GameRules.ENTITY_DROPS)) {
            Assembly pieces = new Assembly();
            pieces.takeApart(build);
            Map<CarPartKind, Integer> counts = new EnumMap<>(CarPartKind.class);
            pieces.parts().forEach(part -> counts.merge(part, 1, Integer::sum));
            counts.forEach((part, count) ->
                    this.spawnAtLocation(level, new ItemStack(ModItems.BROKEN.get(part).get(), count)));
        }
    }

    @Override
    protected Component getTypeName() {
        return CarItem.name(this.getBuild().body());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        this.setBuild(CarBuild.unpack(input.getIntOr("Build", 0)));
        this.setExtras(new CarExtras(input.getIntOr("Fuel", CarExtras.FULL), input.getStringOr("Plate", ""),
                input.getIntOr("Paint", 0), input.read("Lock", CarLock.CODEC).orElse(CarLock.NONE),
                input.getIntOr("TyreWear", 0)));
        this.storage.clearContent();
        ContainerHelper.loadAllItems(input, this.storage.getItems());
        this.radio.setItem(0, input.read("Radio", ItemStack.CODEC).orElse(ItemStack.EMPTY));
        playRadio(false);
        this.trailerId = input.read("Trailer", net.minecraft.core.UUIDUtil.CODEC).orElse(null);
        placeParts();
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putInt("Build", this.getBuild().pack());
        output.putInt("Fuel", this.fuel);
        output.putString("Plate", this.getPlate());
        output.putInt("Paint", this.getPaint());
        output.putInt("TyreWear", this.wear);
        if (this.lock().id() != 0) {
            output.store("Lock", CarLock.CODEC, this.lock());
        }
        ContainerHelper.saveAllItems(output, this.storage.getItems(), false);
        if (!this.radio.isEmpty()) {
            output.store("Radio", ItemStack.CODEC, this.radio.getItem(0));
        }
        if (this.trailerId != null) {
            output.store("Trailer", net.minecraft.core.UUIDUtil.CODEC, this.trailerId);
        }
    }
}
