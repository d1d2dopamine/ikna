<p align="center">
  <img src="docs/assets/brand/ikna-banner.png" alt="ikna" width="800">
</p>

<h1 align="center" id="ikna">Икна</h1>

<p align="center">
  <a href="README.md">English</a> · <strong>Русский</strong>
</p>

<p align="center">
  Карточки для изучения языков по живым предложениям.<br>
  Ты отвечаешь «знаю» или «не знаю», а Икна сама дозирует дневную очередь, чтобы пропущенная неделя не превращалась в завал из просроченных карточек.
</p>

<p align="center">
  <a href="#скачать"><strong>Скачать последний релиз</strong></a> · Android, Windows и Linux
</p>

<p align="center">
  <a href="https://github.com/d1d2dopamine/ikna/releases/latest"><img src="https://img.shields.io/github/v/release/d1d2dopamine/ikna?style=for-the-badge&amp;label=release&amp;color=0078D4&amp;labelColor=5A6672" alt="release"></a>
  <a href="https://github.com/d1d2dopamine/ikna/actions/workflows/build.yml"><img src="https://img.shields.io/github/actions/workflow/status/d1d2dopamine/ikna/build.yml?branch=main&amp;label=build&amp;style=for-the-badge&amp;color=0078D4&amp;labelColor=5A6672" alt="build"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-GPL--3.0-5A6672?style=for-the-badge&amp;color=5A6672&amp;labelColor=5A6672" alt="license"></a>
  <a href="https://kotlinlang.org"><img src="https://img.shields.io/badge/Kotlin-Android%20%7C%20Windows%20%7C%20Linux-5A6672?style=for-the-badge&amp;logo=kotlin&amp;logoColor=white&amp;color=5A6672&amp;labelColor=5A6672" alt="Kotlin"></a>
</p>

https://github.com/user-attachments/assets/7b7d0a29-7a89-412e-8474-466741cfd6db

| Повторение карточек | Палитры и настройки |
| :---: | :---: |
| ![Экран повторения](docs/assets/screenshots/01-review.png) | ![Палитры и настройки](docs/assets/screenshots/02-palettes.png) |
| **Каталог колод** | **Об Икне** |
| ![Каталог колод](docs/assets/screenshots/03-catalogue.png) | ![Об Икне](docs/assets/screenshots/04-about.png) |

## <img src="docs/assets/icons/how-it-works.svg" width="28" height="28" align="absmiddle" alt=""> Как проходит сессия

1. Прочитай фразу в предложении: "Can you **keep an eye on** my bag?"
2. Открой значение: «Можешь присмотреть за моей сумкой?»
3. Выбери «знаю» или «не знаю».

Икна собирает один конечный план на день из карточек, которые пора повторить, и учитывает твой реальный темп за последние дни. Интервалы повторений считает FSRS-6, а `riar-manage` решает, сколько нового материала добавить сегодня без перегруза на следующей неделе. После дневного плана можно спокойно закрыть приложение, потренировать сложные карточки или почитать знакомые фразы в режиме «Чтение». [Учебный движок](docs/contracts/LEARNING-ENGINE.md) · [Дневная нагрузка](docs/contracts/GOVERNOR.md)

## <img src="docs/assets/icons/what-is-ikna.svg" width="28" height="28" align="absmiddle" alt=""> Почему Икна устроена именно так

Большинство приложений с карточками наказывают за перерыв. Пропустил десять дней, открыл приложение и получил 400 просроченных карточек со сгоревшим стриком. В Икне старые карточки уходят в пул амнистии и возвращаются небольшими порциями рядом с обычными повторениями, а стриков здесь нет вовсе.

На карточке всего две кнопки («знаю» и «не знаю») вместо четырёх похожих оценок. Фразы учатся внутри живых предложений, а когда карточка окрепнет, Икна может показывать её в других предложениях из каталога, чтобы выражение узнавалось не только в одном заученном примере.

Заниматься можно офлайн на своём устройстве, без аккаунтов, подписок, рекламы и аналитики. Внутри есть локальный профиль со статистикой и экспортом PNG-карточки прогресса, полные резервные копии истории и опциональная синхронизация между двумя связанными устройствами.

<a name="скачать"></a>

## <img src="docs/assets/icons/download.svg" width="28" height="28" align="absmiddle" alt=""> Скачать

Прямые ссылки на [последний релиз](https://github.com/d1d2dopamine/ikna/releases/latest) ([история изменений](CHANGELOG.md)):

| Платформа | Файл | Какой выбрать |
| --- | --- | --- |
| Android 10+ (arm64) | [Основной APK](https://github.com/d1d2dopamine/ikna/releases/latest/download/ikna-android-arm64.apk) | Подойдёт почти для всех современных телефонов |
| Android 10+ (32-bit ARM) | [32-bit APK](https://github.com/d1d2dopamine/ikna/releases/latest/download/ikna-android-legacy32.apk) | Для старых 32-битных устройств |
| Windows x64 | [Установщик](https://github.com/d1d2dopamine/ikna/releases/latest/download/ikna-windows-x64-setup.exe) · [Portable ZIP](https://github.com/d1d2dopamine/ikna/releases/latest/download/ikna-windows-x64-portable.zip) | Установщик для обычной установки, ZIP для запуска без неё |
| Linux x86_64 | [AppImage](https://github.com/d1d2dopamine/ikna/releases/latest/download/ikna-linux-x86_64.AppImage) | Перед первым запуском дай право на выполнение (`chmod +x`) |

Установщик Windows ставит Икну только для текущего пользователя. Portable-версия Windows и AppImage для Linux уже содержат нужную среду запуска. [Установка на ПК](docs/contracts/DESKTOP.md) · [Обновления](docs/contracts/UPDATES.md)

## <img src="docs/assets/icons/decks.svg" width="28" height="28" align="absmiddle" alt=""> Колоды и переезд из Anki

Можно начать сразу со встроенной колоды английского для начинающих, выбрать готовую колоду в [каталоге](docs/contracts/SOURCES.md) (у карточек сохраняются источник и лицензия) или добавить свою в формате `фраза | предложение с ней | значение`. Икна также умеет собрать готовый промпт для любой удобной нейросети, чтобы быстро подготовить колоду под твою тему. [Своя колода](docs/contracts/DECKS.md)

Если ты уже пользовался Anki, просто открой файл `.apkg`: Икна перенесёт поддерживаемые текстовые карточки вместе с историей повторений. Картинки и аудио остаются в Anki. [Импорт из Anki](docs/contracts/ANKI.md)

## <img src="docs/assets/icons/interface.svg" width="28" height="28" align="absmiddle" alt=""> Интерфейс и приватность

Можно выбрать палитру, угловатые или скруглённые элементы, поставить свой фон колоды, отключить анимации и включить офлайн-озвучку карточек. На Android есть виджет на рабочий стол и ежедневное напоминание. Интерфейс переведён на русский, английский, польский, испанский, французский, немецкий и бразильский португальский. [Дизайн интерфейса](docs/DESIGN.md)

Карточки, журнал ответов и профиль хранятся на устройстве. Историю можно выгрузить в резервную копию и восстановить, а два своих устройства можно связать. Синхронизация выключена по умолчанию и сначала пробует локальную сеть. Если настроить ретранслятор, устройства смогут обмениваться данными между разными сетями: Икна шифрует содержимое на устройстве до передачи. [Политика приватности](PRIVACY.md) · [Синхронизация устройств](docs/contracts/SYNC-PROFILES-0.12.md)

## <img src="docs/assets/icons/build.svg" width="28" height="28" align="absmiddle" alt=""> Сборка, документация и лицензия

[GitHub Actions](https://github.com/d1d2dopamine/ikna/actions/workflows/build.yml) собирает Android, Windows и Linux. Локальная сборка и тесты описаны в [CONTRIBUTING.md](CONTRIBUTING.md).

[Вся документация](docs/DOCUMENTATION.md) · [Архитектура](docs/ARCHITECTURE.md) · [История изменений](CHANGELOG.md) · [Инструкции для контрибьюторов](AGENTS.md)

Икна распространяется по [GNU General Public License версии 3 или более поздней](LICENSE).
