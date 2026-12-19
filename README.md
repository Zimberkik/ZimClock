# ZimClock

> Android-виджет 3×1 с двумя часовыми поясами: «Frutt» (Красноярск) и «Эля» (Иркутск).

Две строки времени на одном виджете — удобно, когда близкий человек живёт в другом поясе.

## Что делает

- **Виджет 3×1** — верхняя строка `Frutt` (Asia/Krasnoyarsk), нижняя `Эля` (Asia/Irkutsk).
- **Обновление раз в минуту** — через foreground-сервис `ClockService`.
- **Переживает перезагрузку** — `BootReceiver` поднимает сервис после старта.
- **Переживает обновления лаунчера** — `WidgetRefreshReceiver` и `updatePeriodMillis=0`, чтобы xos launcher не обнулял виджет.
- **Тап по виджету** открывает приложение.

## Скачать

**[ZimClock 1.1 →](https://github.com/Zimberkik/ZimClock/releases/latest)**

Файл: `ZimClock-1.1.apk` (debug-подпись, keystore нет).

## Установка

1. Разрешить установку из неизвестных источников.
2. Открыть APK и установить.
3. Добавить виджет **ZimClock** на главный экран.
4. Разрешить уведомления — они нужны foreground-сервису.

## Сборка

```powershell
.\gradlew.bat assembleDebug
```

APK появится в `app\build\outputs\apk\debug\app-debug.apk`.

## Структура

| Путь | Что это |
|---|---|
| `app\src\main\java\...\ClockWidgetProvider.java` | виджет, зоны и подписи |
| `app\src\main\java\...\ClockService.java` | foreground-сервис, тик раз в минуту |
| `app\src\main\java\...\WidgetRefreshReceiver.java` | ресивер обновлений |
| `app\src\main\java\...\BootReceiver.java` | старт после перезагрузки |
| `app\src\main\java\...\MainActivity.java` | экран приложения |
| `bin\ZimClock-1.1.apk` | готовый APK |

## Лицензия

MIT — делай что хочешь, только сохрани копирайт. См. [LICENSE](LICENSE).

---

Часть коллекции **ZimSoft** → [все проекты](https://github.com/Zimberkik)
