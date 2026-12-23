"""Converts a recording into the file that the Vintage Radio can play.

The result is src/main/resources/assets/electricitypower/sounds/radio/<name>.ogg. All recordings get about the same volume.
Several files, such as the two sides of a record, become one recording with a short break in between.

Run it from the root of the project. It needs ffmpeg and oggenc (on a Mac: brew install ffmpeg vorbis-tools):

    python3 tools/convert_radio_recording.py night_before_christmas side1.mp3 side2.mp3

Every recording also needs an entry in RadioProgram.java, with the length that the script prints, and a title in
ModLanguageProvider.java. Afterwards, run ./gradlew runData. Only add recordings that are in the public domain, and write down
in docs/blocks.md where they come from.
"""

import argparse
import math
import re
import subprocess
import tempfile
import wave
from pathlib import Path

SOUNDS = Path("src/main/resources/assets/electricitypower/sounds/radio")

# Records from the 1920s have nothing but noise above 7000 Hz, so a higher rate would only make the file larger.
SOUND_RATE = 22050
# Removes scratches as well. They are often louder than the music.
FILTER = "highpass=f=70,lowpass=f=7000,adeclick"
# In LUFS.
LOUDNESS = -18
BREAK_SECONDS = 1


def run(*command):
    subprocess.run([str(part) for part in command], check=True)


def loudness(recording):
    result = subprocess.run(["ffmpeg", "-hide_banner", "-nostats", "-i", str(recording), "-af", "ebur128", "-f", "null", "-"],
                            check=True, capture_output=True, text=True)
    return float(re.findall(r"I:\s*(-?[\d.]+) LUFS", result.stderr)[-1])


def to_wave(recording, output):
    """The sound has only one channel: the game cannot make stereo sound quieter for players who are farther away."""
    clean = output.with_suffix(".clean.wav")
    run("ffmpeg", "-v", "error", "-y", "-i", recording, "-vn", "-ac", 1, "-af", FILTER, clean)
    # The limiter only touches the few peaks that would be too loud now.
    run("ffmpeg", "-v", "error", "-y", "-i", clean, "-af",
        f"volume={LOUDNESS - loudness(clean):.2f}dB,aresample={SOUND_RATE},alimiter=limit=0.8:level=false", "-ar", SOUND_RATE, "-map_metadata", -1,
        "-c:a", "pcm_s16le", output)


def join(parts, output):
    """Returns the length in whole seconds. The end is filled with silence, so that the length is exact."""
    sound = bytearray()
    for part in parts:
        if sound:
            sound += bytes(2 * SOUND_RATE * BREAK_SECONDS)
        with wave.open(str(part)) as file:
            sound += file.readframes(file.getnframes())
    seconds = math.ceil(len(sound) / (2 * SOUND_RATE))
    sound += bytes(2 * SOUND_RATE * seconds - len(sound))
    with wave.open(str(output), "wb") as file:
        file.setnchannels(1)
        file.setsampwidth(2)
        file.setframerate(SOUND_RATE)
        file.writeframes(bytes(sound))
    return seconds


def main():
    parser = argparse.ArgumentParser(description="Converts a recording for the Vintage Radio.")
    parser.add_argument("name", help="small letters, digits and _, for example night_hawk_blues")
    parser.add_argument("recordings", type=Path, nargs="+")
    arguments = parser.parse_args()
    if not re.fullmatch(r"[a-z0-9_]+", arguments.name):
        parser.error("the name can only have small letters, digits and _")

    SOUNDS.mkdir(parents=True, exist_ok=True)
    result = SOUNDS / f"{arguments.name}.ogg"
    with tempfile.TemporaryDirectory() as folder:
        parts = []
        for number, recording in enumerate(arguments.recordings):
            parts.append(Path(folder) / f"{number}.wav")
            to_wave(recording, parts[-1])
        joined = Path(folder) / "joined.wav"
        seconds = join(parts, joined)
        # The serial number is random otherwise, and the file would be different every time.
        run("oggenc", "--quiet", "--quality", 1, "--serial", 1, "--output", result, joined)
    print(f"{result}: {seconds} seconds, {result.stat().st_size / 1e6:.1f} MB")


if __name__ == "__main__":
    main()
