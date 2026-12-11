from math import cos, exp, pi, sin
from pathlib import Path
from random import Random

from PIL import Image, ImageDraw, ImageFilter


ROOT = Path(__file__).resolve().parents[1] / "src/main/resources/assets/mysticarts/textures"
SIZE = 256
CENTER = SIZE / 2
TAU = 2 * pi


def canvas():
    return Image.new("L", (SIZE, SIZE))


def xy(radius, angle):
    return CENTER + radius * cos(angle), CENTER + radius * sin(angle)


def ring(draw, radius, value, width=1):
    draw.ellipse((CENTER - radius, CENTER - radius, CENTER + radius, CENTER + radius),
                 outline=value, width=width)


def arc(draw, radius, start, end, value, width=1):
    draw.arc((CENTER - radius, CENTER - radius, CENTER + radius, CENTER + radius),
             start, end, fill=value, width=width)


def star(draw, radius, points, step, phase, value, width=1):
    for index in range(points):
        start = phase + index * TAU / points
        draw.line((xy(radius, start), xy(radius, start + step * TAU / points)), fill=value, width=width)


def rune(draw, radius, angle, symbol, value):
    center_x, center_y = xy(radius, angle)
    dx, dy = cos(angle), sin(angle)
    for path in symbol:
        draw.line([(center_x + i * dx - j * dy, center_y + i * dy + j * dx) for i, j in path],
                  fill=value, width=1)


RUNES = (
    (((-4, -3), (4, 0), (-4, 3)), ((-2, -2), (-2, 2))),
    (((-4, 0), (0, -3), (4, 0), (0, 3), (-4, 0)), ((0, -3), (0, 3))),
    (((-4, -3), (0, -3), (4, 3)), ((-4, 3), (0, 3), (4, -1))),
    (((-4, -3), (-4, 3), (4, 3)), ((-4, -3), (1, -3), (1, 1))),
    (((-4, -2), (2, -2), (4, 0), (2, 2), (-4, 2)), ((-3, 0), (4, 0))),
    (((4, -3), (-4, -3), (3, 3)), ((1, -3), (1, 3), (-3, 3))),
    (((-3, 3), (-3, -3), (3, 3), (3, -3)), ((0, -3), (0, 3))),
    (((-4, -3), (0, -3), (4, 0), (0, 3), (-4, 3)), ((-2, 0), (4, 0))),
)


def mandala_outer():
    layer = canvas()
    draw = ImageDraw.Draw(layer)
    for radius, value, width in ((117, 168, 1), (113, 249, 2), (101, 142, 1), (98, 215, 1),
                                  (93, 186, 1), (80, 179, 1), (72, 122, 1)):
        ring(draw, radius, value, width)
    for index in range(48):
        angle = index * TAU / 48
        prominent = index % 6 == 0
        draw.line((xy(114, angle), xy(124 if prominent else 118, angle)), fill=251 if prominent else 159)
        if prominent:
            rune(draw, 86, angle, RUNES[index // 6], 246)
        elif index % 2 == 1:
            rune(draw, 106, angle, RUNES[(index * 3 + index // 8) % len(RUNES)], 230)
    for start in range(0, 360, 30):
        arc(draw, 108, start, start + 8, 214)
        arc(draw, 84, start + 11, start + 24, 144)
    star(draw, 93, 8, 2, 0, 133)
    star(draw, 81, 6, 2, pi / 2, 190)
    star(draw, 73, 8, 3, pi / 8, 118)
    return layer


def mandala_inner():
    layer = canvas()
    draw = ImageDraw.Draw(layer)
    for radius, value in ((118, 197), (111, 110), (93, 142), (69, 166), (51, 143), (18, 192)):
        ring(draw, radius, value)
    star(draw, 110, 12, 4, pi / 6, 148)
    star(draw, 94, 8, 3, 0, 168)
    star(draw, 68, 6, 2, pi / 2, 218)
    star(draw, 50, 6, 2, pi / 3, 196)
    star(draw, 27, 4, 1, 0, 239, 2)
    for index in range(12):
        angle = TAU * index / 12
        draw.line((xy(109, angle), xy(122, angle)), 220, 2)
        rune(draw, 104, angle + TAU / 24, RUNES[index % len(RUNES)], 169)
    for start in range(0, 360, 60):
        arc(draw, 78, start, start + 37, 176)
        arc(draw, 60, start + 14, start + 39, 143)
    draw.ellipse((124, 124, 132, 132), fill=131)
    return layer


def portal_ring():
    hot = canvas()
    threads = canvas()
    draw = ImageDraw.Draw(hot)
    lines = ImageDraw.Draw(threads)
    rng = Random(158302)

    for index in range(112):
        start = rng.uniform(0, TAU)
        length = rng.uniform(.075, .42)
        base = rng.uniform(101, 113)
        drift = rng.uniform(-3, 11)
        points = [
            xy(base + drift * (step / 10) ** 2 + 1.65 * sin(start * 5 + step * .55),
               start + length * step / 10)
            for step in range(11)
        ]
        lines.line(points, fill=rng.randrange(142, 251), width=rng.choice((1, 2, 2, 3)))
        if index % 4 == 0:
            draw.line(points[2:8], fill=rng.randrange(180, 254), width=2)

    for radius, value, width in ((102, 147, 2), (109, 220, 3), (113, 158, 2)):
        points = [xy(radius + 1.3 * sin(step * TAU / 41) + .73 * cos(step * TAU / 17),
                     step * TAU / 360) for step in range(360)]
        lines.line(points + [points[0]], fill=value, width=width)
    for index in range(30):
        start = index * 12 + rng.randint(0, 3)
        arc(draw, rng.randint(105, 112), start, start + rng.randint(5, 11), rng.randrange(195, 256), 2)

    bleed = rgba(bloom(threads, 1.12, 4.3), (255, 135, 37))
    bleed.alpha_composite(rgba(bloom(threads, .85, 1.25), (255, 175, 58)))
    bleed.alpha_composite(rgba(threads, (255, 188, 72)))
    bleed.alpha_composite(rgba(hot, (255, 239, 169)))
    return bleed


def portal_runes():
    mask = canvas()
    draw = ImageDraw.Draw(mask)
    for index in range(16):
        angle = index * TAU / 16
        degree = index * 360 / 16
        arc(draw, 94, degree + 4, degree + 15, 210, 1)
        arc(draw, 97, degree + 5, degree + 18, 142, 1)
        if index % 2 == 0:
            rune(draw, 91, angle, RUNES[index // 2], 239)
            draw.line((xy(94, angle), xy(99, angle)), 226)
        else:
            draw.point(xy(91, angle), fill=189)
    glow = rgba(bloom(mask, 1.06, 1.05), (255, 159, 57))
    glow.alpha_composite(rgba(mask, (255, 229, 141)))
    return glow


def portal_sparks():
    mask = canvas()
    draw = ImageDraw.Draw(mask)
    rng = Random(77265)
    for _ in range(45):
        angle = rng.uniform(0, TAU)
        radius = rng.uniform(108, 125)
        length = rng.uniform(.012, .085)
        draw.line((xy(radius - 2, angle - length), xy(radius, angle)), fill=rng.randrange(95, 204),
                  width=rng.choice((1, 1, 2)))
        x, y = xy(radius, angle)
        size = rng.choice((1, 1, 1, 2))
        draw.polygon(((x - size, y), (x, y - size), (x + size, y), (x, y + size)), fill=250)
    sparks = rgba(bloom(mask, 1.05, 1.1), (255, 167, 63))
    sparks.alpha_composite(rgba(mask, (255, 240, 181)))
    return sparks


def portal_halo():
    mask = canvas()
    draw = ImageDraw.Draw(mask)
    ring(draw, 96, 218, 9)
    for sector in range(0, 360, 45):
        arc(draw, 100, sector + 3, sector + 27, 249, 5)
    halo = rgba(bloom(mask, 1, 10), (255, 116, 22), .66)
    halo.alpha_composite(rgba(bloom(mask, 1, 4.3), (255, 173, 51), .36))
    return halo


def portal_emission():
    mask = canvas()
    draw = ImageDraw.Draw(mask)
    rng = Random(58041)
    for sector in range(39):
        start = sector * 360 / 39 + rng.uniform(0, 3)
        radius = rng.randint(105, 112)
        arc(draw, radius, start, start + rng.uniform(3, 7), rng.randrange(134, 235), 1)
        if sector % 3 == 0:
            arc(draw, radius + 2, start + 3, start + 8, 182, 1)
    for start, length, radius in ((2, 39, 111), (93, 27, 105), (173, 48, 112), (286, 31, 108)):
        for degree in range(length):
            progress = (degree + 1) / length
            arc(draw, radius, start + degree, start + degree + 2,
                round(55 + 200 * progress), 1 if progress < .57 else 2)
    # The additive eyes pass reads RGB directly, including on transparent texels.
    emission = Image.new("RGBA", mask.size)
    emission.putdata([(value, value * 180 // 255, value * 61 // 255, value)
                      for value in mask.tobytes()])
    return emission


def portal_edge():
    mask = Image.new("L", (SIZE, 16))
    draw = ImageDraw.Draw(mask)
    rng = Random(43649)
    for x in range(0, SIZE, 4):
        start = rng.randint(4, 11)
        draw.line((x, start, x + rng.randint(4, 15), start + rng.randint(-3, 3)),
                  fill=rng.randint(100, 220), width=rng.choice((1, 2)))
    edge = rgba(bloom(mask, 1.12, 2), (255, 130, 30))
    edge.alpha_composite(rgba(mask, (255, 192, 81)))
    return edge


def portal_spark_frames(out):
    out.mkdir(parents=True, exist_ok=True)
    for index, (head, end) in enumerate((((11, 4), (4, 11)), ((10, 5), (6, 9)), ((8, 7), (7, 8)))):
        mask = Image.new("L", (16, 16))
        draw = ImageDraw.Draw(mask)
        draw.line((head, end), fill=215, width=2)
        draw.point(head, fill=255)
        frame = rgba(bloom(mask, 1.28, 1.35), (255, 142, 35))
        frame.alpha_composite(rgba(mask, (255, 194, 62)))
        ImageDraw.Draw(frame).point(head, fill=(255, 246, 191, 255))
        frame.save(out / f"portal_spark_{index}.png", optimize=True)


def impact():
    layer = canvas()
    draw = ImageDraw.Draw(layer)
    rng = Random(374514)
    star(draw, 103, 8, 3, pi / 8, 52)
    ring(draw, 71, 106)
    for index in range(24):
        angle = index * TAU / 24 + rng.uniform(-.06, .06)
        radius = rng.uniform(77, 122)
        base = rng.uniform(31, 56)
        draw.polygon((xy(base, angle - .034), xy(radius, angle), xy(base, angle + .047)),
                     fill=rng.randrange(122, 246))
        if index % 3 == 0:
            arc(draw, 61 + index, angle * 180 / pi, angle * 180 / pi + 11, 206, 2)
    draw.ellipse((120, 120, 136, 136), fill=210)
    return layer


def mirror_panel():
    outline = canvas()
    draw = ImageDraw.Draw(outline)
    edges = [(30, 133), (68, 38), (157, 19), (223, 82), (206, 161), (157, 237), (64, 203)]
    draw.polygon(edges, fill=29, outline=150, width=2)
    hub = (132, 102)
    for edge, value in ((0, 30), (1, 57), (2, 33), (3, 49), (4, 18), (5, 40), (6, 24)):
        draw.polygon([edges[edge], hub, edges[(edge + 1) % len(edges)]], fill=value, outline=84)
    draw.line((edges[0], edges[1], edges[2], edges[3], edges[4], edges[5], edges[6], edges[0]),
              fill=174, width=2)
    draw.line(((68, 38), (105, 81), hub, (175, 142), (157, 237)), fill=132, width=2)
    draw.line(((157, 19), (141, 65), hub, (90, 151), (64, 203)), fill=133, width=1)
    draw.polygon(((99, 73), (123, 57), (108, 101), (86, 119)), fill=87)
    draw.line(((160, 177), (176, 137), (198, 108)), fill=156, width=2)
    return outline


def bloom(layer, strength, radius):
    return layer.filter(ImageFilter.GaussianBlur(radius)).point(lambda value: min(255, round(value * strength)))


def rgba(layer, color, strength=1.0):
    image = Image.new("RGBA", layer.size, (*color, 0))
    image.putalpha(layer.point(lambda value: min(255, round(value * strength))))
    return image


def luminous(layer):
    halo = rgba(bloom(layer, 1.1, 4), (175, 163, 153))
    halo.alpha_composite(rgba(bloom(layer, 1.45, 1.2), (235, 227, 215)))
    halo.alpha_composite(rgba(layer, (255, 251, 239)))
    return halo


def trail():
    layer = Image.new("L", (32, 8))
    layer.putdata([int(255 * exp(-((x - 15.5) / 5.6) ** 2)) for _ in range(8) for x in range(32)])
    return rgba(layer, (255, 247, 237))


def tree_mandala(outer, inner):
    plate = canvas()
    draw = ImageDraw.Draw(plate)
    draw.ellipse((11, 11, 245, 245), fill=140)
    art = rgba(plate.filter(ImageFilter.GaussianBlur(7)), (62, 32, 24), .73)
    art.alpha_composite(rgba(bloom(outer, 1.1, 5), (199, 57, 10)))
    art.alpha_composite(rgba(outer, (243, 154, 62), .72))
    inset = Image.new("L", outer.size)
    inset.paste(inner.resize((186, 186), Image.Resampling.LANCZOS), (35, 35))
    art.alpha_composite(rgba(bloom(inset, 1, 3), (182, 87, 35)))
    art.alpha_composite(rgba(inset, (227, 163, 100), .57))
    return art


def generate():
    out = ROOT / "fx"
    out.mkdir(parents=True, exist_ok=True)
    (ROOT / "gui").mkdir(parents=True, exist_ok=True)
    outer = mandala_outer()
    inner = mandala_inner()
    for name, layer in (("mandala_outer", outer), ("mandala_inner", inner),
                        ("spell_impact", impact()), ("mirror_panel", mirror_panel())):
        luminous(layer).save(out / f"{name}.png", optimize=True)
    portal_ring().save(out / "portal_ring.png", optimize=True)
    portal_runes().save(out / "portal_runes.png", optimize=True)
    portal_sparks().save(out / "portal_sparks.png", optimize=True)
    portal_halo().save(out / "portal_halo.png", optimize=True)
    portal_emission().save(out / "portal_emission.png", optimize=True)
    portal_edge().save(out / "portal_edge.png", optimize=True)
    portal_spark_frames(ROOT / "particle")
    trail().save(out / "spell_trail.png", optimize=True)
    tree_mandala(outer, inner).save(ROOT / "gui/mandala_tree.png", optimize=True)


if __name__ == "__main__":
    generate()
