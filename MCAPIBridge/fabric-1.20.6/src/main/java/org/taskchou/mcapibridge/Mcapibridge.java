package org.taskchou.mcapibridge;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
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
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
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
import org.taskchou.mcapibridge.payload.IOPayloads;
import org.taskchou.mcapibridge.payload.ScreenFramePayload;
import org.taskchou.mcapibridge.payload.ScreenPayloads;

public class Mcapibridge implements ModInitializer {

    public static final Identifier CLICK_PACKET_ID = new Identifier("mcapibridge", "click_event");
    public static final Block IO_BLOCK = new IOBlock(FabricBlockSettings.create().strength(1.0f));
    public static BlockEntityType<IOBlockEntity> IO_BLOCK_ENTITY;
    public static final Block SCREEN_BLOCK = new ScreenBlock(FabricBlockSettings.create().strength(1.0f).luminance(15));
    public static BlockEntityType<ScreenBlockEntity> SCREEN_BLOCK_ENTITY;
    public record ClickPayload(int action) implements CustomPayload {
        public static final CustomPayload.Id<ClickPayload> ID = new CustomPayload.Id<>(CLICK_PACKET_ID);
        public static final PacketCodec<RegistryByteBuf, ClickPayload> CODEC = PacketCodec.tuple(
                net.minecraft.network.codec.PacketCodecs.INTEGER, ClickPayload::action,
                ClickPayload::new
        );
        @Override
        public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record AudioDataPayload(String action, String id, int sampleRate, byte[] data) implements CustomPayload {
        public static final CustomPayload.Id<AudioDataPayload> ID =
                new CustomPayload.Id<>(new Identifier("mcapibridge", "audio"));

        public static final PacketCodec<RegistryByteBuf, AudioDataPayload> CODEC = new PacketCodec<>() {
            @Override
            public AudioDataPayload decode(RegistryByteBuf buf) {
                String action = buf.readString(32);
                String id = buf.readString(256);
                int sampleRate = buf.readInt();
                int length = buf.readInt();
                if (length < 0 || length > 240 * 1024 || length > buf.readableBytes()) {
                    throw new IllegalArgumentException("Invalid audio data length");
                }
                byte[] data = new byte[length];
                buf.readBytes(data);
                return new AudioDataPayload(action, id, sampleRate, data);
            }

            @Override
            public void encode(RegistryByteBuf buf, AudioDataPayload payload) {
                buf.writeString(payload.action);
                buf.writeString(payload.id);
                buf.writeInt(payload.sampleRate);
                buf.writeInt(payload.data.length);
                buf.writeBytes(payload.data);
            }
        };

        @Override
        public Id<? extends CustomPayload> getId() { return ID; }
    }

    public static void broadcastEvent(String text) { LegacyBridge.event(text); }

    @Override
    public void onInitialize() {

        PayloadTypeRegistry.playC2S().register(ClickPayload.ID, ClickPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(AudioDataPayload.ID, AudioDataPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(ScreenPayloads.OpenConfig.ID, ScreenPayloads.OpenConfig.CODEC);
        PayloadTypeRegistry.playC2S().register(ScreenPayloads.SetId.ID, ScreenPayloads.SetId.CODEC);
        PayloadTypeRegistry.playS2C().register(ScreenFramePayload.ID, ScreenFramePayload.CODEC);
        PayloadTypeRegistry.playC2S().register(IOPayloads.SetConfig.ID, IOPayloads.SetConfig.CODEC);
        PayloadTypeRegistry.playS2C().register(IOPayloads.OpenConfig.ID, IOPayloads.OpenConfig.CODEC);

        Registry.register(Registries.BLOCK, new Identifier("mcapibridge", "screen"), SCREEN_BLOCK);
        Item screenItem = Registry.register(Registries.ITEM, new Identifier("mcapibridge", "screen"), new ScreenBlockItem(SCREEN_BLOCK, new Item.Settings()));

        Registry.register(Registries.BLOCK, new Identifier("mcapibridge", "io"), IO_BLOCK);
        Item ioItem=Registry.register(Registries.ITEM, new Identifier("mcapibridge", "io"), new IOBlockItem(IO_BLOCK, new Item.Settings()));

        SCREEN_BLOCK_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE,
                new Identifier("mcapibridge", "screen_block_entity"),
                FabricBlockEntityTypeBuilder.create(ScreenBlockEntity::new, SCREEN_BLOCK).build()
        );
        IO_BLOCK_ENTITY =Registry.register(Registries.BLOCK_ENTITY_TYPE,
                new Identifier("mcapibridge","io_block_entity"),
                FabricBlockEntityTypeBuilder.create(IOBlockEntity::new, IO_BLOCK).build()
        );

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.FUNCTIONAL).register(content -> {
            content.add(screenItem);
        });
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.REDSTONE).register(content -> {
            content.add(ioItem);
        });

        ServerPlayNetworking.registerGlobalReceiver(ClickPayload.ID, (payload, context) ->
                LegacyBridge.click(context.player(), payload.action()));
        ServerPlayNetworking.registerGlobalReceiver(ScreenPayloads.SetId.ID, (payload, context) ->
                LegacyBridge.configure(context.player(), payload.pos(), payload.newId(), true, false));
        ServerPlayNetworking.registerGlobalReceiver(IOPayloads.SetConfig.ID, (payload, context) ->
                LegacyBridge.configure(context.player(), payload.pos(), payload.newId(), false, payload.newMode()));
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
                .ifPresent(entry -> p.addStatusEffect(new StatusEffectInstance(entry, duration, amplifier)));
    }

    static void teleport(ServerPlayerEntity p, double x, double y, double z) {
        p.teleport(p.getServerWorld(), x, y, z, p.getYaw(), p.getPitch());
    }

    static ServerWorld ioWorld(MinecraftServer server, GlobalPos location) {
        return server.getWorld(location.dimension());
    }

    static BlockPos ioPos(GlobalPos location) { return location.pos(); }

    static void sendAudio(ServerPlayerEntity player, String action, String id, int rate, byte[] data) {
        ServerPlayNetworking.send(player, new AudioDataPayload(action, id, rate, data));
    }

    static void sendFrame(ServerPlayerEntity player, int screenId, long stamp, byte[] data) {
        ServerPlayNetworking.send(player, new ScreenFramePayload(screenId, data, stamp));
    }
}
