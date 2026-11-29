package net.minecraft.src;

import java.util.LinkedHashMap;
import java.util.Map;

final class RewindSlimePiston {
    private static final int[] DX = {0, 0, 0, 0, -1, 1};
    private static final int[] DY = {-1, 1, 0, 0, 0, 0};
    private static final int[] DZ = {0, 0, -1, 1, 0, 0};

    interface PushRule {
        boolean canMove(int id, World world, int x, int y, int z, boolean allowDestroy);
    }

    interface PistonTileFactory {
        TileEntity moving(int id, int metadata, int orientation, boolean extending, boolean renderHead);
    }

    private final World world;
    private final Position base;
    private final Position head;
    private final int facing;
    private final int direction;
    private final PushRule rule;
    private final boolean extending;
    private final Map<Position, State> moving = new LinkedHashMap<Position, State>();
    private final Map<Position, State> broken = new LinkedHashMap<Position, State>();

    private RewindSlimePiston(World world, Position base, int facing, boolean extending, PushRule rule) {
        this.world = world;
        this.base = base;
        this.head = base.offset(facing);
        this.facing = facing;
        this.direction = extending ? facing : facing ^ 1;
        this.rule = rule;
        this.extending = extending;
    }

    static RewindSlimePiston resolve(World world, int x, int y, int z, int facing, boolean extending, PushRule rule) {
        RewindSlimePiston plan = new RewindSlimePiston(world, new Position(x, y, z), facing, extending, rule);
        Position first = extending ? plan.head : plan.head.offset(facing);
        return plan.visit(first, true) ? plan : null;
    }

    private boolean visit(Position from, boolean inMotionPath) {
        if(base.equals(from) || from.y <= 0 || from.y >= 127) {
            return !inMotionPath;
        }
        if(!extending && head.equals(from)) {
            return true;
        }
        if(moving.containsKey(from) || broken.containsKey(from)) {
            return true;
        }

        int id = world.getBlockId(from.x, from.y, from.z);
        if(id == 0) {
            return true;
        }
        Block block = Block.blocksList[id];
        if(!rule.canMove(id, world, from.x, from.y, from.z, extending && inMotionPath)) {
            return !inMotionPath;
        }

        State state = new State(id, world.getBlockMetadata(from.x, from.y, from.z));
        if(block.getMobilityFlag() == 1) {
            broken.put(from, state);
            return true;
        }
        if(moving.size() == 12) {
            return false;
        }
        moving.put(from, state);
        if(!visit(from.offset(direction), true)) {
            return false;
        }

        if(id == Block.rewindSlimeBlock.blockID) {
            for(int side = 0; side < 6; ++side) {
                if(side != direction && !visit(from.offset(side), false)) {
                    return false;
                }
            }
        }
        return true;
    }

    void apply(boolean sticky, PistonTileFactory factory) {
        Map<Position, Integer> changed = new LinkedHashMap<Position, Integer>();
        for(Map.Entry<Position, State> entry : broken.entrySet()) {
            Position pos = entry.getKey();
            State state = entry.getValue();
            Block.blocksList[state.id].dropBlockAsItem(world, pos.x, pos.y, pos.z, state.metadata);
            clear(pos);
            changed.put(pos, state.id);
        }
        for(Map.Entry<Position, State> entry : moving.entrySet()) {
            clear(entry.getKey());
            changed.put(entry.getKey(), entry.getValue().id);
        }
        if(!extending) {
            clear(head);
            changed.put(head, Block.pistonExtension.blockID);
        }
        for(Map.Entry<Position, State> entry : moving.entrySet()) {
            Position destination = entry.getKey().offset(direction);
            placeMoving(destination, entry.getValue(), factory);
            changed.put(destination, Block.pistonMoving.blockID);
        }
        if(extending) {
            placeMoving(head, new State(Block.pistonExtension.blockID, facing | (sticky ? 8 : 0)), factory);
            changed.put(head, Block.pistonMoving.blockID);
        }
        for(Map.Entry<Position, Integer> entry : changed.entrySet()) {
            Position pos = entry.getKey();
            world.markBlockNeedsUpdate(pos.x, pos.y, pos.z);
            world.notifyBlocksOfNeighborChange(pos.x, pos.y, pos.z, entry.getValue());
        }
    }

    private void clear(Position pos) {
        world.setBlockAndMetadata(pos.x, pos.y, pos.z, 0, 0);
    }

    private void placeMoving(Position pos, State state, PistonTileFactory factory) {
        world.setBlockAndMetadata(pos.x, pos.y, pos.z, Block.pistonMoving.blockID, state.metadata);
        world.setBlockTileEntity(pos.x, pos.y, pos.z, factory.moving(state.id, state.metadata, facing, extending, false));
    }

    static void launch(Entity entity, int direction, boolean extending) {
        if(!extending) {
            direction ^= 1;
        }
        if(DX[direction] != 0) {
            entity.motionX = DX[direction];
        }
        if(DY[direction] != 0) {
            entity.motionY = DY[direction];
        }
        if(DZ[direction] != 0) {
            entity.motionZ = DZ[direction];
        }
    }

    private static final class Position {
        final int x;
        final int y;
        final int z;

        Position(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        Position offset(int side) {
            return new Position(x + DX[side], y + DY[side], z + DZ[side]);
        }

        @Override
        public boolean equals(Object object) {
            if(!(object instanceof Position)) {
                return false;
            }
            Position other = (Position)object;
            return x == other.x && y == other.y && z == other.z;
        }

        @Override
        public int hashCode() {
            return (31 * x + y) * 31 + z;
        }
    }

    private static final class State {
        final int id;
        final int metadata;

        State(int id, int metadata) {
            this.id = id;
            this.metadata = metadata;
        }
    }
}
