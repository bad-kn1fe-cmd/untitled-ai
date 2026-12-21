# Untitled AI — KMP Desktop (Linux & Windows)

Кроссплатформенная десктоп-версия **Untitled AI** на **Kotlin Multiplatform + Compose Multiplatform**, работающая на **Linux** и **Windows** без Android SDK.

Существующие Android-модули `:app` и `:backdrop` **не затронуты** — KMP-архитектура добавлена поверх них в виде двух новых модулей: `:shared` и `:desktopApp`.

---

## Архитектура

| Модуль | Назначение |
|---|---|
| `:shared` (`commonMain` + `desktopMain`) | Общие сущности, DAO-интерфейсы, `Platform` (`expect`/`actual`), реальный движок Untitled AI (`AiProviderEngine`, `RoleplayPromptBuilder`, `LorebookEngine`, `MemoryEngine`, `ResponseCutoffSanitizer`, `AiCreatorAssistantHelper`, `ai/rag/*`, `LorebookSerializer`, `BoxJsonParser`, `RelationshipBoardHelper`, `SystemPromptManager`, `RemoteEventManager`, `GeminiDebugLogger`), SQLite JDBC хранилище (`DesktopDatabase`, схема v25), настройки (`settings.json`), бэкапы ZIP/JSON, клиент Box Store и контроллер `DesktopAppController`. |
| `:desktopApp` (`desktopMain`) | Compose Multiplatform Desktop UI (Material 3): 3-панельный чат, каталог персонажей, редактор с **Custom System Prompt (DB v25)** и **AI Creator Assistant**, провайдеры (с тестом связи и загрузкой моделей), лорбуки, персоны, истории, Box Store, бэкап, настройки (RU / EN / Femboy, Dark / OLED / Light, 10 акцентов, шрифты Montserrat / Playfair Display / Roboto Mono), просмотр логов. |

---

## Что перенесено из Android

- **100% оригинальное ядро генерации** (`AiProviderEngine` — OpenRouter, Gemini, OpenAI-compatible, Anthropic, Groq, DeepSeek, Mistral, Ollama, LM Studio, SSE-стриминг, `extraBodyJson`, `rawJsonTemplate`, `thinkingMode`).
- **Оригинальный `RoleplayPromptBuilder`**, **`LorebookEngine`**, **`MemoryEngine`**, **`ResponseCutoffSanitizer`**, **`AiCreatorAssistantHelper`**.
- **Поддержка карточек персонажей JSON и PNG (SillyTavern / Chub V2/V3)** и лорбуков (через `LorebookSerializer` и `DesktopCharacterSerializer`).
- **Поддержка `useCustomSystemPrompt` / `customSystemPrompt` (DB v25)**.
- **Бандленные шрифты и логотипы** (`Montserrat`, `Playfair Display`, `Roboto Mono`, `untitled_logo_default`, `untitled_logo_winter`, `boykisser_classic`, `pochita_classic`).

---

## Запуск и сборка

### Требования
- **JDK 17+** (рекомендуется Temurin 17)
- Для упаковки нативных установщиков на Linux: `dpkg-dev`, `fakeroot`, `rpm`

### Запуск из исходников

```bash
# Windows (PowerShell)
.\gradlew.bat -PdesktopOnly=true :desktopApp:run

# Linux
./gradlew -PdesktopOnly=true :desktopApp:run
```

### Сборка готовых бинарников

```bash
# Портативная папка приложения для текущей ОС
./gradlew -PdesktopOnly=true :desktopApp:createDistributable

# Windows: установщики MSI / EXE
.\gradlew.bat -PdesktopOnly=true :desktopApp:packageMsi
.\gradlew.bat -PdesktopOnly=true :desktopApp:packageExe

# Linux: пакеты DEB / AppImage / RPM
./gradlew -PdesktopOnly=true :desktopApp:packageDeb
./gradlew -PdesktopOnly=true :desktopApp:packageAppImage
./gradlew -PdesktopOnly=true :desktopApp:packageRpm
```

Готовые файлы появляются в `desktopApp/build/compose/binaries/main/`.

### GitHub Actions CI
Добавлен workflow `.github/workflows/desktop-kmp.yml`, автоматически собирающий артефакты для **Linux x64** (distributable + `.deb`) и **Windows x64** (distributable + `.msi`).

---

## Где хранятся данные

- **Windows:** `%APPDATA%\UntitledAI\`
- **Linux:** `$XDG_DATA_HOME/untitled-ai/` (обычно `~/.local/share/untitled-ai/`)

Внутри папки:
- `untitled_ai.db` — база данных SQLite (все персонажи, чаты, сообщения, провайдеры, лорбуки, персоны, истории, саммари и таблицы отношений)
- `settings.json` — настройки интерфейса и генерации
- `media/` — импортированные аватары, баннеры и кэш изображений

---

## Android-only функции (намеренно не включены в Desktop)

- Android `backdrop` (`RuntimeShader` / `RenderEffect`), живые видео-обои, `MediaRecorder` / `VoiceRecorderHelper`, Android Firebase Auth / Credential Manager / AppCheck, Android 11 / 3D Forest пасхалки и системные иконки приложения.
