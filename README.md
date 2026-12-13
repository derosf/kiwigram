# Kiwigram 🥝

Открытый форк [Telegram for Android](https://github.com/DrKLO/Telegram) с дизайном **Material You / Pixel OS**, гибкой кастомизацией цветов и лентой каналов.

Лицензия: **GNU GPL v2+** (см. файл `LICENSE`).

## Безопасность и прозрачность

- **Нет аналитики, трекеров и сторонних серверов.** Все запросы идут напрямую на серверы Telegram по официальному коду `DrKLO/Telegram`.
- **Ключи API вынесены в `local.properties`** (он в `.gitignore` и не хранится в репозитории).
- Официальные обновления, Google Play Billing, Passkeys и FPNV отключены в `BuildVars.java`.
- Все изменения Kiwigram перечислены ниже — весь diff можно проверить за пару минут.

## Основные изменения Kiwigram

### Новые файлы
- `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/KiwigramThemeConfig.java` — хранение и применение настроек цветов (акцент, динамические цвета под обои Android 12+, автоподстройка под тему, фон/текст сообщений, хвостик пузырьков, бейджики).
- `TMessagesProj/src/main/java/org/telegram/ui/KiwigramSettingsActivity.java` — раздел **«Настройки Kiwigram»**.
- `TMessagesProj/src/main/java/org/telegram/ui/KiwigramAppearanceActivity.java` — вкладка **«Внешний вид»** (цвета под обои, RGB/HEX пикер, пресеты, хвостик сообщений, сброс).
- `TMessagesProj/src/main/java/org/telegram/ui/KiwigramChannelFeedActivity.java` — вкладка **«Лента каналов»** (посты из подписанных каналов в одной ленте).
- `TMessagesProj/src/main/java/org/telegram/messenger/KiwigramBadges.java` — система бейджиков Kiwigram (`@derosf` — Создатель Kiwigram).
- `TMessagesProj/src/main/res/drawable-xxhdpi/settings_kiwigram.png` — иконка раздела настроек Kiwigram.

### Изменённые файлы
- `gradle.properties`, `TMessagesProj/build.gradle`, `TMessagesProj_App/build.gradle` — пакет `com.kiwigram.app`, сборка `arm64-v8a`, чтение `API_ID` / `API_HASH` из `local.properties`.
- `TMessagesProj/src/main/java/org/telegram/messenger/BuildVars.java` — ключи берутся из `BuildConfig`, отключены проприетарные функции официального клиента.
- `TMessagesProj/src/main/java/org/telegram/messenger/LocaleController.java` и `res/values*/strings.xml` — ребрендинг названия `Telegram` → `Kiwigram` (кроме `Telegram Premium`, пользовательского соглашения и ссылок).
- `TMessagesProj/src/main/java/org/telegram/messenger/SharedConfig.java` — дефолтный радиус пузырьков сообщений `22dp`.
- `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/Theme.java` и `ThemeColors.java` — Material You палитра и подключение пользовательских переопределений цветов.
- `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/MessageDrawable.java` — опция скрытия хвостика у пузырьков сообщений.
- `TMessagesProj/src/main/java/org/telegram/ui/Components/RecyclerListView.java` — скруглённые плитки настроек `28dp`.
- `TMessagesProj/src/main/java/org/telegram/ui/Components/FragmentFloatingButton.java` — квадратный скруглённый FAB (`16dp`) в стиле Pixel OS.
- `TMessagesProj/src/main/java/org/telegram/ui/DialogsActivity.java` и `Cells/DialogCell.java` — заголовок `Kiwigram`, карточки чатов `26dp`, выровненные аватарки, поддержка бейджиков.
- `TMessagesProj/src/main/java/org/telegram/ui/ProfileActivity.java` — отображение бейджиков в профиле.
- `TMessagesProj/src/main/java/org/telegram/ui/SettingsActivity.java` — пункт **«Настройки Kiwigram»** с иконкой `28dp`.
- `TMessagesProj/jni/voip/CMakeLists.txt` — замена symlink на junction для сборки на Windows.
- `TMessagesProj/src/main/res/mipmap-*/` и `drawable/icon_background_sa.xml` — иконка Kiwigram.

## Сборка из исходников

1. Установите JDK 17+, Android SDK Platform 36, Build-Tools 36.0.0, NDK `27.2.12479018`, CMake `3.22.1`.
2. Получите свои `api_id` и `api_hash` на [my.telegram.org](https://my.telegram.org).
3. Создайте `local.properties` в корне проекта:
   ```properties
   sdk.dir=ПУТЬ_К_ANDROID_SDK
   API_ID=ВАШ_API_ID
   API_HASH=ВАШ_API_HASH
   ```
4. Загрузите сабмодули:
   ```bash
   git submodule update --init --recursive --depth 1
   ```
5. Соберите debug APK:
   ```bash
   ./gradlew :TMessagesProj_App:assembleAfatDebug
   ```
   Готовый файл появится в `TMessagesProj_App/build/outputs/apk/afat/debug/app.apk`.
