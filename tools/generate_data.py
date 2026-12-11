"""Write Minecraft 1.20.1 data and bilingual names for the Strange hero."""
import json
import re
from pathlib import Path

PROJECT = Path(__file__).resolve().parents[1]
OUT = PROJECT / "src/main/resources"
NS = "mysticarts"

SPELLS = {
 "shield": ("Mandala of Seraphim", "Мандала Серафима", "Toggle a ward that stops mobs, players, incoming attacks and projectiles in front of you. It blocks the Warden's sonic boom. The ward can break under fire. Costs no mana and has a one-second cooldown. Higher ranks widen the ward.", "Переключает щит, который останавливает мобов, игроков, удары и снаряды спереди и гасит звуковой удар Вардена. Щит ломается от накопленного урона. Ману не тратит. Перезарядка — 1 секунда. Ранги расширяют щит."),
 "portals": ("Sling Ring Portals", "Порталы слинг-ринга", "Equip the Sling Ring in Curios. Aim at a wall, floor or ceiling to place each end. Hold Sneak to open a portal directly in front of you. Left-click a portal to close the pair.", "Надень слинг-ринг в Curios. Наведи прицел на стену, пол или потолок для установки точки. С зажатым Shift портал открывается прямо перед тобой. ЛКМ по порталу закрывает пару."),
 "bands": ("Crimson Bands of Cyttorak", "Багровые ленты Цитторака", "Damage and pin enemies for 9–15 seconds. Higher ranks extend the bind and catch nearby mobs.", "Ранит и обездвиживает врагов на 9–15 секунд. Высокие ранги продлевают захват и цепляют соседних мобов."),
 "whip": ("Eldritch Whip", "Эльдрический хлыст", "Pull an enemy toward you. Higher ranks also pull nearby enemies. Crouch to pull yourself to the aimed surface.", "Притягивает врага. На высоких рангах цепляет соседних врагов. Присядь, чтобы подтянуть себя к поверхности."),
 "sparks": ("Mystic Sparks", "Мистические искры", "A close-range fan of orange arcs hits and briefly ignites mobs.", "Веер оранжевых дуг бьёт вблизи и ненадолго поджигает мобов."),
 "push": ("Force Wave", "Волна силы", "Send an expanding wave that strikes each enemy once. Power and rank increase the impulse.", "Выпускает расширяющуюся волну и бьёт каждого врага один раз. Сила и ранг увеличивают импульс."),
 "levitation": ("Levitation", "Левитация", "Launch upward. Wear the Cloak to fly without spending mana. Cast again to land.", "Подбрасывает вверх. С плащом включает полёт без расхода маны. Повторное применение завершает полёт."),
 "mirror": ("Mirror Dimension", "Зеркальное измерение", "Distort nearby space and break enemy targeting for 16–25 seconds.", "Искажает пространство вокруг тебя и сбивает прицел мобов на 16–25 секунд."),
 "astral": ("Astral Projection", "Астральная проекция", "Scout as an invisible spirit for 26–37 seconds. Your body keeps your skin. Damage to it ends the projection.", "Разведывай невидимым духом 26–37 секунд. Тело сохраняет твой скин. Удар по телу прерывает проекцию."),
 "eye": ("Eye of Agamotto", "Глаз Агамотто", "Return to your position ten seconds ago and recover health lost since then. Ranks increase recall range.", "Возвращает туда, где ты был десять секунд назад, и восстанавливает потерянное за это время здоровье. Ранги увеличивают дальность отката."),
 "loop": ("Time Loop", "Петля времени", "Mobs in the zone replay a short sequence of movement and attacks for 14–20 seconds.", "Мобы в зоне повторяют короткий отрезок движения и атак в течение 14–20 секунд."),
 "time_stop": ("Time Stop", "Остановка времени", "Freeze time within 100 blocks of you for 10 seconds. The field follows you. Cooldown lasts 60 seconds. Higher ranks reduce the mana cost.", "Останавливает время в радиусе 100 блоков на 10 секунд. Сфера следует за тобой. Перезарядка длится 60 секунд. Повышение ранга снижает расход маны."),
 "oblivion": ("Spell of Forgetting", "Заклинание забвения", "Erase nearby mobs' aggression toward you and briefly prevent reacquisition.", "Стирает агрессию ближайших мобов к тебе и ненадолго мешает им выбрать тебя целью."),
 "clones": ("Supreme's Doubles", "Клоны Верховного", "Summon up to two doubles to distract attackers. Rank two opens the second double.", "Призывает до двух двойников, отвлекающих врагов. Второй двойник открывается на втором уровне."),
 "healing": ("Healing Circle", "Целебный круг", "Create a circle that periodically heals you, teammates and tamed animals inside.", "Создаёт круг, который периодически лечит тебя, игроков твоей команды и приручённых животных внутри."),
 "dark_beam": ("Dark Beam", "Тёмный луч", "Fire a crimson beam along your line of sight. Higher ranks pierce additional enemies.", "Выпускает багровый луч на линии взгляда. На высоких рангах пробивает несколько врагов."),
 "shades": ("Call of Shadows", "Призыв теней", "Summon three temporary shades in your likeness that pursue and strike monsters.", "Призывает трёх теней с твоим скином. Они преследуют и атакуют монстров."),
 "soul_steal": ("Soul Theft", "Похищение души", "Damage an aimed monster and restore your own health.", "Ранит выбранного монстра и восстанавливает твоё здоровье."),
 "dreamwalk": ("Dreamwalk", "Сновидение", "Step behind the aimed player or to the aimed point in the same dimension.", "Переносит к выбранной точке или за спину игрока в том же измерении."),
 "dark_form": ("Dark Form", "Тёмная форма", "Glowing red eyes and a temporary bonus to melee damage and spell potency.", "Красные светящиеся глаза и временная прибавка к урону ближнего боя и силе заклинаний."),
 "inscription": ("Vishanti's Enchantments", "Чары Вишанти", "Open a wheel of ten enchantments for the item in your main hand. Spend 45 mana to add a level to a compatible enchantment. The spell rank and vanilla limit cap the level.", "Открывает колесо из десяти зачарований для предмета в основной руке. Совместимые чары повышаются на один уровень за 45 маны. Предел зависит от ранга способности и ванильного максимума."),
}
STAT = {
 "health": ("Vitality", "Здоровье", "+6 hearts per rank, up to 60 total before gear and books.", "+6 сердец за ранг, всего до 60 без снаряжения и книг."),
 "energy": ("Mana Reserve", "Запас маны", "+60 maximum mana per rank.", "+60 к максимуму маны за ранг."),
 "regen": ("Recovery", "Восстановление", "+4.2 mana per second for each rank.", "+4,2 маны в секунду за ранг."),
 "power": ("Spell Power", "Сила заклинаний", "+14% base spell potency per rank.", "+14% к базовой силе заклинаний за ранг."),
 "range": ("Spell Reach", "Дальность", "+12% base reach per rank.", "+12% к базовой дальности за ранг."),
 "flight": ("Cloak Flight", "Полёт с плащом", "Each rank adds 5 seconds of cloak flight, increases flight speed and extends slow falling after a short lift.", "Каждый ранг добавляет 5 секунд полёта с плащом, повышает скорость и продлевает плавное снижение после короткого взлёта."),
}
ITEMS = {
 "rune_vishanti": ("Vishanti Rune", "Руна Вишанти"),
 "rune_agamotto": ("Agamotto Rune", "Руна Агамотто"),
 "rune_cyttorak": ("Cyttorak Rune", "Руна Цитторака"),
 "rune_darkhold": ("Darkhold Rune", "Руна Даркхолда"),
 "book_vishanti": ("Book of Vishanti", "Книга Вишанти"),
 "darkhold": ("Darkhold", "Даркхолд"),
 "sling_ring": ("Sling Ring", "Слинг-ринг"),
 "levitation_cloak": ("Cloak of Levitation", "Плащ Левитации"),
 "eye_of_agamotto": ("Eye of Agamotto", "Глаз Агамотто"),
 "blank_scroll": ("Blank Scroll", "Чистый свиток"),
 "spell_scroll": ("Spell Scroll", "Свиток заклинания"),
 "renunciation_seal": ("Seal of Renunciation", "Печать отречения"),
}
BLOCKS = {
 "kamar_taj_altar": ("Kamar-Taj Altar", "Алтарь Камар-Таджа"),
 "dark_altar": ("Dark Altar", "Тёмный алтарь"),
 "rune_pedestal": ("Rune Pedestal", "Пьедестал рун"),
 "dark_pedestal": ("Dark Pedestal", "Тёмный пьедестал"),
}
MESSAGES = {
 "other_magic": ("You have already bound yourself to Doctor Doom.", "Ты уже посвятил себя магии Доктора Дума."),
 "school_renounced": ("You left the school. Your ranks are saved.", "Ты отказался от школы. Изученные ранги сохранены."),
 "no_school_to_renounce": ("You are not initiated into this school.", "Ты не посвящён в эту школу."),
 "grimoire_faded": ("Only the original grimoire retains its magic. Other copies become ordinary books.", "Магию сохраняет один подлинный гримуар. Остальные копии становятся обычными книгами."),
 "one_book": ("Only one grimoire may be equipped. The other was returned.", "Можно экипировать только одну книгу. Вторая снята."),
 "book_migrated": ("Your book was moved to the Curios grimoire slot.", "Твоя книга перемещена в слот гримуара Curios."),
 "light_first": ("Complete the Kamar-Taj ritual first.", "Сначала пройди ритуал Камар-Таджа."),
 "ritual_known": ("You already know this school. Sneak and right-click to reclaim the book.", "Ты уже знаешь эту школу. Присядь и нажми ПКМ, чтобы забрать книгу."),
 "ritual_layout": ("Place four matching pedestals two blocks north, south, east and west. Put a rune on each.", "Поставь четыре подходящих пьедестала на два блока к северу, югу, востоку и западу. На каждый положи руну."),
 "ritual_dark_runes": ("The dark altar demands four Darkhold Runes.", "Для Тёмного алтаря нужны четыре Руны Даркхолда."),
 "ritual_light_runes": ("Kamar-Taj requires one rune of each kind.", "Камар-Таджу нужна одна руна каждого вида."),
 "power_missing": ("The Palladium power could not be loaded.", "Сила Palladium не загрузилась."),
 "awaken": ("The Vishanti have answered. Open Palladium's Powers tab from your inventory to study the Mystic Arts. Equip the Book of Vishanti in Curios to see the book's branch.", "Вишанти ответили. Открой вкладку сил Palladium в инвентаре, чтобы изучать магию. Надень Книгу Вишанти в Curios, чтобы открыть её ветку."),
 "dark_awaken": ("The Darkhold has opened. Equip it in Curios to access its branch in Palladium.", "Даркхолд открыт. Надень его в Curios, чтобы открыть ветку Даркхолда в Palladium."),
 "locked": ("That branch or tier is still sealed.", "Эта ветка или ступень ещё запечатана."),
 "experience": ("Requires %s vanilla XP levels.", "Нужно уровней ванильного опыта: %s."),
 "payment_changed": ("Something changed the XP payment. No ranks or offerings were consumed.", "Плата опытом изменилась. Ступени и подношения сохранены."),
 "tier": ("New tier — %s", "Новая ступень — %s"),
 "astral_only": ("Return to your body to cast another spell.", "Вернись в тело, чтобы применить другое заклинание."),
 "energy": ("Not enough mana.", "Недостаточно маны."),
 "ring": ("Equip a Sling Ring in Curios to open portals.", "Для открытия порталов надень слинг-ринг в Curios."),
 "safe_point": ("No clear destination.", "В этом месте нет свободной точки."),
 "portal_first": ("First portal placed. Aim elsewhere and cast again.", "Первая точка поставлена. Прицелься в другое место и примени заклинание снова."),
 "portal_surface": ("Aim at an open block face or hold Sneak to place a portal in front of you.", "Нужна открытая грань блока. С зажатым Shift портал откроется перед тобой."),
 "portal_range": ("The two portals must be at least three blocks apart and within range.", "Между порталами должно быть не меньше трёх блоков, в пределах дальности."),
 "portal_open": ("Portal pair opened for %s seconds.", "Пара порталов открыта на %s сек."),
 "portal_closed": ("Portal closed.", "Портал закрыт."),
 "target": ("There is no valid target in your line of sight.", "На линии взгляда нет подходящей цели."),
 "history": ("The Eye needs ten seconds of history in this dimension.", "Глазу нужно десять секунд твоей истории в этом измерении."),
 "rewind_range": ("Your past position is beyond the Eye's reach.", "Прошлая точка находится вне дальности Глаза."),
 "time_stop": ("Time stopped for %s seconds.", "Время остановлено на %s сек."),
 "time_stop_cooldown": ("The Eye needs %s more seconds to stop time again.", "До следующей остановки времени осталось %s сек."),
 "scroll_learn": ("Learn an ordinary spell before writing a scroll.", "Изучи обычное заклинание, чтобы записать его на свиток."),
 "scroll_selected": ("Selected spell: %s", "Выбрано заклинание: %s"),
}
SOUNDS = {
 "ritual_awaken": ("The Vishanti answer", "Вишанти отвечают"),
 "rune_socket": ("Rune clicks into place", "Руна встаёт на место"),
 "light_cast": ("Arcane sparks hiss", "Шипят мистические искры"),
 "mandala_guard": ("Mandala rings", "Звенит мандала"),
 "portal_open": ("Sling portal opens", "Открывается слинг-портал"),
 "portal_resonance": ("Portal resonates", "Звенит портал"),
 "healing_circle": ("Healing circle sings", "Звучит целебный круг"),
 "time_fold": ("Time folds", "Сворачивается время"),
 "dark_cast": ("Dark energy pulses", "Пульсирует тёмная энергия"),
 "dark_whisper": ("Darkhold whispers", "Шепчет Даркхолд"),
 "cloak_wing": ("Cloak rustles", "Шелестит плащ"),
}

def write(path, data):
    file = OUT / path
    file.parent.mkdir(parents=True, exist_ok=True)
    file.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

def locs():
    pairs = {
        "mysticarts.command.maxspells.success": ("All Mystic Arts spells reached rank %s for %s.", "Все заклинания Mystic Arts подняты до уровня %s для игрока %s."),
        "mysticarts.command.maxspells.failed": ("The Mystic Arts powers are unavailable for %s.", "Силы Mystic Arts недоступны для игрока %s."),
        "itemGroup.mysticarts.strange": ("Mystic Arts — Strange", "Мистические искусства — Стрэндж"),
        "power.mysticarts.supreme": ("Sorcerer Supreme", "Верховный Чародей"),
        "power.mysticarts.vishanti": ("Book of Vishanti", "Книга Вишанти"),
        "power.mysticarts.darkhold": ("Darkhold", "Даркхолд"),
        "power.mysticarts.agamotto": ("Eye of Agamotto", "Глаз Агамотто"),
        "mysticarts.scroll.controls": ("Sneak + use to select a spell. Use to inscribe for 10 mana.", "Присядь и нажми ПКМ для выбора. ПКМ записывает заклинание за 10 маны."),
        "mysticarts.scroll.inscribed": ("%s · Rank %s · Single use", "%s · Ранг %s · Одно применение"),
        "mysticarts.item.renounce": ("To leave your school, use this on %1$s with %2$s + %3$s.",
                                        "Чтобы отказаться от школы, наведи прицел на %1$s и нажми %2$s + %3$s."),
        "mysticarts.renunciation.altars": ("the Kamar-Taj Altar or Latverian Altar", "Алтарь Камар-Таджа или Алтарь Латверии"),
        "mysticarts.grimoire.vishanti.source": ("One per world. Dropped by the Warden.", "Одна на мир. Выпадает из Вардена."),
        "mysticarts.grimoire.darkhold.source": ("One per world. Dropped by the Wither.", "Один на мир. Выпадает из Визера."),
        "mysticarts.grimoire.vishanti.passive": ("Curios · Strength III, +120 mana, +25% spell damage and 28% damage reduction.", "Curios · Сила III, +120 маны, +25% урона магии и 28% защиты."),
        "mysticarts.grimoire.darkhold.passive": ("Curios · Fire immunity, +6 hearts, faster healing and +60% spell damage.", "Curios · Иммунитет к огню, +6 сердец, быстрое лечение и +60% урона магии."),
        "mysticarts.time.frozen": ("TIME IS FROZEN", "ВРЕМЯ ОСТАНОВЛЕНО"),
        "mysticarts.rank.title": ("%s · Rank %s/5", "%s · Уровень %s/5"),
        "mysticarts.rank.tier": ("Requires %s (%s XP levels invested).", "Нужна ступень «%s» (%s уровней опыта вложено)."),
        "mysticarts.hud.energy": ("MANA", "МАНА"),
        "mysticarts.inscription.cost": ("%s mana per level", "%s маны за уровень"),
        "mysticarts.inscription.apply": ("Click to apply · %s mana", "Нажми для наложения · %s маны"),
        "mysticarts.inscription.unavailable": ("Unavailable for this item or rank", "Недоступно для этого предмета или ранга"),
        "mysticarts.message.inscription_item": ("Hold an item compatible with Vishanti's enchantments in your main hand.", "Возьми в основную руку предмет, совместимый с чарами Вишанти."),
        "mysticarts.message.inscription_unavailable": ("The item or available enchantments changed. Open the wheel again.", "Предмет или доступные чары изменились. Открой колесо заново."),
        "entity.mysticarts.strange_echo": ("Arcane Echo", "Мистическое эхо"),
        "effect.mysticarts.dark_form": ("Dark Form", "Тёмная форма"),
        "effect.mysticarts.astral_projection": ("Astral Projection", "Астральная проекция"),
        "effect.mysticarts.vishanti_strength": ("Vishanti Strength", "Сила Вишанти"),
    }
    for index, name in enumerate(zip(("Apprentice","Sorcerer","Master","Sorcerer Supreme"),("Ученик","Чародей","Мастер","Верховный Чародей"))):
        pairs[f"mysticarts.tier.{index}"] = name
    for prefix, entries in (("item.mysticarts.", ITEMS), ("block.mysticarts.", BLOCKS),
                            ("mysticarts.message.", MESSAGES), ("subtitles.mysticarts.", SOUNDS)):
        pairs.update({prefix+k:v for k,v in entries.items()})
    for prefix, entries in (("spell.mysticarts.", SPELLS), ("stat.mysticarts.", STAT)):
        for key, value in entries.items():
            pairs[prefix+key] = value[:2]
            pairs[prefix+key+".desc"] = value[2:]
    for i,lang in enumerate(("en_us","ru_ru")):
        write(f"assets/{NS}/lang/{lang}.json",{key:v[i] for key,v in pairs.items()})

def palladium():
    enum = (PROJECT / "src/main/java/dev/mysticarts/hero/strange/Spell.java").read_text()
    entries = re.findall(r'^\s{4}([A-Z_]+)\(School\.(\w+), (\d+), \d+, \d+\)[,;]', enum, re.M)
    assert [name.lower() for name, *_ in entries] == list(SPELLS), "Spell catalog order differs from Java"
    schools = (
        ("ORDINARY", "sorcerer_supreme", "supreme", "orange", "#ffb347", "#865134"),
        ("VISHANTI", "vishanti", "vishanti", "yellow", "#ffe08a", "#815737"),
        ("DARKHOLD", "darkhold", "darkhold", "purple", "#ff2d55", "#3b0a45"),
        ("AGAMOTTO", "agamotto", "agamotto", "green", "#6fe7a5", "#27675f"),
    )
    for school, filename, title, color, primary, secondary in schools:
        rows = [("spell", name.lower(), int(tier)) for name, group, tier in entries if group == school]
        if school == "ORDINARY":
            rows.extend(("stat", stat, 0) for stat in STAT)
        abilities = {}
        for row, (kind, key, tier) in enumerate(rows):
            upgrade = f"stat_{key}" if kind == "stat" else key
            label = {"translate": f"{kind}.{NS}.{key}"}
            description = {"translate": f"{kind}.{NS}.{key}.desc"}
            if tier:
                requirement = {"translate": f"{NS}.rank.tier", "with": [
                    {"translate": f"{NS}.tier.{tier}"}, (0, 30, 90, 180)[tier],
                ]}
                description = {"unlocked": description, "locked": {
                    **description, "extra": [{"text": "\n"}, requirement],
                }}
            for rank in range(1, 6):
                castable = kind == "spell" and rank == 1
                node_id = upgrade if rank == 1 else f"{upgrade}_rank_{rank}"
                conditions = {"unlocking": [{"type": f"{NS}:strange_rank", "upgrade": upgrade, "rank": rank}]}
                if castable:
                    conditions["enabling"] = [{"type": "palladium:action", "cooldown": 0}]
                abilities[node_id] = {
                    "type": f"{NS}:strange_spell" if castable else "palladium:dummy",
                    "title": label if castable else {"translate": f"{NS}.rank.title", "with": [label, rank]},
                    "description": description,
                    "icon": ({"type": "palladium:item", "item": "minecraft:enchanted_book"} if key == "inscription"
                             else {"type": "palladium:texture", "texture": f"{NS}:textures/gui/{kind}/{key}.png"}),
                    "list_index": row,
                    "bar_color": color,
                    "hidden_in_bar": not castable,
                    "gui_position": [round((rank - 1) * .9, 2), round(row * .64, 2)],
                    "conditions": conditions,
                }
        write(f"data/{NS}/palladium/powers/strange/{filename}.json", {
            "name": {"translate": f"power.{NS}.{title}"},
            "icon": {"type": "palladium:texture", "texture": f"{NS}:textures/gui/power/{filename}.png"},
            "gui_display_type": "tree",
            "persistent_data": True,
            "background": f"{NS}:textures/gui/{'dark' if school == 'DARKHOLD' else 'light'}_paper.png",
            "primary_color": primary,
            "secondary_color": secondary,
            "abilities": abilities,
        })

def gameplay():
    rune= ["rune_vishanti","rune_agamotto","rune_cyttorak","rune_darkhold"]
    bases= ["quartz","echo_shard","redstone","crying_obsidian"]
    def item(name):
        return {"item":f"{NS if name in ITEMS or name in BLOCKS else 'minecraft'}:{name}"}
    def recipe(key, pattern, ingredients, count=1):
        write(f"data/{NS}/recipes/strange/{key}.json",{
            "type":"minecraft:crafting_shaped","category":"misc","pattern":pattern,
            "key":{i:item(k) for i,k in ingredients.items()},"result":{**item(key),"count":count},
        })
    for key,base in zip(rune,bases):
        recipe(key,[" G ","LAX"," D "],{"G":"gold_ingot","L":"lapis_lazuli","A":"amethyst_shard","D":"glowstone_dust","X":base})
    recipe("renunciation_seal",[" A ","GPG"," G "],{"G":"gold_nugget","A":"amethyst_shard","P":"paper"})
    recipe("sling_ring",["NAN","G G","NGN"],{"N":"gold_nugget","A":"amethyst_shard","G":"gold_ingot"})
    recipe("levitation_cloak",["RVR","RER","R R"],{"R":"red_wool","V":"rune_vishanti","E":"ender_pearl"})
    recipe("eye_of_agamotto",["NCN","RER"," G "],{"N":"gold_nugget","C":"chain","R":"rune_agamotto","E":"emerald","G":"gold_ingot"})
    recipe("blank_scroll",["PP","IA"],{"P":"paper","I":"ink_sac","A":"amethyst_shard"},4)
    recipe("kamar_taj_altar",["GAG","SLS","SSS"],{"G":"gold_ingot","A":"amethyst_shard","S":"polished_deepslate","L":"lapis_block"})
    recipe("dark_altar",["OCO","BSB","BBB"],{"O":"obsidian","C":"crying_obsidian","B":"polished_blackstone","S":"gold_ingot"})
    recipe("rune_pedestal",[" A "," S ","GSG"],{"A":"amethyst_shard","S":"polished_deepslate","G":"gold_nugget"},4)
    recipe("dark_pedestal",[" O "," B ","OBO"],{"O":"obsidian","B":"blackstone"},4)
    recipe_ids=[f"{NS}:strange/{key}" for key in (*ITEMS,*BLOCKS) if key not in {"spell_scroll", "book_vishanti", "darkhold"}]
    write(f"data/{NS}/advancements/strange/recipes.json",{
        "criteria":{"amethyst":{"trigger":"minecraft:inventory_changed","conditions":{"items":[{"items":["minecraft:amethyst_shard"]}]}}},
        "rewards":{"recipes":recipe_ids},
    })
    for name,target,chance in (("city","ancient_city",.3),("mineshaft","abandoned_mineshaft",.17)):
        write(f"data/{NS}/palladium/loot_table_modifications/strange/{name}_runes.json",{
            "target":"minecraft:chests/"+target,
            "add_pools":[{"name":"mysticarts_strange_runes","rolls":1,
                          "conditions":[{"condition":"minecraft:random_chance","chance":chance}],
                          "entries":[{"type":"minecraft:item","name":f"{NS}:{key}","weight":2 if i==3 and name=="mineshaft" else 4}
                                     for i,key in enumerate(rune)]}],
        })
    for key in BLOCKS:
        write(f"data/{NS}/loot_tables/blocks/{key}.json",{
            "type":"minecraft:block","pools":[{"rolls":1,"conditions":[{"condition":"minecraft:survives_explosion"}],
                                              "entries":[{"type":"minecraft:item","name":f"{NS}:{key}"}]}],
        })
    write("data/minecraft/tags/blocks/mineable/pickaxe.json",{
        "replace":False,"values":[*(f"{NS}:{key}" for key in BLOCKS), "#doomarts:latverian_pickaxe"],
    })
    write("data/minecraft/tags/blocks/needs_stone_tool.json",{"replace":False,"values":[f"{NS}:{key}" for key in BLOCKS]})

def book_model(key):
    dark = key == "darkhold"
    root = f"{NS}:item/{key}_"
    elements = []
    faces = ("north", "south", "west", "east", "up", "down")

    def part(start, end, texture, different=None):
        settings = {face: {"texture": "#" + texture} for face in faces}
        if different:
            for face, tex in different.items():
                settings[face] = {"texture": "#" + tex}
                if tex in ("cover","back"):
                    settings[face]["uv"] = [0,0,16,16]
        elements.append({"from":start, "to":end, "faces":settings})

    # The page block sits inside the boards and is visible on the lower, upper and outer edges.
    part([3.6,2.4,6.02],[12.8,13.6,9.98],"pages")
    part([2.4,2,5.72],[4,14,10.28],"spine",{"north":"leather","south":"leather"})
    part([3.5,1.85,5.05],[13.3,14.2,6.04],"leather",{"north":"back"})
    if dark:
        # Torn fore-edge and missing corners are part of the geometry, not an alpha mask.
        part([3.3,2.35,10],[12.2,13.65,10.87],"leather",{"south":"cover"})
        part([5.2,1.72,10.03],[11.85,2.35,10.69],"leather")
        part([4.1,13.65,10.04],[10.8,14.45,10.72],"leather")
        part([12.2,4.3,10.02],[13.35,8.55,10.76],"leather")
        part([12.2,9.3,10.02],[12.75,11.5,10.57],"leather")
        part([12.8,3,6.22],[13.2,4.65,9.28],"pages")
        part([12.8,9.7,6.42],[13.05,11.3,9.74],"pages")
        part([2.12,3.2,5.45],[3.48,4.24,10.58],"spine")
        part([2.12,11.04,5.45],[3.48,12.09,10.58],"spine")
        part([12.5,7.2,6.2],[13.18,8.47,10.93],"fitting")
    else:
        part([3.2,1.75,10],[13.48,14.28,11.04],"leather",{"south":"cover"})
        for x in (3.5,11.8):
            for y in (2.03,12.6):
                part([x,y,10.99],[x+1.4,y+1.4,11.25],"fitting")
        part([12.55,7,5.5],[13.62,8.9,11.2],"fitting")
        part([12.65,7.25,11.18],[13.35,8.65,11.48],"gem")
        part([2.18,4.45,5.58],[3.56,5.17,10.52],"fitting")
        part([2.18,11.25,5.58],[3.56,11.97,10.52],"fitting")
    display = {
        "firstperson_righthand":{"rotation":[-8,-25,-13],"translation":[-1.65,3.5,1.3],"scale":[.64,.64,.64]},
        "firstperson_lefthand":{"rotation":[-8,-25,-13],"translation":[-1.65,3.5,1.3],"scale":[.64,.64,.64]},
        "thirdperson_righthand":{"rotation":[12,-20,5],"translation":[0,2.6,.6],"scale":[.70,.70,.70]},
        "thirdperson_lefthand":{"rotation":[12,-20,5],"translation":[0,2.6,.6],"scale":[.70,.70,.70]},
        "ground":{"rotation":[90,0,0],"translation":[0,3,0],"scale":[.48,.48,.48]},
        "fixed":{"rotation":[0,0,0],"scale":[.9,.9,.9]},
    }
    write(f"assets/{NS}/models/item/{key}_held.json", {
        "gui_light":"side",
        "textures":{**{material:root+material for material in
                       ("cover","back","spine","leather","pages","fitting","gem")},"particle":root+"leather"},
        "elements":elements, "display":display,
    })
    return {"loader":"forge:separate_transforms","textures":{"particle":root+"leather"},
            "base":{"parent":"minecraft:item/generated","textures":{"layer0":f"{NS}:item/{key}"}},
            "perspectives":{view:{"parent":f"{NS}:item/{key}_held"} for view in display}}

def models_and_sounds():
    for key in ITEMS:
        if key == "sling_ring":
            continue
        model = book_model(key) if key in ("book_vishanti","darkhold") else {
            "parent":"minecraft:item/generated","textures":{"layer0":f"{NS}:item/{key}"}}
        write(f"assets/{NS}/models/item/{key}.json",model)
    for name in ("vishanti_spark","darkhold_spark"):
        write(f"assets/{NS}/particles/{name}.json",
              {"textures":[f"{NS}:{name}_{frame}" for frame in range(3)]})
    for key in BLOCKS:
        variants={}
        pedestal="pedestal" in key
        for lit in ("false","true"):
            state=key+("_lit" if lit=="true" else "")
            variants["lit="+lit]={"model":f"{NS}:block/{state}"}
            cuboids=([([3,0,3],[13,2,13]),([5,2,5],[11,9,11]),([2,9,2],[14,12,14])] if pedestal
                     else [([1,0,1],[15,3,15]),([3,3,3],[13,10,13]),([0,10,0],[16,14,16])])
            elements=[]
            for i,(a,b) in enumerate(cuboids):
                faces={direction:{"texture":"#top" if direction=="up" and i==2 else "#side"}
                       for direction in ("up","down","north","south","east","west")}
                elements.append({"from":a,"to":b,"faces":faces})
            write(f"assets/{NS}/models/block/{state}.json",{
                "parent":"minecraft:block/block",
                "textures":{"top":f"{NS}:block/{state}_top","side":f"{NS}:block/{state}_side","particle":f"{NS}:block/{key}_side"},
                "elements":elements,
            })
        write(f"assets/{NS}/blockstates/{key}.json",{"variants":variants})
        write(f"assets/{NS}/models/item/{key}.json",{"parent":f"{NS}:block/{key}"})
    # The three events shipped by Palladium cover beam, dimensional and chime effects.
    # Use the matching vanilla events for fabric, impacts and other material sounds.
    references = {
        "ritual_awaken": "palladium:entity.generic.multiversal_variant_crafted",
        "rune_socket": "minecraft:block.amethyst_block.chime",
        "light_cast": "minecraft:block.enchantment_table.use",
        "mandala_guard": "minecraft:item.shield.block",
        "portal_open": "palladium:entity.generic.multiverse_search",
        "portal_resonance": "palladium:entity.generic.multiversal_variant_crafted",
        "healing_circle": "minecraft:block.amethyst_block.chime",
        "time_fold": "minecraft:block.respawn_anchor.charge",
        "dark_cast": "palladium:entity.ability.heat_vision",
        "dark_whisper": "minecraft:entity.evoker.prepare_summon",
        "cloak_wing": "minecraft:block.wool.place",
    }
    mapping = {
        key: {"subtitle":f"subtitles.{NS}.{key}","sounds":[{"name":value,"type":"event"}]}
        for key,value in references.items()
    }
    write(f"assets/{NS}/sounds.json",mapping)

if __name__=="__main__":
    locs()
    palladium()
    gameplay()
    write("data/mysticarts/tags/items/grimoires.json", {"replace": False, "values": [
        "mysticarts:book_vishanti", "mysticarts:darkhold", "doomarts:vishanti", "doomarts:darkhold",
    ]})
    write("data/curios/tags/items/mysticarts_grimoire.json",
          {"replace": False, "values": ["#mysticarts:grimoires"]})
    models_and_sounds()
