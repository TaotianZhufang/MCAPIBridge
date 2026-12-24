package org.taskchou.mcapibridge;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.server.commands.data.EntityDataAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
// #if >=1.16
import net.minecraft.world.level.block.state.BlockBehaviour;
// #else
import net.minecraft.world.level.block.Block;
// #endif
import net.minecraft.world.item.Item;
// #if >=1.21.2
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
// #endif
// #if >=1.21.11
import net.minecraft.resources.Identifier;
// #else
import net.minecraft.resources.ResourceLocation;
// #endif

/** Mojang mapping and serialization differences are kept out of the command handlers. */
public final class GameApi {
    private GameApi() {}

    // #if >=1.21.11
    public static Identifier id(String name) { return Identifier.parse(name); }
    // #else
    // #if >=1.21
    public static ResourceLocation id(String name) { return ResourceLocation.parse(name); }
    // #else
    public static ResourceLocation id(String name) {
        var key = ResourceLocation.tryParse(name);
        if (key == null) throw new IllegalArgumentException("Invalid resource identifier");
        return key;
    }
    // #endif
    // #endif

    public static String dimension(Level level) {
        // #if >=1.21.11
        return level.dimension().identifier().toString();
        // #else
        // #if >=1.16
        return level.dimension().location().toString();
        // #else
        return net.minecraft.world.level.dimension.DimensionType.getName(level.dimension.getType()).toString();
        // #endif
        // #endif
    }

    // #if >=1.16
    public static BlockBehaviour.Properties blockProperties(String path) {
        // #if >=1.20
        var properties = BlockBehaviour.Properties.of().strength(1.0f);
        // #else
        var properties = BlockBehaviour.Properties.of(net.minecraft.world.level.material.Material.METAL).strength(1.0f);
        // #endif
        // #if >=1.21.2
        properties.setId(ResourceKey.create(Registries.BLOCK, id("mcapibridge:" + path)));
        // #endif
        if (path.equals("screen")) properties.lightLevel(s -> 15);
        return properties;
    }
    // #else
    public static Block.Properties blockProperties(String path) {
        return Block.Properties.of(net.minecraft.world.level.material.Material.METAL).strength(1.0f, 1.0f);
    }
    // #endif

    public static Item.Properties itemProperties(String path) {
        var properties = new Item.Properties();
        // #if <1.19.3
        properties.tab(path.equals("screen") ? net.minecraft.world.item.CreativeModeTab.TAB_DECORATIONS
                : net.minecraft.world.item.CreativeModeTab.TAB_REDSTONE);
        // #endif
        // #if >=1.21.2
        properties.setId(ResourceKey.create(Registries.ITEM, id("mcapibridge:" + path)));
        // #endif
        return properties;
    }

    static void effect(ServerPlayer player, String key, int ticks, int level) {
        BuiltInRegistries.MOB_EFFECT.getOptional(id(key)).ifPresent(effect -> {
            // #if >=1.20.5
            player.addEffect(new MobEffectInstance(BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect), ticks, level));
            // #else
            player.addEffect(new MobEffectInstance(effect, ticks, level));
            // #endif
        });
    }

    static Entity create(EntityType<?> type, ServerLevel level) {
        // #if >=1.21.2
        return type.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        // #else
        return type.create(level);
        // #endif
    }

    static CompoundTag parseTag(String snbt) throws CommandSyntaxException {
        // #if >=1.21.5
        return TagParser.parseCompoundFully(snbt);
        // #else
        return TagParser.parseTag(snbt);
        // #endif
    }

    static void mergeEntity(Entity entity, String snbt) throws CommandSyntaxException {
        var accessor = new EntityDataAccessor(entity);
        var tag = accessor.getData().merge(parseTag(snbt));
        if (!(entity instanceof ServerPlayer)) {
            accessor.setData(tag);
            return;
        }
        // Vanilla's /data command disallows players. The local bridge has always supported
        // direct player NBT edits. Preserve identity, even when the patch contains UUID.
        var uuid = entity.getUUID();
        try {
            // #if >=1.21.6
            entity.load(net.minecraft.world.level.storage.TagValueInput.create(
                    net.minecraft.util.ProblemReporter.DISCARDING, entity.registryAccess(), tag));
            // #else
            entity.load(tag);
            // #endif
        } finally {
            entity.setUUID(uuid);
        }
    }

    static void writeSign(net.minecraft.world.level.block.entity.SignBlockEntity sign,
                          org.taskchou.mcapibridge.protocol.Request r) {
        // #if >=26.3
        var lines = java.util.stream.IntStream.range(3, 7)
                .<Component>mapToObj(i -> Component.literal(r.text(i))).toList();
        sign.setText(new net.minecraft.world.level.block.entity.SignText(lines, lines,
                net.minecraft.world.item.DyeColor.BLACK, true), net.minecraft.world.level.block.entity.SignTextSlot.FRONT);
        // #else
        // #if >=1.20
        var text = sign.getFrontText().setHasGlowingText(true);
        for (int i = 0; i < 4; i++) text = text.setMessage(i, Component.literal(r.text(i + 3)));
        sign.setText(text, true);
        // #else
        for (int i = 0; i < 4; i++) sign.setMessage(i, Component.literal(r.text(i + 3)));
        // #if >=1.17
        sign.setHasGlowingText(true);
        // #endif
        // #endif
        // #endif
    }

    public static void message(ServerPlayer player, Component message, boolean overlay) {
        // #if >=1.21.11
        player.sendSystemMessage(message, overlay);
        // #else
        player.displayClientMessage(message, overlay);
        // #endif
    }
}
