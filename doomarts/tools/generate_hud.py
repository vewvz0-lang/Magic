"""Paint the Latverian mana seal and its 32 radial charge states."""
from math import cos, hypot, pi, sin
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter

OUT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/doomarts/textures/gui"
SIZE = 64
CENTER = (SIZE - 1) / 2
STEPS = 32
COLUMNS = 8
TAU = 2 * pi


def point(radius, angle):
    return CENTER + radius * cos(angle), CENTER + radius * sin(angle)


def circle(draw, radius, color):
    draw.ellipse((CENTER - radius, CENTER - radius, CENTER + radius, CENTER + radius), outline=color)


def outline(draw, radius, sides, offset, color):
    points = [point(radius, offset + index * TAU / sides) for index in range(sides)]
    draw.line(points + [points[0]], fill=color)


def notch(draw, angle, inner, outer, half_width, color):
    draw.polygon([point(inner, angle - half_width), point(outer, angle - half_width),
                  point(outer, angle + half_width), point(inner, angle + half_width)], fill=color)


def seal():
    dial = Image.new("RGBA", (SIZE, SIZE))
    for y in range(SIZE):
        for x in range(SIZE):
            radius = hypot(x - CENTER, y - CENTER)
            if radius < 29.8:
                steel = round(6 * (1 - radius / 30) + 3 * (1 - y / SIZE))
                dial.putpixel((x, y), (11 + steel, 23 + steel, 18 + steel, 238))

    draw = ImageDraw.Draw(dial)
    circle(draw, 30, "#182921")
    circle(draw, 29, "#658474")
    outline(draw, 30, 16, pi / 16, "#476357")
    circle(draw, 27.8, "#293e34")
    circle(draw, 23.7, "#466f5a")
    circle(draw, 21.9, "#2d493c")
    for direction in range(8):
        angle = direction * TAU / 8
        radiant = direction % 2 == 0
        color = "#bdf8d0" if radiant else "#63a282"
        draw.line([point(25, angle), point(28.6, angle - .061), point(30.5, angle),
                   point(28.6, angle + .061), point(25, angle)], fill=color)
        draw.point(point(31 if radiant else 28, angle), fill="#d7ffe4" if radiant else "#95b49d")

        rune_angle = angle + pi / 8
        draw.line([point(20, rune_angle - .13), point(22, rune_angle), point(20, rune_angle + .13),
                   point(18.6, rune_angle), point(22, rune_angle)], fill="#3a7655")
        draw.point(point(21, rune_angle), fill="#86b29a")

    for index in range(STEPS):
        notch(draw, -pi / 2 + (index + .5) * TAU / STEPS, 25.0, 26.8, .058, "#315040")

    # Leave the center dark so the numbers stay legible over bright terrain.
    draw.line([(15, 27), (13, 31), (15, 35), (19, 39)], fill="#284731")
    draw.line([(48, 27), (50, 31), (48, 35), (44, 39)], fill="#284731")
    draw.line([(24, 51), (29, 48), (34, 48), (39, 51)], fill="#315440")
    draw.point((31, 49), fill="#77af8d")
    return dial


def charges():
    atlas = Image.new("RGBA", (SIZE * COLUMNS, SIZE * (STEPS // COLUMNS + 1)))
    charged = Image.new("RGBA", (SIZE, SIZE))
    for count in range(1, STEPS + 1):
        progress = (count - 1) / (STEPS - 1)
        angle = -pi / 2 + (count - .5) * TAU / STEPS
        color = (round(47 + progress * 56), round(174 + progress * 64), round(108 + progress * 58), 255)
        draw = ImageDraw.Draw(charged)
        notch(draw, angle, 24.9, 27.2, .063, color)
        notch(draw, angle, 26.2, 26.95, .047, "#c2ffd0")
        if count % 4 == 0:
            draw.point(point(23.6, angle), fill="#dcffe2")

        glow = charged.filter(ImageFilter.GaussianBlur(1.0))
        glow.putalpha(glow.getchannel("A").point(lambda alpha: round(alpha * .62)))
        glow.alpha_composite(charged)
        atlas.paste(glow, ((count % COLUMNS) * SIZE, (count // COLUMNS) * SIZE))
    return atlas


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    seal().save(OUT / "mana_seal.png", optimize=True)
    charges().save(OUT / "mana_seal_charge.png", optimize=True)
