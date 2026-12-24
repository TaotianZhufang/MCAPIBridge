# MCAPIBridge C# 库

#### [English](README.MD) | 简体中文 | [繁體中文（香港）](README_zh_HK.MD) | [繁體中文（台灣）](README_zh_TW.MD) | [日本語](README_ja_JP.MD) | [한국어](README_ko_KR.MD)

MCAPIBridge 是一款使用 Fabric 或 Forge 加载的 Minecraft 模组。你可以通过这个库用 C# 连接并控制 Minecraft。

## 快速开始

### 安装
请确保已加载 MCAPIBridge 模组。

**请使用最新版桥接库。本说明对应 C# 库 0.1.4。**

使用 NuGet 安装。
```sh
dotnet add package MCAPIBridge
```

也可以在 Visual Studio 中依次选择 **工具** → **NuGet 包管理器** → **管理 NuGet 程序包**，搜索 `MCAPIBridge`。

下面是一个简单的连接示例。
```csharp
using MCAPIBridge;

// 默认主机为 localhost，端口为 4711
// 可使用 new MinecraftClient("YOURIP", YOURPORT) 指定地址和端口
using (var mc = new MinecraftClient())
{
    // 发送一条消息
    mc.PostToChat("§aHello, Minecraft! C# is here.");
}
```

---

## 类

### `MinecraftClient` 类

#### 连接

```csharp
// 使用默认的 localhost 和 4711 端口
var local = new MinecraftClient();

// 指定主机和端口
var remote = new MinecraftClient("192.168.1.100", 4711);

// 使用完毕后释放连接
local.Dispose();
remote.Dispose();

// 也可以使用 using 语句自动释放连接（推荐）
using (var mc = new MinecraftClient())
{
    // 在此处编写代码
}
```

---

#### 基本方法

##### `MinecraftClient.PostToChat(msg)`
向聊天栏发送消息。
*   **msg**　消息字符串，支持 `§` 格式代码。详情可查阅 Minecraft Wiki。

##### `MinecraftClient.RunCommand(cmd)`
以服务器身份执行命令。
*   **cmd**　命令字符串，开头可省略 `/`。如有前导斜杠，库会自动移除。

例如 `mc.RunCommand("time set day")`。

---

#### 世界操作

##### `MinecraftClient.SetBlock(x, y, z, blockId, dimension)`
在指定位置放置方块。
*   **x, y, z**　整数坐标。
*   **blockId**　方块 ID 字符串。原版方块可省略 `minecraft:`，如 `"stone"`、`"diamond_block"`。支持 `"oak_stairs[facing=north]"` 等方块状态及其他命名空间。
*   **dimension**　可选字符串，指定目标维度或玩家名。

##### `MinecraftClient.GetBlock(x, y, z, dimension)`
获取指定坐标的方块 ID。
*   **x, y, z**　整数坐标。
*   **dimension**　可选字符串，指定目标维度或玩家名。
*   **返回值**　方块 ID 字符串，例如 `"minecraft:grass_block"`。

##### `MinecraftClient.SpawnEntity(x, y, z, entityId, yaw, pitch, dimension)`
在指定位置生成实体。
*   **x, y, z**　世界坐标，使用 `double`。
*   **entityId**　实体类型 ID 字符串。原版实体可省略 `minecraft:`，如 `"zombie"`、`"pig"`、`"lightning_bolt"`。也支持其他命名空间。
*   **yaw**　可选的水平旋转角度（`float`），默认为 0 度。
*   **pitch**　可选的垂直旋转角度（`float`），默认为 0 度。
*   **dimension**　可选字符串，指定目标维度或玩家名。
*   **返回值**　实体的整数 ID。

##### `MinecraftClient.SpawnParticle(x, y, z, particleId, count, dx, dy, dz, speed, dimension)`
在指定位置生成粒子。
*   **x, y, z**　世界坐标，使用 `double`。
*   **particleId**　粒子 ID 字符串。原版粒子可省略 `minecraft:`，如 `"flame"`、`"heart"`。也支持其他命名空间。
*   **count**　粒子数量（整数），默认为 10。
*   **dx, dy, dz**　各方向的扩散范围（`double`），默认为 0。当 `count=0` 时表示方向向量。
*   **speed**　粒子速度（`double`），默认为 0。
*   **dimension**　可选字符串，指定目标维度或玩家名。

##### `MinecraftClient.SetSign(x, y, z, line1, line2, line3, line4, dimension)`
设置告示牌上的文字。
*   **x, y, z**　整数坐标。
*   **line1-4**　每行的文字（字符串），默认为空。
*   **dimension**　可选字符串，指定目标维度或玩家名。

**指定位置必须已经放置告示牌。**

##### `MinecraftClient.SetBlockNbt(x, y, z, nbtString, dimension)`
修改方块实体的 NBT 数据。
*   **x, y, z**　整数坐标。
*   **nbtString**　有效的 SNBT 字符串。
*   **dimension**　可选字符串，指定目标维度或玩家名。

##### `MinecraftClient.GetEntities(x, y, z, radius, dimension)`
获取指定坐标附近的实体。
*   **x, y, z**　世界坐标，使用 `double`。
*   **radius**　搜索半径（`double`），默认为 10。
*   **dimension**　可选字符串，指定目标维度或玩家名。
*   **返回值**　`EntityInfo` 对象列表，包含 `Id`、`Type` 和 `Pos` 属性。

---

#### 实体操作

##### `MinecraftClient.TeleportEntity(entityId, x, y, z)`
传送实体。
*   **entityId**　实体的整数 ID。
*   **x, y, z**　目标坐标，使用 `double`。

##### `MinecraftClient.SetEntityVelocity(entityId, vx, vy, vz)`
设置实体的速度。
*   **entityId**　实体的整数 ID。
*   **vx, vy, vz**　三个方向的速度分量，使用 `double`。

##### `MinecraftClient.SetEntityNoGravity(entityId, enable)`
为指定实体开启或关闭重力。
*   **entityId**　实体的整数 ID。
*   **enable**　布尔值，默认为 `true`。

##### `MinecraftClient.SetEntityNbt(entityId, nbtString)`
使用 SNBT 直接修改实体的 NBT 数据。
*   **entityId**　实体的整数 ID。
*   **nbtString**　有效的 SNBT 字符串，例如 `"{NoAI:1b, Glowing:1b}"`。
*   *注意*　可用于修改属性。例如在 1.20.6 中用 `{Attributes:[{Name:"generic.scale",Base:2.0d}]}` 设置大小。

##### `MinecraftClient.LookAt(target, x, y, z)`
让玩家或实体看向指定坐标。
*   **target**　玩家名或实体 ID。
*   **x, y, z**　要看向的坐标，使用 `double`。
*   *示例*　`mc.LookAt("Steve", 0, 100, 0)` 让 Steve 看向坐标 (0, 100, 0)。

---

#### 玩家信息查询

##### `MinecraftClient.GetOnlinePlayers()`
获取在线玩家列表。
*   **返回值**　`PlayerInfo` 对象列表，包含 `Name` 和 `Id` 属性。

##### `MinecraftClient.GetPlayerPos(target)`
获取玩家的位置、偏航角和俯仰角。
*   **target**　可选的玩家名字符串。默认为空，选择第一名玩家。
*   **返回值**　`PlayerPos` 对象，包含 `X`、`Y`、`Z`、`Yaw`、`Pitch` 属性。

##### `MinecraftClient.GetPlayerEntityId(name)`
根据玩家名获取玩家的实体 ID。
*   **name**　玩家名字符串。
*   **返回值**　可为空的整数 ID，找不到时返回 `null`。

##### `MinecraftClient.GetPlayerName(entityId)`
根据实体 ID 获取玩家名。
*   **entityId**　实体的整数 ID。
*   **返回值**　玩家名字符串，找不到时返回 `null`。

##### `MinecraftClient.GetPlayerDetails(target)`
获取玩家的详细信息。
*   **target**　可选的玩家名字符串。
*   **返回值**　包含以下属性的 `PlayerDetails` 对象。
    *   `Name`　玩家名（字符串）
    *   `Id`　实体 ID（整数）
    *   `Mode`　游戏模式（字符串）
    *   `Health`　当前生命值（`float`）
    *   `MaxHealth`　生命值上限（`float`）
    *   `Food`　饥饿值（整数）
    *   `HeldItem`　手持物品 ID（字符串）
    *   `HeldCount`　手持物品数量（整数）

##### `MinecraftClient.GetDirectionVector(target)`
根据玩家的朝向计算方向向量，可用于发射抛射物。
*   **target**　可选的玩家名字符串。
*   **返回值**　归一化的 `Vec3` 方向向量。

---

#### 玩家状态设置

##### `MinecraftClient.Teleport(x, y, z, target)`
传送玩家。
*   **x, y, z**　目标坐标，使用 `double`。
*   **target**　可选的玩家名字符串。

##### `MinecraftClient.SetHealth(target, amount)`
设置玩家的生命值。
*   **target**　玩家名字符串。
*   **amount**　生命值（`float`）。

##### `MinecraftClient.SetFood(target, amount)`
设置玩家的饥饿值。
*   **target**　玩家名字符串。
*   **amount**　饥饿值，取 0 至 20 的整数。

##### `MinecraftClient.GiveEffect(target, effectName, durationSec, amplifier)`
为玩家施加状态效果。
*   **target**　玩家名字符串。
*   **effectName**　效果 ID 字符串，如 `"speed"`、`"night_vision"`。
*   **durationSec**　持续秒数（整数），默认为 30。
*   **amplifier**　效果增幅值（整数），默认为 1。

##### `MinecraftClient.SetFlying(target, allowFlight, isFlying)`
允许玩家在生存模式下飞行。
*   **target**　玩家名字符串。
*   **allowFlight**　是否允许飞行（布尔值），默认为 `true`。
*   **isFlying**　是否正在飞行（布尔值），默认为 `true`。

##### `MinecraftClient.SetFlySpeed(target, speed)`
设置飞行速度。
*   **target**　玩家名字符串。
*   **speed**　飞行速度（`float`），默认为 `0.05f`。

##### `MinecraftClient.SetWalkSpeed(target, speed)`
设置行走速度。
*   **target**　玩家名字符串。
*   **speed**　行走速度（`float`），默认为 `0.1f`。

##### `MinecraftClient.SetGodMode(target, enable)`
开启无敌模式。
*   **target**　玩家名字符串。
*   **enable**　布尔值，默认为 `true`。

---

#### 物品栏操作

##### `MinecraftClient.GetInventory(target)`
获取玩家的物品栏。
*   **target**　可选的玩家名字符串。
*   **返回值**　`InventoryItem` 对象列表，包含 `Slot`、`Id` 和 `Count` 属性。

##### `MinecraftClient.Give(target, itemId, count)`
给予玩家物品。
*   **target**　玩家名字符串。
*   **itemId**　物品 ID 字符串。
*   **count**　物品数量（整数），默认为 1。

##### `MinecraftClient.ClearInventory(target, itemId)`
清空物品栏或移除指定物品。
*   **target**　玩家名字符串。
*   **itemId**　可选的物品 ID 字符串。留空时清空整个物品栏。

---

#### 事件

##### `MinecraftClient.PollBlockHits()`
获取点击事件。
*   **返回值**　`BlockHit` 对象列表。
    *   **Pos**　方块位置（`Vec3`）。
    *   **Face**　点击的方块面编号（整数）。
    *   **EntityId**　发起点击的玩家实体 ID（整数）。
    *   **Action**　整数动作码。1 为左键，2 为右键，101 至 105 对应游戏设置中绑定的宏按键。
    *   **Type**　动作类型字符串，如 `"LEFT_CLICK"`、`"RIGHT_CLICK"` 或 `"KEY_MACRO_1"` 至 `"KEY_MACRO_5"`。

##### `MinecraftClient.PollChatPosts()`
获取玩家聊天事件。
*   **返回值**　`ChatPost` 对象列表。
    *   **Name**　玩家名字符串。
    *   **Message**　消息内容字符串。

---

#### 屏幕操作

##### `MinecraftClient.UpdateScreen(screenId, imageData)`
更新自定义屏幕方块的显示内容。
*   **screenId**　目标屏幕的整数 ID，可在游戏中右键点击屏幕进行设置。
*   **imageData**　使用 Base64 编码的 JPG 或 PNG 图片字符串。

##### `MinecraftClient.SupportsScreenFrames()`
当前连接支持二进制图像帧时返回 `true`。

##### `MinecraftClient.UpdateScreenBytes(screenId, imageData, target = "@a")`
发送 JPG 或 PNG 字节数据，旧版自动回退到 Base64。
*   **screenId**　游戏中设置的屏幕 ID。
*   **imageData**　存放编码后图像的 `byte[]`，最大为 16 MiB，每边最多 4096 像素。
*   **target**　玩家名，`"@a"` 表示所有玩家。

```csharp
mc.UpdateScreenBytes(1, System.IO.File.ReadAllBytes("picture.jpg"));
```

##### `MinecraftClient.GetScreenLocations(screenId)`
获取指定 ID 的所有屏幕在世界中的坐标。
*   **screenId**　屏幕的整数 ID。
*   **返回值**　`ScreenLocation` 对象列表，包含 `X`、`Y`、`Z` 和 `Dimension` 属性。

##### `MinecraftClient.RegisterScreen(screenId, x, y, z, dimension)`
手动注册屏幕位置，适用于脚本创建的屏幕。
*   **screenId**　屏幕的整数 ID。
*   **x, y, z**　屏幕中心的坐标，使用 `double`。
*   **dimension**　可选的维度 ID 字符串，如 `"minecraft:the_nether"`，默认为空。

##### `MinecraftClient.CreateScreenWall(startX, startY, startZ, width, height, axis, screenId, dimension)`
自动搭建并注册屏幕墙。
*   **startX, startY, startZ**　起点的整数坐标。
*   **width**　屏幕宽度，单位为格，使用整数。
*   **height**　屏幕高度，单位为格，使用整数。
*   **axis**　字符 `'x'` 表示东西向，`'z'` 表示南北向，默认为 `'x'`。
*   **screenId**　屏幕的整数 ID，默认为 1。
*   **dimension**　可选的维度 ID 字符串，默认为空。

---

### `AudioManager` 类

通过 `mc.Audio` 访问所有音频播放功能。

#### 加载方法

##### `AudioManager.LoadWav(target, audioId, filepath)`
加载 WAV 文件并发送到客户端。
*   **target**　目标玩家名字符串，`"@a"` 表示所有玩家。
*   **audioId**　音频的唯一 ID 字符串。
*   **filepath**　WAV 文件路径字符串。支持 8 位和 16 位 PCM，支持单声道和立体声。

##### `AudioManager.LoadRaw(target, audioId, pcmData, sampleRate)`
加载原始 PCM 数据。
*   **target**　目标玩家名字符串。
*   **audioId**　音频的唯一 ID 字符串。
*   **pcmData**　由 16 位 PCM 采样组成的字节数组。
*   **sampleRate**　采样率（整数），默认为 44100 Hz。

##### `AudioManager.GenerateTone(target, audioId, frequency, duration, sampleRate)`
生成正弦波音调。
*   **target**　目标玩家名字符串。
*   **audioId**　音频的唯一 ID 字符串。
*   **frequency**　频率（`double`），单位为 Hz，默认为 440。
*   **duration**　时长（`double`），单位为秒，默认为 1.0。
*   **sampleRate**　采样率（整数），默认为 44100 Hz。

---

#### 播放方法

##### `AudioManager.Play(target, audioId, volume, loop)`
播放无空间定位的 2D 音频。
*   **target**　目标玩家名字符串，`"@a"` 表示所有玩家。
*   **audioId**　已加载的音频 ID 字符串。
*   **volume**　音量（`float`），范围为 0.0 至 1.0，默认为 `1.0f`。
*   **loop**　是否循环播放（布尔值），默认为 `false`。

##### `AudioManager.Play3D(target, audioId, x, y, z, volume, rolloff, loop, dimension, offset)`
播放带有 3D 空间定位的音频。
*   **target**　目标玩家名字符串。
*   **audioId**　已加载的音频 ID 字符串。
*   **x, y, z**　世界坐标，使用 `double`。
*   **volume**　音量（`float`），默认为 `1.0f`。
*   **rolloff**　距离衰减系数（`float`），默认为 `1.0f`。
*   **loop**　是否循环播放（布尔值），默认为 `false`。
*   **dimension**　可选的维度 ID 字符串，默认为空。
*   **offset**　起始时间偏移（`float`），单位为秒，默认为 `0.0f`。

##### `AudioManager.PlayOnScreen(audioId, screenId, volume, loop)`
播放与指定屏幕关联的音频。
*   **audioId**　已加载的音频 ID 字符串。
*   **screenId**　屏幕的整数 ID。
*   **volume**　音量（`float`），默认为 `1.0f`。
*   **loop**　是否循环播放（布尔值），默认为 `false`。

---

#### 控制方法

##### `AudioManager.Pause(target, audioId)`
暂停播放音频。
*   **target**　目标玩家名字符串。
*   **audioId**　音频 ID 字符串。

##### `AudioManager.Stop(target, audioId)`
停止播放音频。
*   **target**　目标玩家名字符串。
*   **audioId**　音频 ID 字符串。

##### `AudioManager.SetVolume(target, audioId, volume)`
设置音量。
*   **target**　目标玩家名字符串。
*   **audioId**　音频 ID 字符串。
*   **volume**　音量（`float`），范围为 0.0 至 1.0。

##### `AudioManager.SetPosition(target, audioId, x, y, z)`
更新 3D 音源的位置。
*   **target**　目标玩家名字符串。
*   **audioId**　音频 ID 字符串。
*   **x, y, z**　新坐标，使用 `double`。

##### `AudioManager.Clone(target, sourceId, newId)`
克隆已加载的音频数据，供多个音源使用。
*   **target**　目标玩家名字符串。
*   **sourceId**　原音频的 ID 字符串。
*   **newId**　克隆音频的 ID 字符串。

##### `AudioManager.Unload(target, audioId)`
卸载音频并释放内存。
*   **target**　目标玩家名字符串。
*   **audioId**　音频 ID 字符串。

##### `AudioManager.Reset()`
重置所有音频，停止播放并卸载全部音源。

##### `AudioManager.SyncProgress(audioId, progress)`
同步播放进度，用于音视频同步。
*   **audioId**　音频 ID 字符串。
*   **progress**　播放进度（`float`），单位为秒。

---

### `IOManager` 类

通过 `mc.IO` 与 IO 方块交互，控制红石信号。

##### `IOManager.Write(channelId, value)`
向处于输入模式的 IO 方块发送信号。
*   **channelId**　目标 IO 通道的整数 ID。
*   **value**　可以用 `int`（0 至 15）表示模拟信号强度，也可以用 `bool` 表示开关状态，`true` 为 15，`false` 为 0。

##### `IOManager.Read(channelId)`
读取处于输出模式的 IO 方块的当前信号强度。
*   **channelId**　目标 IO 通道的整数 ID。
*   **返回值**　信号强度，取 0 至 15 的整数。

##### `IOManager.PollUpdates()`
读取 IO 变化，保留尚未读取的方块点击事件。需要 MCAPIBridge Beta-1.0.2 或更高版本。
*   **返回值**　自上次调用以来的 `(int ChannelId, int Power)` 元组列表。

##### `IOManager.IsHigh(channelId, threshold)`
判断通道信号是否为高电平。
*   **channelId**　通道的整数 ID。
*   **threshold**　整数阈值，默认为 7。
*   **返回值**　当信号强度大于阈值时返回 `true`。

##### `IOManager.IsLow(channelId, threshold)`
判断通道信号是否为低电平。
*   **channelId**　通道的整数 ID。
*   **threshold**　整数阈值，默认为 7。
*   **返回值**　当信号强度小于或等于阈值时返回 `true`。

##### `IOManager.Config(x, y, z, channelId, isOutput, dimension)`
重新设置已有 IO 方块的通道 ID 和模式。
*   **x, y, z**　方块的整数坐标。
*   **channelId**　新的通道 ID，使用整数。
*   **isOutput**　布尔值，`false` 表示输入模式，`true` 表示输出模式。
*   **dimension**　可选的维度或玩家 ID 字符串，默认为空。

##### `IOManager.Config(x, y, z, channelId, mode, dimension)`
使用模式字符串重新设置已有 IO 方块的通道 ID 和模式。
*   **x, y, z**　方块的整数坐标。
*   **channelId**　新的通道 ID，使用整数。
*   **mode**　模式字符串。
    *   `"in"`, `"input"`　输入模式，由 C# 控制 MC 红石。
    *   `"out"`, `"output"`　输出模式，由 MC 红石触发 C# 事件。
*   **dimension**　可选的维度或玩家 ID 字符串，默认为空。

---

### `Vec3` 类

表示三维向量或坐标。
*   **属性**　`X`、`Y`、`Z`（`double`）。
*   **方法**
    *   `Length()`　返回向量长度。
*   **运算符**　`+`、`-`、`*`（标量乘法）。

---

### `PlayerPos` 类

**继承自 Vec3。** 表示玩家的位置与朝向。
*   **属性**　`X`、`Y`、`Z`（`double`），`Yaw`、`Pitch`（`float`）。
*   **方法**
    *   `Forward(distance)`　返回玩家视线前方 `distance` 格处的 `Vec3` 坐标，默认距离为 1.0 格。

---

### `ScreenLocation` 类

表示屏幕或音源的位置，包含维度信息。
*   **属性**　`X`、`Y`、`Z`（`double`），`Dimension`（`string`）。

---

### `BlockHit` 类

表示一次方块点击事件。
*   **属性**
    *   `Pos`　方块位置（`Vec3`）。
    *   `Face`　点击的方块面编号（整数）。
    *   `EntityId`　发起点击的玩家实体 ID（整数）。
    *   `Action`　动作码（整数）。1 为左键，2 为右键，101 至 105 为宏按键。
    *   `Type`　动作类型字符串，如 `"LEFT_CLICK"`、`"RIGHT_CLICK"` 或 `"KEY_MACRO_1"` 至 `"KEY_MACRO_5"`。

---

### `ChatPost` 类

表示一条聊天消息。
*   **属性**
    *   `Name`　玩家名字符串。
    *   `Message`　消息内容字符串。

---

### `PlayerInfo` 类

表示玩家的基本信息。
*   **属性**
    *   `Name`　玩家名字符串。
    *   `Id`　实体的整数 ID。

---

### `PlayerDetails` 类

表示玩家的详细信息。
*   **属性**
    *   `Name`　玩家名字符串。
    *   `Id`　实体的整数 ID。
    *   `Mode`　游戏模式（字符串）
    *   `Health`　当前生命值（`float`）
    *   `MaxHealth`　生命值上限（`float`）
    *   `Food`　饥饿值（整数）
    *   `HeldItem`　手持物品 ID（字符串）
    *   `HeldCount`　手持物品数量（整数）

---

### `InventoryItem` 类

表示物品栏中的一项物品。
*   **属性**
    *   `Slot`　槽位编号（整数，0 至 40）。
    *   `Id`　物品 ID 字符串。
    *   `Count`　堆叠数量（整数）。

---

### `EntityInfo` 类

表示实体的信息。
*   **属性**
    *   `Id`　实体的整数 ID。
    *   `Type`　实体类型字符串，例如 `"minecraft:zombie"`。
    *   `Pos`　位置（`Vec3`）。

---

## 示例 · 简单的游戏循环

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
                // 检查方块点击事件
                var hits = mc.PollBlockHits();
                foreach (var hit in hits)
                {
                    if (hit.Type == "RIGHT_CLICK")
                    {
                        // 在玩家点击的位置放置钻石块
                        mc.SetBlock((int)hit.Pos.X, (int)hit.Pos.Y, (int)hit.Pos.Z, "diamond_block");
                        mc.SpawnParticle(hit.Pos.X, hit.Pos.Y + 1, hit.Pos.Z, "happy_villager", 20);
                    }
                }

                // 检查聊天命令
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

                Thread.Sleep(50);  // 每秒检查 20 次
            }
        }
    }
}
```

---

## 运行要求

- **.NET Standard 2.0+** / **.NET 6.0+** / **.NET 8.0+**
- 在 Minecraft 服务器上安装 **MCAPIBridge 模组**
- 支持的 Minecraft 版本见 [Modrinth](https://modrinth.com/mod/mcapibridge)

---

## 链接

- **模组下载**　[Modrinth](https://modrinth.com/mod/mcapibridge)
- **GitHub**: [MCAPIBridge](https://github.com/TaotianZhufang/MCAPIBridge)
- **Python 库**　[Python 说明文档](https://github.com/TaotianZhufang/MCAPIBridge/blob/main/Bridges/Python/README_zh_CN.MD)

---

## 许可证

MIT 许可证
