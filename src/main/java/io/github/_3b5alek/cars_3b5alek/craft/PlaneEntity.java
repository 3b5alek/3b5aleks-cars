package io.github._3b5alek.cars_3b5alek.craft;

import io.github._3b5alek.cars_3b5alek.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A small propeller plane. W opens the throttle and S slows; past take-off speed, jump climbs,
 * sprint dives, and holding S sinks gently for a landing. Too slow in the air and it stalls and drops. A gentle landing is safe; hitting the
 * ground steeply, or flying into something, wrecks it. Speeds are blocks per tick.
 */
public class PlaneEntity extends CraftEntity {
    static final double TOP = 1.0;
    static final double TAKE_OFF = 0.45;
    /** Sinking faster than this when the wheels touch is a crash. */
    private static final double HARD_LANDING = 0.3;
    private static final double INTO_A_WALL = 0.4;
    private static final double GLIDE = 0.15;

    private static final Vec3[] SEATS = {new Vec3(0.25, 1.1, 0.8), new Vec3(-0.25, 1.1, 0.8)};

    public PlaneEntity(EntityType<? extends PlaneEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected Vec3[] seats() {
        return SEATS;
    }

    /** Rolls over road layers and slabs on the runway. */
    @Override
    public float maxUpStep() {
        return 0.6F;
    }

    @Override
    protected Item getDropItem() {
        return ModItems.PLANE.get();
    }

    @Override
    protected void drive(Input input) {
        Vec3 motion = this.getDeltaMovement();
        double speed = Math.max(0, forwardSpeed());
        double rise = motion.y;
        boolean grounded = this.onGround();
        boolean piloted = this.getFirstPassenger() != null;
        int steer = (input.right() ? 1 : 0) - (input.left() ? 1 : 0);

        boolean easing = piloted && input.backward() && !grounded && speed >= TAKE_OFF;
        if (piloted && input.forward()) {
            speed = Math.min(Math.max(speed, TOP), speed + 0.01);
        } else if (easing) {
            // Throttled back to come down: it never slows into a stall this way.
            speed = Math.max(TAKE_OFF, speed - 0.008);
        } else if (piloted && input.backward()) {
            speed = Math.max(0, speed - (grounded ? 0.025 : 0.008));
        } else {
            speed = Math.max(0, speed - (grounded ? 0.008 : 0.003));
        }

        if (this.isInWater()) {
            speed *= 0.85;
            rise = -0.05;
        } else if (grounded) {
            rise = speed >= TAKE_OFF && input.jump() ? 0.2 : -0.08;
            turn((float) (steer * 3 * Math.min(1, speed / 0.2)));
        } else if (speed >= TAKE_OFF) {
            double wanted = input.jump() ? 0.25 : input.sprint() ? -0.4 : easing ? -GLIDE : 0;
            if (this.getY() > this.level().getMaxY() + 64) {
                wanted = Math.min(wanted, 0);
            }
            rise += (wanted - rise) * 0.15;
            // Climbing costs speed, diving gives it back.
            speed = Math.clamp(speed - rise * 0.012, 0, TOP * 1.3);
            turn(steer * 2.5F);
        } else {
            // Stalled: the slower, the faster it drops. Falling picks speed up again.
            rise = Math.max(-0.9, rise - 0.04 * (1 - speed / TAKE_OFF) - 0.005);
            speed = Math.min(TOP, speed + Math.max(0, -rise) * 0.01);
            turn(steer * 1.5F);
        }

        Vec3 ahead = Vec3.directionFromRotation(0, this.getYRot());
        this.setDeltaMovement(ahead.x * speed, rise, ahead.z * speed);
        this.move(MoverType.SELF, this.getDeltaMovement());

        boolean landed = !grounded && this.onGround() && rise < -HARD_LANDING;
        boolean struck = !grounded && this.horizontalCollision && speed > INTO_A_WALL;
        if ((landed || struck) && !this.isInWater() && this.level() instanceof ServerLevel level) {
            this.ejectPassengers();
            this.destroy(level, this.damageSources().fall());
        }
    }

    private void turn(float degrees) {
        this.setYRot(this.getYRot() + degrees);
    }
}
