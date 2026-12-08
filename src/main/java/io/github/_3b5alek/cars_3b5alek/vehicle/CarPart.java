package io.github._3b5alek.cars_3b5alek.vehicle;

import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;

/**
 * One solid box of a car (see CarFootprint). It is the same thing the Ender Dragon is made of:
 * never saved or sent on its own, and whatever is done to it is done to the car.
 */
public class CarPart extends PartEntity<CarEntity> {
    private final int index;

    CarPart(CarEntity car, int index) {
        super(car);
        this.index = index;
        this.blocksBuilding = true;
        this.refreshDimensions();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        // Called by Entity's constructor too, before this class has its fields.
        CarEntity car = this.getParent();
        if (car == null) {
            return super.getDimensions(pose);
        }
        return EntityDimensions.scalable((float) CarFootprint.side(car.getBuild().body()),
                (float) CarFootprint.height(car.getBuild(), this.index));
    }

    /** Counts as part of the car, so the driver cannot aim at or bump into their own. */
    @Override
    public Entity getRootVehicle() {
        return this.getParent().getRootVehicle();
    }

    @Override
    public boolean is(Entity other) {
        return this == other || this.getParent() == other;
    }

    @Override
    public boolean isPickable() {
        return this.getParent().isPickable();
    }

    @Override
    public boolean canBeCollidedWith(Entity other) {
        return !this.getParent().isRemoved();
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        return this.getParent().interactPart(CarFootprint.row(this.getParent().getBuild().body(), this.index),
                player, hand, location);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return !this.isInvulnerableToBase(source) && this.getParent().hurtServer(level, source, damage);
    }

    @Override
    public ItemStack getPickResult() {
        return this.getParent().getPickResult();
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }
}
