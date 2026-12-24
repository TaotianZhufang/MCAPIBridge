# MCAPIBridge C# ライブラリ

#### [English](README.MD) | [简体中文](README_zh_CN.MD) | [繁體中文（香港）](README_zh_HK.MD) | [繁體中文（台灣）](README_zh_TW.MD) | 日本語 | [한국어](README_ko_KR.MD)

MCAPIBridge は Fabric または Forge で動作する Minecraft の Mod です。このライブラリを使うと、C# から Minecraft に接続して操作できます。

## クイックスタート

### インストール
MCAPIBridge が読み込まれていることを確認してください。

**最新版のブリッジライブラリをご使用ください。このガイドは C# ライブラリ 0.1.4 に対応しています。**

NuGet でインストールします。
```sh
dotnet add package MCAPIBridge
```

Visual Studio で **ツール** → **NuGet パッケージ マネージャー** → **NuGet パッケージの管理** の順に選択し、`MCAPIBridge` を検索する方法もあります。

簡単な接続例を示します。
```csharp
using MCAPIBridge;

// 既定のホストは localhost、ポートは 4711
// アドレスとポートを指定する場合は new MinecraftClient("YOURIP", YOURPORT) を使用
using (var mc = new MinecraftClient())
{
    // メッセージを送信
    mc.PostToChat("§aHello, Minecraft! C# is here.");
}
```

---

## クラス

### `MinecraftClient` クラス

#### 接続

```csharp
// 既定の localhost とポート 4711 を使用
var local = new MinecraftClient();

// ホストとポートを指定
var remote = new MinecraftClient("192.168.1.100", 4711);

// 使い終わったら接続を解放
local.Dispose();
remote.Dispose();

// using ステートメントで接続を自動的に解放する方法もあります（推奨）
using (var mc = new MinecraftClient())
{
    // ここにコードを記述
}
```

---

#### 基本メソッド

##### `MinecraftClient.PostToChat(msg)`
チャットにメッセージを送信します。
*   **msg**　メッセージ文字列。`§` を使った装飾コードに対応しています。詳しくは Minecraft Wiki を参照してください。

##### `MinecraftClient.RunCommand(cmd)`
サーバーとしてコマンドを実行します。
*   **cmd**　コマンド文字列。先頭の `/` は省略できます。付いている場合はライブラリが自動で取り除きます。

例えば `mc.RunCommand("time set day")` のように使います。

---

#### ワールドの操作

##### `MinecraftClient.SetBlock(x, y, z, blockId, dimension)`
指定した位置にブロックを設置します。
*   **x, y, z**　整数座標。
*   **blockId**　ブロック ID の文字列。バニラでは `minecraft:` を省略し、`"stone"` や `"diamond_block"` のように指定できます。`"oak_stairs[facing=north]"` などのブロック状態や、他の名前空間にも対応しています。
*   **dimension**　対象のディメンションまたはプレイヤー名を指定する文字列（省略可）。

##### `MinecraftClient.GetBlock(x, y, z, dimension)`
指定した座標のブロック ID を取得します。
*   **x, y, z**　整数座標。
*   **dimension**　対象のディメンションまたはプレイヤー名を指定する文字列（省略可）。
*   **戻り値**　`"minecraft:grass_block"` などのブロック ID 文字列。

##### `MinecraftClient.SpawnEntity(x, y, z, entityId, yaw, pitch, dimension)`
指定した位置にエンティティを召喚します。
*   **x, y, z**　ワールド座標（`double`）。
*   **entityId**　エンティティの種類を表す ID 文字列。バニラでは `minecraft:` を省略し、`"zombie"`、`"pig"`、`"lightning_bolt"` のように指定できます。他の名前空間にも対応しています。
*   **yaw**　水平方向の回転角度（`float`、省略可）。既定値は 0 度です。
*   **pitch**　垂直方向の回転角度（`float`、省略可）。既定値は 0 度です。
*   **dimension**　対象のディメンションまたはプレイヤー名を指定する文字列（省略可）。
*   **戻り値**　エンティティの整数 ID。

##### `MinecraftClient.SpawnParticle(x, y, z, particleId, count, dx, dy, dz, speed, dimension)`
指定した位置にパーティクルを生成します。
*   **x, y, z**　ワールド座標（`double`）。
*   **particleId**　パーティクル ID の文字列。バニラでは `minecraft:` を省略し、`"flame"` や `"heart"` のように指定できます。他の名前空間にも対応しています。
*   **count**　パーティクルの数（整数）。既定値は 10 です。
*   **dx, dy, dz**　各軸方向に広がる範囲（`double`）。既定値は 0 です。`count=0` の場合は方向ベクトルを表します。
*   **speed**　パーティクルの速度（`double`）。既定値は 0 です。
*   **dimension**　対象のディメンションまたはプレイヤー名を指定する文字列（省略可）。

##### `MinecraftClient.SetSign(x, y, z, line1, line2, line3, line4, dimension)`
看板の文字を設定します。
*   **x, y, z**　整数座標。
*   **line1-4**　各行に表示する文字列。既定値は空文字列です。
*   **dimension**　対象のディメンションまたはプレイヤー名を指定する文字列（省略可）。

**指定した位置にあらかじめ看板を設置してください。**

##### `MinecraftClient.SetBlockNbt(x, y, z, nbtString, dimension)`
ブロックエンティティの NBT データを変更します。
*   **x, y, z**　整数座標。
*   **nbtString**　有効な SNBT 文字列。
*   **dimension**　対象のディメンションまたはプレイヤー名を指定する文字列（省略可）。

##### `MinecraftClient.GetEntities(x, y, z, radius, dimension)`
指定した座標の周囲にいるエンティティを取得します。
*   **x, y, z**　ワールド座標（`double`）。
*   **radius**　検索半径（`double`）。既定値は 10 です。
*   **dimension**　対象のディメンションまたはプレイヤー名を指定する文字列（省略可）。
*   **戻り値**　`EntityInfo` オブジェクトのリスト。各要素には `Id`、`Type`、`Pos` プロパティがあります。

---

#### エンティティの操作

##### `MinecraftClient.TeleportEntity(entityId, x, y, z)`
エンティティをテレポートさせます。
*   **entityId**　エンティティの整数 ID。
*   **x, y, z**　移動先の座標（`double`）。

##### `MinecraftClient.SetEntityVelocity(entityId, vx, vy, vz)`
エンティティの速度を設定します。
*   **entityId**　エンティティの整数 ID。
*   **vx, vy, vz**　各軸方向の速度成分（`double`）。

##### `MinecraftClient.SetEntityNoGravity(entityId, enable)`
指定したエンティティの重力を有効または無効にします。
*   **entityId**　エンティティの整数 ID。
*   **enable**　真偽値。既定値は `true` です。

##### `MinecraftClient.SetEntityNbt(entityId, nbtString)`
SNBT を使ってエンティティの NBT データを直接変更します。
*   **entityId**　エンティティの整数 ID。
*   **nbtString**　`"{NoAI:1b, Glowing:1b}"` などの有効な SNBT 文字列。
*   *注意*　属性の変更にも使えます。例えば 1.20.6 では `{Attributes:[{Name:"generic.scale",Base:2.0d}]}` で大きさを設定できます。

##### `MinecraftClient.LookAt(target, x, y, z)`
プレイヤーやエンティティを指定座標に向けます。
*   **target**　プレイヤー名またはエンティティ ID。
*   **x, y, z**　視線を向ける座標（`double`）。
*   *使用例*　`mc.LookAt("Steve", 0, 100, 0)` で Steve が座標 (0, 100, 0) を向きます。

---

#### プレイヤー情報の取得

##### `MinecraftClient.GetOnlinePlayers()`
オンラインのプレイヤー一覧を取得します。
*   **戻り値**　`PlayerInfo` オブジェクトのリスト。各要素には `Name` と `Id` プロパティがあります。

##### `MinecraftClient.GetPlayerPos(target)`
プレイヤーの位置、ヨー角、ピッチ角を取得します。
*   **target**　プレイヤー名の文字列（省略可）。既定の空文字列では、一覧の先頭のプレイヤーが選ばれます。
*   **戻り値**　`PlayerPos` オブジェクト。`X`、`Y`、`Z`、`Yaw`、`Pitch` プロパティを含みます。

##### `MinecraftClient.GetPlayerEntityId(name)`
プレイヤー名からエンティティ ID を取得します。
*   **name**　プレイヤー名の文字列。
*   **戻り値**　null 許容の整数 ID。見つからない場合は `null`。

##### `MinecraftClient.GetPlayerName(entityId)`
エンティティ ID からプレイヤー名を取得します。
*   **entityId**　エンティティの整数 ID。
*   **戻り値**　プレイヤー名の文字列。見つからない場合は `null`。

##### `MinecraftClient.GetPlayerDetails(target)`
プレイヤーの詳細情報を取得します。
*   **target**　プレイヤー名の文字列（省略可）。
*   **戻り値**　次のプロパティを持つ `PlayerDetails` オブジェクト。
    *   `Name`　プレイヤー名（文字列）
    *   `Id`　エンティティ ID（整数）
    *   `Mode`　ゲームモード（文字列）
    *   `Health`　現在の体力（`float`）
    *   `MaxHealth`　最大体力（`float`）
    *   `Food`　満腹度（整数）
    *   `HeldItem`　手に持っているアイテムの ID（文字列）
    *   `HeldCount`　手に持っているアイテムの個数（整数）

##### `MinecraftClient.GetDirectionVector(target)`
プレイヤーの向きから方向ベクトルを計算します。飛び道具の発射などに使えます。
*   **target**　プレイヤー名の文字列（省略可）。
*   **戻り値**　正規化された `Vec3` 方向ベクトル。

---

#### プレイヤーのステータス設定

##### `MinecraftClient.Teleport(x, y, z, target)`
プレイヤーをテレポートさせます。
*   **x, y, z**　移動先の座標（`double`）。
*   **target**　プレイヤー名の文字列（省略可）。

##### `MinecraftClient.SetHealth(target, amount)`
プレイヤーの体力を設定します。
*   **target**　プレイヤー名の文字列。
*   **amount**　体力（`float`）。

##### `MinecraftClient.SetFood(target, amount)`
プレイヤーの満腹度を設定します。
*   **target**　プレイヤー名の文字列。
*   **amount**　満腹度（0～20 の整数）。

##### `MinecraftClient.GiveEffect(target, effectName, durationSec, amplifier)`
プレイヤーにステータス効果を付与します。
*   **target**　プレイヤー名の文字列。
*   **effectName**　`"speed"` や `"night_vision"` などの効果 ID の文字列。
*   **durationSec**　持続時間（秒単位の整数）。既定値は 30 秒です。
*   **amplifier**　効果の増幅度（整数）。既定値は 1 です。

##### `MinecraftClient.SetFlying(target, allowFlight, isFlying)`
サバイバルモードでプレイヤーの飛行を許可します。
*   **target**　プレイヤー名の文字列。
*   **allowFlight**　飛行を許可するかどうか（真偽値）。既定値は `true` です。
*   **isFlying**　飛行中かどうか（真偽値）。既定値は `true` です。

##### `MinecraftClient.SetFlySpeed(target, speed)`
飛行速度を設定します。
*   **target**　プレイヤー名の文字列。
*   **speed**　飛行速度（`float`）。既定値は `0.05f` です。

##### `MinecraftClient.SetWalkSpeed(target, speed)`
歩行速度を設定します。
*   **target**　プレイヤー名の文字列。
*   **speed**　歩行速度（`float`）。既定値は `0.1f` です。

##### `MinecraftClient.SetGodMode(target, enable)`
無敵モードを有効にします。
*   **target**　プレイヤー名の文字列。
*   **enable**　真偽値。既定値は `true` です。

---

#### インベントリの操作

##### `MinecraftClient.GetInventory(target)`
プレイヤーのインベントリの中身を取得します。
*   **target**　プレイヤー名の文字列（省略可）。
*   **戻り値**　`InventoryItem` オブジェクトのリスト。各要素には `Slot`、`Id`、`Count` プロパティがあります。

##### `MinecraftClient.Give(target, itemId, count)`
プレイヤーにアイテムを与えます。
*   **target**　プレイヤー名の文字列。
*   **itemId**　アイテム ID の文字列。
*   **count**　アイテムの個数（整数）。既定値は 1 です。

##### `MinecraftClient.ClearInventory(target, itemId)`
インベントリを空にするか、指定したアイテムを削除します。
*   **target**　プレイヤー名の文字列。
*   **itemId**　アイテム ID の文字列（省略可）。空の場合、インベントリの中身をすべて削除します。

---

#### イベント

##### `MinecraftClient.PollBlockHits()`
クリックイベントを取得します。
*   **戻り値**　`BlockHit` オブジェクトのリスト。
    *   **Pos**　ブロックの位置（`Vec3`）。
    *   **Face**　クリックしたブロックの面番号（整数）。
    *   **EntityId**　クリックしたプレイヤーのエンティティ ID（整数）。
    *   **Action**　操作コード（整数）。1 は左クリック、2 は右クリック、101～105 は操作設定で割り当てたマクロキーに対応します。
    *   **Type**　操作の種類を示す文字列。`"LEFT_CLICK"`、`"RIGHT_CLICK"`、または `"KEY_MACRO_1"` から `"KEY_MACRO_5"` までのいずれかです。

##### `MinecraftClient.PollChatPosts()`
プレイヤーのチャットイベントを取得します。
*   **戻り値**　`ChatPost` オブジェクトのリスト。
    *   **Name**　プレイヤー名の文字列。
    *   **Message**　メッセージ本文の文字列。

---

#### スクリーンの操作

##### `MinecraftClient.UpdateScreen(screenId, imageData)`
カスタムスクリーンブロックの表示を更新します。
*   **screenId**　対象のスクリーンの整数 ID。ゲーム内でスクリーンを右クリックして設定できます。
*   **imageData**　JPG または PNG 画像を Base64 でエンコードした文字列。

##### `MinecraftClient.SupportsScreenFrames()`
現在の接続で画像フレームのバイナリ転送が可能なら `true` を返します。

##### `MinecraftClient.UpdateScreenBytes(screenId, imageData, target = "@a")`
JPG または PNG のバイト列を送信します。旧バージョンでは自動的に Base64 に切り替わります。
*   **screenId**　ゲーム内で設定したスクリーン ID。
*   **imageData**　エンコード済みの画像を格納した `byte[]`。最大 16 MiB、縦横それぞれ 4096 ピクセルまでです。
*   **target**　プレイヤー名。全員を対象にするには `"@a"` を指定します。

```csharp
mc.UpdateScreenBytes(1, System.IO.File.ReadAllBytes("picture.jpg"));
```

##### `MinecraftClient.GetScreenLocations(screenId)`
指定した ID を持つすべてのスクリーンのワールド座標を取得します。
*   **screenId**　スクリーンの整数 ID。
*   **戻り値**　`ScreenLocation` オブジェクトのリスト。各要素には `X`、`Y`、`Z`、`Dimension` プロパティがあります。

##### `MinecraftClient.RegisterScreen(screenId, x, y, z, dimension)`
スクリーンの位置を手動で登録します。スクリプトで作成したスクリーンに使います。
*   **screenId**　スクリーンの整数 ID。
*   **x, y, z**　スクリーン中心の座標（`double`）。
*   **dimension**　`"minecraft:the_nether"` などのディメンション ID 文字列（省略可）。既定値は空文字列です。

##### `MinecraftClient.CreateScreenWall(startX, startY, startZ, width, height, axis, screenId, dimension)`
スクリーンの壁を自動で組み立て、登録します。
*   **startX, startY, startZ**　起点の整数座標。
*   **width**　スクリーンの幅（ブロック単位の整数）。
*   **height**　スクリーンの高さ（ブロック単位の整数）。
*   **axis**　文字 `'x'` は東西方向、`'z'` は南北方向を表します。既定値は `'x'` です。
*   **screenId**　スクリーンの整数 ID。既定値は 1 です。
*   **dimension**　ディメンション ID の文字列（省略可）。既定値は空文字列です。

---

### `AudioManager` クラス

すべての音声再生機能は `mc.Audio` から利用できます。

#### 読み込みメソッド

##### `AudioManager.LoadWav(target, audioId, filepath)`
WAV ファイルを読み込み、クライアントに送信します。
*   **target**　対象のプレイヤー名を表す文字列。全員を対象にするには `"@a"` を指定します。
*   **audioId**　音声を一意に識別する ID 文字列。
*   **filepath**　WAV ファイルのパスを表す文字列。8 ビットまたは 16 ビット PCM のモノラルとステレオに対応しています。

##### `AudioManager.LoadRaw(target, audioId, pcmData, sampleRate)`
生の PCM データを読み込みます。
*   **target**　対象のプレイヤー名を表す文字列。
*   **audioId**　音声を一意に識別する ID 文字列。
*   **pcmData**　16 ビット PCM サンプルを格納したバイト配列。
*   **sampleRate**　サンプルレート（整数）。既定値は 44100 Hz です。

##### `AudioManager.GenerateTone(target, audioId, frequency, duration, sampleRate)`
正弦波の音を生成します。
*   **target**　対象のプレイヤー名を表す文字列。
*   **audioId**　音声を一意に識別する ID 文字列。
*   **frequency**　周波数（`double`、Hz 単位）。既定値は 440 Hz です。
*   **duration**　長さ（`double`、秒単位）。既定値は 1.0 秒です。
*   **sampleRate**　サンプルレート（整数）。既定値は 44100 Hz です。

---

#### 再生メソッド

##### `AudioManager.Play(target, audioId, volume, loop)`
空間定位のない 2D 音声を再生します。
*   **target**　対象のプレイヤー名を表す文字列。全員を対象にするには `"@a"` を指定します。
*   **audioId**　読み込み済みの音声の ID 文字列。
*   **volume**　音量（`float`）。範囲は 0.0～1.0 で、既定値は `1.0f` です。
*   **loop**　ループ再生するかどうか（真偽値）。既定値は `false` です。

##### `AudioManager.Play3D(target, audioId, x, y, z, volume, rolloff, loop, dimension, offset)`
3D 空間内に音源を配置して音声を再生します。
*   **target**　対象のプレイヤー名を表す文字列。
*   **audioId**　読み込み済みの音声の ID 文字列。
*   **x, y, z**　ワールド座標（`double`）。
*   **volume**　音量（`float`）。既定値は `1.0f` です。
*   **rolloff**　距離減衰係数（`float`）。既定値は `1.0f` です。
*   **loop**　ループ再生するかどうか（真偽値）。既定値は `false` です。
*   **dimension**　ディメンション ID の文字列（省略可）。既定値は空文字列です。
*   **offset**　再生開始位置のオフセット（`float`、秒単位）。既定値は `0.0f` です。

##### `AudioManager.PlayOnScreen(audioId, screenId, volume, loop)`
指定したスクリーンに関連付けられた音声を再生します。
*   **audioId**　読み込み済みの音声の ID 文字列。
*   **screenId**　スクリーンの整数 ID。
*   **volume**　音量（`float`）。既定値は `1.0f` です。
*   **loop**　ループ再生するかどうか（真偽値）。既定値は `false` です。

---

#### 制御メソッド

##### `AudioManager.Pause(target, audioId)`
音声を一時停止します。
*   **target**　対象のプレイヤー名を表す文字列。
*   **audioId**　音声 ID の文字列。

##### `AudioManager.Stop(target, audioId)`
音声の再生を停止します。
*   **target**　対象のプレイヤー名を表す文字列。
*   **audioId**　音声 ID の文字列。

##### `AudioManager.SetVolume(target, audioId, volume)`
音量を設定します。
*   **target**　対象のプレイヤー名を表す文字列。
*   **audioId**　音声 ID の文字列。
*   **volume**　音量（`float`）。範囲は 0.0～1.0 です。

##### `AudioManager.SetPosition(target, audioId, x, y, z)`
3D 音源の位置を更新します。
*   **target**　対象のプレイヤー名を表す文字列。
*   **audioId**　音声 ID の文字列。
*   **x, y, z**　新しい座標（`double`）。

##### `AudioManager.Clone(target, sourceId, newId)`
読み込み済みの音声データを複製し、複数の音源で使えるようにします。
*   **target**　対象のプレイヤー名を表す文字列。
*   **sourceId**　元の音声の ID 文字列。
*   **newId**　複製した音声の ID 文字列。

##### `AudioManager.Unload(target, audioId)`
音声をアンロードし、メモリを解放します。
*   **target**　対象のプレイヤー名を表す文字列。
*   **audioId**　音声 ID の文字列。

##### `AudioManager.Reset()`
すべての音声をリセットし、全音源を停止してアンロードします。

##### `AudioManager.SyncProgress(audioId, progress)`
映像に音声を合わせるために再生位置を同期します。
*   **audioId**　音声 ID の文字列。
*   **progress**　再生位置（`float`、秒単位）。

---

### `IOManager` クラス

`mc.IO` から IO ブロックを操作し、レッドストーン信号を制御します。

##### `IOManager.Write(channelId, value)`
入力モードの IO ブロックに信号を送ります。
*   **channelId**　対象の IO チャンネルの整数 ID。
*   **value**　アナログ信号の強度は `int`（0～15）、オン・オフは `bool` で指定できます。`true` は 15、`false` は 0 に対応します。

##### `IOManager.Read(channelId)`
出力モードの IO ブロックの現在の信号強度を読み取ります。
*   **channelId**　対象の IO チャンネルの整数 ID。
*   **戻り値**　信号強度（0～15 の整数）。

##### `IOManager.PollUpdates()`
未取得のブロッククリックイベントを残したまま、IO の変化を読み取ります。MCAPIBridge Beta-1.0.2 以降が必要です。
*   **戻り値**　前回の呼び出し以降の変化を示す `(int ChannelId, int Power)` タプルのリスト。

##### `IOManager.IsHigh(channelId, threshold)`
チャンネルの信号がハイレベルかどうかを判定します。
*   **channelId**　チャンネルの整数 ID。
*   **threshold**　しきい値（整数）。既定値は 7 です。
*   **戻り値**　信号強度がしきい値より大きい場合に `true` を返します。

##### `IOManager.IsLow(channelId, threshold)`
チャンネルの信号がローレベルかどうかを判定します。
*   **channelId**　チャンネルの整数 ID。
*   **threshold**　しきい値（整数）。既定値は 7 です。
*   **戻り値**　信号強度がしきい値以下の場合に `true` を返します。

##### `IOManager.Config(x, y, z, channelId, isOutput, dimension)`
設置済みの IO ブロックのチャンネル ID とモードを変更します。
*   **x, y, z**　ブロックの整数座標。
*   **channelId**　新しいチャンネル ID（整数）。
*   **isOutput**　真偽値。`false` は入力モード、`true` は出力モードを表します。
*   **dimension**　ディメンションまたはプレイヤー ID を表す文字列（省略可）。既定値は空文字列です。

##### `IOManager.Config(x, y, z, channelId, mode, dimension)`
モードを文字列で指定して、設置済みの IO ブロックのチャンネル ID とモードを変更します。
*   **x, y, z**　ブロックの整数座標。
*   **channelId**　新しいチャンネル ID（整数）。
*   **mode**　モードを表す文字列。
    *   `"in"`, `"input"`　入力モード。C# から Minecraft のレッドストーンを制御します。
    *   `"out"`, `"output"`　出力モード。Minecraft のレッドストーン信号が C# のイベントを発生させます。
*   **dimension**　ディメンションまたはプレイヤー ID を表す文字列（省略可）。既定値は空文字列です。

---

### `Vec3` クラス

3 次元ベクトルまたは座標を表します。
*   **プロパティ**　`X`、`Y`、`Z`（`double`）。
*   **メソッド**
    *   `Length()`　ベクトルの長さを返します。
*   **演算子**　`+`、`-`、`*`（スカラー倍）。

---

### `PlayerPos` クラス

**Vec3 を継承します。** プレイヤーの位置と向きを表します。
*   **プロパティ**　`X`、`Y`、`Z`（`double`），`Yaw`、`Pitch`（`float`）。
*   **メソッド**
    *   `Forward(distance)`　プレイヤーの視線方向に `distance` ブロック進んだ地点の座標を `Vec3` で返します。既定の距離は 1.0 ブロックです。

---

### `ScreenLocation` クラス

ディメンション情報を含むスクリーンや音源の位置を表します。
*   **プロパティ**　`X`、`Y`、`Z`（`double`），`Dimension`（`string`）。

---

### `BlockHit` クラス

ブロックのクリックイベントを表します。
*   **プロパティ**
    *   `Pos`　ブロックの位置（`Vec3`）。
    *   `Face`　クリックしたブロックの面番号（整数）。
    *   `EntityId`　クリックしたプレイヤーのエンティティ ID（整数）。
    *   `Action`　操作コード（整数）。1 は左クリック、2 は右クリック、101～105 はマクロキーです。
    *   `Type`　操作の種類を示す文字列。`"LEFT_CLICK"`、`"RIGHT_CLICK"`、または `"KEY_MACRO_1"` から `"KEY_MACRO_5"` までのいずれかです。

---

### `ChatPost` クラス

チャットメッセージ 1 件を表します。
*   **プロパティ**
    *   `Name`　プレイヤー名の文字列。
    *   `Message`　メッセージ本文の文字列。

---

### `PlayerInfo` クラス

プレイヤーの基本情報を表します。
*   **プロパティ**
    *   `Name`　プレイヤー名の文字列。
    *   `Id`　エンティティの整数 ID。

---

### `PlayerDetails` クラス

プレイヤーの詳細情報を表します。
*   **プロパティ**
    *   `Name`　プレイヤー名の文字列。
    *   `Id`　エンティティの整数 ID。
    *   `Mode`　ゲームモード（文字列）
    *   `Health`　現在の体力（`float`）
    *   `MaxHealth`　最大体力（`float`）
    *   `Food`　満腹度（整数）
    *   `HeldItem`　手に持っているアイテムの ID（文字列）
    *   `HeldCount`　手に持っているアイテムの個数（整数）

---

### `InventoryItem` クラス

インベントリ内のアイテム 1 種類とその個数を表します。
*   **プロパティ**
    *   `Slot`　スロット番号（0～40 の整数）。
    *   `Id`　アイテム ID の文字列。
    *   `Count`　スタック内の個数（整数）。

---

### `EntityInfo` クラス

エンティティの情報を表します。
*   **プロパティ**
    *   `Id`　エンティティの整数 ID。
    *   `Type`　`"minecraft:zombie"` などのエンティティの種類を示す文字列。
    *   `Pos`　位置（`Vec3`）。

---

## 使用例 · シンプルなゲームループ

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
                // ブロックのクリックイベントを確認
                var hits = mc.PollBlockHits();
                foreach (var hit in hits)
                {
                    if (hit.Type == "RIGHT_CLICK")
                    {
                        // プレイヤーがクリックした位置にダイヤモンドブロックを設置
                        mc.SetBlock((int)hit.Pos.X, (int)hit.Pos.Y, (int)hit.Pos.Z, "diamond_block");
                        mc.SpawnParticle(hit.Pos.X, hit.Pos.Y + 1, hit.Pos.Z, "happy_villager", 20);
                    }
                }

                // チャットコマンドを確認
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

                Thread.Sleep(50);  // 1 秒間に 20 回確認
            }
        }
    }
}
```

---

## 動作要件

- **.NET Standard 2.0+** / **.NET 6.0+** / **.NET 8.0+**
- Minecraft サーバーに **MCAPIBridge Mod** をインストールしてください。
- 対応する Minecraft のバージョンは [Modrinth](https://modrinth.com/mod/mcapibridge) を参照してください。

---

## リンク

- **Mod のダウンロード**　[Modrinth](https://modrinth.com/mod/mcapibridge)
- **GitHub**: [MCAPIBridge](https://github.com/TaotianZhufang/MCAPIBridge)
- **Python ライブラリ**　[Python のドキュメント](https://github.com/TaotianZhufang/MCAPIBridge/blob/main/Bridges/Python/README_ja_JP.MD)

---

## ライセンス

MIT ライセンス
