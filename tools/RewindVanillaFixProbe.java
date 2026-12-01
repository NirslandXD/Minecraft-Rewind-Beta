package net.minecraft.src;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Random;
import java.util.Set;

final class RewindVanillaFixProbe {
    private RewindVanillaFixProbe() {
    }

    static void run(World world) throws Exception {
        checkAnimalDrops(world);
        checkStairDrops(world);
        checkFenceCollision(world);
        checkDismount(world);
        checkFishing(world);
        checkWater(world);
        checkLava(world);
        checkSleep(world);
        System.out.println("Rewind vanilla gameplay fixes passed");
    }

    private static void checkAnimalDrops(World world) {
        EntitySlime slime = new EntitySlime(world);
        slime.setSlimeSize(4);
        slime.setPosition(8.5, 124.0, 8.5);
        int before = world.loadedEntityList.size();
        slime.attackEntityFrom(null, 30);
        require(slime.health < 0, "slime received overkill damage");
        slime.setEntityDead();
        require(world.loadedEntityList.size() == before + 4, "overkilled slime splits");
        for (int index = before; index < before + 4; index++) {
            EntitySlime child = (EntitySlime)world.loadedEntityList.get(index);
            NBTTagCompound data = new NBTTagCompound();
            child.writeEntityToNBT(data);
            require(data.getInteger("Size") == 1, "split creates size-two slimes");
        }
        slime.setEntityDead();
        require(world.loadedEntityList.size() == before + 4, "repeat slime removal cannot split again");

        EntityPig pig = new EntityPig(world);
        pig.setPosition(7.5, 124.0, 8.5);
        pig.setSaddled(true);
        before = world.loadedEntityList.size();
        pig.attackEntityFrom(null, 30);
        require(countDrops(world, before, Item.saddle.shiftedIndex) == 1, "saddled pig drops exactly one saddle");

        EntityPig unsaddled = new EntityPig(world);
        unsaddled.setPosition(6.5, 124.0, 8.5);
        before = world.loadedEntityList.size();
        unsaddled.attackEntityFrom(null, 30);
        require(countDrops(world, before, Item.saddle.shiftedIndex) == 0, "unsaddled pig drops no saddle");
    }

    private static void checkStairDrops(World world) {
        for (Block stair : new Block[]{Block.stairCompactCobblestone, Block.stairCompactPlanks}) {
            int before = world.loadedEntityList.size();
            stair.dropBlockAsItem(world, 8, 124, 8, 3);
            require(countDrops(world, before, stair.blockID) == 1, "stair block drops itself");
            EntityItem stack = (EntityItem)world.loadedEntityList.get(before);
            require(stack.item.getItemDamage() == 0, "stair item drops without its orientation");
        }
    }

    private static void checkFenceCollision(World world) {
        int x = 24;
        int y = 115;
        int z = 24;
        EntityPig mover = new EntityPig(world);
        world.setBlock(x, y, z, Block.fence.blockID);
        require(world.getCollidingBoundingBoxes(mover, testBox(x + 0.1, y + 0.5, z + 0.1)).isEmpty(),
                "isolated fence has clear corners");
        require(!world.getCollidingBoundingBoxes(mover, testBox(x + 0.5, y + 1.4, z + 0.5)).isEmpty(),
                "fence post keeps Beta collision height");
        AxisAlignedBB rail = testBox(x + 0.9, y + 0.8, z + 0.5);
        require(world.getCollidingBoundingBoxes(mover, rail).isEmpty(), "unconnected edge is empty");
        world.setBlock(x + 1, y, z, Block.fence.blockID);
        require(!world.getCollidingBoundingBoxes(mover, rail).isEmpty(), "adjacent fence creates the rail collision");
        require(world.getCollidingBoundingBoxes(mover, testBox(x + 0.9, y + 0.8, z + 0.9)).isEmpty(),
                "connecting a rail does not fill the corners");
    }

    private static AxisAlignedBB testBox(double x, double y, double z) {
        return AxisAlignedBB.getBoundingBoxFromPool(x, y, z, x + 0.04, y + 0.04, z + 0.04);
    }

    private static void checkDismount(World world) {
        EntityBoat boat = new EntityBoat(world, 24.5, 119.0, 24.5);
        ProbePlayer player = new ProbePlayer(world);
        world.setBlock(25, 118, 24, Block.stone.blockID);
        player.mountEntity(boat);
        boat.updateRiderPosition();
        player.mountEntity(boat);
        require(player.ridingEntity == null && boat.riddenByEntity == null, "boat interaction detaches both entities");
        require(player.boundingBox.minX > boat.boundingBox.maxX && player.posX < 26.0
                && Math.abs(player.boundingBox.minY - 119.0) < 0.001,
                "boat dismount chooses clear adjacent shore");

        world.setBlock(25, 118, 24, 0);
        player.mountEntity(boat);
        boat.updateRiderPosition();
        player.mountEntity(null);
        require(player.ridingEntity == null && player.boundingBox.minY >= boat.boundingBox.maxY,
                "open-water dismount starts above the boat");
    }

    private static void checkSleep(World world) throws Exception {
        for (Method method : SpawnerAnimals.class.getDeclaredMethods()) {
            require(!method.getName().equals("performSleepSpawning"), "sleep-only spawning is absent");
        }
        ProbePlayer sleeper = new ProbePlayer(world);
        world.setWorldTime(18000L);
        world.tick();
        world.setBlockAndMetadata(8, 121, 8, 26, 8);
        sleeper.setPosition(8.5, 121.0, 8.5);
        world.playerEntities.add(sleeper);
        Method sleep;
        try {
            sleep = EntityPlayer.class.getMethod("sleepInBedAt", int.class, int.class, int.class);
        } catch (NoSuchMethodException serverMappings) {
            sleep = EntityPlayer.class.getMethod("goToSleep", int.class, int.class, int.class);
        }
        Object result = sleep.invoke(sleeper, 8, 121, 8);
        require(sleeper.sleeping, "bed remains usable at night: " + result);
        Field timer = EntityPlayer.class.getDeclaredField("sleepTimer");
        timer.setAccessible(true);
        timer.setInt(sleeper, 100);
        world.tick();
        require(!sleeper.sleeping && world.getWorldTime() == 24001L,
                "fully sleeping players wake at dawn");
        world.playerEntities.remove(sleeper);
    }

    private static void checkFishing(World world) throws Exception {
        ProbePlayer angler = new ProbePlayer(world);
        angler.setLocationAndAngles(36.5, 121.0, 10.5, 0.0F, 0.0F);
        world.getChunkFromBlockCoords(20, 10);
        EntityFish hook = new EntityFish(world, angler);
        hook.setPosition(20.5, 121.0, 10.5);
        Field catchable = EntityFish.class.getDeclaredField("ticksCatchable");
        catchable.setAccessible(true);
        catchable.setInt(hook, 3);

        int before = world.loadedEntityList.size();
        require(hook.catchFish() == 1 && countDrops(world, before, Item.fishRaw.shiftedIndex) == 1,
                "reeling a bite creates one fish and keeps the rod wear code");
        EntityItem fish = (EntityItem)world.loadedEntityList.get(before);
        for (int tick = 0; tick < 16; tick++) {
            fish.onUpdate();
        }
        require(Math.abs(fish.posX - (angler.posX - 0.25)) < 0.04
                && Math.abs(fish.posY - (angler.boundingBox.minY + 0.2)) < 0.04,
                "caught fish approaches angler's feet without flying past");
    }

    private static void checkWater(World world) {
        int x = 24;
        int y = 110;
        int z = 24;
        world.setBlockAndMetadata(x, y - 1, z, Block.waterStill.blockID, 0);
        world.setBlockAndMetadata(x - 1, y, z, Block.waterStill.blockID, 0);
        world.setBlockAndMetadata(x + 1, y, z, Block.waterStill.blockID, 0);
        world.setBlockAndMetadata(x, y, z, Block.waterMoving.blockID, 1);
        Block.waterMoving.updateTick(world, x, y, z, world.rand);
        require(world.getBlockMetadata(x, y, z) == 0, "two adjacent sources replenish water above a water source");

        int flowerX = 40;
        world.setBlock(flowerX, y - 2, z, Block.grass.blockID);
        world.setBlock(flowerX, y - 1, z, Block.plantYellow.blockID);
        world.setBlockAndMetadata(flowerX, y, z, Block.waterMoving.blockID, 0);
        int before = world.loadedEntityList.size();
        Block.waterMoving.updateTick(world, flowerX, y, z, world.rand);
        require(world.getBlockMaterial(flowerX, y - 1, z) == Material.water, "water flows down through the flower");
        require(countDrops(world, before, Block.plantYellow.blockID) == 1, "falling water drops the displaced flower once");
    }

    private static void checkLava(World world) throws Exception {
        int x = 40;
        int y = 117;
        int z = 24;
        for (int chunkX = 2; chunkX <= 3; chunkX++) {
            for (int chunkZ = 1; chunkZ <= 2; chunkZ++) {
                world.getChunkFromChunkCoords(chunkX, chunkZ);
            }
        }
        for (int offset = -1; offset <= 2; offset++) {
            world.setBlock(x + offset, y - 1, z, Block.stone.blockID);
            world.setBlock(x + offset, y, z - 1, Block.stone.blockID);
            world.setBlock(x + offset, y, z + 1, Block.stone.blockID);
        }
        world.setBlock(x - 1, y, z, Block.stone.blockID);
        world.setBlock(x + 2, y, z, Block.stone.blockID);
        world.setBlockAndMetadata(x + 1, y, z, Block.lavaMoving.blockID, 4);
        world.setBlockAndMetadata(x, y, z, Block.lavaMoving.blockID, 2);
        NextTickListEntry pending = new NextTickListEntry(x, y, z, Block.lavaMoving.blockID);
        // updateTick is normally called after the scheduler removes its active entry.
        Set<?> unique = scheduled(world, "scheduledTickSet");
        unique.remove(pending);
        scheduled(world, "scheduledTickTreeSet").removeIf(pending::equals);
        Random delayLava = new Random(0L);
        Block.lavaMoving.updateTick(world, x, y, z, delayLava);
        require(world.getBlockMetadata(x, y, z) == 2, "lava still uses its random slow recession");
        require(unique.contains(pending), "delayed lava schedules a follow-up tick");
        world.rand.setSeed(173L);
        for (int tick = 0; tick < 20; tick++) {
            world.TickUpdates(true);
        }
        require(world.getBlockId(x, y, z) == 0 && world.getBlockId(x + 1, y, z) == 0, "unsupported lava drains");

        int orphan = 46;
        world.setBlockAndMetadata(orphan, y, z, Block.lavaMoving.blockID, 2);
        Block.lavaMoving.updateTick(world, orphan, y, z, world.rand);
        require(world.getBlockId(orphan, y, z) == 0 && world.getBlockId(orphan, y - 1, z) == 0,
                "removing the final unsupported lava does not spawn more flow below");
    }

    private static Set<?> scheduled(World world, String name) throws ReflectiveOperationException {
        Field field = World.class.getDeclaredField(name);
        field.setAccessible(true);
        return (Set<?>)field.get(world);
    }

    private static int countDrops(World world, int from, int id) {
        int total = 0;
        for (int index = from; index < world.loadedEntityList.size(); index++) {
            Object entity = world.loadedEntityList.get(index);
            if (entity instanceof EntityItem && ((EntityItem)entity).item.itemID == id) {
                total += ((EntityItem)entity).item.stackSize;
            }
        }
        return total;
    }

    private static void require(boolean condition, String description) {
        if (!condition) {
            throw new AssertionError(description);
        }
    }

    private static final class ProbePlayer extends EntityPlayer {
        ProbePlayer(World world) {
            super(world);
        }

        public void func_6420_o() {
        }
    }
}
