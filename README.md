# DashchanFork

Android client for imageboards.

## CT07 / кнопочный телефон

В ветке `ct07` находится самостоятельный лёгкий клиент **Dashchan CT07** для Ctyon CT07
(240×320, ldpi, Android 7.1 / API 25, 512 МБ ОЗУ, без сенсорного экрана). Это отдельный
проект в каталоге [`ct07/`](ct07/), поэтому оригинальное приложение и его история сохранены.

<p>
<img src="docs/screenshot.png" width="240" alt="Dashchan CT07: тред">
<img src="docs/screenshots/threads.png" width="240" alt="Dashchan CT07: каталог">
<img src="docs/screenshots/image.png" width="240" alt="Dashchan CT07: изображение">
</p>

Текущий MVP работает с публичным API **2ch.hk**: список досок, каталог, чтение тредов,
миниатюры и полноэкранный просмотр изображений, копирование ссылок. Расширения Dashchan,
ответы с капчей, избранное и видео пока не перенесены.

- `↑`/`↓` — выбор; `←`/`→` — переход на пять пунктов; в галерее — соседнее изображение.
- `OK` — открыть доску/тред/файлы; в галерее — следующий файл.
- левая софт-клавиша (`MENU`) — меню; правая (`BACK`) — назад.
- зелёная (`CALL`) — обновить; `1`–`9` — быстрый выбор.

Сборка без Gradle, AndroidX и сторонних библиотек:

```sh
./build.sh
# APK: ct07/build/Dashchan-CT07.apk
```

Тестирование только на видимом эмуляторе Android 7.1.2 с окном 240×320 и 512 МБ ОЗУ:

```sh
./emu-ct07.sh
```

Скрипт никогда не выбирает реальный CT07: все команды адресованы `emulator-5554`.
Для установки на физический телефон нужно отдельное подтверждение владельца:

```sh
CT07_ALLOW_REAL=1 ./install.sh
```


## Features

* Supports multiple forums using extensions
* Threads watcher and reply notifications
* Automatic filter using regular expressions
* Image gallery and video player
* Archiving in HTML format
* Configurable themes
* Fullscreen layout

## Screenshots

<p>
<img src="metadata/en-US/images/phoneScreenshots/1.png" width="20%" />
<img src="metadata/en-US/images/phoneScreenshots/2.png" width="20%" />
<img src="metadata/en-US/images/phoneScreenshots/3.png" width="20%" />
<img src="metadata/en-US/images/phoneScreenshots/4.png" width="20%" />
<img src="metadata/en-US/images/phoneScreenshots/5.png" width="20%" />
<img src="metadata/en-US/images/phoneScreenshots/6.png" width="20%" />
<img src="metadata/en-US/images/phoneScreenshots/7.png" width="20%" />
<img src="metadata/en-US/images/phoneScreenshots/8.png" width="20%" />
</p>

## Changes in DashchanFork:

* Added support for voting like on some boards, for example 2ch.hk/news/ (only works with updated extension)
* Added the ability to hide threads with a swipe (activated in the settings)
* Fix app freezes while downloading when download folder contains many files
* Reworked ClickableToast, may fix display on some Android systems
* Google Search now uses Google Lens
* Added the ability to activate multi-threaded playback for videos (may improve performance)
* Captcha timer support with automatic reload for imageboards where this is supported
* Hiding the list of favorite threads
* Some interface improvements, with the ability to border highlight your posts and see your posts and replies on the scrollbar
* Additional functionality when attaching pictures (remembering settings, renaming a file)

## Screenshots

<p>
<img src="metadata/en-US/images/phoneScreenshots/9.png" width="20%" />
<img src="metadata/en-US/images/phoneScreenshots/10.png" width="20%" />
<img src="metadata/en-US/images/phoneScreenshots/11.png" width="20%" />
<img src="metadata/en-US/images/phoneScreenshots/12.png" width="20%" />
<img src="metadata/en-US/images/phoneScreenshots/13.png" width="20%" />
</p>

## Building Guide

1. Install JDK 8 or higher
2. Install Android SDK, define `ANDROID_HOME` environment variable or set `sdk.dir` in `local.properties`
3. Run `./gradlew assembleRelease`

The resulting APK file will appear in `build/outputs/apk` directory.

### Build Signed Binary

You can create `keystore.properties` in the source code directory with the following properties:

```properties
store.file=%PATH_TO_KEYSTORE_FILE%
store.password=%KEYSTORE_PASSWORD%
key.alias=%KEY_ALIAS%
key.password=%KEY_PASSWORD%
```

### Building Extensions

The source code of extensions is available in
[Dashchan Extensions](https://github.com/Mishiranu/Dashchan-Extensions) repository(original from Mishiranu).
[Dashchan Extensions](https://github.com/Mishiranu/Dashchan-Extensions) repository(specifically for the fork with new modules and included updates).

The source code of the video player libraries extension is available in
[Dashchan Webm](https://github.com/Mishiranu/Dashchan-Webm) repository.

## License

Dashchan is available under the [GNU General Public License, version 3 or later](COPYING).
