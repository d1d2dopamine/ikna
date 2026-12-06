# UI/UX и Anti-Slop аудит `ikna` (Android + Desktop)

> **Режим:** только аудит (код приложения не изменялся).
> **Охват:** все 140 UI Kotlin-файлов в `shared/src/jvmShared/kotlin/dev/ikna/ui/`, `app/src/main/java/dev/ikna/ui/`, `desktop/src/main/kotlin/dev/ikna/desktop/`, а также `docs/DESIGN.md`, `StringsEn.kt` / `StringsRu.kt`, `tools/check_design_parity.py` и `tools/check_small_viewports.py`.

---

## 1. Аудит системы разделителей и спецификация под два твоих варианта

### Что есть сейчас и почему это «режет глаз»
Сейчас в `ikna` используются:
- **`IknaChapterBreak`** ([Flat.kt](../../shared/src/jvmShared/kotlin/dev/ikna/ui/theme/Flat.kt#L1380-L1462)) — 3 центральные микро-ячейки (`3.5dp`, акцент `5dp`, `3.5dp`) и два пунктирных крыла с градиентным затуханием.
- **`IknaRule`** ([Flat.kt](../../shared/src/jvmShared/kotlin/dev/ikna/ui/theme/Flat.kt#L1360-L1371)) — сплошная `1.dp` линия (`outline`).
- **6 инлайновых `1.dp` `Box`-линий** (в [SessionChrome.kt](../../shared/src/jvmShared/kotlin/dev/ikna/ui/session/SessionChrome.kt#L370-L375), [Shell.kt](../../desktop/src/main/kotlin/dev/ikna/desktop/Shell.kt#L435-L440), [ProfileStatsCard.kt](../../shared/src/jvmShared/kotlin/dev/ikna/ui/stats/ProfileStatsCard.kt#L940), `:1775`, `:1955`, `:2223`).

**Почему текущий `IknaChapterBreak` конфликтует с интерфейсом:**
1. **Визуальный шум в списках:** в Каталоге и Поиске декоративный брейк с акцентной точкой повторяется между *каждой* строкой (до 80 раз подряд!), превращая спокойный список в «витрину из открыток».
2. **Конфликт внутри карточек:** в `ChunkCard` и `IknaSessionEmptyState` он создаёт лишний декоративный слой поверх уже обведённой карточки и тонированной подложки ответа.
3. **Эффект «висящих точек» на широких экранах:** на ширине `700–760dp` (Desktop) три точки в центре длинной затухающей линии кажутся оторванными от контента, потому что ничего структурно не обнимают.

### Два новых примитива по твоим эскизам
1. **Вариант 1 — `IknaDashedRule` (`— — — —`)**
   Чистый, равномерный, спокойный штриховой разделитель без трёх точек и без акцентного пятна. Даёт мягкую «бумажную» паузу между обычными секциями формы/экрана, не перетягивая взгляд.
2. **Вариант 2 — `IknaEditorialBracket` (`┌─── • • • ───┐` и инвертированный `└─── • • • ───┘`)**
   Редакционная «скоба» с короткими затухающими/пунктирными вертикальными усиками по краям.
   - `pointingDown` (`┌─── • • • ───┐`) — **открывает и обнимает** важный смысловой блок ниже (принципы на экране «О приложении», блок графиков аналитики, список результатов каталога, отчёт импорта Anki).
   - `pointingUp` (`└─── • • • ───┘`) — **закрывает** смысловой блок выше (например, нижняя граница 3 принципов на экране «О приложении» образует с верхней скобой цельную книжную врезку!).
3. **Сплошной `IknaRule` (`1.dp`)** — оставить **только** для жёсткой геометрии chrome (нижняя панель, линия под табами, вертикальный сплиттер сайдбара, ось графиков).
4. **Без разделителя (воздух `Space.md` / `Space.xl`)** — там, где иерархия уже читается по отступам или внутри списков.

### Полная карта всех 25 вызовов `IknaChapterBreak` (Mobile + Desktop)

| Экран / Файл:строка | Текущее место | Что не так сейчас | Куда перевести |
|---|---|---|---|
| [SupportScreen.kt:123](../../shared/src/jvmShared/kotlin/dev/ikna/ui/decks/SupportScreen.kt#L123) | «О приложении»: между логотипом и 3 принципами | Плоский висящий пунктир | **Вариант 2 (`┌─── • • • ───┐`)** — открывает врезку принципов |
| [SupportScreen.kt:155](../../shared/src/jvmShared/kotlin/dev/ikna/ui/decks/SupportScreen.kt#L155) | «О приложении»: между 3 принципами и плитками ссылок | Повтор одинаковой полоски | **Вариант 2 инверт. (`└─── • • • ───┘`)** — закрывает врезку принципов сверху |
| [ProfileStatsCard.kt:969](../../shared/src/jvmShared/kotlin/dev/ikna/ui/stats/ProfileStatsCard.kt#L969) | Analytics: между 4 KPI-цифрами и графиками | Оторванный орнамент | **Вариант 2 (`┌─── • • • ───┐`)** (обнимает графики) или **Вариант 1** |
| [CatalogScreen.kt:421](../../app/src/main/java/dev/ikna/ui/catalog/CatalogScreen.kt#L421) / [CatalogPane.kt:251](../../desktop/src/main/kotlin/dev/ikna/desktop/CatalogPane.kt#L251) | Каталог: между фильтрами и списком колод | Выглядит как случайная вставка | **Вариант 2 (`┌─── • • • ───┐`)** или **Вариант 1** |
| [AnkiPane.kt:125](../../desktop/src/main/kotlin/dev/ikna/desktop/AnkiPane.kt#L125) | Desktop Anki: перед отчётом об импорте | Висит в воздухе | **Вариант 2 (`┌─── • • • ───┐`)** (открывает отчёт) |
| [CardStack.kt:695](../../shared/src/jvmShared/kotlin/dev/ikna/ui/session/CardStack.kt#L695) | Внутри карточки между фразой и ответом | Акцентная точка спорит с target-словом и подложкой ответа | **Вариант 1 (`— — —`)** (тихий) или **Без разделителя** (подложка уже отделяет) |
| [ProfileStatsCard.kt:831](../../shared/src/jvmShared/kotlin/dev/ikna/ui/stats/ProfileStatsCard.kt#L831) | Profile: между Языками и Ритмом/Вехами | Спорит с языковыми чипами | **Вариант 1 (`— — —`)** |
| [ProfileStatsCard.kt:859](../../shared/src/jvmShared/kotlin/dev/ikna/ui/stats/ProfileStatsCard.kt#L859) | Profile (узкий экран): между Ритмом и Вехами | Избыточно при `spacedBy(Space.lg)` | **Без разделителя** (`Space.xl`) или **Вариант 1** |
| [StatsScreen.kt:273](../../app/src/main/java/dev/ikna/ui/stats/StatsScreen.kt#L273) / [StatsPane.kt:225](../../desktop/src/main/kotlin/dev/ikna/desktop/StatsPane.kt#L225) | Analytics: перед кнопкой «Подробный журнал» | Слишком жирный орнамент над тихой ссылкой | **Вариант 1 (`— — —`)** |
| [DeckSearchScreen.kt:155](../../app/src/main/java/dev/ikna/ui/search/DeckSearchScreen.kt#L155) | Android Поиск: под формой поиска | На Desktop здесь вообще `Spacer(Space.lg)` | **Вариант 1 (`— — —`)** (одинаково на обеих платформах) |
| [AddDeckScreen.kt:271,366,480,680](../../app/src/main/java/dev/ikna/ui/decks/AddDeckScreen.kt#L271) / [AddDeckPane.kt:268,355,636](../../desktop/src/main/kotlin/dev/ikna/desktop/AddDeckPane.kt#L268) | Добавить колоду: между крупными способами | 5 орнаментов на одной форме + разная расстановка на ПК и Android | **Вариант 1 (`— — —`)** строго между 4 способами (Каталог / Модель / Текст+Файл / Anki); удалить `:301` (Android) и `:290, :617` (Desktop) |
| [BackupPane.kt:212](../../desktop/src/main/kotlin/dev/ikna/desktop/BackupPane.kt#L212) | Desktop Бэкап: перед справкой внизу | Слишком акцентно для сноски | **Вариант 1 (`— — —`)** |
| [VoiceScreen.kt:252,293,548,580](../../app/src/main/java/dev/ikna/ui/settings/VoiceScreen.kt#L252) | Android Голоса: 4 раза на одном экране | Перегруженный утилитарный экран + лишний `Spacer(Space.md)` на `:255` | **Вариант 1 (`— — —`)** для `:293, :548, :580`; убрать `:252` |
| [SessionChrome.kt:181](../../shared/src/jvmShared/kotlin/dev/ikna/ui/session/SessionChrome.kt#L181) | «На сегодня всё»: между заголовком и его пояснением | Рвёт заголовок и его же подзаголовок | **Без разделителя** (`Spacer(Space.sm)`) |
| [CatalogScreen.kt:484](../../app/src/main/java/dev/ikna/ui/catalog/CatalogScreen.kt#L484) / [CatalogPane.kt:348](../../desktop/src/main/kotlin/dev/ikna/desktop/CatalogPane.kt#L348) | Каталог: **между каждой колодой в списке** | **Главный визуальный шум!** + лишний `Spacer(Space.lg)` на `:284` на Desktop | **Без разделителя** (просто `Space.sm` + тонкая `1.dp` hairline `0.20f`) |
| [DeckSearchScreen.kt:175](../../app/src/main/java/dev/ikna/ui/search/DeckSearchScreen.kt#L175) / [SearchPane.kt:102](../../desktop/src/main/kotlin/dev/ikna/desktop/SearchPane.kt#L102) | Поиск: **между каждым из 80 результатов** | Орнамент x80 превращает список в кашу | **Без разделителя** (`Space.sm` + тонкая `1.dp` hairline `0.20f`) |
| [SettingsChrome.kt:349](../../shared/src/jvmShared/kotlin/dev/ikna/ui/settings/SettingsChrome.kt#L349) | `IknaSettingsSection` (`showBreak = true`) | Мёртвая ветка (все 17 вызовов передают `false`) | Убрать параметр или заменить на **Вариант 1** |

**Дополнительно по `IknaRule`:**
- Удалить жёсткий [AnkiImportScreen.kt:69](../../app/src/main/java/dev/ikna/ui/anki/AnkiImportScreen.kt#L69) (единственный sub-screen на Android с линией под заголовком).
- Убрать лишний `Spacer(8.dp)` в [SettingsScreen.kt:438](../../app/src/main/java/dev/ikna/ui/settings/SettingsScreen.kt#L438), из-за которого индикатор активного таба висит в воздухе над линией (на Desktop в [SettingsPane.kt:886](../../desktop/src/main/kotlin/dev/ikna/desktop/SettingsPane.kt#L886) сидит ровно).
- Почистить 7 неиспользуемых импортов `IknaRule` (`CatalogScreen`, `DeckScreen`, `DeckSearchScreen`, `AddDeckPane`, `AnkiPane`, `CatalogPane`, `DeckPane`).

---

## 2. Реальные баги вёрстки, найденные при серфинге

1. **Desktop Онбординг — кнопка языка налезает на кнопки окна Windows:**
   [OnboardingPane.kt:240-250](../../desktop/src/main/kotlin/dev/ikna/desktop/OnboardingPane.kt#L240-L250) ставит `IknaOnboardingLanguagePicker` в `TopEnd` с `top = 16.dp`, тогда как [Shell.kt:279,317](../../desktop/src/main/kotlin/dev/ikna/desktop/Shell.kt#L279) накладывает `IknaWindowTitleBar` (`38.dp`) поверх экрана. Нужен `top = 48.dp`.
2. **`LocalProfileSettingsCard` — кнопка «Сохранить» ломает `Row`:**
   [LocalProfileSettingsCard.kt:64-93](../../shared/src/jvmShared/kotlin/dev/ikna/ui/settings/LocalProfileSettingsCard.kt#L64-L93) вызывает `IknaWideButton` без `fillWidth = false, height = 48.dp` рядом с `IknaTextField(weight(1f))` (`48.dp`), из-за чего кнопка забирает ширину и торчит на 8dp выше поля. Сама карточка использует другой радиус/фон (`iknaTileShape` 8dp), выбиваясь из соседних `IknaSettingsGroup` (12dp).
3. **`IknaBrowseTopBar` съедает >40% ширины экрана на Android:**
   [BrowseChrome.kt:28](../../shared/src/jvmShared/kotlin/dev/ikna/ui/session/BrowseChrome.kt#L28) захардкодил `padding(end = 148.dp)` под кнопки окна Windows, но используется прямо в [BrowseScreen.kt:97](../../app/src/main/java/dev/ikna/ui/browse/BrowseScreen.kt#L97) на телефонах.
4. **`OnboardingLanguagePicker` — чужой a11y-текст и нарушения дизайн-системы:**
   [OnboardingLanguagePicker.kt:99](../../shared/src/jvmShared/kotlin/dev/ikna/ui/onboarding/OnboardingLanguagePicker.kt#L99) использует `S.t("set.003")` («Шрифт установлен: ») вместо `S.t("set.024")` («Язык»); `:204` использует `CircleShape` в `ANGULAR`-режиме; `:151` использует `shadowElevation = 4.dp`; нет `iknaPointerHand()` и тап-зона ~30dp вместо `48.dp`.
5. **Ошибочные спайсеры:**
   - [VoiceScreen.kt:232,341,436,517,523,568](../../app/src/main/java/dev/ikna/ui/settings/VoiceScreen.kt#L232): `Spacer(Modifier.height(Space.hair))` (`1.dp`) склеивает заголовки и подзаголовки (нужно `Space.xs`).
   - [AddDeckScreen.kt:229](../../app/src/main/java/dev/ikna/ui/decks/AddDeckScreen.kt#L229): `Spacer(Modifier.height(Space.sm))` внутри горизонтального `Row` не работает.

---

## 3. Где в интерфейсе `ikna` прячется «ИИ-слоп» и визуальный разнобой

### 3.1. Избыточные рамки, «коробки внутри коробок» и тени на тёмных темах
- **Тройная обводка в Настройках:** `IknaSettingsGroup` ([SettingsChrome.kt:445-451](../../shared/src/jvmShared/kotlin/dev/ikna/ui/settings/SettingsChrome.kt#L445-L451)) рисует рамку вокруг секции → внутри `IknaSegmentedControl` ([Flat.kt:885,922](../../shared/src/jvmShared/kotlin/dev/ikna/ui/theme/Flat.kt#L885)) рисует рамку на треке И ещё одну рамку на активном сегменте → плюс отдельные обведённые блоки в `DeviceSyncPanel` (`:357, :607, :690`). На тёмных палитрах глубина должна идти от **шага поверхности (fill)**, а не от обводок на каждом уровне.
- **`BrowseFeedCard` раздроблена на 3 отдельные коробки** ([BrowseCard.kt:61-125](../../shared/src/jvmShared/kotlin/dev/ikna/ui/session/BrowseCard.kt#L61-L125)): фраза, перевод и ссылка на источник обведены тремя отдельными `1.dp` рамками вместо одной цельной карточки.
- **Тяжёлая `2.dp` рамка `IknaPanel`** ([Flat.kt:1574](../../shared/src/jvmShared/kotlin/dev/ikna/ui/theme/Flat.kt#L1574)): визуально грубее всего приложения, а в `ShortcutsOverlay` ([Shell.kt:1000](../../desktop/src/main/kotlin/dev/ikna/desktop/Shell.kt#L1000)) ещё и прозрачная (просвечивает фон).
- **Тени на тёмных поверхностях** (выглядят как грязь вместо объёма): [HomeChrome.kt:196,290](../../shared/src/jvmShared/kotlin/dev/ikna/ui/home/HomeChrome.kt#L196), [ProfileStatsCard.kt:1641](../../shared/src/jvmShared/kotlin/dev/ikna/ui/stats/ProfileStatsCard.kt#L1641), [AnchoredAction.kt:94](../../shared/src/jvmShared/kotlin/dev/ikna/ui/theme/AnchoredAction.kt#L94).
- **Утечки скруглений в `ANGULAR`-режиме:** `CircleShape` в [ProfileStatsCard.kt:1936,2144](../../shared/src/jvmShared/kotlin/dev/ikna/ui/stats/ProfileStatsCard.kt#L1936), `CornerRadius(3.dp)` на ячейках 12-недельного графа (`:2018`) и `drawCircle` в `IknaGlyph.PROFILE` ([Flat.kt:183](../../shared/src/jvmShared/kotlin/dev/ikna/ui/theme/Flat.kt#L183)).

### 3.2. Разнобой иконок (`mixed icons`)
- **Экран «О приложении» ([SupportBrandMarks.kt:67-106](../../shared/src/jvmShared/kotlin/dev/ikna/ui/decks/SupportBrandMarks.kt#L67-L106)):** в одном ряду из 5 плиток стоят 3 заполненных GitHub Octicons рядом с 2 тонкими геометрическими контурами (Gmail-конверт и Globe). Нужен единый оптический вес.
- **Плавающая толщина линий в `IknaGlyphIcon` ([Flat.kt:136-533](../../shared/src/jvmShared/kotlin/dev/ikna/ui/theme/Flat.kt#L136-L533)):** от `0.09f` до `0.14f`, плюс duotone-прозрачность в `PALETTE`/`MEMORY` и кустарно нарисованное Canvas-«Aa» (`FONT`).
- **Значок `MULTILINGUAL` в профиле ([ProfileStatsCard.kt:1474-1485](../../shared/src/jvmShared/kotlin/dev/ikna/ui/stats/ProfileStatsCard.kt#L1474-L1485)):** тонкий проволочный глобус на `14dp` рядом с 4 плотными силуэтами.
- **Самописные микро-глифы мимо `IknaGlyphIcon`:** [HotkeySettings.kt:339](../../shared/src/jvmShared/kotlin/dev/ikna/ui/settings/HotkeySettings.kt#L339), [DeckAppearance.kt:138,171](../../shared/src/jvmShared/kotlin/dev/ikna/ui/decks/DeckAppearance.kt#L138), [OnboardingLanguagePicker.kt:110](../../shared/src/jvmShared/kotlin/dev/ikna/ui/onboarding/OnboardingLanguagePicker.kt#L110).

### 3.3. Типографика, регистр и тексты
- **Злоупотребление `PlexMono` + широким трекингом (`1.4–1.6sp`) для обычных слов:** в `IknaSegmentedControl`, `SupportLinkTile`, заголовках `IknaSettingsGroup`, чипах языков в профиле, подписях фонов (`DeckBackgroundSettings.kt:140` даже вручную сбрасывает `letterSpacing = 0.sp`!), статусах `SettingsPane` и тултипах `HomeChrome`. Моноширинный шрифт должен остаться только для чисел, счётчиков, кодов и шорткатов; обычным словам нужен `Geologica`.
- **Хаос ALL CAPS vs Sentence case:** ~190 старых строк зашиты КАПСОМ (`НАГРУЗКА / ВИД / РЕДКОЕ / ЧЕРНИЛА / БИБЛИОТЕКА / ЛОКАЛЬНЫЙ ПРОФИЛЬ`), а новые экраны — спокойным Sentence case. На одном экране рядом соседствуют оба стиля.
- **4 разных стиля заголовков на Android** (`DeckScreen` `titleMedium` vs `AnkiImportScreen` `titleLarge Bold` vs `SettingsScreen` `headlineSmall` без верхнего отступа vs `StatsScreen` `displaySmall` + 24dp). Плюс `FontWeight.Bold` в [AnkiImportScreen.kt:58,100,133](../../app/src/main/java/dev/ikna/ui/anki/AnkiImportScreen.kt#L58) нарушает запрет на `Bold` в `Theme.kt:495`.
- **Аудит строк (проверили `riar-manage`):**
  - `riar-manage` — **не опечатка**, а официальное название твоего алгоритма дозирования нагрузки (`docs/contracts/GOVERNOR.md`, `RiarManage.kt`).
  - **Корявые/калькированные строки, которые стоит поправить:**
    - `StringsRu.kt:947` `"СЛИТЬ ФАЙЛ"` → «Объединить файл»
    - `StringsEn.kt:383` `"OWN"` → `"Custom"`
    - `StringsEn.kt:265,267` `"NOW · GEOLOGICA"` → `"Current · Geologica"`
    - `StringsEn.kt:623` / `StringsRu.kt:428` `"THE MODEL WAY"` / `"СПОСОБ С МОДЕЛЬЮ"` → «Создать с помощью ИИ» / «Generate with AI»
    - `StringsEn.kt:373` / `StringsRu.kt:227` `"RARE"` / `"РЕДКОЕ"` → «Дополнительно» / «Advanced»

### 3.4. Разрывы паритета Desktop ↔ Android
- `SettingsPane.kt:196`: 4-сегментный `ThemeMode` обрезает длинную строку `"КАК В СИСТЕМЕ"` на узком окне (на Android это аккуратная сетка 2×2).
- `AddDeckPane.kt:283,451,461`: часть кнопок ограничена `320.dp`, а часть растянута на все `760.dp`.
- `IknaBrandPatternBackdrop` отсутствует на 3 экранах Android (`DeckSearchScreen`, `AnkiImportScreen`, `VoiceScreen`), хотя на Desktop на тех же экранах есть (`0.72f`).
- `IknaDialog` (`background`) vs `UpdateSheet` / `DesktopUpdateDialog` (`surface`) — разный тон модалок.

---

## 4. Приоритизированная дорожная карта (когда дашь добро на правки)

- **P0 (максимальный эффект сразу):**
  1. Новая система разделителей (`IknaDashedRule` + `IknaEditorialBracket` + очистка списков Каталога и Поиска от 80 орнаментов).
  2. Фикс 4 багов вёрстки: `OnboardingPane` (наложение на кнопки окна + `set.024`), `LocalProfileSettingsCard` (`Row` + стиль группы), `BrowseChrome` (`end = 148.dp` только на Desktop), `SettingsScreen` (отступ индикатора табов и заголовка) + унификация заголовков Android.
- **P1 (снятие «ИИ-слопа» и доводка до блеска):**
  3. Убрать двойные/тройные рамки (`IknaSettingsGroup`, `IknaSegmentedControl`, `BrowseFeedCard`, `IknaPanel` `2.dp` → `1.dp`) и тени на тёмных темах.
  4. Вернуть `Geologica` в обычные подписи вместо широкотрекингового `PlexMono`, выровнять регистр и исправить 5 корявых строк локализации.
  5. Выровнять оптический вес иконок (`SupportBrandMarks`, `IknaGlyphIcon`, `ProfileBadgeEmblem`) и довести `ANGULAR`-режим до 100% без случайных кругов.
  6. Починить 4-сегментный `ThemeMode` на узком Desktop, ширину кнопок `AddDeckPane` и фоновый паттерн на Android.
- **P2 (чистка):**
  7. Удалить 7 мёртвых импортов `IknaRule`, неиспользуемые `RailButton`/`DeckListRow`/`IknaStatsContent`, выровнять тон диалогов.

> **Важно для CI (`check_design_parity.py` / `check_small_viewports.py`):** при реализации сохраняем запрет на Unicode-иконки в строках, точные строки онбординга `onb.001..012` (без `—` в русском), структуру вызовов `SettingsScreen`/`SettingsPane`, `IknaButton` (`38.dp`, `fillWidth = false`) и `PaneChrome` (`headlineSmall`).
