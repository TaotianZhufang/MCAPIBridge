# MCAPIBridge Dart ライブラリ

#### [English](README.md) | [简体中文](README_zh_CN.md) | [繁體中文（香港）](README_zh_HK.md) | [繁體中文（台灣）](README_zh_TW.md) | 日本語 | [한국어](README_ko_KR.md)

MCAPIBridge は Fabric または Forge で動作する Minecraft の Mod です。このライブラリを使うと、Dart や Flutter から Minecraft に接続して操作できます。

[![pub パッケージ](https://img.shields.io/pub/v/mcapibridge.svg)](https://pub.dev/packages/mcapibridge)
[![MIT ライセンス](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)

## 機能

- 🧱 **ワールドの制御**　ブロックの取得・設置、領域の埋め立て、エンティティやパーティクルの生成
- 🧑 **プレイヤー管理**　テレポート、インベントリ、ステータス効果、飛行、無敵モード
- 📺 **スクリーンシステム**　ゲーム内のスクリーンの壁に画像を送信
- 🔊 **オーディオシステム**　WAV や PCM データの読み込み、2D 音声や 3D 空間オーディオの再生
- ⚡ **IO システム**　プログラムからレッドストーン信号を読み書き
- 📡 **イベントのポーリング**　ブロックのクリックイベントとチャットメッセージを取得
- 🎯 **エンティティの制御**　速度、重力、NBT データの変更

## 対応プラットフォーム

| プラットフォーム | 対応状況 |
|----------|-----------|
| Android  | ✅        |
| iOS      | ✅        |
| Linux    | ✅        |
| macOS    | ✅        |
| Windows  | ✅        |
| ウェブ | ❌ |

> このライブラリは `dart:io` の TCP ソケットを使います。
> ブラウザーからはこの接続を直接利用できないため、ウェブには対応していません。

## はじめに

### 事前準備

1. Minecraft に **Fabric 版または Forge 版の MCAPIBridge** をインストールしてください。
2. Mod の TCP サーバーが起動していることを確認してください。既定のポートは 4711 です。

### インストール

このガイドは `1.0.5` に対応しています。次の依存関係を指定すると [pub.dev](https://pub.dev/packages/mcapibridge) から安定版を取得できます。

`pubspec.yaml` に次の依存関係を追加します。

```yaml
dependencies:
  mcapibridge: ^1.0.5
```

次のコマンドを実行します。

```bash
dart pub get
```

## 使い方

### クイックスタート

```dart
import 'package:mcapibridge/mcapibridge.dart';

void main() async {
  // Minecraft サーバーに接続
  // 既定のホストは localhost、ポートは 4711
  final mc = await Minecraft.connect(
    host: 'localhost',
    port: 4711,
  );

  // メッセージを送信
  mc.postToChat('§aHello, Minecraft! Dart is here.');

  // プレイヤーの位置を取得
  final pos = await mc.getPlayerPos();
  print('Player at: $pos');

  // 足元にダイヤモンドブロックを設置
  mc.setBlock(pos.x.toInt(), pos.y.toInt() - 1, pos.z.toInt(), 'diamond_block');

  // 使い終わったら切断
  await mc.disconnect();
}
```

---

## API リファレンス

### `Minecraft` クラス

Minecraft サーバーとの通信を担うメインクラスです。

#### 接続

##### `Minecraft.connect({host, port, timeout})`

Minecraft サーバーに接続します。

```dart
final mc = await Minecraft.connect(
  host: 'localhost',     // サーバーの IP アドレス
  port: 4711,            // サーバーのポート
  timeout: Duration(seconds: 5),
);
print(mc.connected);
```

##### `mc.reconnect({timeout})`

サーバーに再接続します。

##### `mc.disconnect()`

接続を閉じます。

##### `mc.connected`

接続中かどうかを示す真偽値のプロパティです。

---

#### 基本メソッド

##### `mc.postToChat(msg)`

チャットにメッセージを送信します。

- **msg**　メッセージ文字列。`§` を使ったカラーコードに対応しています。

```dart
mc.postToChat('§aGreen text! §cRed text!');
```

##### `mc.runCommand(cmd)`

サーバーとしてコマンドを実行します。

- **cmd**　コマンド文字列。先頭の `/` は省略してください。

```dart
mc.runCommand('time set day');
mc.runCommand('weather clear');
```

---

#### ワールドの操作

##### `mc.setBlock(x, y, z, blockId, [dimension])`

指定した位置にブロックを設置します。

- **x, y, z**　整数座標。
- **blockId**　ブロック ID の文字列。接頭辞 `minecraft:` は省略できます。
- **dimension**　ディメンション ID の文字列（省略可）。

```dart
mc.setBlock(0, 80, 0, 'stone');
mc.setBlock(0, 81, 0, 'minecraft:diamond_block');
```

##### `mc.getBlock(x, y, z, [dimension])`

指定した座標のブロック ID を取得します。

- **戻り値**　`Future<String>`。`"minecraft:grass_block"` などのブロック ID を返します。

```dart
final block = await mc.getBlock(0, 80, 0);
print(block); // minecraft:stone
```

##### `mc.spawnEntity(x, y, z, entityId, {yaw, pitch, dimension})`

指定した位置にエンティティを召喚します。

- **entityId**　`"zombie"`、`"pig"`、`"lightning_bolt"` などのエンティティ ID 文字列。
- **yaw**　水平方向の回転角度（`double`、省略可）。
- **pitch**　垂直方向の回転角度（`double`、省略可）。
- **戻り値**　`Future<int>`。エンティティ ID を返します。

```dart
final zombieId = await mc.spawnEntity(0, 80, 0, 'zombie');
print(zombieId);
```

##### `mc.spawnParticle(x, y, z, particleId, {count, dx, dy, dz, speed, dimension})`

指定した位置にパーティクルを生成します。

- **particleId**　`"flame"` や `"heart"` などのパーティクル ID 文字列。
- **count**　パーティクルの数（整数）。既定値は 10 です。
- **dx, dy, dz**　各軸方向に広がる範囲（`double`）。
- **speed**　パーティクルの速度（`double`）。

```dart
mc.spawnParticle(0, 80, 0, 'flame', count: 50, speed: 0.1);
```

##### `mc.getEntities(x, y, z, radius, [dimension])`

指定した半径内のエンティティを検索します。

- **戻り値**　`Future<List<Map>>`。各要素に `id`、`type`、`pos`（`Vec3`）が含まれます。

```dart
final entities = await mc.getEntities(0, 80, 0, 10);
for (final e in entities) {
  print('${e['type']} at ${e['pos']}');
}
```

##### `mc.setSign(x, y, z, {l1, l2, l3, l4, dimension})`

看板の文字を設定します。**指定した位置にあらかじめ看板を設置してください。**

```dart
mc.setSign(0, 80, 0, l1: 'Line 1', l2: 'Line 2', l3: 'Line 3', l4: 'Line 4');
```

##### `mc.setBlockNbt(x, y, z, nbtString, [dimension])`

ブロックエンティティの NBT データを変更します。

```dart
mc.setBlockNbt(0, 80, 0, '{Lock:"secret"}');
```

---

#### エンティティの操作

##### `mc.setEntityVelocity(entityId, vx, vy, vz)`

エンティティの速度を設定します。

```dart
mc.setEntityVelocity(zombieId, 0, 1.0, 0); // 上に向かって発射
```

##### `mc.setEntityNoGravity(entityId, {enable})`

指定したエンティティの重力を有効または無効にします。

```dart
mc.setEntityNoGravity(zombieId, enable: true);
```

##### `mc.teleportEntity(entityId, x, y, z)`

エンティティを指定座標にテレポートさせます。

```dart
mc.teleportEntity(zombieId, 100, 80, 100);
```

##### `mc.setEntityNbt(entityId, nbtString)`

エンティティの NBT データを変更します。

```dart
mc.setEntityNbt(zombieId, '{NoAI:1b,Glowing:1b}');
```

---

#### プレイヤーの操作

##### `mc.getPlayerPos([target])`

プレイヤーの位置と向きを取得します。

- **target**　プレイヤー名の文字列（省略可）。
- **戻り値**　`Future<PlayerPos>`。`x`、`y`、`z`、`yaw`、`pitch` を含みます。

```dart
final pos = await mc.getPlayerPos();
print('Position: ${pos.x}, ${pos.y}, ${pos.z}');
print('Looking: yaw=${pos.yaw}, pitch=${pos.pitch}');
```

##### `mc.getDirectionVector([target])`

プレイヤーの向きから正規化された方向ベクトルを取得します。

- **戻り値**　`Future<Vec3>`。方向ベクトルを返します。

```dart
final dir = await mc.getDirectionVector();
print(dir);
// 飛び道具の発射などに利用可能
```

##### `mc.getOnlinePlayers()`

オンラインのプレイヤー一覧を取得します。

- **戻り値**　`Future<List<Map>>`。各要素に `name` と `id` が含まれます。

```dart
final players = await mc.getOnlinePlayers();
for (final p in players) {
  print('${p['name']} (ID: ${p['id']})');
}
```

##### `mc.getPlayerDetails([target])`

プレイヤーの詳細情報を取得します。

- **戻り値**　`Future<Map?>`。次のフィールドを含みます。
  - `name`　プレイヤー名（`String`）
  - `id`　エンティティ ID（`int`）
  - `mode`　ゲームモード（`String`）
  - `health`　体力（`double`）
  - `max_health`　最大体力（`double`）
  - `food`　満腹度（`int`）
  - `held_item`　手に持っているアイテムの ID（`String`）
  - `held_count`　手に持っているアイテムの個数（`int`）

```dart
final details = await mc.getPlayerDetails('Steve');
print('Health: ${details?['health']}/${details?['max_health']}');
```

##### `mc.getPlayerEntityId(name)`

プレイヤー名からエンティティ ID を取得します。

```dart
final id = await mc.getPlayerEntityId('Steve');
print(id);
```

##### `mc.getPlayerName(entityId)`

エンティティ ID からプレイヤー名を取得します。

```dart
final name = await mc.getPlayerName(123);
print(name);
```

##### `mc.getInventory([target])`

プレイヤーのインベントリの中身を取得します。

- **戻り値**　`Future<List<Map>>`。各要素に `slot`、`id`、`count` が含まれます。

```dart
final inv = await mc.getInventory();
for (final item in inv) {
  print('Slot ${item['slot']}: ${item['id']} x${item['count']}');
}
```

---

#### プレイヤーのステータス設定

##### `mc.setHealth(target, amount)`

プレイヤーの体力を設定します。

```dart
mc.setHealth('Steve', 20.0);
```

##### `mc.setFood(target, amount)`

プレイヤーの満腹度を 0～20 の範囲で設定します。

```dart
mc.setFood('Steve', 20);
```

##### `mc.giveEffect(target, effectName, {durationSec, amplifier})`

プレイヤーにステータス効果を付与します。

```dart
mc.giveEffect('Steve', 'speed', durationSec: 60, amplifier: 2);
mc.giveEffect('Steve', 'night_vision', durationSec: 300);
```

##### `mc.setFlying(target, {allowFlight, isFlying})`

サバイバルモードでプレイヤーの飛行を許可します。

```dart
mc.setFlying('Steve', allowFlight: true, isFlying: true);
```

##### `mc.setFlySpeed(target, {speed})`

飛行速度を設定します。既定値は 0.05 です。

```dart
mc.setFlySpeed('Steve', speed: 0.1);
```

##### `mc.setWalkSpeed(target, {speed})`

歩行速度を設定します。既定値は 0.1 です。

```dart
mc.setWalkSpeed('Steve', speed: 0.2);
```

##### `mc.setGodMode(target, {enable})`

無敵モードを有効にします。

```dart
mc.setGodMode('Steve', enable: true);
```

##### `mc.lookAt(target, x, y, z)`

プレイヤーを指定座標に向けます。

```dart
mc.lookAt('Steve', 0, 100, 0); // 座標 (0, 100, 0) に視線を向ける
```

---

#### インベントリの操作

##### `mc.give(target, itemId, {count})`

プレイヤーにアイテムを与えます。

- **target**　プレイヤー名またはエンティティ ID の文字列。
- **itemId**　`"diamond"` や `"minecraft:diamond_sword"` などのアイテム ID 文字列。
- **count**　個数（整数）。既定値は 1 です。

```dart
mc.give('Steve', 'diamond', count: 64);
mc.give('Steve', 'diamond_sword');
for (final player in await mc.getOnlinePlayers()) {
  mc.give(player['name'] as String, 'golden_apple', count: 16);
}
```

##### `mc.clearInventory(target, [itemId])`

インベントリを空にするか、指定したアイテムを削除します。

```dart
mc.clearInventory('Steve');           // インベントリを空にする
mc.clearInventory('Steve', 'dirt');   // 土だけを削除
```

---

#### テレポート

##### `mc.teleport(x, y, z, [target])`

プレイヤーを指定座標にテレポートさせます。

```dart
mc.teleport(0, 80, 0);
mc.teleport(100, 80, 100, 'Steve');
```

---

#### イベント

##### `mc.pollBlockHits()`

ブロックのクリックイベントを取得します。

- **戻り値**　`Future<List<BlockHit>>`

```dart
final hits = await mc.pollBlockHits();
for (final hit in hits) {
  print('Block at ${hit.pos} was ${hit.type} by player ${hit.entityId}');
  // hit.type は 'LEFT_CLICK'、'RIGHT_CLICK'、または 'KEY_MACRO_1' から 'KEY_MACRO_5' までのいずれか
}
```

##### `mc.pollChatPosts()`

プレイヤーのチャットイベントを取得します。

- **戻り値**　`Future<List<ChatPost>>`

```dart
final chats = await mc.pollChatPosts();
for (final chat in chats) {
  print('[${chat.name}]: ${chat.message}');
}
```

---

### スクリーンの操作

##### `mc.updateScreen(screenId, base64Data, [target])`

カスタムスクリーンブロックの表示を更新します。

- **screenId**　スクリーンの整数 ID。
- **base64Data**　JPG または PNG 画像を Base64 でエンコードした文字列。
- **target**　プレイヤー名。全員を対象にするには `'@a'` を指定します。

```dart
mc.updateScreen(1, base64ImageData);
```

##### `mc.supportsScreenFrames()`

`Future<bool>` を返し、現在の接続が画像フレームのバイナリ転送に対応しているかを示します。

##### `mc.updateScreenBytes(screenId, image, [target])`

エンコード済みの JPEG または PNG データを送信します。旧バージョンでは自動的に Base64 に切り替わります。`File` でローカルファイルを読み込むには `dart:io` をインポートしてください。

- **image**　画像を格納する `Uint8List`。最大 16 MiB、縦横それぞれ 4096 ピクセルまでです。
- **target**　プレイヤー名。全員を対象にする場合は `'@a'`。

```dart
await mc.updateScreenBytes(1, await File('picture.jpg').readAsBytes());
```

##### `mc.getScreenLocations(screenId)`

指定した ID を持つすべてのスクリーンのワールド座標を取得します。

- **戻り値**　`Future<List<ScreenLocation>>`

```dart
final locations = await mc.getScreenLocations(1);
for (final loc in locations) {
  print('Screen at ${loc.x}, ${loc.y}, ${loc.z} in ${loc.dimension}');
}
```

##### `mc.registerScreen(screenId, x, y, z, [dimension])`

スクリーンの位置を手動で登録します。

```dart
mc.registerScreen(1, 0.5, 80.5, 0.5);
```

##### `mc.createScreenWall(startX, startY, startZ, width, height, {axis, screenId, dimension})`

スクリーンの壁を自動で組み立て、登録します。

- **axis**　`'x'` は東西方向、`'z'` は南北方向を表します。

```dart
mc.createScreenWall(0, 80, 0, 4, 3, axis: 'x', screenId: 1);
```

---

### `AudioManager` クラス

`mc.audio` から利用できます。

#### 音声を読み込む

##### `mc.audio.loadWav(target, audioId, filepath)`

WAV ファイルを読み込みます。ステレオは自動的にモノラルに変換されます。

```dart
await mc.audio.loadWav('@a', 'bgm', '/path/to/music.wav');
```

##### `mc.audio.loadRaw(target, audioId, pcmData, {sampleRate})`

生の PCM データ（16 ビット符号付き整数、モノラル）を読み込みます。

```dart
await mc.audio.loadRaw('@a', 'tone', pcmBytes, sampleRate: 44100);
```

##### `mc.audio.generateTone(target, audioId, {frequency, duration, sampleRate, volume})`

正弦波の音を生成します。

```dart
await mc.audio.generateTone('@a', 'beep', frequency: 440, duration: 1.0);
```

#### 再生制御

##### `mc.audio.play(target, audioId, {volume, loop})`

空間定位のない 2D 音声を再生します。

```dart
mc.audio.play('@a', 'bgm', volume: 0.8, loop: true);
```

##### `mc.audio.play3d(target, audioId, x, y, z, {volume, rolloff, loop, dimension, offset})`

3D 空間内に音源を配置して音声を再生します。

```dart
mc.audio.play3d('@a', 'explosion', 100, 80, 100, volume: 1.0, rolloff: 1.0);
```

##### `mc.audio.pause(target, audioId)`

再生を一時停止します。

```dart
mc.audio.pause('@a', 'bgm');
```

##### `mc.audio.stop(target, audioId)`

再生を停止します。

```dart
mc.audio.stop('@a', 'bgm');
```

##### `mc.audio.unload(target, audioId)`

音声をメモリから解放します。

```dart
mc.audio.unload('@a', 'bgm');
```

##### `mc.audio.setVolume(target, audioId, volume)`

再生中の音声の音量を調整します。

```dart
mc.audio.setVolume('@a', 'bgm', 0.5);
```

##### `mc.audio.setPosition(target, audioId, x, y, z)`

再生中の 3D 音源の位置を更新します。

```dart
mc.audio.setPosition('@a', 'moving_sound', 50, 80, 50);
```

##### `mc.audio.clone(target, sourceId, newId)`

同時に再生できるように音声のインスタンスを複製します。

```dart
mc.audio.clone('@a', 'gunshot', 'gunshot_2');
```

##### `mc.audio.reset()`

全プレイヤーのすべての音声をリセットします。

```dart
mc.audio.reset();
```

##### `mc.audio.playAt(audioId, x, y, z, {radius, volume})`

ワールド内の指定位置で音声を再生します。指定半径内の全プレイヤーに聞こえます。

- **audioId**　音声 ID の文字列。
- **x, y, z**　ワールド座標（`double`）。
- **radius**　音が届く半径（`double`）。既定値は 32 ブロックです。
- **volume**　音量（`double`）。範囲は 0.0～1.0 で、既定値は 1.0 です。

```dart
mc.audio.playAt('explosion', 100, 80, 100);
mc.audio.playAt('ambient', 0, 64, 0, radius: 50, volume: 0.5);
```

##### `mc.audio.playOnScreen(audioId, screenId, {volume, loop})`

指定したスクリーンに関連付けられた音声を再生します。

```dart
mc.audio.playOnScreen('ui_sound', 1, volume: 1.0);
```

##### `mc.audio.syncProgress(audioId, progress)`

音声の再生位置を同期します。

```dart
mc.audio.syncProgress('bgm', 30.5); // サーバーの再生位置を 30.5 秒に合わせる
```

---

### `IOManager` クラス

`mc.io` から IO ブロックを操作し、レッドストーン信号を制御します。

##### `mc.io.write(channelId, value)`

入力モードの IO ブロックに信号を送ります。

- **value**　`int`（0～15）または `bool` で指定します。`true` は 15、`false` は 0 に対応します。

```dart
await mc.io.write(1, 15);      // 最大強度
await mc.io.write(1, true);    // 15 と同じ
await mc.io.write(1, false);   // 信号をオフにする
```

##### `mc.io.read(channelId)`

出力モードの IO ブロックの現在の信号強度を読み取ります。

- **戻り値**　`Future<int>`。0～15 の信号強度を返します。

```dart
final power = await mc.io.read(1);
print('Signal strength: $power');
```

##### `mc.io.pollUpdates()`

未取得のブロッククリックイベントを残したまま、IO の変化を読み取ります。MCAPIBridge Beta-1.0.2 以降が必要です。

- **戻り値**　前回の呼び出し以降のすべての変化を含む `Future<List<({int channelId, int power})>>`。

```dart
for (final event in await mc.io.pollUpdates()) {
  print('${event.channelId} → ${event.power}');
}
```

##### `mc.io.isHigh(channelId, {threshold})`

信号がハイレベルかどうか（強度がしきい値を超えるか）を判定します。

```dart
if (await mc.io.isHigh(1, threshold: 7)) {
  print('Signal is high!');
}
```

##### `mc.io.isLow(channelId, {threshold})`

信号がローレベルかどうか（強度がしきい値以下か）を判定します。

```dart
if (await mc.io.isLow(1)) {
  print('Signal is low');
}
```

##### `mc.io.config(x, y, z, channelId, mode, [dimension])`

IO ブロックのチャンネルとモードを設定します。

- **mode**　`bool`、`'in'` / `'input'`、または `'out'` / `'output'` を指定できます。

```dart
await mc.io.config(0, 80, 0, 1, 'output');  // Minecraft のレッドストーン → Dart
await mc.io.config(0, 80, 1, 2, 'input');   // Dart → Minecraft のレッドストーン
```

---

### データクラス

#### `Vec3`

3 次元ベクトルまたは座標を表します。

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

`Vec3` を継承し、向きの情報を追加したクラスです。`getPlayerPos()` がこの型のオブジェクトを返します。

```dart
final pos = await mc.getPlayerPos();
print(pos.x);         // X 座標
print(pos.yaw);       // ヨー角
print(pos.pitch);     // ピッチ角
print(pos.direction); // 正規化された方向ベクトル
print(pos.forward(10)); // 視線方向に 10 ブロック進んだ位置
```

#### `BlockHit`

ブロックのクリックイベントを表します。

```dart
final hits = await mc.pollBlockHits();
for (final hit in hits) {
  print(hit.pos);       // Vec3 座標
  print(hit.face);      // クリックしたブロックの面番号（整数）
  print(hit.entityId);  // プレイヤーのエンティティ ID（整数）
  print(hit.type);      // 'LEFT_CLICK', 'RIGHT_CLICK', 'KEY_MACRO_1'...'KEY_MACRO_5'
  print(hit.action);    // 操作コードの元の値（整数）
}
```

#### `ChatPost`

チャットメッセージ 1 件を表します。

```dart
final chats = await mc.pollChatPosts();
for (final chat in chats) {
  print(chat.name);     // プレイヤー名
  print(chat.message);  // メッセージ本文
}
```

#### `ScreenLocation`

スクリーンの位置とディメンションを表します。

```dart
final locations = await mc.getScreenLocations(1);
for (final loc in locations) {
  print('${loc.x}, ${loc.y}, ${loc.z}');
  print(loc.dimension); // 'minecraft:overworld' など
}
```

#### `MCConnectionException`

接続に失敗したときにスローされる例外です。

```dart
try {
  final mc = await Minecraft.connect(host: 'localhost');
  await mc.disconnect();
} on MCConnectionException catch (e) {
  print('Failed to connect: ${e.message}');
}
```

---

## 使用例

### イベントループ

```dart
import 'package:mcapibridge/mcapibridge.dart';

void main() async {
  final mc = await Minecraft.connect();

  mc.postToChat('§aBot started! Right-click blocks to interact.');

  while (mc.connected) {
    // ブロックのクリックを処理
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

    // チャットコマンドを処理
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

### 建築

```dart
// ガラスのドームを作る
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

### レッドストーンの制御

```dart
import 'package:mcapibridge/mcapibridge.dart';

// 1 秒ごとにランプの点灯と消灯を切り替える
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

## 関連情報

- **ソースコード**　[GitHub](https://github.com/TaotianZhufang/MCAPIBridge/tree/main/Bridges/Dart)
- **Mod のリポジトリ**　[MCAPIBridge Mod](https://github.com/TaotianZhufang/MCAPIBridge)

### 開発への参加

ご協力を歓迎します！Issue やプルリクエストをお寄せください。

### ライセンス

このプロジェクトには MIT ライセンスが適用されます。詳細は [LICENSE](LICENSE) を参照してください。
