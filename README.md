<p align="center">
  <img src="docs/mgram-icon.png" width="120" alt="MGram">
</p>

<h1 align="center">MGram</h1>

<p align="center">
  Неофициальный клиент Telegram для Android в стиле Material 3 — с режимом «призрака»,<br>
  сохранением удалённых сообщений, приватностью и мощным редактором фото и видео.
</p>

<p align="center">
  <a href="https://github.com/Galis228/MGram/releases/latest"><img src="https://img.shields.io/github/v/release/Galis228/MGram?label=%D1%81%D0%BA%D0%B0%D1%87%D0%B0%D1%82%D1%8C&style=for-the-badge&color=7E57C2" alt="Скачать"></a>
  <img src="https://img.shields.io/badge/Android-6%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android 6+">
  <img src="https://img.shields.io/badge/%D0%BB%D0%B8%D1%86%D0%B5%D0%BD%D0%B7%D0%B8%D1%8F-GPL--2.0-blue?style=for-the-badge" alt="GPL-2.0">
</p>

---

MGram основан на исходном коде [Telegram для Android](https://github.com/DrKLO/Telegram) и работает с обычным аккаунтом Telegram: все чаты, каналы и контакты на месте. Это **неофициальное приложение**, оно не связано с Telegram FZ-LLC.

## Установка

1. Скачайте файл `MGram-…apk` из [последнего релиза](https://github.com/Galis228/MGram/releases/latest).
2. Откройте его на телефоне и разрешите установку из этого источника, если Android попросит.
3. Войдите в свой аккаунт Telegram.

MGram ставится рядом с официальным Telegram и не мешает ему. Обновления приходят сами: MGram проверяет GitHub и предлагает установить новую сборку, а после обновления показывает, что изменилось.

## Возможности

Почти всё собрано в разделе **Настройки → Настройки MGram**.

### 👻 Призрак
- Не показывать «в сети», «печатает» и отметки о прочтении — для всех чатов или для отдельных.
- Смотреть истории незаметно.
- Прочитать сообщение, оставаясь невидимым, и отметить прочитанным, когда захочется.

### 💬 Сообщения
- Удалённые сообщения остаются у вас с пометкой «удалено», медиа можно сохранять заранее.
- История правок каждого сообщения — прямо в меню сообщения.
- Копирование и сохранение даже там, где это запрещено; пересылка без автора.
- Свои имена и заметки для контактов (видны только вам).
- Перевод сообщений, расшифровка голосовых прямо на телефоне, скорость голосовых до 3×.
- Переход к первому сообщению и к любой дате, сохранение всех медиа чата разом.

### 🔒 Приватность
- Блокировка отдельных чатов отпечатком пальца.
- Скрытые чаты — пропадают из списка, поиска и уведомлений.
- Фейковый код-пароль: открывает MGram, но скрытые и заблокированные чаты остаются закрыты.
- Защита от скриншотов для отдельных чатов, тихие часы, уведомления о новых входах в аккаунт.
- Удаление геометки и данных камеры из отправляемых фото.

### 📷 Камера и редактор
- Встроенная камера [GrapheneOS Camera](https://github.com/GrapheneOS/Camera) с режимами телефона (ночь, HDR, портрет) — или камера телефона, например Google Камера.
- Готовые фильтры, свои пресеты и LUT-файлы (`.cube`), размытие лиц, одна обработка на весь альбом.
- Скорость видео от 0,25× до 4× со звуком без искажения голоса, музыка для видео, склейка нескольких видео в одно.
- Сохранение кадра из видео и вырезанного объекта в PNG.

### 🎨 Внешний вид
- Material You — цвета из обоев телефона, тема MGram Dark.
- Скруглённо-квадратные аватарки, ряд избранных над чатами, масштаб интерфейса.
- Жест «назад» в стиле Android 14+, тактильная отдача, четыре иконки приложения на выбор.

### 📱 Интеграция с Android
- Плитки в шторке: «Призрак» и «Прокси».
- Системный выбор фото без доступа ко всей галерее.
- Виджеты в цветах Material You, закрепление чатов «только у себя» сверх лимита Telegram.

## Сборка из исходников

Нужны Android Studio, Android SDK 36, NDK 27.2 и CMake 3.22.1.

1. Получите свои `api_id` и `api_hash` на [my.telegram.org](https://my.telegram.org/apps).
2. Создайте в корне `local.properties`:
   ```properties
   sdk.dir=/путь/к/android-sdk
   MGRAM_API_ID=ваш_api_id
   MGRAM_API_HASH=ваш_api_hash
   MGRAM_ABIS=arm64-v8a
   ```
3. Соберите:
   ```bash
   ./gradlew :TMessagesProj_App:assembleAfatDebug
   ```

Релизы собирает GitHub Actions (`.github/workflows/release.yml`) при каждом изменении кода в `main`.

## Благодарности и лицензии

- [Telegram для Android](https://github.com/DrKLO/Telegram) — GPL-2.0. MGram распространяется на тех же условиях, весь его код открыт.
- [GrapheneOS Camera](https://github.com/GrapheneOS/Camera) — MIT. Текст лицензии — в `TMessagesProj_Modules/grapheneos_camera/LICENSE` и в приложении.
- [AndroidX Media3](https://github.com/androidx/media) — Apache-2.0.
- Шрифт [Outfit](https://fonts.google.com/specimen/Outfit) — SIL Open Font License.

Telegram — товарный знак Telegram FZ-LLC. MGram использует [API Telegram](https://core.telegram.org/api) и соблюдает его [условия](https://core.telegram.org/api/terms).
