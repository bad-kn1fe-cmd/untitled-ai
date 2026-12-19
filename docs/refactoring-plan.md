# План рефакторинга Untitled AI

> Цель: снизить стоимость поддержки и риски изменений, **не меняя поведение приложения**.
> Стратегия: маленькие PR, каждый шаг компилируется и проходит тесты; никакого «большого переписывания».

---

## 0. Принципы

1. **Behavior-preserving.** Рефакторинг не меняет UX, тексты, сетевые запросы и формат данных.
2. **Один слой за PR.** Не смешивать перенос UI, изменение логики и обновление зависимостей.
3. **Сначала страховка, потом пиление.** Characterization-тесты и CI до крупных перемещений.
4. **Фасад вместо big-bang.** Старые публичные API (`MainViewModel`, `AiProviderEngine`) остаются, внутри делегируют новым классам.
5. **Компилятор — главный навигатор.** После каждого переноса `./gradlew assembleDebug` и `./gradlew test` должны быть зелёными.

---

## 1. Текущее состояние

| Файл | Строк | Проблема |
|---|---:|---|
| `ui/screens/settings/AppSettingsScreen.kt` | 5 791 | Один composable + десятки `remember`, магические индексы скролла |
| `ui/screens/chat/ChatScreen.kt` | 4 496 | Экран + `MessageItemView` (850 строк) + оверлеи + состояние ввода |
| `ui/screens/vault/VaultHubScreen.kt` | 3 169 | Витрина, чаты, магазин и диалоги в одном файле |
| `ui/screens/character_editor/CharacterEditorScreen.kt` | 3 169 | Все секции редактора в одном composable |
| `ai/engine/AiProviderEngine.kt` | 2 759 | 14+ провайдеров, картинки, комиксы, каталог моделей, диагностика |
| `ui/viewmodels/MainViewModel.kt` | 2 384 | God ViewModel: чат, персонажи, настройки, магазин, GitHub, бэкап |
| `data/repository/GitHubBoxRepository.kt` | 1 117 | OAuth, box.json, pets, публикация |
| `data/repository/BackupRepository.kt` | 1 041 | ZIP-экспорт/импорт всех сущностей |

Дополнительно: `namespace = com.example`, `applicationId = com.aistudio.airoleplay.kvyzrt`, `isMinifyEnabled = false`, fallback-пароль в `app/build.gradle.kts`.

---

## 2. Фазы

### Phase 0 — Зафиксировать базу (0.5–1 день)

- [ ] Закоммитить текущие 49 изменённых файлов в ветку `refactor/00-baseline` (не в `main`).
- [ ] Прогнать `./gradlew test` и `./gradlew assembleDebug`, сохранить результат.
- [ ] Зафиксировать smoke-сценарии (см. раздел 5).
- [ ] Добавить GitHub Actions: `assembleDebug` + `testDebugUnitTest` на PR.

**Критерий готовности:** есть зелёная точка отсчёта и CI, который ловит регрессии.

**Риск:** низкий. Главное — не потерять незакоммиченную работу.

---

### Phase 1 — Страховочная сеть (2–3 дня)

- [ ] Characterization-тесты на критичные чистые функции:
  - `RoleplayPromptBuilder.buildSystemPrompt` (лорбук, карточки, RAG, персона);
  - `MemoryEngine` — триггер саммари и парсинг JSON (вынести парсинг в чистую функцию);
  - `StoreRepository.parseCatalog` / `sanitizeJson` (уже частично покрыто);
  - `BackupRepository` — манифест и round-trip ZIP;
  - `AiProviderEngine.buildLiveRequestPreview` — golden-тесты для каждого провайдера.
- [ ] Вынести `AppContainer` (ручной DI):
  ```kotlin
  class AppContainer(context: Context) {
      val db by lazy { AppDatabase.getDatabase(context) }
      val roleplayRepository by lazy { RoleplayRepository(db) }
      val providerRepository by lazy { AiProviderRepository(db) }
      val preferences by lazy { UserPreferencesRepository(context) }
      val store by lazy { StoreRepository(context) }
      val github by lazy { GitHubBoxRepository(context) }
      val backup by lazy { BackupRepository(context, db) }
  }
  ```
- [ ] `MainViewModel` получает `AppContainer` вместо ручного создания 6 репозиториев.

**Критерий готовности:** тесты падают при случайном изменении промпта/формата запроса; зависимости создаются в одном месте.

**Риск:** низкий–средний (тесты могут вскрыть уже существующие баги — фиксировать отдельно, не чинить в этом PR).

---

### Phase 2 — Разгрузить `MainViewModel` через контроллеры (5–7 дней)

Не создавать сразу 10 ViewModel — сначала вынести **feature-контроллеры** (обычные классы с переданным `CoroutineScope` и зависимостями). `MainViewModel` делегирует им, все вызовы экранов остаются прежними.

| Контроллер | Что забирает из `MainViewModel` | Зависимости |
|---|---|---|
| `DraftController` | `chatDrafts`, `setDraft`, `clearDraft`, `saveDraftSync`, `getDraftSync`, Room-синк черновиков | prefs, repository |
| `ChatGenerationController` | `sendMessageOptimized`, `stopGeneration`, `regenerateAiResponseVariant`, `switchMessageVariant`, `editUserMessageAndRegenerate`, `generateImageForChat`, стриминг, `activeGenerationJobs` | roleplayRepository, store, prefs, BackgroundGenerationManager, PluginManager |
| `ChatController` | `activeChatId`, `activeMessages`, `activeSummaries`, `activeRelationships`, `openChatForCharacter`, `createAdditionalChat`, `updateChat*`, `deleteChat`, `clearChat`, `branchChat` | roleplayRepository |
| `CharacterController` | CRUD персонажей, pin/archive/hide, импорт/экспорт | roleplayRepository, CharacterSerializer |
| `LorebookController` | CRUD лорбуков и связей, импорт из JSON/URL, экспорт | roleplayRepository, LorebookSerializer |
| `PersonaController` | CRUD персон, выбор активной | roleplayRepository |
| `StoryComicController` | stories CRUD, `generateComic`, `deleteComic` | roleplayRepository, AiProviderEngine |
| `ProviderController` | CRUD провайдеров, default-модели, тест соединения, каталог моделей, Civitai | providerRepository, AiProviderEngine |
| `StoreController` | каталог, скачивание ботов, `StoreUiState`, connectivity | storeRepository |
| `GitHubController` | OAuth, токены, доступ, публикация персонажа | githubBoxRepository, prefs |
| `BackupController` | export/inspect/import | backupRepository |
| `SettingsController` | `userSettings`, `updateUserSettings`, системный промпт, обновления приложения, remote events, рамки, Year Wrap | preferences, RemoteEventManager, AppUpdateManager |

Порядок переноса (от простого к сложному):

1. `DraftController` → 2. `CharacterController` / `PersonaController` / `LorebookController` → 3. `ProviderController` → 4. `StoreController` / `GitHubController` / `BackupController` → 5. `StoryComicController` → 6. `ChatController` → 7. `ChatGenerationController` → 8. `SettingsController`.

Правила:
- каждый контроллер получает `scope: CoroutineScope` (пока `viewModelScope`);
- `MainViewModel` оставляет тонкие обёртки на время миграции;
- состояние (`StateFlow`) переезжает вместе с методами;
- после переноса — удалить дубли, а не оставлять две реализации.

**Критерий готовности:** `MainViewModel` < 800 строк и не содержит сетевой/бизнес-логики; экраны не менялись.

**Риск:** высокий. Митигация: строго по одному контроллеру за PR, компиляция после каждого, smoke-тест чата и магазина.

---

### Phase 3 — Разбить экраны-монолиты (8–12 дней)

#### 3.1 `AppSettingsScreen` (низкий риск, делать первым)

- [ ] Вынести общие примитивы в `ui/screens/settings/components/`:
  `SettingsScaffold`, `SettingsSection`, `SettingsRow`, `SettingsSwitchRow`, `SettingsDropdown`, `SettingsSlider`, `SettingsColorPicker`, `SettingsDangerRow`.
- [ ] Разбить на вкладки в `ui/screens/settings/tabs/`:
  `AppearanceSettingsTab`, `LanguageSettingsTab`, `WallpaperSettingsTab`, `AiModelsSettingsTab`, `BehaviorSettingsTab`, `SystemSettingsTab`, `PluginsSettingsTab`, `AccountSettingsTab`.
- [ ] Заменить магические индексы (`wallpapersStartIndex`, `aiModelsStartIndex`, …) на стабильные ключи секций.
- [ ] Вынести pickers (обои, шрифт, видео) и диалоги в `AppSettingsState` / отдельные файлы.

Ожидаемый результат: главный файл < 400 строк, каждая вкладка 300–700 строк.

#### 3.2 `VaultHubScreen` (средний риск)

- [ ] `vault/general/VaultGeneralTab.kt` — витрина/профиль/питомцы.
- [ ] `vault/chats/VaultChatsTab.kt` — уже есть composable, вынести в файл.
- [ ] `vault/store/VaultStoreSection.kt` — карточки магазина и загрузка.
- [ ] `vault/dialogs/` — `VaultBotInspectDialog`, папки, рамки, шрифты.
- [ ] Общий `VaultHubState` (поиск, страницы, выбранная вкладка, диалоги).

#### 3.3 `ChatScreen` (высокий риск, после `ChatController`)

- [ ] `chat/message/MessageItemView.kt` + `MessageList.kt`.
- [ ] `chat/input/ChatInputArea.kt` — текст, медиа, голос, вложения; состояние в `ChatInputState`.
- [ ] `chat/overlays/` — `SelectChatPersonaSheet`, `RagDebugDialog`, диалоги комикса/фото/заметок.
- [ ] `ChatScreen` оставить композицией: top bar + list + input + overlays.
- [ ] Голосовую логику (`VoiceRecorderHelper`, разрешения) вынести в `VoiceInputController`.

#### 3.4 `CharacterEditorScreen` (средний риск)

- [ ] `character_editor/sections/BasicSection.kt`, `AppearanceSection.kt`, `KnowledgeCardsSection.kt`, `RelationshipBoardSection.kt`, `AssistantSection.kt`.
- [ ] `character_editor/CharacterEditorState.kt` — черновик, валидация, медиа.
- [ ] Пикеры изображений и кадрирование — в `character_editor/media/`.

**Критерий готовности:** ни один UI-файл не превышает ~1 000 строк; скриншот-тесты (`VaultHubScreenshotTest`, `GreetingScreenshotTest`) зелёные.

**Риск:** средний/высокий. Митигация: Roborazzi-снимки до/после, ручной smoke-матрикс, не менять порядок элементов и тексты.

---

### Phase 4 — Разбить `AiProviderEngine` (3–4 дня)

Публичный `object AiProviderEngine` остаётся фасадом.

- [ ] `ai/providers/OpenAiCompatibleClient.kt` — OpenRouter/OpenAI/Groq/Cerebras/DeepSeek/Mistral/Together/Fireworks/Perplexity/SambaNova/Custom.
- [ ] `ai/providers/AnthropicClient.kt`.
- [ ] `ai/providers/GeminiClient.kt`.
- [ ] `ai/providers/SseStreamParser.kt` — единый парсер потоков.
- [ ] `ai/providers/ProviderRequestCustomizer.kt` — текущие `apply*ModelCustomizations`, `deepMergeJson`, headers.
- [ ] `ai/image/ImageGenerationClient.kt` — Pollinations/Civitai/OpenAI-images.
- [ ] `ai/image/ComicGenerationClient.kt`.
- [ ] `ai/catalog/ModelCatalogClient.kt` — `fetchRemoteModels`, `fetchOpenRouterModels`, `searchCivitaiModels`, curated-модели.
- [ ] `ai/diagnostics/ProviderDiagnostics.kt` — `runGeminiDiagnosticTest`, `buildDiagnosticReport`, `buildLiveRequestPreview`.
- [ ] `ai/ProviderDefaults.kt` — base URL, рекомендованные модели.

**Критерий готовности:** golden-тесты `buildLiveRequestPreview` совпадают байт-в-байт; чат, картинки и комиксы работают на всех типах провайдеров.

**Риск:** средний. Митигация: не менять JSON-сборку, только перемещать; сравнивать preview до/после.

---

### Phase 5 — Данные, строки, сборка (2–3 дня)

- [ ] Прогрессивно заменить хардкод-строки на `AppStrings` (начать с новых/изменяемых экранов).
- [ ] Убрать fallback-пароль из `app/build.gradle.kts`; требовать env/local.properties.
- [ ] Включить `isMinifyEnabled = true` + ProGuard только после стабилизации, отдельным PR.
- [ ] Добавить ktlint/detekt (сначала report-only).
- [ ] Обновить `namespace`/`applicationId` только отдельным релизным PR с планом миграции данных (сейчас не трогать).
- [ ] README: архитектурная схема, список модулей, как добавить провайдера/плагин.

---

## 3. Матрица рисков

| Работа | Риск | Почему | Митигация |
|---|---|---|---|
| `AiProviderEngine` split | Средний | Меняется сетевая сборка | Golden preview-тесты, ручной прогон провайдеров |
| Settings tabs | Низкий | Чистый UI | Скриншот-тесты, diff по текстам |
| VaultHub split | Средний | Много локального состояния | Снимки экранов, smoke магазина |
| ChatScreen split | Высокий | Ядро продукта | `ChatController` заранее, матрица сценариев |
| MainViewModel split | Высокий | От него зависят все экраны | Инкрементальные обёртки, компиляция после каждого шага |
| CharacterEditor split | Средний | Много пикеров/состояний | Снимки, ручная проверка сохранения |
| Смена package/appId | Очень высокий | Потеря данных/подписи | Отдельный релиз, миграция, не в этом плане |

---

## 4. Порядок PR (первые 8)

1. `refactor/00-baseline` — WIP + CI.
2. `refactor/01-app-container` — ручной DI, без переноса логики.
3. `refactor/02-tests-prompts` — golden-тесты промптов и preview.
4. `refactor/03-draft-controller` — первый контроллер.
5. `refactor/04-settings-primitives` — общие компоненты настроек.
6. `refactor/05-settings-appearance-tab` — первая вкладка.
7. `refactor/06-character-controller` — CRUD персонажей.
8. `refactor/07-provider-engine-openai` — вынос OpenAI-совместимого клиента.

Каждый PR: < 500–700 изменённых строк, зелёный CI, без изменения поведения.

---

## 5. Smoke-матрица после каждого этапа

- [ ] Отправка сообщения: обычная, стриминг, stop, regenerate, edit+regenerate.
- [ ] Память: триггер саммари, обновление доски отношений.
- [ ] Лорбук: глобальный, привязанный к персонажу, привязанный к чату.
- [ ] RAG: важные карточки в промпте, обычные — через чанки.
- [ ] Магазин: загрузка каталога, скачивание бота, офлайн-ошибка.
- [ ] GitHub: OAuth, публикация `box.json`, remote events.
- [ ] Бэкап: экспорт ZIP → импорт с заменой и без.
- [ ] Комиксы и генерация фото: Civitai + Pollinations fallback.
- [ ] Плагины: включение, Lua-хук, консоль.
- [ ] Настройки: смена темы, шрифта, обоев, языка; перезапуск приложения.
- [ ] Фон: уведомление о готовом ответе, bubble-режим.

---

## 6. Оценка

| Этап | Оценка |
|---|---|
| Phase 0–1 | 3–4 дня |
| Phase 2 (контроллеры) | 5–7 дней |
| Phase 3 (экраны) | 8–12 дней |
| Phase 4 (движок) | 3–4 дня |
| Phase 5 (полировка) | 2–3 дня |
| **Итого** | **~3–5 недель** при полной занятости; дольше — если параллельно развивать фичи |

Главный эффект: `MainViewModel` и UI-файлы перестают быть «точками страха», новые фичи добавляются в изолированные модули, а CI не даёт незаметно сломать промпты и сетевой слой.
