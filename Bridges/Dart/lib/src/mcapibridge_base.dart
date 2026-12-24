import 'dart:io';
import 'dart:convert';
import 'dart:async';
import 'dart:math';
import 'dart:typed_data';
import 'dart:collection';

// ========== Data Classes ==========

/// Represents a 3D vector or coordinate.
class Vec3 {
  /// X coordinate.
  final double x;

  /// Y coordinate.
  final double y;

  /// Z coordinate.
  final double z;

  /// Creates a new [Vec3] with the given coordinates.
  const Vec3(this.x, this.y, this.z);

  /// Adds two vectors.
  Vec3 operator +(Vec3 o) => Vec3(x + o.x, y + o.y, z + o.z);

  /// Subtracts two vectors.
  Vec3 operator -(Vec3 o) => Vec3(x - o.x, y - o.y, z - o.z);

  /// Multiplies vector by a scalar.
  Vec3 operator *(double s) => Vec3(x * s, y * s, z * s);

  /// Calculates dot product with another vector.
  double dot(Vec3 o) => x * o.x + y * o.y + z * o.z;

  /// Returns the length (magnitude) of the vector.
  double length() => sqrt(x * x + y * y + z * z);

  /// Returns the distance to another vector.
  double distanceTo(Vec3 o) => (this - o).length();

  /// Returns a normalized (unit length) version of this vector.
  Vec3 normalized() {
    final l = length();
    if (l == 0) return Vec3(0, 0, 0);
    return Vec3(x / l, y / l, z / l);
  }

  /// Converts to a Map representation.
  Map<String, double> toMap() => {'x': x, 'y': y, 'z': z};

  @override
  String toString() =>
      'Vec3(${x.toStringAsFixed(2)}, ${y.toStringAsFixed(2)}, ${z.toStringAsFixed(2)})';

  @override
  bool operator ==(Object other) =>
      other is Vec3 && x == other.x && y == other.y && z == other.z;

  @override
  int get hashCode => Object.hash(x, y, z);
}

/// Represents player position with rotation angles.
///
/// Extends [Vec3] with [yaw] (horizontal rotation) and [pitch] (vertical rotation).
class PlayerPos extends Vec3 {
  /// Horizontal rotation in degrees.
  final double yaw;

  /// Vertical rotation in degrees.
  final double pitch;

  /// Creates a new [PlayerPos].
  const PlayerPos(super.x, super.y, super.z, this.yaw, this.pitch);

  /// Returns the normalized direction vector based on yaw and pitch.
  Vec3 get direction {
    final yawRad = yaw * pi / 180;
    final pitchRad = pitch * pi / 180;
    return Vec3(
      -sin(yawRad) * cos(pitchRad),
      -sin(pitchRad),
      cos(yawRad) * cos(pitchRad),
    );
  }

  /// Returns a position [distance] blocks ahead of the player's view.
  Vec3 forward(double distance) {
    final dir = direction;
    return Vec3(
        x + dir.x * distance, y + dir.y * distance, z + dir.z * distance);
  }

  @override
  String toString() =>
      'PlayerPos(x=${x.toStringAsFixed(1)}, y=${y.toStringAsFixed(1)}, '
      'z=${z.toStringAsFixed(1)}, yaw=${yaw.toStringAsFixed(1)}, '
      'pitch=${pitch.toStringAsFixed(1)})';
}

/// Represents a block hit event from player interaction.
class BlockHit {
  /// The position of the block that was hit.
  final Vec3 pos;

  /// The face of the block that was hit (0-5).
  final int face;

  /// The entity ID of the player who hit the block.
  final int entityId;

  /// The raw action code (1=left, 2=right, 101-105=key macros).
  final int action;

  /// The action type as a string ('LEFT_CLICK', 'RIGHT_CLICK', 'KEY_MACRO_N').
  final String type;

  /// Creates a new [BlockHit] event.
  BlockHit(int x, int y, int z, this.face, this.entityId, this.action)
      : pos = Vec3(x.toDouble(), y.toDouble(), z.toDouble()),
        type = _actionToType(action);

  static String _actionToType(int action) {
    switch (action) {
      case 1:
        return 'LEFT_CLICK';
      case 2:
        return 'RIGHT_CLICK';
      default:
        if (action > 100) return 'KEY_MACRO_${action - 100}';
        return 'UNKNOWN';
    }
  }

  @override
  String toString() =>
      'BlockHit(${pos.x.toInt()},${pos.y.toInt()},${pos.z.toInt()} '
      '$type player=$entityId)';
}

/// Represents a chat message posted by a player.
class ChatPost {
  /// The name of the player who sent the message.
  final String name;

  /// The message content.
  final String message;

  /// Creates a new [ChatPost].
  const ChatPost(this.name, this.message);

  @override
  String toString() => '[$name]: $message';
}

/// Represents the location of a screen block with dimension info.
class ScreenLocation {
  /// X coordinate.
  final double x;

  /// Y coordinate.
  final double y;

  /// Z coordinate.
  final double z;

  /// The dimension ID (e.g., 'minecraft:overworld').
  final String dimension;

  /// Creates a new [ScreenLocation].
  const ScreenLocation(this.x, this.y, this.z,
      [this.dimension = 'minecraft:overworld']);

  @override
  String toString() => 'Loc(${x.toStringAsFixed(1)}, ${y.toStringAsFixed(1)}, '
      '${z.toStringAsFixed(1)}, $dimension)';
}

// ========== Connection Exception ==========

/// Exception thrown when connection to Minecraft server fails.
class MCConnectionException implements Exception {
  /// The error message.
  final String message;

  /// Creates a new [MCConnectionException].
  MCConnectionException(this.message);

  @override
  String toString() => 'MCConnectionException: $message';
}

// ========== IO Manager ==========

/// Manages IO block (redstone signal) operations.
///
/// Access via [Minecraft.io].
class IOManager {
  final Minecraft _mc;
  IOManager._(this._mc);

  /// Powers Input blocks on this channel (script to game).
  ///
  /// [channelId] is the IO channel ID.
  /// [value] can be a [bool] (true=15, false=0) or [int] (0-15).
  Future<void> write(int channelId, dynamic value) async {
    int power;
    if (value is bool) {
      power = value ? 15 : 0;
    } else if (value is int) {
      power = value.clamp(0, 15);
    } else {
      power = 0;
    }
    _mc._send('io.write($channelId,$power)');
  }

  /// Reads the strongest signal from loaded Output blocks (game to script).
  ///
  /// Returns a value between 0-15.
  Future<int> read(int channelId) async {
    return int.tryParse(await _mc._sendAndRecv('io.read($channelId)')) ?? 0;
  }

  /// Channel changes since the last IO poll. Requires Beta-1.0.2 or later.
  Future<List<({int channelId, int power})>> pollUpdates() async {
    final response = await _mc._sendAndRecv('events.io.updates()');
    final result = <({int channelId, int power})>[];
    for (final row in response.split('|')) {
      final parts = row.split(',');
      if (parts.length != 3 || parts.first != 'io.update') continue;
      final id = int.tryParse(parts[1]);
      final value = int.tryParse(parts[2]);
      if (id != null && value != null) {
        result.add((channelId: id, power: value));
      }
    }
    return result;
  }

  /// Checks if the signal on a channel is high (above threshold).
  ///
  /// Default [threshold] is 7.
  Future<bool> isHigh(int channelId, {int threshold = 7}) async {
    return (await read(channelId)) > threshold;
  }

  /// Checks if the signal on a channel is low (at or below threshold).
  ///
  /// Default [threshold] is 7.
  Future<bool> isLow(int channelId, {int threshold = 7}) async {
    return (await read(channelId)) <= threshold;
  }

  /// Configures an IO block at the specified position.
  ///
  /// [mode] can be:
  /// - [bool]: true = output, false = input
  /// - [String]: 'out'/'output' = output, 'in'/'input' = input
  Future<void> config(int x, int y, int z, int channelId, dynamic mode,
      [String dimension = '']) async {
    String modeBool;
    if (mode is bool) {
      modeBool = mode ? 'true' : 'false';
    } else if (mode is String) {
      final lower = mode.toLowerCase();
      modeBool = (lower == 'out' || lower == 'output') ? 'true' : 'false';
    } else {
      modeBool = 'false';
    }
    _mc._send('io.config($x,$y,$z,$channelId,$modeBool,$dimension)');
  }
}

// ========== Audio Manager ==========

/// Manages audio playback for players.
///
/// Access via [Minecraft.audio].
class AudioManager {
  final Minecraft _mc;
  AudioManager._(this._mc);

  /// Loads a WAV file and sends it to the target player(s).
  ///
  /// Automatically converts stereo to mono and 8-bit to 16-bit.
  Future<void> loadWav(String target, String audioId, String filepath) async {
    final file = File(filepath);
    if (!await file.exists()) {
      throw FileSystemException('WAV file not found', filepath);
    }

    final reader = await file.open();
    try {
      final header = await reader.read(12);
      String tag(Uint8List data, int start) =>
          ascii.decode(data.sublist(start, start + 4));
      if (header.length != 12 ||
          tag(header, 0) != 'RIFF' ||
          tag(header, 8) != 'WAVE') {
        throw const FormatException('Expected RIFF/WAVE');
      }
      final end = 8 + ByteData.sublistView(header).getUint32(4, Endian.little);
      if (end > await reader.length()) {
        throw const FormatException('Truncated WAV');
      }
      int channels = 0, rate = 0, width = 0;
      while (await reader.position() + 8 <= end) {
        final chunk = await reader.read(8);
        if (chunk.length != 8) {
          throw const FormatException('Missing chunk header');
        }
        final size = ByteData.sublistView(chunk).getUint32(4, Endian.little);
        final next = await reader.position() + size;
        if (next > end) throw const FormatException('Truncated WAV chunk');
        switch (tag(chunk, 0)) {
          case 'fmt ':
            if (size < 16) throw const FormatException('Invalid format chunk');
            final fmt = ByteData.sublistView(await reader.read(16));
            channels = fmt.getUint16(2, Endian.little);
            rate = fmt.getUint32(4, Endian.little);
            final bits = fmt.getUint16(14, Endian.little);
            width = bits ~/ 8;
            if (fmt.getUint16(0, Endian.little) != 1 ||
                rate < 1 ||
                rate > 384000 ||
                (channels != 1 && channels != 2) ||
                (bits != 8 && bits != 16) ||
                fmt.getUint16(12, Endian.little) != channels * width) {
              throw const FormatException(
                  'Expected 8/16-bit mono or stereo PCM');
            }
          case 'data':
            final align = width * channels;
            if (align == 0 ||
                size == 0 ||
                size % align != 0 ||
                size ~/ align > _maxPcm ~/ 2) {
              throw const FormatException(
                  'Invalid audio size or missing format');
            }
            final pcm = ByteData(size ~/ align * 2);
            int output = 0;
            for (int left = size; left > 0;) {
              final length = min(left, 65536);
              final block = await reader.read(length);
              if (block.length != length) {
                throw const FormatException('Truncated audio');
              }
              final data = ByteData.sublistView(block);
              int sample(int offset) => width == 1
                  ? (block[offset] - 128) * 256
                  : data.getInt16(offset, Endian.little);
              for (int i = 0; i < length; i += align) {
                int value = sample(i);
                if (channels == 2) value = (value + sample(i + width)) >> 1;
                pcm.setInt16(output, value, Endian.little);
                output += 2;
              }
              left -= length;
            }
            await _uploadPcm(target, audioId, rate, pcm.buffer.asUint8List());
            return;
        }
        await reader.setPosition(next + (size & 1));
      }
      throw const FormatException('Missing PCM data');
    } finally {
      await reader.close();
    }
  }

  static const _maxPcm = 128 * 1024 * 1024;

  /// Loads raw PCM data (16-bit signed mono).
  ///
  /// [sampleRate] defaults to 44100.
  Future<void> loadRaw(String target, String audioId, Uint8List pcmData,
      {int sampleRate = 44100}) async {
    await _uploadPcm(target, audioId, sampleRate, pcmData);
  }

  /// Generates and loads a sine wave tone.
  ///
  /// [frequency] in Hz (default 440).
  /// [duration] in seconds (default 1.0).
  /// [volume] from 0.0 to 1.0 (default 1.0).
  Future<void> generateTone(
    String target,
    String audioId, {
    double frequency = 440,
    double duration = 1.0,
    int sampleRate = 44100,
    double volume = 1.0,
  }) async {
    final numSamples = (sampleRate * duration).toInt();
    if (numSamples <= 0 ||
        numSamples > _maxPcm ~/ 2 ||
        sampleRate < 1 ||
        sampleRate > 384000 ||
        !frequency.isFinite) {
      throw ArgumentError('Invalid tone size, rate or frequency');
    }
    final samples = ByteData(numSamples * 2);
    final amplitude = (32767 * volume.clamp(0.0, 1.0)).toInt();

    for (int i = 0; i < numSamples; i++) {
      final t = i / sampleRate;
      samples.setInt16(2 * i, (amplitude * sin(2 * pi * frequency * t)).toInt(),
          Endian.little);
    }

    await loadRaw(target, audioId, Uint8List.view(samples.buffer),
        sampleRate: sampleRate);
  }

  Future<void> _uploadPcm(
      String target, String audioId, int sampleRate, Uint8List frames) async {
    if (sampleRate < 1 ||
        sampleRate > 384000 ||
        frames.isEmpty ||
        frames.length.isOdd ||
        frames.length > _maxPcm ||
        audioId.isEmpty ||
        audioId.length > 256 ||
        audioId.contains(',')) {
      throw ArgumentError('Invalid audio ID, PCM length or sample rate');
    }
    const size = 30000;
    final socket = _mc._socket;
    for (int i = 0; i < frames.length; i += size) {
      if (socket == null || !identical(socket, _mc._socket)) {
        throw MCConnectionException('Audio upload interrupted');
      }
      final chunk = base64Encode(
          Uint8List.sublistView(frames, i, min(frames.length, i + size)));
      final method = i == 0 ? 'load' : 'stream';
      _mc._send('audio.$method($target,$audioId,$sampleRate,$chunk)');
      await socket.flush();
    }
    if (!identical(socket, _mc._socket)) {
      throw MCConnectionException('Audio upload interrupted');
    }
    _mc._send('audio.finishLoad($target,$audioId)');
  }

  /// Plays audio in 2D (non-positional).
  ///
  /// [volume] from 0.0 to 1.0.
  /// [loop] whether to loop the audio.
  void play(String target, String audioId,
      {double volume = 1.0, bool loop = false}) {
    _mc._send(
        'audio.play($target,$audioId,$volume,${loop ? "true" : "false"})');
  }

  /// Plays audio with 3D spatial positioning.
  ///
  /// [rolloff] controls volume falloff with distance.
  /// [offset] is the starting position in seconds.
  void play3d(
    String target,
    String audioId,
    double x,
    double y,
    double z, {
    double volume = 1.0,
    double rolloff = 1.0,
    bool loop = false,
    String dimension = '',
    double offset = 0.0,
  }) {
    _mc._send('audio.play3d($target,$audioId,$x,$y,$z,$volume,$rolloff,'
        '${loop ? "true" : "false"},$dimension,$offset)');
  }

  /// Pauses audio playback.
  void pause(String target, String audioId) =>
      _mc._send('audio.pause($target,$audioId)');

  /// Stops audio playback.
  void stop(String target, String audioId) =>
      _mc._send('audio.stop($target,$audioId)');

  /// Unloads audio from memory.
  void unload(String target, String audioId) =>
      _mc._send('audio.unload($target,$audioId)');

  /// Sets the volume of playing audio.
  void setVolume(String target, String audioId, double volume) =>
      _mc._send('audio.volume($target,$audioId,$volume)');

  /// Updates the 3D position of playing audio.
  void setPosition(
          String target, String audioId, double x, double y, double z) =>
      _mc._send('audio.position($target,$audioId,$x,$y,$z)');

  /// Clones an audio instance for simultaneous playback.
  void clone(String target, String sourceId, String newId) =>
      _mc._send('audio.clone($target,$sourceId,$newId)');

  /// Resets all audio for all players.
  void reset() => _mc._send('audio.reset(@a)');

  /// Plays audio at a world position, heard by players within radius.
  ///
  /// [radius] is the hearing distance (default 32).
  /// [volume] from 0.0 to 1.0 (default 1.0).
  void playAt(String audioId, double x, double y, double z,
      {double radius = 32, double volume = 1.0}) {
    _mc._send('audio.playAt($audioId,$x,$y,$z,$radius,$volume)');
  }

  /// Plays audio associated with a screen.
  void playOnScreen(String audioId, int screenId,
      {double volume = 1.0, bool loop = false}) {
    _mc._send('audio.playScreen(@a,$audioId,$screenId,$volume,'
        '${loop ? "true" : "false"})');
  }

  /// Synchronizes audio playback progress.
  ///
  /// [progress] is the position in seconds.
  void syncProgress(String audioId, double progress) =>
      _mc._send('audio.syncProgress(@a,$audioId,$progress)');
}

// ========== Main Minecraft Class ==========

// A feature probe has one response on old bridges and two on new ones.
// Keep it in the FIFO so an overlapping query cannot consume the barrier.
class _Response {
  final bool probe;
  String? capabilities;
  final Completer<String> value = Completer<String>();
  _Response(this.probe);
}

/// Main class for communicating with the MCAPIBridge Minecraft mod.
///
/// Example:
/// ```dart
/// final mc = await Minecraft.connect(host: 'localhost', port: 4711);
/// mc.postToChat('Hello from Dart!');
/// await mc.disconnect();
/// ```
class Minecraft {
  /// The server host address.
  final String host;

  /// The server port.
  final int port;

  Socket? _socket;
  StreamSubscription? _subscription;

  /// Whether the client is currently connected.
  bool connected = false;

  final Queue<_Response> _responseQueue = Queue();
  Future<bool>? _frameSupport;

  /// Audio manager for playing sounds.
  late final AudioManager audio;

  /// IO manager for redstone signal control.
  late final IOManager io;

  Minecraft._internal(this.host, this.port) {
    audio = AudioManager._(this);
    io = IOManager._(this);
  }

  /// Connects to a Minecraft server running the MCAPIBridge mod.
  ///
  /// [host] defaults to 'localhost'.
  /// [port] defaults to 4711.
  /// [timeout] defaults to 5 seconds.
  ///
  /// Throws [MCConnectionException] if connection fails.
  static Future<Minecraft> connect({
    String host = 'localhost',
    int port = 4711,
    Duration timeout = const Duration(seconds: 5),
  }) async {
    final mc = Minecraft._internal(host, port);
    await mc._connectAsync(timeout);
    return mc;
  }

  Future<void> _connectAsync(Duration timeout) async {
    try {
      _socket = await Socket.connect(host, port, timeout: timeout);
      _socket!.setOption(SocketOption.tcpNoDelay, true);
      connected = true;
      _setupListener();
    } catch (error) {
      await disconnect();
      if (error is MCConnectionException) rethrow;
      throw MCConnectionException('Cannot connect to $host:$port');
    }
  }

  /// Reconnects to the server.
  Future<void> reconnect(
      {Duration timeout = const Duration(seconds: 5)}) async {
    await disconnect();
    await _connectAsync(timeout);
  }

  void _setupListener() {
    final stream = _socket!;
    final bytes = BytesBuilder(copy: true);
    _subscription = stream.listen((block) {
      if (!identical(stream, _socket)) return;
      try {
        int start = 0;
        while (start < block.length) {
          final newline = block.indexOf(10, start);
          final end = newline < 0 ? block.length : newline;
          if (bytes.length + end - start > 8 * 1024 * 1024) {
            throw const FormatException('Bridge response too long');
          }
          bytes.add(Uint8List.sublistView(block, start, end));
          if (newline < 0) break;
          final decoded = utf8.decode(bytes.takeBytes());
          final line = decoded.endsWith('\r')
              ? decoded.substring(0, decoded.length - 1)
              : decoded;
          if (_responseQueue.isNotEmpty) {
            final response = _responseQueue.first;
            if (response.probe &&
                response.capabilities == null &&
                line.startsWith('MCAPIBridge/')) {
              response.capabilities = line;
            } else {
              _responseQueue.removeFirst();
              response.value.complete(response.capabilities ?? line);
            }
          }
          start = newline + 1;
        }
      } on FormatException {
        _abort(stream, 'Invalid bridge response');
      }
    }, onError: (Object error) {
      _abort(stream, 'Socket error');
    }, onDone: () {
      _abort(stream, 'Connection closed');
    });
  }

  void _abort(Socket socket, String reason) {
    if (!identical(socket, _socket)) return;
    connected = false;
    _socket = null;
    _frameSupport = null;
    socket.destroy();
    _failAllPending(reason);
  }

  void _failAllPending(String reason) {
    while (_responseQueue.isNotEmpty) {
      final c = _responseQueue.removeFirst().value;
      if (!c.isCompleted) {
        c.completeError(MCConnectionException(reason));
      }
    }
  }

  void _ensureConnected() {
    if (!connected || _socket == null) {
      throw MCConnectionException('Not connected to server');
    }
  }

  void _send(String cmd) {
    if (cmd.contains('\r') || cmd.contains('\n')) {
      throw ArgumentError('Expected a single bridge command');
    }
    _ensureConnected();
    final socket = _socket!;
    try {
      socket.add(utf8.encode('$cmd\n'));
    } catch (_) {
      _abort(socket, 'Send failed');
      throw MCConnectionException('Send failed');
    }
  }

  Future<String> _sendAndRecv(String cmd,
      {Duration timeout = const Duration(seconds: 5),
      bool probe = false}) async {
    _send(cmd);
    if (probe) _send('world.getPlayers()');
    final socket = _socket!;
    final pending = _Response(probe);
    _responseQueue.addLast(pending);
    try {
      return await pending.value.future.timeout(timeout);
    } on TimeoutException {
      // A late reply cannot be associated with another request.
      _abort(socket, 'Bridge reply timed out');
      throw MCConnectionException('Bridge reply timed out');
    }
  }

  // ========== Chat ==========

  /// Sends a message to the chat.
  ///
  /// Supports Minecraft color codes with `§`.
  void postToChat(String msg) => _send('chat.post($msg)');

  /// Runs a server command.
  ///
  /// The leading `/` is optional and will be removed if present.
  void runCommand(String cmd) {
    if (cmd.startsWith('/')) cmd = cmd.substring(1);
    _send('server.runCommand($cmd)');
  }

  // ========== World ==========

  /// Sets a block at the specified position.
  ///
  /// [blockId] can be without 'minecraft:' prefix (e.g., 'stone').
  void setBlock(int x, int y, int z, String blockId, [String? dimension]) {
    final dimPart = dimension != null ? ',$dimension' : '';
    _send('world.setBlock($x,$y,$z,$blockId$dimPart)');
  }

  /// Gets the block ID at the specified position.
  ///
  /// Returns a string like 'minecraft:stone'.
  Future<String> getBlock(int x, int y, int z, [String? dimension]) async {
    final dimPart = dimension != null ? ',$dimension' : '';
    return _sendAndRecv('world.getBlock($x,$y,$z$dimPart)');
  }

  /// Spawns an entity at the specified position.
  ///
  /// Returns the entity ID, or -1 if failed.
  Future<int> spawnEntity(
    double x,
    double y,
    double z,
    String entityId, {
    double yaw = 0,
    double pitch = 0,
    String? dimension,
  }) async {
    final dimPart = dimension != null ? ',$dimension' : '';
    final resp = await _sendAndRecv(
        'world.spawnEntity($x,$y,$z,$entityId,$yaw,$pitch$dimPart)');
    return int.tryParse(resp) ?? -1;
  }

  /// Spawns particles at the specified position.
  ///
  /// [count] is the number of particles.
  /// [dx], [dy], [dz] are the diffusion ranges.
  /// [speed] is the particle speed.
  void spawnParticle(
    double x,
    double y,
    double z,
    String particleId, {
    int count = 10,
    double dx = 0,
    double dy = 0,
    double dz = 0,
    double speed = 0,
    String? dimension,
  }) {
    var cmd = '$x,$y,$z,$particleId,$count,$dx,$dy,$dz,$speed';
    if (dimension != null) cmd += ',$dimension';
    _send('world.spawnParticle($cmd)');
  }

  /// Gets entities within a radius of a position.
  ///
  /// Returns a list of maps with 'id', 'type', and 'pos' ([Vec3]).
  Future<List<Map<String, dynamic>>> getEntities(
      double x, double y, double z, double radius,
      [String? dimension]) async {
    final dimPart = dimension != null ? ',$dimension' : '';
    final data =
        await _sendAndRecv('world.getEntities($x,$y,$z,$radius$dimPart)');
    if (data.isEmpty) return [];

    return data
        .split('|')
        .map((item) {
          final p = item.split(',');
          if (p.length >= 5) {
            return {
              'id': int.parse(p[0]),
              'type': p[1],
              'pos': Vec3(
                  double.parse(p[2]), double.parse(p[3]), double.parse(p[4])),
            };
          }
          return <String, dynamic>{};
        })
        .where((e) => e.isNotEmpty)
        .toList();
  }

  // ========== Entity ==========

  /// Sets the velocity of an entity.
  void setEntityVelocity(int entityId, double vx, double vy, double vz) =>
      _send('entity.setVelocity($entityId,$vx,$vy,$vz)');

  /// Enables or disables gravity for an entity.
  void setEntityNoGravity(int entityId, {bool enable = true}) =>
      _send('entity.setNoGravity($entityId,${enable ? "true" : "false"})');

  /// Teleports an entity to the specified position.
  void teleportEntity(int entityId, double x, double y, double z) =>
      _send('entity.teleport($entityId,$x,$y,$z)');

  /// Sets NBT data on an entity.
  void setEntityNbt(int entityId, String nbtString) =>
      _send('entity.setNbt($entityId,$nbtString)');

  // ========== Player ==========

  /// Gets the player's position and rotation.
  ///
  /// [target] is optional player name.
  Future<PlayerPos> getPlayerPos([String target = '']) async {
    final data = await _sendAndRecv('player.getPos($target)');
    if (data.isEmpty) return const PlayerPos(0, 0, 0, 0, 0);
    final parts = data.split(',');
    if (parts.length >= 5) {
      return PlayerPos(
        double.parse(parts[0]),
        double.parse(parts[1]),
        double.parse(parts[2]),
        double.parse(parts[3]),
        double.parse(parts[4]),
      );
    }
    return const PlayerPos(0, 0, 0, 0, 0);
  }

  /// Gets the player's normalized direction vector.
  Future<Vec3> getDirectionVector([String target = '']) async {
    final pos = await getPlayerPos(target);
    return pos.direction;
  }

  /// Gets a list of all online players.
  ///
  /// Returns a list of maps with 'name' and 'id'.
  Future<List<Map<String, dynamic>>> getOnlinePlayers() async {
    final d = await _sendAndRecv('world.getPlayers()');
    if (d.isEmpty) return [];
    return d
        .split('|')
        .map((item) {
          final parts = item.split(',');
          if (parts.length == 2) {
            return {'name': parts[0], 'id': int.parse(parts[1])};
          }
          return <String, dynamic>{};
        })
        .where((e) => e.isNotEmpty)
        .toList();
  }

  /// Gets detailed information about a player.
  ///
  /// Returns a map with name, id, mode, health, max_health, food, held_item, held_count.
  Future<Map<String, dynamic>?> getPlayerDetails([String target = '']) async {
    final d = await _sendAndRecv('player.getDetails($target)');
    if (d.isEmpty || d.contains('Error')) return null;
    final p = d.split(',');
    if (p.length < 8) return null;
    return {
      'name': p[0],
      'id': int.parse(p[1]),
      'mode': p[2],
      'health': double.parse(p[3]),
      'max_health': double.parse(p[4]),
      'food': int.parse(p[5]),
      'held_item': p[6],
      'held_count': int.parse(p[7]),
    };
  }

  /// Gets the entity ID of a player by name.
  Future<int?> getPlayerEntityId(String name) async {
    final players = await getOnlinePlayers();
    for (final p in players) {
      if (p['name'] == name) return p['id'] as int;
    }
    return null;
  }

  /// Gets the name of a player by entity ID.
  Future<String?> getPlayerName(int entityId) async {
    final players = await getOnlinePlayers();
    for (final p in players) {
      if (p['id'] == entityId) return p['name'] as String;
    }
    return null;
  }

  /// Gets the player's inventory contents.
  ///
  /// Returns a list of maps with 'slot', 'id', 'count'.
  Future<List<Map<String, dynamic>>> getInventory([String target = '']) async {
    final d = await _sendAndRecv('player.getInventory($target)');
    if (d.isEmpty || d.contains('EMPTY') || d.contains('ERROR')) return [];

    return d
        .split('|')
        .map((itemStr) {
          final parts = itemStr.split(':');
          if (parts.length == 4) {
            return {
              'slot': int.parse(parts[0]),
              'id': '${parts[1]}:${parts[2]}',
              'count': int.parse(parts[3]),
            };
          } else if (parts.length == 3) {
            return {
              'slot': int.parse(parts[0]),
              'id': parts[1],
              'count': int.parse(parts[2]),
            };
          }
          return <String, dynamic>{};
        })
        .where((e) => e.isNotEmpty)
        .toList();
  }

  /// Sets the player's health.
  void setHealth(String target, double amount) =>
      _send('player.setHealth($target,$amount)');

  /// Sets the player's food level (0-20).
  void setFood(String target, int amount) =>
      _send('player.setFood($target,$amount)');

  /// Gives an item to the player.
  ///
  /// [count] defaults to 1.
  void give(String target, String itemId, {int count = 1}) =>
      _send('player.give($target,$itemId,$count)');

  /// Clears the player's inventory.
  ///
  /// If [itemId] is specified, only clears that item.
  void clearInventory(String target, [String itemId = '']) =>
      _send('player.clear($target,$itemId)');

  /// Applies a potion effect to the player.
  ///
  /// [durationSec] is the duration in seconds (default 30).
  /// [amplifier] is the effect level (default 1).
  void giveEffect(String target, String effectName,
      {int durationSec = 30, int amplifier = 1}) {
    _send('player.effect($target,$effectName,$durationSec,$amplifier)');
  }

  /// Teleports the player to the specified position.
  void teleport(double x, double y, double z, [String target = '']) {
    if (target.isNotEmpty) {
      _send('player.teleport($target,$x,$y,$z)');
    } else {
      _send('player.teleport($x,$y,$z)');
    }
  }

  /// Enables or disables flight for the player.
  void setFlying(String target,
      {bool allowFlight = true, bool isFlying = true}) {
    _send('player.setFlying($target,${allowFlight ? "true" : "false"},'
        '${isFlying ? "true" : "false"})');
  }

  /// Sets the player's flight speed.
  ///
  /// Default Minecraft value is 0.05.
  void setFlySpeed(String target, {double speed = 0.05}) =>
      _send('player.setSpeed($target,true,$speed)');

  /// Sets the player's walk speed.
  ///
  /// Default Minecraft value is 0.1.
  void setWalkSpeed(String target, {double speed = 0.1}) =>
      _send('player.setSpeed($target,false,$speed)');

  /// Enables or disables god mode (invulnerability) for the player.
  void setGodMode(String target, {bool enable = true}) =>
      _send('player.setGod($target,${enable ? "true" : "false"})');

  /// Forces the player to look at the specified position.
  void lookAt(String target, double x, double y, double z) =>
      _send('player.lookAt($target,$x,$y,$z)');

  // ========== Events ==========

  /// Polls for block hit events.
  ///
  /// Returns a list of [BlockHit] events since the last poll.
  Future<List<BlockHit>> pollBlockHits() async {
    final d = await _sendAndRecv('events.block.hits()');
    if (d.isEmpty) return [];
    return d
        .split('|')
        .map((item) {
          final p = item.split(',');
          if (p.length >= 6) {
            return BlockHit(
              int.parse(p[0]),
              int.parse(p[1]),
              int.parse(p[2]),
              int.parse(p[3]),
              int.parse(p[4]),
              int.parse(p[5]),
            );
          }
          return null;
        })
        .whereType<BlockHit>()
        .toList();
  }

  /// Polls for chat message events.
  ///
  /// Returns a list of [ChatPost] events since the last poll.
  Future<List<ChatPost>> pollChatPosts() async {
    final data = await _sendAndRecv('events.chat.posts()');
    if (data.isEmpty) return [];
    return data
        .split('|')
        .map((item) {
          final idx = item.indexOf(',');
          if (idx > 0) {
            return ChatPost(item.substring(0, idx), item.substring(idx + 1));
          }
          return null;
        })
        .whereType<ChatPost>()
        .toList();
  }

  // ========== Block NBT ==========

  /// Sets NBT data on a block entity.
  void setBlockNbt(int x, int y, int z, String nbtString, [String? dimension]) {
    final dimPart = dimension != null ? ',$dimension' : '';
    _send('block.setNbt($x,$y,$z,$nbtString$dimPart)');
  }

  // ========== Sign ==========

  /// Sets text on a sign block.
  ///
  /// The block at the position must already be a sign.
  void setSign(
    int x,
    int y,
    int z, {
    String l1 = '',
    String l2 = '',
    String l3 = '',
    String l4 = '',
    String? dimension,
  }) {
    final lines = [l1, l2, l3, l4].map((l) => l.replaceAll(',', '，')).toList();
    final text = lines.join(',');
    final dim = dimension == null ? '' : ',$dimension';
    _send('world.setSign($x,$y,$z,$text$dim)');
  }

  // ========== Screen ==========

  /// Updates the content of a screen block.
  ///
  /// [base64Data] should be a Base64-encoded image (JPG/PNG).
  void updateScreen(int screenId, String base64Data, [String target = '@a']) {
    _send('screen.update($target,$screenId,$base64Data)');
  }

  /// Checks for binary frame support once per connection.
  Future<bool> supportsScreenFrames() {
    _ensureConnected();
    return _frameSupport ??= _sendAndRecv('bridge.features()', probe: true)
        .then((s) =>
            s.startsWith('MCAPIBridge/') &&
            s.split(' ').contains('screen.frame'));
  }

  /// Sends one encoded JPEG or PNG. Await each call to limit queued data.
  /// Older bridges receive Base64 without any change to the caller.
  Future<void> updateScreenBytes(int screenId, Uint8List image,
      [String target = '@a']) async {
    if (screenId < -2147483648 || screenId > 2147483647) {
      throw RangeError('Screen ID must be a signed 32-bit integer');
    }
    if (image.isEmpty || image.length > 16 * 1024 * 1024) {
      throw RangeError('Expected a frame of 1 byte to 16 MiB');
    }
    if (target.length > 64 || RegExp(r'[\r\n,()]').hasMatch(target)) {
      throw ArgumentError('Invalid screen target');
    }
    _ensureConnected();
    final socket = _socket!;
    final binary = await supportsScreenFrames();
    if (!identical(socket, _socket)) {
      throw MCConnectionException('Connection changed while preparing a frame');
    }
    try {
      if (binary) {
        _send('screen.frame($target,$screenId,${image.length})');
        socket.add(image);
      } else {
        updateScreen(screenId, base64Encode(image), target);
      }
      await socket.flush();
    } catch (_) {
      _abort(socket, 'Frame send failed');
      throw MCConnectionException('Frame send failed');
    }
  }

  /// Gets the world locations of all screen blocks with the specified ID.
  Future<List<ScreenLocation>> getScreenLocations(int screenId) async {
    final resp = await _sendAndRecv('screen.getPos($screenId)');
    if (resp.isEmpty || resp.contains('ERROR')) return [];

    try {
      return resp
          .split('|')
          .map((part) {
            final c = part.split(',');
            if (c.length >= 4) {
              return ScreenLocation(
                double.parse(c[0]),
                double.parse(c[1]),
                double.parse(c[2]),
                c[3],
              );
            } else if (c.length == 3) {
              return ScreenLocation(
                double.parse(c[0]),
                double.parse(c[1]),
                double.parse(c[2]),
              );
            }
            return null;
          })
          .whereType<ScreenLocation>()
          .toList();
    } catch (_) {
      return [];
    }
  }

  /// Registers a screen location for audio positioning.
  void registerScreen(int screenId, double x, double y, double z,
      [String dimension = '']) {
    _send('screen.register($screenId,$x,$y,$z,$dimension)');
  }

  /// Creates a screen wall and registers it.
  ///
  /// [axis] is 'x' (East-West) or 'z' (North-South).
  void createScreenWall(
    int startX,
    int startY,
    int startZ,
    int width,
    int height, {
    String axis = 'x',
    int screenId = 1,
    String dimension = '',
  }) {
    if ((axis != 'x' && axis != 'z') ||
        width < 1 ||
        height < 1 ||
        width > 2000 ||
        height > 2000 ||
        width * height > 2000 ||
        screenId < -2147483648 ||
        screenId > 2147483647) {
      throw ArgumentError(
          'Expected an integer ID and a wall of 1–2000 blocks on axis x or z');
    }
    final facing = axis == 'x' ? 'south' : 'east';

    for (int gy = 0; gy < height; gy++) {
      for (int gx = 0; gx < width; gx++) {
        final y = startY + gy;
        int x, z;
        if (axis == 'x') {
          x = startX + gx;
          z = startZ;
        } else {
          x = startX;
          z = startZ + (width - 1 - gx);
        }

        setBlock(x, y, z, 'mcapibridge:screen[facing=$facing]', dimension);
        setBlockNbt(x, y, z,
            '{ScreenId:$screenId,W:$width,H:$height,GX:$gx,GY:$gy}', dimension);
      }
    }

    double cx, cy, cz;
    if (axis == 'x') {
      cx = startX + width / 2.0;
      cy = startY + height / 2.0;
      cz = startZ + 1.0;
    } else {
      cx = startX + 1.0;
      cy = startY + height / 2.0;
      cz = startZ + width / 2.0;
    }

    registerScreen(screenId, cx, cy, cz, dimension);
  }

  // ========== Utility ==========

  /// Delays execution for the specified milliseconds.
  Future<void> delay(int ms) => Future.delayed(Duration(milliseconds: ms));

  // ========== Disconnect ==========

  /// Disconnects from the server.
  Future<void> disconnect() async {
    final socket = _socket;
    final subscription = _subscription;
    _socket = null;
    _frameSupport = null;
    _subscription = null;
    connected = false;
    _failAllPending('Disconnecting');
    try {
      await subscription?.cancel();
      await socket?.close();
    } finally {
      socket?.destroy();
    }
  }
}
