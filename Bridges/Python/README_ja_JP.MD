# MCAPIBridge Python ライブラリ

#### [English](README.MD) | [简体中文](README_zh_CN.MD) | [繁體中文（香港）](README_zh_HK.MD) | [繁體中文（台灣）](README_zh_TW.MD) | 日本語 | [한국어](README_ko_KR.MD)

MCAPIBridge は Fabric または Forge で動作する Minecraft の Mod です。このライブラリを使うと、Python から Minecraft に接続して操作できます。

## クイックスタート

### インストール
MCAPIBridge が読み込まれていることを確認してください。

**最新版のブリッジライブラリをご使用ください。このガイドは Python ライブラリ 0.5.0 に対応しています。**

pip でインストールします。
```sh
pip install mcapibridge
```
簡単な接続例を示します。
```python
from mc import Minecraft
import time

# 既定のホストは localhost、ポートは 4711
# アドレスとポートを指定する場合は mc = Minecraft(host=YOURIP, port=YOURPORT) を使用
mc = Minecraft()

# メッセージを送信
mc.postToChat("§aHello, Minecraft! Python is here.")
```

---

## クラス

### `Minecraft` クラス

#### 接続

##### `Minecraft(host="localhost", port=4711)`
指定したホストとポートでブリッジに接続します。

##### `Minecraft.close()`
接続を閉じます。`with Minecraft() as mc:` を使うと、ブロックを抜ける際に自動で接続が閉じます。

#### 基本メソッド

##### `Minecraft.postToChat(msg)`
チャットにメッセージを送信します。
*   **msg**　メッセージ文字列。`§` を使った装飾コードに対応しています。詳しくは Minecraft Wiki を参照してください。

##### `Minecraft.runCommand(cmd)`
サーバーとしてコマンドを実行します。
*   **cmd**　コマンド文字列。先頭の `/` は省略してください。

例えば `mc.runCommand("time set day")` のように使います。

---

#### ワールドの操作

##### `Minecraft.setBlock(x, y, z, block_id, dimension=None)`
指定した位置にブロックを設置します。
*   **x, y, z**　整数座標。
*   **block_id**　ブロック ID の文字列。バニラのブロックは `minecraft:` を省略し、`"stone"` や `"diamond_block"` のように指定できます。他の名前空間にも対応しています。
*   **dimension**　対象のディメンションまたはプレイヤー名を指定する文字列（省略可）。

##### `Minecraft.getBlock(x, y, z, dimension=None)`
指定した座標のブロック ID を取得します。
*   **x, y, z**　整数座標。
*   **dimension**　対象のディメンションまたはプレイヤー名を指定する文字列（省略可）。
*   **戻り値**　`"minecraft:grass_block"` などのブロック ID 文字列。

##### `Minecraft.spawnEntity(x, y, z, entity_id, yaw=0.0, pitch=0.0, dimension=None)`
指定した位置にエンティティを召喚します。
*   **entity_id**　エンティティの種類を表す ID 文字列。バニラでは `minecraft:` を省略し、`"zombie"`、`"pig"`、`"lightning_bolt"` のように指定できます。他の名前空間にも対応しています。
*   **yaw**　水平方向の回転角度（度、省略可）。
*   **pitch**　垂直方向の回転角度（度、省略可）。
*   **dimension**　対象のディメンションまたはプレイヤー名を指定する文字列（省略可）。
*   **戻り値**　召喚したエンティティの ID。失敗した場合は `-1`。

##### `Minecraft.setEntityVelocity(entity_id, vx, vy, vz)`
エンティティの速度を設定します。
*   **entity_id**　エンティティの整数 ID。
*   **vx, vy, vz**　各軸方向の速度成分（浮動小数点数）。

##### `Minecraft.setEntityNoGravity(entity_id, enable=True)`
指定したエンティティの重力を有効または無効にします。
*   **entity_id**　エンティティの整数 ID。

##### `Minecraft.getEntities(x, y, z, radius=10, dimension=None)`
指定した座標の周囲にいるエンティティを取得します。
*   **x, y, z**　浮動小数点数の座標。
*   **radius**　検索半径（浮動小数点数）。
*   **dimension**　対象のディメンションまたはプレイヤー名を指定する文字列（省略可）。
*   **戻り値**　`[{'id': 123, 'type': 'minecraft:zombie', 'pos': Vec3}, ...]` のような辞書のリスト。

##### `Minecraft.spawnParticle(x, y, z, particle_id, count=10, dx=0.0, dy=0.0, dz=0.0, speed=0.0, dimension=None)`
指定した位置にパーティクルを生成します。
*   **particle_id**　パーティクル ID の文字列。バニラでは `minecraft:` を省略し、`"flame"` や `"heart"` のように指定できます。他の名前空間にも対応しています。
*   **count**　パーティクルの数（整数）。
*   **dx, dy, dz**　広がる範囲（浮動小数点数、省略可）。`count=0` の場合は方向ベクトルを表します。
*   **speed**　パーティクルの速度（浮動小数点数、省略可）。
*   **dimension**　対象のディメンションまたはプレイヤー名を指定する文字列（省略可）。

##### `Minecraft.setSign(x, y, z, line1="", line2="", line3="", line4="", dimension=None)`
看板の文字を設定します。
*   **x, y, z**　整数座標。
*   **line1-4**　各行に表示する文字列。
*   **dimension**　対象のディメンションまたはプレイヤー名を指定する文字列（省略可）。

**指定した位置にあらかじめ看板を設置してください。**

##### `Minecraft.lookAt(target, x, y, z)`
プレイヤーやエンティティを指定座標に向けます。
*   **target**　プレイヤー名またはエンティティ ID。
*   **x, y, z**　視線を向ける座標。
*   *使用例*　`mc.lookAt("Steve", 0, 100, 0)` で Steve が座標 (0, 100, 0) を向きます。

##### `Minecraft.setEntityNbt(entity_id, nbt_string)`
SNBT を使ってエンティティの NBT データを直接変更します。
*   **entity_id**　エンティティの整数 ID。
*   **nbt_string**　`"{NoAI:1b, Glowing:1b}"` などの有効な SNBT 文字列。
*   *注意*　属性の変更にも使えます。例えば 1.20.6 では `{Attributes:[{Name:"generic.scale",Base:2.0d}]}` で大きさを設定できます。

##### `Minecraft.setBlockNbt(x, y, z, nbt_string, dimension=None)`
ブロックエンティティの NBT データを変更します。
*   **x, y, z**　整数座標。
*   **nbt_string**　有効な SNBT 文字列。

---

#### スクリーンの操作

##### `Minecraft.updateScreen(screen_id, image_data, target="@a")`
カスタムスクリーンブロックの表示を更新します。
*   **screen_id**　対象のスクリーンの整数 ID。ゲーム内でスクリーンを右クリックして設定できます。
*   **image_data**　JPG または PNG 画像を Base64 でエンコードした文字列。
*   **target**　プレイヤー名。全員を対象にするには `"@a"` を指定します。

##### `Minecraft.supportsScreenFrames()`
現在の接続で画像フレームのバイナリ転送が可能なら `True` を返します。

##### `Minecraft.updateScreenBytes(screen_id, image_data, target="@a")`
JPG または PNG のバイト列を送信します。旧バージョンでは自動的に Base64 に切り替わります。
*   **screen_id**　ゲーム内で設定したスクリーン ID。
*   **image_data**　エンコード済みの画像のバイト列。最大 16 MiB、縦横それぞれ 4096 ピクセルまでです。
*   **target**　プレイヤー名。全員を対象にするには `"@a"` を指定します。

```python
from pathlib import Path
from mc import Minecraft

with Minecraft() as mc:
    mc.updateScreenBytes(1, Path("picture.jpg").read_bytes())
```

##### `Minecraft.getScreenLocations(screen_id)`
指定した ID を持つすべてのスクリーンのワールド座標を取得します。
*   **screen_id**　スクリーンの整数 ID。
*   **戻り値**　`ScreenLocation` オブジェクトのリスト。各オブジェクトには座標 `x`、`y`、`z` と `dimension` プロパティがあります。

##### `Minecraft.registerScreen(screen_id, x, y, z, dimension="")`
スクリーンの位置を手動で登録します。スクリプトで作成したスクリーンに使います。
*   **screen_id**　スクリーンの整数 ID。
*   **x, y, z**　スクリーン中心の座標（浮動小数点数）。
*   **dimension**　`"minecraft:the_nether"` などのディメンション ID 文字列（省略可）。既定値は空文字列で、現在の環境からディメンションを判定します。

##### `Minecraft.createScreenWall(start_x, start_y, start_z, width, height, axis='x', screen_id=1, dimension="")`
スクリーンの壁を自動で組み立て、登録します。
*   **start_x, start_y, start_z**　起点の整数座標。
*   **width**　スクリーンの幅（ブロック単位の整数）。
*   **height**　スクリーンの高さ（ブロック単位の整数）。
*   **axis**　文字列 `'x'` は東西方向、`'z'` は南北方向を表します。
*   **screen_id**　スクリーンに割り当てる整数 ID。
*   **dimension**　ディメンション ID の文字列（省略可）。既定値は空文字列です。

##### 動画の再生

FFmpeg と FFprobe をインストールし、`PATH` から両方を実行できるようにしてください。ゲーム内でスクリーンを長方形に並べ、右クリックでスクリーン ID を `1` に設定します。動画のあるディレクトリで次のコマンドを実行してください。

```sh
python -m mc.video "movie.mp4" --screen 1 --size 1920x1080 --fps 60 --audio
```

*   **`--size`**　元の縦横比を保ったまま、指定サイズに合わせて拡大・縮小します。
*   **`--fps`**　フレームレートの上限を設定します。元の動画が上限を下回る場合はそのまま再生します。
*   **`--audio`**　スクリーンの位置で音声トラックを再生します。サンプル `28_ScreenShowVideoWithMultiScreens.py` では既定で有効です。

---

#### 情報の取得

##### `Minecraft.getOnlinePlayers()`
オンラインのプレイヤー一覧を取得します。
*   **戻り値**　`[{'name': 'Steve', 'id': 123}, ...]` のような辞書のリスト。

##### `Minecraft.getPlayerPos(target="")`
プレイヤーの位置、ヨー角、ピッチ角を取得します。
*   **target**　プレイヤー名の文字列。
*   **戻り値**　`PlayerPos` オブジェクト。浮動小数点数の座標 `x`、`y`、`z` と角度 `yaw`、`pitch` を含みます。

##### `Minecraft.getPlayerEntityId(name)`
プレイヤー名からエンティティ ID を取得します。
*   **name**　プレイヤー名の文字列。
*   **戻り値**　整数 ID。見つからない場合は `None`。

##### `Minecraft.getPlayerName(entity_id)`
エンティティ ID からプレイヤー名を取得します。
*   **entity_id**　エンティティの整数 ID。
*   **戻り値**　プレイヤー名の文字列。見つからない場合は `None`。

##### `Minecraft.getPlayerDetails(target="")`
プレイヤーの詳細情報を取得します。
*   **target**　プレイヤー名の文字列。
*   **戻り値**　次のフィールドを含む辞書。
    *   `name`　プレイヤー名（文字列）
    *   `id`　エンティティ ID（整数）
    *   `mode`　ゲームモード（文字列）
    *   `health`　体力（浮動小数点数）
    *   `max_health`　最大体力（浮動小数点数）
    *   `food`　満腹度（整数）
    *   `held_item`　手に持っているアイテムの ID（文字列）
    *   `held_count`　手に持っているアイテムの個数（整数）

---

#### ステータスの設定

##### `Minecraft.setHealth(target, amount)`
プレイヤーの体力を設定します。
*   **target**　プレイヤー名の文字列。
*   **amount**　体力（浮動小数点数）。

##### `Minecraft.setFood(target, amount)`
プレイヤーの満腹度を設定します。
*   **target**　プレイヤー名の文字列。
*   **amount**　満腹度（0～20 の整数）。

##### `Minecraft.giveEffect(target, effect_name, duration_sec=30, amplifier=1)`
プレイヤーにステータス効果を付与します。
*   **effect_name**　`"speed"` や `"night_vision"` などの効果 ID の文字列。
*   **duration_sec**　持続時間（秒単位の整数）。
*   **amplifier**　効果の増幅度（整数）。

##### `Minecraft.setFlying(target, allow_flight=True, is_flying=True)`
サバイバルモードでプレイヤーの飛行を許可します。
*   **target**　プレイヤー名の文字列。

##### `Minecraft.setFlySpeed(target, speed=0.05)`
飛行速度を設定します。
*   **target**　プレイヤー名の文字列。
*   **speed**　速度（浮動小数点数）。既定値は 0.05 です。

##### `Minecraft.setWalkSpeed(target, speed=0.1)`
歩行速度を設定します。
*   **target**　プレイヤー名の文字列。
*   **speed**　速度（浮動小数点数）。既定値は 0.1 です。

##### `Minecraft.setGodMode(target, enable=True)`
無敵モードを有効にします。
*   **target**　プレイヤー名の文字列。

---

#### インベントリの操作

##### `Minecraft.getInventory(target="")`
プレイヤーのインベントリの中身を取得します。
*   **戻り値**　`{'slot': slot_number, 'id': item_ID, 'count': item_count}` 形式の辞書のリスト。

##### `Minecraft.give(target, item_id, count=1)`
プレイヤーにアイテムを与えます。
*   **item_id**　アイテム ID の文字列。
*   **count**　アイテムの個数（整数）。

##### `Minecraft.clearInventory(target, item_id="")`
インベントリを空にするか、指定したアイテムを削除します。
*   **target**　プレイヤー名の文字列。
*   **item_id**　アイテム ID の文字列。

---

#### テレポート

##### `Minecraft.teleport(x, y, z, target="")`
プレイヤーをテレポートさせます。
*   **x, y, z**　移動先の座標 `x`、`y`、`z`。
*   **target**　プレイヤー名またはプレイヤーのエンティティ ID。

##### `Minecraft.teleportEntity(entity_id, x, y, z)`
エンティティをテレポートさせます。
*   **entity_id**　エンティティの整数 ID。

---

#### イベント

##### `Minecraft.pollBlockHits()`
クリックイベントを取得します。
*   **戻り値**　`BlockHit` オブジェクトのリスト。例えば `[BlockHit1, BlockHit2, ...]` のような形式です。
    * **pos**　座標を表す `Vec3` オブジェクト
        * x（浮動小数点数）
        * y（浮動小数点数）
        * z（浮動小数点数）
    * **face**　クリックしたブロックの面番号（整数）。
    * **entityId**　クリックしたプレイヤーのエンティティ ID（整数）。
    * **action**　操作コード（整数）。1 は左クリック、2 は右クリック、101～105 は操作設定で割り当てたマクロキーに対応します。
    * **type**　操作の種類を示す文字列。`"LEFT_CLICK"`、`"RIGHT_CLICK"`、または `"KEY_MACRO_1"` から `"KEY_MACRO_5"` までのいずれかです。

##### `Minecraft.pollChatPosts()`
プレイヤーのチャットイベントを取得します。
*   **戻り値**　`ChatPost` オブジェクトのリスト。例えば `[ChatPost1, ChatPost2, ...]` のような形式です。
    * **name**　プレイヤー名の文字列。
    * **message**　メッセージ本文の文字列。

---

#### 補助メソッド

##### `Minecraft.getDirectionVector(target="")`
プレイヤーの向きから方向ベクトルを計算します。飛び道具の発射などに使えます。
*   **target**　プレイヤー名またはプレイヤーのエンティティ ID。
*   **戻り値**　正規化された `Vec3` 方向ベクトル。

---

### 📚 AudioManager クラス

すべてのオーディオ機能は `mc.audio` から利用できます。

以降の例では、オンライン一覧の先頭のプレイヤーを対象にします。先にワールドに入り、WAV ファイルのパスは手元のファイルに合わせて変更してください。

```python
from mc import Minecraft

mc = Minecraft()
# mc.audio でオーディオ機能を利用
```

---

#### 🎵 音声の読み込みと管理

##### `generateTone(target, audioId, frequency, duration, sampleRate)`

**機能**　正弦波の音を生成し、クライアントにアップロードします。

**引数**

| 引数 | 型 | 説明 | 既定値 |
|-----------|------|-------------|---------|
| target | str | プレイヤー名。`""` は先頭のプレイヤー、`"@a"` はオンラインの全員 | 必須 |
| audioId | str | 音声を一意に識別する ID（任意の名前） | 必須 |
| frequency | float | 周波数（Hz） | 440 |
| duration | float | 長さ（秒） | 1.0 |
| sampleRate | int | サンプルレート | 44100 |

**使用例**
```python
from mc import Minecraft

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]

# A4（440 Hz）の音を 2 秒間生成
mc.audio.generateTone(player, "beep", 440, 2.0)

# 高いド（523 Hz）の音を 1 秒間生成
mc.audio.generateTone(player, "highC", 523, 1.0)

# 全プレイヤー向けに音を生成
mc.audio.generateTone("@a", "alarm", 880, 3.0)

# 先頭のプレイヤー向けに音を生成
mc.audio.generateTone("", "tone", 440, 1.0)
```

**主な音の周波数**

| 音名 | 周波数（Hz） |
|------|----------------|
| C4（中央のド） | 262 |
| D4 | 294 |
| E4 | 330 |
| F4 | 349 |
| G4 | 392 |
| A4 | 440 |
| B4 | 494 |
| C5 | 523 |
| A5 | 880 |

##### `loadWav(target, audioId, filepath)`

**機能**　ローカルの WAV ファイルをクライアントに読み込みます。

**引数**

| 引数 | 型 | 説明 |
|-----------|------|-------------|
| target | str | プレイヤー名 |
| audioId | str | 音声を一意に識別する ID |
| filepath | str | ローカルの WAV ファイルのパス |

**対応形式**
- 8 ビットまたは 16 ビット PCM
- モノラルまたはステレオ（3D の音源定位のためにステレオは自動でモノラルに変換されます）
- サンプルレートは 1～384000 Hz

- 音声 1 件につき、16 ビットのモノラル PCM に変換した後の上限は 128 MiB です。

**使用例**
```python
from mc import Minecraft

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]

# 音楽ファイルを読み込む
mc.audio.loadWav(player, "bgm", "music/background.wav")

# 効果音を読み込む
mc.audio.loadWav(player, "explosion", "sounds/boom.wav")

# 全プレイヤー向けに音声を読み込む
mc.audio.loadWav("@a", "victory", "sounds/win.wav")
```

**注意**
- 大きなファイルは自動的に分割して転送します。
- 読み込んだ後、少し待ってから再生してください。大きなファイルでは `time.sleep(1.0)` などで 1 秒以上待つことを推奨します。

##### `loadRaw(target, audioId, pcmData, sampleRate)`

**機能**　生の PCM 音声データ（バイト列）を読み込みます。

**引数**

| 引数 | 型 | 説明 | 既定値 |
|-----------|------|-------------|---------|
| target | str | プレイヤー名 | 必須 |
| audioId | str | 音声を一意に識別する ID | 必須 |
| pcmData | bytes | 16 ビット符号付き整数の PCM データ | 必須 |
| sampleRate | int | サンプルレート | 44100 |

**使用例**
```python
from mc import Minecraft
import struct
import math

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]

# 音声データを自分で生成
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

**機能**　既存の音源を複製します。複数の音源で同じ音声バッファを共有し、帯域幅とメモリを節約できます。複数のスピーカーでの再生に適しています。

**引数**

| 引数 | 型 | 説明 |
|-----------|------|-------------|
| target | str | プレイヤー名 |
| source_id | str | 読み込み済みの音声の ID |
| new_id | str | 新しい音源の ID |

**使用例**
```python
from mc import Minecraft

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]

# 読み込みは 1 回だけ
mc.audio.generateTone(player, "master_beep", 440, 2.0)

# 同時再生用に音源を複製
mc.audio.clone(player, "master_beep", "beep_left")
mc.audio.clone(player, "master_beep", "beep_right")

# 複製した 2 つの音源を別々の位置で再生
mc.audio.play3d(player, "beep_left", 100, 64, 200, 1.0, 1.0)
mc.audio.play3d(player, "beep_right", 110, 64, 200, 1.0, 1.0)
```

##### `unload(target, audioId)`

**機能**　音声をアンロードし、メモリを解放します。

**引数**

| 引数 | 型 | 説明 |
|-----------|------|-------------|
| target | str | プレイヤー名 |
| audioId | str | 音声 ID |

**使用例**
```python
from mc import Minecraft

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]

# 使い終わった音声をアンロード
mc.audio.stop(player, "music")
mc.audio.unload(player, "music")

# まとめてアンロード
audioIds = ["sound1", "sound2", "sound3"]
for aid in audioIds:
    mc.audio.unload(player, aid)
```

---

#### ▶️ 再生制御

##### `play(target, audioId, volume, loop)`

**機能**　プレイヤーに追従し、方向や距離の影響を受けない 2D 音声を再生します。BGM や UI の効果音に適しています。

**引数**

| 引数 | 型 | 説明 | 既定値 |
|-----------|------|-------------|---------|
| target | str | プレイヤー名 | 必須 |
| audioId | str | 読み込み済みの音声の ID | 必須 |
| volume | float | 音量（0.0～1.0） | 1.0 |
| loop | bool | ループ再生するかどうか | False |

**使用例**
```python
from mc import Minecraft
import time

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]

# 音声を読み込む
mc.audio.generateTone(player, "beep", 440, 2.0)
time.sleep(1.0)

# 通常再生
mc.audio.play(player, "beep")

# 音量を設定
mc.audio.play(player, "beep", volume=0.5)

# ループ再生
mc.audio.play(player, "beep", volume=0.8, loop=True)

# 3 秒後に停止
time.sleep(3)
mc.audio.stop(player, "beep")
```

##### `play3d(target, audioId, x, y, z, volume, rolloff, loop, dimension, offset)`

**機能**　固定位置で 3D 空間オーディオを再生します。

**引数**

| 引数 | 型 | 説明 | 既定値 |
|-----------|------|-------------|---------|
| target | str | プレイヤー名 | 必須 |
| audioId | str | 読み込み済みの音声の ID | 必須 |
| x, y, z | float | 音源のワールド座標 | 必須 |
| volume | float | 音量（0.0～1.0） | 1.0 |
| rolloff | float | 距離減衰係数 | 1.0 |
| loop | bool | ループ再生するかどうか | False |
| dimension | str | `minecraft:the_nether` などのディメンション ID。`""` で自動判定。 | `""` |
| offset | float | N 秒の位置から再生 | 0.0 |

**距離減衰係数**

| 値 | 効果 |
|-------|--------|
| 0.5 | 減衰が緩やかで、遠くでも聞こえる |
| 1.0 | 標準の減衰 |
| 2.0 | 減衰が急で、近くでしか聞こえない |

**使用例**
```python
from mc import Minecraft
import time

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]

# プレイヤーの位置を取得
pos = mc.getPlayerPos(player)

# プレイヤーの 10 ブロック前方で再生
mc.audio.generateTone(player, "front", 500, 5.0)
time.sleep(1.0)

front = pos.forward(10)
mc.audio.play3d(player, "front", front.x, front.y, front.z, 1.0, 1.0)
x, y, z = front.x, front.y, front.z
for sound_id in ("sound", "ambient", "whisper"):
    mc.audio.clone(player, "front", sound_id)

# 固定座標で再生
mc.audio.play3d(player, "sound", 100, 64, 200, 0.8, 0.5)

# 減衰が緩やかで、遠くでも聞こえる
mc.audio.play3d(player, "ambient", x, y, z, 1.0, 0.3)

# 減衰が急で、近くでしか聞こえない
mc.audio.play3d(player, "whisper", x, y, z, 1.0, 2.0)
```

##### `playAt(audioId, x, y, z, radius=32, volume=1.0)`

`x, y, z` で読み込み済みの音声を再生します。半径 `radius` ブロック以内のプレイヤーに聞こえます。音量は `volume` で指定します。

##### `playOnScreen(audioId, screenId, volume=1.0, loop=False)`

指定した ID のスクリーンで読み込み済みの音声を再生します。同じ ID のスクリーンが複数ある場合、各プレイヤーには同じディメンション内で最も近いスクリーンから音が聞こえます。

```python
from mc import Minecraft

mc = Minecraft()
mc.audio.generateTone("@a", "screen_beep", 440, 1.0)
mc.audio.playOnScreen("screen_beep", 1, volume=0.5)
```

##### `pause(target, audioId)`

**機能**　再生を一時停止します。

**使用例**
```python
from mc import Minecraft
import time

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]
mc.audio.generateTone(player, "music", 440, 4.0)

mc.audio.play(player, "music", loop=True)
time.sleep(5)

# 一時停止
mc.audio.pause(player, "music")
time.sleep(2)

# 再生を再開
mc.audio.play(player, "music")
```

##### `stop(target, audioId)`

**機能**　再生を停止し、再生位置を先頭に戻します。

**使用例**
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

全プレイヤーのすべての音声を停止してアンロードします。特定の音声だけを解放する場合は `unload` を使ってください。

---

#### 🎛️ オーディオのプロパティ

##### `setVolume(target, audioId, volume)`

**機能**　再生中の音声の音量をリアルタイムで調整します。

**引数**

| 引数 | 型 | 説明 |
|-----------|------|-------------|
| target | str | プレイヤー名 |
| audioId | str | 音声 ID |
| volume | float | 音量（0.0～1.0） |

**使用例**
```python
from mc import Minecraft
import time

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]
mc.audio.generateTone(player, "music", 440, 4.0)

mc.audio.play(player, "music")

# 音量を徐々に下げる
for v in [1.0, 0.8, 0.6, 0.4, 0.2, 0.0]:
    mc.audio.setVolume(player, "music", v)
    time.sleep(0.5)
```

##### `setPosition(target, audioId, x, y, z)`

**機能**　3D 音源の位置を更新します。移動する音源に使います。

**引数**

| 引数 | 型 | 説明 |
|-----------|------|-------------|
| target | str | プレイヤー名 |
| audioId | str | 音声 ID |
| x, y, z | float | 新しいワールド座標 |

**使用例**
```python
from mc import Minecraft
import math
import time

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]
pos = mc.getPlayerPos(player)
mc.audio.generateTone(player, "moving", 440, 6.0)

# 3D 効果音を再生
mc.audio.play3d(player, "moving", pos.x + 10, pos.y, pos.z, 1.0, 0.5)

# プレイヤーの周囲で音源を回転させる
for i in range(60):
    angle = i * 0.1
    x = pos.x + 10 * math.cos(angle)
    z = pos.z + 10 * math.sin(angle)
    mc.audio.setPosition(player, "moving", x, pos.y, z)
    time.sleep(0.1)
```

##### `syncProgress(audioId, progress)`

**機能**　サーバーの再生タイマーを手動で同期し、長時間の動画で発生する映像と音声のずれを補正します。

**引数**

| 引数 | 型 | 説明 |
|-----------|------|-------------|
| audioId | str | 音声 ID |
| progress | float | 現在の再生位置（秒） |

---

#### ⚠️ 注意事項

1.  **読み込み後の待ち時間**　音声の転送には時間がかかります。5 MB を超えるファイルの場合は、`play` や `clone` を呼び出す前に `time.sleep(2.0)` などで 2 秒以上待つことを推奨します。
2.  **リソースの解放**　音声 ID を使い終わったら、`unload` を呼び出してクライアントのメモリを解放してください。
3.  **音声 ID の一意性**　既存の ID を指定すると、その ID の音声データが上書きされます。
4.  **WAV 形式**　PCM 形式の WAV に対応しています。圧縮された WAV ファイルは直接読み込めません。
5.  **対象プレイヤーの指定**
    *   `"PlayerName"` は名前で指定したプレイヤーを表します。
    *   `""` は一覧の先頭のプレイヤーを表します。
    *   `"@a"` はオンラインの全プレイヤーを表します。

---

#### 🔧 クイックリファレンス

```python
from mc import Minecraft

mc = Minecraft()
player = mc.getOnlinePlayers()[0]["name"]
pos = mc.getPlayerPos(player)
x, y, z = pos.x, pos.y, pos.z
new_x, new_y, new_z = x + 1, y, z

# 1. 音声を生成または読み込む
mc.audio.generateTone(player, "id", frequency=440, duration=2.0)
# WAV ファイルも使用可能
# mc.audio.loadWav(player, "id", "file.wav")

# 2. 再生
# 2D BGM
mc.audio.play(player, "id", volume=1.0, loop=False)
# 3D 空間オーディオ
mc.audio.play3d(player, "id", x, y, z, volume=1.0, rolloff=1.0)

# 3. 制御
mc.audio.setVolume(player, "id", 0.5)
mc.audio.setPosition(player, "id", new_x, new_y, new_z)
mc.audio.pause(player, "id")
mc.audio.stop(player, "id")

# 4. 後片付け
mc.audio.unload(player, "id")
```

---

### `Vec3` クラス
3 次元ベクトルまたは座標を表します。
*   **プロパティ**　`x`、`y`、`z`。
*   **メソッド**
    *   **Vec3.length()**　ベクトルの長さを返します。

---

### `PlayerPos` クラス
**Vec3 を継承します。** プレイヤーの位置と向きを表します。
*   **プロパティ**　`x`、`y`、`z`、`yaw`、`pitch`。
*   **メソッド**
    *   **PlayerPos.forward(distance=1.0)**　プレイヤーの視線方向に `distance` ブロック進んだ地点の座標を `Vec3` で返します。

---

### `ScreenLocation` クラス
ディメンション情報を含むスクリーンや音源の位置を表します。
*   **プロパティ**　`x`、`y`、`z`、`dimension`。
*   **コンストラクター**　`ScreenLocation(x, y, z, dimension="minecraft:overworld")`

---

### `IOManager` クラス

`mc.io` から IO ブロックを操作し、レッドストーン信号を制御します。

#### `IOManager.write(channel_id, value)`
入力モードの IO ブロックに信号を送ります。
*   **channel_id**　対象の IO チャンネルの整数 ID。
*   **value**　アナログ信号の強度は `int`（0～15）、オン・オフは `bool` で指定できます。`True` は 15、`False` は 0 に対応します。

#### `IOManager.read(channel_id)`
出力モードの IO ブロックの現在の信号強度を読み取ります。
*   **channel_id**　対象の IO チャンネルの整数 ID。
*   **戻り値**　信号強度（0～15 の整数）。

#### `IOManager.pollUpdates()`
未取得のブロッククリックイベントを残したまま、IO チャンネルの変化を読み取ります。MCAPIBridge Beta-1.0.2 以降が必要です。
*   **戻り値**　前回の呼び出し以降の変化を示す `(channel_id, power)` タプルのリスト。

#### `IOManager.isHigh(channel_id, threshold=7)`
チャンネルの信号がハイレベルかどうかを判定します。
*   **channel_id**　チャンネルの整数 ID。
*   **threshold**　しきい値（整数）。既定値は 7 です。
*   **戻り値**　信号強度がしきい値より大きい場合に `True` を返します。

#### `IOManager.isLow(channel_id, threshold=7)`
チャンネルの信号がローレベルかどうかを判定します。
*   **channel_id**　チャンネルの整数 ID。
*   **threshold**　しきい値（整数）。既定値は 7 です。
*   **戻り値**　信号強度がしきい値以下の場合に `True` を返します。

#### `IOManager.config(x, y, z, channel_id, mode, dimension="")`
設置済みの IO ブロックのチャンネル ID とモードを変更します。
*   **x, y, z**　ブロックの整数座標。
*   **channel_id**　新しいチャンネル ID（整数）。
*   **mode**　モードを文字列または真偽値で指定します。
    *   `"in"`, `"input"`, `False`　入力モード。Python から Minecraft のレッドストーンを制御します。
    *   `"out"`, `"output"`, `True`　出力モード。Minecraft のレッドストーン信号が Python のイベントを発生させます。
*   **dimension**　ディメンションまたはプレイヤー ID を表す文字列（省略可）。既定の空文字列では、プレイヤーがいるディメンションを使います。
