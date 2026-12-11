# Сборка и продолжение работы

## Быстрый старт

- Выпуск **2.5.2**, Minecraft **1.20.1**, Forge **47.4.0** в Gradle, Java **17**, официальные Mojang mappings. В средах с другой Java выбери JDK 17 для Gradle.
- Для обычной установки нужны Palladium 4.5.4 Forge, Curios API 5.14.1 Forge и одинаковый JAR Mystic Arts на клиенте и сервере. Диапазоны в mods.toml — Palladium [4.5.4, 4.6), Curios [5.14.1, 6). [Palladium 4.5.4](https://modrinth.com/mod/threetag-palladium/version/39D1K3Xa) · [Curios API 5.14.1](https://modrinth.com/mod/curios/version/IPQlZkz1)
- Для технологий, полёта и пассивок костюмов Дума нужен **FSang18’s Heroes 12.5.8** с его зависимостями. Эта конфигурация проверялась с Palladium **4.5.10**. Пользуйся версиями зависимостей, указанными на странице FSang18. [FSang18’s Heroes](https://modrinth.com/mod/fsang18s-heropack/version/N6iOtmnO) · [Palladium 4.5.10](https://modrinth.com/mod/threetag-palladium/version/aqNx175c)
- Собирай из каталога с `build.gradle`. Для первого запуска Gradle нужны Maven-репозитории зависимостей проекта. Готовый артефакт — `build/libs/MysticArts-1.20.1-2.5.2.jar`.
- Код, готовые ресурсы и генераторы в архиве. Для простой сборки регенерировать картинки, JSON и звук не требуется. Структуру и генераторы смотри в README проекта.

    bash ./gradlew --no-daemon build

На Windows используй `gradlew.bat build`. В GitHub Actions есть **Build Forge JAR** с JDK 17, сборкой и выгрузкой JAR. Справка к зависимостям есть в исходном `build.gradle` и `src/main/resources/META-INF/mods.toml`.

## Карта проекта

| Задача | Файлы из корня проекта |
| --- | --- |
| Заклинания Стрэнджа и ранги | `src/main/java/dev/mysticarts/hero/strange/{Spell,StrangeSpells,StrangeProgress,StrangePalladium}.java` |
| Щит, порталы и время | `src/main/java/dev/mysticarts/hero/strange/{SeraphimWard,SpatialMagic,PortalPlane,TimeStop}.java` |
| Графика Стрэнджа | `src/main/java/dev/mysticarts/client/{MagicVisuals,TimeAtmosphere,MysticHud,StrangePlayerLayer,GrimoireEquipmentRenderer}.java` |
| Экипировка, книги и отказ | `src/main/java/dev/mysticarts/hero/strange/MysticCurios.java`, `src/main/java/dev/mysticarts/item/{BookBonuses,UniqueGrimoires}.java`, `src/main/java/dev/mysticarts/hero/HeroRenunciation.java` |
| Чары Вишанти | `src/main/java/dev/mysticarts/hero/strange/{VishantiCharm,VishantiInscription}.java`, `src/main/java/dev/mysticarts/client/VishantiWheel.java`, `src/main/java/dev/mysticarts/network/ArtsNetwork.java` |
| Магия, костюмы и сила Дума | `src/main/java/dev/doomarts/{DoomSpells,DoomEffects,DoomFlight,DoomProgress,DoomSuit,DoomFx,DoomNetwork}.java` |
| Графика Дума | `src/main/java/dev/doomarts/client/{DoomVisuals,DoomModels,LatverianSpark,DoomHud,DoomWheel}.java` |
| Powers для Palladium | `src/main/resources/data/mysticarts/palladium/powers/strange/`, `src/main/resources/data/doomarts/palladium/powers/doctor_doom.json` |
| Рецепты и локализации | `src/main/resources/data/` и `src/main/resources/assets/{mysticarts,doomarts}/lang/` |
| Генераторы | `tools/` и `doomarts/tools/`. Изменения в генераторах JSON должны совпадать с готовыми ресурсами. |
| Ссылки на ассеты и Palladium | `docs/assets.md`, `doomarts/docs/assets.md`, `docs/palladium-inventory.md` |

Графику удобнее начинать с клиентских отрисовщиков. Сервер выбирает эффект и передаёт события через `VisualNetwork` и `DoomNetwork`. Для сетевых изменений сверяй протоколы. В 2.5.2 `ArtsNetwork` использует 6, `VisualNetwork` — 3, `TimeNetwork` — 1, `DoomNetwork` — 5. Сохраняй идентификаторы powers, рецептов и предметов, связанные с прогрессом и старыми сохранениями. Проверяй настоящие API и ID соответствующей версии Palladium, включая исходники и ресурсы из её JAR.

## Подтверждённые проверки

| Версия | Что проверялось |
| --- | --- |
| 2.5.2 | Gradle собрал JAR и применил Forge reobfuscation. Игра запустилась на Forge 47.4.0 с Palladium и Curios. |
| 2.5.2 | Колесо открылось с панели Palladium. Кирка получила Удачу I и II, успешный щелчок потратил 45 маны. Острота на кирке, Удача на мече и Шёлковое касание при наличии Удачи были отклонены. Меч получил Добычу и Остроту, топор — Остроту, ботинки — Защиту и Невесомость. |
| 2.5.2 | Сервер отклонил старый выбор при замене предмета в руке и снятии гримуара. Рецепты из финального JAR проверены на расход двух слитков. Алтарь дополнительно скрафчен в игре из тех же данных рецепта. |
| 2.5.1 | В игре записаны все девять активных способностей Дума, оба режима силовой волны, полёт и сверхполёт. Запись сделана до последней правки баланса 2.5.1, поэтому на HUD в ней прежний запас маны. |
| 2.5.1 | После последней правки выстрел V ранга снял Вардену 148,5 HP. У Дума проверены 180 максимальных HP, 900 маны и получение урона в костюме Classic FSang18. |
| 2.5.1 | Сервер проверил границу скрытой прочности щита. Последний удар поглощается целиком, после разрушения проходит следующий удар. Также проверены удар Вардена, выстрел Дума и остановка подходящего игрока. |
| Более ранние выпуски | Порталы проверялись в Minecraft без шейдеров и с Complementary Reimagined r5.10.1, Photon 1.4, Bliss 2.1.2 и BSL 10.1.9. Для нового визуала потребуется повторная проверка. |

Ориентиры для следующей проверки — свежий и старый мир, обычное применение способностей из меню Palladium, отсутствие нужной экипировки, конфликт зачарований, закрытие порталов, клиент и выделенный сервер. При работе над эффектами посмотри дневное и ночное освещение, дальние планы, загруженные сцены и режим без шейдеров.
