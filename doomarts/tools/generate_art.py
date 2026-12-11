"""Paint the Latverian pixel art, armor UVs and spell geometry textures."""
from math import exp
from pathlib import Path
from random import Random

from PIL import Image, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parents[2] / "src/main/resources"
TEX = ROOT / "assets/doomarts/textures"
BLACK = "#171c1b"
SHADE = "#0b3d1e"
GREEN = "#145a2e"
MID = "#1f8a47"
MINT = "#3ddc84"
WHITE = "#aaf6c6"
IRON = ("#272d2c", "#465652", "#687772", "#8c9b93", "#bac4b3")
GOLD = ("#382a21", "#66432f", "#a27041", "#d7ad64", "#f4d587")
BROWN = ("#21191b", "#3a242b", "#673033", "#8e4942", "#dc6850")


def save(image, name):
    path = TEX / (name + ".png")
    path.parent.mkdir(parents=True, exist_ok=True)
    image.save(path, optimize=True)


def image(size=16):
    return Image.new("RGBA", (size, size))


def shade(draw, points, colors):
    draw.polygon(points, fill=colors[1], outline=colors[0])
    draw.line(points[:3], fill=colors[3], width=1)
    draw.point(points[1], fill=colors[4])


def ingot(draw, offset=0):
    shade(draw, [(2, 10+offset), (6, 6+offset), (12, 6+offset), (15, 9+offset),
                 (12, 13+offset), (3, 13+offset)], IRON)
    draw.line((4, 10+offset, 12, 10+offset), fill=MID)
    draw.line((6, 8+offset, 12, 8+offset), fill=MINT)


def mask(draw):
    draw.line((3, 6, 13, 6), fill="#948275")
    shade(draw, [(3, 7), (5, 4), (10, 4), (12, 7), (12, 11), (10, 14), (5, 14), (3, 11)], IRON)
    draw.line((4, 7, 6, 7), fill=BLACK)
    draw.line((9, 7, 11, 7), fill=BLACK)
    draw.line((7, 6, 7, 10), fill=IRON[4])
    draw.line((5, 11, 10, 11), fill=IRON[0])
    for x in (6, 8, 10):
        draw.point((x, 12), fill=IRON[0])


def items():
    for name in ("latverian_ingot", "latverian_rune", "latverian_template", "latverian_plate"):
        tex = image()
        d = ImageDraw.Draw(tex)
        if name == "latverian_ingot":
            ingot(d, -1)
        elif name == "latverian_plate":
            for shift in (2, -1, -4):
                ingot(d, shift)
        else:
            d.polygon([(2, 5), (7, 1), (12, 3), (14, 8), (12, 13), (5, 14), (1, 10)],
                      fill=IRON[1] if name.endswith("template") else SHADE, outline=BLACK)
            d.line([(2, 6), (7, 2), (12, 4), (13, 8)], fill=IRON[3] if name.endswith("template") else MID)
            d.line([(5, 5), (5, 10), (8, 12), (11, 9), (8, 7), (8, 4)], fill=MINT, width=1)
            d.line((5, 9, 10, 9), fill=WHITE)
        save(tex, "item/" + name)
    iron_mask = image()
    mask(ImageDraw.Draw(iron_mask))
    save(iron_mask, "item/iron_mask")

    for name in ("vishanti", "vishanti_binding", "darkhold"):
        dark = name == "darkhold"
        tones = BROWN if dark else GOLD
        tex = image()
        d = ImageDraw.Draw(tex)
        d.rectangle((0, 0, 15, 15), fill=tones[0])
        d.rectangle((1, 1, 14, 14), fill=tones[1], outline=tones[2])
        d.rectangle((2, 2, 13, 13), outline=tones[3])
        for scale in (3, 12):
            d.point((scale, 3), fill=tones[4])
            d.point((scale, 12), fill=tones[4])
        if dark:
            for line in ([(0, 4), (2, 5), (4, 4)], [(15, 1), (11, 0), (10, 2)],
                         [(0, 14), (4, 11), (5, 12)], [(12, 15), (11, 13), (13, 12)],
                         [(15, 8), (13, 9), (13, 11)]):
                d.line(line, fill="#131015")
            d.polygon([(3, 8), (7, 5), (9, 5), (12, 8), (9, 10), (6, 10)], fill="#290f19", outline="#db6255")
            d.line((8, 6, 8, 9), fill="#ffd4a1")
        elif name == "vishanti":
            d.polygon([(7, 4), (11, 7), (8, 11), (4, 8)], fill="#a44324", outline=GOLD[4])
            d.point((8, 7), fill="#ffeab0")
            d.line((5, 8, 10, 8), fill="#df7c38")
        save(tex, "item/" + name)
        spine = image()
        s = ImageDraw.Draw(spine)
        s.rectangle((0, 0, 15, 15), fill=tones[0])
        s.rectangle((3, 0, 12, 15), fill=tones[1], outline=tones[2])
        for y in (2, 6, 11, 14):
            s.line((1, y, 14, y), fill=tones[3] if not dark else tones[2])
        save(spine, "item/" + name + "_spine")
    pages = Image.new("RGBA", (16, 16), "#d0b997")
    d = ImageDraw.Draw(pages)
    for y in (2, 5, 8, 13):
        d.line((1, y, 14, y), fill="#94846e")
    d.line((0, 0, 0, 15), fill="#776154")
    save(pages, "item/book_pages")


def blocks():
    rng = Random(5437)
    ore = image()
    ground = ("#4a2428", "#5c2a2a", "#713431", "#723c36", "#8a4238", "#663037")
    ore.putdata([tuple(bytes.fromhex(rng.choice(ground)[1:])) + (255,) for _ in range(256)])
    d = ImageDraw.Draw(ore)
    for x, y, dx, dy in ((1, 1, 4, 3), (10, 2, 13, 5), (5, 7, 8, 11), (11, 12, 15, 14), (1, 12, 3, 14)):
        d.polygon([(x, y+1), (x+1, y), (dx, y+1), (dx-1, dy), (x, dy+1)], fill=SHADE, outline="#292625")
        d.line((x+1, y+1, dx-1, dy-1), fill=MID)
        d.point((x+1, y+1), fill=MINT)
    save(ore, "block/latverian_ore")
    for name in ("latverian_block", "altar_side", "altar_top", "altar_lit"):
        block = image()
        tones = (IRON[0], IRON[1], "#364a41", "#304639", "#3f4c45")
        block.putdata([tuple(bytes.fromhex(rng.choice(tones)[1:])) + (255,) for _ in range(256)])
        d = ImageDraw.Draw(block)
        d.rectangle((0, 0, 15, 15), outline=BLACK)
        d.line((1, 1, 14, 1), fill=IRON[2])
        d.line((1, 1, 1, 14), fill=IRON[2])
        d.line((14, 1, 14, 14), fill=IRON[0])
        d.line((1, 14, 14, 14), fill=IRON[0])
        if name == "latverian_block":
            d.polygon([(2, 4), (5, 2), (11, 2), (13, 4), (13, 12), (10, 13), (4, 13), (2, 11)],
                      outline=GREEN)
            d.line((4, 11, 11, 4), fill=IRON[3])
            d.line((5, 11, 11, 5), fill=MID)
        elif name == "altar_side":
            for x in (4, 8, 12):
                d.line([(x, 3), (x, 6), (x-1, 7), (x, 9), (x, 12)], fill=GREEN)
                d.point((x, 7), fill=MINT)
        else:
            d.polygon([(3, 5), (6, 2), (10, 2), (13, 5), (13, 10), (10, 13), (5, 13), (2, 10)],
                      fill=BLACK, outline=MID if name.endswith("lit") else GREEN)
            d.polygon([(8, 4), (11, 7), (8, 11), (4, 8)], outline=MINT if name.endswith("lit") else MID)
            d.point((8, 8), fill=WHITE if name.endswith("lit") else MINT)
        save(block, "block/" + name)


def effects():
    core = image(32)
    d = ImageDraw.Draw(core)
    d.polygon([(15, 3), (23, 9), (26, 16), (21, 23), (16, 28), (8, 22), (5, 15), (9, 8)],
              fill=(162, 162, 162, 200))
    d.polygon([(15, 5), (18, 12), (23, 16), (17, 20), (16, 26), (11, 21), (7, 15), (12, 11)],
              fill=(225, 225, 225, 250))
    d.polygon([(15, 8), (20, 15), (16, 21), (11, 15)], fill=(255, 255, 255, 255))
    d.line([(8, 16), (11, 21), (16, 27), (22, 21)], fill=(119, 119, 119, 215))
    d.line([(7, 11), (10, 7), (15, 4), (20, 8)], fill=(247, 247, 247, 232))
    d.point([(5, 6), (24, 6), (27, 20), (9, 25)], fill=(248, 248, 248, 155))
    glow = Image.new("RGBA", core.size, (194, 194, 194, 0))
    glow.putalpha(core.getchannel("A").filter(ImageFilter.GaussianBlur(2)).point(lambda alpha: alpha // 2))
    glow.alpha_composite(core)
    save(glow, "fx/latverian_core")

    streak = Image.new("RGBA", (32, 8))
    streak.putdata([(255, 255, 255, int(255*exp(-((x-15.5)/8.4)**2)))
                    for _ in range(8) for x in range(32)])
    save(streak, "fx/beam")
    prism = Image.new("RGBA", (16, 16), (206, 206, 206, 237))
    d = ImageDraw.Draw(prism)
    d.polygon([(7, 0), (12, 15), (2, 15)], fill=(239, 239, 239, 250))
    d.polygon([(7, 0), (9, 15), (5, 15)], fill=(255, 255, 255, 255))
    d.line((0, 14, 15, 14), fill=(152, 152, 152, 236))
    d.line((1, 15, 14, 15), fill=(177, 177, 177, 240))
    save(prism, "fx/prism")
    chains = Image.new("RGBA", (32, 8))
    d = ImageDraw.Draw(chains)
    for ox in (0, 8, 16, 24):
        d.polygon([(ox, 3), (ox+2, 1), (ox+6, 1), (ox+8, 4), (ox+6, 6), (ox+2, 6), (ox, 3)],
                  outline="#29bc70")
        d.line((ox+2, 1, ox+5, 1), fill=WHITE)
    save(chains, "fx/chain")

    for frame in range(3):
        spark = image()
        d = ImageDraw.Draw(spark)
        arm = 4 - frame
        d.line([(5, 8+arm), (9, 8), (7, 8), (10, 8-arm)], fill=GREEN, width=2)
        d.line([(6, 8+arm), (9, 8), (7, 8), (10, 8-arm)], fill=MINT)
        d.line((7, 8, 9, 8), fill=WHITE)
        save(spark, f"particle/latverian_spark_{frame}")

        shard = image()
        d = ImageDraw.Draw(shard)
        d.polygon([(8, 8-arm), (10, 8), (8, 8+arm), (6, 8)], fill=GREEN)
        d.line([(8, 9-arm), (7, 8), (8, 7+arm)], fill=MINT)
        d.point((8, 8), fill=WHITE)
        save(shard, f"particle/latverian_shard_{frame}")
    discharge = image(18)
    d = ImageDraw.Draw(discharge)
    d.polygon([(10, 2), (13, 2), (10, 7), (14, 7), (6, 16), (8, 10), (4, 10)],
              fill=MID, outline=GREEN)
    d.line([(10, 4), (7, 9), (11, 9), (8, 13)], fill=WHITE)
    d.point([(4, 6), (14, 4), (14, 12), (4, 14)], fill=MINT)
    save(discharge, "mob_effect/hellfire")
    tile = Image.new("RGBA", (16, 16), "#171F1D")
    d = ImageDraw.Draw(tile)
    d.line([(0, 9), (4, 9), (6, 7), (10, 7)], fill="#202C28")
    d.line([(8, 15), (11, 12), (15, 12)], fill="#202824")
    d.point((3, 4), fill="#25382E")
    d.point((12, 6), fill="#26362D")
    save(tile, "gui/tree")


if __name__ == "__main__":
    for paint in (items, blocks, effects):
        paint()
