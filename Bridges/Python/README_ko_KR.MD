# MCAPIBridge Python 라이브러리

#### [English](README.MD) | [简体中文](README_zh_CN.MD) | [繁體中文（香港）](README_zh_HK.MD) | [繁體中文（台灣）](README_zh_TW.MD) | [日本語](README_ja_JP.MD) | 한국어

MCAPIBridge는 Fabric 또는 Forge에서 작동하는 Minecraft 모드입니다. 이 라이브러리를 사용하면 Python에서 Minecraft에 연결해 게임을 제어할 수 있습니다.

## 빠른 시작

### 설치
MCAPIBridge 모드가 로드되었는지 확인하세요.

**최신 브리지 라이브러리를 사용하세요. 이 문서는 Python 라이브러리 0.5.0을 기준으로 설명합니다.**

pip로 설치합니다.
```sh
pip install mcapibridge
```
다음은 간단한 연결 예제입니다.
```python
from mc import Minecraft
import time

# 기본 호스트는 localhost, 포트는 4711
# 주소와 포트를 지정하려면 mc = Minecraft(host=YOURIP, port=YOURPORT) 사용
mc = Minecraft()

# 메시지 전송
mc.postToChat("§aHello, Minecraft! Python is here.")
```

---

## 클래스

### `Minecraft` 클래스

#### 연결

##### `Minecraft(host="localhost", port=4711)`
지정한 호스트와 포트로 브리지에 연결합니다.

##### `Minecraft.close()`
연결을 닫습니다. `with Minecraft() as mc:` 구문을 사용하면 코드 블록이 끝날 때 자동으로 연결이 닫힙니다.

#### 기본 메서드

##### `Minecraft.postToChat(msg)`
채팅에 메시지를 보냅니다.
*   **msg**　메시지 문자열입니다. `§` 서식 코드를 지원합니다. 자세한 내용은 Minecraft Wiki를 참고하세요.

##### `Minecraft.runCommand(cmd)`
서버 권한으로 명령어를 실행합니다.
*   **cmd**　명령어 문자열입니다. 맨 앞의 `/` 기호는 생략하세요.

예를 들어 `mc.runCommand("time set day")`처럼 사용합니다.

---

#### 월드 조작

##### `Minecraft.setBlock(x, y, z, block_id, dimension=None)`
지정한 위치에 블록을 설치합니다.
*   **x, y, z**　정수 좌표입니다.
*   **block_id**　블록 ID 문자열입니다. 바닐라 블록은 `minecraft:` 접두사를 생략하고 `"stone"`, `"diamond_block"`처럼 지정할 수 있습니다. 다른 네임스페이스도 지원합니다.
*   **dimension**　대상 차원 또는 플레이어 이름을 지정하는 문자열입니다. 생략할 수 있습니다.

##### `Minecraft.getBlock(x, y, z, dimension=None)`
지정한 좌표의 블록 ID를 가져옵니다.
*   **x, y, z**　정수 좌표입니다.
*   **dimension**　대상 차원 또는 플레이어 이름을 지정하는 문자열입니다. 생략할 수 있습니다.
*   **반환값**　`"minecraft:grass_block"` 같은 블록 ID 문자열입니다.

##### `Minecraft.spawnEntity(x, y, z, entity_id, yaw=0.0, pitch=0.0, dimension=None)`
지정한 위치에 엔티티를 소환합니다.
*   **entity_id**　엔티티 유형 ID 문자열입니다. 바닐라 엔티티는 `minecraft:` 접두사를 생략하고 `"zombie"`, `"pig"`, `"lightning_bolt"`처럼 지정할 수 있습니다. 다른 네임스페이스도 지원합니다.
*   **yaw**　수평 회전 각도입니다(도 단위, 선택 사항).
*   **pitch**　수직 회전 각도입니다(도 단위, 선택 사항).
*   **dimension**　대상 차원 또는 플레이어 이름을 지정하는 문자열입니다. 생략할 수 있습니다.
*   **반환값**　소환한 엔티티의 ID입니다. 실패하면 `-1`을 반환합니다.

##### `Minecraft.setEntityVelocity(entity_id, vx, vy, vz)`
엔티티의 속도를 설정합니다.
*   **entity_id**　정수형 엔티티 ID입니다.
*   **vx, vy, vz**　세 축의 속도 성분을 부동 소수점 수로 지정합니다.

##### `Minecraft.setEntityNoGravity(entity_id, enable=True)`
지정한 엔티티의 중력을 켜거나 끕니다.
*   **entity_id**　정수형 엔티티 ID입니다.

##### `Minecraft.getEntities(x, y, z, radius=10, dimension=None)`
지정한 좌표 주변의 엔티티를 가져옵니다.
*   **x, y, z**　부동 소수점 좌표입니다.
*   **radius**　검색 반경을 부동 소수점 수로 지정합니다.
*   **dimension**　대상 차원 또는 플레이어 이름을 지정하는 문자열입니다. 생략할 수 있습니다.
*   **반환값**　딕셔너리 목록입니다. 예를 들면 `[{'id': 123, 'type': 'minecraft:zombie', 'pos': Vec3}, ...]` 형식입니다.

##### `Minecraft.spawnParticle(x, y, z, particle_id, count=10, dx=0.0, dy=0.0, dz=0.0, speed=0.0, dimension=None)`
지정한 위치에 입자를 생성합니다.
*   **particle_id**　입자 ID 문자열입니다. 바닐라 입자는 `minecraft:` 접두사를 생략하고 `"flame"`, `"heart"`처럼 지정할 수 있습니다. 다른 네임스페이스도 지원합니다.
*   **count**　입자 수를 정수로 지정합니다.
*   **dx, dy, dz**　입자가 퍼지는 범위입니다(부동 소수점 수, 선택 사항). `count=0`이면 방향 벡터를 나타냅니다.
*   **speed**　입자 속도입니다(부동 소수점 수, 선택 사항).
*   **dimension**　대상 차원 또는 플레이어 이름을 지정하는 문자열입니다. 생략할 수 있습니다.

##### `Minecraft.setSign(x, y, z, line1="", line2="", line3="", line4="", dimension=None)`
표지판에 표시할 글을 설정합니다.
*   **x, y, z**　정수 좌표입니다.
*   **line1-4**　각 줄에 표시할 문자열입니다.
*   **dimension**　대상 차원 또는 플레이어 이름을 지정하는 문자열입니다. 생략할 수 있습니다.

**지정한 위치에 표지판이 미리 설치되어 있어야 합니다.**

##### `Minecraft.lookAt(target, x, y, z)`
플레이어나 엔티티가 지정한 좌표를 바라보게 합니다.
*   **target**　플레이어 이름 또는 엔티티 ID입니다.
*   **x, y, z**　바라볼 좌표입니다.
*   *예제*　`mc.lookAt("Steve", 0, 100, 0)` 코드를 실행하면 Steve가 좌표 (0, 100, 0)을 바라봅니다.

##### `Minecraft.setEntityNbt(entity_id, nbt_string)`
SNBT로 엔티티의 NBT 데이터를 직접 수정합니다.
*   **entity_id**　정수형 엔티티 ID입니다.
*   **nbt_string**　`"{NoAI:1b, Glowing:1b}"` 같은 유효한 SNBT 문자열입니다.
*   *주의*　속성도 변경할 수 있습니다. 예를 들어 1.20.6에서는 `{Attributes:[{Name:"generic.scale",Base:2.0d}]}`으로 크기를 설정합니다.

##### `Minecraft.setBlockNbt(x, y, z, nbt_string, dimension=None)`
블록 엔티티의 NBT 데이터를 수정합니다.
*   **x, y, z**　정수 좌표입니다.
*   **nbt_string**　유효한 SNBT 문자열입니다.

---

#### 스크린 제어

##### `Minecraft.updateScreen(screen_id, image_data, target="@a")`
사용자 지정 스크린 블록에 표시되는 내용을 갱신합니다.
*   **screen_id**　대상 스크린의 정수 ID입니다. 게임에서 스크린을 우클릭해 설정할 수 있습니다.
*   **image_data**　JPG 또는 PNG 이미지를 Base64로 인코딩한 문자열입니다.
*   **target**　플레이어 이름입니다. 모든 플레이어를 대상으로 하려면 `"@a"`를 지정합니다.

##### `Minecraft.supportsScreenFrames()`
현재 연결이 이미지 프레임의 바이너리 전송을 지원하면 `True`를 반환합니다.

##### `Minecraft.updateScreenBytes(screen_id, image_data, target="@a")`
JPG 또는 PNG 바이트 데이터를 전송합니다. 구버전에서는 자동으로 Base64로 전환합니다.
*   **screen_id**　게임에서 설정한 스크린 ID입니다.
*   **image_data**　인코딩한 이미지 바이트입니다. 최대 크기는 16 MiB이며 가로와 세로는 각각 4096픽셀까지 지원합니다.
*   **target**　플레이어 이름입니다. 모든 플레이어를 대상으로 하려면 `"@a"`를 지정합니다.

```python
from pathlib import Path
from mc import Minecraft

with Minecraft() as mc:
    mc.updateScreenBytes(1, Path("picture.jpg").read_bytes())
```

##### `Minecraft.getScreenLocations(screen_id)`
지정한 ID를 가진 모든 스크린의 월드 좌표를 가져옵니다.
*   **screen_id**　정수형 스크린 ID입니다.
*   **반환값**　`ScreenLocation` 객체 목록입니다. 각 객체에는 `x`, `y`, `z` 좌표와 `dimension` 속성이 있습니다.

##### `Minecraft.registerScreen(screen_id, x, y, z, dimension="")`
스크린 위치를 직접 등록합니다. 스크립트로 만든 스크린에 유용합니다.
*   **screen_id**　정수형 스크린 ID입니다.
*   **x, y, z**　스크린 중심의 부동 소수점 좌표입니다.
*   **dimension**　`"minecraft:the_nether"` 같은 차원 ID 문자열입니다(선택 사항). 기본값은 빈 문자열이며 현재 환경에 따라 차원을 결정합니다.

##### `Minecraft.createScreenWall(start_x, start_y, start_z, width, height, axis='x', screen_id=1, dimension="")`
스크린 벽을 자동으로 만들고 등록합니다.
*   **start_x, start_y, start_z**　시작점의 정수 좌표입니다.
*   **width**　스크린 너비를 블록 단위의 정수로 지정합니다.
*   **height**　스크린 높이를 블록 단위의 정수로 지정합니다.
*   **axis**　문자열 `'x'`는 동서 방향, `'z'`는 남북 방향을 나타냅니다.
*   **screen_id**　스크린에 할당할 정수 ID입니다.
*   **dimension**　차원 ID 문자열입니다(선택 사항). 기본값은 빈 문자열입니다.

##### 동영상 재생

FFmpeg과 FFprobe를 설치하고 두 명령어의 경로를 `PATH`에 추가하세요. 게임에서 스크린을 직사각형으로 배치하고 우클릭해 스크린 ID를 `1`로 설정하세요. 동영상이 있는 디렉터리에서 다음 명령어를 실행합니다.

```sh
python -m mc.video "movie.mp4" --screen 1 --size 1920x1080 --fps 60 --audio
```

*   **`--size`**　원본 화면 비율을 유지하면서 지정한 크기에 맞춥니다.
*   **`--fps`**　프레임 레이트의 상한을 설정합니다. 원본의 프레임 레이트가 더 낮으면 그대로 유지합니다.
*   **`--audio`**　스크린 위치에서 오디오 트랙을 재생합니다. 예제 `28_ScreenShowVideoWithMultiScreens.py`에서는 기본으로 켜져 있습니다.

---

#### 정보 조회

##### `Minecraft.getOnlinePlayers()`
접속 중인 플레이어 목록을 가져옵니다.
*   **반환값**　딕셔너리 목록입니다. 예를 들면 `[{'name': 'Steve', 'id': 123}, ...]` 형식입니다.

##### `Minecraft.getPlayerPos(target="")`
플레이어의 위치와 요 각도, 피치 각도를 가져옵니다.
*   **target**　플레이어 이름 문자열입니다.
*   **반환값**　`PlayerPos` 객체입니다. 부동 소수점 좌표 `x`, `y`, `z`와 각도 `yaw`, `pitch`를 포함합니다.

##### `Minecraft.getPlayerEntityId(name)`
플레이어 이름으로 엔티티 ID를 가져옵니다.
*   **name**　플레이어 이름 문자열입니다.
*   **반환값**　정수 ID입니다. 찾지 못하면 `None`을 반환합니다.

##### `Minecraft.getPlayerName(entity_id)`
엔티티 ID로 플레이어 이름을 가져옵니다.
*   **entity_id**　정수형 엔티티 ID입니다.
*   **반환값**　플레이어 이름 문자열입니다. 찾지 못하면 `None`을 반환합니다.

##### `Minecraft.getPlayerDetails(target="")`
플레이어의 상세 정보를 가져옵니다.
*   **target**　플레이어 이름 문자열입니다.
*   **반환값**　다음 필드를 포함하는 딕셔너리입니다.
    *   `name`　플레이어 이름(문자열)
    *   `id`　엔티티 ID(정수)
    *   `mode`　게임 모드(문자열)
    *   `health`　체력(부동 소수점 수)
    *   `max_health`　최대 체력(부동 소수점 수)
    *   `food`　허기(정수)
    *   `held_item`　손에 든 아이템 ID(문자열)
    *   `held_count`　손에 든 아이템 수(정수)

---

#### 상태 설정

##### `Minecraft.setHealth(target, amount)`
플레이어의 체력을 설정합니다.
*   **target**　플레이어 이름 문자열입니다.
*   **amount**　체력을 부동 소수점 수로 지정합니다.

##### `Minecraft.setFood(target, amount)`
플레이어의 허기를 설정합니다.
*   **target**　플레이어 이름 문자열입니다.
*   **amount**　허기를 0~20 사이의 정수로 지정합니다.

##### `Minecraft.giveEffect(target, effect_name, duration_sec=30, amplifier=1)`
플레이어에게 상태 효과를 부여합니다.
*   **effect_name**　`"speed"`, `"night_vision"` 같은 효과 ID 문자열입니다.
*   **duration_sec**　지속 시간을 초 단위의 정수로 지정합니다.
*   **amplifier**　효과의 증폭 수치를 정수로 지정합니다.

##### `Minecraft.setFlying(target, allow_flight=True, is_flying=True)`
서바이벌 모드에서 플레이어의 비행을 허용합니다.
*   **target**　플레이어 이름 문자열입니다.

##### `Minecraft.setFlySpeed(target, speed=0.05)`
비행 속도를 설정합니다.
*   **target**　플레이어 이름 문자열입니다.
*   **speed**　속도는 부동 소수점 수이며 기본값은 0.05입니다.

##### `Minecraft.setWalkSpeed(target, speed=0.1)`
걷기 속도를 설정합니다.
*   **target**　플레이어 이름 문자열입니다.
*   **speed**　속도는 부동 소수점 수이며 기본값은 0.1입니다.

##### `Minecraft.setGodMode(target, enable=True)`
무적 모드를 켭니다.
*   **target**　플레이어 이름 문자열입니다.

---

#### 보관함 조작

##### `Minecraft.getInventory(target="")`
플레이어의 보관함 내용을 가져옵니다.
*   **반환값**　각 항목이 `{'slot': slot_number, 'id': item_ID, 'count': item_count}` 형식인 딕셔너리 목록입니다.

##### `Minecraft.give(target, item_id, count=1)`
플레이어에게 아이템을 지급합니다.
*   **item_id**　아이템 ID 문자열입니다.
*   **count**　아이템 수를 정수로 지정합니다.

##### `Minecraft.clearInventory(target, item_id="")`
보관함을 비우거나 지정한 아이템을 제거합니다.
*   **target**　플레이어 이름 문자열입니다.
*   **item_id**　아이템 ID 문자열입니다.

---

#### 순간이동

##### `Minecraft.teleport(x, y, z, target="")`
플레이어를 순간이동시킵니다.
*   **x, y, z**　목적지의 `x`, `y`, `z` 좌표입니다.
*   **target**　플레이어 이름 또는 해당 플레이어의 엔티티 ID입니다.

##### `Minecraft.teleportEntity(entity_id, x, y, z)`
엔티티를 순간이동시킵니다.
*   **entity_id**　정수형 엔티티 ID입니다.

---

#### 이벤트

##### `Minecraft.pollBlockHits()`
클릭 이벤트를 가져옵니다.
*   **반환값**　`BlockHit` 객체 목록입니다. 예를 들면 `[BlockHit1, BlockHit2, ...]` 형식입니다.
    * **pos**　좌표를 나타내는 `Vec3` 객체
        * x(부동 소수점 수)
        * y(부동 소수점 수)
        * z(부동 소수점 수)
    * **face**　클릭한 블록의 면 번호입니다(정수).
    * **entityId**　클릭한 플레이어의 엔티티 ID입니다(정수).
    * **action**　동작 코드입니다(정수). 1은 왼쪽 클릭, 2는 오른쪽 클릭, 101~105는 게임 설정에서 지정한 매크로 키입니다.
    * **type**　동작 유형 문자열입니다. `"LEFT_CLICK"`, `"RIGHT_CLICK"` 또는 `"KEY_MACRO_1"`부터 `"KEY_MACRO_5"`까지의 값 중 하나입니다.

##### `Minecraft.pollChatPosts()`
플레이어의 채팅 이벤트를 가져옵니다.
*   **반환값**　`ChatPost` 객체 목록입니다. 예를 들면 `[ChatPost1, ChatPost2, ...]` 형식입니다.
    * **name**　플레이어 이름 문자열입니다.
    * **message**　메시지 내용 문자열입니다.

---

#### 보조 메서드

##### `Minecraft.getDirectionVector(target="")`
플레이어가 바라보는 방향에 따라 방향 벡터를 계산합니다. 발사체를 날릴 때 사용할 수 있습니다.
*   **target**　플레이어 이름 또는 해당 플레이어의 엔티티 ID입니다.
*   **반환값**　정규화된 `Vec3` 방향 벡터입니다.

---

### 📚 AudioManager 클래스

모든 오디오 기능은 `mc.audio`를 통해 사용할 수 있습니다.

아래 예제에서는 접속자 목록의 첫 번째 플레이어를 대상으로 합니다. 먼저 월드에 접속하고 WAV 파일 경로를 실제 파일 경로로 바꾸세요.

```python
from mc import Minecraft

mc = Minecraft()
# mc.audio로 오디오 기능 사용
```

---

#### 🎵 오디오 불러오기 및 관리

##### `generateTone(target, audioId, frequency, duration, sampleRate)`

**기능**　사인파 소리를 생성해 클라이언트에 업로드합니다.

**매개변수**

| 매개변수 | 유형 | 설명 | 기본값 |
|-----------|------|-------------|---------|
| target | str | 플레이어 이름. `""`는 첫 번째 플레이어, `"@a"`는 접속 중인 모든 플레이어 | 필수 |
| audioId | str | 오디오 고유 ID(직접 지정한 이름) | 필수 |
| frequency | float | 주파수(Hz) | 440 |
| duration | float | 길이(초) | 1.0 |
| sampleRate | int | 샘플링 레이트 | 44100 |

**예제**
```python
from mc import Minecraft

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]

# A4 음(440 Hz)을 2초 길이로 생성
mc.audio.generateTone(player, "beep", 440, 2.0)

# 높은 도(523 Hz)를 1초 길이로 생성
mc.audio.generateTone(player, "highC", 523, 1.0)

# 모든 플레이어용 소리 생성
mc.audio.generateTone("@a", "alarm", 880, 3.0)

# 첫 번째 플레이어용 소리 생성
mc.audio.generateTone("", "tone", 440, 1.0)
```

**주요 음의 주파수**

| 음이름 | 주파수(Hz) |
|------|----------------|
| C4(가온다) | 262 |
| D4 | 294 |
| E4 | 330 |
| F4 | 349 |
| G4 | 392 |
| A4 | 440 |
| B4 | 494 |
| C5 | 523 |
| A5 | 880 |

##### `loadWav(target, audioId, filepath)`

**기능**　로컬 WAV 파일을 클라이언트에 불러옵니다.

**매개변수**

| 매개변수 | 유형 | 설명 |
|-----------|------|-------------|
| target | str | 플레이어 이름 |
| audioId | str | 오디오 고유 ID |
| filepath | str | 로컬 WAV 파일 경로 |

**지원 형식**
- 8비트 또는 16비트 PCM
- 모노 또는 스테레오(3D 공간에서 소리의 위치를 표현하기 위해 스테레오는 자동으로 모노로 변환됩니다)
- 샘플링 레이트 1~384000 Hz

- 오디오 한 개의 크기는 16비트 모노 PCM으로 변환한 뒤 최대 128 MiB입니다.

**예제**
```python
from mc import Minecraft

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]

# 음악 파일 불러오기
mc.audio.loadWav(player, "bgm", "music/background.wav")

# 효과음 불러오기
mc.audio.loadWav(player, "explosion", "sounds/boom.wav")

# 모든 플레이어용 오디오 불러오기
mc.audio.loadWav("@a", "victory", "sounds/win.wav")
```

**주의**
- 큰 파일은 자동으로 나누어 전송합니다.
- 불러온 후 잠시 기다렸다가 재생하세요. 큰 파일의 경우 `time.sleep(1.0)` 등을 사용해 1초 이상 기다리는 것이 좋습니다.

##### `loadRaw(target, audioId, pcmData, sampleRate)`

**기능**　원시 PCM 오디오 데이터(바이트 스트림)를 불러옵니다.

**매개변수**

| 매개변수 | 유형 | 설명 | 기본값 |
|-----------|------|-------------|---------|
| target | str | 플레이어 이름 | 필수 |
| audioId | str | 오디오 고유 ID | 필수 |
| pcmData | bytes | 16비트 부호 있는 정수 PCM 데이터 | 필수 |
| sampleRate | int | 샘플링 레이트 | 44100 |

**예제**
```python
from mc import Minecraft
import struct
import math

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]

# 오디오 데이터 직접 생성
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

**기능**　기존 음원을 복제합니다. 여러 음원이 하나의 오디오 버퍼를 공유해 대역폭과 메모리를 절약합니다. 여러 스피커에서 재생할 때 유용합니다.

**매개변수**

| 매개변수 | 유형 | 설명 |
|-----------|------|-------------|
| target | str | 플레이어 이름 |
| source_id | str | 불러온 오디오 ID |
| new_id | str | 새 음원의 ID |

**예제**
```python
from mc import Minecraft

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]

# 한 번만 불러오기
mc.audio.generateTone(player, "master_beep", 440, 2.0)

# 동시 재생을 위해 음원 복제
mc.audio.clone(player, "master_beep", "beep_left")
mc.audio.clone(player, "master_beep", "beep_right")

# 복제한 두 음원을 서로 다른 위치에서 재생
mc.audio.play3d(player, "beep_left", 100, 64, 200, 1.0, 1.0)
mc.audio.play3d(player, "beep_right", 110, 64, 200, 1.0, 1.0)
```

##### `unload(target, audioId)`

**기능**　오디오를 제거하고 메모리를 해제합니다.

**매개변수**

| 매개변수 | 유형 | 설명 |
|-----------|------|-------------|
| target | str | 플레이어 이름 |
| audioId | str | 오디오 ID |

**예제**
```python
from mc import Minecraft

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]

# 사용이 끝난 오디오 해제
mc.audio.stop(player, "music")
mc.audio.unload(player, "music")

# 여러 오디오를 한 번에 해제
audioIds = ["sound1", "sound2", "sound3"]
for aid in audioIds:
    mc.audio.unload(player, aid)
```

---

#### ▶️ 재생 제어

##### `play(target, audioId, volume, loop)`

**기능**　플레이어를 따라다니며 방향이나 거리에 영향을 받지 않는 2D 오디오를 재생합니다. 배경 음악이나 UI 효과음에 적합합니다.

**매개변수**

| 매개변수 | 유형 | 설명 | 기본값 |
|-----------|------|-------------|---------|
| target | str | 플레이어 이름 | 필수 |
| audioId | str | 불러온 오디오 ID | 필수 |
| volume | float | 음량(0.0~1.0) | 1.0 |
| loop | bool | 반복 재생 여부 | False |

**예제**
```python
from mc import Minecraft
import time

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]

# 오디오 불러오기
mc.audio.generateTone(player, "beep", 440, 2.0)
time.sleep(1.0)

# 일반 재생
mc.audio.play(player, "beep")

# 음량 설정
mc.audio.play(player, "beep", volume=0.5)

# 반복 재생
mc.audio.play(player, "beep", volume=0.8, loop=True)

# 3초 뒤 정지
time.sleep(3)
mc.audio.stop(player, "beep")
```

##### `play3d(target, audioId, x, y, z, volume, rolloff, loop, dimension, offset)`

**기능**　고정된 위치에서 3D 공간 오디오를 재생합니다.

**매개변수**

| 매개변수 | 유형 | 설명 | 기본값 |
|-----------|------|-------------|---------|
| target | str | 플레이어 이름 | 필수 |
| audioId | str | 불러온 오디오 ID | 필수 |
| x, y, z | float | 음원의 월드 좌표 | 필수 |
| volume | float | 음량(0.0~1.0) | 1.0 |
| rolloff | float | 거리 감쇠 계수 | 1.0 |
| loop | bool | 반복 재생 여부 | False |
| dimension | str | `minecraft:the_nether` 등의 차원 ID. `""`로 지정하면 자동으로 판단합니다. | `""` |
| offset | float | N초 지점부터 재생 | 0.0 |

**거리 감쇠 계수**

| 값 | 효과 |
|-------|--------|
| 0.5 | 천천히 감쇠해 멀리서도 들림 |
| 1.0 | 일반적인 감쇠 |
| 2.0 | 빠르게 감쇠해 가까이에서만 들림 |

**예제**
```python
from mc import Minecraft
import time

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]

# 플레이어 위치 가져오기
pos = mc.getPlayerPos(player)

# 플레이어 앞쪽 10블록 지점에서 재생
mc.audio.generateTone(player, "front", 500, 5.0)
time.sleep(1.0)

front = pos.forward(10)
mc.audio.play3d(player, "front", front.x, front.y, front.z, 1.0, 1.0)
x, y, z = front.x, front.y, front.z
for sound_id in ("sound", "ambient", "whisper"):
    mc.audio.clone(player, "front", sound_id)

# 고정 좌표에서 재생
mc.audio.play3d(player, "sound", 100, 64, 200, 0.8, 0.5)

# 천천히 감쇠해 멀리서도 들림
mc.audio.play3d(player, "ambient", x, y, z, 1.0, 0.3)

# 빠르게 감쇠해 가까이에서만 들림
mc.audio.play3d(player, "whisper", x, y, z, 1.0, 2.0)
```

##### `playAt(audioId, x, y, z, radius=32, volume=1.0)`

`x, y, z` 위치에서 불러온 오디오를 재생합니다. 반경 `radius` 블록 안에 있는 플레이어에게 들립니다. 음량은 `volume`으로 지정합니다.

##### `playOnScreen(audioId, screenId, volume=1.0, loop=False)`

지정한 ID의 스크린에서 불러온 오디오를 재생합니다. 같은 ID를 쓰는 스크린이 여러 개라면 각 플레이어가 있는 차원에서 가장 가까운 스크린의 소리가 들립니다.

```python
from mc import Minecraft

mc = Minecraft()
mc.audio.generateTone("@a", "screen_beep", 440, 1.0)
mc.audio.playOnScreen("screen_beep", 1, volume=0.5)
```

##### `pause(target, audioId)`

**기능**　재생을 일시 정지합니다.

**예제**
```python
from mc import Minecraft
import time

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]
mc.audio.generateTone(player, "music", 440, 4.0)

mc.audio.play(player, "music", loop=True)
time.sleep(5)

# 일시 정지
mc.audio.pause(player, "music")
time.sleep(2)

# 재생 재개
mc.audio.play(player, "music")
```

##### `stop(target, audioId)`

**기능**　재생을 정지하고 재생 위치를 처음으로 되돌립니다.

**예제**
```python
from mc import Minecraft
import time

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]
mc.audio.generateTone(player, "music", 440, 4.0)

mc.audio.play(player, "music", loop=True)
time.sleep(10)

# 정지
mc.audio.stop(player, "music")
```

##### `reset()`

모든 플레이어의 오디오를 전부 정지하고 메모리에서 해제합니다. 오디오 하나만 해제하려면 `unload`를 사용하세요.

---

#### 🎛️ 오디오 속성

##### `setVolume(target, audioId, volume)`

**기능**　재생 중인 오디오의 음량을 실시간으로 조절합니다.

**매개변수**

| 매개변수 | 유형 | 설명 |
|-----------|------|-------------|
| target | str | 플레이어 이름 |
| audioId | str | 오디오 ID |
| volume | float | 음량(0.0~1.0) |

**예제**
```python
from mc import Minecraft
import time

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]
mc.audio.generateTone(player, "music", 440, 4.0)

mc.audio.play(player, "music")

# 음량을 서서히 줄이기
for v in [1.0, 0.8, 0.6, 0.4, 0.2, 0.0]:
    mc.audio.setVolume(player, "music", v)
    time.sleep(0.5)
```

##### `setPosition(target, audioId, x, y, z)`

**기능**　3D 음원의 위치를 갱신합니다. 움직이는 음원에 사용합니다.

**매개변수**

| 매개변수 | 유형 | 설명 |
|-----------|------|-------------|
| target | str | 플레이어 이름 |
| audioId | str | 오디오 ID |
| x, y, z | float | 새 월드 좌표 |

**예제**
```python
from mc import Minecraft
import math
import time

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]
pos = mc.getPlayerPos(player)
mc.audio.generateTone(player, "moving", 440, 6.0)

# 3D 효과음 재생
mc.audio.play3d(player, "moving", pos.x + 10, pos.y, pos.z, 1.0, 0.5)

# 플레이어 주위로 음원을 회전시키기
for i in range(60):
    angle = i * 0.1
    x = pos.x + 10 * math.cos(angle)
    z = pos.z + 10 * math.sin(angle)
    mc.audio.setPosition(player, "moving", x, pos.y, z)
    time.sleep(0.1)
```

##### `syncProgress(audioId, progress)`

**기능**　서버의 재생 타이머를 수동으로 동기화해 긴 동영상에서 발생하는 영상과 오디오의 시간 차이를 보정합니다.

**매개변수**

| 매개변수 | 유형 | 설명 |
|-----------|------|-------------|
| audioId | str | 오디오 ID |
| progress | float | 현재 재생 위치(초) |

---

#### ⚠️ 주의 사항

1.  **불러온 후 대기 시간**　오디오 전송에는 시간이 걸립니다. 파일 크기가 5 MB를 넘으면 `play` 또는 `clone`을 호출하기 전에 `time.sleep(2.0)` 등을 사용해 2초 이상 기다리는 것이 좋습니다.
2.  **리소스 해제**　오디오 ID를 더 이상 사용하지 않을 때는 `unload`를 호출해 클라이언트 메모리를 해제하세요.
3.  **오디오 ID 중복 주의**　기존 ID를 사용하면 해당 ID의 오디오 데이터를 덮어씁니다.
4.  **WAV 형식**　PCM 형식의 WAV를 지원합니다. 압축된 WAV 파일은 직접 읽을 수 없습니다.
5.  **대상 플레이어 매개변수**
    *   `"PlayerName"`은 이름으로 지정한 플레이어를 뜻합니다.
    *   `""`는 목록의 첫 번째 플레이어를 뜻합니다.
    *   `"@a"`는 접속 중인 모든 플레이어를 뜻합니다.

---

#### 🔧 빠른 참조

```python
from mc import Minecraft

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]
pos = mc.getPlayerPos(player)
x, y, z = pos.x, pos.y, pos.z
new_x, new_y, new_z = x + 1, y, z

# 1. 오디오 생성 또는 불러오기
mc.audio.generateTone(player, "id", frequency=440, duration=2.0)
# WAV 파일로 대체 가능
# mc.audio.loadWav(player, "id", "file.wav")

# 2. 재생
# 2D 배경 음악
mc.audio.play(player, "id", volume=1.0, loop=False)
# 3D 위치 기반 오디오
mc.audio.play3d(player, "id", x, y, z, volume=1.0, rolloff=1.0)

# 3. 제어
mc.audio.setVolume(player, "id", 0.5)
mc.audio.setPosition(player, "id", new_x, new_y, new_z)
mc.audio.pause(player, "id")
mc.audio.stop(player, "id")

# 4. 리소스 정리
mc.audio.unload(player, "id")
```

---

### `Vec3` 클래스
3차원 벡터 또는 좌표를 나타냅니다.
*   **속성**　`x`、`y`、`z`。
*   **메서드**
    *   **Vec3.length()**　벡터의 길이를 반환합니다.

---

### `PlayerPos` 클래스
**Vec3를 상속합니다.** 플레이어의 위치와 방향을 나타냅니다.
*   **속성**　`x`、`y`、`z`、`yaw`、`pitch`。
*   **메서드**
    *   **PlayerPos.forward(distance=1.0)**　플레이어가 바라보는 방향으로 `distance` 블록만큼 떨어진 지점의 좌표를 `Vec3` 형식으로 반환합니다.

---

### `ScreenLocation` 클래스
스크린 또는 음원의 위치와 차원 정보를 나타냅니다.
*   **속성**　`x`、`y`、`z`、`dimension`。
*   **생성자**　`ScreenLocation(x, y, z, dimension="minecraft:overworld")`

---

### `IOManager` 클래스

`mc.io`를 통해 IO 블록과 통신하고 레드스톤 신호를 제어합니다.

#### `IOManager.write(channel_id, value)`
입력 모드인 IO 블록에 신호를 보냅니다.
*   **channel_id**　대상 IO 채널의 정수 ID입니다.
*   **value**　아날로그 신호 세기는 `int`(0~15), 켜짐과 꺼짐은 `bool`로 지정할 수 있습니다. `True`는 15, `False`는 0에 해당합니다.

#### `IOManager.read(channel_id)`
출력 모드인 IO 블록의 현재 신호 세기를 읽습니다.
*   **channel_id**　대상 IO 채널의 정수 ID입니다.
*   **반환값**　신호 세기를 나타내는 0~15 사이의 정수입니다.

#### `IOManager.pollUpdates()`
아직 읽지 않은 블록 클릭 이벤트를 그대로 두고 IO 채널의 변화만 읽습니다. MCAPIBridge Beta-1.0.2 이상이 필요합니다.
*   **반환값**　지난 호출 이후의 변화를 담은 `(channel_id, power)` 튜플 목록입니다.

#### `IOManager.isHigh(channel_id, threshold=7)`
채널 신호가 높은 상태인지 확인합니다.
*   **channel_id**　채널의 정수 ID입니다.
*   **threshold**　정수형 임곗값입니다. 기본값은 7입니다.
*   **반환값**　신호 세기가 임곗값보다 크면 `True`를 반환합니다.

#### `IOManager.isLow(channel_id, threshold=7)`
채널 신호가 낮은 상태인지 확인합니다.
*   **channel_id**　채널의 정수 ID입니다.
*   **threshold**　정수형 임곗값입니다. 기본값은 7입니다.
*   **반환값**　신호 세기가 임곗값 이하이면 `True`를 반환합니다.

#### `IOManager.config(x, y, z, channel_id, mode, dimension="")`
이미 설치한 IO 블록의 채널 ID와 모드를 다시 설정합니다.
*   **x, y, z**　블록의 정수 좌표입니다.
*   **channel_id**　새 채널 ID입니다(정수).
*   **mode**　모드를 문자열 또는 불리언 값으로 지정합니다.
    *   `"in"`, `"input"`, `False`　입력 모드입니다. Python에서 Minecraft의 레드스톤을 제어합니다.
    *   `"out"`, `"output"`, `True`　출력 모드입니다. Minecraft의 레드스톤 신호가 Python 이벤트를 발생시킵니다.
*   **dimension**　차원 또는 플레이어 ID 문자열입니다(선택 사항). 기본값인 빈 문자열을 사용하면 플레이어가 있는 차원을 따릅니다.
