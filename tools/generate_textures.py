"""Draws the textures of the mod.

Run it from the root of the project after changing something here:

    python3 -m pip install pillow
    python3 tools/generate_textures.py

The result is the same every time. Commit the PNG files together with this script.
"""

import random
from pathlib import Path

from PIL import Image

OUTPUT = Path("src/main/resources/assets/electricitypower/textures")
SIZE = 16

COPPER = {"base": [(192, 107, 79), (200, 114, 85), (184, 101, 74), (205, 122, 92)],
          "light": (226, 146, 112), "dark": (140, 72, 52)}
STEEL = {"base": [(112, 116, 122), (118, 122, 128), (107, 111, 117), (122, 126, 132)],
         "light": (150, 154, 160), "dark": (74, 77, 83)}
PLASTIC = {"base": [(226, 223, 213), (230, 227, 218), (222, 219, 208)],
           "light": (246, 244, 237), "dark": (170, 166, 154)}
BLACK = (20, 20, 22)
WHITE = (240, 240, 240)

LETTERS = {"A": [".#.", "#.#", "###", "#.#", "#.#"],
           "D": ["##.", "#.#", "#.#", "#.#", "##."],
           "N": ["#..#", "##.#", "#.##", "#..#", "#..#"],
           "O": ["###", "#.#", "#.#", "#.#", "###"],
           "R": ["##.", "#.#", "##.", "#.#", "#.#"],
           "T": ["###", ".#.", ".#.", ".#.", ".#."]}

BOLT = ["....####",
        "...####.",
        "..####..",
        ".#####..",
        "########",
        "...####.",
        "..####..",
        "..###...",
        ".###....",
        ".##.....",
        "##......"]


def plate(material, seed):
    """A metal plate with a light edge at the top left and a dark edge at the bottom right."""
    rng = random.Random(seed)
    image = Image.new("RGBA", (SIZE, SIZE))
    for y in range(SIZE):
        for x in range(SIZE):
            put(image, x, y, rng.choice(material["base"]))
    for i in range(SIZE):
        put(image, i, 0, material["light"])
        put(image, 0, i, material["light"])
    for i in range(SIZE):
        put(image, i, SIZE - 1, material["dark"])
        put(image, SIZE - 1, i, material["dark"])
    return image


def put(image, x, y, color):
    image.putpixel((x, y), color + (255,))


def fill(image, x0, y0, x1, y1, color):
    """Fills a rectangle. Both corners are included."""
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            put(image, x, y, color)


def rivets(image, color, inset=2):
    far = SIZE - 1 - inset
    for x, y in ((inset, inset), (far, inset), (inset, far), (far, far)):
        put(image, x, y, color)


def creative_power_source():
    image = plate(COPPER, seed=4)
    rivets(image, (110, 55, 40))
    bolt = {(4 + x, 3 + y) for y, row in enumerate(BOLT) for x, cell in enumerate(row) if cell == "#"}
    for x, y in sorted(bolt):
        for neighbor in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
            if neighbor not in bolt:
                put(image, *neighbor, (92, 44, 32))
    for x, y in bolt:
        put(image, x, y, (255, 214, 64) if (x - 1, y) in bolt else (255, 240, 140))
    return image


def generator_side():
    image = plate(STEEL, seed=7)
    rivets(image, STEEL["dark"], inset=1)
    for y in (4, 7, 10):  # Cooling slots
        fill(image, 3, y, 12, y, (44, 46, 51))
        fill(image, 3, y + 1, 12, y + 1, STEEL["light"])
    return image


def generator_top():
    image = plate(STEEL, seed=8)
    rivets(image, STEEL["dark"], inset=1)
    fill(image, 4, 4, 11, 11, COPPER["dark"])
    fill(image, 5, 5, 10, 10, COPPER["base"][1])
    fill(image, 5, 5, 10, 5, COPPER["light"])
    fill(image, 7, 7, 8, 8, (60, 34, 26))
    return image


def generator_front(burning):
    image = plate(STEEL, seed=9)
    rivets(image, STEEL["dark"], inset=1)
    # A copper band above the fire box, with a lamp in it.
    fill(image, 3, 2, 12, 4, COPPER["base"][0])
    fill(image, 3, 2, 12, 2, COPPER["light"])
    fill(image, 3, 4, 12, 4, COPPER["dark"])
    put(image, 11, 3, (255, 214, 64) if burning else (74, 50, 40))
    # The fire box
    fill(image, 3, 6, 12, 13, (38, 39, 43))
    fill(image, 4, 7, 11, 12, (20, 20, 23))
    if burning:
        heights = [3, 5, 4, 6, 5, 3, 5, 2]
        for column, height in enumerate(heights):
            for level in range(height):
                color = (255, 236, 150) if level < height - 3 else (255, 170, 48) if level < height - 1 else (214, 84, 24)
                put(image, 4 + column, 12 - level, color)
    for x in (5, 8, 10):  # Grate
        fill(image, x, 7, x, 12, (58, 60, 66))
    return image


def outlet_side():
    image = plate(PLASTIC, seed=11)
    fill(image, 5, 5, 10, 10, COPPER["dark"])
    fill(image, 6, 6, 9, 9, COPPER["base"][1])
    fill(image, 6, 6, 9, 6, COPPER["light"])
    return image


def outlet_front(powered=False, overloaded=False):
    image = plate(PLASTIC, seed=12)
    # The cover plate
    fill(image, 3, 2, 12, 13, PLASTIC["dark"])
    fill(image, 3, 2, 11, 12, (244, 242, 234))
    # Two slots, the earth hole and an indicator
    fill(image, 5, 5, 5, 8, (48, 46, 44))
    fill(image, 9, 5, 9, 7, (48, 46, 44))
    fill(image, 7, 9, 8, 10, (48, 46, 44))
    if overloaded:
        # A second light at the top, so that the difference does not depend on the colour alone
        fill(image, 4, 3, 10, 3, (232, 40, 32))
        put(image, 10, 11, (232, 40, 32))
    else:
        put(image, 10, 11, (72, 208, 84) if powered else (112, 48, 44))
    return image


def lamp(lit):
    glass = [(255, 233, 150), (255, 240, 172), (255, 226, 132)] if lit else [(118, 104, 84), (126, 112, 91), (110, 97, 78)]
    image = plate({"base": glass, "light": COPPER["light"], "dark": COPPER["dark"]}, seed=13)
    # A copper frame, a glint on the glass and the filament
    for i in range(1, SIZE - 1):
        for x, y in ((i, 1), (1, i), (i, SIZE - 2), (SIZE - 2, i)):
            put(image, x, y, COPPER["base"][(x + y) % 4])
    fill(image, 3, 3, 5, 3, (255, 252, 228) if lit else (150, 136, 114))
    fill(image, 3, 3, 3, 5, (255, 252, 228) if lit else (150, 136, 114))
    filament = (255, 255, 246) if lit else (66, 54, 42)
    for x, y in ((5, 10), (6, 9), (6, 8), (7, 7), (8, 7), (9, 8), (9, 9), (10, 10), (5, 11), (10, 11)):
        put(image, x, y, filament)
    return image


def marker(circle, outline):
    """The circle on the sides where power gets in or out. It is as wide as the end of a wire: 8 pixels."""
    image = Image.new("RGBA", (SIZE, SIZE))
    half_widths = [2, 3, 4, 4, 4, 4, 3, 2]
    for row, half_width in enumerate(half_widths):
        y = 4 + row
        fill(image, 8 - half_width, y, 7 + half_width, y, outline)
        if 0 < row < 7:
            inner = min(half_width - 1, half_widths[row - 1], half_widths[row + 1])
            fill(image, 8 - inner, y, 7 + inner, y, circle["base"][row % 3])
    fill(image, 6, 5, 7, 5, circle["light"])
    put(image, 5, 6, circle["light"])
    fill(image, 8, 10, 9, 10, circle["dark"])
    put(image, 10, 9, circle["dark"])
    return image


def switch_side():
    image = plate(PLASTIC, seed=21)
    image.alpha_composite(marker(COPPER, WHITE))
    return image


def switch_front(on):
    image = plate(PLASTIC, seed=22)
    # The cover plate and the frame of the toggle
    fill(image, 3, 2, 12, 13, PLASTIC["dark"])
    fill(image, 3, 2, 11, 12, (244, 242, 234))
    fill(image, 5, 3, 9, 11, (120, 116, 108))
    # The toggle: up is on
    top = 4 if on else 7
    fill(image, 6, 4, 8, 10, (60, 58, 54))
    fill(image, 6, top, 8, top + 3, COPPER["base"][1])
    fill(image, 6, top, 8, top, COPPER["light"])
    fill(image, 6, top + 3, 8, top + 3, COPPER["dark"])
    put(image, 11, 3, (72, 208, 84) if on else (112, 48, 44))
    return image


def gate_side(outline):
    image = plate(STEEL, seed=31)
    if outline:
        image.alpha_composite(marker(COPPER, outline))
    return image


def gate_top(name, on):
    """Seen from above with the output at the top: an arrow there, the name, the supply (+) and the two signals."""
    image = plate(STEEL, seed=32)
    fill(image, 1, 5, 14, 11, (44, 46, 52))
    light = (255, 214, 92) if on else (92, 70, 40)
    fill(image, 7, 1, 8, 1, light)
    fill(image, 6, 2, 9, 2, light)
    fill(image, 5, 3, 10, 3, light)
    fill(image, 0, 7, 0, 9, COPPER["base"][3])
    fill(image, SIZE - 1, 7, SIZE - 1, 9, COPPER["base"][3])
    fill(image, 7, 12, 8, 15, COPPER["dark"])
    fill(image, 6, 13, 9, 14, COPPER["dark"])
    fill(image, 7, 13, 8, 14, COPPER["light"])
    x = (SIZE + 1 - sum(len(LETTERS[letter][0]) + 1 for letter in name)) // 2
    for letter in name:
        for dy, row in enumerate(LETTERS[letter]):
            for dx, pixel in enumerate(row):
                if pixel == "#":
                    put(image, x + dx, 6 + dy, (236, 236, 240))
        x += len(LETTERS[letter][0]) + 1
    return image


def booster_side():
    """A coil of copper around a dark core."""
    image = plate(STEEL, seed=41)
    fill(image, 3, 3, 12, 12, STEEL["dark"])
    for i in range(4, 12, 2):
        fill(image, i, 4, i, 11, COPPER["base"][1])
        put(image, i, 4, COPPER["light"])
        put(image, i, 11, COPPER["dark"])
    rivets(image, STEEL["dark"], inset=1)
    return image


def wrench():
    """An open-ended wrench that points to the top right, with a copper grip."""
    image = Image.new("RGBA", (SIZE, SIZE))
    metal, grip = set(), set()
    for y in range(SIZE):
        for x in range(SIZE):
            along, across = (x - y + 9) / 2, (x + y - 15) / 2  # From the middle of the grip's end towards the jaw
            if (x - 11) ** 2 + (y - 4) ** 2 <= 12 and not (along > 7.5 and abs(across) < 1):
                metal.add((x, y))
            elif -2 <= along <= 6 and abs(across) <= 0.5:
                (grip if along < 2 else metal).add((x, y))
    for pixels, material in ((metal, STEEL), (grip, COPPER)):
        for x, y in sorted(pixels):
            shape = metal | grip
            lit = (x - 1, y) not in shape or (x, y - 1) not in shape
            shaded = (x + 1, y) not in shape or (x, y + 1) not in shape
            put(image, x, y, material["light"] if lit else material["dark"] if shaded else material["base"][0])
    return image


BLOCK_TEXTURES = {
    "marker_copper_black": lambda: marker(COPPER, BLACK),
    "marker_copper_white": lambda: marker(COPPER, WHITE),
    "marker_gray_white": lambda: marker(STEEL, WHITE),
    "creative_power_source": creative_power_source,
    "coal_generator_side": generator_side,
    "coal_generator_top": generator_top,
    "coal_generator_front": lambda: generator_front(burning=False),
    "coal_generator_front_on": lambda: generator_front(burning=True),
    "booster_side": booster_side,
    "booster_front": lambda: gate_side(outline=WHITE),
    "booster_back": lambda: gate_side(outline=BLACK),
    "gate_front": lambda: gate_side(outline=WHITE),
    "gate_side": lambda: gate_side(outline=BLACK),
    "gate_bottom": lambda: gate_side(outline=None),
    "not_gate_top": lambda: gate_top("NOT", on=False),
    "not_gate_top_on": lambda: gate_top("NOT", on=True),
    "and_gate_top": lambda: gate_top("AND", on=False),
    "and_gate_top_on": lambda: gate_top("AND", on=True),
    "or_gate_top": lambda: gate_top("OR", on=False),
    "or_gate_top_on": lambda: gate_top("OR", on=True),
    "switch_side": switch_side,
    "switch_front": lambda: switch_front(on=False),
    "switch_front_on": lambda: switch_front(on=True),
    "outlet_side": outlet_side,
    "outlet_front": outlet_front,
    "outlet_front_on": lambda: outlet_front(powered=True),
    "outlet_front_overloaded": lambda: outlet_front(overloaded=True),
    "lamp": lambda: lamp(lit=False),
    "lamp_on": lambda: lamp(lit=True),
}


ITEM_TEXTURES = {
    "wrench": wrench,
}


def main():
    for folder, textures in (("block", BLOCK_TEXTURES), ("item", ITEM_TEXTURES)):
        (OUTPUT / folder).mkdir(parents=True, exist_ok=True)
        for name, draw in textures.items():
            draw().save(OUTPUT / folder / f"{name}.png", optimize=True)
    print(f"Wrote {len(BLOCK_TEXTURES) + len(ITEM_TEXTURES)} textures to {OUTPUT}")


if __name__ == "__main__":
    main()
