package com.example.desktop.ui

data class DesktopStrings(
    val lang: String
) {
    val isEn: Boolean get() = lang.equals("en", ignoreCase = true)
    val isFemboy: Boolean get() = lang.equals("femboy", ignoreCase = true)

    fun t(ru: String, en: String, femboy: String = ru): String = when {
        isEn -> en
        isFemboy -> femboy
        else -> ru
    }

    val navVault get() = t("Персонажи", "Vault", "Персонажики")
    val navChat get() = t("Чат", "Chat", "Чатик")
    val navProviders get() = t("Провайдеры", "Providers", "Провайдеры")
    val navLorebooks get() = t("Лорбуки", "Lorebooks", "Лорбуки")
    val navPersonas get() = t("Персоны", "Personas", "Персонки")
    val navStories get() = t("Истории", "Stories", "Истории")
    val navStore get() = t("Магазин", "Box Store", "Коробочка")
    val navBackup get() = t("Бэкап", "Backup", "Бэкапик")
    val navSettings get() = t("Настройки", "Settings", "Настроечки")

    val search get() = t("Поиск...", "Search...", "Поисковик...")
    val newCharacter get() = t("Новый персонаж", "New Character", "Новый ботик")
    val importCard get() = t("Импорт JSON/PNG", "Import JSON/PNG", "Импорт JSON/PNG")
    val export get() = t("Экспорт", "Export", "Экспорт")
    val save get() = t("Сохранить", "Save", "Сохранить")
    val cancel get() = t("Отмена", "Cancel", "Отмена")
    val delete get() = t("Удалить", "Delete", "Удалить")
    val edit get() = t("Изменить", "Edit", "Изменить")
    val duplicate get() = t("Дублировать", "Duplicate", "Копия")
    val openChat get() = t("Открыть чат", "Open Chat", "Открыть чатик")
    val newChat get() = t("Новый чат", "New Chat", "Новый чатик")
    val send get() = t("Отправить", "Send", "Отправить")
    val stop get() = t("Стоп", "Stop", "Стоп")
    val regenerate get() = t("Перегенерировать", "Regenerate", "Ещё разок")
    val copy get() = t("Копировать", "Copy", "Копировать")
    val branch get() = t("Ответвить чат", "Branch Chat", "Веточка")
    val clearChat get() = t("Очистить чат", "Clear Chat", "Очистить")
    val testConnection get() = t("Тест связи", "Test Connection", "Проверить")
    val fetchModels get() = t("Загрузить модели", "Fetch Models", "Модельки")
    val all get() = t("Все", "All", "Все")
    val pinned get() = t("Закреплённые", "Pinned", "Важные")
    val archived get() = t("Архив", "Archived", "Архив")
}
