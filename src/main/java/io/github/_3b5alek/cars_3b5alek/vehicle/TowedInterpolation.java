package io.github._3b5alek.cars_3b5alek.vehicle;

import java.util.function.BooleanSupplier;
import net.minecraft.core.PositionAndRotation;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.PositionPath;
import org.jspecify.annotations.Nullable;

/**
 * Smooths the movement the server tells of, except while something is towed: then it follows its truck by
 * itself on every game, and what the server says is only passed on.
 */
class TowedInterpolation implements InterpolationHandler {
    interface Heading {
        void told(float yRot);
    }

    private final InterpolationHandler usual;
    private final BooleanSupplier towed;
    private final Heading heading;

    TowedInterpolation(InterpolationHandler usual, BooleanSupplier towed, Heading heading) {
        this.usual = usual;
        this.towed = towed;
        this.heading = heading;
    }

    @Override
    public @Nullable PositionAndRotation target() {
        return this.usual.target();
    }

    @Override
    public boolean interpolateTo(@Nullable PositionPath position, float yRot, float xRot, boolean hasRotation) {
        if (this.towed.getAsBoolean()) {
            if (hasRotation) {
                this.heading.told(yRot);
            }
            return true;
        }
        return this.usual.interpolateTo(position, yRot, xRot, hasRotation);
    }

    @Override
    public void interpolate() {
        this.usual.interpolate();
    }

    @Override
    public void applyPredictedMovement(net.minecraft.world.phys.Vec3 delta) {
        this.usual.applyPredictedMovement(delta);
    }

    @Override
    public boolean hasActiveInterpolation() {
        return this.usual.hasActiveInterpolation();
    }

    @Override
    public void cancel() {
        this.usual.cancel();
    }
}
