# © Murr · https://github.com/vtstv
"""Desktop UI language. Keep device identifiers and task values untranslated."""
import local_state

LANGUAGES = {"English": "en", "Русский": "ru", "Deutsch": "de"}
MESSAGES = {
    'Turn off ADB Debugging when finished.': ('После завершения отключите отладку ADB.', 'Deaktivieren Sie danach ADB-Debugging.'),
    'Use Amazon keyboard (beta)': ('Использовать клавиатуру Amazon (бета)', 'Amazon-Tastatur verwenden (Beta)'),
    'Select the Amazon keyboard on Fire TV before using this setup option.': (
        'Выберите клавиатуру Amazon на Fire TV перед настройкой этого режима.',
        'Wählen Sie vor dieser Einrichtung die Amazon-Tastatur am Fire TV.'),
    'Keep the Amazon keyboard and recognition service. Grant VoiceInputBridge microphone and Smart Return accessibility access. The beta session is started manually on the TV.': (
        'Клавиатура и служба распознавания Amazon сохранятся. VoiceInputBridge будет предоставлен доступ к микрофону и специальным возможностям Smart Return. Бета-сеанс запускается вручную на приставке.',
        'Amazon-Tastatur und Spracherkennung bleiben erhalten. VoiceInputBridge erhält Mikrofon- und Smart-Return-Bedienungshilfenzugriff. Die Beta-Sitzung wird manuell am Fire TV gestartet.'),
    'Enable Amazon keyboard readiness on Fire TV. Turn off ADB Debugging when finished.': (
        'Включите готовность клавиатуры Amazon на Fire TV. После завершения отключите отладку ADB.',
        'Aktivieren Sie die Bereitschaft der Amazon-Tastatur am Fire TV. Deaktivieren Sie danach ADB-Debugging.'),
    'Check permissions': ('Проверить разрешения', 'Berechtigungen prüfen'),
    'Check both apps first. Repair requires confirmation. No APK or API key needed.': (
        'Проверка двух приложений. Восстановление только с подтверждением. APK и ключ API не нужны.',
        'Beide Apps prüfen. Änderungen nur nach Bestätigung. Keine APK und kein API-Schlüssel erforderlich.'),
    'Install both VoiceInputBridge and LeanKey first.': ('Сначала установите VoiceInputBridge и LeanKey.', 'Installieren Sie zuerst VoiceInputBridge und LeanKey.'),
    'Microphone': ('Микрофон', 'Mikrofon'),
    'Read shared storage': ('Чтение файлов', 'Dateien lesen'),
    'Write shared storage': ('Запись файлов', 'Dateien schreiben'),
    'Granted': ('Разрешено', 'Erlaubt'),
    'Missing': ('Нет доступа', 'Fehlt'),
    'Grant only the missing permissions on this TV?': ('Выдать на этой приставке только недостающие разрешения?', 'Nur die fehlenden Berechtigungen auf diesem Gerät erteilen?'),
    'Cannot verify permissions. Check both apps on the TV.': ('Проверка не удалась. Проверьте оба приложения на приставке.', 'Prüfung fehlgeschlagen. Prüfen Sie beide Apps am Fernseher.'),
    'Device or permissions changed. Run the check again.': ('Устройство или разрешения изменились. Повторите проверку.', 'Gerät oder Berechtigungen geändert. Bitte erneut prüfen.'),
    'Close without saving?': ('Закрыть без сохранения?', 'Ohne Speichern schließen?'),
    'Find Fire TV': ('Найти Fire TV', 'Fire TV suchen'),
    'Searching the local network…': ('Поиск в локальной сети…', 'Lokales Netzwerk wird durchsucht…'),
    'No devices replied. Check the network or enter the IP address manually.': (
        'Нет ответов. Проверьте сеть или введите IP-адрес вручную.',
        'Keine Antwort. Prüfen Sie das Netzwerk oder geben Sie die IP-Adresse ein.'),
    'Select your device. DIAL candidates may be other TVs.': (
        'Выберите приставку. Среди устройств DIAL могут быть другие телевизоры.',
        'Gerät auswählen. DIAL-Geräte können andere Fernseher sein.'),
    'Cancel': ('Отмена', 'Abbrechen'),
    'New API key': ('Новый ключ API', 'Neuer API-Schlüssel'),
    'Choose the provider and enter a new key. No APK or permission changes are needed.': (
        'Выберите провайдера и введите новый ключ. APK и изменение разрешений не нужны.',
        'Anbieter auswählen und neuen Schlüssel eingeben. Keine APK oder Berechtigungsänderungen erforderlich.'),
    'Save a new {provider} key on {model}? Confirm the code and replacement on the TV.': (
        'Сохранить новый ключ {provider} на {model}? Подтвердите код и замену на приставке.',
        'Neuen Schlüssel für {provider} auf {model} speichern? Code und Austausch am Fire TV bestätigen.'),
    '{provider} key saved on Fire TV. Test voice recognition on the TV.': (
        'Ключ {provider} сохранён на Fire TV. Проверьте распознавание на приставке.',
        'Schlüssel für {provider} auf dem Fire TV gespeichert. Testen Sie die Spracherkennung.'),
    'Cannot save settings next to the installer. Move it to a writable folder.': (
        'Не удалось сохранить настройки рядом с установщиком. Переместите его в доступную для записи папку.',
        'Einstellungen nicht speicherbar. Verschieben Sie das Programm in einen beschreibbaren Ordner.'),
    'Language': (
        'Язык',
        'Sprache'),
    'Fire TV setup': (
        'Настройка Fire TV',
        'Fire TV einrichten'),
    'Included release APK': (
        'Встроенный APK',
        'Mitgelieferte APK'),
    'Use the same trusted network. Turn on ADB Debugging under Developer Options.': (
        'Подключите устройства к одной доверенной сети. В параметрах разработчика включите отладку ADB.',
        'Verwenden Sie dasselbe vertrauenswürdige Netzwerk. Aktivieren Sie ADB-Debugging in den Entwickleroptionen.'),
    'Android package': (
        'Пакет Android',
        'Android-Paket'),
    'Browse': (
        'Обзор',
        'Durchsuchen'),
    'Fire TV IP address': (
        'IP-адрес Fire TV',
        'IP-Adresse des Fire TV'),
    'Task': (
        'Действие',
        'Aktion'),
    'Install and configure': (
        'Установить и настроить',
        'Installieren und einrichten'),
    'Update only': (
        'Только обновить',
        'Nur aktualisieren'),
    'Update API key': (
        'Обновить ключ API',
        'API-Schlüssel aktualisieren'),
    'Uninstall': (
        'Удалить',
        'Deinstallieren'),
    'Restore': (
        'Восстановить',
        'Wiederherstellen'),
    'ADB executable': (
        'Файл ADB',
        'ADB-Programm'),
    'VoiceInputBridge APK': (
        'APK VoiceInputBridge',
        'VoiceInputBridge-APK'),
    'LeanKey if missing': (
        'APK LeanKey, если нет',
        'LeanKey, falls nötig'),
    'Get Platform Tools': (
        'Скачать Platform Tools',
        'Platform Tools laden'),
    'Get LeanKey': (
        'Скачать LeanKey',
        'LeanKey laden'),
    'Provider': (
        'Провайдер',
        'Anbieter'),
    'API key (optional)': (
        'Ключ API (необязательно)',
        'API-Schlüssel (optional)'),
    'Enable Smart Return accessibility access': (
        'Разрешить Smart Return доступ к специальным возможностям',
        'Smart Return Zugriff auf Bedienungshilfen erlauben'),
    'Restore settings': (
        'Вернуть настройки',
        'Zurücksetzen'),
    'Continue': (
        'Продолжить',
        'Weiter'),
    'Review removal': (
        'Проверить перед удалением',
        'Deinstallation prüfen'),
    'Review removal before confirming. The app and its saved keys will be deleted. No APK is needed.': (
        'Проверьте параметры удаления. Приложение и сохранённые ключи будут удалены. APK не нужен.',
        'Prüfen Sie die Deinstallation. Die App und ihre gespeicherten Schlüssel werden gelöscht. Keine APK erforderlich.'),
    'Keep your keys, keyboard and service settings.': (
        'Ключи, клавиатура и настройки служб сохранятся.',
        'Schlüssel, Tastatur und Diensteinstellungen bleiben erhalten.'),
    'Enter a key and compare the pairing codes before saving on TV.': (
        'Введите ключ и сверьте коды подключения перед сохранением на приставке.',
        'Geben Sie einen Schlüssel ein und vergleichen Sie vor dem Speichern die Codes.'),
    'Choose trusted APKs. A recovery record will be saved on this computer.': (
        'Выберите проверенные APK. Данные для восстановления сохранятся на компьютере.',
        'Verwenden Sie vertrauenswürdige APKs. Wiederherstellungsdaten werden auf diesem Computer gespeichert.'),
    'Wait for the current step to finish before closing.': (
        'Перед закрытием дождитесь завершения операции.',
        'Warten Sie vor dem Schließen, bis der aktuelle Schritt abgeschlossen ist.'),
    'Extract Platform Tools and browse to the adb executable.': (
        'Распакуйте Platform Tools и укажите путь к программе adb.',
        'Entpacken Sie Platform Tools und wählen Sie die ausführbare adb-Datei.'),
    'Enter an API key first.': (
        'Сначала введите ключ API.',
        'Geben Sie zuerst einen API-Schlüssel ein.'),
    'Check the API key and provider.': (
        'Проверьте ключ API и провайдера.',
        'Prüfen Sie API-Schlüssel und Anbieter.'),
    'Key transfer requires Python cryptography. You can enter the key on TV instead.': (
        'Для передачи ключа нужен модуль Python cryptography. Можно ввести ключ на приставке.',
        'Die Übertragung erfordert das Python-Paket cryptography. Sie können den Schlüssel auch am Fernseher eingeben.'),
    'Restore the last keyboard, recognition and accessibility selections on this TV? Apps, permissions and saved keys will remain.': (
        'Вернуть предыдущую клавиатуру, службу распознавания и специальные возможности на приставке? Приложения, разрешения и ключи сохранятся.',
        'Vorherige Tastatur, Spracherkennung und Bedienungshilfen auf diesem Gerät wiederherstellen? Apps, Berechtigungen und Schlüssel bleiben erhalten.'),
    'Setup stopped. Check the TV and try again.': (
        'Настройка остановлена. Проверьте приставку и повторите.',
        'Einrichtung gestoppt. Prüfen Sie den Fire TV und versuchen Sie es erneut.'),
    'Connecting… Approve the debugging prompt on Fire TV.': (
        'Подключение… Подтвердите запрос отладки на Fire TV.',
        'Verbindung wird aufgebaut… Bestätigen Sie die Debugging-Anfrage auf dem Fire TV.'),
    'Checking the TV and local setup record…': (
        'Проверка приставки и данных установки…',
        'Fire TV und lokale Installationsdaten werden geprüft…'),
    'Previous selections restored. Apps and permissions were kept.': (
        'Предыдущие настройки восстановлены. Приложения и разрешения сохранены.',
        'Vorherige Einstellungen wiederhergestellt. Apps und Berechtigungen bleiben erhalten.'),
    'LeanKey is missing. Download its APK and select it with Browse.': (
        'LeanKey не установлена. Скачайте APK и выберите его через «Обзор».',
        'LeanKey fehlt. Laden Sie die APK herunter und wählen Sie sie über „Durchsuchen“ aus.'),
    'Install VoiceInputBridge first.': (
        'Сначала установите VoiceInputBridge.',
        'Installieren Sie zuerst VoiceInputBridge.'),
    '{task} on {model}?': (
        '{task} на {model}?',
        '{model} – {task}?'),
    'Select LeanKey and VoiceInputBridge as defaults. Grant microphone and requested LeanKey storage access. Use only trusted APKs.': (
        'Будут выбраны LeanKey и VoiceInputBridge, предоставлен доступ к микрофону и запрошенный LeanKey доступ к хранилищу. Используйте только проверенные APK.',
        'LeanKey und VoiceInputBridge als Standard festlegen, Mikrofonzugriff und angeforderten Speicherzugriff für LeanKey erlauben. Verwenden Sie nur vertrauenswürdige APKs.'),
    'Grant VoiceInputBridge microphone and Smart Return accessibility access.': (
        'Предоставьте VoiceInputBridge доступ к микрофону и Smart Return в специальных возможностях.',
        'Erlauben Sie VoiceInputBridge den Mikrofonzugriff und Smart Return in den Bedienungshilfen.'),
    'Smart Return can inspect fields and navigate windows.': (
        'Smart Return сможет читать поля и переключать окна.',
        'Smart Return kann Felder auslesen und zwischen Fenstern wechseln.'),
    'Cancelled. No changes were made.': (
        'Отменено. Изменений нет.',
        'Abgebrochen. Keine Änderungen vorgenommen.'),
    'Installing the selected APKs…': (
        'Установка выбранных APK…',
        'Ausgewählte APKs werden installiert…'),
    'Checking permissions and current services…': (
        'Проверка разрешений и служб…',
        'Berechtigungen und Dienste werden geprüft…'),
    'Setup interrupted. Use Restore settings or check the TV.': (
        'Настройка прервана. Нажмите «Вернуть настройки» или проверьте приставку.',
        'Einrichtung unterbrochen. Wählen Sie „Zurücksetzen“ oder prüfen Sie den Fire TV.'),
    'Waiting for the TV pairing code…': (
        'Ожидание кода подключения на приставке…',
        'Warte auf den Kopplungscode des Fire TV…'),
    'Does the TV show {code}?\n\nChoose Yes only if the codes match.': (
        'На приставке отображается код {code}?\n\nВыберите «Да» только при совпадении кодов.',
        'Zeigt der Fire TV den Code {code}?\n\nWählen Sie „Ja“ nur bei übereinstimmenden Codes.'),
    'Done.': (
        'Готово.',
        'Fertig.'),
    'Save your API key on the TV if needed.': (
        'При необходимости сохраните ключ API на приставке.',
        'Speichern Sie bei Bedarf den API-Schlüssel auf dem Fire TV.'),
    'Choose Insertion → Universal Smart Return.': (
        'Выберите «Вставка текста → Умный возврат».',
        'Wählen Sie „Texteinfügung → Intelligente Rückkehr“.'),
    'Try the LeanKey microphone. Turn off ADB Debugging when finished.': (
        'Проверьте микрофон LeanKey. После проверки отключите отладку ADB.',
        'Testen Sie das LeanKey-Mikrofon. Schalten Sie danach ADB-Debugging aus.'),
    'Check the TV before retrying.': (
        'Перед повторной попыткой проверьте приставку.',
        'Prüfen Sie vor dem nächsten Versuch den Fire TV.'),
    'Operation interrupted. Check local file access and the TV connection.': (
        'Операция прервана. Проверьте доступ к файлам и подключение к приставке.',
        'Vorgang unterbrochen. Prüfen Sie Dateizugriff und Verbindung zum Fire TV.'),
    'Setup interrupted. Check the TV and retry. No API key was logged.': (
        'Настройка прервана. Проверьте приставку и повторите. Ключ API в журнал не записан.',
        'Einrichtung unterbrochen. Prüfen Sie den Fire TV und versuchen Sie es erneut. Kein API-Schlüssel wurde protokolliert.'),
    'Disconnect ADB manually.': (
        'Отключите ADB вручную.',
        'Trennen Sie ADB manuell.'),
    'Yes': (
        'Да',
        'Ja'),
    'No': (
        'Нет',
        'Nein'),
    'Enter the Fire TV IPv4 address without a port.': (
        'Введите IPv4-адрес Fire TV без порта.',
        'Geben Sie die IPv4-Adresse des Fire TV ohne Port ein.'),
    'Use the Fire TV address on your private network.': (
        'Используйте адрес Fire TV в локальной сети.',
        'Verwenden Sie die Fire TV-Adresse im privaten Netzwerk.'),
    'Unexpected APK manifest size.': (
        'Недопустимый размер манифеста APK.',
        'Unerwartete Größe des APK-Manifests.'),
    'Check the selected APK. Expected': (
        'Проверьте APK. Ожидался пакет',
        'Prüfen Sie die APK. Erwartetes Paket'),
    'APK checksum mismatch. Download the release again.': (
        'Контрольная сумма APK не совпала. Скачайте релиз заново.',
        'APK-Prüfsumme stimmt nicht überein. Laden Sie die Version erneut herunter.'),
    'Select a valid APK file.': (
        'Выберите корректный файл APK.',
        'Wählen Sie eine gültige APK-Datei.'),
    'Invalid pairing response.': (
        'Неверный ответ при подключении.',
        'Ungültige Kopplungsantwort.'),
    'Unexpected pairing key.': (
        'Неверный ключ подключения.',
        'Unerwarteter Kopplungsschlüssel.'),
    'ADB unavailable or timed out. Check Platform Tools and the TV.': (
        'ADB недоступен или истекло время ожидания. Проверьте Platform Tools и приставку.',
        'ADB nicht verfügbar oder Zeitüberschreitung. Prüfen Sie Platform Tools und Fire TV.'),
    'ADB could not finish this step. Check TV authorization, free space and APK signature.': (
        'Сбой ADB. Проверьте разрешение на отладку, свободное место и подпись APK.',
        'ADB-Fehler. Prüfen Sie die Debugging-Freigabe, freien Speicher und APK-Signatur.'),
    'Check the address and approve ADB debugging on the TV.': (
        'Проверьте адрес и разрешите отладку ADB на приставке.',
        'Prüfen Sie die Adresse und erlauben Sie ADB-Debugging auf dem Fire TV.'),
    'Android API level 30 or higher is required.': (
        'Требуется Android API 30 или новее.',
        'Android API 30 oder höher erforderlich.'),
    'Installation failed. Check the APK and available space.': (
        'Ошибка установки. Проверьте APK и свободное место.',
        'Installation fehlgeschlagen. Prüfen Sie APK und freien Speicher.'),
    'Unexpected Android setting. No replacement was made.': (
        'Неожиданное значение настройки Android. Замена отменена.',
        'Unerwartete Android-Einstellung. Keine Änderung vorgenommen.'),
    'The TV rejected a settings change.': (
        'Приставка отклонила изменение настроек.',
        'Der Fire TV hat die Änderung abgelehnt.'),
    'Restore the previous keyboard on the TV.': (
        'Верните предыдущую клавиатуру на приставке.',
        'Stellen Sie die vorherige Tastatur auf dem Fire TV wieder her.'),
    'Settings changed on the TV. Restore them manually.': (
        'Настройки на приставке изменились. Восстановите их вручную.',
        'Die Einstellungen wurden am Fire TV geändert. Stellen Sie sie manuell wieder her.'),
    'The required LeanKey keyboard is missing.': (
        'Не найдена клавиатура LeanKey.',
        'Die erforderliche LeanKey-Tastatur fehlt.'),
    'Choose a default keyboard on the TV first.': (
        'Сначала выберите основную клавиатуру на приставке.',
        'Wählen Sie zuerst eine Standardtastatur am Fire TV.'),
    'Could not grant': (
        'Не удалось выдать разрешение',
        'Berechtigung nicht erteilt'),
    'LeanKey could not be selected.': (
        'Не удалось выбрать LeanKey.',
        'LeanKey konnte nicht ausgewählt werden.'),
    'Accessibility settings changed. Retry setup.': (
        'Настройки специальных возможностей изменились. Повторите настройку.',
        'Bedienungshilfen wurden geändert. Wiederholen Sie die Einrichtung.'),
    'Cannot create the temporary ADB connection.': (
        'Не удалось создать временное подключение ADB.',
        'Temporäre ADB-Verbindung nicht möglich.'),
    'Pairing cancelled. No key sent.': (
        'Подключение отменено. Ключ не отправлен.',
        'Kopplung abgebrochen. Kein Schlüssel gesendet.'),
    'Choose Save key on Fire TV to confirm, or Cancel to keep the current key.': (
        'Выберите «Сохранить ключ» на Fire TV для подтверждения или «Отмена», чтобы оставить текущий ключ.',
        'Wählen Sie am Fire TV „Speichern“ zum Bestätigen oder „Abbrechen“, um den bisherigen Schlüssel zu behalten.'),
    'Key not confirmed. Check the TV before retrying.': (
        'Ключ не подтверждён. Проверьте приставку перед повтором.',
        'Schlüssel nicht bestätigt. Prüfen Sie den Fire TV vor dem nächsten Versuch.'),
    'Key not confirmed. Check the TV.': (
        'Ключ не подтверждён. Проверьте приставку.',
        'Schlüssel nicht bestätigt. Prüfen Sie den Fire TV.'),
    'Pairing unavailable. Update VoiceInputBridge and try again.': (
        'Подключение недоступно. Обновите VoiceInputBridge и повторите.',
        'Kopplung nicht möglich. Aktualisieren Sie VoiceInputBridge und versuchen Sie es erneut.'),
    'Switch to the primary Fire TV user before managing installation.': (
        'Переключитесь на основного пользователя Fire TV.',
        'Wechseln Sie zum Hauptbenutzer des Fire TV.'),
    'Cannot identify this TV safely. Check ADB authorization.': (
        'Не удалось определить приставку. Проверьте разрешение ADB.',
        'Gerät nicht eindeutig erkannt. Prüfen Sie die ADB-Freigabe.'),
    'Cannot verify the app installation on this TV.': (
        'Не удалось проверить установку на приставке.',
        'Installation auf diesem Gerät nicht überprüfbar.'),
    'Recovery file unreadable. Check the local backup before continuing.': (
        'Файл восстановления не читается. Проверьте локальную копию.',
        'Wiederherstellungsdatei nicht lesbar. Prüfen Sie die lokale Sicherung.'),
    'Installation changed. Review the recovery file before a new setup.': (
        'Установка изменилась. Перед настройкой проверьте файл восстановления.',
        'Installation geändert. Prüfen Sie vor der Einrichtung die Wiederherstellungsdatei.'),
    'LeanKey changed. Review the recovery file before a new setup.': (
        'LeanKey изменилась. Проверьте файл восстановления перед настройкой.',
        'LeanKey geändert. Prüfen Sie vor der Einrichtung die Wiederherstellungsdatei.'),
    'Could not verify installation.': (
        'Не удалось проверить установку.',
        'Installation nicht überprüfbar.'),
    'Removal incomplete. Reconnect and retry Uninstall.': (
        'Удаление не завершено. Подключитесь заново и повторите удаление.',
        'Deinstallation unvollständig. Verbinden Sie das Gerät erneut und wiederholen Sie die Deinstallation.'),
    'The previous keyboard is unavailable. Select another one on TV first.': (
        'Предыдущая клавиатура недоступна. Сначала выберите другую.',
        'Vorherige Tastatur nicht verfügbar. Wählen Sie zuerst eine andere am Fire TV.'),
    'Choose another keyboard on the TV before continuing.': (
        'Для продолжения выберите другую клавиатуру на приставке.',
        'Wählen Sie zuerst eine andere Tastatur am Fire TV.'),
    'Select another keyboard on the TV before removing LeanKey.': (
        'Перед удалением LeanKey выберите другую клавиатуру.',
        'Wählen Sie vor dem Entfernen von LeanKey eine andere Tastatur.'),
    'LeanKey is still enabled. Review keyboards on the TV.': (
        'LeanKey всё ещё включена. Проверьте настройки клавиатур.',
        'LeanKey ist noch aktiviert. Prüfen Sie die Tastaturen am Fire TV.'),
    'Check LeanKey permissions on the TV and retry.': (
        'Проверьте разрешения LeanKey и повторите.',
        'Prüfen Sie die LeanKey-Berechtigungen und versuchen Sie es erneut.'),
    'VoiceInputBridge is already absent.': (
        'VoiceInputBridge уже отсутствует.',
        'VoiceInputBridge ist nicht installiert.'),
    'Uninstall VoiceInputBridge from {model}?': (
        'Удалить VoiceInputBridge с {model}?',
        'VoiceInputBridge von {model} entfernen?'),
    'This deletes its local API keys, preferences and data. Cloud accounts and provider keys are not revoked.': (
        'Локальные ключи API, настройки и данные приложения будут удалены. Аккаунты и ключи у провайдеров останутся действующими.',
        'Lokale API-Schlüssel, Einstellungen und Daten werden gelöscht. Cloud-Konten und Schlüssel beim Anbieter bleiben gültig.'),
    'Restore recorded selections where they are still active.': (
        'Прежние настройки будут восстановлены там, где изменения установщика ещё действуют.',
        'Gespeicherte Einstellungen werden wiederhergestellt, soweit die Änderungen noch aktiv sind.'),
    'Undo LeanKey permissions and enablement added by setup.': (
        'Включение LeanKey и разрешения, выданные установщиком, будут отменены.',
        'Die vom Setup erteilten Berechtigungen und die Aktivierung von LeanKey werden rückgängig gemacht.'),
    'LeanKey has changed or is absent. Its settings will be left alone.': (
        'LeanKey изменилась или отсутствует. Её настройки сохранятся.',
        'LeanKey wurde geändert oder fehlt. Die Einstellungen bleiben unverändert.'),
    'No matching setup record. Only VoiceInputBridge and its active service entries will be removed. Previous defaults cannot be recovered. LeanKey and other accessibility services will be kept.': (
        'Нет подходящей записи установки. Будут удалены только VoiceInputBridge и записи его активных служб. Восстановить прежние настройки нельзя. LeanKey и другие службы специальных возможностей сохранятся.',
        'Keine passenden Installationsdaten. Nur VoiceInputBridge und seine aktiven Diensteinträge werden entfernt. Frühere Standardwerte können nicht wiederhergestellt werden. LeanKey und andere Bedienungshilfen bleiben erhalten.'),
    'Uninstall cancelled. No changes were made.': (
        'Удаление отменено. Изменений нет.',
        'Deinstallation abgebrochen. Keine Änderungen vorgenommen.'),
    'Setup also installed LeanKey. Delete LeanKey and its data too?\n\nChoose No to keep the keyboard.': (
        'Установщик также установил LeanKey. Удалить клавиатуру и её данные?\n\nВыберите «Нет», чтобы оставить клавиатуру.',
        'LeanKey wurde ebenfalls installiert. LeanKey samt Daten löschen?\n\nWählen Sie „Nein“, um die Tastatur zu behalten.'),
    'Device or installation changed. Reconnect to the intended TV.': (
        'Приставка или установка изменилась. Подключитесь к нужному устройству заново.',
        'Gerät oder Installation geändert. Verbinden Sie sich erneut mit dem gewünschten Fire TV.'),
    'LeanKey changed during confirmation. Retry Uninstall.': (
        'Во время подтверждения LeanKey изменилась. Повторите удаление.',
        'LeanKey wurde während der Bestätigung geändert. Wiederholen Sie die Deinstallation.'),
    'VoiceInputBridge removed.': (
        'VoiceInputBridge удалён.',
        'VoiceInputBridge entfernt.'),
    'LeanKey removed.': (
        'LeanKey удалена.',
        'LeanKey entfernt.'),
    'LeanKey was not removed.': (
        'LeanKey сохранена.',
        'LeanKey bleibt installiert.'),
    'Recorded changes processed.': (
        'Сохранённые изменения обработаны.',
        'Gespeicherte Änderungen verarbeitet.'),
    'No previous defaults were available.': (
        'Прежние настройки недоступны.',
        'Keine früheren Standardwerte verfügbar.'),
}

def preference_path():
    return local_state.DATA / "language"


def load_language():
    try:
        value = preference_path().read_text(encoding="ascii").strip()
        return value if value in LANGUAGES.values() else "en"
    except (OSError, UnicodeError):
        return "en"


language = "en"


def choose(code, persist=False):
    global language
    language = code if code in LANGUAGES.values() else "en"
    if persist:
        path = preference_path()
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(language, encoding="ascii")


def tr(text):
    if language == "en":
        return text
    key = text.strip()
    pair = MESSAGES.get(key)
    return text.replace(key, pair[0 if language == "ru" else 1]) if pair else text
