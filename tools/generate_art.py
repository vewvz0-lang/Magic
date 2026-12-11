"""Minecraft pixels and original spell glyphs. All source shapes live in this script."""
import math
import random
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter
from generate_ability_icons import generate_ability_icons, icon
from generate_cloak import cloak_icon, cloak_skin, cloak_underlay
from generate_data import SPELLS, STAT, ITEMS, BLOCKS
from generate_ring import generate_sling_ring

OUT = Path(__file__).resolve().parents[1] / "src/main/resources/assets/mysticarts/textures"
GOLD = ("#292B32", "#8E5034", "#E08A3C", "#FFC87D", "#FFE4AC", "#FFFAE4")
DARK = ("#1B1425", "#442A5C", "#855396", "#D45C92", "#F98BC3", "#FFDFE7")
G = GOLD
D = DARK

def save(img, path):
    path = OUT / path
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path, optimize=True)

def blank(size):
    return Image.new("RGBA", (size, size))

def points(cx, cy, r, n, start=-math.pi/2):
    return [(round(cx+r*math.cos(start+j*math.tau/n)),round(cy+r*math.sin(start+j*math.tau/n))) for j in range(n)]

def outline(draw, pts, color, width=1):
    draw.line(pts+[pts[0]], fill=color, width=width)

def diamond(draw, x, y, r, color):
    draw.polygon([(x,y-r),(x+r,y),(x,y+r),(x-r,y)], fill=color)

def flare(draw, x, y, r, color):
    diamond(draw,x,y,max(1,r-1),color)
    draw.line((x-r,y,x+r,y),fill=color)
    draw.line((x,y-r,x,y+r),fill=color)

def arcane_ring(draw, x, y, size, p, start=0):
    pts=points(x,y,size,12,start)
    outline(draw,pts,p[3])
    outline(draw,points(x,y,size-3,12,start),p[1])
    for n,(a,b) in enumerate(pts):
        if n%3==0: diamond(draw,a,b,1,p[5])

def book_icon(d, dark):
    # Board, stitched spine and a bright stack of paper are visible at inventory scale.
    ink = "#201620" if dark else "#35252A"
    pages = "#AB916A" if dark else "#F5DCAE"
    d.polygon([(2,5),(11,2),(14,4),(14,11),(12,13),(5,15),(2,13)],fill=ink)
    d.polygon([(3,10),(12,7),(13,9),(13,11),(11,12),(5,14),(3,12)],fill=pages)
    d.line([(4,12),(6,12),(10,10),(13,9)],fill="#635047" if dark else "#A16F52")
    d.line([(5,13),(8,12),(10,11),(12,10)],fill="#DAC093" if dark else "#FFF2CF")
    d.polygon([(3,5),(11,2),(14,4),(13,7),(13,9),(5,12),(3,10)],fill="#493238" if dark else "#C9904D",outline=ink)
    d.line([(3,6),(5,7),(5,11)],fill="#795449" if dark else "#F2BD71")
    d.line([(2,7),(2,11),(4,12)],fill="#39282D" if dark else "#925540")
    if dark:
        # Chipped top corner and a split at the fore-edge.
        d.line([(10,2),(11,3),(12,3)],fill="#93695B")
        d.line([(13,5),(12,6),(12,7),(13,7)],fill="#281D28")
        d.line([(6,9),(7,8),(8,9)],fill="#755154")
        outline(d,[(7,7),(9,5),(12,5),(10,8),(8,9)],"#BF685B")
        d.point((9,7),fill="#F8A07C")
        d.line([(3,7),(4,7)],fill="#A78A6A")
    else:
        d.line([(6,6),(10,4),(12,4)],fill="#FFE0A1")
        d.line([(6,10),(8,10),(12,8)],fill="#6D4637")
        diamond(d,9,7,2,"#69473E");diamond(d,9,7,1,"#FFAB53")
        d.point((9,6),fill="#FFFFDF");d.point((12,8),fill="#FFE5A8")
        d.point((4,6),fill="#FFE5A8");d.point((12,4),fill="#FFE5A8")

def inventory_items():
    for index,key in enumerate(ITEMS):
        if key == "sling_ring":
            generate_sling_ring()
            continue
        im=blank(16)
        d=ImageDraw.Draw(im)
        if key.startswith("rune_"):
            p = (G,("#31465B","#466882","#68AAB2","#B3E7D7","#D9FFEB","#FFF9DD"),
                 ("#49283F","#932D4B","#CC385F","#FA7770","#FFC49B","#FFF1A5"),D)[index]
            stone=[(7,1),(11,3),(14,7),(12,11),(8,14),(4,12),(1,8),(3,4)]
            d.polygon(stone,fill="#181823",outline="#382A3C")
            d.polygon([(7,2),(10,4),(12,7),(10,10),(8,12),(4,10),(3,7),(5,4)],
                      fill=p[0],outline=p[1])
            d.line([(2,7),(4,4),(7,2),(10,4),(11,5)],fill=p[2])
            d.line([(13,7),(11,11),(8,13),(5,12)],fill="#503B49")
            if index==0:
                d.line([(4,8),(7,5),(8,9),(10,5),(12,8),(8,12),(4,8)],fill=p[3])
                d.point((8,9),fill=p[5])
            elif index==1:
                outline(d,[(4,8),(7,5),(10,5),(12,8),(9,11),(6,11)],p[4]);diamond(d,8,8,1,p[5])
            elif index==2:
                d.line([(5,11),(11,5),(12,8),(8,11),(5,8),(8,5),(11,8)],fill=p[3])
                d.point((8,8),fill=p[5])
            else:
                d.line([(4,7),(6,6),(7,9),(10,5),(11,9),(9,12),(7,10),(6,12)],fill=p[4])
                d.point((10,7),fill=p[5])
        elif key in ("book_vishanti","darkhold"):
            book_icon(d, key=="darkhold")
        elif key == "levitation_cloak":
            im = cloak_icon()
        elif key == "renunciation_seal":
            d.polygon([(2,5),(10,2),(13,4),(13,11),(5,14),(2,12)], fill="#b69671", outline="#523d33")
            d.line([(3,6),(10,3),(12,4),(12,6)], fill="#e4cc9b")
            d.polygon([(5,8),(8,6),(11,7),(11,10),(8,12),(5,11)], fill="#76576d", outline="#504052")
            d.line([(6,9),(8,7),(10,8)], fill="#bc94ae")
            d.point((8,9), fill="#dcb7c4")
        elif key == "eye_of_agamotto":
            d.line([(3,1),(4,4),(6,6),(8,7),(10,6),(12,4),(13,1)],fill="#906038",width=2)
            d.line([(3,1),(5,4),(8,6),(11,4),(13,1)],fill="#E6B676")
            d.polygon([(2,10),(5,7),(11,7),(14,10),(11,13),(8,14),(5,13)],fill="#7E5136",outline="#48312D")
            d.polygon([(3,10),(6,8),(10,8),(13,10),(10,12),(6,12)],fill="#E6AC5F")
            diamond(d,8,10,2,"#236351")
            d.point((8,9),fill="#BBFFC5")
            d.point((8,10),fill="#77DC93")
            d.point((6,8),fill="#FFF0AB")
        elif key in ("blank_scroll", "spell_scroll"):
            d.polygon([(3,3),(10,2),(13,3),(12,12),(9,14),(2,13),(3,10)],fill="#E7C58F",outline="#72523B")
            d.line([(4,4),(10,3),(12,4),(12,5)],fill="#FFF0C8")
            d.line([(2,12),(5,11),(10,12),(12,11)],fill="#AE8059")
            d.line([(4,6),(4,9)],fill="#DBA96E")
            if key == "spell_scroll":
                diamond(d,8,8,3,"#A35C36")
                d.line((7,8,9,8),fill="#FFD37D")
                d.point((8,7),fill="#FFF4B8")
        save(im,f"item/{key}.png")

def book_materials():
    for key in ("book_vishanti","darkhold"):
        dark=key=="darkhold"
        rng=random.Random(key)
        leather=("#2C2028","#3E292D","#4F3737","#68483D") if dark else ("#4B3635","#98663D","#B07B49","#CC965D")
        metal=("#634B44","#927055","#B08F68") if dark else ("#93603D","#E5A951","#FFE0A1")
        for name in ("cover","back","spine","leather","pages","fitting","gem"):
            im=Image.new("RGB",(32,32),leather[1]);d=ImageDraw.Draw(im)
            if name=="pages":
                paper=("#A58C66","#BEA77B","#DDC49A","#887153") if dark else ("#DEC79F","#F3DFB2","#FFF0CC","#B19A79")
                for y in range(32):
                    d.line((0,y,31,y),fill=paper[y%4])
                    if dark and y%3==0:
                        x=rng.randrange(3,26)
                        d.line((x,y,min(x+rng.randrange(3,12),31),y),fill="#73634E")
            elif name=="fitting":
                d.rectangle((0,0,31,31),fill=metal[0],outline=metal[2])
                d.rectangle((2,2,28,28),outline=metal[1],width=2)
                for x,y in ((6,6),(25,6),(6,25),(25,25)):
                    diamond(d,x,y,2,metal[2])
            elif name=="gem":
                d.rectangle((0,0,31,31),fill="#A6573A" if dark else "#C67836")
                diamond(d,15,15,12,"#F4915B")
                diamond(d,12,12,5,"#FFD58D")
            else:
                for x in range(32):
                    for y in range(32):
                        if rng.random()<(.32 if dark else .19):
                            d.point((x,y),fill=rng.choice(leather))
                d.line((0,2,31,2),fill=leather[3])
                d.line((0,29,31,29),fill=leather[0],width=2)
                if name in ("cover","back"):
                    d.rectangle((3,3,28,28),outline=metal[0])
                    if dark:
                        for scar in ([(3,7),(8,9),(8,13),(12,15)],[(27,18),(23,20),(25,23),(19,27)],
                                     [(21,2),(23,5),(21,7)],[(6,29),(9,25),(14,26)]):
                            d.line(scar,fill=leather[0])
                            d.line([(x+1,y) for x,y in scar],fill=leather[3])
                        d.line((0,24,8,24,11,26),fill="#403638",width=2)
                    else:
                        d.rectangle((5,5,26,26),outline=metal[1])
                        for x,y in ((6,6),(25,6),(6,25),(25,25)):diamond(d,x,y,2,metal[2])
                if name=="cover" and dark:
                    eye=[(6,15),(12,11),(19,10),(25,14),(20,18),(13,20)]
                    d.polygon(eye,fill="#642E3B",outline="#BD7371")
                    d.ellipse((12,12,19,18),fill="#E29077",outline="#803846")
                    d.line((16,13,15,17),fill=leather[0],width=2)
                    d.point((14,13),fill="#FFF0D3")
                elif name=="cover":
                    arcane_ring(d,16,16,8,G)
                    diamond(d,16,16,5,"#75454B")
                    diamond(d,16,16,3,"#D97142")
                    d.point((15,14),fill="#FFF4CD")
                if name=="spine":
                    for y in (5,8,22,25):
                        d.line((0,y,31,y),fill=metal[1],width=1)
                    for y in range(10,21,2):
                        d.line((10,y,12,y),fill=metal[2])
                        d.line((20,y,22,y),fill=metal[2])
            save(im,f"item/{key}_{name}.png")

def blocks():
    for kind in BLOCKS:
        dark=kind.startswith("dark")
        palette=D if dark else G
        pedestal="pedestal" in kind
        stone=("#211C2C","#2C2637","#3D3446","#554051") if dark else ("#53483C","#766654","#95826A","#B29D7F")
        for live in (False,True):
            name=kind+("_lit" if live else "")
            for face in ("side","top"):
                im=Image.new("RGB",(16,16),stone[1])
                d=ImageDraw.Draw(im)
                rng=random.Random(kind+face)
                for y in range(16):
                    for x in range(16):
                        if rng.random()<.40:
                            d.point((x,y),fill=rng.choice(stone))
                if face=="top":
                    d.rectangle((0,0,15,15),outline=stone[0])
                    d.line([(1,13),(1,1),(14,1)],fill=stone[3])
                    bevel=[(6,2),(9,2),(13,6),(13,9),(9,13),(6,13),(2,9),(2,6)]
                    d.polygon(bevel,fill="#342838" if dark else "#3D393A",outline=palette[3] if live else palette[1])
                    d.line([(4,7),(7,4),(11,6),(11,9),(8,11),(5,9),(4,7)],fill=palette[2] if live else stone[2])
                    diamond(d,8,8,2,palette[4] if live else stone[3])
                    if not pedestal:
                        for x,y in ((3,3),(12,3),(12,12),(3,12)):
                            d.point((x,y),fill=palette[4] if live else palette[2])
                else:
                    d.line((0,0,15,0),fill=stone[0])
                    d.line((0,1,15,1),fill=stone[3])
                    d.line((0,3,15,3),fill=palette[3] if live else palette[1])
                    d.rectangle((2,5,13,11),fill=stone[0],outline=stone[3])
                    for x in (4,8,11):
                        d.line((x,7,x,9),fill=palette[2] if live else stone[2])
                        d.point((x+1,7),fill=palette[4] if live else stone[3])
                    d.line((0,13,15,13),fill=stone[3])
                    d.line((0,14,15,14),fill=stone[0])
                    if dark:
                        d.line([(14,2),(14,5),(12,7)],fill=palette[1])
                save(im,f"block/{name}_{face}.png")

def runes():
    for key,palette in (("light",G),("dark",D)):
        im=blank(128)
        d=ImageDraw.Draw(im)
        arcane_ring(d,64,64,58,palette)
        for a in range(0,360,60):
            d.arc((17,17,111,111),a+7,a+53,fill=palette[3],width=2)
            px,py=points(64,64,45,1,math.radians(a))[0]
            diamond(d,px,py,3,palette[4])
        corners=points(64,64,39,6,math.pi/6)
        outline(d,corners,palette[4])
        for n,(px,py) in enumerate(corners):
            d.line((px,py,*corners[(n+2)%6]),fill=palette[2])
        d.ellipse((49,49,79,79),outline=palette[3])
        for i,(x,y) in enumerate(points(64,64,51,24)):
            angles=math.atan2(y-64,x-64)
            dx=math.sin(angles);dy=-math.cos(angles)
            d.line((x-3*dx,y-3*dy,x+3*dx,y+3*dy),fill=palette[2+i%3])
            if i%2==0:d.point((int(x+2*dy),int(y-2*dx)),fill=palette[5])
        diamond(d,64,64,4,palette[5])
        shine=im.filter(ImageFilter.GaussianBlur(2))
        save(Image.alpha_composite(shine,im),f"fx/{key}_seal.png")

def user_interface():
    generate_ability_icons((spell for spell in SPELLS if spell != "inscription"), STAT)
    for dark in (False,True):
        im=Image.new("RGBA",(16,16),"#241827" if dark else "#2B2028")
        d=ImageDraw.Draw(im)
        d.line([(0,6),(5,6),(7,8),(13,8)],fill="#351F36" if dark else "#3E2B2F")
        d.line([(11,0),(11,2),(14,5)],fill="#392539" if dark else "#493235")
        save(im,"gui/"+("dark_paper.png" if dark else "light_paper.png"))
    for effect, spell in (("dark_form", "dark_form"), ("astral_projection", "astral")):
        sprite = icon(spell, "strange")
        save(sprite.resize((18, 18), Image.Resampling.NEAREST), f"mob_effect/{effect}.png")
    save(icon("power", "strange_stat").resize((18, 18), Image.Resampling.NEAREST), "mob_effect/vishanti_strength.png")


def cloth_and_echoes():
    save(cloak_skin(),"entity/levitation_cloak.png")
    eyes=Image.new("RGBA",(16,16),"#FF8585")
    save(eyes,"entity/dark_eyes.png")
    armor=cloak_underlay()
    save(armor,"models/armor/levitation_cloak_layer_1.png")
    save(armor,"models/armor/levitation_cloak_layer_2.png")
    boxes=[(0,0,32,16),(16,16,40,32),(0,16,16,32),(40,16,56,32),(16,48,32,64),(32,48,48,64)]
    for role,pal in (("shade",D),("clone",("#302436","#5E3148","#9C4554","#D28265","#FFC284","#FFF2C4")),
                     ("astral_body",("#281E2C","#472C46","#7D405B","#B56A67","#FFBC77","#FFF1C6"))):
        im=Image.new("RGBA",(64,64))
        d=ImageDraw.Draw(im)
        for x0,y0,x1,y1 in boxes:
            d.rectangle((x0,y0,x1-1,y1-1),fill=pal[0])
            for y in range(y0,y1):
                if y%4 in (1,2):d.line((x0,y,x1-1,y),fill=pal[1])
            d.line((x0,y1-2,x1-1,y1-2),fill=pal[2])
        d.rectangle((9,9,14,14),fill="#221824")
        d.point((10,11),fill=pal[5]);d.point((13,11),fill=pal[4])
        d.line((9,8,14,8),fill=pal[2])
        d.line((20,21,24,25,27,21),fill=pal[4],width=1)
        diamond(d,24,26,2,pal[3])
        d.line((19,29,27,29),fill=pal[2])
        d.line((9,13,14,13),fill=pal[1])
        save(im,f"entity/{role}.png")

def particles():
    for key,palette in (("vishanti_spark",G),("darkhold_spark",D)):
        for frame in range(3):
            im=blank(16)
            d=ImageDraw.Draw(im)
            r=6-frame
            diamond(d,8,8,r,palette[2])
            diamond(d,8,8,r-2,palette[4])
            flare(d,8,8,max(1,3-frame),palette[5])
            if frame==0:
                d.point((3,5),fill=palette[3])
                d.point((12,11),fill=palette[3])
            save(im,f"particle/{key}_{frame}.png")


def pack_emblem():
    """Keep one mod-list emblem with an amber seal and a Latverian mask."""
    em = blank(128)
    d = ImageDraw.Draw(em)
    d.polygon(points(64,64,62,8,math.pi/8), fill="#171C1D", outline="#151613")
    d.polygon(points(64,64,57,8,math.pi/8), fill="#252A28")
    d.polygon(points(64,64,50,8,math.pi/8), fill="#171E1E", outline="#47443A")
    for radius, width, gold, green in ((59,3,"#C58754","#669C7D"), (54,1,"#694A3B","#3F6655")):
        ring = points(64,64,radius,8,math.pi/8)
        for start,end in zip(ring,ring[1:] + ring[:1]):
            d.line((start,end), fill=gold if start[0]+end[0]<128 else green, width=width)
    for y in range(32,100,4):
        span = min(43, 31+min(y-32,99-y))
        d.line((64-span,y,64+span,y), fill="#212B28")
    for x,color in ((25,"#E2AE78"),(103,"#A0D8B4")):
        diamond(d,x,39,2,color)
        diamond(d,x,89,2,color)
    for y in (24,104):
        diamond(d,64,y,5,"#536356")
        diamond(d,64,y,3,"#D7C08F")
    d.line((64,34,64,94), fill="#4A574B", width=1)
    d.line((65,36,65,91), fill="#16201D", width=1)
    em.alpha_composite(icon("sorcerer_supreme", "power").resize((48,48),Image.Resampling.NEAREST),(15,40))
    em.alpha_composite(icon("doctor_doom", "power").resize((48,48),Image.Resampling.NEAREST),(66,40))
    em.save(OUT.parents[2] / "pack.png", optimize=True)


if __name__ == "__main__":
    inventory_items()
    book_materials()
    particles()
    blocks()
    runes()
    user_interface()
    cloth_and_echoes()
    pack_emblem()
