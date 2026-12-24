"""Converts a video into the two files that the Vintage TV can play.

Minecraft can show pictures and play Ogg Vorbis sound, but it has nothing that can play a video. This script therefore makes

- src/main/resources/assets/electricitypower/tv/<name>.mjpeg, all pictures as JPEG files, one directly after the other
- src/main/resources/assets/electricitypower/sounds/tv/<name>.ogg, the sound

Run it from the root of the project. It needs ffmpeg and oggenc (on a Mac: brew install ffmpeg vorbis-tools):

    python3 tools/convert_tv_video.py ~/Downloads/PotatoJetpacks.mp4 potato_jetpacks --length 150.7

With --length, the rest of the video is cut off. The last 15 seconds of this one are only a grey screen without sound.

Instead of a file, it can also be a link. Together with --start, only the part that is needed is downloaded, and --louder
helps with the quiet sound of old movies. --crop removes black bars that are a part of the video. docs/blocks.md has the
commands for all movies on the TV and all cartoons on the VHS tapes.

Every video also needs an entry in TvVideo.java. Afterwards, run ./gradlew runData. Commit the two files, but not the
original video.
"""

import argparse
import re
import subprocess
import tempfile
from pathlib import Path

ASSETS = Path("src/main/resources/assets/electricitypower")

# The same number as in TvVideo.java.
FRAMES_PER_SECOND = 15
# The screen of the TV is 9 pixels wide and 7 high. The whole picture is visible, with black bars where it does not fit.
WIDTH = 288
HEIGHT = 224
# From 2 (best) to 31 (smallest file).
JPEG_QUALITY = 8
SOUND_RATE = 44100


def run(*command):
    subprocess.run([str(part) for part in command], check=True)


def convert_pictures(video, start, length, crop, output):
    """Returns how many pictures there are. The length is in seconds, or None for everything after the start."""
    cut = "" if crop is None else f"crop={crop},"
    end = [] if length is None else ["-t", str(length)]
    result = subprocess.run(
        ["ffmpeg", "-v", "error", "-stats", "-y", "-ss", str(start), "-i", video, "-an",
         # Videos from a DVD can have half pictures and pixels that are not square.
         "-vf", f"yadif=deint=interlaced,fps={FRAMES_PER_SECOND},{cut}scale=iw*sar:ih,setsar=1,"
                f"scale={WIDTH}:{HEIGHT}:force_original_aspect_ratio=decrease:flags=lanczos,"
                f"pad={WIDTH}:{HEIGHT}:-1:-1",
         "-c:v", "mjpeg", "-q:v", str(JPEG_QUALITY), *end, "-f", "mjpeg", str(output)],
        check=True, capture_output=True, text=True)
    return int(re.findall(r"frame=\s*(\d+)", result.stderr)[-1])


def convert_sound(video, start, louder, frames, output):
    """The sound is exactly as long as the pictures, so that both start again at the same time.

    It has only one channel: the game cannot make stereo sound quieter for players who are farther away.
    """
    samples = frames * SOUND_RATE // FRAMES_PER_SECOND
    with tempfile.TemporaryDirectory() as folder:
        wave = Path(folder) / "sound.wav"
        run("ffmpeg", "-v", "error", "-y", "-ss", start, "-t", samples / SOUND_RATE + 1, "-i", video, "-vn", "-ac", 1,
            # The length is counted in samples, so the sound needs its new rate before that.
            "-af", f"volume={louder}dB,aresample={SOUND_RATE},apad=whole_len={samples},atrim=end_sample={samples}",
            "-map_metadata", -1, "-c:a", "pcm_s16le", wave)
        # The serial number is random otherwise, and the file would be different every time.
        run("oggenc", "--quiet", "--quality", 4, "--serial", 1, "--output", output, wave)


def main():
    parser = argparse.ArgumentParser(description="Converts a video for the Vintage TV.")
    parser.add_argument("video", help="a file or a link")
    parser.add_argument("name", help="small letters, digits and _, for example potato_jetpacks")
    parser.add_argument("--start", type=float, default=0, help="the second of the video where it begins, for example 95.5")
    parser.add_argument("--length", type=float, help="how many seconds to keep, for example 150.7. Otherwise everything after the start")
    parser.add_argument("--louder", type=float, default=0, help="how many decibels to add to the sound, for example 6, or -6 for less")
    parser.add_argument("--crop", help="the width and height of the part in the middle to keep, for example 480:360")
    arguments = parser.parse_args()
    if not re.fullmatch(r"[a-z0-9_]+", arguments.name):
        parser.error("the name can only have small letters, digits and _")
    if arguments.crop is not None and not re.fullmatch(r"[0-9]+:[0-9]+", arguments.crop):
        parser.error("the part to keep needs a width and a height, for example 480:360")
    if arguments.start < 0:
        parser.error("the start cannot be before the beginning of the video")
    if arguments.length is not None and arguments.length <= 0:
        parser.error("the length has to be more than 0 seconds")

    pictures = ASSETS / "tv" / f"{arguments.name}.mjpeg"
    sound = ASSETS / "sounds" / "tv" / f"{arguments.name}.ogg"
    pictures.parent.mkdir(parents=True, exist_ok=True)
    sound.parent.mkdir(parents=True, exist_ok=True)
    frames = convert_pictures(arguments.video, arguments.start, arguments.length, arguments.crop, pictures)
    convert_sound(arguments.video, arguments.start, arguments.louder, frames, sound)
    print(f"{frames} pictures, {frames / FRAMES_PER_SECOND:.1f} seconds")
    for file in (pictures, sound):
        print(f"{file}: {file.stat().st_size / 1e6:.1f} MB")


if __name__ == "__main__":
    main()
