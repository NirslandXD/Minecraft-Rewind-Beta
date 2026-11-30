package net.minecraft.src;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Preserves block-entity data that this game cannot attach to a chunk. */
final class RewindChunkTiles {
    private static final String RECOVERY_TAG = "RewindUnloadedTileEntities";
    private static final Logger LOGGER = Logger.getLogger("Minecraft");

    private RewindChunkTiles() {
    }

    static void load(Chunk chunk, World world, NBTTagCompound level) {
        NBTBase savedRecovery = level.rewindGetTag(RECOVERY_TAG);
        if (savedRecovery instanceof NBTTagList) {
            NBTTagList savedEntries = (NBTTagList)savedRecovery;
            for (int i = 0; i < savedEntries.tagCount(); ++i) {
                NBTBase entry = savedEntries.tagAt(i);
                if (entry instanceof NBTTagCompound && ((NBTTagCompound)entry).hasKey("Data")) {
                    addEntry(chunk, entry);
                } else {
                    quarantine(chunk, world, entry, "invalid recovery entry", null);
                }
            }
        } else if (savedRecovery != null) {
            quarantine(chunk, world, savedRecovery, "invalid recovery list", null);
        }

        NBTBase raw = level.rewindGetTag("TileEntities");
        if (raw == null) {
            return;
        }
        if (!(raw instanceof NBTTagList)) {
            quarantine(chunk, world, raw, "invalid tile list", null);
            return;
        }

        NBTTagList entries = (NBTTagList)raw;
        for (int i = 0; i < entries.tagCount(); ++i) {
            NBTBase entry = entries.tagAt(i);
            if (!(entry instanceof NBTTagCompound)) {
                quarantine(chunk, world, entry, "invalid tile entry", null);
                continue;
            }
            NBTTagCompound tag = (NBTTagCompound)entry;
            try {
                attach(chunk, tag);
            } catch (RuntimeException failure) {
                quarantine(chunk, world, tag, failure.toString(), failure);
            }
        }
    }

    static Chunk loadTerrain(World world, NBTTagCompound root, int x, int z) throws IOException {
        if (!root.hasKey("Level")) {
            throw new IOException("missing level data");
        }
        NBTTagCompound level = root.getCompoundTag("Level");
        if (!level.hasKey("Blocks") || level.getByteArray("Blocks").length != 32768) {
            throw new IOException("missing or malformed block data");
        }
        if (level.getInteger("xPos") != x || level.getInteger("zPos") != z) {
            LOGGER.warning("Relocating chunk data to " + x + ", " + z + " in " + world.getWorldInfo().getWorldName());
            level.setInteger("xPos", x);
            level.setInteger("zPos", z);
        }
        return ChunkLoader.loadChunkIntoWorldFromCompound(world, level);
    }

    static void unreadable(World world, int x, int z, Exception failure) {
        LOGGER.log(Level.WARNING, "Kept unreadable chunk " + x + ", " + z + " on disk in world "
                + world.getWorldInfo().getWorldName() + ". Temporary regenerated terrain will not be saved at this location.", failure);
    }

    private static void attach(Chunk chunk, NBTTagCompound tag) {
        if (!tag.hasKey("x") || !tag.hasKey("y") || !tag.hasKey("z")) {
            throw new IllegalArgumentException("missing tile coordinates");
        }
        int x = tag.getInteger("x");
        int y = tag.getInteger("y");
        int z = tag.getInteger("z");
        if ((x >> 4) != chunk.xPosition || (z >> 4) != chunk.zPosition || y < 0 || y >= 128) {
            throw new IllegalArgumentException("tile is outside its chunk");
        }
        if (!Block.isBlockContainer[chunk.getBlockID(x & 15, y, z & 15)]) {
            throw new IllegalArgumentException("tile has no matching container block");
        }
        if (chunk.chunkTileEntityMap.containsKey(new ChunkPosition(x & 15, y, z & 15))) {
            throw new IllegalArgumentException("tile position is already occupied");
        }
        TileEntity tile = TileEntity.createAndLoadEntity(tag);
        if (tile == null) {
            throw new IllegalArgumentException("unknown or unconstructable tile type");
        }
        chunk.addTileEntity(tile);
    }

    private static void quarantine(Chunk chunk, World world, NBTBase raw, String reason, Throwable failure) {
        NBTTagCompound entry = new NBTTagCompound();
        entry.setTag("Data", raw);
        addEntry(chunk, entry);
        String details = "unknown type and coordinates";
        if (raw instanceof NBTTagCompound) {
            NBTTagCompound tag = (NBTTagCompound)raw;
            details = displayTag(tag, "id") + " at " + displayTag(tag, "x") + ", "
                    + displayTag(tag, "y") + ", " + displayTag(tag, "z");
        }
        LOGGER.log(Level.WARNING, "Preserved invalid block entity in world " + world.getWorldInfo().getWorldName()
                + ", chunk " + chunk.xPosition + ", " + chunk.zPosition + " (" + details + "): " + reason, failure);
    }

    private static String displayTag(NBTTagCompound tag, String key) {
        try {
            if (tag.hasKey(key)) {
                return "id".equals(key) ? tag.getString(key) : Integer.toString(tag.getInteger(key));
            }
        } catch (ClassCastException invalidType) {
            return "<invalid>";
        }
        return "<missing>";
    }

    private static void addEntry(Chunk chunk, NBTBase entry) {
        if (chunk.rewindUnloadedTileEntities == null) {
            chunk.rewindUnloadedTileEntities = new NBTTagList();
        }
        chunk.rewindUnloadedTileEntities.setTag(entry);
    }

    static void store(Chunk chunk, NBTTagCompound level) {
        if (chunk.rewindUnloadedTileEntities != null) {
            level.setTag(RECOVERY_TAG, chunk.rewindUnloadedTileEntities);
        }
    }
}
