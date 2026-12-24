# MCAPIBridge

#### English | [简体中文](README_zh_CN.MD) | [繁體中文（香港）](README_zh_HK.MD) | [繁體中文（台灣）](README_zh_TW.MD) | [日本語](README_ja_JP.MD) | [한국어](README_ko_KR.MD)

**MCAPIBridge** is a powerful Fabric and Forge mod for Minecraft that establishes a real-time TCP socket connection between the game and external scripts (Python, etc.). It exposes a comprehensive API allowing programmatic control over the world, entities, and player states, acting as a programmable interface for Minecraft.

*Inspired by the classic **[Minecraft Pi Protocol (MCPI)](https://github.com/martinohanlon/mcpi)** and the **[RaspberryJuice](https://github.com/zhuowei/RaspberryJuice)** plugin.*

---

## ⚡ Core Capabilities

### 🔌 Socket Server
*   **Port 4711**: Opens a TCP server listening for text-based commands.
*   **Protocol**: Robust line-based protocol compatible with any programming language. Screens also support binary image frames.
*   **Multi-Client**: Supports multiple concurrent script connections via multithreading.

### 🌍 World & Dimension Control
*   **Block Manipulation**: Place or query any block (supports modded blocks) instantly.
*   **Dimension Support**: Commands can target specific dimensions (Overworld, Nether, The End) automatically.
*   **Sign Editing**: Modify text on sign blocks dynamically.
*   **Server Commands**: Execute any vanilla server command (e.g., `/time`, `/weather`) with OP privileges.

### 🧟 Entity & Physics Engine
*   **Advanced Spawning**: Summon entities with precise coordinates and **rotation (Yaw/Pitch)**.
*   **Physics Control**:
    *   **Velocity**: Apply force vectors to entities to launch them (creating projectiles).
    *   **Gravity**: Toggle gravity on/off for specific entities (e.g., creating laser-straight arrows).
*   **Entity Radar**: Scan and retrieve a list of all entities within a specified radius.
*   **Particle System**: Generate visual effects with custom count, speed, and diffusion volume.
*   **Forced Look**: Control where a player or entity is looking with lookAt, perfect for cinematics or horror mechanics.

### 👤 Player Management
*   **Stats Control**: Read and modify **Health** (can break vanilla limits), **Food Level**, and **Game Mode**.
*   **Abilities**: Toggle **Flight** (even in Survival mode), **God Mode** (Invulnerability), and adjust **Movement Speeds** (Walk/Fly).
*   **Inventory API**:
    *   **Read**: Retrieve full inventory contents (Main, Armor, Offhand).
    *   **Write**: Give items or Clear specific items/slots.
*   **Detailed Info**: Access real-time data including exact position, rotation, and held items.
*   **Teleportation**: Teleport players or entities across coordinates and dimensions.

### 🖱️ Input & Events System
*   **Dual-Sided Architecture**: Includes both Client and Server logic for precise input detection.
*   **Raycasting Interactions**:
    *   **Right Click**: Detects interaction up to **500 blocks** away (Server-side raycasting).
    *   **Left Click**: Detects interactions and attacks.
*   **Chat Listener**: Streams in-game chat messages to the external script in real-time.
*   **Macro Keys**: Registers **5 Custom Macro Keys** in the game's controls menu. Scripts can listen for these specific key presses to trigger custom logic.

### 🔊 Custom Audio System
*   **Tone Generation**: Generate sine wave tones with custom frequency, duration, and sample rate.
*   **WAV File Playback**: Load and play custom WAV audio files (8/16-bit PCM, Mono/Stereo).
*   **3D Spatial Audio**: Play sounds at specific world coordinates with realistic **distance attenuation**.
*   **Dynamic Controls**: Real-time **volume adjustment**, **loop playback**, **pause/stop**, and **position updates** for moving sound sources.
*   **Multi-Source Mixing**: Play multiple audio sources simultaneously (e.g., chords, ambient layers).
*   **Audio Cloning**: Efficiently clone loaded audio data for low-latency multi-speaker setups.

### 🖥️ Custom Screen System
*   **Dynamic Web Screen**: A new custom block `mcapibridge:screen` that can display real-time images or video streams controlled by scripts.
*   **Seamless Tiling**: Automatically merges adjacent screen blocks facing the same way in a rectangle into a single large display, perfect for video walls or billboards.
*   **High Performance**: The client renders JPG or PNG frames as textures. Send the image bytes directly, with automatic Base64 fallback on older versions. JPG is recommended for video.
*   **Interactive Configuration**: Right-click screen blocks to easily configure IDs and layout without commands.
*   **Crafting Recipe**:
    ```
    G G G   (Glass Pane)
    R D R   (Redstone, Glowstone Dust, Redstone)
    I I I   (Iron Ingot)
    ```

### ⚡ Physical IO System
*   **IO Port Block**: A specialized block `mcapibridge:io` that bridges Minecraft Redstone with external hardware/scripts.
*   **Input Mode**: Scripts sends signals -> Block emits Redstone power (0-15).
*   **Output Mode**: Block detects Redstone power -> Sends events to scripts. Scripts can poll IO events separately.
*   **Real-time Interaction**: Perfect for controlling smart home devices from Minecraft or visualizing sensor data in-game.
*   **Crafting Recipe**:
    ```
    I R I   (Iron Ingot, Redstone, Iron Ingot)
    S S S   (Cobblestone in 1.14–1.15, stone tool materials from 1.16)
    ```

### 📦 Deep Data Access (NBT)
*   **NBT Modification**: Directly write raw NBT data to **Entities** and **Block Entities**.
*   **Advanced Customization**: Create giants, freeze mobs (`NoAI`), make entities glow, or fill chests with custom loot using JSON-like NBT strings.

---

## Install
#### [Modrinth](https://modrinth.com/mod/mcapibridge)

Choose the JAR for your Minecraft version and loader. Install it in the `mods` folder. Use the same build on the server and client. Fabric builds from 1.17 onward also need Fabric API.

## ⚠️ Security Warning

This mod opens **Port 4711** and grants **Full Administrative (OP) Permissions** to any program that connects to it.

*   **Do not** install this on a public server without a firewall.
*   It is designed for single-player, LAN, or private server use only.

## Bridges
#### [Python Library](Bridges/Python/README.MD)

#### [Python Examples](Bridges/Example/Python)

#### [C# Library](Bridges/CSharp/README.MD)

#### [C# Examples](Bridges/Example/CSharp/README.MD)

#### [Dart Library](Bridges/Dart/README.md)

#### [Dart Examples](Bridges/Example/Dart/README.MD)

*More languages will be supported in the future.*

---

## 📋 Update Log

#### Beta-1.0.2
*   **Version Support**　Added Fabric and Forge builds from Minecraft 1.14 to 26.4.1. The first Forge build targets 1.14.2.
*   **Screen System**　Added binary frames with automatic Base64 fallback. Python example 28 uses FFmpeg and FFprobe for video playback.
*   **IO System**　Added independent IO polling so scripts can read redstone changes without consuming clicks.

#### 2/24/2026
*   Add Dart support

#### 2/13/2026
*   Add 1.21.4, 1.20.4, 1.20.1 support.
*   Fix audio bugs. Now you can use audio.play to resume audio which pauses.

#### 2/11/2026
*   **C#**: Added C# support.
*   **1.21.1**: Added 1.21.1 support.

#### 2/10/2026 Alpha-0.5.1
*   **IO Block Update**: Added `mc.io.config` method for dynamic reconfiguration of IO blocks via scripts.

#### 2/9/2026 Alpha-0.5.0
*   **Physical IO System**: Added `mcapibridge:io` block for bridging Redstone with external IO.
    *   **Input Mode**: Control in-game Redstone power from scripts.
    *   **Output Mode**: Monitor in-game Redstone power changes in scripts.
    *   **Interactive Config**: Right-click to open a GUI for setting Channel ID and Mode.
    *   **Visual Feedback**: Block texture changes based on mode (Input/Output).

#### 2/8/2026 Alpha-0.4.1
*   **Audio & Video Dimension Support**: Implemented dimension-aware playback. Screens and 3D audio now correctly isolate between Overworld, Nether, and End.
*   **Hot-Join & Resume Playback**: Added state persistence and offset synchronization. New players joining the server will automatically receive audio data and resume playback in perfect sync with the video.
*   **Sync Adjustment**: Added a slider in the audio settings to manually adjust audio latency compensation (+/- 5.00s).

#### 2/6/2026 Alpha-0.4.0
*   **Custom Screen System**: Introduced `mcapibridge:screen` block for displaying real-time images and video streams.
    *   **Video Wall**: Supports seamless multi-block screen assembly with automatic layout detection.
    *   **High-Res Streaming**: Capable of streaming 1080p/720p content at 30 FPS via JPG/PNG compression.
    *   **Easy Config**: Right-click to open a GUI for setting Screen IDs.
*   **Audio Optimization**: Added `audio.clone` command to efficiently replicate audio sources for multi-speaker setups (e.g., surround sound cinemas) without re-uploading data.
*   **Bugs fixed**:
    *   Fix audio on play3d witch can't set volume to 0 automatically.
    *   Fix socket can still keep connected with bridges sometimes.

#### 2/4/2026 Alpha-0.3.1
*   **Audio Settings Integration**: Added native "MCAPIBridge Audio" volume slider in Minecraft's Sound Options menu.

#### 2/4/2026 Alpha-0.3.0
*   **Custom Audio System**: Added full audio playback capabilities via OpenAL.
    *   **Tone Generation**: Create sine wave tones with configurable frequency and duration.
    *   **WAV Support**: Load and play custom `.wav` files (auto-converts stereo to mono).
    *   **3D Spatial Audio**: Play audio at world coordinates with realistic distance attenuation and rolloff control.
    *   **Dynamic Position**: Update sound source positions in real-time for surround effects.
    *   **Playback Controls**: Volume adjustment, loop toggle, pause, stop, and unload functions.
    *   **Multi-Source**: Play multiple audio sources simultaneously for chords and layered audio.

#### 2/1/2026 Alpha-0.2.2
*   **Deep Data Control**: Added **NBT modification** support for entities and blocks, allowing advanced customization like giant mobs or custom loot.
*   **Camera Control**: Implemented `lookAt` API to force players or entities to look at specific coordinates.

#### 1/31/2026 Alpha-0.2.1
*   **Bug Fixed**: Single hit or chat event can now be handled by multiple connected scripts.

#### 1/31/2026 Alpha-0.2.0
*   **Client-Side Input**: Now detects Left/Right clicks even when aiming at the air (using client packets).
*   **Macro Keys**: Added 5 customizable keys in the game settings that scripts can listen to for triggering custom actions.

---

## 🗺️ Roadmap

*   **More Language Bridges**: Arduino for ESP32, Micropython for ESP32 libraries.
