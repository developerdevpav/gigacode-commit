package dev.gigagit.domain.model

/**
 * Поддерживаемый язык сообщения commit.
 *
 * @property displayName название для интерфейса и значение, передаваемое в prompt.
 * @author Sorface Developer
 */
enum class CommitMessageLanguage(val displayName: String) {
    RUSSIAN("Русский"),
    ENGLISH("Английский");

    companion object {
        /** Язык для новых настроек и неизвестных старых значений. */
        val DEFAULT: CommitMessageLanguage = RUSSIAN

        /** Преобразует сохранённое значение с поддержкой старых русских и английских названий. */
        fun fromStored(value: String): CommitMessageLanguage = fromStoredOrNull(value) ?: DEFAULT

        /** Возвращает язык для поддерживаемого сохранённого значения или `null`. */
        fun fromStoredOrNull(value: String): CommitMessageLanguage? = when (value.trim().lowercase()) {
            "русский", "russian" -> RUSSIAN
            "английский", "english" -> ENGLISH
            else -> null
        }
    }
}
