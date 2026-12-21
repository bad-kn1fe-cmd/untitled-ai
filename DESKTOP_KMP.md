# Untitled AI — KMP Desktop (Linux & Windows)

Kotlin Multiplatform / Compose Multiplatform версия **Untitled AI** для **Windows** и **Linux**.

## Архитектура модулей

- **`:shared`** — общий Kotlin Multiplatform модуль (`commonMain`, `jvmCommonMain`, `androidMain`, `desktopMain`):
  - AI движок: `AiProviderEngine` (OpenRouter, Gemini, Anthropic, OpenAI, DeepSeek, Groq, Grok/xAI, Cerebras, Mistral, Custom/Ollama, потоковый SSE), `AiCreatorAssistantHelper`, `MemoryEngine`, `GeminiDebugLogger`
  - Ролплей-ядро: `RoleplayPromptBuilder`, `RoleplayPresets`, `RoleplayMarkdownParser`, `ResponseCutoffSanitizer`, `RelationshipBoardHelper`, `MessageReactionHelper`, `SystemPromptManager`, `ChatMediaHelper`
  - Локальный RAG: `TextChunker`, `LocalEmbeddingGenerator`, `HybridRetriever`, `Indexer`, `RagManager`, `ContextInjector`, `RemoteEmbeddingProvider`
  - Схема данных Room KMP (10 сущностей и 10 DAO), `UserSettings`, `Color`/`Type`/`Theme` (все 13 тем Untitled AI), `AppLogo`
  - Абстракция логирования `expect`/`actual PlatformLog`
- **`:desktopApp`** — Compose Multiplatform Desktop приложение для **Linux** и **Windows**:
  - Локальная база SQLite через Room KMP + `BundledSQLiteDriver` (идентичные таблицы с Android)
  - Хранилище данных по стандартам ОС:
    - Windows: `%APPDATA%\UntitledAI\`
    - Linux: `$XDG_DATA_HOME/untitled-ai/` (или `~/.local/share/untitled-ai/`)
  - Разделы: Чаты и персонажи (импорт/экспорт JSON), Персоны пользователя, AI-провайдеры (загрузка моделей и тест соединения), RAG-база знаний, Диагностическая консоль API (`GeminiDebugLogger`), Настройки (13 тем, акценты, RU/EN, streaming, размер шрифта, окно контекста, системный промпт)
  - Горячие клавиши: `Enter` (отправка), `Shift+Enter` (перенос строки), `Ctrl+N` (новый чат), `Ctrl+D` (логи), `Ctrl+,` (настройки)
- **`:app`** — существующее Android-приложение, подключено к `:shared` без потери функциональности.

## Запуск из исходников

Требуется **JDK 17+** (рекомендуется JDK 21).

### Windows (PowerShell)
```powershell
.\gradlew.bat :desktopApp:run
```

### Linux
```bash
chmod +x ./gradlew
./gradlew :desktopApp:run
```

## Сборка тестов и установщиков

```bash
# Тесты
./gradlew :desktopApp:test

# Пакет под текущую ОС (.exe/.msi на Windows, .deb/.rpm/.AppImage на Linux)
./gradlew :desktopApp:packageDistributionForCurrentOS

# Конкретные форматы
./gradlew :desktopApp:packageMsi       # Windows
./gradlew :desktopApp:packageExe       # Windows
./gradlew :desktopApp:packageDeb       # Linux (Debian/Ubuntu)
./gradlew :desktopApp:packageRpm       # Linux (Fedora/RHEL)
./gradlew :desktopApp:packageAppImage  # Linux (AppImage)
```
