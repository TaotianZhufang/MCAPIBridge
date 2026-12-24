# MCAPIBridge C# 程式庫

#### [English](README.MD) | [简体中文](README_zh_CN.MD) | [繁體中文（香港）](README_zh_HK.MD) | 繁體中文（台灣） | [日本語](README_ja_JP.MD) | [한국어](README_ko_KR.MD)

MCAPIBridge 是一款使用 Fabric 或 Forge 載入的 Minecraft 模組。你可以透過這個程式庫用 C# 連線並控制 Minecraft。

## 快速開始

### 安裝
請確保已載入 MCAPIBridge 模組。

**請使用最新版橋接程式庫。本說明對應 C# 程式庫 0.1.4。**

使用 NuGet 安裝。
```sh
dotnet add package MCAPIBridge
```

也可以在 Visual Studio 中依次選擇 **工具** → **NuGet 套件管理員** → **管理 NuGet 套件**，搜索 `MCAPIBridge`。

下面是一個簡單的連線範例。
```csharp
using MCAPIBridge;

// 預設主機為 localhost，連接埠為 4711
// 可使用 new MinecraftClient("YOURIP", YOURPORT) 指定位址和連接埠
using (var mc = new MinecraftClient())
{
    // 發送一條訊息
    mc.PostToChat("§aHello, Minecraft! C# is here.");
}
```

---

## 類

### `MinecraftClient` 類

#### 連線

```csharp
// 使用預設的 localhost 和 4711 連接埠
var local = new MinecraftClient();

// 指定主機和連接埠
var remote = new MinecraftClient("192.168.1.100", 4711);

// 使用完畢後釋放連線
local.Dispose();
remote.Dispose();

// 也可以使用 using 語句自動釋放連線（推薦）
using (var mc = new MinecraftClient())
{
    // 在此處編寫程式碼
}
```

---

#### 基本方法

##### `MinecraftClient.PostToChat(msg)`
向聊天欄發送訊息。
*   **msg**　訊息字串，支援 `§` 格式程式碼。詳情可查閱 Minecraft Wiki。

##### `MinecraftClient.RunCommand(cmd)`
以伺服器身份執行指令。
*   **cmd**　指令字串，開頭可省略 `/`。如有前導斜槓，程式庫會自動移除。

例如 `mc.RunCommand("time set day")`。

---

#### 世界操作

##### `MinecraftClient.SetBlock(x, y, z, blockId, dimension)`
在指定位置放置方塊。
*   **x, y, z**　整數座標。
*   **blockId**　方塊 ID 字串。原版方塊可省略 `minecraft:`，如 `"stone"`、`"diamond_block"`。支援 `"oak_stairs[facing=north]"` 等方塊狀態及其他命名空間。
*   **dimension**　可選字串，指定目標維度或玩家名。

##### `MinecraftClient.GetBlock(x, y, z, dimension)`
取得指定座標的方塊 ID。
*   **x, y, z**　整數座標。
*   **dimension**　可選字串，指定目標維度或玩家名。
*   **回傳值**　方塊 ID 字串，例如 `"minecraft:grass_block"`。

##### `MinecraftClient.SpawnEntity(x, y, z, entityId, yaw, pitch, dimension)`
在指定位置產生實體。
*   **x, y, z**　世界座標，使用 `double`。
*   **entityId**　實體類型 ID 字串。原版實體可省略 `minecraft:`，如 `"zombie"`、`"pig"`、`"lightning_bolt"`。也支援其他命名空間。
*   **yaw**　可選的水平旋轉角度（`float`），預設為 0 度。
*   **pitch**　可選的垂直旋轉角度（`float`），預設為 0 度。
*   **dimension**　可選字串，指定目標維度或玩家名。
*   **回傳值**　實體的整數 ID。

##### `MinecraftClient.SpawnParticle(x, y, z, particleId, count, dx, dy, dz, speed, dimension)`
在指定位置產生粒子。
*   **x, y, z**　世界座標，使用 `double`。
*   **particleId**　粒子 ID 字串。原版粒子可省略 `minecraft:`，如 `"flame"`、`"heart"`。也支援其他命名空間。
*   **count**　粒子數量（整數），預設為 10。
*   **dx, dy, dz**　各方向的擴散範圍（`double`），預設為 0。當 `count=0` 時表示方向向量。
*   **speed**　粒子速度（`double`），預設為 0。
*   **dimension**　可選字串，指定目標維度或玩家名。

##### `MinecraftClient.SetSign(x, y, z, line1, line2, line3, line4, dimension)`
設定告示牌上的文字。
*   **x, y, z**　整數座標。
*   **line1-4**　每行的文字（字串），預設為空。
*   **dimension**　可選字串，指定目標維度或玩家名。

**指定位置必須已經放置告示牌。**

##### `MinecraftClient.SetBlockNbt(x, y, z, nbtString, dimension)`
修改方塊實體的 NBT 資料。
*   **x, y, z**　整數座標。
*   **nbtString**　有效的 SNBT 字串。
*   **dimension**　可選字串，指定目標維度或玩家名。

##### `MinecraftClient.GetEntities(x, y, z, radius, dimension)`
取得指定座標附近的實體。
*   **x, y, z**　世界座標，使用 `double`。
*   **radius**　搜索半徑（`double`），預設為 10。
*   **dimension**　可選字串，指定目標維度或玩家名。
*   **回傳值**　`EntityInfo` 物件清單，包含 `Id`、`Type` 和 `Pos` 屬性。

---

#### 實體操作

##### `MinecraftClient.TeleportEntity(entityId, x, y, z)`
傳送實體。
*   **entityId**　實體的整數 ID。
*   **x, y, z**　目標座標，使用 `double`。

##### `MinecraftClient.SetEntityVelocity(entityId, vx, vy, vz)`
設定實體的速度。
*   **entityId**　實體的整數 ID。
*   **vx, vy, vz**　三個方向的速度分量，使用 `double`。

##### `MinecraftClient.SetEntityNoGravity(entityId, enable)`
為指定實體開啟或關閉重力。
*   **entityId**　實體的整數 ID。
*   **enable**　布林值，預設為 `true`。

##### `MinecraftClient.SetEntityNbt(entityId, nbtString)`
使用 SNBT 直接修改實體的 NBT 資料。
*   **entityId**　實體的整數 ID。
*   **nbtString**　有效的 SNBT 字串，例如 `"{NoAI:1b, Glowing:1b}"`。
*   *注意*　可用於修改屬性。例如在 1.20.6 中用 `{Attributes:[{Name:"generic.scale",Base:2.0d}]}` 設定大小。

##### `MinecraftClient.LookAt(target, x, y, z)`
讓玩家或實體看向指定座標。
*   **target**　玩家名或實體 ID。
*   **x, y, z**　要看向的座標，使用 `double`。
*   *範例*　`mc.LookAt("Steve", 0, 100, 0)` 讓 Steve 看向座標 (0, 100, 0)。

---

#### 玩家資訊查詢

##### `MinecraftClient.GetOnlinePlayers()`
取得在線玩家清單。
*   **回傳值**　`PlayerInfo` 物件清單，包含 `Name` 和 `Id` 屬性。

##### `MinecraftClient.GetPlayerPos(target)`
取得玩家的位置、偏航角和俯仰角。
*   **target**　可選的玩家名字串。預設為空，選擇第一名玩家。
*   **回傳值**　`PlayerPos` 物件，包含 `X`、`Y`、`Z`、`Yaw`、`Pitch` 屬性。

##### `MinecraftClient.GetPlayerEntityId(name)`
根據玩家名取得玩家的實體 ID。
*   **name**　玩家名字串。
*   **回傳值**　可為空的整數 ID，找不到時回傳 `null`。

##### `MinecraftClient.GetPlayerName(entityId)`
根據實體 ID 取得玩家名。
*   **entityId**　實體的整數 ID。
*   **回傳值**　玩家名字串，找不到時回傳 `null`。

##### `MinecraftClient.GetPlayerDetails(target)`
取得玩家的詳細資訊。
*   **target**　可選的玩家名字串。
*   **回傳值**　包含以下屬性的 `PlayerDetails` 物件。
    *   `Name`　玩家名（字串）
    *   `Id`　實體 ID（整數）
    *   `Mode`　遊戲模式（字串）
    *   `Health`　目前生命值（`float`）
    *   `MaxHealth`　生命值上限（`float`）
    *   `Food`　飢餓值（整數）
    *   `HeldItem`　手持物品 ID（字串）
    *   `HeldCount`　手持物品數量（整數）

##### `MinecraftClient.GetDirectionVector(target)`
根據玩家的朝向計算方向向量，可用於發射拋射物。
*   **target**　可選的玩家名字串。
*   **回傳值**　正規化的 `Vec3` 方向向量。

---

#### 玩家狀態設定

##### `MinecraftClient.Teleport(x, y, z, target)`
傳送玩家。
*   **x, y, z**　目標座標，使用 `double`。
*   **target**　可選的玩家名字串。

##### `MinecraftClient.SetHealth(target, amount)`
設定玩家的生命值。
*   **target**　玩家名字串。
*   **amount**　生命值（`float`）。

##### `MinecraftClient.SetFood(target, amount)`
設定玩家的飢餓值。
*   **target**　玩家名字串。
*   **amount**　飢餓值，取 0 至 20 的整數。

##### `MinecraftClient.GiveEffect(target, effectName, durationSec, amplifier)`
為玩家施加狀態效果。
*   **target**　玩家名字串。
*   **effectName**　效果 ID 字串，如 `"speed"`、`"night_vision"`。
*   **durationSec**　持續秒數（整數），預設為 30。
*   **amplifier**　效果增幅值（整數），預設為 1。

##### `MinecraftClient.SetFlying(target, allowFlight, isFlying)`
允許玩家在生存模式下飛行。
*   **target**　玩家名字串。
*   **allowFlight**　是否允許飛行（布林值），預設為 `true`。
*   **isFlying**　是否正在飛行（布林值），預設為 `true`。

##### `MinecraftClient.SetFlySpeed(target, speed)`
設定飛行速度。
*   **target**　玩家名字串。
*   **speed**　飛行速度（`float`），預設為 `0.05f`。

##### `MinecraftClient.SetWalkSpeed(target, speed)`
設定行走速度。
*   **target**　玩家名字串。
*   **speed**　行走速度（`float`），預設為 `0.1f`。

##### `MinecraftClient.SetGodMode(target, enable)`
開啟無敵模式。
*   **target**　玩家名字串。
*   **enable**　布林值，預設為 `true`。

---

#### 物品欄操作

##### `MinecraftClient.GetInventory(target)`
取得玩家的物品欄。
*   **target**　可選的玩家名字串。
*   **回傳值**　`InventoryItem` 物件清單，包含 `Slot`、`Id` 和 `Count` 屬性。

##### `MinecraftClient.Give(target, itemId, count)`
給予玩家物品。
*   **target**　玩家名字串。
*   **itemId**　物品 ID 字串。
*   **count**　物品數量（整數），預設為 1。

##### `MinecraftClient.ClearInventory(target, itemId)`
清空物品欄或移除指定物品。
*   **target**　玩家名字串。
*   **itemId**　可選的物品 ID 字串。留空時清空整個物品欄。

---

#### 事件

##### `MinecraftClient.PollBlockHits()`
取得點擊事件。
*   **回傳值**　`BlockHit` 物件清單。
    *   **Pos**　方塊位置（`Vec3`）。
    *   **Face**　點擊的方塊面編號（整數）。
    *   **EntityId**　發起點擊的玩家實體 ID（整數）。
    *   **Action**　整數動作碼。1 為左鍵，2 為右鍵，101 至 105 對應遊戲設定中繫結的巨集按鍵。
    *   **Type**　動作類型字串，如 `"LEFT_CLICK"`、`"RIGHT_CLICK"` 或 `"KEY_MACRO_1"` 至 `"KEY_MACRO_5"`。

##### `MinecraftClient.PollChatPosts()`
取得玩家聊天事件。
*   **回傳值**　`ChatPost` 物件清單。
    *   **Name**　玩家名字串。
    *   **Message**　訊息內容字串。

---

#### 螢幕操作

##### `MinecraftClient.UpdateScreen(screenId, imageData)`
更新自訂螢幕方塊的顯示內容。
*   **screenId**　目標螢幕的整數 ID，可在遊戲中右鍵點擊螢幕進行設定。
*   **imageData**　使用 Base64 編碼的 JPG 或 PNG 圖片字串。

##### `MinecraftClient.SupportsScreenFrames()`
目前連線支援二進位影像影格時回傳 `true`。

##### `MinecraftClient.UpdateScreenBytes(screenId, imageData, target = "@a")`
發送 JPG 或 PNG 位元組資料，舊版自動回退到 Base64。
*   **screenId**　遊戲中設定的螢幕 ID。
*   **imageData**　存放編碼後影像的 `byte[]`，最大為 16 MiB，每邊最多 4096 像素。
*   **target**　玩家名，`"@a"` 表示所有玩家。

```csharp
mc.UpdateScreenBytes(1, System.IO.File.ReadAllBytes("picture.jpg"));
```

##### `MinecraftClient.GetScreenLocations(screenId)`
取得指定 ID 的所有螢幕在世界中的座標。
*   **screenId**　螢幕的整數 ID。
*   **回傳值**　`ScreenLocation` 物件清單，包含 `X`、`Y`、`Z` 和 `Dimension` 屬性。

##### `MinecraftClient.RegisterScreen(screenId, x, y, z, dimension)`
手動註冊螢幕位置，適用於腳本創建的螢幕。
*   **screenId**　螢幕的整數 ID。
*   **x, y, z**　螢幕中心的座標，使用 `double`。
*   **dimension**　可選的維度 ID 字串，如 `"minecraft:the_nether"`，預設為空。

##### `MinecraftClient.CreateScreenWall(startX, startY, startZ, width, height, axis, screenId, dimension)`
自動搭建並註冊螢幕牆。
*   **startX, startY, startZ**　起點的整數座標。
*   **width**　螢幕寬度，單位為格，使用整數。
*   **height**　螢幕高度，單位為格，使用整數。
*   **axis**　字元 `'x'` 表示東西向，`'z'` 表示南北向，預設為 `'x'`。
*   **screenId**　螢幕的整數 ID，預設為 1。
*   **dimension**　可選的維度 ID 字串，預設為空。

---

### `AudioManager` 類

透過 `mc.Audio` 訪問所有音訊播放功能。

#### 載入方法

##### `AudioManager.LoadWav(target, audioId, filepath)`
載入 WAV 檔案併發送到用戶端。
*   **target**　目標玩家名字串，`"@a"` 表示所有玩家。
*   **audioId**　音訊的唯一 ID 字串。
*   **filepath**　WAV 檔案路徑字串。支援 8 位和 16 位 PCM，支援單聲道和立體聲。

##### `AudioManager.LoadRaw(target, audioId, pcmData, sampleRate)`
載入原始 PCM 資料。
*   **target**　目標玩家名字串。
*   **audioId**　音訊的唯一 ID 字串。
*   **pcmData**　由 16 位 PCM 取樣組成的位元組陣列。
*   **sampleRate**　取樣率（整數），預設為 44100 Hz。

##### `AudioManager.GenerateTone(target, audioId, frequency, duration, sampleRate)`
產生正弦波音調。
*   **target**　目標玩家名字串。
*   **audioId**　音訊的唯一 ID 字串。
*   **frequency**　頻率（`double`），單位為 Hz，預設為 440。
*   **duration**　時長（`double`），單位為秒，預設為 1.0。
*   **sampleRate**　取樣率（整數），預設為 44100 Hz。

---

#### 播放方法

##### `AudioManager.Play(target, audioId, volume, loop)`
播放無空間定位的 2D 音訊。
*   **target**　目標玩家名字串，`"@a"` 表示所有玩家。
*   **audioId**　已載入的音訊 ID 字串。
*   **volume**　音量（`float`），範圍為 0.0 至 1.0，預設為 `1.0f`。
*   **loop**　是否循環播放（布林值），預設為 `false`。

##### `AudioManager.Play3D(target, audioId, x, y, z, volume, rolloff, loop, dimension, offset)`
播放帶有 3D 空間定位的音訊。
*   **target**　目標玩家名字串。
*   **audioId**　已載入的音訊 ID 字串。
*   **x, y, z**　世界座標，使用 `double`。
*   **volume**　音量（`float`），預設為 `1.0f`。
*   **rolloff**　距離衰減係數（`float`），預設為 `1.0f`。
*   **loop**　是否循環播放（布林值），預設為 `false`。
*   **dimension**　可選的維度 ID 字串，預設為空。
*   **offset**　起始時間偏移（`float`），單位為秒，預設為 `0.0f`。

##### `AudioManager.PlayOnScreen(audioId, screenId, volume, loop)`
播放與指定螢幕關聯的音訊。
*   **audioId**　已載入的音訊 ID 字串。
*   **screenId**　螢幕的整數 ID。
*   **volume**　音量（`float`），預設為 `1.0f`。
*   **loop**　是否循環播放（布林值），預設為 `false`。

---

#### 控制方法

##### `AudioManager.Pause(target, audioId)`
暫停播放音訊。
*   **target**　目標玩家名字串。
*   **audioId**　音訊 ID 字串。

##### `AudioManager.Stop(target, audioId)`
停止播放音訊。
*   **target**　目標玩家名字串。
*   **audioId**　音訊 ID 字串。

##### `AudioManager.SetVolume(target, audioId, volume)`
設定音量。
*   **target**　目標玩家名字串。
*   **audioId**　音訊 ID 字串。
*   **volume**　音量（`float`），範圍為 0.0 至 1.0。

##### `AudioManager.SetPosition(target, audioId, x, y, z)`
更新 3D 音源的位置。
*   **target**　目標玩家名字串。
*   **audioId**　音訊 ID 字串。
*   **x, y, z**　新座標，使用 `double`。

##### `AudioManager.Clone(target, sourceId, newId)`
複製已載入的音訊資料，供多個音源使用。
*   **target**　目標玩家名字串。
*   **sourceId**　原音訊的 ID 字串。
*   **newId**　複製音訊的 ID 字串。

##### `AudioManager.Unload(target, audioId)`
卸載音訊並釋放記憶體。
*   **target**　目標玩家名字串。
*   **audioId**　音訊 ID 字串。

##### `AudioManager.Reset()`
重設所有音訊，停止播放並卸載全部音源。

##### `AudioManager.SyncProgress(audioId, progress)`
同步播放進度，用於音影片同步。
*   **audioId**　音訊 ID 字串。
*   **progress**　播放進度（`float`），單位為秒。

---

### `IOManager` 類

透過 `mc.IO` 與 IO 方塊互動，控制紅石信號。

##### `IOManager.Write(channelId, value)`
向處於輸入模式的 IO 方塊發送信號。
*   **channelId**　目標 IO 通道的整數 ID。
*   **value**　可以用 `int`（0 至 15）表示模擬信號強度，也可以用 `bool` 表示開關狀態，`true` 為 15，`false` 為 0。

##### `IOManager.Read(channelId)`
讀取處於輸出模式的 IO 方塊的目前信號強度。
*   **channelId**　目標 IO 通道的整數 ID。
*   **回傳值**　信號強度，取 0 至 15 的整數。

##### `IOManager.PollUpdates()`
讀取 IO 變化，保留尚未讀取的方塊點擊事件。需要 MCAPIBridge Beta-1.0.2 或更高版本。
*   **回傳值**　自上次呼叫以來的 `(int ChannelId, int Power)` 元組清單。

##### `IOManager.IsHigh(channelId, threshold)`
判斷通道信號是否為高電平。
*   **channelId**　通道的整數 ID。
*   **threshold**　整數臨界值，預設為 7。
*   **回傳值**　當信號強度大於臨界值時回傳 `true`。

##### `IOManager.IsLow(channelId, threshold)`
判斷通道信號是否為低電平。
*   **channelId**　通道的整數 ID。
*   **threshold**　整數臨界值，預設為 7。
*   **回傳值**　當信號強度小於或等於臨界值時回傳 `true`。

##### `IOManager.Config(x, y, z, channelId, isOutput, dimension)`
重新設定已有 IO 方塊的通道 ID 和模式。
*   **x, y, z**　方塊的整數座標。
*   **channelId**　新的通道 ID，使用整數。
*   **isOutput**　布林值，`false` 表示輸入模式，`true` 表示輸出模式。
*   **dimension**　可選的維度或玩家 ID 字串，預設為空。

##### `IOManager.Config(x, y, z, channelId, mode, dimension)`
使用模式字串重新設定已有 IO 方塊的通道 ID 和模式。
*   **x, y, z**　方塊的整數座標。
*   **channelId**　新的通道 ID，使用整數。
*   **mode**　模式字串。
    *   `"in"`, `"input"`　輸入模式，由 C# 控制 MC 紅石。
    *   `"out"`, `"output"`　輸出模式，由 MC 紅石觸發 C# 事件。
*   **dimension**　可選的維度或玩家 ID 字串，預設為空。

---

### `Vec3` 類

表示三維向量或座標。
*   **屬性**　`X`、`Y`、`Z`（`double`）。
*   **方法**
    *   `Length()`　回傳向量長度。
*   **運算符**　`+`、`-`、`*`（純量乘法）。

---

### `PlayerPos` 類

**繼承自 Vec3。** 表示玩家的位置與朝向。
*   **屬性**　`X`、`Y`、`Z`（`double`），`Yaw`、`Pitch`（`float`）。
*   **方法**
    *   `Forward(distance)`　回傳玩家視線前方 `distance` 格處的 `Vec3` 座標，預設距離為 1.0 格。

---

### `ScreenLocation` 類

表示螢幕或音源的位置，包含維度資訊。
*   **屬性**　`X`、`Y`、`Z`（`double`），`Dimension`（`string`）。

---

### `BlockHit` 類

表示一次方塊點擊事件。
*   **屬性**
    *   `Pos`　方塊位置（`Vec3`）。
    *   `Face`　點擊的方塊面編號（整數）。
    *   `EntityId`　發起點擊的玩家實體 ID（整數）。
    *   `Action`　動作碼（整數）。1 為左鍵，2 為右鍵，101 至 105 為巨集按鍵。
    *   `Type`　動作類型字串，如 `"LEFT_CLICK"`、`"RIGHT_CLICK"` 或 `"KEY_MACRO_1"` 至 `"KEY_MACRO_5"`。

---

### `ChatPost` 類

表示一條聊天訊息。
*   **屬性**
    *   `Name`　玩家名字串。
    *   `Message`　訊息內容字串。

---

### `PlayerInfo` 類

表示玩家的基本資訊。
*   **屬性**
    *   `Name`　玩家名字串。
    *   `Id`　實體的整數 ID。

---

### `PlayerDetails` 類

表示玩家的詳細資訊。
*   **屬性**
    *   `Name`　玩家名字串。
    *   `Id`　實體的整數 ID。
    *   `Mode`　遊戲模式（字串）
    *   `Health`　目前生命值（`float`）
    *   `MaxHealth`　生命值上限（`float`）
    *   `Food`　飢餓值（整數）
    *   `HeldItem`　手持物品 ID（字串）
    *   `HeldCount`　手持物品數量（整數）

---

### `InventoryItem` 類

表示物品欄中的一項物品。
*   **屬性**
    *   `Slot`　槽位編號（整數，0 至 40）。
    *   `Id`　物品 ID 字串。
    *   `Count`　堆疊數量（整數）。

---

### `EntityInfo` 類

表示實體的資訊。
*   **屬性**
    *   `Id`　實體的整數 ID。
    *   `Type`　實體類型字串，例如 `"minecraft:zombie"`。
    *   `Pos`　位置（`Vec3`）。

---

## 範例 · 簡單的遊戲循環

```csharp
using MCAPIBridge;
using System;
using System.Threading;

class Program
{
    static void Main()
    {
        using (var mc = new MinecraftClient())
        {
            mc.PostToChat("§aGame Started!");

            while (true)
            {
                // 檢查方塊點擊事件
                var hits = mc.PollBlockHits();
                foreach (var hit in hits)
                {
                    if (hit.Type == "RIGHT_CLICK")
                    {
                        // 在玩家點擊的位置放置鑽石方塊
                        mc.SetBlock((int)hit.Pos.X, (int)hit.Pos.Y, (int)hit.Pos.Z, "diamond_block");
                        mc.SpawnParticle(hit.Pos.X, hit.Pos.Y + 1, hit.Pos.Z, "happy_villager", 20);
                    }
                }

                // 檢查聊天指令
                var chats = mc.PollChatPosts();
                foreach (var chat in chats)
                {
                    if (chat.Message == "!heal")
                    {
                        mc.SetHealth(chat.Name, 20);
                        mc.PostToChat(string.Format("§a{0} has been healed!", chat.Name));
                    }
                    else if (chat.Message == "!fly")
                    {
                        mc.SetFlying(chat.Name, true, true);
                        mc.PostToChat(string.Format("§b{0} can now fly!", chat.Name));
                    }
                }

                Thread.Sleep(50);  // 每秒檢查 20 次
            }
        }
    }
}
```

---

## 執行需求

- **.NET Standard 2.0+** / **.NET 6.0+** / **.NET 8.0+**
- 在 Minecraft 伺服器上安裝 **MCAPIBridge 模組**
- 支援的 Minecraft 版本見 [Modrinth](https://modrinth.com/mod/mcapibridge)

---

## 連結

- **模組下載**　[Modrinth](https://modrinth.com/mod/mcapibridge)
- **GitHub**: [MCAPIBridge](https://github.com/TaotianZhufang/MCAPIBridge)
- **Python 程式庫**　[Python 說明說明文件](https://github.com/TaotianZhufang/MCAPIBridge/blob/main/Bridges/Python/README_zh_TW.MD)

---

## 授權條款

MIT 授權條款
