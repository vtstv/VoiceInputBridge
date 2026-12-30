# Установка VoiceInputBridge на Fire TV

Голосовой ввод на русском и других языках через пульт **Alexa Voice Remote** (работает в **Filmix** и **SmartTube Beta**).

## Что нужно
- Fire TV на базе Android (Fire OS / Android 11+, не Vega OS)
- ПК в той же Wi‑Fi сети (Windows или Linux)
- Бесплатный или платный API-ключ [GroqCloud](https://console.groq.com/keys) (рекомендуется, быстрее) или [Gemini](https://aistudio.google.com/apikey)

## Установка (5 шагов)
1. На Fire TV откройте **Настройки → Мой Fire TV → Для разработчиков → Отладка по ADB** и включите её.  
   *(Если меню скрыто: **О системе**, 7 раз нажмите ОК на названии устройства.)*
2. Скачайте и запустите установщик:  
   [Windows (.exe)](https://github.com/vtstv/VoiceInputBridge/releases/latest/download/VoiceInputBridge-Setup-Windows.exe) · [Linux](https://github.com/vtstv/VoiceInputBridge/releases/latest/download/VoiceInputBridge-Setup-Linux) *(на Linux разрешите запуск файла)*.  
   Если ADB не найден — нажмите **Get Platform Tools**, распакуйте архив и укажите файл `adb`.
3. Нажмите **Find Fire TV** (или введите IP из **О системе → Сеть**) и выберите **Install and configure**.  
   Если **LeanKey** не установлен — нажмите **Get LeanKey** и укажите его APK.  
   Галочка **Enable Smart Return accessibility access** уже включена по умолчанию — оставьте её.
4. Выберите **GroqCloud** или **Gemini**, введите API-ключ и нажмите **Continue**. Подтвердите отладку и код на экране ТВ.
5. Откройте **VoiceInputBridge** на Fire TV и выберите язык диктовки (**Russian**). После настройки отключите **Отладку по ADB**.

## Как пользоваться
- **Filmix / SmartTube Beta (без лишних кликов):** откройте пустое поле поиска, дождитесь зелёной плашки **`VIB · Ready`**, зажмите кнопку **Alexa**, скажите название и отпустите — текст вставится сам, а Alexa закроется до открытия поиска Amazon.
- **SmartTube Beta (нативный микрофон):** можно просто нажать значок микрофона в поиске SmartTube — быстрый поиск включён по умолчанию.
- **Другие приложения (LeanKey):** нажмите микрофон на клавиатуре LeanKey, дождитесь `Mic ready`, зажмите Alexa, скажите и отпустите.

*(Все режимы — `Universal Smart Return`, `Always ready` и `SmartTube · Quick` — можно отключить в любой момент на главном экране VoiceInputBridge.)*

## Обновление
Нажмите **Check for updates** прямо на Fire TV — или запустите новый установщик в режиме **Update only** (ключи и настройки сохранятся).
