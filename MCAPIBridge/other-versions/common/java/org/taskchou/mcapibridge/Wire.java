package org.taskchou.mcapibridge;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import org.taskchou.mcapibridge.protocol.Request;

import java.util.function.Consumer;

/** Fixed-direction, bounded play packets. Clients cannot send media or script commands. */
public final class Wire {
    private Wire() {}
    public static final int CHUNK = 240 * 1024;
    public static Consumer<Message> client = packet -> {};

    public record Input(int action, BlockPos pos, int id, boolean mode) {
        public static final int SCREEN = 3, IO = 4;

        public void write(FriendlyByteBuf buf) {
            buf.writeByte(action);
            if (action == SCREEN || action == IO) {
                buf.writeBlockPos(pos);
                buf.writeInt(id);
                buf.writeBoolean(mode);
            }
        }

        public static Input read(FriendlyByteBuf buf) {
            int action = buf.readUnsignedByte();
            if (action == SCREEN || action == IO) {
                return new Input(action, buf.readBlockPos(), buf.readInt(), buf.readBoolean());
            }
            return new Input(action, BlockPos.ZERO, 0, false);
        }
    }

    // #if >=1.18
    public sealed interface Message permits Frame, Audio, Config {}
    // #else
    public interface Message {}
    public record State(BlockPos pos, boolean screen, int id, int power, int width, int height,
                        int gridX, int gridY) implements Message {}
    // #endif
    public record Frame(int screen, long sequence, int offset, int total, byte[] bytes) implements Message {
        public Frame {
            if (total < 1 || total > Request.MAX_IMAGE || offset < 0 || offset >= total
                    || offset % CHUNK != 0 || bytes.length != Math.min(total - offset, CHUNK)) {
                throw new IllegalArgumentException("Invalid frame fragment");
            }
        }
    }
    public record Audio(String action, String id, int rate, byte[] bytes) implements Message {}
    public record Config(BlockPos pos, boolean screen, int id, boolean mode) implements Message {}

    public record Output(Message value) {
        public void write(FriendlyByteBuf buf) {
            if (value instanceof Frame frame) {
                buf.writeByte(0);
                buf.writeInt(frame.screen);
                buf.writeLong(frame.sequence);
                buf.writeInt(frame.offset);
                buf.writeInt(frame.total);
                buf.writeByteArray(frame.bytes);
            } else if (value instanceof Audio audio) {
                buf.writeByte(1);
                buf.writeUtf(audio.action, 32);
                buf.writeUtf(audio.id, 256);
                buf.writeInt(audio.rate);
                buf.writeByteArray(audio.bytes);
            } else if (value instanceof Config config) {
                buf.writeByte(2);
                buf.writeBlockPos(config.pos);
                buf.writeBoolean(config.screen);
                buf.writeInt(config.id);
                buf.writeBoolean(config.mode);
            // #if <1.18
            } else if (value instanceof State state) {
                buf.writeByte(3);
                buf.writeBlockPos(state.pos);
                buf.writeBoolean(state.screen);
                buf.writeInt(state.id);
                buf.writeInt(state.power);
                buf.writeInt(state.width);
                buf.writeInt(state.height);
                buf.writeInt(state.gridX);
                buf.writeInt(state.gridY);
            // #endif
            }
        }

        public static Output read(FriendlyByteBuf buf) {
            return new Output(switch (buf.readUnsignedByte()) {
                case 0 -> new Frame(buf.readInt(), buf.readLong(), buf.readInt(), buf.readInt(), buf.readByteArray(CHUNK));
                case 1 -> new Audio(buf.readUtf(32), buf.readUtf(256), buf.readInt(), buf.readByteArray(CHUNK));
                case 2 -> new Config(buf.readBlockPos(), buf.readBoolean(), buf.readInt(), buf.readBoolean());
                // #if <1.18
                case 3 -> new State(buf.readBlockPos(), buf.readBoolean(), buf.readInt(), buf.readInt(),
                        buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt());
                // #endif
                default -> throw new IllegalArgumentException("Unknown bridge packet");
            });
        }
    }
}
