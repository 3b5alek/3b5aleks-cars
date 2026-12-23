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
    /** The entity id of the trailer this truck pulls, or -1. */
    private static final EntityDataAccessor<Integer> DATA_TRAILER =
            SynchedEntityData.defineId(CarEntity.class, EntityDataSerializers.INT);
    /** Where the fifth wheel is on the semi tractor's drawing, in sixteenths from the nose. */
    private static final int HITCH_Z = 70;
    /** Saved: the trailer this truck pulls, to find it again after loading. */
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
    /** Which lamps are lit besides the headlights: the bits LEFT, RIGHT, HAZARD, BRAKE and REVERSE. */
    private static final EntityDataAccessor<Byte> DATA_SIGNALS =
            SynchedEntityData.defineId(CarEntity.class, EntityDataSerializers.BYTE);
    public static final int LEFT = 1;
    public static final int RIGHT = 2;
    public static final int HAZARD = 4;
    public static final int BRAKE = 8;
    public static final int REVERSE = 16;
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
                    && player.distanceToSqr(CarEntity.this) <= 64;
        }
    };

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

    /** What is in the tank, or CarExtras.FULL. Only the server keeps this. */
    private int fuel = CarExtras.FULL;

    public String getPlate() {
        return this.entityData.get(DATA_PLATE);
    }

    public CarExtras getExtras() {
        return new CarExtras(this.fuel, this.getPlate(), this.getPaint());
    }

    public void setExtras(CarExtras extras) {
        this.fuel = extras.fuel();
        this.entityData.set(DATA_PLATE, extras.plate());
        this.entityData.set(DATA_PAINT, extras.paint());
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
        super.tick();
        if (this.isLocalInstanceAuthoritative()) {
            Vec3 before = this.position();
            drive();
            if (this.level() instanceof ServerLevel level) {
                if (this.crashed) {
                    // Too long a drop: the car comes apart. Hitting walls never does this.
                    this.destroy(level, this.damageSources().fall());
                    return;
                }
                hitWhatIsInTheWay(level, this.position().subtract(before));
            }
        }
        this.applyEffectsFromBlocks();
        if (!this.level().isClientSide()) {
            matchWhatClientsSee();
        }
        if (this.level().isClientSide()) {
            shineHeadlights(this.level());
        }
        placeParts();
        pullTrailer();
        if (this.level().isClientSide()) {
            this.tiltBefore = this.tilt;
            this.tilt = this.tilt.towards(wantedTilt(), 0.35F);
            turnWheels();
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

    /** The indicator keys: LEFT or RIGHT on (the other one goes off) or off again, or the hazard lights. */
    public void signal(int which) {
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
        return LinearInterpolationHandler.create(this, 3);
    }

    private void drive() {
        Input input = this.getDriver() instanceof ServerPlayer driver ? driver.getLastClientInput() : Input.EMPTY;
        boolean fastRoad = this.level().getBlockState(BlockPos.containing(this.getX(), this.getY() - 0.05, this.getZ()))
                .is(FAST_ROAD);

        CarStats.Tuning car = CarStatsLoader.current().tune(this.getBuild());
        car = burnFuel(car, input);
        Vec3 motion = this.getDeltaMovement();
        Vec3 ahead = Vec3.directionFromRotation(0, this.getYRot());
        double speed = motion.x * ahead.x + motion.z * ahead.z;
        Vec3 sideways = new Vec3(motion.x - ahead.x * speed, 0, motion.z - ahead.z * speed);

        // In the air the wheels can neither push nor steer.
        float yawBefore = this.getYRot();
        if (this.onGround()) {
            speed = Driving.speed(car, speed, input.forward(), input.backward(), input.jump(), fastRoad);
            float turned = this.getYRot() + Driving.turn(speed, input.left(), input.right());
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
            if (this.fallen > CarStatsLoader.current().fallLimit()) {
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
        if (row == this.getBuild().body().rows() - 1 && this.getBuild().storage() > 0 && !player.isSecondaryUseActive()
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

    /** Only the semi tractor pulls a trailer. */
    public boolean canTow() {
        return this.getBuild().body() == CarBody.SEMI_TRACTOR;
    }

    /** The point the trailer's pin rests on: the fifth wheel over the back axles. */
    public Vec3 hitch() {
        double behind = (HITCH_Z - this.getBuild().body().length / 2.0) / 16;
        return this.position().subtract(Vec3.directionFromRotation(0, this.getYRot()).scale(behind));
    }

    /** The trailer this truck pulls, if it is loaded. */
    public @org.jspecify.annotations.Nullable TankTrailerEntity trailer() {
        int id = this.entityData.get(DATA_TRAILER);
        return id >= 0 && this.level().getEntity(id) instanceof TankTrailerEntity trailer && !trailer.isRemoved()
                ? trailer : null;
    }

    /** Finds the saved trailer again once both are loaded, then sets it behind the truck. */
    private void pullTrailer() {
        TankTrailerEntity trailer = trailer();
        if (this.level() instanceof ServerLevel level) {
            if (trailer == null && this.trailerId != null) {
                if (level.getEntity(this.trailerId) instanceof TankTrailerEntity found && !found.isRemoved()) {
                    trailer = found;
                    this.entityData.set(DATA_TRAILER, found.getId());
                    found.setTruck(this);
                } else if (this.entityData.get(DATA_TRAILER) >= 0) {
                    // It was there and has gone (picked up, or destroyed).
                    dropTrailer();
                }
            }
        }
        if (trailer != null) {
            trailer.follow(this, hitch());
        }
    }

    /** The nearest free trailer whose pin is behind this truck and within reach of its hitch, or null. */
    public @org.jspecify.annotations.Nullable TankTrailerEntity trailerInReach() {
        if (!canTow() || trailer() != null) {
            return null;
        }
        Vec3 hitch = hitch();
        Vec3 forward = Vec3.directionFromRotation(0, this.getYRot());
        TankTrailerEntity best = null;
        double bestDistance = TankTrailerEntity.HITCH_REACH * TankTrailerEntity.HITCH_REACH;
        for (TankTrailerEntity trailer : this.level().getEntitiesOfClass(TankTrailerEntity.class,
                new AABB(hitch, hitch).inflate(10, 3, 10))) {
            Vec3 pin = trailer.pin();
            double distance = pin.distanceToSqr(hitch.x, pin.y, hitch.z);
            boolean behind = (pin.x - this.getX()) * forward.x + (pin.z - this.getZ()) * forward.z < 0;
            if (!trailer.isHitched() && behind && Math.abs(pin.y - hitch.y) < 1.5 && distance < bestDistance) {
                best = trailer;
                bestDistance = distance;
            }
        }
        return best;
    }

    /** G: hitch the trailer whose pin is near the back of the truck, or let go of the one pulled. */
    void toggleHitch(Player driver) {
        if (!canTow()) {
            driver.sendOverlayMessage(Component.translatable("trailer." + CarsMod.MODID + ".cannot_tow"));
            return;
        }
        if (this.trailerId != null) {
            dropTrailer();
            driver.sendOverlayMessage(Component.translatable("trailer." + CarsMod.MODID + ".unhitched"));
            return;
        }
        Vec3 hitch = hitch();
        TankTrailerEntity best = trailerInReach();
        if (best == null) {
            driver.sendOverlayMessage(Component.translatable("trailer." + CarsMod.MODID + ".none_near"));
            return;
        }
        this.trailerId = best.getUUID();
        this.entityData.set(DATA_TRAILER, best.getId());
        best.setTruck(this);
        best.follow(this, hitch);
        driver.sendOverlayMessage(Component.translatable("trailer." + CarsMod.MODID + ".hitched"));
    }

    /** Lets go of the trailer: it stays where it is, on its legs. */
    void dropTrailer() {
        TankTrailerEntity trailer = trailer();
        if (trailer == null && this.trailerId != null && this.level() instanceof ServerLevel level
                && level.getEntity(this.trailerId) instanceof TankTrailerEntity found) {
            trailer = found;
        }
        this.trailerId = null;
        this.entityData.set(DATA_TRAILER, -1);
        if (trailer != null) {
            trailer.setTruck(null);
        }
    }

    /** The truck and its own trailer overlap at the hitch: they must not stop each other. */
    @Override
    public boolean canCollideWith(Entity other) {
        Entity whole = other instanceof net.neoforged.neoforge.entity.PartEntity<?> part ? part.getParent() : other;
        if (whole instanceof TankTrailerEntity trailer && trailer.truck() == this) {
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
        // Gone first, so that it can never be picked up twice.
        this.discard();
        if (!player.getInventory().add(stack)) {
            Containers.dropItemStack(this.level(), player.getX(), player.getY(), player.getZ(), stack);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        ItemStack held = player.getItemInHand(hand);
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
                input.getIntOr("Paint", 0)));
        this.storage.clearContent();
        ContainerHelper.loadAllItems(input, this.storage.getItems());
        this.trailerId = input.read("Trailer", net.minecraft.core.UUIDUtil.CODEC).orElse(null);
        placeParts();
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putInt("Build", this.getBuild().pack());
        output.putInt("Fuel", this.fuel);
        output.putString("Plate", this.getPlate());
        output.putInt("Paint", this.getPaint());
        ContainerHelper.saveAllItems(output, this.storage.getItems(), false);
        if (this.trailerId != null) {
            output.store("Trailer", net.minecraft.core.UUIDUtil.CODEC, this.trailerId);
        }
    }
}
