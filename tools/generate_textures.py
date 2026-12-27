"""Draws the textures of the mod.

Run it from the root of the project after changing something here:

    python3 -m pip install pillow
    python3 tools/generate_textures.py

The result is the same every time. Commit the PNG files together with this script.
"""

import json
import math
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
ENAMEL = {"base": [(232, 235, 238), (236, 239, 242), (228, 231, 235)],
          "light": (250, 251, 252), "dark": (166, 172, 180)}
WALNUT = {"base": [(74, 48, 34), (80, 53, 38), (69, 44, 31)],
          "light": (104, 71, 50), "dark": (50, 32, 23)}
HONEY = {"base": [(168, 98, 46), (175, 104, 50), (161, 92, 42), (171, 101, 48)],
         "light": (208, 140, 78), "dark": (108, 58, 28)}
CREAM = {"base": [(222, 212, 184)], "light": (240, 232, 208), "dark": (158, 146, 116)}
MAHOGANY = {"base": [(98, 50, 32), (104, 54, 35), (92, 46, 30)], "light": (142, 82, 54), "dark": (62, 30, 20)}
BRASS = {"base": [(200, 158, 74)], "light": (244, 214, 138), "dark": (124, 90, 34)}
ZINC = {"base": [(166, 171, 176), (171, 176, 181), (161, 166, 171)],
        "light": (202, 206, 210), "dark": (118, 123, 129)}
REDSTONE = {"base": [(150, 24, 18), (158, 28, 20), (142, 20, 15)],
            "light": (194, 62, 50), "dark": (98, 12, 8)}
REDSTONE_ON = {"base": [(238, 42, 28), (246, 50, 34), (230, 34, 22)],
               "light": (255, 158, 138), "dark": (184, 20, 12)}
BRISTLES = {"base": [(214, 190, 142)], "light": (236, 216, 172), "dark": (168, 142, 98)}
PAINT = {"base": [(64, 126, 214)], "light": (112, 170, 240), "dark": (40, 86, 158)}
BRONZE = {"base": [(62, 46, 40), (67, 50, 43), (57, 42, 37), (71, 53, 46)],
          "light": (98, 76, 64), "dark": (38, 28, 25)}
BLACK = (20, 20, 22)
WHITE = (240, 240, 240)
HAZARD_YELLOW = (232, 184, 32)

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


def creative_power_source(connected=True):
    """The bolt shows that power comes out. Without it, the face is disabled."""
    image = plate(COPPER, seed=4)
    rivets(image, (110, 55, 40))
    if not connected:
        return image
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
    image.alpha_composite(marker(COPPER, WHITE))
    return image


def generator_top():
    image = plate(STEEL, seed=8)
    rivets(image, STEEL["dark"], inset=1)
    image.alpha_composite(marker(COPPER, WHITE))
    return image


def generator_front(turn=None):
    """The fire box behind its grate. While the generator burns, turn goes from 0 to 1 for one round of the flames."""
    image = plate(STEEL, seed=9)
    rivets(image, STEEL["dark"], inset=1)
    # A copper band above the fire box, with a lamp in it.
    fill(image, 3, 2, 12, 4, COPPER["base"][0])
    fill(image, 3, 2, 12, 2, COPPER["light"])
    fill(image, 3, 4, 12, 4, COPPER["dark"])
    put(image, 11, 3, (74, 50, 40) if turn is None else (255, 214, 64))
    # The fire box
    fill(image, 3, 6, 12, 13, (38, 39, 43))
    fill(image, 4, 7, 11, 12, (20, 20, 23))
    if turn is not None:
        heights = [3, 4, 4, 5, 4, 3, 4, 2]
        for column, middle in enumerate(heights):
            # Two waves of different speed, so that the columns do not all rise and fall together
            flicker = (math.sin(2 * math.pi * (2 * turn + column * 0.37))
                       + 0.7 * math.sin(2 * math.pi * (3 * turn + column * 0.61)))
            height = min(6, max(1, round(middle + flicker)))
            for level in range(height):
                color = (255, 236, 150) if level < height - 3 else (255, 170, 48) if level < height - 1 else (214, 84, 24)
                put(image, 4 + column, 12 - level, color)
    for x in (5, 8, 10):  # Grate
        fill(image, x, 7, x, 12, (58, 60, 66))
    return image


def reactor_housing(seed):
    """Dark steel between two strips with black and yellow stripes."""
    image = plate(SLATE, seed)
    for y in (1, 2, 13, 14):
        for x in range(1, SIZE - 1):
            put(image, x, y, HAZARD_YELLOW if (x + y) % 4 < 2 else BLACK)
    return image


def reactor_side():
    image = reactor_housing(seed=221)
    image.alpha_composite(marker(COPPER, WHITE))
    return image


def reactor_top():
    image = plate(SLATE, seed=222)
    rivets(image, SLATE["light"], inset=1)
    image.alpha_composite(marker(COPPER, WHITE))
    return image


REACTOR_SIZE = 32  # Twice as many pixels as usual, so that the window is round.


def reactor_front(turn=None):
    """A round window with the sign for radiation. While the reactor runs, turn goes from 0 to 1 for one pulse of its glow."""
    image = reactor_housing(seed=223).resize((REACTOR_SIZE, REACTOR_SIZE), Image.Resampling.NEAREST)
    middle = (REACTOR_SIZE - 1) / 2
    pulse = 0 if turn is None else 0.5 - 0.5 * math.cos(2 * math.pi * turn)
    for y in range(REACTOR_SIZE):
        for x in range(REACTOR_SIZE):
            dx, dy = x - middle, y - middle
            radius = math.hypot(dx, dy)
            if radius >= 12:
                continue
            # Three blades, one of them at the bottom
            angle = math.degrees(math.atan2(dy, dx)) % 120
            is_sign = radius < 1.8 or 3.2 < radius < 8.6 and 0 <= (angle - 90 + 30) % 120 < 60
            if radius >= 10.4:
                color = STEEL["light"] if dx + dy < 0 else STEEL["dark"]
            elif turn is None:
                color = (150, 128, 34) if is_sign else (28, 34, 30)
            elif is_sign:
                color = (18, 44, 20)
            else:
                strength = (1 - radius / 14) * (0.75 + 0.25 * pulse)
                color = tuple(round(low + (high - low) * strength) for low, high in zip((26, 120, 34), (206, 255, 150)))
            put(image, x, y, color)
    return image


RUBBER = {"base": [(236, 194, 44), (231, 188, 39), (240, 200, 51)], "light": (255, 226, 108), "dark": (178, 134, 24)}
VISOR = {"base": [(44, 58, 66)], "light": (142, 180, 194), "dark": (26, 34, 40)}
TAPE = {"base": [(168, 172, 178)], "light": (206, 210, 214), "dark": (112, 116, 124)}
GLOVE = {"base": [(44, 46, 52), (40, 42, 48)], "light": (74, 78, 86), "dark": (24, 25, 29)}


def unfold(image, corner, size, paint, seed):
    """Paints the six sides of a box where the models of the game look for them. paint gets the name of a side, a pixel on it
    and its size, and returns a material and which of its colors to use, or None to leave the pixel out."""
    rng = random.Random(seed)
    (u, v), (width, height, depth) = corner, size
    sides = {"top": (depth, 0, width, depth), "bottom": (depth + width, 0, width, depth), "right": (0, depth, depth, height),
             "front": (depth, depth, width, height), "left": (depth + width, depth, depth, height),
             "back": (2 * depth + width, depth, width, height)}
    for side, (left, top, columns, rows) in sides.items():
        for y in range(rows):
            for x in range(columns):
                painted = paint(side, x, y, columns, rows)
                if painted:
                    material, shade = painted
                    put(image, u + left + x, v + top + y, rng.choice(material["base"]) if shade == "base" else material[shade])


def hazmat_cloth(x, y, columns, rows):
    """Yellow rubber with a light upper edge, and a seam at the lower one."""
    return RUBBER, "light" if y == 0 and rows > 2 else "dark" if y == rows - 1 and rows > 2 else "base"


def hazmat_hood(side, x, y, columns, rows):
    if side == "bottom":
        return None
    if side == "front":
        inside = 1 <= x <= columns - 2
        if inside and 2 <= y <= 4:
            return VISOR, "light" if x + y in (4, 5) else "dark" if y == 2 else "base"
        if y in (1, 5) or not inside and 2 <= y <= 4:
            return GLOVE, "base"
        if y >= 6 and abs(x - (columns - 1) / 2) < 1.5:  # The filter that the player breathes through
            return TAPE, "light" if y == 6 else "dark"
    return hazmat_cloth(x, y, columns, rows)


def hazmat_jacket(side, x, y, columns, rows):
    if side == "front" and y < rows - 2 and x in (columns // 2 - 1, columns // 2):  # The zipper, and its cover
        return (TAPE, "dark" if y % 2 else "base") if x == columns // 2 else (RUBBER, "dark")
    if side == "front" and rows >= 12 and 3 <= y <= 4 and columns - 3 <= x <= columns - 2:  # A badge
        return GLOVE, "dark"
    if side == "back" and 2 <= y <= rows - 5 and 2 <= x <= columns - 3:  # The air tank
        return TAPE, "light" if x == 2 else "dark" if x == columns - 3 or y == rows - 5 else "base"
    if side not in ("top", "bottom") and y == rows - 2:
        return GLOVE, "base"
    return hazmat_cloth(x, y, columns, rows)


def hazmat_sleeve(side, x, y, columns, rows):
    glove = max(1, rows // 4)
    if side == "bottom" or side != "top" and y >= rows - glove:
        return GLOVE, "light" if side != "bottom" and y == rows - glove and rows > 6 else "base"
    if side != "top" and y == rows - glove - 1:
        return TAPE, "base"
    return hazmat_cloth(x, y, columns, rows)


def hazmat_leg(side, x, y, columns, rows):
    if side == "bottom":
        return RUBBER, "dark"
    if side == "front" and rows >= 12 and 4 <= y <= 6 and 0 < x < columns - 1:  # The knee
        return RUBBER, "dark" if y == 6 else "light"
    return hazmat_cloth(x, y, columns, rows)


def hazmat_waist(side, x, y, columns, rows):
    if side in ("top", "bottom") or y < rows - 5:
        return None
    return (GLOVE, "base") if y == rows - 5 else (RUBBER, "base")


def hazmat_boot(side, x, y, columns, rows):
    if side == "top" and rows > 3 or side not in ("top", "bottom") and y < rows - 5:
        return None
    if side not in ("top", "bottom") and rows > 1 and y == rows - 5:
        return TAPE, "base"
    return GLOVE, "dark" if side == "bottom" or rows > 1 and y == rows - 1 else "base"


def hazmat_suit():
    """The hood, the jacket and the boots on a player."""
    image = Image.new("RGBA", (64, 32))
    unfold(image, (0, 0), (8, 8, 8), hazmat_hood, seed=231)
    unfold(image, (16, 16), (8, 12, 4), hazmat_jacket, seed=232)
    unfold(image, (40, 16), (4, 12, 4), hazmat_sleeve, seed=233)
    unfold(image, (0, 16), (4, 12, 4), hazmat_boot, seed=234)
    return image


def hazmat_suit_pants():
    """The pants on a player. They are thinner than the rest, so the game wants them in a picture of their own."""
    image = Image.new("RGBA", (64, 32))
    unfold(image, (0, 16), (4, 12, 4), hazmat_leg, seed=235)
    unfold(image, (16, 16), (8, 12, 4), hazmat_waist, seed=236)
    return image


def hazmat_suit_baby():
    """All parts on a small mob, for example a zombie that has picked them up."""
    image = Image.new("RGBA", (64, 64))
    unfold(image, (0, 0), (9, 8, 8), hazmat_hood, seed=237)
    unfold(image, (0, 17), (6, 5, 3), hazmat_jacket, seed=238)
    for corner in ((30, 17), (30, 25)):
        unfold(image, corner, (2, 5, 3), hazmat_sleeve, seed=239)
    for corner in ((18, 17), (18, 24)):
        unfold(image, corner, (3, 4, 3), hazmat_leg, seed=240)
    for corner in ((0, 25), (0, 29)):
        unfold(image, corner, (3, 1, 3), hazmat_boot, seed=241)
    unfold(image, (0, 36), (6, 2, 3), hazmat_waist, seed=242)
    return image


HAZMAT_ICONS = {
    "hood": ["....oooooooo....",
             "...olllyyyyyo...",
             "..ollyyyyyyydo..",
             "..olyyyyyyyydo..",
             "..oggggggggggo..",
             "..ogvvwwvvvvgo..",
             "..ogvwwvvvvvgo..",
             "..ogwwvvvvvvgo..",
             "..oggggggggggo..",
             "..olyyttttyydo..",
             "..olyytTTtyydo..",
             "...oyyyttyydo...",
             "....oooooooo...."],
    "jacket": ["..oooo....oooo..",
               ".ollyyooooyyydo.",
               "ollyyyyyyyyyyydo",
               "olyyyyydtyyyyydo",
               "olyyyyydTybbyydo",
               "olyoyyydtybboydo",
               "otoolyydTyydooto",
               "ogoolyydtyydoogo",
               ".o.olyydTyydo.o.",
               "...olyydtyydo...",
               "...oggggggggo...",
               "...olyydtyddo...",
               "....oooooooo...."],
    "pants": ["..oooooooooooo..",
              "..oggggggggggo..",
              "..ollyyyyyyydo..",
              "..olyyyyyyyydo..",
              "..olyyydoyyydo..",
              "..olyydooyyydo..",
              "..olyydooyyydo..",
              "..ollldoollldo..",
              "..oddddooddddo..",
              "..olyydooyyydo..",
              "..olyydooyyydo..",
              "..olyydooyyydo..",
              "..oddddooddddo..",
              "..oooooooooooo.."],
    "boots": ["..ooooo..ooooo..",
              "..olydo..olydo..",
              "..ottTo..ottTo..",
              "..ohggo..ohggo..",
              "..ohggo..ohggo..",
              ".oohggo..ohggoo.",
              "ohhgggo..ogggggo",
              "oggggbo..ogggbbo",
              "ooooooo..ooooooo"],
}


def hazmat_icon(part):
    colors = {"o": (52, 38, 12), "y": RUBBER["base"][0], "l": RUBBER["light"], "d": RUBBER["dark"], "g": GLOVE["base"][0],
              "h": GLOVE["light"], "b": GLOVE["dark"], "v": VISOR["base"][0], "w": VISOR["light"], "t": TAPE["base"][0],
              "T": TAPE["dark"]}
    image = Image.new("RGBA", (SIZE, SIZE))
    rows = HAZMAT_ICONS[part]
    top = (SIZE - len(rows)) // 2
    for y, row in enumerate(rows):
        for x, cell in enumerate(row):
            if cell != ".":
                put(image, x, top + y, colors[cell])
    return image


def outlet_side():
    image = plate(PLASTIC, seed=11)
    image.alpha_composite(marker(COPPER))
    return image


def outlet_front(powered=False, overloaded=False):
    image = plate(PLASTIC, seed=12)
    image.alpha_composite(outlet_cover(powered, overloaded))
    return image


def outlet_cover(powered=False, overloaded=False):
    """A small wall outlet close to the floor. In a wired copy, the vanilla block is around it."""
    image = Image.new("RGBA", (SIZE, SIZE))
    # The cover plate with its shadow
    fill(image, 5, 7, 10, 13, PLASTIC["dark"])
    fill(image, 5, 7, 9, 12, (250, 249, 244))
    # Two slots, the earth hole and an indicator
    fill(image, 6, 8, 6, 9, (48, 46, 44))
    fill(image, 8, 8, 8, 9, (48, 46, 44))
    put(image, 7, 11, (48, 46, 44))
    if overloaded:
        # A second light at the top, so that the difference does not depend on the colour alone
        fill(image, 5, 7, 9, 7, (232, 40, 32))
        put(image, 9, 12, (232, 40, 32))
    else:
        put(image, 9, 12, (72, 208, 84) if powered else (112, 48, 44))
    return image


def lamp_base():
    """The wood of the lamp, seen from above. The copper in the middle is the top of the knob."""
    rng = random.Random(14)
    image = Image.new("RGBA", (SIZE, SIZE))
    for y in range(SIZE):
        shade = rng.choice(WALNUT["base"])
        for x in range(SIZE):
            put(image, x, y, rng.choice(WALNUT["base"]) if rng.random() < 0.3 else shade)
    fill(image, 7, 7, 8, 8, COPPER["base"][1])
    put(image, 7, 7, COPPER["light"])
    return image


LAMP_GLASS = [(84, 48, 32), (104, 62, 38), (124, 78, 46), (142, 96, 58), (158, 114, 74)]
LAMP_GLASS_ON = [(196, 92, 30), (232, 134, 40), (250, 178, 66), (255, 214, 110), (255, 242, 178)]


def lamp(lit):
    """The whole lamp, seen from the side. Every part of the model shows the pixels at its own place."""
    image = lamp_base()
    # From the outside of the pattern to its middle
    glass = LAMP_GLASS_ON if lit else LAMP_GLASS
    fill(image, 4, 2, 11, 10, WALNUT["dark"])  # The frame of the shade
    fill(image, 4, 2, 4, 10, WALNUT["light"])
    for y in range(8):  # The panes form a stepped diamond, with darker panes in between
        for x in range(6):
            distance = int(abs(x - 2.5) + abs(y - 3.5)) - 1
            tone = 4 - max(0, distance) - (x + y) % 2
            put(image, 5 + x, 2 + y, glass[max(0, tone)])
    fill(image, 3, 1, 12, 1, WALNUT["light"])  # The lid
    for row in (0, 11, 12):  # The knob and the neck
        put(image, 7, row, COPPER["light"])
        put(image, 8, row, COPPER["dark"])
    fill(image, 5, 13, 10, 13, WALNUT["light"])  # The foot
    fill(image, 3, 14, 12, 14, WALNUT["light"])
    fill(image, 3, 15, 12, 15, WALNUT["dark"])
    return image


def floor_lamp_top(lit):
    """The upper half of the floor lamp, seen from the side: the shade of the lamp, only bigger."""
    image = lamp_base()
    glass = LAMP_GLASS_ON if lit else LAMP_GLASS
    fill(image, 3, 2, 12, 11, WALNUT["dark"])  # The frame of the shade
    fill(image, 3, 2, 3, 11, WALNUT["light"])
    for y in range(9):
        for x in range(8):
            distance = int((abs(x - 3.5) + abs(y - 4)) * 0.75) - 1
            tone = 4 - max(0, distance) - (x + y) % 2
            put(image, 4 + x, 2 + y, glass[max(0, tone)])
    fill(image, 2, 1, 13, 1, WALNUT["light"])  # The lid
    for row in (0, 12, 13, 14, 15):  # The knob and the pole
        put(image, 7, row, COPPER["light"])
        put(image, 8, row, COPPER["dark"])
    return image


def floor_lamp_bottom():
    """The lower half: the pole and the foot."""
    image = lamp_base()
    for row in range(13):
        put(image, 7, row, COPPER["light"])
        put(image, 8, row, COPPER["dark"])
    fill(image, 4, 13, 11, 13, WALNUT["light"])
    fill(image, 2, 14, 13, 14, WALNUT["light"])
    fill(image, 2, 15, 13, 15, WALNUT["dark"])
    return image


def floor_lamp_icon():
    image = Image.new("RGBA", (SIZE, SIZE))
    put(image, 7, 0, COPPER["light"])
    put(image, 8, 0, COPPER["dark"])
    fill(image, 4, 1, 11, 1, WALNUT["light"])  # The lid
    fill(image, 5, 2, 10, 7, WALNUT["dark"])  # The shade
    fill(image, 5, 2, 5, 7, WALNUT["light"])
    for y in range(5):
        for x in range(4):
            distance = int(abs(x - 1.5) + abs(y - 2))
            put(image, 6 + x, 2 + y, LAMP_GLASS_ON[max(0, 4 - distance - (x + y) % 2)])
    for row in range(8, 14):  # The pole
        put(image, 7, row, COPPER["light"])
        put(image, 8, row, COPPER["dark"])
    fill(image, 6, 14, 9, 14, WALNUT["light"])  # The foot
    fill(image, 4, 15, 11, 15, WALNUT["dark"])
    return image


def chandelier_metal():
    """Copper without an edge. The model cuts all metal parts out of it, and so does the one of the ceiling fan."""
    rng = random.Random(161)
    image = Image.new("RGBA", (SIZE, SIZE))
    for y in range(SIZE):
        for x in range(SIZE):
            put(image, x, y, rng.choice(COPPER["base"]))
    return image


def chandelier_top():
    """The plate at the ceiling with the marker of an input."""
    image = chandelier_metal()
    image.alpha_composite(marker(COPPER, BLACK))
    return image


def chandelier_candle():
    """The candle is in the top left corner, two pixels wide and high."""
    image = plate(CREAM, seed=162)
    fill(image, 0, 0, 0, 1, CREAM["light"])
    fill(image, 1, 0, 1, 1, CREAM["base"][0])
    return image


def chandelier_glass(lit):
    """A bulb is in the top left corner, three pixels wide and four high. Next to it is the drop below the hub."""
    glass = LAMP_GLASS_ON if lit else LAMP_GLASS
    image = Image.new("RGBA", (SIZE, SIZE), glass[2] + (255,))
    for y, tones in enumerate(("121", "242", "343", "121")):
        for x, tone in enumerate(tones):
            put(image, x, y, glass[int(tone)])
    for x, y, tone in ((4, 0, 3), (5, 0, 2), (4, 1, 2), (5, 1, 1)):
        put(image, x, y, glass[tone])
    return image


def ceiling_fan_top():
    image = plate(ENAMEL, seed=171)
    image.alpha_composite(marker(COPPER, BLACK))
    return image


def ceiling_fan_side():
    """Only the upper half of the block is there. A copper strip goes around it."""
    image = plate(ENAMEL, seed=172)
    fill(image, 0, 5, 15, 5, COPPER["base"][1])
    fill(image, 0, 6, 15, 6, COPPER["dark"])
    fill(image, 0, 7, 15, 7, ENAMEL["dark"])
    return image


def ceiling_fan_bottom():
    """A copper ring around the motor."""
    image = plate(ENAMEL, seed=173)
    fill(image, 3, 3, 12, 12, COPPER["dark"])
    fill(image, 3, 3, 11, 11, COPPER["light"])
    fill(image, 4, 4, 11, 11, COPPER["base"][0])
    return image


def ceiling_fan_blades():
    """One sheet for the moving parts: the hub in the first eight rows, a blade below it."""
    rng = random.Random(174)
    image = Image.new("RGBA", (32, 32))
    fill(image, 0, 0, 23, 7, COPPER["base"][1])
    fill(image, 0, 6, 23, 6, COPPER["light"])
    fill(image, 0, 7, 23, 7, COPPER["dark"])
    for y in range(8, 13):  # The grain goes along the blade
        for x in range(32):
            put(image, x, y, rng.choice(WALNUT["base"]))
    fill(image, 0, 12, 31, 12, WALNUT["light"])  # The narrow sides
    for x0 in (4, 16):  # The top and the bottom, with a copper bracket at the hub
        fill(image, x0, 8, x0 + 11, 8, WALNUT["light"])
        fill(image, x0, 11, x0 + 11, 11, WALNUT["dark"])
        fill(image, x0, 9, x0 + 2, 10, COPPER["base"][0])
    return image


def ceiling_fan_icon():
    """The fan from the side: the base above, the blades below."""
    image = Image.new("RGBA", (SIZE, SIZE))
    fill(image, 3, 3, 12, 6, ENAMEL["base"][0])
    fill(image, 3, 3, 12, 3, ENAMEL["light"])
    fill(image, 3, 6, 12, 6, COPPER["base"][1])
    fill(image, 6, 7, 9, 9, COPPER["base"][0])
    fill(image, 6, 7, 6, 9, COPPER["light"])
    fill(image, 9, 7, 9, 9, COPPER["dark"])
    fill(image, 0, 9, 5, 9, WALNUT["light"])
    fill(image, 0, 10, 5, 10, WALNUT["dark"])
    fill(image, 10, 9, 15, 9, WALNUT["light"])
    fill(image, 10, 10, 15, 10, WALNUT["dark"])
    fill(image, 4, 11, 7, 11, WALNUT["light"])  # A blade that points to the viewer
    fill(image, 3, 12, 6, 12, WALNUT["base"][1])
    fill(image, 3, 13, 5, 13, WALNUT["dark"])
    fill(image, 7, 10, 8, 10, COPPER["dark"])
    return image


def wall_lamp_metal():
    """Dark bronze. The model cuts all metal parts out of it."""
    rng = random.Random(111)
    image = Image.new("RGBA", (SIZE, SIZE))
    for y in range(SIZE):
        for x in range(SIZE):
            put(image, x, y, rng.choice(BRONZE["base"]))
    fill(image, 0, 0, SIZE - 1, 0, BRONZE["light"])
    fill(image, 0, SIZE - 1, SIZE - 1, SIZE - 1, BRONZE["dark"])
    return image


def wall_lamp_glass(lit):
    """Frosted glass. While the lamp is on, the bulb behind it is a white spot that fades to amber at the edges."""
    image = Image.new("RGBA", (32, 32))
    tones = ([(255, 253, 240), (255, 238, 186), (250, 210, 134), (232, 176, 96)] if lit else
             [(186, 176, 154), (178, 167, 145), (168, 157, 136), (156, 145, 125)])
    for y in range(32):
        for x in range(32):
            position = min(2.999, math.hypot(x - 15.5, (y - 16.5) * 0.85) / 19 * 3)
            low, part = int(position), position % 1
            put(image, x, y, tuple(round(a + (b - a) * part) for a, b in zip(tones[low], tones[low + 1])))
    return image


# One corner of the lattice: small square frames that share their edges, as columns and rows from the corner. The other corners
# are mirrored.
WALL_LAMP_KNOT = [(0, 0), (0, 1), (1, 1), (2, 1), (1, 2)]


def wall_lamp_lattice():
    """The metal pattern in front of the glass: a thin frame that connects a knot in every corner. The rest is transparent."""
    image = Image.new("RGBA", (32, 32))
    quarter = set()
    for column, row in WALL_LAMP_KNOT:
        x0, y0 = 1 + 3 * column, 1 + 3 * row
        quarter |= {(x0 + i, y) for i in range(4) for y in (y0, y0 + 3)} | {(x, y0 + i) for i in range(4) for x in (x0, x0 + 3)}
    for i in range(10, 16):  # The frame begins where the knot ends
        quarter |= {(i, 4), (4, i)}
    for i in range(4):  # Short bars hold the frame
        quarter |= {(13, i), (i, 13)}
    for x, y in quarter:
        for px, py in ((x, y), (31 - x, y), (x, 31 - y), (31 - x, 31 - y)):
            put(image, px, py, BRONZE["base"][0])
    return image


def uv_light_side():
    """Cooling slots in the upper half, like at the coal generator, and a thick lower edge around the tubes."""
    image = plate(STEEL, seed=101)
    rivets(image, STEEL["dark"], inset=1)
    for y in (3, 6):
        fill(image, 4, y, 11, y, (44, 46, 51))
        fill(image, 4, y + 1, 11, y + 1, STEEL["light"])
    fill(image, 1, 10, 14, 10, STEEL["dark"])
    fill(image, 1, 11, 14, 11, STEEL["light"])
    return image


def uv_light_top():
    """The marker of an input, because power only gets in here."""
    image = plate(STEEL, seed=103)
    image.alpha_composite(marker(COPPER, BLACK))
    return image


def uv_light_bottom(lit):
    """The rim, the reflector and three tubes. The model puts the tubes in front of the reflector."""
    image = plate(STEEL, seed=102)
    fill(image, 1, 1, 14, 14, (62, 92, 226) if lit else (52, 56, 74))
    for x in (3, 7, 11):
        if lit:
            fill(image, x - 1, 2, x + 2, 13, (92, 130, 255))
        fill(image, x, 2, x, 13, (206, 222, 255) if lit else (112, 116, 146))
        fill(image, x + 1, 2, x + 1, 13, (164, 192, 255) if lit else (90, 94, 122))
        for y in (2, 13):  # The sockets
            fill(image, x, y, x + 1, y, STEEL["light"])
    return image


def uv_light_glow():
    """The shaft of light below the tubes. It fades out towards the ground."""
    image = Image.new("RGBA", (SIZE, SIZE))
    for y in range(SIZE):
        for x in range(SIZE):
            image.putpixel((x, y), (84, 112, 255, round(84 * (1 - y / SIZE) ** 1.5)))
    return image


def recessed_light_side():
    """A can of steel with a band at the top and at the bottom. Power gets in and out on all sides but the bottom."""
    image = plate(STEEL, seed=201)
    rivets(image, STEEL["dark"], inset=1)
    for y in (3, 12):
        fill(image, 3, y, 12, y, STEEL["dark"])
    image.alpha_composite(marker(COPPER))
    return image


def recessed_light_top():
    image = plate(STEEL, seed=202)
    rivets(image, STEEL["dark"], inset=1)
    image.alpha_composite(marker(COPPER))
    return image


def recessed_light_bottom(lit):
    """A white trim around a round lens. The model puts the lens a little higher than the trim."""
    image = plate(ENAMEL, seed=203)
    # From the edge of the lens to its middle
    tones = ([(236, 196, 120), (252, 224, 160), (255, 240, 200), (255, 250, 232)] if lit else
             [(140, 144, 150), (168, 172, 176), (184, 187, 190), (196, 199, 201)])
    fill(image, 2, 2, 13, 13, ENAMEL["dark"])
    for y in range(2, 14):
        for x in range(2, 14):
            distance = math.hypot(x - 7.5, y - 7.5)
            if distance <= 6:
                put(image, x, y, tones[3 if distance < 2.6 else 2 if distance < 4 else 1 if distance < 5.2 else 0])
    return image


def teleporter_side():
    """Steel with a dark collar below the pad. Power only gets in, on all sides but the top."""
    image = plate(STEEL, seed=211)
    rivets(image, STEEL["dark"], inset=1)
    fill(image, 0, 0, 15, 2, SLATE["base"][1])
    fill(image, 0, 0, 15, 0, SLATE["light"])
    fill(image, 0, 3, 15, 3, SLATE["dark"])
    image.alpha_composite(marker(COPPER, BLACK))
    return image


def teleporter_bottom():
    image = plate(STEEL, seed=212)
    rivets(image, STEEL["dark"], inset=1)
    image.alpha_composite(marker(COPPER, BLACK))
    return image


TELEPORTER_SIZE = 32  # Twice as many pixels as usual, so that the circle is round.
TELEPORTER_RADIUS = 10.5


def teleporter_top():
    """A dark pad in a frame of steel, with a groove for the circle. The model puts the circle on top of it."""
    rng = random.Random(213)
    image = Image.new("RGBA", (TELEPORTER_SIZE, TELEPORTER_SIZE))
    last = TELEPORTER_SIZE - 1
    for y in range(TELEPORTER_SIZE):
        for x in range(TELEPORTER_SIZE):
            edge = min(x, y, last - x, last - y)
            if edge == 0:
                color = STEEL["light"] if min(x, y) == 0 else STEEL["dark"]
            elif edge == 1:
                color = STEEL["base"][1]
            elif edge == 2:
                color = SLATE["dark"]
            else:
                distance = abs(math.hypot(x - last / 2, y - last / 2) - TELEPORTER_RADIUS)
                color = SLATE["dark"] if distance < 2 else rng.choice(SLATE["base"])
            put(image, x, y, color)
    for x in (4, last - 4):
        for y in (4, last - 4):
            put(image, x, y, SLATE["light"])
    return image


def variable_piston_side():
    """The upper quarter is the plate. When the piston extends, the model only shows the rest on the block that stays."""
    image = plate(STEEL, seed=221)
    fill(image, 0, 0, 15, 3, COPPER["base"][0])
    rng = random.Random(222)
    for x in range(16):
        for y in range(1, 3):
            put(image, x, y, rng.choice(COPPER["base"]))
    fill(image, 0, 0, 15, 0, COPPER["light"])
    fill(image, 0, 3, 15, 3, COPPER["dark"])
    fill(image, 0, 4, 15, 4, STEEL["dark"])
    for x in (1, 14):
        for y in (6, 13):
            put(image, x, y, STEEL["dark"])
    image.alpha_composite(marker(COPPER, BLACK))
    return image


def variable_piston_top():
    """The plate that pushes."""
    image = plate(COPPER, seed=223)
    rivets(image, COPPER["dark"], inset=2)
    for i in range(4, 12):
        for x, y, color in ((i, 4, "dark"), (4, i, "dark"), (i, 11, "light"), (11, i, "light")):
            put(image, x, y, COPPER[color])
    return image


def variable_piston_top_sticky():
    """The same plate with slime on it."""
    image = variable_piston_top()
    rng = random.Random(226)
    slime = [(112, 178, 92), (104, 168, 85), (121, 188, 100)]
    for y in range(3, 13):
        for x in range(3, 13):
            if min(x, 15 - x) == 3 and min(y, 15 - y) == 3:
                continue
            put(image, x, y, rng.choice(slime))
    for x, y in ((5, 4), (6, 4), (4, 5), (9, 7), (6, 9)):
        put(image, x, y, (160, 219, 138))
    # Drops at the edge
    for x, y in ((2, 6), (2, 7), (8, 2), (13, 9), (10, 13), (6, 13), (12, 12)):
        put(image, x, y, (88, 148, 72))
    return image


def variable_piston_bottom():
    image = plate(STEEL, seed=224)
    rivets(image, STEEL["dark"], inset=1)
    image.alpha_composite(marker(COPPER, BLACK))
    return image


def variable_piston_inside():
    """Behind the plate, with a dark ring where the rod comes out."""
    image = plate(STEEL, seed=225)
    fill(image, 4, 4, 11, 11, STEEL["dark"])
    return image


def variable_piston_rod():
    """The models use the middle. Rings show how far it has moved."""
    image = Image.new("RGBA", (16, 16))
    for x in range(16):
        shade = STEEL["dark"] if x <= 5 or x >= 10 else STEEL["light"] if x in (6, 7) else STEEL["base"][3]
        for y in range(16):
            put(image, x, y, SLATE["base"][0] if y % 8 == 3 else shade)
    return image


def teleporter_circle(powered):
    """A ring of light with a soft glow around it. With power it is blue, and without it is red and much fainter."""
    core, halo, strength = ((176, 226, 255), (52, 138, 255), 1.0) if powered else ((255, 104, 84), (206, 34, 24), 0.55)
    image = Image.new("RGBA", (TELEPORTER_SIZE, TELEPORTER_SIZE))
    middle = (TELEPORTER_SIZE - 1) / 2
    for y in range(3, TELEPORTER_SIZE - 3):
        for x in range(3, TELEPORTER_SIZE - 3):
            radius = math.hypot(x - middle, y - middle)
            distance = abs(radius - TELEPORTER_RADIUS)
            ring = max(0.0, min(1.0, 1.6 - distance))
            glow = 0.55 * math.exp(-(distance / 2.2) ** 2)
            if radius < TELEPORTER_RADIUS:
                glow = max(glow, 0.16)
            color = tuple(round(h + (c - h) * ring) for c, h in zip(core, halo))
            image.putpixel((x, y), color + (round(255 * strength * max(ring, glow)),))
    return image


# Whether the pictures are drawn without the markers. See without_marker.
hides_markers = False


def without_marker(draw):
    """The same picture without its marker, for a face that was changed with the Config Tool. The game adds the new marker."""
    global hides_markers
    hides_markers = True
    try:
        return draw()
    finally:
        hides_markers = False


def marker(square, outline=None):
    """The square on the sides where power gets in or out: black outline in, white outline out, no outline both ways."""
    image = Image.new("RGBA", (SIZE, SIZE))
    if hides_markers:
        return image
    fill(image, 5, 5, 10, 10, outline or square["dark"])
    fill(image, 6, 6, 9, 9, square["base"][1])
    fill(image, 6, 6, 9, 6, square["light"])
    return image


def switch_side():
    image = plate(PLASTIC, seed=21)
    image.alpha_composite(marker(COPPER))
    return image


def switch_front(on):
    image = plate(PLASTIC, seed=22)
    image.alpha_composite(switch_cover(on))
    return image


def switch_cover(on):
    """Only the switch itself. In a wired copy, the vanilla block is around it."""
    image = Image.new("RGBA", (SIZE, SIZE))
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


def doorbell_end():
    """The top and the bottom. Only there, power gets in."""
    image = plate(PLASTIC, seed=23)
    image.alpha_composite(marker(COPPER, BLACK))
    return image


def doorbell_front(powered, pressed):
    image = plate(PLASTIC, seed=25)
    image.alpha_composite(doorbell_cover(powered, pressed))
    return image


def doorbell_cover(powered, pressed):
    """A narrow copper plate with a round button. In a wired copy, the vanilla block is around it."""
    image = Image.new("RGBA", (SIZE, SIZE))
    # The plate with its shadow, and a screw at both ends
    fill(image, 5, 2, 11, 14, COPPER["dark"])
    fill(image, 5, 2, 10, 13, COPPER["base"][1])
    fill(image, 5, 2, 10, 2, COPPER["light"])
    fill(image, 5, 2, 5, 13, COPPER["light"])
    fill(image, 7, 3, 8, 3, COPPER["dark"])
    fill(image, 7, 12, 8, 12, COPPER["dark"])
    # The ring around the button shines while there is power
    ring = (255, 206, 92) if powered else (74, 50, 40)
    fill(image, 6, 6, 9, 9, ring)
    fill(image, 7, 5, 8, 10, ring)
    # The button is darker while it is pressed
    fill(image, 7, 6, 8, 9, (176, 172, 162) if pressed else (244, 242, 234))
    fill(image, 7, 6, 8, 6, (120, 116, 108) if pressed else (255, 255, 255))
    return image


DIAL_STEPS = 10


def dial_angle(step):
    """The angle of a tick mark of the Dimmer Switch, clockwise from the top. The same as in the class Dial."""
    return math.radians((step - DIAL_STEPS / 2) * 30)


def dimmer_front(dial):
    """A cover plate with a knob, 2 pixels for each one of a normal texture. The tick marks up to the knob shine."""
    image = plate(PLASTIC, seed=23).resize((32, 32), Image.Resampling.NEAREST)
    fill(image, 3, 3, 28, 28, PLASTIC["dark"])
    fill(image, 3, 3, 27, 27, (244, 242, 234))
    middle = 15.5
    for y in range(32):
        for x in range(32):
            distance = math.hypot(x - middle, y - middle)
            if distance <= 7.2:
                lit = x + y < 2 * middle
                put(image, x, y, (92, 89, 83) if distance > 6.2 and lit else (38, 36, 34) if distance > 6.2 else (62, 60, 56))
    for step in range(DIAL_STEPS + 1):
        angle = dial_angle(step)
        x, y = round(middle + 10 * math.sin(angle)), round(middle - 10 * math.cos(angle))
        put(image, x, y, (226, 104, 32) if 0 < step <= dial else (150, 146, 136))
    angle = dial_angle(dial)
    for y in range(32):
        for x in range(32):
            along = (x - middle) * math.sin(angle) - (y - middle) * math.cos(angle)
            across = (x - middle) * math.cos(angle) + (y - middle) * math.sin(angle)
            if 1.5 <= along <= 6.6 and abs(across) <= 0.8:
                put(image, x, y, COPPER["light"])
    return image


def wire_end():
    """The cut end of a cable: a copper core inside of the insulation. Only the 4 pixels in the middle are used."""
    image = Image.new("RGBA", (SIZE, SIZE), (40, 42, 46, 255))
    fill(image, 7, 7, 8, 8, COPPER["base"][1])
    put(image, 7, 7, COPPER["light"])
    return image


def redstone_relay_end():
    image = plate(STEEL, seed=31)
    image.alpha_composite(marker(COPPER))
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


def redstone_converter():
    """Cooling slots at the top and at the bottom, and a cover in the middle. A marker takes the place of the cover."""
    image = plate(STEEL, seed=45)
    rivets(image, STEEL["dark"], inset=1)
    for y in (2, 13):
        fill(image, 4, y - 1, 11, y - 1, (44, 46, 51))
        fill(image, 4, y, 11, y, STEEL["light"])
    fill(image, 3, 3, 12, 12, STEEL["dark"])
    fill(image, 4, 4, 11, 11, STEEL["base"][1])
    fill(image, 4, 4, 11, 4, STEEL["light"])
    fill(image, 4, 4, 4, 11, STEEL["light"])
    for x, y in ((5, 5), (10, 5), (5, 10), (10, 10)):
        put(image, x, y, STEEL["dark"])
    return image


def redstone_relay_side(on):
    """A copper bar from one end to the other. It is broken while the relay is off."""
    image = plate(STEEL, seed=46)
    rivets(image, STEEL["dark"], inset=1)
    fill(image, 6, 0, 9, SIZE - 1, (44, 46, 51))
    for y0, y1 in ((0, 3), (12, 15)) if on else ((0, 1), (14, 15)):
        fill(image, 7, y0, 7, y1, COPPER["light"])
        fill(image, 8, y0, 8, y1, COPPER["base"][1])
    image.alpha_composite(marker(REDSTONE_ON if on else REDSTONE, BLACK))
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


def power_meter_box():
    """Galvanized sheet metal. The box is smaller than a block, so its edges are 2 pixels away from those of the texture."""
    image = plate(ZINC, seed=71)
    fill(image, 2, 2, 13, 2, ZINC["light"])
    fill(image, 2, 2, 2, 13, ZINC["light"])
    fill(image, 2, 13, 13, 13, ZINC["dark"])
    fill(image, 13, 2, 13, 13, ZINC["dark"])
    return image


METER_WHITE, METER_SILVER = (232, 234, 236), (190, 195, 201)


def power_meter_parts():
    """Two plain colors: white plastic on the left, and silver metal on the right."""
    image = Image.new("RGBA", (SIZE, SIZE), METER_WHITE + (255,))
    fill(image, SIZE // 2, 0, SIZE - 1, SIZE - 1, METER_SILVER)
    return image


METER_SIZE = 64  # The front of the meter has 4 pixels for each one of a normal texture.


def meter_disc(radius, color):
    """The pixels of a round picture in the middle of a block. The color depends on the distance from the middle."""
    image = Image.new("RGBA", (METER_SIZE, METER_SIZE))
    middle = (METER_SIZE - 1) / 2
    for y in range(METER_SIZE):
        for x in range(METER_SIZE):
            distance = math.hypot(x - middle, y - middle)
            if distance <= radius:
                image.putpixel((x, y), color(x, y, distance))
    return image


def power_meter_face():
    """The front of a residential power meter, without the writing on its display."""
    image = meter_disc(19.5, lambda x, y, distance: (METER_WHITE if distance < 18.5 else (196, 200, 205)) + (255,))
    # The display is 7 x 4 pixels of a normal texture. PowerMeterRenderer writes on it.
    fill(image, 17, 19, 46, 36, (150, 154, 158))
    fill(image, 17, 36, 46, 36, (250, 251, 252))
    fill(image, 18, 20, 45, 35, (158, 186, 172))
    fill(image, 18, 20, 45, 20, (122, 148, 136))
    fill(image, 18, 20, 18, 35, (122, 148, 136))
    # The light sensor, a screw, and the socket for the reading device of the power company
    fill(image, 40, 15, 41, 16, (70, 73, 78))
    fill(image, 22, 41, 23, 43, (58, 61, 66))
    for row, inset in enumerate((3, 2, 1, 1, 0, 0, 0)):
        fill(image, 35 + inset, 39 + row, 43 - inset, 39 + row, (104, 108, 114))
    for x, y in ((39, 40), (37, 43), (41, 43)):
        fill(image, x, y, x, y + 1, (30, 31, 34))
    return image


def power_meter_glass_front():
    """Clear glass with a bright edge and a reflection at the top left."""
    def color(x, y, distance):
        if distance > 20.5:
            return (226, 236, 246, 150)
        reflects = 16.5 < distance < 18.5 and x + y < 46 and abs(x - y) < 18
        return (255, 255, 255, 120) if reflects else (222, 234, 246, 14)
    return meter_disc(22, color)


def power_meter_glass():
    """The side of the glass, from the front at the top to the back at the bottom."""
    image = Image.new("RGBA", (SIZE, SIZE), (214, 226, 238, 88))
    for x in range(SIZE):
        for y in (0, 1, 2):
            image.putpixel((x, y), (236, 243, 250, 160))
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


def wire_tool():
    """A spool of copper wire on a dark grip. The end of the wire sticks out at the top right."""
    image = Image.new("RGBA", (SIZE, SIZE))
    for i in range(5):  # The grip
        for x, y, color in ((1 + i, 13 - i, STEEL["light"]), (2 + i, 14 - i, BLACK), (2 + i, 13 - i, STEEL["dark"])):
            put(image, x, y, color)
    for y in range(SIZE):  # The spool
        for x in range(SIZE):
            distance = (x - 9) ** 2 + (y - 6) ** 2
            if distance <= 2:
                put(image, x, y, STEEL["light"] if distance else BLACK)
            elif distance <= 26:
                rim = distance > 18
                lit = x - 9 + y - 6 < 0
                put(image, x, y, COPPER["light" if lit else "dark"] if rim else COPPER["base"][1 if (x + y) % 2 else 2])
    for x, y in ((13, 2), (14, 1), (15, 0)):  # The end of the wire
        put(image, x, y, COPPER["light"])
    return image


def config_tool():
    """A small device with two copper contacts at the top. Its screen shows the six sides of an unwrapped block."""
    image = Image.new("RGBA", (SIZE, SIZE))
    for x in (5, 10):  # The contacts
        fill(image, x, 0, x, 1, COPPER["light"])
    fill(image, 3, 2, 12, 15, STEEL["dark"])  # The body
    fill(image, 3, 2, 11, 14, STEEL["base"][1])
    fill(image, 3, 2, 11, 2, STEEL["light"])
    fill(image, 3, 2, 3, 14, STEEL["light"])
    fill(image, 4, 3, 11, 10, BLACK)  # The screen
    for x, y, color in ((6, 4, COPPER["light"]), (4, 6, WHITE), (6, 6, COPPER["light"]), (8, 6, WHITE), (10, 6, (110, 114, 120)),
                        (6, 8, (110, 114, 120))):
        fill(image, x, y, x + 1, y + 1, color)
    for x, color in ((5, COPPER["base"][1]), (7, WHITE), (9, (44, 46, 51))):  # The buttons
        fill(image, x, 12, x, 13, color)
    return image


def handbook():
    """A closed book, seen like the one of the game, with a copper cover, dark corners and a yellow bolt."""
    image = Image.new("RGBA", (SIZE, SIZE))
    fill(image, 2, 1, 13, 14, WALNUT["dark"])
    fill(image, 4, 12, 13, 13, CREAM["base"][0])  # The pages
    fill(image, 4, 13, 13, 13, CREAM["dark"])
    fill(image, 4, 1, 13, 11, COPPER["base"][0])  # The cover
    fill(image, 4, 1, 13, 1, COPPER["light"])
    fill(image, 13, 2, 13, 11, COPPER["dark"])
    fill(image, 4, 11, 13, 11, COPPER["dark"])
    fill(image, 3, 2, 3, 13, WALNUT["light"])  # The spine
    for x, y in ((12, 2), (13, 1), (12, 10), (13, 11)):
        put(image, x, y, WALNUT["base"][0])
    for y, row in enumerate(("..##", ".##.", "####", "..##", ".##.", ".#..")):
        for x, cell in enumerate(row):
            if cell == "#":
                put(image, 6 + x, 3 + y, (255, 214, 64))
    return image


def paintbrush():
    """A flat brush that points to the top right, with a copper band and wet paint at its tip."""
    image = Image.new("RGBA", (SIZE, SIZE))
    parts = {}
    for y in range(SIZE):
        for x in range(SIZE):
            along, across = (x - y + 15) / 2, (x + y - 15) / 2  # From the bottom left corner towards the tip
            width = 0.5 if along < 7 else 1.5 if along < 8 else 2.5 if along < 13.5 else 1.5
            if 1 <= along <= 14.5 and abs(across) <= width:
                parts[x, y] = (WALNUT if along < 8 else COPPER if along < 10 else BRISTLES if along < 12 else PAINT)
    for (x, y), material in parts.items():
        lit = (x - 1, y) not in parts or (x, y - 1) not in parts
        shaded = (x + 1, y) not in parts or (x, y + 1) not in parts
        put(image, x, y, material["light"] if lit else material["dark"] if shaded else material["base"][0])
    return image


def machine_side(material, seed, plug):
    """The side of a machine: cooling slots, or a plug if this side goes to the outlet."""
    image = plate(material, seed)
    if plug:
        fill(image, 4, 4, 11, 11, STEEL["dark"])
        fill(image, 5, 5, 10, 10, (44, 46, 51))
        for x in (6, 9):
            fill(image, x, 6, x, 8, COPPER["light"])
        put(image, 7, 10, COPPER["base"][1])
        put(image, 8, 10, COPPER["base"][1])
    else:
        for y in (10, 12):
            fill(image, 4, y, 11, y, material["dark"])
    return image


def washing_machine_top():
    image = plate(ENAMEL, seed=52)
    fill(image, 2, 2, 13, 2, ENAMEL["dark"])
    fill(image, 2, 3, 2, 13, ENAMEL["dark"])
    fill(image, 13, 3, 13, 13, ENAMEL["light"])
    fill(image, 3, 13, 13, 13, ENAMEL["light"])
    return image


def washing_machine_front(turn=None):
    """The door with water behind it. While the machine runs, turn goes from 0 to 1 for one turn of the drum."""
    image = plate(ENAMEL, seed=53)
    # The drawer for the detergent, the light and the dial
    fill(image, 2, 1, 6, 2, ENAMEL["dark"])
    fill(image, 3, 2, 5, 2, (120, 126, 134))
    put(image, 9, 2, (112, 48, 44) if turn is None else (72, 208, 84))
    fill(image, 11, 1, 12, 2, (60, 62, 68))
    for y in range(4, 15):
        for x in range(2, 14):
            dx, dy = x - 7.5, y - 9.0
            distance = math.hypot(dx, dy)
            if distance > 5.6:
                continue
            if distance > 4.3:
                put(image, x, y, STEEL["light"] if dx + dy < 0 else STEEL["base"][0])
                continue
            color = (38, 44, 56)
            if turn is not None:
                # Water with a wave, and two pieces of laundry that go round
                wave = 9.5 + math.sin(2 * math.pi * (turn + x / 8))
                if y >= wave:
                    color = (64, 132, 214) if y >= wave + 1 else (190, 224, 250)
                angle = math.atan2(dy, dx) / (2 * math.pi) - turn
                if distance > 1.2 and (angle % 0.5) < 0.16:
                    color = (214, 92, 72) if angle % 1 < 0.5 else (240, 214, 110)
            put(image, x, y, color)
    put(image, 5, 6, (150, 170, 196))
    put(image, 6, 6, (150, 170, 196))
    put(image, 5, 7, (150, 170, 196))
    return image


def microwave_front(turn=None):
    """The window on the left and the buttons on the right. While the oven runs, the food on the plate turns."""
    image = plate(STEEL, seed=62)
    fill(image, 1, 3, 10, 12, STEEL["dark"])
    fill(image, 2, 4, 9, 11, (30, 31, 36) if turn is None else (250, 206, 110))
    if turn is None:
        put(image, 3, 5, (92, 98, 110))
        put(image, 4, 5, (92, 98, 110))
        put(image, 3, 6, (92, 98, 110))
    else:
        fill(image, 2, 4, 9, 4, (255, 238, 176))
        position = round(5.5 + 2 * math.cos(2 * math.pi * turn))
        fill(image, position - 1, 8, position + 1, 9, (150, 84, 44))
        fill(image, position - 1, 8, position, 8, (190, 116, 66))
    fill(image, 3, 10, 8, 10, (130, 140, 152))
    fill(image, 12, 3, 14, 4, (24, 40, 30))
    put(image, 13, 3, (52, 84, 60) if turn is None else (90, 240, 120))
    if turn is not None:
        put(image, 12 + 2 * (int(turn * 4) % 2), 4, (90, 240, 120))
    for y in (6, 8, 10):
        for x in (12, 14):
            put(image, x, y, STEEL["light"])
    fill(image, 12, 12, 14, 12, COPPER["base"][1])
    return image


def charging_station_side():
    """Only the lower half can be seen, because the block is as high as a slab."""
    image = plate(STEEL, seed=71)
    fill(image, 0, 8, 15, 8, STEEL["light"])
    fill(image, 2, 11, 13, 12, COPPER["base"][0])
    fill(image, 2, 12, 13, 12, COPPER["dark"])
    return image


def charging_station_top(charging):
    image = plate(STEEL, seed=72)
    fill(image, 2, 4, 13, 11, STEEL["dark"])
    fill(image, 3, 5, 12, 10, (38, 39, 43))
    fill(image, 4, 6, 4, 9, COPPER["light"])
    fill(image, 11, 6, 11, 9, COPPER["light"])
    light = (120, 240, 130) if charging else (74, 92, 78)
    for x, y in ((8, 5), (7, 6), (8, 6), (6, 7), (7, 7), (8, 7), (9, 7), (7, 8), (8, 8), (7, 9), (7, 10)):
        put(image, x, y, light)
    fill(image, 6, 13, 9, 13, light)
    return image


def solar_panel_top():
    """Four dark blue cells in a metal frame. The thin lines are the wires on them, and the light falls in from the top left."""
    image = plate(ZINC, seed=91)
    for left, top in ((1, 1), (8, 1), (1, 8), (8, 8)):
        for y in range(7 if top == 8 else 6):
            for x in range(7 if left == 8 else 6):
                shine = x + y in (3, 4)
                color = (62, 96, 168) if shine else (34, 56, 118) if (x + y) % 2 else (30, 50, 108)
                if y % 3 == 2:
                    color = (92, 118, 170) if shine else (62, 82, 136)
                put(image, left + x, top + y, color)
    fill(image, 7, 1, 7, 14, ZINC["base"][0])
    fill(image, 1, 7, 14, 7, ZINC["base"][0])
    return image


def solar_panel_side():
    """Only the lower half can be seen, because the block is as high as a slab."""
    image = plate(ZINC, seed=92)
    fill(image, 0, 8, 15, 8, ZINC["light"])
    fill(image, 1, 9, 14, 9, (34, 56, 118))
    fill(image, 1, 10, 14, 10, ZINC["dark"])
    return image


def solar_panel_bottom():
    """Power comes out here."""
    image = plate(ZINC, seed=93)
    image.alpha_composite(marker(COPPER, WHITE))
    return image


def power_bank_side():
    """Power gets in and out on all sides but the front."""
    image = plate(STEEL, seed=94)
    for y in (2, 13):  # The edges of the battery cells inside
        fill(image, 2, y, 13, y, STEEL["dark"])
    image.alpha_composite(marker(COPPER))
    return image


def energy_converter_side():
    """Watts get in and out on all sides but the front. Two copper coils are above and below the marker."""
    image = plate(STEEL, seed=231)
    for y in (2, 12):
        fill(image, 3, y, 12, y + 1, (44, 46, 51))
        for x in range(3, 13, 2):
            fill(image, x, y, x, y + 1, COPPER["base"][1])
    image.alpha_composite(marker(COPPER))
    return image


def energy_converter_front(outline):
    """The side for other mods: the letters FE above a violet marker."""
    image = plate(STEEL, seed=232)
    rivets(image, STEEL["dark"], inset=1)
    fill(image, 3, 1, 12, 14, STEEL["dark"])
    fill(image, 4, 2, 11, 13, (26, 24, 34))
    for left, rows in ((5, ("###", "#..", "##.", "#..")), (9, ("###", "#..", "##.", "###"))):
        for dy, row in enumerate(rows):
            for dx, pixel in enumerate(row):
                if pixel == "#":
                    put(image, left + dx, 3 + dy, (206, 168, 250))
    fill(image, 5, 8, 10, 13, outline)
    fill(image, 6, 9, 9, 12, (138, 78, 214))
    fill(image, 6, 9, 9, 9, (184, 136, 244))
    return image


def power_bank_front(bars):
    """The display. PowerBankRenderer writes on its upper part, and every tenth of the charge is a bar below that."""
    image = plate(STEEL, seed=95)
    rivets(image, STEEL["dark"], inset=1)
    fill(image, 2, 2, 13, 13, STEEL["dark"])
    fill(image, 2, 13, 13, 13, STEEL["light"])
    fill(image, 3, 3, 12, 12, (18, 28, 30))
    color = (214, 62, 46) if bars <= 2 else (236, 178, 48) if bars <= 5 else (72, 208, 84)
    for bar in range(10):
        shade = tuple(value * 4 // 5 for value in color) if bar % 2 else color
        fill(image, 3 + bar, 10, 3 + bar, 11, shade if bar < bars else (40, 56, 58))
    return image


TV_SIZE = 32


def tv_wood(seed=121):
    """The wood of the cabinet. The grain runs from left to right, and some lines of it are darker."""
    rng = random.Random(seed)
    image = Image.new("RGBA", (TV_SIZE, TV_SIZE))
    for y in range(TV_SIZE):
        x = 0
        while x < TV_SIZE:
            shade = rng.choice(HONEY["base"])
            length = rng.randint(5, 14)
            fill(image, x, y, min(TV_SIZE - 1, x + length), y, shade)
            x += length
    for _ in range(9):  # The dark lines of the grain
        x, y = rng.randint(0, 22), rng.randint(1, TV_SIZE - 2)
        fill(image, x, y, min(TV_SIZE - 1, x + rng.randint(4, 12)), y, (142, 79, 36))
    return image


def tv_front():
    """The whole front. A pixel is half as wide as those of other blocks, and the legs are below row 25."""
    image = tv_wood(seed=122)
    fill(image, 0, 0, 31, 0, HONEY["light"])
    fill(image, 0, 25, 31, 25, HONEY["dark"])
    # The recess inside the edge: slats of dark wood below, and the panel with the knobs on the right
    fill(image, 2, 2, 29, 23, WALNUT["dark"])
    for x in range(2, 30, 2):
        fill(image, x, 20, x, 23, WALNUT["light"])
    fill(image, 23, 2, 29, 19, (92, 78, 66))
    fill(image, 23, 2, 29, 2, (62, 52, 44))
    fill(image, 23, 2, 23, 19, (62, 52, 44))
    # A row of small buttons below the knobs
    for x in (24, 26, 28):
        fill(image, x, 16, x, 17, CREAM["light"])
        put(image, x, 18, (52, 44, 38))
    # The cream frame, with a dark rim around the screen
    fill(image, 2, 2, 22, 19, CREAM["base"][0])
    fill(image, 2, 2, 22, 2, CREAM["light"])
    fill(image, 2, 19, 22, 19, CREAM["dark"])
    fill(image, 22, 3, 22, 19, CREAM["dark"])
    fill(image, 3, 4, 21, 17, (70, 62, 52))
    for x, y in ((3, 4), (21, 4), (3, 17), (21, 17)):
        put(image, x, y, CREAM["base"][0])
    return image


def tv_back():
    """The back is a dark board with slots for the air, in a frame of wood. The plug shows that power gets in here."""
    image = tv_wood(seed=123)
    fill(image, 2, 2, 29, 23, (74, 58, 46))
    fill(image, 2, 2, 29, 2, (48, 37, 29))
    for y in (4, 6, 19, 21):
        for x in range(5, 27, 6):
            fill(image, x, y, x + 3, y, (34, 27, 22))
    fill(image, 11, 8, 20, 17, STEEL["dark"])
    fill(image, 12, 9, 19, 16, (44, 46, 51))
    for x in (13, 17):
        fill(image, x, 10, x + 1, 13, COPPER["light"])
    fill(image, 15, 14, 16, 15, COPPER["base"][1])
    return image


def tv_screen(turn=None):
    """The picture tube with its round corners. While the TV is on, it shows static with a brighter band that moves down."""
    image = Image.new("RGBA", (TV_SIZE, TV_SIZE))
    rng = random.Random(124 if turn is None else 125 + round(turn * 1000))
    middle = (TV_SIZE - 1) / 2
    for y in range(TV_SIZE):
        for x in range(TV_SIZE):
            # The distance from the middle in a shape between a rectangle and an ellipse
            distance = (abs(x - middle) / 16.2) ** 7 + (abs(y - middle) / 16.2) ** 7
            if distance > 1:
                continue
            if turn is None:
                shine = max(0, 1 - math.hypot(x - 9, y - 8) / 13)
                put(image, x, y, tuple(round(tone + 46 * shine) for tone in (54, 62, 58)))
                continue
            band = max(0, 1 - abs((y / TV_SIZE - turn + 0.5) % 1 - 0.5) * 7)
            tone = rng.randint(28, 150) + 45 * band
            tone *= (0.78 if y % 2 else 1) * (1 - 0.35 * distance)
            put(image, x, y, (round(tone * 0.93), round(tone * 0.98), min(255, round(tone * 1.08))))
    return image


def tv_knob():
    """A brass knob from the front, with a dark line that shows how it is turned. The first rows are also its narrow side."""
    image = Image.new("RGBA", (SIZE, SIZE))
    fill(image, 0, 0, 15, 15, BRASS["base"][0])
    fill(image, 0, 0, 15, 1, BRASS["dark"])
    fill(image, 0, 14, 15, 15, BRASS["dark"])
    fill(image, 0, 0, 1, 15, BRASS["dark"])
    fill(image, 14, 0, 15, 15, BRASS["dark"])
    fill(image, 4, 4, 11, 11, BRASS["light"])
    fill(image, 7, 2, 8, 8, (70, 50, 22))
    return image


def tv_leg():
    """Dark wood with a brass tip."""
    rng = random.Random(126)
    image = Image.new("RGBA", (SIZE, SIZE))
    for x in range(SIZE):
        shade = rng.choice(HONEY["base"][:3])
        fill(image, x, 0, x, 15, tuple(round(tone * 0.72) for tone in shade))
    fill(image, 0, 12, 15, 15, BRASS["base"][0])
    fill(image, 0, 12, 15, 12, BRASS["light"])
    return image


VCR_PLASTIC = {"base": [(44, 45, 50), (47, 48, 53), (41, 42, 47)], "light": (74, 76, 84), "dark": (26, 27, 31)}


def vcr_plastic(seed):
    """Black plastic. All pictures of the VCR have pixels that are half as wide as those of other blocks, like the TV."""
    rng = random.Random(seed)
    image = Image.new("RGBA", (TV_SIZE, TV_SIZE))
    for y in range(TV_SIZE):
        for x in range(TV_SIZE):
            put(image, x, y, rng.choice(VCR_PLASTIC["base"]))
    return image


def vcr_front():
    """The whole front. The VCR is between the columns 2 and 29 and the rows 22 and 30, and below it are its feet."""
    image = vcr_plastic(seed=141)
    fill(image, 2, 22, 29, 22, VCR_PLASTIC["light"])
    fill(image, 2, 30, 29, 30, VCR_PLASTIC["dark"])
    # The flap in front of the slot, with a silver line
    fill(image, 4, 23, 17, 26, (30, 31, 35))
    fill(image, 4, 23, 17, 23, (92, 95, 104))
    fill(image, 5, 25, 16, 25, (150, 154, 162))
    # The rim around the display
    fill(image, 19, 23, 27, 26, (16, 17, 20))
    # The row of buttons. The red one is for recording, but nobody has an empty tape.
    fill(image, 4, 28, 27, 29, (112, 116, 124))
    for x in range(5, 27, 3):
        fill(image, x, 28, x + 1, 28, (206, 210, 216))
        fill(image, x, 29, x + 1, 29, (158, 162, 170))
    fill(image, 23, 28, 24, 29, (206, 52, 44))
    return image


def vcr_side():
    """The side with slots for the air. The feet show the lowest row."""
    image = vcr_plastic(seed=142)
    fill(image, 0, 22, 31, 22, VCR_PLASTIC["light"])
    fill(image, 0, 30, 31, 31, VCR_PLASTIC["dark"])
    for x in range(12, 27, 2):
        fill(image, x, 25, x, 28, (20, 21, 24))
    return image


def vcr_top():
    image = vcr_plastic(seed=143)
    fill(image, 2, 7, 29, 7, VCR_PLASTIC["light"])
    fill(image, 2, 7, 2, 31, VCR_PLASTIC["light"])
    fill(image, 29, 8, 29, 31, VCR_PLASTIC["dark"])
    for y in range(20, 29, 2):  # Slots for the air
        fill(image, 6, y, 25, y, (22, 23, 27))
    return image


def vcr_back():
    """The plug shows that power gets in here. The yellow, white and red sockets are for the TV."""
    image = vcr_plastic(seed=144)
    fill(image, 2, 22, 29, 22, VCR_PLASTIC["light"])
    fill(image, 2, 30, 29, 30, VCR_PLASTIC["dark"])
    fill(image, 12, 23, 19, 29, STEEL["dark"])
    fill(image, 13, 24, 18, 28, (24, 25, 29))
    for x in (14, 17):
        fill(image, x, 25, x, 27, COPPER["light"])
    for x, color in ((4, (232, 196, 52)), (6, (226, 226, 226)), (8, (206, 52, 44))):
        put(image, x, 26, color)
    return image


# What the display of the VCR shows, with one letter for each pixel
VCR_CLOCK = [".....#..#####.....#####.#####",
             "....##......#.....#...#.#...#",
             ".....#......#..#..#...#.#...#",
             ".....#......#..#..#...#.#...#",
             ".....#..#####.....#...#.#...#",
             ".....#..#......#..#...#.#...#",
             ".....#..#......#..#...#.#...#",
             ".....#..#.........#...#.#...#",
             "....###.#####.....#####.#####"]
VCR_PLAY = [".............................",
            "...#......###.#....#..#.#....",
            "...##.....#.#.#...#.#.#.#....",
            "...###....#.#.#...#.#.#.#....",
            "...####...###.#...###..#.....",
            "...###....#...#...#.#..#.....",
            "...##.....#...#...#.#..#.....",
            "...#......#...###.#.#..#.....",
            "............................."]


def vcr_display(rows, on=True):
    """Only the upper 14 rows can be seen. The letters are blue-green, and a trace of them is left while they are off."""
    image = Image.new("RGBA", (TV_SIZE, TV_SIZE))
    fill(image, 0, 0, 31, 31, (12, 24, 26))
    for y, row in enumerate(rows):
        for x, cell in enumerate(row):
            if cell == "#":
                put(image, 1 + x, 3 + y, (110, 255, 226) if on else (18, 38, 40))
    return image


def radio_wood(seed=131):
    """Dark, reddish wood. The grain runs from the top to the bottom."""
    rng = random.Random(seed)
    image = Image.new("RGBA", (TV_SIZE, TV_SIZE))
    for x in range(TV_SIZE):
        y = 0
        while y < TV_SIZE:
            length = rng.randint(6, 16)
            fill(image, x, y, x, min(TV_SIZE - 1, y + length), rng.choice(MAHOGANY["base"]))
            y += length
    for _ in range(8):  # The dark lines of the grain
        x, y = rng.randint(1, TV_SIZE - 2), rng.randint(0, 20)
        fill(image, x, y, x, min(TV_SIZE - 1, y + rng.randint(5, 14)), MAHOGANY["dark"])
    return image


def radio_front():
    """The whole front between the columns. Like that of the TV, it has two pixels for each one of other blocks."""
    image = radio_wood(seed=132)
    # The top and the foot
    fill(image, 0, 0, 31, 0, MAHOGANY["light"])
    fill(image, 0, 1, 31, 1, MAHOGANY["dark"])
    fill(image, 0, 30, 31, 31, (38, 24, 18))
    # The panel is made of lighter wood, with a strip of inlay above and below the dial
    rng = random.Random(133)
    for x in range(7, 25):
        fill(image, x, 2, x, 16, rng.choice([(146, 88, 46), (152, 93, 50), (139, 83, 43)]))
    for y in (3, 16):
        fill(image, 7, y, 24, y, BRASS["base"][0])
    # The dark frame of the dial, with round corners
    fill(image, 8, 4, 23, 13, (40, 30, 26))
    fill(image, 8, 4, 23, 4, (74, 58, 48))
    # The cloth in front of the speaker
    fill(image, 7, 17, 24, 29, (44, 27, 20))
    for y in range(18, 29):
        for x in range(8, 24):
            put(image, x, y, (166, 122, 92) if (x + y) % 2 else (134, 92, 70))
    # The bars. Each of them is one pixel high
    for y in (22, 25):
        fill(image, 7, y, 24, y, BRASS["light"])
        fill(image, 8, y + 1, 23, y + 1, (84, 56, 42))
    return image


def radio_back():
    """A dark board with slots for the air, in a frame of wood. The plug shows that power gets in here."""
    image = radio_wood(seed=134)
    fill(image, 5, 3, 26, 28, (74, 58, 46))
    for y in (5, 7, 9):
        for x in (8, 14, 20):
            fill(image, x, y, x + 3, y, (34, 27, 22))
    fill(image, 11, 13, 20, 22, STEEL["dark"])
    fill(image, 12, 14, 19, 21, (44, 46, 51))
    for x in (13, 17):
        fill(image, x, 15, x + 1, 18, COPPER["light"])
    fill(image, 15, 19, 16, 20, COPPER["base"][1])
    return image


def radio_column():
    """The grooves of a column. Only the first quarter is used, once for each column."""
    image = Image.new("RGBA", (TV_SIZE, TV_SIZE))
    for x in range(TV_SIZE):
        fill(image, x, 0, x, TV_SIZE - 1,
             [MAHOGANY["dark"], MAHOGANY["base"][0], MAHOGANY["light"], MAHOGANY["base"][1]][x % 4])
    return image


def radio_dial(lit):
    """The scale has a short line for each channel, where the needle stands. The corners at the top are round."""
    image = Image.new("RGBA", (TV_SIZE, TV_SIZE))
    for y in range(TV_SIZE):
        for x in range(TV_SIZE):
            beyond = max(0, 9 - x, x - (TV_SIZE - 10)), max(0, 13 - y)
            if math.hypot(beyond[0] / 9, beyond[1] / 13) > 1:
                continue
            if lit:
                warmth = 1 - 0.35 * math.hypot((x - 15.5) / 16, (y - 18) / 18)
                put(image, x, y, tuple(round(tone * warmth) for tone in (255, 204, 112)))
            else:
                put(image, x, y, (134, 118, 86) if y > 3 else (150, 134, 100))
    ink = (92, 48, 16) if lit else (62, 50, 34)
    for channel in range(10):
        # The dial is 6.5 wide and begins at 11.25. The needle is at 10.7 and moves by 0.6, see VintageRadioModels.
        x = int((11.25 - 10.7 + 0.6 * channel) / 6.5 * TV_SIZE)
        fill(image, x, 23 if channel % 3 else 20, x, 27, ink)
    fill(image, 2, 28, 29, 28, ink)
    return image


def radio_knob():
    """A knob of dark bakelite from the front, with a light line. The first rows are also its narrow side."""
    image = Image.new("RGBA", (SIZE, SIZE))
    fill(image, 0, 0, 15, 15, (58, 40, 32))
    for box in ((0, 0, 15, 1), (0, 14, 15, 15), (0, 0, 1, 15), (14, 0, 15, 15)):
        fill(image, *box, (32, 22, 18))
    fill(image, 4, 4, 11, 11, (82, 60, 48))
    fill(image, 7, 2, 8, 7, CREAM["light"])
    return image


def radio_needle():
    image = Image.new("RGBA", (SIZE, SIZE))
    fill(image, 0, 0, 15, 15, (196, 30, 22))
    return image


def automatic_timer_front(on):
    """A clock for the whole day, with noon at the top and midnight at the bottom. It has 2 pixels for each one of a normal
    texture. While power gets through, the button in the middle shines, and so does the light in the corner."""
    image = plate(PLASTIC, seed=24).resize((32, 32), Image.Resampling.NEAREST)
    fill(image, 3, 3, 28, 28, PLASTIC["dark"])
    fill(image, 3, 3, 27, 27, (244, 242, 234))
    middle = 15.5
    for y in range(32):
        for x in range(32):
            distance = math.hypot(x - middle, y - middle)
            if distance <= 11.5:
                day = y < middle
                put(image, x, y, (62, 60, 56) if distance > 10.5 else (120, 184, 236) if day else (34, 42, 84))
            if distance <= 7:
                put(image, x, y, PLASTIC["light"] if distance <= 6 else PLASTIC["dark"])
    for hour in range(0, 24, 3):
        angle = 2 * math.pi * hour / 24
        x, y = round(middle + 9 * math.sin(angle)), round(middle - 9 * math.cos(angle))
        put(image, x, y, WHITE)
    fill(image, 15, 5, 16, 6, (255, 220, 84))  # The sun at noon
    fill(image, 15, 25, 16, 26, (216, 222, 240))  # The moon at midnight
    fill(image, 14, 14, 17, 17, (240, 124, 40) if on else (120, 116, 108))
    fill(image, 14, 14, 17, 14, (255, 190, 110) if on else (150, 146, 136))
    fill(image, 15, 9, 16, 12, COPPER["base"][1])  # The hand
    fill(image, 25, 25, 26, 26, (72, 208, 84) if on else (112, 48, 44))
    return image


SENSOR_SUN = ["#..##..#", "........", "...##...", "#.####.#", "#.####.#", "...##...", "........", "#..##..#"]
SENSOR_MOON = ["..###..", ".###...", "###....", "###....", "###...#", ".#####.", "..###.."]


def daylight_sensor_side():
    image = plate(PLASTIC, seed=25)
    image.alpha_composite(marker(COPPER))
    return image


def daylight_sensor_front(inverted, on):
    """The front shows what the sensor waits for: the sun or the moon. The housing has no rows 0 to 3."""
    image = plate(PLASTIC, seed=26)
    fill(image, 0, 4, 15, 4, PLASTIC["light"])
    fill(image, 3, 5, 11, 13, PLASTIC["dark"])
    fill(image, 4, 6, 11, 13, (52, 56, 68))
    symbol = SENSOR_MOON if inverted else SENSOR_SUN
    color = (176, 190, 232) if inverted else (255, 206, 72)
    for y, row in enumerate(symbol):
        for x, pixel in enumerate(row):
            if pixel == "#":
                put(image, 4 + x, 6 + y, color)
    put(image, 13, 6, (72, 208, 84) if on else (112, 48, 44))
    return image


def daylight_sensor_top():
    """The ring that holds the dome."""
    image = plate(PLASTIC, seed=27)
    fill(image, 0, 2, 15, 2, PLASTIC["light"])
    fill(image, 0, 13, 15, 13, PLASTIC["dark"])
    fill(image, 4, 4, 11, 11, STEEL["dark"])
    return image


def daylight_sensor_dome():
    """The side of the dome: pale glass with a reflection."""
    image = Image.new("RGBA", (SIZE, SIZE))
    for y in range(SIZE):
        shade = 226 - 5 * y
        fill(image, 0, y, 15, y, (shade - 40, shade - 10, shade))
    fill(image, 2, 2, 4, 9, (240, 250, 255))
    fill(image, 0, 14, 15, 15, STEEL["dark"])
    return image


def daylight_sensor_cell():
    """The top of the dome, with the winding track of a light sensor below the glass."""
    image = Image.new("RGBA", (SIZE, SIZE))
    fill(image, 0, 0, 15, 15, (186, 216, 226))
    fill(image, 2, 2, 13, 13, (206, 120, 62))
    for row, y in enumerate(range(3, 13, 3)):
        fill(image, 3 if row % 2 else 2, y, 13 if row % 2 else 12, y, (74, 40, 30))
    fill(image, 1, 1, 4, 1, (240, 250, 255))
    fill(image, 1, 1, 1, 4, (240, 250, 255))
    return image


def motion_sensor_front(on):
    """The dome of a motion detector with the facets of its lens, and below it the light, which is green while power gets
    through. It has 2 pixels for each one of a normal texture."""
    image = plate(PLASTIC, seed=29).resize((32, 32), Image.Resampling.NEAREST)
    middle_x, middle_y = 15.5, 13.5
    for y in range(32):
        for x in range(32):
            dx, dy = x - middle_x, y - middle_y
            distance = math.hypot(dx, dy)
            if distance > 10.5:
                continue
            if distance > 9.3:
                put(image, x, y, PLASTIC["light"] if dx + dy > 0 else PLASTIC["dark"])
                continue
            # Lighter where the light from the top left falls on the dome
            shade = 1 - 0.32 * math.hypot(dx + 3, dy + 4) / 12
            color = (252, 214, 206) if on else (226, 232, 238)
            # The facets: rows, and columns that are shifted in every other row
            row = (y - 4) // 4
            if (y - 4) % 4 == 3 or (x + 2 * (row % 2)) % 5 == 0:
                shade *= 0.8
            put(image, x, y, tuple(round(tone * shade) for tone in color))
    fill(image, 10, 7, 12, 7, WHITE)
    fill(image, 9, 8, 9, 10, WHITE)
    fill(image, 13, 26, 18, 29, PLASTIC["dark"])
    fill(image, 14, 27, 17, 28, (72, 208, 84) if on else (112, 48, 44))
    return image


def motion_sensor_back():
    """The only side where the sensor gets its own power, so it is an input."""
    image = plate(PLASTIC, seed=30)
    rivets(image, PLASTIC["dark"])
    image.alpha_composite(marker(COPPER, BLACK))
    return image


SILVER = {"base": [(184, 186, 189), (189, 191, 194), (179, 181, 184)], "light": (220, 222, 225), "dark": (128, 130, 134)}
COMPUTER_SIZE = 64  # The front and the keyboard have 4 pixels for each one of a normal texture.


def noise(material, seed, size=TV_SIZE):
    rng = random.Random(seed)
    image = Image.new("RGBA", (size, size))
    for y in range(size):
        for x in range(size):
            put(image, x, y, rng.choice(material["base"]))
    return image


def computer_front():
    """The whole front. The keyboard hides the rows below 52. The screen is a picture of its own."""
    image = noise(SILVER, seed=211, size=COMPUTER_SIZE)
    fill(image, 0, 8, 63, 8, SILVER["light"])
    # The black frame, which gets brighter towards the glass where light falls into it
    fill(image, 4, 12, 41, 47, (26, 26, 29))
    fill(image, 4, 12, 41, 12, (58, 58, 63))
    fill(image, 4, 12, 4, 47, (44, 44, 48))
    fill(image, 6, 45, 39, 45, (62, 62, 68))
    fill(image, 39, 14, 39, 45, (50, 50, 55))
    for top in (13, 32):
        floppy_drive(image, 45, top)
    # The plate with the name, between the drives
    fill(image, 45, 28, 60, 31, (38, 38, 42))
    fill(image, 46, 29, 59, 30, SILVER["light"])
    for x in (47, 49, 50, 52, 54, 55, 57):
        put(image, x, 29 + x % 2, (70, 72, 78))
    return image


def floppy_drive(image, left, top):
    """16 x 15 pixels: a slot with a latch in its middle, and a red light."""
    fill(image, left, top, left + 15, top + 14, (30, 30, 33))
    fill(image, left, top, left + 15, top, (66, 66, 72))
    fill(image, left, top + 14, left + 15, top + 14, (16, 16, 18))
    fill(image, left + 1, top + 6, left + 14, top + 7, (6, 6, 8))
    fill(image, left + 1, top + 8, left + 14, top + 8, (72, 72, 78))
    fill(image, left + 6, top + 4, left + 9, top + 9, (52, 52, 57))
    fill(image, left + 6, top + 4, left + 9, top + 4, (92, 92, 99))
    fill(image, left + 2, top + 11, left + 3, top + 12, (214, 44, 34))


def computer_side(vents):
    """All sides that are not special, with or without slots for the air."""
    image = noise(SILVER, seed=212)
    fill(image, 0, 4, 31, 4, SILVER["light"])
    fill(image, 0, 31, 31, 31, SILVER["dark"])
    if vents:
        for x in range(21, 30, 2):
            fill(image, x, 9, x, 18, (78, 80, 84))
            fill(image, x - 1, 9, x - 1, 18, SILVER["light"])
    return image


def computer_top():
    """From above. The front is at the top."""
    image = noise(SILVER, seed=213)
    fill(image, 0, 31, 31, 31, SILVER["dark"])
    for y in range(21, 29, 2):
        fill(image, 5, y, 26, y, (78, 80, 84))
        fill(image, 5, y + 1, 26, y + 1, SILVER["light"])
    return image


def computer_back():
    """The plug shows that power gets in here."""
    image = noise(SILVER, seed=214)
    fill(image, 0, 4, 31, 4, SILVER["light"])
    fill(image, 0, 31, 31, 31, SILVER["dark"])
    for y in range(7, 15, 2):
        fill(image, 5, y, 26, y, (78, 80, 84))
    fill(image, 11, 18, 20, 27, STEEL["dark"])
    fill(image, 12, 19, 19, 26, (44, 46, 51))
    for x in (13, 17):
        fill(image, x, 20, x + 1, 23, COPPER["light"])
    fill(image, 15, 24, 16, 25, COPPER["base"][1])
    # The socket for the cable of a printer
    fill(image, 23, 23, 29, 26, (44, 46, 51))
    fill(image, 24, 24, 28, 24, BRASS["light"])
    return image


def computer_keyboard():
    """As the player in front of it sees it. Only the upper 30 rows can be seen, the lower ones are silver for the edges."""
    image = noise(SILVER, seed=215, size=COMPUTER_SIZE)
    fill(image, 0, 29, 63, 29, SILVER["light"])
    fill(image, 2, 3, 61, 27, (22, 22, 25))
    fill(image, 2, 3, 61, 3, (12, 12, 14))
    fill(image, 2, 27, 61, 27, (52, 52, 57))
    for row, y in enumerate((6, 10, 14, 18)):
        shift = row % 2
        for x in range(4 + shift, 44 + shift, 4):
            key(image, x, y, 3)
        key(image, 44 + shift, y, 4 - shift, enter=row == 2)
        for x in (50, 54, 58):
            key(image, x, y, 3, enter=row >= 2 and x == 58)
    key(image, 14, 22, 22)
    return image


def key(image, x, y, width, enter=False):
    light, face, dark = ((250, 250, 248), (222, 222, 218), (150, 150, 146)) if enter else ((104, 105, 112), (70, 71, 77), (40, 41, 45))
    fill(image, x, y, x + width - 1, y + 2, face)
    fill(image, x, y, x + width - 1, y, light)
    fill(image, x, y + 2, x + width - 1, y + 2, dark)
    if width == 3:
        put(image, x + 1, y + 1, (210, 210, 206) if not enter else (90, 90, 88))


SCREEN_BLUE, SCREEN_WHITE, SCREEN_BLACK, SCREEN_ORANGE = (28, 85, 168), (244, 244, 240), (16, 16, 24), (244, 154, 48)


def computer_screen(on):
    """The glass, 32 x 30 pixels. While the computer is on, it shows a tiny desktop with two icons and a window."""
    image = Image.new("RGBA", (TV_SIZE, TV_SIZE))
    for y in range(TV_SIZE):
        for x in range(TV_SIZE):
            shine = max(0, 1 - math.hypot(x - 9, y - 7) / 14)
            put(image, x, y, tuple(round(tone + 40 * shine) for tone in (32, 40, 37)))
    if on:
        for y in range(30):
            fill(image, 0, y, 31, y, SCREEN_BLUE if y % 2 else (23, 74, 150))
        fill(image, 0, 0, 31, 2, SCREEN_WHITE)
        fill(image, 2, 1, 9, 1, SCREEN_BLACK)
        fill(image, 25, 1, 29, 1, SCREEN_BLACK)
        fill(image, 2, 5, 6, 8, (255, 214, 64))
        fill(image, 3, 7, 7, 9, SCREEN_WHITE)
        fill(image, 2, 13, 7, 17, SCREEN_WHITE)
        for x, y, color in ((3, 14, (206, 52, 44)), (5, 14, (64, 126, 214)), (4, 16, (232, 184, 32)), (6, 16, (64, 160, 72))):
            put(image, x, y, color)
        fill(image, 11, 6, 28, 25, SCREEN_BLACK)
        fill(image, 12, 7, 27, 8, SCREEN_WHITE)
        put(image, 13, 7, SCREEN_BLACK)
        fill(image, 12, 10, 27, 24, SCREEN_WHITE)
        for i, color in enumerate(((206, 52, 44), SCREEN_ORANGE, (64, 160, 72), (64, 126, 214))):
            fill(image, 14, 12 + 3 * i, 20 + 2 * (i % 3), 12 + 3 * i, color)
    # The corners are round, and behind them is the frame.
    for x, y in ((0, 0), (1, 0), (0, 1)):
        for corner in ((x, y), (31 - x, y), (x, 29 - y), (31 - x, 29 - y)):
            put(image, *corner, (26, 26, 29))
    return image


BEIGE = {"base": [(208, 199, 176), (212, 203, 181), (203, 194, 171)], "light": (234, 227, 208), "dark": (150, 141, 118)}
PARCHMENT = {"base": [(222, 206, 160), (226, 211, 167), (216, 199, 152)], "light": (240, 228, 192), "dark": (168, 148, 100)}


def printer_front():
    """The whole front. The printer is between the rows 18 and 31, and the slot for the maps is in its middle."""
    image = noise(BEIGE, seed=221)
    fill(image, 0, 20, 31, 20, BEIGE["light"])
    fill(image, 0, 31, 31, 31, BEIGE["dark"])
    # A dark strip below the lid
    fill(image, 1, 21, 30, 22, (92, 84, 70))
    # The slot
    fill(image, 4, 26, 21, 28, (52, 47, 40))
    fill(image, 4, 28, 21, 28, (28, 26, 22))
    fill(image, 4, 29, 21, 29, BEIGE["light"])
    # The buttons on the right, next to the light
    fill(image, 23, 25, 29, 29, (74, 70, 62))
    for x, color in ((26, (196, 188, 166)), (28, (206, 52, 44))):
        fill(image, x, 27, x, 28, color)
    return image


def printer_side():
    image = noise(BEIGE, seed=222)
    fill(image, 0, 20, 31, 20, BEIGE["light"])
    fill(image, 0, 31, 31, 31, BEIGE["dark"])
    fill(image, 0, 22, 31, 22, (170, 161, 138))
    for x in range(8, 25, 2):
        fill(image, x, 25, x, 28, (120, 112, 92))
    return image


def printer_top():
    """From above, with the front at the top. The lid has a dark window over the print head."""
    image = noise(BEIGE, seed=223)
    fill(image, 1, 8, 30, 8, BEIGE["light"])
    fill(image, 1, 31, 30, 31, BEIGE["dark"])
    fill(image, 4, 12, 27, 20, (58, 54, 50))
    fill(image, 4, 12, 27, 12, (34, 32, 30))
    fill(image, 4, 16, 27, 16, (112, 108, 102))  # The rod of the print head
    fill(image, 14, 15, 18, 18, (24, 24, 26))
    for x in range(6, 26, 4):
        put(image, x, 13, (104, 100, 94))
    return image


def printer_back():
    """The plug shows that power gets in here."""
    image = noise(BEIGE, seed=224)
    fill(image, 0, 20, 31, 20, BEIGE["light"])
    fill(image, 0, 31, 31, 31, BEIGE["dark"])
    fill(image, 12, 22, 19, 29, STEEL["dark"])
    fill(image, 13, 23, 18, 28, (44, 46, 51))
    for x in (14, 17):
        fill(image, x, 24, x, 26, COPPER["light"])
    fill(image, 3, 24, 9, 27, (44, 46, 51))
    fill(image, 4, 25, 8, 25, BRASS["light"])
    return image


def printer_knob():
    """The knob that turns the roller. The dark rows are its grip."""
    image = Image.new("RGBA", (SIZE, SIZE))
    for y in range(SIZE):
        fill(image, 0, y, 15, y, (52, 50, 48) if y % 4 < 2 else (82, 79, 75))
    fill(image, 4, 4, 11, 11, (104, 101, 96))
    return image


def printer_paper(printed):
    """An empty map, or one with a small picture."""
    rng = random.Random(225)
    image = noise(PARCHMENT, seed=225, size=SIZE)
    for i in range(SIZE):
        put(image, i, 0, PARCHMENT["light"])
        put(image, 0, i, rng.choice((PARCHMENT["light"], PARCHMENT["dark"])))
        put(image, 15, i, rng.choice((PARCHMENT["dark"], PARCHMENT["base"][0])))
    if printed:
        fill(image, 2, 2, 13, 15, SCREEN_WHITE)
        fill(image, 2, 11, 13, 15, (0, 124, 0))
        fill(image, 9, 4, 11, 6, (229, 229, 51))
        fill(image, 3, 8, 7, 12, (102, 76, 51))
        fill(image, 3, 7, 7, 7, (255, 0, 0))
    return image


def printer_light(on):
    image = Image.new("RGBA", (SIZE, SIZE))
    fill(image, 0, 0, 15, 15, (96, 255, 112) if on else (32, 72, 36))
    return image


MANTEL = {"base": [(232, 226, 212), (236, 230, 217), (228, 222, 207)], "light": (250, 246, 236), "dark": (176, 166, 146)}
SLATE = {"base": [(52, 54, 60), (57, 59, 65), (47, 49, 55)], "light": (78, 81, 88), "dark": (32, 33, 38)}


def fireplace_wood(seed=151):
    """Wood with white paint. Only a little of its grain can be seen."""
    rng = random.Random(seed)
    image = Image.new("RGBA", (SIZE, SIZE))
    for y in range(SIZE):
        x = 0
        while x < SIZE:
            length = rng.randint(3, 8)
            fill(image, x, y, min(SIZE - 1, x + length), y, rng.choice(MANTEL["base"]))
            x += length
    return image


def fireplace_front():
    """The whole front: the mantel, the pillars, the beam above the fire and the foot. The fire is in the middle."""
    image = fireplace_wood(seed=152)
    fill(image, 0, 0, 15, 0, MANTEL["light"])
    fill(image, 0, 1, 15, 1, MANTEL["dark"])
    for x in (0, 14):  # A groove in each pillar
        fill(image, x, 2, x, 13, MANTEL["light"])
        fill(image, x + 1, 2, x + 1, 13, MANTEL["dark"])
    fill(image, 2, 2, 13, 2, MANTEL["base"][0])
    fill(image, 2, 3, 13, 3, SLATE["dark"])  # A dark rim above the fire
    fill(image, 0, 14, 15, 14, SLATE["light"])
    fill(image, 0, 15, 15, 15, SLATE["base"][0])
    return image


def fireplace_input(seed):
    """The back and the bottom, where power gets in."""
    image = plate(SLATE, seed)
    image.alpha_composite(marker(COPPER, BLACK))
    return image


def fireplace_slate():
    image = plate(SLATE, seed=155)
    for i in range(SIZE):  # No edges, because small parts show it as well
        for x, y in ((i, 0), (0, i), (i, 15), (15, i)):
            put(image, x, y, SLATE["base"][(i * 7 + x + y) % 3])
    return image


def fireplace_hearth():
    """Dark bricks around the fire."""
    rng = random.Random(156)
    image = Image.new("RGBA", (SIZE, SIZE))
    fill(image, 0, 0, 15, 15, (22, 20, 21))
    for row in range(4):
        for column in range(-1, 3):
            x0 = column * 8 + (4 if row % 2 else 0)
            shade = rng.choice([(48, 40, 38), (54, 45, 42), (42, 35, 34)])
            fill(image, max(0, x0), row * 4, min(15, x0 + 6), row * 4 + 2, shade) if x0 + 6 >= 0 and x0 <= 15 else None
    return image


def fireplace_logs(lit):
    """Bark. While the fire is on, embers glow in its cracks. The last four columns show the cut end of a log."""
    rng = random.Random(157)
    image = Image.new("RGBA", (SIZE, SIZE))
    for y in range(SIZE):
        x = 0
        while x < SIZE:
            length = rng.randint(2, 5)
            fill(image, x, y, min(SIZE - 1, x + length), y, rng.choice([(70, 50, 38), (82, 60, 45), (58, 41, 32), (92, 68, 50)]))
            x += length
    for _ in range(14):
        x, y = rng.randint(0, 10), rng.randint(0, 15)
        color = rng.choice([(236, 96, 24), (255, 150, 46), (196, 58, 16)]) if lit else (38, 27, 22)
        fill(image, x, y, min(11, x + rng.randint(1, 3)), y, color)
    fill(image, 12, 0, 15, 15, (150, 112, 74))
    for y in range(0, 16, 4):
        fill(image, 13, y + 1, 14, y + 2, (182, 142, 98))
    return image


FLAME_COLORS = [(196, 52, 14), (240, 116, 22), (255, 184, 52), (255, 236, 150)]


def fireplace_flames(turn):
    """Flames that rise. The noise is the same after 16 rows and after 16 columns, so there is no jump at the end of a round."""
    rng = random.Random(158)
    coarse = [[rng.random() for _ in range(4)] for _ in range(4)]
    fine = [[rng.random() for _ in range(8)] for _ in range(4)]

    def noise(table, x, y):
        rows, columns = len(table), len(table[0])
        x, y = x * columns / SIZE, y * rows / SIZE
        column, row = math.floor(x), math.floor(y)
        right, down = x - column, y - row
        right, down = right * right * (3 - 2 * right), down * down * (3 - 2 * down)
        def at(r, c):
            return table[r % rows][c % columns]
        upper = at(row, column) * (1 - right) + at(row, column + 1) * right
        lower = at(row + 1, column) * (1 - right) + at(row + 1, column + 1) * right
        return upper * (1 - down) + lower * down

    image = Image.new("RGBA", (SIZE, SIZE))
    for x in range(SIZE):
        # Four tongues of different heights
        tongue = 0.5 + 0.3 * math.cos(2 * math.pi * (x * 3 / SIZE + 0.1)) + 0.2 * math.cos(2 * math.pi * (x / SIZE + 0.45))
        for y in range(SIZE):
            height = 1 - (y + 0.5) / SIZE
            flicker = 0.6 * noise(coarse, x, y + SIZE * turn) + 0.4 * noise(fine, x, y + 2 * SIZE * turn)
            heat = 0.55 + 0.5 * tongue + 1.1 * (flicker - 0.5) - 1.25 * height
            if heat > 0.1:
                put(image, x, y, FLAME_COLORS[min(3, int((heat - 0.1) / 0.24))])
    return image


def fireplace_element(power):
    """The hot metal behind the grid. It goes from dark metal over a deep red to a bright one, in as many steps as the power."""
    share = power / DIAL_STEPS
    image = Image.new("RGBA", (SIZE, SIZE))
    for y in range(SIZE):
        # The heating rods are brighter than what is between them.
        rod = (1.0, 0.8, 0.55, 0.8)[y % 4]
        if power == 0:
            color = tuple(round(channel * (0.7 + 0.3 * rod)) for channel in (62, 48, 48))
        else:
            heat = (0.12 + 0.88 * share) * rod
            color = (round(60 + 195 * heat), round(10 + 130 * max(0, heat - 0.35) ** 1.3), round(8 + 50 * max(0, heat - 0.55)))
        fill(image, 0, y, 15, y, color)
    return image


def fireplace_grid():
    """Black bars with holes between them, 2 pixels for each one of a normal texture."""
    image = Image.new("RGBA", (32, 32))
    for start in range(0, 32, 6):
        fill(image, start, 0, start + 1, 31, (16, 16, 18))
        fill(image, 0, start, 31, start + 1, (16, 16, 18))
        fill(image, 0, start, 31, start, (34, 34, 38))
    return image


def fireplace_picture(style):
    """A picture of the fire for the dialog, 64 x 64 pixels."""
    if style == "grid":
        image = fireplace_element(DIAL_STEPS).resize((32, 32), Image.Resampling.NEAREST)
        image.alpha_composite(fireplace_grid())
        return image.resize((64, 64), Image.Resampling.NEAREST)
    image = fireplace_hearth()
    logs = fireplace_logs(lit=True)
    image.alpha_composite(fireplace_flames(turn=0.25), (0, 1))
    image.paste(logs.crop((0, 0, 12, 3)), (2, 13))
    image.paste(logs.crop((12, 0, 15, 3)), (12, 13))
    return image.resize((64, 64), Image.Resampling.NEAREST)


def turbine_blades():
    """One sheet for the moving parts: the hub in the first six rows, a blade below it."""
    image = Image.new("RGBA", (32, 32))
    rng = random.Random(81)
    fill(image, 0, 0, 11, 5, COPPER["base"][1])
    fill(image, 3, 0, 8, 0, COPPER["light"])
    fill(image, 0, 5, 11, 5, COPPER["dark"])
    for y in range(8, 20):
        for x in range(6):
            put(image, x, y, rng.choice(ENAMEL["base"]))
    fill(image, 0, 8, 0, 19, ENAMEL["dark"])
    fill(image, 3, 8, 3, 19, ENAMEL["dark"])
    for x in range(6):
        put(image, x, 18, (206, 60, 48))
        put(image, x, 19, (206, 60, 48))
    return image


def large_turbine_blades():
    """Like the blades of the small turbine: the hub in the first eight rows, a blade below it."""
    image = Image.new("RGBA", (32, 32))
    rng = random.Random(82)
    fill(image, 0, 0, 15, 7, COPPER["base"][1])
    fill(image, 4, 0, 11, 0, COPPER["light"])
    fill(image, 0, 7, 15, 7, COPPER["dark"])
    for y in range(8, 23):
        for x in range(8):
            put(image, x, y, rng.choice(ENAMEL["base"]))
    fill(image, 0, 8, 0, 22, ENAMEL["dark"])
    fill(image, 4, 8, 4, 22, ENAMEL["dark"])
    for y in (18, 19, 21, 22):  # Two red stripes at the tip
        fill(image, 0, y, 7, y, (206, 60, 48))
    return image


def large_turbine_icon():
    """Longer blades and a thicker pole than on the icon of the small turbine."""
    image = Image.new("RGBA", (SIZE, SIZE))
    fill(image, 7, 5, 8, 14, STEEL["base"][0])
    fill(image, 9, 5, 9, 14, STEEL["dark"])
    fill(image, 4, 14, 12, 15, STEEL["dark"])
    fill(image, 4, 14, 12, 14, STEEL["light"])
    for y in range(4):
        put(image, 7, y, ENAMEL["base"][0])
        put(image, 8, y, ENAMEL["dark"])
    for step in range(6):
        y = 6 + (step + 1) // 2
        for x in (5 - step, 10 + step):
            put(image, x, y, ENAMEL["base"][0])
            put(image, x, y + 1, ENAMEL["dark"])
    for x, y in ((7, 0), (8, 0), (0, 9), (0, 10), (15, 9), (15, 10)):
        put(image, x, y, (206, 60, 48))
    fill(image, 6, 4, 9, 6, COPPER["base"][1])
    fill(image, 6, 4, 9, 4, COPPER["light"])
    return image


def turbine_icon():
    image = Image.new("RGBA", (SIZE, SIZE))
    fill(image, 7, 6, 8, 14, STEEL["base"][0])
    fill(image, 8, 6, 8, 14, STEEL["dark"])
    fill(image, 4, 14, 11, 15, STEEL["dark"])
    fill(image, 4, 14, 11, 14, STEEL["light"])
    for x, y in ((7, 0), (7, 1), (7, 2), (7, 3), (7, 4), (5, 6), (4, 7), (3, 8), (2, 8), (1, 9), (10, 6), (11, 7), (12, 8), (13, 8), (14, 9)):
        put(image, x, y, ENAMEL["base"][0])
        put(image, min(x + 1, 15), y, ENAMEL["dark"])
    for x, y in ((7, 0), (1, 9), (14, 9)):
        put(image, x, y, (206, 60, 48))
    fill(image, 7, 5, 8, 6, COPPER["base"][1])
    put(image, 7, 5, COPPER["light"])
    return image


def washing_detergent():
    """A blue bottle with an orange cap."""
    image = Image.new("RGBA", (SIZE, SIZE))
    blue, light, dark = (58, 118, 206), (112, 168, 238), (34, 74, 146)
    fill(image, 6, 1, 9, 3, (232, 128, 44))
    fill(image, 9, 1, 9, 3, (176, 88, 26))
    fill(image, 5, 4, 10, 4, blue)
    fill(image, 4, 5, 11, 14, blue)
    fill(image, 4, 5, 4, 14, light)
    fill(image, 5, 4, 5, 4, light)
    fill(image, 11, 5, 11, 14, dark)
    fill(image, 5, 14, 11, 14, dark)
    fill(image, 5, 7, 10, 11, (240, 244, 248))
    for x, y in ((6, 8), (8, 9), (6, 10), (7, 10), (9, 8)):  # Bubbles on the label
        put(image, x, y, (120, 184, 240))
    return image


def zombie_jerky():
    """A strip of dried meat with a tinge of green."""
    image = Image.new("RGBA", (SIZE, SIZE))
    rng = random.Random(91)
    meat = set()
    for y in range(SIZE):
        for x in range(SIZE):
            along, across = (x - y + 15) / 2, (x + y - 15) / 2 + 0.8 * math.sin(x * 0.9)
            if 2 <= along <= 13 and abs(across) <= 2.1:
                meat.add((x, y))
    for x, y in sorted(meat):
        edge = (x + 1, y) not in meat or (x, y + 1) not in meat
        lit = (x - 1, y) not in meat or (x, y - 1) not in meat
        color = rng.choice([(122, 62, 40), (132, 70, 44), (110, 76, 42), (104, 92, 48)])
        put(image, x, y, (66, 40, 26) if edge else (164, 104, 66) if lit else color)
    return image


# The videos on the VHS tapes from TvVideo.java, and the color of the label. It is the dye in the recipe.
VHS_TAPES = {
    "the_sunshine_makers": (254, 216, 61),
    "balloon_land": (200, 48, 40),
    "the_golden_egg": (249, 128, 29),
    "the_cobweb_hotel": (152, 60, 200),
    "play_safe": (66, 84, 200),
    "christmas_once_a_year": (74, 124, 30),
    "pigs_in_a_polka": (243, 139, 170),
    "the_friendly_ghost": (246, 250, 250),
    "doggone_tired": (131, 84, 50),
    "a_is_for_atom": (128, 210, 36),
}


def vhs_tape(color, seed):
    """A black cassette with a label that somebody wrote on, and two windows that show the reels."""
    rng = random.Random(seed)
    image = Image.new("RGBA", (SIZE, SIZE))
    fill(image, 0, 3, 15, 13, VCR_PLASTIC["base"][0])
    fill(image, 0, 3, 15, 3, VCR_PLASTIC["light"])
    fill(image, 0, 3, 0, 13, VCR_PLASTIC["light"])
    fill(image, 1, 13, 15, 13, VCR_PLASTIC["dark"])
    fill(image, 15, 4, 15, 13, VCR_PLASTIC["dark"])
    fill(image, 2, 4, 13, 7, color)
    fill(image, 2, 7, 13, 7, tuple(round(tone * 0.72) for tone in color))
    fill(image, 3, 5, 12, 6, (244, 240, 226))
    x = 4
    while x < 11:  # The writing
        length = rng.randint(1, 3)
        fill(image, x, 5, min(11, x + length - 1), 5, (72, 74, 92))
        x += length + 1
    for left in (2, 9):
        fill(image, left, 9, left + 4, 11, (24, 20, 20))
        fill(image, left + 1, 9, left + 3, 11, (96, 66, 48))
        put(image, left + 2, 10, WHITE)
    return image


def flashlight(on):
    """Points to the top right."""
    image = Image.new("RGBA", (SIZE, SIZE))
    body, head = set(), set()
    for y in range(SIZE):
        for x in range(SIZE):
            along, across = (x - y + 15) / 2, (x + y - 15) / 2
            if 1.5 <= along <= 8 and abs(across) <= 1:
                body.add((x, y))
            elif 8 < along <= 11 and abs(across) <= 1 + (along - 8) * 0.55:
                head.add((x, y))
            elif 11 < along <= 12 and abs(across) <= 2.5:
                put(image, x, y, (255, 246, 176) if on else (150, 160, 170))
            elif on and 12 < along <= 14.5 and abs(across) <= 2.5 and (x + y) % 2 == 0:
                put(image, x, y, (255, 226, 110))
    shape = body | head
    for x, y in sorted(shape):
        material = COPPER if (x, y) in head else STEEL
        lit = (x - 1, y) not in shape or (x, y - 1) not in shape
        shaded = (x + 1, y) not in shape or (x, y + 1) not in shape
        put(image, x, y, material["light"] if lit else material["dark"] if shaded else material["base"][0])
    put(image, 6, 8, (72, 208, 84) if on else (206, 60, 48))
    return image


def navigation_tablet():
    """A flat device with a copper button below its screen, which shows a map: grass, a lake, a path and a red arrow."""
    image = Image.new("RGBA", (SIZE, SIZE))
    fill(image, 2, 0, 13, 15, STEEL["dark"])  # The body
    fill(image, 2, 0, 12, 14, STEEL["base"][1])
    fill(image, 2, 0, 12, 0, STEEL["light"])
    fill(image, 2, 0, 2, 14, STEEL["light"])
    grass, bush, lake, deep, path = (112, 168, 60), (86, 136, 46), (74, 116, 226), (54, 88, 186), (222, 204, 146)
    colors = {".": grass, "b": bush, "w": lake, "d": deep, "p": path}
    for y, row in enumerate(("..bbp..ww", ".bb.p.wdw", "....p.wdd", "b..pp..wd", "...p.....", "..pp..b..", ".pp..bbb.",
                             "pp....bb.", "p.b......", "..bb.....", "...b.....")):
        for x, cell in enumerate(row):
            put(image, 3 + x, 1 + y, colors[cell])
    for x, y in ((7, 4), (7, 5), (6, 6), (7, 6), (8, 6), (6, 7), (8, 7)):  # The player
        put(image, x, y, (226, 44, 32))
    fill(image, 6, 13, 8, 13, COPPER["light"])  # The button
    return image


MOWER = {"base": [(228, 110, 28), (233, 116, 32), (223, 104, 25)], "light": (252, 158, 78), "dark": (168, 72, 14)}
MOWER_DARK = {"base": [(50, 52, 57), (54, 56, 62), (46, 48, 53)], "light": (82, 85, 92), "dark": (32, 33, 37)}


def mower_noise(material, seed):
    """Like a plate, but without edges, because every part of the model shows only a piece of it."""
    rng = random.Random(seed)
    image = Image.new("RGBA", (SIZE, SIZE))
    for y in range(SIZE):
        for x in range(SIZE):
            put(image, x, y, rng.choice(material["base"]))
    return image


def mower_shell():
    """The sides of the shell. Only the rows 8 to 12 can be seen. The upper ones belong to the higher parts."""
    image = mower_noise(MOWER, seed=181)
    fill(image, 0, 9, 15, 9, MOWER["light"])
    fill(image, 0, 12, 15, 12, MOWER["dark"])
    return image


def mower_top():
    """The whole shell from above, with the front at the top: two stripes, and a dark field with a red stop button."""
    image = mower_noise(MOWER, seed=182)
    fill(image, 1, 1, 14, 1, MOWER["light"])
    fill(image, 3, 2, 12, 2, MOWER["light"])
    fill(image, 1, 14, 14, 14, MOWER["dark"])
    for x in (3, 12):
        fill(image, x, 3, x, 13, MOWER_DARK["base"][0])
    fill(image, 5, 4, 10, 10, MOWER_DARK["base"][0])
    fill(image, 5, 10, 10, 10, MOWER_DARK["dark"])
    fill(image, 7, 7, 8, 8, (206, 40, 32))
    put(image, 7, 7, (246, 112, 98))
    return image


def mower_wheel():
    """A tire around an orange hub. The tread of the tire is the first two rows."""
    image = mower_noise(MOWER_DARK, seed=183)
    for y in range(SIZE):
        for x in range(SIZE):
            distance = math.hypot(x - 7.5, y - 7.5)
            if distance < 2:
                put(image, x, y, STEEL["light"])
            elif distance < 4.5:
                put(image, x, y, MOWER["base"][(x + y) % 3])
            elif distance < 5.3:
                put(image, x, y, MOWER_DARK["dark"])
    for x in range(0, SIZE, 4):
        fill(image, x, 0, x + 1, 1, MOWER_DARK["dark"])
    return image


def mower_light(color):
    image = Image.new("RGBA", (SIZE, SIZE))
    fill(image, 0, 0, 15, 15, color)
    fill(image, 5, 5, 10, 10, tuple(min(255, value + 40) for value in color))
    return image


VACUUM = {"base": [(226, 229, 233), (231, 234, 238), (221, 224, 229)], "light": (248, 250, 252), "dark": (158, 164, 174)}


def vacuum_top():
    """Rings around the middle, because the parts of the disc show it turned in every direction."""
    image = mower_noise(VACUUM, seed=191)
    for y in range(SIZE):
        for x in range(SIZE):
            distance = math.hypot(x - 7.5, y - 7.5)
            if distance > 7:
                put(image, x, y, VACUUM["light"])
            elif 5.5 < distance <= 6.5:
                put(image, x, y, VACUUM["dark"])
            elif distance <= 3.5:
                put(image, x, y, MOWER_DARK["base"][(x + y) % 3])
    return image


def vacuum_side():
    """Only the rows 11 to 14 can be seen: a light edge, the shell and a dark bumper."""
    image = mower_noise(VACUUM, seed=192)
    fill(image, 0, 11, 15, 11, VACUUM["light"])
    fill(image, 0, 13, 15, 15, MOWER_DARK["base"][0])
    fill(image, 0, 13, 15, 13, MOWER_DARK["light"])
    return image


def detergent_slot():
    """The outline of a bottle, for an empty slot."""
    image = Image.new("RGBA", (SIZE, SIZE))
    gray = (85, 85, 85)
    fill(image, 6, 1, 9, 3, gray)
    fill(image, 5, 4, 10, 4, gray)
    fill(image, 4, 5, 4, 14, gray)
    fill(image, 11, 5, 11, 14, gray)
    fill(image, 4, 14, 11, 14, gray)
    return image


FLAME_SHAPE = [
    "......#.......",
    "......##......",
    "..#...##......",
    "..#..####..#..",
    "..#..####..#..",
    ".##.#####.##..",
    ".########.##..",
    ".############.",
    "##############",
    "##############",
    "##############",
    ".############.",
    ".############.",
    "..##########..",
]


def flame(burning):
    """The fire above the fuel slot of the coal generator, or its shape when it is out."""
    image = Image.new("RGBA", (14, 14))
    pixels = {(x, y) for y, row in enumerate(FLAME_SHAPE) for x, pixel in enumerate(row) if pixel == "#"}
    # How many pixels have to be between a pixel and the edge of the flame for each color.
    colors = [(214, 72, 16), (246, 142, 24), (255, 208, 64), (255, 244, 176)]
    for x, y in pixels:
        depth = 0
        while depth < 3 and {(x - depth - 1, y), (x + depth + 1, y), (x, y - depth - 1)} <= pixels:
            depth += 1
        put(image, x, y, colors[depth] if burning else (139, 139, 139))
    return image


def coal_generator_dialog():
    image = dialog(slots=[(26, 46)])
    image.alpha_composite(flame(burning=False), (27, 28))
    return image


def paintbrush_dialog():
    """A field for the list of facades and one for its scrollbar."""
    image = panel()
    sunken(image, 8, 18, 151, 143, (139, 139, 139))
    sunken(image, 156, 18, 167, 143, (139, 139, 139))
    return image


def dimmer_switch_dialog():
    """A round plate behind the dial. DimmerSwitchScreen draws the tick marks, the labels and the knob."""
    image = panel()
    dial_plate(image, 88, 85)
    return image


def motion_sensor_dialog():
    """MotionSensorScreen draws the rest."""
    image = panel(width=256)
    dial_plate(image, 74, 85)
    return image


def dial_plate(image, middle_x, middle_y):
    for y in range(middle_y - 65, middle_y + 65):
        for x in range(middle_x - 65, middle_x + 65):
            distance = math.hypot(x + 0.5 - middle_x, y + 0.5 - middle_y)
            if distance <= 64:
                rim = GUI_LIGHT if x + y > middle_x + middle_y else (139, 139, 139)
                put(image, x, y, rim if distance > 63 else (222, 220, 212))


def dimmer_knob():
    """The knob of the dial, 64 x 64 pixels. It points up. The game turns it."""
    size = 64
    image = Image.new("RGBA", (size, size))
    middle = (size - 1) / 2
    for y in range(size):
        for x in range(size):
            distance = math.hypot(x - middle, y - middle)
            angle = math.degrees(math.atan2(x - middle, middle - y))
            if distance <= 30 - (1.5 if int(angle // 7.5) % 2 else 0):  # The grip has notches
                put(image, x, y, (40, 38, 36) if distance > 26 else (92, 89, 83) if distance > 24.5 else (66, 64, 60))
    fill(image, 30, 6, 33, 22, COPPER["base"][1])
    fill(image, 30, 6, 30, 22, COPPER["light"])
    fill(image, 33, 6, 33, 22, COPPER["dark"])
    return image


GUI_LIGHT, GUI_GRAY, GUI_DARK = (255, 255, 255), (198, 198, 198), (85, 85, 85)


def dialog(slots, bar=None, extra_height=0):
    """The background of a dialog with slots, the inventory of the player and, if there is one, a sunken bar."""
    image = panel(height=166 + extra_height)
    inventory = [(8 + 18 * column, 84 + extra_height + 18 * row) for row in range(3) for column in range(9)]
    hotbar = [(8 + 18 * column, 142 + extra_height) for column in range(9)]
    for x, y in slots + inventory + hotbar:
        sunken(image, x, y, x + 15, y + 15, (139, 139, 139))
    if bar:
        sunken(image, *bar, (72, 74, 80))
    return image


def panel(height=166, width=176):
    """An empty dialog in a picture of 256 x 256, like those of the game."""
    image = Image.new("RGBA", (256, 256))
    fill(image, 2, 0, width - 3, height - 1, BLACK)
    fill(image, 0, 2, width - 1, height - 3, BLACK)
    fill(image, 1, 1, width - 2, height - 2, BLACK)
    fill(image, 2, 1, width - 4, height - 4, GUI_LIGHT)
    fill(image, 1, 2, 3, height - 4, GUI_LIGHT)
    fill(image, 3, height - 4, width - 3, height - 2, GUI_DARK)
    fill(image, width - 4, 3, width - 2, height - 3, GUI_DARK)
    fill(image, 3, 3, width - 4, height - 4, GUI_GRAY)
    return image


def sunken(image, x0, y0, x1, y1, color):
    """A sunken field. The corners are those of the inside, and are included."""
    fill(image, x0 - 1, y0 - 1, x1 + 1, y1 + 1, GUI_LIGHT)
    fill(image, x0 - 1, y0 - 1, x1, y0 - 1, (55, 55, 55))
    fill(image, x0 - 1, y0 - 1, x0 - 1, y1, (55, 55, 55))
    put(image, x1 + 1, y0 - 1, (139, 139, 139))
    put(image, x0 - 1, y1 + 1, (139, 139, 139))
    fill(image, x0, y0, x1, y1, color)


def automatic_timer_dialog():
    """AutomaticTimerScreen draws the rest."""
    image = panel()
    day_bar(image, top=92)
    return image


def robot_dialog(extra_height=0):
    """RobotScreen draws the rest."""
    image = panel(height=166 + extra_height)
    day_bar(image, top=121)
    return image


def teleporter_dialog():
    """The list of the other Teleporters and its scrollbar. TeleporterScreen draws the rest."""
    image = panel(height=202, width=200)
    sunken(image, 8, 61, 175, 180, (55, 55, 55))
    sunken(image, 180, 61, 191, 180, (139, 139, 139))
    return image


def navigation_tablet_dialog():
    """A dark screen for the map. NavigationTabletScreen draws the map, the player and the battery."""
    image = panel(height=197)
    sunken(image, 8, 18, 167, 177, (36, 38, 43))
    return image


def player_arrow():
    """The player on the map of the Navigation Tablet, 11 x 11 pixels: a red arrow with a white edge, so that it is easy to see on
    every color. It points up. The game turns it."""
    rows = ("....www....",
            "....wrw....",
            "...wwrww...",
            "...wrrrw...",
            "..wwrrrww..",
            "..wrrrrrw..",
            ".wwrrrrrww.",
            ".wrrrrrrrw.",
            ".wrrrwrrrw.",
            ".wrwwwwwrw.",
            ".www...www.")
    image = Image.new("RGBA", (11, 11))
    for y, row in enumerate(rows):
        for x, cell in enumerate(row):
            if cell != ".":
                put(image, x, y, WHITE if cell == "w" else (214, 30, 24))
    return image


def config_tool_dialog():
    """A field for each side of the block, unwrapped into a cross. ConfigToolScreen draws the sides."""
    image = panel(height=184, width=228)
    for column, row in ((1, 0), (0, 1), (1, 1), (2, 1), (3, 1), (1, 2)):
        x, y = 10 + 52 * column, 20 + 52 * row
        sunken(image, x, y, x + 51, y + 51, (139, 139, 139))
    return image


def mower_plants_dialog():
    """A field for the list of plants and one for its scrollbar."""
    image = panel(height=184)
    sunken(image, 8, 31, 151, 138, (139, 139, 139))
    sunken(image, 156, 31, 167, 138, (139, 139, 139))
    return image


def day_bar(image, top):
    """The sky of a whole day from midnight to midnight, and a dark strip below it."""
    sunken(image, 8, top, 167, top + 13, (74, 76, 82))
    night, dawn, day = (22, 26, 62), (238, 146, 84), (122, 186, 240)
    for x in range(160):
        hour = x * 24 / 160
        from_noon = abs(hour - 12)
        # Light from 6 to 18 o'clock, with an hour of dawn on both sides
        if from_noon < 5:
            color = day
        elif from_noon < 6:
            color = tuple(round(a + (b - a) * (from_noon - 5)) for a, b in zip(day, dawn))
        elif from_noon < 7:
            color = tuple(round(a + (b - a) * (from_noon - 6)) for a, b in zip(dawn, night))
        else:
            color = night
        fill(image, 8 + x, top, 8 + x, top + 8, color)
    rng = random.Random(161)
    for _ in range(22):
        x = rng.choice([rng.randint(2, 30), rng.randint(129, 157)])
        put(image, 8 + x, top + 1 + rng.randint(0, 6), rng.choice([WHITE, (150, 156, 196)]))
    for y in range(9):
        for x in range(9):
            if math.hypot(x - 4, y - 4) <= 3.6:
                put(image, 84 + x, top + y, (255, 224, 92))


def toggle_track():
    """The groove of a toggle switch, 48 x 24 pixels: the color of the day on the left, that of the night on the right."""
    image = Image.new("RGBA", (48, 24))
    for y in range(24):
        for x in range(48):
            distance = math.hypot(x - min(max(x, 11.5), 35.5), y - 11.5)
            if distance <= 11.8:
                color = tuple(round(a + (b - a) * x / 47) for a, b in zip((122, 186, 240), (34, 42, 84)))
                put(image, x, y, ((55, 55, 55) if y < 12 else GUI_LIGHT) if distance > 10.6 else color)
    return image


def toggle_knob(highlighted):
    size = 24
    image = Image.new("RGBA", (size, size))
    middle = (size - 1) / 2
    for y in range(size):
        for x in range(size):
            distance = math.hypot(x - middle, y - middle)
            if distance <= 10.6:
                upper = x + y < size - 1
                put(image, x, y, (GUI_LIGHT if highlighted else (40, 40, 42)) if distance > 9.4
                    else (250, 250, 250) if distance > 8.2 and upper else (150, 150, 150) if distance > 8.2 else (214, 214, 214))
    return image


def sun_icon():
    image = Image.new("RGBA", (SIZE, SIZE))
    for y in range(SIZE):
        for x in range(SIZE):
            distance = math.hypot(x - 7.5, y - 7.5)
            if distance <= 4.2:
                put(image, x, y, (255, 214, 64) if distance <= 3.2 else (226, 146, 28))
    for near, far in ((1, 1), (14, 14)):
        fill(image, 7, near, 8, far, (226, 146, 28))
        fill(image, near, 7, far, 8, (226, 146, 28))
    for x, y in ((3, 3), (12, 3), (3, 12), (12, 12)):
        put(image, x, y, (226, 146, 28))
    return image


def moon_icon():
    image = Image.new("RGBA", (SIZE, SIZE))
    for y in range(SIZE):
        for x in range(SIZE):
            if math.hypot(x - 7.5, y - 7.5) <= 6.6 and math.hypot(x - 10.5, y - 5.5) > 5.4:
                edge = math.hypot(x - 7.5, y - 7.5) > 5.6 or math.hypot(x - 10.5, y - 5.5) <= 6.3
                put(image, x, y, (74, 84, 132) if edge else (196, 206, 238))
    return image


def map_slot():
    """The outline of a map, for an empty slot."""
    image = Image.new("RGBA", (SIZE, SIZE))
    gray = (85, 85, 85)
    fill(image, 2, 2, 13, 2, gray)
    fill(image, 2, 13, 13, 13, gray)
    fill(image, 2, 2, 2, 13, gray)
    fill(image, 13, 2, 13, 13, gray)
    # The torn edges
    for x, y in ((2, 5), (2, 10), (13, 4), (13, 9)):
        image.putpixel((x, y), (0, 0, 0, 0))
        put(image, x + (1 if x == 2 else -1), y, gray)
    fill(image, 5, 6, 7, 6, gray)
    fill(image, 8, 9, 10, 9, gray)
    return image


ICON_SIZE = 32
CLOUD = [(10, 9, 6), (17, 7, 7), (24, 10, 5), (14, 12, 5), (20, 12, 5)]  # The middle and the radius of each part


def in_cloud(x, y, shift_x=0, shift_y=0, grow=0.0):
    return any(math.hypot(x - middle_x - shift_x, y - middle_y - shift_y) <= radius + grow for middle_x, middle_y, radius in CLOUD) \
        and y <= 14 + shift_y + grow


def cloud(image, color, shade, shift_x=0, shift_y=0, outline=None):
    for y in range(ICON_SIZE):
        for x in range(ICON_SIZE):
            if in_cloud(x, y, shift_x, shift_y):
                put(image, x, y, shade if y >= 12 + shift_y else color)
            elif outline and in_cloud(x, y, shift_x, shift_y, grow=1.0):
                put(image, x, y, outline)


def disc(image, middle_x, middle_y, radius, color):
    for y in range(image.height):
        for x in range(image.width):
            if math.hypot(x - middle_x, y - middle_y) <= radius:
                put(image, x, y, color)


def weather_icon():
    """The icon on the desktop: the sun behind a cloud."""
    image = Image.new("RGBA", (ICON_SIZE, ICON_SIZE))
    disc(image, 21, 11, 8, SCREEN_BLACK)
    disc(image, 21, 11, 7, (255, 206, 56))
    for x0, y0, x1, y1 in ((20, 0, 21, 1), (30, 10, 31, 11), (28, 3, 28, 3), (13, 3, 13, 3), (28, 18, 28, 18)):
        fill(image, x0, y0, x1, y1, (255, 206, 56))
    cloud(image, SCREEN_WHITE, (190, 200, 214), shift_x=-3, shift_y=13, outline=SCREEN_BLACK)
    return image


def paint_icon():
    """The icon on the desktop: a palette with a brush."""
    image = Image.new("RGBA", (ICON_SIZE, ICON_SIZE))
    for y in range(ICON_SIZE):
        for x in range(ICON_SIZE):
            distance = math.hypot((x - 14.5) / 14.5, (y - 18.5) / 12.5)
            if distance <= 1 and math.hypot(x - 18, y - 25) > 2.6:
                edge = distance > 0.91 or math.hypot(x - 18, y - 25) <= 3.6
                put(image, x, y, SCREEN_BLACK if edge else (222, 178, 112))
    for x, y, color in ((7, 13, (255, 0, 0)), (14, 10, (229, 229, 51)), (5, 20, (64, 64, 255)), (10, 26, (0, 124, 0)),
                        (22, 13, (127, 63, 178))):
        disc(image, x, y, 2.3, color)
    # The brush goes from the top right to the middle.
    for i in range(12):
        x, y = 30 - i, 1 + i
        for dx, dy in ((-1, 0), (0, 0), (0, 1), (1, 1), (-1, -1)):
            if 0 <= x + dx < ICON_SIZE and 0 <= y + dy < ICON_SIZE:
                put(image, x + dx, y + dy, SCREEN_BLACK if (dx, dy) in ((-1, -1), (1, 1)) else (244, 154, 48))
    fill(image, 16, 13, 18, 15, (150, 154, 162))
    fill(image, 13, 15, 16, 18, SCREEN_BLACK)
    fill(image, 14, 15, 16, 17, (206, 52, 44))
    return image


def landscape(sky, ground):
    image = Image.new("RGBA", (ICON_SIZE, ICON_SIZE))
    fill(image, 0, 0, 31, 31, sky)
    for x in range(ICON_SIZE):
        hill = 27 - round(2.4 * math.sin(x / 31 * math.pi * 1.4 + 0.5))
        fill(image, x, hill, x, 31, ground)
    return image


def weather_clear(night):
    image = landscape((22, 28, 62) if night else (92, 164, 240), (20, 62, 40) if night else (62, 160, 60))
    if night:
        for x, y in ((4, 4), (9, 13), (13, 3), (27, 6), (24, 18), (3, 20), (29, 14)):
            put(image, x, y, SCREEN_WHITE)
        for y in range(ICON_SIZE):
            for x in range(ICON_SIZE):
                if math.hypot(x - 17, y - 11) <= 7 and math.hypot(x - 20.5, y - 8.5) > 6:
                    put(image, x, y, (236, 236, 206))
        return image
    disc(image, 16, 12, 6, (255, 206, 56))
    for turn in range(8):
        for distance in (8, 9, 10):
            x, y = 16 + distance * math.cos(turn * math.pi / 4), 12 + distance * math.sin(turn * math.pi / 4)
            put(image, round(x), round(y), (255, 206, 56))
    return image


def weather_cloudy():
    image = landscape((150, 172, 194), (150, 148, 72))
    cloud(image, (246, 246, 246), (206, 212, 220), shift_x=-7, shift_y=6)
    cloud(image, (226, 230, 234), (186, 194, 204), shift_x=4)
    return image


def weather_rain(turn, thunder=False, flash=False):
    """The drops fall by 8 pixels, and then the animation starts again."""
    image = landscape((150, 150, 178) if flash else (52, 56, 78) if thunder else (104, 122, 146), (30, 74, 44) if thunder else (48, 112, 54))
    for column, x in enumerate(range(3, 31, 4)):
        for y in range(-8, ICON_SIZE, 8):
            top = y + round(turn * 8) + column * 3 % 8
            for drop in range(top, top + 3):
                if 12 <= drop < 28:
                    put(image, x, drop, (120, 170, 250))
    if flash:
        for x, y in ((17, 14), (16, 15), (15, 16), (14, 17), (15, 18), (16, 18), (17, 18), (16, 19), (15, 20), (14, 21), (13, 22), (12, 23)):
            fill(image, x, y, x + 1, y, (255, 240, 120))
    cloud(image, (108, 112, 128) if thunder else (196, 202, 212), (78, 82, 98) if thunder else (156, 164, 178))
    return image


def weather_snow(turn):
    image = landscape((150, 166, 190), (244, 246, 250))
    for column, x in enumerate(range(3, 31, 4)):
        for y in range(-8, ICON_SIZE, 8):
            flake = y + round(turn * 8) + column * 3 % 8
            if 12 <= flake < 27:
                put(image, x + (1 if (flake // 2) % 2 else 0), flake, (255, 255, 255))
    cloud(image, (222, 226, 232), (184, 192, 204))
    return image


def weather_none():
    """A question mark."""
    image = Image.new("RGBA", (ICON_SIZE, ICON_SIZE))
    fill(image, 0, 0, 31, 31, (58, 20, 26))
    for y, row in enumerate([".####.", "##..##", "##..##", "....##", "...##.", "..##..", "..##..", "......", "..##..", "..##.."]):
        for x, cell in enumerate(row):
            if cell == "#":
                fill(image, 10 + 2 * x, 6 + 2 * y, 11 + 2 * x, 7 + 2 * y, SCREEN_ORANGE)
    return image


def animation(draw, frames, size=SIZE):
    """All frames of an animated texture below each other. The game needs an .mcmeta file as well."""
    image = Image.new("RGBA", (size, size * frames))
    for frame in range(frames):
        image.paste(draw(frame / frames), (0, size * frame))
    return image


BLOCK_TEXTURES = {
    "wire_end": wire_end,
    "marker_copper": lambda: marker(COPPER),
    "marker_copper_black": lambda: marker(COPPER, BLACK),
    "marker_copper_white": lambda: marker(COPPER, WHITE),
    "marker_redstone_black": lambda: marker(REDSTONE, BLACK),
    "marker_redstone_black_on": lambda: marker(REDSTONE_ON, BLACK),
    "marker_redstone_white": lambda: marker(REDSTONE, WHITE),
    "marker_redstone_white_on": lambda: marker(REDSTONE_ON, WHITE),
    "redstone_converter": redstone_converter,
    "redstone_relay_end": redstone_relay_end,
    "redstone_relay_side": lambda: redstone_relay_side(on=False),
    "redstone_relay_side_on": lambda: redstone_relay_side(on=True),
    "creative_power_source": creative_power_source,
    "coal_generator_side": generator_side,
    "coal_generator_top": generator_top,
    "coal_generator_front": generator_front,
    "coal_generator_front_on": lambda: animation(generator_front, frames=16),
    "portable_reactor_side": reactor_side,
    "portable_reactor_top": reactor_top,
    "portable_reactor_front": reactor_front,
    "portable_reactor_front_on": lambda: animation(reactor_front, frames=16, size=REACTOR_SIZE),
    "booster_side": booster_side,
    "booster_front": lambda: gate_side(outline=WHITE),
    "booster_back": lambda: gate_side(outline=BLACK),
    "power_meter_box": power_meter_box,
    "power_meter_parts": power_meter_parts,
    "power_meter_face": power_meter_face,
    "power_meter_glass": power_meter_glass,
    "power_meter_glass_front": power_meter_glass_front,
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
    "switch_cover": lambda: switch_cover(on=False),
    "switch_cover_on": lambda: switch_cover(on=True),
    "doorbell_side": lambda: plate(PLASTIC, seed=24),
    "doorbell_end": doorbell_end,
    **{f"doorbell_{part}{'_on' if powered else ''}{'_pressed' if pressed else ''}":
           lambda draw=draw, powered=powered, pressed=pressed: draw(powered, pressed)
       for part, draw in (("front", doorbell_front), ("cover", doorbell_cover))
       for powered in (False, True) for pressed in (False, True)},
    "dimmer_switch_side": switch_side,
    **{f"dimmer_switch_front_{dial}": lambda dial=dial: dimmer_front(dial) for dial in range(DIAL_STEPS + 1)},
    "outlet_side": outlet_side,
    "outlet_front": outlet_front,
    "outlet_front_on": lambda: outlet_front(powered=True),
    "outlet_front_overloaded": lambda: outlet_front(overloaded=True),
    "outlet_cover": outlet_cover,
    "outlet_cover_on": lambda: outlet_cover(powered=True),
    "outlet_cover_overloaded": lambda: outlet_cover(overloaded=True),
    "lamp_base": lamp_base,
    "lamp": lambda: lamp(lit=False),
    "lamp_on": lambda: lamp(lit=True),
    "floor_lamp_top": lambda: floor_lamp_top(lit=False),
    "floor_lamp_top_on": lambda: floor_lamp_top(lit=True),
    "floor_lamp_bottom": floor_lamp_bottom,
    "chandelier_metal": chandelier_metal,
    "chandelier_top": chandelier_top,
    "chandelier_candle": chandelier_candle,
    "chandelier_glass": lambda: chandelier_glass(lit=False),
    "chandelier_glass_on": lambda: chandelier_glass(lit=True),
    "ceiling_fan_top": ceiling_fan_top,
    "ceiling_fan_side": ceiling_fan_side,
    "ceiling_fan_bottom": ceiling_fan_bottom,
    "exterior_wall_lamp_metal": wall_lamp_metal,
    "exterior_wall_lamp_glass": lambda: wall_lamp_glass(lit=False),
    "exterior_wall_lamp_glass_on": lambda: wall_lamp_glass(lit=True),
    "exterior_wall_lamp_lattice": wall_lamp_lattice,
    "uv_light_side": uv_light_side,
    "uv_light_top": uv_light_top,
    "uv_light_bottom": lambda: uv_light_bottom(lit=False),
    "uv_light_bottom_on": lambda: uv_light_bottom(lit=True),
    "uv_light_glow": uv_light_glow,
    "washing_machine_front": washing_machine_front,
    "washing_machine_front_on": lambda: animation(washing_machine_front, frames=8),
    "washing_machine_back": lambda: machine_side(ENAMEL, seed=54, plug=True),
    "washing_machine_side": lambda: machine_side(ENAMEL, seed=55, plug=False),
    "washing_machine_top": washing_machine_top,
    "microwave_front": microwave_front,
    "microwave_front_on": lambda: animation(microwave_front, frames=8),
    "microwave_side": lambda: machine_side(STEEL, seed=61, plug=True),
    "charging_station_top": lambda: charging_station_top(charging=False),
    "charging_station_top_on": lambda: charging_station_top(charging=True),
    "charging_station_side": charging_station_side,
    "charging_station_bottom": lambda: gate_side(outline=BLACK),
    "vintage_tv_wood": tv_wood,
    "vintage_tv_front": tv_front,
    "vintage_tv_back": tv_back,
    "vintage_tv_screen": tv_screen,
    "vintage_tv_screen_on": lambda: animation(tv_screen, frames=16, size=TV_SIZE),
    "vintage_tv_knob": tv_knob,
    "vintage_tv_leg": tv_leg,
    "vcr_front": vcr_front,
    "vcr_side": vcr_side,
    "vcr_top": vcr_top,
    "vcr_back": vcr_back,
    "vcr_display": lambda: vcr_display(VCR_CLOCK, on=False),
    "vcr_display_clock": lambda: animation(lambda turn: vcr_display(VCR_CLOCK, on=turn == 0), frames=2, size=TV_SIZE),
    "vcr_display_play": lambda: vcr_display(VCR_PLAY),
    "vintage_radio_wood": radio_wood,
    "vintage_radio_front": radio_front,
    "vintage_radio_back": radio_back,
    "vintage_radio_column": radio_column,
    "vintage_radio_dial": lambda: radio_dial(lit=False),
    "vintage_radio_dial_on": lambda: radio_dial(lit=True),
    "vintage_radio_knob": radio_knob,
    "vintage_radio_needle": radio_needle,
    "computer_front": computer_front,
    "computer_side": lambda: computer_side(vents=False),
    "computer_side_vents": lambda: computer_side(vents=True),
    "computer_top": computer_top,
    "computer_back": computer_back,
    "computer_keyboard": computer_keyboard,
    "computer_screen": lambda: computer_screen(on=False),
    "computer_screen_on": lambda: computer_screen(on=True),
    "printer_front": printer_front,
    "printer_side": printer_side,
    "printer_top": printer_top,
    "printer_back": printer_back,
    "printer_knob": printer_knob,
    "printer_paper": lambda: printer_paper(printed=False),
    "printer_paper_printed": lambda: printer_paper(printed=True),
    "printer_light": lambda: printer_light(on=False),
    "printer_light_on": lambda: printer_light(on=True),
    "printer_light_blinking": lambda: animation(lambda turn: printer_light(on=turn == 0), frames=2),
    "automatic_timer_side": switch_side,
    "automatic_timer_front": lambda: automatic_timer_front(on=False),
    "automatic_timer_front_on": lambda: automatic_timer_front(on=True),
    "daylight_sensor_side": daylight_sensor_side,
    "daylight_sensor_front": lambda: daylight_sensor_front(inverted=False, on=False),
    "daylight_sensor_front_on": lambda: daylight_sensor_front(inverted=False, on=True),
    "daylight_sensor_front_inverted": lambda: daylight_sensor_front(inverted=True, on=False),
    "daylight_sensor_front_inverted_on": lambda: daylight_sensor_front(inverted=True, on=True),
    "daylight_sensor_back": lambda: plate(PLASTIC, seed=28),
    "daylight_sensor_top": daylight_sensor_top,
    "daylight_sensor_dome": daylight_sensor_dome,
    "daylight_sensor_cell": daylight_sensor_cell,
    "motion_sensor_side": switch_side,
    "motion_sensor_back": motion_sensor_back,
    "motion_sensor_front": lambda: motion_sensor_front(on=False),
    "motion_sensor_front_on": lambda: motion_sensor_front(on=True),
    "electric_fireplace_wood": fireplace_wood,
    "electric_fireplace_front": fireplace_front,
    "electric_fireplace_back": lambda: fireplace_input(seed=153),
    "electric_fireplace_bottom": lambda: fireplace_input(seed=154),
    "electric_fireplace_slate": fireplace_slate,
    "electric_fireplace_hearth": fireplace_hearth,
    "electric_fireplace_logs": lambda: fireplace_logs(lit=False),
    "electric_fireplace_logs_on": lambda: fireplace_logs(lit=True),
    "electric_fireplace_flames": lambda: animation(fireplace_flames, frames=20),
    "electric_fireplace_grid": fireplace_grid,
    "electric_fireplace_element": lambda: fireplace_element(power=0),
    **{f"electric_fireplace_element_{power}": lambda power=power: fireplace_element(power) for power in range(1, 11)},
    "solar_panel_top": solar_panel_top,
    "solar_panel_side": solar_panel_side,
    "solar_panel_bottom": solar_panel_bottom,
    "power_bank_side": power_bank_side,
    "energy_converter_side": energy_converter_side,
    "energy_converter_front_input": lambda: energy_converter_front(BLACK),
    "energy_converter_front_output": lambda: energy_converter_front(WHITE),
    **{f"power_bank_front_{bars}": lambda bars=bars: power_bank_front(bars) for bars in range(11)},
    "recessed_light_side": recessed_light_side,
    "recessed_light_top": recessed_light_top,
    "recessed_light_bottom": lambda: recessed_light_bottom(lit=False),
    "recessed_light_bottom_on": lambda: recessed_light_bottom(lit=True),
    "variable_piston_side": variable_piston_side,
    "variable_piston_top": variable_piston_top,
    "variable_piston_top_sticky": variable_piston_top_sticky,
    "variable_piston_bottom": variable_piston_bottom,
    "variable_piston_inside": variable_piston_inside,
    "variable_piston_rod": variable_piston_rod,
    "teleporter_side": teleporter_side,
    "teleporter_bottom": teleporter_bottom,
    "teleporter_top": teleporter_top,
    "teleporter_circle": lambda: teleporter_circle(powered=False),
    "teleporter_circle_on": lambda: teleporter_circle(powered=True),
}

# Every picture with a marker that belongs to a face which the Config Tool can change. FaceWiringModel finds them by the name.
BLOCK_TEXTURES |= {f"{name}_blank": lambda draw=BLOCK_TEXTURES[name]: without_marker(draw) for name in (
    "switch_side", "dimmer_switch_side", "automatic_timer_side", "motion_sensor_side", "outlet_side", "doorbell_end", "power_bank_side",
    "energy_converter_side",
    "charging_station_bottom", "coal_generator_side", "coal_generator_top", "portable_reactor_side",
    "portable_reactor_top", "redstone_relay_end", "booster_front", "booster_back",
    "gate_front", "gate_side", "uv_light_top", "recessed_light_side", "recessed_light_top",
    "teleporter_side", "teleporter_bottom", "variable_piston_side", "variable_piston_bottom")}
BLOCK_TEXTURES["creative_power_source_blank"] = lambda: creative_power_source(connected=False)


ITEM_TEXTURES = {
    "wrench": wrench,
    "wire_tool": wire_tool,
    "paintbrush": paintbrush,
    "config_tool": config_tool,
    "handbook": handbook,
    "hazmat_hood": lambda: hazmat_icon("hood"),
    "hazmat_jacket": lambda: hazmat_icon("jacket"),
    "hazmat_pants": lambda: hazmat_icon("pants"),
    "hazmat_boots": lambda: hazmat_icon("boots"),
    "small_wind_turbine": turbine_icon,
    "large_wind_turbine": large_turbine_icon,
    "floor_lamp": floor_lamp_icon,
    "ceiling_fan": ceiling_fan_icon,
    "washing_detergent": washing_detergent,
    "zombie_jerky": zombie_jerky,
    "flashlight": lambda: flashlight(on=False),
    "flashlight_on": lambda: flashlight(on=True),
    "navigation_tablet": navigation_tablet,
    "robot_lawnmower_shell": mower_shell,
    "robot_lawnmower_top": mower_top,
    "robot_lawnmower_base": lambda: mower_noise(MOWER_DARK, seed=184),
    "robot_lawnmower_wheel": mower_wheel,
    "robot_lawnmower_contact": lambda: mower_noise(COPPER, seed=185),
    "robotic_vacuum_top": vacuum_top,
    "robotic_vacuum_side": vacuum_side,
    "robotic_vacuum_base": lambda: mower_noise(MOWER_DARK, seed=193),
    "robotic_vacuum_contact": lambda: mower_noise(COPPER, seed=194),
    "robotic_vacuum_light_none": lambda: mower_light((92, 96, 92)),
    "robotic_vacuum_light_green": lambda: mower_light((64, 214, 84)),
    "robotic_vacuum_light_orange": lambda: mower_light((250, 156, 36)),
    "robotic_vacuum_light_red": lambda: mower_light((232, 48, 40)),
    "robot_lawnmower_light_none": lambda: mower_light((92, 96, 92)),
    "robot_lawnmower_light_green": lambda: mower_light((64, 214, 84)),
    "robot_lawnmower_light_orange": lambda: mower_light((250, 156, 36)),
    "robot_lawnmower_light_red": lambda: mower_light((232, 48, 40)),
}


for number, (video, label) in enumerate(VHS_TAPES.items()):
    ITEM_TEXTURES[f"vhs_tape_{video}"] = lambda label=label, number=number: vhs_tape(label, seed=200 + number)


ENTITY_TEXTURES = {
    "small_wind_turbine_blades": turbine_blades,
    "large_wind_turbine_blades": large_turbine_blades,
    "ceiling_fan_blades": ceiling_fan_blades,
}


# The places of the slots and bars have to be the same as in the menu and screen classes.
DIALOG_TEXTURES = {
    "washing_machine": lambda: dialog(slots=[(20, 28), (44, 28)], bar=(69, 33, 106, 38)),
    "microwave": lambda: dialog(slots=[(44, 28), (116, 28)], bar=(69, 33, 106, 38)),
    "charging_station": lambda: dialog(
        slots=[(80, 28)] + [(8 + 18 * column, 84 + 18 * row) for row in range(3) for column in range(9)],
        bar=(105, 18, 110, 53), extra_height=68),
    "redstone_converter": panel,
    "paintbrush": paintbrush_dialog,
    "config_tool": config_tool_dialog,
    "navigation_tablet": navigation_tablet_dialog,
    "dimmer_switch": dimmer_switch_dialog,
    "coal_generator": coal_generator_dialog,
    "automatic_timer": automatic_timer_dialog,
    "robot": robot_dialog,
    "robotic_vacuum": lambda: dialog(slots=[(8 + 18 * column, 34) for column in range(9)]),
    "robot_lawnmower": lambda: robot_dialog(extra_height=18),
    "robot_lawnmower_collector": lambda: dialog(slots=[(8 + 18 * column, 34) for column in range(9)], extra_height=18),
    "robot_lawnmower_plants": mower_plants_dialog,
    "daylight_sensor": panel,
    "energy_converter": panel,
    "motion_sensor": motion_sensor_dialog,
    "electric_fireplace": panel,
    "doorbell": panel,
    "teleporter": teleporter_dialog,
    "variable_piston": lambda: panel(height=182),
    "printer": lambda: dialog(slots=[(80, 22)], bar=(69, 46, 106, 51)),
}


SLOT_TEXTURES = {
    "detergent": detergent_slot,
    "map": map_slot,
}


COAL_GENERATOR_TEXTURES = {
    "flame": lambda: flame(burning=True),
}


DIMMER_SWITCH_TEXTURES = {
    "knob": dimmer_knob,
}


NAVIGATION_TABLET_TEXTURES = {
    "player": player_arrow,
}


DAYLIGHT_SENSOR_TEXTURES = {
    "track": toggle_track,
    "knob": lambda: toggle_knob(highlighted=False),
    "knob_highlighted": lambda: toggle_knob(highlighted=True),
    "sun": sun_icon,
    "moon": moon_icon,
}


ELECTRIC_FIREPLACE_TEXTURES = {
    "flames": lambda: fireplace_picture("flames"),
    "grid": lambda: fireplace_picture("grid"),
}


COMPUTER_TEXTURES = {
    "weather": weather_icon,
    "paint": paint_icon,
}


WEATHER_TEXTURES = {
    "clear": lambda: weather_clear(night=False),
    "clear_night": lambda: weather_clear(night=True),
    "cloudy": weather_cloudy,
    "rain": lambda: animation(weather_rain, frames=4, size=ICON_SIZE),
    "snow": lambda: animation(weather_snow, frames=8, size=ICON_SIZE),
    # The drops fall four times in the same time as there is lightning once.
    "thunderstorm": lambda: animation(lambda turn: weather_rain(turn * 4 % 1, thunder=True, flash=turn < 0.1), frames=16, size=ICON_SIZE),
    "none": weather_none,
}


FOLDERS = {
    "block": BLOCK_TEXTURES,
    "item": ITEM_TEXTURES,
    "entity": ENTITY_TEXTURES,
    "entity/equipment/humanoid": {"hazmat": hazmat_suit},
    "entity/equipment/humanoid_leggings": {"hazmat": hazmat_suit_pants},
    "entity/equipment/humanoid_baby": {"hazmat": hazmat_suit_baby},
    "gui/container": DIALOG_TEXTURES,
    "gui/sprites/container/slot": SLOT_TEXTURES,
    "gui/sprites/container/coal_generator": COAL_GENERATOR_TEXTURES,
    "gui/sprites/container/dimmer_switch": DIMMER_SWITCH_TEXTURES,
    "gui/sprites/container/navigation_tablet": NAVIGATION_TABLET_TEXTURES,
    "gui/sprites/container/daylight_sensor": DAYLIGHT_SENSOR_TEXTURES,
    "gui/sprites/container/electric_fireplace": ELECTRIC_FIREPLACE_TEXTURES,
    "gui/sprites/container/computer": COMPUTER_TEXTURES,
    "gui/sprites/container/computer/weather": WEATHER_TEXTURES,
}

# Animated textures, and for how many game ticks every frame is shown.
FRAME_TIMES = {
    "block/coal_generator_front_on": 2,
    "block/portable_reactor_front_on": 3,
    "block/washing_machine_front_on": 2,
    "block/microwave_front_on": 4,
    "block/vintage_tv_screen_on": 2,
    "block/vcr_display_clock": 10,
    "block/electric_fireplace_flames": 2,
    "block/printer_light_blinking": 4,
    "gui/sprites/container/computer/weather/rain": 3,
    "gui/sprites/container/computer/weather/snow": 5,
    "gui/sprites/container/computer/weather/thunderstorm": 3,
}


def main():
    for folder, textures in FOLDERS.items():
        (OUTPUT / folder).mkdir(parents=True, exist_ok=True)
        for name, draw in textures.items():
            draw().save(OUTPUT / folder / f"{name}.png", optimize=True)
    for name, ticks in FRAME_TIMES.items():
        settings = json.dumps({"animation": {"frametime": ticks}}, indent=2)
        (OUTPUT / f"{name}.png.mcmeta").write_text(settings + "\n")
    print(f"Wrote {sum(map(len, FOLDERS.values()))} textures to {OUTPUT}")


if __name__ == "__main__":
    main()
