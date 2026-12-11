"""Draw the periodic veil, drifting light and the subdued interior vignette."""
from math import cos, exp, hypot, pi, sin
from pathlib import Path
from random import Random

from PIL import Image, ImageDraw, ImageFilter

OUT = Path(__file__).resolve().parents[1] / "src/main/resources/assets/mysticarts/textures"


def veil():
    width, height = 512, 256
    image = Image.new("RGBA", (width, height))
    pixels = image.load()
    for y in range(height):
        latitude = (y / (height - 1) - .5) * pi
        polar = max(0, cos(latitude)) ** .65
        for x in range(width):
            angle = 2 * pi * x / width
            curl = sin(angle * 4 + latitude * 5) * .075 + sin(angle * 9 - latitude * 10) * .021
            folds = (.5 + .5 * sin(angle * 11 + latitude * 4 + sin(angle * 5) * 1.7)) ** 7
            broad = exp(-((latitude + curl) / .49) ** 2)
            glow = sum(exp(-((latitude - band + curl) / target_width) ** 2) * weight
                       for band, target_width, weight in ((-.42, .028, 75), (.20, .031, 55), (.61, .015, 42), (-.74, .022, 31)))
            alpha = int(min(155, polar * (9 + broad * 29 + folds * 20 + glow)))
            pixels[x, y] = (int(46 + folds * 21 + glow * 1.4), int(132 + glow * .86),
                            int(110 + glow * .76), alpha)

    marks = Image.new("RGBA", image.size)
    draw = ImageDraw.Draw(marks)
    random = Random(831)
    for x in range(0, width, 16):
        angle = 2 * pi * x / width
        for band in (-.42, .20, .61, -.74):
            lat = band - sin(angle * 4 + band * 5) * .075 - sin(angle * 9 - band * 10) * .021
            y = int((.5 + lat / pi) * (height - 1))
            for wrapped_x in (x, x + width, x - width):
                tint = (212, 245, 192, 157) if random.random() < .2 else (144, 247, 202, 135)
                draw.line((wrapped_x - 2, y, wrapped_x, y + 2, wrapped_x + 2, y, wrapped_x, y - 2, wrapped_x - 2, y),
                          fill=tint)
                draw.point((wrapped_x, y), fill=(244, 254, 219, 185))
    image.alpha_composite(marks.filter(ImageFilter.GaussianBlur(.65)))
    image.alpha_composite(marks)
    image.save(OUT / "fx/time_veil.png", optimize=True)


def glint():
    image = Image.new("RGBA", (16, 16))
    draw = ImageDraw.Draw(image)
    draw.polygon(((8, 1), (14, 8), (8, 14), (2, 8)), fill=(189, 242, 202, 185))
    light = image.filter(ImageFilter.GaussianBlur(2))
    light.alpha_composite(image)
    ImageDraw.Draw(light).polygon(((8, 3), (10, 8), (8, 12), (6, 8)), fill=(248, 255, 219, 255))
    light.save(OUT / "fx/time_glint.png", optimize=True)


def vignette():
    image = Image.new("RGBA", (128, 128))
    pixels = image.load()
    for y in range(image.height):
        for x in range(image.width):
            distance = hypot((x - 63.5) / 67.5, (y - 63.5) / 66.5)
            edge = max(0, min(1, (distance - .67) / .66))
            pixels[x, y] = (17, 68, 56, int(83 * edge ** 2))
    image.save(OUT / "gui/time_vignette.png", optimize=True)


if __name__ == "__main__":
    veil()
    glint()
    vignette()
