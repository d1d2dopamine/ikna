package dev.ikna.ui.text

val STRINGS_EN: Map<String, String> = mapOf(
    "sync.error.journal_item_too_large" to "A history event is too large for a sync batch. Your history is kept; do not delete it to enable sync. This event needs a larger-item transfer feature.",
    "sync.error.journal_reconciliation" to "The saved sync checkpoint could not be verified. History is kept. Revoke pairing on both devices and review the profiles again; the initial-profile size limit still applies. Do not delete history to reconnect.",
    "sync.error.protocol" to "The apps use incompatible sync versions. Update both devices, then review and approve their profiles again. Your local history is kept.",
    "sync.error.profile_too_large" to "The initial profile exceeds the current limit (48 MiB or 450,000 rows per table). Data is not truncated. Do not delete history to enable sync; larger initial profiles are not supported yet.",
    "sync.error.adoption" to "Profile change could not finish. If the restart screen is shown, close and reopen Ikna. The original database is retained; no automatic fallback is performed.",
    "sync.profile.recover" to "Restore previous database",
    "sync.profile.recovery_confirm" to "I want to restore the previous database and revoke pairing",
    "sync.profile.recovery_scope" to "Restore the previous retained database after restart. Current data remains as the recovery copy. Pairings are revoked. Device settings are not rolled back.",
    "sync.profile.adoption_pending" to "Preparing the selected profile. Do not close Ikna until the restart screen allows it.",
    "sync.profile.adoption_scope" to "Compatible unique decks are preserved. The receiving device switches to a new database after restart. Its original database remains recoverable; device settings and media files stay local.",
    "sync.profile.adoption_counts" to "Selected history: {selected} events. Local active events retained in the recovery database: {archived}.",
    "sync.profile.other_source" to "The other device supplies the learning history.",
    "sync.profile.this_source" to "This device supplies the learning history.",
    "sync.profile.use_other" to "Use learning history from the other device",
    "sync.profile.use_this" to "Use learning history from this device",
    "sync.profile.restart_title" to "Restart required",
    "sync.profile.restart_scope" to "The learning database is closed for a profile change. When the button becomes available, close and reopen Ikna. The previous database is retained for recovery.",
    "sync.profile.close_app" to "Close Ikna",
    "sync.profile.title" to "Review profiles before merging",
    "sync.profile.scope" to "Pairing grants trust. Learning data changes only after both devices approve this exact preview. Device settings and media files remain local.",
    "sync.profile.counts" to "Incoming additions: {decks} decks, {targets} targets, {events} learning events.",
    "sync.profile.conflicts" to "Conflicts: {count}. Matching deck IDs differ, so automatic merge is disabled. You can still choose one device below.",
    "sync.profile.propose_merge" to "Propose merging both histories",
    "sync.profile.local_approved" to "Approved on this device.",
    "sync.profile.confirm" to "Confirm these exact additions. New learning or content changes can invalidate this preview.",
    "sync.profile.approve" to "Approve these changes",
    "sync.profile.wait_remote" to "Waiting for approval on the other device.",
    "sync.profile.applied_wait" to "Applied locally; waiting for the other device to acknowledge.",
    "sync.profile.cancel" to "Cancel proposal",
    "sync.profile.later" to "Later",
    "sync.profile.wait_snapshot" to "Waiting for the other device’s profile preview.",
    "sync.devices" to "Paired devices",
    "sync.devices_scope" to "Saved authorizations, not an online-device list. Exchange times apply only to this foreground session.",
    "sync.device_fingerprint" to "Certificate fingerprint: {fingerprint}",
    "sync.device_address" to "Saved local address: {address}",
    "sync.device_success" to "Last successful exchange this session: {time}",
    "sync.device_no_exchange" to "No completed exchange in this session",
    "sync.device_error" to "The latest exchange attempt failed.",
    "sync.device_revoke_confirm" to "I confirm revoking this device",
    "sync.device_revoke_scope" to "Stops this device’s access here. Already merged history stays; other pairings are preserved. Revoke on the other device too.",
    "sync.device_revoke" to "Revoke this device",
    "sync.reset_warning" to "Resetting also revokes device pairing. To sync again, explicitly start a new history and pair again.",
    "sync.reset_failed" to "Reset did not finish. Check storage and retry; sync remains blocked for safety.",
    "sync.reset_required" to "To start a new sync history, first explicitly reset your learning progress in Settings. The old journal is preserved locally. Nothing is reset automatically.",
    "sync.error.history_mismatch" to "The devices have different history generations. Reset the other device’s sync history before pairing again.",
    "sync.error.content_missing" to "Decks differ between devices. Open profile sync and choose merge or pick one device.",
    "sync.new_history_confirm" to "I agree to start a new sync history",
    "sync.new_history_scope" to "The old journal stays on this device, but is excluded from the new sync history. Reset sync history on the other device too before joining. Old pairings will be rejected.",
    "sync.new_history" to "Start new sync history",
    "sync.reset_blocked" to "Sync is blocked after a history reset so older history cannot return automatically. Start a new sync history to pair again.",

    "sync.title" to "Device sync",
    "sync.enabled" to "Automatic device sync",
    "sync.scope" to "On your local network, while both apps are open. Starts only after you enable sync and pair your devices.",
    "sync.status.off" to "Sync is off",
    "sync.status.unpaired" to "No paired device",
    "sync.status.waiting" to "Waiting for the other device",
    "sync.status.connecting" to "Connecting",
    "sync.status.syncing" to "Syncing history",
    "sync.status.current" to "Last exchange completed",
    "sync.status.error" to "Sync needs attention",
    "sync.last_success" to "Last successful sync: {time}",
    "sync.error.network" to "Could not reach the other device. Keep both apps open on the same local network.",
    "sync.error.invalid" to "This invitation is not valid. Check the complete text.",
    "sync.error.expired" to "This invitation has expired. Create a new one.",
    "sync.error.trust" to "Device trust could not be verified. Pair again using a new invitation.",
    "sync.error.merge" to "Sync did not complete. Make sure both devices are on the same Wi-Fi and open Ikna on both, then try again.",
    "sync.error.unavailable" to "Local sync is unavailable on this device.",
    "sync.consent" to "This is my own trusted device",
    "sync.merge_scope" to "This establishes a trusted connection. Review and approve the profile changes separately before data is merged.",
    "sync.address" to "Local address for the invitation",
    "sync.create" to "Create invitation",
    "sync.invitation_private" to "Secret invitation, valid for 5 minutes. Select and copy it only to your own trusted device.",
    "sync.paste" to "Paste invitation from your other device",
    "sync.pair" to "Pair devices",
    "sync.revoke" to "Disconnect and revoke pairing",

    "backup.001" to "Could not finish saving. Check free space and access to the folder, then try again.",
    "restore.001" to "Could not finish restoring. Check the file and try again.",
	// Напоминание
	"app.001" to "Reminder",
	// Одно напоминание в день, если минимум ещё не сделан
	"app.002" to "One reminder a day, only if the minimum is not done yet",
	// Не удалось прочитать файл
	"font.001" to "Could not read the file",
	// Файл слишком большой для шрифта
	"font.002" to "That file is too large for a font",
	// Не удалось сохранить шрифт
	"font.003" to "Could not save the font",
	// Не удалось сохранить шрифт
	"font.004" to "Could not save the font",
	// Это не файл шрифта
	"font.005" to "That is not a font file",
	// Это коллекция шрифтов .ttc — нужен один шрифт, .ttf или .otf
	"font.006" to "That is a .ttc font collection — a single font is needed, .ttf or .otf",
	// Это веб-шрифт .woff — Android его не читает, нужен .ttf или .otf
	"font.007" to "That is a .woff web font — Android cannot read it, use .ttf or .otf",
	// Это не файл шрифта
	"font.008" to "That is not a font file",
	// Файл шрифта повреждён
	"font.009" to "The font file is damaged",
	// Файл шрифта обрезан
	"font.010" to "The font file is truncated",
	// Файл шрифта обрезан
	"font.011" to "The font file is truncated",
	// В шрифте нет таблицы символов
	"font.012" to "The font has no character table",
	// В шрифте нет самих букв
	"font.013" to "The font has no letters in it",
	// Своя колода
	"deckrepo.001" to "Your own deck",
	// Статистика
	"stats.a11y.activity" to "Days with a session: {active} of {total}.",
    "stats.a11y.hours" to "Strongest observed hour: {hours}",
    "stats.a11y.hour" to "{hour}: {percent}% recalled; reviews: {answers}.",
    "stats.a11y.small_sample" to "Small sample.",
    "stats.a11y.forecast_day" to "Next {days} days, starting tomorrow. Scheduled reviews: {reviews}.",
    "stats.a11y.no_data" to "No data yet.",
    "stats.export" to "Download statistics", "stats.period" to "Period", "stats.format" to "Format", "stats.all" to "All history", "stats.save" to "Save", "stats.next" to "Next review", "stats.recall_sample" to "Too few repeat answers to summarize recall.", "stats.001" to "Profile",
	// ПОСЛЕДНИЕ 30 ДНЕЙ
	"stats.002" to "LAST 30 DAYS",
	// Каждая метка — день с занятием, справа сегодня. Пропуск ничего не обнуляет и не обрывает:
	"stats.003" to "Each mark is a day with a session, today on the right. A skip zeroes nothing and breaks nothing: there is no streak here, nothing to break.",
	// НОРМА ДНЯ
	"stats.004" to "HISTORY",
	// Карточек в день. Посчитано по твоим последним дням, пересчитывается само.
	"stats.005" to "PHRASES IN STUDY",
	// Ориентир на первые дни, а не измерение. Свою цифру посчитаю, когда наберётся хотя бы три д
	"stats.006" to "ANSWERS · 30 DAYS",
	// СЛОВ В ПАМЯТИ
	"stats.007" to "ACTIVE DAYS · 30",
	// ОТВЕЧЕНО СЕГОДНЯ
	"stats.008" to "A target appears here after its first real answer. Targets and answers are all-time; active days are for the last 30 days. This is a record, not a quota.",
	// Слова считаются отдельно от чанков: одно слово встречается в разных фразах и держится креп
	"stats.009" to "Words are counted apart from chunks: one word appears in different phrases and holds on better than any of them.",
	// ВЕРНЁТСЯ ЗА 14 ДНЕЙ
	"stats.010" to "UPCOMING REVIEWS",
	// Сколько карточек подошлёт по сроку. Если где-то вырастает гора — новые чанки в те дни доба
	"stats.011" to "Forecast from the current schedule for the next 14 days. It changes after new answers; it is neither a promise nor a daily quota.",
	// УДЕРЖАНИЕ
	"stats.012" to "RETENTION",
	// Нужно хотя бы 20 повторений, чтобы это была цифра, а не догадка. Сейчас их
	"stats.013" to "At least 20 reviews are needed for this to be a figure rather than a guess. So far there are ",
	// Из
	"stats.014" to "Of ",
	//  повторений за месяц вспомнилось
	"stats.015" to " reviews this month, recalled ",
	// %. Считаются только повторения — первую встречу забыть нельзя.
	"stats.016" to "%. Only reviews count — a first meeting cannot be forgotten.",
	// Расписание метит примерно в 90%. Ниже 80% — интервалы для тебя длинноваты. Нагрузка подстр
	"stats.017" to "The schedule aims at about 90%. Below 80% means the current intervals may be too long; the scheduler will adapt the next intervals from new answers. This is about the schedule, not about you.",
	// Расписание метит примерно в 90%. Выше 95% — повторов больше, чем нужно: память выдержала б
	"stats.018" to "The schedule aims at about 90%. Above 95% means the intervals may be shorter than necessary. The scheduler will adapt from later answers; there is no need to chase the percentage.",
	// Расписание метит примерно в 90%, и сейчас всё в этом коридоре. Трогать ничего не надо.
	"stats.019" to "The schedule aims at about 90%; the current observations are inside that corridor — the intervals are well chosen. This is a measurement, not a target.",
	// МИНУТ СЕГОДНЯ
	"stats.020" to "MINUTES TODAY",
	// ЗА НЕДЕЛЮ
	"stats.021" to "THIS WEEK",
	// Считается только время с карточкой на экране: паузы, когда телефон отложен, сюда не попада
	"stats.022" to "Only time with a card on screen counts: pauses with the phone put down do not get in here. One card takes you about ",
	//  сек.
	"stats.023" to " sec.",
	// Считается только время с карточкой на экране: паузы, когда телефон отложен, сюда не попада
	"stats.024" to "Only time with a card on screen counts: pauses with the phone put down do not get in here.",
	// КОГДА ИДЁТ ЛУЧШЕ
	"stats.025" to "WHEN RECALL GOES BETTER",
	// Лучше всего вспоминается около
	"stats.026" to "From the observed reviews, recall is strongest around ",
	// . Это не приказ заниматься именно тогда — просто в этот час тебе дешевле, и напоминание ра
	"stats.027" to ". This is an observation, not a recommendation to study at that hour.",
	// Пока рано выделять час: нужно хотя бы 12 повторений внутри одного часа. Бледные столбики —
	"stats.028" to "Too early to name an hour: at least 12 reviews are needed in each of three different hours. Until then this block waits for evidence instead of inventing a “best time”.",
	// НЕ ДЕРЖИТСЯ
	"stats.029" to "WORTH STRENGTHENING",
	// Пока таких нет: ничего не забывалось по четыре раза и больше.
	"stats.030" to "None so far. Targets forgotten four times or more will appear here.",
	// Справа — сколько раз фраза забывалась. Это про фразу, а не про тебя: обычно она слишком дл
	"stats.031" to "On the right: how many times the target was forgotten. This is a signal about the target or its context, not a score for you.",
"stats.033" to "TOMORROW",
	// СЕГОДНЯ
	"stats.032" to "+1",
	// Не удалось открыть файл
	"set.001" to "Could not open the file",
	// Не удалось открыть файл
	"set.002" to "Could not open the file",
	// Шрифт применён:
	"set.003" to "Font applied: ",
	// Без разрешения на уведомления напоминание не придёт
	"set.004" to "Without permission for notifications the reminder will not arrive",
	// Файл настроек повреждён
	"set.005" to "The settings file is damaged",
	// Настройки восстановлены
	"set.006" to "Settings restored",
	// Настройки восстановлены. Шрифт «
	"set.007" to "Settings restored. The font «",
	// » нужно выбрать заново — сам файл шрифта твой, и в бэкап он не кладётся.
	"set.008" to "» has to be picked again — the font file is yours, and it is not put into the backup.",
	// Добавлено ответов:
	"set.009" to "Answers added: ",
	//  · пересчитано
	"set.010" to " · recalculated ",
	//  · пропущено
	"set.011" to " · skipped ",
	// Настройки
	"set.012" to "Settings",
	// Нагрузка
	"set.013" to "Load",
	// Сколько повторений в день считать нормой. От этого зависит, сколько новых чанков придёт за
	// АВТО
	"set.015" to "AUTO",
	// РУЧНОЙ
	"set.016" to "MANUAL",
	// СЕЙЧАС ·
	"set.017" to "CURRENT · ",
	// КАРТОЧЕК В ДЕНЬ
	"set.018" to "CARDS A DAY",
	// Вид
	"set.019" to "Look",
	// Анимации
	"set.020" to "Animations",
	// Карточки улетают, конец дня с анимацией
	// Вибрация
	"set.022" to "Vibration",
	// Короткий отклик на свайп
	// Язык
	"set.024" to "Language",
	// Язык самого приложения. На колоды он не влияет: переводы в карточках остаются такими, каки
	// Озвучка
	"set.026" to "Speech",
	// Говорит движок синтеза речи, который уже стоит на телефоне. Ничего не скачивается и ничего
	"set.027" to "The engine already on the phone speaks. Nothing is downloaded, nothing goes to the network.",
	// Читать вслух
	"set.028" to "Read aloud",
	// Значок звука появляется только там, где он не выдаёт ответ
	"set.029" to "The sound mark appears only where it does not give the answer away",
	// смотрю, что есть на телефоне…
	"set.030" to "looking at what the phone has…",
	// На телефоне нет движка синтеза речи. Подойдёт любой офлайновый — например RHVoice или Sher
	"set.031" to "There is no speech engine on the phone. Any offline one will do — RHVoice or SherpaTTS from F-Droid, for example. Come back here after installing it.",
	// НАСТРОЙКИ СИНТЕЗА РЕЧИ
	"set.032" to "SPEECH ENGINE SETTINGS",
	// Не нашёл этот раздел в настройках телефона
	"set.033" to "Could not find that section in the phone settings",
	// Движок есть, но офлайн-голосов для этих языков в нём нет. Их надо доставить — один раз, и
	"set.034" to "There is an engine, but it has no offline voices for these languages. They have to be fetched — once, and after that they work without the network.",
	// ДОУСТАНОВИТЬ ГОЛОСА
	"set.035" to "INSTALL VOICES",
	// Движок не умеет докачивать голоса сам — посмотри в его настройках
	"set.036" to "The engine cannot fetch voices by itself — look in its own settings",
	// офлайн-голосов для этого языка нет
	"set.037" to "no offline voices for this language",
	// ПО УМОЛЧАНИЮ
	"set.038" to "DEFAULT",
	// Первый звук после запуска может задуматься на пару секунд — движок просыпается. Следующая
	"set.039" to "The first sound after launch may take a second - the engine is waking up.",
	// Шрифт
	"set.040" to "Font",
	// Свой .ttf или .otf для текста карточек и заголовков. Служебные подписи остаются моноширинн
	"set.041" to "Geologica is Ikna’s main face. You can switch to the system face or pick your own .ttf/.otf; files are checked before use.",
	// СЕЙЧАС · СИСТЕМНЫЙ
	"set.042" to "CURRENT · GEOLOGICA",
	// СЕЙЧАС ·
	"set.043" to "CURRENT · ",
	// ВЫБРАТЬ ФАЙЛ
	"set.044" to "PICK A FILE",
	// СБРОСИТЬ
	"set.045" to "RESET",
	// Вернул системный шрифт
	"set.046" to "Geologica is back",
	// Напоминание
	"set.047" to "Reminder",
	// Одно в день, и только если минимум ещё не сделан. Никаких серий и укоров.
	// Напоминать
	"set.049" to "Remind me",
	// в
	"set.050" to "at ",
	// выключено
	"set.051" to "off",
	// Данные
	"set.052" to "Data",
	// Журнал ответов — единственное, что нельзя восстановить. Всё остальное считается из него за
	"set.053" to "The answer log is the only thing that cannot be restored. Everything else is recomputed from it.",
	// Авто-выгрузка раз в неделю
	"set.054" to "Auto-export once a week",
	// В папку Документы/ikna
	"set.055" to "Into the Documents/ikna folder",
	// ВЫГРУЗИТЬ
	"set.056" to "EXPORT",
	// Не удалось сохранить файл
	"set.057" to "Could not save the file",
	// Настройки сохранены. Журнал пока пуст — выгружать нечего.
	"set.058" to "Settings saved. The log is still empty — there is nothing to export.",
	// Журнал и настройки сохранены в Документы/ikna
	"set.059" to "Log and settings saved to Documents/ikna",
	// ВОССТАНОВИТЬ
	"set.060" to "RESTORE",
	// Перерывы
	// Настраивать нечего и включать нечего. Приложение смотрит, сколько ты реально занимался, и
	// Редкое
	"set.063" to "Advanced",
	// То, что нужно раз в год или ни разу. Спрятано не потому, что сложно, а чтобы не нажать слу
	// СКРЫТЬ
	"set.065" to "HIDE",
	// ПОКАЗАТЬ
	"set.066" to "SHOW",
	// ПЕРЕСЧИТАТЬ СЛОЙ СЛОВ
	"set.067" to "REBUILD THE WORD LAYER",
	// Слой слов пересчитан по журналу
	"set.068" to "Word layer rebuilt from the log",
	// ТЕХНИЧЕСКИЙ ЭКРАН
	"set.069" to "TECHNICAL SCREEN",
	// НАЧАТЬ ЗАНОВО
	"set.070" to "START OVER",
	// Стереть всё
	"set.071" to "Erase everything",
	// Полный сброс: карточки, сроки, статистика, настройки, установленные колоды и журнал ответов. Приложение ста
	"set.072" to "Cards, dates, statistics, settings, the installed decks and the answer log all go. The log is exported to Documents/ikna first. Saved recovery profiles and unfinished transfer databases are also erased; the automatic export covers only the current profile.",
	// ТОЧНО СТЕРЕТЬ ВСЁ
	"set.073" to "REALLY ERASE EVERYTHING",
	// СТЕРЕТЬ ДАННЫЕ
	"set.074" to "ERASE THE DATA",
	// Нажми ещё раз, если правда стереть. Отмены не будет.
	"set.075" to "Press again if you really mean it. There will be no undo.",
	// второе нажатие стирает сразу
	"set.076" to "the second press erases at once",
	// нажать надо дважды
	"set.077" to "it takes two presses",
	// Начать заново?
	"set.078" to "Start over?",
	// Сроки карточек, статистика и слой слов обнулятся. Журнал ответов останется — из него можно
	"set.079" to "Card dates, statistics and the word layer will be zeroed. The answer log stays — everything can be brought back from it with the «Restore» button.",
	// НАЧАТЬ ЗАНОВО
	"set.080" to "START OVER",
	// Статистика обнулена
	"set.081" to "Statistics zeroed",
	// ОТМЕНА
	"set.082" to "CANCEL",
	// ФОН
	"set.083" to "BACKGROUND",
	// ТЕКСТ
	"set.084" to "TEXT",
	// ПРИГЛУШЁННЫЙ
	"set.085" to "MUTED",
	// АКЦЕНТ
	"set.086" to "ACCENT",
	// КОНТРАСТ · ТЕКСТ
	"set.087" to "CONTRAST · TEXT ",
	//   ·  ПРИГЛУШЁННЫЙ
	"set.088" to "  ·  MUTED ",
	//   ·  АКЦЕНТ
	"set.089" to "  ·  ACCENT ",
	// что-то из этого плохо читается на своём фоне — цвет всё равно применён
	"set.090" to "something here reads badly on its own background — the colour is applied anyway",
	// НАГРУЗКА
	"set.091" to "LOAD",
	// ВИД
	"set.092" to "LOOK",
	// ЯЗЫК
	"set.093" to "LANGUAGE",
	// ОЗВУЧКА
	"set.094" to "SPEECH",
	// ШРИФТ
	"set.095" to "FONT",
	// НАПОМИНАНИЕ
	"set.096" to "REMINDER",
	// ДАННЫЕ
	"set.097" to "DATA",
	// РЕДКОЕ
	"set.098" to "ADVANCED",
	// КАК В СИСТЕМЕ
	"set.099" to "SYSTEM",
	// РУССКИЙ
	"set.100" to "РУССКИЙ",
	// ТЁМНАЯ
	"set.101" to "DARK",
	// СВЕТЛАЯ
	"set.102" to "GREY",
	// СВОЯ
	"set.103" to "CUSTOM",
	// шрифт
	"set.110" to "font",
	// ПАЛИТРА
	"set.114" to "PALETTE",
	// Цвет самого приложения. Светлая и тёмная версии — это одна палитра при разном освещении, а не две разные темы.
	// УГОЛЬ
	"set.116" to "EMBER",
	// БИБЛИОТЕКА
	"set.117" to "LIBRARY",
	// ЧЕРНИЛА
	"set.118" to "INK",
	// СЛИВА
	"set.119" to "PLUM",
	// НОЛЬ
	"set.120" to "ZERO",
	// НЕЙТРАЛЬНАЯ
	"set.121" to "COFFEE",
	// РОЗА
	"set.125" to "ROSE",
	// ИНЕЙ
	"set.126" to "FROST",
	// ФОСФОР
	"set.127" to "PHOSPHOR",
	"set.141" to "ULTRAVIOLET",
	"set.142" to "LAGOON",
	"set.143" to "Moss",
	// ОСВЕЩЕНИЕ
	"set.122" to "LIGHTING",
	"set.128" to "ALL LANGUAGES",
	"set.130" to "Phone voice",
	"set.131" to "Reads the languages no model of yours reads",
	"set.132" to "Speak every time",
	"set.133" to "A card reads itself every time it comes up",
	"set.134" to "A card reads itself only at first contact",
	"set.135" to "Cards taken out of rotation: ",
	"set.136" to "Put them back",
	"set.137" to "The cards are back",
	"set.138" to "Updates",
	"set.139" to "The app is installed from a file, so nothing but the app itself can tell you a newer one exists.",
	"set.140" to "UPDATE",
	// БЕТА
	"set.123" to "BETA",
	// Пока в бете и по умолчанию выключено: как звучит голос, решает движок на телефоне, а плохой голос хуже тишины.
	"set.124" to "In beta and off by default: how the voice sounds is decided by the engine on the phone, and a bad voice is worse than silence.",
	// ← НАЗАД
	"dbg.001" to "BACK",
	// ВЫГРУЗИТЬ ЖУРНАЛ ОТВЕТОВ
	"dbg.002" to "EXPORT THE ANSWER LOG",
	// Файл: Документы/ikna/
	"dbg.003" to "File: Documents/ikna/",
	// Не удалось сохранить файл
	"dbg.004" to "Could not save the file",
	// ПЕРЕСЧИТАТЬ СЛОЙ СЛОВ
	"dbg.005" to "REBUILD THE WORD LAYER",
	// Слой слов пересчитан
	"dbg.006" to "Word layer rebuilt",
	// ПЕРЕСОБРАТЬ ПЛАН ДНЯ
	"dbg.007" to "REBUILD TODAY'S PLAN",
	// План на сегодня пересобран
	"dbg.008" to "Today's plan rebuilt",
	// Решения регулятора по дням
	"dbg.009" to "Governor decisions by day",
	//   новых=
	"dbg.010" to "  new=",
	//   к повтору=
	"dbg.011" to "  due=",
	//   прогноз3д=
	"dbg.012" to "  forecast3d=",
	//   долг=
	"dbg.013" to "  backlog=",
	//   точность=
	"dbg.014" to "  accuracy=",
	//   запас=
	"dbg.015" to "  headroom=",
	// Не получилось прочитать ни одной строки
	"deck.001" to "Could not read a single line",
	// Добавлено чанков:
	"deck.002" to "Chunks added: ",
	// , пропущено
	"deck.003" to ", skipped ",
	// Колоды
    "deck.background_title" to "Deck screen background",
    "deck.background_classic" to "Default",
    "deck.background_tonal" to "Gradient",
    "deck.background_solid" to "Solid",
    "deck.background_glow" to "Glow",
    "deck.background_grid" to "Grid",
    "deck.background_emblem" to "Emblem",
    "deck.background_dots" to "Dots",
    "deck.background_diagonal" to "Lines",
    "deck.background_waves" to "Waves",
    "deck.background_anim" to "Animate deck background",
    "set.ui_sounds" to "Interface sounds",
    "set.app_icon" to "APP ICON",
    "set.app_icon_match" to "Match palette",
    "set.app_icon_hint_android" to "Home-screen icon updates when you leave the app.",
    "set.app_icon_hint_desktop" to "Updates the window and taskbar icon while Ikna is open.",
    "support.description" to "Flashcards for languages and other subjects.",
    "support.changelog" to "What’s new",
    "support.repo" to "GitHub",
    "support.issue" to "Issues",
    "support.mail" to "Gmail",
    "support.author" to "Profile",
    "support.site" to "Website",
    "support.open_failed" to "Could not open the link.",
    "deck.empty_title" to "No decks yet",
    "mcp.001" to "Connect via Ikna MCP",
    "mcp.002" to "An AI agent prepares cards and decks through the local ikna_mcp.py server, previews a sample, and saves a ready file to your staging folder.",
    "mcp.003" to "Copy MCP config",
    "mcp.004" to "MCP config copied",
    "mcp.005" to "Open file from MCP folder",
    "mcp.006" to "MCP guide",
    "mcp.007" to "Staging folder: ",
    "mcp.008" to "Replace the placeholders with your Python venv path (with the mcp package) and tools/ikna_mcp.py path.",
    "support.pillar_local_title" to "Local-first and offline",
    "support.pillar_local_body" to "Decks, review history, and schedules stay on your device and work without internet.",
    "support.pillar_private_title" to "No accounts or tracking",
    "support.pillar_private_body" to "No sign-in, telemetry, ads, or artificial daily streaks.",
    "support.pillar_engine_title" to "FSRS-6 and riar-manage",
    "support.pillar_engine_body" to "Intervals adapt to your memory while a finite daily plan prevents burnout.",
	"deck.panel_show" to "Show decks", "deck.panel_hide" to "Hide decks", "support.title" to "About Ikna", "support.body" to "If you like Ikna, star the official repository on GitHub. Have an idea, found a bug, or noticed something missing? Open an issue or send an email. Your feedback helps shape what gets fixed and built next.", "deck.hidden" to "Hidden cards", "deck.restore_card" to "Restore card", "deck.language_unknown" to "Undetermined or mixed", "deck.004" to "Decks",
	// Пока ни одной колоды. Плюс сверху добавит файл .jsonl.
	"deck.005" to "No decks yet. The plus at the bottom has the AI prompt and a place to paste.",
	// читаю файл…
	"deck.006" to "reading the file…",
	// СЕГОДНЯ
	"today.return" to "You can pick up where you left off.", "today.start" to "Start studying", "today.resume" to "Continue studying", "today.deck_change_failed" to "Could not update the deck. Try again.", "today.reviews" to "Only reviews today.", "deck.007" to "TODAY",
	// ничего не ждёт
	"deck.008" to "nothing waiting",
	// сегодня
	"deck.009" to "today ",
	// на сегодня нет
	"deck.010" to "nothing for today",
	// введено
	//  из
	//  · знаешь
	// карточек
	"deck.014" to "cards",
	// карточка
	"deck.015" to "card",
	// карточки
	"deck.016" to "cards",
	// карточек
	"deck.017" to "cards",
	"deck.018" to " · <1 min",
	"deck.019" to " min",
	"add.001" to "New deck",
	"add.002" to "A deck is plain text. One line is one card: a phrase, a sentence containing it, and the translation, separated by |.",
	"add.003" to "Copy the prompt and send it to any AI.",
	"add.004" to "Tell it the language and the topic: “Polish, cooking, 100 cards”.",
	"add.005" to "Copy the whole answer, or save it as a file.",
	"add.006" to "Come back here and paste the text, or pick the file.",
	"add.007" to "Copy the prompt",
	"add.008" to "Save the prompt as a file",
	"add.009" to "Prompt copied",
	"add.010" to "Prompt saved",
	"add.011" to "Could not save the prompt",
	"add.012" to "Paste the deck lines here",
	"add.013" to "Paste an example",
	"add.014" to "Add from text",
	"add.015" to "Pick a file",
	"add.016" to "PHRASE | SENTENCE CONTAINING IT | TRANSLATION",
	"add.017" to "reading…",
	"add.018" to "That file is too large for a deck",
	"add.019" to "Could not read the file",
	"add.020" to "Paste the text first",
	"add.text_already_installed" to "This deck is already installed.",
	"add.021" to "Cards added: ",
	"add.022" to ", lines skipped: ",
	"add.023" to "Line ",
	"add.024" to " — ",
	"add.025" to "No line could be used",
	"add.026" to "Done",
	"add.ai_scheduled" to "New cards will enter through your daily plan.",
	"add.027" to "get used to|It takes a while to get used to the noise.|to get accustomed\nkeep an eye on|Can you keep an eye on my bag?|to watch over",
	"add.028" to "Example pasted",
	"add.029" to "Clear",
	"add.030" to "My deck",
	"add.031" to "the line is not three parts",
	"add.032" to "an empty field",
	"add.033" to "the phrase is not in the sentence",
	"add.034" to "the line is too long",
	"add.035" to "that phrase was already used",
	"share.001" to "share",
	"share.002" to "Send deck",
	"share.003" to "could not share",
	"share.004" to "this deck has nothing to send yet",
	// Экран одной колоды
	"dp.001" to "In use",
	"dp.002" to "Switched off",
	"dp.003" to "Deck language",
	"dp.004" to "Used for the voice. An imported deck takes its language from its cards - change it here if that is wrong.",
	"dp.005" to "no voice",
	"dp.006" to "Send deck",
	"dp.007" to "Delete deck",
	"dp.008" to "Tap again if you really mean it",
	"dp.009" to "The cards of this deck and their schedule go. The answers stay in the statistics — that log is never rewritten.",
	"dp.010" to "Add cards",
	"dp.011" to "Adding…",
	"dp.013" to "Deck name",
	"dp.014" to "Pronunciation",
	"dp.015" to "How the phrase sounds. English spelling is readable to almost anyone; IPA is exact.",
	"dp.016" to "English",
	"dp.017" to "IPA",
	"dp.018" to "Off",
	"dp.019" to "No line is shown",
	"dp.020" to "Overview",
	"add.036" to "how this works",
	"add.037" to "hide",
	"add.038" to "Language to study",
	"add.040" to "What to ask the model for",
	"add.041" to "How many cards",
	"add.042" to "Language of the meanings",
	"add.043" to "starting out",
	"add.044" to "can hold a conversation",
	"add.045" to "fluent",
	"add.046" to "Level",
	"add.047" to "Topic or situation",
	"add.048" to "for example, cafés and ordering food",
	"add.049" to "The answers go into the prompt itself, so there is nothing left to type into the chat.",
	"add.050" to "Worth checking, lines: ",
	"add.051" to "the meaning repeats the term itself",
	"add.052" to "a hedged wording",
	"add.053" to "this meaning already appeared above",
	"add.054" to "has numbers — check them against the source",
	"add.055" to "What is being learned",
	"add.056" to "a language",
	"add.057" to "a subject",
	"add.058" to "A subject deck is not read aloud and never asks you to speak — only to recognise and to recall.",
	"add.059" to "some background",
	"add.060" to "Subject and section",
	"add.061" to "for example, neuroscience, synaptic plasticity",
	"add.062" to "Language of the cards",
	"add.063" to "Paste from clipboard",
	"add.064" to "The clipboard has no text",
	"add.065" to "lines",
	"add.066" to "characters",
	"add.067" to "SHOW THE TEXT",
	"add.068" to "HIDE THE TEXT",
	"add.069" to "and more lines: ",
	"add.070" to "the line breaks were lost on the way in, and this line could not be put back. Press “paste from clipboard”: a keyboard cuts large pastes short",
	"add.071" to "The text was longer than the limit and was cut. Split the deck in two.",
	"add.072" to "If there is no ready-made deck",
	"add.073" to "The optional way: ask a model to write a deck. What comes back has to be read by eye.",
	"add.074" to "GENERATE WITH AI",
	// тап в любом месте
	"card.new" to "New card", "card.review" to "Review", "card.reveal" to "Show answer", "card.002" to "tap anywhere",
	// ← НЕ ЗНАЮ
	"card.003" to "DON'T KNOW",
	// ЗНАЮ →
	"card.004" to "KNOW",
	// секунду…
	"sess.001" to "one moment…",
	// знакомство
	// МИНИМУМ СДЕЛАН
	"sess.003" to "MINIMUM DONE",
	// Колода пройдена
	"sess.004" to "Deck finished",
	// На сегодня всё
	"sess.005" to "That is all for today",
	// Сегодня карточек нет
	"sess.006" to "No cards today",
	// Повторять больше нечего — остальное ещё не подошло по сроку
	"sess.007" to "Nothing left to review — the rest is not due yet",
	// ПРОВЕРИТЬ ЕЩЁ РАЗ
	"sess.008" to "CHECK AGAIN",
	// ЕЩЁ НЕМНОГО  +5
    "finish.introduced.1" to "You’ve seen every phrase in this deck. They’ll come back on schedule.",
    "finish.introduced.2" to "Every phrase has been introduced. Familiar cards will return for review.",
    "finish.introduced.3" to "The first pass through this deck is complete. The next reviews are scheduled.",
    "finish.introduced.4" to "You’ve reached the end of the new material. Reviews will fill the queue from here.",
    "finish.soon.1" to "The next review is close. There’s time for a short break.",
    "finish.soon.2" to "The queue is paused until the next review.",
    "finish.soon.3" to "There’ll be another card to review soon.",
    "finish.soon.4" to "It’s quiet for now. The next review is already scheduled.",
    "finish.night.1" to "This is a good stopping point for tonight. The reviews will wait.",
    "finish.night.2" to "There’s nothing due right now. You can wrap up for the evening.",
    "finish.night.3" to "The queue is quiet for the night. Continue when reviews are due.",
    "finish.night.4" to "You’ve reached the end of what’s available right now. Take a break.",
    "finish.return.1" to "A small step is enough on your way back. More reviews will arrive on schedule.",
    "finish.return.2" to "Take the return at your own pace. The queue is clear for now.",
    "finish.return.3" to "This can be a short first session back. The next reviews will arrive on their own.",
    "finish.return.4" to "Pause here. Pick up with whatever is due when you return.",
    "finish.done.1" to "The queue is clear for today. You can get on with your day.",
    "finish.done.2" to "The available reviews are done. It’s a good time to pause.",
    "finish.done.3" to "Today’s cards are handled. The queue will fill again on schedule.",
    "finish.done.4" to "Today’s work is done. The next phrases can wait their turn.",
    "finish.waiting.1" to "There are no cards due right now.",
    "finish.waiting.2" to "The queue is empty for now. Cards will return on schedule.",
    "finish.waiting.3" to "There’s time to do something else until the next reviews are due.",
    "finish.waiting.4" to "This session is paused until the next review.",
	"sess.009" to "A BIT MORE  +5",
	// только повторения, новые чанки от этого не добавятся
	"sess.010" to "five more review cards; ordinary lesson rules apply",
	// этот ответ отменить уже нельзя
	"sess.011" to "this answer can no longer be undone",
	// ответ записан
	"sess.012" to "answer recorded",
	// ОТМЕНИТЬ
	"sess.013" to "UNDO",
	// ОК
	"sess.014" to "OK",
	// узнать
	"sess.015" to "recognise",
	// План дня закрыт. Новые чанки придут сами завтра.
	"sess.018" to "The day's plan is closed. New chunks will come by themselves tomorrow.",
	// Первый день — берём совсем немного.
	"sess.019" to "First days take very little. That is a warm-up, not a quota: the plan grows as history builds.",
	// Всё повторено, срок следующих ещё не наступил.
	"sess.020" to "Everything is reviewed, the next ones are not due yet.",
	// Повторений впереди и так много — новые слова подождут.
	"sess.021" to "There are plenty of reviews ahead already — new words will wait.",
	// Сначала разбираем накопившееся, потом новое.
	"sess.022" to "Only the most useful reviews today; new material returns when there is room.",
	// После перерыва сначала разогрев на старом.
	"sess.023" to "Welcome back. We will start with one short, familiar step.",
	// Неделя вышла тихая — новое подождёт, сроки уже сдвинуты, долгов нет.
	"sess.024" to "A quiet week — new material can wait; the dates have already adapted.",
	// Для новых чанков поздно — познакомимся утром, повторения на месте.
	"sess.025" to "Too late for new chunks — we will meet them in the morning, reviews stay.",
	// Пока старое не закрепится — без новых.
	"sess.026" to "Until the old settles — no new ones.",
	// Режим возвращения: несколько коротких дней, без долгов.
	"sess.027" to "Welcome back. The plan has already adapted to your rhythm. Today is one short, finite step. Continue from where you are now.",
	// Добавлю хотя бы один новый чанк, чтобы не стоять на месте.
	"sess.028" to "I will add at least one new chunk so we do not stand still.",
	// Новых чанков здесь больше нет — все уже знакомы. Повторения продолжат приходить по срокам,
	"sess.029" to "There are no new chunks here any more — all of them are familiar. Reviews will keep coming on their dates, and new material needs one more deck.",
	// следующие — сегодня в
	"sess.030" to "next — today at ",
	// следующие — завтра в
	"sess.031" to "next — tomorrow at ",
	// следующие — через
	"sess.032" to "next — in ",
	// дней
	"sess.033" to "days",
	// день
	"sess.034" to "day",
	// дня
	"sess.035" to "days",
	// дней
	"sess.036" to "days",
	//  · <1 МИН
	"sess.037" to " · <1 MIN",
	//  МИН
	"sess.038" to " MIN",
	// карточек
	"sess.039" to "cards",
	// карточка
	"sess.040" to "card",
	// карточки
	"sess.041" to "cards",
	// карточек
	"sess.042" to "cards",
	"sess.043" to "Yesterday ran long — today is a lighter day, with nothing new in it.",
	"sess.044" to "MARK AS WRONG",
	"sess.045" to "Taken out of rotation. The mistake was not written into your statistics.",
	"sess.046" to "the term",
	// Это ikna.
	"onb.001" to "This is",
	// Я сделал ikna, потому что современный рынок SRS-приложений в основном формируют команды маркетологов, которым не важно, сколько удаётся выучить и насколько эффективно проходит обучение. Ещё одна причина в том, что сейчас нет приложений для изучения предметов и языков, созданных для нейроотличных людей, например для людей с СДВГ. Я хочу помочь избежать проблем, которые возникают в других приложениях при попытке что-то изучить или освоить.
	"onb.002" to "I made ikna because today’s SRS app market is largely shaped by marketing teams that do not care how much you actually learn or how effective the process is. Another reason is that there are currently no apps for learning subjects and languages designed for neurodivergent people, including people with ADHD. I want to help you avoid the problems that can arise in other apps when you try to learn or master something.",
	// Каждый день приложение собирает конечный план.
	"onb.003" to "Every day, the app creates a finite plan.",
	// План закончен - на сегодня всё. Количество карточек меняется постепенно и зависит от предыдущих дней.
	"onb.004" to "Once the plan is complete, that is all for today. The number of cards changes gradually and depends on the previous days.",
	// Сначала попробуй приложение и определи, нужно ли оно тебе.
	"onb.005" to "First, try the app and decide whether it is right for you.",
	// Ошибка здесь не наказывает тебя - она помогает приложению правильно назначить следующее повторение.
	"onb.006" to "A mistake here does not punish you. It helps the app schedule the next review correctly.",
	// ГОТОВЛЮ КАРТОЧКИ…
	"onb.007" to "PREPARING CARDS…",
	// ДАЛЬШЕ
	"onb.008" to "NEXT",
	// НАЧАТЬ
	"onb.009" to "START",
	// ПРОПУСТИТЬ
	"onb.010" to "SKIP",
	// Прогресс хранится на устройстве.
	"onb.011" to "Your progress stays on your device.",
	// Его можно выгрузить, перенести или полностью стереть в настройках. Я готов к критике и поддержу твои идеи, если они будут полезны. Начнём с первой небольшой сессии.
	"onb.012" to "You can export it, move it, or erase it completely in Settings. I am open to criticism and will support your ideas if they are useful. Let us start with a short first session.",
	// ОТЛИЧНОЕ
	"speaker.001" to "EXCELLENT",
	// ХОРОШЕЕ
	"speaker.002" to "GOOD",
	// ОБЫЧНОЕ
	"speaker.003" to "ORDINARY",
	// НИЗКОЕ
	"speaker.004" to "LOW",
	// Одна карточка
	"remind.001" to "One card",
	// Одной достаточно, чтобы день был закрыт
	"remind.002" to "One is enough to close the day",
	// Назад
	"a11y.001" to "Back",
	// Настройки
	"a11y.002" to "Settings",
	// Статистика
	"a11y.003" to "Statistics",
	// Добавить колоду
	"a11y.004" to "Add a deck",
	// Прочитать вслух
	"a11y.005" to "Read aloud",
	// Колода в работе
	"a11y.006" to "Deck in use",
	"a11y.007" to "Explain this number",
	// Не знаю
	"a11y.008" to "Don't know",
	// Знаю
	"a11y.009" to "Know",
	"a11y.010" to "Deck settings",
	// Озвучка
	"voice.001" to "Voice",
	// Сейчас читает
	"voice.002" to "Reading now",
	// Системный голос телефона
	"voice.003" to "The phone's own voice",
	// В этой сборке нет движка моделей — читает только системный голос
	"voice.004" to "This build carries no model engine — only the phone's voice reads",
	// Модель добавлена, но не загрузилась. Читает системный голос
	"voice.005" to "A model is installed but did not load. The phone's voice reads",
	// Модели нет. Читает системный голос телефона
	"voice.006" to "No model. The phone's own voice reads",
	// Проверяю модель…
	"voice.007" to "Checking the model…",
	// Модель загружена и готова
	"voice.008" to "The model is loaded and ready",
	// Проверить голос
	"voice.010" to "Test the voice",
	// Своя модель
	"voice.011" to "Your models",
	// Speech is local; model acquisition, catalogue and update checks need network access.
	"voice.012" to "Speech runs on your device. Add a Kokoro or Piper model from an archive or folder; this screen does not download models. The catalogue and update checks use the internet.",
	// Убрать модель
	"voice.013" to "Remove the model",
	// Язык модели
	"voice.014" to "Model language",
	// Любой
	"voice.015" to "Any",
	// Это сборка без движка. Своя модель здесь не заработает — нужна сборка с пометкой voice.
	"voice.016" to "This build has no engine. Your own model will not work here — take the build marked voice.",
	// Заменить модель
	"voice.017" to "Add another model",
	// Копирую файлы:
	"voice.018" to "Files copied: ",
	// Это не похоже на модель: в папке нет файла .onnx
	"voice.019" to "This does not look like a model: no .onnx file in the folder",
	// Выбрана папка уровнем выше. Откройте её и выберите папку с моделью
	"voice.020" to "The folder picked is one level too high. Open it and pick the folder with the model",
	// В папке несколько моделей. Оставьте одну
	"voice.021" to "Several models in one folder. Leave one",
	// Нет файла tokens.txt. Нужна сборка модели для sherpa-onnx, а не файлы Piper как есть
	"voice.022" to "No tokens.txt. Take the sherpa-onnx build of the model, not the raw Piper files",
	// Не удалось скопировать:
	"voice.023" to "Could not copy: ",
	// Модель добавлена
	"voice.024" to "Model added",
	// Озвучка выключена в настройках
	"voice.025" to "Reading aloud is off - the switch above turns it on",
	// Модели лежат на странице релизов sherpa-onnx, раздел tts-models. Kokoro — английский, Piper — почти любой язык, включая русский и польский.
	"voice.026" to "Models live on the sherpa-onnx releases page, under tts-models. Kokoro speaks English; Piper covers almost any language, Russian and Polish included.",
	// Нет файла voices.bin. Скачивание Kokoro оборвалось
	"voice.027" to "No voices.bin. The Kokoro download stopped early",
	// Нет данных для произношения: ни espeak-ng-data, ни lexicon
	"voice.028" to "Nothing to pronounce with: no espeak-ng-data and no lexicon",
	// Добавить модель
	"voice.029" to "Add a model",
	"voice.030" to "Read the cards aloud",
	"voice.031" to "While this is off the cards stay silent, model or no model",
	"voice.032" to "Who reads which deck",
	"voice.033" to "the model reads it",
	"voice.034" to "the phone's voice reads it",
	"voice.035" to "nobody: the model does not know this language and the phone has no voice for it",
	"voice.036" to "A model speaks one language. A deck's language comes from its cards and can be changed on the deck.",
	"voice.037" to "NO LANGUAGE",
	"voice.038" to "switched off",
	"voice.039" to "Voice number",
	"voice.040" to "One model speaks each language",
	"voice.041" to "Add a .tar.bz2 archive",
	"voice.042" to "This is not a model archive",
	"voice.043" to "Not enough space: an unpacked model is about three times the archive",
	"voice.044" to "The app unpacks the archive itself",
	"voice.045" to "Language read off the model's name:",
	"voice.046" to "OTHER LANGUAGE",
	"voice.047" to "How many voices this model has is something only the model can say: press the test button and the number appears here.",
	"voice.048" to "Speed",
	"voice.049" to "Unpacking:",
	"voice.050" to "A large model takes minutes to unpack: bzip2 is undone by the phone's own processor.",
	"voice.051" to "You can leave this screen — the install carries on. Do not put the app away for long.",
	// Оформление
	"look.001" to "Appearance",
	// Буквы и цвет квадрата в списке колод. Видно только вам: тому, кому отправите колоду, придут только карточки.
	"look.002" to "The letters and the colour of the square on the deck list. Yours only: whoever you send the deck to gets the cards and nothing else.",
	// Цвет квадрата
	"look.003" to "Colour of the square",
	// 1-2 символа. Оставьте пустым - буквы подберутся сами.
	"look.004" to "One or two characters. Left empty, the square works out its own.",
	// Логотип ikna
	"bar.001" to "The ikna mark",
	// Слева в нижнем баре. Выключите — место уйдёт кнопкам
	// Под левую руку
	"bar.dock_top" to "Navigation at the top", "bar.003" to "For the left hand",
    "bar.dock_full" to "Full-width navigation bar",
    "bar.compact_sidebar" to "Compact deck sidebar",
    "pc.026" to "Toggle deck sidebar",
    "pc.027" to "Back to cards",
    "deck.ctx_pause" to "Pause deck",
    "deck.ctx_resume" to "Resume deck",
    "deck.ctx_paused" to "Paused",
    "card.look_title" to "Cards",
    "card.look_surface" to "Card surface",
    "card.look_quiet" to "Quiet",
    "card.look_paper" to "Paper",
    "card.look_editorial" to "Borderless",
    "card.look_align" to "Text alignment",
    "card.look_align_start" to "Left",
    "card.look_align_center" to "Centered",
    "card.look_size" to "Text size",
    "card.look_size_compact" to "Compact",
    "card.look_size_normal" to "Normal",
    "card.look_size_large" to "Large",
    "card.look_minimal" to "Hide card header during study",
	// Нижний бар зеркалится: плюс уходит в левый угол, остальные кнопки — вправо

	// The update window and the update section in settings.
	"upd.001" to "UPDATE AVAILABLE",
	"upd.002" to "Size: ",
	"upd.003" to "MB",
	"upd.004" to "What is new:",
	"upd.005" to "UPDATE",
	"upd.006" to "SKIP",
	"upd.007" to "The app downloads the file itself; the bar and the percentage are here. Android's installer puts the new version over the old one, and cards and progress stay.",
	"upd.008" to "Check for updates",
	"upd.009" to "One request to the releases page, at most once a day. Nothing is sent. Switched off, no socket is opened at all.",
	"upd.010" to "CHECK NOW",
	"upd.011" to "Installed: ",
	"upd.012" to "Nothing newer. If there is no network the check simply failed — the app cannot tell those apart.",
	"upd.desktop_setup" to "Download Windows installer", "upd.desktop_portable" to "Download Windows portable", "upd.desktop_appimage" to "Download Linux AppImage", "upd.013" to "RELEASES PAGE",
	"upd.014" to "CHECKING…",
	"upd.015" to "Skipped: ",
	"upd.016" to "Update to ",
	"upd.017" to "DOWNLOADING",
	"upd.018" to "The file is here. Android's installer puts the new version over the old one — cards, progress and settings stay.",
	"upd.019" to "CANCEL",
	"upd.020" to "INSTALL",
	"upd.021" to "Android asks permission to install apps from this source; without it the installer will not open. The file is already downloaded and stays.",
	"upd.022" to "ALLOW",
	"upd.023" to "The download failed — the connection dropped, or the file arrived short. Retry, or take the file in the browser.",
	"upd.024" to "RETRY",
	"upd.025" to "IN THE BROWSER",
	"upd.026" to "Installing the update and restarting ikna…",
	"upd.027" to "The update file is downloaded and its folder has been opened.",
	"upd.028" to "The app downloads and installs the update silently without a setup wizard, then restarts. Cards, progress and settings stay.",
	"upd.029" to "Test builds (main)",
	"upd.030" to "Receive the latest verified commit from the main branch for testing before an official release.",

	"cat.001" to "Deck catalogue",
	"cat.002" to "The sentences come from Tatoeba, the word forms from Wiktionary. The licence and the credit are shown before the download.",
	"cat.003" to "LOADING THE LIST…",
	"cat.004" to "The list did not arrive — no network, or the catalogue page is unreachable. Nothing broke: the deck in the app and building a deck with a model are where they were.",
	"cat.005" to "CATALOGUE PAGE",
	"cat.006" to "RETRY",
	"cat.007" to "What to learn",
	"cat.008" to "Meanings in",
	"cat.009" to "Topic",
	"cat.010" to "Level",
	"cat.011" to "ALL",
	"cat.012" to "This pair is fully served: the corpus holds plenty of sentences and the decks are large.",
	"cat.013" to "This pair is thin: the corpus holds few sentences, so the decks come out shorter. That is a limit of the source, not of the app.",
	"cat.014" to "Nothing for this pair yet. How well every pair is served is listed in the project README.",
	"cat.015" to "cards",
	"cat.016" to "Licence: ",
	"cat.017" to "Source: ",
	"cat.018" to "DOWNLOAD",
	"cat.019" to "DOWNLOADING",
	"cat.020" to "The download failed — the connection dropped, or the file arrived short. Nothing was installed; it can be retried.",
	"cat.021" to "The file arrived, but not a single card could be made of it. No deck was added.",
	"cat.022" to "Done. Cards in the deck: ",
	"cat.023" to "BUILDING THE DECK… large decks take a while.",
	"cat.024" to "MB",
	"cat.025" to "CC BY-SA: a deck built out of this one and handed on carries the same licence. Studying it obliges nobody to anything.",
	"cat.026" to "List built: ",
	"cat.027" to "beginner",
	"cat.028" to "middle",
	"cat.029" to "advanced",
	"cat.030" to "Nothing matches these filters.",
	"cat.031" to "A ready-made deck",
	"cat.032" to "If talking to a model is not worth the trouble: a deck from the catalogue, sentences written by people, an open licence, the author named.",
	"cat.033" to "OPEN THE CATALOGUE",
	"cat.034" to "ALREADY DOWNLOADED",
	"cat.035" to "download again",
	"cat.036" to "SHOW EXAMPLES",
	"cat.037" to "LOADING EXAMPLES…",
	"cat.038" to "RETRY EXAMPLES",
	"cat.039" to "EXAMPLES FROM THE DECK",
	"cat.040" to "CARD ",
	"cat.041" to "With pronunciation",
	"a11y.011" to "Search decks",
	"src.001" to "Source · ",
	"src.002" to "Is this card wrong?",
	"src.003" to "The card will be hidden and a paste-ready report with its text and source link copied. It can be pasted into GitHub Issues.",
	"src.004" to "HIDE AND COPY",
	"src.005" to "CANCEL",
	"src.006" to "Card hidden · report copied",
	"src.007" to "SOURCE",
	"search.001" to "Search decks",
	"search.002" to "Searches only decks already installed on this device. No network is used.",
	"search.003" to "Phrase, sentence or translation",
	"search.004" to "SEARCH",
	"search.005" to "SEARCHING…",
	"search.006" to "Type at least two characters.",
	"search.007" to "Nothing found in the installed decks.",
	"search.008" to "The first 80 matches are shown — make the query more specific to narrow the list.",
	"search.009" to "Search did not complete. No data changed; it can be retried.",
	"search.010" to "DECK · ",
	"mig.001" to "Updating the schedule",
	"mig.002" to "Decks and history stay where they are. The answers are replayed through FSRS-6 once.",
	"mig.003" to "The schedule was not updated",
	"mig.004" to "Nothing was deleted: the decks and history are still here. The replay can be retried safely.",
	"mig.005" to "RETRY",
	"diag.001" to "Diagnostics",
	"diag.002" to "A technical summary only: no deck names, card text or history. Nothing is sent.",
	"diag.003" to "SHOW DIAGNOSTICS",
	"diag.004" to "HIDE DIAGNOSTICS",
	"diag.005" to "GATHERING…",
	"diag.006" to "COPY THE SUMMARY",
	"diag.007" to "Diagnostics copied",
	"diag.008" to "Could not gather diagnostics",

    "anki.001" to "From Anki",
    "anki.002" to "Choose an .apkg file. Everything stays on this phone.",
    "anki.003" to "Any .apkg from Anki works, old or new.",
    "anki.005" to "CHOOSE .APKG",
    "anki.006" to "READING THE FILE…",
    "anki.007" to "You can leave this screen; the import continues.",
    "anki.008" to "Decks: ",
    "anki.009" to "Cards: ",
    "anki.010" to "Review events added: ",
    "anki.011" to "Review events skipped: ",
    "anki.012" to "Suspended or buried in Anki, not added: ",
    "anki.013" to "Cards skipped: ",
    "anki.014" to "With pictures or sound: ",
    "anki.015" to "The history is very large: the newest 100,000 ratings were used.",
    "anki.016" to "DONE",
    "anki.017" to "IMPORT ANOTHER",
    "anki.018" to "This .apkg could not be read.",
    "anki.019" to "The package does not contain an Anki collection.",
    "anki.020" to "This collection cannot be read. No data changed.",
    "anki.021" to "The file is damaged, or its format cannot be read yet.",
    "anki.022" to "The package is over the safe 300 MB limit. No data changed.",
    "anki.023" to "The package contains no readable text cards. No data changed.",
    "anki.024" to "Nothing changed — fix the export and try again.",
    "anki.025" to "What came over",
    "anki.026" to "Bring an .apkg over on the phone: decks and rating history without rebuilding them by hand.",
    "anki.027" to "IMPORT FROM ANKI",
    "anki.028" to "The schedule is built again here; Anki’s intervals are not carried over.",
    "anki.029" to "The source Anki file is left untouched.",
    "anki.030" to "Recovered from fields: ",
    "anki.031" to "This file only holds Anki's “please update” card. Export it again from Anki.",
    "anki.032" to "Languages: ",
    "anki.033" to "subject",
    "anki.034" to "not named",
    "pc.001" to "Not available on the desktop yet",
    "pc.002" to "Space reveals, ←/→ answer, Z undoes",
    "pc.003" to "Session",
    "pc.004" to "Pick a deck on the left",
    "pc.005" to "File",
    "pc.006" to "View",
    "pc.007" to "Help",
    "pc.008" to "Quit",
    "pc.009" to "Full screen",
    "pc.010" to "Keyboard shortcuts",
    "pc.011" to "Data folder",
    "pc.012" to "Ikna is already running",
    "pc.013" to "Ikna hit an error. The details are in the log file:",
    "pc.014" to "Drag the card: left is do not know, right is know",
    "pc.015" to "Decks",
    "pc.016" to "Today",
    "pc.017" to "Minimize window",
    "pc.018" to "Maximize window",
    "pc.019" to "Restore window",
    "pc.020" to "Close window",
    "bk.001" to "ONE FILE",
    "bk.002" to "SAVE TO FILE",
    "bk.003" to "RESTORE FROM FILE",
    "bk.004" to "FILE FOR THE PHONE",
    "bk.005" to "WORKING…",
    "bk.006" to "Saved: ",
    "bk.007" to "Answers: ",
    "bk.008" to "Decks: ",
    "bk.009" to "Answers taken: ",
    "bk.010" to "Already here: ",
    "bk.011" to "Cards recomputed: ",
    "bk.012" to "Settings applied",
    "bk.013" to "File not read",
    "bk.014" to "Nothing to save",
    "bk.015" to "Read a full file",
    "bk.016" to "Answers, settings and deck texts — everything that cannot be made again.",
    "bk.017" to "Why there are no conflicts",
    "bk.018" to "The answer log is only ever appended to, and every answer is identified by its card and its time. Merging two logs is a union, so one file can travel between phone and computer as often as you like.",
    "bk.019" to "The restore on the phone reads these two files.",
    "bk.020" to "Read an answer log",
    "bk.021" to "Read settings",
    "bk.022" to "Read a deck",
    "bk.023" to "File: ",
    "bk.024" to "Size, MB: ",
    "grading.001" to "Derived grades · experimental",
    "grading.002" to "Off by default. Uses only your local timings after warm-up. Unproven benefit; intervals are bounded to ±30%. Required reveal never counts as an optional peek or evidence for Easy.",
    "optimizer.001" to "Local FSRS fitting",
    "optimizer.002" to "Checks recent recall predictions using only this device’s history, not personal memory constants.",
    "optimizer.003" to "Use the applied fit",
    "optimizer.004" to "Calculate from history",
    "optimizer.005" to "Cancel calculation",
    "optimizer.006" to "Apply saved result",
    "optimizer.007" to "No calculation yet.",
    "optimizer.008" to "Not enough history: {count} / 500 scored answers. Repeats under one day are not scored.",
    "optimizer.009" to "No improvement over defaults on recent history. This is normal, not your failure.",
    "optimizer.010" to "Better held-out predictions. Applying this result is a separate choice.",
    "optimizer.011" to "Calculating locally in the background. You may leave this screen.",
    "optimizer.012" to "Future answers only. Existing dates and history stay unchanged. Off restores defaults immediately.",
    "optimizer.013" to "Scored answers",
    "optimizer.014" to "Last calculation",
    "optimizer.015" to "Held-out loss: defaults / fit; lower is better",
    "optimizer.016" to "Next full calculation after {date}; at most every 30 days.",
    "optimizer.017" to "Cannot read or save the setting/result. No unvalidated weights were activated.",
    "optimizer.018" to "Calculation failed; the applied model is unchanged.",
    "optimizer.019" to "History changed during calculation. Nothing saved; try again.",
    "optimizer.020" to "Cancelled; saved result unchanged.",
    "optimizer.021" to "Standard FSRS weights are active.",
    "optimizer.022" to "The explicitly applied local fit is active.",
    "optimizer.023" to "Applied result calculated on {date}.",
    "optimizer.024" to "Full fits are limited to once per 30 days.",
    "optimizer.025" to "Saved accepted candidate from {date}.",
    "browse.001" to "BROWSE",
    "browse.006" to "Nothing to browse yet",
    "browse.007" to "Familiar cards will appear here after a few reviews.",
    "a11y.012" to "Browse deck",
    "file.001" to "Replace the existing file?",
    "set.149" to "PORTUGUÊS (BRASIL)",
    "pseudo.001" to "Pseudolocalization",
    "pseudo.002" to "Expands interface text only to expose clipping and cramped layouts. Cards and decks stay unchanged.",
    "browse.008" to "Finish the whole daily plan first.",
    "browse.009" to "Browse allowance has not built up yet. Every three required cards from completed plans earn one Browse card.",
    "browse.010" to "This deck has no familiar cards yet. They appear after two successful reviews on different days.",
    "browse.011" to "Today's Browse ceiling is reached. It will be checked again after the next daily plan.",
    "browse.012" to "The night limit is active. Browse will be checked again after it ends.",
    "browse.013" to "The required review queue needs to shrink first. Browse will be checked again with the next daily plan.",
    "browse.014" to "After a break, regular reviews come first. Browse will be checked again with the next daily plan.",
    "browse.015" to "After several quiet days, a regular daily plan comes first. Browse will be checked again tomorrow.",
    "browse.016" to "Recent answers are not stable enough for Browse yet. Reinforce them in the regular mode first.",
    "browse.017" to "Return mode is active. Browse will be checked again with the next daily plan.",
    "browse.018" to "Today's load was already high. Browse will be checked again with the next daily plan.",
    "browse.019" to "A safety limit is active today. Browse will be checked again with the next daily plan.",
    "browse.020" to "Checking Browse availability…",
    "browse.021" to "Browse availability could not be checked. Try again.",
    "a11y.014" to "Dismiss notice",
    "a11y.015" to "Browse unavailable",
    "a11y.016" to "Turn the card over",
    "a11y.017" to "Open the source",
    "a11y.018" to "Open the deck",
    "a11y.019" to "Open today's cards",
    "a11y.020" to "Back to top",
    "progress.001" to "TODAY",
    "progress.002" to "DECK",
    "inspector.001" to "Element inspector",
    "inspector.002" to "On hover, shows an element’s internal name and boundary in the bottom-right corner. Intended only for desktop interface tuning.",
    "keys.001" to "KEYS",
    "keys.002" to "Use the small × to replace a shortcut, then press the new combination. Use 1 to 3 keys.",
    "keys.003" to "Don’t know / left",
    "keys.004" to "Know / right",
    "keys.005" to "Reveal answer",
    "keys.010" to "Undo answer",
    "keys.011" to "PRESS KEYS",
    "keys.012" to "MORE",
    "keys.013" to "HIDE",
    "keys.014" to "RESTORE PREVIOUS",
    "keys.015" to "Use no more than three keys",
    "keys.016" to "That combination is already in use",
    "keys.017" to "That combination is reserved by the app",
    "keys.018" to "Press an ordinary key, not modifiers alone",
    "keys.019" to "Replace shortcut",
    "keys.020" to "Esc cancels input",
    "keys.021" to "That key cannot be used",

    "dev.001" to "DEV",
    "dev.002" to "Developer mode",
    "dev.003" to "Uses a separate test profile. Answers, history, statistics and settings here never modify your normal learner data.",
    "dev.004" to "Developer mode is for testing, not normal learning. Test data can be artificial and restrictions can be bypassed.",
    "dev.005" to "ENABLE DEVELOPER MODE",
    "dev.006" to "RETURN TO NORMAL MODE",
    "dev.007" to "Ikna will restart with the selected data profile.",
    "dev.010" to "Synthetic scenario",
    "dev.011" to "EMPTY",
    "dev.012" to "EARLY HISTORY",
    "dev.013" to "MATURE HISTORY",
    "dev.014" to "BROWSE READY",
    "dev.015" to "RICH STATISTICS",
    "dev.016" to "RETURN AFTER BREAK",
    "dev.017" to "REBUILD TEST DATA",
    "dev.018" to "After restarting, replaces test data with the selected scenario and resets DEV settings. Normal learner data is unchanged.",
    "dev.019" to "Test data rebuilt",
    "dev.020" to "Developer data",
    "dev.021" to "ENABLE AND RESTART",
    "dev.022" to "CANCEL",
    "dev.023" to "Ikna will close. Open it again to use the selected data profile.",
    "set.150" to "GEOLOGICA",
    "set.151" to "ANGULAR", "set.152" to "ROUNDED", "set.153" to "INTERFACE LOOK",
    // Подгруппа «Редкого» и причина отключённой загрузки в каталоге
    "set.144" to "Diagnostics and maintenance",
    "cat.042" to "Waiting for another download to finish.",
    "cat.043" to "The deck is saved, but the study plan could not be refreshed. Try refreshing the plan again.",
    "pc.021" to "Cards, dates, statistics, settings, the installed decks and the answer log all go. Deck texts are saved to the export folder first. The answer log is not: export it before erasing.",
"pc.025" to "{reveal} reveals · {miss} / {know} answer · {undo} undo",
    "dev.024" to "The app will restart into your normal profile. Test decks and the DEV badge will disappear from the interface; sandbox data stays saved separately.",
    "dev.025" to "Restarting the app…",
    "dev.026" to "The DEV test profile is active. Its decks, history and settings are separate from normal learning.",
    "dev.tools.001" to "DEV tools",
    "dev.tools.002" to "Open real features in the isolated test profile.",
    "dev.tools.003" to "Use normal daily limits",
    "dev.tools.004" to "On: decks finish normally with the “That is all for today” screen. Off: cards and Browse stay open without limits inside DEV.",
    "dev.tools.005" to "REFRESH DIAGNOSTICS",
    "dev.tools.006" to "COPY DIAGNOSTICS",
    "dev.tools.007" to "Diagnostics copied.",
    "dev.tools.008" to "No installed decks. Add a deck in DEV.",
    "dev.tools.009" to "Action failed",
    "dev.tools.010" to "Deck to inspect",
    "dev.tools.011" to "OPEN CARDS",
    "dev.tools.012" to "OPEN BROWSE",
    "dev.tools.013" to "OPEN STATISTICS",
    "dev.tools.014" to "OPEN CATALOGUE",
    "dev.tools.015" to "OPEN SEARCH",
    "dev.tools.016" to "Governor: reason · new / capacity",
    "dev.tools.017" to "Saved plan: reason · remaining / total",
    "dev.tools.018" to "Due / backlog · historical answers · retired modes",
    "dev.tools.019" to "Working…",
    "dev.tools.020" to "Browse checks normal availability and may create today’s plan. When restrictions are bypassed, cards use existing schedules; answers are recorded only in DEV.",
    "dev.tools.021" to "Restriction bypass",
    "dev.tools.022" to "on",
    "dev.tools.023" to "off",
    "dev.027" to "FRESH FIRST RUN",
    "dev.028" to "SHOWCASE (FIRST RUN)",
    "dev.029" to "Prepare for recording (Showcase)",
    "dev.030" to "One switch: restarts DEV into the English first-launch screen with the default palette, 4 open European decks, due cards ready in every deck, and 3 months of realistic history.",
    "dev.039" to "RESTART SHOWCASE FROM FIRST RUN",
    "dev.031" to "Empty sandbox with no decks, cards, or review history.",
    "dev.032" to "Clean first-launch onboarding in English and the default palette with an empty database.",
    "dev.033" to "First launch in English and the default palette; after onboarding, opens a populated profile with German, Spanish, French, and Italian decks plus 3 months of organic study history.",
    "dev.034" to "First week of study (~5 active days) across European decks with short FSRS intervals.",
    "dev.035" to "Six weeks of steady study with natural rest days, varied session sizes, and Mature/Young/Learning cards.",
    "dev.036" to "Steady multi-week history with today’s plan finished and Browse unlocked on the French deck.",
    "dev.037" to "Four months of organic study history (~16 weeks) with varied accuracy and full profile analytics.",
    "dev.038" to "Seven weeks of study followed by a 16-day break, ready to test Return Mode and Amnesty.",
    "dev.tools.024" to "Time simulation",
    "dev.tools.025" to "Shifts sandbox dates backward without changing the system clock to test daily rollover, backlog growth, and Return Mode.",
    "dev.tools.026" to "+1 DAY",
    "dev.tools.027" to "+7 DAYS",
    "dev.tools.028" to "+14 DAYS",
    "dev.tools.029" to "Sandbox shifted forward",
    "dev.tools.030" to "ENGLISH + DEFAULT PALETTE",
    "dev.tools.031" to "DEV appearance reset to English and the default palette.",
    "dev.tools.032" to "Show DEV diagnostics & jumps",
    "dev.tools.033" to "Hide DEV diagnostics & jumps",
    "load.001" to "Cards could not be loaded. Try again.",
    "load.002" to "TRY AGAIN",
    "load.003" to "Reading could not be opened. Try again.",
    "load.004" to "The app could not be prepared. Try again.",
    "onb.013" to "The first cards could not be prepared. Try again.",
    "wipe.001" to "Nothing was erased. The backup could not be saved. Check storage space and folder access, then try again.",
    "wipe.002" to "Erasure was not completed. Some data may already be erased, while retained profiles may remain. Try again; do not assume all data is gone.",
    "wipe.003" to "Nothing was erased. Deck texts could not be saved. Check storage space and folder access, then try again.",

    "onb.014" to "The starter deck is beginner English with Russian meanings, if included in this build. For another language pair, check the Catalogue.",
    "onb.015" to "CHOOSE IN CATALOGUE",

    "study.001" to "7 days",
    "study.002" to "30 days",
    "study.003" to "Cards answered",
    "study.004" to "First recorded",
    "study.005" to "Review answers",
    "study.006" to "All answers in this period: {count}",
    "study.007" to "Recalled on review: {recalled} of {total}.",
    "study.008" to "How these numbers work",
    "study.009" to "Cards are counted by learning target, without counting the same target again in another deck. First recorded means the earliest retained answer, not when you first encountered a word. Reviews exclude first answers.",
    "study.010" to "After a difficult answer",
    "study.011" to "Within this period, a missed review was followed by at least two recalled reviews without another miss. This is a journal observation, not a claim that the card is permanently learned.",
    "study.012" to "Repeated difficulties",
    "study.013" to "Within this period, the card was missed at least twice, including its latest review. You can inspect its text and meaning. This is not a rating of your ability.",
    "study.014" to "Show details",
    "study.015" to "Hide details",
    "study.016" to "No matching answers in this period.",
    "study.017" to "No answers recorded in this period yet. Restored journal answers count here too.",
    "study.018" to "Card text unavailable",
    "study.019" to "Showing {shown} of {total}, most recent answers first.",
    "study.020" to "These counts use retained answers and exclude undone answers. After import, restore or clearing data, the available journal determines the result; it is not your complete language-learning history. Period counts can decrease as older answers leave the window.",
    "study.021" to "Period: {from} to {to}. The study day begins at {hour}:00 in {zone}.",
    "study.022" to "For {count} answers, first-answer versus review status is unknown. They count toward all answers, but not review measures.",
    "study.023" to "Missed reviews: {misses}. Recalled reviews after the latest miss: {later}.",
    "study.024" to "Could not load statistics. Try again.",
    "sess.changed.message" to "Study history changed. Continue to refresh this session.",
    "sess.changed.continue" to "Continue",
    "sync.qr_hint" to "Scan this QR code on your other device or copy the compact code below.",
    "sync.copy_code" to "COPY CODE",
    "sync.code_copied" to "COPIED",
    "sync.show_code" to "SHOW TEXT",
    "sync.hide_code" to "HIDE TEXT",
    "sync.paste_btn" to "PASTE",
    "sync.file_title" to "Offline sync file (.ikna-sync)",
    "sync.file_desc" to "No shared Wi-Fi or server needed. Export a compact delta file, send it via any channel, and merge on your other device without duplicates.",
    "sync.file_export" to "SAVE SYNC FILE",
    "sync.file_merge" to "MERGE SYNC FILE",
    "sync.file_exported" to "Sync file saved ({count} journal records).",
    "sync.file_merged" to "Merged {imported} new records ({skipped} already present).",
    "sync.file_error" to "Could not process the sync file. Check that it is an unmodified .ikna-sync file.",
    "sync.scan_qr" to "SCAN QR",
    "sync.scan_prompt" to "Point the camera at the Ikna sync QR code",
    "sync.dev_notice" to "Device sync (LAN QR and .ikna-sync files) is disabled in Developer Mode to keep sandbox data isolated. Exit Developer Mode in Advanced to pair devices.",
    "sync.quick_guide" to "Connect both devices to the same Wi-Fi. Show a QR code on one device and scan it inside Ikna on the other.",
    "sync.show_qr_btn" to "SHOW QR CODE",
    "sync.manual_code" to "ENTER CODE MANUALLY",
    "sync.manual_hide" to "HIDE MANUAL INPUT",
    "sync.torch_on" to "FLASH",
    "sync.torch_off" to "FLASH OFF",
    "sync.close_camera" to "CLOSE",
    "sync.scan_not_ikna" to "That is not an Ikna sync QR code. Point at the QR shown inside Ikna.",
    "sync.camera_denied" to "Camera permission is needed to scan the Ikna QR code.",
    "sync.this_device" to "This device",
    "sync.other_device" to "Other device",
    "sync.profile.dialog_title" to "Sync with {device}",
    "sync.profile.use_this_named" to "Keep data from this device ({device})",
    "sync.profile.use_other_named" to "Take data from {device}",
    "prof.settings_hint" to "Stored locally on this device ({device}). Used on PNG stats cards and to identify this device during LAN sync.",
    "prof.title" to "LOCAL PROFILE",
    "prof.default_name" to "My profile",
    "prof.local_note" to "Stored only on this device. No account, no streaks.",
    "prof.edit_name" to "Edit profile",
    "prof.cancel" to "Cancel",
    "prof.name_placeholder" to "Your name or handle",
    "prof.save_name" to "Save",
    "prof.pill_targets" to "TARGETS (30D)",
    "prof.pill_answers" to "ANSWERS (30D)",
    "prof.pill_recall" to "Recall",
    "prof.metric_answers" to "Total answers recorded",
    "prof.metric_recall" to "Recalled on review",
    "prof.download_png" to "Export PNG",
    "prof.png_saved" to "Statistics card saved as PNG.",
    "prof.card_header" to "IKNA / LOCAL STUDY SNAPSHOT",
    "prof.card_recovered" to "recovered: {count}",
    "prof.card_footer" to "ikna · local-first · {date}",
    "prof.avatar_label" to "AVATAR",
    "prof.pick_avatar" to "Choose photo",
    "prof.remove_avatar" to "Remove photo",
    "prof.bio_placeholder" to "Study focus or note (e.g. German B2 · Medicine)",
    "prof.kpi_mature" to "Mature cards",
    "prof.kpi_time" to "Time (30d)",
    "prof.kpi_active_days" to "Active days",
    "prof.avg_stability" to "Avg stability",
    "prof.maturity_title" to "Memory maturity",
    "prof.stage_young" to "Young",
    "prof.stage_learning" to "Learning",
    "prof.heatmap_title" to "12-week activity",
    "prof.forecast_title" to "Next 7 days",
    "prof.decks_title" to "Decks",
    "prof.unit_min" to "m",
    "prof.unit_hour" to "h",
    "prof.unit_day" to "d",
    "prof.today_short" to "Today",
    "prof.details_show" to "Show detailed journal",
    "prof.details_hide" to "Hide detailed journal",
    "prof.deck_mature_count" to "{count} mature",
    "prof.deck_in_progress" to "{count} in progress",
    "prof.deck_ready" to "Ready",
    "prof.tab_overview" to "Profile",
    "prof.tab_analytics" to "Analytics",
    "prof.pick_banner" to "Choose cover",
    "prof.remove_banner" to "Remove cover",
    "prof.since" to "In ikna since {date}",
    "prof.total_answers_short" to "{count} answers",
    "prof.languages_title" to "Languages",
    "prof.recent_phrases_title" to "Recently practiced",
    "prof.rhythm_title" to "Study rhythm",
    "prof.rhythm_morning" to "Morning",
    "prof.rhythm_afternoon" to "Afternoon",
    "prof.rhythm_evening" to "Evening",
    "prof.rhythm_night" to "Night",
    "prof.milestones_title" to "Milestones",
    "prof.milestone_first" to "First session",
    "prof.milestone_mature" to "First mature card",
    "prof.milestone_hundred" to "100 answers",
    "prof.device_local_footer" to "Stored locally on this device · no account",
    "cat.044" to "Everyday",
    "cat.045" to "Knowledge",
    "cat.046" to "World",
    "cat.047" to "Short, natural everyday sentences from Tatoeba.",
    "cat.048" to "Neutral explanatory sentences from reference articles.",
    "cat.049" to "Journalism, society and culture from open articles.",
    "cat.050" to "Knowledge decks are not ready yet",
    "cat.051" to "This collection is still being assembled and verified. Once published, its decks will appear here automatically.",
    "cat.052" to "World decks are not ready yet",
    "cat.053" to "This collection is waiting for source attribution checks before release. Once published, its decks will appear here automatically.",
    "cat.054" to "Open Everyday",
    "cat.055" to "contexts",
    "prof.in_memory_short" to "{count} in memory",
    "prof.active_days_short" to "{count} active days",
    "prof.banner_presets" to "Built-in covers",
    "prof.badges_title" to "Badges",
    "prof.badge_multilingual" to "2+ languages",
    "prof.badge_unearned" to "Not yet",
    "prof.milestone_five_hundred" to "500 answers",
    "sync.sync_now" to "Sync now",
    "sync.retry_now" to "Retry now",
    "sync.no_network_hint" to "No local Wi-Fi address found. Connect to a local network to create a QR code.",
    "sync.stage.pairing_connecting" to "Connecting to device...",
    "sync.stage.pairing_connecting_attempt" to "Connecting to device ({attempt}/{total})...",
    "sync.stage.pairing_handshake" to "Verifying encrypted connection...",
    "sync.stage.connecting_peer" to "Reaching paired device...",
    "sync.stage.connecting_peer_attempt" to "Reaching paired device ({attempt}/{total})...",
    "sync.stage.handshaking_peer" to "Establishing encrypted link...",
    "sync.stage.exchanging_profiles" to "Comparing decks and history...",
    "sync.stage.waiting_for_inviter" to "Waiting for choice on {device}...",
    "sync.stage.applying_profile" to "Applying selected profile...",
    "sync.stage.confirming_profile" to "Confirming result with the other device...",
    "sync.stage.syncing_journal" to "Syncing learning history...",
    "sync.stage.keep_open" to "Keep Ikna open on both devices until the bar finishes.",
    "sync.fix_title" to "How to fix",
    "sync.error.timeout" to "The other device did not respond (connection timed out).",
    "sync.error.refused" to "Connection refused: Ikna is closed on the other device, sync is off, or its port changed.",
    "sync.error.unreachable" to "Local network is unreachable or the devices are on different subnets.",
    "sync.error.peer_closed" to "The other device closed the connection or revoked pairing.",
    "sync.error.already_paired" to "This device is already paired.",
    "sync.error.port_unavailable" to "Could not open the local sync port.",
    "sync.error.profile_conflict" to "Matching deck IDs have different cards or translations.",
    "sync.error.profile_stale" to "Data changed during selection or the 10-minute preview expired.",
    "sync.fix.timeout" to "1. Make sure both devices are on the same Wi-Fi (not a guest network with client isolation). 2. If a VPN is active, pause it briefly or enable local LAN access. 3. On Windows, allow Ikna through the firewall for private networks. 4. Tap Retry now.",
    "sync.fix.refused" to "1. Open Ikna on the other device and keep the screen awake. 2. Make sure Automatic device sync is turned on there. 3. Tap Retry now. If the device IP changed, revoke pairing on both and scan a fresh QR code.",
    "sync.fix.unreachable" to "1. Turn on Wi-Fi and connect both devices to the same router. 2. Without shared Wi-Fi, use the .ikna-sync file exchange below.",
    "sync.fix.peer_closed" to "1. Keep Ikna in the foreground on the other device until sync finishes. 2. If pairing was revoked or Ikna was reinstalled on the other device, revoke pairing here and pair again with a new QR code.",
    "sync.fix.network" to "1. Keep Ikna open on both devices on the same Wi-Fi. 2. Pause VPN or allow LAN access and check your firewall. 3. Tap Retry now.",
    "sync.fix.invalid" to "1. Scan the QR code directly from Ikna again. 2. If pasting manually, use Copy code to copy the entire string without trimming.",
    "sync.fix.expired" to "Invitations expire after 5 minutes or one use. Create a fresh QR code on the inviting device and scan it again.",
    "sync.fix.already_paired" to "This device is already listed below. Tap Sync now, or revoke the old pairing before pairing again.",
    "sync.fix.port_unavailable" to "Close any second running instance of Ikna and restart the app.",
    "sync.fix.trust" to "Trust keys no longer match (pairing was revoked or the app was reinstalled). Revoke pairing on both devices and pair again using a new QR code.",
    "sync.fix.profile_conflict" to "Automatic merge is disabled so cards are never overwritten. Pick Keep data from this device or Take data from the other device: unique decks are preserved and the previous database stays recoverable.",
    "sync.fix.profile_stale" to "Avoid answering cards or editing decks while choosing. Tap Cancel proposal and start the choice again.",
    "sync.fix.merge" to "1. Keep Ikna open on both devices on the same Wi-Fi. 2. Tap Retry now. 3. If it keeps failing, revoke pairing on both devices and pair again with a new QR code.",
    "sync.fix.unavailable" to "Check app storage permissions and restart Ikna. Sync is intentionally disabled in Developer Mode.",
    "sync.fix.history_mismatch" to "One device reset its progress. Reset progress and start a new sync history on the other device under Data before pairing again.",
    "sync.fix.content_missing" to "Complete the profile sync choice (merge or pick one device) so missing decks transfer automatically.",
    "sync.fix.adoption" to "If the restart screen is shown, close and reopen Ikna. Your original database is preserved and recoverable in Settings.",
    "sync.fix.profile_too_large" to "Do not delete your history. Use the .ikna-sync delta file exchange below instead.",
    "sync.fix.protocol" to "Update Ikna to the latest version on both devices, then sync again.",
    "sync.fix.journal_item_too_large" to "Your history is safe; do not delete it. Use a backup export or an .ikna-sync file instead.",
    "sync.fix.journal_reconciliation" to "Revoke pairing on both devices, then pair again with a new QR code. Your full learning history is preserved.",
    "sync.profile.inviter_scope" to "Only this (inviting) device chooses the mode. The other device applies it automatically. Settings and media stay local.",
    "sync.profile.joiner_title" to "Connected to {device}",
    "sync.profile.joiner_waiting" to "Choose the sync mode on {device}. Once chosen there, this device applies it automatically.",
    "sync.profile.joiner_applying" to "Applying the choice made on {device}. Keep Ikna open.",
    "sync.profile.choose_merge" to "Merge both devices",
    "sync.profile.inviter_applying" to "Choice sent to {device}. Syncing...",
    "sync.profile.device_summary" to "{device}: {decks} decks · {targets} cards · {events} answers",
    "sync.profile.incoming_summary" to "Added to {device}: +{decks} decks · +{targets} cards · +{events} answers",
    "sync.profile.outgoing_summary" to "Sent to {device}: +{decks} decks · +{targets} cards · +{events} answers",
    "sync.profile.already_equal" to "Decks and history already match on both devices.",
    "sync.log_show" to "SHOW LOG ({count})",
    "sync.log_hide" to "HIDE LOG ({count})",
    "sync.log_copy" to "COPY LOG",
    "sync.unpair_dialog_title" to "Unpair “{device}”?",
    "sync.unpair_confirm" to "Unpair",
    "sync.unpair_cancel" to "Cancel",
    "sync.auto_scope" to "Exchange updates automatically while both apps are open. When off, sync runs manually via the button above.",
    "sync.relay_title" to "Internet relay (VPN and different networks)",
    "sync.relay_active" to "active",
    "sync.relay_scope" to "For syncing across VPNs and separate networks without cloud storage. All data is end-to-end encrypted on device; the relay only forwards packets in RAM.",
    "sync.relay_placeholder" to "https://your-relay.workers.dev",
    "sync.relay_save" to "Save relay",
    "sync.relay_clear" to "Clear",
    "sync.error.invalid_relay" to "Invalid internet relay URL.",
    "sync.fix.invalid_relay" to "Enter a valid HTTPS URL for your relay (for example, https://ikna-relay.workers.dev).",
    "sync.log_copied" to "LOG COPIED",
    "look.005" to "Default colour",
    "look.006" to "Reset appearance",
    "keys.022" to "RESET DEFAULTS",
    "set.154" to "RESET COLOURS",
    "prof.name_saved" to "Saved",
    "search.011" to "Clear search",
)
