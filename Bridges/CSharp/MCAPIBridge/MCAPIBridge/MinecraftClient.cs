#nullable enable
using System;
using System.Collections.Generic;
using System.IO;
using System.Net.Sockets;
using System.Text;
using System.Globalization;

namespace MCAPIBridge
{
    /// <summary>MCAPIBridge Client</summary>
    public class MinecraftClient : IDisposable
    {
        private TcpClient _client = null!;
        private NetworkStream _stream = null!;
        private StreamReader _reader = null!;
        private readonly object _lock = new object();
        private bool _disposed;
        private bool _connected;
        private bool? _binaryFrames;

        /// <summary>Bridge host name or address.</summary>
        public string Host { get; private set; }
        /// <summary>Bridge TCP port.</summary>
        public int Port { get; private set; }

        /// <summary>Playback and audio upload operations.</summary>
        public AudioManager Audio { get; private set; }
        /// <summary>Read and write redstone channels.</summary>
        public IOManager IO { get; private set; }

        /// <summary>Connect to the Minecraft server.</summary>
        public MinecraftClient(string host = "localhost", int port = 4711)
        {
            Host = host;
            Port = port;
            Audio = new AudioManager(this);
            IO = new IOManager(this);
            Connect();
        }

        private void CloseConnection()
        {
            _connected = false;
            _binaryFrames = null;
            _reader?.Dispose();
            _stream?.Dispose();
            _client?.Close();
        }

        private void Connect()
        {
            if (_disposed) throw new ObjectDisposedException(nameof(MinecraftClient));
            try
            {
                _client = new TcpClient(Host, Port) { ReceiveTimeout = 5000, SendTimeout = 5000, NoDelay = true };
                _stream = _client.GetStream();
                _reader = new StreamReader(_stream, new UTF8Encoding(false, true), false);
                _connected = true;
            }
            catch
            {
                CloseConnection();
                throw;
            }
        }

        private void WriteLine(string command)
        {
            var bytes = Encoding.UTF8.GetBytes(command + "\n");
            _stream.Write(bytes, 0, bytes.Length);
        }

        private string ReadLine(int limit)
        {
            var result = new StringBuilder();
            while (result.Length <= limit)
            {
                int c = _reader.Read();
                if (c < 0) throw new EndOfStreamException("Incomplete bridge response.");
                if (c == '\n') return result.ToString().TrimEnd('\r');
                result.Append((char)c);
            }
            throw new InvalidDataException("Bridge response too long.");
        }

        internal void Send(string command)
        {
            if (command.IndexOf('\r') >= 0 || command.IndexOf('\n') >= 0)
                throw new ArgumentException("Expected a single bridge command.", nameof(command));
            lock (_lock)
            {
                if (!_connected) Connect();
                try { WriteLine(command); }
                catch
                {
                    // A partial write may already have changed the world. Do not replay it.
                    CloseConnection();
                    throw;
                }
            }
        }

        internal string Query(string command)
        {
            lock (_lock)
            {
                Send(command);
                try { return ReadLine(8 * 1024 * 1024); }
                catch
                {
                    CloseConnection();
                    throw;
                }
            }
        }

        // ==================== Chat ====================

        /// <summary>Post Chat</summary>
        public void PostToChat(string message)
        {
            Send(string.Format(CultureInfo.InvariantCulture, "chat.post({0})", message));
        }

        /// <summary>Run Command</summary>
        public void RunCommand(string command)
        {
            if (command.StartsWith("/")) command = command.Substring(1);
            Send(string.Format(CultureInfo.InvariantCulture, "server.runCommand({0})", command));
        }

        // ==================== Block ====================

        /// <summary>Set Block</summary>
        public void SetBlock(int x, int y, int z, string blockId, string? dimension = null)
        {
            if (dimension != null)
                Send(string.Format(CultureInfo.InvariantCulture, "world.setBlock({0},{1},{2},{3},{4})", x, y, z, blockId, dimension));
            else
                Send(string.Format(CultureInfo.InvariantCulture, "world.setBlock({0},{1},{2},{3})", x, y, z, blockId));
        }

        /// <summary>Get Block</summary>
        public string GetBlock(int x, int y, int z, string? dimension = null)
        {
            var result = Query(dimension != null
                ? string.Format(CultureInfo.InvariantCulture, "world.getBlock({0},{1},{2},{3})", x, y, z, dimension)
                : string.Format(CultureInfo.InvariantCulture, "world.getBlock({0},{1},{2})", x, y, z));
            return result ?? "minecraft:air";
        }

        // ==================== Entity ====================

        /// <summary>Spawn Entity</summary>
        public int SpawnEntity(double x, double y, double z, string entityId, float yaw = 0, float pitch = 0, string? dimension = null)
        {
            var result = Query(dimension != null
                ? string.Format(CultureInfo.InvariantCulture, "world.spawnEntity({0},{1},{2},{3},{4},{5},{6})", x, y, z, entityId, yaw, pitch, dimension)
                : string.Format(CultureInfo.InvariantCulture, "world.spawnEntity({0},{1},{2},{3},{4},{5})", x, y, z, entityId, yaw, pitch));
            int id;
            return int.TryParse(result, out id) ? id : -1;
        }

        /// <summary>Spawn Particle</summary>
        public void SpawnParticle(double x, double y, double z, string particleId, int count = 10,
                                  double dx = 0, double dy = 0, double dz = 0, double speed = 0, string? dimension = null)
        {
            var cmd = string.Format(CultureInfo.InvariantCulture, "{0},{1},{2},{3},{4},{5},{6},{7},{8}", x, y, z, particleId, count, dx, dy, dz, speed);
            if (dimension != null) cmd += "," + dimension;
            Send(string.Format(CultureInfo.InvariantCulture, "world.spawnParticle({0})", cmd));
        }

        /// <summary>Set Entity Velocity</summary>
        public void SetEntityVelocity(int entityId, double vx, double vy, double vz)
        {
            Send(string.Format(CultureInfo.InvariantCulture, "entity.setVelocity({0},{1},{2},{3})", entityId, vx, vy, vz));
        }

        /// <summary>SetEntity No Gravity</summary>
        public void SetEntityNoGravity(int entityId, bool enable = true)
        {
            Send(string.Format(CultureInfo.InvariantCulture, "entity.setNoGravity({0},{1})", entityId, enable ? "true" : "false"));
        }

        /// <summary>Teleport Entity</summary>
        public void TeleportEntity(int entityId, double x, double y, double z)
        {
            Send(string.Format(CultureInfo.InvariantCulture, "entity.teleport({0},{1},{2},{3})", entityId, x, y, z));
        }

        /// <summary>Set Entity NBT</summary>
        public void SetEntityNbt(int entityId, string nbtString)
        {
            Send(string.Format(CultureInfo.InvariantCulture, "entity.setNbt({0},{1})", entityId, nbtString));
        }

        // ==================== Player ====================

        /// <summary>Get Player Position</summary>
        public PlayerPos GetPlayerPos(string target = "")
        {
            var data = Query(string.Format(CultureInfo.InvariantCulture, "player.getPos({0})", target));
            if (string.IsNullOrEmpty(data)) return new PlayerPos(0, 0, 0, 0, 0);

            var parts = data.Split(',');
            if (parts.Length >= 5)
            {
                return new PlayerPos(
                    double.Parse(parts[0], CultureInfo.InvariantCulture),
                    double.Parse(parts[1], CultureInfo.InvariantCulture),
                    double.Parse(parts[2], CultureInfo.InvariantCulture),
                    float.Parse(parts[3], CultureInfo.InvariantCulture),
                    float.Parse(parts[4], CultureInfo.InvariantCulture)
                );
            }
            return new PlayerPos(0, 0, 0, 0, 0);
        }

        /// <summary>Get Player Direction Vector</summary>
        public Vec3 GetDirectionVector(string target = "")
        {
            var pos = GetPlayerPos(target);
            var yawRad = pos.Yaw * Math.PI / 180.0;
            var pitchRad = pos.Pitch * Math.PI / 180.0;

            return new Vec3(
                -Math.Sin(yawRad) * Math.Cos(pitchRad),
                -Math.Sin(pitchRad),
                Math.Cos(yawRad) * Math.Cos(pitchRad)
            );
        }

        /// <summary>/tp</summary>
        public void Teleport(double x, double y, double z, string target = "")
        {
            if (!string.IsNullOrEmpty(target))
                Send(string.Format(CultureInfo.InvariantCulture, "player.teleport({0},{1},{2},{3})", target, x, y, z));
            else
                Send(string.Format(CultureInfo.InvariantCulture, "player.teleport({0},{1},{2})", x, y, z));
        }

        /// <summary>Set Health</summary>
        public void SetHealth(string target, float amount)
        {
            Send(string.Format(CultureInfo.InvariantCulture, "player.setHealth({0},{1})", target, amount));
        }

        /// <summary>Set Food</summary>
        public void SetFood(string target, int amount)
        {
            Send(string.Format(CultureInfo.InvariantCulture, "player.setFood({0},{1})", target, amount));
        }

        /// <summary>/give</summary>
        public void Give(string target, string itemId, int count = 1)
        {
            Send(string.Format(CultureInfo.InvariantCulture, "player.give({0},{1},{2})", target, itemId, count));
        }

        /// <summary>Clear Inventory</summary>
        public void ClearInventory(string target, string itemId = "")
        {
            Send(string.Format(CultureInfo.InvariantCulture, "player.clear({0},{1})", target, itemId));
        }

        /// <summary>Give Effect</summary>
        public void GiveEffect(string target, string effectName, int durationSec = 30, int amplifier = 1)
        {
            Send(string.Format(CultureInfo.InvariantCulture, "player.effect({0},{1},{2},{3})", target, effectName, durationSec, amplifier));
        }

        /// <summary>Set Fly</summary>
        public void SetFlying(string target, bool allowFlight = true, bool isFlying = true)
        {
            Send(string.Format(CultureInfo.InvariantCulture, "player.setFlying({0},{1},{2})", target, allowFlight ? "true" : "false", isFlying ? "true" : "false"));
        }

        /// <summary>Set Fly Speed</summary>
        public void SetFlySpeed(string target, float speed = 0.05f)
        {
            Send(string.Format(CultureInfo.InvariantCulture, "player.setSpeed({0},true,{1})", target, speed));
        }

        /// <summary>Set Walk Speed</summary>
        public void SetWalkSpeed(string target, float speed = 0.1f)
        {
            Send(string.Format(CultureInfo.InvariantCulture, "player.setSpeed({0},false,{1})", target, speed));
        }

        /// <summary>Set God Mode</summary>
        public void SetGodMode(string target, bool enable = true)
        {
            Send(string.Format(CultureInfo.InvariantCulture, "player.setGod({0},{1})", target, enable ? "true" : "false"));
        }

        /// <summary>Player Look At</summary>
        public void LookAt(string target, double x, double y, double z)
        {
            Send(string.Format(CultureInfo.InvariantCulture, "player.lookAt({0},{1},{2},{3})", target, x, y, z));
        }

        /// <summary>Get Online Players</summary>
        public List<PlayerInfo> GetOnlinePlayers()
        {
            var data = Query("world.getPlayers()");
            var players = new List<PlayerInfo>();

            if (string.IsNullOrEmpty(data)) return players;

            foreach (var item in data.Split('|'))
            {
                var parts = item.Split(',');
                int id;
                if (parts.Length == 2 && int.TryParse(parts[1], out id))
                    players.Add(new PlayerInfo(parts[0], id));
            }
            return players;
        }

        /// <summary>Get Player Entity Id</summary>
        public int? GetPlayerEntityId(string name)
        {
            var players = GetOnlinePlayers();
            foreach (var p in players)
            {
                if (p.Name == name)
                    return p.Id;
            }
            return null;
        }

        /// <summary>Get Player Name</summary>
        public string? GetPlayerName(int entityId)
        {
            var players = GetOnlinePlayers();
            foreach (var p in players)
            {
                if (p.Id == entityId)
                    return p.Name;
            }
            return null;
        }

        /// <summary>Get Inventory</summary>
        public List<InventoryItem> GetInventory(string target = "")
        {
            var data = Query(string.Format(CultureInfo.InvariantCulture, "player.getInventory({0})", target));
            var items = new List<InventoryItem>();

            if (string.IsNullOrEmpty(data) || data.Contains("EMPTY") || data.Contains("ERROR"))
                return items;

            foreach (var itemStr in data.Split('|'))
            {
                var parts = itemStr.Split(':');
                if (parts.Length == 3)
                    items.Add(new InventoryItem(int.Parse(parts[0], CultureInfo.InvariantCulture), parts[1], int.Parse(parts[2], CultureInfo.InvariantCulture)));
                else if (parts.Length == 4)
                    items.Add(new InventoryItem(int.Parse(parts[0], CultureInfo.InvariantCulture), parts[1] + ":" + parts[2], int.Parse(parts[3], CultureInfo.InvariantCulture)));
            }
            return items;
        }

        /// <summary>Get Player Details</summary>
        public PlayerDetails? GetPlayerDetails(string target = "")
        {
            var data = Query(string.Format(CultureInfo.InvariantCulture, "player.getDetails({0})", target));

            if (string.IsNullOrEmpty(data) || data.StartsWith("Error:", StringComparison.Ordinal))
                return null;

            var parts = data.Split(',');
            // Name,ID,Mode,HP,MaxHP,Food,HeldItem,Count
            if (parts.Length < 8) return null;

            return new PlayerDetails(
                parts[0],
                int.Parse(parts[1], CultureInfo.InvariantCulture),
                parts[2],
                float.Parse(parts[3], CultureInfo.InvariantCulture),
                float.Parse(parts[4], CultureInfo.InvariantCulture),
                int.Parse(parts[5], CultureInfo.InvariantCulture),
                parts[6],
                int.Parse(parts[7], CultureInfo.InvariantCulture)
            );
        }

        // ==================== Entity Info ====================

        /// <summary>Get Entities Nearby</summary>
        public List<EntityInfo> GetEntities(double x, double y, double z, double radius = 10, string? dimension = null)
        {
            var data = Query(dimension != null
                ? string.Format(CultureInfo.InvariantCulture, "world.getEntities({0},{1},{2},{3},{4})", x, y, z, radius, dimension)
                : string.Format(CultureInfo.InvariantCulture, "world.getEntities({0},{1},{2},{3})", x, y, z, radius));
            var entities = new List<EntityInfo>();

            if (string.IsNullOrEmpty(data)) return entities;

            foreach (var item in data.Split('|'))
            {
                var parts = item.Split(',');
                if (parts.Length >= 5)
                {
                    entities.Add(new EntityInfo(
                        int.Parse(parts[0], CultureInfo.InvariantCulture),
                        parts[1],
                        new Vec3(double.Parse(parts[2], CultureInfo.InvariantCulture), double.Parse(parts[3], CultureInfo.InvariantCulture), double.Parse(parts[4], CultureInfo.InvariantCulture))
                    ));
                }
            }
            return entities;
        }

        // ==================== Event ====================

        /// <summary>Get Hit Event</summary>
        public List<BlockHit> PollBlockHits()
        {
            var data = Query("events.block.hits()");
            var hits = new List<BlockHit>();

            if (string.IsNullOrEmpty(data)) return hits;

            foreach (var item in data.Split('|'))
            {
                var parts = item.Split(',');
                if (parts.Length >= 6)
                {
                    hits.Add(new BlockHit(
                        int.Parse(parts[0], CultureInfo.InvariantCulture),
                        int.Parse(parts[1], CultureInfo.InvariantCulture),
                        int.Parse(parts[2], CultureInfo.InvariantCulture),
                        int.Parse(parts[3], CultureInfo.InvariantCulture),
                        int.Parse(parts[4], CultureInfo.InvariantCulture),
                        int.Parse(parts[5], CultureInfo.InvariantCulture)
                    ));
                }
            }
            return hits;
        }

        /// <summary>Get Chat Event</summary>
        public List<ChatPost> PollChatPosts()
        {
            var data = Query("events.chat.posts()");
            var posts = new List<ChatPost>();

            if (string.IsNullOrEmpty(data)) return posts;

            foreach (var item in data.Split('|'))
            {
                var idx = item.IndexOf(',');
                if (idx > 0)
                    posts.Add(new ChatPost(item.Substring(0, idx), item.Substring(idx + 1)));
            }
            return posts;
        }

        // ==================== Other ====================

        /// <summary>Set Sign</summary>
        public void SetSign(int x, int y, int z, string line1 = "", string line2 = "", string line3 = "", string line4 = "", string? dimension = null)
        {
            var l1 = line1.Replace(",", "，");
            var l2 = line2.Replace(",", "，");
            var l3 = line3.Replace(",", "，");
            var l4 = line4.Replace(",", "，");

            var cmd = string.Format(CultureInfo.InvariantCulture, "world.setSign({0},{1},{2},{3},{4},{5},{6}", x, y, z, l1, l2, l3, l4);
            if (!string.IsNullOrEmpty(dimension)) cmd += "," + dimension;
            Send(cmd + ")");
        }

        /// <summary>Set Block NBT</summary>
        public void SetBlockNbt(int x, int y, int z, string nbtString, string? dimension = null)
        {
            var cmd = string.Format(CultureInfo.InvariantCulture, "block.setNbt({0},{1},{2},{3}", x, y, z, nbtString);
            if (!string.IsNullOrEmpty(dimension)) cmd += "," + dimension;
            Send(cmd + ")");
        }

        // ==================== Custom Screen ====================

        /// <summary>Update Screen</summary>
        public void UpdateScreen(int screenId, string imageData)
        {
            Send(string.Format(CultureInfo.InvariantCulture, "screen.update(@a,{0},{1})", screenId, imageData));
        }

        /// <summary>Check once per connection whether binary frames are supported.</summary>
        public bool SupportsScreenFrames()
        {
            lock (_lock)
            {
                if (!_connected) Connect();
                if (_binaryFrames.HasValue) return _binaryFrames.Value;
                try
                {
                    // Older listeners ignore the first line and answer only the second.
                    WriteLine("bridge.features()\nworld.getPlayers()");
                    string first = ReadLine(8 * 1024 * 1024);
                    bool modern = first.StartsWith("MCAPIBridge/", StringComparison.Ordinal);
                    if (modern) ReadLine(8 * 1024 * 1024);
                    _binaryFrames = modern && Array.IndexOf(first.Split(' '), "screen.frame") >= 0;
                    return _binaryFrames.Value;
                }
                catch
                {
                    CloseConnection();
                    throw;
                }
            }
        }

        /// <summary>Send a complete encoded JPEG or PNG, falling back to Base64 on older bridges.</summary>
        public void UpdateScreenBytes(int screenId, byte[] imageData, string target = "@a")
        {
            if (imageData == null) throw new ArgumentNullException(nameof(imageData));
            if (imageData.Length == 0 || imageData.Length > 16 * 1024 * 1024)
                throw new ArgumentOutOfRangeException(nameof(imageData), "Expected a frame of 1 byte to 16 MiB.");
            if (target == null || target.Length > 64 || target.IndexOfAny(new[] { '\r', '\n', ',', '(', ')' }) >= 0)
                throw new ArgumentException("Invalid screen target.", nameof(target));
            lock (_lock)
            {
                if (!SupportsScreenFrames())
                {
                    Send(FormattableString.Invariant($"screen.update({target},{screenId},{Convert.ToBase64String(imageData)})"));
                    return;
                }
                try
                {
                    WriteLine(FormattableString.Invariant($"screen.frame({target},{screenId},{imageData.Length})"));
                    _stream.Write(imageData, 0, imageData.Length);
                }
                catch
                {
                    CloseConnection();
                    throw;
                }
            }
        }

        /// <summary>Get Screen Locations</summary>
        public List<ScreenLocation> GetScreenLocations(int screenId)
        {
            var resp = Query(string.Format(CultureInfo.InvariantCulture, "screen.getPos({0})", screenId));
            var locations = new List<ScreenLocation>();

            if (string.IsNullOrEmpty(resp) || resp.Contains("ERROR")) return locations;

            foreach (var part in resp.Split('|'))
            {
                var c = part.Split(',');
                if (c.Length >= 4)
                    locations.Add(new ScreenLocation(double.Parse(c[0], CultureInfo.InvariantCulture), double.Parse(c[1], CultureInfo.InvariantCulture), double.Parse(c[2], CultureInfo.InvariantCulture), c[3]));
                else if (c.Length == 3)
                    locations.Add(new ScreenLocation(double.Parse(c[0], CultureInfo.InvariantCulture), double.Parse(c[1], CultureInfo.InvariantCulture), double.Parse(c[2], CultureInfo.InvariantCulture)));
            }
            return locations;
        }

        /// <summary>Register Screen</summary>
        public void RegisterScreen(int screenId, double x, double y, double z, string dimension = "")
        {
            Send(string.Format(CultureInfo.InvariantCulture, "screen.register({0},{1},{2},{3},{4})", screenId, x, y, z, dimension));
        }

        /// <summary>Create Screen Wall</summary>
        public void CreateScreenWall(int startX, int startY, int startZ, int width, int height, char axis = 'x', int screenId = 1, string dimension = "")
        {
            if (width < 1 || height < 1 || (long)width * height > 2000 || (axis != 'x' && axis != 'z'))
                throw new ArgumentException("Use axis x or z and a rectangular wall of 1–2000 blocks.");
            var facing = axis == 'x' ? "south" : "east";

            for (int gy = 0; gy < height; gy++)
            {
                for (int gx = 0; gx < width; gx++)
                {
                    var y = startY + gy;
                    int x, z;

                    if (axis == 'x')
                    {
                        x = startX + gx;
                        z = startZ;
                    }
                    else
                    {
                        x = startX;
                        z = startZ + (width - 1 - gx);
                    }

                    SetBlock(x, y, z, string.Format(CultureInfo.InvariantCulture, "mcapibridge:screen[facing={0}]", facing), dimension);
                    var nbt = string.Format(CultureInfo.InvariantCulture, "{{ScreenId:{0},W:{1},H:{2},GX:{3},GY:{4}}}", screenId, width, height, gx, gy);
                    SetBlockNbt(x, y, z, nbt, dimension);
                }
            }

            double cx, cy, cz;
            if (axis == 'x')
            {
                cx = startX + width / 2.0;
                cy = startY + height / 2.0;
                cz = startZ + 1.0;
            }
            else
            {
                cx = startX + 1.0;
                cy = startY + height / 2.0;
                cz = startZ + width / 2.0;
            }

            RegisterScreen(screenId, cx, cy, cz, dimension);
        }

        /// <summary>Close the bridge connection and release its streams.</summary>
        public void Dispose()
        {
            lock (_lock)
            {
                if (_disposed) return;
                _disposed = true;
                CloseConnection();
            }
        }
    }

    // ==================== Helper Class ====================

    /// <summary>Player Info</summary>
    public class PlayerInfo
    {
        /// <summary>Player name.</summary>
        public string Name { get; private set; }
        /// <summary>Numeric or namespaced identifier.</summary>
        public int Id { get; private set; }

        /// <summary>Create an instance from the supplied values.</summary>
        public PlayerInfo(string name, int id)
        {
            Name = name;
            Id = id;
        }
    }

    /// <summary>Inventory Item</summary>
    public class InventoryItem
    {
        /// <summary>Zero-based inventory slot.</summary>
        public int Slot { get; private set; }
        /// <summary>Numeric or namespaced identifier.</summary>
        public string Id { get; private set; }
        /// <summary>Number of items in this stack.</summary>
        public int Count { get; private set; }

        /// <summary>Create an instance from the supplied values.</summary>
        public InventoryItem(int slot, string id, int count)
        {
            Slot = slot;
            Id = id;
            Count = count;
        }
    }

    /// <summary>Entity Info</summary>
    public class EntityInfo
    {
        /// <summary>Numeric or namespaced identifier.</summary>
        public int Id { get; private set; }
        /// <summary>Event or entity type.</summary>
        public string Type { get; private set; }
        /// <summary>Position in world coordinates.</summary>
        public Vec3 Pos { get; private set; }

        /// <summary>Create an instance from the supplied values.</summary>
        public EntityInfo(int id, string type, Vec3 pos)
        {
            Id = id;
            Type = type;
            Pos = pos;
        }
    }
}
