import socket
from functools import wraps
from pathlib import Path
import re
import threading
import math
import base64
import wave
import struct

MAX_PCM = 128 * 1024 * 1024
MAX_IMAGE = 16 * 1024 * 1024


def _serialized(fn):
    """Protect a complete transaction, including its response, on a shared connection."""
    @wraps(fn)
    def locked(self, *args, **kwargs):
        with self._lock:
            return fn(self, *args, **kwargs)
    return locked


class IOManager:
    def __init__(self, mc):
        self.mc = mc

    def write(self, channel_id, value):
        """Power Input blocks (script to game) on the selected channel."""
        power = 0
        if isinstance(value, bool):
            power = 15 if value else 0
        elif isinstance(value, int):
            power = max(0, min(15, value))

        self.mc._send(f"io.write({channel_id},{power})")

    def read(self, channel_id):
        """Read Output blocks (game to script) on the selected channel."""
        response = self.mc._query(f"io.read({channel_id})")
        try:
            return int(response)
        except ValueError:
            return 0

    def pollUpdates(self):
        """Read (channel_id, power) changes without consuming block hits (Beta-1.0.2+)."""
        response = self.mc._query("events.io.updates()")
        updates = []
        for row in response.split("|"):
            fields = row.split(",")
            if len(fields) == 3 and fields[0] == "io.update":
                try:
                    updates.append((int(fields[1]), int(fields[2])))
                except ValueError:
                    continue
        return updates

    def isHigh(self, channel_id, threshold=7):
        return self.read(channel_id) > threshold

    def isLow(self, channel_id, threshold=7):
        return self.read(channel_id) <= threshold

    def config(self, x, y, z, channel_id, mode, dimension=""):
        mode_bool = "false"
        if isinstance(mode, bool):
            mode_bool = "true" if mode else "false"
        elif isinstance(mode, str):
            if mode.lower() in ["out", "output"]:
                mode_bool = "true"
            else:
                mode_bool = "false"
        self.mc._send(f"io.config({x},{y},{z},{channel_id},{mode_bool},{dimension})")

class ScreenLocation:
    def __init__(self, x, y, z, dimension="minecraft:overworld"):
        self.x = x
        self.y = y
        self.z = z
        self.dimension = dimension

    def __repr__(self):
        return f"Loc({self.x:.1f}, {self.y:.1f}, {self.z:.1f}, {self.dimension})"

class AudioManager:
    def __init__(self, mc):
        self.mc = mc

    def _upload(self, target, audio_id, rate, chunks):
        if not 1 <= rate <= 384000 or not isinstance(rate, int):
            raise ValueError("Expected a sample rate between 1 and 384000 Hz")
        if not str(audio_id) or len(str(audio_id).encode("utf-16-le")) > 512 or "," in str(audio_id):
            raise ValueError("Invalid audio ID")
        with self.mc._lock:
            size = 0
            for block in chunks:
                if not block or len(block) % 2 or size + len(block) > MAX_PCM:
                    raise ValueError("Expected at most 128 MiB of signed 16-bit mono PCM")
                method = "stream" if size else "load"
                encoded = base64.b64encode(block).decode("ascii")
                self.mc._send(f"audio.{method}({target},{audio_id},{rate},{encoded})")
                size += len(block)
            if not size:
                raise ValueError("Empty audio clip")
            self.mc._send(f"audio.finishLoad({target},{audio_id})")

    def loadWav(self, target, audioId, filepath):
        """Convert PCM WAV to signed little-endian 16-bit mono, in bounded chunks."""
        with wave.open(str(filepath) if isinstance(filepath, Path) else filepath, 'rb') as wav:
            channels, width, rate, frames = wav.getparams()[:4]
            if width not in (1, 2) or channels not in (1, 2) or wav.getcomptype() != 'NONE':
                raise ValueError("Expected uncompressed 8/16-bit mono or stereo WAV")
            if not 0 < 2 * frames <= MAX_PCM:
                raise ValueError("WAV must contain audio and decode to at most 128 MiB")

            def chunks():
                for start in range(0, frames, 15000):
                    count = min(15000, frames - start)
                    raw = wav.readframes(count)
                    if len(raw) != count * width * channels:
                        raise ValueError("Truncated WAV data")
                    if width == 2 and channels == 1:
                        yield raw
                        continue
                    samples = ([(v - 128) * 256 for v in raw] if width == 1
                               else struct.unpack(f"<{count * channels}h", raw))
                    if channels == 2:
                        samples = [(l + r) // 2 for l, r in zip(samples[::2], samples[1::2])]
                    yield struct.pack(f"<{count}h", *samples)

            self._upload(target, audioId, rate, chunks())

    def loadRaw(self, target, audioId, pcmData, sampleRate=44100):
        data = memoryview(pcmData).cast("B")
        if not 0 < len(data) <= MAX_PCM or len(data) % 2:
            raise ValueError("Expected 16-bit mono PCM, non-empty and at most 128 MiB")
        self._upload(target, audioId, sampleRate,
                     (data[i:i + 30000] for i in range(0, len(data), 30000)))

    def generateTone(self, target, audioId, frequency=440, duration=1.0, sampleRate=44100):
        frames = int(sampleRate * duration)
        if not 0 < 2 * frames <= MAX_PCM or not math.isfinite(frequency):
            raise ValueError("Invalid tone size or frequency")

        def chunks():
            for first in range(0, frames, 15000):
                end = min(first + 15000, frames)
                samples = (int(32767 * math.sin(2 * math.pi * frequency * (i / sampleRate)))
                           for i in range(first, end))
                yield struct.pack(f"<{end - first}h", *samples)

        self._upload(target, audioId, sampleRate, chunks())

    def play(self, target, audioId, volume=1.0, loop=False):
        loopStr = "true" if loop else "false"
        self.mc._send(f"audio.play({target},{audioId},{volume},{loopStr})")

    def play3d(self, target, audioId, x, y, z, volume=1.0, rolloff=1.0, loop=False, dimension="", offset=0.0):
        loopStr = "true" if loop else "false"
        self.mc._send(f"audio.play3d({target},{audioId},{x},{y},{z},{volume},{rolloff},{loopStr},{dimension},{offset})")

    def playAt(self, audioId, x, y, z, radius=32, volume=1.0):
        self.mc._send(f"audio.playAt({audioId},{x},{y},{z},{radius},{volume})")

    def pause(self, target, audioId):
        self.mc._send(f"audio.pause({target},{audioId})")

    def stop(self, target, audioId):
        self.mc._send(f"audio.stop({target},{audioId})")

    def unload(self, target, audioId):
        self.mc._send(f"audio.unload({target},{audioId})")

    def setVolume(self, target, audioId, volume):
        """(0.0 - 1.0)"""
        self.mc._send(f"audio.volume({target},{audioId},{volume})")

    def setPosition(self, target, audioId, x, y, z):
        self.mc._send(f"audio.position({target},{audioId},{x},{y},{z})")

    def clone(self, target, source_id, new_id):
        self.mc._send(f"audio.clone({target},{source_id},{new_id})")

    def reset(self):
        self.mc._send("audio.reset(@a)")

    def playOnScreen(self, audioId, screenId, volume=1.0, loop=False):
        loopStr = "true" if loop else "false"
        self.mc._send(f"audio.playScreen(@a,{audioId},{screenId},{volume},{loopStr})")

    def syncProgress(self, audioId, progress):
        self.mc._send(f"audio.syncProgress(@a,{audioId},{progress})")

class Vec3:
    def __init__(self, x, y, z):
        self.x, self.y, self.z = x, y, z
    def __repr__(self): return f"Vec3({self.x:.2f}, {self.y:.2f}, {self.z:.2f})"
    def __sub__(self, o): return Vec3(self.x-o.x, self.y-o.y, self.z-o.z)
    def length(self): return math.sqrt(self.x**2 + self.y**2 + self.z**2)

class PlayerPos(Vec3):
    def __init__(self, x, y, z, yaw, pitch):
        super().__init__(x, y, z)
        self.yaw = yaw
        self.pitch = pitch

    def __repr__(self):
        return f"PlayerPos(x={self.x:.1f}, y={self.y:.1f}, z={self.z:.1f}, yaw={self.yaw:.1f}, pitch={self.pitch:.1f})"

    def forward(self, distance=1.0):
        yaw_rad = math.radians(self.yaw)
        pitch_rad = math.radians(self.pitch)

        vx = -math.sin(yaw_rad) * math.cos(pitch_rad)
        vy = -math.sin(pitch_rad)
        vz = math.cos(yaw_rad) * math.cos(pitch_rad)

        return Vec3(self.x + vx * distance, self.y + vy * distance, self.z + vz * distance)

class ChatPost:
    def __init__(self, name, message):
        self.name = name
        self.message = message

    def __repr__(self):
        return f"[{self.name}]: {self.message}"

class BlockHit:
    def __init__(self, x, y, z, face, entityId, action):
        self.pos = Vec3(x, y, z)
        self.face = face
        self.entityId = entityId
        self.action = action # 1=Left,2=Right,101-105:Keyboard Action
        if action == 1: self.type = "LEFT_CLICK"
        elif action == 2: self.type = "RIGHT_CLICK"
        elif action > 100: self.type = f"KEY_MACRO_{action - 100}"

class Minecraft:
    def __init__(self, host="localhost", port=4711):
        self.host = host
        self.port = port
        self._lock = threading.RLock()
        self.socket = None
        self.file_reader = None
        self.connected = False
        self._connect()
        self.audio = AudioManager(self)
        self.io = IOManager(self)

    def __enter__(self):
        if not self.connected:
            raise ConnectionError("Bridge unavailable")
        return self

    def __exit__(self, *exc_info):
        self.close()

    @_serialized
    def close(self):
        self.connected = False
        self._binary_frames = None
        reader, sock = self.file_reader, self.socket
        self.file_reader = self.socket = None
        for resource in (reader, sock):
            if resource is not None:
                try:
                    resource.close()
                except OSError:
                    pass

    @_serialized
    def _connect(self):
        self.close()
        try:
            family = socket.AF_INET6 if ":" in self.host else socket.AF_INET
            self.socket = socket.socket(family, socket.SOCK_STREAM)
            self.socket.settimeout(5)
            self.socket.connect((self.host, self.port))
            self.file_reader = self.socket.makefile("r", encoding="utf-8")
            self.connected = True
            return True
        except (OSError, UnicodeError):
            self.close()
            return False

    @_serialized
    def _send(self, cmd):
        if "\n" in cmd or "\r" in cmd:
            raise ValueError("A bridge command must fit on one line")
        if not self.connected and not self._connect():
            raise ConnectionError("Bridge unavailable")
        try:
            self.socket.sendall((cmd + "\n").encode("utf-8"))
        except OSError:
            # A partial write may have changed the world. Never replay it blindly.
            self.close()
            raise

    def _readline(self):
        line = self.file_reader.readline(8 * 1024 * 1024 + 1)
        if not line.endswith("\n"):
            raise ConnectionError("Incomplete or oversized bridge response")
        return line.rstrip("\r\n")

    @_serialized
    def _recv(self):
        if not self.connected:
            return ""
        try:
            return self._readline()
        except (OSError, UnicodeError):
            # The reply belongs to this connection. A new socket has no request to answer.
            self.close()
            return ""

    @_serialized
    def _query(self, cmd):
        self._send(cmd)
        return self._recv()

    def postToChat(self, msg):
        self._send(f"chat.post({msg})")

    def runCommand(self, cmd):
        if cmd.startswith("/"): cmd = cmd[1:]
        self._send(f"server.runCommand({cmd})")

    def setBlock(self, x, y, z, block_id, dimension=None):
        if dimension:
            self._send(f"world.setBlock({int(x)},{int(y)},{int(z)},{block_id},{dimension})")
        else:
            self._send(f"world.setBlock({int(x)},{int(y)},{int(z)},{block_id})")

    @_serialized
    def spawnEntity(self, x, y, z, entity_id, yaw=0.0, pitch=0.0, dimension=None):
        if dimension:
            self._send(f"world.spawnEntity({x},{y},{z},{entity_id},{yaw},{pitch},{dimension})")
        else:
            self._send(f"world.spawnEntity({x},{y},{z},{entity_id},{yaw},{pitch})")

        response = self._recv()
        try:
            return int(response)
        except ValueError:
            return -1

    def spawnParticle(self, x, y, z, particle_id, count=10, dx=0.0, dy=0.0, dz=0.0, speed=0.0, dimension=None):
        cmd = f"{x},{y},{z},{particle_id},{count},{dx},{dy},{dz},{speed}"
        if dimension:
            cmd += f",{dimension}"
        self._send(f"world.spawnParticle({cmd})")

    def setEntityVelocity(self, entity_id, vx, vy, vz):
        self._send(f"entity.setVelocity({entity_id},{vx},{vy},{vz})")

    def getDirectionVector(self, target=""):
        pos = self.getPlayerPos(target=target)
        yaw_rad = math.radians(pos.yaw)
        pitch_rad = math.radians(pos.pitch)

        vx = -math.sin(yaw_rad) * math.cos(pitch_rad)
        vy = -math.sin(pitch_rad)
        vz = math.cos(yaw_rad) * math.cos(pitch_rad)

        return Vec3(vx, vy, vz)

    def setEntityNoGravity(self, entity_id, enable=True):
        val = "true" if enable else "false"
        self._send(f"entity.setNoGravity({entity_id},{val})")

    @_serialized
    def getPlayerPos(self, target=""):
        self._send(f"player.getPos({target})")
        data = self._recv()
        if not data: return PlayerPos(0,0,0,0,0)
        # x, y, z, yaw, pitch
        parts = data.split(",")
        if len(parts) >= 5:
            return PlayerPos(
                float(parts[0]), float(parts[1]), float(parts[2]),
                float(parts[3]), float(parts[4])
            )
        return PlayerPos(0,0,0,0,0)

    @_serialized
    def getOnlinePlayers(self):
        self._send("world.getPlayers()")
        d = self._recv()
        if not d: return []
        players = []
        for item in d.split("|"):
            parts = item.split(",")
            if len(parts) == 2:
                players.append({"name": parts[0], "id": int(parts[1])})
        return players

    @_serialized
    def getPlayerDetails(self, target=""):
        self._send(f"player.getDetails({target})")
        d = self._recv()
        if not d or d.startswith("Error:"): return None
        p = d.split(",")
        if len(p) != 8: return None
        # Name,ID,Mode,HP,MaxHP,Food,HeldItem,Count
        return {
            "name": p[0],
            "id": int(p[1]),
            "mode": p[2],
            "health": float(p[3]),
            "max_health": float(p[4]),
            "food": int(p[5]),
            "held_item": p[6],
            "held_count": int(p[7])
        }

    def getPlayerEntityId(self, name):
        players = self.getOnlinePlayers()
        for p in players:
            if p['name'] == name:
                return p['id']
        return None

    def getPlayerName(self, entity_id):
        players = self.getOnlinePlayers()
        for p in players:
            if p['id'] == entity_id:
                return p['name']
        return None

    @_serialized
    def getInventory(self, target=""):
        self._send(f"player.getInventory({target})")
        d = self._recv()

        if not d or "EMPTY" in d or "ERROR" in d: return []

        items = []
        for item_str in d.split("|"):
            parts = item_str.split(":")
            if len(parts) == 3:
                items.append({
                    "slot": int(parts[0]),
                    "id": parts[1],
                    "count": int(parts[2])
                })
            elif len(parts) == 4:
                items.append({
                    "slot": int(parts[0]),
                    "id": f"{parts[1]}:{parts[2]}",
                    "count": int(parts[3])
                })
        return items

    def setHealth(self, target, amount):
        self._send(f"player.setHealth({target},{amount})")

    def setFood(self, target, amount):
        self._send(f"player.setFood({target},{amount})")

    def give(self, target, item_id, count=1):
        self._send(f"player.give({target},{item_id},{count})")

    def clearInventory(self, target, item_id=""):
        self._send(f"player.clear({target},{item_id})")

    def giveEffect(self, target, effect_name, duration_sec=30, amplifier=1):
        self._send(f"player.effect({target},{effect_name},{duration_sec},{amplifier})")

    def teleport(self, x, y, z, target=""):
        if target:
            self._send(f"player.teleport({target},{x},{y},{z})")
        else:
            self._send(f"player.teleport({x},{y},{z})")

    def teleportEntity(self, entity_id, x, y, z):
        self._send(f"entity.teleport({entity_id},{x},{y},{z})")

    @_serialized
    def pollBlockHits(self):
        self._send("events.block.hits()")
        d = self._recv()
        hits = []
        if not d: return hits
        for item in d.split("|"):
            p = item.split(",")
            if len(p) >= 6:
                hits.append(BlockHit(
                    int(p[0]), int(p[1]), int(p[2]),
                    int(p[3]), int(p[4]), int(p[5])
                ))
        return hits

    @_serialized
    def pollChatPosts(self):
        """
        [ChatPost(name='Steve', message='Hello'), ...]
        """
        self._send("events.chat.posts()")
        data = self._recv()
        posts = []
        if not data: return posts

        for item in data.split("|"):
            parts = item.split(",", 1)
            if len(parts) == 2:
                posts.append(ChatPost(parts[0], parts[1]))
        return posts

    def setFlying(self, target, allow_flight=True, is_flying=True):
        a = "true" if allow_flight else "false"
        f = "true" if is_flying else "false"
        self._send(f"player.setFlying({target},{a},{f})")

    def setFlySpeed(self, target, speed=0.05):
        # Default speed:0.05
        self._send(f"player.setSpeed({target},true,{speed})")

    def setWalkSpeed(self, target, speed=0.1):
        # Default speed:0.1
        self._send(f"player.setSpeed({target},false,{speed})")

    def setGodMode(self, target, enable=True):
        val = "true" if enable else "false"
        self._send(f"player.setGod({target},{val})")

    @_serialized
    def getBlock(self, x, y, z, dimension=None):
        cmd = f"world.getBlock({int(x)},{int(y)},{int(z)})"
        if dimension: cmd = f"world.getBlock({int(x)},{int(y)},{int(z)},{dimension})"
        self._send(cmd)
        return self._recv()

    @_serialized
    def getEntities(self, x, y, z, radius=10, dimension=None):
        """
        [{'id': 123, 'type': 'zombie', 'pos': Vec3}, ...]
        """
        cmd = f"world.getEntities({x},{y},{z},{radius})"
        if dimension: cmd = f"world.getEntities({x},{y},{z},{radius},{dimension})"
        self._send(cmd)
        data = self._recv()
        if not data: return []

        entities = []
        for item in data.split("|"):
            # ID,Type,X,Y,Z
            p = item.split(",")
            if len(p) >= 5:
                entities.append({
                    "id": int(p[0]),
                    "type": p[1],
                    "pos": Vec3(float(p[2]), float(p[3]), float(p[4]))
                })
        return entities

    def setSign(self, x, y, z, line1="", line2="", line3="", line4="", dimension=None):
        l1 = line1.replace(",", "，")
        l2 = line2.replace(",", "，")
        l3 = line3.replace(",", "，")
        l4 = line4.replace(",", "，")

        cmd = f"world.setSign({int(x)},{int(y)},{int(z)},{l1},{l2},{l3},{l4}"
        if dimension: cmd += f",{dimension}"
        self._send(cmd + ")")

    def lookAt(self, target, x, y, z):
        self._send(f"player.lookAt({target},{x},{y},{z})")

    def setEntityNbt(self, entity_id, nbt_string):
        self._send(f"entity.setNbt({entity_id},{nbt_string})")

    def setBlockNbt(self, x, y, z, nbt_string, dimension=None):
        cmd = f"block.setNbt({int(x)},{int(y)},{int(z)},{nbt_string}"
        if dimension: cmd += f",{dimension}"
        self._send(cmd + ")")

    def updateScreen(self, screen_id, image_data, target="@a"):
        self._send(f"screen.update({target},{screen_id},{image_data})")

    @_serialized
    def supportsScreenFrames(self):
        """Negotiate once per connection, including with text-only servers."""
        if not self.connected and not self._connect():
            return False
        if self._binary_frames is not None:
            return self._binary_frames
        # Older versions ignore unknown commands. The existing query acts as a
        # barrier so the probe doesn't wait for a timeout or consume a later reply.
        try:
            self.socket.sendall(b"bridge.features()\nworld.getPlayers()\n")
            first = self._readline()
            features = first.split()
            if first.startswith("MCAPIBridge/"):
                self._readline()
                self._binary_frames = "screen.frame" in features
            else:
                self._binary_frames = False
            return self._binary_frames
        except (OSError, UnicodeError):
            self.close()
            raise

    @_serialized
    def updateScreenBytes(self, screen_id, image_data, target="@a"):
        """Send an encoded JPEG/PNG. Older bridges automatically receive Base64."""
        if not isinstance(target, str) or len(target.encode("utf-16-le")) > 128 or re.search(r"[\r\n,()]", target):
            raise ValueError("Invalid screen target")
        screen_id = int(screen_id)
        if not -(2 ** 31) <= screen_id < 2 ** 31:
            raise ValueError("screen_id must fit a signed 32-bit integer")
        if not isinstance(image_data, (bytes, bytearray, memoryview)):
            raise TypeError("image_data must contain encoded JPEG or PNG bytes")
        if not 0 < memoryview(image_data).nbytes <= MAX_IMAGE:
            raise ValueError("Encoded frame must be between 1 byte and 16 MiB")
        data = bytes(image_data)
        for attempt in range(2):
            try:
                if not self.supportsScreenFrames():
                    if not self.connected:
                        raise ConnectionError("Bridge unavailable")
                    self.updateScreen(screen_id, base64.b64encode(data).decode("ascii"), target)
                    return
                header = f"screen.frame({target},{screen_id},{len(data)})\n".encode("utf-8")
                self.socket.sendall(header + data)
                return
            except PermissionError:
                raise
            except OSError:
                # Never resume a partial image on a new connection.
                self.close()
                if attempt or not self._connect():
                    raise

    @_serialized
    def getScreenLocations(self, screen_id):
        self._send(f"screen.getPos({screen_id})")
        resp = self._recv()

        if not resp or "ERROR" in resp: return []

        locations = []
        try:
            # Format: x,y,z,dim|x,y,z,dim
            for part in resp.split("|"):
                c = part.split(",")
                if len(c) >= 4:
                    locations.append(ScreenLocation(float(c[0]), float(c[1]), float(c[2]), c[3]))
                elif len(c) == 3:
                    # Backward compatibility
                    locations.append(ScreenLocation(float(c[0]), float(c[1]), float(c[2])))
        except (ValueError, IndexError): pass

        return locations

    def registerScreen(self, screen_id, x, y, z, dimension=""):
        self._send(f"screen.register({screen_id},{x},{y},{z},{dimension})")

    def createScreenWall(self, start_x, start_y, start_z, width, height, axis='x', screen_id=1, dimension=""):
        if (axis not in ("x", "z") or not isinstance(width, int) or not isinstance(height, int)
                or min(width, height) < 1 or width * height > 2000):
            raise ValueError("Use axis x or z and a rectangular wall of 1–2000 blocks")
        if not isinstance(screen_id, int) or not -(2 ** 31) <= screen_id < 2 ** 31:
            raise ValueError("screen_id must fit a signed 32-bit integer")
        facing = 'south' if axis == 'x' else 'east'

        for gy in range(height):
            for gx in range(width):
                y = start_y + gy
                if axis == 'x':
                    x = start_x + gx
                    z = start_z
                else:
                    x = start_x
                    z = start_z + (width - 1 - gx)

                self.setBlock(x, y, z, f"mcapibridge:screen[facing={facing}]", dimension)
                nbt = f'{{ScreenId:{screen_id},W:{width},H:{height},GX:{gx},GY:{gy}}}'
                self.setBlockNbt(x, y, z, nbt, dimension)

        if axis == 'x':
            cx, cy, cz = start_x + width / 2.0, start_y + height / 2.0, start_z + 0.5 + 0.5
        else:
            cx, cy, cz = start_x + 0.5 + 0.5, start_y + height / 2.0, start_z + width / 2.0

        self.registerScreen(screen_id, cx, cy, cz, dimension)
