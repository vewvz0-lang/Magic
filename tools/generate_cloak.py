"""Draw the original cloak, its armor underlay and its inventory sprite in Minecraft pixels."""
from pathlib import Path
from PIL import Image, ImageDraw

OUT = Path(__file__).resolve().parents[1] / "src/main/resources/assets/mysticarts/textures"
HEM = "#4A192C"
WINE = "#712338"
RED = "#962D43"
RUSSET = "#AB3C48"
SILK = "#C45354"
GLINT = "#E47A65"
GOLD_SHADE = "#A35C3F"
GOLD = "#CE8F58"
GOLD_LIGHT = "#F5C885"


def fabric(width, height, inside=False):
    image = Image.new("RGBA", (width, height), RED)
    draw = ImageDraw.Draw(image)
    for y in range(height):
        for x in range(width):
            sway = (y % 7 - 3) // 3
            fold = (x + sway * (x % 2)) % 7
            shades = (WINE, RED, RUSSET, RUSSET, RED, WINE, HEM) if inside else (
                RED, RUSSET, SILK, RUSSET, WINE, HEM, WINE
            )
            color = shades[fold]
            if (13 * x + 7 * y) % 37 == 0 and 0 < x < width - 1:
                color = RED if color == WINE else RUSSET
            draw.point((x, y), fill=color)
        if width >= 3:
            draw.point((0, y), fill=HEM)
            draw.point((width - 1, y), fill=HEM)
        if width >= 7:
            draw.point((1, y), fill=GOLD_SHADE if y % 2 else GOLD)
            draw.point((width - 2, y), fill=GOLD if y % 2 else GOLD_SHADE)
    return image


def dress(im, seam=False, crest=False, hem=False):
    w, h = im.size
    d = ImageDraw.Draw(im)
    if seam:
        d.line((1, 0, w - 2, 0), fill=GOLD_SHADE)
        d.line((2, 1, w - 3, 1), fill=WINE)
        for x in range(2, w - 2, 2):
            d.point((x, 0), fill=GOLD)
    if crest:
        x, y = w // 2, h // 2
        d.line([(x, y - 2), (x + 2, y), (x, y + 2), (x - 2, y), (x, y - 2)], fill=GOLD_SHADE)
        d.point((x, y), fill=GOLD_LIGHT)
        d.point((x - 3, y), fill=GOLD)
        d.point((x + 3, y), fill=GOLD)
    if hem:
        d.line((0, h - 1, w - 1, h - 1), fill=HEM)
        for x in range(1, w - 1):
            d.point((x, h - 2), fill=GOLD if x % 2 else GOLD_SHADE)


def put_box(sheet, uv, width, height, depth, *, seam=False, crest=False, hem=False, trim=False):
    u, v = uv
    sides = ImageDraw.Draw(sheet)
    sides.rectangle((u, v + depth, u + width * 2 + depth * 2 - 1, v + depth + height - 1), fill=HEM)
    sides.rectangle((u + depth, v, u + depth + width * 2 - 1, v + depth - 1), fill=GOLD_SHADE if trim else WINE)
    outer = fabric(width, height)
    inner = fabric(width, height, inside=True)
    dress(outer, seam=seam, crest=crest, hem=hem)
    dress(inner, hem=hem)
    if trim:
        for image, light in ((inner, GOLD_LIGHT), (outer, GOLD)):
            draw = ImageDraw.Draw(image)
            draw.rectangle((0, 0, width - 1, height - 1), fill=GOLD_SHADE)
            draw.line((0, 0, width - 1, 0), fill=light)
            if height >= 2:
                draw.point((0, 1), fill=GOLD)
    sheet.paste(inner, (u + depth, v + depth))
    sheet.paste(outer, (u + width + 2 * depth, v + depth))


def cloak_skin():
    sheet = Image.new("RGBA", (96, 64))
    put_box(sheet, (0, 0), 10, 3, 1, seam=True, hem=True)
    put_box(sheet, (24, 0), 3, 2, 6, trim=True)
    put_box(sheet, (49, 0), 3, 2, 6, trim=True)
    put_box(sheet, (0, 9), 2, 3, 1, trim=True)
    put_box(sheet, (9, 9), 2, 3, 1, trim=True)
    put_box(sheet, (24, 10), 7, 1, 1, trim=True)
    put_box(sheet, (45, 10), 2, 4, 4)
    put_box(sheet, (60, 10), 2, 4, 4)
    put_box(sheet, (0, 21), 13, 6, 1, seam=True)
    put_box(sheet, (0, 31), 14, 6, 1, crest=True)
    put_box(sheet, (0, 41), 15, 6, 1)
    put_box(sheet, (36, 22), 7, 5, 1, hem=True)
    put_box(sheet, (36, 32), 5, 1, 1)
    put_box(sheet, (58, 22), 7, 6, 1, hem=True)
    put_box(sheet, (58, 32), 5, 1, 1)
    return sheet


def cloak_underlay():
    armor = Image.new("RGBA", (64, 32))
    d = ImageDraw.Draw(armor)
    d.polygon([(20, 20), (21, 20), (24, 23), (27, 20), (27, 22), (24, 25), (20, 22)], fill=WINE)
    d.line([(20, 20), (23, 23), (24, 23), (27, 20)], fill=GOLD_SHADE)
    d.point((24, 23), fill=GOLD)
    d.line((32, 20, 39, 20), fill=WINE)
    return armor


def cloak_icon():
    item = Image.new("RGBA", (16, 16))
    d = ImageDraw.Draw(item)
    d.polygon([(2, 5), (3, 2), (5, 2), (7, 4), (10, 4), (12, 1), (14, 2), (14, 5),
               (12, 7), (13, 11), (15, 13), (13, 15), (9, 13), (7, 15), (2, 14), (0, 13), (3, 9), (4, 7)],
              fill=RED, outline=HEM)
    d.polygon([(4, 3), (7, 5), (6, 7), (6, 9), (3, 13), (2, 13), (4, 9), (5, 7), (3, 5)],
              fill=SILK)
    d.polygon([(12, 2), (13, 3), (11, 7), (11, 10), (14, 13), (12, 13), (10, 10), (9, 7)],
              fill=RUSSET)
    d.line([(6, 10), (5, 13), (7, 14), (9, 11), (10, 12), (13, 14)], fill=WINE)
    d.line([(4, 3), (6, 5), (8, 6), (10, 5), (12, 2)], fill=GOLD_SHADE)
    d.line([(5, 4), (6, 5), (8, 6), (10, 5), (11, 4)], fill=GOLD)
    d.line([(2, 13), (5, 14)], fill=GOLD_SHADE)
    d.line([(10, 12), (13, 14)], fill=GOLD_SHADE)
    d.point((6, 5), fill=GOLD_LIGHT)
    d.point((10, 5), fill=GOLD_LIGHT)
    d.point((8, 6), fill=GOLD_LIGHT)
    d.point((4, 10), fill=GLINT)
    return item


def generate():
    armor = cloak_underlay()
    textures = {
        "item/levitation_cloak.png": cloak_icon(),
        "entity/levitation_cloak.png": cloak_skin(),
        "models/armor/levitation_cloak_layer_1.png": armor,
        "models/armor/levitation_cloak_layer_2.png": armor,
    }
    for path, image in textures.items():
        target = OUT / path
        target.parent.mkdir(parents=True, exist_ok=True)
        image.save(target, optimize=True)


if __name__ == "__main__":
    generate()
