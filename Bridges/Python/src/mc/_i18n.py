"""Console messages for the video player. No external dependencies."""
import argparse
import os
import sys

LANGUAGES = ("en", "zh-CN", "zh-HK", "zh-TW")


def normalize(value):
    name = value.split(".")[0].replace("_", "-").lower()
    if not name.startswith("zh"):
        return "en"
    if "hk" in name or "mo" in name:
        return "zh-HK"
    if "tw" in name or "hant" in name:
        return "zh-TW"
    return "zh-CN"


def default_language():
    for key in ("MCAPIBRIDGE_LANG", "LC_ALL", "LC_MESSAGES", "LANG"):
        if os.getenv(key):
            return normalize(os.environ[key])
    return "en"


_language = default_language()


def tr(key, **values):
    return MESSAGES[key][LANGUAGES.index(_language)].format(**values)


class Parser(argparse.ArgumentParser):
    def format_usage(self):
        return super().format_usage().replace("usage:", tr("usage") + " ", 1)

    def format_help(self):
        return super().format_help().replace("usage:", tr("usage") + " ", 1)

    def error(self, message):
        self.print_usage(sys.stderr)
        self.exit(2, tr("error") + "  " + message + "\n")


def parser_for(key):
    global _language
    early = argparse.ArgumentParser(add_help=False, allow_abbrev=False)
    early.add_argument("--lang", default=default_language())
    requested, _ = early.parse_known_args()
    _language = normalize(requested.lang)
    parser = Parser(description=tr(key), allow_abbrev=False, add_help=False)
    parser._positionals.title = tr("arguments")
    parser._optionals.title = tr("options")
    parser.add_argument("-h", "--help", action="help", help=tr("help"))
    parser.add_argument("--lang", choices=LANGUAGES, default=_language, help=tr("language"))
    return parser


# Each entry follows the order of LANGUAGES.
MESSAGES = {
    "language": (
        "interface language",
        "界面语言",
        "介面語言",
        "介面語言",
    ),
    "help": (
        "show this help and exit",
        "显示帮助并退出",
        "顯示説明並離開",
        "顯示說明並離開",
    ),
    "options": (
        "Options",
        "选项",
        "選項",
        "選項",
    ),
    "arguments": (
        "Arguments",
        "参数",
        "參數",
        "參數",
    ),
    "usage": (
        "Usage",
        "用法",
        "用法",
        "用法",
    ),
    "error": (
        "Error",
        "错误",
        "錯誤",
        "錯誤",
    ),
    "video": (
        "Play a local video on a registered MCAPIBridge screen with FFmpeg.",
        "通过 FFmpeg 在已注册的 MCAPIBridge 屏幕上播放本地视频。",
        "透過 FFmpeg 在已登記的 MCAPIBridge 螢幕上播放本機影片。",
        "透過 FFmpeg 在已註冊的 MCAPIBridge 螢幕上播放本機影片。",
    ),
    "file": (
        "local video file",
        "本地视频文件",
        "本機影片檔案",
        "本機影片檔案",
    ),
    "screen": (
        "registered screen ID (default 1)",
        "已注册的屏幕编号（默认 1）",
        "已登記的螢幕編號（預設 1）",
        "已註冊的螢幕編號（預設 1）",
    ),
    "host": (
        "bridge address (default 127.0.0.1)",
        "桥接服务地址（默认 127.0.0.1）",
        "橋接服務位址（預設 127.0.0.1）",
        "橋接服務位址（預設 127.0.0.1）",
    ),
    "port": (
        "TCP port (default 4711)",
        "TCP 端口（默认 4711）",
        "TCP 連接埠（預設 4711）",
        "TCP 連接埠（預設 4711）",
    ),
    "fps": (
        "frame rate cap up to 240 fps (default 60)",
        "帧率上限，最高 240 fps（默认 60）",
        "幀率上限，最高 240 fps（預設 60）",
        "影格率上限，最高 240 fps（預設 60）",
    ),
    "size": (
        "even dimensions, e.g. 1920x1080. Pad to preserve aspect ratio.",
        "输出尺寸，例如 1920x1080。宽高取偶数，保留比例并补黑边。",
        "輸出尺寸，例如 1920x1080。寬高取偶數，保留比例並補黑邊。",
        "輸出尺寸，例如 1920x1080。寬高取偶數，保留比例並補黑邊。",
    ),
    "quality": (
        "MJPEG quantizer, 2 to 31. Lower values improve quality.",
        "MJPEG 量化参数，范围 2 到 31。数值越小，画质越好。",
        "MJPEG 量化參數，範圍 2 到 31。數值越小，畫質越好。",
        "MJPEG 量化參數，範圍 2 到 31。數值越小，畫質越好。",
    ),
    "chroma": (
        "JPEG chroma sampling. Use 420 for video or 444 for fine colored text.",
        "JPEG 色度采样。视频建议 420，彩色小字建议 444。",
        "JPEG 色度採樣。影片建議 420，彩色小字建議 444。",
        "JPEG 色度採樣。影片建議 420，彩色小字建議 444。",
    ),
    "audio": (
        "preload mono audio and play it at the screen",
        "预加载单声道音频，在屏幕位置播放",
        "預載入單聲道音訊，在螢幕位置播放",
        "預載入單聲道音訊，在螢幕位置播放",
    ),
    "hw": (
        "optional FFmpeg hardware decoder",
        "可选的 FFmpeg 硬件解码器",
        "可選的 FFmpeg 硬件解碼器",
        "可選的 FFmpeg 硬體解碼器",
    ),
    "no_file": (
        "Video file does not exist.",
        "找不到视频文件。",
        "找不到影片檔案。",
        "找不到影片檔案。",
    ),
    "bad_values": (
        "Expected 0 < fps <= 240 and 2 <= quality <= 31.",
        "帧率须大于 0 且不超过 240，画质参数须在 2 到 31 之间。",
        "幀率須大於 0 且不超過 240，畫質參數須在 2 到 31 之間。",
        "影格率須大於 0 且不超過 240，畫質參數須在 2 到 31 之間。",
    ),
    "no_ffmpeg": (
        "Install FFmpeg with ffprobe on PATH.",
        "请安装 FFmpeg，并将 ffmpeg 和 ffprobe 加入 PATH。",
        "請安裝 FFmpeg，並將 ffmpeg 和 ffprobe 加入 PATH。",
        "請安裝 FFmpeg，並將 ffmpeg 和 ffprobe 加入 PATH。",
    ),
    "bad_size": (
        "Use even dimensions up to 4096, e.g. 1920x1080.",
        "请使用不超过 4096 的偶数宽高，例如 1920x1080。",
        "請使用不超過 4096 的偶數寬高，例如 1920x1080。",
        "請使用不超過 4096 的偶數寬高，例如 1920x1080。",
    ),
    "connect": (
        "Connect to a loaded world with registered screen {screen}.",
        "请检查桥接连接，确认世界已加载并已注册屏幕 {screen}。",
        "請檢查橋接連線，確認世界已載入並已登記螢幕 {screen}。",
        "請檢查橋接連線，確認世界已載入並已註冊螢幕 {screen}。",
    ),
    "binary": (
        "binary",
        "二进制",
        "二進制",
        "二進位",
    ),
    "legacy": (
        "legacy Base64",
        "旧版 Base64",
        "舊版 Base64",
        "舊版 Base64",
    ),
    "ready": (
        "{width}x{height} at {fps:.3f} fps, {mode}, screen {screen}",
        "{width}x{height}，{fps:.3f} fps，{mode}，屏幕 {screen}",
        "{width}x{height}，{fps:.3f} fps，{mode}，螢幕 {screen}",
        "{width}x{height}，{fps:.3f} fps，{mode}，螢幕 {screen}",
    ),
    "no_screen": (
        "The screen is no longer available.",
        "屏幕已不可用。",
        "螢幕已不可用。",
        "螢幕已不可用。",
    ),
    "failed": (
        "Playback failed. {reason}",
        "播放失败。{reason}",
        "播放失敗。{reason}",
        "播放失敗。{reason}",
    ),
    "sent": (
        "Sent {sent} frames in {elapsed:.2f}s ({rate:.2f} sent/s), skipped {skipped}.",
        "{elapsed:.2f} 秒内发送了 {sent} 帧（每秒 {rate:.2f} 帧），跳过 {skipped} 帧。",
        "{elapsed:.2f} 秒內發送了 {sent} 幀（每秒 {rate:.2f} 幀），跳過 {skipped} 幀。",
        "{elapsed:.2f} 秒內發送了 {sent} 影格（每秒 {rate:.2f} 影格），跳過 {skipped} 影格。",
    ),
    "no_video": (
        "No video stream found.",
        "未找到视频流。",
        "未找到影片串流。",
        "未找到影片串流。",
    ),
    "unknown_fps": (
        "Source frame rate is unavailable.",
        "无法读取片源帧率。",
        "無法讀取片源幀率。",
        "無法讀取片源影格率。",
    ),
    "range": (
        "Each output dimension must be between 2 and 4096 pixels.",
        "输出宽高须在 2 到 4096 像素之间。",
        "輸出寬高須在 2 到 4096 像素之間。",
        "輸出寬高須在 2 到 4096 像素之間。",
    ),
    "multipart": (
        "Invalid multipart JPEG stream.",
        "JPEG 分段数据格式无效。",
        "JPEG 分段資料格式無效。",
        "JPEG 分段資料格式無效。",
    ),
    "length": (
        "Invalid JPEG length. Reduce the size or quality.",
        "JPEG 长度无效。请降低分辨率或画质。",
        "JPEG 長度無效。請降低解像度或畫質。",
        "JPEG 長度無效。請降低解析度或畫質。",
    ),
    "invalid": (
        "Incomplete or invalid JPEG from FFmpeg.",
        "FFmpeg 输出的 JPEG 数据不完整或无效。",
        "FFmpeg 輸出的 JPEG 資料不完整或無效。",
        "FFmpeg 輸出的 JPEG 資料不完整或無效。",
    ),
    "source": (
        "FFmpeg could not read the video.",
        "FFmpeg 无法读取视频。",
        "FFmpeg 無法讀取影片。",
        "FFmpeg 無法讀取影片。",
    ),
    "pcm": (
        "Audio exceeds 128 MiB of PCM. Omit --audio or use a shorter clip.",
        "音频解码后超过 128 MiB。请省略 --audio 或使用较短的片段。",
        "音訊解碼後超過 128 MiB。請省略 --audio 或使用較短的片段。",
        "音訊解碼後超過 128 MiB。請省略 --audio 或使用較短的片段。",
    ),
    "no_audio": (
        "Could not extract audio.",
        "无法提取音轨。",
        "無法提取音軌。",
        "無法提取音軌。",
    ),
    "empty": (
        "FFmpeg returned no frames.",
        "FFmpeg 没有输出视频帧。",
        "FFmpeg 沒有輸出影片幀。",
        "FFmpeg 沒有輸出影片影格。",
    ),
    "check": (
        "Check the port and screen ID.",
        "请检查端口与屏幕编号。",
        "請檢查連接埠與螢幕編號。",
        "請檢查連接埠與螢幕編號。",
    ),
}
