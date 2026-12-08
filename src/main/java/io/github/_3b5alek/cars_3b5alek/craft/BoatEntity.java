package io.github._3b5alek.cars_3b5alek.craft;

import io.github._3b5alek.cars_3b5alek.CarsMod;
import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * A boat of any {@link BoatType}. It floats with its hull a little under the surface, picks up speed
 * slowly, slides in turns, only steers while moving, and barely moves on land.
 */
public class BoatEntity extends CraftEntity {
    private final BoatType boat;
    /** The hold. Only as many rows as the boat has are ever shown. */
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
    }

    public BoatType boat() {
        return boat;
    }

    @Override
    protected Vec3[] seats() {
        return boat.seats();
    }

    @Override
    protected Item getDropItem() {
        return ModItems.BOATS.get(boat).get();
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

    /** Using the back half opens the hold; the front half is for getting in. */
    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        Vec3 ahead = Vec3.directionFromRotation(0, this.getYRot());
        if (boat.rows > 0 && !player.isSecondaryUseActive() && !player.isSpectator() && player.getVehicle() != this
                && location.x * ahead.x + location.z * ahead.z < -boat.boxWidth / 6) {
            if (!this.level().isClientSide()) {
                openHold(player);
            }
            return InteractionResult.SUCCESS;
        }
        return super.interact(player, hand, location);
    }

    private void openHold(Player player) {
        int rows = boat.rows;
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
        ContainerHelper.saveAllItems(output, hold.getItems(), false);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        hold.clearContent();
        ContainerHelper.loadAllItems(input, hold.getItems());
    }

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
        int pedal = (input.forward() ? 1 : 0) - (input.backward() ? 1 : 0);
        int steer = (input.right() ? 1 : 0) - (input.left() ? 1 : 0);
        // The hull turns first and the boat's movement follows late, which is the slide.
        double before = forwardSpeed();
        if (afloat) {
            turn((float) (steer * boat.turn * Math.min(1, Math.abs(before) / 0.25) * Math.signum(before)));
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
            speed = Math.clamp(speed + pedal * boat.push, -boat.reverseSpeed, boat.topSpeed);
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
        this.move(MoverType.SELF, this.getDeltaMovement());
    }

    private void turn(float degrees) {
        this.setYRot(this.getYRot() + degrees);
    }
}
