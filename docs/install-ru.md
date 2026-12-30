# Установка VoiceInputBridge на Fire TV

Голосовой ввод на русском, английском, немецком и других языках через пульт **Alexa Voice Remote** — работает **в любом приложении** с безопасным полем ввода (пароли, PIN, коды подтверждения, карты и API-ключи исключены).

## Что нужно
- Fire TV на базе Android (Fire OS / Android 11+, не Vega OS)
- ПК в той же Wi‑Fi сети (Windows или Linux)
- Бесплатный или платный API-ключ [GroqCloud](https://console.groq.com/keys) (рекомендуется, быстрее) или [Gemini](https://aistudio.google.com/apikey)

*(Дополнительная клавиатура вроде LeanKey больше **не требуется** — всё работает со штатной клавиатурой Fire TV.)*

## Установка (5 шагов)
1. На Fire TV откройте **Настройки → Мой Fire TV → Для разработчиков → Отладка по ADB** и включите её.  
   *(Если меню скрыто: **О системе**, 7 раз нажмите ОК на названии устройства.)*
2. Запустите установщик:  
   [Windows (.exe)](https://github.com/vtstv/VoiceInputBridge/releases/latest/download/VoiceInputBridge-Setup-Windows.exe) · [Linux](https://github.com/vtstv/VoiceInputBridge/releases/latest/download/VoiceInputBridge-Setup-Linux) *(на Linux разрешите запуск файла)*.  
   Если ADB не найден — нажмите **Get Platform Tools**, распакуйте архив и укажите файл `adb`.
3. Нажмите **Find Fire TV** (или введите IP из **О системе → Сеть**) и выберите **Install and configure**.  
   *(Опции работы без LeanKey и доступ **Smart Return** уже включены по умолчанию.)*
4. Выберите **GroqCloud** или **Gemini**, вставьте API-ключ и нажмите **Continue**. Подтвердите отладку и код на экране ТВ.
5. Откройте **VoiceInputBridge** на Fire TV и выберите язык диктовки (**Russian**). После настройки отключите **Отладку по ADB**.

## Как пользоваться
Откройте **любое** пустое текстовое поле (поиск, браузер, YouTube-клиенты, кинотеатры), дождитесь зелёной плашки **`VIB · Ready`**, зажмите кнопку **Alexa**, скажите и отпустите — текст вставится сам, а Alexa закроется до открытия поиска Amazon.

*(Режим **`Always ready`** можно выключить в любой момент на главном экране VoiceInputBridge.)*

## Обновление
Нажмите **Check for updates** прямо на Fire TV — или запустите новый установщик в режиме **Update only** (ключи и настройки сохранятся).
