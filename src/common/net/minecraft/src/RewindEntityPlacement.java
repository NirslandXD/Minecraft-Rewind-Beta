package net.minecraft.src;

final class RewindEntityPlacement {
    private static final int[][] SHORE_OFFSETS = {
        {-1, 0}, {0, -1}, {1, 0}, {0, 1}, {-1, -1}, {1, -1}, {1, 1}, {-1, 1}
    };
    private static final int[] SHORE_HEIGHTS = {0, 1, -1};

    private RewindEntityPlacement() {
    }

    static void dismountBoat(Entity rider, Entity boat) {
        int boatX = MathHelper.floor_double(boat.posX);
        int boatZ = MathHelper.floor_double(boat.posZ);
        int surface = MathHelper.floor_double(boat.boundingBox.maxY);
        double clearance = rider.width * 0.5 + 0.01;
        for (int height : SHORE_HEIGHTS) {
            for (int[] offset : SHORE_OFFSETS) {
                double x = beside(boatX, offset[0], boat.boundingBox.minX, boat.boundingBox.maxX, clearance);
                double z = beside(boatZ, offset[1], boat.boundingBox.minZ, boat.boundingBox.maxZ, clearance);
                if (tryDismount(rider, boat, x, surface + height, z, true)) {
                    return;
                }
            }
        }

        if (tryDismount(rider, boat, boat.posX, boat.boundingBox.maxY + 0.01, boat.posZ, false)) {
            return;
        }

        // A low ceiling can prevent stepping up above the boat. Leave room for
        // swimming out beside it, using the same collision test as for a shore.
        for (int[] offset : SHORE_OFFSETS) {
            double x = beside(boatX, offset[0], boat.boundingBox.minX, boat.boundingBox.maxX, clearance);
            double z = beside(boatZ, offset[1], boat.boundingBox.minZ, boat.boundingBox.maxZ, clearance);
            if (tryDismount(rider, boat, x, boat.boundingBox.minY, z, false)) {
                return;
            }
        }
    }

    private static double beside(int block, int direction, double start, double end, double clearance) {
        double center = block + direction + 0.5;
        if (direction < 0) {
            return Math.min(center, start - clearance);
        }
        if (direction > 0) {
            return Math.max(center, end + clearance);
        }
        return center;
    }

    private static boolean tryDismount(Entity rider, Entity boat, double x, double feet, double z, boolean needsGround) {
        AxisAlignedBB bounds = rider.boundingBox.getOffsetBoundingBox(x - rider.posX,
                feet - rider.boundingBox.minY, z - rider.posZ);
        World world = rider.worldObj;
        if (bounds.minY < 0.0 || bounds.maxY > 128.0 || bounds.intersectsWith(boat.boundingBox)
                || !world.getCollidingBoundingBoxes(rider, bounds).isEmpty()
                || world.isMaterialInBB(bounds, Material.lava)) {
            return false;
        }
        if (needsGround && (world.isMaterialInBB(bounds, Material.water)
                || world.getCollidingBoundingBoxes(rider, bounds.getOffsetBoundingBox(0.0, -0.125, 0.0)).isEmpty())) {
            return false;
        }

        double locationY = feet + rider.posY - rider.boundingBox.minY - rider.yOffset;
        rider.setLocationAndAngles(x, locationY, z, rider.rotationYaw, rider.rotationPitch);
        rider.motionY = 0.0;
        rider.fallDistance = 0.0F;
        return true;
    }

    static boolean canReachSleeper(EntityLiving mob, PathPoint endpoint, EntityPlayer sleeper) {
        double centerOffset = MathHelper.floor_double(mob.width + 1.0F) * 0.5;
        Vec3D approach = Vec3D.createVector(endpoint.xCoord + centerOffset, endpoint.yCoord + 0.75,
                endpoint.zCoord + centerOffset);
        Vec3D bed = Vec3D.createVector(sleeper.posX, sleeper.posY, sleeper.posZ);
        return mob.worldObj.rayTraceBlocks(approach, bed) == null;
    }

    static void reelCatch(EntityItem fish, EntityPlayer angler) {
        double dx = angler.posX - fish.posX;
        double dz = angler.posZ - fish.posZ;
        double distance = Math.sqrt(dx * dx + dz * dz);
        double travelFraction = distance > 0.25 ? (distance - 0.25) / distance : 0.0;
        int ticks = 8 + (int)(2.0 * Math.sqrt(distance));
        // These are EntityItem's free-air drag and gravity. Aim the arc just
        // short of the angler's feet and let ordinary block collision resolve it.
        double drag = 0.98F;
        double gravity = 0.04F;
        double travel = (1.0 - Math.pow(drag, ticks)) / (1.0 - drag);
        double drop = gravity * (ticks - drag * travel) / (1.0 - drag);
        fish.motionX = dx * travelFraction / travel;
        fish.motionZ = dz * travelFraction / travel;
        fish.motionY = (angler.boundingBox.minY + 0.20 - fish.posY + drop) / travel;
    }
}
