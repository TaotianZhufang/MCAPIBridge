"""Play one file on all registered walls with the same ID and spatial audio.

python 28_ScreenShowVideoWithMultiScreens.py movie.mp4 --screen 1 --fps 60
The player selects the closest screen in each listener's dimension.
"""
import sys

from mc.video import main


if __name__ == "__main__":
    # Silent video files work too.
    sys.argv.insert(1, "--audio")
    raise SystemExit(main())
