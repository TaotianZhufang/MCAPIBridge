"""Paced JPEG streaming to an existing MCAPIBridge screen. Requires FFmpeg and FFprobe."""
import argparse
import base64
from fractions import Fraction
import json
from pathlib import Path
import queue
import shutil
import subprocess
import sys
import threading
import time
import uuid

from .minecraft import Minecraft
from ._i18n import parser_for, tr

MAX_FRAME = 16 * 1024 * 1024
MAX_PCM = 128 * 1024 * 1024
BOUNDARY = b"--mcapibridge"


def probe(path):
    output = subprocess.check_output([
        "ffprobe", "-v", "error", "-show_entries",
        "stream=codec_type,codec_name,width,height,pix_fmt,avg_frame_rate,r_frame_rate,duration",
        "-of", "json", str(path)
    ])
    streams = json.loads(output)["streams"]
    video = next((s for s in streams if s["codec_type"] == "video"), None)
    if not video:
        raise ValueError(tr("no_video"))
    audio = next((s for s in streams if s["codec_type"] == "audio"), None)
    return video, audio


def video_command(args, video):
    rate = next((Fraction(video[k]) for k in ("avg_frame_rate", "r_frame_rate")
                 if video.get(k) not in ("0/0", "N/A", None, "0/1")), None)
    if not rate or rate <= 0:
        raise ValueError(tr("unknown_fps"))
    fps = min(rate, Fraction(str(args.fps)))
    src = (int(video["width"]), int(video["height"]))
    size = args.size or src
    if any(n < 2 or n > 4096 for n in size):
        raise ValueError(tr("range"))
    command = ["ffmpeg", "-nostdin", "-hide_banner", "-v", "error", "-threads", "4"]
    if args.hwaccel:
        command += ["-hwaccel", args.hwaccel]
    command += ["-i", str(args.file), "-map", "0:v:0", "-an"]
    chroma = getattr(args, "chroma", None)
    # Keep native MJPEG intact unless the caller explicitly asks for different subsampling.
    same_chroma = chroma is None or video.get("pix_fmt") in (f"yuv{chroma}p", f"yuvj{chroma}p")
    if video["codec_name"] == "mjpeg" and size == src and fps == rate and same_chroma:
        # A pre-encoded MJPEG movie can be replayed without another lossy conversion.
        command += ["-c:v", "copy"]
    else:
        width, height = size
        filters = [f"fps={fps.numerator}/{fps.denominator}"]
        if size != src:
            filters += [f"scale={width}:{height}:force_original_aspect_ratio=decrease:force_divisible_by=2",
                        f"pad={width}:{height}:(ow-iw)/2:(oh-ih)/2", "setsar=1"]
        command += ["-filter_threads", "3", "-vf", ",".join(filters), "-c:v", "mjpeg",
                    "-threads", "6", "-q:v", str(args.quality), "-pix_fmt", "yuvj444p" if chroma == "444" else "yuvj420p"]
    command += ["-f", "mpjpeg", "-boundary_tag", BOUNDARY[2:].decode(), "pipe:1"]
    return command, float(fps), size


def jpeg_frames(stream):
    """Use multipart lengths so JPEG metadata and newline bytes stay intact."""
    while True:
        boundary = stream.readline(256)
        if not boundary:
            return
        if boundary.strip() != BOUNDARY:
            raise ValueError(tr("multipart"))
        length = None
        for field in range(16):
            line = stream.readline(1024)
            if not line and field == 0:
                return  # FFmpeg writes a trailing boundary.
            if line == b"\r\n":
                break
            key, _, value = line.partition(b":")
            if key.lower() == b"content-length":
                length = int(value)
        else:
            raise ValueError(tr("multipart"))
        if length is None or not 0 < length <= MAX_FRAME:
            raise ValueError(tr("length"))
        data = stream.read(length)
        if len(data) != length or stream.read(2) != b"\r\n" or not data.startswith(b"\xff\xd8"):
            raise ValueError(tr("invalid"))
        yield data


def read_ahead(command):
    """Drain FFmpeg off the timing thread, keeping at most four waiting JPEGs."""
    frames = queue.Queue(maxsize=4)
    stopped = threading.Event()
    process = subprocess.Popen(command, stdout=subprocess.PIPE, bufsize=256 * 1024)

    def put(item):
        while not stopped.is_set():
            try:
                frames.put(item, timeout=0.1)
                return True
            except queue.Full:
                pass
        return False

    def worker():
        try:
            for frame in jpeg_frames(process.stdout):
                if not put(frame):
                    return
            if process.wait() != 0:
                raise RuntimeError(tr("source"))
            put(None)
        except Exception as exc:
            put(exc)

    thread = threading.Thread(target=worker, name="MCAPIBridge FFmpeg reader", daemon=True)
    thread.start()
    try:
        while True:
            frame = frames.get()
            if frame is None:
                return
            if isinstance(frame, Exception):
                raise frame
            yield frame
    finally:
        stopped.set()
        if process.poll() is None:
            process.terminate()
            try:
                process.wait(timeout=3)
            except subprocess.TimeoutExpired:
                process.kill()
                process.wait()
        thread.join()
        process.stdout.close()


def prepare_audio(mc, path, stream, audio_id):
    # The existing bridge stores 16-bit mono clips. Keep the sender's own memory bounded.
    duration = stream.get("duration")
    if duration and duration != "N/A" and float(duration) * 88200 > MAX_PCM:
        raise ValueError(tr("pcm"))
    command = ["ffmpeg", "-nostdin", "-v", "error", "-i", str(path), "-map", "0:a:0",
               "-ac", "1", "-ar", "44100", "-f", "s16le", "pipe:1"]
    size = 0
    with subprocess.Popen(command, stdout=subprocess.PIPE) as process:
        try:
            while True:
                part = process.stdout.read(30000)
                if not part:
                    break
                if size + len(part) > MAX_PCM:
                    raise ValueError(tr("pcm"))
                method = "stream" if size else "load"
                mc._send(f"audio.{method}(@a,{audio_id},44100,{base64.b64encode(part).decode('ascii')})")
                size += len(part)
            if process.wait() or not size:
                raise RuntimeError(tr("no_audio"))
            mc._send(f"audio.finishLoad(@a,{audio_id})")
        finally:
            if process.poll() is None:
                process.terminate()


def play(mc, command, fps, screen, audio_id=None):
    frames = read_ahead(command)
    sent = skipped = 0
    last_sync = -1
    last_send = float("-inf")
    start = None
    try:
        for index, encoded in enumerate(frames):
            if start is None:
                if audio_id:
                    mc.audio.playOnScreen(audio_id, screen)
                start = time.perf_counter()
            position = index / fps
            remaining = start + position - time.perf_counter()
            if remaining > 0:
                time.sleep(remaining)
            elif remaining < -1 / fps and time.perf_counter() - last_send < 1 / fps:
                # Drop stale input during a temporary stall, without seeking the video decoder.
                skipped += 1
                continue
            last_send = time.perf_counter()
            mc.updateScreenBytes(screen, encoded)
            sent += 1
            if audio_id and int(position) > last_sync:
                last_sync = int(position)
                mc.audio.syncProgress(audio_id, position)
        if not sent:
            raise ValueError(tr("empty"))
        remaining = start + (sent + skipped) / fps - time.perf_counter()
        if remaining > 0:
            time.sleep(remaining)
        elapsed = time.perf_counter() - start
        print(tr("sent", sent=sent, elapsed=elapsed, rate=sent / elapsed, skipped=skipped))
    finally:
        frames.close()


def parse_size(text):
    try:
        width, height = (int(part) for part in text.lower().split("x"))
        if min(width, height) >= 2 and max(width, height) <= 4096 and width % 2 == height % 2 == 0:
            return width, height
    except ValueError:
        pass
    raise argparse.ArgumentTypeError(tr("bad_size"))


def main():
    parser = parser_for("video")
    parser.add_argument("file", type=Path, help=tr("file"))
    parser.add_argument("--screen", type=int, default=1, help=tr("screen"))
    parser.add_argument("--host", default="127.0.0.1", help=tr("host"))
    parser.add_argument("--port", type=int, default=4711, help=tr("port"))
    parser.add_argument("--fps", type=float, default=60, help=tr("fps"))
    parser.add_argument("--size", type=parse_size, help=tr("size"))
    parser.add_argument("--quality", type=int, default=4, help=tr("quality"))
    parser.add_argument("--chroma", choices=["420", "444"], help=tr("chroma"))
    parser.add_argument("--audio", action="store_true", help=tr("audio"))
    parser.add_argument("--hwaccel", choices=["auto", "videotoolbox", "d3d11va", "vaapi", "cuda"],
                        help=tr("hw"))
    args = parser.parse_args()
    if not 1 <= args.port <= 65535 or not -(2 ** 31) <= args.screen < 2 ** 31:
        parser.error(tr("check"))
    if not args.file.is_file():
        parser.error(tr("no_file"))
    args.file = args.file.resolve()
    if not 0 < args.fps <= 240 or not 2 <= args.quality <= 31:
        parser.error(tr("bad_values"))
    if not shutil.which("ffmpeg") or not shutil.which("ffprobe"):
        parser.error(tr("no_ffmpeg"))
    mc = None
    audio_id = None
    try:
        video, audio = probe(args.file)
        command, fps, size = video_command(args, video)
        mc = Minecraft(args.host, args.port)
        if not mc.connected or not mc.getScreenLocations(args.screen):
            raise RuntimeError(tr("connect", screen=args.screen))
        mode = tr("binary" if mc.supportsScreenFrames() else "legacy")
        print(tr("ready", width=size[0], height=size[1], fps=fps, mode=mode, screen=args.screen))
        if args.audio and audio:
            audio_id = "video_" + uuid.uuid4().hex
            prepare_audio(mc, args.file, audio, audio_id)
            # Wait for the upload and any earlier commands to finish on the server thread.
            if not mc.getScreenLocations(args.screen):
                raise RuntimeError(tr("no_screen"))
        play(mc, command, fps, args.screen, audio_id)
    except (OSError, ValueError, RuntimeError, subprocess.CalledProcessError) as exc:
        print(tr("failed", reason=exc), file=sys.stderr)
        return 1
    except KeyboardInterrupt:
        return 130
    finally:
        if mc is not None:
            try:
                if audio_id and mc.connected:
                    mc.audio.stop("@a", audio_id)
                    mc.audio.unload("@a", audio_id)
            except OSError:
                pass
            finally:
                mc.close()
    return 0


if __name__ == "__main__":
    sys.exit(main())
