package io.github._3b5alek.cars_3b5alek.craft;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.VehicleEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * What boats share: seats, getting in and out, and being moved by the server from
 * the driver's keys, as cars are.
 */
public abstract class CraftEntity extends VehicleEntity {
    protected CraftEntity(EntityType<? extends CraftEntity> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
    }

    /** Where each seat is, in blocks from the middle: x to the left, y up, z toward the nose. */
    protected abstract Vec3[] seats();

    /** One tick of movement, on the server. */
    protected abstract void drive(Input input);

    @Override
    public void tick() {
        if (this.getHurtTime() > 0) {
            this.setHurtTime(this.getHurtTime() - 1);
        }
        if (this.getDamage() > 0) {
            this.setDamage(Math.max(0, this.getDamage() - 0.5F));
        }
        super.tick();
        if (this.isLocalInstanceAuthoritative()) {
            drive(this.getFirstPassenger() instanceof ServerPlayer driver ? driver.getLastClientInput() : Input.EMPTY);
        }
        this.applyEffectsFromBlocks();
        this.getPassengers().forEach(Entity::resetFallDistance);
    }

    @Override
    protected InterpolationHandler createInterpolationHandler() {
        return LinearInterpolationHandler.create(this, 3);
    }

    /** The forward part of the movement (negative is backwards). */
    protected double forwardSpeed() {
        Vec3 ahead = Vec3.directionFromRotation(0, this.getYRot());
        Vec3 motion = this.getDeltaMovement();
        return motion.x * ahead.x + motion.z * ahead.z;
    }

    /** The thing as an item, with whatever it carries written on it. */
    protected ItemStack asStack() {
        return new ItemStack(this.getDropItem());
    }

    /** Whether it can go into the inventory as it is. */
    protected boolean mayPickUp(Player player) {
        return true;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        if (player.isSpectator()) {
            return InteractionResult.PASS;
        }
        if (player.isSecondaryUseActive()) {
            if (!player.getItemInHand(hand).isEmpty() || this.isVehicle()) {
                return InteractionResult.PASS;
            }
            if (!mayPickUp(player)) {
                return InteractionResult.SUCCESS;
            }
            if (this.level() instanceof ServerLevel) {
                ItemStack item = asStack();
                if (!player.getInventory().add(item)) {
                    return InteractionResult.FAIL;
                }
                this.discard();
            }
            return InteractionResult.SUCCESS;
        }
        if (!this.level().isClientSide()) {
            return player.startRiding(this) ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return this.getPassengers().size() < seats().length;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        int seat = Math.clamp(this.getPassengers().indexOf(passenger), 0, seats().length - 1);
        return seats()[seat].yRot(-this.getYRot() * Mth.DEG_TO_RAD);
    }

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
    public boolean isPickable() {
        return !this.isRemoved();
    }

    @Override
    public boolean canBeCollidedWith(Entity other) {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public ItemStack getPickResult() {
        return asStack();
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }
}
