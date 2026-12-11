"""Generate Doctor Doom's data and models for Mystic Arts."""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2] / "src/main/resources"
ASSETS = ROOT / "assets/doomarts"
DATA = ROOT / "data/doomarts"

# ID, names (English and Russian), and short in-game descriptions.
ARTS = (
    ("shot", "Green Bolt", "Зелёный выстрел", "Fire a bolt that strikes nearby enemies on impact. Requires a full Doom suit from FSang18's Heroes.", "Сгусток поражает цель и ближайших врагов. Нужен полный костюм Дума из FSang18’s Heroes."),
    ("laser", "Green Laser", "Зелёный лазер", "Hold the key to fire a long-range beam for up to 4–6 seconds before it recharges. Requires a full Doom suit from FSang18's Heroes.", "Удерживай клавишу для дальнего луча. Через 4–6 секунд начинается перезарядка. Нужен полный костюм Дума из FSang18’s Heroes."),
    ("flight", "Armored Flight", "Полёт в броне", "Double-tap jump in a complete Doom suit to take flight. Ranks increase speed.", "Дважды нажми прыжок в полном костюме Дума. Ранги увеличивают скорость."),
    ("overdrive", "Overdrive", "Сверхбыстрый полёт", "Hold Ctrl and scroll in armored flight to choose one of ten speeds. Ranks increase boost speed.", "Держи Ctrl и крути колёсико в полёте. Ранги усиливают ускорение на каждой из десяти ступеней."),
    ("projectile_guard", "Ballistic Shielding", "Защита от снарядов", "The full Doom suit reduces projectile damage by 42% from the start and up to 87% at rank five.", "Полный костюм Дума снижает урон от снарядов на 42% сразу и до 87% на пятом ранге."),
    ("blast_guard", "Blast Shielding", "Защита от взрывов", "The full Doom suit reduces explosion damage by 42% from the start and up to 87% at rank five.", "Полный костюм Дума снижает урон от взрывов на 42% сразу и до 87% на пятом ранге."),
    ("lava_guard", "Lava Shielding", "Защита от лавы", "The full Doom suit reduces lava damage by 42% from the start and up to 87% at rank five.", "Полный костюм Дума снижает урон от лавы на 42% сразу и до 87% на пятом ранге."),
    ("drown_guard", "Sealed Breathing", "Защита от утопления", "The full Doom suit reduces drowning damage by 42% from the start and up to 87% at rank five.", "Полный костюм Дума снижает урон от утопления на 42% сразу и до 87% на пятом ранге."),
    ("force", "Gravitic Command", "Притяжение и отталкивание", "Pull creatures and items. Cast while sneaking to repel them and hurt enemies.", "Притяни существ и предметы. С зажатым Shift волна отталкивает и ранит врагов."),
    ("telekinesis", "Telekinesis", "Телекинез", "Hold a target in front of you. Release to throw it and deal damage.", "Удерживай цель перед собой. Отпусти клавишу, чтобы бросить её и нанести урон."),
    ("rune_circle", "Latverian Aura", "Латверийская аура", "Emerald arcs mark a 48-block field that grounds, slows and weakens everyone except Doom for one minute.", "Изумрудные дуги отмечают зону радиусом 48 блоков. На минуту лишает остальных полёта, замедляет и ослабляет их."),
    ("curse", "Latverian Curse", "Проклятие", "Damage enemies and inflict Weakness, Slowness and Wither.", "Нанеси урон и наложи Слабость, Медлительность и Иссушение."),
    ("hellfire", "Latverian Discharge", "Латверийский разряд", "Strike enemies with emerald energy that keeps dealing damage underwater.", "Порази врагов изумрудным разрядом, который продолжает наносить урон под водой."),
    ("throne", "Throne Aura", "Тронная аура", "In a full Doom suit, most nearby mobs ignore you until you strike first. Ranks extend the reach.", "В полном костюме Дума большинство мобов рядом игнорируют тебя, пока ты не ударишь первым. Ранги увеличивают радиус."),
    ("blink", "Imperial Step", "Мгновенный телепорт", "Teleport near the block you are looking at, up to 96 blocks away with upgrades.", "Мгновенно переместись к блоку под прицелом. С повышением ранга дальность растёт до 96 блоков."),
    ("chains", "Shadow Chains", "Теневые цепи", "Bind a target to prevent jumping and teleportation. Higher ranks bind nearby enemies as well.", "Свяжи цель и заблокируй прыжки и телепорт. Высокие ранги сковывают соседних врагов."),
    ("stat_health", "Vitality", "Здоровье", "Gain nine hearts per rank, up to 90 total before gear and books.", "Добавь девять сердец за ранг. Максимум — 90 сердец без снаряжения и книг."),
    ("stat_energy", "Mystic Energy", "Мистическая энергия", "Increase maximum mystic energy by 90 per rank.", "Увеличь запас мистической энергии на 90 за ранг."),
    ("stat_power", "Sorcery Power", "Сила магии", "Increase spell strength by 12.5% of its base per rank.", "Увеличь силу магии на 12,5% от базовой за ранг."),
    ("stat_radius", "Mystic Reach", "Радиус магии", "Each rank adds 13% to base reach for affected spells.", "Каждый ранг добавляет 13% к базовой дальности подходящих заклинаний."),
    ("stat_flight", "Flight Speed", "Скорость полёта", "Increase baseline flight speed in the suit.", "Увеличь базовую скорость полёта в броне."),
)

ITEMS = {
    "latverian_ingot": ("Latverian Ingot", "Латверийский слиток"),
    "latverian_rune": ("Latverian Rune", "Руна Латверии"),
    "iron_mask": ("Iron Mask", "Железная маска"),
    "latverian_template": ("Latverian Smithing Die", "Кузнечная матрица Латверии"),
    "latverian_plate": ("Triple Latverian Plate", "Тройная латверийская плита"),
    "vishanti_binding": ("Gilded Binding", "Золочёный переплёт"),
    "vishanti": ("Book of the Vishanti", "Книга Вишанти"),
    "darkhold": ("Darkhold", "Даркхолд"),
}
BLOCKS = {
    "latverian_ore": ("Latverian Ore", "Латверийская руда"),
    "latverian_block": ("Block of Latverian Metal", "Блок латверийского металла"),
    "altar": ("Altar of Latveria", "Алтарь Латверии"),
    "pedestal": ("Latverian Pedestal", "Пьедестал Латверии"),
}
ACTIVE = {"shot", "laser", "force", "telekinesis", "rune_circle", "curse", "hellfire", "blink", "chains"}
HELD = {"laser", "telekinesis"}


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def trans(key, *args):
    return dict(translate=key, **({"with": list(args)} if args else {}))


def ing(identifier):
    return {"item": identifier if ":" in identifier else "doomarts:" + identifier}


def recipe(name, rows, key, count=1):
    write(DATA / f"recipes/{name}.json", {"type": "minecraft:crafting_shaped", "pattern": rows,
                                          "key": {character: ing(item) for character, item in key.items()},
                                          "result": {**ing(name), "count": count}})


def shapeless(name, ingredients, count=1, filename=None):
    write(DATA / f"recipes/{filename or name}.json", {"type": "minecraft:crafting_shapeless",
          "ingredients": list(map(ing, ingredients)), "result": {**ing(name), "count": count}})


def power():
    result = {"name": trans("power.doomarts.doom"),
              "icon": {"type": "palladium:texture", "texture": "doomarts:textures/gui/power/doctor_doom.png"},
              "gui_display_type": "tree", "persistent_data": True,
              "background": "doomarts:textures/gui/tree.png", "primary_color": "#3DDC84",
              "secondary_color": "#145A2E", "abilities": {}}
    ability_index = 0
    for row, (key, _, _, _, _) in enumerate(ARTS):
        ability = "ability.doomarts." + key
        slot = ability_index
        if key in ACTIVE:
            ability_index += 1
        for rank in range(1, 6):
            first = rank == 1 and key in ACTIVE
            enabling = [{"type": "palladium:held" if key in HELD else "palladium:action",
                         "cooldown": 0}] if first else []
            result["abilities"][key if rank == 1 else f"{key}_rank_{rank}"] = {
                "type": "doomarts:cast" if first else "palladium:dummy",
                "title": trans(ability) if rank == 1 else trans("gui.doomarts.rank", trans(ability), rank),
                "description": trans(ability + ".desc"),
                "icon": {"type": "palladium:texture", "texture": f"doomarts:textures/gui/art/{key}.png"},
                "list_index": slot if first else -1,
                "bar_color": "green", "hidden_in_bar": not first,
                "gui_position": [round((rank - 1) * .98, 2), round(row * 1.12, 2)],
                "conditions": {"unlocking": [{"type": "doomarts:rank", "art": key, "rank": rank}],
                               "enabling": enabling}}
    write(DATA / "palladium/powers/doctor_doom.json", result)


def book_model(key):
    images = {"cover": f"doomarts:item/{key}", "pages": "doomarts:item/book_pages",
              "spine": f"doomarts:item/{key}_spine", "particle": f"doomarts:item/{key}"}
    def element(start, end, textures):
        return {"from": start, "to": end,
                "faces": {side: {"uv": [0, 0, 16, 16], "texture": texture} for side, texture in textures.items()}}
    def box(start, end, tex):
        return element(start, end, {side: tex for side in ("north", "south", "east", "west", "up", "down")})
    geometry = [
        box([2.4, 1.7, 6.0], [13.7, 14.4, 6.8], "#cover"),
        box([3.0, 2.15, 6.8], [13.05, 13.9, 8.7], "#pages"),
        box([2.45, 1.65, 8.7], [13.6, 14.35, 9.5], "#cover"),
        box([2.15, 1.6, 6.1], [3.5, 14.5, 9.45], "#spine"),
    ]
    if key == "darkhold":
        geometry += [box([12.72, 12.45, 8.65], [13.9, 14.2, 9.05], "#spine"),
                     box([12.8, 1.95, 6.35], [14.0, 3.5, 7.05], "#spine")]
    display = {
        "gui": {"rotation": [22, -29, 9], "translation": [0, 0, 0], "scale": [1.14, 1.14, 1.14]},
        "firstperson_righthand": {"rotation": [1, -25, 4], "translation": [-1.3, 2.6, 1], "scale": [.80, .80, .80]},
        "firstperson_lefthand": {"rotation": [1, 27, -4], "translation": [1.3, 2.6, 1], "scale": [.80, .80, .80]},
        "thirdperson_righthand": {"rotation": [12, -23, 0], "translation": [0, 1.8, 1], "scale": [.67, .67, .67]},
        "thirdperson_lefthand": {"rotation": [12, 23, 0], "translation": [0, 1.8, 1], "scale": [.67, .67, .67]},
        "ground": {"rotation": [90, 0, 0], "translation": [0, 2, 0], "scale": [.54, .54, .54]},
        "fixed": {"scale": [.85, .85, .85]},
    }
    return {"parent": "minecraft:block/block", "ambientocclusion": False,
            "textures": images, "elements": geometry, "display": display}


def models():
    for name in ITEMS:
        model = book_model(name) if name in {"vishanti", "darkhold", "vishanti_binding"} else {
            "parent": "minecraft:item/generated", "textures": {"layer0": "doomarts:item/" + name}}
        write(ASSETS / f"models/item/{name}.json", model)
    for name in ("latverian_ore", "latverian_block"):
        model = {"parent": "minecraft:block/cube_all", "textures": {"all": "doomarts:block/" + name}}
        write(ASSETS / f"models/block/{name}.json", model)
        write(ASSETS / f"blockstates/{name}.json", {"variants": {"": {"model": "doomarts:block/" + name}}})
    for name, tiers in {
        "altar": [(0, 0, 0, 16, 3, 16), (2, 3, 2, 14, 10, 14), (0, 10, 0, 16, 14, 16)],
        "pedestal": [(2, 0, 2, 14, 3, 14), (5, 3, 5, 11, 10, 11), (3, 10, 3, 13, 12, 13)]
    }.items():
        variants = {}
        for lit in (False, True):
            variant = name + ("_socketed" if lit else "")
            variants[f"socketed={str(lit).lower()}"] = {"model": "doomarts:block/" + variant}
            side = "doomarts:block/altar_side"
            textures = {"side": side, "top": "doomarts:block/" + ("altar_lit" if lit else "altar_top"),
                        "particle": side}
            elements = []
            for x, y, z, xx, yy, zz in tiers:
                elements.append({"from": [x, y, z], "to": [xx, yy, zz],
                                 "faces": {side: {"uv": [0, 0, 16, 16],
                                                  "texture": "#top" if side == "up" else "#side"}
                                           for side in ("north", "south", "east", "west", "up", "down")}})
            write(ASSETS / f"models/block/{variant}.json",
                  {"parent": "minecraft:block/block", "textures": textures, "elements": elements})
        write(ASSETS / f"blockstates/{name}.json", {"variants": variants})
    for name in BLOCKS:
        write(ASSETS / f"models/item/{name}.json", {"parent": "doomarts:block/" + name})


def recipes():
    recipe("latverian_rune", ["LIG", "IEI", "GIL"],
           {"L": "latverian_ingot", "I": "minecraft:iron_ingot", "E": "minecraft:emerald",
            "G": "minecraft:glowstone_dust"}, 2)
    recipe("altar", ["LEL", "OEO", "IOI"],
           {"L": "latverian_ingot", "I": "minecraft:iron_ingot", "E": "minecraft:emerald",
            "O": "minecraft:obsidian"})
    recipe("pedestal", [" E ", "LOL", "IOI"],
           {"L": "latverian_ingot", "I": "minecraft:iron_ingot", "E": "minecraft:emerald",
            "O": "minecraft:obsidian"}, 2)
    recipe("iron_mask", ["III", "L L", " I "], {"I": "minecraft:iron_ingot", "L": "latverian_ingot"})
    recipe("latverian_block", ["III", "III", "III"], {"I": "latverian_ingot"})
    shapeless("latverian_ingot", ["latverian_block"], 9, "unpack_latverian")
    shapeless("latverian_ingot", ["latverian_template"], filename="reclaim_latverian_template")
    shapeless("latverian_ingot", ["latverian_plate"], 3, "reclaim_latverian_plate")
    shapeless("minecraft:gold_ingot", ["vishanti_binding"], 4, "reclaim_vishanti_binding")


def recipe_unlocks():
    keys = {
        "latverian_rune": "latverian_ingot", "altar": "latverian_ingot",
        "pedestal": "latverian_ingot", "iron_mask": "latverian_ingot",
        "latverian_block": "latverian_ingot", "unpack_latverian": "latverian_block",
        "reclaim_latverian_template": "latverian_template", "reclaim_latverian_plate": "latverian_plate",
        "reclaim_vishanti_binding": "vishanti_binding",
    }
    for recipe_id, item in keys.items():
        recipe = "doomarts:" + recipe_id
        criterion = {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": [ing(item)["item"]]}]}}
        write(DATA / f"advancements/recipes/{recipe_id}.json", {
            "parent": "minecraft:recipes/root",
            "criteria": {"has_material": criterion,
                         "has_recipe": {"trigger": "minecraft:recipe_unlocked", "conditions": {"recipe": recipe}}},
            "requirements": [["has_material", "has_recipe"]],
            "rewards": {"recipes": [recipe]}})

def loot_and_worldgen():
    block_dir = DATA / "loot_tables/blocks"
    for block in tuple(BLOCKS)[1:]:
        write(block_dir / f"{block}.json", {"type": "minecraft:block", "pools": [
            {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "doomarts:" + block}],
             "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    silk_touch = {"condition": "minecraft:match_tool",
                 "predicate": {"enchantments": [{"enchantment": "minecraft:silk_touch", "levels": {"min": 1}}]}}
    write(block_dir / "latverian_ore.json", {"type": "minecraft:block", "pools": [
        {"rolls": 1, "entries": [{"type": "minecraft:alternatives", "children": [
            {"type": "minecraft:item", "name": "doomarts:latverian_ore", "conditions": [silk_touch]},
            {"type": "minecraft:item", "name": "doomarts:latverian_ingot", "functions": [
                {"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"},
                {"function": "minecraft:explosion_decay"}]}]}]}]})
    tags = ROOT / "data/minecraft/tags/blocks"
    write(DATA / "tags/blocks/latverian_pickaxe.json", {
        "replace": False, "values": ["doomarts:" + name for name in BLOCKS],
    })
    write(tags / "needs_diamond_tool.json", {"replace": False, "values": ["doomarts:latverian_ore", "doomarts:latverian_block"]})
    bastions = ("bastion_bridge", "bastion_hoglin_stable", "bastion_other", "bastion_treasure", "nether_bridge")
    entries = {
        "latverian_ingot": ("doomarts:latverian_ingot", bastions, .20, 1, 2),
        "latverian_rune": ("doomarts:latverian_rune",
                           bastions + ("stronghold_corridor", "stronghold_crossing", "jungle_temple"), .22, 1, 2),
    }
    for name, (item, tables, chance, low, high) in entries.items():
        write(DATA / f"loot_modifiers/{name}.json", {"type": "doomarts:chest_loot",
              "conditions": [{"condition": "minecraft:any_of", "terms": [
                  {"condition": "forge:loot_table_id", "loot_table_id": f"minecraft:chests/{table}"}
                  for table in tables]}, {"condition": "minecraft:random_chance", "chance": chance}],
              "item": item, "min": low, "max": high})
    write(ROOT / "data/forge/loot_modifiers/global_loot_modifiers.json",
          {"replace": False, "entries": ["doomarts:" + name for name in entries]})
    write(DATA / "worldgen/configured_feature/latverian_ore.json", {"type": "doomarts:latverian_vein", "config": {}})
    write(DATA / "worldgen/placed_feature/latverian_ore.json",
          {"feature": "doomarts:latverian_ore", "placement": [{"type": "minecraft:biome"}]})
    write(DATA / "forge/biome_modifier/latverian_ore.json", {"type": "forge:add_features",
          "biomes": "#minecraft:is_nether", "features": "doomarts:latverian_ore", "step": "underground_ores"})


def language():
    translation = {
        "power.doomarts.doom": ("Doctor Doom", "Доктор Дум"),
        "itemGroup.doomarts.doom": ("Mystic Arts · Latveria", "Mystic Arts · Латверия"),
        "entity.doomarts.green_bolt": ("Green Bolt", "Зелёный сгусток"),
        "effect.doomarts.hellfire": ("Latverian Discharge", "Латверийский разряд"),
        "key.categories.doomarts": ("Mystic Arts · Doctor Doom", "Mystic Arts · Доктор Дум"),
        "key.doomarts.wheel": ("Latverian Spell Wheel", "Колесо способностей Дума"),
        "gui.doomarts.rank": ("%s · Rank %s", "%s · ранг %s"),
        "gui.doomarts.mana": ("MANA", "МАНА"),
        "gui.doomarts.speed": ("Overdrive %s / 10", "Сверхполёт %s / 10"),
        "gui.doomarts.locked": ("Learn this in Palladium's Powers tab", "Изучи во вкладке сил Palladium"),
        "gui.doomarts.cooldown": ("Cooldown: %s s", "Перезарядка: %s с"),
        "gui.doomarts.release": ("Release %s to cast", "Отпусти %s, чтобы применить"),
        "gui.doomarts.held": ("Select again to release", "Выбери ещё раз, чтобы отпустить"),
        "message.doomarts.ritual_known": ("The Latverian seal already knows you.", "Печать Латверии уже признала тебя."),
        "message.doomarts.ritual_layout": ("Place four Latverian Runes on pedestals two blocks away in each cardinal direction.",
                                            "Поставь четыре руны на пьедесталы в двух блоках от алтаря по сторонам света."),
        "message.doomarts.ritual_success": ("Latveria bends to your will. Open Palladium's Powers tab from your inventory.",
                                             "Латверия признаёт твою власть. Открой вкладку сил Palladium в инвентаре."),
        "message.doomarts.other_magic": ("You have already bound yourself to Doctor Strange.",
                                        "Ты уже посвятил себя магии Доктора Стрэнджа."),
        "message.doomarts.power_missing": ("Palladium has not loaded Doctor Doom's power.", "Palladium ещё не загрузил силу Доктора Дума."),
        "message.doomarts.not_learned": ("Learn this ability in Palladium's Powers tab in your inventory.",
                                          "Изучи эту способность во вкладке сил Palladium в инвентаре."),
        "message.doomarts.full_set": ("Equip a full Doom suit from FSang18's Heroes.", "Надень полный костюм Дума из FSang18’s Heroes."),
        "message.doomarts.low_energy": ("Not enough mystic energy.", "Не хватает мистической энергии."),
        "message.doomarts.target": ("Aim at a creature within reach.", "Прицелься в существо в пределах дальности."),
        "message.doomarts.no_place": ("There is no safe place at that target.", "У цели нет безопасного места для перемещения."),
        "message.doomarts.bound": ("The shadow chains anchor you here.", "Теневые цепи удерживают тебя на месте."),
    }
    translation.update({"item.doomarts." + key: value for key, value in ITEMS.items()})
    translation.update({"block.doomarts." + key: value for key, value in BLOCKS.items()})
    for key, en, ru, en_desc, ru_desc in ARTS:
        translation["ability.doomarts." + key] = (en, ru)
        translation["ability.doomarts." + key + ".desc"] = (en_desc, ru_desc)
    for index, locale in enumerate(("en_us", "ru_ru")):
        write(ASSETS / f"lang/{locale}.json", {key: pair[index] for key, pair in translation.items()})


def sounds():
    def alias(event, pitch=1, volume=1):
        return {"type": "event", "name": event, "pitch": pitch, "volume": volume}
    entries = {
        "servo": [alias("minecraft:item.armor.equip_netherite", .74)],
        "green_shot": [alias("palladium:entity.ability.heat_vision", 1.26, .65)],
        "green_laser": [alias("palladium:entity.ability.heat_vision", .86, .66)],
        "rune_chime": [alias("minecraft:block.amethyst_block.chime", .67)],
        "magic_hum": [alias("palladium:entity.generic.multiverse_search", .72, .72)],
        "dark_echo": [alias("minecraft:entity.evoker.prepare_summon", .71, .74)],
        "reverb": [{"name": "doomarts:dark_reverb", "volume": .46}],
    }
    write(ASSETS / "sounds.json", {key: {"sounds": value} for key, value in entries.items()})
    write(ASSETS / "particles/latverian_ember.json",
          {"textures": [f"doomarts:latverian_spark_{n}" for n in range(3)]})
    write(ASSETS / "particles/latverian_shard.json",
          {"textures": [f"doomarts:latverian_shard_{n}" for n in range(3)]})


if __name__ == "__main__":
    for generate in (power, models, recipes, recipe_unlocks, loot_and_worldgen, language, sounds):
        generate()
