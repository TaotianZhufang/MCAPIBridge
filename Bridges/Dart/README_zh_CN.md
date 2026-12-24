# MCAPIBridge Dart 库

#### [English](README.md) | 简体中文 | [繁體中文（香港）](README_zh_HK.md) | [繁體中文（台灣）](README_zh_TW.md) | [日本語](README_ja_JP.md) | [한국어](README_ko_KR.md)

MCAPIBridge 是一款使用 Fabric 或 Forge 加载的 Minecraft 模组。你可以通过这个库用 Dart 或 Flutter 连接并控制 Minecraft。

[![pub 软件包](https://img.shields.io/pub/v/mcapibridge.svg)](https://pub.dev/packages/mcapibridge)
[![MIT 许可证](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)

## 功能

- 🧱 **世界控制**　读写方块、填充区域、生成实体和粒子
- 🧑 **玩家管理**　传送、物品栏、状态效果、飞行与无敌模式
- 📺 **屏幕系统**　向游戏中的屏幕墙发送图像
- 🔊 **音频系统**　加载 WAV 或 PCM 数据，播放 2D 音频或 3D 定位音频
- ⚡ **IO 系统**　通过程序读写红石信号
- 📡 **事件轮询**　获取方块点击事件和聊天消息
- 🎯 **实体控制**　调整速度、重力和 NBT 数据

## 平台支持

| 平台 | 是否支持 |
|----------|-----------|
| Android  | ✅        |
| iOS      | ✅        |
| Linux    | ✅        |
| macOS    | ✅        |
| Windows  | ✅        |
| 网页 | ❌ |

> 此库通过 `dart:io` 使用 TCP 套接字。
> 浏览器无法直接使用这种连接，因此不支持网页端。

## 入门

### 准备工作

1. 在 Minecraft 中安装 **MCAPIBridge Fabric 或 Forge 模组**。
2. 确保模组的 TCP 服务已启动，默认端口为 4711。

### 安装

本说明对应 `1.0.5`。以下依赖从 [pub.dev](https://pub.dev/packages/mcapibridge) 获取稳定版。

在 `pubspec.yaml` 中添加以下依赖。

```yaml
dependencies:
  mcapibridge: ^1.0.5
```

然后执行以下命令。

```bash
dart pub get
```

## 使用方法

### 快速开始

```dart
import 'package:mcapibridge/mcapibridge.dart';

void main() async {
  // 连接到 Minecraft 服务器
  // 默认主机为 localhost，端口为 4711
  final mc = await Minecraft.connect(
    host: 'localhost',
    port: 4711,
  );

  // 发送一条消息
  mc.postToChat('§aHello, Minecraft! Dart is here.');

  // 获取玩家位置
  final pos = await mc.getPlayerPos();
  print('Player at: $pos');

  // 在脚下放置钻石块
  mc.setBlock(pos.x.toInt(), pos.y.toInt() - 1, pos.z.toInt(), 'diamond_block');

  // 使用完毕后断开连接
  await mc.disconnect();
}
```

---

## API 参考

### `Minecraft` 类

用于与 Minecraft 服务器通信的主类。

#### 连接

##### `Minecraft.connect({host, port, timeout})`

建立与 Minecraft 服务器的连接。

```dart
final mc = await Minecraft.connect(
  host: 'localhost',     // 服务器 IP
  port: 4711,            // 服务器端口
  timeout: Duration(seconds: 5),
);
print(mc.connected);
```

##### `mc.reconnect({timeout})`

重新连接到服务器。

##### `mc.disconnect()`

关闭连接。

##### `mc.connected`

表示连接状态的布尔属性。

---

#### 基本方法

##### `mc.postToChat(msg)`

向聊天栏发送消息。

- **msg**　消息字符串，支持 `§` 颜色代码。

```dart
mc.postToChat('§aGreen text! §cRed text!');
```

##### `mc.runCommand(cmd)`

以服务器身份执行命令。

- **cmd**　命令字符串，开头省略 `/`。

```dart
mc.runCommand('time set day');
mc.runCommand('weather clear');
```

---

#### 世界操作

##### `mc.setBlock(x, y, z, blockId, [dimension])`

在指定位置放置方块。

- **x, y, z**　整数坐标。
- **blockId**　方块 ID 字符串。可省略 `minecraft:` 前缀。
- **dimension**　可选的维度 ID 字符串。

```dart
mc.setBlock(0, 80, 0, 'stone');
mc.setBlock(0, 81, 0, 'minecraft:diamond_block');
```

##### `mc.getBlock(x, y, z, [dimension])`

获取指定坐标的方块 ID。

- **返回值**　`Future<String>`，返回方块 ID，如 `"minecraft:grass_block"`。

```dart
final block = await mc.getBlock(0, 80, 0);
print(block); // minecraft:stone
```

##### `mc.spawnEntity(x, y, z, entityId, {yaw, pitch, dimension})`

在指定位置生成实体。

- **entityId**　实体 ID 字符串，例如 `"zombie"`、`"pig"`、`"lightning_bolt"`。
- **yaw**　可选的水平旋转角度（`double`）。
- **pitch**　可选的垂直旋转角度（`double`）。
- **返回值**　`Future<int>`，返回实体 ID。

```dart
final zombieId = await mc.spawnEntity(0, 80, 0, 'zombie');
print(zombieId);
```

##### `mc.spawnParticle(x, y, z, particleId, {count, dx, dy, dz, speed, dimension})`

在指定位置生成粒子。

- **particleId**　粒子 ID 字符串，例如 `"flame"`、`"heart"`。
- **count**　粒子数量（整数），默认为 10。
- **dx, dy, dz**　各方向的扩散范围（`double`）。
- **speed**　粒子速度（`double`）。

```dart
mc.spawnParticle(0, 80, 0, 'flame', count: 50, speed: 0.1);
```

##### `mc.getEntities(x, y, z, radius, [dimension])`

在指定半径内查询实体。

- **返回值**　`Future<List<Map>>`，每项包含 `id`、`type` 和 `pos`（`Vec3`）。

```dart
final entities = await mc.getEntities(0, 80, 0, 10);
for (final e in entities) {
  print('${e['type']} at ${e['pos']}');
}
```

##### `mc.setSign(x, y, z, {l1, l2, l3, l4, dimension})`

设置告示牌文字。**指定位置必须已经放置告示牌。**

```dart
mc.setSign(0, 80, 0, l1: 'Line 1', l2: 'Line 2', l3: 'Line 3', l4: 'Line 4');
```

##### `mc.setBlockNbt(x, y, z, nbtString, [dimension])`

修改方块实体的 NBT 数据。

```dart
mc.setBlockNbt(0, 80, 0, '{Lock:"secret"}');
```

---

#### 实体操作

##### `mc.setEntityVelocity(entityId, vx, vy, vz)`

设置实体的速度。

```dart
mc.setEntityVelocity(zombieId, 0, 1.0, 0); // 向上发射
```

##### `mc.setEntityNoGravity(entityId, {enable})`

为指定实体开启或关闭重力。

```dart
mc.setEntityNoGravity(zombieId, enable: true);
```

##### `mc.teleportEntity(entityId, x, y, z)`

将实体传送至指定坐标。

```dart
mc.teleportEntity(zombieId, 100, 80, 100);
```

##### `mc.setEntityNbt(entityId, nbtString)`

修改实体的 NBT 数据。

```dart
mc.setEntityNbt(zombieId, '{NoAI:1b,Glowing:1b}');
```

---

#### 玩家操作

##### `mc.getPlayerPos([target])`

获取玩家的位置与朝向。

- **target**　可选的玩家名字符串。
- **返回值**　`Future<PlayerPos>`，包含 `x`、`y`、`z`、`yaw` 和 `pitch`。

```dart
final pos = await mc.getPlayerPos();
print('Position: ${pos.x}, ${pos.y}, ${pos.z}');
print('Looking: yaw=${pos.yaw}, pitch=${pos.pitch}');
```

##### `mc.getDirectionVector([target])`

根据玩家的朝向获取归一化方向向量。

- **返回值**　`Future<Vec3>`，返回方向向量。

```dart
final dir = await mc.getDirectionVector();
print(dir);
// 可用于发射抛射物
```

##### `mc.getOnlinePlayers()`

获取在线玩家列表。

- **返回值**　`Future<List<Map>>`，每项包含 `name` 和 `id`。

```dart
final players = await mc.getOnlinePlayers();
for (final p in players) {
  print('${p['name']} (ID: ${p['id']})');
}
```

##### `mc.getPlayerDetails([target])`

获取玩家的详细信息。

- **返回值**　`Future<Map?>`，包含以下字段。
  - `name`　玩家名（`String`）
  - `id`　实体 ID（`int`）
  - `mode`　游戏模式（`String`）
  - `health`　生命值（`double`）
  - `max_health`　生命值上限（`double`）
  - `food`　饥饿值（`int`）
  - `held_item`　手持物品 ID（`String`）
  - `held_count`　手持物品数量（`int`）

```dart
final details = await mc.getPlayerDetails('Steve');
print('Health: ${details?['health']}/${details?['max_health']}');
```

##### `mc.getPlayerEntityId(name)`

根据玩家名获取玩家的实体 ID。

```dart
final id = await mc.getPlayerEntityId('Steve');
print(id);
```

##### `mc.getPlayerName(entityId)`

根据实体 ID 获取玩家名。

```dart
final name = await mc.getPlayerName(123);
print(name);
```

##### `mc.getInventory([target])`

获取玩家的物品栏。

- **返回值**　`Future<List<Map>>`，每项包含 `slot`、`id` 和 `count`。

```dart
final inv = await mc.getInventory();
for (final item in inv) {
  print('Slot ${item['slot']}: ${item['id']} x${item['count']}');
}
```

---

#### 玩家状态设置

##### `mc.setHealth(target, amount)`

设置玩家的生命值。

```dart
mc.setHealth('Steve', 20.0);
```

##### `mc.setFood(target, amount)`

设置玩家的饥饿值（0 至 20）。

```dart
mc.setFood('Steve', 20);
```

##### `mc.giveEffect(target, effectName, {durationSec, amplifier})`

为玩家施加状态效果。

```dart
mc.giveEffect('Steve', 'speed', durationSec: 60, amplifier: 2);
mc.giveEffect('Steve', 'night_vision', durationSec: 300);
```

##### `mc.setFlying(target, {allowFlight, isFlying})`

允许玩家在生存模式下飞行。

```dart
mc.setFlying('Steve', allowFlight: true, isFlying: true);
```

##### `mc.setFlySpeed(target, {speed})`

设置飞行速度，默认为 0.05。

```dart
mc.setFlySpeed('Steve', speed: 0.1);
```

##### `mc.setWalkSpeed(target, {speed})`

设置行走速度，默认为 0.1。

```dart
mc.setWalkSpeed('Steve', speed: 0.2);
```

##### `mc.setGodMode(target, {enable})`

开启无敌模式。

```dart
mc.setGodMode('Steve', enable: true);
```

##### `mc.lookAt(target, x, y, z)`

让玩家看向指定坐标。

```dart
mc.lookAt('Steve', 0, 100, 0); // 看向坐标 (0, 100, 0)
```

---

#### 物品栏操作

##### `mc.give(target, itemId, {count})`

给予玩家物品。

- **target**　玩家名或实体 ID 字符串。
- **itemId**　物品 ID 字符串，例如 `"diamond"`、`"minecraft:diamond_sword"`。
- **count**　数量（整数），默认为 1。

```dart
mc.give('Steve', 'diamond', count: 64);
mc.give('Steve', 'diamond_sword');
for (final player in await mc.getOnlinePlayers()) {
  mc.give(player['name'] as String, 'golden_apple', count: 16);
}
```

##### `mc.clearInventory(target, [itemId])`

清空物品栏或移除指定物品。

```dart
mc.clearInventory('Steve');           // 清空物品栏
mc.clearInventory('Steve', 'dirt');   // 只清除泥土
```

---

#### 传送

##### `mc.teleport(x, y, z, [target])`

将玩家传送至指定坐标。

```dart
mc.teleport(0, 80, 0);
mc.teleport(100, 80, 100, 'Steve');
```

---

#### 事件

##### `mc.pollBlockHits()`

获取方块点击事件。

- **返回值**　`Future<List<BlockHit>>`

```dart
final hits = await mc.pollBlockHits();
for (final hit in hits) {
  print('Block at ${hit.pos} was ${hit.type} by player ${hit.entityId}');
  // hit.type 可以是 'LEFT_CLICK'、'RIGHT_CLICK' 或 'KEY_MACRO_1' 至 'KEY_MACRO_5'
}
```

##### `mc.pollChatPosts()`

获取玩家聊天事件。

- **返回值**　`Future<List<ChatPost>>`

```dart
final chats = await mc.pollChatPosts();
for (final chat in chats) {
  print('[${chat.name}]: ${chat.message}');
}
```

---

### 屏幕操作

##### `mc.updateScreen(screenId, base64Data, [target])`

更新自定义屏幕方块的显示内容。

- **screenId**　屏幕的整数 ID。
- **base64Data**　使用 Base64 编码的 JPG 或 PNG 图片字符串。
- **target**　玩家名，`'@a'` 表示所有玩家。

```dart
mc.updateScreen(1, base64ImageData);
```

##### `mc.supportsScreenFrames()`

返回 `Future<bool>`，表示当前连接是否支持二进制图像帧。

##### `mc.updateScreenBytes(screenId, image, [target])`

发送编码后的 JPEG 或 PNG 数据，旧版自动回退到 Base64。使用 `File` 读取本地文件时需要导入 `dart:io`。

- **image**　存放图像的 `Uint8List`，最大为 16 MiB，每边最多 4096 像素。
- **target**　玩家名或表示所有玩家的 `'@a'`。

```dart
await mc.updateScreenBytes(1, await File('picture.jpg').readAsBytes());
```

##### `mc.getScreenLocations(screenId)`

获取指定 ID 的所有屏幕在世界中的坐标。

- **返回值**　`Future<List<ScreenLocation>>`

```dart
final locations = await mc.getScreenLocations(1);
for (final loc in locations) {
  print('Screen at ${loc.x}, ${loc.y}, ${loc.z} in ${loc.dimension}');
}
```

##### `mc.registerScreen(screenId, x, y, z, [dimension])`

手动注册屏幕位置。

```dart
mc.registerScreen(1, 0.5, 80.5, 0.5);
```

##### `mc.createScreenWall(startX, startY, startZ, width, height, {axis, screenId, dimension})`

自动搭建并注册屏幕墙。

- **axis**　`'x'` 表示东西向，`'z'` 表示南北向。

```dart
mc.createScreenWall(0, 80, 0, 4, 3, axis: 'x', screenId: 1);
```

---

### `AudioManager` 类

通过 `mc.audio` 访问。

#### 加载音频

##### `mc.audio.loadWav(target, audioId, filepath)`

加载 WAV 文件。立体声会自动转换成单声道。

```dart
await mc.audio.loadWav('@a', 'bgm', '/path/to/music.wav');
```

##### `mc.audio.loadRaw(target, audioId, pcmData, {sampleRate})`

加载原始 PCM 数据（16 位有符号整数，单声道）。

```dart
await mc.audio.loadRaw('@a', 'tone', pcmBytes, sampleRate: 44100);
```

##### `mc.audio.generateTone(target, audioId, {frequency, duration, sampleRate, volume})`

生成正弦波音调。

```dart
await mc.audio.generateTone('@a', 'beep', frequency: 440, duration: 1.0);
```

#### 播放控制

##### `mc.audio.play(target, audioId, {volume, loop})`

播放 2D 音频，不使用空间定位。

```dart
mc.audio.play('@a', 'bgm', volume: 0.8, loop: true);
```

##### `mc.audio.play3d(target, audioId, x, y, z, {volume, rolloff, loop, dimension, offset})`

播放带有 3D 空间定位的音频。

```dart
mc.audio.play3d('@a', 'explosion', 100, 80, 100, volume: 1.0, rolloff: 1.0);
```

##### `mc.audio.pause(target, audioId)`

暂停播放。

```dart
mc.audio.pause('@a', 'bgm');
```

##### `mc.audio.stop(target, audioId)`

停止播放。

```dart
mc.audio.stop('@a', 'bgm');
```

##### `mc.audio.unload(target, audioId)`

从内存卸载音频。

```dart
mc.audio.unload('@a', 'bgm');
```

##### `mc.audio.setVolume(target, audioId, volume)`

调整正在播放的音频音量。

```dart
mc.audio.setVolume('@a', 'bgm', 0.5);
```

##### `mc.audio.setPosition(target, audioId, x, y, z)`

更新正在播放的 3D 音源位置。

```dart
mc.audio.setPosition('@a', 'moving_sound', 50, 80, 50);
```

##### `mc.audio.clone(target, sourceId, newId)`

克隆音频实例，以便同时播放。

```dart
mc.audio.clone('@a', 'gunshot', 'gunshot_2');
```

##### `mc.audio.reset()`

重置所有玩家的全部音频。

```dart
mc.audio.reset();
```

##### `mc.audio.playAt(audioId, x, y, z, {radius, volume})`

在世界中的指定位置播放音频，半径内的所有玩家都能听到。

- **audioId**　音频 ID 字符串。
- **x, y, z**　世界坐标，使用 `double`。
- **radius**　可听半径（`double`），默认为 32 格。
- **volume**　音量（`double`），范围为 0.0 至 1.0，默认为 1.0。

```dart
mc.audio.playAt('explosion', 100, 80, 100);
mc.audio.playAt('ambient', 0, 64, 0, radius: 50, volume: 0.5);
```

##### `mc.audio.playOnScreen(audioId, screenId, {volume, loop})`

播放与指定屏幕关联的音频。

```dart
mc.audio.playOnScreen('ui_sound', 1, volume: 1.0);
```

##### `mc.audio.syncProgress(audioId, progress)`

同步音频播放进度。

```dart
mc.audio.syncProgress('bgm', 30.5); // 将服务端的播放进度同步至 30.5 秒
```

---

### `IOManager` 类

通过 `mc.io` 与 IO 方块交互，控制红石信号。

##### `mc.io.write(channelId, value)`

向处于输入模式的 IO 方块发送信号。

- **value**　使用 `int`（0 至 15）或 `bool`，`true` 为 15，`false` 为 0。

```dart
await mc.io.write(1, 15);      // 满强度
await mc.io.write(1, true);    // 相当于 15
await mc.io.write(1, false);   // 关闭信号
```

##### `mc.io.read(channelId)`

读取处于输出模式的 IO 方块的当前信号强度。

- **返回值**　`Future<int>`，返回 0 至 15 的信号强度。

```dart
final power = await mc.io.read(1);
print('Signal strength: $power');
```

##### `mc.io.pollUpdates()`

读取 IO 变化，保留尚未读取的方块点击事件。需要 MCAPIBridge Beta-1.0.2 或更高版本。

- **返回值**　包含自上次调用以来所有变化的 `Future<List<({int channelId, int power})>>`。

```dart
for (final event in await mc.io.pollUpdates()) {
  print('${event.channelId} → ${event.power}');
}
```

##### `mc.io.isHigh(channelId, {threshold})`

判断是否为高电平（信号强度大于阈值）。

```dart
if (await mc.io.isHigh(1, threshold: 7)) {
  print('Signal is high!');
}
```

##### `mc.io.isLow(channelId, {threshold})`

判断是否为低电平（信号强度小于或等于阈值）。

```dart
if (await mc.io.isLow(1)) {
  print('Signal is low');
}
```

##### `mc.io.config(x, y, z, channelId, mode, [dimension])`

设置 IO 方块的通道和模式。

- **mode**　可使用 `bool`、`'in'` / `'input'` 或 `'out'` / `'output'`。

```dart
await mc.io.config(0, 80, 0, 1, 'output');  // MC 红石 → Dart
await mc.io.config(0, 80, 1, 2, 'input');   // Dart → MC 红石
```

---

### 数据类

#### `Vec3`

表示三维向量或坐标。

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

继承 `Vec3`，增加朝向信息，由 `getPlayerPos()` 返回。

```dart
final pos = await mc.getPlayerPos();
print(pos.x);         // X 坐标
print(pos.yaw);       // 偏航角
print(pos.pitch);     // 俯仰角
print(pos.direction); // 归一化方向向量
print(pos.forward(10)); // 视线前方 10 格的位置
```

#### `BlockHit`

表示一次方块点击事件。

```dart
final hits = await mc.pollBlockHits();
for (final hit in hits) {
  print(hit.pos);       // Vec3 坐标
  print(hit.face);      // 点击的方块面编号（整数）
  print(hit.entityId);  // 玩家实体 ID（整数）
  print(hit.type);      // 'LEFT_CLICK', 'RIGHT_CLICK', 'KEY_MACRO_1'...'KEY_MACRO_5'
  print(hit.action);    // 原始动作码（整数）
}
```

#### `ChatPost`

表示一条聊天消息。

```dart
final chats = await mc.pollChatPosts();
for (final chat in chats) {
  print(chat.name);     // 玩家名
  print(chat.message);  // 消息内容
}
```

#### `ScreenLocation`

表示屏幕位置及其所在维度。

```dart
final locations = await mc.getScreenLocations(1);
for (final loc in locations) {
  print('${loc.x}, ${loc.y}, ${loc.z}');
  print(loc.dimension); // 例如 'minecraft:overworld'
}
```

#### `MCConnectionException`

连接失败时抛出的异常。

```dart
try {
  final mc = await Minecraft.connect(host: 'localhost');
  await mc.disconnect();
} on MCConnectionException catch (e) {
  print('Failed to connect: ${e.message}');
}
```

---

## 示例

### 事件循环

```dart
import 'package:mcapibridge/mcapibridge.dart';

void main() async {
  final mc = await Minecraft.connect();

  mc.postToChat('§aBot started! Right-click blocks to interact.');

  while (mc.connected) {
    // 处理方块点击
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

    // 处理聊天命令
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

### 搭建结构

```dart
// 建造玻璃穹顶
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

### 红石控制

```dart
import 'package:mcapibridge/mcapibridge.dart';

// 每秒切换一次灯的开关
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

## 更多信息

- **代码仓库**　[GitHub](https://github.com/TaotianZhufang/MCAPIBridge/tree/main/Bridges/Dart)
- **模组仓库**　[MCAPIBridge 模组](https://github.com/TaotianZhufang/MCAPIBridge)

### 参与贡献

欢迎参与项目！你可以提出问题或提交拉取请求。

### 许可证

本项目采用 MIT 许可证，详情请参阅 [LICENSE](LICENSE)。
