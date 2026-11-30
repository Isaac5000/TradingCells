package com.cosmocraft.trading_cells.feature.energy.adapters.minecraft;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidType;

/** Custom liquid travel: NeoForge does not fall back to water travel for crude oil. */
public final class OilFluidType extends FluidType {
    private static final float INPUT_ACCELERATION = 0.016F;
    private static final double HORIZONTAL_DRAG = 0.72;
    private static final double VERTICAL_DRAG = 0.8;

    public OilFluidType(Properties properties) {
        super(properties);
    }

    @Override
    public boolean move(LivingEntity entity, Vec3 input, double gravity) {
        boolean falling = entity.getDeltaMovement().y <= 0;
        double oldY = entity.getY();
        entity.moveRelative(INPUT_ACCELERATION, input);
        entity.move(MoverType.SELF, entity.getDeltaMovement());
        Vec3 velocity = entity.getDeltaMovement().multiply(HORIZONTAL_DRAG, VERTICAL_DRAG, HORIZONTAL_DRAG);
        entity.setDeltaMovement(entity.getFluidFallingAdjustedMovement(gravity, falling, velocity));

        // Same ledge escape criterion as vanilla water; collision checks stay authoritative.
        Vec3 motion = entity.getDeltaMovement();
        if (entity.horizontalCollision && entity.isFree(motion.x, motion.y + 0.6F - entity.getY() + oldY, motion.z)) {
            entity.setDeltaMovement(motion.x, 0.3F, motion.z);
        }
        return true;
    }
}
