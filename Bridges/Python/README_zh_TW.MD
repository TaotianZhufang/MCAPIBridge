# MCAPIBridge Python 程式庫

#### [English](README.MD) | [简体中文](README_zh_CN.MD) | [繁體中文（香港）](README_zh_HK.MD) | 繁體中文（台灣） | [日本語](README_ja_JP.MD) | [한국어](README_ko_KR.MD)

MCAPIBridge 是一款使用 Fabric 或 Forge 載入的 Minecraft 模組。你可以透過這個程式庫用 Python 連線並控制 Minecraft。

## 快速開始

### 安裝
請確保已載入 MCAPIBridge 模組。

**請使用最新版橋接程式庫。本說明對應 Python 程式庫 0.5.0。**

使用 pip 安裝。
```sh
pip install mcapibridge
```
下面是一個簡單的連線範例。
```python
from mc import Minecraft
import time

# 預設主機為 localhost，連接埠為 4711
# 可使用 mc = Minecraft(host=YOURIP, port=YOURPORT) 指定位址和連接埠
mc = Minecraft()

# 發送一條訊息
mc.postToChat("§aHello, Minecraft! Python is here.")
```

---

## 類

### `Minecraft` 類

#### 連線

##### `Minecraft(host="localhost", port=4711)`
連線到指定主機和連接埠上的橋接服務。

##### `Minecraft.close()`
關閉連線。使用 `with Minecraft() as mc:` 時，程式碼塊結束後會自動關閉連線。

#### 基本方法

##### `Minecraft.postToChat(msg)`
向聊天欄發送訊息。
*   **msg**　訊息字串，支援 `§` 格式程式碼。詳情可查閱 Minecraft Wiki。

##### `Minecraft.runCommand(cmd)`
以伺服器身份執行指令。
*   **cmd**　指令字串，開頭省略 `/`。

例如 `mc.runCommand("time set day")`。

---

#### 世界操作

##### `Minecraft.setBlock(x, y, z, block_id, dimension=None)`
在指定位置放置方塊。
*   **x, y, z**　整數座標。
*   **block_id**　方塊 ID 字串。原版方塊可省略 `minecraft:`，如 `"stone"`、`"diamond_block"`。也支援其他命名空間。
*   **dimension**　可選字串，指定目標維度或玩家名。

##### `Minecraft.getBlock(x, y, z, dimension=None)`
取得指定座標的方塊 ID。
*   **x, y, z**　整數座標。
*   **dimension**　可選字串，指定目標維度或玩家名。
*   **回傳值**　方塊 ID 字串，例如 `"minecraft:grass_block"`。

##### `Minecraft.spawnEntity(x, y, z, entity_id, yaw=0.0, pitch=0.0, dimension=None)`
在指定位置產生實體。
*   **entity_id**　實體類型 ID 字串。原版實體可省略 `minecraft:`，如 `"zombie"`、`"pig"`、`"lightning_bolt"`。也支援其他命名空間。
*   **yaw**　可選的水平旋轉角度，單位為度。
*   **pitch**　可選的垂直旋轉角度，單位為度。
*   **dimension**　可選字串，指定目標維度或玩家名。
*   **回傳值**　產生的實體 ID，失敗時為 `-1`。

##### `Minecraft.setEntityVelocity(entity_id, vx, vy, vz)`
設定實體的速度。
*   **entity_id**　實體的整數 ID。
*   **vx, vy, vz**　三個方向的速度分量，使用浮點數。

##### `Minecraft.setEntityNoGravity(entity_id, enable=True)`
為指定實體開啟或關閉重力。
*   **entity_id**　實體的整數 ID。

##### `Minecraft.getEntities(x, y, z, radius=10, dimension=None)`
取得指定座標附近的實體。
*   **x, y, z**　浮點座標。
*   **radius**　搜索半徑，使用浮點數。
*   **dimension**　可選字串，指定目標維度或玩家名。
*   **回傳值**　字典清單，例如 `[{'id': 123, 'type': 'minecraft:zombie', 'pos': Vec3}, ...]`。

##### `Minecraft.spawnParticle(x, y, z, particle_id, count=10, dx=0.0, dy=0.0, dz=0.0, speed=0.0, dimension=None)`
在指定位置產生粒子。
*   **particle_id**　粒子 ID 字串。原版粒子可省略 `minecraft:`，如 `"flame"`、`"heart"`。也支援其他命名空間。
*   **count**　粒子數量，使用整數。
*   **dx, dy, dz**　可選的浮點擴散範圍。當 `count=0` 時，表示方向向量。
*   **speed**　可選的粒子速度，使用浮點數。
*   **dimension**　可選字串，指定目標維度或玩家名。

##### `Minecraft.setSign(x, y, z, line1="", line2="", line3="", line4="", dimension=None)`
設定告示牌上的文字。
*   **x, y, z**　整數座標。
*   **line1-4**　各行文字，使用字串。
*   **dimension**　可選字串，指定目標維度或玩家名。

**指定位置必須已經放置告示牌。**

##### `Minecraft.lookAt(target, x, y, z)`
讓玩家或實體看向指定座標。
*   **target**　玩家名或實體 ID。
*   **x, y, z**　要看向的座標。
*   *範例*　`mc.lookAt("Steve", 0, 100, 0)` 讓 Steve 看向座標 (0, 100, 0)。

##### `Minecraft.setEntityNbt(entity_id, nbt_string)`
使用 SNBT 直接修改實體的 NBT 資料。
*   **entity_id**　實體的整數 ID。
*   **nbt_string**　有效的 SNBT 字串，例如 `"{NoAI:1b, Glowing:1b}"`。
*   *注意*　可用於修改屬性。例如在 1.20.6 中用 `{Attributes:[{Name:"generic.scale",Base:2.0d}]}` 設定大小。

##### `Minecraft.setBlockNbt(x, y, z, nbt_string, dimension=None)`
修改方塊實體的 NBT 資料。
*   **x, y, z**　整數座標。
*   **nbt_string**　有效的 SNBT 字串。

---

#### 螢幕操作

##### `Minecraft.updateScreen(screen_id, image_data, target="@a")`
更新自訂螢幕方塊的顯示內容。
*   **screen_id**　目標螢幕的整數 ID，可在遊戲中右鍵點擊螢幕進行設定。
*   **image_data**　使用 Base64 編碼的 JPG 或 PNG 圖片字串。
*   **target**　玩家名，`"@a"` 表示所有玩家。

##### `Minecraft.supportsScreenFrames()`
目前連線支援二進位影像影格時回傳 `True`。

##### `Minecraft.updateScreenBytes(screen_id, image_data, target="@a")`
發送 JPG 或 PNG 位元組資料，舊版自動回退到 Base64。
*   **screen_id**　遊戲中設定的螢幕 ID。
*   **image_data**　編碼後的圖片位元組，最大為 16 MiB。每邊最多 4096 像素。
*   **target**　玩家名，`"@a"` 表示所有玩家。

```python
from pathlib import Path
from mc import Minecraft

with Minecraft() as mc:
    mc.updateScreenBytes(1, Path("picture.jpg").read_bytes())
```

##### `Minecraft.getScreenLocations(screen_id)`
取得指定 ID 的所有螢幕在世界中的座標。
*   **screen_id**　螢幕的整數 ID。
*   **回傳值**　`ScreenLocation` 物件清單。每個物件包含 `x`、`y`、`z` 座標和 `dimension` 屬性。

##### `Minecraft.registerScreen(screen_id, x, y, z, dimension="")`
手動註冊螢幕位置，適用於腳本創建的螢幕。
*   **screen_id**　螢幕的整數 ID。
*   **x, y, z**　螢幕中心的浮點座標。
*   **dimension**　可選的維度 ID 字串，如 `"minecraft:the_nether"`。預設值為空字串，由目前環境決定維度。

##### `Minecraft.createScreenWall(start_x, start_y, start_z, width, height, axis='x', screen_id=1, dimension="")`
自動搭建並註冊螢幕牆。
*   **start_x, start_y, start_z**　起點的整數座標。
*   **width**　螢幕寬度，單位為格，使用整數。
*   **height**　螢幕高度，單位為格，使用整數。
*   **axis**　字串 `'x'` 表示東西向，`'z'` 表示南北向。
*   **screen_id**　為螢幕分配的整數 ID。
*   **dimension**　可選的維度 ID 字串，預設為空。

##### 影片播放

安裝 FFmpeg 和 FFprobe，確保可以透過 `PATH` 呼叫它們。在遊戲中搭建一面矩形螢幕牆，右鍵設定螢幕 ID 為 `1`。在影片所在的目錄執行以下指令。

```sh
python -m mc.video "movie.mp4" --screen 1 --size 1920x1080 --fps 60 --audio
```

*   **`--size`**　按原始寬高比縮放到指定尺寸。
*   **`--fps`**　設定影格率上限。片源影格率較低時保留原影格率。
*   **`--audio`**　在螢幕處播放音軌。範例 `28_ScreenShowVideoWithMultiScreens.py` 預設開啟此選項。

---

#### 資訊查詢

##### `Minecraft.getOnlinePlayers()`
取得在線玩家清單。
*   **回傳值**　字典清單，例如 `[{'name': 'Steve', 'id': 123}, ...]`。

##### `Minecraft.getPlayerPos(target="")`
取得玩家的位置、偏航角和俯仰角。
*   **target**　玩家名字串。
*   **回傳值**　`PlayerPos` 物件，包含浮點座標 `x`、`y`、`z` 和角度 `yaw`、`pitch`。

##### `Minecraft.getPlayerEntityId(name)`
根據玩家名取得玩家的實體 ID。
*   **name**　玩家名字串。
*   **回傳值**　整數 ID，找不到時回傳 `None`。

##### `Minecraft.getPlayerName(entity_id)`
根據實體 ID 取得玩家名。
*   **entity_id**　實體的整數 ID。
*   **回傳值**　玩家名字串，找不到時回傳 `None`。

##### `Minecraft.getPlayerDetails(target="")`
取得玩家的詳細資訊。
*   **target**　玩家名字串。
*   **回傳值**　包含以下欄位的字典。
    *   `name`　玩家名（字串）
    *   `id`　實體 ID（整數）
    *   `mode`　遊戲模式（字串）
    *   `health`　生命值（浮點數）
    *   `max_health`　生命值上限（浮點數）
    *   `food`　飢餓值（整數）
    *   `held_item`　手持物品 ID（字串）
    *   `held_count`　手持物品數量（整數）

---

#### 狀態設定

##### `Minecraft.setHealth(target, amount)`
設定玩家的生命值。
*   **target**　玩家名字串。
*   **amount**　生命值，使用浮點數。

##### `Minecraft.setFood(target, amount)`
設定玩家的飢餓值。
*   **target**　玩家名字串。
*   **amount**　飢餓值，取 0 至 20 的整數。

##### `Minecraft.giveEffect(target, effect_name, duration_sec=30, amplifier=1)`
為玩家施加狀態效果。
*   **effect_name**　效果 ID 字串，如 `"speed"`、`"night_vision"`。
*   **duration_sec**　持續秒數，使用整數。
*   **amplifier**　效果增幅值，使用整數。

##### `Minecraft.setFlying(target, allow_flight=True, is_flying=True)`
允許玩家在生存模式下飛行。
*   **target**　玩家名字串。

##### `Minecraft.setFlySpeed(target, speed=0.05)`
設定飛行速度。
*   **target**　玩家名字串。
*   **speed**　速度為浮點數，預設為 0.05。

##### `Minecraft.setWalkSpeed(target, speed=0.1)`
設定行走速度。
*   **target**　玩家名字串。
*   **speed**　速度為浮點數，預設為 0.1。

##### `Minecraft.setGodMode(target, enable=True)`
開啟無敵模式。
*   **target**　玩家名字串。

---

#### 物品欄操作

##### `Minecraft.getInventory(target="")`
取得玩家的物品欄。
*   **回傳值**　字典清單，每項的格式為 `{'slot': slot_number, 'id': item_ID, 'count': item_count}`。

##### `Minecraft.give(target, item_id, count=1)`
給予玩家物品。
*   **item_id**　物品 ID 字串。
*   **count**　物品數量，使用整數。

##### `Minecraft.clearInventory(target, item_id="")`
清空物品欄或移除指定物品。
*   **target**　玩家名字串。
*   **item_id**　物品 ID 字串。

---

#### 傳送

##### `Minecraft.teleport(x, y, z, target="")`
傳送玩家。
*   **x, y, z**　目標座標 `x`、`y`、`z`。
*   **target**　玩家名或玩家的實體 ID。

##### `Minecraft.teleportEntity(entity_id, x, y, z)`
傳送實體。
*   **entity_id**　實體的整數 ID。

---

#### 事件

##### `Minecraft.pollBlockHits()`
取得點擊事件。
*   **回傳值**　`BlockHit` 物件清單，例如 `[BlockHit1, BlockHit2, ...]`。
    * **pos**　`Vec3` 座標物件
        * 浮點數 x
        * 浮點數 y
        * 浮點數 z
    * **face**　點擊的方塊面編號（整數）。
    * **entityId**　發起點擊的玩家實體 ID（整數）。
    * **action**　整數動作碼。1 為左鍵，2 為右鍵，101 至 105 對應遊戲設定中繫結的巨集按鍵。
    * **type**　動作類型字串，如 `"LEFT_CLICK"`、`"RIGHT_CLICK"` 或 `"KEY_MACRO_1"` 至 `"KEY_MACRO_5"`。

##### `Minecraft.pollChatPosts()`
取得玩家聊天事件。
*   **回傳值**　`ChatPost` 物件清單，例如 `[ChatPost1, ChatPost2, ...]`。
    * **name**　玩家名字串。
    * **message**　訊息內容字串。

---

#### 輔助方法

##### `Minecraft.getDirectionVector(target="")`
根據玩家的朝向計算方向向量，可用於發射拋射物。
*   **target**　玩家名或玩家的實體 ID。
*   **回傳值**　正規化的 `Vec3` 方向向量。

---

### 📚 AudioManager 類

所有音訊功能都透過 `mc.audio` 訪問。

下面的範例使用第一名在線玩家。請先進入世界，並將 WAV 檔案路徑換成你自己的路徑。

```python
from mc import Minecraft

mc = Minecraft()
# 透過 mc.audio 訪問音訊功能
```

---

#### 🎵 音訊載入與管理

##### `generateTone(target, audioId, frequency, duration, sampleRate)`

**功能**　產生正弦波音調並上傳至用戶端。

**參數**

| 參數 | 類型 | 說明 | 預設值 |
|-----------|------|-------------|---------|
| target | str | 玩家名，`""` 表示第一名玩家，`"@a"` 表示所有在線玩家 | 必填 |
| audioId | str | 音訊的唯一標識符（自訂名稱） | 必填 |
| frequency | float | 頻率（Hz） | 440 |
| duration | float | 持續時間（秒） | 1.0 |
| sampleRate | int | 取樣率 | 44100 |

**範例**
```python
from mc import Minecraft

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]

# 產生 A4 音調（440 Hz），持續 2 秒
mc.audio.generateTone(player, "beep", 440, 2.0)

# 產生高音 C（523 Hz），持續 1 秒
mc.audio.generateTone(player, "highC", 523, 1.0)

# 為所有玩家產生音調
mc.audio.generateTone("@a", "alarm", 880, 3.0)

# 為第一名玩家產生音調
mc.audio.generateTone("", "tone", 440, 1.0)
```

**常用頻率參考**

| 音符 | 頻率（Hz） |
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

**功能**　將本機 WAV 檔案載入到用戶端。

**參數**

| 參數 | 類型 | 說明 |
|-----------|------|-------------|
| target | str | 玩家名 |
| audioId | str | 音訊的唯一標識符 |
| filepath | str | 本機 WAV 檔案路徑 |

**支援的格式**
- 8 位或 16 位 PCM
- 單聲道或立體聲（立體聲會自動轉換為單聲道，以支援 3D 空間定位）
- 取樣率為 1 至 384000 Hz

- 每段音訊轉換為 16 位單聲道 PCM 後最多為 128 MiB。

**範例**
```python
from mc import Minecraft

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]

# 載入音樂檔案
mc.audio.loadWav(player, "bgm", "music/background.wav")

# 載入音效
mc.audio.loadWav(player, "explosion", "sounds/boom.wav")

# 為所有玩家載入音訊
mc.audio.loadWav("@a", "victory", "sounds/win.wav")
```

**注意**
- 大檔案會自動分段傳輸。
- 載入後請稍等片刻再播放。對於大檔案，建議使用 `time.sleep(1.0)` 或等待更長時間。

##### `loadRaw(target, audioId, pcmData, sampleRate)`

**功能**　載入原始 PCM 音訊資料（位元組串流）。

**參數**

| 參數 | 類型 | 說明 | 預設值 |
|-----------|------|-------------|---------|
| target | str | 玩家名 | 必填 |
| audioId | str | 音訊的唯一標識符 | 必填 |
| pcmData | bytes | 16 位有符號整數 PCM 資料 | 必填 |
| sampleRate | int | 取樣率 | 44100 |

**範例**
```python
from mc import Minecraft
import struct
import math

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]

# 手動產生音訊資料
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

**功能**　複製已有音源。多個音源複用同一份音訊緩衝區，節省帶寬和記憶體，適合多喇叭播放。

**參數**

| 參數 | 類型 | 說明 |
|-----------|------|-------------|
| target | str | 玩家名 |
| source_id | str | 已載入音訊的 ID |
| new_id | str | 新音源的 ID |

**範例**
```python
from mc import Minecraft

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]

# 只需載入一次
mc.audio.generateTone(player, "master_beep", 440, 2.0)

# 複製音源以便同時播放
mc.audio.clone(player, "master_beep", "beep_left")
mc.audio.clone(player, "master_beep", "beep_right")

# 在不同位置播放兩個複製音源
mc.audio.play3d(player, "beep_left", 100, 64, 200, 1.0, 1.0)
mc.audio.play3d(player, "beep_right", 110, 64, 200, 1.0, 1.0)
```

##### `unload(target, audioId)`

**功能**　卸載音訊並釋放記憶體。

**參數**

| 參數 | 類型 | 說明 |
|-----------|------|-------------|
| target | str | 玩家名 |
| audioId | str | 音訊 ID |

**範例**
```python
from mc import Minecraft

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]

# 使用完畢後卸載
mc.audio.stop(player, "music")
mc.audio.unload(player, "music")

# 批量卸載
audioIds = ["sound1", "sound2", "sound3"]
for aid in audioIds:
    mc.audio.unload(player, aid)
```

---

#### ▶️ 播放控制

##### `play(target, audioId, volume, loop)`

**功能**　播放跟隨玩家的 2D 音訊，無空間定位效果。適用於背景音樂或介面音效。

**參數**

| 參數 | 類型 | 說明 | 預設值 |
|-----------|------|-------------|---------|
| target | str | 玩家名 | 必填 |
| audioId | str | 已載入的音訊 ID | 必填 |
| volume | float | 音量（0.0 至 1.0） | 1.0 |
| loop | bool | 是否循環播放 | False |

**範例**
```python
from mc import Minecraft
import time

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]

# 載入音訊
mc.audio.generateTone(player, "beep", 440, 2.0)
time.sleep(1.0)

# 普通播放
mc.audio.play(player, "beep")

# 設定音量
mc.audio.play(player, "beep", volume=0.5)

# 循環播放
mc.audio.play(player, "beep", volume=0.8, loop=True)

# 3 秒後停止
time.sleep(3)
mc.audio.stop(player, "beep")
```

##### `play3d(target, audioId, x, y, z, volume, rolloff, loop, dimension, offset)`

**功能**　在固定位置播放 3D 空間音訊。

**參數**

| 參數 | 類型 | 說明 | 預設值 |
|-----------|------|-------------|---------|
| target | str | 玩家名 | 必填 |
| audioId | str | 已載入的音訊 ID | 必填 |
| x, y, z | float | 音源的世界座標 | 必填 |
| volume | float | 音量（0.0 至 1.0） | 1.0 |
| rolloff | float | 距離衰減係數 | 1.0 |
| loop | bool | 是否循環播放 | False |
| dimension | str | 維度 ID（例如 `minecraft:the_nether`），`""` 表示自動判斷。 | `""` |
| offset | float | 從第 N 秒開始播放 | 0.0 |

**距離衰減係數**

| 數值 | 效果 |
|-------|--------|
| 0.5 | 衰減較慢，遠處也能聽見 |
| 1.0 | 正常衰減 |
| 2.0 | 衰減較快，只有近處才能聽見 |

**範例**
```python
from mc import Minecraft
import time

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]

# 取得玩家位置
pos = mc.getPlayerPos(player)

# 在玩家前方 10 格處播放
mc.audio.generateTone(player, "front", 500, 5.0)
time.sleep(1.0)

front = pos.forward(10)
mc.audio.play3d(player, "front", front.x, front.y, front.z, 1.0, 1.0)
x, y, z = front.x, front.y, front.z
for sound_id in ("sound", "ambient", "whisper"):
    mc.audio.clone(player, "front", sound_id)

# 在固定座標處播放
mc.audio.play3d(player, "sound", 100, 64, 200, 0.8, 0.5)

# 衰減較慢，遠處也能聽見
mc.audio.play3d(player, "ambient", x, y, z, 1.0, 0.3)

# 衰減較快，只有近處才能聽見
mc.audio.play3d(player, "whisper", x, y, z, 1.0, 2.0)
```

##### `playAt(audioId, x, y, z, radius=32, volume=1.0)`

在 `x, y, z` 處播放已載入的音訊。半徑 `radius` 格內的玩家可以聽見，`volume` 用於設定音量。

##### `playOnScreen(audioId, screenId, volume=1.0, loop=False)`

在指定 ID 的螢幕處播放已載入的聲音。如果多面螢幕共用同一 ID，每位玩家會聽到所在維度中距離自己最近的那一面。

```python
from mc import Minecraft

mc = Minecraft()
mc.audio.generateTone("@a", "screen_beep", 440, 1.0)
mc.audio.playOnScreen("screen_beep", 1, volume=0.5)
```

##### `pause(target, audioId)`

**功能**　暫停播放。

**範例**
```python
from mc import Minecraft
import time

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]
mc.audio.generateTone(player, "music", 440, 4.0)

mc.audio.play(player, "music", loop=True)
time.sleep(5)

# 暫停
mc.audio.pause(player, "music")
time.sleep(2)

# 繼續播放
mc.audio.play(player, "music")
```

##### `stop(target, audioId)`

**功能**　停止播放並重設進度。

**範例**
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

停止並卸載所有玩家的全部音訊。只需釋放一段音訊時，請使用 `unload`。

---

#### 🎛️ 音訊屬性

##### `setVolume(target, audioId, volume)`

**功能**　動態調整正在播放的音訊音量。

**參數**

| 參數 | 類型 | 說明 |
|-----------|------|-------------|
| target | str | 玩家名 |
| audioId | str | 音訊 ID |
| volume | float | 音量（0.0 至 1.0） |

**範例**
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

**功能**　更新 3D 音源的位置，適用於移動音源。

**參數**

| 參數 | 類型 | 說明 |
|-----------|------|-------------|
| target | str | 玩家名 |
| audioId | str | 音訊 ID |
| x, y, z | float | 新的世界座標 |

**範例**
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

# 讓音源圍繞玩家移動
for i in range(60):
    angle = i * 0.1
    x = pos.x + 10 * math.cos(angle)
    z = pos.z + 10 * math.sin(angle)
    mc.audio.setPosition(player, "moving", x, pos.y, z)
    time.sleep(0.1)
```

##### `syncProgress(audioId, progress)`

**功能**　手動同步伺服器端的播放計時器，校正長影片中音訊與畫面的時間偏差。

**參數**

| 參數 | 類型 | 說明 |
|-----------|------|-------------|
| audioId | str | 音訊 ID |
| progress | float | 目前播放時間（秒） |

---

#### ⚠️ 注意事項

1.  **載入等待時間**　傳輸音訊需要時間。檔案較大（超過 5 MB）時，建議在呼叫 `play` 或 `clone` 前使用 `time.sleep(2.0)` 或等待更長時間。
2.  **釋放資源**　不再使用某個音訊 ID 時，請呼叫 `unload` 釋放用戶端記憶體。
3.  **音訊 ID 的唯一性**　使用已有 ID 會覆蓋對應的音訊資料。
4.  **WAV 格式**　支援 PCM WAV，無法直接讀取壓縮格式的 WAV 檔案。
5.  **目標玩家參數**
    *   `"PlayerName"` 表示指定玩家。
    *   `""` 表示清單中的第一名玩家。
    *   `"@a"` 表示所有在線玩家。

---

#### 🔧 快速參考

```python
from mc import Minecraft

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]
pos = mc.getPlayerPos(player)
x, y, z = pos.x, pos.y, pos.z
new_x, new_y, new_z = x + 1, y, z

# 1. 產生或載入音訊
mc.audio.generateTone(player, "id", frequency=440, duration=2.0)
# 也可改用 WAV 檔案
# mc.audio.loadWav(player, "id", "file.wav")

# 2. 播放
# 2D 背景音樂
mc.audio.play(player, "id", volume=1.0, loop=False)
# 3D 定位音訊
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

### `Vec3` 類
表示三維向量或座標。
*   **屬性**　`x`、`y`、`z`。
*   **方法**
    *   **Vec3.length()**　回傳向量長度。

---

### `PlayerPos` 類
**繼承自 Vec3。** 表示玩家的位置與朝向。
*   **屬性**　`x`、`y`、`z`、`yaw`、`pitch`。
*   **方法**
    *   **PlayerPos.forward(distance=1.0)**　回傳玩家視線前方 `distance` 格處的座標，類型為 `Vec3`。

---

### `ScreenLocation` 類
表示螢幕或音源的位置，包含維度資訊。
*   **屬性**　`x`、`y`、`z`、`dimension`。
*   **構造方法**　`ScreenLocation(x, y, z, dimension="minecraft:overworld")`

---

### `IOManager` 類

透過 `mc.io` 與 IO 方塊互動，控制紅石信號。

#### `IOManager.write(channel_id, value)`
向處於輸入模式的 IO 方塊發送信號。
*   **channel_id**　目標 IO 通道的整數 ID。
*   **value**　可以使用 `int`（0 至 15）表示模擬信號強度，也可以用 `bool` 表示開關狀態，`True` 為 15，`False` 為 0。

#### `IOManager.read(channel_id)`
讀取處於輸出模式的 IO 方塊的目前信號強度。
*   **channel_id**　目標 IO 通道的整數 ID。
*   **回傳值**　信號強度，取 0 至 15 的整數。

#### `IOManager.pollUpdates()`
讀取 IO 通道變化，保留尚未讀取的方塊點擊事件。需要 MCAPIBridge Beta-1.0.2 或更高版本。
*   **回傳值**　自上次呼叫以來的 `(channel_id, power)` 元組清單。

#### `IOManager.isHigh(channel_id, threshold=7)`
判斷通道信號是否為高電平。
*   **channel_id**　通道的整數 ID。
*   **threshold**　整數臨界值，預設為 7。
*   **回傳值**　當信號強度大於臨界值時回傳 `True`。

#### `IOManager.isLow(channel_id, threshold=7)`
判斷通道信號是否為低電平。
*   **channel_id**　通道的整數 ID。
*   **threshold**　整數臨界值，預設為 7。
*   **回傳值**　當信號強度小於或等於臨界值時回傳 `True`。

#### `IOManager.config(x, y, z, channel_id, mode, dimension="")`
重新設定已有 IO 方塊的通道 ID 和模式。
*   **x, y, z**　方塊的整數座標。
*   **channel_id**　新的通道 ID，使用整數。
*   **mode**　模式，使用字串或布林值。
    *   `"in"`, `"input"`, `False`　輸入模式，由 Python 控制 MC 紅石。
    *   `"out"`, `"output"`, `True`　輸出模式，由 MC 紅石觸發 Python 事件。
*   **dimension**　可選的維度或玩家 ID 字串。預設為空，跟隨玩家所在維度。
