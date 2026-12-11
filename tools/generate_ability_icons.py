"""Draw the 24-pixel relics used in the ability panels and power tabs."""
import re
from pathlib import Path

from PIL import Image, ImageDraw

PROJECT = Path(__file__).resolve().parents[1]
ASSETS = PROJECT / "src/main/resources/assets"
GOLD = ("#39201a", "#88401f", "#cf732f", "#ffb34c", "#fff0ac")
BRASS = ("#33271e", "#665036", "#a9824c", "#e3bd78", "#ffe3a0")
SILVER = ("#202632", "#465166", "#7c8e9c", "#bac8cc", "#eff6e8")
ICE = ("#202743", "#405987", "#5d95c5", "#9fdcf0", "#ecfff9")
EMERALD = ("#142b2b", "#246849", "#3cae6a", "#8beb97", "#edffc4")
MOSS = ("#172828", "#2b4841", "#4e6e55", "#83a76f", "#cfde9a")
RED = ("#341c2a", "#792d41", "#c44a51", "#f88f77", "#ffd3a1")
PLUM = ("#271d32", "#583367", "#8e4a8c", "#d57bb6", "#ffbbd7")
BONE = ("#3e3030", "#786247", "#bda67b", "#e5d4aa", "#fff1cd")
CLEAR = (0, 0, 0, 0)


def contour(draw, points, colors):
    draw.polygon(points, fill=colors[2], outline=colors[0])


def spark(draw, x, y, colors):
    draw.line((x - 2, y, x + 2, y), fill=colors[2])
    draw.line((x, y - 2, x, y + 2), fill=colors[3])
    draw.point((x, y), fill=colors[4])


def ribbon(draw, points, colors, width=5):
    draw.line(points, fill=colors[0], width=width, joint="curve")
    draw.line(points, fill=colors[2], width=width - 2, joint="curve")
    draw.line([(x, y - 1) for x, y in points], fill=colors[3], width=1)


def shard(draw, x, y, colors, size=5):
    contour(draw, [(x, y - size), (x + size - 1, y - 1), (x + size - 2, y + 2),
                   (x - 1, y + size), (x - size + 1, y + 2), (x - size + 1, y - 1)], colors)
    draw.polygon([(x, y - size + 2), (x + size - 2, y - 1), (x, y + 1),
                  (x - size + 2, y + 1)], fill=colors[3])
    draw.line([(x - size + 2, y), (x, y - size + 2), (x, y)], fill=colors[4])
    draw.line([(x, y + 2), (x - 1, y + size - 1), (x + size - 3, y + 1)], fill=colors[1])
    if size >= 5:
        draw.line([(x + 1, y - size + 3), (x + size - 3, y - 1), (x + 1, y + 1)], fill=colors[4])
        draw.point([(x - 2, y + 2), (x + 1, y + 2)], fill=colors[3])


def octagon(x, y, rx, ry):
    sx, sy = max(1, rx // 2), max(1, ry // 2)
    return [(x - sx, y - ry), (x + sx, y - ry), (x + rx, y - sy), (x + rx, y + sy),
            (x + sx, y + ry), (x - sx, y + ry), (x - rx, y + sy), (x - rx, y - sy)]


def band(draw, x, y, rx, ry, outer, hole=None):
    rim = octagon(x, y, rx, ry)
    contour(draw, rim, outer)
    draw.line([rim[6], rim[7], rim[0], rim[1], rim[2]], fill=outer[3])
    draw.line([rim[3], rim[4], rim[5], rim[6]], fill=outer[1])
    draw.polygon(octagon(x, y, rx - 2, ry - 2), fill=hole if hole else CLEAR)
    draw.point([(rim[0][0] + 1, y - ry), (x + rx - 1, y - ry // 2 + 1),
                (x - rx, y), (x + 1, y + ry - 1)], fill=outer[4])
    draw.point([(x - 2, y - ry + 1), (x + rx, y + ry // 2 - 1), (x - 1, y + ry)], fill=outer[2])


def mandala(draw):
    band(draw, 11, 11, 10, 10, GOLD, GOLD[0])
    draw.polygon([(11, 2), (20, 15), (5, 18), (5, 5), (18, 6), (15, 20)], outline=BRASS[2])
    draw.polygon([(5, 8), (11, 4), (18, 9), (16, 15), (9, 17), (5, 13)], outline=GOLD[3])
    draw.line((2, 11, 20, 11), fill=GOLD[1])
    shard(draw, 11, 11, GOLD, 4)
    draw.point([(11, 1), (21, 11), (11, 21), (1, 11)], fill=GOLD[4])
    for x, y in ((6, 3), (16, 4), (17, 16), (5, 16)):
        draw.line([(x, y + 1), (x, y), (x + 1, y)], fill=BRASS[3])
    draw.point([(7, 7), (15, 7), (15, 15), (7, 15)], fill=GOLD[4])


def hood(draw, x, y, colors, face):
    edge = [(x + 4, y), (x + 8, y + 1), (x + 11, y + 4), (x + 11, y + 9),
            (x + 9, y + 12), (x + 1, y + 13), (x, y + 8), (x + 1, y + 4)]
    contour(draw, edge, colors)
    draw.line([edge[7], (x + 4, y + 1), (x + 7, y + 1), (x + 9, y + 3)], fill=colors[3])
    draw.polygon([(x + 3, y + 4), (x + 7, y + 3), (x + 9, y + 5), (x + 8, y + 9),
                  (x + 6, y + 11), (x + 3, y + 8)], fill=face)
    draw.point([(x + 4, y + 6), (x + 7, y + 5)], fill=colors[4])
    draw.line([(x + 3, y + 10), (x + 6, y + 12), (x + 9, y + 10)], fill=colors[1])
    draw.line([(x + 2, y + 7), (x + 2, y + 9), (x + 4, y + 11)], fill=colors[3])
    draw.point([(x + 4, y + 2), (x + 9, y + 8), (x + 7, y + 11)], fill=colors[2])


def mask(draw, colors, eyes):
    contour(draw, [(11, 1), (17, 3), (21, 8), (20, 16), (16, 21), (6, 22), (2, 17), (2, 9), (6, 4)], colors)
    draw.line([(3, 14), (4, 8), (8, 4), (13, 3), (18, 6)], fill=colors[3])
    contour(draw, [(6, 8), (11, 5), (16, 7), (18, 10), (16, 17), (13, 20), (9, 18), (6, 15)], SILVER)
    draw.polygon([(7, 9), (11, 6), (16, 8), (15, 11), (12, 10), (9, 11)], fill=SILVER[3])
    draw.line([(11, 7), (12, 11), (10, 15), (13, 15)], fill=SILVER[4])
    draw.line([(7, 11), (10, 12)], fill=colors[0], width=2)
    draw.line([(13, 12), (16, 11)], fill=colors[0], width=2)
    draw.point([(9, 11), (14, 11)], fill=eyes[4])
    draw.line([(8, 15), (11, 18), (14, 17), (16, 15)], fill=SILVER[1])
    draw.line([(10, 16), (13, 17), (15, 15)], fill=SILVER[0])
    draw.point([(7, 9), (16, 9), (9, 15), (14, 16)], fill=SILVER[4])
    draw.line([(11, 5), (13, 5), (14, 6)], fill=colors[4])


def book(draw, cover, metal, jewel):
    outline = [(3, 5), (16, 2), (20, 4), (21, 16), (18, 20), (5, 22), (2, 19)]
    contour(draw, outline, cover)
    draw.polygon([(4, 17), (19, 13), (20, 16), (18, 19), (5, 21), (3, 19)], fill=BONE[2])
    draw.line([(5, 20), (12, 18), (18, 17)], fill=BONE[4])
    draw.polygon([(3, 5), (16, 2), (19, 5), (20, 13), (17, 17), (5, 19), (3, 17)], fill=cover[1])
    draw.polygon([(5, 6), (15, 4), (18, 6), (18, 13), (16, 15), (6, 17)], fill=cover[2])
    draw.line([(5, 7), (6, 6), (15, 4), (18, 6)], fill=cover[3])
    draw.line([(7, 16), (17, 14), (18, 12)], fill=metal[1])
    draw.line([(3, 8), (5, 8), (5, 6)], fill=metal[4])
    draw.line([(15, 4), (17, 4), (18, 6)], fill=metal[3])
    draw.line([(16, 16), (19, 14), (19, 12)], fill=metal[3])
    shard(draw, 12, 10, jewel, 4)
    draw.line([(6, 19), (11, 18), (14, 17)], fill=BONE[1])
    draw.point([(4, 10), (4, 14), (7, 9), (9, 7), (15, 13)], fill=metal[4])
    draw.line([(6, 15), (8, 15), (8, 13)], fill=cover[3])


def eye(draw, metal, iris, closed=False):
    shape = [(1, 11), (5, 6), (9, 4), (15, 4), (19, 7), (22, 11), (18, 15), (14, 18), (8, 18), (4, 15)]
    contour(draw, shape, metal)
    draw.line([(2, 11), (6, 7), (10, 5), (15, 5), (19, 8)], fill=metal[4])
    draw.line([(5, 15), (9, 17), (15, 16), (20, 11)], fill=metal[1])
    if closed:
        draw.line([(4, 10), (8, 12), (13, 13), (18, 10)], fill=metal[0], width=3)
        draw.line([(7, 14), (6, 16)], fill=metal[0])
        draw.point([(17, 18), (20, 15), (21, 19), (22, 16)], fill=iris[3])
    else:
        draw.polygon([(4, 11), (8, 8), (13, 7), (17, 8), (20, 11), (15, 14), (10, 15), (6, 14)], fill=iris[0])
        shard(draw, 12, 11, iris, 5)
        draw.line([(5, 12), (7, 13), (8, 13)], fill=metal[3])
        draw.line([(16, 9), (18, 10), (19, 11)], fill=metal[4])
        draw.point([(9, 5), (16, 6), (10, 17)], fill=metal[4])


def flame(draw, x, y, colors):
    shape = [(x + 6, y), (x + 9, y + 4), (x + 8, y + 9), (x + 11, y + 8), (x + 13, y + 4),
             (x + 16, y + 10), (x + 16, y + 14), (x + 12, y + 18), (x + 5, y + 19), (x + 1, y + 15),
             (x, y + 11), (x + 2, y + 6), (x + 4, y + 11), (x + 6, y + 8)]
    contour(draw, shape, colors)
    draw.line([shape[10], shape[11], shape[12], shape[13], shape[0]], fill=colors[3])
    draw.polygon([(x + 6, y + 17), (x + 3, y + 13), (x + 7, y + 12), (x + 8, y + 9),
                  (x + 10, y + 13), (x + 14, y + 10), (x + 13, y + 15), (x + 11, y + 17)], fill=colors[3])
    draw.polygon([(x + 7, y + 17), (x + 7, y + 14), (x + 9, y + 12),
                  (x + 10, y + 15), (x + 12, y + 14), (x + 11, y + 16)], fill=colors[4])
    draw.line([shape[6], shape[7], shape[8]], fill=colors[1])
    draw.line([(x + 7, y + 4), (x + 7, y + 7), (x + 6, y + 9)], fill=colors[4])
    draw.line([(x + 13, y + 7), (x + 15, y + 11), (x + 14, y + 14)], fill=colors[1])
    draw.point([(x + 3, y + 13), (x + 4, y + 16), (x + 12, y + 12)], fill=colors[4])


def heart(draw, colors):
    shape = [(2, 7), (5, 3), (9, 3), (11, 6), (14, 3), (18, 3), (21, 7), (21, 11), (11, 21), (2, 12)]
    contour(draw, shape, colors)
    draw.polygon([(3, 8), (6, 4), (9, 4), (11, 7), (14, 5), (17, 5), (18, 9), (9, 13), (5, 12)], fill=colors[3])
    draw.line([(4, 9), (4, 7), (6, 5), (8, 5)], fill=colors[4])
    draw.line([(5, 14), (11, 20), (19, 12), (20, 8)], fill=colors[1])
    draw.point([(6, 7), (7, 7), (16, 6)], fill=colors[4])
    draw.line([(16, 14), (17, 12), (18, 11)], fill=colors[2])


def plume(draw, colors):
    contour(draw, [(2, 21), (6, 14), (6, 9), (9, 9), (10, 6), (14, 6), (16, 3), (21, 2),
                   (20, 7), (18, 11), (15, 12), (14, 15), (11, 16), (8, 16), (4, 21)], colors)
    draw.line([(3, 21), (8, 13), (12, 9), (19, 4)], fill=colors[4])
    draw.line([(8, 10), (8, 12), (13, 12), (16, 9), (18, 7)], fill=colors[1])
    draw.line([(10, 8), (13, 7), (16, 5)], fill=colors[3])
    draw.line([(8, 15), (11, 14), (12, 13)], fill=colors[3])
    draw.point([(10, 10), (14, 8), (17, 5)], fill=colors[4])


def stat(draw, name, colors):
    if name == "health":
        heart(draw, RED)
        draw.line([(5, 12), (8, 12), (10, 9), (12, 15), (14, 12), (17, 12)], fill=colors[4])
        if colors is EMERALD:
            draw.line([(3, 8), (4, 6), (6, 5), (8, 5)], fill=SILVER[2], width=2)
            draw.line([(16, 5), (19, 7), (20, 10)], fill=SILVER[2], width=2)
            draw.point([(5, 6), (18, 7), (4, 8)], fill=SILVER[4])
    elif name in {"energy", "regen"}:
        contour(draw, [(8, 5), (15, 5), (15, 9), (19, 13), (20, 17), (17, 21), (7, 21),
                       (3, 17), (4, 13), (8, 9)], SILVER)
        draw.polygon([(5, 15), (8, 13), (13, 15), (17, 13), (18, 17), (16, 20), (8, 20), (5, 18)], fill=colors[2])
        draw.line([(6, 15), (8, 14), (13, 16), (17, 14)], fill=colors[4])
        draw.line([(5, 16), (6, 13), (9, 10), (9, 7)], fill=SILVER[4])
        contour(draw, [(7, 3), (15, 3), (16, 5), (15, 7), (7, 7), (6, 5)], BRASS)
        draw.line((8, 4, 14, 4), fill=BRASS[4])
        draw.point([(8, 6), (11, 5), (14, 6)], fill=BRASS[2])
        draw.point([(7, 17), (13, 18), (16, 16), (14, 12)], fill=colors[3])
        draw.line([(16, 20), (18, 18), (18, 16)], fill=SILVER[1])
        if name == "regen":
            draw.line([(18, 5), (20, 6), (21, 9), (20, 12)], fill=EMERALD[2], width=2)
            draw.polygon([(17, 8), (19, 13), (22, 11), (20, 10)], fill=EMERALD[4])
            draw.point([(17, 3), (22, 5)], fill=EMERALD[3])
    elif name == "power":
        contour(draw, [(2, 19), (9, 10), (10, 8), (14, 10), (14, 12), (5, 22)], SILVER)
        draw.line([(4, 19), (8, 14), (12, 11)], fill=SILVER[4])
        draw.line([(5, 20), (8, 17), (9, 18)], fill=BRASS[3], width=2)
        shard(draw, 15, 8, colors, 7)
        spark(draw, 20, 3, colors)
    elif name == "range":
        band(draw, 11, 11, 9, 9, SILVER, SILVER[0])
        draw.line((11, 4, 11, 17), fill=SILVER[2])
        draw.line((5, 11, 17, 11), fill=SILVER[2])
        draw.polygon([(18, 4), (15, 13), (11, 15), (5, 18), (8, 10), (12, 8)], fill=colors[2], outline=colors[1])
        draw.line([(8, 13), (11, 10), (16, 6)], fill=colors[4])
        draw.point((11, 11), fill=colors[4])
    elif name == "flight":
        plume(draw, colors)
        draw.point([(5, 5), (5, 6), (3, 11)], fill=colors[3])
    else:
        raise ValueError(name)


def strange_spell(draw, name):
    if name == "shield":
        mandala(draw)
    elif name == "portals":
        band(draw, 15, 9, 6, 8, PLUM, PLUM[0])
        band(draw, 8, 14, 6, 7, GOLD, ICE[0])
        draw.line([(5, 16), (7, 12), (10, 11)], fill=GOLD[1])
        draw.line([(6, 14), (8, 11), (10, 12)], fill=GOLD[3])
        draw.point([(13, 4), (18, 6), (19, 12)], fill=PLUM[3])
        spark(draw, 18, 17, GOLD)
        draw.point([(2, 7), (3, 5), (21, 3), (14, 21)], fill=GOLD[3])
    elif name == "bands":
        ribbon(draw, [(3, 9), (7, 4), (12, 3), (17, 5), (18, 8), (14, 11), (9, 11)], RED)
        ribbon(draw, [(20, 14), (16, 19), (11, 20), (6, 18), (5, 15), (9, 12), (15, 12)], RED)
        draw.line([(8, 11), (11, 12), (15, 12)], fill=RED[4])
        draw.line([(9, 14), (5, 17), (2, 18)], fill=RED[1], width=2)
        draw.line([(7, 5), (9, 4), (12, 4)], fill=RED[4])
        draw.line([(8, 18), (11, 19), (14, 18)], fill=RED[3])
        draw.point([(2, 8), (18, 4), (21, 17)], fill=RED[4])
    elif name == "whip":
        points = [(3, 20), (7, 16), (11, 15), (17, 16), (20, 13), (20, 9), (17, 6), (12, 6), (9, 9)]
        ribbon(draw, points, GOLD)
        draw.line([(9, 8), (5, 7), (4, 4), (6, 2)], fill=GOLD[2], width=2)
        draw.line([(5, 6), (5, 4), (6, 3)], fill=GOLD[4])
        contour(draw, [(2, 19), (6, 16), (8, 18), (4, 22), (2, 22)], SILVER)
        draw.line([(3, 20), (6, 17)], fill=BRASS[4])
        draw.point([(3, 21), (6, 19), (12, 7), (19, 11), (15, 16)], fill=GOLD[4])
        draw.point([(11, 13), (16, 14), (19, 12)], fill=GOLD[4])
    elif name == "sparks":
        flame(draw, 3, 3, GOLD)
        spark(draw, 18, 5, GOLD)
        spark(draw, 2, 8, RED)
        draw.point([(4, 3), (21, 13), (21, 20)], fill=GOLD[3])
    elif name == "push":
        for x, y in ((1, 15), (5, 12), (10, 9)):
            contour(draw, [(x, y + 5), (x + 4, y - 2), (x + 3, y - 6), (x + 9, y - 4),
                           (x + 12, y), (x + 9, y + 4), (x + 4, y + 6)], GOLD)
            draw.line([(x + 3, y + 3), (x + 7, y), (x + 6, y - 3), (x + 9, y - 2)], fill=GOLD[4])
        draw.point([(18, 4), (21, 14), (2, 13)], fill=GOLD[3])
    elif name == "levitation":
        contour(draw, [(7, 3), (14, 2), (17, 4), (16, 7), (16, 10), (19, 15), (21, 18),
                       (15, 20), (9, 19), (5, 22), (2, 20), (6, 13), (7, 8)], RED)
        draw.polygon([(8, 7), (12, 6), (11, 11), (8, 17), (4, 20), (7, 14)], fill=RED[3])
        draw.polygon([(14, 8), (17, 15), (20, 18), (13, 17), (10, 18), (13, 15)], fill=RED[1])
        draw.line([(7, 4), (9, 6), (14, 5), (16, 3)], fill=GOLD[3], width=2)
        draw.line([(8, 8), (9, 10), (8, 14), (6, 17)], fill=RED[4])
        draw.line([(14, 12), (15, 16), (17, 17)], fill=RED[3])
        draw.point([(11, 5), (10, 5), (12, 5), (5, 20), (9, 18)], fill=GOLD[4])
    elif name == "mirror":
        for shape in ([(3, 11), (5, 3), (11, 1), (10, 8)], [(13, 2), (20, 5), (21, 11), (12, 10)],
                      [(2, 14), (10, 10), (13, 16), (8, 21)], [(14, 12), (21, 13), (18, 20), (13, 22)]):
            contour(draw, shape, ICE)
            draw.line(shape[0:2] + [shape[2]], fill=ICE[3])
        draw.line([(5, 17), (9, 14), (12, 14)], fill=ICE[4])
        draw.line([(14, 8), (17, 6), (20, 6)], fill=ICE[4])
        draw.line([(5, 8), (7, 5), (9, 4)], fill=ICE[4])
        draw.line([(14, 20), (16, 17), (18, 16)], fill=ICE[1])
    elif name == "astral":
        hood(draw, 2, 8, SILVER, SILVER[0])
        hood(draw, 10, 2, ICE, ICE[1])
        spark(draw, 3, 5, ICE)
        draw.line([(9, 18), (14, 16), (17, 14), (21, 14)], fill=ICE[3])
        draw.point([(15, 20), (18, 17)], fill=ICE[4])
        draw.line([(10, 19), (13, 18), (15, 17)], fill=ICE[2])
    elif name == "eye":
        eye(draw, GOLD, EMERALD)
    elif name == "loop":
        shape = [(6, 4), (16, 4), (15, 7), (13, 11), (16, 16), (16, 20), (6, 20), (6, 16), (9, 11), (7, 7)]
        contour(draw, shape, EMERALD)
        draw.polygon([(8, 7), (14, 7), (11, 11), (15, 18), (7, 18), (10, 12)], fill=EMERALD[0])
        draw.polygon([(9, 8), (13, 8), (11, 11), (12, 15), (14, 17), (8, 17), (10, 14), (11, 11)], fill=EMERALD[3])
        draw.line((6, 4, 16, 4), fill=BRASS[4], width=2)
        draw.line((6, 20, 16, 20), fill=BRASS[3], width=2)
        draw.line([(3, 16), (1, 12), (2, 8), (4, 7)], fill=EMERALD[3], width=2)
        draw.polygon([(2, 4), (6, 6), (4, 10)], fill=EMERALD[4])
        draw.line([(19, 7), (21, 11), (20, 15), (18, 16)], fill=EMERALD[3], width=2)
        draw.polygon([(18, 13), (17, 18), (21, 17)], fill=EMERALD[4])
        draw.point([(5, 4), (13, 5), (11, 10), (10, 15), (17, 20)], fill=BRASS[4])
    elif name == "time_stop":
        band(draw, 11, 12, 9, 9, BRASS, EMERALD[0])
        draw.rectangle((8, 1, 14, 3), fill=BRASS[3], outline=BRASS[0])
        draw.line((8, 6, 8, 17), fill=EMERALD[3], width=3)
        draw.line((14, 6, 14, 17), fill=EMERALD[3], width=3)
        draw.line((7, 6, 7, 15), fill=EMERALD[4])
        draw.line((13, 6, 13, 15), fill=EMERALD[4])
        draw.point([(3, 10), (11, 4), (19, 11), (11, 20), (6, 5), (16, 18), (16, 6)], fill=BRASS[4])
    elif name == "oblivion":
        eye(draw, ICE, SILVER, closed=True)
        draw.line([(18, 7), (15, 13), (18, 16)], fill=ICE[0], width=1)
    elif name == "clones":
        hood(draw, 2, 3, ICE, ICE[0])
        hood(draw, 10, 8, SILVER, ICE[1])
        draw.line([(6, 18), (4, 19), (2, 22)], fill=ICE[3], width=2)
        draw.point((21, 6), fill=ICE[4])
    elif name == "healing":
        heart(draw, ICE)
        draw.line((11, 8, 11, 17), fill=ICE[1], width=5)
        draw.line((7, 12, 15, 12), fill=ICE[1], width=5)
        draw.line((11, 8, 11, 16), fill=ICE[4], width=2)
        draw.line((7, 12, 15, 12), fill=ICE[4], width=2)
        spark(draw, 20, 4, SILVER)
    elif name == "dark_beam":
        contour(draw, [(2, 18), (7, 12), (7, 9), (15, 7), (20, 2), (22, 5), (18, 11), (18, 15),
                       (9, 17), (5, 22), (1, 21)], PLUM)
        draw.line([(3, 20), (8, 14), (12, 13), (16, 9), (20, 4)], fill=PLUM[3], width=3)
        draw.line([(6, 18), (9, 14), (12, 13), (16, 9)], fill=RED[4])
        spark(draw, 6, 6, RED)
        draw.point([(16, 19), (5, 10), (20, 16)], fill=PLUM[3])
    elif name == "shades":
        hood(draw, 0, 7, RED, PLUM[0])
        hood(draw, 11, 6, PLUM, PLUM[0])
        hood(draw, 6, 2, PLUM, PLUM[0])
        draw.line([(4, 19), (9, 17), (14, 20), (18, 19)], fill=PLUM[1])
        draw.point([(10, 8), (13, 7), (4, 13), (18, 12)], fill=RED[3])
    elif name == "soul_steal":
        contour(draw, [(4, 18), (4, 13), (2, 9), (4, 8), (7, 12), (8, 7), (10, 6), (11, 11), (14, 7),
                       (16, 8), (14, 14), (19, 12), (20, 14), (16, 19), (11, 21), (8, 22)], PLUM)
        draw.line([(5, 14), (8, 17), (13, 15), (15, 12)], fill=PLUM[3])
        draw.line([(8, 20), (11, 18), (15, 17)], fill=PLUM[1])
        shard(draw, 15, 5, RED, 4)
        draw.line([(6, 14), (8, 16), (10, 16)], fill=PLUM[4])
        draw.point([(9, 10), (13, 13), (16, 16)], fill=RED[3])
        draw.point([(7, 4), (19, 8), (21, 4)], fill=RED[3])
    elif name == "dreamwalk":
        contour(draw, [(4, 21), (4, 7), (8, 3), (15, 1), (19, 4), (19, 21), (16, 22), (7, 22)], PLUM)
        draw.polygon([(7, 20), (7, 8), (10, 5), (16, 4), (17, 7), (17, 20)], fill=PLUM[0])
        draw.line([(5, 19), (5, 8), (9, 4), (14, 3), (17, 4)], fill=PLUM[3])
        draw.line([(9, 19), (11, 16), (11, 13), (14, 10), (16, 8)], fill=RED[2], width=2)
        spark(draw, 14, 8, RED)
        draw.line((7, 21, 17, 21), fill=PLUM[2])
        draw.point([(5, 10), (6, 15), (9, 6), (18, 16), (14, 14)], fill=PLUM[4])
    elif name == "dark_form":
        contour(draw, [(2, 19), (6, 15), (4, 11), (5, 6), (8, 3), (13, 1), (17, 3), (20, 8),
                       (19, 13), (21, 18), (16, 22), (9, 20), (6, 22)], PLUM)
        draw.polygon([(6, 9), (9, 6), (16, 5), (18, 9), (16, 16), (12, 19), (8, 16)], fill=PLUM[0])
        draw.line([(5, 11), (6, 7), (9, 4), (13, 3), (16, 4)], fill=PLUM[3])
        draw.line([(8, 11), (11, 12)], fill=RED[2], width=2)
        draw.line([(14, 12), (17, 10)], fill=RED[2], width=2)
        draw.point([(9, 11), (15, 11)], fill=RED[4])
        draw.line([(3, 19), (7, 17), (10, 19)], fill=RED[3])
        draw.line([(15, 17), (17, 15), (19, 16)], fill=PLUM[3])
    else:
        raise ValueError(name)


def armored_shield(draw, name):
    shape = [(4, 5), (11, 2), (19, 4), (21, 7), (19, 16), (12, 22), (5, 18), (2, 11)]
    contour(draw, shape, SILVER)
    draw.polygon([(4, 8), (11, 5), (17, 6), (18, 10), (15, 16), (11, 19), (6, 16)], fill=MOSS[0])
    draw.line([(3, 11), (5, 6), (10, 4), (15, 4), (19, 6)], fill=SILVER[4])
    draw.line([(6, 17), (12, 20), (17, 16), (19, 10)], fill=SILVER[1])
    if name == "projectile_guard":
        contour(draw, [(6, 15), (9, 11), (10, 8), (15, 7), (16, 8), (15, 13), (12, 13), (8, 17)], BRASS)
        draw.line([(8, 14), (13, 10), (15, 8)], fill=BRASS[4])
    elif name == "blast_guard":
        shape = [(12, 6), (13, 10), (17, 9), (15, 12), (17, 15), (13, 14), (11, 18), (9, 14), (6, 15),
                 (8, 12), (7, 8), (10, 10)]
        draw.polygon(shape, fill=GOLD[3])
        draw.point([(12, 12), (11, 13), (10, 11)], fill=GOLD[4])
    elif name == "lava_guard":
        draw.polygon([(12, 6), (14, 11), (16, 13), (14, 17), (9, 17), (7, 15), (8, 12)], fill=GOLD[2])
        draw.line([(9, 15), (9, 13), (12, 8), (12, 12)], fill=GOLD[4])
        draw.point([(11, 15), (14, 14)], fill=GOLD[3])
    elif name == "drown_guard":
        draw.polygon([(12, 7), (14, 11), (15, 15), (13, 17), (9, 17), (7, 15), (8, 12)], fill=ICE[2])
        draw.line([(9, 15), (9, 13), (11, 10)], fill=ICE[4])
        draw.point([(7, 9), (15, 8)], fill=ICE[3])
    else:
        raise ValueError(name)
    draw.point([(5, 9), (17, 7), (12, 19)], fill=MOSS[4])
    draw.line([(5, 17), (7, 18), (9, 19)], fill=SILVER[3])
    draw.point([(8, 5), (17, 16), (19, 8)], fill=SILVER[4])


def thrust(draw, kind):
    if kind == "flight":
        contour(draw, [(8, 2), (15, 2), (18, 7), (18, 12), (14, 15), (14, 18), (9, 18), (9, 15),
                       (5, 13), (5, 8)], SILVER)
        draw.polygon([(5, 8), (8, 5), (11, 4), (11, 14), (8, 14), (6, 12)], fill=SILVER[3])
        draw.line([(8, 7), (10, 5), (14, 5), (17, 8)], fill=SILVER[4])
        draw.line([(11, 8), (11, 14), (16, 12)], fill=SILVER[1], width=2)
        draw.line([(7, 11), (9, 10), (10, 10)], fill=SILVER[4])
        draw.line([(15, 7), (15, 10), (17, 11)], fill=MOSS[3])
        draw.polygon([(9, 15), (14, 15), (14, 18), (11, 22), (8, 20)], fill=EMERALD[2], outline=EMERALD[0])
        draw.line((11, 16, 11, 20), fill=EMERALD[4])
        draw.point([(4, 16), (5, 19), (18, 17), (19, 14)], fill=EMERALD[3])
    else:
        for x, y, p in ((2, 19, MOSS), (7, 15, EMERALD), (12, 11, EMERALD)):
            contour(draw, [(x, y), (x + 4, y - 6), (x + 3, y - 10), (x + 8, y - 10),
                           (x + 10, y - 5), (x + 5, y + 1)], p)
            draw.line([(x + 2, y - 1), (x + 6, y - 6), (x + 5, y - 9), (x + 7, y - 9)], fill=p[4])
            draw.point([(x + 8, y - 6), (x + 7, y - 4), (x + 6, y - 2)], fill=p[1])
        draw.point([(20, 15), (17, 17), (6, 21), (1, 13)], fill=EMERALD[3])


def link(draw, x, y, colors):
    shape = [(x, y + 8), (x + 2, y + 4), (x + 6, y), (x + 9, y), (x + 12, y + 3),
             (x + 12, y + 6), (x + 8, y + 10), (x + 4, y + 13), (x + 1, y + 11)]
    contour(draw, shape, colors)
    draw.line([shape[0], shape[1], shape[2], shape[3], shape[4]], fill=colors[3])
    draw.line([shape[5], shape[6], shape[7], shape[8]], fill=colors[1])
    draw.polygon([(x + 3, y + 8), (x + 8, y + 2), (x + 10, y + 4), (x + 9, y + 6),
                  (x + 4, y + 10)], fill=CLEAR)
    draw.line([(x + 8, y + 7), (x + 4, y + 11)], fill=colors[4])
    draw.point([(x + 3, y + 5), (x + 6, y + 2), (x + 10, y + 6)], fill=colors[4])


def small_arrow(draw, x, y, direction):
    def at(px, py):
        return x + px * direction, y + py
    contour(draw, [at(0, 0), at(4, -4), at(5, -2), at(9, -2), at(9, 2), at(5, 2), at(4, 4)], EMERALD)
    draw.line([at(1, 0), at(4, -2), at(4, 0), at(8, 0)], fill=EMERALD[4])


def doom_spell(draw, name):
    if name == "shot":
        contour(draw, [(1, 20), (4, 14), (9, 12), (10, 6), (15, 2), (20, 3), (22, 7), (20, 13),
                       (16, 16), (11, 16), (5, 20)], EMERALD)
        draw.polygon([(9, 13), (12, 6), (16, 3), (20, 4), (20, 8), (15, 12), (11, 14)], fill=EMERALD[3])
        draw.line([(6, 16), (12, 12), (15, 8), (19, 5)], fill=EMERALD[4], width=2)
        draw.line([(10, 16), (14, 15), (19, 12)], fill=EMERALD[1])
        draw.line([(14, 12), (17, 11), (20, 8)], fill=EMERALD[4])
        draw.point([(12, 8), (16, 5), (19, 6)], fill=EMERALD[4])
        spark(draw, 4, 9, MOSS)
        draw.point([(18, 18), (3, 22), (6, 21)], fill=EMERALD[3])
    elif name == "laser":
        contour(draw, [(2, 17), (5, 12), (11, 12), (14, 16), (12, 20), (6, 22), (3, 21)], SILVER)
        draw.line([(3, 17), (6, 13), (9, 13)], fill=SILVER[4])
        draw.line([(6, 20), (11, 17), (11, 13)], fill=MOSS[1], width=2)
        draw.line([(4, 20), (7, 20), (9, 18)], fill=SILVER[3])
        draw.point([(5, 16), (8, 19)], fill=EMERALD[4])
        ribbon(draw, [(9, 15), (14, 10), (21, 3)], EMERALD)
        draw.line([(10, 14), (15, 9), (21, 3)], fill=EMERALD[4], width=2)
        draw.point([(15, 5), (13, 6), (17, 13), (20, 10)], fill=EMERALD[3])
    elif name in {"flight", "overdrive"}:
        thrust(draw, name)
    elif name.endswith("_guard"):
        armored_shield(draw, name)
    elif name == "force":
        small_arrow(draw, 1, 6, 1)
        small_arrow(draw, 22, 16, -1)
        contour(draw, [(10, 9), (14, 6), (18, 8), (18, 11), (15, 15), (11, 17), (8, 14)], SILVER)
        draw.line([(10, 10), (14, 8), (16, 8), (17, 10)], fill=SILVER[4])
        draw.line([(11, 15), (14, 13), (15, 11)], fill=EMERALD[3])
    elif name == "telekinesis":
        outline = [(11, 2), (18, 5), (18, 11), (12, 15), (5, 11), (5, 5)]
        contour(draw, outline, SILVER)
        draw.polygon([(6, 5), (11, 3), (16, 5), (12, 8)], fill=SILVER[3])
        draw.line([(7, 5), (12, 8), (17, 5)], fill=SILVER[4])
        draw.line([(12, 9), (12, 13), (16, 11)], fill=SILVER[1])
        draw.point([(8, 7), (10, 10), (15, 7), (15, 10)], fill=SILVER[4])
        draw.line([(2, 10), (2, 16), (6, 19), (11, 21), (16, 19), (21, 16), (21, 10)], fill=EMERALD[2], width=2)
        draw.line([(3, 16), (6, 18), (11, 20), (16, 18), (20, 16)], fill=EMERALD[4])
        draw.point([(4, 7), (19, 7), (11, 18)], fill=EMERALD[3])
    elif name == "rune_circle":
        contour(draw, [(2, 15), (8, 14), (15, 14), (21, 16), (20, 19), (16, 20), (7, 20), (3, 18)], SILVER)
        ribbon(draw, [(4, 15), (6, 8), (10, 11), (13, 3), (16, 12), (20, 8), (19, 15)], EMERALD)
        draw.line([(7, 9), (10, 11), (13, 4), (16, 12), (19, 9)], fill=EMERALD[4])
        draw.line([(3, 16), (8, 15), (15, 15), (20, 16)], fill=MOSS[4])
        draw.line([(5, 17), (9, 18), (15, 18), (19, 17)], fill=EMERALD[3])
        draw.point([(7, 17), (11, 19), (15, 19), (18, 17)], fill=EMERALD[4])
        draw.line([(7, 20), (6, 22), (8, 22)], fill=SILVER[3])
        draw.line([(16, 20), (17, 22), (15, 22)], fill=SILVER[3])
        draw.point([(2, 10), (21, 7), (19, 3)], fill=EMERALD[4])
    elif name == "curse":
        shape = [(6, 4), (14, 2), (18, 5), (20, 10), (17, 16), (16, 20), (12, 22), (7, 20), (6, 16), (3, 12), (3, 8)]
        contour(draw, shape, BONE)
        draw.polygon([(5, 8), (7, 5), (14, 3), (17, 6), (17, 11), (13, 11), (11, 8), (8, 10), (5, 10)], fill=BONE[3])
        draw.line([(5, 9), (6, 6), (11, 4), (14, 4)], fill=BONE[4])
        draw.polygon([(5, 11), (9, 10), (10, 13), (8, 15), (5, 14)], fill=EMERALD[0])
        draw.polygon([(12, 12), (16, 10), (17, 13), (15, 15), (12, 15)], fill=EMERALD[0])
        draw.point([(7, 12), (14, 13)], fill=EMERALD[4])
        draw.line([(8, 17), (11, 17), (12, 19), (15, 17)], fill=BONE[0])
        draw.line([(13, 4), (11, 7), (13, 8)], fill=EMERALD[1])
        draw.point([(20, 16), (18, 3), (2, 17)], fill=EMERALD[3])
        draw.point([(6, 7), (8, 9), (15, 6), (10, 19), (13, 20)], fill=BONE[4])
    elif name == "hellfire":
        contour(draw, [(13, 2), (18, 2), (13, 9), (18, 9), (7, 22), (9, 13), (4, 13)], EMERALD)
        draw.polygon([(13, 4), (16, 3), (11, 10), (15, 10), (9, 18), (11, 11), (7, 11)], fill=EMERALD[3])
        draw.line([(14, 4), (9, 11), (13, 11), (10, 16)], fill=EMERALD[4])
        draw.line([(4, 7), (5, 4), (8, 4)], fill=EMERALD[2])
        draw.line([(17, 15), (20, 14), (19, 19)], fill=EMERALD[2])
        draw.point([(4, 5), (19, 6), (4, 18), (15, 20), (21, 12)], fill=EMERALD[4])
    elif name == "throne":
        contour(draw, [(7, 4), (11, 1), (16, 3), (19, 6), (19, 13), (21, 16), (20, 21), (4, 21),
                       (2, 18), (3, 14), (5, 13), (5, 6)], MOSS)
        draw.polygon([(7, 7), (11, 4), (16, 5), (17, 8), (16, 14), (7, 15)], fill=EMERALD[1])
        draw.line([(6, 13), (6, 7), (10, 4), (15, 4), (18, 7)], fill=MOSS[4])
        draw.line([(3, 16), (6, 15), (8, 17), (16, 17), (18, 14), (20, 16)], fill=SILVER[3], width=2)
        draw.line([(5, 19), (12, 20), (19, 19)], fill=SILVER[1])
        shard(draw, 12, 8, BRASS, 3)
        draw.point([(4, 17), (18, 16)], fill=EMERALD[4])
        draw.line([(8, 14), (10, 13), (14, 13), (16, 14)], fill=EMERALD[2])
        draw.point([(6, 18), (10, 5), (14, 5), (15, 19)], fill=MOSS[4])
    elif name == "blink":
        small_arrow(draw, 10, 6, -1)
        small_arrow(draw, 14, 17, 1)
        draw.line([(4, 18), (8, 15), (12, 11), (16, 8), (20, 5)], fill=EMERALD[2], width=3)
        spark(draw, 12, 11, EMERALD)
        draw.point([(16, 4), (7, 22), (11, 21), (20, 10)], fill=EMERALD[3])
    elif name == "chains":
        link(draw, 2, 9, SILVER)
        link(draw, 9, 2, MOSS)
        draw.line([(12, 12), (10, 14), (8, 16)], fill=SILVER[3], width=2)
        spark(draw, 19, 15, EMERALD)
        draw.point([(3, 6), (5, 4), (9, 19)], fill=EMERALD[3])
    else:
        raise ValueError(name)


def icon(name, kind):
    sprite = Image.new("RGBA", (24, 24))
    draw = ImageDraw.Draw(sprite)
    if kind == "strange_stat":
        stat(draw, name, GOLD)
    elif kind == "doom":
        if name == "stat_flight":
            band(draw, 11, 11, 9, 9, SILVER, MOSS[0])
            draw.line([(5, 13), (5, 9), (8, 6), (14, 6), (17, 8)], fill=EMERALD[2], width=2)
            draw.line([(11, 14), (16, 8)], fill=EMERALD[4], width=2)
            draw.line((7, 16, 16, 16), fill=MOSS[3])
            draw.point([(10, 7), (6, 10), (13, 7)], fill=EMERALD[4])
        elif name.startswith("stat_"):
            stat(draw, name.removeprefix("stat_").replace("radius", "range"), EMERALD)
        else:
            doom_spell(draw, name)
    elif kind == "strange":
        strange_spell(draw, name)
    elif kind == "power":
        if name == "sorcerer_supreme":
            mandala(draw)
        elif name == "vishanti":
            book(draw, ICE, BRASS, BRASS)
        elif name == "darkhold":
            book(draw, PLUM, RED, RED)
            draw.line([(5, 8), (7, 8), (8, 12), (6, 14)], fill=PLUM[0])
        elif name == "agamotto":
            eye(draw, GOLD, EMERALD)
        elif name == "doctor_doom":
            mask(draw, MOSS, EMERALD)
        else:
            raise ValueError(name)
    else:
        raise ValueError(kind)
    return sprite


def generate_ability_icons(spells, stats):
    art_enum = (PROJECT / "src/main/java/dev/doomarts/Art.java").read_text()
    doom = [name.lower() for name in re.findall(r"^    ([A-Z_]+)\(Kind\.", art_enum, re.M)]
    locations = ((spells, "strange", "mysticarts/textures/gui/spell"),
                 (stats, "strange_stat", "mysticarts/textures/gui/stat"),
                 (doom, "doom", "doomarts/textures/gui/art"))
    for names, kind, relative in locations:
        path = ASSETS / relative
        path.mkdir(parents=True, exist_ok=True)
        for name in names:
            image = Image.new("RGBA", (32, 32))
            image.paste(icon(name, kind), (4, 4))
            image.save(path / f"{name}.png", optimize=True)
    for name in ("sorcerer_supreme", "vishanti", "darkhold", "agamotto", "doctor_doom"):
        namespace = "doomarts" if name == "doctor_doom" else "mysticarts"
        path = ASSETS / namespace / "textures/gui/power"
        path.mkdir(parents=True, exist_ok=True)
        icon(name, "power").resize((16, 16), Image.Resampling.NEAREST).save(path / f"{name}.png", optimize=True)
