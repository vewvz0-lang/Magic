"""Draw the amber mandala and all 32 charge states of the mana HUD."""
import json
from math import cos, hypot, pi, sin
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter

OUT = Path(__file__).resolve().parents[1] / "src/main/resources/assets/mysticarts/textures/gui"
SIZE = 64
CENTER = (SIZE - 1) / 2
STEPS = 32
COLUMNS = 8
ROWS = (STEPS + COLUMNS) // COLUMNS
TAU = 2 * pi

GLYPHS = {
    "0": (".###.", "##..#", "#..##", "#.#.#", "##..#", "#..##", ".###."),
    "1": ("..#..", ".##..", "..#..", "..#..", "..#..", "..#..", ".###."),
    "2": (".###.", "#...#", "....#", "...#.", "..#..", ".#...", "#####"),
    "3": ("####.", "....#", "....#", ".###.", "....#", "....#", "####."),
    "4": ("#..#.", "#..#.", "#..#.", "#####", "...#.", "...#.", "..###"),
    "5": ("#####", "#....", "#....", "####.", "....#", "....#", "####."),
    "6": (".####", "#....", "#....", "####.", "#...#", "#...#", ".###."),
    "7": ("#####", "#...#", "...#.", "..#..", "..#..", ".#...", ".#..."),
    "8": (".###.", "#...#", "#...#", ".###.", "#...#", "#...#", ".###."),
    "9": (".###.", "#...#", "#...#", ".####", "....#", "....#", "####."),
    "/": ("....#", "....#", "...#.", "..#..", ".#...", "#....", "#...."),
    "M": ("#...#", "##.##", "#.#.#", "#.#.#", "#...#", "#...#", "#...#"),
    "N": ("#...#", "##..#", "##..#", "#.#.#", "#..##", "#..##", "#...#"),
    "A": (".###.", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"),
    "Н": ("#...#", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"),
}
GLYPHS["А"] = GLYPHS["A"]
GLYPHS["М"] = GLYPHS["M"]


def point(radius, angle):
    return CENTER + radius * cos(angle), CENTER + radius * sin(angle)


def ring(draw, radius, color, thickness=1):
    draw.ellipse((CENTER - radius, CENTER - radius, CENTER + radius, CENTER + radius),
                 outline=color, width=thickness)


def polygon(draw, radius, sides, rotation, color):
    points = [point(radius, rotation + TAU * step / sides) for step in range(sides)]
    draw.line(points + [points[0]], fill=color)


def tick(draw, angle, width, inner, outer, color):
    draw.polygon([point(inner, angle - width), point(outer, angle - width),
                  point(outer, angle + width), point(inner, angle + width)], fill=color)


def compass(draw, angle, color):
    draw.line((point(26, angle), point(30, angle - .052), point(31, angle),
               point(30, angle + .052), point(26, angle)), fill=color)


def plate():
    image = Image.new("RGBA", (SIZE, SIZE))
    pixels = image.load()
    for y in range(SIZE):
        for x in range(SIZE):
            radius = hypot(x - CENTER, y - CENTER)
            if radius <= 29:
                light = int(max(0, 5 * (1 - radius / 29) + .06 * (CENTER - y)))
                pixels[x, y] = (22 + light, 17 + light, 24 + light, 226)

    draw = ImageDraw.Draw(image)
    ring(draw, 29.5, (64, 39, 41, 255))
    ring(draw, 28, (190, 116, 54, 249))
    ring(draw, 24, (128, 76, 48, 252))
    ring(draw, 22, (200, 128, 65, 204))
    ring(draw, 19, (98, 63, 49, 195))
    polygon(draw, 22, 4, 0, (182, 107, 59, 138))
    polygon(draw, 22, 4, pi / 4, (182, 107, 59, 138))
    polygon(draw, 20, 8, pi / 8, (100, 60, 48, 105))
    ring(draw, 16, (100, 67, 51, 100))

    for step in range(STEPS):
        angle = -pi / 2 + TAU * (step + .5) / STEPS
        tick(draw, angle, .049, 25, 27, (112, 70, 51, 255))
        if step % 2 == 0:
            draw.point(point(20.7, angle), fill=(221, 148, 73, 211))

    for quadrant in range(4):
        angle = quadrant * pi / 2
        compass(draw, angle, (255, 188, 108, 255))
        tick(draw, angle, .074, 15.5, 18, (181, 104, 58, 190))
        draw.point(point(30, angle), fill=(255, 227, 156, 255))

    return image


def charges():
    atlas = Image.new("RGBA", (SIZE * COLUMNS, SIZE * ROWS))
    charged = Image.new("RGBA", (SIZE, SIZE))
    for count in range(1, STEPS + 1):
        draw = ImageDraw.Draw(charged)
        progress = (count - 1) / (STEPS - 1)
        warm = (255, round(133 + progress * 84), round(49 + progress * 80), 255)
        shine = (255, round(211 + progress * 24), round(126 + progress * 58), 255)
        angle = -pi / 2 + TAU * (count - .5) / STEPS
        tick(draw, angle, .065, 24.8, 27, warm)
        tick(draw, angle, .055, 26.1, 26.85, shine)
        if count % 4 == 0:
            draw.point(point(23.1, angle), fill=(255, 225, 142, 242))

        halo = charged.filter(ImageFilter.GaussianBlur(.9))
        halo.putalpha(halo.getchannel("A").point(lambda alpha: alpha * .62))
        halo.alpha_composite(charged)
        atlas.paste(halo, ((count % COLUMNS) * SIZE, (count // COLUMNS) * SIZE))
    return atlas


def bitmap_font():
    rows = ("01234567", "89/МАНMA", "N" + "\0" * 7)
    glyph_size = 8
    atlas = Image.new("RGBA", (len(rows[0]) * glyph_size, len(rows) * glyph_size))
    draw = ImageDraw.Draw(atlas)
    for row, letters in enumerate(rows):
        for col, letter in enumerate(letters):
            for y, stroke in enumerate(GLYPHS.get(letter, ())):
                for x, pixel in enumerate(stroke):
                    if pixel == "#":
                        draw.point((col * glyph_size + x, row * glyph_size + y), fill="white")
    atlas.save(OUT / "mana_glyphs.png", optimize=True)
    font = OUT.parent.parent / "font" / "mana_runes.json"
    font.parent.mkdir(parents=True, exist_ok=True)
    descriptor = {"providers": [{"type": "bitmap", "file": "mysticarts:gui/mana_glyphs.png",
                                 "height": 8, "ascent": 7, "chars": rows}]}
    font.write_text(json.dumps(descriptor, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


if __name__ == "__main__":
    plate().save(OUT / "mana_mandala.png", optimize=True)
    charges().save(OUT / "mana_mandala_charge.png", optimize=True)
    bitmap_font()
