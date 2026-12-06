# Аудит производительности, плавности, батареи и памяти `ikna` (Android + Desktop)

> **Режим:** только аудит (код приложения не изменялся).
> **Охват:** `shared/src/`, `app/src/` (Android Room / Compose / Sherpa-ONNX / AudioTrack), `desktop/src/` (Compose Desktop / Skiko / BundledSQLite / JVM).
> **Инварианты `AGENTS.md`:** все рекомендации сохраняют append-only `reviews`, явные миграции Room со схемами в `app/schemas/`, детерминированный replay/export, изоляцию Browse от FSRS и глобальную память на целевой `chunkId`.

---

## 1. Compose UI, рендеринг и просадки FPS (Android + Desktop)

### 1.1. Бесконечные 60–120 FPS фоновые анимации и лавина draw-вызовов в простое (КРИТИЧНО)
- **Рекомпозиция 60–120 раз/сек в простое:** [MemoryLattice.kt:66-102](../../shared/src/jvmShared/kotlin/dev/ikna/ui/theme/MemoryLattice.kt#L66-L102) — `rememberBackdropPhase` и `rememberSharedBrandPatternPhase` читают `val phase by transition.animateFloat(...)` и возвращают `Float` напрямую (а не `State<Float>`). Это заставляет перекомпозироваться на каждом кадре `IknaBrandPatternBackdrop`, `IknaHomeBackdrop`, `IknaMemoryField` и `IknaLatticePlaceholder`, даже когда пользователь просто читает карточку.
- **Тысячи draw-вызовов и аллокаций на каждый кадр:**
  - `CLASSIC` (`IknaMemoryField`, [MemoryLattice.kt:401-473](../../shared/src/jvmShared/kotlin/dev/ikna/ui/theme/MemoryLattice.kt#L401-L473), шаг `7.dp`): **~16 000 вызовов `drawRect()` + `sin()`** каждый кадр на 1080p Desktop (~2 800 на Android).
  - `DOTS` (`:306-333`, шаг `18.dp`): **~6 400 `drawCircle()` + `sin()`** каждый кадр на Desktop (~1 170 на Android).
  - `EMBLEM` (`IknaBrandPatternBackdrop`, `:130-215`): **~4 100 `drawRect()`/кадр** на Desktop + `floatArrayOf` на каждый кадр, хотя это один повторяющийся тайл `112×104 dp`, который достаточно нарисовать 1 раз в `ImageBitmap`!
  - `WAVES` (`:359-395`): выделяет **4 нативных `Path()` на каждый кадр**.
  - `TONAL` (`:236-259`) и `GLOW` (`:263-276`): пересоздают `Brush` и `listOf(...)` каждый кадр.
- **2–3 одновременные фоновые анимации на Desktop:** [Shell.kt:430-450, 661](../../desktop/src/main/kotlin/dev/ikna/desktop/Shell.kt#L661) крутит `IknaHomeBackdrop` в левой колонке *одновременно* с `IknaBrandPatternBackdrop` в правой панели ([PaneChrome.kt:28](../../desktop/src/main/kotlin/dev/ikna/desktop/PaneChrome.kt#L28)), а в «Внешнем виде» добавляется 3-й живой фон ([DeckBackgroundSettings.kt:125](../../shared/src/jvmShared/kotlin/dev/ikna/ui/settings/DeckBackgroundSettings.kt#L125)).
- **`IknaLatticePlaceholder` (`MemoryLattice.kt:477-531`):** крутит 60fps-анимацию даже при `loading = false` (статичные пустые состояния).

### 1.2. «Мёртвый» `Modifier.iknaSignalFrame` тормозит каждый скролл
- В [SignalFrameFeedback.kt:10-25](../../shared/src/jvmShared/kotlin/dev/ikna/ui/theme/SignalFrameFeedback.kt#L10-L25) внешние рамки отключены (`frameVisible = enabled && inner && focused`, `frameMoving = false`) — **Outer-рамки никогда не видны**.
- Несмотря на это, [SignalFrame.kt:327-489](../../shared/src/jvmShared/kotlin/dev/ikna/ui/theme/SignalFrame.kt#L327-L489) по-прежнему вешает на **каждую** кнопку, строку колоды, чип и плитку:
  - 3 корутины `collectIsHovered/Focused/PressedAsState` (дублируя такие же внутри `Flat.kt` / `DeckList.kt` / `PaletteTiles.kt` → **6–8 корутин на каждый элемент UI**);
  - `GlobalPositionAwareModifierNode`, вызывающий `boundsInRoot()` на каждом кадре скролла даже на Android без мыши;
  - мутацию `outerEntry.boundsInRoot` при прокрутке `LazyColumn`, которая на каждом кадре перерисовывает полноэкранный `SignalFrameOverlay` ([Theme.kt:768](../../shared/src/jvmShared/kotlin/dev/ikna/ui/theme/Theme.kt#L768)), пробегающий по всем записям и везде получающий `alpha == 0f`.

### 1.3. Дёргание карточки и полный teardown дерева на каждом ответе
- **Android ([SessionViewModel.kt:497](../../app/src/main/java/dev/ikna/ui/session/SessionViewModel.kt#L497) + [SessionScreen.kt:136,148](../../app/src/main/java/dev/ikna/ui/session/SessionScreen.kt#L136)):** при каждом ответе `rate()` выставляет `loading = true`, **демонтируя** `SwipeableCard`, `ChunkCard`, `IknaSessionTopBar`, `IknaTodayProgress` и `IknaSessionUndoBar`, а через 10–50 мс собирает всё дерево с нуля.
- **Desktop ([SessionPane.kt:233-268, 324, 474](../../desktop/src/main/kotlin/dev/ikna/desktop/SessionPane.kt#L233-L268)):** `saving` стоит в ключах `LaunchedEffect(..., saving, ...)`. После сохранения ответа (`saving = false`) эффект сразу перезапускается, ставит `inspecting = true` → мигает «Загрузка...» и делает **повторный** `inspectSession(deckId)`.

### 1.4. Штормы рекомпозиций и аллокации в `draw`/`Canvas`
- **Корневая подписка на весь `IknaSettings`** ([MainActivity.kt:62](../../app/src/main/java/dev/ikna/MainActivity.kt#L62), [Shell.kt:216](../../desktop/src/main/kotlin/dev/ikna/desktop/Shell.kt#L216)): любая фоновая запись счётчиков (`bumpSwipe`, `setAnswerMs`, `optimizerRaw`) перекомпозирует корень приложения.
- **Некэшируемые `RoundedCornerShape(...)`** в [Theme.kt:604-649](../../shared/src/jvmShared/kotlin/dev/ikna/ui/theme/Theme.kt#L604-L649): новый объект на каждый вызов в композиции.
- **Аллокации `Path()` / `Brush` в draw-фазе:** [Flat.kt:136-520](../../shared/src/jvmShared/kotlin/dev/ikna/ui/theme/Flat.kt#L136-L520) (`IknaGlyphIcon`), [Flat.kt:1395-1435](../../shared/src/jvmShared/kotlin/dev/ikna/ui/theme/Flat.kt#L1395-L1435) (`IknaChapterBreak`), [CardStack.kt:770-788](../../shared/src/jvmShared/kotlin/dev/ikna/ui/session/CardStack.kt#L770-L788) (`SwipeGlow`), [ProfileStatsCard.kt:363,1151,1434](../../shared/src/jvmShared/kotlin/dev/ikna/ui/stats/ProfileStatsCard.kt#L363).
- **Offscreen alpha-слой в `CardStack.kt:475-482`:** следующая карточка постоянно композируется и рисуется через `graphicsLayer { alpha < 1f }`, хотя в покое скрыта под текущей.
- **Тяжёлая работа в `@Composable` без `remember`:** фильтрация и сортировка каталога в [CatalogScreen.kt:322-427](../../app/src/main/java/dev/ikna/ui/catalog/CatalogScreen.kt#L322) (пересчитывается даже на каждом из 100 тиков прогресса скачивания!), `Phonetics.line(...)` в `SessionScreen`/`SessionPane`, `marked(...)` в `CardStack.kt:675,708`.
- **Весь `ProfileStatsCard` (2 241 строка) в `Column.verticalScroll`** вместо `LazyColumn` ([StatsScreen.kt:212](../../app/src/main/java/dev/ikna/ui/stats/StatsScreen.kt#L212), [StatsPane.kt:66](../../desktop/src/main/kotlin/dev/ikna/desktop/StatsPane.kt#L66)).

---

## 2. База данных, SQLite и блокировки главного потока (Android Room + Desktop BundledSQLite)

### 2.1. Узкие места на каждом ответе по карточке (Per-Answer Jank)
1. **Полный скан + `TEMP B-TREE` таблицы `reviews` внутри write-транзакции на каждом ответе:**
   - [AnswerService.kt:52-64](../../shared/src/jvmShared/kotlin/dev/ikna/data/repo/AnswerService.kt#L52-L64) вызывает `reviewDao.recentGradingTimingRows(...)` **до** проверки `derivedGradingEnabled()`.
   - В [Daos.kt:34-42, 799-805](../../shared/src/jvmShared/kotlin/dev/ikna/data/db/Daos.kt#L799-L805) сортировка `ORDER BY ts DESC, COALESCE(eventId, printf('%020d', id)) DESC LIMIT :limit` **ломает использование индекса `index_reviews_ts`** — SQLite сканирует всю таблицу и строит временное B-дерево на каждый ответ (та же проблема в `lastAnswer`, `recent`, `recentDurations`, `recentOutcomeCounts`, `optimizerHistoryAfter`).
2. **Двойная полная материализация дневного плана из SQLite после каждого ответа:**
   - Android ([SessionViewModel.kt:124-160, 498-531](../../app/src/main/java/dev/ikna/ui/session/SessionViewModel.kt#L124-L160)): вызывает `inspectSession(deckId)` дважды (на `:137` и повторно на `:154`), каждый раз материализуя ВСЕ карточки/чанки/контексты плана (`SessionReader.kt:57`) только чтобы прочитать `observation` и выбросить `plan`!
   - Desktop ([SessionPane.kt:233, 308, 324](../../desktop/src/main/kotlin/dev/ikna/desktop/SessionPane.kt#L308) + [Shell.kt:381-392](../../desktop/src/main/kotlin/dev/ikna/desktop/Shell.kt#L381-L392)): два полных `inspectSession` + на каждый ответ тройной `LEFT JOIN packs × pack_chunks × cards` (`decksWithCounts`) + `remainingByDeck()` + `todayStudySummary()`.
3. **Неиндексируемые предикаты и недостающие индексы (`Entities.kt`, `Daos.kt`):**
   - `(chunkId || ':' || level) NOT IN (:keys)` ([Daos.kt:407, 458-517](../../shared/src/jvmShared/kotlin/dev/ikna/data/db/Daos.kt#L407)) отключает PK `(chunkId, level)` → full scan `cards` (при том что `level = 0` уже зафиксирован в `WHERE`, достаточно `chunkId NOT IN (:ids)` с чанкингом).
   - Отсутствуют составные индексы: `cards(level, inAmnesty, dueAt)`, `pack_chunks(packId, freqRank, chunkId)`, `governor_log(day, ts)` и `governor_log(ts)`, `cards(level, lapses, dueAt)`.
   - В [IknaDatabaseFactory.kt:23-41](../../shared/src/jvmShared/kotlin/dev/ikna/data/db/IknaDatabaseFactory.kt#L23-L41) не заданы `PRAGMA synchronous = NORMAL` (при WAL) и `PRAGMA temp_store = MEMORY` — на Windows NTFS/антивирусе `synchronous = FULL` добавляет 10–40 мс fsync-паузы на каждый ответ.
   - [GovernorSignalReader.kt:95-123](../../shared/src/jvmShared/kotlin/dev/ikna/data/repo/GovernorSignalReader.kt#L95-L123) делает 4 одинаковых запроса `statsDao.lastDays(...)` подряд вместо одного.

### 2.2. Синхронный I/O на Main/UI-потоке и тяжёлая аналитика
- **Android `Speaker.kt` ([Speaker.kt:308-328, 351-373, 414-416](../../app/src/main/java/dev/ikna/voice/Speaker.kt#L308-L328)):** чтение JSON-манифестов, листинг/сортировка до 240 файлов в кэше, удаление кэша и **`MediaPlayer.prepare()`** выполняются синхронно на `Dispatchers.Main.immediate`.
- **Синхронное декодирование баннера и аватара в композиции:** [ProfileStatsCard.kt:267-268, 1057-1058](../../shared/src/jvmShared/kotlin/dev/ikna/ui/stats/ProfileStatsCard.kt#L267) (`BitmapFactory.decodeFile` / `ImageIO.read` прямо в `remember`).
- **`StudyStatsRepository.load()` ([StudyStatsRepository.kt:49-244](../../shared/src/jvmShared/kotlin/dev/ikna/data/repo/StudyStatsRepository.kt#L49)):** загружает **всю таблицу `cards` в RAM** (`classicCardsForProfile()`) + делает 4 полных скана всей таблицы `reviews` за всё время на каждое изменение.
- **Холодный старт:** `deviceSync` объявлен `by lazy`, но форсированно инициализируется в `init` ([AppContainer.kt:197](../../app/src/main/java/dev/ikna/AppContainer.kt#L197), [DesktopContainer.kt:189](../../desktop/src/main/kotlin/dev/ikna/desktop/DesktopContainer.kt#L189)); на Desktop [Main.kt:457-465](../../desktop/src/main/kotlin/dev/ikna/desktop/Main.kt#L457) блокирует открытие окна через `runBlocking { container.install() }`.

---

## 3. Память (RAM), ассеты, звук и фоновые пробуждения CPU

- **Огромные PNG для миниатюрных элементов:**
  - `ikna_reading_cat.png`: `1254×1254` (**~8 МБ RAM/VRAM** с mipmaps) для иконки `64.dp` — на Android декодируется в полном разрешении на UI-потоке ([PlatformTheme.android.kt:38](../../shared/src/androidMain/kotlin/dev/ikna/ui/theme/PlatformTheme.android.kt#L38)).
  - `ikna_wordmark.png` + `ikna_wordmark_accent.png`: `2000×683 × 2` (**10.4 МБ RGBA**) для логотипа `16–18.dp` + дубликат в `app/src/main/res/drawable-nodpi/`.
  - **Нет глобального кэша на Desktop ([PlatformTheme.desktop.kt:56-109](../../shared/src/desktopMain/kotlin/dev/ikna/ui/theme/PlatformTheme.desktop.kt#L56-L109)):** при переключении экранов/сворачивании сайдбара Desktop заново читает PNG из JAR и делает многоступенчатый `downscaleSmooth()` на AWT EDT.
- **Риск OOM при выборе аватара/баннера ([StatsScreen.kt:72,102](../../app/src/main/java/dev/ikna/ui/stats/StatsScreen.kt#L72)):** `BitmapFactory.decodeStream` без `inJustDecodeBounds` + `inSampleSize` — фото 12–50 МП даёт пик **150–300 МБ ARGB_8888** и краш OOM на недорогих телефонах.
- **Жор батареи и задержки в звуках интерфейса:**
  - Android ([PlatformSound.android.kt:84-130](../../shared/src/androidMain/kotlin/dev/ikna/ui/theme/PlatformSound.android.kt#L84-L130)): 3 секунды после каждого клика крутит `Thread.sleep(5)` (**200 пробуждений CPU/сек**) и навсегда удерживает `AudioTrack` (`PERFORMANCE_MODE_LOW_LATENCY`).
  - Desktop ([PlatformSound.desktop.kt:64-78](../../shared/src/desktopMain/kotlin/dev/ikna/ui/theme/PlatformSound.desktop.kt#L64-L78)): открывает и закрывает `AudioSystem.getSourceDataLine` на каждый клик (20–100 мс лага на WASAPI/PipeWire).
- **Нейросеть Sherpa-ONNX (50–300 МБ RAM) никогда не выгружается в фоне:** `Speaker.shutdown()` нигде в `app/` не вызывается (нет обработки `onTrimMemory` / idle-таймаута).
- **Optimaize `LanguageDetector` ([DeckLanguage.kt:9](../../shared/src/jvmShared/kotlin/dev/ikna/data/repo/DeckLanguage.kt#L9)):** после первого импорта навсегда держит ~25 МБ n-gram профилей в JVM-хипе.
- **Холостые пробуждения CPU в `PairedLanTransport.kt` (`:573, 652, 736`):** `Thread.sleep(100)` + `Thread.sleep(250)` = **14 пробуждений CPU/сек** постоянно, пока включена локальная синхронизация.

---

## 4. Приоритизированный план оптимизации (P0 / P1 / P2)

### P0 — Главные победы (плавность, батарея, мгновенные ответы, защита от OOM)
1. **Фоновые анимации (`MemoryLattice.kt`, `PaneChrome.kt`, `Shell.kt`):**
   - Перевести `phase` на `State<Float>` / лямбду внутри `Canvas` (0 рекомпозиций на кадр).
   - Кэшировать `EMBLEM` в один `ImageBitmap` тайл (1 draw-call вместо 4 100), вынести `Path`/`Brush` в `drawWithCache`, ограничить частоту обновления `CLASSIC`/`DOTS` (или паузить неактивный фон на Desktop и в `IknaLatticePlaceholder(loading = false)`).
2. **Мгновенный ответ по карточке без «моргания» (`SessionViewModel.kt`, `SessionPane.kt`, `SessionReader.kt`, `Shell.kt`):**
   - Лёгкий `SessionReader.observePosition()` (без `materialize`) для `rememberOwnAction` + убрать дублирующий вызов в Android и перезапуск эффекта от `saving` на Desktop.
   - Заменить `loading = true` в `SessionViewModel.rate()` на `saving = true` (без демонтажа карточки).
   - Объединить `remainingByDeck()` + `todayStudySummary()` в один проход в `Shell.kt`.
3. **Ускорение SQLite + миграция Room `v14 → v15` (`AnswerService.kt`, `Daos.kt`, `Entities.kt`, `IknaDatabaseFactory.kt`):**
   - Проверять `derivedGradingEnabled()` до запроса `recentGradingTimingRows`.
   - Убрать `COALESCE(eventId, ...)` из `ORDER BY` горячих запросов с `LIMIT` (использовать `index_reviews_ts`) и `(chunkId || ':' || level) NOT IN` → `chunkId NOT IN`.
   - Явная миграция `v14 → v15` (+ `app/schemas/15.json`) с индексами `cards(level, inAmnesty, dueAt)`, `pack_chunks(packId, freqRank, chunkId)`, `governor_log(day, ts)`, `governor_log(ts)` и индексом под `recentGradingTimingRows`.
   - Включить `PRAGMA synchronous = NORMAL` (при WAL) и `PRAGMA temp_store = MEMORY`.
4. **Картинки и OOM (`PlatformTheme.*.kt`, `ProfileStatsCard.kt`, `StatsScreen.kt`):**
   - Уменьшить `ikna_reading_cat.png` (`384×384`) и `ikna_wordmark*.png` (`600×205`, удалить дубль), закэшировать глобально на Desktop.
   - Перенести загрузку аватара/баннера из `remember` в `produceState(Dispatchers.IO)` + 2-проходный `inSampleSize` при выборе фото на Android.
5. **Убрать холостые пробуждения CPU:**
   - Android UI-звуки перевести на `SoundPool` (0 фоновых потоков, 0 удержания AudioTrack); Desktop — переиспользовать открытую `SourceDataLine` с автозакрытием по таймауту.
   - `PairedLanTransport.kt` перевести с `Thread.sleep(100/250)` на `Object.wait` / `Condition.await`.

### P1 — 60/120 FPS полировка и RAM
6. Вырезать «мёртвый» оверхед `SignalFrameOverlay` / `outerFrames` / `onGloballyPositioned` / дублирующих `collectIs*AsState` из `SignalFrame.kt`.
7. Вынести I/O и `MediaPlayer.prepare()` в `Speaker.kt` на `Dispatchers.IO` + выгружать Sherpa-ONNX по `onTrimMemory` / idle-таймеру.
8. Закэшировать `RoundedCornerShape` в `Theme.kt`, обернуть фильтрацию каталога / `Phonetics.line` / `marked` в `remember`, перевести `IknaGlyphIcon` на `drawWithCache`, сделать `deviceSync` по-настоящему `by lazy`, сузить подписку на `IknaSettings` в корне.

### P2 — Глубокие оптимизации
9. Перенести агрегации `StudyStatsRepository.load()` в SQL (не грузить все `cards` в RAM), объединить 4 запроса в `GovernorSignalReader.kt` в 1, ускорить холодный старт Desktop (`Main.kt`), держать `LanguageDetector` через `SoftReference`, перевести `ProfileStatsCard` на `LazyColumn`, вынести `Desktop logLine` в фоновый executor.
