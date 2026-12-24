# MCAPIBridge Python 库

#### [English](README.MD) | 简体中文 | [繁體中文（香港）](README_zh_HK.MD) | [繁體中文（台灣）](README_zh_TW.MD) | [日本語](README_ja_JP.MD) | [한국어](README_ko_KR.MD)

MCAPIBridge 是一款使用 Fabric 或 Forge 加载的 Minecraft 模组。你可以通过这个库用 Python 连接并控制 Minecraft。

## 快速开始

### 安装
请确保已加载 MCAPIBridge 模组。

**请使用最新版桥接库。本说明对应 Python 库 0.5.0。**

使用 pip 安装。
```sh
pip install mcapibridge
```
下面是一个简单的连接示例。
```python
from mc import Minecraft
import time

# 默认主机为 localhost，端口为 4711
# 可使用 mc = Minecraft(host=YOURIP, port=YOURPORT) 指定地址和端口
mc = Minecraft()

# 发送一条消息
mc.postToChat("§aHello, Minecraft! Python is here.")
```

---

## 类

### `Minecraft` 类

#### 连接

##### `Minecraft(host="localhost", port=4711)`
连接到指定主机和端口上的桥接服务。

##### `Minecraft.close()`
关闭连接。使用 `with Minecraft() as mc:` 时，代码块结束后会自动关闭连接。

#### 基本方法

##### `Minecraft.postToChat(msg)`
向聊天栏发送消息。
*   **msg**　消息字符串，支持 `§` 格式代码。详情可查阅 Minecraft Wiki。

##### `Minecraft.runCommand(cmd)`
以服务器身份执行命令。
*   **cmd**　命令字符串，开头省略 `/`。

例如 `mc.runCommand("time set day")`。

---

#### 世界操作

##### `Minecraft.setBlock(x, y, z, block_id, dimension=None)`
在指定位置放置方块。
*   **x, y, z**　整数坐标。
*   **block_id**　方块 ID 字符串。原版方块可省略 `minecraft:`，如 `"stone"`、`"diamond_block"`。也支持其他命名空间。
*   **dimension**　可选字符串，指定目标维度或玩家名。

##### `Minecraft.getBlock(x, y, z, dimension=None)`
获取指定坐标的方块 ID。
*   **x, y, z**　整数坐标。
*   **dimension**　可选字符串，指定目标维度或玩家名。
*   **返回值**　方块 ID 字符串，例如 `"minecraft:grass_block"`。

##### `Minecraft.spawnEntity(x, y, z, entity_id, yaw=0.0, pitch=0.0, dimension=None)`
在指定位置生成实体。
*   **entity_id**　实体类型 ID 字符串。原版实体可省略 `minecraft:`，如 `"zombie"`、`"pig"`、`"lightning_bolt"`。也支持其他命名空间。
*   **yaw**　可选的水平旋转角度，单位为度。
*   **pitch**　可选的垂直旋转角度，单位为度。
*   **dimension**　可选字符串，指定目标维度或玩家名。
*   **返回值**　生成的实体 ID，失败时为 `-1`。

##### `Minecraft.setEntityVelocity(entity_id, vx, vy, vz)`
设置实体的速度。
*   **entity_id**　实体的整数 ID。
*   **vx, vy, vz**　三个方向的速度分量，使用浮点数。

##### `Minecraft.setEntityNoGravity(entity_id, enable=True)`
为指定实体开启或关闭重力。
*   **entity_id**　实体的整数 ID。

##### `Minecraft.getEntities(x, y, z, radius=10, dimension=None)`
获取指定坐标附近的实体。
*   **x, y, z**　浮点坐标。
*   **radius**　搜索半径，使用浮点数。
*   **dimension**　可选字符串，指定目标维度或玩家名。
*   **返回值**　字典列表，例如 `[{'id': 123, 'type': 'minecraft:zombie', 'pos': Vec3}, ...]`。

##### `Minecraft.spawnParticle(x, y, z, particle_id, count=10, dx=0.0, dy=0.0, dz=0.0, speed=0.0, dimension=None)`
在指定位置生成粒子。
*   **particle_id**　粒子 ID 字符串。原版粒子可省略 `minecraft:`，如 `"flame"`、`"heart"`。也支持其他命名空间。
*   **count**　粒子数量，使用整数。
*   **dx, dy, dz**　可选的浮点扩散范围。当 `count=0` 时，表示方向向量。
*   **speed**　可选的粒子速度，使用浮点数。
*   **dimension**　可选字符串，指定目标维度或玩家名。

##### `Minecraft.setSign(x, y, z, line1="", line2="", line3="", line4="", dimension=None)`
设置告示牌上的文字。
*   **x, y, z**　整数坐标。
*   **line1-4**　各行文字，使用字符串。
*   **dimension**　可选字符串，指定目标维度或玩家名。

**指定位置必须已经放置告示牌。**

##### `Minecraft.lookAt(target, x, y, z)`
让玩家或实体看向指定坐标。
*   **target**　玩家名或实体 ID。
*   **x, y, z**　要看向的坐标。
*   *示例*　`mc.lookAt("Steve", 0, 100, 0)` 让 Steve 看向坐标 (0, 100, 0)。

##### `Minecraft.setEntityNbt(entity_id, nbt_string)`
使用 SNBT 直接修改实体的 NBT 数据。
*   **entity_id**　实体的整数 ID。
*   **nbt_string**　有效的 SNBT 字符串，例如 `"{NoAI:1b, Glowing:1b}"`。
*   *注意*　可用于修改属性。例如在 1.20.6 中用 `{Attributes:[{Name:"generic.scale",Base:2.0d}]}` 设置大小。

##### `Minecraft.setBlockNbt(x, y, z, nbt_string, dimension=None)`
修改方块实体的 NBT 数据。
*   **x, y, z**　整数坐标。
*   **nbt_string**　有效的 SNBT 字符串。

---

#### 屏幕操作

##### `Minecraft.updateScreen(screen_id, image_data, target="@a")`
更新自定义屏幕方块的显示内容。
*   **screen_id**　目标屏幕的整数 ID，可在游戏中右键点击屏幕进行设置。
*   **image_data**　使用 Base64 编码的 JPG 或 PNG 图片字符串。
*   **target**　玩家名，`"@a"` 表示所有玩家。

##### `Minecraft.supportsScreenFrames()`
当前连接支持二进制图像帧时返回 `True`。

##### `Minecraft.updateScreenBytes(screen_id, image_data, target="@a")`
发送 JPG 或 PNG 字节数据，旧版自动回退到 Base64。
*   **screen_id**　游戏中设置的屏幕 ID。
*   **image_data**　编码后的图片字节，最大为 16 MiB。每边最多 4096 像素。
*   **target**　玩家名，`"@a"` 表示所有玩家。

```python
from pathlib import Path
from mc import Minecraft

with Minecraft() as mc:
    mc.updateScreenBytes(1, Path("picture.jpg").read_bytes())
```

##### `Minecraft.getScreenLocations(screen_id)`
获取指定 ID 的所有屏幕在世界中的坐标。
*   **screen_id**　屏幕的整数 ID。
*   **返回值**　`ScreenLocation` 对象列表。每个对象包含 `x`、`y`、`z` 坐标和 `dimension` 属性。

##### `Minecraft.registerScreen(screen_id, x, y, z, dimension="")`
手动注册屏幕位置，适用于脚本创建的屏幕。
*   **screen_id**　屏幕的整数 ID。
*   **x, y, z**　屏幕中心的浮点坐标。
*   **dimension**　可选的维度 ID 字符串，如 `"minecraft:the_nether"`。默认值为空字符串，由当前环境决定维度。

##### `Minecraft.createScreenWall(start_x, start_y, start_z, width, height, axis='x', screen_id=1, dimension="")`
自动搭建并注册屏幕墙。
*   **start_x, start_y, start_z**　起点的整数坐标。
*   **width**　屏幕宽度，单位为格，使用整数。
*   **height**　屏幕高度，单位为格，使用整数。
*   **axis**　字符串 `'x'` 表示东西向，`'z'` 表示南北向。
*   **screen_id**　为屏幕分配的整数 ID。
*   **dimension**　可选的维度 ID 字符串，默认为空。

##### 视频播放

安装 FFmpeg 和 FFprobe，确保可以通过 `PATH` 调用它们。在游戏中搭建一面矩形屏幕墙，右键设置屏幕 ID 为 `1`。在视频所在的目录运行以下命令。

```sh
python -m mc.video "movie.mp4" --screen 1 --size 1920x1080 --fps 60 --audio
```

*   **`--size`**　按原始宽高比缩放到指定尺寸。
*   **`--fps`**　设置帧率上限。片源帧率较低时保留原帧率。
*   **`--audio`**　在屏幕处播放音轨。示例 `28_ScreenShowVideoWithMultiScreens.py` 默认开启此选项。

---

#### 信息查询

##### `Minecraft.getOnlinePlayers()`
获取在线玩家列表。
*   **返回值**　字典列表，例如 `[{'name': 'Steve', 'id': 123}, ...]`。

##### `Minecraft.getPlayerPos(target="")`
获取玩家的位置、偏航角和俯仰角。
*   **target**　玩家名字符串。
*   **返回值**　`PlayerPos` 对象，包含浮点坐标 `x`、`y`、`z` 和角度 `yaw`、`pitch`。

##### `Minecraft.getPlayerEntityId(name)`
根据玩家名获取玩家的实体 ID。
*   **name**　玩家名字符串。
*   **返回值**　整数 ID，找不到时返回 `None`。

##### `Minecraft.getPlayerName(entity_id)`
根据实体 ID 获取玩家名。
*   **entity_id**　实体的整数 ID。
*   **返回值**　玩家名字符串，找不到时返回 `None`。

##### `Minecraft.getPlayerDetails(target="")`
获取玩家的详细信息。
*   **target**　玩家名字符串。
*   **返回值**　包含以下字段的字典。
    *   `name`　玩家名（字符串）
    *   `id`　实体 ID（整数）
    *   `mode`　游戏模式（字符串）
    *   `health`　生命值（浮点数）
    *   `max_health`　生命值上限（浮点数）
    *   `food`　饥饿值（整数）
    *   `held_item`　手持物品 ID（字符串）
    *   `held_count`　手持物品数量（整数）

---

#### 状态设置

##### `Minecraft.setHealth(target, amount)`
设置玩家的生命值。
*   **target**　玩家名字符串。
*   **amount**　生命值，使用浮点数。

##### `Minecraft.setFood(target, amount)`
设置玩家的饥饿值。
*   **target**　玩家名字符串。
*   **amount**　饥饿值，取 0 至 20 的整数。

##### `Minecraft.giveEffect(target, effect_name, duration_sec=30, amplifier=1)`
为玩家施加状态效果。
*   **effect_name**　效果 ID 字符串，如 `"speed"`、`"night_vision"`。
*   **duration_sec**　持续秒数，使用整数。
*   **amplifier**　效果增幅值，使用整数。

##### `Minecraft.setFlying(target, allow_flight=True, is_flying=True)`
允许玩家在生存模式下飞行。
*   **target**　玩家名字符串。

##### `Minecraft.setFlySpeed(target, speed=0.05)`
设置飞行速度。
*   **target**　玩家名字符串。
*   **speed**　速度为浮点数，默认为 0.05。

##### `Minecraft.setWalkSpeed(target, speed=0.1)`
设置行走速度。
*   **target**　玩家名字符串。
*   **speed**　速度为浮点数，默认为 0.1。

##### `Minecraft.setGodMode(target, enable=True)`
开启无敌模式。
*   **target**　玩家名字符串。

---

#### 物品栏操作

##### `Minecraft.getInventory(target="")`
获取玩家的物品栏。
*   **返回值**　字典列表，每项的格式为 `{'slot': slot_number, 'id': item_ID, 'count': item_count}`。

##### `Minecraft.give(target, item_id, count=1)`
给予玩家物品。
*   **item_id**　物品 ID 字符串。
*   **count**　物品数量，使用整数。

##### `Minecraft.clearInventory(target, item_id="")`
清空物品栏或移除指定物品。
*   **target**　玩家名字符串。
*   **item_id**　物品 ID 字符串。

---

#### 传送

##### `Minecraft.teleport(x, y, z, target="")`
传送玩家。
*   **x, y, z**　目标坐标 `x`、`y`、`z`。
*   **target**　玩家名或玩家的实体 ID。

##### `Minecraft.teleportEntity(entity_id, x, y, z)`
传送实体。
*   **entity_id**　实体的整数 ID。

---

#### 事件

##### `Minecraft.pollBlockHits()`
获取点击事件。
*   **返回值**　`BlockHit` 对象列表，例如 `[BlockHit1, BlockHit2, ...]`。
    * **pos**　`Vec3` 坐标对象
        * 浮点数 x
        * 浮点数 y
        * 浮点数 z
    * **face**　点击的方块面编号（整数）。
    * **entityId**　发起点击的玩家实体 ID（整数）。
    * **action**　整数动作码。1 为左键，2 为右键，101 至 105 对应游戏设置中绑定的宏按键。
    * **type**　动作类型字符串，如 `"LEFT_CLICK"`、`"RIGHT_CLICK"` 或 `"KEY_MACRO_1"` 至 `"KEY_MACRO_5"`。

##### `Minecraft.pollChatPosts()`
获取玩家聊天事件。
*   **返回值**　`ChatPost` 对象列表，例如 `[ChatPost1, ChatPost2, ...]`。
    * **name**　玩家名字符串。
    * **message**　消息内容字符串。

---

#### 辅助方法

##### `Minecraft.getDirectionVector(target="")`
根据玩家的朝向计算方向向量，可用于发射抛射物。
*   **target**　玩家名或玩家的实体 ID。
*   **返回值**　归一化的 `Vec3` 方向向量。

---

### 📚 AudioManager 类

所有音频功能都通过 `mc.audio` 访问。

下面的示例使用第一名在线玩家。请先进入世界，并将 WAV 文件路径换成你自己的路径。

```python
from mc import Minecraft

mc = Minecraft()
# 通过 mc.audio 访问音频功能
```

---

#### 🎵 音频加载与管理

##### `generateTone(target, audioId, frequency, duration, sampleRate)`

**功能**　生成正弦波音调并上传至客户端。

**参数**

| 参数 | 类型 | 说明 | 默认值 |
|-----------|------|-------------|---------|
| target | str | 玩家名，`""` 表示第一名玩家，`"@a"` 表示所有在线玩家 | 必填 |
| audioId | str | 音频的唯一标识符（自定义名称） | 必填 |
| frequency | float | 频率（Hz） | 440 |
| duration | float | 持续时间（秒） | 1.0 |
| sampleRate | int | 采样率 | 44100 |

**示例**
```python
from mc import Minecraft

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]

# 生成 A4 音调（440 Hz），持续 2 秒
mc.audio.generateTone(player, "beep", 440, 2.0)

# 生成高音 C（523 Hz），持续 1 秒
mc.audio.generateTone(player, "highC", 523, 1.0)

# 为所有玩家生成音调
mc.audio.generateTone("@a", "alarm", 880, 3.0)

# 为第一名玩家生成音调
mc.audio.generateTone("", "tone", 440, 1.0)
```

**常用频率参考**

| 音符 | 频率（Hz） |
|------|----------------|
| C4（中央 C） | 262 |
| D4 | 294 |
| E4 | 330 |
| F4 | 349 |
| G4 | 392 |
| A4 | 440 |
| B4 | 494 |
| C5 | 523 |
| A5 | 880 |

##### `loadWav(target, audioId, filepath)`

**功能**　将本地 WAV 文件加载到客户端。

**参数**

| 参数 | 类型 | 说明 |
|-----------|------|-------------|
| target | str | 玩家名 |
| audioId | str | 音频的唯一标识符 |
| filepath | str | 本地 WAV 文件路径 |

**支持的格式**
- 8 位或 16 位 PCM
- 单声道或立体声（立体声会自动转换为单声道，以支持 3D 空间定位）
- 采样率为 1 至 384000 Hz

- 每段音频转换为 16 位单声道 PCM 后最多为 128 MiB。

**示例**
```python
from mc import Minecraft

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]

# 加载音乐文件
mc.audio.loadWav(player, "bgm", "music/background.wav")

# 加载音效
mc.audio.loadWav(player, "explosion", "sounds/boom.wav")

# 为所有玩家加载音频
mc.audio.loadWav("@a", "victory", "sounds/win.wav")
```

**注意**
- 大文件会自动分块传输。
- 加载后请稍等片刻再播放。对于大文件，建议使用 `time.sleep(1.0)` 或等待更长时间。

##### `loadRaw(target, audioId, pcmData, sampleRate)`

**功能**　加载原始 PCM 音频数据（字节流）。

**参数**

| 参数 | 类型 | 说明 | 默认值 |
|-----------|------|-------------|---------|
| target | str | 玩家名 | 必填 |
| audioId | str | 音频的唯一标识符 | 必填 |
| pcmData | bytes | 16 位有符号整数 PCM 数据 | 必填 |
| sampleRate | int | 采样率 | 44100 |

**示例**
```python
from mc import Minecraft
import struct
import math

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]

# 手动生成音频数据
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

**功能**　克隆已有音源。多个音源复用同一份音频缓冲区，节省带宽和内存，适合多扬声器播放。

**参数**

| 参数 | 类型 | 说明 |
|-----------|------|-------------|
| target | str | 玩家名 |
| source_id | str | 已加载音频的 ID |
| new_id | str | 新音源的 ID |

**示例**
```python
from mc import Minecraft

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]

# 只需加载一次
mc.audio.generateTone(player, "master_beep", 440, 2.0)

# 克隆音源以便同时播放
mc.audio.clone(player, "master_beep", "beep_left")
mc.audio.clone(player, "master_beep", "beep_right")

# 在不同位置播放两个克隆音源
mc.audio.play3d(player, "beep_left", 100, 64, 200, 1.0, 1.0)
mc.audio.play3d(player, "beep_right", 110, 64, 200, 1.0, 1.0)
```

##### `unload(target, audioId)`

**功能**　卸载音频并释放内存。

**参数**

| 参数 | 类型 | 说明 |
|-----------|------|-------------|
| target | str | 玩家名 |
| audioId | str | 音频 ID |

**示例**
```python
from mc import Minecraft

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]

# 使用完毕后卸载
mc.audio.stop(player, "music")
mc.audio.unload(player, "music")

# 批量卸载
audioIds = ["sound1", "sound2", "sound3"]
for aid in audioIds:
    mc.audio.unload(player, aid)
```

---

#### ▶️ 播放控制

##### `play(target, audioId, volume, loop)`

**功能**　播放跟随玩家的 2D 音频，无空间定位效果。适用于背景音乐或界面音效。

**参数**

| 参数 | 类型 | 说明 | 默认值 |
|-----------|------|-------------|---------|
| target | str | 玩家名 | 必填 |
| audioId | str | 已加载的音频 ID | 必填 |
| volume | float | 音量（0.0 至 1.0） | 1.0 |
| loop | bool | 是否循环播放 | False |

**示例**
```python
from mc import Minecraft
import time

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]

# 加载音频
mc.audio.generateTone(player, "beep", 440, 2.0)
time.sleep(1.0)

# 普通播放
mc.audio.play(player, "beep")

# 设置音量
mc.audio.play(player, "beep", volume=0.5)

# 循环播放
mc.audio.play(player, "beep", volume=0.8, loop=True)

# 3 秒后停止
time.sleep(3)
mc.audio.stop(player, "beep")
```

##### `play3d(target, audioId, x, y, z, volume, rolloff, loop, dimension, offset)`

**功能**　在固定位置播放 3D 空间音频。

**参数**

| 参数 | 类型 | 说明 | 默认值 |
|-----------|------|-------------|---------|
| target | str | 玩家名 | 必填 |
| audioId | str | 已加载的音频 ID | 必填 |
| x, y, z | float | 音源的世界坐标 | 必填 |
| volume | float | 音量（0.0 至 1.0） | 1.0 |
| rolloff | float | 距离衰减系数 | 1.0 |
| loop | bool | 是否循环播放 | False |
| dimension | str | 维度 ID（例如 `minecraft:the_nether`），`""` 表示自动判断。 | `""` |
| offset | float | 从第 N 秒开始播放 | 0.0 |

**距离衰减系数**

| 数值 | 效果 |
|-------|--------|
| 0.5 | 衰减较慢，远处也能听见 |
| 1.0 | 正常衰减 |
| 2.0 | 衰减较快，只有近处才能听见 |

**示例**
```python
from mc import Minecraft
import time

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]

# 获取玩家位置
pos = mc.getPlayerPos(player)

# 在玩家前方 10 格处播放
mc.audio.generateTone(player, "front", 500, 5.0)
time.sleep(1.0)

front = pos.forward(10)
mc.audio.play3d(player, "front", front.x, front.y, front.z, 1.0, 1.0)
x, y, z = front.x, front.y, front.z
for sound_id in ("sound", "ambient", "whisper"):
    mc.audio.clone(player, "front", sound_id)

# 在固定坐标处播放
mc.audio.play3d(player, "sound", 100, 64, 200, 0.8, 0.5)

# 衰减较慢，远处也能听见
mc.audio.play3d(player, "ambient", x, y, z, 1.0, 0.3)

# 衰减较快，只有近处才能听见
mc.audio.play3d(player, "whisper", x, y, z, 1.0, 2.0)
```

##### `playAt(audioId, x, y, z, radius=32, volume=1.0)`

在 `x, y, z` 处播放已加载的音频。半径 `radius` 格内的玩家可以听见，`volume` 用于设置音量。

##### `playOnScreen(audioId, screenId, volume=1.0, loop=False)`

在指定 ID 的屏幕处播放已加载的声音。如果多面屏幕共用同一 ID，每位玩家会听到所在维度中距离自己最近的那一面。

```python
from mc import Minecraft

mc = Minecraft()
mc.audio.generateTone("@a", "screen_beep", 440, 1.0)
mc.audio.playOnScreen("screen_beep", 1, volume=0.5)
```

##### `pause(target, audioId)`

**功能**　暂停播放。

**示例**
```python
from mc import Minecraft
import time

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]
mc.audio.generateTone(player, "music", 440, 4.0)

mc.audio.play(player, "music", loop=True)
time.sleep(5)

# 暂停
mc.audio.pause(player, "music")
time.sleep(2)

# 继续播放
mc.audio.play(player, "music")
```

##### `stop(target, audioId)`

**功能**　停止播放并重置进度。

**示例**
```python
from mc import Minecraft
import time

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]
mc.audio.generateTone(player, "music", 440, 4.0)

mc.audio.play(player, "music", loop=True)
time.sleep(10)

# 停止
mc.audio.stop(player, "music")
```

##### `reset()`

停止并卸载所有玩家的全部音频。只需释放一段音频时，请使用 `unload`。

---

#### 🎛️ 音频属性

##### `setVolume(target, audioId, volume)`

**功能**　动态调整正在播放的音频音量。

**参数**

| 参数 | 类型 | 说明 |
|-----------|------|-------------|
| target | str | 玩家名 |
| audioId | str | 音频 ID |
| volume | float | 音量（0.0 至 1.0） |

**示例**
```python
from mc import Minecraft
import time

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]
mc.audio.generateTone(player, "music", 440, 4.0)

mc.audio.play(player, "music")

# 音量淡出
for v in [1.0, 0.8, 0.6, 0.4, 0.2, 0.0]:
    mc.audio.setVolume(player, "music", v)
    time.sleep(0.5)
```

##### `setPosition(target, audioId, x, y, z)`

**功能**　更新 3D 音源的位置，适用于移动音源。

**参数**

| 参数 | 类型 | 说明 |
|-----------|------|-------------|
| target | str | 玩家名 |
| audioId | str | 音频 ID |
| x, y, z | float | 新的世界坐标 |

**示例**
```python
from mc import Minecraft
import math
import time

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]
pos = mc.getPlayerPos(player)
mc.audio.generateTone(player, "moving", 440, 6.0)

# 播放 3D 音效
mc.audio.play3d(player, "moving", pos.x + 10, pos.y, pos.z, 1.0, 0.5)

# 让音源围绕玩家移动
for i in range(60):
    angle = i * 0.1
    x = pos.x + 10 * math.cos(angle)
    z = pos.z + 10 * math.sin(angle)
    mc.audio.setPosition(player, "moving", x, pos.y, z)
    time.sleep(0.1)
```

##### `syncProgress(audioId, progress)`

**功能**　手动同步服务端的播放计时器，校正长视频中音频与画面的时间偏差。

**参数**

| 参数 | 类型 | 说明 |
|-----------|------|-------------|
| audioId | str | 音频 ID |
| progress | float | 当前播放时间（秒） |

---

#### ⚠️ 注意事项

1.  **加载等待时间**　传输音频需要时间。文件较大（超过 5 MB）时，建议在调用 `play` 或 `clone` 前使用 `time.sleep(2.0)` 或等待更长时间。
2.  **释放资源**　不再使用某个音频 ID 时，请调用 `unload` 释放客户端内存。
3.  **音频 ID 的唯一性**　使用已有 ID 会覆盖对应的音频数据。
4.  **WAV 格式**　支持 PCM WAV，无法直接读取压缩格式的 WAV 文件。
5.  **目标玩家参数**
    *   `"PlayerName"` 表示指定玩家。
    *   `""` 表示列表中的第一名玩家。
    *   `"@a"` 表示所有在线玩家。

---

#### 🔧 快速参考

```python
from mc import Minecraft

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]
pos = mc.getPlayerPos(player)
x, y, z = pos.x, pos.y, pos.z
new_x, new_y, new_z = x + 1, y, z

# 1. 生成或加载音频
mc.audio.generateTone(player, "id", frequency=440, duration=2.0)
# 也可改用 WAV 文件
# mc.audio.loadWav(player, "id", "file.wav")

# 2. 播放
# 2D 背景音乐
mc.audio.play(player, "id", volume=1.0, loop=False)
# 3D 定位音频
mc.audio.play3d(player, "id", x, y, z, volume=1.0, rolloff=1.0)

# 3. 控制
mc.audio.setVolume(player, "id", 0.5)
mc.audio.setPosition(player, "id", new_x, new_y, new_z)
mc.audio.pause(player, "id")
mc.audio.stop(player, "id")

# 4. 清理
mc.audio.unload(player, "id")
```

---

### `Vec3` 类
表示三维向量或坐标。
*   **属性**　`x`、`y`、`z`。
*   **方法**
    *   **Vec3.length()**　返回向量长度。

---

### `PlayerPos` 类
**继承自 Vec3。** 表示玩家的位置与朝向。
*   **属性**　`x`、`y`、`z`、`yaw`、`pitch`。
*   **方法**
    *   **PlayerPos.forward(distance=1.0)**　返回玩家视线前方 `distance` 格处的坐标，类型为 `Vec3`。

---

### `ScreenLocation` 类
表示屏幕或音源的位置，包含维度信息。
*   **属性**　`x`、`y`、`z`、`dimension`。
*   **构造方法**　`ScreenLocation(x, y, z, dimension="minecraft:overworld")`

---

### `IOManager` 类

通过 `mc.io` 与 IO 方块交互，控制红石信号。

#### `IOManager.write(channel_id, value)`
向处于输入模式的 IO 方块发送信号。
*   **channel_id**　目标 IO 通道的整数 ID。
*   **value**　可以使用 `int`（0 至 15）表示模拟信号强度，也可以用 `bool` 表示开关状态，`True` 为 15，`False` 为 0。

#### `IOManager.read(channel_id)`
读取处于输出模式的 IO 方块的当前信号强度。
*   **channel_id**　目标 IO 通道的整数 ID。
*   **返回值**　信号强度，取 0 至 15 的整数。

#### `IOManager.pollUpdates()`
读取 IO 通道变化，保留尚未读取的方块点击事件。需要 MCAPIBridge Beta-1.0.2 或更高版本。
*   **返回值**　自上次调用以来的 `(channel_id, power)` 元组列表。

#### `IOManager.isHigh(channel_id, threshold=7)`
判断通道信号是否为高电平。
*   **channel_id**　通道的整数 ID。
*   **threshold**　整数阈值，默认为 7。
*   **返回值**　当信号强度大于阈值时返回 `True`。

#### `IOManager.isLow(channel_id, threshold=7)`
判断通道信号是否为低电平。
*   **channel_id**　通道的整数 ID。
*   **threshold**　整数阈值，默认为 7。
*   **返回值**　当信号强度小于或等于阈值时返回 `True`。

#### `IOManager.config(x, y, z, channel_id, mode, dimension="")`
重新设置已有 IO 方块的通道 ID 和模式。
*   **x, y, z**　方块的整数坐标。
*   **channel_id**　新的通道 ID，使用整数。
*   **mode**　模式，使用字符串或布尔值。
    *   `"in"`, `"input"`, `False`　输入模式，由 Python 控制 MC 红石。
    *   `"out"`, `"output"`, `True`　输出模式，由 MC 红石触发 Python 事件。
*   **dimension**　可选的维度或玩家 ID 字符串。默认为空，跟随玩家所在维度。
