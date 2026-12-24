# MCAPIBridge Python Library

#### English | [简体中文](README_zh_CN.MD) | [繁體中文（香港）](README_zh_HK.MD) | [繁體中文（台灣）](README_zh_TW.MD) | [日本語](README_ja_JP.MD) | [한국어](README_ko_KR.MD)

MCAPIBridge is a mod for Minecraft loaded with Fabric or Forge. This library offers ways to connect Minecraft with this mod in Python.

## QuickStart

### Install
Ensure your mod loaded.

**Please ensure you are using the latest library. This guide covers version 0.5.0.**

Use pip to install this.
```sh
pip install mcapibridge
```
This is a simple example to connect.
```python
from mc import Minecraft
import time

# Default ip is localhost and port is 4711
# You can use mc = Minecraft(host=YOURIP,port=YOURPORT) to change
mc = Minecraft()

# Show a message
mc.postToChat("§aHello, Minecraft! Python is here.")
```

---

## Classes

### class `Minecraft`

#### Connection

##### `Minecraft(host="localhost", port=4711)`
Connect to the bridge at the specified host and port.

##### `Minecraft.close()`
Close the connection. A `with Minecraft() as mc:` block closes it automatically.

#### Basic methods

##### `Minecraft.postToChat(msg)`
Send a message to chat screen.
*   **msg**: String message.Support `§` .You can check it on Minecraft wiki.

##### `Minecraft.runCommand(cmd)`
Run commands as Server.
*   **cmd**: String command without '/'

Ex: `mc.runCommand("time set day")`

---

#### World methods

##### `Minecraft.setBlock(x, y, z, block_id, dimension=None)`
Set a block at the point given.
*   **x, y, z**: Int positions.
*   **block_id**: String ID.If it is Minecraft vanilla,the ID can be written without `minecraft:`. Ex:`"stone"`, `"diamond_block"`.Support other namespaces.
*   **dimension**: Optional String target dimension/player name.

##### `Minecraft.getBlock(x, y, z, dimension=None)`
Gets the block ID at the specified coordinates.
*   **x, y, z**: Int positions.
*   **dimension**: Optional String target dimension/player name.
*   **return**: String block ID.Ex.`"minecraft:grass_block"`.

##### `Minecraft.spawnEntity(x, y, z, entity_id, yaw=0.0, pitch=0.0, dimension=None)`
Spawn an entity at the point given.
*   **entity_id**: String ID.If it is Minecraft vanilla,the ID can be written without `minecraft:`. Ex:`"zombie"`, `"pig"`, `"lightning_bolt"`.Support other namespaces.
*   **yaw**: Optional Int degree.Horizontal degree.
*   **pitch**: Optional Int degree.Vertical degree.
*   **dimension**: Optional String target dimension/player name.
*   **return**　The entity ID, or `-1` if spawning failed.

##### `Minecraft.setEntityVelocity(entity_id, vx, vy, vz)`
Sets the velocity of an entity.
*   **entity_id**: Int ID.
*   **vx, vy, vz**: Double velocity components.

##### `Minecraft.setEntityNoGravity(entity_id, enable=True)`
Enables or disables gravity for an entity.
*   **entity_id**: Int ID.

##### `Minecraft.getEntities(x, y, z, radius=10, dimension=None)`
Gets entities near the specified coordinates.
*   **x, y, z**: Double positions.
*   **radius**: Double search radius.
*   **dimension**: Optional String target dimension/player name.
*   **return**: List of dicts, e.g. `[{'id': 123, 'type': 'minecraft:zombie', 'pos': Vec3}, ...]`.

##### `Minecraft.spawnParticle(x, y, z, particle_id, count=10, dx=0.0, dy=0.0, dz=0.0, speed=0.0, dimension=None)`
Spawn particle at the point given.
*   **particle_id**: String ID.If it is Minecraft vanilla,the ID can be written without `minecraft:`. Ex:`"flame"`, `"heart"`.Support other namespaces.
*   **count**: Int count.
*   **dx, dy, dz**: Optional double diffusion ranges.(when count=0, it represents the direction vector)
*   **speed**: Optional double speed.
*   **dimension**: Optional String target dimension/player name.

##### `Minecraft.setSign(x, y, z, line1="", line2="", line3="", line4="", dimension=None)`
Sets the text on a sign block.
*   **x, y, z**: Int positions.
*   **line1-4**: String text for each line.
*   **dimension**: Optional String target dimension/player name.

**The block at the position must already be a sign.**

##### `Minecraft.lookAt(target, x, y, z)`
Forces a player or entity to look at a specific coordinate.
*   **target**: String player name or Entity ID.
*   **x, y, z**: The coordinate to look at.
*   *Example*: `mc.lookAt("Steve", 0, 100, 0)` forces Steve to look up.

##### `Minecraft.setEntityNbt(entity_id, nbt_string)`
Modifies the NBT data of an entity directly using SNBT format.
*   **entity_id**: Integer Entity ID.
*   **nbt_string**: Valid SNBT string (e.g., `"{NoAI:1b, Glowing:1b}"`).
*   *Note*: Useful for setting attributes like Scale in 1.20.6 (`{Attributes:[{Name:"generic.scale",Base:2.0d}]}`).

##### `Minecraft.setBlockNbt(x, y, z, nbt_string, dimension=None)`
Modifies the NBT data of a block entity (Tile Entity).
*   **x, y, z**: Integer coordinates.
*   **nbt_string**: Valid SNBT string.

---

#### Screen methods

##### `Minecraft.updateScreen(screen_id, image_data, target="@a")`
Update the content of a Custom Screen block.
*   **screen_id**: Int ID of the target screen (configured in-game by right-clicking a screen).
*   **image_data**: String Base64 encoded image data (JPG/PNG).
*   **target**　Player name or `"@a"` for all players.

##### `Minecraft.supportsScreenFrames()`
Return `True` if the current connection accepts binary frames.

##### `Minecraft.updateScreenBytes(screen_id, image_data, target="@a")`
Send JPG or PNG bytes, with automatic Base64 fallback.
*   **screen_id**　Screen ID configured in the game.
*   **image_data**　Encoded image bytes, up to 16 MiB. Each side can be at most 4096 pixels.
*   **target**　Player name or `"@a"` for all players.

```python
from pathlib import Path
from mc import Minecraft

with Minecraft() as mc:
    mc.updateScreenBytes(1, Path("picture.jpg").read_bytes())
```

##### `Minecraft.getScreenLocations(screen_id)`
Get world coordinates for all screen blocks with the specified ID.
*   **screen_id**: Int ID of the screen.
*   **return**: List of `ScreenLocation` objects. Each object contains `x`, `y`, `z` coordinates and a `dimension` property.

##### `Minecraft.registerScreen(screen_id, x, y, z, dimension="")`
Manually register a screen location (used for programmatic screen creation).
*   **screen_id**: Int ID of the screen.
*   **x, y, z**: Double coordinates of the screen center.
*   **dimension**: (Optional) String dimension ID (e.g., `"minecraft:the_nether"`). Defaults to empty string (context-dependent).

##### `Minecraft.createScreenWall(start_x, start_y, start_z, width, height, axis='x', screen_id=1, dimension="")`
Automatically build a screen wall and register it.
*   **start_x, start_y, start_z**: Int starting coordinates.
*   **width**: Int width of the screen (in blocks).
*   **height**: Int height of the screen (in blocks).
*   **axis**: String `'x'` (East-West wall) or `'z'` (North-South wall).
*   **screen_id**: Int ID to assign to the screen.
*   **dimension**: (Optional) String dimension ID. Defaults to empty string.

##### Video playback

Install FFmpeg and FFprobe and make both available on `PATH`. Build a rectangular screen wall in the game. Right-click a screen and set its ID to `1`. From the folder containing the video, run

```sh
python -m mc.video "movie.mp4" --screen 1 --size 1920x1080 --fps 60 --audio
```

*   **`--size`**　Fit the source into the given size, preserving its aspect ratio.
*   **`--fps`**　Set a frame rate limit. A slower source keeps its original frame rate.
*   **`--audio`**　Play the audio track on the screen. Example `28_ScreenShowVideoWithMultiScreens.py` enables this by default.

---

#### Info methods

##### `Minecraft.getOnlinePlayers()`
Get players' name online.
*   **return**: List of dicts, e.g. `[{'name': 'Steve', 'id': 123}, ...]`.

##### `Minecraft.getPlayerPos(target="")`
Get player's position and yaw and pitch.
*   **target**: String player name.
*   **return**: A `PlayerPos` with floating-point `x`, `y`, `z`, `yaw` and `pitch`.

##### `Minecraft.getPlayerEntityId(name)`
Get player's ID.
*   **name**: String player name.
*   **return**: Int ID. Returns `None` if not found.

##### `Minecraft.getPlayerName(entity_id)`
Get a player's name by entity ID.
*   **entity_id**: Int ID.
*   **return**: String player name. Returns `None` if not found.

##### `Minecraft.getPlayerDetails(target="")`
Get player's details.
*   **target**: String player name.
*   **return**: Dict including
    *   `name`: String player name
    *   `id`: Int ID
    *   `mode`: String gamemode
    *   `health`: Double health
    *   `max_health`: Double max health
    *   `food`: Int food
    *   `held_item`: String item held
    *   `held_count`: Int item held count

---

#### State methods

##### `Minecraft.setHealth(target, amount)`
Set player's health.
*   **target**: String player name.
*   **amount**: Double health.

##### `Minecraft.setFood(target, amount)`
Set player's food.
*   **target**: String player name.
*   **amount**: Int food(0-20).

##### `Minecraft.giveEffect(target, effect_name, duration_sec=30, amplifier=1)`
Effect player.
*   **effect_name**: String effect ID.Ex:`"speed"`,`"night_vision"`.
*   **duration_sec**: Int seconds.
*   **amplifier**: Int amplifier.

##### `Minecraft.setFlying(target, allow_flight=True, is_flying=True)`
Enable player to fly in survival mode.
*   **target**: String player name.

##### `Minecraft.setFlySpeed(target, speed=0.05)`
Set flight speed.
*   **target**: String player name.
*   **speed**: Double speed.Default 0.05.

##### `Minecraft.setWalkSpeed(target, speed=0.1)`
Set walk speed.
*   **target**: String player name.
*   **speed**: Double speed.Default 0.1.

##### `Minecraft.setGodMode(target, enable=True)`
Enable invulnerability.
*   **target**: String player name.

---

#### Inventory methods

##### `Minecraft.getInventory(target="")`
Get player's inventory.
*   **return**: List of Dicts.Every dict has `{'slot': slot_number, 'id': item_ID, 'count': item_count}`.

##### `Minecraft.give(target, item_id, count=1)`
Give player item.
*   **item_id**: String item ID.
*   **count**: Int count.

##### `Minecraft.clearInventory(target, item_id="")`
Clear inventory.
*   **target**: String player name.
*   **item_id**: String item ID.

---

#### TP methods

##### `Minecraft.teleport(x, y, z, target="")`
TP player.
*   **x, y, z**: Int target x,y,z.
*   **target**: String player ID.

##### `Minecraft.teleportEntity(entity_id, x, y, z)`
TP entity.
*   **entity_id**: Int entity id.

---

#### Events methods

##### `Minecraft.pollBlockHits()`
Get click events.
*   **return**: List Class `[BlockHit1,BlockHit2,.....]`
    * **pos**: Class Vec3
        * Double x
        * Double y
        * Double z
    * **face**: Int click face.
    * **entityId**: Int ID of the player who clicked.
    * **action**: Int action type:1--left click,2--right click,101-105--Keyboard pressed.(Bind keys at Minecraft settings)
    * **type**: String action:"LEFT_CLICK" or "RIGHT_CLICK" or `"KEY_MACRO_1"` to `"KEY_MACRO_5"`.

##### `Minecraft.pollChatPosts()`
Get player message events.
*   **return**: List Class `[ChatPost1,ChatPost2,.....]`
    * **name**: String player name.
    * **message**: String message.

---

#### Helper methods

##### `Minecraft.getDirectionVector(target="")`
Calculates the direction vector based on a player's rotation. Useful for shooting projectiles.
*   **target**: String player ID.
*   **return**: Class `Vec3` normalized direction vector.

---

### 📚 AudioManager Class

All audio functions are accessed via `mc.audio`.

The examples below use the first online player. Enter a world before you run them. Use your own paths for WAV files.

```python
from mc import Minecraft

mc = Minecraft()
# Access audio functions via mc.audio
```

---

#### 🎵 Audio Loading & Management

##### `generateTone(target, audioId, frequency, duration, sampleRate)`

**Function**: Generate a sine wave tone and upload it to the client.

**Parameters**:

| Parameter | Type | Description | Default |
|-----------|------|-------------|---------|
| target | str | Player name, `""` for first player, `"@a"` for all players | Required |
| audioId | str | Unique audio identifier (custom name) | Required |
| frequency | float | Frequency in Hz | 440 |
| duration | float | Duration in seconds | 1.0 |
| sampleRate | int | Sample rate | 44100 |

**Example**:
```python
from mc import Minecraft

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]

# Generate A4 tone (440Hz), 2 seconds
mc.audio.generateTone(player, "beep", 440, 2.0)

# Generate high C (523Hz), 1 second
mc.audio.generateTone(player, "highC", 523, 1.0)

# Generate for all players
mc.audio.generateTone("@a", "alarm", 880, 3.0)

# Generate for first player
mc.audio.generateTone("", "tone", 440, 1.0)
```

**Common Frequency Reference**:

| Note | Frequency (Hz) |
|------|----------------|
| C4 (Middle C) | 262 |
| D4 | 294 |
| E4 | 330 |
| F4 | 349 |
| G4 | 392 |
| A4 | 440 |
| B4 | 494 |
| C5 | 523 |
| A5 | 880 |

##### `loadWav(target, audioId, filepath)`

**Function**: Load a local WAV audio file to the client.

**Parameters**:

| Parameter | Type | Description |
|-----------|------|-------------|
| target | str | Player name |
| audioId | str | Unique audio identifier |
| filepath | str | Path to local WAV file |

**Supported Formats**:
- 8-bit or 16-bit PCM
- Mono or Stereo (auto-converts to mono for 3D spatialization)
- Sample rates from 1 to 384000 Hz

- At most 128 MiB of decoded 16-bit mono PCM per clip.

**Example**:
```python
from mc import Minecraft

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]

# Load music file
mc.audio.loadWav(player, "bgm", "music/background.wav")

# Load sound effect
mc.audio.loadWav(player, "explosion", "sounds/boom.wav")

# Load for all players
mc.audio.loadWav("@a", "victory", "sounds/win.wav")
```

**Notes**:
- Large files are automatically chunked for transmission.
- Wait before playing after loading (recommended: `time.sleep(1.0)` or more for large files).

##### `loadRaw(target, audioId, pcmData, sampleRate)`

**Function**: Load raw PCM audio data (bytes).

**Parameters**:

| Parameter | Type | Description | Default |
|-----------|------|-------------|---------|
| target | str | Player name | Required |
| audioId | str | Unique audio identifier | Required |
| pcmData | bytes | 16-bit signed integer PCM data | Required |
| sampleRate | int | Sample rate | 44100 |

**Example**:
```python
from mc import Minecraft
import struct
import math

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]

# Manually generate audio data
sampleRate = 44100
duration = 2.0
frequency = 440

samples = []
for i in range(int(sampleRate * duration)):
    t = i / sampleRate
    value = int(32767 * math.sin(2 * math.pi * frequency * t))
    samples.append(value)

pcmData = struct.pack(f'<{len(samples)}h', *samples)
mc.audio.loadRaw(player, "custom", pcmData, sampleRate)
```

##### `clone(target, source_id, new_id)`

**Function**: Clone an existing audio source. This reuses the memory buffer of the source, saving bandwidth and RAM. Essential for multi-speaker setups.

**Parameters**:

| Parameter | Type | Description |
|-----------|------|-------------|
| target | str | Player name |
| source_id | str | ID of the existing loaded audio |
| new_id | str | ID for the new instance |

**Example**:
```python
from mc import Minecraft

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]

# Load audio once
mc.audio.generateTone(player, "master_beep", 440, 2.0)

# Clone it for multi-source playback
mc.audio.clone(player, "master_beep", "beep_left")
mc.audio.clone(player, "master_beep", "beep_right")

# Play clones at different locations
mc.audio.play3d(player, "beep_left", 100, 64, 200, 1.0, 1.0)
mc.audio.play3d(player, "beep_right", 110, 64, 200, 1.0, 1.0)
```

##### `unload(target, audioId)`

**Function**: Unload audio and free memory.

**Parameters**:

| Parameter | Type | Description |
|-----------|------|-------------|
| target | str | Player name |
| audioId | str | Audio ID |

**Example**:
```python
from mc import Minecraft

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]

# Unload after use
mc.audio.stop(player, "music")
mc.audio.unload(player, "music")

# Batch unload
audioIds = ["sound1", "sound2", "sound3"]
for aid in audioIds:
    mc.audio.unload(player, aid)
```

---

#### ▶️ Playback Control Functions

##### `play(target, audioId, volume, loop)`

**Function**: Normal 2D playback (no spatial effects, follows player). Used for BGM or UI sounds.

**Parameters**:

| Parameter | Type | Description | Default |
|-----------|------|-------------|---------|
| target | str | Player name | Required |
| audioId | str | Loaded audio ID | Required |
| volume | float | Volume (0.0 - 1.0) | 1.0 |
| loop | bool | Whether to loop | False |

**Example**:
```python
from mc import Minecraft
import time

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]

# Load audio
mc.audio.generateTone(player, "beep", 440, 2.0)
time.sleep(1.0)

# Normal playback
mc.audio.play(player, "beep")

# Set volume
mc.audio.play(player, "beep", volume=0.5)

# Loop playback
mc.audio.play(player, "beep", volume=0.8, loop=True)

# Stop after 3 seconds
time.sleep(3)
mc.audio.stop(player, "beep")
```

##### `play3d(target, audioId, x, y, z, volume, rolloff, loop, dimension, offset)`

**Function**: 3D spatial audio playback at a fixed location.

**Parameters**:

| Parameter | Type | Description | Default |
|-----------|------|-------------|---------|
| target | str | Player name | Required |
| audioId | str | Loaded audio ID | Required |
| x, y, z | float | Sound source world coordinates | Required |
| volume | float | Volume (0.0 - 1.0) | 1.0 |
| rolloff | float | Distance attenuation factor | 1.0 |
| loop | bool | Whether to loop | False |
| dimension | str | Dimension ID (e.g. `minecraft:the_nether`). `""` = auto. | `""` |
| offset | float | Start playback from N seconds | 0.0 |

**Rolloff Parameter**:

| Value | Effect |
|-------|--------|
| 0.5 | Slow attenuation (audible from far) |
| 1.0 | Normal attenuation |
| 2.0 | Fast attenuation (only audible nearby) |

**Example**:
```python
from mc import Minecraft
import time

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]

# Get player position
pos = mc.getPlayerPos(player)

# Play 10 blocks in front of player
mc.audio.generateTone(player, "front", 500, 5.0)
time.sleep(1.0)

front = pos.forward(10)
mc.audio.play3d(player, "front", front.x, front.y, front.z, 1.0, 1.0)
x, y, z = front.x, front.y, front.z
for sound_id in ("sound", "ambient", "whisper"):
    mc.audio.clone(player, "front", sound_id)

# Play at fixed coordinates
mc.audio.play3d(player, "sound", 100, 64, 200, 0.8, 0.5)

# Slow attenuation (audible from far)
mc.audio.play3d(player, "ambient", x, y, z, 1.0, 0.3)

# Fast attenuation (only audible nearby)
mc.audio.play3d(player, "whisper", x, y, z, 1.0, 2.0)
```

##### `playAt(audioId, x, y, z, radius=32, volume=1.0)`

Play a loaded sound at `x, y, z` for players within `radius` blocks. Use `volume` to set the gain.

##### `playOnScreen(audioId, screenId, volume=1.0, loop=False)`

Play a loaded sound at the screen with the given ID. When several walls share an ID, each player hears the nearest one in their dimension.

```python
from mc import Minecraft

mc = Minecraft()
mc.audio.generateTone("@a", "screen_beep", 440, 1.0)
mc.audio.playOnScreen("screen_beep", 1, volume=0.5)
```

##### `pause(target, audioId)`

**Function**: Pause playback.

**Example**:
```python
from mc import Minecraft
import time

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]
mc.audio.generateTone(player, "music", 440, 4.0)

mc.audio.play(player, "music", loop=True)
time.sleep(5)

# Pause
mc.audio.pause(player, "music")
time.sleep(2)

# Resume playback
mc.audio.play(player, "music")
```

##### `stop(target, audioId)`

**Function**: Stop playback (resets progress).

**Example**:
```python
from mc import Minecraft
import time

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]
mc.audio.generateTone(player, "music", 440, 4.0)

mc.audio.play(player, "music", loop=True)
time.sleep(10)

# Stop
mc.audio.stop(player, "music")
```

##### `reset()`

Stop and unload all audio for all players. To release one clip, use `unload` instead.

---

#### 🎛️ Audio Property Functions

##### `setVolume(target, audioId, volume)`

**Function**: Dynamically adjust volume of a playing audio.

**Parameters**:

| Parameter | Type | Description |
|-----------|------|-------------|
| target | str | Player name |
| audioId | str | Audio ID |
| volume | float | Volume (0.0 - 1.0) |

**Example**:
```python
from mc import Minecraft
import time

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]
mc.audio.generateTone(player, "music", 440, 4.0)

mc.audio.play(player, "music")

# Volume fade
for v in [1.0, 0.8, 0.6, 0.4, 0.2, 0.0]:
    mc.audio.setVolume(player, "music", v)
    time.sleep(0.5)
```

##### `setPosition(target, audioId, x, y, z)`

**Function**: Update 3D sound source position (for moving sound sources).

**Parameters**:

| Parameter | Type | Description |
|-----------|------|-------------|
| target | str | Player name |
| audioId | str | Audio ID |
| x, y, z | float | New world coordinates |

**Example**:
```python
from mc import Minecraft
import math
import time

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]
pos = mc.getPlayerPos(player)
mc.audio.generateTone(player, "moving", 440, 6.0)

# Play 3D sound effect
mc.audio.play3d(player, "moving", pos.x + 10, pos.y, pos.z, 1.0, 0.5)

# Make sound source circle around player
for i in range(60):
    angle = i * 0.1
    x = pos.x + 10 * math.cos(angle)
    z = pos.z + 10 * math.sin(angle)
    mc.audio.setPosition(player, "moving", x, pos.y, z)
    time.sleep(0.1)
```

##### `syncProgress(audioId, progress)`

**Function**: Manually sync the server-side playback timer. Useful for long videos to correct audio drift.

**Parameters**:

| Parameter | Type | Description |
|-----------|------|-------------|
| audioId | str | Audio ID |
| progress | float | Current timestamp in seconds |

---

#### ⚠️ Important Notes

1.  **Loading Wait Time**: Audio loading takes time (network transfer). For large files (>5MB), use `time.sleep(2.0)` or more before calling `play` or `clone`.
2.  **Resource Release**: Always `unload` audio IDs when they are no longer needed to free up client RAM.
3.  **Unique Audio ID**: Using an existing ID will overwrite the previous audio data associated with it.
4.  **WAV Format**: The library supports PCM WAV. Compressed WAVs are not supported directly.
5.  **Target Parameter**:
    *   `"PlayerName"` - Specific player.
    *   `""` - First player in the list.
    *   `"@a"` - All online players.

---

#### 🔧 Quick Reference

```python
from mc import Minecraft

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]
pos = mc.getPlayerPos(player)
x, y, z = pos.x, pos.y, pos.z
new_x, new_y, new_z = x + 1, y, z

# 1. Generate/Load
mc.audio.generateTone(player, "id", frequency=440, duration=2.0)
# OR
# mc.audio.loadWav(player, "id", "file.wav")

# 2. Play
# 2D BGM
mc.audio.play(player, "id", volume=1.0, loop=False)
# 3D Positional
mc.audio.play3d(player, "id", x, y, z, volume=1.0, rolloff=1.0)

# 3. Control
mc.audio.setVolume(player, "id", 0.5)
mc.audio.setPosition(player, "id", new_x, new_y, new_z)
mc.audio.pause(player, "id")
mc.audio.stop(player, "id")

# 4. Cleanup
mc.audio.unload(player, "id")
```

---

### class `Vec3`
Represents a 3D vector/coordinate.
*   **properties**: `x`,`y`,`z`.
*   **Methods**:
    *   **Vec3.length()**: Returns vector length.

---

### class `PlayerPos`
**Inherits Vec3** Represents player position with rotation.
*   **properties**: `x`,`y`,`z`,`yaw`,`pitch`.
*   **Methods**:
    *   **PlayerPos.forward(distance=1.0)**: Returns a new `Vec3` position at `distance` blocks ahead of the player's view.

---

### class `ScreenLocation`
Represents the location of a screen or audio source, including dimension information.
*   **properties**: `x`, `y`, `z`, `dimension`.
*   **Constructor**: `ScreenLocation(x, y, z, dimension="minecraft:overworld")`

---

### Class `IOManager`

Provides interaction with the IO blocks (redstone control). All functions are accessed via `mc.io`.

#### `IOManager.write(channel_id, value)`
Send a signal to an IO block (Input Mode).
*   **channel_id**: Int ID of the target IO channel.
*   **value**: Can be an `int` (0-15) for analog signal strength, or `bool` (True=15, False=0) for digital signal.

#### `IOManager.read(channel_id)`
Read the current signal strength from an IO block (Output Mode).
*   **channel_id**: Int ID of the target IO channel.
*   **return**: Int signal strength (0-15).

#### `IOManager.pollUpdates()`
Read channel changes without consuming block clicks. Requires MCAPIBridge Beta-1.0.2 or later.
*   **return**　A list of `(channel_id, power)` pairs since the previous call.

#### `IOManager.isHigh(channel_id, threshold=7)`
Check if the signal on a channel is considered "High".
*   **channel_id**: Int ID.
*   **threshold**: Int threshold value (default 7).
*   **return**: Bool True if signal > threshold.

#### `IOManager.isLow(channel_id, threshold=7)`
Check if the signal on a channel is considered "Low".
*   **channel_id**: Int ID.
*   **threshold**: Int threshold value (default 7).
*   **return**: Bool True if signal <= threshold.

#### `IOManager.config(x, y, z, channel_id, mode, dimension="")`
Reconfigure an existing IO Block (set ID and Mode).
*   **x, y, z**: Int coordinates of the block.
*   **channel_id**: Int new Channel ID.
*   **mode**: String or Bool mode.
    *   `"in"`, `"input"`, `False`: Input Mode (Python controls MC redstone).
    *   `"out"`, `"output"`, `True`: Output Mode (MC redstone triggers Python).
*   **dimension**: (Optional) String dimension or player ID. Defaults to empty string (follows player).
