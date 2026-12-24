package org.taskchou.mcapibridge;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.*;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.GlobalPos;
import org.taskchou.mcapibridge.block.IOBlock;
import org.taskchou.mcapibridge.block.IOBlockEntity;
import org.taskchou.mcapibridge.block.ScreenBlock;
import org.taskchou.mcapibridge.block.ScreenBlockEntity;
import org.taskchou.mcapibridge.item.IOBlockItem;
import org.taskchou.mcapibridge.item.ScreenBlockItem;

public class Mcapibridge implements ModInitializer {

    public static final Identifier CLICK_PACKET_ID = new Identifier("mcapibridge", "click_event");
    public static final Identifier AUDIO_PACKET_ID = new Identifier("mcapibridge", "audio");
    public static final Identifier SCREEN_FRAME_ID = new Identifier("mcapibridge", "screen_frame");

    public static final Identifier SCREEN_OPEN_CONFIG_ID = new Identifier("mcapibridge", "open_config");
    public static final Identifier SCREEN_SET_ID_ID = new Identifier("mcapibridge", "set_id");

    public static final Identifier IO_OPEN_CONFIG_ID = new Identifier("mcapibridge", "open_io_config");
    public static final Identifier IO_SET_CONFIG_ID = new Identifier("mcapibridge", "set_io_config");

    public static final Block IO_BLOCK = new IOBlock(FabricBlockSettings.create().strength(1.0f));
    public static BlockEntityType<IOBlockEntity> IO_BLOCK_ENTITY;
    public static final Block SCREEN_BLOCK = new ScreenBlock(FabricBlockSettings.create().strength(1.0f).luminance(15));
    public static BlockEntityType<ScreenBlockEntity> SCREEN_BLOCK_ENTITY;
    private static net.minecraft.network.packet.Packet<?> createAudioPacket(
            String action, String id, int sampleRate, byte[] data) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(action);
        buf.writeString(id);
        buf.writeInt(sampleRate);
        buf.writeInt(data.length);
        buf.writeBytes(data);
        return ServerPlayNetworking.createS2CPacket(AUDIO_PACKET_ID, buf);
    }

    public static void broadcastEvent(String text) { LegacyBridge.event(text); }

    @Override
    public void onInitialize() {

        Registry.register(Registries.BLOCK, new Identifier("mcapibridge", "screen"), SCREEN_BLOCK);
        Item screenItem = Registry.register(Registries.ITEM, new Identifier("mcapibridge", "screen"), new ScreenBlockItem(SCREEN_BLOCK, new Item.Settings()));

        Registry.register(Registries.BLOCK, new Identifier("mcapibridge", "io"), IO_BLOCK);
        Item ioItem = Registry.register(Registries.ITEM, new Identifier("mcapibridge", "io"), new IOBlockItem(IO_BLOCK, new Item.Settings()));

        SCREEN_BLOCK_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE,
                new Identifier("mcapibridge", "screen_block_entity"),
                FabricBlockEntityTypeBuilder.create(ScreenBlockEntity::new, SCREEN_BLOCK).build()
        );
        IO_BLOCK_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE,
                new Identifier("mcapibridge", "io_block_entity"),
                FabricBlockEntityTypeBuilder.create(IOBlockEntity::new, IO_BLOCK).build()
        );

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.FUNCTIONAL).register(content -> content.add(screenItem));
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.REDSTONE).register(content -> content.add(ioItem));

        ServerPlayNetworking.registerGlobalReceiver(CLICK_PACKET_ID, (server, player, handler, buf, responseSender) -> {
            int action = buf.readInt();
            server.execute(() -> LegacyBridge.click(player, action));
        });
        ServerPlayNetworking.registerGlobalReceiver(SCREEN_SET_ID_ID, (server, player, handler, buf, responseSender) -> {
            BlockPos pos = buf.readBlockPos();
            int id = buf.readInt();
            server.execute(() -> LegacyBridge.configure(player, pos, id, true, false));
        });
        ServerPlayNetworking.registerGlobalReceiver(IO_SET_CONFIG_ID, (server, player, handler, buf, responseSender) -> {
            BlockPos pos = buf.readBlockPos();
            int id = buf.readInt();
            boolean mode = buf.readBoolean();
            server.execute(() -> LegacyBridge.configure(player, pos, id, false, mode));
        });
        LegacyBridge.register();
    }

    static Identifier identifier(String key) { return new Identifier(key); }

    static Entity create(EntityType<?> type, ServerWorld world) {
        return type.create(world);
    }

    static void health(ServerPlayerEntity p, float value) {
        var maximum = p.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        if (maximum != null && value > p.getMaxHealth()) maximum.setBaseValue(value);
        p.setHealth(value);
    }

    static void effect(ServerPlayerEntity p, Identifier id, int duration, int amplifier) {
        Registries.STATUS_EFFECT.getEntry(RegistryKey.of(RegistryKeys.STATUS_EFFECT, id))
                .ifPresent(entry -> p.addStatusEffect(new StatusEffectInstance(entry.value(), duration, amplifier)));
    }

    static void teleport(ServerPlayerEntity p, double x, double y, double z) {
        p.teleport(p.getServerWorld(), x, y, z, p.getYaw(), p.getPitch());
    }

    static ServerWorld ioWorld(MinecraftServer server, GlobalPos location) {
        return server.getWorld(location.getDimension());
    }

    static BlockPos ioPos(GlobalPos location) { return location.getPos(); }

    static void sendAudio(ServerPlayerEntity player, String action, String id, int rate, byte[] data) {
        player.networkHandler.sendPacket(createAudioPacket(action, id, rate, data));
    }

    static void sendFrame(ServerPlayerEntity player, int screenId, long stamp, byte[] data) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeInt(screenId);
        buf.writeLong(stamp);
        buf.writeInt(data.length);
        buf.writeBytes(data);
        ServerPlayNetworking.send(player, SCREEN_FRAME_ID, buf);
    }
}
