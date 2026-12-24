# MCAPIBridge Dart 라이브러리

#### [English](README.md) | [简体中文](README_zh_CN.md) | [繁體中文（香港）](README_zh_HK.md) | [繁體中文（台灣）](README_zh_TW.md) | [日本語](README_ja_JP.md) | 한국어

MCAPIBridge는 Fabric 또는 Forge에서 작동하는 Minecraft 모드입니다. 이 라이브러리를 사용하면 Dart나 Flutter에서 Minecraft에 연결해 게임을 제어할 수 있습니다.

[![pub 패키지](https://img.shields.io/pub/v/mcapibridge.svg)](https://pub.dev/packages/mcapibridge)
[![MIT 라이선스](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)

## 기능

- 🧱 **월드 제어**　블록 조회 및 설치, 영역 채우기, 엔티티 및 입자 생성
- 🧑 **플레이어 관리**　순간이동, 보관함, 상태 효과, 비행, 무적 모드
- 📺 **스크린 시스템**　게임 내 스크린 벽으로 이미지 전송
- 🔊 **오디오 시스템**　WAV 또는 PCM 데이터 불러오기, 2D 오디오 또는 3D 위치 기반 오디오 재생
- ⚡ **IO 시스템**　프로그램에서 레드스톤 신호 읽기 및 쓰기
- 📡 **이벤트 폴링**　블록 클릭 이벤트 및 채팅 메시지 조회
- 🎯 **엔티티 제어**　속도, 중력 및 NBT 데이터 조정

## 지원 플랫폼

| 플랫폼 | 지원 여부 |
|----------|-----------|
| Android  | ✅        |
| iOS      | ✅        |
| Linux    | ✅        |
| macOS    | ✅        |
| Windows  | ✅        |
| 웹 | ❌ |

> 이 라이브러리는 `dart:io`의 TCP 소켓을 사용합니다.
> 브라우저에서는 이 방식으로 직접 연결할 수 없어 웹을 지원하지 않습니다.

## 시작하기

### 준비 사항

1. Minecraft에 **Fabric용 또는 Forge용 MCAPIBridge 모드**를 설치하세요.
2. 모드의 TCP 서버가 실행 중인지 확인하세요. 기본 포트는 4711입니다.

### 설치

이 문서는 `1.0.5` 버전을 기준으로 설명합니다. 아래 의존성을 추가하면 [pub.dev](https://pub.dev/packages/mcapibridge)에서 안정 버전을 가져옵니다.

`pubspec.yaml`에 다음 의존성을 추가합니다.

```yaml
dependencies:
  mcapibridge: ^1.0.5
```

그런 다음 아래 명령어를 실행합니다.

```bash
dart pub get
```

## 사용 방법

### 빠른 시작

```dart
import 'package:mcapibridge/mcapibridge.dart';

void main() async {
  // Minecraft 서버에 연결
  // 기본 호스트는 localhost, 포트는 4711
  final mc = await Minecraft.connect(
    host: 'localhost',
    port: 4711,
  );

  // 메시지 전송
  mc.postToChat('§aHello, Minecraft! Dart is here.');

  // 플레이어 위치 가져오기
  final pos = await mc.getPlayerPos();
  print('Player at: $pos');

  // 발밑에 다이아몬드 블록 설치
  mc.setBlock(pos.x.toInt(), pos.y.toInt() - 1, pos.z.toInt(), 'diamond_block');

  // 사용 후 연결 종료
  await mc.disconnect();
}
```

---

## API 참조

### `Minecraft` 클래스

Minecraft 서버와의 통신을 담당하는 기본 클래스입니다.

#### 연결

##### `Minecraft.connect({host, port, timeout})`

Minecraft 서버에 연결합니다.

```dart
final mc = await Minecraft.connect(
  host: 'localhost',     // 서버 IP 주소
  port: 4711,            // 서버 포트
  timeout: Duration(seconds: 5),
);
print(mc.connected);
```

##### `mc.reconnect({timeout})`

서버에 다시 연결합니다.

##### `mc.disconnect()`

연결을 닫습니다.

##### `mc.connected`

연결 상태를 나타내는 불리언 속성입니다.

---

#### 기본 메서드

##### `mc.postToChat(msg)`

채팅에 메시지를 보냅니다.

- **msg**　메시지 문자열입니다. `§` 색상 코드를 지원합니다.

```dart
mc.postToChat('§aGreen text! §cRed text!');
```

##### `mc.runCommand(cmd)`

서버 권한으로 명령어를 실행합니다.

- **cmd**　명령어 문자열입니다. 맨 앞의 `/` 기호는 생략하세요.

```dart
mc.runCommand('time set day');
mc.runCommand('weather clear');
```

---

#### 월드 조작

##### `mc.setBlock(x, y, z, blockId, [dimension])`

지정한 위치에 블록을 설치합니다.

- **x, y, z**　정수 좌표입니다.
- **blockId**　블록 ID 문자열입니다. `minecraft:` 접두사는 생략할 수 있습니다.
- **dimension**　차원 ID 문자열입니다(선택 사항).

```dart
mc.setBlock(0, 80, 0, 'stone');
mc.setBlock(0, 81, 0, 'minecraft:diamond_block');
```

##### `mc.getBlock(x, y, z, [dimension])`

지정한 좌표의 블록 ID를 가져옵니다.

- **반환값**　`Future<String>` 형식으로 `"minecraft:grass_block"` 같은 블록 ID를 반환합니다.

```dart
final block = await mc.getBlock(0, 80, 0);
print(block); // minecraft:stone
```

##### `mc.spawnEntity(x, y, z, entityId, {yaw, pitch, dimension})`

지정한 위치에 엔티티를 소환합니다.

- **entityId**　`"zombie"`, `"pig"`, `"lightning_bolt"` 같은 엔티티 ID 문자열입니다.
- **yaw**　수평 회전 각도입니다(`double`, 선택 사항).
- **pitch**　수직 회전 각도입니다(`double`, 선택 사항).
- **반환값**　`Future<int>` 형식으로 엔티티 ID를 반환합니다.

```dart
final zombieId = await mc.spawnEntity(0, 80, 0, 'zombie');
print(zombieId);
```

##### `mc.spawnParticle(x, y, z, particleId, {count, dx, dy, dz, speed, dimension})`

지정한 위치에 입자를 생성합니다.

- **particleId**　`"flame"`, `"heart"` 같은 입자 ID 문자열입니다.
- **count**　입자 수입니다(정수). 기본값은 10입니다.
- **dx, dy, dz**　각 축 방향으로 퍼지는 범위입니다(`double`).
- **speed**　입자 속도입니다(`double`).

```dart
mc.spawnParticle(0, 80, 0, 'flame', count: 50, speed: 0.1);
```

##### `mc.getEntities(x, y, z, radius, [dimension])`

지정한 반경 안의 엔티티를 검색합니다.

- **반환값**　`Future<List<Map>>` 형식이며 각 항목에 `id`, `type`, `pos`(`Vec3`)가 포함됩니다.

```dart
final entities = await mc.getEntities(0, 80, 0, 10);
for (final e in entities) {
  print('${e['type']} at ${e['pos']}');
}
```

##### `mc.setSign(x, y, z, {l1, l2, l3, l4, dimension})`

표지판의 글을 설정합니다. **지정한 위치에 표지판이 미리 설치되어 있어야 합니다.**

```dart
mc.setSign(0, 80, 0, l1: 'Line 1', l2: 'Line 2', l3: 'Line 3', l4: 'Line 4');
```

##### `mc.setBlockNbt(x, y, z, nbtString, [dimension])`

블록 엔티티의 NBT 데이터를 수정합니다.

```dart
mc.setBlockNbt(0, 80, 0, '{Lock:"secret"}');
```

---

#### 엔티티 조작

##### `mc.setEntityVelocity(entityId, vx, vy, vz)`

엔티티의 속도를 설정합니다.

```dart
mc.setEntityVelocity(zombieId, 0, 1.0, 0); // 위로 발사
```

##### `mc.setEntityNoGravity(entityId, {enable})`

지정한 엔티티의 중력을 켜거나 끕니다.

```dart
mc.setEntityNoGravity(zombieId, enable: true);
```

##### `mc.teleportEntity(entityId, x, y, z)`

엔티티를 지정한 좌표로 순간이동시킵니다.

```dart
mc.teleportEntity(zombieId, 100, 80, 100);
```

##### `mc.setEntityNbt(entityId, nbtString)`

엔티티의 NBT 데이터를 수정합니다.

```dart
mc.setEntityNbt(zombieId, '{NoAI:1b,Glowing:1b}');
```

---

#### 플레이어 조작

##### `mc.getPlayerPos([target])`

플레이어의 위치와 방향을 가져옵니다.

- **target**　플레이어 이름 문자열입니다(선택 사항).
- **반환값**　`Future<PlayerPos>` 형식이며 `x`, `y`, `z`, `yaw`, `pitch`를 포함합니다.

```dart
final pos = await mc.getPlayerPos();
print('Position: ${pos.x}, ${pos.y}, ${pos.z}');
print('Looking: yaw=${pos.yaw}, pitch=${pos.pitch}');
```

##### `mc.getDirectionVector([target])`

플레이어가 바라보는 방향을 정규화한 방향 벡터로 가져옵니다.

- **반환값**　`Future<Vec3>` 형식으로 방향 벡터를 반환합니다.

```dart
final dir = await mc.getDirectionVector();
print(dir);
// 발사체를 날릴 때 사용 가능
```

##### `mc.getOnlinePlayers()`

접속 중인 플레이어 목록을 가져옵니다.

- **반환값**　`Future<List<Map>>` 형식이며 각 항목에 `name` 및 `id`가 포함됩니다.

```dart
final players = await mc.getOnlinePlayers();
for (final p in players) {
  print('${p['name']} (ID: ${p['id']})');
}
```

##### `mc.getPlayerDetails([target])`

플레이어의 상세 정보를 가져옵니다.

- **반환값**　`Future<Map?>` 형식이며 다음 필드를 포함합니다.
  - `name`　플레이어 이름(`String`)
  - `id`　엔티티 ID(`int`)
  - `mode`　게임 모드(`String`)
  - `health`　체력(`double`)
  - `max_health`　최대 체력(`double`)
  - `food`　허기(`int`)
  - `held_item`　손에 든 아이템 ID(`String`)
  - `held_count`　손에 든 아이템 수(`int`)

```dart
final details = await mc.getPlayerDetails('Steve');
print('Health: ${details?['health']}/${details?['max_health']}');
```

##### `mc.getPlayerEntityId(name)`

플레이어 이름으로 엔티티 ID를 가져옵니다.

```dart
final id = await mc.getPlayerEntityId('Steve');
print(id);
```

##### `mc.getPlayerName(entityId)`

엔티티 ID로 플레이어 이름을 가져옵니다.

```dart
final name = await mc.getPlayerName(123);
print(name);
```

##### `mc.getInventory([target])`

플레이어의 보관함 내용을 가져옵니다.

- **반환값**　`Future<List<Map>>` 형식이며 각 항목에 `slot`, `id`, `count`가 포함됩니다.

```dart
final inv = await mc.getInventory();
for (final item in inv) {
  print('Slot ${item['slot']}: ${item['id']} x${item['count']}');
}
```

---

#### 플레이어 상태 설정

##### `mc.setHealth(target, amount)`

플레이어의 체력을 설정합니다.

```dart
mc.setHealth('Steve', 20.0);
```

##### `mc.setFood(target, amount)`

플레이어의 허기를 0~20 범위에서 설정합니다.

```dart
mc.setFood('Steve', 20);
```

##### `mc.giveEffect(target, effectName, {durationSec, amplifier})`

플레이어에게 상태 효과를 부여합니다.

```dart
mc.giveEffect('Steve', 'speed', durationSec: 60, amplifier: 2);
mc.giveEffect('Steve', 'night_vision', durationSec: 300);
```

##### `mc.setFlying(target, {allowFlight, isFlying})`

서바이벌 모드에서 플레이어의 비행을 허용합니다.

```dart
mc.setFlying('Steve', allowFlight: true, isFlying: true);
```

##### `mc.setFlySpeed(target, {speed})`

비행 속도를 설정합니다. 기본값은 0.05입니다.

```dart
mc.setFlySpeed('Steve', speed: 0.1);
```

##### `mc.setWalkSpeed(target, {speed})`

걷기 속도를 설정합니다. 기본값은 0.1입니다.

```dart
mc.setWalkSpeed('Steve', speed: 0.2);
```

##### `mc.setGodMode(target, {enable})`

무적 모드를 켭니다.

```dart
mc.setGodMode('Steve', enable: true);
```

##### `mc.lookAt(target, x, y, z)`

플레이어가 지정한 좌표를 바라보게 합니다.

```dart
mc.lookAt('Steve', 0, 100, 0); // 좌표 (0, 100, 0) 바라보기
```

---

#### 보관함 조작

##### `mc.give(target, itemId, {count})`

플레이어에게 아이템을 지급합니다.

- **target**　플레이어 이름 또는 엔티티 ID를 나타내는 문자열입니다.
- **itemId**　`"diamond"`, `"minecraft:diamond_sword"` 같은 아이템 ID 문자열입니다.
- **count**　수량입니다(정수). 기본값은 1입니다.

```dart
mc.give('Steve', 'diamond', count: 64);
mc.give('Steve', 'diamond_sword');
for (final player in await mc.getOnlinePlayers()) {
  mc.give(player['name'] as String, 'golden_apple', count: 16);
}
```

##### `mc.clearInventory(target, [itemId])`

보관함을 비우거나 지정한 아이템을 제거합니다.

```dart
mc.clearInventory('Steve');           // 보관함 비우기
mc.clearInventory('Steve', 'dirt');   // 흙만 제거
```

---

#### 순간이동

##### `mc.teleport(x, y, z, [target])`

플레이어를 지정한 좌표로 순간이동시킵니다.

```dart
mc.teleport(0, 80, 0);
mc.teleport(100, 80, 100, 'Steve');
```

---

#### 이벤트

##### `mc.pollBlockHits()`

블록 클릭 이벤트를 가져옵니다.

- **반환값**　`Future<List<BlockHit>>`

```dart
final hits = await mc.pollBlockHits();
for (final hit in hits) {
  print('Block at ${hit.pos} was ${hit.type} by player ${hit.entityId}');
  // hit.type은 'LEFT_CLICK', 'RIGHT_CLICK' 또는 'KEY_MACRO_1'부터 'KEY_MACRO_5'까지의 값 중 하나
}
```

##### `mc.pollChatPosts()`

플레이어의 채팅 이벤트를 가져옵니다.

- **반환값**　`Future<List<ChatPost>>`

```dart
final chats = await mc.pollChatPosts();
for (final chat in chats) {
  print('[${chat.name}]: ${chat.message}');
}
```

---

### 스크린 제어

##### `mc.updateScreen(screenId, base64Data, [target])`

사용자 지정 스크린 블록에 표시되는 내용을 갱신합니다.

- **screenId**　정수형 스크린 ID입니다.
- **base64Data**　JPG 또는 PNG 이미지를 Base64로 인코딩한 문자열입니다.
- **target**　플레이어 이름입니다. 모든 플레이어를 대상으로 하려면 `'@a'`를 지정합니다.

```dart
mc.updateScreen(1, base64ImageData);
```

##### `mc.supportsScreenFrames()`

현재 연결이 이미지 프레임의 바이너리 전송을 지원하는지 `Future<bool>` 형식으로 반환합니다.

##### `mc.updateScreenBytes(screenId, image, [target])`

인코딩한 JPEG 또는 PNG 데이터를 전송합니다. 구버전에서는 자동으로 Base64로 전환합니다. `File`로 로컬 파일을 읽으려면 `dart:io`를 가져와야 합니다.

- **image**　이미지를 담은 `Uint8List`입니다. 최대 크기는 16 MiB이며 가로와 세로는 각각 4096픽셀까지 지원합니다.
- **target**　플레이어 이름을 지정합니다. 전체 플레이어를 대상으로 하려면 `'@a'`를 사용합니다.

```dart
await mc.updateScreenBytes(1, await File('picture.jpg').readAsBytes());
```

##### `mc.getScreenLocations(screenId)`

지정한 ID를 가진 모든 스크린의 월드 좌표를 가져옵니다.

- **반환값**　`Future<List<ScreenLocation>>`

```dart
final locations = await mc.getScreenLocations(1);
for (final loc in locations) {
  print('Screen at ${loc.x}, ${loc.y}, ${loc.z} in ${loc.dimension}');
}
```

##### `mc.registerScreen(screenId, x, y, z, [dimension])`

스크린 위치를 직접 등록합니다.

```dart
mc.registerScreen(1, 0.5, 80.5, 0.5);
```

##### `mc.createScreenWall(startX, startY, startZ, width, height, {axis, screenId, dimension})`

스크린 벽을 자동으로 만들고 등록합니다.

- **axis**　`'x'`는 동서 방향, `'z'`는 남북 방향을 나타냅니다.

```dart
mc.createScreenWall(0, 80, 0, 4, 3, axis: 'x', screenId: 1);
```

---

### `AudioManager` 클래스

`mc.audio`를 통해 사용할 수 있습니다.

#### 오디오 불러오기

##### `mc.audio.loadWav(target, audioId, filepath)`

WAV 파일을 불러옵니다. 스테레오는 자동으로 모노로 변환됩니다.

```dart
await mc.audio.loadWav('@a', 'bgm', '/path/to/music.wav');
```

##### `mc.audio.loadRaw(target, audioId, pcmData, {sampleRate})`

원시 PCM 데이터(16비트 부호 있는 정수, 모노)를 불러옵니다.

```dart
await mc.audio.loadRaw('@a', 'tone', pcmBytes, sampleRate: 44100);
```

##### `mc.audio.generateTone(target, audioId, {frequency, duration, sampleRate, volume})`

사인파 소리를 생성합니다.

```dart
await mc.audio.generateTone('@a', 'beep', frequency: 440, duration: 1.0);
```

#### 재생 제어

##### `mc.audio.play(target, audioId, {volume, loop})`

공간 위치 효과가 없는 2D 오디오를 재생합니다.

```dart
mc.audio.play('@a', 'bgm', volume: 0.8, loop: true);
```

##### `mc.audio.play3d(target, audioId, x, y, z, {volume, rolloff, loop, dimension, offset})`

3D 공간에 음원을 배치해 오디오를 재생합니다.

```dart
mc.audio.play3d('@a', 'explosion', 100, 80, 100, volume: 1.0, rolloff: 1.0);
```

##### `mc.audio.pause(target, audioId)`

재생을 일시 정지합니다.

```dart
mc.audio.pause('@a', 'bgm');
```

##### `mc.audio.stop(target, audioId)`

재생을 정지합니다.

```dart
mc.audio.stop('@a', 'bgm');
```

##### `mc.audio.unload(target, audioId)`

메모리에서 오디오를 해제합니다.

```dart
mc.audio.unload('@a', 'bgm');
```

##### `mc.audio.setVolume(target, audioId, volume)`

재생 중인 오디오의 음량을 조절합니다.

```dart
mc.audio.setVolume('@a', 'bgm', 0.5);
```

##### `mc.audio.setPosition(target, audioId, x, y, z)`

재생 중인 3D 음원의 위치를 갱신합니다.

```dart
mc.audio.setPosition('@a', 'moving_sound', 50, 80, 50);
```

##### `mc.audio.clone(target, sourceId, newId)`

동시에 재생할 수 있도록 오디오 인스턴스를 복제합니다.

```dart
mc.audio.clone('@a', 'gunshot', 'gunshot_2');
```

##### `mc.audio.reset()`

모든 플레이어의 오디오를 전부 초기화합니다.

```dart
mc.audio.reset();
```

##### `mc.audio.playAt(audioId, x, y, z, {radius, volume})`

월드의 지정한 위치에서 오디오를 재생합니다. 반경 안에 있는 모든 플레이어에게 들립니다.

- **audioId**　오디오 ID 문자열입니다.
- **x, y, z**　월드 좌표입니다(`double`).
- **radius**　소리가 들리는 반경입니다(`double`). 기본값은 32블록입니다.
- **volume**　음량입니다(`double`). 범위는 0.0~1.0이며 기본값은 1.0입니다.

```dart
mc.audio.playAt('explosion', 100, 80, 100);
mc.audio.playAt('ambient', 0, 64, 0, radius: 50, volume: 0.5);
```

##### `mc.audio.playOnScreen(audioId, screenId, {volume, loop})`

지정한 스크린에 연결된 오디오를 재생합니다.

```dart
mc.audio.playOnScreen('ui_sound', 1, volume: 1.0);
```

##### `mc.audio.syncProgress(audioId, progress)`

오디오 재생 위치를 동기화합니다.

```dart
mc.audio.syncProgress('bgm', 30.5); // 서버 재생 위치를 30.5초에 맞추기
```

---

### `IOManager` 클래스

`mc.io`를 통해 IO 블록과 통신하고 레드스톤 신호를 제어합니다.

##### `mc.io.write(channelId, value)`

입력 모드인 IO 블록에 신호를 보냅니다.

- **value**　`int`(0~15) 또는 `bool`로 지정합니다. `true`는 15, `false`는 0에 해당합니다.

```dart
await mc.io.write(1, 15);      // 최대 세기
await mc.io.write(1, true);    // 15와 같음
await mc.io.write(1, false);   // 신호 끄기
```

##### `mc.io.read(channelId)`

출력 모드인 IO 블록의 현재 신호 세기를 읽습니다.

- **반환값**　`Future<int>` 형식으로 0~15 사이의 신호 세기를 반환합니다.

```dart
final power = await mc.io.read(1);
print('Signal strength: $power');
```

##### `mc.io.pollUpdates()`

아직 읽지 않은 블록 클릭 이벤트를 그대로 두고 IO 변화만 읽습니다. MCAPIBridge Beta-1.0.2 이상이 필요합니다.

- **반환값**　지난 호출 이후의 모든 변화를 담은 `Future<List<({int channelId, int power})>>`입니다.

```dart
for (final event in await mc.io.pollUpdates()) {
  print('${event.channelId} → ${event.power}');
}
```

##### `mc.io.isHigh(channelId, {threshold})`

신호가 높은 상태인지 확인합니다(신호 세기가 임곗값 초과).

```dart
if (await mc.io.isHigh(1, threshold: 7)) {
  print('Signal is high!');
}
```

##### `mc.io.isLow(channelId, {threshold})`

신호가 낮은 상태인지 확인합니다(신호 세기가 임곗값 이하).

```dart
if (await mc.io.isLow(1)) {
  print('Signal is low');
}
```

##### `mc.io.config(x, y, z, channelId, mode, [dimension])`

IO 블록의 채널과 모드를 설정합니다.

- **mode**　`bool`, `'in'` / `'input'` 또는 `'out'` / `'output'` 중에서 선택할 수 있습니다.

```dart
await mc.io.config(0, 80, 0, 1, 'output');  // Minecraft 레드스톤 → Dart
await mc.io.config(0, 80, 1, 2, 'input');   // Dart → Minecraft 레드스톤
```

---

### 데이터 클래스

#### `Vec3`

3차원 벡터 또는 좌표를 나타냅니다.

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

`Vec3`를 상속해 방향 정보를 추가한 클래스입니다. `getPlayerPos()`가 이 형식의 객체를 반환합니다.

```dart
final pos = await mc.getPlayerPos();
print(pos.x);         // X 좌표
print(pos.yaw);       // 요 각도
print(pos.pitch);     // 피치 각도
print(pos.direction); // 정규화된 방향 벡터
print(pos.forward(10)); // 바라보는 방향으로 10블록 떨어진 위치
```

#### `BlockHit`

블록 클릭 이벤트 하나를 나타냅니다.

```dart
final hits = await mc.pollBlockHits();
for (final hit in hits) {
  print(hit.pos);       // Vec3 좌표
  print(hit.face);      // 클릭한 블록의 면 번호(정수)
  print(hit.entityId);  // 플레이어의 엔티티 ID(정수)
  print(hit.type);      // 'LEFT_CLICK', 'RIGHT_CLICK', 'KEY_MACRO_1'...'KEY_MACRO_5'
  print(hit.action);    // 원래 동작 코드(정수)
}
```

#### `ChatPost`

채팅 메시지 하나를 나타냅니다.

```dart
final chats = await mc.pollChatPosts();
for (final chat in chats) {
  print(chat.name);     // 플레이어 이름
  print(chat.message);  // 메시지 내용
}
```

#### `ScreenLocation`

스크린의 위치와 해당 차원을 나타냅니다.

```dart
final locations = await mc.getScreenLocations(1);
for (final loc in locations) {
  print('${loc.x}, ${loc.y}, ${loc.z}');
  print(loc.dimension); // 예를 들어 'minecraft:overworld'
}
```

#### `MCConnectionException`

연결에 실패했을 때 발생하는 예외입니다.

```dart
try {
  final mc = await Minecraft.connect(host: 'localhost');
  await mc.disconnect();
} on MCConnectionException catch (e) {
  print('Failed to connect: ${e.message}');
}
```

---

## 예제

### 이벤트 루프

```dart
import 'package:mcapibridge/mcapibridge.dart';

void main() async {
  final mc = await Minecraft.connect();

  mc.postToChat('§aBot started! Right-click blocks to interact.');

  while (mc.connected) {
    // 블록 클릭 처리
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

    // 채팅 명령어 처리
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

### 구조물 만들기

```dart
// 유리 돔 만들기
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

### 레드스톤 제어

```dart
import 'package:mcapibridge/mcapibridge.dart';

// 1초마다 램프를 켜고 끄기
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

## 추가 정보

- **소스 코드 저장소**　[GitHub](https://github.com/TaotianZhufang/MCAPIBridge/tree/main/Bridges/Dart)
- **모드 저장소**　[MCAPIBridge 모드](https://github.com/TaotianZhufang/MCAPIBridge)

### 기여하기

프로젝트 기여를 환영합니다! 이슈를 등록하거나 풀 리퀘스트를 보내 주세요.

### 라이선스

이 프로젝트에는 MIT 라이선스가 적용됩니다. 자세한 내용은 [LICENSE](LICENSE) 파일을 참고하세요.
