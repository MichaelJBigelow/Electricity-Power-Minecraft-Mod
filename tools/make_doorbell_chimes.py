"""Makes the sounds that the Doorbell can play.

The results are src/main/resources/assets/electricitypower/sounds/doorbell/<name>.ogg. The script calculates three of them from
nothing but numbers. The fourth one is made of two recordings from the app Pretend Big Ben, see docs/blocks.md.

Run it from the root of the project. It needs ffmpeg and oggenc (on a Mac: brew install ffmpeg vorbis-tools):

    python3 tools/make_doorbell_chimes.py
    python3 tools/make_doorbell_chimes.py ../Pretend-Big-Ben/app/src/main/res/raw

Without the folder of the recordings, it leaves big_ben.ogg as it is. DoorbellChime.java has the length of every chime, so compare it with what
the script prints.
"""

import argparse
import array
import math
import random
import re
import subprocess
import tempfile
import wave
from pathlib import Path

SOUNDS = Path("src/main/resources/assets/electricitypower/sounds/doorbell")
RATE = 44100
# In LUFS. The same for all, so that no chime is louder than the others.
LOUDNESS = -16

# How the parts of a sound relate to its lowest one: (how much higher, how loud, how many seconds until it is almost silent).
# A metal bar that hangs freely has these heights. Its high parts are gone soon.
BAR = [(1, 1, 2.6), (2.756, 0.32, 0.9), (5.404, 0.12, 0.35)]
# A bar that is tuned like that of a vibraphone, which sounds softer.
SOFT_BAR = [(1, 1, 2.2), (4, 0.16, 0.7), (10, 0.03, 0.2)]
# A small bell of steel.
STEEL_BELL = [(1, 0.7, 0.9), (1.52, 0.5, 0.7), (2.31, 1, 0.8), (2.87, 0.5, 0.5), (4.12, 0.45, 0.35), (5.6, 0.2, 0.2)]

# The eight notes of half past, and one stroke of the hour.
BIG_BEN_CHIME = "big_ben_westminster_chime_pixabay_30.mp3"
BIG_BEN_STROKE = "big_ben_chime_pixabay_single_strike.mp3"
# When the stroke comes, in seconds. The last note is almost silent then.
BIG_BEN_STROKE_AT = 6.5


def strike(sound, start, height, parts, loudness=1.0, knock=0.0, rng=None):
    """Adds one stroke on a bar or bell. The knock is the noise of the hammer."""
    first = round(start * RATE)
    for ratio, part_loudness, seconds in parts:
        # 60 dB less at the end
        fading = math.log(1000) / seconds
        speed = 2 * math.pi * height * ratio / RATE
        for i in range(min(round(seconds * RATE), len(sound) - first)):
            # Without the short beginning, there would be a crack.
            rise = min(1, i / (0.001 * RATE))
            sound[first + i] += loudness * part_loudness * rise * math.exp(-fading * i / RATE) * math.sin(speed * i)
    if knock:
        for i in range(round(0.012 * RATE)):
            sound[first + i] += knock * rng.uniform(-1, 1) * math.exp(-i / (0.003 * RATE))


def silence(seconds):
    return array.array("d", bytes(8 * round(seconds * RATE)))


def ding_dong():
    """E and C, four semitones apart, like most doorbells with two bars."""
    sound = silence(3.2)
    rng = random.Random(1)
    strike(sound, 0, 659.26, BAR, knock=0.25, rng=rng)
    strike(sound, 0.6, 523.25, BAR, knock=0.25, rng=rng)
    return sound


def three_notes():
    """C, E and G, one after the other."""
    sound = silence(3)
    for start, height in ((0, 523.25), (0.32, 659.26), (0.64, 783.99)):
        strike(sound, start, height, SOFT_BAR)
    return sound


def electric_bell():
    """The hammer hits a steel bell 22 times a second, as long as the button is pressed: twice, like a visitor in a hurry."""
    sound = silence(2.8)
    rng = random.Random(3)
    for ring in (0, 1.0):
        for hit in range(15):
            # The hammer never hits quite the same.
            strike(sound, ring + hit / 22 + rng.uniform(0, 0.003), 1180, STEEL_BELL, loudness=rng.uniform(0.7, 1),
                   knock=0.3, rng=rng)
    return sound


def write_wave(sound, file):
    loudest = max(abs(value) for value in sound)
    with wave.open(str(file), "wb") as output:
        output.setnchannels(1)
        output.setsampwidth(2)
        output.setframerate(RATE)
        output.writeframes(array.array("h", (round(value / loudest * 0.8 * 32767) for value in sound)).tobytes())


def run(*command):
    subprocess.run([str(part) for part in command], check=True)


def join_big_ben(recordings, output):
    """The stroke of the hour comes right after the chime. In reality, there would be more notes and a longer break."""
    run("ffmpeg", "-v", "error", "-y", "-i", recordings / BIG_BEN_CHIME, "-i", recordings / BIG_BEN_STROKE, "-filter_complex",
        "[0:a]aformat=channel_layouts=mono[chime];"
        f"[1:a]aformat=channel_layouts=mono,adelay={round(BIG_BEN_STROKE_AT * 1000)}[stroke];"
        "[chime][stroke]amix=inputs=2:duration=longest:normalize=0[out]", "-map", "[out]", output)


def loudness(file):
    result = subprocess.run(["ffmpeg", "-hide_banner", "-nostats", "-i", str(file), "-af", "ebur128", "-f", "null", "-"],
                            check=True, capture_output=True, text=True)
    return float(re.findall(r"I:\s*(-?[\d.]+) LUFS", result.stderr)[-1])


def save(name, sound, folder):
    """The sound has only one channel: the game cannot make stereo sound quieter for players who are farther away."""
    even = folder / f"{name}.even.wav"
    run("ffmpeg", "-v", "error", "-y", "-i", sound, "-af",
        f"volume={LOUDNESS - loudness(sound):.2f}dB,aresample={RATE},alimiter=limit=0.9:level=false", "-ar", RATE, "-map_metadata", -1,
        "-fflags", "+bitexact", "-c:a", "pcm_s16le", even)
    with wave.open(str(even)) as file:
        seconds = file.getnframes() / RATE
    result = SOUNDS / f"{name}.ogg"
    # The serial number is random otherwise, and the file would be different every time.
    run("oggenc", "--quiet", "--quality", 3, "--serial", 1, "--output", result, even)
    print(f"{result}: {seconds:.1f} seconds, {result.stat().st_size / 1000:.0f} KB")


def main():
    parser = argparse.ArgumentParser(description="Makes the chimes of the Doorbell.")
    parser.add_argument("recordings", type=Path, nargs="?", help="the folder with the two recordings of Big Ben")
    arguments = parser.parse_args()

    SOUNDS.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory() as name:
        folder = Path(name)
        for chime in (ding_dong, three_notes, electric_bell):
            raw = folder / f"{chime.__name__}.wav"
            write_wave(chime(), raw)
            save(chime.__name__, raw, folder)
        if arguments.recordings:
            raw = folder / "big_ben.wav"
            join_big_ben(arguments.recordings, raw)
            save("big_ben", raw, folder)


if __name__ == "__main__":
    main()
