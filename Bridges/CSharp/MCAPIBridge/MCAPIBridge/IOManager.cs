using System;
using System.Collections.Generic;
using System.Globalization;

namespace MCAPIBridge
{
    /// <summary>
    /// Library for IO block
    /// </summary>
    public class IOManager
    {
        private readonly MinecraftClient _mc;

        internal IOManager(MinecraftClient mc) => _mc = mc;

        /// <summary>Power Input blocks on this channel, from 0 to 15.</summary>
        public void Write(int channelId, int value)
        {
            var power = Math.Max(0, Math.Min(15, value));
            _mc.Send(FormattableString.Invariant($"io.write({channelId},{power})"));
        }

        /// <summary>Set Input blocks to power 15 or 0.</summary>
        public void Write(int channelId, bool value) => Write(channelId, value ? 15 : 0);

        /// <summary>Get the strongest signal from loaded Output blocks on this channel.</summary>
        public int Read(int channelId)
        {
            return int.TryParse(_mc.Query(FormattableString.Invariant($"io.read({channelId})")), out var result)
                ? result : 0;
        }

        /// <summary>Read channel changes independently of block hits (Beta-1.0.2+).</summary>
        public List<(int ChannelId, int Power)> PollUpdates()
        {
            var updates = new List<(int, int)>();
            foreach (var row in _mc.Query("events.io.updates()").Split('|'))
            {
                var fields = row.Split(',');
                if (fields.Length == 3 && fields[0] == "io.update" &&
                    int.TryParse(fields[1], NumberStyles.Integer, CultureInfo.InvariantCulture, out var id) &&
                    int.TryParse(fields[2], NumberStyles.Integer, CultureInfo.InvariantCulture, out var power))
                    updates.Add((id, power));
            }
            return updates;
        }

        /// <summary>True when the signal exceeds the threshold.</summary>
        public bool IsHigh(int channelId, int threshold = 7) => Read(channelId) > threshold;

        /// <summary>True when the signal is at or below the threshold.</summary>
        public bool IsLow(int channelId, int threshold = 7) => Read(channelId) <= threshold;

        /// <summary>Set the channel and direction. Output sends redstone signals from the game to scripts.</summary>
        public void Config(int x, int y, int z, int channelId, bool isOutput, string dimension = "")
        {
            _mc.Send(FormattableString.Invariant($"io.config({x},{y},{z},{channelId},{(isOutput ? "true" : "false")},{dimension})"));
        }

        /// <summary>Set the channel and direction. Output sends redstone signals from the game to scripts.</summary>
        public void Config(int x, int y, int z, int channelId, string mode, string dimension = "")
        {
            var isOutput = mode.ToLowerInvariant() is "out" or "output";
            Config(x, y, z, channelId, isOutput, dimension);
        }
    }
}
