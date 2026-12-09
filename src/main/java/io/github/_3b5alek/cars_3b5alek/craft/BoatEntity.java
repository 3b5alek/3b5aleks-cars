package io.github._3b5alek.cars_3b5alek.craft;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.fuel.FuelCanItem;
import io.github._3b5alek.cars_3b5alek.fuel.Fueled;
import io.github._3b5alek.cars_3b5alek.registry.ModDataComponents;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import io.github._3b5alek.cars_3b5alek.vehicle.CarEntity;
import io.github._3b5alek.cars_3b5alek.vehicle.CarExtras;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.entity.PartEntity;

/**
 * A boat of any {@link BoatType} with any {@link BoatBuild}. It floats with its hull a little under
 * the surface, picks up speed slowly, slides in turns, only steers while moving, and barely moves
 * on land. Its solid shape is two rows of square boxes along the hull, as a car's is.
 */
public class BoatEntity extends CraftEntity implements Fueled {
    /** Every boat has the same number of box entities, as their ids follow the boat's. */
    public static final int BOXES = 16;

    private static final EntityDataAccessor<Integer> DATA_BUILD =
            SynchedEntityData.defineId(BoatEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_FUEL =
            SynchedEntityData.defineId(BoatEntity.class, EntityDataSerializers.INT);

    private final BoatType boat;
    private final BoatPart[] parts = new BoatPart[BOXES];
    private int fuel = CarExtras.FULL;
    /** Fuel burnt but not yet taken off the tank, as use per tick is rarely a whole number. */
    private double burnt;
    /** The hold. Only as many rows as the fitted hold gives are ever shown. */
    private final SimpleContainer hold = new SimpleContainer(54) {
        /** Closes the screen once the boat is gone or far away, so nothing can be taken twice. */
        @Override
        public boolean stillValid(Player player) {
            return !BoatEntity.this.isRemoved() && player.level() == BoatEntity.this.level()
                    && player.distanceToSqr(BoatEntity.this) <= 100;
        }
    };

    public BoatEntity(EntityType<? extends BoatEntity> type, Level level) {
        super(type, level);
        this.boat = BoatType.byId(BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath());
        for (int i = 0; i < BOXES; i++) {
            this.parts[i] = new BoatPart(this, i);
        }
        this.setBuild(BoatBuild.stock(this.boat));
    }

    public BoatType boat() {
        return boat;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(DATA_BUILD, 0);
        data.define(DATA_FUEL, 100);
    }

    public BoatBuild getBuild() {
        return BoatBuild.unpack(this.entityData.get(DATA_BUILD));
    }

    public void setBuild(BoatBuild build) {
        this.entityData.set(DATA_BUILD, build.pack());
        showFuel();
    }

    /** The tank's content; {@link CarExtras#FULL} means as much as fits. */
    public int fuel() {
        return fuel;
    }

    public void setFuel(int amount) {
        this.fuel = amount;
        showFuel();
    }

    private void showFuel() {
        if (!this.level().isClientSide()) {
            this.entityData.set(DATA_FUEL, BoatStatsLoader.current().percent(this.getBuild(), this.fuel));
        }
    }

    @Override
    public boolean usesFuel() {
        return !boat.rowed();
    }

    @Override
    public int getFuelPercent() {
        return this.entityData.get(DATA_FUEL);
    }

    @Override
    public int addFuel(int offered) {
        if (!usesFuel()) {
            return 0;
        }
        BoatStats stats = BoatStatsLoader.current();
        BoatBuild build = this.getBuild();
        int in = stats.level(build, this.fuel);
        int used = Math.clamp(stats.capacity(build) - in, 0, Math.max(0, offered));
        if (used > 0) {
            setFuel(in + used);
        }
        return used;
    }

    @Override
    public double distanceFromHose(Vec3 from) {
        double nearest = Double.MAX_VALUE;
        for (AABB box : boxes(this.position(), this.getYRot())) {
            nearest = Math.min(nearest, box.distanceToSqr(from));
        }
        return Math.sqrt(nearest);
    }

    @Override
    protected Vec3[] seats() {
        return boat.seats();
    }

    /** Beside the hull on either side, level with the seat or lower; failing that, on the very top. */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        // How far along the boat the rider is sitting.
        Vec3 ahead = Vec3.directionFromRotation(0, this.getYRot());
        double along = (passenger.getX() - this.getX()) * ahead.x + (passenger.getZ() - this.getZ()) * ahead.z;
        // Turned diagonally, the square boxes stick out further than the hull.
        double clear = boat.side() * 1.25 + 0.55;
        for (double side : new double[] {clear, -clear, clear + 0.5, -clear - 0.5, clear + 1.2, -clear - 1.2}) {
            Vec3 at = this.position().add(ahead.scale(along))
                    .add(new Vec3(side, 0, 0).yRot(-this.getYRot() * Mth.DEG_TO_RAD));
            // A shore or jetty first.
            for (int up = 2; up >= -1; up--) {
                BlockPos block = BlockPos.containing(at.x, this.getY() + up, at.z);
                double floor = this.level().getBlockFloorHeight(block);
                if (!DismountHelper.isBlockFloorValid(floor)) {
                    continue;
                }
                Vec3 target = new Vec3(at.x, block.getY() + floor, at.z);
                for (Pose pose : passenger.getDismountPoses()) {
                    if (DismountHelper.canDismountTo(this.level(), target, passenger, pose)
                            && clearOfHull(passenger, pose, target)) {
                        passenger.setPose(pose);
                        return target;
                    }
                }
            }
            // Otherwise into the water alongside, if nothing is there.
            Vec3 target = new Vec3(at.x, this.getY() + boat.draft, at.z);
            if (clearOfHull(passenger, Pose.STANDING, target) && this.level().noBlockCollision(passenger,
                    passenger.getDimensions(Pose.STANDING).makeBoundingBox(target))) {
                return target;
            }
        }
        double top = 0;
        for (int row = 0; row < boat.rows(); row++) {
            top = Math.max(top, boat.rowHeight(row));
        }
        return this.position().add(0, top, 0);
    }

    /** The vanilla check only looks at blocks, so the boat's own boxes are looked at here. */
    private boolean clearOfHull(LivingEntity passenger, Pose pose, Vec3 at) {
        AABB body = passenger.getDimensions(pose).makeBoundingBox(at);
        return boxes(this.position(), this.getYRot()).stream().noneMatch(body::intersects);
    }

    // The solid boxes.

    /** The row of a box, 0 at the bow; spare boxes lie on the last row. */
    static int row(BoatType type, int box) {
        return Math.min(box / 2, type.rows() - 1);
    }

    /** Where a box's middle is, from the boat's, for a boat turned {@code yRot} degrees. */
    private static Vec3 offset(BoatType type, int box, float yRot) {
        double side = type.side();
        double across = (box % 2 == 0 ? 0.5 : -0.5) * side;
        double along = type.length() / 2 - side / 2 - row(type, box) * (type.length() - side) / (type.rows() - 1);
        double angle = Math.toRadians(yRot);
        return new Vec3(across * Math.cos(angle) - along * Math.sin(angle), 0,
                along * Math.cos(angle) + across * Math.sin(angle));
    }

    /** The boxes the boat fills at this spot and angle. */
    public List<AABB> boxes(Vec3 at, float yRot) {
        List<AABB> boxes = new ArrayList<>();
        double half = boat.side() / 2;
        for (int i = 0; i < boat.rows() * 2; i++) {
            Vec3 middle = at.add(offset(boat, i, yRot));
            boxes.add(new AABB(middle.x - half, at.y, middle.z - half,
                    middle.x + half, at.y + boat.rowHeight(row(boat, i)), middle.z + half));
        }
        return boxes;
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
        for (int i = 0; i < BOXES; i++) {
            this.parts[i].setId(packet.getId() + 1 + i);
        }
        placeParts();
    }

    private void placeParts() {
        for (int i = 0; i < BOXES; i++) {
            BoatPart part = this.parts[i];
            Vec3 at = this.position().add(offset(boat, i, this.getYRot()));
            part.xo = part.xOld = part.getX();
            part.yo = part.yOld = part.getY();
            part.zo = part.zOld = part.getZ();
            part.setPos(at.x, at.y, at.z);
        }
    }

    @Override
    public void tick() {
        super.tick();
        placeParts();
    }

    /**
     * Vanilla only collides the entity's own box, which is just the middle of the boat, so the
     * movement is first cut down to what every box can do.
     */
    private void moveWholeBoat() {
        Vec3 wanted = this.getDeltaMovement();
        List<AABB> boxes = boxes(this.position(), this.getYRot());
        boxes.add(this.getBoundingBox());
        AABB reach = this.getBoundingBox();
        for (AABB box : boxes) {
            reach = reach.minmax(box);
        }
        reach = reach.expandTowards(wanted);
        List<VoxelShape> obstacles = new ArrayList<>(this.level().getEntityCollisions(this, reach));
        this.level().getBlockCollisions(this, reach).forEach(obstacles::add);
        Vec3 allowed = CarEntity.limit(boxes, wanted, obstacles);
        this.move(MoverType.SELF, allowed);
        if (wanted.y < 0 && allowed.y > wanted.y) {
            this.setOnGround(true);
        }
        this.setDeltaMovement(allowed.x == wanted.x ? wanted.x : 0, allowed.y == wanted.y ? wanted.y : 0,
                allowed.z == wanted.z ? wanted.z : 0);
    }

    /** A turn is refused if it would swing a box into a block; boxes already inside one are ignored. */
    private boolean canTurnTo(float yRot) {
        List<AABB> before = boxes(this.position(), this.getYRot());
        List<AABB> after = boxes(this.position(), yRot);
        for (int i = 0; i < after.size(); i++) {
            if (!this.level().noBlockCollision(this, after.get(i).deflate(1.0E-5))
                    && this.level().noBlockCollision(this, before.get(i).deflate(1.0E-5))) {
                return false;
            }
        }
        return true;
    }

    private void turn(float degrees) {
        if (degrees != 0 && canTurnTo(this.getYRot() + degrees)) {
            this.setYRot(this.getYRot() + degrees);
        }
    }

    // Driving.

    /** The height of the water surface at the boat, or NaN where there is none to float on. */
    private double surface() {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        int top = (int) Math.floor(this.getY() + 2);
        for (int y = top; y >= top - 4; y--) {
            at.set(this.getX(), y, this.getZ());
            FluidState fluid = this.level().getFluidState(at);
            if (fluid.is(FluidTags.WATER)) {
                return y + fluid.getHeight(this.level(), at);
            }
        }
        return Double.NaN;
    }

    @Override
    protected void drive(Input input) {
        double surface = surface();
        boolean afloat = !Double.isNaN(surface) && this.getY() < surface - boat.draft + 0.4;
        BoatBuild build = this.getBuild();
        BoatStats stats = BoatStatsLoader.current();
        int pedal = (input.forward() ? 1 : 0) - (input.backward() ? 1 : 0);
        int steer = (input.right() ? 1 : 0) - (input.left() ? 1 : 0);
        double top = stats.topSpeed(boat, build);
        double push = stats.push(boat, build);
        // An empty tank leaves a crawl, to get back with.
        if (usesFuel() && !burnFuel(stats, build, pedal)) {
            top = Math.min(top, stats.emptySpeed());
        }
        // The hull turns first and the boat's movement follows late, which is the slide.
        double before = forwardSpeed();
        if (afloat) {
            turn((float) (steer * stats.turn(boat, build) * Math.min(1, Math.abs(before) / 0.25)
                    * Math.signum(before)));
        } else if (this.onGround()) {
            turn((float) (steer * Math.min(1, Math.abs(before) / 0.02) * Math.signum(before)));
        }
        Vec3 motion = this.getDeltaMovement();
        Vec3 ahead = Vec3.directionFromRotation(0, this.getYRot());
        double speed = forwardSpeed();
        Vec3 sideways = new Vec3(motion.x - ahead.x * speed, 0, motion.z - ahead.z * speed);
        double rise = motion.y;

        if (afloat) {
            // A spring toward the floating height, damped so it settles.
            rise = Math.clamp(rise * 0.6 + (surface - boat.draft - this.getY()) * 0.12, -0.3, 0.2);
            // Never faster than the top, but a boat already faster slows down to it gently.
            speed = Math.clamp(speed + pedal * push, -boat.reverseSpeed, Math.max(top, speed - push));
            if (pedal == 0) {
                speed *= 0.975;
            }
            sideways = sideways.scale(0.8);
        } else {
            rise -= 0.04;
            if (this.onGround()) {
                speed = Math.clamp(speed * 0.6 + pedal * 0.01, -0.025, 0.025);
                sideways = sideways.scale(0.5);
            }
        }
        this.setDeltaMovement(ahead.x * speed + sideways.x, rise, ahead.z * speed + sideways.z);
        moveWholeBoat();
    }

    /** Takes this tick's fuel while the throttle is held (creative drivers use none). False when dry. */
    private boolean burnFuel(BoatStats stats, BoatBuild build, int pedal) {
        int in = stats.level(build, this.fuel);
        if (pedal != 0 && in > 0
                && this.getFirstPassenger() instanceof ServerPlayer driver && !driver.hasInfiniteMaterials()) {
            this.burnt += stats.use(boat, build);
            int whole = (int) this.burnt;
            if (whole > 0) {
                this.burnt -= whole;
                setFuel(Math.max(0, in - whole));
            }
        }
        return stats.level(build, this.fuel) > 0;
    }

    // Using it.

    /** The number of rows of nine in the fitted hold. */
    public int holdRows() {
        return Math.min(6, Math.min(this.getBuild().hold(), boat.maxHold) * boat.rowsPerLevel);
    }

    /** A click on one of the boxes: the back third opens the hold, if there is one. */
    InteractionResult interactRow(int row, Player player, InteractionHand hand, Vec3 location) {
        if (row >= boat.rows() - Math.max(1, boat.rows() / 3) && holdRows() > 0 && !player.isSecondaryUseActive()
                && !player.isSpectator() && player.getVehicle() != this
                && !player.getItemInHand(hand).is(ModItems.FUEL_CAN.get())) {
            if (!this.level().isClientSide()) {
                openHold(player);
            }
            return InteractionResult.SUCCESS;
        }
        return this.interact(player, hand, location);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        ItemStack held = player.getItemInHand(hand);
        if (held.is(ModItems.FUEL_CAN.get()) && usesFuel() && !player.isSpectator()) {
            if (!this.level().isClientSide()) {
                int used = addFuel(FuelCanItem.amount(held));
                if (used > 0) {
                    if (!player.hasInfiniteMaterials()) {
                        player.setItemInHand(hand, FuelCanItem.after(held, used));
                    }
                    this.level().playSound(null, this.blockPosition(), SoundEvents.BUCKET_EMPTY, SoundSource.NEUTRAL,
                            0.7F, 1.1F);
                }
                player.sendOverlayMessage(
                        Component.translatable("car." + CarsMod.MODID + ".fuel", getFuelPercent()));
            }
            return InteractionResult.SUCCESS;
        }
        return super.interact(player, hand, location);
    }

    private void openHold(Player player) {
        int rows = holdRows();
        MenuType<ChestMenu> type = switch (rows) {
            case 1 -> MenuType.GENERIC_9x1;
            case 2 -> MenuType.GENERIC_9x2;
            case 3 -> MenuType.GENERIC_9x3;
            case 4 -> MenuType.GENERIC_9x4;
            case 5 -> MenuType.GENERIC_9x5;
            default -> MenuType.GENERIC_9x6;
        };
        player.openMenu(new SimpleMenuProvider((id, inventory, who) -> new ChestMenu(type, id, inventory, hold, rows),
                Component.translatable("car." + CarsMod.MODID + ".storage")));
    }

    public boolean holdEmpty() {
        return hold.isEmpty();
    }

    @Override
    protected boolean mayPickUp(Player player) {
        if (hold.isEmpty()) {
            return true;
        }
        if (!this.level().isClientSide()) {
            player.sendOverlayMessage(Component.translatable("car." + CarsMod.MODID + ".empty_storage"));
        }
        return false;
    }

    /** Plating makes each blow count for less. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return super.hurtServer(level, source, (float) (damage / BoatStatsLoader.current().toughness(getBuild())));
    }

    @Override
    protected Item getDropItem() {
        return ModItems.BOATS.get(boat).get();
    }

    /** The boat as an item, with its parts and fuel written on it. */
    @Override
    protected ItemStack asStack() {
        ItemStack stack = new ItemStack(getDropItem());
        stack.set(ModDataComponents.BOAT_BUILD.get(), this.getBuild().pack());
        stack.set(ModDataComponents.CAR_EXTRAS.get(), CarExtras.NEW.withFuel(this.fuel));
        stack.set(DataComponents.CUSTOM_NAME, this.getCustomName());
        return stack;
    }

    /** A boat broken by blows drops whole, parts and all. */
    @Override
    protected void destroy(ServerLevel level, DamageSource source) {
        this.kill(level);
        if (level.getGameRules().get(GameRules.ENTITY_DROPS)) {
            this.spawnAtLocation(level, asStack());
        }
    }

    /** Whatever removes the boat for good, the hold is emptied. */
    @Override
    public void remove(Entity.RemovalReason reason) {
        if (!this.level().isClientSide() && reason.shouldDestroy()) {
            Containers.dropContents(this.level(), this, hold);
        }
        super.remove(reason);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putInt("Build", this.getBuild().pack());
        output.putInt("Fuel", this.fuel);
        ContainerHelper.saveAllItems(output, hold.getItems(), false);
    }

    /** Boats saved before they had parts load as a stock boat with a full tank. */
    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        this.setBuild(BoatBuild.unpack(input.getIntOr("Build", BoatBuild.stock(boat).pack())));
        this.setFuel(input.getIntOr("Fuel", CarExtras.FULL));
        hold.clearContent();
        ContainerHelper.loadAllItems(input, hold.getItems());
        placeParts();
    }
}
