"""Converts a video into the two files that the Vintage TV can play.

Minecraft can show pictures and play Ogg Vorbis sound, but it has nothing that can play a video. This script therefore makes

- src/main/resources/assets/electricitypower/tv/<name>.mjpeg, all pictures as JPEG files, one directly after the other
- src/main/resources/assets/electricitypower/sounds/tv/<name>.ogg, the sound

Run it from the root of the project. It needs ffmpeg and oggenc (on a Mac: brew install ffmpeg vorbis-tools):

    python3 tools/convert_tv_video.py ~/Downloads/PotatoJetpacks.mp4 potato_jetpacks --length 150.7

With --length, the rest of the video is cut off. The last 15 seconds of this one are only a grey screen without sound.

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


def convert_pictures(video, length, output):
    """Returns how many pictures there are. The length is in seconds, or None for the whole video."""
    end = [] if length is None else ["-t", str(length)]
    result = subprocess.run(
        ["ffmpeg", "-v", "error", "-stats", "-y", "-i", str(video), "-an",
         "-vf", f"fps={FRAMES_PER_SECOND},scale={WIDTH}:{HEIGHT}:force_original_aspect_ratio=decrease:flags=lanczos,"
                f"pad={WIDTH}:{HEIGHT}:-1:-1",
         "-c:v", "mjpeg", "-q:v", str(JPEG_QUALITY), *end, "-f", "mjpeg", str(output)],
        check=True, capture_output=True, text=True)
    return int(re.findall(r"frame=\s*(\d+)", result.stderr)[-1])


def convert_sound(video, frames, output):
    """The sound is exactly as long as the pictures, so that both start again at the same time.

    It has only one channel: the game cannot make stereo sound quieter for players who are farther away.
    """
    samples = frames * SOUND_RATE // FRAMES_PER_SECOND
    with tempfile.TemporaryDirectory() as folder:
        wave = Path(folder) / "sound.wav"
        run("ffmpeg", "-v", "error", "-y", "-i", video, "-vn", "-ac", 1, "-ar", SOUND_RATE,
            "-af", f"apad=whole_len={samples},atrim=end_sample={samples}", "-map_metadata", -1, "-c:a", "pcm_s16le", wave)
        # The serial number is random otherwise, and the file would be different every time.
        run("oggenc", "--quiet", "--quality", 4, "--serial", 1, "--output", output, wave)


def main():
    parser = argparse.ArgumentParser(description="Converts a video for the Vintage TV.")
    parser.add_argument("video", type=Path)
    parser.add_argument("name", help="small letters, digits and _, for example potato_jetpacks")
    parser.add_argument("--length", type=float, help="how many seconds to keep, for example 150.7. Otherwise the whole video")
    arguments = parser.parse_args()
    if not re.fullmatch(r"[a-z0-9_]+", arguments.name):
        parser.error("the name can only have small letters, digits and _")
    if arguments.length is not None and arguments.length <= 0:
        parser.error("the length has to be more than 0 seconds")

    pictures = ASSETS / "tv" / f"{arguments.name}.mjpeg"
    sound = ASSETS / "sounds" / "tv" / f"{arguments.name}.ogg"
    pictures.parent.mkdir(parents=True, exist_ok=True)
    sound.parent.mkdir(parents=True, exist_ok=True)
    frames = convert_pictures(arguments.video, arguments.length, pictures)
    convert_sound(arguments.video, frames, sound)
    print(f"{frames} pictures, {frames / FRAMES_PER_SECOND:.1f} seconds")
    for file in (pictures, sound):
        print(f"{file}: {file.stat().st_size / 1e6:.1f} MB")


if __name__ == "__main__":
    main()
