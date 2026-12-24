# MCAPIBridge Dart 程式庫

#### [English](README.md) | [简体中文](README_zh_CN.md) | [繁體中文（香港）](README_zh_HK.md) | 繁體中文（台灣） | [日本語](README_ja_JP.md) | [한국어](README_ko_KR.md)

MCAPIBridge 是一款使用 Fabric 或 Forge 載入的 Minecraft 模組。你可以透過這個程式庫用 Dart 或 Flutter 連線並控制 Minecraft。

[![pub 套件](https://img.shields.io/pub/v/mcapibridge.svg)](https://pub.dev/packages/mcapibridge)
[![MIT 授權條款](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)

## 功能

- 🧱 **世界控制**　讀寫方塊、填充區域、產生實體和粒子
- 🧑 **玩家管理**　傳送、物品欄、狀態效果、飛行與無敵模式
- 📺 **螢幕系統**　向遊戲中的螢幕牆發送影像
- 🔊 **音訊系統**　載入 WAV 或 PCM 資料，播放 2D 音訊或 3D 定位音訊
- ⚡ **IO 系統**　透過程式讀寫紅石信號
- 📡 **事件輪詢**　取得方塊點擊事件和聊天訊息
- 🎯 **實體控制**　調整速度、重力和 NBT 資料

## 平臺支援

| 平臺 | 是否支援 |
|----------|-----------|
| Android  | ✅        |
| iOS      | ✅        |
| Linux    | ✅        |
| macOS    | ✅        |
| Windows  | ✅        |
| 網頁 | ❌ |

> 此程式庫透過 `dart:io` 使用 TCP 通訊端。
> 瀏覽器無法直接使用這種連線，因此不支援網頁端。

## 入門

### 準備工作

1. 在 Minecraft 中安裝 **MCAPIBridge Fabric 或 Forge 模組**。
2. 確保模組的 TCP 服務已啟動，預設連接埠為 4711。

### 安裝

本說明對應 `1.0.5`。以下相依套件從 [pub.dev](https://pub.dev/packages/mcapibridge) 取得穩定版。

在 `pubspec.yaml` 中添加以下相依套件。

```yaml
dependencies:
  mcapibridge: ^1.0.5
```

然後執行以下指令。

```bash
dart pub get
```

## 使用方法

### 快速開始

```dart
import 'package:mcapibridge/mcapibridge.dart';

void main() async {
  // 連線到 Minecraft 伺服器
  // 預設主機為 localhost，連接埠為 4711
  final mc = await Minecraft.connect(
    host: 'localhost',
    port: 4711,
  );

  // 發送一條訊息
  mc.postToChat('§aHello, Minecraft! Dart is here.');

  // 取得玩家位置
  final pos = await mc.getPlayerPos();
  print('Player at: $pos');

  // 在腳下放置鑽石方塊
  mc.setBlock(pos.x.toInt(), pos.y.toInt() - 1, pos.z.toInt(), 'diamond_block');

  // 使用完畢後中斷連線
  await mc.disconnect();
}
```

---

## API 參考

### `Minecraft` 類

用於與 Minecraft 伺服器通訊的主類。

#### 連線

##### `Minecraft.connect({host, port, timeout})`

建立與 Minecraft 伺服器的連線。

```dart
final mc = await Minecraft.connect(
  host: 'localhost',     // 伺服器 IP
  port: 4711,            // 伺服器連接埠
  timeout: Duration(seconds: 5),
);
print(mc.connected);
```

##### `mc.reconnect({timeout})`

重新連線到伺服器。

##### `mc.disconnect()`

關閉連線。

##### `mc.connected`

表示連線狀態的布爾屬性。

---

#### 基本方法

##### `mc.postToChat(msg)`

向聊天欄發送訊息。

- **msg**　訊息字串，支援 `§` 顏色程式碼。

```dart
mc.postToChat('§aGreen text! §cRed text!');
```

##### `mc.runCommand(cmd)`

以伺服器身份執行指令。

- **cmd**　指令字串，開頭省略 `/`。

```dart
mc.runCommand('time set day');
mc.runCommand('weather clear');
```

---

#### 世界操作

##### `mc.setBlock(x, y, z, blockId, [dimension])`

在指定位置放置方塊。

- **x, y, z**　整數座標。
- **blockId**　方塊 ID 字串。可省略 `minecraft:` 前綴。
- **dimension**　可選的維度 ID 字串。

```dart
mc.setBlock(0, 80, 0, 'stone');
mc.setBlock(0, 81, 0, 'minecraft:diamond_block');
```

##### `mc.getBlock(x, y, z, [dimension])`

取得指定座標的方塊 ID。

- **回傳值**　`Future<String>`，回傳方塊 ID，如 `"minecraft:grass_block"`。

```dart
final block = await mc.getBlock(0, 80, 0);
print(block); // minecraft:stone
```

##### `mc.spawnEntity(x, y, z, entityId, {yaw, pitch, dimension})`

在指定位置產生實體。

- **entityId**　實體 ID 字串，例如 `"zombie"`、`"pig"`、`"lightning_bolt"`。
- **yaw**　可選的水平旋轉角度（`double`）。
- **pitch**　可選的垂直旋轉角度（`double`）。
- **回傳值**　`Future<int>`，回傳實體 ID。

```dart
final zombieId = await mc.spawnEntity(0, 80, 0, 'zombie');
print(zombieId);
```

##### `mc.spawnParticle(x, y, z, particleId, {count, dx, dy, dz, speed, dimension})`

在指定位置產生粒子。

- **particleId**　粒子 ID 字串，例如 `"flame"`、`"heart"`。
- **count**　粒子數量（整數），預設為 10。
- **dx, dy, dz**　各方向的擴散範圍（`double`）。
- **speed**　粒子速度（`double`）。

```dart
mc.spawnParticle(0, 80, 0, 'flame', count: 50, speed: 0.1);
```

##### `mc.getEntities(x, y, z, radius, [dimension])`

在指定半徑內查詢實體。

- **回傳值**　`Future<List<Map>>`，每項包含 `id`、`type` 和 `pos`（`Vec3`）。

```dart
final entities = await mc.getEntities(0, 80, 0, 10);
for (final e in entities) {
  print('${e['type']} at ${e['pos']}');
}
```

##### `mc.setSign(x, y, z, {l1, l2, l3, l4, dimension})`

設定告示牌文字。**指定位置必須已經放置告示牌。**

```dart
mc.setSign(0, 80, 0, l1: 'Line 1', l2: 'Line 2', l3: 'Line 3', l4: 'Line 4');
```

##### `mc.setBlockNbt(x, y, z, nbtString, [dimension])`

修改方塊實體的 NBT 資料。

```dart
mc.setBlockNbt(0, 80, 0, '{Lock:"secret"}');
```

---

#### 實體操作

##### `mc.setEntityVelocity(entityId, vx, vy, vz)`

設定實體的速度。

```dart
mc.setEntityVelocity(zombieId, 0, 1.0, 0); // 向上發射
```

##### `mc.setEntityNoGravity(entityId, {enable})`

為指定實體開啟或關閉重力。

```dart
mc.setEntityNoGravity(zombieId, enable: true);
```

##### `mc.teleportEntity(entityId, x, y, z)`

將實體傳送至指定座標。

```dart
mc.teleportEntity(zombieId, 100, 80, 100);
```

##### `mc.setEntityNbt(entityId, nbtString)`

修改實體的 NBT 資料。

```dart
mc.setEntityNbt(zombieId, '{NoAI:1b,Glowing:1b}');
```

---

#### 玩家操作

##### `mc.getPlayerPos([target])`

取得玩家的位置與朝向。

- **target**　可選的玩家名字串。
- **回傳值**　`Future<PlayerPos>`，包含 `x`、`y`、`z`、`yaw` 和 `pitch`。

```dart
final pos = await mc.getPlayerPos();
print('Position: ${pos.x}, ${pos.y}, ${pos.z}');
print('Looking: yaw=${pos.yaw}, pitch=${pos.pitch}');
```

##### `mc.getDirectionVector([target])`

根據玩家的朝向取得正規化方向向量。

- **回傳值**　`Future<Vec3>`，回傳方向向量。

```dart
final dir = await mc.getDirectionVector();
print(dir);
// 可用於發射拋射物
```

##### `mc.getOnlinePlayers()`

取得在線玩家清單。

- **回傳值**　`Future<List<Map>>`，每項包含 `name` 和 `id`。

```dart
final players = await mc.getOnlinePlayers();
for (final p in players) {
  print('${p['name']} (ID: ${p['id']})');
}
```

##### `mc.getPlayerDetails([target])`

取得玩家的詳細資訊。

- **回傳值**　`Future<Map?>`，包含以下欄位。
  - `name`　玩家名（`String`）
  - `id`　實體 ID（`int`）
  - `mode`　遊戲模式（`String`）
  - `health`　生命值（`double`）
  - `max_health`　生命值上限（`double`）
  - `food`　飢餓值（`int`）
  - `held_item`　手持物品 ID（`String`）
  - `held_count`　手持物品數量（`int`）

```dart
final details = await mc.getPlayerDetails('Steve');
print('Health: ${details?['health']}/${details?['max_health']}');
```

##### `mc.getPlayerEntityId(name)`

根據玩家名取得玩家的實體 ID。

```dart
final id = await mc.getPlayerEntityId('Steve');
print(id);
```

##### `mc.getPlayerName(entityId)`

根據實體 ID 取得玩家名。

```dart
final name = await mc.getPlayerName(123);
print(name);
```

##### `mc.getInventory([target])`

取得玩家的物品欄。

- **回傳值**　`Future<List<Map>>`，每項包含 `slot`、`id` 和 `count`。

```dart
final inv = await mc.getInventory();
for (final item in inv) {
  print('Slot ${item['slot']}: ${item['id']} x${item['count']}');
}
```

---

#### 玩家狀態設定

##### `mc.setHealth(target, amount)`

設定玩家的生命值。

```dart
mc.setHealth('Steve', 20.0);
```

##### `mc.setFood(target, amount)`

設定玩家的飢餓值（0 至 20）。

```dart
mc.setFood('Steve', 20);
```

##### `mc.giveEffect(target, effectName, {durationSec, amplifier})`

為玩家施加狀態效果。

```dart
mc.giveEffect('Steve', 'speed', durationSec: 60, amplifier: 2);
mc.giveEffect('Steve', 'night_vision', durationSec: 300);
```

##### `mc.setFlying(target, {allowFlight, isFlying})`

允許玩家在生存模式下飛行。

```dart
mc.setFlying('Steve', allowFlight: true, isFlying: true);
```

##### `mc.setFlySpeed(target, {speed})`

設定飛行速度，預設為 0.05。

```dart
mc.setFlySpeed('Steve', speed: 0.1);
```

##### `mc.setWalkSpeed(target, {speed})`

設定行走速度，預設為 0.1。

```dart
mc.setWalkSpeed('Steve', speed: 0.2);
```

##### `mc.setGodMode(target, {enable})`

開啟無敵模式。

```dart
mc.setGodMode('Steve', enable: true);
```

##### `mc.lookAt(target, x, y, z)`

讓玩家看向指定座標。

```dart
mc.lookAt('Steve', 0, 100, 0); // 看向座標 (0, 100, 0)
```

---

#### 物品欄操作

##### `mc.give(target, itemId, {count})`

給予玩家物品。

- **target**　玩家名或實體 ID 字串。
- **itemId**　物品 ID 字串，例如 `"diamond"`、`"minecraft:diamond_sword"`。
- **count**　數量（整數），預設為 1。

```dart
mc.give('Steve', 'diamond', count: 64);
mc.give('Steve', 'diamond_sword');
for (final player in await mc.getOnlinePlayers()) {
  mc.give(player['name'] as String, 'golden_apple', count: 16);
}
```

##### `mc.clearInventory(target, [itemId])`

清空物品欄或移除指定物品。

```dart
mc.clearInventory('Steve');           // 清空物品欄
mc.clearInventory('Steve', 'dirt');   // 只清除泥土
```

---

#### 傳送

##### `mc.teleport(x, y, z, [target])`

將玩家傳送至指定座標。

```dart
mc.teleport(0, 80, 0);
mc.teleport(100, 80, 100, 'Steve');
```

---

#### 事件

##### `mc.pollBlockHits()`

取得方塊點擊事件。

- **回傳值**　`Future<List<BlockHit>>`

```dart
final hits = await mc.pollBlockHits();
for (final hit in hits) {
  print('Block at ${hit.pos} was ${hit.type} by player ${hit.entityId}');
  // hit.type 可以是 'LEFT_CLICK'、'RIGHT_CLICK' 或 'KEY_MACRO_1' 至 'KEY_MACRO_5'
}
```

##### `mc.pollChatPosts()`

取得玩家聊天事件。

- **回傳值**　`Future<List<ChatPost>>`

```dart
final chats = await mc.pollChatPosts();
for (final chat in chats) {
  print('[${chat.name}]: ${chat.message}');
}
```

---

### 螢幕操作

##### `mc.updateScreen(screenId, base64Data, [target])`

更新自訂螢幕方塊的顯示內容。

- **screenId**　螢幕的整數 ID。
- **base64Data**　使用 Base64 編碼的 JPG 或 PNG 圖片字串。
- **target**　玩家名，`'@a'` 表示所有玩家。

```dart
mc.updateScreen(1, base64ImageData);
```

##### `mc.supportsScreenFrames()`

回傳 `Future<bool>`，表示目前連線是否支援二進位影像影格。

##### `mc.updateScreenBytes(screenId, image, [target])`

發送編碼後的 JPEG 或 PNG 資料，舊版自動回退到 Base64。使用 `File` 讀取本機檔案時需要導入 `dart:io`。

- **image**　存放影像的 `Uint8List`，最大為 16 MiB，每邊最多 4096 像素。
- **target**　玩家名或表示所有玩家的 `'@a'`。

```dart
await mc.updateScreenBytes(1, await File('picture.jpg').readAsBytes());
```

##### `mc.getScreenLocations(screenId)`

取得指定 ID 的所有螢幕在世界中的座標。

- **回傳值**　`Future<List<ScreenLocation>>`

```dart
final locations = await mc.getScreenLocations(1);
for (final loc in locations) {
  print('Screen at ${loc.x}, ${loc.y}, ${loc.z} in ${loc.dimension}');
}
```

##### `mc.registerScreen(screenId, x, y, z, [dimension])`

手動註冊螢幕位置。

```dart
mc.registerScreen(1, 0.5, 80.5, 0.5);
```

##### `mc.createScreenWall(startX, startY, startZ, width, height, {axis, screenId, dimension})`

自動搭建並註冊螢幕牆。

- **axis**　`'x'` 表示東西向，`'z'` 表示南北向。

```dart
mc.createScreenWall(0, 80, 0, 4, 3, axis: 'x', screenId: 1);
```

---

### `AudioManager` 類

透過 `mc.audio` 訪問。

#### 載入音訊

##### `mc.audio.loadWav(target, audioId, filepath)`

載入 WAV 檔案。立體聲會自動轉換成單聲道。

```dart
await mc.audio.loadWav('@a', 'bgm', '/path/to/music.wav');
```

##### `mc.audio.loadRaw(target, audioId, pcmData, {sampleRate})`

載入原始 PCM 資料（16 位有符號整數，單聲道）。

```dart
await mc.audio.loadRaw('@a', 'tone', pcmBytes, sampleRate: 44100);
```

##### `mc.audio.generateTone(target, audioId, {frequency, duration, sampleRate, volume})`

產生正弦波音調。

```dart
await mc.audio.generateTone('@a', 'beep', frequency: 440, duration: 1.0);
```

#### 播放控制

##### `mc.audio.play(target, audioId, {volume, loop})`

播放 2D 音訊，不使用空間定位。

```dart
mc.audio.play('@a', 'bgm', volume: 0.8, loop: true);
```

##### `mc.audio.play3d(target, audioId, x, y, z, {volume, rolloff, loop, dimension, offset})`

播放帶有 3D 空間定位的音訊。

```dart
mc.audio.play3d('@a', 'explosion', 100, 80, 100, volume: 1.0, rolloff: 1.0);
```

##### `mc.audio.pause(target, audioId)`

暫停播放。

```dart
mc.audio.pause('@a', 'bgm');
```

##### `mc.audio.stop(target, audioId)`

停止播放。

```dart
mc.audio.stop('@a', 'bgm');
```

##### `mc.audio.unload(target, audioId)`

從記憶體卸載音訊。

```dart
mc.audio.unload('@a', 'bgm');
```

##### `mc.audio.setVolume(target, audioId, volume)`

調整正在播放的音訊音量。

```dart
mc.audio.setVolume('@a', 'bgm', 0.5);
```

##### `mc.audio.setPosition(target, audioId, x, y, z)`

更新正在播放的 3D 音源位置。

```dart
mc.audio.setPosition('@a', 'moving_sound', 50, 80, 50);
```

##### `mc.audio.clone(target, sourceId, newId)`

複製音訊實例，以便同時播放。

```dart
mc.audio.clone('@a', 'gunshot', 'gunshot_2');
```

##### `mc.audio.reset()`

重設所有玩家的全部音訊。

```dart
mc.audio.reset();
```

##### `mc.audio.playAt(audioId, x, y, z, {radius, volume})`

在世界中的指定位置播放音訊，半徑內的所有玩家都能聽到。

- **audioId**　音訊 ID 字串。
- **x, y, z**　世界座標，使用 `double`。
- **radius**　可聽半徑（`double`），預設為 32 格。
- **volume**　音量（`double`），範圍為 0.0 至 1.0，預設為 1.0。

```dart
mc.audio.playAt('explosion', 100, 80, 100);
mc.audio.playAt('ambient', 0, 64, 0, radius: 50, volume: 0.5);
```

##### `mc.audio.playOnScreen(audioId, screenId, {volume, loop})`

播放與指定螢幕關聯的音訊。

```dart
mc.audio.playOnScreen('ui_sound', 1, volume: 1.0);
```

##### `mc.audio.syncProgress(audioId, progress)`

同步音訊播放進度。

```dart
mc.audio.syncProgress('bgm', 30.5); // 將伺服器端的播放進度同步至 30.5 秒
```

---

### `IOManager` 類

透過 `mc.io` 與 IO 方塊互動，控制紅石信號。

##### `mc.io.write(channelId, value)`

向處於輸入模式的 IO 方塊發送信號。

- **value**　使用 `int`（0 至 15）或 `bool`，`true` 為 15，`false` 為 0。

```dart
await mc.io.write(1, 15);      // 滿強度
await mc.io.write(1, true);    // 相當於 15
await mc.io.write(1, false);   // 關閉信號
```

##### `mc.io.read(channelId)`

讀取處於輸出模式的 IO 方塊的目前信號強度。

- **回傳值**　`Future<int>`，回傳 0 至 15 的信號強度。

```dart
final power = await mc.io.read(1);
print('Signal strength: $power');
```

##### `mc.io.pollUpdates()`

讀取 IO 變化，保留尚未讀取的方塊點擊事件。需要 MCAPIBridge Beta-1.0.2 或更高版本。

- **回傳值**　包含自上次呼叫以來所有變化的 `Future<List<({int channelId, int power})>>`。

```dart
for (final event in await mc.io.pollUpdates()) {
  print('${event.channelId} → ${event.power}');
}
```

##### `mc.io.isHigh(channelId, {threshold})`

判斷是否為高電平（信號強度大於臨界值）。

```dart
if (await mc.io.isHigh(1, threshold: 7)) {
  print('Signal is high!');
}
```

##### `mc.io.isLow(channelId, {threshold})`

判斷是否為低電平（信號強度小於或等於臨界值）。

```dart
if (await mc.io.isLow(1)) {
  print('Signal is low');
}
```

##### `mc.io.config(x, y, z, channelId, mode, [dimension])`

設定 IO 方塊的通道和模式。

- **mode**　可使用 `bool`、`'in'` / `'input'` 或 `'out'` / `'output'`。

```dart
await mc.io.config(0, 80, 0, 1, 'output');  // MC 紅石 → Dart
await mc.io.config(0, 80, 1, 2, 'input');   // Dart → MC 紅石
```

---

### 資料類

#### `Vec3`

表示三維向量或座標。

```dart
final v = Vec3(1, 2, 3);
print(v.x);           // 1.0
print(v.length());    // 3.74...
print(v.normalized());

final a = Vec3(1, 0, 0);
final b = Vec3(0, 1, 0);
print(a + b);         // Vec3(1, 1, 0)
print(a.distanceTo(b));
print(a.dot(b));
```

#### `PlayerPos`

繼承 `Vec3`，增加朝向資訊，由 `getPlayerPos()` 回傳。

```dart
final pos = await mc.getPlayerPos();
print(pos.x);         // X 座標
print(pos.yaw);       // 偏航角
print(pos.pitch);     // 俯仰角
print(pos.direction); // 正規化方向向量
print(pos.forward(10)); // 視線前方 10 格的位置
```

#### `BlockHit`

表示一次方塊點擊事件。

```dart
final hits = await mc.pollBlockHits();
for (final hit in hits) {
  print(hit.pos);       // Vec3 座標
  print(hit.face);      // 點擊的方塊面編號（整數）
  print(hit.entityId);  // 玩家實體 ID（整數）
  print(hit.type);      // 'LEFT_CLICK', 'RIGHT_CLICK', 'KEY_MACRO_1'...'KEY_MACRO_5'
  print(hit.action);    // 原始動作碼（整數）
}
```

#### `ChatPost`

表示一條聊天訊息。

```dart
final chats = await mc.pollChatPosts();
for (final chat in chats) {
  print(chat.name);     // 玩家名
  print(chat.message);  // 訊息內容
}
```

#### `ScreenLocation`

表示螢幕位置及其所在維度。

```dart
final locations = await mc.getScreenLocations(1);
for (final loc in locations) {
  print('${loc.x}, ${loc.y}, ${loc.z}');
  print(loc.dimension); // 例如 'minecraft:overworld'
}
```

#### `MCConnectionException`

連線失敗時拋出的異常。

```dart
try {
  final mc = await Minecraft.connect(host: 'localhost');
  await mc.disconnect();
} on MCConnectionException catch (e) {
  print('Failed to connect: ${e.message}');
}
```

---

## 範例

### 事件循環

```dart
import 'package:mcapibridge/mcapibridge.dart';

void main() async {
  final mc = await Minecraft.connect();

  mc.postToChat('§aBot started! Right-click blocks to interact.');

  while (mc.connected) {
    // 處理方塊點擊
    final hits = await mc.pollBlockHits();
    for (final hit in hits) {
      if (hit.type == 'RIGHT_CLICK') {
        mc.setBlock(
          hit.pos.x.toInt(),
          hit.pos.y.toInt() + 1,
          hit.pos.z.toInt(),
          'torch',
        );
      }
    }

    // 處理聊天指令
    final chats = await mc.pollChatPosts();
    for (final chat in chats) {
      if (chat.message == '!heal') {
        mc.setHealth(chat.name, 20);
        mc.postToChat('§a${chat.name} has been healed!');
      }
    }

    await mc.delay(100);
  }
}
```

### 搭建結構

```dart
// 建造玻璃穹頂
void buildDome(Minecraft mc, int cx, int cy, int cz, int radius) {
  for (int x = -radius; x <= radius; x++) {
    for (int y = 0; y <= radius; y++) {
      for (int z = -radius; z <= radius; z++) {
        final dist = (x * x + y * y + z * z);
        if (dist <= radius * radius && dist >= (radius - 1) * (radius - 1)) {
          mc.setBlock(cx + x, cy + y, cz + z, 'glass');
        }
      }
    }
  }
}
```

### 紅石控制

```dart
import 'package:mcapibridge/mcapibridge.dart';

// 每秒切換一次燈的開關
void main() async {
  final mc = await Minecraft.connect();
  bool state = false;

  while (mc.connected) {
    state = !state;
    await mc.io.write(1, state);
    await mc.delay(1000);
  }
}
```

---

## 更多資訊

- **程式碼儲存庫**　[GitHub](https://github.com/TaotianZhufang/MCAPIBridge/tree/main/Bridges/Dart)
- **模組原始碼儲存庫**　[MCAPIBridge 模組](https://github.com/TaotianZhufang/MCAPIBridge)

### 參與貢獻

歡迎參與專案！你可以提出問題或提交拉取請求。

### 授權條款

本專案採用 MIT 授權條款，詳情請參閱 [LICENSE](LICENSE)。
