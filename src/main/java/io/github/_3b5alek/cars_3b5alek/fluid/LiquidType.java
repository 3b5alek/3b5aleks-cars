package io.github._3b5alek.cars_3b5alek.fluid;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidType;

/**
 * A fluid you swim in like water. NeoForge leaves movement in a modded fluid to the fluid itself;
 * without this the player cannot move at all once inside. {@code drag} slows you: 1 is water, oil
 * is thicker.
 */
public class LiquidType extends FluidType {
    private final float drag;

    public LiquidType(Properties properties, float drag) {
        super(properties);
        this.drag = drag;
    }

    /** The same steps vanilla takes in water, with this fluid's drag. */
    @Override
    public boolean move(LivingEntity entity, Vec3 input, double gravity) {
        boolean falling = entity.getDeltaMovement().y <= 0.0;
        double oldY = entity.getY();
        float slowDown = (entity.isSprinting() ? 0.9F : 0.8F) * drag;
        entity.moveRelative(0.02F * drag, input);
        entity.move(MoverType.SELF, entity.getDeltaMovement());
        Vec3 movement = entity.getDeltaMovement();
        if (entity.horizontalCollision && entity.onClimbable()) {
            movement = new Vec3(movement.x, 0.2, movement.z);
        }
        movement = movement.multiply(slowDown, 0.8F, slowDown);
        entity.setDeltaMovement(entity.getFluidFallingAdjustedMovement(gravity, falling, movement));
        // Climb out at the edge, as in water.
        Vec3 now = entity.getDeltaMovement();
        if (entity.horizontalCollision && entity.isFree(now.x, now.y + 0.6 - entity.getY() + oldY, now.z)) {
            entity.setDeltaMovement(now.x, 0.3, now.z);
        }
        return true;
    }
}
