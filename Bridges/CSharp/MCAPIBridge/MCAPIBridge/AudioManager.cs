using System;
using System.Globalization;
using System.IO;
using System.Text;

namespace MCAPIBridge
{
    /// <summary>Audio Manager</summary>
    public class AudioManager
    {
        private readonly MinecraftClient _mc;

        internal AudioManager(MinecraftClient mc)
        {
            _mc = mc;
        }

        private const int MaxPcm = 128 * 1024 * 1024;

        /// <summary>Read PCM chunks from a RIFF WAV, including files with extra metadata.</summary>
        public void LoadWav(string target, string audioId, string filepath)
        {
            using var reader = new BinaryReader(File.OpenRead(filepath));
            string Tag() => Encoding.ASCII.GetString(reader.ReadBytes(4));
            if (Tag() != "RIFF") throw new InvalidDataException("Expected RIFF.");
            long end = 8L + reader.ReadUInt32();
            if (end > reader.BaseStream.Length || Tag() != "WAVE") throw new InvalidDataException("Invalid WAV.");
            int channels = 0, rate = 0, width = 0;
            while (reader.BaseStream.Position + 8 <= end)
            {
                var tag = Tag();
                long size = reader.ReadUInt32();
                long next = reader.BaseStream.Position + size;
                if (next > end) throw new InvalidDataException("Truncated WAV chunk.");
                if (tag == "fmt ")
                {
                    if (size < 16 || reader.ReadUInt16() != 1) throw new InvalidDataException("Expected PCM.");
                    channels = reader.ReadUInt16();
                    rate = reader.ReadInt32();
                    reader.ReadUInt32(); // byte rate
                    int alignment = reader.ReadUInt16(), bits = reader.ReadUInt16();
                    width = bits / 8;
                    if ((channels != 1 && channels != 2) || (bits != 8 && bits != 16)
                        || rate < 1 || rate > 384000 || alignment != width * channels)
                        throw new InvalidDataException("Expected 8/16-bit mono or stereo PCM.");
                }
                else if (tag == "data")
                {
                    int frameSize = width * channels;
                    if (frameSize == 0 || size == 0 || size % frameSize != 0 || size / frameSize > MaxPcm / 2)
                        throw new InvalidDataException("Invalid PCM size or missing format.");
                    int Sample() => width == 1 ? (reader.ReadByte() - 128) * 256 : reader.ReadInt16();
                    byte[] pcm = new byte[(int)(size / frameSize) * 2];
                    for (int i = 0; i < pcm.Length; i += 2)
                    {
                        int value = Sample();
                        if (channels == 2) value = (value + Sample()) >> 1;
                        pcm[i] = (byte)value;
                        pcm[i + 1] = (byte)(value >> 8);
                    }
                    LoadRaw(target, audioId, pcm, rate);
                    return;
                }
                reader.BaseStream.Position = next + (size & 1);
            }
            throw new InvalidDataException("Missing PCM data.");
        }

        /// <summary>Load signed little-endian 16-bit mono PCM.</summary>
        public void LoadRaw(string target, string audioId, byte[] pcmData, int sampleRate = 44100)
        {
            if (sampleRate < 1 || sampleRate > 384000 || pcmData.Length == 0
                || pcmData.Length > MaxPcm || pcmData.Length % 2 != 0)
                throw new ArgumentException("Invalid PCM rate or length.");
            if (string.IsNullOrEmpty(audioId) || audioId.Length > 256 || audioId.Contains(","))
                throw new ArgumentException("Invalid audio ID.", nameof(audioId));
            const int chunkSize = 30000;
            for (int i = 0; i < pcmData.Length; i += chunkSize)
            {
                var method = i == 0 ? "load" : "stream";
                var chunk = Convert.ToBase64String(pcmData, i, Math.Min(chunkSize, pcmData.Length - i));
                _mc.Send(FormattableString.Invariant($"audio.{method}({target},{audioId},{sampleRate},{chunk})"));
            }
            _mc.Send($"audio.finishLoad({target},{audioId})");
        }

        /// <summary>Generate a sine wave.</summary>
        public void GenerateTone(string target, string audioId, double frequency = 440, double duration = 1.0, int sampleRate = 44100)
        {
            double frames = sampleRate * duration;
            if (!(frames >= 1 && frames <= MaxPcm / 2) || sampleRate < 1 || sampleRate > 384000
                || double.IsNaN(frequency) || double.IsInfinity(frequency))
                throw new ArgumentException("Invalid tone size, rate or frequency.");
            byte[] pcm = new byte[2 * (int)frames];
            for (int i = 0; i < pcm.Length; i += 2)
            {
                var value = (short)(32767 * Math.Sin(Math.PI * frequency * i / sampleRate));
                pcm[i] = (byte)value;
                pcm[i + 1] = (byte)(value >> 8);
            }
            LoadRaw(target, audioId, pcm, sampleRate);
        }

        /// <summary>Audio Play</summary>
        public void Play(string target, string audioId, float volume = 1.0f, bool loop = false)
        {
            _mc.Send(string.Format(CultureInfo.InvariantCulture, "audio.play({0},{1},{2},{3})", target, audioId, volume, loop ? "true" : "false"));
        }

        /// <summary>3D Audio Play</summary>
        public void Play3D(string target, string audioId, double x, double y, double z,
                           float volume = 1.0f, float rolloff = 1.0f, bool loop = false,
                           string dimension = "", float offset = 0.0f)
        {
            _mc.Send(string.Format(CultureInfo.InvariantCulture, "audio.play3d({0},{1},{2},{3},{4},{5},{6},{7},{8},{9})",
                target, audioId, x, y, z, volume, rolloff, loop ? "true" : "false", dimension, offset));
        }

        /// <summary>Play On Screen</summary>
        public void PlayOnScreen(string audioId, int screenId, float volume = 1.0f, bool loop = false)
        {
            _mc.Send(string.Format(CultureInfo.InvariantCulture, "audio.playScreen(@a,{0},{1},{2},{3})", audioId, screenId, volume, loop ? "true" : "false"));
        }

        /// <summary>Stop</summary>
        public void Stop(string target, string audioId)
        {
            _mc.Send(string.Format(CultureInfo.InvariantCulture, "audio.stop({0},{1})", target, audioId));
        }

        /// <summary>Pause</summary>
        public void Pause(string target, string audioId)
        {
            _mc.Send(string.Format(CultureInfo.InvariantCulture, "audio.pause({0},{1})", target, audioId));
        }

        /// <summary>Unload Audio</summary>
        public void Unload(string target, string audioId)
        {
            _mc.Send(string.Format(CultureInfo.InvariantCulture, "audio.unload({0},{1})", target, audioId));
        }

        /// <summary>Set Volume</summary>
        public void SetVolume(string target, string audioId, float volume)
        {
            _mc.Send(string.Format(CultureInfo.InvariantCulture, "audio.volume({0},{1},{2})", target, audioId, volume));
        }

        /// <summary>Set 3D Audio Position</summary>
        public void SetPosition(string target, string audioId, double x, double y, double z)
        {
            _mc.Send(string.Format(CultureInfo.InvariantCulture, "audio.position({0},{1},{2},{3},{4})", target, audioId, x, y, z));
        }

        /// <summary>Clone Audio</summary>
        public void Clone(string target, string sourceId, string newId)
        {
            _mc.Send(string.Format(CultureInfo.InvariantCulture, "audio.clone({0},{1},{2})", target, sourceId, newId));
        }

        /// <summary>Reset Audio</summary>
        public void Reset()
        {
            _mc.Send("audio.reset(@a)");
        }

        /// <summary>Sync Audio Progress</summary>
        public void SyncProgress(string audioId, float progress)
        {
            _mc.Send(string.Format(CultureInfo.InvariantCulture, "audio.syncProgress(@a,{0},{1})", audioId, progress));
        }
    }
}
