package io.github._3b5alek.cars_3b5alek.craft;

import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;

/**
 * A speedboat. It floats with its hull a little under the surface, picks up speed slowly, slides
 * in turns, only steers while moving, and barely moves on land. Speeds are blocks per tick.
 */
public class BoatEntity extends CraftEntity {
    static final double DRAFT = 0.35;
    static final double TOP = 0.6;
    private static final double REVERSE = 0.15;
    private static final double PUSH = 0.012;

    private static final Vec3[] SEATS = {new Vec3(0.44, 0.55, -0.25), new Vec3(-0.44, 0.55, -0.25),
            new Vec3(0.35, 0.65, -1.45), new Vec3(-0.35, 0.65, -1.45)};

    public BoatEntity(EntityType<? extends BoatEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected Vec3[] seats() {
        return SEATS;
    }

    @Override
    protected Item getDropItem() {
        return ModItems.SPEEDBOAT.get();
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
        boolean afloat = !Double.isNaN(surface) && this.getY() < surface - DRAFT + 0.4;
        int pedal = (input.forward() ? 1 : 0) - (input.backward() ? 1 : 0);
        int steer = (input.right() ? 1 : 0) - (input.left() ? 1 : 0);
        // The hull turns first and the boat's movement follows late, which is the slide.
        double before = forwardSpeed();
        if (afloat) {
            turn((float) (steer * 3.2 * Math.min(1, Math.abs(before) / 0.25) * Math.signum(before)));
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
            rise = Math.clamp(rise * 0.6 + (surface - DRAFT - this.getY()) * 0.12, -0.3, 0.2);
            speed = Math.clamp(speed + pedal * PUSH, -REVERSE, TOP);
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
