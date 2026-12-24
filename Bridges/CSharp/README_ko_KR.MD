# MCAPIBridge C# 라이브러리

#### [English](README.MD) | [简体中文](README_zh_CN.MD) | [繁體中文（香港）](README_zh_HK.MD) | [繁體中文（台灣）](README_zh_TW.MD) | [日本語](README_ja_JP.MD) | 한국어

MCAPIBridge는 Fabric 또는 Forge에서 작동하는 Minecraft 모드입니다. 이 라이브러리를 사용하면 C#에서 Minecraft에 연결해 게임을 제어할 수 있습니다.

## 빠른 시작

### 설치
MCAPIBridge 모드가 로드되었는지 확인하세요.

**최신 브리지 라이브러리를 사용하세요. 이 문서는 C# 라이브러리 0.1.4를 기준으로 설명합니다.**

NuGet으로 설치합니다.
```sh
dotnet add package MCAPIBridge
```

Visual Studio에서 **도구** → **NuGet 패키지 관리자** → **NuGet 패키지 관리**를 차례로 선택하고 `MCAPIBridge`를 검색해도 됩니다.

다음은 간단한 연결 예제입니다.
```csharp
using MCAPIBridge;

// 기본 호스트는 localhost, 포트는 4711
// 주소와 포트를 지정하려면 new MinecraftClient("YOURIP", YOURPORT) 사용
using (var mc = new MinecraftClient())
{
    // 메시지 전송
    mc.PostToChat("§aHello, Minecraft! C# is here.");
}
```

---

## 클래스

### `MinecraftClient` 클래스

#### 연결

```csharp
// 기본값인 localhost와 4711번 포트 사용
var local = new MinecraftClient();

// 호스트와 포트 지정
var remote = new MinecraftClient("192.168.1.100", 4711);

// 사용 후 연결 해제
local.Dispose();
remote.Dispose();

// using 문으로 연결을 자동 해제할 수도 있습니다(권장)
using (var mc = new MinecraftClient())
{
    // 여기에 코드 작성
}
```

---

#### 기본 메서드

##### `MinecraftClient.PostToChat(msg)`
채팅에 메시지를 보냅니다.
*   **msg**　메시지 문자열입니다. `§` 서식 코드를 지원합니다. 자세한 내용은 Minecraft Wiki를 참고하세요.

##### `MinecraftClient.RunCommand(cmd)`
서버 권한으로 명령어를 실행합니다.
*   **cmd**　명령어 문자열입니다. 앞의 `/` 기호는 생략할 수 있습니다. 입력해도 라이브러리가 자동으로 제거합니다.

예를 들어 `mc.RunCommand("time set day")`처럼 사용합니다.

---

#### 월드 조작

##### `MinecraftClient.SetBlock(x, y, z, blockId, dimension)`
지정한 위치에 블록을 설치합니다.
*   **x, y, z**　정수 좌표입니다.
*   **blockId**　블록 ID 문자열입니다. 바닐라 블록은 `minecraft:` 접두사를 생략하고 `"stone"`, `"diamond_block"`처럼 지정할 수 있습니다. `"oak_stairs[facing=north]"` 같은 블록 상태와 다른 네임스페이스도 지원합니다.
*   **dimension**　대상 차원 또는 플레이어 이름을 지정하는 문자열입니다. 생략할 수 있습니다.

##### `MinecraftClient.GetBlock(x, y, z, dimension)`
지정한 좌표의 블록 ID를 가져옵니다.
*   **x, y, z**　정수 좌표입니다.
*   **dimension**　대상 차원 또는 플레이어 이름을 지정하는 문자열입니다. 생략할 수 있습니다.
*   **반환값**　`"minecraft:grass_block"` 같은 블록 ID 문자열입니다.

##### `MinecraftClient.SpawnEntity(x, y, z, entityId, yaw, pitch, dimension)`
지정한 위치에 엔티티를 소환합니다.
*   **x, y, z**　월드 좌표입니다(`double`).
*   **entityId**　엔티티 유형 ID 문자열입니다. 바닐라 엔티티는 `minecraft:` 접두사를 생략하고 `"zombie"`, `"pig"`, `"lightning_bolt"`처럼 지정할 수 있습니다. 다른 네임스페이스도 지원합니다.
*   **yaw**　수평 회전 각도입니다(`float`, 선택 사항). 기본값은 0도입니다.
*   **pitch**　수직 회전 각도입니다(`float`, 선택 사항). 기본값은 0도입니다.
*   **dimension**　대상 차원 또는 플레이어 이름을 지정하는 문자열입니다. 생략할 수 있습니다.
*   **반환값**　정수형 엔티티 ID입니다.

##### `MinecraftClient.SpawnParticle(x, y, z, particleId, count, dx, dy, dz, speed, dimension)`
지정한 위치에 입자를 생성합니다.
*   **x, y, z**　월드 좌표입니다(`double`).
*   **particleId**　입자 ID 문자열입니다. 바닐라 입자는 `minecraft:` 접두사를 생략하고 `"flame"`, `"heart"`처럼 지정할 수 있습니다. 다른 네임스페이스도 지원합니다.
*   **count**　입자 수입니다(정수). 기본값은 10입니다.
*   **dx, dy, dz**　각 축 방향으로 퍼지는 범위입니다(`double`). 기본값은 0입니다. `count=0`이면 방향 벡터를 나타냅니다.
*   **speed**　입자 속도입니다(`double`). 기본값은 0입니다.
*   **dimension**　대상 차원 또는 플레이어 이름을 지정하는 문자열입니다. 생략할 수 있습니다.

##### `MinecraftClient.SetSign(x, y, z, line1, line2, line3, line4, dimension)`
표지판에 표시할 글을 설정합니다.
*   **x, y, z**　정수 좌표입니다.
*   **line1-4**　각 줄에 표시할 문자열입니다. 기본값은 빈 문자열입니다.
*   **dimension**　대상 차원 또는 플레이어 이름을 지정하는 문자열입니다. 생략할 수 있습니다.

**지정한 위치에 표지판이 미리 설치되어 있어야 합니다.**

##### `MinecraftClient.SetBlockNbt(x, y, z, nbtString, dimension)`
블록 엔티티의 NBT 데이터를 수정합니다.
*   **x, y, z**　정수 좌표입니다.
*   **nbtString**　유효한 SNBT 문자열입니다.
*   **dimension**　대상 차원 또는 플레이어 이름을 지정하는 문자열입니다. 생략할 수 있습니다.

##### `MinecraftClient.GetEntities(x, y, z, radius, dimension)`
지정한 좌표 주변의 엔티티를 가져옵니다.
*   **x, y, z**　월드 좌표입니다(`double`).
*   **radius**　검색 반경입니다(`double`). 기본값은 10입니다.
*   **dimension**　대상 차원 또는 플레이어 이름을 지정하는 문자열입니다. 생략할 수 있습니다.
*   **반환값**　`EntityInfo` 객체 목록입니다. 각 항목에는 `Id`, `Type`, `Pos` 속성이 있습니다.

---

#### 엔티티 조작

##### `MinecraftClient.TeleportEntity(entityId, x, y, z)`
엔티티를 순간이동시킵니다.
*   **entityId**　정수형 엔티티 ID입니다.
*   **x, y, z**　목적지 좌표입니다(`double`).

##### `MinecraftClient.SetEntityVelocity(entityId, vx, vy, vz)`
엔티티의 속도를 설정합니다.
*   **entityId**　정수형 엔티티 ID입니다.
*   **vx, vy, vz**　세 축의 속도 성분입니다(`double`).

##### `MinecraftClient.SetEntityNoGravity(entityId, enable)`
지정한 엔티티의 중력을 켜거나 끕니다.
*   **entityId**　정수형 엔티티 ID입니다.
*   **enable**　불리언 값입니다. 기본값은 `true`입니다.

##### `MinecraftClient.SetEntityNbt(entityId, nbtString)`
SNBT로 엔티티의 NBT 데이터를 직접 수정합니다.
*   **entityId**　정수형 엔티티 ID입니다.
*   **nbtString**　`"{NoAI:1b, Glowing:1b}"` 같은 유효한 SNBT 문자열입니다.
*   *주의*　속성도 변경할 수 있습니다. 예를 들어 1.20.6에서는 `{Attributes:[{Name:"generic.scale",Base:2.0d}]}`으로 크기를 설정합니다.

##### `MinecraftClient.LookAt(target, x, y, z)`
플레이어나 엔티티가 지정한 좌표를 바라보게 합니다.
*   **target**　플레이어 이름 또는 엔티티 ID입니다.
*   **x, y, z**　바라볼 좌표입니다(`double`).
*   *예제*　`mc.LookAt("Steve", 0, 100, 0)` 코드를 실행하면 Steve가 좌표 (0, 100, 0)을 바라봅니다.

---

#### 플레이어 정보 조회

##### `MinecraftClient.GetOnlinePlayers()`
접속 중인 플레이어 목록을 가져옵니다.
*   **반환값**　`PlayerInfo` 객체 목록입니다. 각 항목에는 `Name` 및 `Id` 속성이 있습니다.

##### `MinecraftClient.GetPlayerPos(target)`
플레이어의 위치와 요 각도, 피치 각도를 가져옵니다.
*   **target**　플레이어 이름 문자열입니다(선택 사항). 기본값인 빈 문자열을 사용하면 목록의 첫 번째 플레이어를 선택합니다.
*   **반환값**　`PlayerPos` 객체입니다. `X`, `Y`, `Z`, `Yaw`, `Pitch` 속성을 포함합니다.

##### `MinecraftClient.GetPlayerEntityId(name)`
플레이어 이름으로 엔티티 ID를 가져옵니다.
*   **name**　플레이어 이름 문자열입니다.
*   **반환값**　null을 허용하는 정수 ID입니다. 찾지 못하면 `null`을 반환합니다.

##### `MinecraftClient.GetPlayerName(entityId)`
엔티티 ID로 플레이어 이름을 가져옵니다.
*   **entityId**　정수형 엔티티 ID입니다.
*   **반환값**　플레이어 이름 문자열입니다. 찾지 못하면 `null`을 반환합니다.

##### `MinecraftClient.GetPlayerDetails(target)`
플레이어의 상세 정보를 가져옵니다.
*   **target**　플레이어 이름 문자열입니다(선택 사항).
*   **반환값**　다음 속성을 가진 `PlayerDetails` 객체입니다.
    *   `Name`　플레이어 이름(문자열)
    *   `Id`　엔티티 ID(정수)
    *   `Mode`　게임 모드(문자열)
    *   `Health`　현재 체력(`float`)
    *   `MaxHealth`　최대 체력(`float`)
    *   `Food`　허기(정수)
    *   `HeldItem`　손에 든 아이템 ID(문자열)
    *   `HeldCount`　손에 든 아이템 수(정수)

##### `MinecraftClient.GetDirectionVector(target)`
플레이어가 바라보는 방향에 따라 방향 벡터를 계산합니다. 발사체를 날릴 때 사용할 수 있습니다.
*   **target**　플레이어 이름 문자열입니다(선택 사항).
*   **반환값**　정규화된 `Vec3` 방향 벡터입니다.

---

#### 플레이어 상태 설정

##### `MinecraftClient.Teleport(x, y, z, target)`
플레이어를 순간이동시킵니다.
*   **x, y, z**　목적지 좌표입니다(`double`).
*   **target**　플레이어 이름 문자열입니다(선택 사항).

##### `MinecraftClient.SetHealth(target, amount)`
플레이어의 체력을 설정합니다.
*   **target**　플레이어 이름 문자열입니다.
*   **amount**　체력입니다(`float`).

##### `MinecraftClient.SetFood(target, amount)`
플레이어의 허기를 설정합니다.
*   **target**　플레이어 이름 문자열입니다.
*   **amount**　허기를 0~20 사이의 정수로 지정합니다.

##### `MinecraftClient.GiveEffect(target, effectName, durationSec, amplifier)`
플레이어에게 상태 효과를 부여합니다.
*   **target**　플레이어 이름 문자열입니다.
*   **effectName**　`"speed"`, `"night_vision"` 같은 효과 ID 문자열입니다.
*   **durationSec**　지속 시간입니다(초 단위 정수). 기본값은 30초입니다.
*   **amplifier**　효과의 증폭 수치입니다(정수). 기본값은 1입니다.

##### `MinecraftClient.SetFlying(target, allowFlight, isFlying)`
서바이벌 모드에서 플레이어의 비행을 허용합니다.
*   **target**　플레이어 이름 문자열입니다.
*   **allowFlight**　비행 허용 여부입니다(불리언). 기본값은 `true`입니다.
*   **isFlying**　현재 비행 중인지 나타냅니다(불리언). 기본값은 `true`입니다.

##### `MinecraftClient.SetFlySpeed(target, speed)`
비행 속도를 설정합니다.
*   **target**　플레이어 이름 문자열입니다.
*   **speed**　비행 속도입니다(`float`). 기본값은 `0.05f`입니다.

##### `MinecraftClient.SetWalkSpeed(target, speed)`
걷기 속도를 설정합니다.
*   **target**　플레이어 이름 문자열입니다.
*   **speed**　걷기 속도입니다(`float`). 기본값은 `0.1f`입니다.

##### `MinecraftClient.SetGodMode(target, enable)`
무적 모드를 켭니다.
*   **target**　플레이어 이름 문자열입니다.
*   **enable**　불리언 값입니다. 기본값은 `true`입니다.

---

#### 보관함 조작

##### `MinecraftClient.GetInventory(target)`
플레이어의 보관함 내용을 가져옵니다.
*   **target**　플레이어 이름 문자열입니다(선택 사항).
*   **반환값**　`InventoryItem` 객체 목록입니다. 각 항목에는 `Slot`, `Id`, `Count` 속성이 있습니다.

##### `MinecraftClient.Give(target, itemId, count)`
플레이어에게 아이템을 지급합니다.
*   **target**　플레이어 이름 문자열입니다.
*   **itemId**　아이템 ID 문자열입니다.
*   **count**　아이템 수입니다(정수). 기본값은 1입니다.

##### `MinecraftClient.ClearInventory(target, itemId)`
보관함을 비우거나 지정한 아이템을 제거합니다.
*   **target**　플레이어 이름 문자열입니다.
*   **itemId**　아이템 ID 문자열입니다(선택 사항). 비워 두면 보관함 전체를 비웁니다.

---

#### 이벤트

##### `MinecraftClient.PollBlockHits()`
클릭 이벤트를 가져옵니다.
*   **반환값**　`BlockHit` 객체 목록입니다.
    *   **Pos**　블록 위치입니다(`Vec3`).
    *   **Face**　클릭한 블록의 면 번호입니다(정수).
    *   **EntityId**　클릭한 플레이어의 엔티티 ID입니다(정수).
    *   **Action**　동작 코드입니다(정수). 1은 왼쪽 클릭, 2는 오른쪽 클릭, 101~105는 게임 설정에서 지정한 매크로 키입니다.
    *   **Type**　동작 유형 문자열입니다. `"LEFT_CLICK"`, `"RIGHT_CLICK"` 또는 `"KEY_MACRO_1"`부터 `"KEY_MACRO_5"`까지의 값 중 하나입니다.

##### `MinecraftClient.PollChatPosts()`
플레이어의 채팅 이벤트를 가져옵니다.
*   **반환값**　`ChatPost` 객체 목록입니다.
    *   **Name**　플레이어 이름 문자열입니다.
    *   **Message**　메시지 내용 문자열입니다.

---

#### 스크린 제어

##### `MinecraftClient.UpdateScreen(screenId, imageData)`
사용자 지정 스크린 블록에 표시되는 내용을 갱신합니다.
*   **screenId**　대상 스크린의 정수 ID입니다. 게임에서 스크린을 우클릭해 설정할 수 있습니다.
*   **imageData**　JPG 또는 PNG 이미지를 Base64로 인코딩한 문자열입니다.

##### `MinecraftClient.SupportsScreenFrames()`
현재 연결이 이미지 프레임의 바이너리 전송을 지원하면 `true`를 반환합니다.

##### `MinecraftClient.UpdateScreenBytes(screenId, imageData, target = "@a")`
JPG 또는 PNG 바이트 데이터를 전송합니다. 구버전에서는 자동으로 Base64로 전환합니다.
*   **screenId**　게임에서 설정한 스크린 ID입니다.
*   **imageData**　인코딩한 이미지를 담은 `byte[]`입니다. 최대 크기는 16 MiB이며 가로와 세로는 각각 4096픽셀까지 지원합니다.
*   **target**　플레이어 이름입니다. 모든 플레이어를 대상으로 하려면 `"@a"`를 지정합니다.

```csharp
mc.UpdateScreenBytes(1, System.IO.File.ReadAllBytes("picture.jpg"));
```

##### `MinecraftClient.GetScreenLocations(screenId)`
지정한 ID를 가진 모든 스크린의 월드 좌표를 가져옵니다.
*   **screenId**　정수형 스크린 ID입니다.
*   **반환값**　`ScreenLocation` 객체 목록입니다. 각 항목에는 `X`, `Y`, `Z`, `Dimension` 속성이 있습니다.

##### `MinecraftClient.RegisterScreen(screenId, x, y, z, dimension)`
스크린 위치를 직접 등록합니다. 스크립트로 만든 스크린에 유용합니다.
*   **screenId**　정수형 스크린 ID입니다.
*   **x, y, z**　스크린 중심 좌표입니다(`double`).
*   **dimension**　`"minecraft:the_nether"` 같은 차원 ID 문자열입니다(선택 사항). 기본값은 빈 문자열입니다.

##### `MinecraftClient.CreateScreenWall(startX, startY, startZ, width, height, axis, screenId, dimension)`
스크린 벽을 자동으로 만들고 등록합니다.
*   **startX, startY, startZ**　시작점의 정수 좌표입니다.
*   **width**　스크린 너비를 블록 단위의 정수로 지정합니다.
*   **height**　스크린 높이를 블록 단위의 정수로 지정합니다.
*   **axis**　문자 `'x'`는 동서 방향, `'z'`는 남북 방향을 나타냅니다. 기본값은 `'x'`입니다.
*   **screenId**　정수형 스크린 ID입니다. 기본값은 1입니다.
*   **dimension**　차원 ID 문자열입니다(선택 사항). 기본값은 빈 문자열입니다.

---

### `AudioManager` 클래스

모든 오디오 재생 기능은 `mc.Audio`를 통해 사용할 수 있습니다.

#### 불러오기 메서드

##### `AudioManager.LoadWav(target, audioId, filepath)`
WAV 파일을 불러와 클라이언트로 전송합니다.
*   **target**　대상 플레이어의 이름 문자열입니다. 전체 플레이어를 지정하려면 `"@a"`를 사용합니다.
*   **audioId**　오디오를 구분하는 고유 ID 문자열입니다.
*   **filepath**　WAV 파일 경로 문자열입니다. 8비트 또는 16비트 PCM의 모노와 스테레오를 지원합니다.

##### `AudioManager.LoadRaw(target, audioId, pcmData, sampleRate)`
원시 PCM 데이터를 불러옵니다.
*   **target**　대상 플레이어 이름 문자열입니다.
*   **audioId**　오디오를 구분하는 고유 ID 문자열입니다.
*   **pcmData**　16비트 PCM 샘플을 담은 바이트 배열입니다.
*   **sampleRate**　샘플링 레이트입니다(정수). 기본값은 44100 Hz입니다.

##### `AudioManager.GenerateTone(target, audioId, frequency, duration, sampleRate)`
사인파 소리를 생성합니다.
*   **target**　대상 플레이어 이름 문자열입니다.
*   **audioId**　오디오를 구분하는 고유 ID 문자열입니다.
*   **frequency**　주파수입니다(`double`, Hz 단위). 기본값은 440 Hz입니다.
*   **duration**　길이입니다(`double`, 초 단위). 기본값은 1.0초입니다.
*   **sampleRate**　샘플링 레이트입니다(정수). 기본값은 44100 Hz입니다.

---

#### 재생 메서드

##### `AudioManager.Play(target, audioId, volume, loop)`
공간 위치 효과가 없는 2D 오디오를 재생합니다.
*   **target**　대상 플레이어의 이름 문자열입니다. 전체 플레이어를 지정하려면 `"@a"`를 사용합니다.
*   **audioId**　불러온 오디오의 ID 문자열입니다.
*   **volume**　음량입니다(`float`). 범위는 0.0~1.0이며 기본값은 `1.0f`입니다.
*   **loop**　반복 재생 여부입니다(불리언). 기본값은 `false`입니다.

##### `AudioManager.Play3D(target, audioId, x, y, z, volume, rolloff, loop, dimension, offset)`
3D 공간에 음원을 배치해 오디오를 재생합니다.
*   **target**　대상 플레이어 이름 문자열입니다.
*   **audioId**　불러온 오디오의 ID 문자열입니다.
*   **x, y, z**　월드 좌표입니다(`double`).
*   **volume**　음량입니다(`float`). 기본값은 `1.0f`입니다.
*   **rolloff**　거리 감쇠 계수입니다(`float`). 기본값은 `1.0f`입니다.
*   **loop**　반복 재생 여부입니다(불리언). 기본값은 `false`입니다.
*   **dimension**　차원 ID 문자열입니다(선택 사항). 기본값은 빈 문자열입니다.
*   **offset**　재생 시작 지점의 오프셋입니다(`float`, 초 단위). 기본값은 `0.0f`입니다.

##### `AudioManager.PlayOnScreen(audioId, screenId, volume, loop)`
지정한 스크린에 연결된 오디오를 재생합니다.
*   **audioId**　불러온 오디오의 ID 문자열입니다.
*   **screenId**　정수형 스크린 ID입니다.
*   **volume**　음량입니다(`float`). 기본값은 `1.0f`입니다.
*   **loop**　반복 재생 여부입니다(불리언). 기본값은 `false`입니다.

---

#### 제어 메서드

##### `AudioManager.Pause(target, audioId)`
오디오 재생을 일시 정지합니다.
*   **target**　대상 플레이어 이름 문자열입니다.
*   **audioId**　오디오 ID 문자열입니다.

##### `AudioManager.Stop(target, audioId)`
오디오 재생을 정지합니다.
*   **target**　대상 플레이어 이름 문자열입니다.
*   **audioId**　오디오 ID 문자열입니다.

##### `AudioManager.SetVolume(target, audioId, volume)`
음량을 설정합니다.
*   **target**　대상 플레이어 이름 문자열입니다.
*   **audioId**　오디오 ID 문자열입니다.
*   **volume**　음량입니다(`float`). 범위는 0.0~1.0입니다.

##### `AudioManager.SetPosition(target, audioId, x, y, z)`
3D 음원의 위치를 갱신합니다.
*   **target**　대상 플레이어 이름 문자열입니다.
*   **audioId**　오디오 ID 문자열입니다.
*   **x, y, z**　새 좌표입니다(`double`).

##### `AudioManager.Clone(target, sourceId, newId)`
불러온 오디오 데이터를 복제해 여러 음원에서 사용할 수 있게 합니다.
*   **target**　대상 플레이어 이름 문자열입니다.
*   **sourceId**　원본 오디오의 ID 문자열입니다.
*   **newId**　복제한 오디오의 ID 문자열입니다.

##### `AudioManager.Unload(target, audioId)`
오디오를 제거하고 메모리를 해제합니다.
*   **target**　대상 플레이어 이름 문자열입니다.
*   **audioId**　오디오 ID 문자열입니다.

##### `AudioManager.Reset()`
오디오를 모두 초기화하고 모든 음원을 정지한 뒤 메모리에서 해제합니다.

##### `AudioManager.SyncProgress(audioId, progress)`
영상과 오디오가 맞도록 재생 위치를 동기화합니다.
*   **audioId**　오디오 ID 문자열입니다.
*   **progress**　재생 위치입니다(`float`, 초 단위).

---

### `IOManager` 클래스

`mc.IO`를 통해 IO 블록과 통신하고 레드스톤 신호를 제어합니다.

##### `IOManager.Write(channelId, value)`
입력 모드인 IO 블록에 신호를 보냅니다.
*   **channelId**　대상 IO 채널의 정수 ID입니다.
*   **value**　아날로그 신호 세기는 `int`(0~15), 켜짐과 꺼짐은 `bool`로 지정할 수 있습니다. `true`는 15, `false`는 0에 해당합니다.

##### `IOManager.Read(channelId)`
출력 모드인 IO 블록의 현재 신호 세기를 읽습니다.
*   **channelId**　대상 IO 채널의 정수 ID입니다.
*   **반환값**　신호 세기를 나타내는 0~15 사이의 정수입니다.

##### `IOManager.PollUpdates()`
아직 읽지 않은 블록 클릭 이벤트를 그대로 두고 IO 변화만 읽습니다. MCAPIBridge Beta-1.0.2 이상이 필요합니다.
*   **반환값**　지난 호출 이후의 변화를 담은 `(int ChannelId, int Power)` 튜플 목록입니다.

##### `IOManager.IsHigh(channelId, threshold)`
채널 신호가 높은 상태인지 확인합니다.
*   **channelId**　채널의 정수 ID입니다.
*   **threshold**　정수형 임곗값입니다. 기본값은 7입니다.
*   **반환값**　신호 세기가 임곗값보다 크면 `true`를 반환합니다.

##### `IOManager.IsLow(channelId, threshold)`
채널 신호가 낮은 상태인지 확인합니다.
*   **channelId**　채널의 정수 ID입니다.
*   **threshold**　정수형 임곗값입니다. 기본값은 7입니다.
*   **반환값**　신호 세기가 임곗값 이하이면 `true`를 반환합니다.

##### `IOManager.Config(x, y, z, channelId, isOutput, dimension)`
이미 설치한 IO 블록의 채널 ID와 모드를 다시 설정합니다.
*   **x, y, z**　블록의 정수 좌표입니다.
*   **channelId**　새 채널 ID입니다(정수).
*   **isOutput**　불리언 값입니다. `false`는 입력 모드, `true`는 출력 모드입니다.
*   **dimension**　차원 또는 플레이어 ID 문자열입니다(선택 사항). 기본값은 빈 문자열입니다.

##### `IOManager.Config(x, y, z, channelId, mode, dimension)`
모드 문자열을 사용해 이미 설치한 IO 블록의 채널 ID와 모드를 변경합니다.
*   **x, y, z**　블록의 정수 좌표입니다.
*   **channelId**　새 채널 ID입니다(정수).
*   **mode**　모드를 나타내는 문자열입니다.
    *   `"in"`, `"input"`　입력 모드입니다. C#에서 Minecraft의 레드스톤을 제어합니다.
    *   `"out"`, `"output"`　출력 모드입니다. Minecraft의 레드스톤 신호가 C# 이벤트를 발생시킵니다.
*   **dimension**　차원 또는 플레이어 ID 문자열입니다(선택 사항). 기본값은 빈 문자열입니다.

---

### `Vec3` 클래스

3차원 벡터 또는 좌표를 나타냅니다.
*   **속성**　`X`、`Y`、`Z`（`double`）。
*   **메서드**
    *   `Length()`　벡터의 길이를 반환합니다.
*   **연산자**　`+`, `-`, `*`(스칼라 곱).

---

### `PlayerPos` 클래스

**Vec3를 상속합니다.** 플레이어의 위치와 방향을 나타냅니다.
*   **속성**　`X`、`Y`、`Z`（`double`），`Yaw`、`Pitch`（`float`）。
*   **메서드**
    *   `Forward(distance)`　플레이어가 바라보는 방향으로 `distance` 블록만큼 떨어진 지점의 좌표를 `Vec3` 형식으로 반환합니다. 기본 거리는 1.0블록입니다.

---

### `ScreenLocation` 클래스

스크린 또는 음원의 위치와 차원 정보를 나타냅니다.
*   **속성**　`X`、`Y`、`Z`（`double`），`Dimension`（`string`）。

---

### `BlockHit` 클래스

블록 클릭 이벤트 하나를 나타냅니다.
*   **속성**
    *   `Pos`　블록 위치입니다(`Vec3`).
    *   `Face`　클릭한 블록의 면 번호입니다(정수).
    *   `EntityId`　클릭한 플레이어의 엔티티 ID입니다(정수).
    *   `Action`　동작 코드입니다(정수). 1은 왼쪽 클릭, 2는 오른쪽 클릭, 101~105는 매크로 키입니다.
    *   `Type`　동작 유형 문자열입니다. `"LEFT_CLICK"`, `"RIGHT_CLICK"` 또는 `"KEY_MACRO_1"`부터 `"KEY_MACRO_5"`까지의 값 중 하나입니다.

---

### `ChatPost` 클래스

채팅 메시지 하나를 나타냅니다.
*   **속성**
    *   `Name`　플레이어 이름 문자열입니다.
    *   `Message`　메시지 내용 문자열입니다.

---

### `PlayerInfo` 클래스

플레이어의 기본 정보를 나타냅니다.
*   **속성**
    *   `Name`　플레이어 이름 문자열입니다.
    *   `Id`　정수형 엔티티 ID입니다.

---

### `PlayerDetails` 클래스

플레이어의 상세 정보를 나타냅니다.
*   **속성**
    *   `Name`　플레이어 이름 문자열입니다.
    *   `Id`　정수형 엔티티 ID입니다.
    *   `Mode`　게임 모드(문자열)
    *   `Health`　현재 체력(`float`)
    *   `MaxHealth`　최대 체력(`float`)
    *   `Food`　허기(정수)
    *   `HeldItem`　손에 든 아이템 ID(문자열)
    *   `HeldCount`　손에 든 아이템 수(정수)

---

### `InventoryItem` 클래스

보관함의 한 슬롯에 들어 있는 아이템을 나타냅니다.
*   **속성**
    *   `Slot`　슬롯 번호입니다(0~40 사이의 정수).
    *   `Id`　아이템 ID 문자열입니다.
    *   `Count`　한 묶음에 들어 있는 아이템 수입니다(정수).

---

### `EntityInfo` 클래스

엔티티 정보를 나타냅니다.
*   **속성**
    *   `Id`　정수형 엔티티 ID입니다.
    *   `Type`　`"minecraft:zombie"` 같은 엔티티 유형 문자열입니다.
    *   `Pos`　위치(`Vec3`).

---

## 예제 · 간단한 게임 루프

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
                // 블록 클릭 이벤트 확인
                var hits = mc.PollBlockHits();
                foreach (var hit in hits)
                {
                    if (hit.Type == "RIGHT_CLICK")
                    {
                        // 플레이어가 클릭한 위치에 다이아몬드 블록 설치
                        mc.SetBlock((int)hit.Pos.X, (int)hit.Pos.Y, (int)hit.Pos.Z, "diamond_block");
                        mc.SpawnParticle(hit.Pos.X, hit.Pos.Y + 1, hit.Pos.Z, "happy_villager", 20);
                    }
                }

                // 채팅 명령어 확인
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

                Thread.Sleep(50);  // 초당 20회 확인
            }
        }
    }
}
```

---

## 실행 환경

- **.NET Standard 2.0+** / **.NET 6.0+** / **.NET 8.0+**
- Minecraft 서버에 **MCAPIBridge 모드**를 설치하세요.
- 지원하는 Minecraft 버전은 [Modrinth](https://modrinth.com/mod/mcapibridge)에서 확인하세요.

---

## 링크

- **모드 다운로드**　[Modrinth](https://modrinth.com/mod/mcapibridge)
- **GitHub**: [MCAPIBridge](https://github.com/TaotianZhufang/MCAPIBridge)
- **Python 라이브러리**　[Python 문서](https://github.com/TaotianZhufang/MCAPIBridge/blob/main/Bridges/Python/README_ko_KR.MD)

---

## 라이선스

MIT 라이선스
