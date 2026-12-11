# Ассеты Дума в Mystic Arts

Ресурсы `doomarts:` входят в JAR Mystic Arts. Префикс сохранён для совместимости со старыми мирами. Ресурсы `palladium:` берутся из установленного Palladium 4.5.4+1.20.1 Forge. [Полный инвентарь Palladium](../../docs/palladium-inventory.md) · [Ассеты Стрэнджа](../../docs/assets.md)

| Элемент | Источник | Resource location |
| --- | --- | --- |
| Снаряд и лазер, звуковые события | Palladium, питч и громкость в sounds.json | `doomarts:green_shot`, `doomarts:green_laser` → `palladium:entity.ability.heat_vision` |
| Основной гул магии и ритуала | Palladium | `doomarts:magic_hum` → `palladium:entity.generic.multiverse_search` |
| Рамка дерева и индикатор замка | Palladium | `palladium:textures/gui/powers/window.png`, `palladium:textures/gui/powers/widgets.png` |
| Серво-гул брони | Minecraft, пониженный питч | `doomarts:servo` → `minecraft:item.armor.equip_netherite` |
| Вставка руны, тёмная атака | Minecraft, пониженный питч | `doomarts:rune_chime` → `minecraft:block.amethyst_block.chime`, `doomarts:dark_echo` → `minecraft:entity.evoker.prepare_summon` |
| Хвост тёмной магии | Свой, NumPy, SciPy и FFmpeg | `doomarts:sounds/dark_reverb.ogg`, событие `doomarts:reverb` |
| Комплекты Дума и плащи | FSang18’s Heroes, Palladium SuitSet | `fsang:dr_doom`, `fsang:dr_doom_god`, `fsang:iron_man_model_51_doom` |
| Руда, металл, алтари и пьедесталы | Свои, Pillow и JSON | `doomarts:textures/block/{latverian_ore,latverian_block,altar_side,altar_top,altar_lit}.png`, `doomarts:models/block/` |
| Слиток, рубцы металла, руна и железная маска | Свои, Pillow | `doomarts:textures/item/{latverian_ingot,latverian_plate,latverian_template,latverian_rune,iron_mask}.png` |
| 3D-книги и переплёт | Свои, Pillow и модели Forge | `doomarts:models/item/{vishanti,vishanti_binding,darkhold}.json`, `doomarts:textures/item/{vishanti,vishanti_binding,darkhold,book_pages}.png` |
| Круглый индикатор маны | Свои, Pillow и Java. Цифры используют пиксельный шрифт Mystic Arts | `doomarts:textures/gui/{mana_seal,mana_seal_charge,mana_glyphs}.png`, `doomarts:mana_runes`, `DoomHud.java` |
| Иконки сил и колеса | Свои, `tools/generate_ability_icons.py` | `doomarts:textures/gui/art/`, `doomarts:textures/gui/power/doctor_doom.png`, `doomarts:doctor_doom` |
| Изумрудная аура, объёмные призмы, дуги, сгусток, луч и цепи | Свои, Pillow и Java | `doomarts:textures/fx/{latverian_core,prism,beam,chain}.png` |
| Искры и осколки энергии | Свои, Pillow и Java | `doomarts:latverian_ember`, `doomarts:latverian_shard`, `doomarts:textures/particle/latverian_{spark,shard}_{0,1,2}.png` |
