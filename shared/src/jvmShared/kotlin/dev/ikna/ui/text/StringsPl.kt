package dev.ikna.ui.text

val STRINGS_PL: Map<String, String> = mapOf(
    "sync.error.journal_item_too_large" to "Zdarzenie historii jest zbyt duże dla jednej partii synchronizacji. Historia zostaje zachowana; nie usuwaj jej w celu synchronizacji. To zdarzenie wymaga obsługi większych rekordów.",
    "sync.error.journal_reconciliation" to "Nie można zweryfikować zapisanego punktu synchronizacji. Historia zostaje zachowana. Cofnij parowanie na obu urządzeniach i ponownie sprawdź profile; limit profilu początkowego nadal obowiązuje. Nie usuwaj historii, aby połączyć urządzenia.",
    "sync.error.protocol" to "Wersje synchronizacji są niezgodne. Zaktualizuj aplikację na obu urządzeniach, a następnie ponownie sprawdź i zatwierdź profile. Lokalna historia zostaje zachowana.",
    "sync.error.profile_too_large" to "Profil początkowy przekracza obecny limit (48 MiB lub 450 000 wierszy na tabelę). Dane nie są obcinane. Nie usuwaj historii; większe profile początkowe nie są jeszcze obsługiwane.",
    "sync.error.adoption" to "Zmiana profilu nie została zakończona. Jeśli wyświetlono ekran ponownego uruchomienia, zamknij i otwórz Ikna. Oryginalna baza zostaje zachowana; nie ma automatycznego cofania.",
    "sync.profile.recover" to "Przywróć poprzednią bazę",
    "sync.profile.recovery_confirm" to "Chcę przywrócić poprzednią bazę i odwołać parowania",
    "sync.profile.recovery_scope" to "Po ponownym uruchomieniu otworzy się poprzednia baza. Obecna pozostanie do odzyskania. Parowania zostaną odwołane. Ustawienia urządzenia nie zostaną cofnięte.",
    "sync.profile.adoption_pending" to "Przygotowywanie wybranego profilu. Nie zamykaj Ikna, dopóki ekran ponownego uruchomienia na to nie pozwoli.",
    "sync.profile.adoption_scope" to "Zgodne unikalne talie zostają zachowane. Urządzenie odbierające otworzy nową bazę po ponownym uruchomieniu. Oryginalną bazę można odzyskać; ustawienia i multimedia pozostają lokalne.",
    "sync.profile.adoption_counts" to "Wybrana historia: {selected} zdarzeń. Lokalne aktywne zdarzenia w bazie odzyskiwania: {archived}.",
    "sync.profile.other_source" to "Drugie urządzenie dostarcza historię nauki.",
    "sync.profile.this_source" to "To urządzenie dostarcza historię nauki.",
    "sync.profile.use_other" to "Użyj historii nauki z drugiego urządzenia",
    "sync.profile.use_this" to "Użyj historii nauki z tego urządzenia",
    "sync.profile.restart_title" to "Wymagane ponowne uruchomienie",
    "sync.profile.restart_scope" to "Baza nauki jest zamknięta na czas zmiany profilu. Gdy przycisk będzie dostępny, zamknij i ponownie otwórz Ikna. Poprzednia baza zostaje zachowana do odzyskania.",
    "sync.profile.close_app" to "Zamknij Ikna",
    "sync.profile.title" to "Sprawdź profile przed scaleniem",
    "sync.profile.scope" to "Parowanie ustanawia zaufanie. Dane nauki zmienią się dopiero po zatwierdzeniu tego podglądu na obu urządzeniach. Ustawienia i pliki multimedialne pozostają lokalne.",
    "sync.profile.counts" to "Zostaną dodane: {decks} talie, {targets} cele, {events} zdarzenia nauki.",
    "sync.profile.conflicts" to "Konflikty: {count}. Talie o tych samych ID różnią się, więc automatyczne scalanie jest wyłączone. Nadal możesz wybrać jedno urządzenie poniżej.",
    "sync.profile.propose_merge" to "Zaproponuj scalenie obu historii",
    "sync.profile.local_approved" to "Zatwierdzono na tym urządzeniu.",
    "sync.profile.confirm" to "Potwierdź dokładnie te zmiany. Nowe odpowiedzi lub zmiany treści mogą unieważnić podgląd.",
    "sync.profile.approve" to "Zatwierdź te zmiany",
    "sync.profile.wait_remote" to "Oczekiwanie na zgodę drugiego urządzenia.",
    "sync.profile.applied_wait" to "Zastosowano lokalnie; oczekiwanie na potwierdzenie drugiego urządzenia.",
    "sync.profile.cancel" to "Anuluj propozycję",
    "sync.profile.later" to "Później",
    "sync.profile.wait_snapshot" to "Oczekiwanie na podgląd profilu drugiego urządzenia.",
    "sync.devices" to "Powiązane urządzenia",
    "sync.devices_scope" to "Zapisane uprawnienia, nie lista urządzeń online. Czasy wymiany dotyczą tylko bieżącej sesji aplikacji.",
    "sync.device_fingerprint" to "Odcisk certyfikatu: {fingerprint}",
    "sync.device_address" to "Zapisany adres lokalny: {address}",
    "sync.device_success" to "Ostatnia udana wymiana w tej sesji: {time}",
    "sync.device_no_exchange" to "Brak zakończonej wymiany w tej sesji",
    "sync.device_error" to "Ostatnia próba wymiany nie powiodła się.",
    "sync.device_revoke_confirm" to "Potwierdzam odebranie dostępu temu urządzeniu",
    "sync.device_revoke_scope" to "Odbiera dostęp tego urządzenia tutaj. Scalona historia i pozostałe powiązania zostają. Odwołaj powiązanie także na drugim urządzeniu.",
    "sync.device_revoke" to "Odbierz dostęp urządzeniu",
    "sync.reset_warning" to "Reset usuwa także powiązania urządzeń. Aby synchronizować ponownie, jawnie rozpocznij nową historię i ponownie połącz urządzenia.",
    "sync.reset_failed" to "Reset nie został ukończony. Sprawdź pamięć i spróbuj ponownie; synchronizacja pozostaje zablokowana dla bezpieczeństwa.",
    "sync.reset_required" to "Aby rozpocząć nową historię synchronizacji, najpierw świadomie zresetuj postępy nauki w Ustawieniach. Stary dziennik zostanie zachowany lokalnie. Nic nie jest resetowane automatycznie.",
    "sync.error.history_mismatch" to "Urządzenia mają różne generacje historii. Zresetuj historię synchronizacji na drugim urządzeniu przed ponownym sparowaniem.",
    "sync.error.content_missing" to "Zestaw talii różni się między urządzeniami. Wybierz scalanie lub jedno z urządzeń w synchronizacji profili.",
    "sync.new_history_confirm" to "Zgadzam się rozpocząć nową historię synchronizacji",
    "sync.new_history_scope" to "Stary dziennik pozostaje na tym urządzeniu, ale nie wchodzi do nowej historii synchronizacji. Przed dołączeniem zresetuj też historię synchronizacji na drugim urządzeniu. Stare parowania zostaną odrzucone.",
    "sync.new_history" to "Rozpocznij nową historię synchronizacji",
    "sync.reset_blocked" to "Po zresetowaniu historii synchronizacja jest zablokowana, aby stara historia nie wróciła automatycznie. Rozpocznij nową historię synchronizacji, aby sparować ponownie.",

    "sync.title" to "Synchronizacja urządzeń",
    "sync.enabled" to "Automatyczna synchronizacja",
    "sync.scope" to "W sieci lokalnej, gdy obie aplikacje są otwarte. Zaczyna się dopiero po włączeniu synchronizacji i sparowaniu urządzeń.",
    "sync.status.off" to "Synchronizacja wyłączona",
    "sync.status.unpaired" to "Brak sparowanego urządzenia",
    "sync.status.waiting" to "Oczekiwanie na drugie urządzenie",
    "sync.status.connecting" to "Łączenie",
    "sync.status.syncing" to "Synchronizacja historii",
    "sync.status.current" to "Ostatnia wymiana zakończona",
    "sync.status.error" to "Synchronizacja wymaga uwagi",
    "sync.last_success" to "Ostatnia udana synchronizacja: {time}",
    "sync.error.network" to "Nie można połączyć się z drugim urządzeniem. Otwórz obie aplikacje w tej samej sieci lokalnej.",
    "sync.error.invalid" to "Zaproszenie jest nieprawidłowe. Sprawdź, czy tekst jest kompletny.",
    "sync.error.expired" to "Zaproszenie wygasło. Utwórz nowe.",
    "sync.error.trust" to "Nie można potwierdzić zaufania do urządzenia. Sparuj ponownie za pomocą nowego zaproszenia.",
    "sync.error.merge" to "Synchronizacja nie została ukończona. Sprawdź, czy oba urządzenia są w tej samej sieci Wi-Fi i otwórz Ikna na obu, a następnie spróbuj ponownie.",
    "sync.error.unavailable" to "Synchronizacja lokalna jest niedostępna na tym urządzeniu.",
    "sync.consent" to "To moje zaufane urządzenie",
    "sync.merge_scope" to "To ustanawia zaufane połączenie. Przed scaleniem danych osobno sprawdź i zatwierdź zmiany profilu.",
    "sync.address" to "Adres lokalny do zaproszenia",
    "sync.create" to "Utwórz zaproszenie",
    "sync.invitation_private" to "Tajne zaproszenie jest ważne 5 minut. Zaznacz je i skopiuj wyłącznie na swoje zaufane urządzenie.",
    "sync.paste" to "Wklej zaproszenie z drugiego urządzenia",
    "sync.pair" to "Sparuj urządzenia",
    "sync.revoke" to "Rozłącz i cofnij parowanie",

    "backup.001" to "Nie udało się ukończyć zapisywania. Sprawdź wolne miejsce i dostęp do folderu, a następnie spróbuj ponownie.",
    "restore.001" to "Nie udało się ukończyć przywracania. Sprawdź plik i spróbuj ponownie.",
	// Напоминание
	"app.001" to "Przypomnienie",
	// Одно напоминание в день, если минимум ещё не сделан
	"app.002" to "Jedno przypomnienie dziennie, tylko jeśli minimum nie jest jeszcze zrobione",
	// Не удалось прочитать файл
	"font.001" to "Nie udało się odczytać pliku",
	// Файл слишком большой для шрифта
	"font.002" to "Plik jest za duży jak na czcionkę",
	// Не удалось сохранить шрифт
	"font.003" to "Nie udało się zapisać czcionki",
	// Не удалось сохранить шрифт
	"font.004" to "Nie udało się zapisać czcionki",
	// Это не файл шрифта
	"font.005" to "To nie jest plik czcionki",
	// Это коллекция шрифтов .ttc — нужен один шрифт, .ttf или .otf
	"font.006" to "To kolekcja czcionek .ttc — potrzebna jest jedna czcionka, .ttf albo .otf",
	// Это веб-шрифт .woff — Android его не читает, нужен .ttf или .otf
	"font.007" to "To czcionka webowa .woff — Android jej nie czyta, potrzebny .ttf albo .otf",
	// Это не файл шрифта
	"font.008" to "To nie jest plik czcionki",
	// Файл шрифта повреждён
	"font.009" to "Plik czcionki jest uszkodzony",
	// Файл шрифта обрезан
	"font.010" to "Plik czcionki jest ucięty",
	// Файл шрифта обрезан
	"font.011" to "Plik czcionki jest ucięty",
	// В шрифте нет таблицы символов
	"font.012" to "W czcionce nie ma tablicy znaków",
	// В шрифте нет самих букв
	"font.013" to "W czcionce nie ma samych liter",
	// Своя колода
	"deckrepo.001" to "Własna talia",
	// Статистика
	"stats.a11y.activity" to "Dni z nauką: {active} z {total}.",
    "stats.a11y.hours" to "Godzina z najlepszym zaobserwowanym wynikiem: {hours}",
    "stats.a11y.hour" to "{hour}: przypomniano {percent}%; liczba powtórek: {answers}.",
    "stats.a11y.small_sample" to "Mała próba.",
    "stats.a11y.forecast_day" to "Następne {days} dni, od jutra. Zaplanowane powtórki: {reviews}.",
    "stats.a11y.no_data" to "Brak danych.",
    "stats.export" to "Pobierz statystyki", "stats.period" to "Okres", "stats.format" to "Format", "stats.all" to "Cała historia", "stats.save" to "Zapisz", "stats.next" to "Następna powtórka", "stats.recall_sample" to "Za mało powtórek, by ocenić zapamiętanie.", "stats.001" to "Profil",
	// ПОСЛЕДНИЕ 30 ДНЕЙ
	"stats.002" to "OSTATNIE 30 DNI",
	// Каждая метка — день с занятием, справа сегодня. Пропуск ничего не обнуляет и не обрывает:
	"stats.003" to "Każdy znacznik to dzień z nauką, dziś po prawej. Przerwa niczego nie zeruje i nie przerywa: nie ma tu serii, nie ma czego łamać.",
	// НОРМА ДНЯ
	"stats.004" to "HISTORIA",
	// Карточек в день. Посчитано по твоим последним дням, пересчитывается само.
	"stats.005" to "FRAZY W NAUCE",
	// Ориентир на первые дни, а не измерение. Свою цифру посчитаю, когда наберётся хотя бы три д
	"stats.006" to "ODPOWIEDZI · 30 DNI",
	// СЛОВ В ПАМЯТИ
	"stats.007" to "AKTYWNE DNI · 30",
	// ОТВЕЧЕНО СЕГОДНЯ
	"stats.008" to "Cel trafia tutaj po pierwszej prawdziwej odpowiedzi. Cele i odpowiedzi liczone są z całej historii, aktywne dni — z ostatnich 30 dni. To zapis faktów, nie norma.",
	// Слова считаются отдельно от чанков: одно слово встречается в разных фразах и держится креп
	"stats.009" to "Słowa liczone są osobno od chunków: jedno słowo pojawia się w różnych zwrotach i trzyma się mocniej niż każdy z nich.",
	// ВЕРНЁТСЯ ЗА 14 ДНЕЙ
	"stats.010" to "NAJBLIŻSZE POWTÓRKI",
	// Сколько карточек подошлёт по сроку. Если где-то вырастает гора — новые чанки в те дни доба
	"stats.011" to "Prognoza z bieżącego harmonogramu na następne 14 dni. Zmieni się po nowych odpowiedziach; nie jest obietnicą ani dzienną normą.",
	// УДЕРЖАНИЕ
	"stats.012" to "UTRZYMANIE",
	// Нужно хотя бы 20 повторений, чтобы это была цифра, а не догадка. Сейчас их
	"stats.013" to "Potrzeba co najmniej 20 powtórek, żeby to była liczba, a nie zgadywanie. Na razie jest ich ",
	// Из
	"stats.014" to "Z ",
	//  повторений за месяц вспомнилось
	"stats.015" to " powtórek w miesiącu przypomniało się ",
	// %. Считаются только повторения — первую встречу забыть нельзя.
	"stats.016" to "%. Liczą się tylko powtórki — pierwszego spotkania nie da się zapomnieć.",
	// Расписание метит примерно в 90%. Ниже 80% — интервалы для тебя длинноваты. Нагрузка подстр
	"stats.017" to "Harmonogram celuje w około 90%. Poniżej 80% oznacza, że obecne odstępy mogą być za długie; planista dostosuje kolejne po nowych odpowiedziach. To mówi o harmonogramie, nie o tobie.",
	// Расписание метит примерно в 90%. Выше 95% — повторов больше, чем нужно: память выдержала б
	"stats.018" to "Harmonogram celuje w około 90%. Powyżej 95% odstępy mogą być krótsze niż potrzeba. Planista dostosuje je po kolejnych odpowiedziach; nie trzeba gonić za procentem.",
	// Расписание метит примерно в 90%, и сейчас всё в этом коридоре. Трогать ничего не надо.
	"stats.019" to "Harmonogram celuje w około 90%, a obecne obserwacje mieszczą się w tym korytarzu — interwały dobrano dobrze. To pomiar, nie cel.",
	// МИНУТ СЕГОДНЯ
	"stats.020" to "MINUT DZIŚ",
	// ЗА НЕДЕЛЮ
	"stats.021" to "W TYGODNIU",
	// Считается только время с карточкой на экране: паузы, когда телефон отложен, сюда не попада
	"stats.022" to "Liczy się tylko czas z kartą na ekranie: przerwy, gdy telefon leży, tu nie wchodzą. Jedna karta zajmuje ci około ",
	//  сек.
	"stats.023" to " sek.",
	// Считается только время с карточкой на экране: паузы, когда телефон отложен, сюда не попада
	"stats.024" to "Liczy się tylko czas z kartą na ekranie: przerwy, gdy telefon leży, tu nie wchodzą.",
	// КОГДА ИДЁТ ЛУЧШЕ
	"stats.025" to "KIEDY ŁATWIEJ SOBIE PRZYPOMNIEĆ",
	// Лучше всего вспоминается около
	"stats.026" to "Z zebranych danych najlepiej przypomina się około ",
	// . Это не приказ заниматься именно тогда — просто в этот час тебе дешевле, и напоминание ра
	"stats.027" to ". To obserwacja, nie zalecenie, by uczyć się właśnie o tej porze.",
	// Пока рано выделять час: нужно хотя бы 12 повторений внутри одного часа. Бледные столбики —
	"stats.028" to "Za wcześnie, by wskazać godzinę: potrzeba co najmniej 12 powtórek w każdej z trzech różnych godzin. Do tego czasu blok czeka na dane zamiast wymyślać „najlepszą porę”.",
	// НЕ ДЕРЖИТСЯ
	"stats.029" to "DO WZMOCNIENIA",
	// Пока таких нет: ничего не забывалось по четыре раза и больше.
	"stats.030" to "Na razie takich celów nie ma. Pojawią się tu te zapomniane cztery razy lub więcej.",
	// Справа — сколько раз фраза забывалась. Это про фразу, а не про тебя: обычно она слишком дл
	"stats.031" to "Po prawej: ile razy cel został zapomniany. To sygnał o celu lub jego kontekście, nie ocena ciebie.",
"stats.033" to "JUTRO",
	// СЕГОДНЯ
	"stats.032" to "+1",
	// Не удалось открыть файл
	"set.001" to "Nie udało się otworzyć pliku",
	// Не удалось открыть файл
	"set.002" to "Nie udało się otworzyć pliku",
	// Шрифт применён:
	"set.003" to "Czcionka zastosowana: ",
	// Без разрешения на уведомления напоминание не придёт
	"set.004" to "Bez zgody na powiadomienia przypomnienie nie przyjdzie",
	// Файл настроек повреждён
	"set.005" to "Plik ustawień jest uszkodzony",
	// Настройки восстановлены
	"set.006" to "Ustawienia przywrócone",
	// Настройки восстановлены. Шрифт «
	"set.007" to "Ustawienia przywrócone. Czcionkę «",
	// » нужно выбрать заново — сам файл шрифта твой, и в бэкап он не кладётся.
	"set.008" to "» trzeba wybrać na nowo — plik czcionki jest twój i nie trafia do kopii.",
	// Добавлено ответов:
	"set.009" to "Dodano odpowiedzi: ",
	//  · пересчитано
	"set.010" to " · przeliczono ",
	//  · пропущено
	"set.011" to " · pominięto ",
	// Настройки
	"set.012" to "Ustawienia",
	// Нагрузка
	"set.013" to "Obciążenie",
	// Сколько повторений в день считать нормой. От этого зависит, сколько новых чанков придёт за
	// АВТО
	"set.015" to "AUTO",
	// РУЧНОЙ
	"set.016" to "RĘCZNY",
	// СЕЙЧАС ·
	"set.017" to "TERAZ · ",
	// КАРТОЧЕК В ДЕНЬ
	"set.018" to "KART DZIENNIE",
	// Вид
	"set.019" to "Wygląd",
	// Анимации
	"set.020" to "Animacje",
	// Карточки улетают, конец дня с анимацией
	// Вибрация
	"set.022" to "Wibracje",
	// Короткий отклик на свайп
	// Язык
	"set.024" to "Język",
	// Язык самого приложения. На колоды он не влияет: переводы в карточках остаются такими, каки
	// Озвучка
	"set.026" to "Mowa",
	// Говорит движок синтеза речи, который уже стоит на телефоне. Ничего не скачивается и ничего
	"set.027" to "Mówi silnik już zainstalowany w telefonie. Nic się nie pobiera i nic nie idzie do sieci.",
	// Читать вслух
	"set.028" to "Czytaj na głos",
	// Значок звука появляется только там, где он не выдаёт ответ
	"set.029" to "Znak dźwięku pojawia się tylko tam, gdzie nie zdradza odpowiedzi",
	// смотрю, что есть на телефоне…
	"set.030" to "sprawdzam, co jest w telefonie…",
	// На телефоне нет движка синтеза речи. Подойдёт любой офлайновый — например RHVoice или Sher
	"set.031" to "W telefonie nie ma silnika syntezy mowy. Wystarczy dowolny offline'owy — na przykład RHVoice albo SherpaTTS z F-Droid. Po instalacji wróć tutaj.",
	// НАСТРОЙКИ СИНТЕЗА РЕЧИ
	"set.032" to "USTAWIENIA SYNTEZY MOWY",
	// Не нашёл этот раздел в настройках телефона
	"set.033" to "Nie znalazłem tej sekcji w ustawieniach telefonu",
	// Движок есть, но офлайн-голосов для этих языков в нём нет. Их надо доставить — один раз, и
	"set.034" to "Silnik jest, ale nie ma w nim głosów offline dla tych języków. Trzeba je dociągnąć — raz, a potem działają bez sieci.",
	// ДОУСТАНОВИТЬ ГОЛОСА
	"set.035" to "DOINSTALUJ GŁOSY",
	// Движок не умеет докачивать голоса сам — посмотри в его настройках
	"set.036" to "Silnik nie umie sam dociągać głosów — zajrzyj do jego ustawień",
	// офлайн-голосов для этого языка нет
	"set.037" to "brak głosów offline dla tego języka",
	// ПО УМОЛЧАНИЮ
	"set.038" to "DOMYŚLNY",
	// Первый звук после запуска может задуматься на пару секунд — движок просыпается. Следующая
	"set.039" to "Pierwszy dźwięk po starcie może chwilę pomyśleć — silnik się budzi.",
	// Шрифт
	"set.040" to "Czcionka",
	// Свой .ttf или .otf для текста карточек и заголовков. Служебные подписи остаются моноширинн
	"set.041" to "Geologica jest główną czcionką Ikna. Możesz użyć czcionki systemowej albo wybrać własny plik .ttf/.otf; plik jest sprawdzany przed użyciem.",
	// СЕЙЧАС · СИСТЕМНЫЙ
	"set.042" to "TERAZ · GEOLOGICA",
	// СЕЙЧАС ·
	"set.043" to "TERAZ · ",
	// ВЫБРАТЬ ФАЙЛ
	"set.044" to "WYBIERZ PLIK",
	// СБРОСИТЬ
	"set.045" to "ZRESETUJ",
	// Вернул системный шрифт
	"set.046" to "Wróciła Geologica",
	// Напоминание
	"set.047" to "Przypomnienie",
	// Одно в день, и только если минимум ещё не сделан. Никаких серий и укоров.
	// Напоминать
	"set.049" to "Przypominaj",
	// в
	"set.050" to "o ",
	// выключено
	"set.051" to "wyłączone",
	// Данные
	"set.052" to "Dane",
	// Журнал ответов — единственное, что нельзя восстановить. Всё остальное считается из него за
	"set.053" to "Dziennik odpowiedzi to jedyne, czego nie da się odtworzyć. Cała reszta liczy się z niego na nowo.",
	// Авто-выгрузка раз в неделю
	"set.054" to "Auto-eksport raz w tygodniu",
	// В папку Документы/ikna
	"set.055" to "Do folderu Dokumenty/ikna",
	// ВЫГРУЗИТЬ
	"set.056" to "EKSPORTUJ",
	// Не удалось сохранить файл
	"set.057" to "Nie udało się zapisać pliku",
	// Настройки сохранены. Журнал пока пуст — выгружать нечего.
	"set.058" to "Ustawienia zapisane. Dziennik jest jeszcze pusty — nie ma czego eksportować.",
	// Журнал и настройки сохранены в Документы/ikna
	"set.059" to "Dziennik i ustawienia zapisane w Dokumenty/ikna",
	// ВОССТАНОВИТЬ
	"set.060" to "PRZYWRÓĆ",
	// Перерывы
	// Настраивать нечего и включать нечего. Приложение смотрит, сколько ты реально занимался, и
	// Редкое
	"set.063" to "Rzadkie",
	// То, что нужно раз в год или ни разу. Спрятано не потому, что сложно, а чтобы не нажать слу
	// СКРЫТЬ
	"set.065" to "UKRYJ",
	// ПОКАЗАТЬ
	"set.066" to "POKAŻ",
	// ПЕРЕСЧИТАТЬ СЛОЙ СЛОВ
	"set.067" to "PRZELICZ WARSTWĘ SŁÓW",
	// Слой слов пересчитан по журналу
	"set.068" to "Warstwa słów przeliczona z dziennika",
	// ТЕХНИЧЕСКИЙ ЭКРАН
	"set.069" to "EKRAN TECHNICZNY",
	// НАЧАТЬ ЗАНОВО
	"set.070" to "ZACZNIJ OD NOWA",
	// Стереть всё
	"set.071" to "Wymaż wszystko",
	// Полный сброс: карточки, сроки, статистика, настройки, установленные колоды и журнал ответов. Приложение ста
	"set.072" to "Fiszki, daty, statystyki, ustawienia, zainstalowane talie i dziennik odpowiedzi znikają. Dziennik jest najpierw zapisany w Documents/ikna. Zapisane profile odzyskiwania i niedokończone bazy transferu też są usuwane; automatyczny eksport obejmuje tylko bieżący profil.",
	// ТОЧНО СТЕРЕТЬ ВСЁ
	"set.073" to "NA PEWNO WYMAŻ WSZYSTKO",
	// СТЕРЕТЬ ДАННЫЕ
	"set.074" to "WYMAŻ DANE",
	// Нажми ещё раз, если правда стереть. Отмены не будет.
	"set.075" to "Naciśnij jeszcze raz, jeśli naprawdę. Cofnięcia nie będzie.",
	// второе нажатие стирает сразу
	"set.076" to "drugie naciśnięcie wymazuje od razu",
	// нажать надо дважды
	"set.077" to "trzeba nacisnąć dwa razy",
	// Начать заново?
	"set.078" to "Zacząć od nowa?",
	// Сроки карточек, статистика и слой слов обнулятся. Журнал ответов останется — из него можно
	"set.079" to "Terminy kart, statystyka i warstwa słów wyzerują się. Dziennik odpowiedzi zostaje — z niego można wszystko wrócić przyciskiem «Przywróć».",
	// НАЧАТЬ ЗАНОВО
	"set.080" to "ZACZNIJ OD NOWA",
	// Статистика обнулена
	"set.081" to "Statystyka wyzerowana",
	// ОТМЕНА
	"set.082" to "ANULUJ",
	// ФОН
	"set.083" to "TŁO",
	// ТЕКСТ
	"set.084" to "TEKST",
	// ПРИГЛУШЁННЫЙ
	"set.085" to "STONOWANY",
	// АКЦЕНТ
	"set.086" to "AKCENT",
	// КОНТРАСТ · ТЕКСТ
	"set.087" to "KONTRAST · TEKST ",
	//   ·  ПРИГЛУШЁННЫЙ
	"set.088" to "  ·  STONOWANY ",
	//   ·  АКЦЕНТ
	"set.089" to "  ·  AKCENT ",
	// что-то из этого плохо читается на своём фоне — цвет всё равно применён
	"set.090" to "coś z tego źle się czyta na swoim tle — kolor i tak zastosowany",
	// НАГРУЗКА
	"set.091" to "OBCIĄŻENIE",
	// ВИД
	"set.092" to "WYGLĄD",
	// ЯЗЫК
	"set.093" to "JĘZYK",
	// ОЗВУЧКА
	"set.094" to "MOWA",
	// ШРИФТ
	"set.095" to "CZCIONKA",
	// НАПОМИНАНИЕ
	"set.096" to "PRZYPOMNIENIE",
	// ДАННЫЕ
	"set.097" to "DANE",
	// РЕДКОЕ
	"set.098" to "RZADKIE",
	// КАК В СИСТЕМЕ
	"set.099" to "JAK W SYSTEMIE",
	// РУССКИЙ
	"set.100" to "РУССКИЙ",
	// ТЁМНАЯ
	"set.101" to "CIEMNY",
	// СВЕТЛАЯ
	"set.102" to "SZARA",
	// СВОЯ
	"set.103" to "WŁASNY",
	// шрифт
	"set.110" to "czcionka",
	// ПАЛИТРА
	"set.114" to "PALETA",
	// Цвет самого приложения. Светлая и тёмная версии — это одна палитра при разном освещении, а не две разные темы.
	// УГОЛЬ
	"set.116" to "WĘGIEL",
	// БИБЛИОТЕКА
	"set.117" to "BIBLIOTEKA",
	// ЧЕРНИЛА
	"set.118" to "ATRAMENT",
	// СЛИВА
	"set.119" to "ŚLIWKA",
	// НОЛЬ
	"set.120" to "ZERO",
	// НЕЙТРАЛЬНАЯ
	"set.121" to "KAWA",
	// РОЗА
	"set.125" to "RÓŻA",
	// ИНЕЙ
	"set.126" to "SZRON",
	// ФОСФОР
	"set.127" to "FOSFOR",
	"set.141" to "ULTRAFIOLET",
	"set.142" to "LAGUNA",
	"set.143" to "Mech",
	// ОСВЕЩЕНИЕ
	"set.122" to "OŚWIETLENIE",
	"set.128" to "WSZYSTKIE JĘZYKI",
	"set.130" to "Głos telefonu",
	"set.131" to "Czyta języki, których nie czyta żaden twój model",
	"set.132" to "Czytaj za każdym razem",
	"set.133" to "Karta czyta się sama przy każdym pokazaniu",
	"set.134" to "Karta czyta się sama tylko przy pierwszym spotkaniu",
	"set.135" to "Kart wyjętych z obiegu: ",
	"set.136" to "Przywróć je",
	"set.137" to "Karty wróciły",
	"set.138" to "Aktualizacje",
	"set.139" to "Aplikacja instaluje się z pliku, więc o nowej wersji nie powie nic poza nią samą.",
	"set.140" to "AKTUALIZACJA",
	// БЕТА
	"set.123" to "BETA",
	// Пока в бете и по умолчанию выключено: как звучит голос, решает движок на телефоне, а плохой голос хуже тишины.
	"set.124" to "Na razie w wersji beta i domyślnie wyłączone: jak brzmi głos, decyduje silnik w telefonie, a zły głos jest gorszy od ciszy.",
	// ← НАЗАД
	"dbg.001" to "WSTECZ",
	// ВЫГРУЗИТЬ ЖУРНАЛ ОТВЕТОВ
	"dbg.002" to "EKSPORTUJ DZIENNIK ODPOWIEDZI",
	// Файл: Документы/ikna/
	"dbg.003" to "Plik: Dokumenty/ikna/",
	// Не удалось сохранить файл
	"dbg.004" to "Nie udało się zapisać pliku",
	// ПЕРЕСЧИТАТЬ СЛОЙ СЛОВ
	"dbg.005" to "PRZELICZ WARSTWĘ SŁÓW",
	// Слой слов пересчитан
	"dbg.006" to "Warstwa słów przeliczona",
	// ПЕРЕСОБРАТЬ ПЛАН ДНЯ
	"dbg.007" to "PRZEBUDUJ PLAN DNIA",
	// План на сегодня пересобран
	"dbg.008" to "Plan na dziś przebudowany",
	// Решения регулятора по дням
	"dbg.009" to "Decyzje regulatora dzień po dniu",
	//   новых=
	"dbg.010" to "  nowe=",
	//   к повтору=
	"dbg.011" to "  do powtórki=",
	//   прогноз3д=
	"dbg.012" to "  prognoza3d=",
	//   долг=
	"dbg.013" to "  zaległość=",
	//   точность=
	"dbg.014" to "  celność=",
	//   запас=
	"dbg.015" to "  zapas=",
	// Не получилось прочитать ни одной строки
	"deck.001" to "Nie udało się odczytać ani jednej linii",
	// Добавлено чанков:
	"deck.002" to "Dodano chunków: ",
	// , пропущено
	"deck.003" to ", pominięto ",
	// Колоды
    "deck.background_title" to "Tło ekranu talii",
    "deck.background_classic" to "Domyślne",
    "deck.background_tonal" to "Gradient",
    "deck.background_solid" to "Jednolite",
    "deck.background_glow" to "Poświata",
    "deck.background_grid" to "Siatka",
    "deck.background_emblem" to "Emblemat",
    "deck.background_dots" to "Kropki",
    "deck.background_diagonal" to "Linie",
    "deck.background_waves" to "Fale",
    "deck.background_anim" to "Animacja tła talii",
    "set.ui_sounds" to "Dźwięki interfejsu",
    "set.app_icon" to "IKONA APLIKACJI",
    "set.app_icon_match" to "Zgodnie z paletą",
    "set.app_icon_hint_android" to "Ikona na ekranie głównym zaktualizuje się po opuszczeniu aplikacji.",
    "set.app_icon_hint_desktop" to "Zmienia ikonę okna i paska zadań podczas działania Ikny.",
    "support.description" to "Fiszki do nauki języków i innych tematów.",
    "support.changelog" to "Co nowego",
    "support.repo" to "GitHub",
    "support.issue" to "Zgłoszenia",
    "support.mail" to "Gmail",
    "support.author" to "Profil",
    "support.site" to "Strona",
    "support.open_failed" to "Nie udało się otworzyć odnośnika.",
    "deck.empty_title" to "Brak talii",
    "mcp.001" to "Połącz przez Ikna MCP",
    "mcp.002" to "Agent AI przygotowuje fiszki i talie przez lokalny serwer ikna_mcp.py, pokazuje podgląd i zapisuje gotowy plik w folderze staging.",
    "mcp.003" to "Kopiuj konfigurację MCP",
    "mcp.004" to "Skopiowano konfigurację MCP",
    "mcp.005" to "Otwórz plik z folderu MCP",
    "mcp.006" to "Instrukcja MCP",
    "mcp.007" to "Folder staging: ",
    "mcp.008" to "Wpisz ścieżki do środowiska Python (z pakietem mcp) oraz do tools/ikna_mcp.py.",
    "support.pillar_local_title" to "Lokalnie i offline",
    "support.pillar_local_body" to "Talie, historia i harmonogram pozostają na urządzeniu i działają bez internetu.",
    "support.pillar_private_title" to "Bez kont i śledzenia",
    "support.pillar_private_body" to "Zero rejestracji, telemetrii, reklam ani sztucznych serii dni.",
    "support.pillar_engine_title" to "FSRS-6 i riar-manage",
    "support.pillar_engine_body" to "Interwały dopasowują się do pamięci, a skończony plan dnia chroni przed przeciążeniem.",
	"deck.panel_show" to "Pokaż talie", "deck.panel_hide" to "Ukryj talie", "support.title" to "O Iknie", "support.body" to "Jeśli lubisz Iknę, dodaj gwiazdkę oficjalnemu repozytorium na GitHubie. Masz pomysł lub znalazłeś błąd? Otwórz zgłoszenie albo napisz e-mail. Twoje uwagi pomagają rozwijać Iknę.", "deck.hidden" to "Ukryte fiszki", "deck.restore_card" to "Przywróć fiszkę", "deck.language_unknown" to "Nieokreślony lub mieszany", "deck.004" to "Talie",
	// Пока ни одной колоды. Плюс сверху добавит файл .jsonl.
	"deck.005" to "Nie ma jeszcze talii. Plus na dole ma prompt dla AI i miejsce na wklejenie.",
	// читаю файл…
	"deck.006" to "czytam plik…",
	// СЕГОДНЯ
	"today.return" to "Możesz wrócić do nauki.", "today.start" to "Rozpocznij naukę", "today.resume" to "Kontynuuj naukę", "today.deck_change_failed" to "Nie udało się zmienić talii. Spróbuj ponownie.", "today.reviews" to "Dzisiaj tylko powtórki.", "deck.007" to "DZIŚ",
	// ничего не ждёт
	"deck.008" to "nic nie czeka",
	// сегодня
	"deck.009" to "dziś ",
	// на сегодня нет
	"deck.010" to "na dziś nic",
	// введено
	//  из
	//  · знаешь
	// карточек
	"deck.014" to "kart",
	// карточка
	"deck.015" to "karta",
	// карточки
	"deck.016" to "karty",
	// карточек
	"deck.017" to "kart",
	"deck.018" to " · <1 min",
	"deck.019" to " min",
	"add.001" to "Nowa talia",
	"add.002" to "Talia to zwykły tekst. Jedna linia to jedna karta: fraza, zdanie z tą frazą i tłumaczenie, oddzielone |.",
	"add.003" to "Skopiuj prompt i wyślij go dowolnej AI.",
	"add.004" to "Napisz jej język i temat: „polski, kuchnia, 100 kart”.",
	"add.005" to "Skopiuj całą odpowiedź albo zapisz ją do pliku.",
	"add.006" to "Wróć tutaj i wklej tekst albo wybierz plik.",
	"add.007" to "Skopiuj prompt",
	"add.008" to "Zapisz prompt jako plik",
	"add.009" to "Prompt skopiowany",
	"add.010" to "Prompt zapisany",
	"add.011" to "Nie udało się zapisać promptu",
	"add.012" to "Wklej tutaj linie talii",
	"add.013" to "Wklej przykład",
	"add.014" to "Dodaj z tekstu",
	"add.015" to "Wybierz plik",
	"add.016" to "FRAZA | ZDANIE Z TĄ FRAZĄ | TŁUMACZENIE",
	"add.017" to "czytam…",
	"add.018" to "Ten plik jest za duży na talię",
	"add.019" to "Nie udało się odczytać pliku",
	"add.020" to "Najpierw wklej tekst",
	"add.text_already_installed" to "Ta talia jest już zainstalowana.",
	"add.021" to "Dodano kart: ",
	"add.022" to ", pominięto linii: ",
	"add.023" to "Linia ",
	"add.024" to " — ",
	"add.025" to "Żadna linia się nie nadała",
	"add.026" to "Gotowe",
    "add.ai_scheduled" to "Nowe fiszki pojawią się w Twoim planie dnia.",
	"add.027" to "get used to|It takes a while to get used to the noise.|przyzwyczaić się\nkeep an eye on|Can you keep an eye on my bag?|przypilnować",
	"add.028" to "Przykład wklejony",
	"add.029" to "Wyczyść",
	"add.030" to "Moja talia",
	"add.031" to "linia nie ma trzech części",
	"add.032" to "puste pole",
	"add.033" to "frazy nie ma w zdaniu",
	"add.034" to "linia jest za długa",
	"add.035" to "ta fraza już była",
	"share.001" to "udostępnij",
	"share.002" to "Wyślij talię",
	"share.003" to "nie udało się udostępnić",
	"share.004" to "w tej talii nie ma jeszcze czego wysłać",
	// Экран одной колоды
	"dp.001" to "W użyciu",
	"dp.002" to "Wyłączona",
	"dp.003" to "Język talii",
	"dp.004" to "Potrzebny do lektora. Zaimportowana talia bierze język z fiszek — tutaj można go poprawić.",
	"dp.005" to "bez lektora",
	"dp.006" to "Wyślij talię",
	"dp.007" to "Usuń talię",
	"dp.008" to "Naciśnij jeszcze raz, jeśli na pewno",
	"dp.009" to "Znikną karty tej talii i ich terminy. Odpowiedzi zostaną w statystykach — ten dziennik nigdy nie jest nadpisywany.",
	"dp.010" to "Dodaj karty",
	"dp.011" to "Dodaję…",
	"dp.013" to "Nazwa talii",
	"dp.014" to "Wymowa",
	"dp.015" to "Jak brzmi fraza. Zapis angielski zrozumie prawie każdy, IPA jest dokładniejsza.",
	"dp.016" to "Angielski",
	"dp.017" to "IPA",
	"dp.018" to "Wyłączona",
	"dp.019" to "Nic nie jest pokazywane",
	"dp.020" to "Przegląd",
	"add.036" to "jak to działa",
	"add.037" to "ukryj",
	"add.038" to "Język, którego się uczysz",
	"add.040" to "O co poprosić model",
	"add.041" to "Ile kart",
	"add.042" to "Język znaczeń",
	"add.043" to "zaczynam",
	"add.044" to "potrafię rozmawiać",
	"add.045" to "swobodnie",
	"add.046" to "Poziom",
	"add.047" to "Temat lub sytuacja",
	"add.048" to "na przykład kawiarnie i zamawianie jedzenia",
	"add.049" to "Odpowiedzi trafią do samego promptu, w czacie nie trzeba już nic dopisywać.",
	"add.050" to "Warto sprawdzić, linii: ",
	"add.051" to "znaczenie powtarza sam termin",
	"add.052" to "niepewne sformułowanie",
	"add.053" to "to znaczenie już było wyżej",
	"add.054" to "są liczby — sprawdź je w źródle",
	"add.055" to "Czego się uczymy",
	"add.056" to "języka",
	"add.057" to "przedmiotu",
	"add.058" to "Talia przedmiotowa nie jest czytana na głos i nie każe mówić — tylko rozpoznać i przypomnieć.",
	"add.059" to "mam podstawy",
	"add.060" to "Przedmiot i dział",
	"add.061" to "na przykład neurobiologia, plastyczność synaptyczna",
	"add.062" to "Język kart",
	"add.063" to "Wklej ze schowka",
	"add.064" to "Schowek nie ma tekstu",
	"add.065" to "wierszy",
	"add.066" to "znaków",
	"add.067" to "POKAŻ TEKST",
	"add.068" to "UKRYJ TEKST",
	"add.069" to "i jeszcze wierszy: ",
	"add.070" to "podziały wierszy zginęły po drodze i tego wiersza nie udało się rozłożyć. Naciśnij „wklej ze schowka”: klawiatura ucina duże wklejenia",
	"add.071" to "Tekst był dłuższy niż limit i został ucięty. Podziel talię na dwie części.",
	"add.072" to "Jeśli nie ma gotowej talii",
	"add.073" to "Droga opcjonalna: poproś model o talię. To, co wróci, trzeba przejrzeć okiem.",
	"add.074" to "SPOSÓB Z MODELEM",
	// тап в любом месте
	"card.new" to "Nowa fiszka", "card.review" to "Powtórka", "card.reveal" to "Pokaż odpowiedź", "card.002" to "dotknij gdziekolwiek",
	// ← НЕ ЗНАЮ
	"card.003" to "NIE ZNAM",
	// ЗНАЮ →
	"card.004" to "ZNAM",
	// секунду…
	"sess.001" to "chwilka…",
	// знакомство
	// МИНИМУМ СДЕЛАН
	"sess.003" to "MINIMUM ZROBIONE",
	// Колода пройдена
	"sess.004" to "Talia przerobiona",
	// На сегодня всё
	"sess.005" to "Na dziś koniec",
	// Сегодня карточек нет
	"sess.006" to "Dziś nie ma kart",
	// Повторять больше нечего — остальное ещё не подошло по сроку
	"sess.007" to "Nie ma już co powtarzać — reszcie nie minął termin",
	// ПРОВЕРИТЬ ЕЩЁ РАЗ
	"sess.008" to "SPRAWDŹ JESZCZE RAZ",
	// ЕЩЁ НЕМНОГО  +5
    "finish.introduced.1" to "Wszystkie wyrażenia z tej talii już się pojawiły. Wrócą zgodnie z harmonogramem.",
    "finish.introduced.2" to "Wszystkie wyrażenia zostały już wprowadzone. Znane karty wrócą do powtórki.",
    "finish.introduced.3" to "Pierwsze przejście przez talię dobiegło końca. Kolejne powtórki są zaplanowane.",
    "finish.introduced.4" to "To koniec nowego materiału. Kolejkę będą teraz wypełniać powtórki.",
    "finish.soon.1" to "Następna powtórka już niedługo. Jest czas na krótką przerwę.",
    "finish.soon.2" to "Kolejka czeka na następną powtórkę.",
    "finish.soon.3" to "Niedługo pojawi się kolejna karta do powtórki.",
    "finish.soon.4" to "Na razie jest spokojnie. Następna powtórka jest już zaplanowana.",
    "finish.night.1" to "Na dziś można już skończyć. Powtórki poczekają.",
    "finish.night.2" to "W tej chwili nie ma kart do powtórki. Możesz zakończyć wieczorną sesję.",
    "finish.night.3" to "Kolejka odpoczywa na noc. Wróć, gdy pojawią się powtórki.",
    "finish.night.4" to "To wszystko, co było dostępne. Czas na odpoczynek.",
    "finish.return.1" to "Na powrót wystarczy mały krok. Powtórki pojawią się zgodnie z planem.",
    "finish.return.2" to "Wracaj we własnym tempie. Na razie kolejka jest pusta.",
    "finish.return.3" to "Pierwsza sesja po przerwie może być krótka. Kolejne karty pojawią się same.",
    "finish.return.4" to "Zrób tu przerwę. Po powrocie sięgnij po karty, które będą wtedy do powtórki.",
    "finish.done.1" to "Kolejka na dziś jest pusta. Możesz zająć się resztą dnia.",
    "finish.done.2" to "Dostępne powtórki są zakończone. To dobry moment na przerwę.",
    "finish.done.3" to "Dzisiejsze karty są załatwione. Kolejka uzupełni się zgodnie z planem.",
    "finish.done.4" to "Dzisiejsza praca jest skończona. Następne wyrażenia poczekają na swoją kolej.",
    "finish.waiting.1" to "W tej chwili nie ma kart do powtórki.",
    "finish.waiting.2" to "Na razie kolejka jest pusta. Karty wrócą zgodnie z planem.",
    "finish.waiting.3" to "Do następnych powtórek możesz zająć się czymś innym.",
    "finish.waiting.4" to "Ta sesja czeka na następną powtórkę.",
	"sess.009" to "JESZCZE TROCHĘ  +5",
	// только повторения, новые чанки от этого не добавятся
	"sess.010" to "pięć kolejnych kart do powtórki; obowiązują zwykłe zasady lekcji",
	// этот ответ отменить уже нельзя
	"sess.011" to "tej odpowiedzi już nie cofniesz",
	// ответ записан
	"sess.012" to "odpowiedź zapisana",
	// ОТМЕНИТЬ
	"sess.013" to "COFNIJ",
	// ОК
	"sess.014" to "OK",
	// узнать
	"sess.015" to "rozpoznać",
	// План дня закрыт. Новые чанки придут сами завтра.
	"sess.018" to "Plan dnia zamknięty. Nowe chunki przyjdą same jutro.",
	// Первый день — берём совсем немного.
	"sess.019" to "Pierwsze dni — bardzo mało. To rozgrzewka, nie limit: plan urośnie razem z historią.",
	// Всё повторено, срок следующих ещё не наступил.
	"sess.020" to "Wszystko powtórzone, termin następnych jeszcze nie nadszedł.",
	// Повторений впереди и так много — новые слова подождут.
	"sess.021" to "Powtórek przed tobą i tak dużo — nowe słowa poczekają.",
	// Сначала разбираем накопившееся, потом новое.
	"sess.022" to "Dziś tylko najważniejsze powtórki; nowy materiał wróci, gdy będzie na niego miejsce.",
	// После перерыва сначала разогрев на старом.
	"sess.023" to "Witaj z powrotem. Zaczniemy od krótkiego, znajomego kroku.",
	// Неделя вышла тихая — новое подождёт, сроки уже сдвинуты, долгов нет.
	"sess.024" to "Spokojny tydzień — nowe może poczekać, terminy już się dostosowały.",
	// Для новых чанков поздно — познакомимся утром, повторения на месте.
	"sess.025" to "Na nowe chunki za późno — poznamy je rano, powtórki zostają.",
	// Пока старое не закрепится — без новых.
	"sess.026" to "Dopóki stare się nie utrwali — bez nowych.",
	// Режим возвращения: несколько коротких дней, без долгов.
	"sess.027" to "Witaj z powrotem. Plan już dopasował się do twojego rytmu. Dziś jeden krótki, skończony krok. Kontynuuj od miejsca, w którym jesteś.",
	// Добавлю хотя бы один новый чанк, чтобы не стоять на месте.
	"sess.028" to "Dodam choć jeden nowy chunk, żeby nie stać w miejscu.",
	// Новых чанков здесь больше нет — все уже знакомы. Повторения продолжат приходить по срокам,
	"sess.029" to "Nowych chunków tu już nie ma — wszystkie są znajome. Powtórki będą przychodzić w swoich terminach, a po nowy materiał potrzebna jest kolejna talia.",
	// следующие — сегодня в
	"sess.030" to "następne — dziś o ",
	// следующие — завтра в
	"sess.031" to "następne — jutro o ",
	// следующие — через
	"sess.032" to "następne — za ",
	// дней
	"sess.033" to "dni",
	// день
	"sess.034" to "dzień",
	// дня
	"sess.035" to "dni",
	// дней
	"sess.036" to "dni",
	//  · <1 МИН
	"sess.037" to " · <1 MIN",
	//  МИН
	"sess.038" to " MIN",
	// карточек
	"sess.039" to "kart",
	// карточка
	"sess.040" to "karta",
	// карточки
	"sess.041" to "karty",
	// карточек
	"sess.042" to "kart",
	"sess.043" to "Wczoraj wyszło dużo — dziś dzień lżejszy, bez nowego.",
	"sess.044" to "OZNACZ JAKO BŁĘDNĄ",
	"sess.045" to "Karta wyjęta z obiegu. Błąd nie trafił do statystyk.",
	"sess.046" to "termin",
	// Фразами, а не словами
	"onb.001" to "To jest",
	// Внутри — готовые чанки: короткие живые куски речи. Новые добавляются сами — ничего не надо
	"onb.002" to "Stworzyłem ikna, ponieważ współczesny rynek aplikacji SRS kształtują głównie zespoły marketingowe, których nie obchodzi, ile naprawdę udaje się nauczyć ani jak skuteczna jest nauka. Innym powodem jest to, że obecnie nie ma aplikacji do nauki przedmiotów i języków zaprojektowanych dla osób neuroróżnorodnych, na przykład osób z ADHD. Chcę pomóc uniknąć problemów, które pojawiają się w innych aplikacjach podczas prób nauczenia się lub opanowania czegoś.",
	// Пропуск — не провал
	"onb.003" to "Każdego dnia aplikacja układa skończony plan.",
	// Если день или неделя пропали, завала на входе не будет. Старое уйдёт в тихий пул и будет в
	"onb.004" to "Gdy plan jest ukończony, to wszystko na dziś. Liczba kart zmienia się stopniowo i zależy od poprzednich dni.",
	// Минимум — одна карточка
	"onb.005" to "Najpierw wypróbuj aplikację i zdecyduj, czy jest ci potrzebna.",
	// Одна карточка закрывает день целиком. Захочется больше — есть кнопка «ещё немного», и она
	"onb.006" to "Błąd tutaj nie jest karą. Pomaga aplikacji prawidłowo zaplanować następną powtórkę.",
	// ГОТОВЛЮ КАРТОЧКИ…
	"onb.007" to "PRZYGOTOWUJĘ KARTY…",
	// ДАЛЬШЕ
	"onb.008" to "DALEJ",
	// НАЧАТЬ
	"onb.009" to "ZACZNIJ",
	// ПРОПУСТИТЬ
	"onb.010" to "POMIŃ",
	// Влево и вправо
	"onb.011" to "Postęp jest przechowywany na urządzeniu.",
	// Карточку смахивают: влево — не знаю, вправо — знаю. Можно вместо этого нажать на слово внизу. Ответ отменяется сразу после него, так что ошибиться не страшно.
	"onb.012" to "Możesz go wyeksportować, przenieść lub całkowicie usunąć w ustawieniach. Jestem otwarty na krytykę i poprę twoje pomysły, jeśli okażą się przydatne. Zacznijmy od pierwszej krótkiej sesji.",
	// ОТЛИЧНОЕ
	"speaker.001" to "ŚWIETNA",
	// ХОРОШЕЕ
	"speaker.002" to "DOBRA",
	// ОБЫЧНОЕ
	"speaker.003" to "ZWYKŁA",
	// НИЗКОЕ
	"speaker.004" to "NISKA",
	// Одна карточка
	"remind.001" to "Jedna karta",
	// Одной достаточно, чтобы день был закрыт
	"remind.002" to "Jedna wystarczy, żeby dzień był zamknięty",
	// Назад
	"a11y.001" to "Wstecz",
	// Настройки
	"a11y.002" to "Ustawienia",
	// Статистика
	"a11y.003" to "Statystyki",
	// Добавить колоду
	"a11y.004" to "Dodaj talię",
	// Прочитать вслух
	"a11y.005" to "Przeczytaj na głos",
	// Колода в работе
	"a11y.006" to "Talia w użyciu",
	"a11y.007" to "Wyjaśnij liczbę",
	// Не знаю
	"a11y.008" to "Nie znam",
	// Знаю
	"a11y.009" to "Znam",
	"a11y.010" to "Ustawienia talii",
	// Озвучка
	"voice.001" to "Czytanie na głos",
	// Сейчас читает
	"voice.002" to "Teraz czyta",
	// Системный голос телефона
	"voice.003" to "Systemowy głos telefonu",
	// В этой сборке нет движка моделей — читает только системный голос
	"voice.004" to "Ta wersja nie ma silnika modeli — czyta tylko głos systemowy",
	// Модель добавлена, но не загрузилась. Читает системный голос
	"voice.005" to "Model jest, ale się nie wczytał. Czyta głos systemowy",
	// Модели нет. Читает системный голос телефона
	"voice.006" to "Nie ma modelu. Czyta systemowy głos telefonu",
	// Проверяю модель…
	"voice.007" to "Sprawdzam model…",
	// Модель загружена и готова
	"voice.008" to "Model wczytany i gotowy",
	// Проверить голос
	"voice.010" to "Sprawdź głos",
	// Своя модель
	"voice.011" to "Twoje modele",
	// Speech is local; model acquisition, catalogue and update checks need network access.
	"voice.012" to "Odczyt działa na urządzeniu. Dodaj model Kokoro lub Piper z archiwum albo folderu; ten ekran nie pobiera modeli. Katalog i sprawdzanie aktualizacji korzystają z internetu.",
	// Убрать модель
	"voice.013" to "Usuń model",
	// Язык модели
	"voice.014" to "Język modelu",
	// Любой
	"voice.015" to "Dowolny",
	// Это сборка без движка. Своя модель здесь не заработает — нужна сборка с пометкой voice.
	"voice.016" to "To wersja bez silnika. Własny model tu nie zadziała — potrzebna wersja z oznaczeniem voice.",
	// Заменить модель
	"voice.017" to "Dodaj kolejny model",
	// Копирую файлы:
	"voice.018" to "Skopiowane pliki: ",
	// Это не похоже на модель: в папке нет файла .onnx
	"voice.019" to "To nie wygląda na model: w folderze nie ma pliku .onnx",
	// Выбрана папка уровнем выше. Откройте её и выберите папку с моделью
	"voice.020" to "Wybrany folder jest o poziom wyżej. Otwórz go i wskaż folder z modelem",
	// В папке несколько моделей. Оставьте одну
	"voice.021" to "W folderze jest kilka modeli. Zostaw jeden",
	// Нет файла tokens.txt. Нужна сборка модели для sherpa-onnx, а не файлы Piper как есть
	"voice.022" to "Brak pliku tokens.txt. Potrzebna wersja modelu dla sherpa-onnx, a nie surowe pliki Piper",
	// Не удалось скопировать:
	"voice.023" to "Nie udało się skopiować: ",
	// Модель добавлена
	"voice.024" to "Model dodany",
	// Озвучка выключена в настройках
	"voice.025" to "Czytanie na głos jest wyłączone - włącz przełącznik powyżej",
	// Модели лежат на странице релизов sherpa-onnx, раздел tts-models. Kokoro — английский, Piper — почти любой язык, включая русский и польский.
	"voice.026" to "Modele są na stronie wydań sherpa-onnx, w sekcji tts-models. Kokoro — angielski, Piper — prawie każdy język, w tym polski i rosyjski.",
	// Нет файла voices.bin. Скачивание Kokoro оборвалось
	"voice.027" to "Brak pliku voices.bin. Pobieranie Kokoro się nie dokończyło",
	// Нет данных для произношения: ни espeak-ng-data, ни lexicon
	"voice.028" to "Brak danych do wymowy: ani espeak-ng-data, ani lexicon",
	// Добавить модель
	"voice.029" to "Dodaj model",
	"voice.030" to "Czytaj karty na głos",
	"voice.031" to "Gdy to jest wyłączone, karty milczą — nawet z modelem",
	"voice.032" to "Kto przeczyta które talie",
	"voice.033" to "czyta model",
	"voice.034" to "czyta głos telefonu",
	"voice.035" to "nikt: model nie zna tego języka, a telefon nie ma dla niego głosu",
	"voice.036" to "Model mówi jednym językiem. Język talii bierze się z fiszek i można go zmienić na jej stronie.",
	"voice.037" to "BEZ JĘZYKA",
	"voice.038" to "wyłączony",
	"voice.039" to "Numer głosu",
	"voice.040" to "Każdy język czyta jeden model",
	"voice.041" to "Dodaj archiwum .tar.bz2",
	"voice.042" to "To nie jest archiwum z modelem",
	"voice.043" to "Za mało miejsca: rozpakowany model jest około trzy razy większy",
	"voice.044" to "Aplikacja sama rozpakuje archiwum",
	"voice.045" to "Język rozpoznany z nazwy modelu:",
	"voice.046" to "INNY JĘZYK",
	"voice.047" to "Ile głosów ma model, wie tylko sam model: naciśnij próbę głosu, a liczba pojawi się tutaj.",
	"voice.048" to "Prędkość",
	"voice.049" to "Rozpakowuję:",
	"voice.050" to "Duży model rozpakowuje się kilka minut: bzip2 rozkłada procesor telefonu.",
	"voice.051" to "Możesz opuścić ten ekran — instalacja trwa dalej. Nie zwijaj aplikacji na długo.",
	// Оформление
	"look.001" to "Wygląd",
	// Буквы и цвет квадрата в списке колод. Видно только вам: тому, кому отправите колоду, придут только карточки.
	"look.002" to "Litery i kolor kwadratu na liście talii. Widzisz tylko ty: ten, komu wyślesz talię, dostanie same karty.",
	// Цвет квадрата
	"look.003" to "Kolor kwadratu",
	// 1-2 символа. Оставьте пустым - буквы подберутся сами.
	"look.004" to "Jeden lub dwa znaki. Puste - kwadrat wybierze sam.",
	// Логотип ikna
	"bar.001" to "Znak ikna",
	// Слева в нижнем баре. Выключите — место уйдёт кнопкам
	// Под левую руку
	"bar.dock_top" to "Nawigacja u góry", "bar.003" to "Pod lewą rękę",
    "bar.dock_full" to "Pasek nawigacji na całą szerokość",
    "bar.compact_sidebar" to "Kompaktowy panel talii",
    "pc.026" to "Pokaż lub ukryj panel talii",
    "pc.027" to "Powrót do fiszek",
    "deck.ctx_pause" to "Wstrzymaj talię",
    "deck.ctx_resume" to "Wznów talię",
    "deck.ctx_paused" to "Wstrzymana",
    "card.look_title" to "Fiszki",
    "card.look_surface" to "Powierzchnia fiszki",
    "card.look_quiet" to "Spokojna",
    "card.look_paper" to "Papier",
    "card.look_editorial" to "Bez ramki",
    "card.look_align" to "Wyrównanie tekstu",
    "card.look_align_start" to "Do lewej",
    "card.look_align_center" to "Wyśrodkowany",
    "card.look_size" to "Rozmiar tekstu",
    "card.look_size_compact" to "Kompaktowy",
    "card.look_size_normal" to "Normalny",
    "card.look_size_large" to "Duży",
    "card.look_minimal" to "Ukryj nagłówek fiszki podczas nauki",
	// Нижний бар зеркалится: плюс уходит в левый угол, остальные кнопки — вправо

	// The update window and the update section in settings.
	"upd.001" to "DOSTĘPNA AKTUALIZACJA",
	"upd.002" to "Rozmiar: ",
	"upd.003" to "MB",
	"upd.004" to "Co nowego:",
	"upd.005" to "AKTUALIZUJ",
	"upd.006" to "POMIŃ",
	"upd.007" to "Plik pobiera sama aplikacja — pasek i procenty widzisz tutaj. Instalator Androida nałoży nową wersję na starą, karty i postępy zostają.",
	"upd.008" to "Sprawdzaj aktualizacje",
	"upd.009" to "Jedno zapytanie do strony wydań, nie częściej niż raz na dobę. Nic nie jest wysyłane. Wyłączone — żadnego połączenia.",
	"upd.010" to "SPRAWDŹ TERAZ",
	"upd.011" to "Zainstalowana: ",
	"upd.012" to "Nic nowszego. Jeśli nie ma sieci, sprawdzenie się nie udało — aplikacja tego nie rozróżni.",
	"upd.desktop_setup" to "Pobierz instalator Windows", "upd.desktop_portable" to "Pobierz wersję przenośną dla Windows", "upd.desktop_appimage" to "Pobierz AppImage dla Linuksa", "upd.013" to "STRONA WYDAŃ",
	"upd.014" to "SPRAWDZAM…",
	"upd.015" to "Odłożone: ",
	"upd.016" to "Aktualizacja do ",
	"upd.017" to "POBIERANIE",
	"upd.018" to "Plik jest pobrany. Instalator Androida nałoży nową wersję na starą — karty, postępy i ustawienia zostają.",
	"upd.019" to "ANULUJ",
	"upd.020" to "ZAINSTALUJ",
	"upd.021" to "Android poprosi o zgodę na instalowanie aplikacji z tego źródła; bez niej instalator się nie otworzy. Plik jest już pobrany i nie znika.",
	"upd.022" to "POZWÓL",
	"upd.023" to "Pobieranie się nie udało — połączenie zerwane albo plik przyszedł niecały. Można powtórzyć lub wziąć plik w przeglądarce.",
	"upd.024" to "POWTÓRZ",
	"upd.025" to "W PRZEGLĄDARCE",
	"upd.026" to "Instalowanie aktualizacji i ponowne uruchamianie ikna…",
	"upd.027" to "Plik aktualizacji został pobrany, a folder został otwarty.",
	"upd.028" to "Aplikacja sama pobierze i cicho zainstaluje aktualizację bez kreatora, a potem uruchomi się ponownie. Karty, postęp i ustawienia pozostaną na miejscu.",
	"upd.029" to "Wersje testowe (main)",
	"upd.030" to "Pobieraj najnowszy zweryfikowany commit gałęzi main do testowania zmian przed oficjalnym wydaniem.",

	"cat.001" to "Katalog talii",
	"cat.002" to "Zdania pochodzą z Tatoeby, formy słów z Wikisłownika. Licencja i autorstwo są pokazane przed pobraniem.",
	"cat.003" to "WCZYTUJĘ LISTĘ…",
	"cat.004" to "Lista nie dotarła — nie ma sieci albo strona katalogu jest nieosiągalna. Nic się nie zepsuło: wbudowana talia i tworzenie talii z modelem są na miejscu.",
	"cat.005" to "STRONA KATALOGU",
	"cat.006" to "POWTÓRZ",
	"cat.007" to "Czego się uczyć",
	"cat.008" to "Znaczenia w",
	"cat.009" to "Temat",
	"cat.010" to "Poziom",
	"cat.011" to "WSZYSTKIE",
	"cat.012" to "Ta para jest pełna: w korpusie jest dużo zdań, talie są duże.",
	"cat.013" to "Ta para jest cienka: w korpusie jest mało zdań, więc talie wyjdą krótsze. To ograniczenie źródła, nie aplikacji.",
	"cat.014" to "Dla tej pary jeszcze nic nie ma. Pełność wszystkich par jest wypisana w README projektu.",
	"cat.015" to "kart",
	"cat.016" to "Licencja: ",
	"cat.017" to "Źródło: ",
	"cat.018" to "POBIERZ",
	"cat.019" to "POBIERANIE",
	"cat.020" to "Pobieranie się nie udało — połączenie zerwane albo plik przyszedł niecały. Nic nie zostało zainstalowane, można powtórzyć.",
	"cat.021" to "Plik dotarł, ale nie udało się złożyć ani jednej karty. Talia nie została dodana.",
	"cat.022" to "Gotowe. Kart w talii: ",
	"cat.023" to "SKŁADAM TALIĘ… duże talie składają się powoli.",
	"cat.024" to "MB",
	"cat.025" to "CC BY-SA: talia zbudowana z tej i przekazana dalej idzie na tej samej licencji. Na naukę to nie ma żadnego wpływu.",
	"cat.026" to "Lista złożona: ",
	"cat.027" to "początek",
	"cat.028" to "środek",
	"cat.029" to "zaawansowany",
	"cat.030" to "Dla tych filtrów nic nie ma.",
	"cat.031" to "Gotowa talia",
	"cat.032" to "Jeśli nie chce się bawić w model: talia z katalogu, zdania napisane przez ludzi, licencja otwarta, autor wskazany.",
	"cat.033" to "OTWÓRZ KATALOG",
	"cat.034" to "JUŻ POBRANE",
	"cat.035" to "pobierz ponownie",
	"cat.036" to "POKAŻ PRZYKŁADY",
	"cat.037" to "WCZYTUJĘ PRZYKŁADY…",
	"cat.038" to "PONÓW PRZYKŁADY",
	"cat.039" to "PRZYKŁADY Z TALII",
	"cat.040" to "KARTA ",
	"cat.041" to "Z wymową",
	"a11y.011" to "Szukaj w taliach",
	"src.001" to "Źródło · ",
	"src.002" to "Ta karta jest błędna?",
	"src.003" to "Karta zostanie ukryta, a gotowe zgłoszenie z tekstem i linkiem do źródła skopiowane. Można je wkleić do GitHub Issues.",
	"src.004" to "UKRYJ I SKOPIUJ",
	"src.005" to "ANULUJ",
	"src.006" to "Karta ukryta · zgłoszenie skopiowane",
	"src.007" to "ŹRÓDŁO",
	"search.001" to "Szukaj w taliach",
	"search.002" to "Przeszukuje tylko talie już zainstalowane na tym urządzeniu. Sieć nie jest używana.",
	"search.003" to "Zwrot, zdanie lub tłumaczenie",
	"search.004" to "SZUKAJ",
	"search.005" to "SZUKAM…",
	"search.006" to "Wpisz co najmniej dwa znaki.",
	"search.007" to "W zainstalowanych taliach niczego nie znaleziono.",
	"search.008" to "Pokazano pierwszych 80 wyników — doprecyzuj zapytanie, aby skrócić listę.",
	"search.009" to "Wyszukiwanie się nie udało. Dane nie zostały zmienione; można ponowić.",
	"search.010" to "TALIA · ",
	"mig.001" to "Aktualizuję harmonogram",
	"mig.002" to "Talie i historia zostają na miejscu. Odpowiedzi są raz przeliczane przez FSRS-6.",
	"mig.003" to "Harmonogram nie został zaktualizowany",
	"mig.004" to "Nic nie usunięto: talie i historia są na miejscu. Przeliczenie można bezpiecznie powtórzyć.",
	"mig.005" to "POWTÓRZ",
	"diag.001" to "Diagnostyka",
	"diag.002" to "Tylko podsumowanie techniczne: bez nazw talii, tekstu fiszek i historii. Nic nie jest wysyłane.",
	"diag.003" to "POKAŻ DIAGNOSTYKĘ",
	"diag.004" to "UKRYJ DIAGNOSTYKĘ",
	"diag.005" to "ZBIERANIE…",
	"diag.006" to "KOPIUJ PODSUMOWANIE",
	"diag.007" to "Skopiowano diagnostykę",
	"diag.008" to "Nie udało się zebrać diagnostyki",

    "anki.001" to "Z Anki",
    "anki.002" to "Wybierz plik .apkg. Wszystko zostaje na tym telefonie.",
    "anki.003" to "Każdy plik .apkg z Anki się nada — stary i nowy.",
    "anki.005" to "WYBIERZ .APKG",
    "anki.006" to "ODCZYT PLIKU…",
    "anki.007" to "Możesz opuścić ten ekran — import trwa dalej.",
    "anki.008" to "Talie: ",
    "anki.009" to "Karty: ",
    "anki.010" to "Dodane wpisy historii: ",
    "anki.011" to "Pominiętych zapisów historii: ",
    "anki.012" to "Wstrzymane lub zakopane w Anki, nie dodane: ",
    "anki.013" to "Pominiętych fiszek: ",
    "anki.014" to "Z obrazkami lub dźwiękiem: ",
    "anki.015" to "Historia jest bardzo duża: wzięto 100 000 najnowszych ocen.",
    "anki.016" to "GOTOWE",
    "anki.017" to "IMPORTUJ KOLEJNY",
    "anki.018" to "Nie udało się odczytać tego .apkg.",
    "anki.019" to "Pakiet nie zawiera kolekcji Anki.",
    "anki.020" to "Nie udało się odczytać tej kolekcji. Dane bez zmian.",
    "anki.021" to "Plik jest uszkodzony albo jego format nie jest jeszcze czytany.",
    "anki.022" to "Pakiet przekracza bezpieczny limit 300 MB. Dane nie zmieniły się.",
    "anki.023" to "Pakiet nie ma czytelnych kart tekstowych. Dane nie zmieniły się.",
    "anki.024" to "Nic się nie zmieniło — popraw eksport i spróbuj ponownie.",
    "anki.025" to "Co się przeniosło",
    "anki.026" to "Przenieś .apkg w telefonie: talie i historię ocen bez ręcznego odtwarzania.",
    "anki.027" to "IMPORTUJ Z ANKI",
    "anki.028" to "Harmonogram powstaje tutaj od nowa — interwały Anki nie są przenoszone.",
    "anki.029" to "Źródłowy plik Anki pozostaje bez zmian.",
    "anki.030" to "Odtworzono z pól: ",
    "anki.031" to "W pliku jest tylko systemowa fiszka Anki z prośbą o aktualizację. Wyeksportuj go ponownie.",
    "anki.032" to "Języki: ",
    "anki.033" to "przedmiot",
    "anki.034" to "nieokreślony",
    "pc.001" to "Na komputerze jeszcze niedostępne",
    "pc.002" to "Spacja pokazuje odpowiedź, ←/→ odpowiadają, Z cofa",
    "pc.003" to "Sesja",
    "pc.004" to "Wybierz talię po lewej",
    "pc.005" to "Plik",
    "pc.006" to "Widok",
    "pc.007" to "Pomoc",
    "pc.008" to "Zakończ",
    "pc.009" to "Pełny ekran",
    "pc.010" to "Skróty klawiszowe",
    "pc.011" to "Folder danych",
    "pc.012" to "Ikna jest już uruchomiona",
    "pc.013" to "Ikna napotkała błąd. Szczegóły są w pliku dziennika:",
    "pc.014" to "Przeciągnij kartę: w lewo — nie wiem, w prawo — wiem",
    "pc.015" to "Talie",
    "pc.016" to "Dzisiaj",
    "pc.017" to "Minimalizuj okno",
    "pc.018" to "Maksymalizuj okno",
    "pc.019" to "Przywróć rozmiar okna",
    "pc.020" to "Zamknij okno",
    "bk.001" to "JEDEN PLIK",
    "bk.002" to "ZAPISZ DO PLIKU",
    "bk.003" to "PRZYWRÓĆ Z PLIKU",
    "bk.004" to "PLIK DLA TELEFONU",
    "bk.005" to "PRACUJĘ…",
    "bk.006" to "Zapisano: ",
    "bk.007" to "Odpowiedzi: ",
    "bk.008" to "Talie: ",
    "bk.009" to "Przyjęte odpowiedzi: ",
    "bk.010" to "Już były: ",
    "bk.011" to "Przeliczone karty: ",
    "bk.012" to "Ustawienia zastosowane",
    "bk.013" to "Nie udało się odczytać pliku",
    "bk.014" to "Nie ma czego zapisać",
    "bk.015" to "Odczytano pełny plik",
    "bk.016" to "Odpowiedzi, ustawienia i teksty talii — wszystko, czego nie da się odtworzyć.",
    "bk.017" to "Dlaczego nie ma konfliktów",
    "bk.018" to "Dziennik odpowiedzi jest tylko dopisywany, a każda odpowiedź jest rozpoznawana po karcie i czasie. Scalenie dwóch dzienników to suma zbiorów, więc jeden plik może krążyć między telefonem a komputerem dowolnie długo.",
    "bk.019" to "Te dwa pliki czyta przywracanie w aplikacji na telefonie.",
    "bk.020" to "Odczytano dziennik odpowiedzi",
    "bk.021" to "Odczytano ustawienia",
    "bk.022" to "Odczytano talię",
    "bk.023" to "Plik: ",
    "bk.024" to "Rozmiar, MB: ",
    "grading.001" to "Oceny wyliczane · eksperyment",
    "grading.002" to "Domyślnie wyłączone. Używa tylko lokalnych pomiarów po zebraniu historii. Korzyści niepotwierdzone; zmiana odstępu do ±30%. Wymagane odsłonięcie nie jest podpowiedzią ani podstawą oceny Łatwe.",
    "optimizer.001" to "Lokalne dopasowanie FSRS",
    "optimizer.002" to "Sprawdza prognozę przypominania tylko z lokalnej historii, nie stałe pamięci.",
    "optimizer.003" to "Używaj zastosowanego wyniku",
    "optimizer.004" to "Oblicz z historii",
    "optimizer.005" to "Anuluj obliczenia",
    "optimizer.006" to "Zastosuj wynik",
    "optimizer.007" to "Brak obliczeń.",
    "optimizer.008" to "Za mało historii: {count} / 500 ocenianych odpowiedzi. Powtórki przed dobą nie są oceniane.",
    "optimizer.009" to "Brak poprawy wobec standardu. To normalne, nie błąd użytkownika.",
    "optimizer.010" to "Lepsza prognoza części kontrolnej. Zastosowanie jest osobnym wyborem.",
    "optimizer.011" to "Obliczanie lokalne w tle. Możesz opuścić ekran.",
    "optimizer.012" to "Tylko przyszłe odpowiedzi. Daty i historia bez zmian. Wyłączenie przywraca standard.",
    "optimizer.013" to "Oceniane odpowiedzi",
    "optimizer.014" to "Ostatnie obliczenie",
    "optimizer.015" to "Strata kontrolna: standard / wynik; mniej = lepiej",
    "optimizer.016" to "Następne pełne obliczenie po {date}; raz na 30 dni.",
    "optimizer.017" to "Nie można odczytać lub zapisać wyniku. Nie włączono niesprawdzonych wag.",
    "optimizer.018" to "Obliczenie nieudane; model bez zmian.",
    "optimizer.019" to "Historia się zmieniła. Nic nie zapisano; spróbuj ponownie.",
    "optimizer.020" to "Anulowano; zapisany wynik bez zmian.",
    "optimizer.021" to "Aktywne standardowe wagi FSRS.",
    "optimizer.022" to "Aktywny zastosowany wynik lokalny.",
    "optimizer.023" to "Zastosowano wynik z {date}.",
    "optimizer.024" to "Pełne obliczenia raz na 30 dni.",
    "optimizer.025" to "Zapisany zaakceptowany wynik z {date}.",
    "browse.001" to "PRZEGLĄDANIE",
    "browse.006" to "Na razie nie ma czego przeglądać",
    "browse.007" to "Znane karty pojawią się tutaj po kilku powtórkach.",
    "a11y.012" to "Przeglądaj talię",
    "file.001" to "Nadpisać istniejący plik?",
    "set.149" to "PORTUGUÊS (BRASIL)",
    "pseudo.001" to "Pseudolokalizacja",
    "pseudo.002" to "Wydłuża tylko tekst interfejsu, aby ujawnić obcięcia i zbyt ciasny układ. Karty i talie pozostają bez zmian.",
    "browse.008" to "Najpierw ukończ cały dzisiejszy plan.",
    "browse.009" to "Limit przeglądania nie został jeszcze zgromadzony. Każde trzy obowiązkowe karty z ukończonych planów dają jedną kartę do przeglądania.",
    "browse.010" to "W tej talii nie ma jeszcze znanych kart. Pojawią się po dwóch udanych powtórkach w różne dni.",
    "browse.011" to "Dzisiejszy limit przeglądania został wykorzystany. Zostanie sprawdzony ponownie po następnym planie dnia.",
    "browse.012" to "Obowiązuje ograniczenie nocne. Przeglądanie zostanie sprawdzone ponownie po jego zakończeniu.",
    "browse.013" to "Najpierw trzeba zmniejszyć kolejkę obowiązkowych powtórek. Przeglądanie wróci do sprawdzenia z następnym planem.",
    "browse.014" to "Po przerwie pierwszeństwo mają zwykłe powtórki. Przeglądanie zostanie sprawdzone przy następnym planie.",
    "browse.015" to "Po kilku cichych dniach najpierw potrzebny jest zwykły plan dnia. Przeglądanie zostanie sprawdzone jutro.",
    "browse.016" to "Ostatnie odpowiedzi nie są jeszcze dość stabilne. Najpierw utrwal je w zwykłym trybie.",
    "browse.017" to "Aktywny jest tryb powrotu. Przeglądanie zostanie sprawdzone przy następnym planie.",
    "browse.018" to "Dzisiejsze obciążenie było już wysokie. Przeglądanie zostanie sprawdzone przy następnym planie.",
    "browse.019" to "Dziś działa ograniczenie ochronne. Przeglądanie zostanie sprawdzone przy następnym planie.",
    "browse.020" to "Sprawdzanie dostępności przeglądania…",
    "browse.021" to "Nie udało się sprawdzić dostępności przeglądania. Spróbuj ponownie.",
    "a11y.014" to "Zamknij powiadomienie",
    "a11y.015" to "Przeglądanie niedostępne",
    "a11y.016" to "Odwróć fiszkę",
    "a11y.017" to "Otwórz źródło",
    "a11y.018" to "Otwórz talię",
    "a11y.019" to "Otwórz dzisiejsze fiszki",
    "a11y.020" to "Na górę",
    "progress.001" to "DZISIAJ",
    "progress.002" to "TALIA",
    "inspector.001" to "Inspektor elementów",
    "inspector.002" to "Po najechaniu pokazuje wewnętrzną nazwę i granice elementu w prawym dolnym rogu. Tylko do dopracowywania interfejsu na komputerze.",
    "keys.001" to "KLAWISZE",
    "keys.002" to "Naciśnij mały krzyżyk, a potem nową kombinację. Możesz użyć od 1 do 3 klawiszy.",
    "keys.003" to "Nie wiem / w lewo",
    "keys.004" to "Wiem / w prawo",
    "keys.005" to "Pokaż odpowiedź",
    "keys.010" to "Cofnij odpowiedź",
    "keys.011" to "NACIŚNIJ KLAWISZE",
    "keys.012" to "WIĘCEJ",
    "keys.013" to "UKRYJ",
    "keys.014" to "PRZYWRÓĆ POPRZEDNIĄ",
    "keys.015" to "Użyj najwyżej trzech klawiszy",
    "keys.016" to "Ta kombinacja jest już używana",
    "keys.017" to "Ta kombinacja jest zarezerwowana przez aplikację",
    "keys.018" to "Naciśnij zwykły klawisz, nie tylko modyfikatory",
    "keys.019" to "Zmień kombinację",
    "keys.020" to "Esc anuluje wprowadzanie",
    "keys.021" to "Tego klawisza nie można użyć",

    "dev.001" to "DEV",
    "dev.002" to "Tryb deweloperski",
    "dev.003" to "Używa oddzielnego profilu testowego. Odpowiedzi, historia, statystyki i ustawienia nigdy nie zmieniają zwykłych danych nauki.",
    "dev.004" to "Tryb deweloperski służy do testów, nie do zwykłej nauki. Dane mogą być syntetyczne, a ograniczenia mogą być omijane.",
    "dev.005" to "WŁĄCZ TRYB DEWELOPERSKI",
    "dev.006" to "WRÓĆ DO ZWYKŁEGO TRYBU",
    "dev.007" to "Ikna uruchomi się ponownie z wybranym profilem danych.",
    "dev.010" to "Scenariusz syntetyczny",
    "dev.011" to "PUSTY",
    "dev.012" to "WCZESNA HISTORIA",
    "dev.013" to "DOJRZAŁA HISTORIA",
    "dev.014" to "BROWSE GOTOWE",
    "dev.015" to "BOGATE STATYSTYKI",
    "dev.016" to "POWRÓT PO PRZERWIE",
    "dev.017" to "ODBUDUJ DANE TESTOWE",
    "dev.018" to "Po ponownym uruchomieniu zastępuje dane testowe wybranym scenariuszem i resetuje ustawienia DEV. Zwykłe dane nauki pozostają bez zmian.",
    "dev.019" to "Dane testowe odbudowane",
    "dev.020" to "Dane deweloperskie",
    "dev.021" to "WŁĄCZ I URUCHOM PONOWNIE",
    "dev.022" to "ANULUJ",
    "dev.023" to "Ikna zostanie zamknięta. Otwórz ją ponownie, aby użyć wybranego profilu danych.",
    "set.150" to "GEOLOGICA",
    "set.151" to "KĄTOWY", "set.152" to "ZAOKRĄGLONY", "set.153" to "WYGLĄD INTERFEJSU",
    // Подгруппа «Редкого» и причина отключённой загрузки в каталоге
    "set.144" to "Diagnostyka i konserwacja",
    "cat.042" to "Najpierw skończy się inne pobieranie.",
    "cat.043" to "Talia jest zapisana, ale nie udało się odświeżyć planu nauki. Spróbuj odświeżyć plan ponownie.",
    "pc.021" to "Fiszki, daty, statystyki, ustawienia, zainstalowane talie i dziennik odpowiedzi znikają. Teksty talii są najpierw zapisane w folderze export. Dziennik odpowiedzi — nie: wyeksportuj go wcześniej.",
"pc.025" to "{reveal} — ujawnij · {miss} / {know} — odpowiedź · {undo} — cofnij",
    "dev.024" to "Aplikacja uruchomi się ponownie w zwykłym profilu. Testowe talie i oznaczenie DEV znikną z interfejsu; dane piaskownicy pozostaną zapisane osobno.",
    "dev.025" to "Ponowne uruchamianie aplikacji…",
    "dev.026" to "Aktywny jest profil testowy DEV. Jego talie, historia i ustawienia są oddzielone od zwykłej nauki.",
    "dev.tools.001" to "Narzędzia DEV",
    "dev.tools.002" to "Otwierają rzeczywiste funkcje w oddzielnym profilu testowym.",
    "dev.tools.003" to "Stosuj zwykłe ograniczenia",
    "dev.tools.004" to "Zmienia ograniczenia w DEV, a nie profil. Wyłączenie przełącznika nie wyłącza trybu deweloperskiego.",
    "dev.tools.005" to "ODŚWIEŻ DIAGNOSTYKĘ",
    "dev.tools.006" to "KOPIUJ DIAGNOSTYKĘ",
    "dev.tools.007" to "Skopiowano diagnostykę.",
    "dev.tools.008" to "Brak zainstalowanych talii. Dodaj talię w DEV.",
    "dev.tools.009" to "Działanie nie powiodło się",
    "dev.tools.010" to "Talia do sprawdzenia",
    "dev.tools.011" to "OTWÓRZ KARTY",
    "dev.tools.012" to "OTWÓRZ BROWSE",
    "dev.tools.013" to "OTWÓRZ STATYSTYKI",
    "dev.tools.014" to "OTWÓRZ KATALOG",
    "dev.tools.015" to "OTWÓRZ WYSZUKIWANIE",
    "dev.tools.016" to "Governor: przyczyna · nowe / pojemność",
    "dev.tools.017" to "Zapisany plan: przyczyna · pozostałe / wszystkie",
    "dev.tools.018" to "Do powtórki / zaległe · odpowiedzi w historii · stare tryby",
    "dev.tools.019" to "Trwa…",
    "dev.tools.020" to "Browse sprawdza dostępność i może utworzyć dzisiejszy plan. Przy omijaniu ograniczeń karty korzystają z istniejących harmonogramów; odpowiedzi zapisują się tylko w DEV.",
    "dev.tools.021" to "Omijanie ograniczeń",
    "dev.tools.022" to "włączone",
    "dev.tools.023" to "wyłączone",
    "dev.027" to "CZYSTY PIERWSZY START",
    "dev.028" to "DEMO (PIERWSZY START)",
    "dev.029" to "Przygotuj do nagrania (Demo)",
    "dev.030" to "Jeden przełącznik: uruchamia DEV od pierwszego startu po angielsku z domyślną paletą, 4 otwartymi europejskimi taliami, gotowymi kartami w każdej talii i 3 miesiącami historii.",
    "dev.039" to "URUCHOM DEMO PONOWNIE OD STARTU",
    "dev.031" to "Pusta piaskownica bez talii, kart i historii powtórek.",
    "dev.032" to "Czysty pierwszy start po angielsku w domyślnej palecie z pustą bazą danych.",
    "dev.033" to "Pierwszy start po angielsku w domyślnej palecie; po ukończeniu otwiera profil z taliami DE, ES, FR i IT oraz 3 miesiącami naturalnej historii.",
    "dev.034" to "Pierwszy tydzień nauki (~5 aktywnych dni) na europejskich taliach z krótkimi interwałami FSRS.",
    "dev.035" to "Sześć tygodni regularnej nauki z naturalnymi przerwami, zmienną liczbą kart i dojrzałymi kartami.",
    "dev.036" to "Ustabilizowana historia z ukończonym planem na dziś i odblokowanym Browse dla talii francuskiej.",
    "dev.037" to "Cztery miesiące naturalnej historii (~16 tygodni) ze zróżnicowaną trafnością i pełną statystyką.",
    "dev.038" to "Siedem tygodni nauki i 16-dniowa przerwa — gotowe do testowania trybu powrotu i amnestii.",
    "dev.tools.024" to "Symulacja czasu",
    "dev.tools.025" to "Cofa daty w piaskownicy bez zmiany zegara systemowego, by testować zmianę dnia, zaległości i tryb powrotu.",
    "dev.tools.026" to "+1 DZIEŃ",
    "dev.tools.027" to "+7 DNI",
    "dev.tools.028" to "+14 DNI",
    "dev.tools.029" to "Przesunięto piaskownicę",
    "dev.tools.030" to "ANGIELSKI + DOMYŚLNA PALETA",
    "dev.tools.031" to "Wygląd DEV zresetowano do angielskiego i domyślnej palety.",
    "dev.tools.032" to "Pokaż diagnostykę i skróty DEV",
    "dev.tools.033" to "Ukryj diagnostykę i skróty DEV",
    "load.001" to "Nie udało się wczytać kart. Spróbuj ponownie.",
    "load.002" to "SPRÓBUJ PONOWNIE",
    "load.003" to "Nie udało się otworzyć czytania. Spróbuj ponownie.",
    "load.004" to "Nie udało się przygotować aplikacji. Spróbuj ponownie.",
    "onb.013" to "Nie udało się przygotować pierwszych kart. Spróbuj ponownie.",
    "wipe.001" to "Nic nie usunięto. Nie udało się zapisać kopii. Sprawdź wolne miejsce i dostęp do folderu, a potem spróbuj ponownie.",
    "wipe.002" to "Usuwanie nie zostało zakończone. Część danych mogła zostać usunięta, a zachowane profile mogą pozostać. Spróbuj ponownie; nie zakładaj, że wszystko usunięto.",
    "wipe.003" to "Nic nie usunięto. Nie udało się zapisać tekstów talii. Sprawdź wolne miejsce i dostęp do folderu, a potem spróbuj ponownie.",

    "onb.014" to "Talia startowa to angielski dla początkujących z tłumaczeniami na rosyjski, jeśli jest dołączona do tej wersji. Innej pary językowej możesz poszukać w katalogu.",
    "onb.015" to "WYBIERZ W KATALOGU",

    "study.001" to "7 dni",
    "study.002" to "30 dni",
    "study.003" to "Karty z odpowiedziami",
    "study.004" to "Pierwszy zapis",
    "study.005" to "Odpowiedzi w powtórkach",
    "study.006" to "Wszystkie odpowiedzi w tym okresie: {count}",
    "study.007" to "Przypomniane w powtórkach: {recalled} z {total}.",
    "study.008" to "Jak liczymy te dane",
    "study.009" to "Karty są liczone według celu nauki, bez ponownego liczenia tego samego celu w innej talii. Pierwszy zapis oznacza najwcześniejszą zachowaną odpowiedź, a nie pierwsze spotkanie ze słowem. Pierwsze odpowiedzi nie liczą się jako powtórki.",
    "study.010" to "Po trudności",
    "study.011" to "W tym okresie po nieudanej powtórce nastąpiły co najmniej dwie udane powtórki bez kolejnego zapomnienia. To obserwacja z dziennika, nie stwierdzenie, że karta została opanowana na zawsze.",
    "study.012" to "Powtarzające się trudności",
    "study.013" to "W tym okresie karta została zapomniana co najmniej dwa razy, również podczas ostatniej powtórki. Możesz zobaczyć jej tekst i tłumaczenie. To nie jest ocena twoich umiejętności.",
    "study.014" to "Pokaż szczegóły",
    "study.015" to "Ukryj szczegóły",
    "study.016" to "Brak odpowiedzi spełniających te warunki w tym okresie.",
    "study.017" to "W tym okresie nie ma jeszcze zapisanych odpowiedzi. Odpowiedzi z przywróconego dziennika też się liczą.",
    "study.018" to "Tekst karty jest niedostępny",
    "study.019" to "Pokazano {shown} z {total}, zaczynając od najnowszych odpowiedzi.",
    "study.020" to "Te liczby obejmują zachowane odpowiedzi, bez odpowiedzi cofniętych. Po imporcie, przywróceniu lub usunięciu danych wynik zależy od dostępnego dziennika; nie opisuje całej twojej historii nauki języka. Liczby mogą maleć, gdy starsze odpowiedzi wypadają z wybranego okresu.",
    "study.021" to "Okres: od {from} do {to}. Dzień nauki zaczyna się o {hour}:00 w strefie {zone}.",
    "study.022" to "Przy {count} odpowiedziach nie wiadomo, czy były to pierwsze odpowiedzi, czy powtórki. Wliczają się do wszystkich odpowiedzi, ale nie do danych o powtórkach.",
    "study.023" to "Nieudane powtórki: {misses}. Udane powtórki po ostatnim zapomnieniu: {later}.",
    "study.024" to "Nie udało się wczytać statystyk. Spróbuj ponownie.",
    "sess.changed.message" to "Historia nauki uległa zmianie. Wybierz „Kontynuuj”, aby odświeżyć tę sesję.",
    "sess.changed.continue" to "Kontynuuj",
    "sync.qr_hint" to "Zeskanuj ten kod QR na drugim urządzeniu lub skopiuj krótki kod poniżej.",
    "sync.copy_code" to "KOPIUJ KOD",
    "sync.code_copied" to "SKOPIOWANO",
    "sync.show_code" to "POKAŻ TEKST",
    "sync.hide_code" to "UKRYJ TEKST",
    "sync.paste_btn" to "WKLEJ",
    "sync.file_title" to "Plik synchronizacji offline (.ikna-sync)",
    "sync.file_desc" to "Bez wspólnego Wi-Fi i bez serwerów. Zapisz mały plik delty, prześlij dowolnie i scal na drugim urządzeniu bez duplikatów.",
    "sync.file_export" to "ZAPISZ PLIK",
    "sync.file_merge" to "SCAL PLIK",
    "sync.file_exported" to "Zapisano plik synchronizacji (wpisy: {count}).",
    "sync.file_merged" to "Scalono nowe wpisy: {imported} (już obecne: {skipped}).",
    "sync.file_error" to "Nie udało się odczytać pliku synchronizacji. Sprawdź, czy to poprawny plik .ikna-sync.",
    "sync.scan_qr" to "SKANUJ QR",
    "sync.scan_prompt" to "Skieruj aparat na kod QR synchronizacji Ikna",
    "sync.dev_notice" to "Synchronizacja urządzeń (LAN QR i pliki .ikna-sync) jest wyłączona w trybie deweloperskim, aby odizolować dane piaskownicy. Wyjdź z trybu deweloperskiego w sekcji Rzadkie, aby sparować urządzenia.",
    "sync.quick_guide" to "Połącz oba urządzenia z tą samą siecią Wi-Fi. Wyświetl kod QR na jednym i zeskanuj go w Ikna na drugim.",
    "sync.show_qr_btn" to "POKAŻ KOD QR",
    "sync.manual_code" to "WPISZ KOD RĘCZNIE",
    "sync.manual_hide" to "UKRYJ RĘCZNE WPISYWANIE",
    "sync.torch_on" to "LATARKA",
    "sync.torch_off" to "WYŁ. ŚWIATŁO",
    "sync.close_camera" to "ZAMKNIJ",
    "sync.scan_not_ikna" to "To nie jest kod QR synchronizacji Ikna. Skieruj aparat na kod w Ikna.",
    "sync.camera_denied" to "Dostęp do aparatu jest potrzebny do skanowania kodu QR Ikna.",
    "sync.this_device" to "To urządzenie",
    "sync.other_device" to "Drugie urządzenie",
    "sync.profile.dialog_title" to "Synchronizacja z: {device}",
    "sync.profile.use_this_named" to "Zachowaj dane z tego urządzenia ({device})",
    "sync.profile.use_other_named" to "Pobierz dane z: {device}",
    "prof.settings_hint" to "Zapisywane lokalnie na tym urządzeniu ({device}). Używane na karcie PNG ze statystykami i przy synchronizacji LAN.",
    "prof.title" to "PROFIL LOKALNY",
    "prof.default_name" to "Mój profil",
    "prof.local_note" to "Tylko na tym urządzeniu. Bez konta i serii dni.",
    "prof.edit_name" to "Edytuj profil",
    "prof.cancel" to "Anuluj",
    "prof.name_placeholder" to "Twoja nazwa lub nick",
    "prof.save_name" to "Zapisz",
    "prof.pill_targets" to "CELE (30 DNI)",
    "prof.pill_answers" to "ODPOWIEDZI (30 DNI)",
    "prof.pill_recall" to "Zapamiętanie",
    "prof.metric_answers" to "Wszystkie zapisane odpowiedzi",
    "prof.metric_recall" to "Przypomniane w powtórkach",
    "prof.download_png" to "Zapisz PNG",
    "prof.png_saved" to "Karta statystyk zapisana jako PNG.",
    "prof.card_header" to "IKNA / LOKALNY OBRAZ NAUKI",
    "prof.card_recovered" to "odzyskane: {count}",
    "prof.card_footer" to "ikna · lokalnie · {date}",
    "prof.avatar_label" to "AWATAR",
    "prof.pick_avatar" to "Wybierz zdjęcie",
    "prof.remove_avatar" to "Usuń zdjęcie",
    "prof.bio_placeholder" to "Cel lub notatka (np. Niemiecki B2 · Medycyna)",
    "prof.kpi_mature" to "Dojrzałe fiszki",
    "prof.kpi_time" to "Czas (30 dni)",
    "prof.kpi_active_days" to "Aktywne dni",
    "prof.avg_stability" to "Śr. stabilność",
    "prof.maturity_title" to "Dojrzałość pamięci",
    "prof.stage_young" to "Młode",
    "prof.stage_learning" to "W nauce",
    "prof.heatmap_title" to "Aktywność (12 tyg.)",
    "prof.forecast_title" to "Najbliższe 7 dni",
    "prof.decks_title" to "Talie",
    "prof.unit_min" to "min",
    "prof.unit_hour" to "godz",
    "prof.unit_day" to "dni",
    "prof.today_short" to "Dziś",
    "prof.details_show" to "Pokaż szczegółowy dziennik",
    "prof.details_hide" to "Ukryj szczegółowy dziennik",
    "prof.deck_mature_count" to "{count} dojrzałych",
    "prof.deck_in_progress" to "{count} w nauce",
    "prof.deck_ready" to "Gotowa",
    "prof.tab_overview" to "Profil",
    "prof.tab_analytics" to "Analityka",
    "prof.pick_banner" to "Wybierz okładkę",
    "prof.remove_banner" to "Usuń okładkę",
    "prof.since" to "W ikna od {date}",
    "prof.total_answers_short" to "{count} odpowiedzi",
    "prof.languages_title" to "Języki",
    "prof.recent_phrases_title" to "Ostatnio ćwiczone",
    "prof.rhythm_title" to "Rytm dnia",
    "prof.rhythm_morning" to "Rano",
    "prof.rhythm_afternoon" to "Popołudnie",
    "prof.rhythm_evening" to "Wieczór",
    "prof.rhythm_night" to "Noc",
    "prof.milestones_title" to "Kamienie milowe",
    "prof.milestone_first" to "Pierwsza sesja",
    "prof.milestone_mature" to "Pierwsza dojrzała fiszka",
    "prof.milestone_hundred" to "100 odpowiedzi",
    "prof.device_local_footer" to "Zapisane lokalnie na tym urządzeniu · bez konta",
    "cat.044" to "Codzienny",
    "cat.045" to "Wiedza",
    "cat.046" to "Świat",
    "cat.047" to "Krótkie, naturalne zdania codzienne z Tatoeba.",
    "cat.048" to "Neutralne zdania objaśniające z artykułów encyklopedycznych.",
    "cat.049" to "Dziennikarstwo, społeczeństwo i kultura z otwartych artykułów.",
    "cat.050" to "Talie z działu Wiedza nie są jeszcze gotowe",
    "cat.051" to "Ta kolekcja jest jeszcze w trakcie składania i weryfikacji. Po publikacji talie pojawią się tu automatycznie.",
    "cat.052" to "Talie z działu Świat nie są jeszcze gotowe",
    "cat.053" to "Ta kolekcja czeka na weryfikację autorstwa źródeł przed wydaniem. Po publikacji talie pojawią się tu automatycznie.",
    "cat.054" to "Otwórz Codzienny",
    "cat.055" to "kontekstów",
    "prof.in_memory_short" to "{count} w pamięci",
    "prof.active_days_short" to "{count} aktywnych dni",
    "prof.banner_presets" to "Wbudowane okładki",
    "prof.badges_title" to "Odznaki",
    "prof.badge_multilingual" to "2+ języki",
    "prof.badge_unearned" to "Jeszcze przed Tobą",
    "prof.milestone_five_hundred" to "500 odpowiedzi",
    "sync.sync_now" to "Synchronizuj teraz",
    "sync.retry_now" to "Spróbuj ponownie",
    "sync.no_network_hint" to "Nie znaleziono lokalnego adresu Wi-Fi. Połącz urządzenie z siecią lokalną, aby utworzyć kod QR.",
    "sync.stage.pairing_connecting" to "Łączenie z urządzeniem...",
    "sync.stage.pairing_connecting_attempt" to "Łączenie z urządzeniem ({attempt}/{total})...",
    "sync.stage.pairing_handshake" to "Sprawdzanie szyfrowanego połączenia...",
    "sync.stage.connecting_peer" to "Szukanie sparowanego urządzenia...",
    "sync.stage.connecting_peer_attempt" to "Szukanie sparowanego urządzenia ({attempt}/{total})...",
    "sync.stage.handshaking_peer" to "Ustanawianie szyfrowanego połączenia...",
    "sync.stage.exchanging_profiles" to "Porównywanie talii i historii...",
    "sync.stage.waiting_for_inviter" to "Oczekiwanie na wybór na {device}...",
    "sync.stage.applying_profile" to "Zastosowywanie wybranego profilu...",
    "sync.stage.confirming_profile" to "Potwierdzanie wyniku z drugim urządzeniem...",
    "sync.stage.syncing_journal" to "Synchronizacja historii nauki...",
    "sync.stage.keep_open" to "Nie zamykaj Ikna na obu urządzeniach, dopóki pasek nie dojdzie do końca.",
    "sync.fix_title" to "Co zrobić",
    "sync.error.timeout" to "Drugie urządzenie nie odpowiada (przekroczono limit czasu).",
    "sync.error.refused" to "Połączenie odrzucone: Ikna jest zamknięta na drugim urządzeniu, synchronizacja jest wyłączona lub zmienił się port.",
    "sync.error.unreachable" to "Sieć lokalna jest niedostępna lub urządzenia są w różnych podsieciach.",
    "sync.error.peer_closed" to "Drugie urządzenie przerwało połączenie lub cofnęło parowanie.",
    "sync.error.already_paired" to "To urządzenie jest już sparowane.",
    "sync.error.port_unavailable" to "Nie udało się otworzyć lokalnego portu synchronizacji.",
    "sync.error.profile_conflict" to "Talie o tym samym ID mają różne karty lub tłumaczenia.",
    "sync.error.profile_stale" to "Dane zmieniły się podczas wyboru lub wygasł 10-minutowy podgląd.",
    "sync.fix.timeout" to "1. Upewnij się, że oba urządzenia są w tej samej sieci Wi-Fi (nie w sieci gościnnej z izolacją klientów). 2. Wstrzymaj VPN lub włącz dostęp do sieci lokalnej (LAN). 3. W Windows zezwól Ikna w zaporze dla sieci prywatnych. 4. Kliknij Spróbuj ponownie.",
    "sync.fix.refused" to "1. Otwórz Ikna na drugim urządzeniu i zostaw aktywny ekran. 2. Włącz tam Automatyczną synchronizację. 3. Kliknij Spróbuj ponownie. Jeśli zmienił się adres IP, cofnij parowanie na obu i zeskanuj nowy kod QR.",
    "sync.fix.unreachable" to "1. Włącz Wi-Fi i połącz oba urządzenia z tym samym routerem. 2. Bez wspólnego Wi-Fi użyj wymiany pliku .ikna-sync poniżej.",
    "sync.fix.peer_closed" to "1. Zostaw Ikna na pierwszym planie na drugim urządzeniu do końca wymiany. 2. Jeśli tam cofnięto parowanie lub przeinstalowano aplikację, cofnij parowanie tutaj i połącz ponownie nowym kodem QR.",
    "sync.fix.network" to "1. Zostaw Ikna otwartą na obu urządzeniach w tym samym Wi-Fi. 2. Wstrzymaj VPN lub zezwól na LAN i sprawdź zaporę. 3. Kliknij Spróbuj ponownie.",
    "sync.fix.invalid" to "1. Zeskanuj kod QR ponownie prosto z ekranu Ikna. 2. Przy ręcznym wklejaniu użyj Kopiuj kod w całości, bez ucinania.",
    "sync.fix.expired" to "Zaproszenie wygasa po 5 minutach lub jednym użyciu. Utwórz nowy kod QR na urządzeniu zapraszającym i zeskanuj go ponownie.",
    "sync.fix.already_paired" to "To urządzenie jest już na liście poniżej. Kliknij Synchronizuj teraz lub cofnij stare parowanie przed nowym.",
    "sync.fix.port_unavailable" to "Zamknij drugą uruchomioną kopię Ikna i uruchom aplikację ponownie.",
    "sync.fix.trust" to "Klucze zaufania już się nie zgadzają. Cofnij parowanie na obu urządzeniach i sparuj je ponownie nowym kodem QR.",
    "sync.fix.profile_conflict" to "Automatyczne scalanie jest wyłączone, aby nie nadpisać kart. Wybierz zachowanie danych tego urządzenia lub przejęcie z drugiego — unikalne talie zostaną zachowane, a poprzednią bazę można przywrócić.",
    "sync.fix.profile_stale" to "Nie odpowiadaj na karty i nie edytuj talii podczas wyboru. Kliknij Anuluj propozycję i spróbuj ponownie.",
    "sync.fix.merge" to "1. Zostaw Ikna otwartą na obu urządzeniach w tym samym Wi-Fi. 2. Kliknij Spróbuj ponownie. 3. Jeśli błąd wraca, cofnij parowanie na obu urządzeniach i połącz się nowym kodem QR.",
    "sync.fix.unavailable" to "Sprawdź uprawnienia pamięci i uruchom ponownie Ikna. W trybie deweloperskim synchronizacja jest celowo wyłączona.",
    "sync.fix.history_mismatch" to "Jedno z urządzeń zresetowało postęp. Zresetuj postęp i zacznij nową historię synchronizacji na drugim urządzeniu w sekcji Dane.",
    "sync.fix.content_missing" to "Dokończ wybór profilu synchronizacji (scalenie lub wybór jednego urządzenia), aby brakujące talie przeniosły się automatycznie.",
    "sync.fix.adoption" to "Jeśli widać ekran restartu, zamknij i otwórz ponownie Ikna. Pierwotna baza jest zachowana i można ją przywrócić w ustawieniach.",
    "sync.fix.profile_too_large" to "Nie usuwaj historii. Użyj pliku różnicowego .ikna-sync poniżej.",
    "sync.fix.protocol" to "Zaktualizuj Ikna do najnowszej wersji na obu urządzeniach, a następnie zsynchronizuj ponownie.",
    "sync.fix.journal_item_too_large" to "Twoja historia jest bezpieczna; nie usuwaj jej. Użyj kopii zapasowej lub pliku .ikna-sync.",
    "sync.fix.journal_reconciliation" to "Cofnij parowanie na obu urządzeniach i sparuj je ponownie nowym kodem QR. Cała historia zostanie zachowana.",
    "sync.profile.inviter_scope" to "Tryb wybiera tylko to (zapraszające) urządzenie — drugie zastosuje go automatycznie. Ustawienia i media pozostają lokalne.",
    "sync.profile.joiner_title" to "Połączono z {device}",
    "sync.profile.joiner_waiting" to "Wybierz tryb synchronizacji na urządzeniu {device}. Po wyborze tam to urządzenie zastosuje go automatycznie.",
    "sync.profile.joiner_applying" to "Stosowanie wyboru z {device}. Nie zamykaj Ikna.",
    "sync.profile.choose_merge" to "Połącz oba urządzenia",
    "sync.profile.inviter_applying" to "Wybór wysłany do {device}. Trwa synchronizacja...",
    "sync.profile.device_summary" to "{device}: {decks} talii · {targets} kart · {events} odpowiedzi",
    "sync.profile.incoming_summary" to "Dodane na {device}: +{decks} talii · +{targets} kart · +{events} odpowiedzi",
    "sync.profile.outgoing_summary" to "Wysłane na {device}: +{decks} talii · +{targets} kart · +{events} odpowiedzi",
    "sync.profile.already_equal" to "Talie i historia już zgadzają się na obu urządzeniach.",
    "sync.log_show" to "POKAŻ DZIENNIK ({count})",
    "sync.log_hide" to "UKRYJ DZIENNIK ({count})",
    "sync.log_copy" to "KOPIUJ DZIENNIK",
    "sync.unpair_dialog_title" to "Odłączyć „{device}”?",
    "sync.unpair_confirm" to "Odłącz",
    "sync.unpair_cancel" to "Anuluj",
    "sync.auto_scope" to "Automatycznie wymieniaj zmiany, gdy obie aplikacje są otwarte. Gdy wyłączone, synchronizacja działa ręcznie przyciskiem powyżej.",
    "sync.relay_title" to "Przekaźnik internetowy (VPN i różne sieci)",
    "sync.relay_active" to "aktywny",
    "sync.relay_scope" to "Do synchronizacji przez VPN i w różnych sieciach bez przechowywania w chmurze. Dane są szyfrowane E2EE na urządzeniu; przekaźnik tylko przesyła pakiety w pamięci.",
    "sync.relay_placeholder" to "https://your-relay.workers.dev",
    "sync.relay_save" to "Zapisz przekaźnik",
    "sync.relay_clear" to "Wyczyść",
    "sync.error.invalid_relay" to "Nieprawidłowy adres przekaźnika internetowego.",
    "sync.fix.invalid_relay" to "Wpisz poprawny adres HTTPS przekaźnika (np. https://ikna-relay.workers.dev).",
    "sync.log_copied" to "DZIENNIK SKOPIOWANY",
    "look.005" to "Domyślny kolor",
    "look.006" to "Przywróć wygląd",
    "keys.022" to "PRZYWRÓĆ DOMYŚLNE",
    "set.154" to "PRZYWRÓĆ KOLORY",
    "prof.name_saved" to "Zapisano",
    "search.011" to "Wyczyść wyszukiwanie",
)
