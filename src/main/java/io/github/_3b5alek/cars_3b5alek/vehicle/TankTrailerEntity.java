package io.github._3b5alek.cars_3b5alek.vehicle;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.fluid.ModFluids;
import io.github._3b5alek.cars_3b5alek.registry.ModDataComponents;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.MoverType;
import net.minecraft.core.PositionAndRotation;
import net.minecraft.world.entity.PositionPath;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import org.jspecify.annotations.Nullable;

/**
 * A fuel tank on wheels that cannot move by itself: a semi tractor hitches it (the G key) and pulls it.
 * A loading arm fills or empties it. Its fuel goes with it into the item when it is broken.
 *
 * <p>While hitched it does not move itself: the truck places it every tick, right after the truck has
 * moved (see {@link #follow}), so the two never drift apart whatever order the game ticks them in.
 */
public class TankTrailerEntity extends Entity implements MenuProvider {
    /** Millibuckets: 32 buckets. */
    public static final int CAPACITY = 32000;
    /** The drawing (design/drafts/v4/big.py, tank_trailer), in sixteenths: its length, width and height. */
    public static final int LENGTH = 105;
    public static final int WIDTH = 40;
    public static final int HEIGHT = 58;
    /** From the trailer's middle, in blocks: the pin forward, the middle of the axles back. */
    private static final double PIN_AHEAD = (52.5 - 8.5) / 16;
    private static final double AXLES_BEHIND = (83 - 52.5) / 16;
    /** How close the pin must be to a truck's hitch for G to hitch it, in blocks. Further than that, it is pulled in. */
    public static final double HITCH_REACH = 5.0;
    /** Each tick the gap left at hitching shrinks to this share of itself, so the trailer slides onto the hitch. */
    private static final double REEL = 0.85;
    /** Solid boxes along the trailer, like a car's (see CarFootprint). */
    static final int BOXES = 4;
    static final double SIDE = WIDTH * 1.05 / 16 * 0.92;

    private static final EntityDataAccessor<Integer> DATA_FUEL =
            SynchedEntityData.defineId(TankTrailerEntity.class, EntityDataSerializers.INT);
    /** The entity id of the truck pulling it, or -1. */
    private static final EntityDataAccessor<Integer> DATA_TRUCK =
            SynchedEntityData.defineId(TankTrailerEntity.class, EntityDataSerializers.INT);

    private final TrailerPart[] parts = new TrailerPart[BOXES];
    /** Saved: which truck pulls it, to find it again after loading. */
    private @Nullable UUID truckId;
    /** Where the truck last put it, and when, so the game's own "where it was" does not undo the smooth move. */
    private double lastX;
    private double lastY;
    private double lastZ;
    private float lastYaw;
    private long followedAt = -1;
    /** The truck it was last hitched to (entity id) and what is left of the gap from the pin to the hitch. */
    private int reelFor = -1;
    private Vec3 reel = Vec3.ZERO;

    public TankTrailerEntity(EntityType<? extends TankTrailerEntity> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
        for (int i = 0; i < BOXES; i++) {
            this.parts[i] = new TrailerPart(this, i);
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_FUEL, 0);
        builder.define(DATA_TRUCK, -1);
    }

    public int fuel() {
        return this.entityData.get(DATA_FUEL);
    }

    public void setFuel(int amount) {
        this.entityData.set(DATA_FUEL, Mth.clamp(amount, 0, CAPACITY));
    }

    /** Puts fuel in; returns how much fitted. */
    public int addFuel(int amount) {
        int fits = Math.min(amount, CAPACITY - fuel());
        setFuel(fuel() + fits);
        return fits;
    }

    /** Takes fuel out; returns how much came. */
    public int takeFuel(int amount) {
        int taken = Math.min(amount, fuel());
        setFuel(fuel() - taken);
        return taken;
    }

    /** The truck pulling it, if it is loaded. */
    public @Nullable CarEntity truck() {
        int id = this.entityData.get(DATA_TRUCK);
        return id >= 0 && this.level().getEntity(id) instanceof CarEntity car && !car.isRemoved() ? car : null;
    }

    public boolean isHitched() {
        return this.truckId != null || this.entityData.get(DATA_TRUCK) >= 0;
    }

    /** Called by the truck (server): hitched to it, or to nothing. */
    void setTruck(@Nullable CarEntity truck) {
        this.truckId = truck == null ? null : truck.getUUID();
        this.entityData.set(DATA_TRUCK, truck == null ? -1 : truck.getId());
        if (truck == null) {
            this.reelFor = -1;
            this.setDeltaMovement(Vec3.ZERO);
        }
    }

    @Nullable UUID truckId() {
        return this.truckId;
    }

    /** The truck lets go of it, from the trailer's side (its screen, or breaking it). */
    public void unhitch() {
        CarEntity truck = truck();
        if (truck != null) {
            truck.dropTrailer();
        } else {
            setTruck(null);
        }
    }

    /** Where the pin is, for the truck to find a trailer to hitch. */
    public Vec3 pin() {
        return this.position().add(ahead(this.getYRot()).scale(PIN_AHEAD));
    }

    /** One block along the way a heading points (yaw 0 is +Z, as for the cars). */
    public static Vec3 ahead(float yRot) {
        double angle = Math.toRadians(yRot);
        return new Vec3(-Math.sin(angle), 0, Math.cos(angle));
    }

    /**
     * Puts the pin on the truck's hitch and swings the trailer round its axles towards it, as a real one
     * drags behind: the axles stay on the line from where they were to the hitch.
     */
    void follow(CarEntity truck, Vec3 hitch) {
        // Just hitched from a little way off: start from where the pin is and slide onto the hitch.
        if (truck.getId() != this.reelFor || this.level().getGameTime() - this.followedAt > 2) {
            this.reelFor = truck.getId();
            Vec3 pin = pin();
            this.reel = new Vec3(pin.x - hitch.x, 0, pin.z - hitch.z);
        }
        hitch = hitch.add(this.reel);
        this.reel = this.reel.lengthSqr() < 1.0E-4 ? Vec3.ZERO : this.reel.scale(REEL);
        Vec3 axles = this.position().subtract(ahead(this.getYRot()).scale(AXLES_BEHIND));
        Vec3 towards = new Vec3(hitch.x - axles.x, 0, hitch.z - axles.z);
        float yaw = towards.lengthSqr() < 1.0E-6 ? this.getYRot()
                : (float) Math.toDegrees(Math.atan2(-towards.x, towards.z));
        Vec3 middle = hitch.subtract(ahead(yaw).scale(PIN_AHEAD));
        this.lastX = this.getX();
        this.lastY = this.getY();
        this.lastZ = this.getZ();
        this.lastYaw = this.getYRot();
        this.followedAt = this.level().getGameTime();
        this.xo = this.xOld = this.lastX;
        this.yo = this.yOld = this.lastY;
        this.zo = this.zOld = this.lastZ;
        this.yRotO = this.lastYaw;
        this.setPos(middle.x, truck.getY(), middle.z);
        this.setYRot(yaw);
        this.setOnGround(true);
        this.resetFallDistance();
        placeParts();
    }

    @Override
    public void tick() {
        // The game notes "where it was" just before this; if the truck has already moved it this tick,
        // that has to be where it was before the truck moved it.
        boolean moved = this.followedAt == this.level().getGameTime();
        super.tick();
        if (moved) {
            this.xo = this.xOld = this.lastX;
            this.yo = this.yOld = this.lastY;
            this.zo = this.zOld = this.lastZ;
            this.yRotO = this.lastYaw;
        }
        if (truck() == null && this.isLocalInstanceAuthoritative()) {
            // Standing on its legs (or its truck is not loaded): it only falls. Clients are told where it is.
            Vec3 motion = this.getDeltaMovement();
            this.setDeltaMovement(0, this.onGround() ? 0 : Math.max(-2, motion.y - 0.08), 0);
            this.move(MoverType.SELF, this.getDeltaMovement());
        }
        placeParts();
    }

    /** Positions from the server do not move a hitched trailer: it follows the truck by itself. */
    @Override
    protected InterpolationHandler createInterpolationHandler() {
        InterpolationHandler linear = LinearInterpolationHandler.create(this, 3);
        return new InterpolationHandler() {
            @Override
            public @Nullable PositionAndRotation target() {
                return linear.target();
            }

            @Override
            public boolean interpolateTo(@Nullable PositionPath position, float yRot, float xRot,
                    boolean hasRotation) {
                return TankTrailerEntity.this.truck() != null || linear.interpolateTo(position, yRot, xRot, hasRotation);
            }

            @Override
            public void interpolate() {
                linear.interpolate();
            }

            @Override
            public void applyPredictedMovement(Vec3 delta) {
                linear.applyPredictedMovement(delta);
            }

            @Override
            public boolean hasActiveInterpolation() {
                return linear.hasActiveInterpolation();
            }

            @Override
            public void cancel() {
                linear.cancel();
            }
        };
    }

    // ---- Boxes ----

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public PartEntity<?>[] getParts() {
        return this.parts;
    }

    @Override
    public void recreateFromPacket(ClientboundAddEntityPacket packet) {
        super.recreateFromPacket(packet);
        for (int i = 0; i < this.parts.length; i++) {
            this.parts[i].setId(packet.getId() + 1 + i);
        }
        placeParts();
    }

    /** Box number {@code box} from the trailer's middle, as {x, z}, 0 at the pin end. */
    static double[] offset(int box, float yRot) {
        double length = LENGTH / 16.0;
        double along = length / 2 - SIDE / 2 - box * (length - SIDE) / (BOXES - 1);
        Vec3 way = ahead(yRot);
        return new double[] {way.x * along, way.z * along};
    }

    private void placeParts() {
        for (int i = 0; i < this.parts.length; i++) {
            TrailerPart part = this.parts[i];
            double[] offset = offset(i, this.getYRot());
            part.xo = part.xOld = part.getX();
            part.yo = part.yOld = part.getY();
            part.zo = part.zOld = part.getZ();
            part.setPos(this.getX() + offset[0], this.getY(), this.getZ() + offset[1]);
        }
    }

    /** Everything the trailer covers, for finding it under a loading arm. */
    public AABB reach() {
        AABB all = this.getBoundingBox();
        for (TrailerPart part : this.parts) {
            all = all.minmax(part.getBoundingBox());
        }
        return all;
    }

    @Override
    public boolean isPickable() {
        return !this.isRemoved();
    }

    @Override
    public boolean canBeCollidedWith(@Nullable Entity other) {
        return !isOwnTruck(other);
    }

    /** The truck pulling it (or one of its boxes): they overlap at the hitch and must not push each other. */
    boolean isOwnTruck(@Nullable Entity other) {
        if (other == null) {
            return false;
        }
        Entity whole = other instanceof PartEntity<?> part ? part.getParent() : other;
        CarEntity truck = truck();
        return truck != null && whole == truck;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    // ---- Players ----

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        if (player.isSecondaryUseActive()) {
            return InteractionResult.PASS;
        }
        if (!this.level().isClientSide()) {
            player.openMenu(this);
        }
        return InteractionResult.SUCCESS;
    }

    /** A player's hit picks it up as an item, with its fuel. Cars bumping into it do nothing. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (this.isRemoved() || this.isInvulnerableToBase(source) || !(source.getEntity() instanceof Player player)) {
            return false;
        }
        unhitch();
        if (!player.getAbilities().instabuild || fuel() > 0) {
            this.spawnAtLocation(level, toItem());
        }
        this.discard();
        return true;
    }

    public ItemStack toItem() {
        ItemStack stack = new ItemStack(ModItems.TANK_TRAILER.get());
        if (fuel() > 0) {
            stack.set(ModDataComponents.TRAILER_FUEL.get(), fuel());
        }
        return stack;
    }

    @Override
    public @Nullable ItemStack getPickResult() {
        return new ItemStack(ModItems.TANK_TRAILER.get());
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("entity." + CarsMod.MODID + ".tank_trailer");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new TankTrailerMenu(id, this);
    }

    /** Fuel only, like the cars' tanks. */
    public static boolean carries(net.minecraft.world.level.material.Fluid fluid) {
        return fluid.isSame(ModFluids.FUEL.get());
    }

    // ---- Saving ----

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putInt("Fuel", fuel());
        if (this.truckId != null) {
            output.store("Truck", UUIDUtil.CODEC, this.truckId);
        }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        setFuel(input.getIntOr("Fuel", 0));
        this.truckId = input.read("Truck", UUIDUtil.CODEC).orElse(null);
    }
}
