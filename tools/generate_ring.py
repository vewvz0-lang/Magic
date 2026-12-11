"""Forge models and pixel textures for the two-finger sling ring."""
import json
from pathlib import Path

from PIL import Image, ImageDraw

ASSETS = Path(__file__).resolve().parents[1] / "src/main/resources/assets/mysticarts"
FACES = ("north", "south", "west", "east", "up", "down")


def write_model(name, model):
    path = ASSETS / "models/item" / f"{name}.json"
    path.write_text(json.dumps(model, indent=2) + "\n", encoding="utf-8")


def sling_ring_icon():
    image = Image.new("RGBA", (16, 16))
    draw = ImageDraw.Draw(image)
    dark, bronze, brass, gold, light = "#412824", "#805337", "#AE7945", "#D8A65D", "#F1D296"
    for x, y in ((7, 5), (1, 7)):
        draw.polygon([(x, y+2), (x+1, y), (x+5, y), (x+7, y+2), (x+7, y+5),
                      (x+5, y+7), (x+2, y+7), (x, y+5)], fill=bronze, outline=dark)
        draw.polygon([(x+2, y+2), (x+5, y+2), (x+5, y+5), (x+2, y+5)], fill=(0, 0, 0, 0))
        draw.line([(x+1, y+4), (x+1, y+2), (x+3, y+1), (x+5, y+1)], fill=gold)
        draw.line([(x+2, y+6), (x+5, y+6), (x+6, y+5)], fill=brass)
    draw.polygon([(2, 6), (4, 4), (10, 2), (12, 2), (14, 4), (12, 6), (6, 8), (3, 8)],
                 fill=brass, outline=dark)
    draw.line([(3, 6), (5, 4), (10, 3), (12, 3)], fill=light)
    draw.line([(5, 7), (10, 5), (12, 5)], fill=gold)
    draw.polygon([(8, 3), (10, 3), (11, 4), (9, 5), (7, 5)], fill="#72538D", outline="#554163")
    draw.line([(8, 4), (9, 3), (10, 3)], fill="#B79ACA")
    image.save(ASSETS / "textures/item/sling_ring.png")


def materials():
    palettes = {
        "band": ("#6C422D", "#98683E", "#BA8C52", "#E2B979"),
        "engraved": ("#684331", "#A47549", "#C3975C", "#EAC680"),
        "stone": ("#4A365C", "#765787", "#A47FB7", "#DEC6E9"),
        "edge": ("#70462C", "#C08E52", "#D6AA68", "#F2CF94"),
    }
    for stem, (shadow, mid, light, glint) in palettes.items():
        image = Image.new("RGB", (16, 16), mid)
        draw = ImageDraw.Draw(image)
        draw.line((0, 1, 15, 1), fill=light)
        draw.line((2, 2, 12, 2), fill=glint)
        draw.line((0, 13, 15, 13), fill=shadow)
        for x, y in ((4, 5), (8, 6), (12, 4), (2, 9), (13, 10), (7, 11)):
            draw.line((x, y, x + 1, y), fill=light if x % 3 else shadow)
        if stem == "engraved":
            draw.line([(0, 9), (4, 9), (6, 7), (9, 7), (11, 9), (15, 9)], fill=shadow, width=2)
            draw.line([(0, 8), (4, 8), (6, 6), (9, 6), (11, 8), (15, 8)], fill=glint)
        elif stem == "stone":
            draw.polygon([(7, 2), (14, 7), (8, 14), (2, 8)], fill=light, outline=shadow)
            draw.polygon([(7, 3), (3, 8), (8, 9), (11, 6)], fill=glint)
            draw.polygon([(8, 9), (13, 7), (8, 13)], fill=mid)
        image.save(ASSETS / f"textures/item/sling_ring_{stem}.png")


def models():
    elements = []

    def part(x0, y0, z0, x1, y1, z1, material, rotation=None):
        cube = {"from": [x0, y0, z0], "to": [x1, y1, z1], "faces": {
            face: {"texture": "#" + material, "uv": [0, 0, 16, 16]} for face in FACES}}
        if rotation:
            cube["rotation"] = rotation
        elements.append(cube)

    for x, y in ((4.65, 7.2), (11.35, 7.55)):
        # Each band has a dark sleeve with narrower raised rims outside the finger hole.
        for z0, z1, edge, material in ((5.42, 8.52, 0.0, "band"),
                                       (5.05, 5.46, .13, "edge"),
                                       (8.48, 8.98, .13, "edge")):
            part(x-1.39, y+1.94, z0, x+1.39, y+2.67+edge, z1, material)
            part(x-1.39, y-2.67-edge, z0, x+1.39, y-1.94, z1, material)
            part(x-2.94-edge, y-1.18, z0, x-2.16, y+1.18, z1, material)
            part(x+2.16, y-1.18, z0, x+2.94+edge, y+1.18, z1, material)
            for dx, dy, angle in ((-1.96, 1.91, -45), (1.96, 1.91, 45),
                                   (-1.96, -1.91, 45), (1.96, -1.91, -45)):
                c, h = x + dx, y + dy
                part(c-.5-edge, h-1.0, z0, c+.48+edge, h+1.0, z1, material,
                     {"origin": [c, h, 7], "axis": "z", "angle": angle})

    # The raised front plate connects both bands and holds an inset amethyst.
    part(2.35, 9.14, 7.72, 13.65, 10.21, 9.87, "band")
    part(2.95, 9.63, 9.35, 13.05, 10.73, 10.96, "engraved")
    part(3.4, 9.9, 10.06, 12.6, 10.31, 11.2, "edge")
    for x0, x1 in ((4.05, 4.65), (11.35, 11.95)):
        part(x0, 10.03, 10.85, x1, 10.59, 11.37, "edge")
    part(6.65, 10.14, 10.26, 9.35, 11.36, 11.37, "band")
    part(7.19, 10.33, 11.03, 8.81, 11.51, 11.91, "stone")
    part(7.43, 10.5, 11.78, 8.57, 11.25, 12.18, "stone")

    texture = "mysticarts:item/sling_ring"
    write_model("sling_ring_held", {
        "gui_light": "side", "elements": elements, "display": {"fixed": {"scale": [.93] * 3}},
        "textures": {"particle": texture + "_band",
                     **{key: f"{texture}_{key}" for key in ("band", "engraved", "stone", "edge")}},
    })
    hidden = {"textures": {"particle": texture + "_band"}, "elements": []}
    hands = {view: hidden for view in ("firstperson_righthand", "firstperson_lefthand",
                                      "thirdperson_righthand", "thirdperson_lefthand")}
    write_model("sling_ring", {
        "loader": "forge:separate_transforms", "textures": {"particle": texture + "_band"},
        "base": {"parent": "minecraft:item/generated", "textures": {"layer0": texture}},
        "perspectives": {**hands, "fixed": {"parent": "mysticarts:item/sling_ring_held"}},
    })


def generate_sling_ring():
    sling_ring_icon()
    materials()
    models()


if __name__ == "__main__":
    generate_sling_ring()
