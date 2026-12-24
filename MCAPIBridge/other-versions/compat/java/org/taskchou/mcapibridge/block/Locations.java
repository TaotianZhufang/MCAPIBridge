package org.taskchou.mcapibridge.block;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import org.taskchou.mcapibridge.GameApi;

import java.util.*;

/** Overworld index, retaining the original screens / io_blocks NBT layout and IDs. */
public final class Locations extends SavedData {
    public record Point(double x, double y, double z, String dimension) {
        public BlockPos pos() { return new BlockPos((int)x, (int)y, (int)z); }
        public double distanceSquared(double px, double py, double pz) {
            double dx = x - px, dy = y - py, dz = z - pz;
            return dx * dx + dy * dy + dz * dz;
        }
    }

    private final boolean screens;
    private final Map<Integer, Set<Point>> points = new LinkedHashMap<>();

    // #if >=1.17
    private Locations(boolean screens) { this.screens = screens; }
    // #else
    private Locations(boolean screens) {
        super(screens ? "mcapibridge_screens" : "mcapibridge_io");
        this.screens = screens;
    }

    @Override public void load(CompoundTag tag) {
        points.clear();
        points.putAll(read(tag, screens).points);
        setDirty(false);
    }
    // #endif

    public static Locations get(MinecraftServer server, boolean screens) {
        String name = screens ? "mcapibridge_screens" : "mcapibridge_io";
        // #if >=1.16
        var storage = server.overworld().getDataStorage();
        // #else
        var storage = server.getLevel(net.minecraft.world.level.dimension.DimensionType.OVERWORLD).getDataStorage();
        // #endif
        // #if >=1.21.5
        var codec = CompoundTag.CODEC.xmap(tag -> read(tag, screens), data -> data.write(new CompoundTag()));
        // #if >=26.1
        var key = GameApi.id("mcapibridge:" + (screens ? "screens" : "io"));
        return storage.computeIfAbsent(new net.minecraft.world.level.saveddata.SavedDataType<>(
                key, () -> importLegacy(server, screens, name), codec, DataFixTypes.SAVED_DATA_COMMAND_STORAGE));
        // #else
        var key = name;
        return storage.computeIfAbsent(new net.minecraft.world.level.saveddata.SavedDataType<>(
                key, () -> new Locations(screens), codec, DataFixTypes.SAVED_DATA_COMMAND_STORAGE));
        // #endif
        // #else
        // #if >=1.20.5
        return storage.computeIfAbsent(new SavedData.Factory<>(() -> new Locations(screens),
                (tag, provider) -> read(tag, screens), DataFixTypes.SAVED_DATA_COMMAND_STORAGE), name);
        // #else
        // #if >=1.20.2
        return storage.computeIfAbsent(new SavedData.Factory<>(() -> new Locations(screens),
                tag -> read(tag, screens), DataFixTypes.SAVED_DATA_COMMAND_STORAGE), name);
        // #else
        // #if >=1.17
        return storage.computeIfAbsent(tag -> read(tag, screens), () -> new Locations(screens), name);
        // #else
        return storage.computeIfAbsent(() -> new Locations(screens), name);
        // #endif
        // #endif
        // #endif
        // #endif
    }

    // #if >=26.1
    // 26.x converts vanilla saved data but leaves our old, unnamespaced files
    // in the world root. Only the missing-data factory may import them. Even
    // an empty new index takes precedence after a player removes the last wall.
    private static Locations importLegacy(MinecraftServer server, boolean screens, String name) {
        var root = server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT);
        var directory = root.resolve("data");
        var file = directory.resolve(name + ".dat");
        var noLinks = java.nio.file.LinkOption.NOFOLLOW_LINKS;
        var modern = root.resolve("dimensions/minecraft/overworld/data/mcapibridge")
                .resolve(screens ? "screens.dat" : "io.dat");
        if (!java.nio.file.Files.isDirectory(directory, noLinks)
                || !java.nio.file.Files.isRegularFile(file, noLinks)
                || !java.nio.file.Files.notExists(modern, noLinks)) return new Locations(screens);
        try (var input = java.nio.file.Files.newInputStream(file, noLinks)) {
            var tag = net.minecraft.nbt.NbtIo.readCompressed(input, net.minecraft.nbt.NbtAccounter.create(64L << 20));
            var data = tag.getCompoundOrEmpty("data");
            if (!data.contains(screens ? "screens" : "io_blocks")) {
                throw new java.io.IOException("Missing MCAPIBridge index");
            }
            var result = read(data, screens);
            result.setDirty();
            org.slf4j.LoggerFactory.getLogger("MCAPIBridge").info(
                    "Imported {}.dat into the 26.x world index", name);
            return result;
        } catch (java.io.IOException | RuntimeException ex) {
            org.slf4j.LoggerFactory.getLogger("MCAPIBridge").warn(
                    "Could not import " + name + ".dat. The original file was left intact.", ex);
            return new Locations(screens);
        }
    }

    // #endif
    public Set<Point> entries(int id) { return points.getOrDefault(id, Collections.emptySet()); }

    public void add(int id, Point point) {
        if (points.computeIfAbsent(id, key -> new LinkedHashSet<>()).add(point)) setDirty();
    }

    public void remove(int id, Point point) {
        var set = points.get(id);
        if (set == null || !set.remove(point)) return;
        if (set.isEmpty()) points.remove(id);
        setDirty();
    }

    // #if <1.21.5
    @Override
    // #if >=1.20.5
    public CompoundTag save(CompoundTag tag, net.minecraft.core.HolderLookup.Provider provider) {
    // #else
    public CompoundTag save(CompoundTag tag) {
    // #endif
        return write(tag);
    }
    // #endif

    private CompoundTag write(CompoundTag tag) {
        ListTag groups = new ListTag();
        points.forEach((id, locations) -> {
            var group = new CompoundTag();
            group.putInt("id", id);
            ListTag list = new ListTag();
            for (Point p : locations) {
                var pos = new CompoundTag();
                if (screens) {
                    pos.putDouble("x", p.x); pos.putDouble("y", p.y); pos.putDouble("z", p.z);
                } else {
                    pos.putInt("x", (int)p.x); pos.putInt("y", (int)p.y); pos.putInt("z", (int)p.z);
                }
                pos.putString("dim", p.dimension);
                list.add(pos);
            }
            group.put("positions", list);
            groups.add(group);
        });
        tag.put(screens ? "screens" : "io_blocks", groups);
        return tag;
    }

    private static Locations read(CompoundTag tag, boolean screens) {
        var data = new Locations(screens);
        String key = screens ? "screens" : "io_blocks";
        // #if >=1.21.5
        var groups = tag.getListOrEmpty(key);
        // #else
        var groups = tag.getList(key, 10);
        // #endif
        for (var entry : groups) {
            if (!(entry instanceof CompoundTag group)) continue;
            // #if >=1.21.5
            int id = group.getIntOr("id", 0);
            var positions = group.getListOrEmpty("positions");
            // #else
            int id = group.getInt("id");
            var positions = group.getList("positions", 10);
            // #endif
            for (var value : positions) {
                if (!(value instanceof CompoundTag p)) continue;
                // #if >=1.21.5
                data.add(id, new Point(p.getDoubleOr("x", 0), p.getDoubleOr("y", 0), p.getDoubleOr("z", 0),
                        p.getStringOr("dim", "minecraft:overworld")));
                // #else
                data.add(id, new Point(p.getDouble("x"), p.getDouble("y"), p.getDouble("z"),
                        p.contains("dim") ? p.getString("dim") : "minecraft:overworld"));
                // #endif
            }
        }
        data.setDirty(false);
        return data;
    }
}
